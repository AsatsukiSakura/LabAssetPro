package app.service;

import app.common.Result;
import app.model.dto.device.DeviceSaveDTO;
import app.model.vo.DeviceVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

public interface DeviceService {

    // 资产大厅与我的资产列表查询（返回安全脱敏的 VO 分页对象）
    Page<DeviceVO> findDevicePage(Integer pageNum, Integer pageSize, String keyword, Long ownerId, Long excludeOwnerId);

    // 获取设备详情
    DeviceVO getDeviceDetail(Long id);

    // 教师主动录入自有资产（接收参数校验过的 DTO）
    Result<String> addDevice(DeviceSaveDTO dto, Long userId);

    // 更新设备信息
    Result<String> updateDevice(DeviceSaveDTO dto, Long userId);

    // 切换是否允许外借的共享状态
    Result<String> toggleShareable(Long id, Long userId);
}