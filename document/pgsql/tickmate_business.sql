-- PostgreSQL 版脚本（由 document/mysql/tickmate_business.sql 转换生成，方言差异见脚本头）
-- 类型映射：tinyint(1)/tinyint→smallint、int→integer、datetime→timestamp、json→jsonb、decimal→numeric
-- 行内 COMMENT 与内联索引改为独立的 COMMENT ON / CREATE INDEX 语句；雪花主键无 AUTO_INCREMENT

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


-- ----------------------------
-- Table structure for ts_scenic_area
-- ----------------------------
DROP TABLE IF EXISTS ts_scenic_area;
CREATE TABLE ts_scenic_area  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  code varchar(64) NOT NULL,
  name varchar(128) NOT NULL,
  city varchar(64) NULL DEFAULT NULL,
  level varchar(16) NULL DEFAULT NULL,
  address varchar(255) NULL DEFAULT NULL,
  open_time_desc varchar(128) NULL DEFAULT NULL,
  reservation_required smallint NULL DEFAULT 0,
  booking_lead_days integer NULL DEFAULT NULL,
  status smallint NULL DEFAULT 1,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT uk_tenant_code UNIQUE (tenant_id, code)
);
COMMENT ON COLUMN ts_scenic_area.id IS '数据id';
COMMENT ON COLUMN ts_scenic_area.tenant_id IS '租户编码';
COMMENT ON COLUMN ts_scenic_area.code IS '景区编码（gugong/chimelong…）';
COMMENT ON COLUMN ts_scenic_area.name IS '景区名称';
COMMENT ON COLUMN ts_scenic_area.city IS '所在城市';
COMMENT ON COLUMN ts_scenic_area.level IS '景区等级（5A/4A…）';
COMMENT ON COLUMN ts_scenic_area.address IS '景区地址';
COMMENT ON COLUMN ts_scenic_area.open_time_desc IS '开闭园时间描述';
COMMENT ON COLUMN ts_scenic_area.reservation_required IS '是否需实名预约 0=否 1=是';
COMMENT ON COLUMN ts_scenic_area.booking_lead_days IS '提前放票天数';
COMMENT ON COLUMN ts_scenic_area.status IS '上架状态 0=下架 1=上架';
COMMENT ON COLUMN ts_scenic_area.create_user IS '创建人';
COMMENT ON COLUMN ts_scenic_area.create_time IS '创建时间';
COMMENT ON COLUMN ts_scenic_area.update_user IS '更新人';
COMMENT ON COLUMN ts_scenic_area.update_time IS '更新时间';
COMMENT ON COLUMN ts_scenic_area.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE ts_scenic_area IS '景区表';


-- ----------------------------
-- Table structure for ts_ticket_type
-- ----------------------------
DROP TABLE IF EXISTS ts_ticket_type;
CREATE TABLE ts_ticket_type  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  scenic_id bigint NOT NULL,
  name varchar(64) NOT NULL,
  ticket_kind varchar(16) NOT NULL,
  price_normal numeric(10,2) NOT NULL,
  price_holiday numeric(10,2) NOT NULL,
  apply_rule varchar(512) NULL DEFAULT NULL,
  apply_condition_json jsonb NULL,
  valid_type varchar(16) NOT NULL,
  refund_type varchar(16) NOT NULL,
  combo_items_json jsonb NULL,
  pre_sale_days integer NULL DEFAULT NULL,
  per_order_limit integer NULL DEFAULT NULL,
  status smallint NULL DEFAULT 1,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON COLUMN ts_ticket_type.id IS '数据id';
COMMENT ON COLUMN ts_ticket_type.tenant_id IS '租户编码';
COMMENT ON COLUMN ts_ticket_type.scenic_id IS '所属景区id';
COMMENT ON COLUMN ts_ticket_type.name IS '票种名称（成人票/儿童票/家庭套票/双园联票…）';
COMMENT ON COLUMN ts_ticket_type.ticket_kind IS '票种类型 SINGLE=单票 COMBO=联票套票';
COMMENT ON COLUMN ts_ticket_type.price_normal IS '平日价';
COMMENT ON COLUMN ts_ticket_type.price_holiday IS '节假日价';
COMMENT ON COLUMN ts_ticket_type.apply_rule IS '适用条件描述（身高/年龄/证件）';
COMMENT ON COLUMN ts_ticket_type.apply_condition_json IS '结构化适用条件（type=HEIGHT/AGE/CERT, op, value）';
COMMENT ON COLUMN ts_ticket_type.valid_type IS '有效期类型 SAME_DAY=当日有效 AFTER_DAYS=购买后X天 FIXED_PERIOD=固定时段';
COMMENT ON COLUMN ts_ticket_type.refund_type IS '退改类型 NO_REFUND=不可退 FREE_REFUND=免费退 FEE_REFUND=扣费退';
COMMENT ON COLUMN ts_ticket_type.combo_items_json IS '套票组合明细 [{ticketTypeId,quantity}]，ticket_kind=SINGLE 时为空';
COMMENT ON COLUMN ts_ticket_type.pre_sale_days IS '可预售天数';
COMMENT ON COLUMN ts_ticket_type.per_order_limit IS '每单限购数量';
COMMENT ON COLUMN ts_ticket_type.status IS '上架状态 0=下架 1=上架';
COMMENT ON COLUMN ts_ticket_type.create_user IS '创建人';
COMMENT ON COLUMN ts_ticket_type.create_time IS '创建时间';
COMMENT ON COLUMN ts_ticket_type.update_user IS '更新人';
COMMENT ON COLUMN ts_ticket_type.update_time IS '更新时间';
COMMENT ON COLUMN ts_ticket_type.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE ts_ticket_type IS '票种表';
CREATE INDEX idx_scenic ON ts_ticket_type (scenic_id);


