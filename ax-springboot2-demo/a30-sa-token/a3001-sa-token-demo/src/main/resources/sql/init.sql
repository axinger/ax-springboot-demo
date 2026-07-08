-- ============================================================
-- a3001-sa-token-demo RBAC 数据库初始化脚本
-- 参考 RuoYi-Vue-Plus 表结构，遵循 RBAC 三级模型：
--   用户(User) → 角色(Role) → 菜单/权限码(Menu/Permission)
-- ============================================================

-- ----------------------------
-- 1. 用户表 sys_user
-- ----------------------------
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
    user_id       BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '用户ID',
    dept_id       BIGINT       DEFAULT NULL             COMMENT '部门ID',
    user_name     VARCHAR(30)  NOT NULL                 COMMENT '用户账号',
    nick_name     VARCHAR(30)  NOT NULL                 COMMENT '用户昵称',
    email         VARCHAR(50)  DEFAULT ''               COMMENT '邮箱',
    phone_number  VARCHAR(11)  DEFAULT ''               COMMENT '手机号',
    gender        CHAR(1)      DEFAULT '0'              COMMENT '性别(0男 1女 2未知)',
    password      VARCHAR(100) DEFAULT ''               COMMENT '密码',
    status        CHAR(1)      DEFAULT '0'              COMMENT '状态(0正常 1停用)',
    del_flag      CHAR(1)      DEFAULT '0'              COMMENT '删除标志(0存在 2删除)',
    login_ip      VARCHAR(128) DEFAULT ''               COMMENT '最后登录IP',
    login_date    DATETIME     DEFAULT NULL             COMMENT '最后登录时间',
    remark        VARCHAR(500) DEFAULT NULL             COMMENT '备注',
    create_time   DATETIME     DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME     DEFAULT NULL,
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_user_name (user_name)
) ENGINE=InnoDB COMMENT '用户表';

-- ----------------------------
-- 2. 角色表 sys_role
-- ----------------------------
DROP TABLE IF EXISTS sys_role;
CREATE TABLE sys_role (
    role_id      BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '角色ID',
    role_name    VARCHAR(30)  NOT NULL                 COMMENT '角色名称',
    role_key     VARCHAR(100) NOT NULL                 COMMENT '角色权限字符串',
    role_sort    INT          NOT NULL DEFAULT 0       COMMENT '显示顺序',
    data_scope   CHAR(1)      DEFAULT '1'              COMMENT '数据范围',
    status       CHAR(1)      DEFAULT '0'              COMMENT '状态(0正常 1停用)',
    del_flag     CHAR(1)      DEFAULT '0'              COMMENT '删除标志',
    remark       VARCHAR(500) DEFAULT NULL             COMMENT '备注',
    create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     DEFAULT NULL,
    PRIMARY KEY (role_id),
    UNIQUE KEY uk_role_key (role_key)
) ENGINE=InnoDB COMMENT '角色表';

-- ----------------------------
-- 3. 菜单权限表 sys_menu（受控接口注册在这里）
--    menu_type: M=目录 C=菜单(页面) F=按钮(接口操作)
--    perms: 权限标识，角色通过绑定菜单间接获取该权限码
-- ----------------------------
DROP TABLE IF EXISTS sys_menu;
CREATE TABLE sys_menu (
    menu_id     BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '菜单ID',
    parent_id   BIGINT       DEFAULT 0                COMMENT '父菜单ID',
    menu_name   VARCHAR(50)  NOT NULL                 COMMENT '菜单名称',
    path        VARCHAR(200) DEFAULT ''               COMMENT '路由地址',
    component   VARCHAR(255) DEFAULT NULL             COMMENT '组件路径',
    perms       VARCHAR(100) DEFAULT NULL             COMMENT '权限标识',
    menu_type   CHAR(1)      DEFAULT ''               COMMENT '类型(M目录 C菜单 F按钮)',
    visible     CHAR(1)      DEFAULT '0'              COMMENT '显示状态(0显示 1隐藏)',
    status      CHAR(1)      DEFAULT '0'              COMMENT '状态(0正常 1停用)',
    del_flag    CHAR(1)      DEFAULT '0'              COMMENT '删除标志',
    order_num   INT          DEFAULT 0                COMMENT '显示顺序',
    remark      VARCHAR(500) DEFAULT ''               COMMENT '备注',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     DEFAULT NULL,
    PRIMARY KEY (menu_id)
) ENGINE=InnoDB COMMENT '菜单权限表';

