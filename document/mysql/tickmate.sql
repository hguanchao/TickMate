/*
 TickMate 系统库初始化脚本（自 Matps 拆分：仅保留 sys_* 系统表，业务表由 M1 建表脚本提供）
 Source Server Type    : MySQL
 Source Schema         : tickmate
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;
-- Table structure for sys_config
-- ----------------------------
DROP TABLE IF EXISTS `sys_config`;
CREATE TABLE `sys_config`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '配置名称',
  `code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '配置键名',
  `value` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '配置键值',
  `is_internal` tinyint NULL DEFAULT 0 COMMENT '是否系统内置 0=否 1=是',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统配置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_config
-- ----------------------------
INSERT INTO `sys_config` VALUES (2037330000000000101, '000000', '默认密码', 'SYS_DEFAULT_PASSWORD', '123456', 1, 1604755687527075842, '2026-03-27 22:30:00', 1604755687527075842, '2026-03-27 22:30:00', 0);

-- ----------------------------
-- Table structure for sys_dept
-- ----------------------------
DROP TABLE IF EXISTS `sys_dept`;
CREATE TABLE `sys_dept`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `parent_id` bigint NULL DEFAULT 0 COMMENT '父部门id',
  `ancestors` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '祖级列表',
  `code` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '部门编码',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '部门名称',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '部门状态 0=禁用 1=正常',
  `sort` int NULL DEFAULT 1 COMMENT '显示顺序',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '部门表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_dept
-- ----------------------------
INSERT INTO `sys_dept` VALUES (1651886721766735873, '000000', 0, NULL, 'HR', '人力资源部', 1, 1, 1604755687527075842, '2023-04-28 17:51:00', 1604755687527075842, '2026-03-21 15:07:15', 0);
INSERT INTO `sys_dept` VALUES (1947122268785094658, '000000', 0, NULL, 'CW', '财务部', 1, 2, 1604755687527075842, '2025-07-21 10:31:39', 1604755687527075842, '2025-07-21 10:31:44', 0);
INSERT INTO `sys_dept` VALUES (1947122356555100162, '000000', 0, NULL, 'JS', '技术部', 1, 3, 1604755687527075842, '2025-07-21 10:32:00', 1604755687527075842, '2025-07-21 10:32:05', 0);
INSERT INTO `sys_dept` VALUES (1947122440822861825, '000000', 0, NULL, 'SC', '市场部', 1, 4, 1604755687527075842, '2025-07-21 10:32:20', 1604755687527075842, '2025-07-21 10:32:20', 0);
INSERT INTO `sys_dept` VALUES (1947122504500785153, '000000', 0, NULL, 'SS', '销售部', 1, 5, 1604755687527075842, '2025-07-21 10:32:36', 1604755687527075842, '2025-07-21 10:32:40', 0);
INSERT INTO `sys_dept` VALUES (1947122620343267329, '000000', 0, NULL, 'RD', '研发部', 1, 6, 1604755687527075842, '2025-07-21 10:33:03', 1604755687527075842, '2025-07-21 10:33:03', 0);
INSERT INTO `sys_dept` VALUES (1947124125297291265, '000000', 1947122620343267329, '1947122620343267329', 'SRDC', '软件研发中心', 1, 1, 1604755687527075842, '2025-07-21 10:39:02', 1604755687527075842, '2025-07-21 10:39:02', 0);
INSERT INTO `sys_dept` VALUES (1947125325874868226, '000000', 1947124125297291265, '1947122620343267329,1947124125297291265', 'BDEV', '后端开发组', 1, 1, 1604755687527075842, '2025-07-21 10:43:48', 1604755687527075842, '2025-07-21 10:43:48', 0);
INSERT INTO `sys_dept` VALUES (1947125427007926273, '000000', 1947124125297291265, '1947122620343267329,1947124125297291265', 'FDEV', '前端开发组', 1, 2, 1604755687527075842, '2025-07-21 10:44:12', 1604755687527075842, '2025-07-21 10:44:12', 0);
INSERT INTO `sys_dept` VALUES (1947125536223408129, '000000', 1947124125297291265, '1947122620343267329,1947124125297291265', 'MDEV', '移动端开发组', 1, 3, 1604755687527075842, '2025-07-21 10:44:38', 1604755687527075842, '2025-07-21 10:44:38', 0);
INSERT INTO `sys_dept` VALUES (1947125741438119938, '000000', 1947122356555100162, '1947122356555100162', 'OPS', '运维中心', 1, 1, 1604755687527075842, '2025-07-21 10:45:27', 1604755687527075842, '2025-07-21 10:45:27', 0);
INSERT INTO `sys_dept` VALUES (1947125868479393793, '000000', 1947122356555100162, '1947122356555100162', 'ISD', '信息安全部', 1, 2, 1604755687527075842, '2025-07-21 10:45:58', 1604755687527075842, '2025-07-21 10:45:58', 0);
INSERT INTO `sys_dept` VALUES (1947125981503303681, '000000', 1947122356555100162, '1947122356555100162', 'ITS', 'IT支持', 1, 3, 1604755687527075842, '2025-07-21 10:46:25', 1604755687527075842, '2025-07-21 10:46:25', 0);

-- ----------------------------
-- Table structure for sys_dict
-- ----------------------------
DROP TABLE IF EXISTS `sys_dict`;
CREATE TABLE `sys_dict`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `parent_id` bigint NULL DEFAULT 0 COMMENT '父字典id',
  `code` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '字典码',
  `label` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '字典标签',
  `value` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '字典值',
  `sort` int NULL DEFAULT 1 COMMENT '显示顺序',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '字典数据表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_dict
-- ----------------------------
INSERT INTO `sys_dict` VALUES (1615182240870256642, '000000', 0, '000000_GENDER', '性别', NULL, 1, NULL, '2023-01-17 11:00:30', NULL, '2023-01-17 11:00:30', 0);
INSERT INTO `sys_dict` VALUES (1615183549589561346, '000000', 0, '000000_DISABLE', '禁用状态', NULL, 1, NULL, '2023-01-17 11:05:42', NULL, '2023-01-17 11:34:22', 0);
INSERT INTO `sys_dict` VALUES (1615184738158788609, '000000', 1615183549589561346, '000000_DISABLE', '未禁用', '1', 1, NULL, '2023-01-17 11:10:25', NULL, '2023-01-17 11:10:25', 0);
INSERT INTO `sys_dict` VALUES (1615184784711368705, '000000', 1615183549589561346, '000000_DISABLE', '已禁用', '0', 1, NULL, '2023-01-17 11:10:36', NULL, '2023-01-17 11:11:06', 0);

-- ----------------------------
-- Table structure for sys_menu
-- ----------------------------
DROP TABLE IF EXISTS `sys_menu`;
CREATE TABLE `sys_menu`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `parent_id` bigint NULL DEFAULT 0 COMMENT '父菜单id',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '菜单名称',
  `type` tinyint(1) NOT NULL COMMENT '菜单类型 0=目录 1=菜单 2=按钮',
  `icon` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '菜单图标',
  `path` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '路由地址',
  `component` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '组件路径',
  `perms` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '权限标识',
  `is_show` tinyint(1) NULL DEFAULT 1 COMMENT '是否显示 0=隐藏 1=显示',
  `is_frame` tinyint(1) NULL DEFAULT 0 COMMENT '是否为外链 0=否 1=是',
  `is_cache` tinyint(1) NULL DEFAULT 0 COMMENT '是否缓存 0=不缓存 1=缓存',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '菜单状态 0=停用 1=正常',
  `sort` int NULL DEFAULT 1 COMMENT '显示顺序',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '菜单权限表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_menu
-- ----------------------------

-- ----------------------------
-- Table structure for sys_post
-- ----------------------------
DROP TABLE IF EXISTS `sys_post`;
CREATE TABLE `sys_post`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `code` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '岗位编码',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '岗位名称',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '岗位状态 0=停用 1=正常',
  `sort` int NULL DEFAULT 1 COMMENT '显示顺序',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '岗位信息表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_post
-- ----------------------------
INSERT INTO `sys_post` VALUES (1659421348215566337, '000000', 'BRDE', '后端研发工程师', 1, 1, 1604755687527075842, '2023-05-19 12:50:55', 1604755687527075842, '2025-07-21 10:48:05', 0);
INSERT INTO `sys_post` VALUES (1659421438896418817, '000000', 'FRDE', '前端研发工程师', 1, 2, 1604755687527075842, '2023-05-19 12:51:16', 1604755687527075842, '2025-07-21 10:48:02', 0);

-- ----------------------------
-- Table structure for sys_region
-- ----------------------------
DROP TABLE IF EXISTS `sys_region`;
CREATE TABLE `sys_region`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `parent_id` bigint NOT NULL DEFAULT 0 COMMENT '父级区域ID',
  `code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '区域编码',
  `name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '区域名称',
  `sort` int NULL DEFAULT 1 COMMENT '排序',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '状态 0=禁用 1=正常',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '区域表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_region
-- ----------------------------

-- ----------------------------
-- Table structure for sys_role
-- ----------------------------
DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `code` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色编码',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色名称',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '角色状态 0=停用 1=正常',
  `data_scope` tinyint(1) NULL DEFAULT 1 COMMENT '数据范围 1=全部 2=自定义 3=本部门 4=本部门及以下 5=仅本人',
  `sort` int NULL DEFAULT 1 COMMENT '显示顺序',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色信息表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_role
-- ----------------------------
INSERT INTO `sys_role` VALUES (0, '000000', 'admin', '超级管理员', 1, 1, 1, 1604755687527075842, '2023-01-18 09:35:49', 1604755687527075842, '2023-01-18 09:36:36', 0);
INSERT INTO `sys_role` VALUES (1996485223662026754, '000000', 'user', '普通管理员', 1, 1, 2, 1604755687527075842, '2025-12-04 15:42:25', 1604755687527075842, '2025-12-04 15:42:25', 0);

-- ----------------------------
-- Table structure for sys_role_menu
-- ----------------------------
DROP TABLE IF EXISTS `sys_role_menu`;
CREATE TABLE `sys_role_menu`  (
  `role_id` bigint NOT NULL COMMENT '角色id',
  `menu_id` bigint NOT NULL COMMENT '菜单id'
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色和菜单关联表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_role_menu
-- ----------------------------

-- ----------------------------
-- Table structure for sys_role_dept
-- ----------------------------
DROP TABLE IF EXISTS `sys_role_dept`;
CREATE TABLE `sys_role_dept`  (
  `role_id` bigint NOT NULL COMMENT '角色id',
  `dept_id` bigint NOT NULL COMMENT '部门id',
  PRIMARY KEY (`role_id`, `dept_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色和部门关联表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_role_dept
-- ----------------------------

-- ----------------------------
-- Table structure for sys_tenant
-- ----------------------------
DROP TABLE IF EXISTS `sys_tenant`;
CREATE TABLE `sys_tenant`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `code` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `name` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户名称',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '租户状态 0=禁用 1=正常',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '租户表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_tenant
-- ----------------------------
INSERT INTO `sys_tenant` VALUES (1656127495437996034, '000000', '默认租户', 1, 1604755687527075842, '2023-05-10 10:42:19', 1604755687527075842, '2025-07-21 10:50:39', 0);

-- ----------------------------
-- Table structure for sys_user
-- ----------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `account` varchar(15) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '账号',
  `password` varchar(60) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '密码',
  `nickname` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '昵称',
  `avatar` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '头像',
  `email` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '邮箱',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '手机号码',
  `birthday` date NULL DEFAULT NULL COMMENT '生日',
  `gender` tinyint(1) NULL DEFAULT NULL COMMENT '性别 1=男 2=女',
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '地址',
  `is_super` tinyint NULL DEFAULT 0 COMMENT '超级管理员 0=否 1=是',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '账号状态 0=禁用 1=正常',
  `dept_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '所属部门id',
  `post_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '在职岗位id',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_tenant_account`(`tenant_id` ASC, `account` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户信息表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_user
-- ----------------------------
INSERT INTO `sys_user` VALUES (1604755687527075842, '000000', 'admin', '$2a$10$1zdxmx1MTwumiYqJlWTH1OANjWWOAlWMkAOxiIOAZOvFdLbL9JBWa', '超级管理员', 'https://cdn4.iconfinder.com/data/icons/avatars-xmas-giveaway/128/man_male_avatar_portrait-128.png', NULL, NULL, NULL, 1, NULL, 1, 1, NULL, NULL, 1604755687527075842, '2022-12-19 16:29:05', 1604755687527075842, '2023-05-21 14:42:54', 0);

-- ----------------------------
-- Table structure for sys_user_role
-- ----------------------------
DROP TABLE IF EXISTS `sys_user_role`;
CREATE TABLE `sys_user_role`  (
  `user_id` bigint NOT NULL COMMENT '用户id',
  `role_id` bigint NOT NULL COMMENT '角色id'
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户和角色关联表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sys_user_role
-- ----------------------------
INSERT INTO `sys_user_role` VALUES (1604755687527075842, 0);

-- ----------------------------
SET FOREIGN_KEY_CHECKS = 1;
