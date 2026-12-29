-- =====================================================================
-- 设备维护工单管理系统 - 种子数据脚本
-- 幂等设计：使用 INSERT IGNORE，重复执行不会报错、不会覆盖已有数据
-- =====================================================================
USE equipment_maintenance;

-- ----------------------------
-- 角色（3 个：超级管理员 + 2 个业务角色）
-- ----------------------------
INSERT IGNORE INTO sys_role (id, role_code, role_name, description) VALUES
(1, 'admin',      '超级管理员', '拥有全部权限'),
(2, 'supervisor', '车间主管',   '负责派单、驳回、设备与用户管理'),
(3, 'worker',     '维修工人',   '负责提交报修、处理被指派的工单');

-- ----------------------------
-- 权限（接口级，共 24 项）
-- ----------------------------
INSERT IGNORE INTO sys_permission (id, permission_code, permission_name, type, parent_id) VALUES
(1,  'user:list',            '用户查询',   'operation', 0),
(2,  'user:create',          '新增用户',   'operation', 0),
(3,  'user:update',          '修改用户',   'operation', 0),
(4,  'user:delete',          '删除用户',   'operation', 0),
(5,  'user:assign-role',     '分配角色',   'operation', 0),
(6,  'user:toggle-status',   '禁用/启用用户','operation',0),
(7,  'role:list',            '角色查询',   'operation', 0),
(8,  'role:create',          '新增角色',   'operation', 0),
(9,  'role:update',          '修改角色',   'operation', 0),
(10, 'role:delete',          '删除角色',   'operation', 0),
(11, 'role:assign-permission','分配权限',  'operation', 0),
(12, 'permission:list',      '权限查询',   'operation', 0),
(13, 'device:list',          '设备查询',   'operation', 0),
(14, 'device:create',        '新增设备',   'operation', 0),
(15, 'device:update',        '修改设备',   'operation', 0),
(16, 'device:delete',        '删除设备',   'operation', 0),
(17, 'order:list',           '工单查询',   'operation', 0),
(18, 'order:create',         '提交工单',   'operation', 0),
(19, 'order:update',         '修改工单',   'operation', 0),
(20, 'order:delete',         '删除工单',   'operation', 0),
(21, 'order:assign',         '派单',       'operation', 0),
(22, 'order:complete',       '完成工单',   'operation', 0),
(23, 'order:reject',         '驳回工单',   'operation', 0),
(24, 'order:mine',           '我的工单',   'operation', 0);

-- ----------------------------
-- 角色-权限矩阵
-- admin: 全部 (1~24)
-- ----------------------------
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES
(1,1),(1,2),(1,3),(1,4),(1,5),(1,6),(1,7),(1,8),(1,9),(1,10),(1,11),(1,12),
(1,13),(1,14),(1,15),(1,16),
(1,17),(1,18),(1,19),(1,20),(1,21),(1,22),(1,23),(1,24);

-- supervisor: 用户查询、角色/权限查询、设备全部、工单查询/修改/删除/派单/驳回/我的
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES
(2,1),(2,7),(2,12),
(2,13),(2,14),(2,15),(2,16),
(2,17),(2,19),(2,20),(2,21),(2,23),(2,24);

-- worker: 设备查询、工单查询/提交/修改/完成/我的
INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES
(3,13),(3,17),(3,18),(3,19),(3,22),(3,24);

-- ----------------------------
-- 演示账号（密码均为 BCrypt 哈希，非明文）
-- admin / admin123
-- supervisor / supervisor123
-- worker / worker123
-- ----------------------------
INSERT IGNORE INTO sys_user (id, username, password, nickname, email, status) VALUES
(1, 'admin',      '$2b$10$6WmPEqshdfoGcHXvg0jYzuZ4QAP2x76lg5OdZOKgHuUb3LMes1FAe', '超级管理员', 'admin@example.com', 1),
(2, 'supervisor', '$2b$10$n1eHuOHvs13OmFeprGwRMuHs3W61MloCeqsW4mMn5QQ0lZ6dZHDyy', '李主管',     'supervisor@example.com', 1),
(3, 'worker',     '$2b$10$FEngxMUUIu5oMzKgTNGzsudQceoZMJP7JV3bhQtx1LBtAKpC5Yi5W', '王师傅',     'worker@example.com', 1);

-- 用户-角色
INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES
(1,1),(2,2),(3,3);

-- ----------------------------
-- 示例设备
-- ----------------------------
INSERT IGNORE INTO device (id, device_code, device_name, device_type, device_model, manufacturer, workshop, location, status, remark) VALUES
(1, 'EQ-001', '数控车床',   '金属加工', 'CK6140',  '沈阳机床',   '一号车间', 'A区-01', 'normal',   '2024年购置'),
(2, 'EQ-002', '注塑机',     '成型设备', 'IM-120',   '海天精工',   '二号车间', 'B区-03', 'maintain', '近期温度异常'),
(3, 'EQ-003', '激光切割机', '钣金加工', 'LC-3015',  '大族激光',   '一号车间', 'A区-05', 'normal',   '高精度切割'),
(4, 'EQ-004', '工业机器人', '自动化',   'IRB-6700', 'ABB',        '三号车间', 'C区-02', 'normal',   '六轴搬运机器人');

-- ----------------------------
-- 示例工单（覆盖不同状态，便于演示跨角色流转）
-- 状态流转：worker 提交(pending) → supervisor 派单(assigned) / 驳回(rejected) → worker 完成(completed)
-- ----------------------------
INSERT IGNORE INTO maintenance_order (id, order_code, title, description, device_id, reporter_id, assignee_id, priority, status, reject_reason) VALUES
(1, 'WO-20261201', '数控车床运行异响', '主轴箱在高速运转时出现异常金属摩擦声，疑似轴承磨损。', 1, 3, NULL, 'high',   'pending',   NULL),
(2, 'WO-20261202', '注塑机温控报警',   '料筒温度频繁超出设定上限，温控模块可能故障。',         2, 3, 3,    'urgent', 'assigned',  NULL),
(3, 'WO-20261203', '激光切割焦点偏移', '切割断面出现挂渣，已调整切割头并更换保护镜片后恢复正常。', 3, 2, 3, 'normal', 'completed', NULL);
