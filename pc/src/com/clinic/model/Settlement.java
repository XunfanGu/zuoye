package com.clinic.model;

import java.math.BigDecimal;
import java.sql.Timestamp;

public class Settlement {

    private int id;
    private int regId;
    private int diseaseId;
    private String diseaseName;
    private BigDecimal treatFee;
    private BigDecimal insuranceRatio;
    private BigDecimal insuranceAmount;
    private BigDecimal selfAmount;
    private BigDecimal accountPay;
    private BigDecimal cashPay;
    private String payType;
    private String tradeNo;
    private int refundStatus;
    private Timestamp refundTime;
    private String operatorName;
    private Timestamp createTime;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getRegId() {
        return regId;
    }

    public void setRegId(int regId) {
        this.regId = regId;
    }

    public int getDiseaseId() {
        return diseaseId;
    }

    public void setDiseaseId(int diseaseId) {
        this.diseaseId = diseaseId;
    }

    public String getDiseaseName() {
        return diseaseName;
    }

    public void setDiseaseName(String diseaseName) {
        this.diseaseName = diseaseName;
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

    public BigDecimal getInsuranceAmount() {
        return insuranceAmount;
    }

    public void setInsuranceAmount(BigDecimal insuranceAmount) {
        this.insuranceAmount = insuranceAmount;
    }

    public BigDecimal getSelfAmount() {
        return selfAmount;
    }

    public void setSelfAmount(BigDecimal selfAmount) {
        this.selfAmount = selfAmount;
    }

    public BigDecimal getAccountPay() {
        return accountPay;
    }

    public void setAccountPay(BigDecimal accountPay) {
        this.accountPay = accountPay;
    }

    public BigDecimal getCashPay() {
        return cashPay;
    }

    public void setCashPay(BigDecimal cashPay) {
        this.cashPay = cashPay;
    }

    public String getTradeNo() {
        return tradeNo;
    }

    public void setTradeNo(String tradeNo) {
        this.tradeNo = tradeNo;
    }

    public int getRefundStatus() {
        return refundStatus;
    }

    public void setRefundStatus(int refundStatus) {
        this.refundStatus = refundStatus;
    }

    public Timestamp getRefundTime() {
        return refundTime;
    }

    public void setRefundTime(Timestamp refundTime) {
        this.refundTime = refundTime;
    }

    public String getRefundStatusText() {
        return refundStatus == 1 ? "已退费" : "正常";
    }

    public String getPayType() {
        return payType;
    }

    public void setPayType(String payType) {
        this.payType = payType;
    }

    public String getOperatorName() {
        return operatorName;
    }

    public void setOperatorName(String operatorName) {
        this.operatorName = operatorName;
    }

    public Timestamp getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Timestamp createTime) {
        this.createTime = createTime;
    }

    public String getPayTypeText() {
        return "medical".equals(payType) ? "医保结算" : "自费结算";
    }

    public String getRatioText() {
        if (insuranceRatio == null) {
            return "-";
        }
        return insuranceRatio.multiply(new BigDecimal("100")).stripTrailingZeros().toPlainString() + "%";
    }
}
