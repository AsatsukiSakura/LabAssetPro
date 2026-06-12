// src/main/java/app/task/OverdueCheckTask.java
package app.task;

import app.common.enums.DeviceStatus;
import app.common.enums.RentStatus;
import app.entity.Device;
import app.entity.RentRecord;
import app.entity.User;
import app.mapper.DeviceMapper;
import app.mapper.RentRecordMapper;
import app.mapper.UserMapper;
import app.service.MailService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

@Component
public class OverdueCheckTask {

    @Autowired private RentRecordMapper rentRecordMapper;
    @Autowired private DeviceMapper deviceMapper;
    @Autowired private UserMapper userMapper;
    @Autowired private MailService mailService;
    
    private static final DateTimeFormatter DATE_FORMATTER = 
        DateTimeFormatter.ofPattern("yyyy年MM月dd日 HH:mm");

    @Scheduled(cron = "0 0 2 * * ?")
    public void executeAllStatusChecks() {
        System.out.println("--- 触发任务：执行订单生命周期全景检测 ---");
        checkOverdueRecords();
        checkWaitingStartRecords();
    }

    @Transactional(rollbackFor = Exception.class)
    public void checkOverdueRecords() {
        List<RentRecord> activeList = rentRecordMapper.selectList(new QueryWrapper<RentRecord>()
                .in("status", Arrays.asList(RentStatus.RENTING, RentStatus.OVERDUE)));
        LocalDateTime now = LocalDateTime.now();

        for (RentRecord record : activeList) {
            if (now.isAfter(record.getExpectedReturnTime())) {
                if (record.getStatus() != RentStatus.OVERDUE) {
                    record.setStatus(RentStatus.OVERDUE);
                    rentRecordMapper.updateById(record);

                    User borrower = userMapper.selectById(record.getUserId());
                    if (borrower != null) {
                        borrower.setPoints((borrower.getPoints() == null ? 0 : borrower.getPoints()) - 20);
                        userMapper.updateById(borrower);
                        
                        String borrowerEmail = borrower.getEmail();
                        if (borrowerEmail != null && !borrowerEmail.isEmpty()) {
                            mailService.sendOverdueNotification(
                                borrowerEmail,
                                record.getDeviceName(),
                                record.getExpectedReturnTime().format(DATE_FORMATTER),
                                20
                            );
                        }
                    }
                }
            } else if (record.getStatus() == RentStatus.OVERDUE) {
                record.setStatus(RentStatus.RENTING);
                rentRecordMapper.updateById(record);

                User borrower = userMapper.selectById(record.getUserId());
                if (borrower != null) {
                    borrower.setPoints((borrower.getPoints() == null ? 0 : borrower.getPoints()) + 20);
                    userMapper.updateById(borrower);
                }
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void checkWaitingStartRecords() {
        List<RentRecord> waitingList = rentRecordMapper.selectList(new QueryWrapper<RentRecord>()
                .eq("status", RentStatus.WAITING_START));
        LocalDateTime now = LocalDateTime.now();

        for (RentRecord record : waitingList) {
            if (!now.isBefore(record.getRentTime())) {
                Device device = deviceMapper.selectById(record.getDeviceId());
                if (device != null && (device.getStatus() == DeviceStatus.NORMAL || device.getStatus() == DeviceStatus.PRIVATE)) {

                    record.setStatus(RentStatus.RENTING);
                    rentRecordMapper.updateById(record);

                    device.setStatus(DeviceStatus.RENTING);

                    // 添加乐观锁并发失败日志告警
                    if (deviceMapper.updateById(device) == 0) {
                        System.err.println("定时任务起租设备状态更新并发失败，设备ID: " + device.getId());
                    }
                    
                    User borrower = userMapper.selectById(record.getUserId());
                    if (borrower != null) {
                        String borrowerEmail = borrower.getEmail();
                        if (borrowerEmail != null && !borrowerEmail.isEmpty()) {
                            mailService.sendDeviceStartedNotification(
                                borrowerEmail,
                                record.getDeviceName(),
                                record.getRentTime().format(DATE_FORMATTER)
                            );
                        }
                    }
                }
            }
        }
    }
}