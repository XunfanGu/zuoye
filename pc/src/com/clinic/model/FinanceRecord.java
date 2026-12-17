package com.clinic.model;

import java.math.BigDecimal;
import java.sql.Timestamp;

/**
 * 财务流水视图（挂号收费、诊疗结算、退费红冲）
 */
public class FinanceRecord {

    private int id;
    private int regId;
    private String patientName;
    private String doctorName;
    private String deptName;
    private String payType;
    private BigDecimal amount;
    private String remark;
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

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public void setDoctorName(String doctorName) {
        this.doctorName = doctorName;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    public String getPayType() {
        return payType;
    }

    public void setPayType(String payType) {
        this.payType = payType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Timestamp getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Timestamp createTime) {
        this.createTime = createTime;
    }

    public String getPayTypeText() {
        if ("medical".equals(payType)) {
            return "医保基金";
        }
        if ("account".equals(payType)) {
            return "个人账户";
        }
        if ("cash".equals(payType)) {
            return "现金";
        }
        return payType;
    }

    public boolean isRefund() {
        return amount != null && amount.signum() < 0;
    }
}
