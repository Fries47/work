-- =====================================================================
-- 设备维护工单管理系统 - 建表脚本
-- 说明：
--   1) 顶部含 CREATE DATABASE + USE，可一键执行：mysql -uroot -p < schema.sql
--   2) 也会被 Spring Boot 启动时自动执行（幂等：CREATE TABLE IF NOT EXISTS）
--   3) 不使用 DROP，重启不会丢失已注册用户/业务数据
-- =====================================================================
CREATE DATABASE IF NOT EXISTS equipment_maintenance DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE equipment_maintenance;

-- ----------------------------
-- 1. 用户表
-- ----------------------------
CREATE TABLE IF NOT EXISTS sys_user (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    username      VARCHAR(50)  NOT NULL COMMENT '用户名',
    password      VARCHAR(100) NOT NULL COMMENT '密码（BCrypt 哈希）',
    nickname      VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
    email         VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    phone         VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    status        TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：0禁用 1启用',
    deleted       TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删 1已删',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

-- ----------------------------
-- 2. 角色表
-- ----------------------------
CREATE TABLE IF NOT EXISTS sys_role (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '角色ID',
    role_code     VARCHAR(50)  NOT NULL COMMENT '角色编码（如 admin）',
    role_name     VARCHAR(50)  NOT NULL COMMENT '角色名称',
    description   VARCHAR(200) DEFAULT NULL COMMENT '描述',
    deleted       TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_code (role_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色表';

-- ----------------------------
-- 3. 权限表
-- ----------------------------
CREATE TABLE IF NOT EXISTS sys_permission (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '权限ID',
    permission_code VARCHAR(100) NOT NULL COMMENT '权限编码（接口级，如 order:create）',
    permission_name VARCHAR(50)  NOT NULL COMMENT '权限名称',
    type            VARCHAR(20)  NOT NULL DEFAULT 'operation' COMMENT '类型：menu/operation',
    parent_id       BIGINT       DEFAULT 0 COMMENT '父权限ID',
    deleted         TINYINT      NOT NULL DEFAULT 0,
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_permission_code (permission_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '权限表';

-- ----------------------------
-- 4. 用户-角色关联表
-- ----------------------------
CREATE TABLE IF NOT EXISTS sys_user_role (
    id      BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_role (user_id, role_id),
    KEY idx_user_id (user_id),
    KEY idx_role_id (role_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户-角色关联表';

-- ----------------------------
-- 5. 角色-权限关联表
-- ----------------------------
CREATE TABLE IF NOT EXISTS sys_role_permission (
    id            BIGINT NOT NULL AUTO_INCREMENT,
    role_id       BIGINT NOT NULL COMMENT '角色ID',
    permission_id BIGINT NOT NULL COMMENT '权限ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_permission (role_id, permission_id),
    KEY idx_role_id (role_id),
    KEY idx_permission_id (permission_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色-权限关联表';

-- ----------------------------
-- 6. 设备表（业务实体1）
-- ----------------------------
CREATE TABLE IF NOT EXISTS device (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '设备ID',
    device_code     VARCHAR(50)  NOT NULL COMMENT '设备编码',
    device_name     VARCHAR(100) NOT NULL COMMENT '设备名称',
    device_type     VARCHAR(50)  DEFAULT NULL COMMENT '设备类型',
    device_model    VARCHAR(100) DEFAULT NULL COMMENT '设备型号',
    manufacturer    VARCHAR(100) DEFAULT NULL COMMENT '制造商',
    workshop        VARCHAR(100) DEFAULT NULL COMMENT '所在车间',
    location        VARCHAR(200) DEFAULT NULL COMMENT '安装位置',
    status          VARCHAR(20)  NOT NULL DEFAULT 'normal' COMMENT '状态：normal正常/maintain维修中/stop停用',
    remark          VARCHAR(500) DEFAULT NULL COMMENT '备注',
    deleted         TINYINT      NOT NULL DEFAULT 0,
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_device_code (device_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '设备档案表';

-- ----------------------------
-- 7. 维修工单表（业务实体2，与设备一对多）
-- ----------------------------
CREATE TABLE IF NOT EXISTS maintenance_order (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '工单ID',
    order_code    VARCHAR(50)  NOT NULL COMMENT '工单编号',
    title         VARCHAR(200) NOT NULL COMMENT '工单标题',
    description   VARCHAR(1000) DEFAULT NULL COMMENT '故障描述',
    device_id     BIGINT       NOT NULL COMMENT '设备ID',
    reporter_id   BIGINT       NOT NULL COMMENT '报修人ID',
    assignee_id   BIGINT       DEFAULT NULL COMMENT '指派维修人ID',
    priority      VARCHAR(20)  NOT NULL DEFAULT 'normal' COMMENT '优先级：low/normal/high/urgent',
    status        VARCHAR(20)  NOT NULL DEFAULT 'pending' COMMENT '状态：pending待派单/assigned已派单维修中/completed已完成/rejected已驳回',
    reject_reason VARCHAR(500) DEFAULT NULL COMMENT '驳回原因',
    deleted       TINYINT      NOT NULL DEFAULT 0,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_code (order_code),
    KEY idx_device_id (device_id),
    KEY idx_reporter_id (reporter_id),
    KEY idx_assignee_id (assignee_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '维修工单表';

-- ----------------------------
-- 8. Token 黑名单表（退出登录使旧 Token 失效）
-- ----------------------------
CREATE TABLE IF NOT EXISTS sys_token_blacklist (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    token       VARCHAR(500) NOT NULL COMMENT '被吊销的 Token',
    user_id     BIGINT       NOT NULL COMMENT '用户ID',
    expire_time DATETIME     NOT NULL COMMENT 'Token 过期时间（过期后可清理）',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_token (token),
    KEY idx_expire_time (expire_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'Token黑名单表';

-- ----------------------------
-- 9. 操作日志表
-- ----------------------------
CREATE TABLE IF NOT EXISTS sys_operation_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    username    VARCHAR(50)  DEFAULT NULL COMMENT '操作人',
    operation   VARCHAR(100) DEFAULT NULL COMMENT '操作描述',
    method      VARCHAR(200) DEFAULT NULL COMMENT '请求方法',
    params      TEXT         DEFAULT NULL COMMENT '请求参数',
    ip          VARCHAR(50)  DEFAULT NULL COMMENT 'IP地址',
    cost_time   BIGINT       DEFAULT NULL COMMENT '耗时(ms)',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '操作日志表';
