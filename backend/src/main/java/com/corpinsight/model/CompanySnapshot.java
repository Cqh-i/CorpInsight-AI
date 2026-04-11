package com.corpinsight.model;

import java.util.List;

public class CompanySnapshot {

    private String companyName;
    private String ticker;
    private String employeeCount;
    private int foundedYear;
    private String headquarters;
    private List<Customer> customers;
    private List<RevenueSegment> revenueSegments;

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getTicker() {
        return ticker;
    }

    public void setTicker(String ticker) {
        this.ticker = ticker;
    }

    public String getEmployeeCount() {
        return employeeCount;
    }

    public void setEmployeeCount(String employeeCount) {
        this.employeeCount = employeeCount;
    }

    public int getFoundedYear() {
        return foundedYear;
    }

    public void setFoundedYear(int foundedYear) {
        this.foundedYear = foundedYear;
    }

    public String getHeadquarters() {
        return headquarters;
    }

    public void setHeadquarters(String headquarters) {
        this.headquarters = headquarters;
    }

    public List<Customer> getCustomers() {
        return customers;
    }

    public void setCustomers(List<Customer> customers) {
        this.customers = customers;
    }

    public List<RevenueSegment> getRevenueSegments() {
        return revenueSegments;
    }

    public void setRevenueSegments(List<RevenueSegment> revenueSegments) {
        this.revenueSegments = revenueSegments;
    }

    public static class Customer {

        private String name;
        private String domain;
        private String logoUrl;
        private byte[] logoBytes;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getDomain() {
            return domain;
        }

        public void setDomain(String domain) {
            this.domain = domain;
        }

        public String getLogoUrl() {
            return logoUrl;
        }

        public void setLogoUrl(String logoUrl) {
            this.logoUrl = logoUrl;
        }

        public byte[] getLogoBytes() {
            return logoBytes;
        }

        public void setLogoBytes(byte[] logoBytes) {
            this.logoBytes = logoBytes;
        }
    }

    public static class RevenueSegment {

        private String name;
        private double percentage;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public double getPercentage() {
            return percentage;
        }

        public void setPercentage(double percentage) {
            this.percentage = percentage;
        }
    }
}
