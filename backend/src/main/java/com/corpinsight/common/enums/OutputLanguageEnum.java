package com.corpinsight.common.enums;

public enum OutputLanguageEnum {

    EN("en"),
    ZH("zh");

    private final String code;

    OutputLanguageEnum(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static OutputLanguageEnum fromString(String value) {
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
