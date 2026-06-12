package app.service;

import app.common.Result;
import app.model.dto.rent.*;
import app.model.vo.RentRecordVO;

import java.util.List;

public interface RentService {
    Result<String> applyBorrow(BorrowApplyDTO dto, Long userId);

    Result<String> approveShare(AuditDTO dto, Long providerId);

    Result<String> assetApproveShare(AuditDTO dto, Long adminId);

    Result<String> applyRenew(RenewApplyDTO dto, Long userId);

    Result<String> approveRenew(AuditDTO dto, Long providerId);

    Result<String> returnDevice(Long recordId, Long userId);

    Result<String> reportLoss(Long recordId);

    Result<String> handleCompensation(CompensationDTO dto);

    Result<String> cancelRenew(Long recordId, Long userId);

    Result<String> cancelBorrow(Long recordId, Long userId);

    // 1. 获取全校正在流转中的资产台账
    List<RentRecordVO> getActiveRecords();

    // 2. 获取所有等待资产处终审的单据列表
    List<RentRecordVO> getAllPending();

    // 3. 获取当前教师作为“出借方”收到的审批和出借流转单
    List<RentRecordVO> getMyApprovals(Long providerId);

    // 4. 获取当前教师作为“借入方”的设备借入流水
    List<RentRecordVO> getMyRecords(Long userId);

    // 5. 根据设备ID查询该设备的全部历史流转记录
    List<RentRecordVO> getDeviceRecords(Long deviceId);

    // 在接口中追加方法：
    Result<String> reportDamage(ReturnDamageDTO dto, Long userId);
}