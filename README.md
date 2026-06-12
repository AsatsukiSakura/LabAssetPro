# LabAsset Pro - 科研仪器协作与经费管理系统

本人本科毕设，基于 Spring Boot + Vue 3 构建。\
没事干就把他放GitHub上了。\
别问怎么做的，问就是vibe coding大法好。

#### 项目简介

LabAsset Pro 是一个面向高校场景的**科研仪器设备全生命周期管理平台**，基于 Spring Boot + Vue 3 构建。系统涵盖设备资产登记、共享借还、经费采购、信用积分、数据备份等核心业务场景，为科研教师、资产处和系统管理员提供一站式协作工具。

## 技术栈

| 层级       | 技术                   | 版本     |
| -------- | -------------------- | ------ |
| 后端框架     | Spring Boot          | 3.2.3  |
| 数据持久层    | MyBatis Plus         | 3.5.5  |
| 安全认证     | Sa-Token             | 1.37.0 |
| 密码加密     | jBCrypt              | 0.4    |
| Excel 导出 | EasyExcel            | 3.2.1  |
| 邮件服务     | Spring Boot Mail     | -      |
| 前端框架     | Vue 3 + Element Plus | 3.x    |
| 构建工具     | Vite                 | 8.x    |
| HTTP 客户端 | Axios                | 1.x    |
| 数据库      | MySQL                | 8.0    |
| 开发语言     | Java 17              | -      |

## 系统角色

系统设计了三种角色，分别对应不同的业务视角和操作权限：

| 角色     | 编码            | 说明                      |
| ------ | ------------- | ----------------------- |
| 系统管理员  | `SYS_ADMIN`   | 账户管控、系统日志审计、数据备份恢复      |
| 资产处审批员 | `ASSET_ADMIN` | 借用终审、采购审批、损毁赔偿处理、全局台账浏览 |
| 科研教师   | `TEACHER`     | 自有资产管理、设备共享借还、采购申请、出借审批 |

## 核心功能模块

### 1. 用户与权限管理

- 账号登录 / 首次激活（绑定邮箱与个人信息）
- 基于密保邮箱的密码重置（邮件验证码，有效期 5 分钟）
- 个人信息维护（姓名、手机、邮箱、QQ 等）
- 超管单条新增账号（默认初始密码）
- 账号停用 / 恢复
- 超管强制重置用户密码
- 全量用户清单 Excel 导出

### 2. 设备资产管理

- **资产登记**：教师录入自有科研设备（名称、型号、价格、位置、图片、日租金、最低租金等）
- **设备编辑**：更新设备基本信息
- **共享开关**：支持"正常可用"与"暂不借出"状态一键切换
- **设备状态机**：
  - `NORMAL` - 正常可用（可被借出）
  - `PRIVATE` - 暂不借出
  - `RENTING` - 借用中
  - `LOST` - 已丢失
- 设备图片上传（仅允许 jpg / png / gif / webp 格式）
- 资产大厅全局检索（按关键词、归属人过滤）
- 全校资产底账 / 个人资产台账 Excel 导出

### 3. 借还流转管理

完整的借用-审批-归还生命周期，包含严格的**状态机流转控制**：

```
请求借用 → 出借人审批 → 资产处终审 → 待起租(可选) → 共享协作中
                                                    ├─→ 按时归还
                                                    ├─→ 逾期计罚
                                                    ├─→ 损坏待定损
                                                    └─→ 挂失待处理 → 赔偿结案
```

核心功能点：

- **借用申请**：选择设备、填写项目编号、起止时间、申请理由
- **两级审批**：出借人一审 → 资产处二审（防止私下串通）
- **续借申请**：在借用期内申请延长归还时间
- **正常归还**：出借人确认收回设备
- **损坏申报**：归还时申报设备损坏情况
- **挂失处理**：设备丢失后执行挂失，系统自动扣除信用积分
- **赔偿处理**：资产处对损坏/丢失设备进行定损与赔偿结案
- **主动撤回**：申请方可在审批前撤回借用或续借请求
- **未来起租**：支持预约模式，系统按时自动切换状态
- 历史流转记录查询与 Excel 导出

