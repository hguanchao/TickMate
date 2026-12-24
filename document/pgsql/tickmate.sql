-- PostgreSQL 版脚本（由 document/mysql/tickmate.sql 转换生成，方言差异见脚本头）
-- 类型映射：tinyint(1)/tinyint→smallint、int→integer、datetime→timestamp、json→jsonb、decimal→numeric
-- 行内 COMMENT 与内联索引改为独立的 COMMENT ON / CREATE INDEX 语句；雪花主键无 AUTO_INCREMENT

/*
 TickMate 系统库初始化脚本（自 Matps 拆分：仅保留 sys_* 系统表，业务表由 M1 建表脚本提供）
 Source Server Type    : MySQL
 Source Schema         : tickmate
*/

-- Table structure for sys_config
-- ----------------------------
DROP TABLE IF EXISTS sys_config;
CREATE TABLE sys_config  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  name varchar(100) NOT NULL,
  code varchar(100) NOT NULL,
  value varchar(500) NULL DEFAULT NULL,
  is_internal smallint NULL DEFAULT 0,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON COLUMN sys_config.id IS '数据id';
COMMENT ON COLUMN sys_config.tenant_id IS '租户编码';
COMMENT ON COLUMN sys_config.name IS '配置名称';
COMMENT ON COLUMN sys_config.code IS '配置键名';
COMMENT ON COLUMN sys_config.value IS '配置键值';
COMMENT ON COLUMN sys_config.is_internal IS '是否系统内置 0=否 1=是';
COMMENT ON COLUMN sys_config.create_user IS '创建人';
COMMENT ON COLUMN sys_config.create_time IS '创建时间';
COMMENT ON COLUMN sys_config.update_user IS '更新人';
COMMENT ON COLUMN sys_config.update_time IS '更新时间';
COMMENT ON COLUMN sys_config.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE sys_config IS '系统配置表';


-- ----------------------------
-- Records of sys_config
-- ----------------------------
INSERT INTO sys_config VALUES (2037330000000000101, '000000', '默认密码', 'SYS_DEFAULT_PASSWORD', '123456', 1, 1604755687527075842, '2026-03-27 22:30:00', 1604755687527075842, '2026-03-27 22:30:00', 0);

-- ----------------------------
-- Table structure for sys_dept
-- ----------------------------
DROP TABLE IF EXISTS sys_dept;
CREATE TABLE sys_dept  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  parent_id bigint NULL DEFAULT 0,
  ancestors varchar(255) NULL DEFAULT NULL,
  code varchar(20) NOT NULL,
  name varchar(50) NOT NULL,
  status smallint NULL DEFAULT 1,
  sort integer NULL DEFAULT 1,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON COLUMN sys_dept.id IS '数据id';
COMMENT ON COLUMN sys_dept.tenant_id IS '租户编码';
COMMENT ON COLUMN sys_dept.parent_id IS '父部门id';
COMMENT ON COLUMN sys_dept.ancestors IS '祖级列表';
COMMENT ON COLUMN sys_dept.code IS '部门编码';
COMMENT ON COLUMN sys_dept.name IS '部门名称';
COMMENT ON COLUMN sys_dept.status IS '部门状态 0=禁用 1=正常';
COMMENT ON COLUMN sys_dept.sort IS '显示顺序';
COMMENT ON COLUMN sys_dept.create_user IS '创建人';
COMMENT ON COLUMN sys_dept.create_time IS '创建时间';
COMMENT ON COLUMN sys_dept.update_user IS '更新人';
COMMENT ON COLUMN sys_dept.update_time IS '更新时间';
COMMENT ON COLUMN sys_dept.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE sys_dept IS '部门表';


