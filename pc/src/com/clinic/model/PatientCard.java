package com.clinic.model;

import java.sql.Timestamp;

/**
 * 患者卡证绑定关系：一张患者档案可绑定身份证、医保卡、电子凭证等多种介质。
 */
public class PatientCard {

    private int id;
    private int patientId;
    private String cardType;
    private String cardNo;
    private int status;
    private Timestamp createTime;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getPatientId() {
        return patientId;
    }

    public void setPatientId(int patientId) {
        this.patientId = patientId;
    }

    public String getCardType() {
        return cardType;
    }

    public void setCardType(String cardType) {
        this.cardType = cardType;
    }

    public String getCardNo() {
        return cardNo;
    }

    public void setCardNo(String cardNo) {
        this.cardNo = cardNo;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public Timestamp getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Timestamp createTime) {
        this.createTime = createTime;
    }

    public String getCardTypeText() {
        if ("idcard".equals(cardType)) {
            return "身份证";
        }
        if ("medical".equals(cardType)) {
            return "医保卡";
        }
        if ("voucher".equals(cardType)) {
            return "电子凭证";
        }
        return cardType;
    }
}
