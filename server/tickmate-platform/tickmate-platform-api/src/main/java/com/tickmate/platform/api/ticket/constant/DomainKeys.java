package com.tickmate.platform.api.ticket.constant;

/**
 * 统一缓存与任务去重键前缀。
 */
public final class DomainKeys {

    public static final String CHAT_USER_RATE_LIMIT = "tickmate:chat:user:";
    public static final String CHAT_TURN_JOB = "chat-turn:";
    public static final String EVAL_RUN_JOB = "eval-run:";
    public static final String POLICY_INDEX_BUILD_JOB = "policy-index-build:";
    public static final String POLICY_INDEX_BOOTSTRAP_JOB = "policy-index-bootstrap:";
    public static final String POLICY_INDEX_CLEANUP_JOB = "policy-index-cleanup:";
    public static final String ORDER_TIMEOUT_SCAN_JOB = "order-timeout-scan:";
    public static final String RELEASE_SCAN_JOB = "release-scan:";

    private DomainKeys() {
    }
}