-- ----------------------------
-- 4. 用户-角色关联表 sys_user_role
-- ----------------------------
DROP TABLE IF EXISTS sys_user_role;
CREATE TABLE sys_user_role (
    user_id  BIGINT NOT NULL COMMENT '用户ID',
    role_id  BIGINT NOT NULL COMMENT '角色ID',
    PRIMARY KEY (user_id, role_id),
    KEY idx_role_id (role_id)
) ENGINE=InnoDB COMMENT '用户-角色关联表';

-- ----------------------------
-- 5. 角色-菜单关联表 sys_role_menu
-- ----------------------------
DROP TABLE IF EXISTS sys_role_menu;
CREATE TABLE sys_role_menu (
    role_id  BIGINT NOT NULL COMMENT '角色ID',
    menu_id  BIGINT NOT NULL COMMENT '菜单ID',
    PRIMARY KEY (role_id, menu_id),
    KEY idx_menu_id (menu_id)
) ENGINE=InnoDB COMMENT '角色-菜单关联表';

-- ============================================================
-- 初始化数据
-- ============================================================

-- ---------- 角色 ----------
INSERT INTO sys_role (role_id, role_name, role_key, role_sort, remark) VALUES
(1, '超级管理员', 'SUPER_ADMIN', 1, '全部权限，绕过一切鉴权'),
(2, 'ROOT管理员',  'ROOT',         2, '二级超管，同样全部放行'),
(3, '商品管理员', 'GOODS_ADMIN',  3, '商品模块：增删改查'),
(4, '商品查看者', 'GOODS_VIEWER', 4, '商品模块：只读'),
(5, '订单管理员', 'ORDER_ADMIN',  5, '订单模块：增删改查'),
(6, '订单查看者', 'ORDER_VIEWER', 6, '订单模块：只读'),
(7, '账号管理员', 'ACCOUNT_ADMIN',7, '管理模块：账号管理'),
(8, '基础账号',   'ACCOUNT',      8, '仅表示已登录，无模块权限');

-- ---------- 菜单（受控接口 + 权限码） ----------
-- 一级目录
INSERT INTO sys_menu (menu_id, parent_id, menu_name, path, menu_type, remark) VALUES
(100, 0, '认证模块', '/auth', 'M', '登录/注销/状态'),
(200, 0, '商品模块', '/goods', 'M', '商品管理'),
(300, 0, '订单模块', '/orders', 'M', '订单管理'),
(400, 0, '管理模块', '/admin', 'M', '系统管理'),
(500, 0, '测试模块', '/test', 'M', '测试用');

-- 认证模块按钮
INSERT INTO sys_menu (menu_id, parent_id, menu_name, path, perms, menu_type, remark) VALUES
(101, 100, '用户登录', '/auth/login',  NULL,            'F', '白名单开放'),
(102, 100, '用户注销', '/auth/logout',  'auth:logout',  'F', '需登录'),
(103, 100, '登录状态', '/auth/isLogin','auth:isLogin', 'F', '需登录'),
(104, 100, 'Token信息', '/auth/tokenInfo','auth:tokenInfo','F','需登录');

-- 商品模块按钮
INSERT INTO sys_menu (menu_id, parent_id, menu_name, path, perms, menu_type, remark) VALUES
(201, 200, '查看商品', '/goods/get',    'goods:get',    'F', 'VIEWER+ADMIN'),
(202, 200, '添加商品', '/goods/add',    'goods:add',    'F', '仅ADMIN'),
(203, 200, '删除商品', '/goods/del',    'goods:del',    'F', '仅ADMIN'),
(204, 200, '修改商品', '/goods/update', 'goods:update', 'F', '仅ADMIN'),
(205, 200, '商品报表', '/goods/report', 'goods:report', 'F', '跨模块：订单组长可看');

-- 订单模块按钮
INSERT INTO sys_menu (menu_id, parent_id, menu_name, path, perms, menu_type, remark) VALUES
(301, 300, '查看订单', '/orders/get',    'orders:get',    'F', 'VIEWER+ADMIN'),
(302, 300, '添加订单', '/orders/add',    'orders:add',    'F', '仅ADMIN'),
(303, 300, '删除订单', '/orders/del',    'orders:del',    'F', '仅ADMIN'),
(304, 300, '修改订单', '/orders/update', 'orders:update', 'F', '仅ADMIN'),
(305, 300, '订单报表', '/orders/report', 'orders:report', 'F', '跨模块：商品管理员可看');