-- ----------------------------
-- Records of sys_dept
-- ----------------------------
INSERT INTO sys_dept VALUES (1651886721766735873, '000000', 0, NULL, 'HR', '人力资源部', 1, 1, 1604755687527075842, '2023-04-28 17:51:00', 1604755687527075842, '2026-03-21 15:07:15', 0);
INSERT INTO sys_dept VALUES (1947122268785094658, '000000', 0, NULL, 'CW', '财务部', 1, 2, 1604755687527075842, '2025-07-21 10:31:39', 1604755687527075842, '2025-07-21 10:31:44', 0);
INSERT INTO sys_dept VALUES (1947122356555100162, '000000', 0, NULL, 'JS', '技术部', 1, 3, 1604755687527075842, '2025-07-21 10:32:00', 1604755687527075842, '2025-07-21 10:32:05', 0);
INSERT INTO sys_dept VALUES (1947122440822861825, '000000', 0, NULL, 'SC', '市场部', 1, 4, 1604755687527075842, '2025-07-21 10:32:20', 1604755687527075842, '2025-07-21 10:32:20', 0);
INSERT INTO sys_dept VALUES (1947122504500785153, '000000', 0, NULL, 'SS', '销售部', 1, 5, 1604755687527075842, '2025-07-21 10:32:36', 1604755687527075842, '2025-07-21 10:32:40', 0);
INSERT INTO sys_dept VALUES (1947122620343267329, '000000', 0, NULL, 'RD', '研发部', 1, 6, 1604755687527075842, '2025-07-21 10:33:03', 1604755687527075842, '2025-07-21 10:33:03', 0);
INSERT INTO sys_dept VALUES (1947124125297291265, '000000', 1947122620343267329, '1947122620343267329', 'SRDC', '软件研发中心', 1, 1, 1604755687527075842, '2025-07-21 10:39:02', 1604755687527075842, '2025-07-21 10:39:02', 0);
INSERT INTO sys_dept VALUES (1947125325874868226, '000000', 1947124125297291265, '1947122620343267329,1947124125297291265', 'BDEV', '后端开发组', 1, 1, 1604755687527075842, '2025-07-21 10:43:48', 1604755687527075842, '2025-07-21 10:43:48', 0);
INSERT INTO sys_dept VALUES (1947125427007926273, '000000', 1947124125297291265, '1947122620343267329,1947124125297291265', 'FDEV', '前端开发组', 1, 2, 1604755687527075842, '2025-07-21 10:44:12', 1604755687527075842, '2025-07-21 10:44:12', 0);
INSERT INTO sys_dept VALUES (1947125536223408129, '000000', 1947124125297291265, '1947122620343267329,1947124125297291265', 'MDEV', '移动端开发组', 1, 3, 1604755687527075842, '2025-07-21 10:44:38', 1604755687527075842, '2025-07-21 10:44:38', 0);
INSERT INTO sys_dept VALUES (1947125741438119938, '000000', 1947122356555100162, '1947122356555100162', 'OPS', '运维中心', 1, 1, 1604755687527075842, '2025-07-21 10:45:27', 1604755687527075842, '2025-07-21 10:45:27', 0);
INSERT INTO sys_dept VALUES (1947125868479393793, '000000', 1947122356555100162, '1947122356555100162', 'ISD', '信息安全部', 1, 2, 1604755687527075842, '2025-07-21 10:45:58', 1604755687527075842, '2025-07-21 10:45:58', 0);
INSERT INTO sys_dept VALUES (1947125981503303681, '000000', 1947122356555100162, '1947122356555100162', 'ITS', 'IT支持', 1, 3, 1604755687527075842, '2025-07-21 10:46:25', 1604755687527075842, '2025-07-21 10:46:25', 0);

-- ----------------------------
-- Table structure for sys_dict
-- ----------------------------
DROP TABLE IF EXISTS sys_dict;
CREATE TABLE sys_dict  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  parent_id bigint NULL DEFAULT 0,
  code varchar(20) NOT NULL,
  label varchar(50) NOT NULL,
  value varchar(20) NULL DEFAULT NULL,
  sort integer NULL DEFAULT 1,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON COLUMN sys_dict.id IS '数据id';