### 4. 经费采购管理

```
经费申购 → 资产处审批 → 采购中 → 教师确认到货(验收建档)
         ↘ 申购驳回
```

- 教师提交采购申请（设备名称、预估价格、项目编号、申购理由）
- 资产处审批（通过 / 驳回，附审核意见）
- 教师确认到货，标志着采购流程闭环
- 申购记录查询
- 采购台账 Excel 导出

### 5. 信用积分体系

系统为每位教师维护信用积分，用于规范借用行为：

| 事件            | 积分变动      |
| ------------- | --------- |
| 设备逾期          | -20 分     |
| 逾期后续借（恢复正常状态） | +20 分（返还） |
| 按时归还          | +10分      |
| 成功借出设备        | +50分      |
| 设备挂失          | -100 分    |
| 设备损坏          | 最多-80分    |

### 6. 系统运维

- **数据备份**：支持手动触发与每日凌晨 2:00 自动备份（mysqldump）
- **备份恢复**：查看服务器本地备份文件列表，选定文件执行灾难恢复
- **操作日志**：全量记录所有关键业务操作（登录、新增用户、设备操作、审批等）
- **日志查询**：最近 100 条日志查看
- **日志导出**：全量操作日志 Excel 导出
- **乐观锁**：所有核心实体表均支持版本号乐观锁，防止并发冲突

### 7. 邮件通知

系统内置丰富的邮件通知场景（支持开关控制，默认模拟模式输出到控制台）：

- 密码重置验证码
- 账号激活欢迎邮件
- 借用请求通知（审批人）
- 借用获批 / 婉拒通知
- 续借请求 / 获批 / 婉拒通知
- 资产处终审驳回通知
- 借用逾期告警
- 设备归还确认
- 设备遗失通报
- 损坏申报通知
- 赔偿结案通知
- 预约起租开始通知
- 申请撤回通知

## 项目结构

```
DeviceManager/
├── frontend/                          # Vue 3 前端
│   └── src/
│       ├── layout/
│       │   └── MainLayout.vue         # 主布局骨架
│       ├── router/
│       │   └── index.js               # 路由配置（含守卫）
│       ├── utils/
│       │   ├── request.js             # Axios 封装
│       │   └── format.js              # 格式化工具
│       └── views/
│           ├── Login.vue              # 登录页
│           ├── Index.vue              # 首页
│           ├── Reset.vue              # 密码重置
│           ├── shared/
│           │   ├── DeviceHall.vue     # 资产大厅
│           │   ├── DeviceDetail.vue   # 设备详情
│           │   └── UserProfile.vue    # 个人中心
│           ├── teacher/
│           │   ├── MyDevices.vue      # 我的资产
│           │   ├── Records.vue        # 我的借入记录
│           │   └── Approvals.vue      # 我的审批（出借）
│           ├── asset/
│           │   ├── AssetApproval.vue  # 资产处审批
│           │   ├── AssetLedger.vue    # 全校资产台账
│           │   └── AssetRecords.vue   # 流转记录
│           └── sys/
│               ├── UserManagement.vue # 用户管理
│               ├── SystemLogs.vue     # 系统日志
│               └── DataBackup.vue     # 数据备份
├── src/main/java/app/
│   ├── DeviceManagerApplication.java  # 启动类
│   ├── common/
│   │   ├── Constants.java             # 全局常量
│   │   ├── Result.java                # 统一响应体
│   │   └── enums/
│   │       ├── DeviceStatus.java      # 设备状态枚举
│   │       ├── RentStatus.java        # 租借状态枚举
│   │       ├── PurchaseStatus.java    # 采购状态枚举
│   │       ├── UserRole.java          # 用户角色枚举
│   │       └── NotifyType.java        # 通知类型枚举
│   ├── config/
│   │   ├── SecurityConfig.java        # Sa-Token 拦截器
│   │   ├── StpInterfaceImpl.java      # 权限接口实现
│   │   ├── WebConfig.java             # 静态资源配置
│   │   ├── MybatisConfig.java         # MyBatis Plus 配置
│   │   ├── MyMetaObjectHandler.java   # 字段自动填充
│   │   ├── DbInitConfig.java          # 数据库初始化
│   │   ├── EnvLoader.java             # 环境变量加载
│   │   └── GlobalExceptionHandler.java # 全局异常处理
│   ├── entity/
│   │   ├── BaseEntity.java            # 基础实体（id, createTime, updateTime）
│   │   ├── User.java                  # 用户实体
│   │   ├── Device.java                # 设备实体
│   │   ├── RentRecord.java            # 租借记录实体
│   │   ├── PurchaseApply.java         # 采购申请实体
│   │   └── OpLog.java                 # 操作日志实体
│   ├── mapper/                        # MyBatis Mapper 接口
│   ├── model/
│   │   ├── dto/                       # 请求数据传输对象
│   │   └── vo/                        # 视图展示对象（含 Excel 导出注解）
│   ├── service/
│   │   ├── UserService.java           # 用户服务
│   │   ├── DeviceService.java         # 设备服务
│   │   ├── RentService.java           # 租借服务
│   │   ├── PurchaseService.java       # 采购服务
│   │   ├── BackupService.java         # 备份服务
│   │   └── MailService.java           # 邮件服务
│   ├── controller/                    # REST 控制器
│   ├── task/
│   │   └── OverdueCheckTask.java      # 定时任务（逾期检测 & 自动起租）
│   └── utils/
│       └── ExportUtils.java           # EasyExcel 导出工具
└── src/main/resources/
    ├── application.yml                 # 主配置文件
    └── seed_data.sql                   # 种子测试数据
```

