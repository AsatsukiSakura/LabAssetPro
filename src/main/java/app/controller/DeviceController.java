package app.controller;

import app.common.Constants;
import app.common.Result;
import app.model.dto.device.DeviceSaveDTO;
import app.model.dto.rent.CompensationDTO;
import app.model.vo.DeviceVO;
import app.service.DeviceService;
import app.service.RentService;
import app.utils.ExportUtils;
import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/device")
@CrossOrigin
public class DeviceController {

    @Autowired private DeviceService deviceService;
    @Autowired private RentService rentService;

    @GetMapping("/page")
    public Result<Page<DeviceVO>> findPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long ownerId,
            @RequestParam(required = false) Long excludeOwnerId) {
        return Result.success(deviceService.findDevicePage(pageNum, pageSize, keyword, ownerId, excludeOwnerId));
    }

    @GetMapping("/{id}")
    public Result<DeviceVO> getById(@PathVariable Long id) {
        DeviceVO vo = deviceService.getDeviceDetail(id);
        if (vo == null) {
            return Result.error(Result.NOT_FOUND, "设备不存在");
        }
        return Result.success(vo);
    }

    @PostMapping("/add")
    @SaCheckRole(Constants.ROLE_TEACHER)
    public Result<String> addDevice(@Validated @RequestBody DeviceSaveDTO dto) {
        return deviceService.addDevice(dto, StpUtil.getLoginIdAsLong());
    }

    @PostMapping("/update")
    @SaCheckRole(Constants.ROLE_TEACHER)
    public Result<String> updateDevice(@Validated @RequestBody DeviceSaveDTO dto) {
        return deviceService.updateDevice(dto, StpUtil.getLoginIdAsLong());
    }

    @PostMapping("/toggleShareable")
    @SaCheckRole(Constants.ROLE_TEACHER)
    public Result<String> toggleShareable(@RequestParam Long id) {
        return deviceService.toggleShareable(id, StpUtil.getLoginIdAsLong());
    }

    @PostMapping("/reportLoss/{id}")
    @SaCheckRole(value = {Constants.ROLE_TEACHER, Constants.ROLE_ASSET_ADMIN}, mode = SaMode.OR)
    public Result<String> reportLoss(@PathVariable Long id) {
        return rentService.reportLoss(id);
    }

    @PostMapping("/handleCompensation")
    @SaCheckRole(Constants.ROLE_ASSET_ADMIN)
    public Result<String> handleCompensation(@Validated @RequestBody CompensationDTO dto) {
        return rentService.handleCompensation(dto);
    }

    @GetMapping("/export/all")
    @SaCheckRole(Constants.ROLE_ASSET_ADMIN) // 仅限资产处主任可用
    public ResponseEntity<byte[]> exportAllDevices() {
        // 利用现有的 findDevicePage 接口获取全量数据
        List<DeviceVO> list = deviceService.findDevicePage(1, 99999, null, null, null).getRecords();
        // 极简一行返回
        return ExportUtils.exportExcel(list, DeviceVO.class, "全校科研仪器资产底账");
    }

    @GetMapping("/export/my")
    @SaCheckRole(Constants.ROLE_TEACHER)
    public ResponseEntity<byte[]> exportMyDevices() {
        Long userId = StpUtil.getLoginIdAsLong();
        List<DeviceVO> list = deviceService.findDevicePage(1, 99999, null, userId, null).getRecords();
        return ExportUtils.exportExcel(list, DeviceVO.class, "我的科研资产底账");
    }

}