USE ax_oauth2;

-- ============================================================
-- 统一 RBAC 初始化数据（与 a3001-sa-token-demo 保持一致）
-- 密码统一为 123456，使用 BCrypt 加密
-- ============================================================

-- BCrypt("123456") = $2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO
SET @bcrypt_password = '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO';

-- ----------------------------
-- 用户（10位测试用户）
-- ----------------------------
INSERT INTO sys_user (user_id, dept_id, user_name, nick_name, password, status, remark) VALUES
(1,  1, 'jim',     '吉姆',     @bcrypt_password, '0', '超管'),
(2,  2, 'lucy',    '露西',     @bcrypt_password, '0', '商品管理员'),
(3,  3, 'tom',     '汤姆',     @bcrypt_password, '0', '订单管理员'),
(4,  2, 'jack',    '杰克',     @bcrypt_password, '0', '商品查看者'),
(5,  3, 'alice',   '爱丽丝',   @bcrypt_password, '0', '订单查看者'),
(6,  4, 'bob',     '鲍勃',     @bcrypt_password, '0', '双模块查看者'),
(7,  4, 'charlie', '查理',     @bcrypt_password, '0', '商品只读+订单全操作'),
(8,  5, 'dave',     '戴夫',     @bcrypt_password, '0', '账号管理员'),
(9,  6, 'eric',     '埃里克',   @bcrypt_password, '0', '实习生'),
(10, 1, 'admin',   '系统管理员',@bcrypt_password, '0', 'ROOT超管')
ON DUPLICATE KEY UPDATE password = VALUES(password);

-- ----------------------------
-- 角色
-- ----------------------------
INSERT INTO sys_role (role_id, role_name, role_key, role_sort, remark) VALUES
(1, '超级管理员', 'SUPER_ADMIN', 1, '全部权限，绕过一切鉴权'),
(2, 'ROOT管理员',  'ROOT',         2, '二级超管，同样全部放行'),
(3, '商品管理员', 'GOODS_ADMIN',  3, '商品模块：增删改查'),
(4, '商品查看者', 'GOODS_VIEWER', 4, '商品模块：只读'),
(5, '订单管理员', 'ORDER_ADMIN',  5, '订单模块：增删改查'),
(6, '订单查看者', 'ORDER_VIEWER', 6, '订单模块：只读'),
(7, '账号管理员', 'ACCOUNT_ADMIN',7, '管理模块：账号管理'),
(8, '基础账号',   'ACCOUNT',      8, '仅表示已登录，无模块权限')
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name);

-- ----------------------------
-- 菜单（受控接口 + 权限码）
-- ----------------------------
-- 一级目录
INSERT INTO sys_menu (menu_id, parent_id, menu_name, path, menu_type, remark) VALUES
(100, 0, '认证模块', '/auth', 'M', '登录/注销/状态'),
(200, 0, '商品模块', '/goods', 'M', '商品管理'),
(300, 0, '订单模块', '/orders', 'M', '订单管理'),
(400, 0, '管理模块', '/admin', 'M', '系统管理'),
(500, 0, '测试模块', '/test', 'M', '测试用')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- 认证模块按钮
INSERT INTO sys_menu (menu_id, parent_id, menu_name, path, perms, menu_type, remark) VALUES
(101, 100, '用户登录', '/auth/login',  NULL,            'F', '白名单开放'),
(102, 100, '用户注销', '/auth/logout',  'auth:logout',  'F', '需登录'),
(103, 100, '登录状态', '/auth/isLogin','auth:isLogin', 'F', '需登录'),
(104, 100, 'Token信息', '/auth/tokenInfo','auth:tokenInfo','F','需登录')
ON DUPLICATE KEY UPDATE perms = VALUES(perms);

-- 商品模块按钮
INSERT INTO sys_menu (menu_id, parent_id, menu_name, path, perms, menu_type, remark) VALUES
(201, 200, '查看商品', '/goods/get',    'goods:get',    'F', 'VIEWER+ADMIN'),
(202, 200, '添加商品', '/goods/add',    'goods:add',    'F', '仅ADMIN'),
(203, 200, '删除商品', '/goods/del',    'goods:del',    'F', '仅ADMIN'),
(204, 200, '修改商品', '/goods/update', 'goods:update', 'F', '仅ADMIN'),
(205, 200, '商品报表', '/goods/report', 'goods:report', 'F', '跨模块：订单组长可看')
ON DUPLICATE KEY UPDATE perms = VALUES(perms);

