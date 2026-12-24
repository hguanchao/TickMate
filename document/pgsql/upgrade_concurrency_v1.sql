-- TickMate 多实例并发加固（PostgreSQL）
-- 适用场景：已有数据库升级；全新环境直接执行 tickmate_business.sql 即可。

BEGIN;

-- 订单幂等键按用户隔离；同一预览单最多生成一笔订单。
ALTER TABLE ts_order DROP CONSTRAINT IF EXISTS uk_idempotent_key;
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'uk_order_user_idempotent'
          AND conrelid = 'ts_order'::regclass
    ) THEN
        ALTER TABLE ts_order
            ADD CONSTRAINT uk_order_user_idempotent
            UNIQUE (tenant_id, user_id, idempotent_key);
    END IF;
END $$;
CREATE UNIQUE INDEX IF NOT EXISTS uk_order_preview
    ON ts_order (tenant_id, preview_id)
    WHERE preview_id IS NOT NULL AND is_deleted = 0;

-- 放票订阅使用 active_key 做并发幂等；取消或触发后置空，允许重新订阅。
ALTER TABLE ts_release_subscription
    ADD COLUMN IF NOT EXISTS active_key varchar(200) NULL DEFAULT NULL;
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
CREATE UNIQUE INDEX IF NOT EXISTS uk_subscription_active_key
    ON ts_release_subscription (tenant_id, active_key)
    WHERE active_key IS NOT NULL;

-- 库存预占流水：记录下单时实际扣减的具体场次，释放时只回滚这些场次。
CREATE TABLE IF NOT EXISTS ts_stock_reservation (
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
COMMENT ON COLUMN ts_stock_reservation.order_id IS '订单id';
COMMENT ON COLUMN ts_stock_reservation.order_item_id IS '订单明细id';
COMMENT ON COLUMN ts_stock_reservation.session_id IS '实际扣减的场次id';
COMMENT ON COLUMN ts_stock_reservation.status IS 'HELD=待支付预占 CONFIRMED=已支付占用 RELEASED=已释放';
CREATE INDEX IF NOT EXISTS idx_reservation_order ON ts_stock_reservation (order_id, status);
CREATE INDEX IF NOT EXISTS idx_reservation_session ON ts_stock_reservation (session_id, status);

-- 数据库幂等记录：INSERT ON CONFLICT 原子抢占，事务成功时写入资源id。
CREATE TABLE IF NOT EXISTS ts_idempotency_request (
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
COMMENT ON COLUMN ts_idempotency_request.scope IS '业务范围，如 ORDER_CONFIRM';
COMMENT ON COLUMN ts_idempotency_request.request_hash IS '请求参数摘要，用于识别同键不同参数';
COMMENT ON COLUMN ts_idempotency_request.status IS 'PROCESSING=处理中 DONE=完成';
COMMENT ON COLUMN ts_idempotency_request.resource_id IS '幂等结果对应的业务资源id';
CREATE INDEX IF NOT EXISTS idx_idempotency_expire ON ts_idempotency_request (expires_at);

-- 通用持久化任务队列：多实例通过 FOR UPDATE SKIP LOCKED 竞争领取。
CREATE TABLE IF NOT EXISTS ts_job (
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
COMMENT ON COLUMN ts_job.job_type IS '任务类型';
COMMENT ON COLUMN ts_job.dedup_key IS '任务幂等键';
COMMENT ON COLUMN ts_job.status IS 'PENDING/RUNNING/DONE/DEAD';
COMMENT ON COLUMN ts_job.lease_until IS 'Worker租约截止时间';
CREATE INDEX IF NOT EXISTS idx_job_claim ON ts_job (status, available_at, lease_until);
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
CREATE UNIQUE INDEX IF NOT EXISTS uk_eval_single_running
    ON ts_eval_run (tenant_id)
    WHERE status = 'RUNNING' AND is_deleted = 0;

-- 政策向量索引版本：构建新版本后原子切换活动指针，不再清空线上向量表。
CREATE TABLE IF NOT EXISTS ts_policy_index_version (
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
COMMENT ON COLUMN ts_policy_index_version.status IS 'BUILDING/READY/FAILED';
CREATE INDEX IF NOT EXISTS idx_policy_index_status ON ts_policy_index_version (status, create_time);

CREATE TABLE IF NOT EXISTS ts_policy_index_state (
  id smallint NOT NULL,
  active_version_id bigint NULL DEFAULT NULL,
  update_time timestamp NULL DEFAULT NULL,
  PRIMARY KEY (id)
);
COMMENT ON TABLE ts_policy_index_state IS '政策向量索引活动版本指针';

-- 对话轮次持久化队列：同一会话按 seq 顺序执行，SSE 只订阅结果。
ALTER TABLE ts_chat_session
    ADD COLUMN IF NOT EXISTS next_seq bigint NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS ts_chat_turn (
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
COMMENT ON COLUMN ts_chat_turn.status IS 'QUEUED/RUNNING/DONE/FAILED';
CREATE INDEX IF NOT EXISTS idx_chat_turn_session_status ON ts_chat_turn (session_id, status, seq);
CREATE UNIQUE INDEX IF NOT EXISTS uk_chat_turn_single_running
    ON ts_chat_turn (session_id)
    WHERE status = 'RUNNING' AND is_deleted = 0;
ALTER TABLE ts_chat_message
    ADD COLUMN IF NOT EXISTS turn_id bigint NULL DEFAULT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uk_chat_message_turn_role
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
CREATE UNIQUE INDEX IF NOT EXISTS uk_policy_doc_identity
    ON ts_policy_doc (tenant_id, scenic_id, doc_type, title)
    WHERE is_deleted = 0;

COMMIT;
