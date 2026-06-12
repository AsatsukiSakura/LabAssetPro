-- ========================================================
-- 科研仪器协作与经费管理系统 - 测试种子数据
-- 由 DbInitConfig 在初始化时自动读取并执行
-- 密码占位符 {{BCRYPT_HASH}} 会在运行时被替换为实际 bcrypt 哈希值
-- ========================================================

-- ========================================================
-- 用户数据
-- ========================================================

-- 系统超级管理员 (id=1)
INSERT INTO `user` (`username`, `password`, `role`, `real_name`, `phone`, `email`, `notify_type`, `points`, `status`)
VALUES ('admin', '{{BCRYPT_HASH}}', 'SYS_ADMIN', '系统管理员', '13800000001', 'admin@university.edu.cn', 2, 0, 1);

-- 资产处管理员 (id=2)
INSERT INTO `user` (`username`, `password`, `role`, `real_name`, `phone`, `email`, `notify_type`, `points`, `status`)
VALUES ('asset', '{{BCRYPT_HASH}}', 'ASSET_ADMIN', '资产处处长', '13800000002', 'asset@university.edu.cn', 2, 0, 1);

-- 科研教师 (id=3 ~ id=7)
INSERT INTO `user` (`username`, `password`, `role`, `real_name`, `phone`, `email`, `notify_type`, `points`, `status`)
VALUES
('teacher1001', '{{BCRYPT_HASH}}', 'TEACHER', '赵老师', '13810001001', 'teacher1001@university.edu.cn', 2, 150, 1),
('teacher1002', '{{BCRYPT_HASH}}', 'TEACHER', '钱老师', '13810001002', 'teacher1002@university.edu.cn', 2, 150, 1),
('teacher1003', '{{BCRYPT_HASH}}', 'TEACHER', '孙老师', '13810001003', 'teacher1003@university.edu.cn', 2, 150, 1),
('teacher1004', '{{BCRYPT_HASH}}', 'TEACHER', '李老师', '13810001004', 'teacher1004@university.edu.cn', 2, 150, 1),
('teacher1005', '{{BCRYPT_HASH}}', 'TEACHER', '周老师', '13810001005', 'teacher1005@university.edu.cn', 2, 150, 1);

-- ========================================================
-- 设备数据 (共18台，分配给5位教师)
-- ========================================================

-- 赵老师 (owner_id=3): 4台设备
INSERT INTO `device` (`qr_code`, `owner_id`, `owner_name`, `location`, `name`, `model`, `description`, `price`, `status`, `daily_rent`, `min_rent`)
VALUES
('QR-3-0', 3, '赵老师', '理科大楼101', '高速离心机', 'MOD-2100', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 32000.00, 'NORMAL', 28.5, 57.0),
('QR-3-1', 3, '赵老师', '化学实验中心302', '分析天平', 'MOD-3700', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 8500.00, 'NORMAL', 15.0, 30.0),
('QR-3-2', 3, '赵老师', '生命科学楼205', 'PCR扩增仪', 'MOD-1500', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 28000.00, 'NORMAL', 35.0, 70.0),
('QR-3-3', 3, '赵老师', '医药综合楼401', '倒置显微镜', 'MOD-4800', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 45000.00, 'PRIVATE', 42.0, 84.0);

-- 钱老师 (owner_id=4): 3台设备
INSERT INTO `device` (`qr_code`, `owner_id`, `owner_name`, `location`, `name`, `model`, `description`, `price`, `status`, `daily_rent`, `min_rent`)
VALUES
('QR-4-0', 4, '钱老师', '化学实验中心302', '冷冻干燥机', 'MOD-3300', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 21000.00, 'NORMAL', 22.0, 44.0),
('QR-4-1', 4, '钱老师', '国家重点实验室501', '气相色谱仪', 'MOD-5600', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 38000.00, 'NORMAL', 38.5, 77.0),
('QR-4-2', 4, '钱老师', '理科大楼101', '恒温培养箱', 'MOD-1900', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 12000.00, 'NORMAL', 18.0, 36.0);

-- 孙老师 (owner_id=5): 3台设备
INSERT INTO `device` (`qr_code`, `owner_id`, `owner_name`, `location`, `name`, `model`, `description`, `price`, `status`, `daily_rent`, `min_rent`)
VALUES
('QR-5-0', 5, '孙老师', '生命科学楼205', '荧光分光光度计', 'MOD-4200', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 35000.00, 'NORMAL', 30.0, 60.0),
('QR-5-1', 5, '孙老师', '医药综合楼401', '超纯水机', 'MOD-2800', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 15000.00, 'NORMAL', 12.5, 25.0),
('QR-5-2', 5, '孙老师', '化学实验中心302', '高速离心机', 'MOD-1100', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 31000.00, 'PRIVATE', 26.0, 52.0);

-- 李老师 (owner_id=6): 4台设备
INSERT INTO `device` (`qr_code`, `owner_id`, `owner_name`, `location`, `name`, `model`, `description`, `price`, `status`, `daily_rent`, `min_rent`)
VALUES
('QR-6-0', 6, '李老师', '国家重点实验室501', '流式细胞仪', 'MOD-6400', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 48000.00, 'NORMAL', 45.0, 90.0),
('QR-6-1', 6, '李老师', '理科大楼101', '分析天平', 'MOD-2500', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 7800.00, 'NORMAL', 14.0, 28.0),
('QR-6-2', 6, '李老师', '医药综合楼401', 'PCR扩增仪', 'MOD-3900', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 29500.00, 'NORMAL', 33.0, 66.0),
('QR-6-3', 6, '李老师', '生命科学楼205', '冷冻干燥机', 'MOD-1700', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 23000.00, 'RENTING', 24.0, 48.0);

-- 周老师 (owner_id=7): 4台设备
INSERT INTO `device` (`qr_code`, `owner_id`, `owner_name`, `location`, `name`, `model`, `description`, `price`, `status`, `daily_rent`, `min_rent`)
VALUES
('QR-7-0', 7, '周老师', '化学实验中心302', '倒置显微镜', 'MOD-5100', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 42000.00, 'NORMAL', 40.0, 80.0),
('QR-7-1', 7, '周老师', '国家重点实验室501', '恒温培养箱', 'MOD-2200', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 11000.00, 'NORMAL', 16.5, 33.0),
('QR-7-2', 7, '周老师', '理科大楼101', '气相色谱仪', 'MOD-3500', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 36000.00, 'PRIVATE', 36.0, 72.0),
('QR-7-3', 7, '周老师', '医药综合楼401', '超纯水机', 'MOD-1400', '高校重点实验室公共共享仪器台账。请严格按照操作规程使用。', 16000.00, 'NORMAL', 13.0, 26.0);
