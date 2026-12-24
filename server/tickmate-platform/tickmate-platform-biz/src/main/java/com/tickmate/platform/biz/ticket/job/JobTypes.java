package com.tickmate.platform.biz.ticket.job;

/**
 * 后台任务类型常量。
 */
public final class JobTypes {

    public static final String ORDER_TIMEOUT_SCAN = "ORDER_TIMEOUT_SCAN";
    public static final String RELEASE_SCAN = "RELEASE_SCAN";
    public static final String POLICY_INDEX_BUILD = "POLICY_INDEX_BUILD";
    public static final String EVAL_RUN = "EVAL_RUN";
    public static final String CHAT_TURN = "CHAT_TURN";
    public static final String POLICY_INDEX_CLEANUP = "POLICY_INDEX_CLEANUP";

    private JobTypes() {
    }
}
