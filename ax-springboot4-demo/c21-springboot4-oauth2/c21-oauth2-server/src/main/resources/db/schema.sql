CREATE DATABASE IF NOT EXISTS ax_oauth2
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE ax_oauth2;

-- ============================================================
-- 统一 RBAC 数据库结构（与 a3001-sa-token-demo 保持一致）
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
    password      VARCHAR(100) DEFAULT ''               COMMENT '密码(BCrypt加密)',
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

-- ----------------------------
-- 6. 消息表 sys_message（OAuth2 演示用）
-- ----------------------------
DROP TABLE IF EXISTS sys_message;
CREATE TABLE sys_message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '消息ID',
    title VARCHAR(100) NOT NULL COMMENT '消息标题',
    content TEXT NOT NULL COMMENT '消息内容',
    message_type VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '消息类型(NORMAL,URGENT)',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态(DRAFT,PUBLISHED)',
    author_id BIGINT NOT NULL COMMENT '作者ID',
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '软删除标记(0正常,1删除)'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息表';

-- ============================================
-- OAuth2 系统表（Spring Authorization Server 自动创建）
-- ============================================

-- OAuth2 注册客户端表
CREATE TABLE IF NOT EXISTS oauth2_registered_client (
    id varchar(100) NOT NULL,
    client_id varchar(100) NOT NULL,
    client_id_issued_at timestamp DEFAULT CURRENT_TIMESTAMP NOT NULL,
    client_secret varchar(200) DEFAULT NULL,
    client_secret_expires_at timestamp DEFAULT NULL,
    client_name varchar(200) NOT NULL,
    client_authentication_methods varchar(1000) NOT NULL,
    authorization_grant_types varchar(1000) NOT NULL,
    redirect_uris varchar(1000) DEFAULT NULL,
    post_logout_redirect_uris varchar(1000) DEFAULT NULL,
    scopes varchar(1000) NOT NULL,
    client_settings varchar(2000) NOT NULL,
    token_settings varchar(2000) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='OAuth2注册客户端表';

-- OAuth2 授权信息表
CREATE TABLE IF NOT EXISTS oauth2_authorization (
    id varchar(100) NOT NULL,
    registered_client_id varchar(100) NOT NULL,
    principal_name varchar(200) NOT NULL,
    authorization_grant_type varchar(100) NOT NULL,
    authorized_scopes varchar(1000) DEFAULT NULL,
    attributes blob DEFAULT NULL,
    state varchar(500) DEFAULT NULL,
    authorization_code_value blob DEFAULT NULL,
    authorization_code_issued_at timestamp DEFAULT NULL,
    authorization_code_expires_at timestamp DEFAULT NULL,
    authorization_code_metadata blob DEFAULT NULL,
    access_token_value blob DEFAULT NULL,
    access_token_issued_at timestamp DEFAULT NULL,
    access_token_expires_at timestamp DEFAULT NULL,
    access_token_metadata blob DEFAULT NULL,
    access_token_type varchar(100) DEFAULT NULL,
    access_token_scopes varchar(1000) DEFAULT NULL,
    oidc_id_token_value blob DEFAULT NULL,
    oidc_id_token_issued_at timestamp DEFAULT NULL,
    oidc_id_token_expires_at timestamp DEFAULT NULL,
    oidc_id_token_metadata blob DEFAULT NULL,
    refresh_token_value blob DEFAULT NULL,
    refresh_token_issued_at timestamp DEFAULT NULL,
    refresh_token_expires_at timestamp DEFAULT NULL,
    refresh_token_metadata blob DEFAULT NULL,
    user_code_value blob DEFAULT NULL,
    user_code_issued_at timestamp DEFAULT NULL,
    user_code_expires_at timestamp DEFAULT NULL,
    user_code_metadata blob DEFAULT NULL,
    device_code_value blob DEFAULT NULL,
    device_code_issued_at timestamp DEFAULT NULL,
    device_code_expires_at timestamp DEFAULT NULL,
    device_code_metadata blob DEFAULT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='OAuth2授权信息表';

-- OAuth2 授权确认表
CREATE TABLE IF NOT EXISTS oauth2_authorization_consent (
    registered_client_id varchar(100) NOT NULL,
    principal_name varchar(200) NOT NULL,
    authorities varchar(1000) NOT NULL,
    PRIMARY KEY (registered_client_id, principal_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='OAuth2用户授权确认记录表';