-- 管理模块按钮
INSERT INTO sys_menu (menu_id, parent_id, menu_name, path, perms, menu_type, remark) VALUES
(401, 400, '查看管理员', '/admin/get',    'admin:get',    'F', '仅ACCOUNT_ADMIN'),
(402, 400, '添加管理员', '/admin/add',    'admin:add',    'F', '仅ACCOUNT_ADMIN'),
(403, 400, '删除管理员', '/admin/del',    'admin:del',    'F', '仅ACCOUNT_ADMIN'),
(404, 400, '修改管理员', '/admin/update', 'admin:update', 'F', '仅ACCOUNT_ADMIN');

-- 测试模块按钮
INSERT INTO sys_menu (menu_id, parent_id, menu_name, path, perms, menu_type, remark) VALUES
(501, 500, '测试接口1', '/test/test1', NULL, 'F', '需登录'),
(502, 500, '测试接口2', '/test/test2', NULL, 'F', '需登录'),
(503, 500, '测试接口3', '/test/test3', NULL, 'F', '需登录'),
(504, 500, '测试接口4', '/test/test4', NULL, 'F', '需登录');

-- ---------- 用户（密码均为 123456） ----------
INSERT INTO sys_user (user_id, dept_id, user_name, nick_name, password, status, remark) VALUES
(1,  1, 'jim',     '吉姆',     '123456', '0', '超管'),
(2,  2, 'lucy',    '露西',     '123456', '0', '商品管理员'),
(3,  3, 'tom',     '汤姆',     '123456', '0', '订单管理员'),
(4,  2, 'jack',    '杰克',     '123456', '0', '商品查看者'),
(5,  3, 'alice',   '爱丽丝',   '123456', '0', '订单查看者'),
(6,  4, 'bob',     '鲍勃',     '123456', '0', '双模块查看者'),
(7,  4, 'charlie', '查理',     '123456', '0', '商品只读+订单全操作'),
(8,  5, 'dave',     '戴夫',     '123456', '0', '账号管理员'),
(9,  6, 'eric',     '埃里克',   '123456', '0', '实习生'),
(10, 1, 'admin',   '系统管理员','123456', '0', 'ROOT超管');

-- ---------- 用户-角色关联 ----------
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
(10, 2);

-- ---------- 角色-菜单关联（核心：角色绑定哪些权限码） ----------
-- 超管(1)：拥有全部菜单
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(1, 101),(1, 102),(1, 103),(1, 104),
(1, 201),(1, 202),(1, 203),(1, 204),(1, 205),
(1, 301),(1, 302),(1, 303),(1, 304),(1, 305),
(1, 401),(1, 402),(1, 403),(1, 404),
(1, 501),(1, 502),(1, 503),(1, 504);

-- ROOT(2)：同超管
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(2, 101),(2, 102),(2, 103),(2, 104),
(2, 201),(2, 202),(2, 203),(2, 204),(2, 205),
(2, 301),(2, 302),(2, 303),(2, 304),(2, 305),
(2, 401),(2, 402),(2, 403),(2, 404),
(2, 501),(2, 502),(2, 503),(2, 504);

-- 商品管理员(3)：商品全操作 + 订单报表（跨模块）
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(3, 201),(3, 202),(3, 203),(3, 204),(3, 205),
(3, 305),  -- 订单报表（跨模块）
(3, 501),(3, 502),(3, 503),(3, 504);

-- 商品查看者(4)：仅商品 get
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(4, 201),
(4, 501),(4, 502),(4, 503),(4, 504);

-- 订单管理员(5)：订单全操作 + 商品报表（跨模块）
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(5, 301),(5, 302),(5, 303),(5, 304),(5, 305),
(5, 205),  -- 商品报表（跨模块）
(5, 501),(5, 502),(5, 503),(5, 504);

-- 订单查看者(6)：仅订单 get
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(6, 301),
(6, 501),(6, 502),(6, 503),(6, 504);

-- 账号管理员(7)：仅 admin 模块
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(7, 401),(7, 402),(7, 403),(7, 404),
(7, 501),(7, 502),(7, 503),(7, 504);

-- 基础账号(8)：仅测试模块
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(8, 501),(8, 502),(8, 503),(8, 504);
