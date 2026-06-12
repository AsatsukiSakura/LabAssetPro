package app.service;

import app.common.Result;
import app.entity.OpLog;
import app.mapper.OpLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class BackupService {

    @Value("${system.backup.mysql-bin-path}")
    private String mysqlBinPath;

    @Value("${system.backup.db-name}")
    private String dbName;

    @Value("${spring.datasource.username}")
    private String dbUser;

    @Value("${spring.datasource.password}")
    private String dbPassword;

    @Autowired
    private OpLogMapper opLogMapper;

    private void logBusiness(String operator, String action) {
        OpLog log = new OpLog();
        log.setOperator(operator);
        log.setAction(action);
        opLogMapper.insert(log);
    }

    @Scheduled(cron = "0 0 2 * * ?")
    public void autoScheduledBackup() {
        System.out.println(">>> [系统定时任务] 开始执行每日自动备份...");
        Result<String> result = this.backupDatabase("SYSTEM_AUTO");
        if(result.getCode() == 200) {
            System.out.println(">>> [系统定时任务] 自动备份成功: " + result.getData());
        } else {
            System.err.println(">>> [系统定时任务] 自动备份失败: " + result.getMsg());
        }
    }

    // 执行备份
    public Result<String> backupDatabase(String operatorName) {
        try {
            String backupDirPath = System.getProperty("user.dir") + File.separator + "backups";
            File backupDir = new File(backupDirPath);
            if (!backupDir.exists()) backupDir.mkdirs();

            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String fileName = "backup_" + dbName + "_" + timestamp + ".sql";
            File backupFile = new File(backupDir, fileName);

            String command = mysqlBinPath + "mysqldump.exe";
            ProcessBuilder pb = new ProcessBuilder(
                    command,
                    "-u" + dbUser,
                    "-p" + dbPassword,
                    "--result-file=" + backupFile.getAbsolutePath(),
                    dbName
            );

            Process process = pb.start();
            int exitCode = process.waitFor();

            if (exitCode == 0) {
                logBusiness(operatorName, "手动触发了全库数据备份: " + fileName);
                Result<String> res = new Result<>();
                res.setCode(200);
                res.setData(backupFile.getAbsolutePath());
                return res;
            } else {
                return Result.error("mysqldump 执行失败，请检查 MySQL bin 路径配置");
            }
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("备份异常：" + e.getMessage());
        }
    }

    // 获取本地 backups 目录下的所有 .sql 备份文件
    public Result<List<Map<String, Object>>> listLocalBackups() {
        String backupDirPath = System.getProperty("user.dir") + File.separator + "backups";
        File backupDir = new File(backupDirPath);
        List<Map<String, Object>> resultList = new ArrayList<>();

        if (backupDir.exists() && backupDir.isDirectory()) {
            File[] files = backupDir.listFiles((dir, name) -> name.toLowerCase().endsWith(".sql"));
            if (files != null) {
                // 按文件最后修改时间倒序排列（最新的排在最上面）
                Arrays.sort(files, (f1, f2) -> Long.compare(f2.lastModified(), f1.lastModified()));

                for (File f : files) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("fileName", f.getName());
                    map.put("fileSize", f.length());
                    map.put("createTime", java.time.LocalDateTime.ofInstant(
                            java.time.Instant.ofEpochMilli(f.lastModified()),
                            java.time.ZoneId.systemDefault()
                    ));
                    resultList.add(map);
                }
            }
        }
        return Result.success(resultList);
    }

    // 从本地备份文件恢复数据库
    public Result<String> restoreDatabaseFromLocal(String fileName, String operatorName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            return Result.error("非法请求：备份文件名不能为空");
        }

        // 防止路径穿越攻击（禁止 .. / \ 等特殊字符）
        if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            return Result.error("安全风控拦截：检测到非法文件名，拒绝执行！");
        }

        try {
            String backupDirPath = System.getProperty("user.dir") + File.separator + "backups";
            File targetSqlFile = new File(backupDirPath, fileName);

            if (!targetSqlFile.exists()) {
                return Result.error("恢复失败：指定的备份文件在服务器上不存在");
            }

            String command = mysqlBinPath + "mysql.exe";
            ProcessBuilder pb = new ProcessBuilder(
                    command,
                    "-u" + dbUser,
                    "-p" + dbPassword,
                    dbName
            );

            // 直接将服务器本地的安全 SQL 文件作为输入重定向
            pb.redirectInput(targetSqlFile);
            Process process = pb.start();
            int exitCode = process.waitFor();

            if (exitCode == 0) {
                logBusiness(operatorName, "从本地安全备份点 [" + fileName + "] 执行了覆盖恢复");
                return Result.success("数据库已成功恢复至指定版本！");
            } else {
                return Result.error("恢复命令执行失败，请检查数据库环境配置");
            }
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("恢复异常：" + e.getMessage());
        }
    }
}