## 快速开始

### 环境要求

- JDK 17+
- Maven 3.8+
- Node.js 18+
- MySQL 8.0+

### 1. 数据库准备

创建 MySQL 数据库：

```sql
CREATE DATABASE labasset DEFAULT CHARACTER SET utf8mb4;
```

### 2. 后端启动

修改 `src/main/resources/application.yml` 中的数据库连接信息：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/labasset?...
    username: root
    password: 123456
```

如需初始化种子测试数据，将配置开关打开：

```yaml
system:
  init-data:
    enable: true
```

启动后端：

```bash
mvn spring-boot:run
```

服务默认运行在 `http://localhost:8080`。

> 启动时系统会自动执行：增量字段同步（ALTER TABLE ADD COLUMN IF NOT EXISTS）和索引创建，无需手动建表。

### 3. 前端启动

```bash
cd frontend
npm install
npm run dev
```

前端开发服务器默认运行在 `http://localhost:5173`。

### 4. 默认账号

| 角色     | 账号           | 密码            |
| ------ | ------------ | ------------- |
| 系统管理员  | `superadmin` | `111111`      |
| 资产处审批员 | 种子数据生成       | `123456`（可配置） |
| 科研教师   | 种子数据生成       | `123456`（可配置） |

### 5. 数据备份配置

确保 `application.yml` 中 `system.backup.mysql-bin-path` 指向你本机 MySQL 的 `bin` 目录：

```yaml
system:
  backup:
    mysql-bin-path: "C:/Program Files/MySQL/MySQL Server 8.0/bin/"
    db-name: labasset
```

### 6. 邮件服务配置（可选）

```yaml
system:
  mail:
    enabled: true          # 启用真实邮件发送
    host: smtp.qq.com
    port: 587
    username: your-email@qq.com
    password: your-authorization-code
```

将 `enabled` 设为 `false` 时，邮件内容将输出到控制台模拟展示。

## 数据库表结构

| 表名               | 说明                      |
| ---------------- | ----------------------- |
| `user`           | 用户表（角色、积分、状态）           |
| `device`         | 设备表（二维码、归属人、租金、状态）      |
| `rent_record`    | 租借记录表（借用人、出借人、时间、费用、状态） |
| `purchase_apply` | 采购申请表（申请人、设备名、价格、状态）    |
| `op_log`         | 操作日志表（操作人、操作内容）         |

所有核心业务表均包含 `version` 字段支持乐观锁，以及 `create_time` / `update_time` 自动时间戳。

## License

MIT License — 本项目为个人本科毕业设计，开源仅供学习交流。
