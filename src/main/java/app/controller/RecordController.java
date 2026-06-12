package app.controller;

import app.common.Constants;
import app.common.Result;
import app.model.dto.rent.*;
import app.model.vo.RentRecordVO;
import app.service.RentService;
import app.utils.ExportUtils;
import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/record")
@CrossOrigin
public class RecordController {

    @Autowired private RentService rentService;

    @GetMapping("/device/{deviceId}")
    public Result<List<RentRecordVO>> getDeviceRecords(@PathVariable Long deviceId) {
        return Result.success(rentService.getDeviceRecords(deviceId));
    }

    // --- 查询接口 (全部改返 VO) ---
    @GetMapping("/my")
    public Result<List<RentRecordVO>> getMyRecords() {
        return Result.success(rentService.getMyRecords(StpUtil.getLoginIdAsLong()));
    }

    @GetMapping("/myApprovals")
    @SaCheckRole(Constants.ROLE_TEACHER)
    public Result<List<RentRecordVO>> getMyApprovals() {
        return Result.success(rentService.getMyApprovals(StpUtil.getLoginIdAsLong()));
    }

    @GetMapping("/pending")
    @SaCheckRole(Constants.ROLE_ASSET_ADMIN)
    public Result<List<RentRecordVO>> getAllPending() {
        return Result.success(rentService.getAllPending());
    }

    @GetMapping("/active")
    @SaCheckRole(Constants.ROLE_ASSET_ADMIN)
    public Result<List<RentRecordVO>> getActiveRecords() {
        return Result.success(rentService.getActiveRecords());
    }

    // --- 业务操作接口 (全部接入 DTO 校验) ---
    @PostMapping("/borrow")
    @SaCheckRole(Constants.ROLE_TEACHER)
    public Result<String> borrow(@Validated @RequestBody BorrowApplyDTO dto) {
        return rentService.applyBorrow(dto, StpUtil.getLoginIdAsLong());
    }

    @PostMapping("/applyRenew")
    @SaCheckRole(Constants.ROLE_TEACHER)
    public Result<String> applyRenew(@Validated @RequestBody RenewApplyDTO dto) {
        return rentService.applyRenew(dto, StpUtil.getLoginIdAsLong());
    }

    @PostMapping("/approveShare")
    @SaCheckRole(Constants.ROLE_TEACHER)
    public Result<String> approveShare(@Validated @RequestBody AuditDTO dto) {
        return rentService.approveShare(dto, StpUtil.getLoginIdAsLong());
    }

    @PostMapping("/assetApprove")
    @SaCheckRole(Constants.ROLE_ASSET_ADMIN)
    public Result<String> assetApprove(@Validated @RequestBody AuditDTO dto) {
        return rentService.assetApproveShare(dto, StpUtil.getLoginIdAsLong());
    }

    @PostMapping("/approveRenew")
    @SaCheckRole(Constants.ROLE_TEACHER)
    public Result<String> approveRenew(@Validated @RequestBody AuditDTO dto) {
        return rentService.approveRenew(dto, StpUtil.getLoginIdAsLong());
    }

    @PostMapping("/returnDevice")
    @SaCheckRole(Constants.ROLE_TEACHER)
    public Result<String> returnDevice(@Validated @RequestBody RecordIdDTO dto) {
        return rentService.returnDevice(dto.getRecordId(), StpUtil.getLoginIdAsLong());
    }

    @PostMapping("/reportDamage")
    @SaCheckRole(Constants.ROLE_TEACHER)
    public Result<String> reportDamage(@Validated @RequestBody ReturnDamageDTO dto) {
        return rentService.reportDamage(dto, StpUtil.getLoginIdAsLong());
    }

    @PostMapping("/cancelBorrow")
    @SaCheckRole(Constants.ROLE_TEACHER)
    public Result<String> cancelBorrow(@Validated @RequestBody RecordIdDTO dto) {
        return rentService.cancelBorrow(dto.getRecordId(), StpUtil.getLoginIdAsLong());
    }

    @PostMapping("/cancelRenew")
    @SaCheckRole(Constants.ROLE_TEACHER)
    public Result<String> cancelRenew(@Validated @RequestBody RecordIdDTO dto) {
        return rentService.cancelRenew(dto.getRecordId(), StpUtil.getLoginIdAsLong());
    }

    @GetMapping("/export/myApprovals")
    @SaCheckRole(Constants.ROLE_TEACHER)
    public ResponseEntity<byte[]> exportMyApprovals() {
        Long providerId = StpUtil.getLoginIdAsLong();
        List<RentRecordVO> list = rentService.getMyApprovals(providerId);
        return ExportUtils.exportExcel(list, RentRecordVO.class, "我的出借财务结算表");
    }

    @GetMapping("/export/my")
    @SaCheckRole(Constants.ROLE_TEACHER)
    public ResponseEntity<byte[]> exportMyRecords() {
        Long userId = StpUtil.getLoginIdAsLong();
        List<RentRecordVO> list = rentService.getMyRecords(userId);
        return ExportUtils.exportExcel(list, RentRecordVO.class, "我的借入流转台账");
    }

    @GetMapping("/export/device/{deviceId}")
    @SaCheckLogin // 只要登录系统的人都可以查看和导出公开设备的流转记录
    public ResponseEntity<byte[]> exportDeviceRecords(@PathVariable Long deviceId) {
        List<RentRecordVO> list = rentService.getDeviceRecords(deviceId);
        return ExportUtils.exportExcel(list, RentRecordVO.class, "设备历史流转与排队记录");
    }

}