COMMENT ON COLUMN sys_dict.tenant_id IS '租户编码';
COMMENT ON COLUMN sys_dict.parent_id IS '父字典id';
COMMENT ON COLUMN sys_dict.code IS '字典码';
COMMENT ON COLUMN sys_dict.label IS '字典标签';
COMMENT ON COLUMN sys_dict.value IS '字典值';
COMMENT ON COLUMN sys_dict.sort IS '显示顺序';
COMMENT ON COLUMN sys_dict.create_user IS '创建人';
COMMENT ON COLUMN sys_dict.create_time IS '创建时间';
COMMENT ON COLUMN sys_dict.update_user IS '更新人';
COMMENT ON COLUMN sys_dict.update_time IS '更新时间';
COMMENT ON COLUMN sys_dict.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE sys_dict IS '字典数据表';


-- ----------------------------
-- Records of sys_dict
-- ----------------------------
INSERT INTO sys_dict VALUES (1615182240870256642, '000000', 0, '000000_GENDER', '性别', NULL, 1, NULL, '2023-01-17 11:00:30', NULL, '2023-01-17 11:00:30', 0);
INSERT INTO sys_dict VALUES (1615183549589561346, '000000', 0, '000000_DISABLE', '禁用状态', NULL, 1, NULL, '2023-01-17 11:05:42', NULL, '2023-01-17 11:34:22', 0);
INSERT INTO sys_dict VALUES (1615184738158788609, '000000', 1615183549589561346, '000000_DISABLE', '未禁用', '1', 1, NULL, '2023-01-17 11:10:25', NULL, '2023-01-17 11:10:25', 0);
INSERT INTO sys_dict VALUES (1615184784711368705, '000000', 1615183549589561346, '000000_DISABLE', '已禁用', '0', 1, NULL, '2023-01-17 11:10:36', NULL, '2023-01-17 11:11:06', 0);

-- ----------------------------
-- Table structure for sys_menu
-- ----------------------------
DROP TABLE IF EXISTS sys_menu;
CREATE TABLE sys_menu  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  parent_id bigint NULL DEFAULT 0,
  name varchar(50) NOT NULL,
  type smallint NOT NULL,
  icon varchar(30) NULL DEFAULT NULL,
  path varchar(100) NULL DEFAULT NULL,
  component varchar(100) NULL DEFAULT NULL,
  perms varchar(100) NULL DEFAULT NULL,
  is_show smallint NULL DEFAULT 1,
  is_frame smallint NULL DEFAULT 0,
  is_cache smallint NULL DEFAULT 0,
  status smallint NULL DEFAULT 1,
  sort integer NULL DEFAULT 1,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON COLUMN sys_menu.id IS '数据id';
COMMENT ON COLUMN sys_menu.tenant_id IS '租户编码';
COMMENT ON COLUMN sys_menu.parent_id IS '父菜单id';
COMMENT ON COLUMN sys_menu.name IS '菜单名称';
COMMENT ON COLUMN sys_menu.type IS '菜单类型 0=目录 1=菜单 2=按钮';
COMMENT ON COLUMN sys_menu.icon IS '菜单图标';
COMMENT ON COLUMN sys_menu.path IS '路由地址';
COMMENT ON COLUMN sys_menu.component IS '组件路径';
COMMENT ON COLUMN sys_menu.perms IS '权限标识';
COMMENT ON COLUMN sys_menu.is_show IS '是否显示 0=隐藏 1=显示';
COMMENT ON COLUMN sys_menu.is_frame IS '是否为外链 0=否 1=是';
COMMENT ON COLUMN sys_menu.is_cache IS '是否缓存 0=不缓存 1=缓存';
COMMENT ON COLUMN sys_menu.status IS '菜单状态 0=停用 1=正常';
COMMENT ON COLUMN sys_menu.sort IS '显示顺序';
COMMENT ON COLUMN sys_menu.create_user IS '创建人';
COMMENT ON COLUMN sys_menu.create_time IS '创建时间';
COMMENT ON COLUMN sys_menu.update_user IS '更新人';
COMMENT ON COLUMN sys_menu.update_time IS '更新时间';
COMMENT ON COLUMN sys_menu.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE sys_menu IS '菜单权限表';


