package app.service.impl;

import app.common.Result;
import app.common.enums.DeviceStatus;
import app.common.enums.PurchaseStatus;
import app.entity.Device;
import app.entity.OpLog;
import app.entity.PurchaseApply;
import app.entity.User;
import app.mapper.DeviceMapper;
import app.mapper.OpLogMapper;
import app.mapper.PurchaseApplyMapper;
import app.mapper.UserMapper;
import app.model.dto.purchase.PurchaseApplyDTO;
import app.model.dto.purchase.PurchaseArrivalDTO;
import app.service.PurchaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.model.vo.PurchaseApplyVO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.beans.BeanUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class PurchaseServiceImpl implements PurchaseService {

    @Autowired private PurchaseApplyMapper purchaseApplyMapper;
    @Autowired private DeviceMapper deviceMapper;
    @Autowired private UserMapper userMapper;
    @Autowired private OpLogMapper opLogMapper;

    private void logBusiness(Long userId, String action) {
        User u = userMapper.selectById(userId);
        if (u != null) {
            OpLog log = new OpLog();
            log.setOperator(u.getUsername() + " (" + u.getRole() + ")");
            log.setAction(action);
            opLogMapper.insert(log);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> applyPurchase(PurchaseApplyDTO dto, Long userId) {
        PurchaseApply apply = new PurchaseApply();
        apply.setUserId(userId);
        apply.setDeviceName(dto.getDeviceName());
        apply.setPrice(dto.getPrice());
        apply.setProjectId(dto.getProjectId());
        apply.setApplyReason(dto.getRemark());
        apply.setAuditRemark("");

        apply.setStatus(PurchaseStatus.PENDING_AUDIT);
        purchaseApplyMapper.insert(apply);

        logBusiness(userId, "发起了新仪器的经费申购单: " + dto.getDeviceName());
        return Result.success("申购单已提交，等待资产处审批。");
    }

    @Override
    public Result<String> approvePurchase(Long recordId, String adminRemark, Long adminId) {
        PurchaseApply apply = purchaseApplyMapper.selectById(recordId);
        if (apply == null) return Result.error("单据不存在");

        // 状态机：让 Enum 判断当前状态能否流转到指定状态
        if (!apply.getStatus().canTransitionTo(PurchaseStatus.APPROVED)) {
            return Result.error("单据状态异常：当前状态无法执行审批通过操作");
        }

        apply.setStatus(PurchaseStatus.APPROVED);
        apply.setAuditRemark(adminRemark != null && !adminRemark.trim().isEmpty() ? adminRemark : "准予通过");
        purchaseApplyMapper.updateById(apply);

        logBusiness(adminId, "通过了经费申购单: " + apply.getDeviceName());
        return Result.success("已批准该申购备案！");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> rejectPurchase(Long recordId, String adminRemark, Long adminId) {
        PurchaseApply apply = purchaseApplyMapper.selectById(recordId);
        if (apply == null) return Result.error("单据不存在");

        if (!apply.getStatus().canTransitionTo(PurchaseStatus.REJECTED)) {
            return Result.error("单据状态异常：当前状态无法执行审批驳回操作");
        }

        apply.setStatus(PurchaseStatus.REJECTED);
        apply.setAuditRemark(adminRemark != null && !adminRemark.trim().isEmpty() ? adminRemark : "理由不详");
        purchaseApplyMapper.updateById(apply);

        logBusiness(adminId, "驳回了经费申购单: " + apply.getDeviceName());
        return Result.success("已驳回申购。");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> confirmArrival(PurchaseArrivalDTO dto, Long userId) {
        PurchaseApply apply = purchaseApplyMapper.selectById(dto.getId());
        if (apply == null) return Result.error("单据不存在");

        // 权限校验
        if (!apply.getUserId().equals(userId)) return Result.error("越权操作：只能由申购人确认到货");

        if (!apply.getStatus().canTransitionTo(PurchaseStatus.ARRIVED)) {
            return Result.error("当前状态无法确认到货，请确认单据是否已获批");
        }

        User owner = userMapper.selectById(userId);

        Device newDevice = new Device();
        newDevice.setQrCode(dto.getQrCode());
        newDevice.setOwnerId(apply.getUserId());
        newDevice.setOwnerName(owner.getRealName() != null ? owner.getRealName() : owner.getUsername());
        newDevice.setLocation(dto.getLocation());
        newDevice.setName(dto.getNewName());
        newDevice.setModel(dto.getModel());
        newDevice.setPrice(apply.getPrice());

        newDevice.setStatus(DeviceStatus.PRIVATE);
        // 显式初始化租金为 0，避免数据库 NULL 导致后续 NPE
        newDevice.setDailyRent(0.0);
        newDevice.setMinRent(0.0);

        if (dto.getImageUrl() != null && !dto.getImageUrl().trim().isEmpty()) {
            newDevice.setImageUrl(dto.getImageUrl());
        }
        deviceMapper.insert(newDevice);

        apply.setStatus(PurchaseStatus.ARRIVED);
        apply.setAuditRemark((apply.getAuditRemark() == null ? "" : apply.getAuditRemark()) + "\n【系统】已验收建档入库。");
        purchaseApplyMapper.updateById(apply);

        logBusiness(userId, "验收了新购资产并建档入库: " + dto.getNewName());
        return Result.success("到货验收成功，资产已建档入库！");
    }

    private PurchaseApplyVO convertToVO(PurchaseApply apply) {
        PurchaseApplyVO vo = new PurchaseApplyVO();
        BeanUtils.copyProperties(apply, vo);

        if (apply.getStatus() != null) {
            vo.setStatusDesc(apply.getStatus().getDesc());
        }
        vo.setApplyTime(apply.getCreateTime());

        // 补全申购人姓名和信用分
        User user = userMapper.selectById(apply.getUserId());
        if (user != null) {
            vo.setUsername(user.getRealName() != null ? user.getRealName() : user.getUsername());
            vo.setUserPoints(user.getPoints() != null ? user.getPoints() : 0);
        }
        return vo;
    }

    @Override
    public List<PurchaseApplyVO> getMyPurchases(Long userId) {
        List<PurchaseApply> list = purchaseApplyMapper.selectList(new QueryWrapper<PurchaseApply>()
                .eq("user_id", userId)
                .orderByDesc("create_time"));
        return list.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public List<PurchaseApplyVO> getPendingPurchases() {
        // 精准筛选：经费申购待批状态
        List<PurchaseApply> list = purchaseApplyMapper.selectList(new QueryWrapper<PurchaseApply>()
                .eq("status", PurchaseStatus.PENDING_AUDIT)
                .orderByDesc("create_time"));
        return list.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public List<PurchaseApplyVO> getActivePurchases() {
        // 筛选：只要不是“待审批”状态的，都算作流转中或已完成的台账
        List<PurchaseApply> list = purchaseApplyMapper.selectList(new QueryWrapper<PurchaseApply>()
                .ne("status", PurchaseStatus.PENDING_AUDIT)
                .orderByDesc("create_time"));
        return list.stream().map(this::convertToVO).collect(Collectors.toList());
    }
}