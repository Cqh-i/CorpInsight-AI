package com.corpinsight.common;

public enum OutputLanguage {

    EN("en"),
    ZH("zh");

    private final String code;

    OutputLanguage(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static OutputLanguage fromString(String value) {
        if (value == null) {
            return null;
        }
        try {
            return valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