-- ----------------------------
-- Records of sys_menu
-- ----------------------------

-- ----------------------------
-- Table structure for sys_post
-- ----------------------------
DROP TABLE IF EXISTS sys_post;
CREATE TABLE sys_post  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  code varchar(20) NOT NULL,
  name varchar(50) NOT NULL,
  status smallint NULL DEFAULT 1,
  sort integer NULL DEFAULT 1,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON COLUMN sys_post.id IS '数据id';
COMMENT ON COLUMN sys_post.tenant_id IS '租户编码';
COMMENT ON COLUMN sys_post.code IS '岗位编码';
COMMENT ON COLUMN sys_post.name IS '岗位名称';
COMMENT ON COLUMN sys_post.status IS '岗位状态 0=停用 1=正常';
COMMENT ON COLUMN sys_post.sort IS '显示顺序';
COMMENT ON COLUMN sys_post.create_user IS '创建人';
COMMENT ON COLUMN sys_post.create_time IS '创建时间';
COMMENT ON COLUMN sys_post.update_user IS '更新人';
COMMENT ON COLUMN sys_post.update_time IS '更新时间';
COMMENT ON COLUMN sys_post.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE sys_post IS '岗位信息表';


-- ----------------------------
-- Records of sys_post
-- ----------------------------
INSERT INTO sys_post VALUES (1659421348215566337, '000000', 'BRDE', '后端研发工程师', 1, 1, 1604755687527075842, '2023-05-19 12:50:55', 1604755687527075842, '2025-07-21 10:48:05', 0);
INSERT INTO sys_post VALUES (1659421438896418817, '000000', 'FRDE', '前端研发工程师', 1, 2, 1604755687527075842, '2023-05-19 12:51:16', 1604755687527075842, '2025-07-21 10:48:02', 0);