-- ----------------------------
-- Table structure for ts_session
-- ----------------------------
DROP TABLE IF EXISTS ts_session;
CREATE TABLE ts_session  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  scenic_id bigint NOT NULL,
  ticket_type_id bigint NOT NULL DEFAULT 0,
  visit_date date NOT NULL,
  time_slot varchar(32) NOT NULL,
  holiday_flag smallint NULL DEFAULT 0,
  total_qty integer NOT NULL,
  remain_qty integer NOT NULL,
  release_time timestamp NULL DEFAULT NULL,
  status smallint NULL DEFAULT 1,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT uk_session UNIQUE (tenant_id, scenic_id, ticket_type_id, visit_date, time_slot)
);
COMMENT ON COLUMN ts_session.id IS '数据id';
COMMENT ON COLUMN ts_session.tenant_id IS '租户编码';
COMMENT ON COLUMN ts_session.scenic_id IS '景区id';
COMMENT ON COLUMN ts_session.ticket_type_id IS '票种id（0=全票通用场次）';
COMMENT ON COLUMN ts_session.visit_date IS '游玩日期';
COMMENT ON COLUMN ts_session.time_slot IS '场次时段（上午/下午/全天/09:00-12:00）';
COMMENT ON COLUMN ts_session.holiday_flag IS '是否节假日价 0=平日价 1=节假日价';
COMMENT ON COLUMN ts_session.total_qty IS '总库存';
COMMENT ON COLUMN ts_session.remain_qty IS '剩余库存（扣减带 remain_qty > 0 乐观条件）';
COMMENT ON COLUMN ts_session.release_time IS '放票时间';
COMMENT ON COLUMN ts_session.status IS '状态 0=停售 1=可售';
COMMENT ON COLUMN ts_session.create_user IS '创建人';
COMMENT ON COLUMN ts_session.create_time IS '创建时间';
COMMENT ON COLUMN ts_session.update_user IS '更新人';
COMMENT ON COLUMN ts_session.update_time IS '更新时间';
COMMENT ON COLUMN ts_session.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE ts_session IS '分时场次与库存表';


-- ----------------------------
-- Table structure for ts_order
-- ----------------------------
DROP TABLE IF EXISTS ts_order;
CREATE TABLE ts_order  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  order_no varchar(32) NOT NULL,
  user_id bigint NOT NULL,
  scenic_id bigint NOT NULL,
  scenic_name varchar(128) NULL DEFAULT NULL,
  visit_date date NULL DEFAULT NULL,
  time_slot varchar(32) NULL DEFAULT NULL,
  total_amount numeric(10,2) NOT NULL,
  status varchar(16) NOT NULL,
  channel varchar(16) NOT NULL,
  pay_type varchar(16) NULL DEFAULT NULL,
  pay_time timestamp NULL DEFAULT NULL,
  idempotent_key varchar(64) NOT NULL,
  preview_id varchar(64) NULL DEFAULT NULL,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT uk_order_no UNIQUE (tenant_id, order_no),
  CONSTRAINT uk_idempotent_key UNIQUE (tenant_id, idempotent_key)
);
COMMENT ON COLUMN ts_order.id IS '数据id';
COMMENT ON COLUMN ts_order.tenant_id IS '租户编码';
COMMENT ON COLUMN ts_order.order_no IS '订单号（TK+yyyyMMdd+序列）';
COMMENT ON COLUMN ts_order.user_id IS '下单用户id';
COMMENT ON COLUMN ts_order.scenic_id IS '景区id（冗余）';
COMMENT ON COLUMN ts_order.scenic_name IS '景区名称（冗余）';
COMMENT ON COLUMN ts_order.visit_date IS '游玩日期';
COMMENT ON COLUMN ts_order.time_slot IS '场次时段';
COMMENT ON COLUMN ts_order.total_amount IS '订单总额';
COMMENT ON COLUMN ts_order.status IS '订单状态 PENDING_PAYMENT=待支付 PAID=已支付 USED=已使用 CANCELLED=已取消 REFUNDED=已退款 TIMEOUT=超时';
COMMENT ON COLUMN ts_order.channel IS '下单渠道 WEB_CHAT/MCP/MATPS';
COMMENT ON COLUMN ts_order.pay_type IS '模拟支付方式';
COMMENT ON COLUMN ts_order.pay_time IS '支付时间';
COMMENT ON COLUMN ts_order.idempotent_key IS '幂等键';
COMMENT ON COLUMN ts_order.preview_id IS '来源预览单编号';
COMMENT ON COLUMN ts_order.create_user IS '创建人';
COMMENT ON COLUMN ts_order.create_time IS '创建时间';
COMMENT ON COLUMN ts_order.update_user IS '更新人';
COMMENT ON COLUMN ts_order.update_time IS '更新时间';
COMMENT ON COLUMN ts_order.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE ts_order IS '订单表';
CREATE INDEX idx_user ON ts_order (user_id);


