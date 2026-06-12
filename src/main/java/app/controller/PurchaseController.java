package app.controller;

import app.common.Constants;
import app.common.Result;
import app.model.dto.purchase.PurchaseApplyDTO;
import app.model.dto.purchase.PurchaseArrivalDTO;
import app.model.dto.rent.AuditDTO;
import app.model.vo.PurchaseApplyVO;
import app.service.PurchaseService;
import app.utils.ExportUtils;
import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/purchase")
@CrossOrigin
public class PurchaseController {

    @Autowired private PurchaseService purchaseService;

    @GetMapping("/my")
    public Result<List<PurchaseApplyVO>> getMyPurchases() {
        return Result.success(purchaseService.getMyPurchases(StpUtil.getLoginIdAsLong()));
    }

    @GetMapping("/pending")
    @SaCheckRole(Constants.ROLE_ASSET_ADMIN)
    public Result<List<PurchaseApplyVO>> getPending() {
        return Result.success(purchaseService.getPendingPurchases());
    }

    @GetMapping("/active")
    @SaCheckRole(Constants.ROLE_ASSET_ADMIN)
    public Result<List<PurchaseApplyVO>> getActive() {
        return Result.success(purchaseService.getActivePurchases());
    }

    @PostMapping("/applyPurchase")
    @SaCheckRole(Constants.ROLE_TEACHER)
    // 👈 @Validated 触发 DTO 内部的 @NotBlank 和 @Min 校验
    public Result<String> applyPurchase(@Validated @RequestBody PurchaseApplyDTO dto) {
        return purchaseService.applyPurchase(dto, StpUtil.getLoginIdAsLong());
    }

    @PostMapping("/doApprove")
    @SaCheckRole(Constants.ROLE_ASSET_ADMIN)
    public Result<String> doApprove(@Validated @RequestBody AuditDTO dto) {
        Long adminId = StpUtil.getLoginIdAsLong();
        return dto.getIsAgree() ?
                purchaseService.approvePurchase(dto.getRecordId(), dto.getRemark(), adminId) :
                purchaseService.rejectPurchase(dto.getRecordId(), dto.getRemark(), adminId);
    }

    @PostMapping("/confirmArrival")
    @SaCheckRole(Constants.ROLE_TEACHER)
    public Result<String> confirmArrival(@Validated @RequestBody PurchaseArrivalDTO dto) {
        return purchaseService.confirmArrival(dto, StpUtil.getLoginIdAsLong());
    }

    @GetMapping("/export/active")
    @SaCheckRole(Constants.ROLE_ASSET_ADMIN)
    public ResponseEntity<byte[]> exportActivePurchases() {
        List<PurchaseApplyVO> list = purchaseService.getActivePurchases();
        return ExportUtils.exportExcel(list, PurchaseApplyVO.class, "采购经费与入库台账");
    }

    @GetMapping("/export/my")
    @SaCheckRole(Constants.ROLE_TEACHER)
    public ResponseEntity<byte[]> exportMyPurchases() {
        Long userId = StpUtil.getLoginIdAsLong();
        List<PurchaseApplyVO> list = purchaseService.getMyPurchases(userId);
        return ExportUtils.exportExcel(list, PurchaseApplyVO.class, "我的仪器申购流水");
    }

}