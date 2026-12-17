package com.clinic.servlet;

import com.clinic.dao.DeptDao;
import com.clinic.dao.DoctorDao;
import com.clinic.dao.PatientDao;
import com.clinic.dao.ScheduleDao;
import com.clinic.model.Dept;
import com.clinic.model.Doctor;
import com.clinic.model.Patient;
import com.clinic.model.Schedule;
import com.clinic.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

/**
 * 轻量 JSON 接口：科室联动医生、医生联动号源、患者查询
 */
@WebServlet("/api/*")
public class ApiServlet extends HttpServlet {

    private final DeptDao deptDao = new DeptDao();
    private final DoctorDao doctorDao = new DoctorDao();
    private final ScheduleDao scheduleDao = new ScheduleDao();
    private final PatientDao patientDao = new PatientDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        String path = req.getPathInfo();
        PrintWriter out = resp.getWriter();

        if ("/depts".equals(path)) {
            List<Dept> depts = deptDao.findActive();
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < depts.size(); i++) {
                Dept dept = depts.get(i);
                if (i > 0) {
                    json.append(",");
                }
                json.append("{\"id\":").append(dept.getId())
                        .append(",\"name\":\"").append(JsonUtil.escape(dept.getName())).append("\"}");
            }
            json.append("]");
            out.print(json);
        } else if ("/doctors".equals(path)) {
            int deptId = parseInt(req.getParameter("deptId"), -1);
            List<Doctor> doctors = deptId > 0 ? doctorDao.findByDept(deptId) : doctorDao.findAll();
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < doctors.size(); i++) {
                Doctor d = doctors.get(i);
                if (i > 0) {
                    json.append(",");
                }
                json.append("{\"id\":").append(d.getId())
                        .append(",\"name\":\"").append(JsonUtil.escape(d.getName())).append("\"")
                        .append(",\"title\":\"").append(JsonUtil.escape(d.getTitle())).append("\"")
                        .append(",\"regFee\":").append(d.getRegFee().toPlainString())
                        .append("}");
            }
            json.append("]");
            out.print(json);
        } else if ("/schedules".equals(path)) {
            int doctorId = parseInt(req.getParameter("doctorId"), -1);
            java.sql.Date date = parseDate(req.getParameter("date"));
            List<Schedule> schedules = doctorId > 0
                    ? scheduleDao.findByDoctorAndDate(doctorId, date)
                    : scheduleDao.findAvailableByDate(date);
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < schedules.size(); i++) {
                Schedule s = schedules.get(i);
                if (i > 0) {
                    json.append(",");
                }
                json.append("{\"id\":").append(s.getId())
                        .append(",\"period\":\"").append(s.getPeriod()).append("\"")
                        .append(",\"periodText\":\"").append(s.getPeriodText()).append("\"")
                        .append(",\"workDate\":\"").append(s.getWorkDate()).append("\"")
                        .append(",\"deptName\":\"").append(JsonUtil.escape(s.getDeptName())).append("\"")
                        .append(",\"doctorName\":\"").append(JsonUtil.escape(s.getDoctorName())).append("\"")
                        .append(",\"totalNum\":").append(s.getTotalNum())
                        .append(",\"remainNum\":").append(s.getRemainNum())
                        .append(",\"regFee\":").append(s.getRegFee().toPlainString())
                        .append("}");
            }
            json.append("]");
            out.print(json);
        } else if ("/patient".equals(path)) {
            String keyword = req.getParameter("keyword");
            Patient patient = keyword == null ? null : patientDao.findByNoOrIdCard(keyword.trim());
            if (patient == null) {
                out.print("{\"found\":false}");
            } else {
                out.print("{\"found\":true"
                        + ",\"id\":" + patient.getId()
                        + ",\"patientNo\":\"" + JsonUtil.escape(patient.getPatientNo()) + "\""
                        + ",\"medicalNo\":\"" + JsonUtil.escape(patient.getMedicalNo()) + "\""
                        + ",\"name\":\"" + JsonUtil.escape(patient.getName()) + "\""
                        + ",\"idCardMask\":\"" + JsonUtil.escape(patient.getIdCardMask()) + "\""
                        + ",\"phoneMask\":\"" + JsonUtil.escape(patient.getPhoneMask()) + "\""
                        + ",\"tempArchive\":" + patient.isTempArchive()
                        + ",\"gender\":\"" + JsonUtil.escape(patient.getGender()) + "\""
                        + "}");
            }
        } else {
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            out.print("{\"error\":\"not found\"}");
        }
    }

    private int parseInt(String value, int defaultValue) {
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /**
     * 解析患者选择的就诊日期，缺省或非法日期按今日处理，且不允许选择过去日期。
     */
    private java.sql.Date parseDate(String value) {
        java.sql.Date today = java.sql.Date.valueOf(java.time.LocalDate.now());
        if (value == null || value.trim().isEmpty()) {
            return today;
        }
        try {
            java.sql.Date date = java.sql.Date.valueOf(value.trim());
            return date.before(today) ? today : date;
        } catch (Exception e) {
            return today;
        }
    }
}