-- ----------------------------
-- Table structure for ts_order_item
-- ----------------------------
DROP TABLE IF EXISTS ts_order_item;
CREATE TABLE ts_order_item  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  order_id bigint NOT NULL,
  ticket_type_id bigint NOT NULL,
  ticket_name varchar(64) NULL DEFAULT NULL,
  unit_price numeric(10,2) NOT NULL,
  quantity integer NOT NULL,
  subtotal numeric(10,2) NOT NULL,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON COLUMN ts_order_item.id IS '数据id';
COMMENT ON COLUMN ts_order_item.tenant_id IS '租户编码';
COMMENT ON COLUMN ts_order_item.order_id IS '订单id';
COMMENT ON COLUMN ts_order_item.ticket_type_id IS '票种id';
COMMENT ON COLUMN ts_order_item.ticket_name IS '票种名称（冗余）';
COMMENT ON COLUMN ts_order_item.unit_price IS '成交单价';
COMMENT ON COLUMN ts_order_item.quantity IS '购买数量';
COMMENT ON COLUMN ts_order_item.subtotal IS '小计金额';
COMMENT ON COLUMN ts_order_item.create_user IS '创建人';
COMMENT ON COLUMN ts_order_item.create_time IS '创建时间';
COMMENT ON COLUMN ts_order_item.update_user IS '更新人';
COMMENT ON COLUMN ts_order_item.update_time IS '更新时间';
COMMENT ON COLUMN ts_order_item.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE ts_order_item IS '订单明细表';
CREATE INDEX idx_order ON ts_order_item (order_id);


-- ----------------------------
-- Table structure for ts_order_visitor
-- ----------------------------
DROP TABLE IF EXISTS ts_order_visitor;
CREATE TABLE ts_order_visitor  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  order_id bigint NOT NULL,
  name varchar(64) NOT NULL,
  id_card_type varchar(16) NULL DEFAULT 'ID_CARD',
  id_card_no varchar(128) NOT NULL,
  visitor_type varchar(16) NULL DEFAULT NULL,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON COLUMN ts_order_visitor.id IS '数据id';
COMMENT ON COLUMN ts_order_visitor.tenant_id IS '租户编码';
COMMENT ON COLUMN ts_order_visitor.order_id IS '订单id';
COMMENT ON COLUMN ts_order_visitor.name IS '游客姓名';
COMMENT ON COLUMN ts_order_visitor.id_card_type IS '证件类型 ID_CARD=身份证 PASSPORT=护照';
COMMENT ON COLUMN ts_order_visitor.id_card_no IS '证件号（AES 加密存储，展示脱敏 110***********1234）';
COMMENT ON COLUMN ts_order_visitor.visitor_type IS '游客类型 ADULT=成人 CHILD=儿童 STUDENT=学生 SENIOR=老人';
COMMENT ON COLUMN ts_order_visitor.create_user IS '创建人';
COMMENT ON COLUMN ts_order_visitor.create_time IS '创建时间';
COMMENT ON COLUMN ts_order_visitor.update_user IS '更新人';
COMMENT ON COLUMN ts_order_visitor.update_time IS '更新时间';
COMMENT ON COLUMN ts_order_visitor.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE ts_order_visitor IS '订单实名游客表';
CREATE INDEX idx_order ON ts_order_visitor (order_id);


-- ----------------------------
-- Table structure for ts_refund_rule
-- ----------------------------
DROP TABLE IF EXISTS ts_refund_rule;
CREATE TABLE ts_refund_rule  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  ticket_type_id bigint NOT NULL,
  days_before integer NOT NULL,
  refund_rate numeric(4,2) NOT NULL,
  fee_desc varchar(128) NULL DEFAULT NULL,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON COLUMN ts_refund_rule.id IS '数据id';
COMMENT ON COLUMN ts_refund_rule.tenant_id IS '租户编码';
COMMENT ON COLUMN ts_refund_rule.ticket_type_id IS '票种id';
COMMENT ON COLUMN ts_refund_rule.days_before IS '提前天数下限（-1=已检票）';
COMMENT ON COLUMN ts_refund_rule.refund_rate IS '退款比例（0.00-1.00）';
COMMENT ON COLUMN ts_refund_rule.fee_desc IS '手续费说明';
COMMENT ON COLUMN ts_refund_rule.create_user IS '创建人';
COMMENT ON COLUMN ts_refund_rule.create_time IS '创建时间';
COMMENT ON COLUMN ts_refund_rule.update_user IS '更新人';
COMMENT ON COLUMN ts_refund_rule.update_time IS '更新时间';
COMMENT ON COLUMN ts_refund_rule.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE ts_refund_rule IS '退改规则表';
CREATE INDEX idx_ticket ON ts_refund_rule (ticket_type_id);


