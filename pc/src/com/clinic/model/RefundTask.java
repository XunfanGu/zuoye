package com.clinic.model;

import java.math.BigDecimal;
import java.sql.Timestamp;

/**
 * 退款兜底任务：挂号或退费事务失败时落库，由管理端人工核实处理。
 */
public class RefundTask {

    private int id;
    private Integer regId;
    private String taskType;
    private BigDecimal amount;
    private String reason;
    private String operator;
    private String status;
    private String remark;
    private Timestamp createTime;
    private Timestamp doneTime;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Integer getRegId() {
        return regId;
    }

    public void setRegId(Integer regId) {
        this.regId = regId;
    }

    public String getTaskType() {
        return taskType;
    }

    public void setTaskType(String taskType) {
        this.taskType = taskType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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

    public Timestamp getDoneTime() {
        return doneTime;
    }

    public void setDoneTime(Timestamp doneTime) {
        this.doneTime = doneTime;
    }

    public String getTaskTypeText() {
        if ("REGISTER_FAIL".equals(taskType)) {
            return "挂号失败退款兜底";
        }
        if ("REFUND_FAIL".equals(taskType)) {
            return "退号退费异常";
        }
        if ("SETTLEMENT_REFUND_FAIL".equals(taskType)) {
            return "诊疗退费异常";
        }
        return taskType;
    }
}
