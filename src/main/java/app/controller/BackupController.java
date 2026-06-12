package app.controller;

import app.common.Constants;
import app.common.Result;
import app.entity.User;
import app.mapper.UserMapper;
import app.service.BackupService;
import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.io.File;
import java.util.List;
import java.util.Map;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/sys/backup")
@CrossOrigin
public class BackupController {

    @Autowired private BackupService backupService;
    @Autowired private UserMapper userMapper;

    @GetMapping("/export")
    @SaCheckRole(Constants.ROLE_SYS_ADMIN) // 仅限运维人员
    public ResponseEntity<?> exportDatabase() {
        User op = userMapper.selectById(StpUtil.getLoginIdAsLong());
        Result<String> result = backupService.backupDatabase(op.getUsername());

        if (result.getCode() == 200) {
            File file = new File(result.getData());
            if (file.exists()) {
                Resource resource = new FileSystemResource(file);
                return ResponseEntity.ok()
                        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.getName() + "\"")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM)
                        .contentLength(file.length())
                        .body(resource);
            }
            return ResponseEntity.status(404).body(null);
        }
        return ResponseEntity.status(500)
                .header("Content-Type", "application/json;charset=UTF-8")
                .body("{\"code\":500,\"msg\":\"" + result.getMsg() + "\"}");
    }

    // ✨ 新增：获取服务器本地所有备份文件列表
    @GetMapping("/list")
    @SaCheckRole(Constants.ROLE_SYS_ADMIN)
    public Result<List<Map<String, Object>>> getBackupList() {
        return backupService.listLocalBackups();
    }

    // 基于服务器本地文件的灾难恢复接口
    @PostMapping("/restore")
    @SaCheckRole(Constants.ROLE_SYS_ADMIN)
    public Result<String> restoreLocalDatabase(@RequestParam("fileName") String fileName) {
        User op = userMapper.selectById(StpUtil.getLoginIdAsLong());
        return backupService.restoreDatabaseFromLocal(fileName, op.getUsername());
    }
}