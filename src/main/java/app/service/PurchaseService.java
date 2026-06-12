package app.service;

import app.common.Result;
import app.model.dto.purchase.PurchaseApplyDTO;
import app.model.dto.purchase.PurchaseArrivalDTO;
import app.model.vo.PurchaseApplyVO;

import java.util.List;

public interface PurchaseService {
    Result<String> applyPurchase(PurchaseApplyDTO dto, Long userId);

    Result<String> approvePurchase(Long recordId, String adminRemark, Long adminId);

    Result<String> rejectPurchase(Long recordId, String adminRemark, Long adminId);

    Result<String> confirmArrival(PurchaseArrivalDTO dto, Long userId);

    // 1. 教师获取自己的申购记录
    List<PurchaseApplyVO> getMyPurchases(Long userId);

    // 2. 资产处获取待审批的申购单
    List<PurchaseApplyVO> getPendingPurchases();

    // 3. 资产处获取已获批/已入库的资产台账
    List<PurchaseApplyVO> getActivePurchases();
}