-- ----------------------------
-- Table structure for ts_policy_doc
-- ----------------------------
DROP TABLE IF EXISTS ts_policy_doc;
CREATE TABLE ts_policy_doc  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  scenic_id bigint NOT NULL,
  doc_type varchar(32) NOT NULL,
  title varchar(128) NOT NULL,
  content text NOT NULL,
  source_url varchar(255) NULL DEFAULT NULL,
  effective_date date NOT NULL,
  expire_date date NULL DEFAULT NULL,
  version integer NOT NULL DEFAULT 1,
  status smallint NULL DEFAULT 1,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON COLUMN ts_policy_doc.id IS '数据id';
COMMENT ON COLUMN ts_policy_doc.tenant_id IS '租户编码';
COMMENT ON COLUMN ts_policy_doc.scenic_id IS '景区id';
COMMENT ON COLUMN ts_policy_doc.doc_type IS '文档类型 TICKET=票务 RESERVATION=预约 REFUND=退改 NOTICE=公告 FAQ=常见问题';
COMMENT ON COLUMN ts_policy_doc.title IS '文档标题';
COMMENT ON COLUMN ts_policy_doc.content IS '文档正文';
COMMENT ON COLUMN ts_policy_doc.source_url IS '来源链接（RAG 引用）';
COMMENT ON COLUMN ts_policy_doc.effective_date IS '生效日期';
COMMENT ON COLUMN ts_policy_doc.expire_date IS '失效日期（空=长期有效）';
COMMENT ON COLUMN ts_policy_doc.version IS '版本号';
COMMENT ON COLUMN ts_policy_doc.status IS '状态 0=草稿 1=已发布';
COMMENT ON COLUMN ts_policy_doc.create_user IS '创建人';
COMMENT ON COLUMN ts_policy_doc.create_time IS '创建时间';
COMMENT ON COLUMN ts_policy_doc.update_user IS '更新人';
COMMENT ON COLUMN ts_policy_doc.update_time IS '更新时间';
COMMENT ON COLUMN ts_policy_doc.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE ts_policy_doc IS '政策文档表';
CREATE INDEX idx_scenic_type ON ts_policy_doc (scenic_id, doc_type);


-- ----------------------------
-- Table structure for ts_chat_session
-- ----------------------------
DROP TABLE IF EXISTS ts_chat_session;
CREATE TABLE ts_chat_session  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  session_no varchar(64) NOT NULL,
  user_id bigint NOT NULL,
  title varchar(128) NULL DEFAULT NULL,
  status smallint NULL DEFAULT 1,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT uk_session_no UNIQUE (tenant_id, session_no)
);
COMMENT ON COLUMN ts_chat_session.id IS '数据id';
COMMENT ON COLUMN ts_chat_session.tenant_id IS '租户编码';
COMMENT ON COLUMN ts_chat_session.session_no IS '会话编号';
COMMENT ON COLUMN ts_chat_session.user_id IS '用户id';
COMMENT ON COLUMN ts_chat_session.title IS '会话标题';
COMMENT ON COLUMN ts_chat_session.status IS '状态 0=已关闭 1=活跃';
COMMENT ON COLUMN ts_chat_session.create_user IS '创建人';
COMMENT ON COLUMN ts_chat_session.create_time IS '创建时间';
COMMENT ON COLUMN ts_chat_session.update_user IS '更新人';
COMMENT ON COLUMN ts_chat_session.update_time IS '更新时间';
COMMENT ON COLUMN ts_chat_session.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE ts_chat_session IS '对话会话表';
CREATE INDEX idx_user ON ts_chat_session (user_id);


-- ----------------------------
-- Table structure for ts_chat_message
-- ----------------------------
DROP TABLE IF EXISTS ts_chat_message;
CREATE TABLE ts_chat_message  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  session_id bigint NOT NULL,
  role varchar(16) NOT NULL,
  content longtext NULL,
  tool_calls jsonb NULL,
  prompt_tokens integer NULL DEFAULT NULL,
  completion_tokens integer NULL DEFAULT NULL,
  cost numeric(10,4) NULL DEFAULT NULL,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON COLUMN ts_chat_message.id IS '数据id';
COMMENT ON COLUMN ts_chat_message.tenant_id IS '租户编码';
COMMENT ON COLUMN ts_chat_message.session_id IS '会话id';
COMMENT ON COLUMN ts_chat_message.role IS '角色 USER=用户 ASSISTANT=助手 TOOL=工具';
COMMENT ON COLUMN ts_chat_message.content IS '消息内容';
COMMENT ON COLUMN ts_chat_message.tool_calls IS '工具调用记录';
COMMENT ON COLUMN ts_chat_message.prompt_tokens IS '提示 tokens';
COMMENT ON COLUMN ts_chat_message.completion_tokens IS '补全 tokens';
COMMENT ON COLUMN ts_chat_message.cost IS '本次调用成本';
COMMENT ON COLUMN ts_chat_message.create_user IS '创建人';
COMMENT ON COLUMN ts_chat_message.create_time IS '创建时间';
COMMENT ON COLUMN ts_chat_message.update_user IS '更新人';
COMMENT ON COLUMN ts_chat_message.update_time IS '更新时间';
COMMENT ON COLUMN ts_chat_message.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE ts_chat_message IS '对话消息表';
CREATE INDEX idx_session ON ts_chat_message (session_id);