-- ----------------------------
-- Table structure for sys_region
-- ----------------------------
DROP TABLE IF EXISTS sys_region;
CREATE TABLE sys_region  (
  id bigint NOT NULL,
  parent_id bigint NOT NULL DEFAULT 0,
  code varchar(32) NOT NULL,
  name varchar(128) NOT NULL,
  sort integer NULL DEFAULT 1,
  status smallint NULL DEFAULT 1,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON COLUMN sys_region.id IS '数据id';
COMMENT ON COLUMN sys_region.parent_id IS '父级区域ID';
COMMENT ON COLUMN sys_region.code IS '区域编码';
COMMENT ON COLUMN sys_region.name IS '区域名称';
COMMENT ON COLUMN sys_region.sort IS '排序';
COMMENT ON COLUMN sys_region.status IS '状态 0=禁用 1=正常';
COMMENT ON COLUMN sys_region.create_user IS '创建人';
COMMENT ON COLUMN sys_region.create_time IS '创建时间';
COMMENT ON COLUMN sys_region.update_user IS '更新人';
COMMENT ON COLUMN sys_region.update_time IS '更新时间';
COMMENT ON COLUMN sys_region.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE sys_region IS '区域表';


-- ----------------------------
-- Records of sys_region
-- ----------------------------

-- ----------------------------
-- Table structure for sys_role
-- ----------------------------
DROP TABLE IF EXISTS sys_role;
CREATE TABLE sys_role  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  code varchar(20) NOT NULL,
  name varchar(50) NOT NULL,
  status smallint NULL DEFAULT 1,
  data_scope smallint NULL DEFAULT 1,
  sort integer NULL DEFAULT 1,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON COLUMN sys_role.id IS '数据id';
COMMENT ON COLUMN sys_role.tenant_id IS '租户编码';
COMMENT ON COLUMN sys_role.code IS '角色编码';
COMMENT ON COLUMN sys_role.name IS '角色名称';
COMMENT ON COLUMN sys_role.status IS '角色状态 0=停用 1=正常';
COMMENT ON COLUMN sys_role.data_scope IS '数据范围 1=全部 2=自定义 3=本部门 4=本部门及以下 5=仅本人';
COMMENT ON COLUMN sys_role.sort IS '显示顺序';
COMMENT ON COLUMN sys_role.create_user IS '创建人';
COMMENT ON COLUMN sys_role.create_time IS '创建时间';
COMMENT ON COLUMN sys_role.update_user IS '更新人';
COMMENT ON COLUMN sys_role.update_time IS '更新时间';
COMMENT ON COLUMN sys_role.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE sys_role IS '角色信息表';


-- ----------------------------
-- Records of sys_role
-- ----------------------------
INSERT INTO sys_role VALUES (0, '000000', 'admin', '超级管理员', 1, 1, 1, 1604755687527075842, '2023-01-18 09:35:49', 1604755687527075842, '2023-01-18 09:36:36', 0);
INSERT INTO sys_role VALUES (1996485223662026754, '000000', 'user', '普通管理员', 1, 1, 2, 1604755687527075842, '2025-12-04 15:42:25', 1604755687527075842, '2025-12-04 15:42:25', 0);

-- ----------------------------
-- Table structure for sys_role_menu
-- ----------------------------
DROP TABLE IF EXISTS sys_role_menu;
CREATE TABLE sys_role_menu  (
  role_id bigint NOT NULL,
  menu_id bigint NOT NULL
);
COMMENT ON COLUMN sys_role_menu.role_id IS '角色id';
COMMENT ON COLUMN sys_role_menu.menu_id IS '菜单id';
COMMENT ON TABLE sys_role_menu IS '角色和菜单关联表';


-- ----------------------------
-- Records of sys_role_menu
-- ----------------------------

-- ----------------------------
-- Table structure for sys_role_dept
-- ----------------------------
DROP TABLE IF EXISTS sys_role_dept;
CREATE TABLE sys_role_dept  (
  role_id bigint NOT NULL,
  dept_id bigint NOT NULL,
  PRIMARY KEY (role_id, dept_id)
);
COMMENT ON COLUMN sys_role_dept.role_id IS '角色id';
COMMENT ON COLUMN sys_role_dept.dept_id IS '部门id';
COMMENT ON TABLE sys_role_dept IS '角色和部门关联表';


-- ----------------------------
-- Records of sys_role_dept
-- ----------------------------

-- ----------------------------
-- Table structure for sys_tenant
-- ----------------------------
DROP TABLE IF EXISTS sys_tenant;
CREATE TABLE sys_tenant  (
  id bigint NOT NULL,
  code varchar(12) NOT NULL,
  name varchar(20) NOT NULL,
  status smallint NULL DEFAULT 1,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON COLUMN sys_tenant.id IS '数据id';
COMMENT ON COLUMN sys_tenant.code IS '租户编码';
COMMENT ON COLUMN sys_tenant.name IS '租户名称';
COMMENT ON COLUMN sys_tenant.status IS '租户状态 0=禁用 1=正常';
COMMENT ON COLUMN sys_tenant.create_user IS '创建人';
COMMENT ON COLUMN sys_tenant.create_time IS '创建时间';
COMMENT ON COLUMN sys_tenant.update_user IS '更新人';
COMMENT ON COLUMN sys_tenant.update_time IS '更新时间';
COMMENT ON COLUMN sys_tenant.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE sys_tenant IS '租户表';


-- ----------------------------
-- Records of sys_tenant
-- ----------------------------
INSERT INTO sys_tenant VALUES (1656127495437996034, '000000', '默认租户', 1, 1604755687527075842, '2023-05-10 10:42:19', 1604755687527075842, '2025-07-21 10:50:39', 0);

-- ----------------------------
-- Table structure for sys_user
-- ----------------------------
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  account varchar(15) NOT NULL,
  password varchar(60) NOT NULL,
  nickname varchar(20) NOT NULL,
  avatar varchar(255) NULL DEFAULT NULL,
  email varchar(30) NULL DEFAULT NULL,
  phone varchar(20) NULL DEFAULT NULL,
  birthday date NULL DEFAULT NULL,
  gender smallint NULL DEFAULT NULL,
  address varchar(255) NULL DEFAULT NULL,
  is_super smallint NULL DEFAULT 0,
  status smallint NULL DEFAULT 1,
  dept_id varchar(255) NULL DEFAULT NULL,
  post_id varchar(255) NULL DEFAULT NULL,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT uk_tenant_account UNIQUE (tenant_id, account)
);
COMMENT ON COLUMN sys_user.id IS '数据id';
COMMENT ON COLUMN sys_user.tenant_id IS '租户编码';
COMMENT ON COLUMN sys_user.account IS '账号';
COMMENT ON COLUMN sys_user.password IS '密码';
COMMENT ON COLUMN sys_user.nickname IS '昵称';
COMMENT ON COLUMN sys_user.avatar IS '头像';
COMMENT ON COLUMN sys_user.email IS '邮箱';
COMMENT ON COLUMN sys_user.phone IS '手机号码';
COMMENT ON COLUMN sys_user.birthday IS '生日';
COMMENT ON COLUMN sys_user.gender IS '性别 1=男 2=女';
COMMENT ON COLUMN sys_user.address IS '地址';
COMMENT ON COLUMN sys_user.is_super IS '超级管理员 0=否 1=是';
COMMENT ON COLUMN sys_user.status IS '账号状态 0=禁用 1=正常';
COMMENT ON COLUMN sys_user.dept_id IS '所属部门id';
COMMENT ON COLUMN sys_user.post_id IS '在职岗位id';
COMMENT ON COLUMN sys_user.create_user IS '创建人';
COMMENT ON COLUMN sys_user.create_time IS '创建时间';
COMMENT ON COLUMN sys_user.update_user IS '更新人';
COMMENT ON COLUMN sys_user.update_time IS '更新时间';
COMMENT ON COLUMN sys_user.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE sys_user IS '用户信息表';


-- ----------------------------
-- Records of sys_user
-- ----------------------------
INSERT INTO sys_user VALUES (1604755687527075842, '000000', 'admin', '$2a$10$1zdxmx1MTwumiYqJlWTH1OANjWWOAlWMkAOxiIOAZOvFdLbL9JBWa', '超级管理员', 'https://cdn4.iconfinder.com/data/icons/avatars-xmas-giveaway/128/man_male_avatar_portrait-128.png', NULL, NULL, NULL, 1, NULL, 1, 1, NULL, NULL, 1604755687527075842, '2022-12-19 16:29:05', 1604755687527075842, '2023-05-21 14:42:54', 0);

-- ----------------------------
-- Table structure for sys_user_role
-- ----------------------------
DROP TABLE IF EXISTS sys_user_role;
CREATE TABLE sys_user_role  (
  user_id bigint NOT NULL,
  role_id bigint NOT NULL
);
COMMENT ON COLUMN sys_user_role.user_id IS '用户id';
COMMENT ON COLUMN sys_user_role.role_id IS '角色id';
COMMENT ON TABLE sys_user_role IS '用户和角色关联表';


-- ----------------------------
-- Records of sys_user_role
-- ----------------------------
INSERT INTO sys_user_role VALUES (1604755687527075842, 0);

-- ----------------------------
