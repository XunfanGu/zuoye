package com.clinic.model;

import java.math.BigDecimal;
import java.sql.Timestamp;

/**
 * 医保交易流水：预结算 -> 正式结算 -> 退费冲正
 */
public class InsuranceTrade {

    private int id;
    private int regId;
    private String preSettleNo;
    private String settleNo;
    private String refundNo;
    private String status;
    private String personType;
    private String region;
    private BigDecimal totalFee;
    private BigDecimal deductible;
    private BigDecimal fundPay;
    private BigDecimal accountPay;
    private BigDecimal cashPay;
    private String sign;
    private Timestamp expireTime;
    private Timestamp createTime;
    private Timestamp settleTime;
    private Timestamp refundTime;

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

    public String getPreSettleNo() {
        return preSettleNo;
    }

    public void setPreSettleNo(String preSettleNo) {
        this.preSettleNo = preSettleNo;
    }

    public String getSettleNo() {
        return settleNo;
    }

    public void setSettleNo(String settleNo) {
        this.settleNo = settleNo;
    }

    public String getRefundNo() {
        return refundNo;
    }

    public void setRefundNo(String refundNo) {
        this.refundNo = refundNo;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPersonType() {
        return personType;
    }

    public void setPersonType(String personType) {
        this.personType = personType;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public BigDecimal getTotalFee() {
        return totalFee;
    }

    public void setTotalFee(BigDecimal totalFee) {
        this.totalFee = totalFee;
    }

    public BigDecimal getDeductible() {
        return deductible;
    }

    public void setDeductible(BigDecimal deductible) {
        this.deductible = deductible;
    }

    public BigDecimal getFundPay() {
        return fundPay;
    }

    public void setFundPay(BigDecimal fundPay) {
        this.fundPay = fundPay;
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

    public String getSign() {
        return sign;
    }

    public void setSign(String sign) {
        this.sign = sign;
    }

    public Timestamp getExpireTime() {
        return expireTime;
    }

    public void setExpireTime(Timestamp expireTime) {
        this.expireTime = expireTime;
    }

    public Timestamp getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Timestamp createTime) {
        this.createTime = createTime;
    }

    public Timestamp getSettleTime() {
        return settleTime;
    }

    public void setSettleTime(Timestamp settleTime) {
        this.settleTime = settleTime;
    }

    public Timestamp getRefundTime() {
        return refundTime;
    }

    public void setRefundTime(Timestamp refundTime) {
        this.refundTime = refundTime;
    }

    public String getStatusText() {
        if ("SETTLED".equals(status)) {
            return "已结算";
        }
        if ("REFUNDED".equals(status)) {
            return "已退费";
        }
        if ("EXPIRED".equals(status)) {
            return "已过期";
        }
        return "已预结算";
    }

    public String getStatusClass() {
        if ("SETTLED".equals(status)) {
            return "badge-success";
        }
        if ("REFUNDED".equals(status)) {
            return "badge-muted";
        }
        return "badge-warning";
    }

    public String getPersonTypeText() {
        return "employee".equals(personType) ? "职工医保" : "居民医保";
    }

    public boolean isPreSettled() {
        return "PRE_SETTLED".equals(status);
    }
}
