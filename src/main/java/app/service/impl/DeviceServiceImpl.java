package app.service.impl;

import app.common.Result;
import app.common.enums.DeviceStatus;
import app.entity.Device;
import app.entity.User;
import app.mapper.DeviceMapper;
import app.mapper.UserMapper;
import app.model.dto.device.DeviceSaveDTO;
import app.model.vo.DeviceVO;
import app.service.DeviceService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DeviceServiceImpl implements DeviceService {

    @Autowired
    private DeviceMapper deviceMapper;
    @Autowired
    private UserMapper userMapper;

    @Override
    public Page<DeviceVO> findDevicePage(Integer pageNum, Integer pageSize, String keyword, Long ownerId, Long excludeOwnerId) {
        Page<Device> pageParam = new Page<>(pageNum, pageSize);
        QueryWrapper<Device> queryWrapper = new QueryWrapper<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            queryWrapper.and(w -> w.like("name", keyword).or().like("model", keyword));
        }

        if (ownerId != null) {
            queryWrapper.eq("owner_id", ownerId);
        } else {
            queryWrapper.in("status", Arrays.asList(DeviceStatus.NORMAL, DeviceStatus.RENTING));
            if (excludeOwnerId != null) {
                queryWrapper.ne("owner_id", excludeOwnerId);
            }
        }
        queryWrapper.orderByDesc("create_time");
        Page<Device> devicePage = deviceMapper.selectPage(pageParam, queryWrapper);
        Page<DeviceVO> voPage = new Page<>(devicePage.getCurrent(), devicePage.getSize(), devicePage.getTotal());

        List<DeviceVO> voList = devicePage.getRecords().stream().map(device -> {
            DeviceVO vo = new DeviceVO();
            BeanUtils.copyProperties(device, vo);
            if (device.getStatus() != null) {
                vo.setStatusDesc(device.getStatus().getDesc());
            }
            return vo;
        }).collect(Collectors.toList());

        voPage.setRecords(voList);
        return voPage;
    }

    @Override
    public DeviceVO getDeviceDetail(Long id) {
        Device device = deviceMapper.selectById(id);
        if (device == null) return null;

        DeviceVO vo = new DeviceVO();
        BeanUtils.copyProperties(device, vo);
        if (device.getStatus() != null) {
            vo.setStatusDesc(device.getStatus().getDesc());
        }

        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> addDevice(DeviceSaveDTO dto, Long userId) {
        User owner = userMapper.selectById(userId);
        if (owner == null) return Result.error("用户状态异常");

        Device device = new Device();
        BeanUtils.copyProperties(dto, device);

        device.setOwnerId(userId);
        device.setOwnerName(owner.getRealName() != null && !owner.getRealName().isEmpty() ? owner.getRealName() : owner.getUsername());
        device.setStatus(DeviceStatus.PRIVATE);

        deviceMapper.insert(device);
        return Result.success("设备录入成功");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> updateDevice(DeviceSaveDTO dto, Long userId) {
        if (dto.getId() == null) return Result.error("设备ID不能为空");
        Device device = deviceMapper.selectById(dto.getId());
        if (device == null) return Result.error("设备不存在");

        if (!device.getOwnerId().equals(userId)) {
            return Result.error("越权操作：只能修改本人的设备");
        }

        if (device.getStatus() == DeviceStatus.RENTING || device.getStatus() == DeviceStatus.LOST) {
            return Result.error("风控拦截：该设备当前处于【" + device.getStatus().getDesc() + "】状态，严禁修改核心属性！");
        }

        device.setName(dto.getName());
        device.setModel(dto.getModel());
        device.setLocation(dto.getLocation());
        device.setQrCode(dto.getQrCode());
        device.setPrice(dto.getPrice());
        device.setDescription(dto.getDescription());
        device.setImageUrl(dto.getImageUrl());
        device.setDailyRent(dto.getDailyRent());
        device.setMinRent(dto.getMinRent());

        // 乐观锁保护：返回 0 表示被他人并发修改
        if (deviceMapper.updateById(device) == 0) {
            return Result.error("系统提示：该设备信息刚刚被其他人或系统任务更新，为了防止数据覆盖，请刷新页面后重试。");
        }

        return Result.success("设备更新成功");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> toggleShareable(Long id, Long userId) {
        Device device = deviceMapper.selectById(id);
        if (device == null) return Result.error("设备不存在");

        if (!device.getOwnerId().equals(userId)) {
            return Result.error("越权操作：只能修改本人的设备");
        }

        if (device.getStatus() == DeviceStatus.RENTING || device.getStatus() == DeviceStatus.LOST) {
            return Result.error("风控拦截：设备当前处于【" + device.getStatus().getDesc() + "】，无法更改外借状态！");
        }

        if (device.getStatus() == DeviceStatus.NORMAL) {
            device.setStatus(DeviceStatus.PRIVATE);
        } else {
            device.setStatus(DeviceStatus.NORMAL);
        }

        // 乐观锁保护
        if (deviceMapper.updateById(device) == 0) {
            return Result.error("状态切换失败，数据已过期请刷新");
        }

        return Result.success(device.getStatus() == DeviceStatus.NORMAL ? "已开启设备共享" : "已关闭设备共享");
    }
}