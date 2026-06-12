package app.controller;

import app.common.Constants;
import app.common.Result;
import app.entity.OpLog;
import app.entity.User;
import app.model.dto.user.*;
import app.model.vo.UserVO;
import app.model.vo.OpLogVO;
import app.service.UserService;
import app.utils.ExportUtils;
import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import org.springframework.beans.BeanUtils;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/user")
@CrossOrigin
public class UserController {

    @Autowired private UserService userService;

    @PostMapping("/login")
    public Result login(@Validated @RequestBody UserLoginDTO dto) {
        return userService.login(dto);
    }

    @PostMapping("/sendResetCode")
    public Result sendResetCode(@Validated @RequestBody SendResetCodeDTO dto) {
        return userService.sendResetCode(dto.getUsername());
    }

    @PostMapping("/resetByEmail")
    public Result resetByEmail(@Validated @RequestBody PasswordResetDTO dto) {
        return userService.resetByEmail(dto);
    }

    @PostMapping("/updatePwd")
    public Result updatePwd(@Validated @RequestBody UserUpdatePasswordDTO dto) {
        return userService.updatePassword(StpUtil.getLoginIdAsLong(), dto);
    }

    @GetMapping("/list")
    @SaCheckRole(Constants.ROLE_SYS_ADMIN)
    public Result<List<UserVO>> getAllUsers() {
        return Result.success(userService.getAllUsers(StpUtil.getLoginIdAsLong()));
    }

    @GetMapping("/info")
    public Result<UserVO> getUserInfo(@RequestParam Long id) {
        if (id == null || id <= 0) return Result.error("无效的用户ID");
        return Result.success(userService.getUserInfo(id));
    }

    @PostMapping("/updateProfile")
    public Result<String> updateProfile(@Validated @RequestBody UserProfileDTO dto) {
        return userService.updateProfile(StpUtil.getLoginIdAsLong(), dto);
    }

    @GetMapping("/logs")
    @SaCheckRole(Constants.ROLE_SYS_ADMIN)
    public Result<List<OpLogVO>> getLogs() {
        List<OpLog> logs = userService.getRecentLogs();
        List<OpLogVO> voList = logs.stream().map(log -> {
            OpLogVO vo = new OpLogVO();
            BeanUtils.copyProperties(log, vo);
            return vo;
        }).collect(Collectors.toList());
        return Result.success(voList);
    }



    @PostMapping("/activate")
    public Result activate(@Validated @RequestBody UserActivateDTO dto) {
        // 首次登录激活时，用户必然已经使用初始密码（如123456）完成了登录，所以可以拿到当前 Token 对应的 userId
        Long userId = StpUtil.getLoginIdAsLong();

        // 调用 UserService 中保留的激活逻辑
        return userService.activateAccount(
                userId,
                dto.getNewPassword(),
                dto.getEmail(),
                dto.getRealName(),
                dto.getPhone()
        );
    }


    @PostMapping("/add")
    @SaCheckRole(Constants.ROLE_SYS_ADMIN) // 仅限超管操作
    public Result addSingleUser(@Validated @RequestBody AdminAddUserDTO dto) {
        // 1. 将 DTO 优雅转换为 Entity
        User user = new User();
        BeanUtils.copyProperties(dto, user);

        // 2. 获取当前操作人的账号名称 (用于操作日志)
        Long adminId = StpUtil.getLoginIdAsLong();
        UserVO admin = userService.getUserInfo(adminId);
        String operator = admin != null ? admin.getUsername() : "未知管理员";

        return userService.addSingleUser(user, operator);
    }

    @PostMapping("/toggleStatus")
    @SaCheckRole(Constants.ROLE_SYS_ADMIN)
    public Result toggleStatus(@RequestParam Long userId) {
        // 获取操作人
        Long adminId = StpUtil.getLoginIdAsLong();
        UserVO admin = userService.getUserInfo(adminId);
        String operator = admin != null ? admin.getUsername() : "未知管理员";

        return userService.toggleStatus(userId, operator);
    }

    @PostMapping("/resetPwd")
    @SaCheckRole(Constants.ROLE_SYS_ADMIN)
    public Result resetPassword(@RequestParam Long userId) {
        // 获取操作人
        Long adminId = StpUtil.getLoginIdAsLong();
        UserVO admin = userService.getUserInfo(adminId);
        String operator = admin != null ? admin.getUsername() : "未知管理员";

        return userService.resetPassword(userId, operator);
    }

    @GetMapping("/export/users")
    @SaCheckRole(Constants.ROLE_SYS_ADMIN) // 仅限超管可用
    public ResponseEntity<byte[]> exportUsers() {
        List<UserVO> list = userService.getAllUsers(StpUtil.getLoginIdAsLong());
        return ExportUtils.exportExcel(list, UserVO.class, "系统账号与权限清单");
    }

    @GetMapping("/export/logs")
    @SaCheckRole(Constants.ROLE_SYS_ADMIN) // 仅限系统超管可用
    public ResponseEntity<byte[]> exportLogs() {
        List<OpLog> list = userService.getAllLogs();
        // 转换为带有中文表头的 VO 对象
        List<OpLogVO> voList = list.stream().map(log -> {
            OpLogVO vo = new OpLogVO();
            BeanUtils.copyProperties(log, vo);
            return vo;
        }).collect(Collectors.toList());

        return ExportUtils.exportExcel(voList, OpLogVO.class, "系统操作日志");
    }
}