-- ----------------------------
-- Table structure for ts_release_subscription
-- ----------------------------
DROP TABLE IF EXISTS ts_release_subscription;
CREATE TABLE ts_release_subscription  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  user_id bigint NOT NULL,
  scenic_id bigint NOT NULL,
  visit_date date NOT NULL,
  time_slot varchar(32) NULL DEFAULT NULL,
  channel varchar(16) NOT NULL,
  status varchar(16) NOT NULL,
  last_check_time timestamp NULL DEFAULT NULL,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON COLUMN ts_release_subscription.id IS '数据id';
COMMENT ON COLUMN ts_release_subscription.tenant_id IS '租户编码';
COMMENT ON COLUMN ts_release_subscription.user_id IS '订阅用户id';
COMMENT ON COLUMN ts_release_subscription.scenic_id IS '景区id';
COMMENT ON COLUMN ts_release_subscription.visit_date IS '游玩日期';
COMMENT ON COLUMN ts_release_subscription.time_slot IS '场次时段（空=不限场次）';
COMMENT ON COLUMN ts_release_subscription.channel IS '提醒渠道 SSE_PUSH/WEBHOOK';
COMMENT ON COLUMN ts_release_subscription.status IS '状态 ACTIVE=生效中 TRIGGERED=已提醒 CANCELLED=已取消';
COMMENT ON COLUMN ts_release_subscription.last_check_time IS '最近检查时间';
COMMENT ON COLUMN ts_release_subscription.create_user IS '创建人';
COMMENT ON COLUMN ts_release_subscription.create_time IS '创建时间';
COMMENT ON COLUMN ts_release_subscription.update_user IS '更新人';
COMMENT ON COLUMN ts_release_subscription.update_time IS '更新时间';
COMMENT ON COLUMN ts_release_subscription.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE ts_release_subscription IS '放票订阅表';
CREATE INDEX idx_user ON ts_release_subscription (user_id);
CREATE INDEX idx_scenic_date ON ts_release_subscription (scenic_id, visit_date);


-- ----------------------------
-- Table structure for ts_eval_case
-- ----------------------------
DROP TABLE IF EXISTS ts_eval_case;
CREATE TABLE ts_eval_case  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  scenic_id bigint NULL DEFAULT NULL,
  question varchar(512) NOT NULL,
  expected_answer varchar(1024) NOT NULL,
  expected_source_url varchar(255) NULL DEFAULT NULL,
  category varchar(32) NULL DEFAULT NULL,
  enabled smallint NULL DEFAULT 1,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON COLUMN ts_eval_case.id IS '数据id';
COMMENT ON COLUMN ts_eval_case.tenant_id IS '租户编码';
COMMENT ON COLUMN ts_eval_case.scenic_id IS '景区id（通用评测题为空）';
COMMENT ON COLUMN ts_eval_case.question IS '评测问题';
COMMENT ON COLUMN ts_eval_case.expected_answer IS '期望答案要点';
COMMENT ON COLUMN ts_eval_case.expected_source_url IS '期望引用来源';
COMMENT ON COLUMN ts_eval_case.category IS '评测分类 POLICY=政策 PRICE=价格 COMBO=组合 ORDER=订单 REFUND=退改';
COMMENT ON COLUMN ts_eval_case.enabled IS '是否启用 0=否 1=是';
COMMENT ON COLUMN ts_eval_case.create_user IS '创建人';
COMMENT ON COLUMN ts_eval_case.create_time IS '创建时间';
COMMENT ON COLUMN ts_eval_case.update_user IS '更新人';
COMMENT ON COLUMN ts_eval_case.update_time IS '更新时间';
COMMENT ON COLUMN ts_eval_case.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE ts_eval_case IS '评测集表';


