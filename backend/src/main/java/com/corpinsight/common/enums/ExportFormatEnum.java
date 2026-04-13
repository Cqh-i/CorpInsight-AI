package com.corpinsight.common.enums;

import org.springframework.http.MediaType;

public enum ExportFormatEnum {

    PDF("pdf", MediaType.APPLICATION_PDF),
    DOCX("docx", MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document")),
    PPTX("pptx", MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.presentationml.presentation"));

    private final String extension;
    private final MediaType contentType;

    ExportFormatEnum(String extension, MediaType contentType) {
        this.extension = extension;
        this.contentType = contentType;
    }

    public String getExtension() {
        return extension;
    }

    public MediaType getContentType() {
        return contentType;
    }

    public static ExportFormatEnum fromString(String value) {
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
