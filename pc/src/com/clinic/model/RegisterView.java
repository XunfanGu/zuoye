package com.clinic.model;

import com.clinic.util.MaskUtil;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;

public class RegisterView {

    private int id;
    private int patientId;
    private String patientNo;
    private String medicalNo;
    private String patientName;
    private String idCard;
    private String phone;
    private int isOver;
    private String refundReason;
    private Timestamp refundTime;
    private String refundOperator;
    private int receiptStatus = 1;
    private int scheduleId;
    private String deptName;
    private String doctorName;
    private String doctorTitle;
    private Date workDate;
    private String period;
    private BigDecimal regFee;
    private String payType;
    private String settleType;
    private int status;
    private String channel;
    private Timestamp createTime;
    private Timestamp visitTime;
    private Timestamp callTime;
    private int diseaseId;
    private String diseaseName;
    private BigDecimal treatFee;
    private String diagnosis;
    private BigDecimal insuranceRatio;
    private int settleStatus;
    private Timestamp settleTime;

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

    public String getPatientNo() {
        return patientNo;
    }

    public void setPatientNo(String patientNo) {
        this.patientNo = patientNo;
    }

    public String getMedicalNo() {
        return medicalNo;
    }

    public void setMedicalNo(String medicalNo) {
        this.medicalNo = medicalNo;
    }

    public int getIsOver() {
        return isOver;
    }

    public void setIsOver(int isOver) {
        this.isOver = isOver;
    }

    public String getRefundReason() {
        return refundReason;
    }

    public void setRefundReason(String refundReason) {
        this.refundReason = refundReason;
    }

    public Timestamp getRefundTime() {
        return refundTime;
    }

    public void setRefundTime(Timestamp refundTime) {
        this.refundTime = refundTime;
    }

    public String getRefundOperator() {
        return refundOperator;
    }

    public void setRefundOperator(String refundOperator) {
        this.refundOperator = refundOperator;
    }

    public int getReceiptStatus() {
        return receiptStatus;
    }

    public void setReceiptStatus(int receiptStatus) {
        this.receiptStatus = receiptStatus;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public String getIdCard() {
        return idCard;
    }

    public void setIdCard(String idCard) {
        this.idCard = idCard;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public int getScheduleId() {
        return scheduleId;
    }

    public void setScheduleId(int scheduleId) {
        this.scheduleId = scheduleId;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public void setDoctorName(String doctorName) {
        this.doctorName = doctorName;
    }

    public String getDoctorTitle() {
        return doctorTitle;
    }

    public void setDoctorTitle(String doctorTitle) {
        this.doctorTitle = doctorTitle;
    }

    public Date getWorkDate() {
        return workDate;
    }

    public void setWorkDate(Date workDate) {
        this.workDate = workDate;
    }

    public String getPeriod() {
        return period;
    }

    public void setPeriod(String period) {
        this.period = period;
    }

    public BigDecimal getRegFee() {
        return regFee;
    }

    public void setRegFee(BigDecimal regFee) {
        this.regFee = regFee;
    }

    public String getPayType() {
        return payType;
    }

    public void setPayType(String payType) {
        this.payType = payType;
    }

    public String getSettleType() {
        return settleType;
    }

    public void setSettleType(String settleType) {
        this.settleType = settleType;
    }

    public String getSettleTypeText() {
        if ("medical".equals(settleType)) {
            return "医保结算";
        }
        if ("cash".equals(settleType)) {
            return "自费结算";
        }
        return "待医生指定";
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public Timestamp getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Timestamp createTime) {
        this.createTime = createTime;
    }

    public Timestamp getVisitTime() {
        return visitTime;
    }

    public void setVisitTime(Timestamp visitTime) {
        this.visitTime = visitTime;
    }

    public Timestamp getCallTime() {
        return callTime;
    }

    public void setCallTime(Timestamp callTime) {
        this.callTime = callTime;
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

    public String getDiagnosis() {
        return diagnosis;
    }

    public void setDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    public BigDecimal getInsuranceRatio() {
        return insuranceRatio;
    }

    public void setInsuranceRatio(BigDecimal insuranceRatio) {
        this.insuranceRatio = insuranceRatio;
    }

    public int getSettleStatus() {
        return settleStatus;
    }

    public void setSettleStatus(int settleStatus) {
        this.settleStatus = settleStatus;
    }

    public Timestamp getSettleTime() {
        return settleTime;
    }

    public void setSettleTime(Timestamp settleTime) {
        this.settleTime = settleTime;
    }

    public String getSettleStatusText() {
        if (settleStatus == 1) {
            return "已结算";
        }
        if (settleStatus == 2) {
            return "已退费";
        }
        return "未结算";
    }

    public String getSettleStatusClass() {
        if (settleStatus == 1) {
            return "badge-success";
        }
        if (settleStatus == 2) {
            return "badge-muted";
        }
        return "badge-warning";
    }

    public String getStatusText() {
        if (status == 2) {
            return "已接诊";
        }
        if (status == 3) {
            return "已退号";
        }
        if (status == 4) {
            return "就诊中";
        }
        return "候诊中";
    }

    public String getStatusClass() {
        if (status == 2) {
            return "badge-success";
        }
        if (status == 3) {
            return "badge-muted";
        }
        if (status == 4) {
            return "badge-info";
        }
        return "badge-warning";
    }

    public String getPayTypeText() {
        return "medical".equals(payType) ? "医保" : "现金";
    }

    public String getChannelText() {
        if ("kiosk".equals(channel)) {
            return "自助机";
        }
        if ("mobile".equals(channel)) {
            return "手机端";
        }
        return "人工窗口";
    }

    public String getPeriodText() {
        return "AM".equals(period) ? "上午" : "下午";
    }

    public String getIdCardMask() {
        return MaskUtil.idCard(idCard);
    }

    public String getPhoneMask() {
        return MaskUtil.phone(phone);
    }

    public boolean isOverQuota() {
        return isOver == 1;
    }
}