-- ----------------------------
-- Table structure for ts_order_preview
-- ----------------------------
DROP TABLE IF EXISTS ts_order_preview;
CREATE TABLE ts_order_preview  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  preview_id varchar(64) NOT NULL,
  user_id bigint NOT NULL,
  payload jsonb NOT NULL,
  total_amount numeric(10,2) NOT NULL,
  idempotent_key varchar(64) NULL DEFAULT NULL,
  expire_time timestamp NOT NULL,
  status varchar(16) NOT NULL,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT uk_preview_id UNIQUE (tenant_id, preview_id)
);
COMMENT ON COLUMN ts_order_preview.id IS '数据id';
COMMENT ON COLUMN ts_order_preview.tenant_id IS '租户编码';
COMMENT ON COLUMN ts_order_preview.preview_id IS '预览单编号';
COMMENT ON COLUMN ts_order_preview.user_id IS '用户id';
COMMENT ON COLUMN ts_order_preview.payload IS '票种组合与计价快照';
COMMENT ON COLUMN ts_order_preview.total_amount IS '预览总额';
COMMENT ON COLUMN ts_order_preview.idempotent_key IS '幂等键（确认下单时透传订单表）';
COMMENT ON COLUMN ts_order_preview.expire_time IS '过期时间';
COMMENT ON COLUMN ts_order_preview.status IS '状态 VALID=有效 CONFIRMED=已确认 EXPIRED=已过期';
COMMENT ON COLUMN ts_order_preview.create_user IS '创建人';
COMMENT ON COLUMN ts_order_preview.create_time IS '创建时间';
COMMENT ON COLUMN ts_order_preview.update_user IS '更新人';
COMMENT ON COLUMN ts_order_preview.update_time IS '更新时间';
COMMENT ON COLUMN ts_order_preview.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE ts_order_preview IS '订单预览表';
CREATE INDEX idx_user ON ts_order_preview (user_id);


-- ----------------------------
-- Table structure for ts_eval_run（M4）
-- ----------------------------
DROP TABLE IF EXISTS ts_eval_run;
CREATE TABLE ts_eval_run  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  run_no varchar(64) NOT NULL,
  total int NULL DEFAULT 0,
  passed int NULL DEFAULT 0,
  answer_rate numeric(5,2) NULL DEFAULT NULL,
  citation_total int NULL DEFAULT 0,
  citation_hit int NULL DEFAULT 0,
  citation_rate numeric(5,2) NULL DEFAULT NULL,
  prompt_tokens bigint NULL DEFAULT 0,
  completion_tokens bigint NULL DEFAULT 0,
  cost numeric(10,4) NULL DEFAULT 0,
  duration_ms bigint NULL DEFAULT 0,
  model varchar(64) NULL DEFAULT NULL,
  status varchar(16) NOT NULL,
  error varchar(512) NULL DEFAULT NULL,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT uk_run_no UNIQUE (tenant_id, run_no)
);
COMMENT ON COLUMN ts_eval_run.id IS '数据id';
COMMENT ON COLUMN ts_eval_run.tenant_id IS '租户编码';
COMMENT ON COLUMN ts_eval_run.run_no IS '跑次编号 EVAL-yyyyMMdd-HHmmss';
COMMENT ON COLUMN ts_eval_run.total IS '评测题数';
COMMENT ON COLUMN ts_eval_run.passed IS '通过题数';
COMMENT ON COLUMN ts_eval_run.answer_rate IS '答案准确率 %（passed/total）';
COMMENT ON COLUMN ts_eval_run.citation_total IS '期望引用的题数（expected_source_url 非空）';
COMMENT ON COLUMN ts_eval_run.citation_hit IS '引用命中题数';
COMMENT ON COLUMN ts_eval_run.citation_rate IS '引用命中率 %（citation_hit/citation_total）';
COMMENT ON COLUMN ts_eval_run.prompt_tokens IS '提示 tokens 合计';
COMMENT ON COLUMN ts_eval_run.completion_tokens IS '补全 tokens 合计';
COMMENT ON COLUMN ts_eval_run.cost IS '成本合计（元）';
COMMENT ON COLUMN ts_eval_run.duration_ms IS '总耗时毫秒';
COMMENT ON COLUMN ts_eval_run.model IS '评测所用对话模型';
COMMENT ON COLUMN ts_eval_run.status IS '状态 RUNNING=执行中 DONE=完成 FAILED=失败';
COMMENT ON COLUMN ts_eval_run.error IS '失败原因';
COMMENT ON COLUMN ts_eval_run.create_user IS '创建人';
COMMENT ON COLUMN ts_eval_run.create_time IS '创建时间';
COMMENT ON COLUMN ts_eval_run.update_user IS '更新人';
COMMENT ON COLUMN ts_eval_run.update_time IS '更新时间';
COMMENT ON COLUMN ts_eval_run.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE ts_eval_run IS '评测跑次表';