-- 订单模块按钮
INSERT INTO sys_menu (menu_id, parent_id, menu_name, path, perms, menu_type, remark) VALUES
(301, 300, '查看订单', '/orders/get',    'orders:get',    'F', 'VIEWER+ADMIN'),
(302, 300, '添加订单', '/orders/add',    'orders:add',    'F', '仅ADMIN'),
(303, 300, '删除订单', '/orders/del',    'orders:del',    'F', '仅ADMIN'),
(304, 300, '修改订单', '/orders/update', 'orders:update', 'F', '仅ADMIN'),
(305, 300, '订单报表', '/orders/report', 'orders:report', 'F', '跨模块：商品管理员可看')
ON DUPLICATE KEY UPDATE perms = VALUES(perms);

-- 管理模块按钮
INSERT INTO sys_menu (menu_id, parent_id, menu_name, path, perms, menu_type, remark) VALUES
(401, 400, '查看管理员', '/admin/get',    'admin:get',    'F', '仅ACCOUNT_ADMIN'),
(402, 400, '添加管理员', '/admin/add',    'admin:add',    'F', '仅ACCOUNT_ADMIN'),
(403, 400, '删除管理员', '/admin/del',    'admin:del',    'F', '仅ACCOUNT_ADMIN'),
(404, 400, '修改管理员', '/admin/update', 'admin:update', 'F', '仅ACCOUNT_ADMIN')
ON DUPLICATE KEY UPDATE perms = VALUES(perms);

-- 测试模块按钮
INSERT INTO sys_menu (menu_id, parent_id, menu_name, path, perms, menu_type, remark) VALUES
(501, 500, '测试接口1', '/test/test1', NULL, 'F', '需登录'),
(502, 500, '测试接口2', '/test/test2', NULL, 'F', '需登录'),
(503, 500, '测试接口3', '/test/test3', NULL, 'F', '需登录'),
(504, 500, '测试接口4', '/test/test4', NULL, 'F', '需登录')
ON DUPLICATE KEY UPDATE perms = VALUES(perms);

-- ----------------------------
-- 用户-角色关联
-- ----------------------------
INSERT INTO sys_user_role (user_id, role_id) VALUES
-- jim: 超管
(1, 1),
-- lucy: 商品管理员
(2, 3),
-- tom: 订单管理员
(3, 5),
-- jack: 商品查看者
(4, 4),
-- alice: 订单查看者
(5, 6),
-- bob: 双查看者
(6, 4), (6, 6),
-- charlie: 商品查看 + 订单管理
(7, 4), (7, 5),
-- dave: 账号管理员
(8, 7),
-- eric: 基础账号
(9, 8),
-- admin: ROOT超管
(10, 2)
ON DUPLICATE KEY UPDATE user_id = VALUES(user_id);

-- ----------------------------
-- 角色-菜单关联（核心：角色绑定哪些权限码）
-- ----------------------------
-- 超管(1)：拥有全部菜单
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(1, 101),(1, 102),(1, 103),(1, 104),
(1, 201),(1, 202),(1, 203),(1, 204),(1, 205),
(1, 301),(1, 302),(1, 303),(1, 304),(1, 305),
(1, 401),(1, 402),(1, 403),(1, 404),
(1, 501),(1, 502),(1, 503),(1, 504)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- ROOT(2)：同超管
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(2, 101),(2, 102),(2, 103),(2, 104),
(2, 201),(2, 202),(2, 203),(2, 204),(2, 205),
(2, 301),(2, 302),(2, 303),(2, 304),(2, 305),
(2, 401),(2, 402),(2, 403),(2, 404),
(2, 501),(2, 502),(2, 503),(2, 504)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- 商品管理员(3)：商品全操作 + 订单报表（跨模块）
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(3, 201),(3, 202),(3, 203),(3, 204),(3, 205),
(3, 305),
(3, 501),(3, 502),(3, 503),(3, 504)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- 商品查看者(4)：仅商品 get
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(4, 201),
(4, 501),(4, 502),(4, 503),(4, 504)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- 订单管理员(5)：订单全操作 + 商品报表（跨模块）
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(5, 301),(5, 302),(5, 303),(5, 304),(5, 305),
(5, 205),
(5, 501),(5, 502),(5, 503),(5, 504)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- 订单查看者(6)：仅订单 get
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(6, 301),
(6, 501),(6, 502),(6, 503),(6, 504)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- 账号管理员(7)：仅 admin 模块
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(7, 401),(7, 402),(7, 403),(7, 404),
(7, 501),(7, 502),(7, 503),(7, 504)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- 基础账号(8)：仅测试模块
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(8, 501),(8, 502),(8, 503),(8, 504)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- ----------------------------
-- 初始化消息（OAuth2 演示用）
-- ----------------------------
INSERT IGNORE INTO sys_message (id, title, content, message_type, status, author_id)
VALUES
(1, '系统公告', '欢迎使用OAuth2演示系统', 'NORMAL', 'PUBLISHED', 1),
(2, '重要通知', '请妥善保管您的访问令牌', 'URGENT', 'PUBLISHED', 1),
(3, '测试消息', '这是一条测试消息', 'NORMAL', 'DRAFT', 2);
