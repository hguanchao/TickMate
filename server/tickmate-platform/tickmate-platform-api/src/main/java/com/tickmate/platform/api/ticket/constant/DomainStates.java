package com.tickmate.platform.api.ticket.constant;

/**
 * 票务业务统一状态与渠道常量。
 *
 * <p>Java 代码与 SQL 使用同一套字符串值；实体中的常量委托到这里，
 * 方便按“订单、库存、任务、索引、对话”分组查阅。</p>
 */
public final class DomainStates {

    private DomainStates() {
    }

    public static final class Order {
        public static final String PENDING_PAYMENT = "PENDING_PAYMENT";
        public static final String PAID = "PAID";
        public static final String USED = "USED";
        public static final String CANCELLED = "CANCELLED";
        public static final String REFUNDED = "REFUNDED";
        public static final String TIMEOUT = "TIMEOUT";
        public static final String CHANNEL_WEB_CHAT = "WEB_CHAT";
        public static final String CHANNEL_MCP = "MCP";
        public static final String CHANNEL_MATPS = "MATPS";

        private Order() {
        }
    }

    public static final class OrderPreview {
        public static final String VALID = "VALID";
        public static final String CONFIRMED = "CONFIRMED";
        public static final String EXPIRED = "EXPIRED";

        private OrderPreview() {
        }
    }

    public static final class Reservation {
        public static final String HELD = "HELD";
        public static final String CONFIRMED = "CONFIRMED";
        public static final String RELEASED = "RELEASED";

        private Reservation() {
        }
    }

    public static final class Idempotency {
        public static final String PROCESSING = "PROCESSING";
        public static final String DONE = "DONE";

        private Idempotency() {
        }
    }

    public static final class Job {
        public static final String PENDING = "PENDING";
        public static final String RUNNING = "RUNNING";
        public static final String DONE = "DONE";
        public static final String DEAD = "DEAD";

        private Job() {
        }
    }

    public static final class ChatTurn {
        public static final String QUEUED = "QUEUED";
        public static final String RUNNING = "RUNNING";
        public static final String DONE = "DONE";
        public static final String FAILED = "FAILED";

        private ChatTurn() {
        }
    }

    public static final class EvalRun {
        public static final String RUNNING = "RUNNING";
        public static final String DONE = "DONE";
        public static final String FAILED = "FAILED";

        private EvalRun() {
        }
    }

    public static final class PolicyIndex {
        public static final String BUILDING = "BUILDING";
        public static final String READY = "READY";
        public static final String FAILED = "FAILED";
        public static final String CLEANED = "CLEANED";

        private PolicyIndex() {
        }
    }

    public static final class Subscription {
        public static final String ACTIVE = "ACTIVE";
        public static final String TRIGGERED = "TRIGGERED";
        public static final String CANCELLED = "CANCELLED";
        public static final String CHANNEL_SSE_PUSH = "SSE_PUSH";
        public static final String CHANNEL_WEBHOOK = "WEBHOOK";

        private Subscription() {
        }
    }
}
