package com.clinic.model;

import java.math.BigDecimal;

public class Disease {

    private int id;
    private String name;
    private int deptId;
    private String deptName;
    private BigDecimal treatFee;
    private BigDecimal insuranceRatio;
    private String description;
    private int status;
    private String miItemCode;
    private String miItemName;
    private String miCategory;
    private BigDecimal miSelfRatio;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getDeptId() {
        return deptId;
    }

    public void setDeptId(int deptId) {
        this.deptId = deptId;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    public BigDecimal getTreatFee() {
        return treatFee;
    }

    public void setTreatFee(BigDecimal treatFee) {
        this.treatFee = treatFee;
    }

    public BigDecimal getInsuranceRatio() {
        return insuranceRatio;
    }

    public void setInsuranceRatio(BigDecimal insuranceRatio) {
        this.insuranceRatio = insuranceRatio;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getMiItemCode() {
        return miItemCode;
    }

    public void setMiItemCode(String miItemCode) {
        this.miItemCode = miItemCode;
    }

    public String getMiItemName() {
        return miItemName;
    }

    public void setMiItemName(String miItemName) {
        this.miItemName = miItemName;
    }

    public String getMiCategory() {
        return miCategory;
    }

    public void setMiCategory(String miCategory) {
        this.miCategory = miCategory;
    }

    public BigDecimal getMiSelfRatio() {
        return miSelfRatio;
    }

    public void setMiSelfRatio(BigDecimal miSelfRatio) {
        this.miSelfRatio = miSelfRatio;
    }

    /**
     * 报销比例百分比文本，例如 0.70 -> 70%
     */
    public String getRatioText() {
        if (insuranceRatio == null) {
            return "-";
        }
        return insuranceRatio.multiply(new BigDecimal("100")).stripTrailingZeros().toPlainString() + "%";
    }
}
