/*
 TickMate 业务表初始化脚本（M1，自需求文档第 8 章按 sys_* 风格落地）
 Source Schema         : tickmate

 设计说明（相对需求文档第 8 章的落地偏差，均为风格对齐 sys_* 的产物）：
 1. 主键统一雪花 bigint NOT NULL（非自增），配合 Mybatis-Plus assign_id（sys_* 同款）
 2. 全表补 tenant_id（单租户起步 '000000'，Q2 预留；sys_* 同款）
 3. 全表补 BaseEntity 审计字段：create_user/create_time/update_user/update_time/is_deleted
 4. ts_session.ticket_type_id 由「可空表示通用场次」改为 NOT NULL DEFAULT 0（0=通用场次），
    否则唯一索引在 NULL 时失效
 5. ts_ticket_type 补 combo_items_json（联票/套票组合明细，文档 8.2 未定义但 COMBO 需要）
 6. ts_order_visitor 补 id_card_type（证件类型，实名预约场景标配）
 7. 结构化 JSON 列使用 MySQL 原生 json 类型
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for ts_scenic_area
-- ----------------------------
DROP TABLE IF EXISTS `ts_scenic_area`;
CREATE TABLE `ts_scenic_area`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '景区编码（gugong/chimelong…）',
  `name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '景区名称',
  `city` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '所在城市',
  `level` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '景区等级（5A/4A…）',
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '景区地址',
  `open_time_desc` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '开闭园时间描述',
  `reservation_required` tinyint(1) NULL DEFAULT 0 COMMENT '是否需实名预约 0=否 1=是',
  `booking_lead_days` int NULL DEFAULT NULL COMMENT '提前放票天数',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '上架状态 0=下架 1=上架',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_tenant_code`(`tenant_id` ASC, `code` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '景区表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for ts_ticket_type
-- ----------------------------
DROP TABLE IF EXISTS `ts_ticket_type`;
CREATE TABLE `ts_ticket_type`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `scenic_id` bigint NOT NULL COMMENT '所属景区id',
  `name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '票种名称（成人票/儿童票/家庭套票/双园联票…）',
  `ticket_kind` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '票种类型 SINGLE=单票 COMBO=联票套票',
  `price_normal` decimal(10,2) NOT NULL COMMENT '平日价',
  `price_holiday` decimal(10,2) NOT NULL COMMENT '节假日价',
  `apply_rule` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '适用条件描述（身高/年龄/证件）',
  `apply_condition_json` json NULL COMMENT '结构化适用条件（type=HEIGHT/AGE/CERT, op, value）',
  `valid_type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '有效期类型 SAME_DAY=当日有效 AFTER_DAYS=购买后X天 FIXED_PERIOD=固定时段',
  `refund_type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '退改类型 NO_REFUND=不可退 FREE_REFUND=免费退 FEE_REFUND=扣费退',
  `combo_items_json` json NULL COMMENT '套票组合明细 [{ticketTypeId,quantity}]，ticket_kind=SINGLE 时为空',
  `pre_sale_days` int NULL DEFAULT NULL COMMENT '可预售天数',
  `per_order_limit` int NULL DEFAULT NULL COMMENT '每单限购数量',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '上架状态 0=下架 1=上架',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_scenic`(`scenic_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '票种表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for ts_session
-- ----------------------------
DROP TABLE IF EXISTS `ts_session`;
CREATE TABLE `ts_session`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `scenic_id` bigint NOT NULL COMMENT '景区id',
  `ticket_type_id` bigint NOT NULL DEFAULT 0 COMMENT '票种id（0=全票通用场次）',
  `visit_date` date NOT NULL COMMENT '游玩日期',
  `time_slot` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '场次时段（上午/下午/全天/09:00-12:00）',
  `holiday_flag` tinyint(1) NULL DEFAULT 0 COMMENT '是否节假日价 0=平日价 1=节假日价',
  `total_qty` int NOT NULL COMMENT '总库存',
  `remain_qty` int NOT NULL COMMENT '剩余库存（扣减带 remain_qty > 0 乐观条件）',
  `release_time` datetime NULL DEFAULT NULL COMMENT '放票时间',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '状态 0=停售 1=可售',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_session`(`tenant_id` ASC, `scenic_id` ASC, `ticket_type_id` ASC, `visit_date` ASC, `time_slot` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '分时场次与库存表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for ts_order
-- ----------------------------
DROP TABLE IF EXISTS `ts_order`;
CREATE TABLE `ts_order`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `order_no` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '订单号（TK+yyyyMMdd+序列）',
  `user_id` bigint NOT NULL COMMENT '下单用户id',
  `scenic_id` bigint NOT NULL COMMENT '景区id（冗余）',
  `scenic_name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '景区名称（冗余）',
  `visit_date` date NULL DEFAULT NULL COMMENT '游玩日期',
  `time_slot` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '场次时段',
  `total_amount` decimal(10,2) NOT NULL COMMENT '订单总额',
  `status` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '订单状态 PENDING_PAYMENT=待支付 PAID=已支付 USED=已使用 CANCELLED=已取消 REFUNDED=已退款 TIMEOUT=超时',
  `channel` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '下单渠道 WEB_CHAT/MCP/MATPS',
  `pay_type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '模拟支付方式',
  `pay_time` datetime NULL DEFAULT NULL COMMENT '支付时间',
  `idempotent_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '幂等键',
  `preview_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '来源预览单编号',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_order_no`(`tenant_id` ASC, `order_no` ASC) USING BTREE,
  UNIQUE INDEX `uk_idempotent_key`(`tenant_id` ASC, `idempotent_key` ASC) USING BTREE,
  INDEX `idx_user`(`user_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '订单表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for ts_order_item
-- ----------------------------
DROP TABLE IF EXISTS `ts_order_item`;
CREATE TABLE `ts_order_item`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `order_id` bigint NOT NULL COMMENT '订单id',
  `ticket_type_id` bigint NOT NULL COMMENT '票种id',
  `ticket_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '票种名称（冗余）',
  `unit_price` decimal(10,2) NOT NULL COMMENT '成交单价',
  `quantity` int NOT NULL COMMENT '购买数量',
  `subtotal` decimal(10,2) NOT NULL COMMENT '小计金额',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_order`(`order_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '订单明细表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for ts_order_visitor
-- ----------------------------
DROP TABLE IF EXISTS `ts_order_visitor`;
CREATE TABLE `ts_order_visitor`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `order_id` bigint NOT NULL COMMENT '订单id',
  `name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '游客姓名',
  `id_card_type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'ID_CARD' COMMENT '证件类型 ID_CARD=身份证 PASSPORT=护照',
  `id_card_no` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '证件号（AES 加密存储，展示脱敏 110***********1234）',
  `visitor_type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '游客类型 ADULT=成人 CHILD=儿童 STUDENT=学生 SENIOR=老人',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_order`(`order_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '订单实名游客表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for ts_refund_rule
-- ----------------------------
DROP TABLE IF EXISTS `ts_refund_rule`;
CREATE TABLE `ts_refund_rule`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `ticket_type_id` bigint NOT NULL COMMENT '票种id',
  `days_before` int NOT NULL COMMENT '提前天数下限（-1=已检票）',
  `refund_rate` decimal(4,2) NOT NULL COMMENT '退款比例（0.00-1.00）',
  `fee_desc` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '手续费说明',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_ticket`(`ticket_type_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '退改规则表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for ts_policy_doc
-- ----------------------------
DROP TABLE IF EXISTS `ts_policy_doc`;
CREATE TABLE `ts_policy_doc`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `scenic_id` bigint NOT NULL COMMENT '景区id',
  `doc_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '文档类型 TICKET=票务 RESERVATION=预约 REFUND=退改 NOTICE=公告 FAQ=常见问题',
  `title` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '文档标题',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '文档正文',
  `source_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '来源链接（RAG 引用）',
  `effective_date` date NOT NULL COMMENT '生效日期',
  `expire_date` date NULL DEFAULT NULL COMMENT '失效日期（空=长期有效）',
  `version` int NOT NULL DEFAULT 1 COMMENT '版本号',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '状态 0=草稿 1=已发布',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_scenic_type`(`scenic_id` ASC, `doc_type` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '政策文档表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for ts_chat_session
-- ----------------------------
DROP TABLE IF EXISTS `ts_chat_session`;
CREATE TABLE `ts_chat_session`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `session_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '会话编号',
  `user_id` bigint NOT NULL COMMENT '用户id',
  `title` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '会话标题',
  `status` tinyint(1) NULL DEFAULT 1 COMMENT '状态 0=已关闭 1=活跃',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_session_no`(`tenant_id` ASC, `session_no` ASC) USING BTREE,
  INDEX `idx_user`(`user_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '对话会话表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for ts_chat_message
-- ----------------------------
DROP TABLE IF EXISTS `ts_chat_message`;
CREATE TABLE `ts_chat_message`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `session_id` bigint NOT NULL COMMENT '会话id',
  `role` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色 USER=用户 ASSISTANT=助手 TOOL=工具',
  `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '消息内容',
  `tool_calls` json NULL COMMENT '工具调用记录',
  `prompt_tokens` int NULL DEFAULT NULL COMMENT '提示 tokens',
  `completion_tokens` int NULL DEFAULT NULL COMMENT '补全 tokens',
  `cost` decimal(10,4) NULL DEFAULT NULL COMMENT '本次调用成本',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_session`(`session_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '对话消息表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for ts_release_subscription
-- ----------------------------
DROP TABLE IF EXISTS `ts_release_subscription`;
CREATE TABLE `ts_release_subscription`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `user_id` bigint NOT NULL COMMENT '订阅用户id',
  `scenic_id` bigint NOT NULL COMMENT '景区id',
  `visit_date` date NOT NULL COMMENT '游玩日期',
  `time_slot` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '场次时段（空=不限场次）',
  `channel` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '提醒渠道 SSE_PUSH/WEBHOOK',
  `status` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '状态 ACTIVE=生效中 TRIGGERED=已提醒 CANCELLED=已取消',
  `last_check_time` datetime NULL DEFAULT NULL COMMENT '最近检查时间',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user`(`user_id` ASC) USING BTREE,
  INDEX `idx_scenic_date`(`scenic_id` ASC, `visit_date` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '放票订阅表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for ts_eval_case
-- ----------------------------
DROP TABLE IF EXISTS `ts_eval_case`;
CREATE TABLE `ts_eval_case`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `scenic_id` bigint NULL DEFAULT NULL COMMENT '景区id（通用评测题为空）',
  `question` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '评测问题',
  `expected_answer` varchar(1024) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '期望答案要点',
  `expected_source_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '期望引用来源',
  `category` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '评测分类 POLICY=政策 PRICE=价格 COMBO=组合 ORDER=订单 REFUND=退改',
  `enabled` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用 0=否 1=是',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '评测集表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for ts_order_preview
-- ----------------------------
DROP TABLE IF EXISTS `ts_order_preview`;
CREATE TABLE `ts_order_preview`  (
  `id` bigint NOT NULL COMMENT '数据id',
  `tenant_id` varchar(12) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '租户编码',
  `preview_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '预览单编号',
  `user_id` bigint NOT NULL COMMENT '用户id',
  `payload` json NOT NULL COMMENT '票种组合与计价快照',
  `total_amount` decimal(10,2) NOT NULL COMMENT '预览总额',
  `idempotent_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '幂等键（确认下单时透传订单表）',
  `expire_time` datetime NOT NULL COMMENT '过期时间',
  `status` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '状态 VALID=有效 CONFIRMED=已确认 EXPIRED=已过期',
  `create_user` bigint NULL DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_user` bigint NULL DEFAULT NULL COMMENT '更新人',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NULL DEFAULT 0 COMMENT '是否删除 0=否 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_preview_id`(`tenant_id` ASC, `preview_id` ASC) USING BTREE,
  INDEX `idx_user`(`user_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '订单预览表' ROW_FORMAT = DYNAMIC;

SET FOREIGN_KEY_CHECKS = 1;
