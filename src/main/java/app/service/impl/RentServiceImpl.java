package app.service.impl;

import app.common.Result;
import app.common.enums.DeviceStatus;
import app.common.enums.RentStatus;
import app.entity.Device;
import app.entity.OpLog;
import app.entity.RentRecord;
import app.entity.User;
import app.mapper.DeviceMapper;
import app.mapper.OpLogMapper;
import app.mapper.RentRecordMapper;
import app.mapper.UserMapper;
import app.model.dto.rent.*;
import app.model.vo.RentRecordVO;
import app.service.MailService;
import app.service.RentService;
import app.task.OverdueCheckTask;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class RentServiceImpl implements RentService {

    @Autowired private RentRecordMapper rentRecordMapper;
    @Autowired private DeviceMapper deviceMapper;
    @Autowired private UserMapper userMapper;
    @Autowired private OpLogMapper opLogMapper;
    @Autowired private OverdueCheckTask overdueCheckTask;
    @Autowired private MailService mailService;

    private void logBusiness(Long userId, String action) {
        User u = userMapper.selectById(userId);
        if (u != null) {
            OpLog log = new OpLog();
            log.setOperator(u.getUsername() + " (" + u.getRole() + ")");
            log.setAction(action);
            opLogMapper.insert(log);
        }
    }

    private String getUserEmail(Long userId) {
        User u = userMapper.selectById(userId);
        if (u == null) return null;
        return u.getEmail();
    }

    private String getUserName(Long userId) {
        User u = userMapper.selectById(userId);
        if (u == null) return "未知用户";
        return u.getRealName() != null && !u.getRealName().isEmpty() ? u.getRealName() : u.getUsername();
    }

    private boolean checkTimeSlotConflict(Long deviceId, Long excludeRecordId, LocalDateTime targetStart, LocalDateTime targetEnd) {
        List<RentStatus> occupyStatuses = Arrays.asList(
                RentStatus.PENDING_OWNER, RentStatus.PENDING_ASSET_APPROVE,
                RentStatus.WAITING_START, RentStatus.RENTING, RentStatus.OVERDUE
        );
        QueryWrapper<RentRecord> qw = new QueryWrapper<>();
        qw.eq("device_id", deviceId)
                .in("status", occupyStatuses)
                .le("rent_time", targetEnd)
                .apply("IFNULL(renew_end_time, expected_return_time) >= {0}", targetStart);

        if (excludeRecordId != null) qw.ne("id", excludeRecordId);
        Long count = rentRecordMapper.selectCount(qw);
        return count != null && count > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> applyBorrow(BorrowApplyDTO dto, Long userId) {
        Device device = deviceMapper.selectById(dto.getDeviceId());
        if (device == null) return Result.error("设备不存在！");
        if (userId.equals(device.getOwnerId())) return Result.error("无法借用自己的资产。");

        double minLimit = device.getMinRent() != null ? device.getMinRent() : 0.0;
        if (dto.getFundFee() < minLimit) return Result.error("出价失败：该设备起租底价为 " + minLimit + " 元！");

        if (device.getStatus() != DeviceStatus.NORMAL) {
            return Result.error("借用失败：该设备当前处于【" + device.getStatus().getDesc() + "】状态，暂不可借！");
        }

        try {
            java.time.LocalDate today = java.time.LocalDate.now();
            java.time.LocalDate start = java.time.LocalDate.parse(dto.getStartDate());
            java.time.LocalDate end = java.time.LocalDate.parse(dto.getEndDate());
            if (start.isBefore(today)) return Result.error("起始日期不能早于今天");
            if (!start.isBefore(end)) return Result.error("结束日期必须晚于起始日期");

            if (checkTimeSlotConflict(device.getId(), null, start.atTime(0, 0, 0), end.atTime(23, 59, 59))) {
                return Result.error("档期冲突：该时间段已被其他老师的申请或预约抢占，请修改日期！");
            }

            RentRecord record = new RentRecord();
            record.setUserId(userId);
            record.setProviderId(device.getOwnerId());
            record.setDeviceId(device.getId());
            record.setDeviceName(device.getName());
            record.setProjectId(dto.getProjectId());
            record.setFundFee(dto.getFundFee());
            record.setRentTime(start.atTime(0, 0, 0));
            record.setExpectedReturnTime(end.atTime(23, 59, 59));
            record.setStatus(RentStatus.PENDING_OWNER);
            record.setApplyReason(dto.getReason());
            record.setAuditRemark("");

            rentRecordMapper.insert(record);

            // 插入记录后强制更新设备表以触发乐观锁校验
            if (deviceMapper.updateById(device) == 0) {
                throw new RuntimeException("手慢了！该设备的档期刚刚被其他人抢占，请刷新重试！");
            }

            logBusiness(userId, "发起共享借用: " + device.getName());
            
            String providerEmail = getUserEmail(device.getOwnerId());
            String borrowerName = getUserName(userId);
            if (providerEmail != null && !providerEmail.isEmpty()) {
                mailService.sendBorrowRequestNotification(
                    providerEmail,
                    device.getName(),
                    borrowerName,
                    dto.getStartDate(),
                    dto.getEndDate(),
                    dto.getReason()
                );
            }
            
            return Result.success("请求已发送！");
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("日期格式错误");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> approveShare(AuditDTO dto, Long providerId) {
        RentRecord record = rentRecordMapper.selectById(dto.getRecordId());
        if (record == null || !record.getProviderId().equals(providerId)) return Result.error("越权操作");

        RentStatus targetStatus = dto.getIsAgree() ? RentStatus.PENDING_ASSET_APPROVE : RentStatus.REJECTED;
        if (!record.getStatus().canTransitionTo(targetStatus)) {
            return Result.error("当前状态不可执行该审批操作");
        }

        Device device = null;
        if (dto.getIsAgree()) {
            device = deviceMapper.selectById(record.getDeviceId());

            LocalDateTime effectiveEnd = record.getRenewEndTime() != null ?
                    record.getRenewEndTime() : record.getExpectedReturnTime();
            if (checkTimeSlotConflict(record.getDeviceId(), record.getId(), record.getRentTime(), effectiveEnd)) {
                return Result.error("审批失败：检测到档期冲突，在您处理期间该时段已被抢占！");
            }
        }

        record.setAuditRemark(dto.getRemark() != null && !dto.getRemark().trim().isEmpty() ? dto.getRemark() : "无留言");
        record.setStatus(targetStatus);
        rentRecordMapper.updateById(record);

        if (dto.getIsAgree()) {
            // 通过更新触发版本号比对（乐观锁）
            if (deviceMapper.updateById(device) == 0) {
                throw new RuntimeException("系统繁忙：处理期间发生并发修改，请重试！");
            }
            return Result.success("您已同意借出，已流转至资产处进行终审！");
        } else {
            logBusiness(providerId, "出借人驳回了借出请求: " + record.getDeviceName());
            
            String borrowerEmail = getUserEmail(record.getUserId());
            if (borrowerEmail != null && !borrowerEmail.isEmpty()) {
                mailService.sendBorrowRejectedNotification(
                    borrowerEmail,
                    record.getDeviceName(),
                    record.getAuditRemark()
                );
            }
            
            return Result.success("已婉拒该请求。");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> assetApproveShare(AuditDTO dto, Long adminId) {
        RentRecord record = rentRecordMapper.selectById(dto.getRecordId());
        if (record == null) return Result.error("单据不存在");

        LocalDateTime now = LocalDateTime.now();
        boolean isFutureStart = record.getRentTime().isAfter(now);

        RentStatus targetStatus;
        if (dto.getIsAgree()) {
            targetStatus = isFutureStart ? RentStatus.WAITING_START : RentStatus.RENTING;
        } else {
            targetStatus = RentStatus.ASSET_REJECTED;
        }

        if (!record.getStatus().canTransitionTo(targetStatus)) return Result.error("当前状态不可执行资产处审批操作");

        Device device = null;
        if (dto.getIsAgree()) {
            device = deviceMapper.selectById(record.getDeviceId());

            LocalDateTime effectiveEnd = record.getRenewEndTime() != null ?
                    record.getRenewEndTime() : record.getExpectedReturnTime();
            if (checkTimeSlotConflict(record.getDeviceId(), record.getId(), record.getRentTime(), effectiveEnd)) {
                return Result.error("终审失败：检测到严重的档期重叠，系统已自动拦截！");
            }
        }

        record.setAssetRemark(dto.getRemark() != null && !dto.getRemark().trim().isEmpty() ? dto.getRemark() : "无留言");
        record.setStatus(targetStatus);
        rentRecordMapper.updateById(record);

        if (dto.getIsAgree()) {
            User provider = userMapper.selectById(record.getProviderId());
            provider.setPoints((provider.getPoints() == null ? 0 : provider.getPoints()) + 50);
            userMapper.updateById(provider);

            if (!isFutureStart && device != null) {
                device.setStatus(DeviceStatus.RENTING);
            }

            // 写回数据库触发版本号校验
            if (device != null && deviceMapper.updateById(device) == 0) {
                throw new RuntimeException("系统繁忙：处理期间发生并发修改，请重试！");
            }

            logBusiness(adminId, "资产处终审通过了共享借用: " + record.getDeviceName());
            
            String borrowerEmail = getUserEmail(record.getUserId());
            if (borrowerEmail != null && !borrowerEmail.isEmpty()) {
                mailService.sendBorrowApprovedNotification(
                    borrowerEmail,
                    record.getDeviceName(),
                    isFutureStart
                );
            }
            
            return Result.success(isFutureStart ? "审批通过！单据已进入【待起租】状态" : "审批通过，设备已正式进入共享状态");

        } else {
            logBusiness(adminId, "资产处驳回了设备借用: " + record.getDeviceName());
            
            String borrowerEmail = getUserEmail(record.getUserId());
            if (borrowerEmail != null && !borrowerEmail.isEmpty()) {
                mailService.sendBorrowAssetRejectedNotification(
                    borrowerEmail,
                    record.getDeviceName(),
                    record.getAssetRemark()
                );
            }
            
            return Result.success("已驳回该单据");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> applyRenew(RenewApplyDTO dto, Long userId) {
        RentRecord record = rentRecordMapper.selectById(dto.getRecordId());
        if (record == null || !record.getUserId().equals(userId)) return Result.error("越权操作");

        if (record.getStatus() != RentStatus.RENTING && record.getStatus() != RentStatus.OVERDUE) {
            return Result.error("单据状态异常：当前状态（" + record.getStatus().getDesc() + "）不支持申请延期");
        }
        if (record.getRenewEndTime() != null) return Result.error("已有续借申请正在处理中，请勿重复提交");
        if (record.getRenewCount() != null && record.getRenewCount() >= 2) return Result.error("续借次数已达系统上限！");

        try {
            java.time.LocalDate today = java.time.LocalDate.now();
            java.time.LocalDate currentEnd = record.getExpectedReturnTime().toLocalDate();
            java.time.LocalDate newEnd = java.time.LocalDate.parse(dto.getEndDate());
            java.time.LocalDate minAllowed = today.isAfter(currentEnd) ? today : currentEnd;

            if (!newEnd.isAfter(minAllowed)) return Result.error("续借结束日期必须晚于 " + minAllowed.toString());

            Device device = deviceMapper.selectById(record.getDeviceId());

            LocalDateTime extendedStart = record.getExpectedReturnTime().plusSeconds(1);
            LocalDateTime extendedEnd = newEnd.atTime(23, 59, 59);
            if (checkTimeSlotConflict(record.getDeviceId(), record.getId(), extendedStart, extendedEnd)) {
                return Result.error("续借失败：在您期望延长的这段档期内，已有排队预约，请按时归还！");
            }

            record.setRenewEndTime(extendedEnd);
            record.setRenewReason(dto.getReason());
            rentRecordMapper.updateById(record);

            // 触发乐观锁校验
            if (deviceMapper.updateById(device) == 0) {
                throw new RuntimeException("手慢了！该设备的档期刚刚被其他人预约抢占，无法延期，请按时归还！");
            }

            String providerEmail = getUserEmail(record.getProviderId());
            if (providerEmail != null && !providerEmail.isEmpty()) {
                mailService.sendRenewRequestNotification(
                    providerEmail,
                    record.getDeviceName(),
                    dto.getEndDate(),
                    dto.getReason()
                );
            }
            
            return Result.success("续借申请已发送！");

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("日期格式错误");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> approveRenew(AuditDTO dto, Long providerId) {
        RentRecord record = rentRecordMapper.selectById(dto.getRecordId());
        if (record == null || !record.getProviderId().equals(providerId)) return Result.error("越权操作");
        if (record.getRenewEndTime() == null) return Result.error("未找到挂起的续借申请");

        String newEndDate = record.getRenewEndTime() != null 
            ? record.getRenewEndTime().format(java.time.format.DateTimeFormatter.ofPattern("yyyy年MM月dd日 HH:mm")) 
            : "";
            
        if (dto.getIsAgree()) {
            record.setExpectedReturnTime(record.getRenewEndTime());
            record.setRenewCount((record.getRenewCount() == null ? 0 : record.getRenewCount()) + 1);
            record.setAuditRemark((record.getAuditRemark() == null ? "" : record.getAuditRemark()) + "\n【系统】同意延期。" + (dto.getRemark() != null ? dto.getRemark() : ""));
        } else {
            record.setAuditRemark((record.getAuditRemark() == null ? "" : record.getAuditRemark()) + "\n【系统】拒绝延期。" + (dto.getRemark() != null ? dto.getRemark() : ""));
        }

        record.setRenewEndTime(null);
        record.setRenewReason("");
        rentRecordMapper.updateById(record);

        String borrowerEmail = getUserEmail(record.getUserId());
        if (borrowerEmail != null && !borrowerEmail.isEmpty()) {
            if (dto.getIsAgree()) {
                mailService.sendRenewApprovedNotification(
                    borrowerEmail,
                    record.getDeviceName(),
                    newEndDate
                );
            } else {
                mailService.sendRenewRejectedNotification(
                    borrowerEmail,
                    record.getDeviceName(),
                    dto.getRemark()
                );
            }
        }

        if (dto.getIsAgree()) {
            overdueCheckTask.checkOverdueRecords();
        }
        return Result.success("续借申请审批已提交");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> returnDevice(Long recordId, Long userId) {
        RentRecord record = rentRecordMapper.selectById(recordId);
        if(record == null || !record.getProviderId().equals(userId)) return Result.error("只能由出借方确认收回");
        if (!record.getStatus().canTransitionTo(RentStatus.RETURNED)) {
            return Result.error("当前记录状态不可执行归还操作");
        }

        record.setStatus(RentStatus.RETURNED);
        record.setReturnTime(LocalDateTime.now());
        record.setAuditRemark((record.getAuditRemark() == null ? "" : record.getAuditRemark()) + "\n【系统】设备确认收回。");
        record.setRenewEndTime(null);
        record.setRenewReason("");
        rentRecordMapper.updateById(record);

        Device device = deviceMapper.selectById(record.getDeviceId());
        if (device != null) {
            device.setStatus(app.common.enums.DeviceStatus.NORMAL);
            // 乐观锁保护
            if (deviceMapper.updateById(device) == 0) {
                return Result.error("归还失败，设备状态并发异常");
            }
        }

        logBusiness(userId, "确认收回了出借的设备: " + record.getDeviceName());
        
        String borrowerEmail = getUserEmail(record.getUserId());
        if (borrowerEmail != null && !borrowerEmail.isEmpty()) {
            mailService.sendReturnedNotification(borrowerEmail, record.getDeviceName());
        }
        
        return Result.success("已完成设备收回确认！");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> reportLoss(Long recordId) {
        RentRecord record = rentRecordMapper.selectById(recordId);
        if (record == null) return Result.error("借用记录不存在");

        if (!record.getStatus().canTransitionTo(RentStatus.LOST)) {
            return Result.error("只能对借用中或逾期的设备申报遗失");
        }

        record.setStatus(RentStatus.LOST);
        record.setRenewEndTime(null);
        record.setRenewReason("");
        rentRecordMapper.updateById(record);

        Device device = deviceMapper.selectById(record.getDeviceId());
        if (device != null) {
            device.setStatus(DeviceStatus.LOST);
            // 乐观锁保护
            if (deviceMapper.updateById(device) == 0) {
                return Result.error("挂失同步失败，请重试");
            }
        }

        User borrower = userMapper.selectById(record.getUserId());
        if (borrower != null) {
            borrower.setPoints((borrower.getPoints() == null ? 0 : borrower.getPoints()) - 100);
            userMapper.updateById(borrower);
            
            String borrowerEmail = borrower.getEmail();
            if (borrowerEmail != null && !borrowerEmail.isEmpty()) {
                mailService.sendLossReportedNotification(
                    borrowerEmail,
                    record.getDeviceName(),
                    100
                );
            }
        }

        return Result.success("遗失申报成功，资产已冻结，已扣除借用人100信用积分！");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> reportDamage(ReturnDamageDTO dto, Long userId) {
        RentRecord record = rentRecordMapper.selectById(dto.getRecordId());
        if (record == null || !record.getProviderId().equals(userId)) return Result.error("只能由出借方在收回时申报损坏");

        if (!record.getStatus().canTransitionTo(RentStatus.DAMAGED)) {
            return Result.error("当前记录状态不可执行申报损坏操作");
        }

        record.setStatus(RentStatus.DAMAGED);
        record.setReturnTime(LocalDateTime.now());
        record.setAuditRemark((record.getAuditRemark() == null ? "" : record.getAuditRemark()) + "\n【收回异常】设备损坏：" + dto.getDamageRemark());
        record.setRenewEndTime(null);
        record.setRenewReason("");
        rentRecordMapper.updateById(record);

        Device device = deviceMapper.selectById(record.getDeviceId());
        if (device != null) {
            device.setStatus(DeviceStatus.PRIVATE);
            // 乐观锁保护
            if (deviceMapper.updateById(device) == 0) {
                return Result.error("损坏定损同步失败，请重试");
            }
        }

        logBusiness(userId, "确认收回设备，但上报了损坏定损: " + record.getDeviceName());

        User borrower = userMapper.selectById(record.getUserId());
        if (borrower != null && borrower.getEmail() != null) {
            mailService.sendDamageReportedNotification(borrower.getEmail(), record.getDeviceName(),
                    userMapper.selectById(userId).getUsername());
        }

        return Result.success("已申报设备损坏，流程已转交资产处定损结案！");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> handleCompensation(CompensationDTO dto) {
        RentRecord record = rentRecordMapper.selectById(dto.getRecordId());
        if (record == null) return Result.error("借用记录不存在");

        if (!record.getStatus().canTransitionTo(RentStatus.COMPENSATED)) {
            return Result.error("状态异常：该记录尚未申报遗失或损坏，无法进行赔偿处理");
        }

        Device device = deviceMapper.selectById(record.getDeviceId());
        if (device != null && device.getPrice() != null && dto.getAmount() > device.getPrice()) {
            return Result.error("风控拦截：赔偿金额 (¥" + dto.getAmount() + ") 不得高于设备原值 (¥" + device.getPrice() + ")");
        }

        User borrower = userMapper.selectById(record.getUserId());

        String pointLog = "";
        if (record.getStatus() == RentStatus.DAMAGED) {
            Integer deductPoints = dto.getDeductPoints();
            if (deductPoints != null && deductPoints > 0) {
                if (deductPoints > 80) {
                    return Result.error("损坏定损扣分不得超过80分！");
                }
                if (borrower != null) {
                    borrower.setPoints((borrower.getPoints() == null ? 0 : borrower.getPoints()) - deductPoints);
                    userMapper.updateById(borrower);
                    pointLog = "，核定扣除信用积分：" + deductPoints;
                }
            } else {
                pointLog = "，自然损耗免扣分";
            }
        }

        record.setStatus(RentStatus.COMPENSATED);
        record.setCompensationFee(dto.getAmount());
        record.setAssetRemark("【核定赔偿：¥" + dto.getAmount() + pointLog + "】\n附加意见：" + (dto.getRemark() != null ? dto.getRemark() : "无"));
        record.setReturnTime(LocalDateTime.now());
        rentRecordMapper.updateById(record);

        if (borrower != null && borrower.getEmail() != null) {
            int status = (dto.getDeductPoints() != null && dto.getDeductPoints() == 0) ? 0 : 1;
            mailService.sendCompensationResolvedNotification(borrower.getEmail(), record.getDeviceName(), status);
        }

        return Result.success("赔偿与定损处理完毕，案件已结案");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> cancelRenew(Long recordId, Long userId) {
        RentRecord record = rentRecordMapper.selectById(recordId);
        if (record == null || !record.getUserId().equals(userId)) return Result.error("越权操作");
        if (record.getRenewEndTime() == null) return Result.error("当前没有待审批的续借请求");

        record.setRenewEndTime(null);
        record.setRenewReason("");
        rentRecordMapper.updateById(record);

        User provider = userMapper.selectById(record.getProviderId());
        if (provider != null && provider.getEmail() != null) {
            mailService.sendApplicationWithdrawnNotification(provider.getEmail(), record.getDeviceName(),
                    userMapper.selectById(userId).getUsername(), "续借");
        }

        return Result.success("已成功撤回续借申请！");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> cancelBorrow(Long recordId, Long userId) {
        RentRecord record = rentRecordMapper.selectById(recordId);
        if (record == null || !record.getUserId().equals(userId)) return Result.error("越权操作");

        if (!record.getStatus().canTransitionTo(RentStatus.CANCELED)) {
            return Result.error("审批进度已推进，无法主动撤回请求");
        }

        record.setStatus(RentStatus.CANCELED);
        record.setApplyReason(record.getApplyReason() + " (已主动撤回)");
        rentRecordMapper.updateById(record);

        User provider = userMapper.selectById(record.getProviderId());
        if (provider != null && provider.getEmail() != null) {
            mailService.sendApplicationWithdrawnNotification(provider.getEmail(), record.getDeviceName(),
                    userMapper.selectById(userId).getUsername(), "借用");
        }

        return Result.success("借用请求已成功撤回！");
    }

    private RentRecordVO convertToVO(RentRecord record) {
        RentRecordVO vo = new RentRecordVO();
        BeanUtils.copyProperties(record, vo);

        if (record.getStatus() != null) {
            vo.setStatusDesc(record.getStatus().getDesc());
        }

        User borrower = userMapper.selectById(record.getUserId());
        if (borrower != null) {
            vo.setUsername(borrower.getRealName() != null && !borrower.getRealName().isEmpty()
                    ? borrower.getRealName() : borrower.getUsername());
            vo.setBorrowerPoints(borrower.getPoints() != null ? borrower.getPoints() : 0);
        }

        User provider = userMapper.selectById(record.getProviderId());
        if (provider != null) {
            vo.setProviderName(provider.getRealName() != null && !provider.getRealName().isEmpty()
                    ? provider.getRealName() : provider.getUsername());
        }

        return vo;
    }

    @Override
    public List<RentRecordVO> getActiveRecords() {
        List<RentRecord> list = rentRecordMapper.selectList(new QueryWrapper<RentRecord>()
                .orderByDesc("create_time"));
        return list.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public List<RentRecordVO> getAllPending() {
        List<RentRecord> list = rentRecordMapper.selectList(new QueryWrapper<RentRecord>()
                .eq("status", RentStatus.PENDING_ASSET_APPROVE)
                .orderByDesc("create_time"));
        return list.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public List<RentRecordVO> getMyApprovals(Long providerId) {
        List<RentRecord> list = rentRecordMapper.selectList(new QueryWrapper<RentRecord>()
                .eq("provider_id", providerId)
                .orderByDesc("create_time"));
        return list.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public List<RentRecordVO> getMyRecords(Long userId) {
        List<RentRecord> list = rentRecordMapper.selectList(new QueryWrapper<RentRecord>()
                .eq("user_id", userId)
                .orderByDesc("create_time"));
        return list.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public List<RentRecordVO> getDeviceRecords(Long deviceId) {
        List<RentRecord> list = rentRecordMapper.selectList(new QueryWrapper<RentRecord>()
                .eq("device_id", deviceId)
                .notIn("status", Arrays.asList(
                        RentStatus.REJECTED,
                        RentStatus.ASSET_REJECTED,
                        RentStatus.CANCELED
                ))
                .orderByDesc("rent_time"));

        return list.stream().map(this::convertToVO).collect(Collectors.toList());
    }
}