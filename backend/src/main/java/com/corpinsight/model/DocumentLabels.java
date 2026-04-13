package com.corpinsight.model;

import com.corpinsight.common.enums.OutputLanguageEnum;

public record DocumentLabels(
        String employeesAndLocation,
        String totalEmployees,
        String foundedInYear,
        String headquarteredIn,
        String selectCustomers,
        String revenueComposition
) {

    private static final DocumentLabels EN = new DocumentLabels(
            "Employees & Location",
            "  total employees",
            "Founded in year ",
            "Headquartered in ",
            "Select Customers",
            "Revenue Composition"
    );

    private static final DocumentLabels ZH = new DocumentLabels(
            "员工与所在地",
            "  名员工",
            "成立于 ",
            "总部位于 ",
            "主要客户",
            "营收构成"
    );

    public static DocumentLabels of(OutputLanguageEnum language) {
        return language == OutputLanguageEnum.ZH ? ZH : EN;
    }
}
