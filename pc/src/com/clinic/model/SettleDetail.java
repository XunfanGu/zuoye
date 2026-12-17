package com.clinic.model;

import java.math.BigDecimal;

/**
 * 医保结算费用明细
 */
public class SettleDetail {

    private int id;
    private int tradeId;
    private String itemCode;
    private String itemName;
    private String category;
    private BigDecimal unitPrice;
    private int quantity;
    private BigDecimal totalAmount;
    private BigDecimal selfRatio;
    private BigDecimal fundPay;
    private BigDecimal selfPay;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getTradeId() {
        return tradeId;
    }

    public void setTradeId(int tradeId) {
        this.tradeId = tradeId;
    }

    public String getItemCode() {
        return itemCode;
    }

    public void setItemCode(String itemCode) {
        this.itemCode = itemCode;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public BigDecimal getSelfRatio() {
        return selfRatio;
    }

    public void setSelfRatio(BigDecimal selfRatio) {
        this.selfRatio = selfRatio;
    }

    public BigDecimal getFundPay() {
        return fundPay;
    }

    public void setFundPay(BigDecimal fundPay) {
        this.fundPay = fundPay;
    }

    public BigDecimal getSelfPay() {
        return selfPay;
    }

    public void setSelfPay(BigDecimal selfPay) {
        this.selfPay = selfPay;
    }
}