-- ----------------------------
-- Table structure for ts_eval_result（M4）
-- ----------------------------
DROP TABLE IF EXISTS ts_eval_result;
CREATE TABLE ts_eval_result  (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  run_id bigint NOT NULL,
  case_id bigint NOT NULL,
  category varchar(32) NULL DEFAULT NULL,
  question varchar(512) NOT NULL,
  expected_answer varchar(1024) NOT NULL,
  actual_answer text NULL,
  pass smallint NOT NULL DEFAULT 0,
  source_url varchar(255) NULL DEFAULT NULL,
  source_hit smallint NULL DEFAULT 0,
  hit_urls text NULL,
  tool_calls text NULL,
  prompt_tokens int NULL DEFAULT 0,
  completion_tokens int NULL DEFAULT 0,
  cost numeric(10,4) NULL DEFAULT 0,
  duration_ms bigint NULL DEFAULT 0,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id)
);
COMMENT ON COLUMN ts_eval_result.id IS '数据id';
COMMENT ON COLUMN ts_eval_result.tenant_id IS '租户编码';
COMMENT ON COLUMN ts_eval_result.run_id IS '跑次id（ts_eval_run.id）';
COMMENT ON COLUMN ts_eval_result.case_id IS '评测题id（ts_eval_case.id）';
COMMENT ON COLUMN ts_eval_result.category IS '评测分类 POLICY/PRICE/COMBO/ORDER/REFUND';
COMMENT ON COLUMN ts_eval_result.question IS '评测问题';
COMMENT ON COLUMN ts_eval_result.expected_answer IS '期望答案要点';
COMMENT ON COLUMN ts_eval_result.actual_answer IS '实际回答全文';
COMMENT ON COLUMN ts_eval_result.pass IS '是否通过 0=否 1=是';
COMMENT ON COLUMN ts_eval_result.source_url IS '期望引用来源';
COMMENT ON COLUMN ts_eval_result.source_hit IS '引用是否命中 0=否 1=是';
COMMENT ON COLUMN ts_eval_result.hit_urls IS '实际返回的引用 JSON 数组';
COMMENT ON COLUMN ts_eval_result.tool_calls IS '工具调用轨迹 JSON';
COMMENT ON COLUMN ts_eval_result.prompt_tokens IS '提示 tokens';
COMMENT ON COLUMN ts_eval_result.completion_tokens IS '补全 tokens';
COMMENT ON COLUMN ts_eval_result.cost IS '成本（元）';
COMMENT ON COLUMN ts_eval_result.duration_ms IS '耗时毫秒';
COMMENT ON COLUMN ts_eval_result.create_user IS '创建人';
COMMENT ON COLUMN ts_eval_result.create_time IS '创建时间';
COMMENT ON COLUMN ts_eval_result.update_user IS '更新人';
COMMENT ON COLUMN ts_eval_result.update_time IS '更新时间';
COMMENT ON COLUMN ts_eval_result.is_deleted IS '是否删除 0=否 1=是';
COMMENT ON TABLE ts_eval_result IS '评测结果表';
CREATE INDEX idx_run ON ts_eval_result (run_id);


-- ----------------------------
-- 多实例并发加固
-- ----------------------------
ALTER TABLE ts_order DROP CONSTRAINT IF EXISTS uk_idempotent_key;
ALTER TABLE ts_order
  ADD CONSTRAINT uk_order_user_idempotent UNIQUE (tenant_id, user_id, idempotent_key);
CREATE UNIQUE INDEX uk_order_preview
  ON ts_order (tenant_id, preview_id)
  WHERE preview_id IS NOT NULL AND is_deleted = 0;

ALTER TABLE ts_release_subscription
  ADD COLUMN active_key varchar(200) NULL DEFAULT NULL;
UPDATE ts_release_subscription
SET active_key = user_id::text || ':' || scenic_id::text || ':' || visit_date::text || ':' || COALESCE(time_slot, '')
WHERE status = 'ACTIVE' AND active_key IS NULL AND is_deleted = 0;
WITH ranked AS (
  SELECT id,
         row_number() OVER (
           PARTITION BY tenant_id, active_key
           ORDER BY create_time DESC NULLS LAST, id DESC
         ) AS rn
  FROM ts_release_subscription
  WHERE status = 'ACTIVE' AND active_key IS NOT NULL AND is_deleted = 0
)
UPDATE ts_release_subscription s
SET status = 'CANCELLED', active_key = NULL
WHERE s.id IN (SELECT id FROM ranked WHERE rn > 1);
CREATE UNIQUE INDEX uk_subscription_active_key
  ON ts_release_subscription (tenant_id, active_key)
  WHERE active_key IS NOT NULL;

CREATE TABLE ts_stock_reservation (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  order_id bigint NOT NULL,
  order_item_id bigint NOT NULL,
  session_id bigint NOT NULL,
  ticket_type_id bigint NOT NULL,
  quantity integer NOT NULL,
  status varchar(16) NOT NULL,
  released_at timestamp NULL DEFAULT NULL,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT uk_reservation_order_item UNIQUE (order_item_id)
);
COMMENT ON TABLE ts_stock_reservation IS '订单库存预占流水';
CREATE INDEX idx_reservation_order ON ts_stock_reservation (order_id, status);
CREATE INDEX idx_reservation_session ON ts_stock_reservation (session_id, status);

CREATE TABLE ts_idempotency_request (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  user_id bigint NOT NULL,
  scope varchar(32) NOT NULL,
  idempotency_key varchar(64) NOT NULL,
  request_hash varchar(64) NOT NULL,
  status varchar(16) NOT NULL,
  resource_id bigint NULL DEFAULT NULL,
  response_body text NULL DEFAULT NULL,
  expires_at timestamp NULL DEFAULT NULL,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT uk_idempotency_request UNIQUE (tenant_id, user_id, scope, idempotency_key)
);
COMMENT ON TABLE ts_idempotency_request IS '接口幂等记录';
CREATE INDEX idx_idempotency_expire ON ts_idempotency_request (expires_at);

