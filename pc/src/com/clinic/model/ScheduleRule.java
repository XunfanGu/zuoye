package com.clinic.model;

import java.sql.Date;
import java.sql.Timestamp;

/**
 * 排班周期规则：管理员按星期、时段、日期范围自动生成医生排班。
 */
public class ScheduleRule {

    private int id;
    private int doctorId;
    private int deptId;
    private String doctorName;
    private String deptName;
    private String weekdays;
    private String period;
    private int totalNum;
    private Date startDate;
    private Date endDate;
    private int status = 1;
    private Timestamp createTime;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(int doctorId) {
        this.doctorId = doctorId;
    }

    public int getDeptId() {
        return deptId;
    }

    public void setDeptId(int deptId) {
        this.deptId = deptId;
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

    public String getWeekdays() {
        return weekdays;
    }

    public void setWeekdays(String weekdays) {
        this.weekdays = weekdays;
    }

    public String getPeriod() {
        return period;
    }

    public void setPeriod(String period) {
        this.period = period;
    }

    public int getTotalNum() {
        return totalNum;
    }

    public void setTotalNum(int totalNum) {
        this.totalNum = totalNum;
    }

    public Date getStartDate() {
        return startDate;
    }

    public void setStartDate(Date startDate) {
        this.startDate = startDate;
    }

    public Date getEndDate() {
        return endDate;
    }

    public void setEndDate(Date endDate) {
        this.endDate = endDate;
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

    public String getWeekdayText() {
        if (weekdays == null || weekdays.trim().isEmpty()) {
            return "-";
        }
        StringBuilder text = new StringBuilder();
        for (String part : weekdays.split(",")) {
            String name = weekdayName(part.trim());
            if (name != null) {
                if (text.length() > 0) {
                    text.append("、");
                }
                text.append(name);
            }
        }
        return text.length() == 0 ? "-" : text.toString();
    }

    public String getPeriodText() {
        if ("AM".equals(period)) {
            return "上午";
        }
        if ("PM".equals(period)) {
            return "下午";
        }
        return "上午+下午";
    }

    public String getStatusText() {
        return status == 1 ? "启用" : "停用";
    }

    private String weekdayName(String value) {
        switch (value) {
            case "1": return "周一";
            case "2": return "周二";
            case "3": return "周三";
            case "4": return "周四";
            case "5": return "周五";
            case "6": return "周六";
            case "7": return "周日";
            default: return null;
        }
    }
}
