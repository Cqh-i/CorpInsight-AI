package com.corpinsight.adapter.controller.dto;

import jakarta.validation.constraints.NotBlank;

public class GenerateInput {

    @NotBlank(message = "company is required")
    private String company;
    private String format;
    private String language;

    public String getCompany() {
        return company;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }
}
