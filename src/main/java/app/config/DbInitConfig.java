package app.config;

import jakarta.annotation.PostConstruct;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Configuration
public class DbInitConfig {

    @Autowired private JdbcTemplate jdbcTemplate;

    @Value("${system.init-data.enable:false}")
    private boolean enableInit;

    @Value("${system.init-data.user-password:123456}")
    private String initUserPassword;

    @PostConstruct
    public void initDb() {

        // 1. 【增量字段同步区】（无论开关是否开启，都会尝试执行，且绝不删数据）

        try {
            System.out.println(">>> [系统启动] 正在检查并自动同步数据库增量字段...");
            jdbcTemplate.execute("ALTER TABLE `device` ADD COLUMN IF NOT EXISTS `version` INT DEFAULT 1 COMMENT '乐观锁版本号';");
            jdbcTemplate.execute("ALTER TABLE `user` ADD COLUMN IF NOT EXISTS `version` INT DEFAULT 1 COMMENT '乐观锁版本号';");
            jdbcTemplate.execute("ALTER TABLE `rent_record` ADD COLUMN IF NOT EXISTS `version` INT DEFAULT 1 COMMENT '乐观锁版本号';");
            jdbcTemplate.execute("ALTER TABLE `rent_record` ADD COLUMN IF NOT EXISTS `compensation_fee` DECIMAL(10,2) COMMENT '赔偿金额';");
            jdbcTemplate.execute("ALTER TABLE `purchase_apply` ADD COLUMN IF NOT EXISTS `version` INT DEFAULT 1 COMMENT '乐观锁版本号';");

            // ---- rent_record 索引 ----
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_rent_user_id ON `rent_record` (`user_id`);");
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_rent_provider_id ON `rent_record` (`provider_id`);");
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_rent_device_id ON `rent_record` (`device_id`);");
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_rent_status ON `rent_record` (`status`);");
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_rent_create_time ON `rent_record` (`create_time`);");

            // ---- device 索引 ----
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_device_owner_id ON `device` (`owner_id`);");
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_device_status ON `device` (`status`);");
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_device_name ON `device` (`name`(50));");

            // ---- purchase_apply 索引 ----
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_pur_user_id ON `purchase_apply` (`user_id`);");
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_pur_status ON `purchase_apply` (`status`);");

            // ---- user 索引 ----
            jdbcTemplate.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_user_username ON `user` (`username`);");
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_user_email ON `user` (`email`);");

            // ---- op_log 索引 ----
            jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_log_create_time ON `op_log` (`create_time`);");
        } catch (Exception e) {
            System.out.println(">>> [系统提示] 增量字段同步跳过或遇到警告: " + e.getMessage());
        }

        // 2. 【毁灭性清库与重建区】（受 application.yml 开关严格控制）
        if (!enableInit) {
            System.out.println(">>> [系统启动] 数据库初始化开关未开启 (enable=false)，保持现有数据结构不变，安全启动服务。");
            return;
        }

        System.out.println(">>> [系统初始化] ⚠️ 警告：检测到初始化开关开启 (enable=true)！开始执行全量清库并重建...");

        // 2.1 强制清空并彻底删除所有旧表
        jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 0;");
        jdbcTemplate.execute("DROP TABLE IF EXISTS `user`;");
        jdbcTemplate.execute("DROP TABLE IF EXISTS `device`;");
        jdbcTemplate.execute("DROP TABLE IF EXISTS `rent_record`;");
        jdbcTemplate.execute("DROP TABLE IF EXISTS `purchase_apply`;");
        jdbcTemplate.execute("DROP TABLE IF EXISTS `op_log`;");
        jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 1;");

        // 2.2 重新建立表结构
        jdbcTemplate.execute("CREATE TABLE `user` (" +
                "`id` BIGINT AUTO_INCREMENT PRIMARY KEY," +
                "`username` VARCHAR(50) NOT NULL UNIQUE," +
                "`password` VARCHAR(255) NOT NULL," +
                "`role` VARCHAR(50) NOT NULL," +
                "`real_name` VARCHAR(50)," +
                "`phone` VARCHAR(20)," +
                "`email` VARCHAR(100)," +
                "`qq` VARCHAR(50)," +
                "`notify_type` TINYINT DEFAULT 1," +
                "`points` INT DEFAULT 0," +
                "`status` TINYINT DEFAULT 1," +
                "`version` INT DEFAULT 1 COMMENT '乐观锁版本号'," +
                "`create_time` DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "`update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

        jdbcTemplate.execute("CREATE TABLE `device` (" +
                "`id` BIGINT AUTO_INCREMENT PRIMARY KEY," +
                "`qr_code` VARCHAR(255)," +
                "`owner_id` BIGINT NOT NULL," +
                "`owner_name` VARCHAR(100)," +
                "`location` VARCHAR(255)," +
                "`name` VARCHAR(100) NOT NULL," +
                "`model` VARCHAR(100)," +
                "`description` TEXT," +
                "`price` DECIMAL(12,2)," +
                "`status` VARCHAR(20) DEFAULT 'PRIVATE' COMMENT 'NORMAL-正常可用, PRIVATE-暂不借出, RENTING-借用中, LOST-已丢失'," +
                "`daily_rent` DECIMAL(10,2)," +
                "`min_rent` DECIMAL(10,2)," +
                "`image_url` VARCHAR(500)," +
                "`create_time` DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "`update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

        jdbcTemplate.execute("CREATE TABLE `rent_record` (" +
                "`id` BIGINT AUTO_INCREMENT PRIMARY KEY," +
                "`user_id` BIGINT NOT NULL," +
                "`provider_id` BIGINT NOT NULL," +
                "`device_id` BIGINT NOT NULL," +
                "`device_name` VARCHAR(100)," +
                "`project_id` VARCHAR(100)," +
                "`fund_fee` DECIMAL(10,2)," +
                "`compensation_fee` DECIMAL(10,2)," +
                "`renew_end_time` DATETIME," +
                "`renew_reason` TEXT," +
                "`apply_reason` TEXT," +
                "`audit_remark` TEXT," +
                "`asset_remark` TEXT," +
                "`compensation_remark` TEXT," +
                "`renew_count` INT DEFAULT 0," +
                "`rent_time` DATETIME," +
                "`expected_return_time` DATETIME," +
                "`return_time` DATETIME," +
                "`status` VARCHAR(50) NOT NULL," +
                "`version` INT DEFAULT 1 COMMENT '乐观锁版本号'," +
                "`create_time` DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "`update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

        jdbcTemplate.execute("CREATE TABLE `purchase_apply` (" +
                "`id` BIGINT AUTO_INCREMENT PRIMARY KEY," +
                "`user_id` BIGINT NOT NULL," +
                "`device_name` VARCHAR(100) NOT NULL," +
                "`price` DECIMAL(12,2)," +
                "`apply_reason` TEXT," +
                "`audit_remark` TEXT," +
                "`project_id` VARCHAR(100)," +
                "`status` VARCHAR(50) NOT NULL," +
                "`version` INT DEFAULT 1 COMMENT '乐观锁版本号'," +
                "`create_time` DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "`update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

        jdbcTemplate.execute("CREATE INDEX idx_device_status_time ON `rent_record` (`device_id`, `status`);");

        jdbcTemplate.execute("CREATE TABLE `op_log` (" +
                "`id` BIGINT AUTO_INCREMENT PRIMARY KEY," +
                "`operator` VARCHAR(100) NOT NULL," +
                "`action` TEXT NOT NULL," +
                "`create_time` DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "`update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

        // ---- 建表后统一建索引 ----
        jdbcTemplate.execute("CREATE INDEX idx_rent_user_id ON `rent_record` (`user_id`);");
        jdbcTemplate.execute("CREATE INDEX idx_rent_provider_id ON `rent_record` (`provider_id`);");
        jdbcTemplate.execute("CREATE INDEX idx_rent_device_id ON `rent_record` (`device_id`);");
        jdbcTemplate.execute("CREATE INDEX idx_rent_status ON `rent_record` (`status`);");
        jdbcTemplate.execute("CREATE INDEX idx_rent_create_time ON `rent_record` (`create_time`);");
        jdbcTemplate.execute("CREATE INDEX idx_device_owner_id ON `device` (`owner_id`);");
        jdbcTemplate.execute("CREATE INDEX idx_device_status ON `device` (`status`);");
        jdbcTemplate.execute("CREATE INDEX idx_device_name ON `device` (`name`(50));");
        jdbcTemplate.execute("CREATE INDEX idx_pur_user_id ON `purchase_apply` (`user_id`);");
        jdbcTemplate.execute("CREATE INDEX idx_pur_status ON `purchase_apply` (`status`);");
        jdbcTemplate.execute("CREATE UNIQUE INDEX idx_user_username ON `user` (`username`);");
        jdbcTemplate.execute("CREATE INDEX idx_user_email ON `user` (`email`);");
        jdbcTemplate.execute("CREATE INDEX idx_log_create_time ON `op_log` (`create_time`);");
        try {
            String hashedPwd = BCrypt.hashpw(initUserPassword, BCrypt.gensalt());
            ClassPathResource resource = new ClassPathResource("seed_data.sql");
            String sql = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            sql = sql.replace("{{BCRYPT_HASH}}", hashedPwd);

            // 按分号拆分，逐条执行
            for (String statement : sql.split(";")) {
                statement = statement.trim();
                if (!statement.isEmpty() && !statement.startsWith("--")) {
                    jdbcTemplate.execute(statement);
                }
            }

            System.out.println(">>> [系统初始化] 历史脏数据已全部物理清空！新版高标准表结构与测试数据集已成功就位！");
        } catch (IOException e) {
            System.err.println(">>> [系统错误] 无法读取种子数据文件 seed_data.sql: " + e.getMessage());
        }
    }
}
