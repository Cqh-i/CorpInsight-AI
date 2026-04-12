package com.corpinsight.common;

public final class BizCode {

    private BizCode() {
    }

    public static final String SUCCESS = "000000";

    // 1xxxxx — Parameter validation / client errors
    public static final String COMPANY_REQUIRED = "100001";
    public static final String INVALID_FORMAT = "100002";
    public static final String INVALID_REQUEST = "100003";

    // 2xxxxx — AI service errors
    public static final String AI_SERVICE_ERROR = "200001";

    // 9xxxxx — Internal errors
    public static final String INTERNAL_ERROR = "999999";
}
