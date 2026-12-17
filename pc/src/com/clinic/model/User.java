package com.clinic.model;

public class User {

    private int id;
    private String username;
    private String realName;
    private String role;
    private Integer doctorId;
    private String doctorName;
    private int status = 1;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Integer getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(Integer doctorId) {
        this.doctorId = doctorId;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public void setDoctorName(String doctorName) {
        this.doctorName = doctorName;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getStatusText() {
        return status == 1 ? "启用" : "停用";
    }

    public String getRoleText() {
        if ("admin".equals(role)) {
            return "系统管理员";
        }
        if ("window".equals(role)) {
            return "收费员";
        }
        if ("doctor".equals(role)) {
            return "医生";
        }
        return role;
    }
}