CREATE TABLE ts_job (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  job_type varchar(64) NOT NULL,
  payload text NULL DEFAULT NULL,
  dedup_key varchar(128) NOT NULL,
  status varchar(16) NOT NULL,
  available_at timestamp NOT NULL,
  lease_until timestamp NULL DEFAULT NULL,
  lease_owner varchar(128) NULL DEFAULT NULL,
  attempts integer NOT NULL DEFAULT 0,
  max_attempts integer NOT NULL DEFAULT 3,
  last_error varchar(1000) NULL DEFAULT NULL,
  finished_at timestamp NULL DEFAULT NULL,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT uk_job_dedup UNIQUE (dedup_key)
);
COMMENT ON TABLE ts_job IS '持久化任务队列';
CREATE INDEX idx_job_claim ON ts_job (status, available_at, lease_until);
WITH ranked_running AS (
  SELECT id,
         row_number() OVER (
           PARTITION BY tenant_id
           ORDER BY create_time DESC NULLS LAST, id DESC
         ) AS rn
  FROM ts_eval_run
  WHERE status = 'RUNNING' AND is_deleted = 0
)
UPDATE ts_eval_run r
SET status = 'FAILED',
    error = COALESCE(error, '升级迁移：关闭重复 RUNNING 评测')
WHERE r.id IN (SELECT id FROM ranked_running WHERE rn > 1);
CREATE UNIQUE INDEX uk_eval_single_running
  ON ts_eval_run (tenant_id)
  WHERE status = 'RUNNING' AND is_deleted = 0;

CREATE TABLE ts_policy_index_version (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  version_key varchar(64) NOT NULL,
  status varchar(16) NOT NULL,
  chunk_count integer NOT NULL DEFAULT 0,
  error varchar(1000) NULL DEFAULT NULL,
  started_at timestamp NULL DEFAULT NULL,
  finished_at timestamp NULL DEFAULT NULL,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT uk_policy_index_version_key UNIQUE (tenant_id, version_key)
);
COMMENT ON TABLE ts_policy_index_version IS '政策向量索引构建版本';
CREATE INDEX idx_policy_index_status ON ts_policy_index_version (status, create_time);

CREATE TABLE ts_policy_index_state (
  id smallint NOT NULL,
  active_version_id bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE ts_policy_index_state IS '政策向量索引活动版本指针';

ALTER TABLE ts_chat_session
  ADD COLUMN next_seq bigint NOT NULL DEFAULT 0;

CREATE TABLE ts_chat_turn (
  id bigint NOT NULL,
  tenant_id varchar(12) NOT NULL,
  turn_no varchar(64) NOT NULL,
  session_id bigint NOT NULL,
  session_no varchar(64) NOT NULL,
  user_id bigint NOT NULL,
  seq bigint NOT NULL,
  user_text text NOT NULL,
  status varchar(16) NOT NULL,
  answer text NULL DEFAULT NULL,
  cards_json text NULL DEFAULT NULL,
  tool_calls text NULL DEFAULT NULL,
  assistant_message_id bigint NULL DEFAULT NULL,
  prompt_tokens integer NULL DEFAULT NULL,
  completion_tokens integer NULL DEFAULT NULL,
  cost numeric(10,4) NULL DEFAULT NULL,
  error varchar(1000) NULL DEFAULT NULL,
  finished_at timestamp NULL DEFAULT NULL,
  create_user bigint NULL DEFAULT NULL,
  create_time timestamp NULL DEFAULT NULL,
  update_user bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  is_deleted smallint NULL DEFAULT 0,
  PRIMARY KEY (id),
  CONSTRAINT uk_chat_turn_no UNIQUE (tenant_id, turn_no),
  CONSTRAINT uk_chat_turn_seq UNIQUE (session_id, seq)
);
COMMENT ON TABLE ts_chat_turn IS '对话轮次持久化队列';
CREATE INDEX idx_chat_turn_session_status ON ts_chat_turn (session_id, status, seq);
CREATE UNIQUE INDEX uk_chat_turn_single_running
  ON ts_chat_turn (session_id)
  WHERE status = 'RUNNING' AND is_deleted = 0;
ALTER TABLE ts_chat_message
  ADD COLUMN turn_id bigint NULL DEFAULT NULL;
CREATE UNIQUE INDEX uk_chat_message_turn_role
  ON ts_chat_message (turn_id, role)
  WHERE turn_id IS NOT NULL AND is_deleted = 0;
WITH ranked_policy AS (
  SELECT id,
         row_number() OVER (
           PARTITION BY tenant_id, scenic_id, doc_type, title
           ORDER BY version DESC, update_time DESC NULLS LAST, id DESC
         ) AS rn
  FROM ts_policy_doc
  WHERE is_deleted = 0
)
UPDATE ts_policy_doc d
SET is_deleted = 1
WHERE d.id IN (SELECT id FROM ranked_policy WHERE rn > 1);
CREATE UNIQUE INDEX uk_policy_doc_identity
  ON ts_policy_doc (tenant_id, scenic_id, doc_type, title)
  WHERE is_deleted = 0;


