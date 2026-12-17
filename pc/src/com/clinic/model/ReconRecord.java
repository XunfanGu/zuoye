package com.clinic.model;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;

/**
 * 医保日对账：平台交易汇总与本地结算汇总比对
 */
public class ReconRecord {

    private int id;
    private Date reconDate;
    private int tradeCount;
    private BigDecimal tradeAmount = BigDecimal.ZERO;
    private BigDecimal fundAmount = BigDecimal.ZERO;
    private BigDecimal accountAmount = BigDecimal.ZERO;
    private BigDecimal cashAmount = BigDecimal.ZERO;
    private String status;
    private String message;
    private String operatorName;
    private Timestamp createTime;

    private int settlementCount;
    private BigDecimal settlementFund = BigDecimal.ZERO;
    private BigDecimal settlementSelf = BigDecimal.ZERO;
    private boolean balanced;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Date getReconDate() {
        return reconDate;
    }

    public void setReconDate(Date reconDate) {
        this.reconDate = reconDate;
    }

    public int getTradeCount() {
        return tradeCount;
    }

    public void setTradeCount(int tradeCount) {
        this.tradeCount = tradeCount;
    }

    public BigDecimal getTradeAmount() {
        return tradeAmount;
    }

    public void setTradeAmount(BigDecimal tradeAmount) {
        this.tradeAmount = tradeAmount;
    }

    public BigDecimal getFundAmount() {
        return fundAmount;
    }

    public void setFundAmount(BigDecimal fundAmount) {
        this.fundAmount = fundAmount;
    }

    public BigDecimal getAccountAmount() {
        return accountAmount;
    }

    public void setAccountAmount(BigDecimal accountAmount) {
        this.accountAmount = accountAmount;
    }

    public BigDecimal getCashAmount() {
        return cashAmount;
    }

    public void setCashAmount(BigDecimal cashAmount) {
        this.cashAmount = cashAmount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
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

    public int getSettlementCount() {
        return settlementCount;
    }

    public void setSettlementCount(int settlementCount) {
        this.settlementCount = settlementCount;
    }

    public BigDecimal getSettlementFund() {
        return settlementFund;
    }

    public void setSettlementFund(BigDecimal settlementFund) {
        this.settlementFund = settlementFund;
    }

    public BigDecimal getSettlementSelf() {
        return settlementSelf;
    }

    public void setSettlementSelf(BigDecimal settlementSelf) {
        this.settlementSelf = settlementSelf;
    }

    public boolean isBalanced() {
        return balanced;
    }

    public void setBalanced(boolean balanced) {
        this.balanced = balanced;
    }
}
