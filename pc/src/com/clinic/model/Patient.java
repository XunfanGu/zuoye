package com.clinic.model;

import com.clinic.util.MaskUtil;

import java.sql.Timestamp;

public class Patient {

    private int id;
    private String patientNo;
    private String medicalNo;
    private String name;
    private String idCard;
    private String tempNo;
    private String archiveType = "normal";
    private Integer mergedTo;
    private String phone;
    private String gender;
    private Timestamp createTime;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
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

    public String getTempNo() {
        return tempNo;
    }

    public void setTempNo(String tempNo) {
        this.tempNo = tempNo;
    }

    public String getArchiveType() {
        return archiveType;
    }

    public void setArchiveType(String archiveType) {
        this.archiveType = archiveType;
    }

    public boolean isTempArchive() {
        return "temp".equals(archiveType);
    }

    public Integer getMergedTo() {
        return mergedTo;
    }

    public void setMergedTo(Integer mergedTo) {
        this.mergedTo = mergedTo;
    }

    public String getDisplayNo() {
        if (tempNo != null && !tempNo.isEmpty()) {
            return tempNo;
        }
        return patientNo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public Timestamp getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Timestamp createTime) {
        this.createTime = createTime;
    }

    public String getIdCardMask() {
        return MaskUtil.idCard(idCard);
    }

    public String getPhoneMask() {
        return MaskUtil.phone(phone);
    }
}
