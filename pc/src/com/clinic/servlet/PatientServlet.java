package com.clinic.servlet;

import com.clinic.dao.PatientDao;
import com.clinic.model.Patient;
import com.clinic.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLIntegrityConstraintViolationException;

/**
 * 窗口建档：生成门诊号/病历号、身份证防重、无证件临时档案、卡证绑定与重复档案合并。
 */
@WebServlet(urlPatterns = {"/patient/add", "/patient/merge", "/patient/bind", "/patient/update-phone"})
public class PatientServlet extends HttpServlet {

    private final PatientDao patientDao = new PatientDao();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = req.getServletPath();
        if ("/patient/merge".equals(path)) {
            merge(req, resp);
        } else if ("/patient/bind".equals(path)) {
            bind(req, resp);
        } else if ("/patient/update-phone".equals(path)) {
            updatePhone(req, resp);
        } else {
            add(req, resp);
        }
    }

    private void add(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String name = trim(req.getParameter("name"));
        String idCard = trim(req.getParameter("idCard")).toUpperCase();
        String phone = trim(req.getParameter("phone"));
        String gender = trim(req.getParameter("gender"));
        boolean noIdCard = "1".equals(req.getParameter("noIdCard"));

        String msg;
        String type = "error";
        String patientNo = null;

        if (name.isEmpty()) {
            msg = "请填写患者姓名";
        } else if (!idCard.isEmpty() && !idCard.matches("\\d{15}|\\d{17}[\\dXx]")) {
            msg = "身份证号格式不正确（15 位或 18 位）";
        } else if (idCard.isEmpty() && !noIdCard) {
            msg = "请填写身份证号，或勾选无证件建档（新生儿/无证件患者）";
        } else if (!phone.isEmpty() && !phone.matches("1[3-9]\\d{9}")) {
            msg = "手机号码格式不正确";
        } else if (gender.isEmpty()) {
            msg = "请选择性别";
        } else {
            Patient exists = idCard.isEmpty() ? null : patientDao.findByIdCard(idCard);
            if (!idCard.isEmpty() && exists != null) {
                msg = "患者已存在，门诊号：" + exists.getPatientNo()
                        + "，病历号：" + exists.getMedicalNo();
            } else {
                Patient patient = new Patient();
                patient.setName(name);
                patient.setIdCard(idCard.isEmpty() ? null : idCard);
                patient.setPhone(phone);
                patient.setGender(gender);
                patient.setArchiveType(idCard.isEmpty() ? "temp" : "normal");
                try {
                    patientNo = patientDao.insert(patient);
                    Patient created = patientDao.findByNoOrIdCard(patientNo);
                    msg = "建档成功，门诊号 " + patientNo
                            + (created == null ? "" : "，病历号 " + created.getMedicalNo())
                            + (idCard.isEmpty() ? "，已生成无证件临时档案" : "");
                    type = "success";
                } catch (SQLIntegrityConstraintViolationException e) {
                    msg = "患者已存在（身份证号重复），请勿重复建档";
                } catch (Exception e) {
                    e.printStackTrace();
                    msg = "建档失败，请稍后重试";
                }
            }
        }
        forward(req, resp, "/WEB-INF/views/window/patient_add.jsp", msg, type, patientNo);
    }

    private void merge(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String sourceNo = trim(req.getParameter("sourceNo"));
        String targetNo = trim(req.getParameter("targetNo"));
        String msg;
        if (sourceNo.isEmpty() || targetNo.isEmpty()) {
            msg = "请填写源档案与目标档案的门诊号或病历号";
        } else if (sourceNo.equalsIgnoreCase(targetNo)) {
            msg = "源档案与目标档案不能相同";
        } else {
            msg = patientDao.merge(sourceNo, targetNo, operator(req));
        }
        forward(req, resp, "/WEB-INF/views/window/patient_manage.jsp", msg,
                msg.startsWith("合并成功") ? "success" : "error", null);
    }

    private void bind(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String keyword = trim(req.getParameter("patientNo"));
        String cardType = trim(req.getParameter("cardType"));
        String cardNo = trim(req.getParameter("cardNo"));
        String msg;
        String type = "error";
        if (keyword.isEmpty() || cardNo.isEmpty()) {
            msg = "请填写患者门诊号/病历号与卡号";
        } else if (!"idcard".equals(cardType) && !"medical".equals(cardType)
                && !"voucher".equals(cardType)) {
            msg = "请选择有效的卡证类型";
        } else {
            Patient patient = patientDao.findByNoOrIdCard(keyword);
            if (patient == null) {
                msg = "未找到患者档案：" + keyword;
            } else if (patientDao.bindCard(patient.getId(), cardType, cardNo)) {
                msg = "卡证绑定成功：" + patient.getPatientNo() + " ← " + cardNo;
                type = "success";
            } else {
                msg = "绑定失败：该卡号已绑定其他档案或重复绑定";
            }
        }
        forward(req, resp, "/WEB-INF/views/window/patient_manage.jsp", msg, type, null);
    }

    private void updatePhone(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String keyword = trim(req.getParameter("patientNo"));
        String phone = trim(req.getParameter("phone"));
        String msg;
        String type = "error";
        Patient patient = keyword.isEmpty() ? null : patientDao.findByNoOrIdCard(keyword);
        if (patient == null) {
            msg = "未找到患者档案：" + keyword;
        } else if (!phone.isEmpty() && !phone.matches("1[3-9]\\d{9}")) {
            msg = "手机号码格式不正确";
        } else {
            try {
                patientDao.updatePhone(patient.getId(), phone, operator(req));
                msg = "手机号已更新，变更已记录留痕";
                type = "success";
            } catch (Exception e) {
                e.printStackTrace();
                msg = "修改失败，请稍后重试";
            }
        }
        forward(req, resp, "/WEB-INF/views/window/patient_manage.jsp", msg, type, null);
    }

    private void forward(HttpServletRequest req, HttpServletResponse resp, String viewPath,
                         String msg, String type, String patientNo)
            throws ServletException, IOException {
        req.setAttribute("msg", msg);
        req.setAttribute("msgType", type);
        req.setAttribute("patientNo", patientNo);
        if (viewPath.contains("patient_manage")) {
            req.setAttribute("recentChangeList", patientDao.findRecentChangeLogs(20));
        }
        req.getRequestDispatcher(viewPath).forward(req, resp);
    }

    private String operator(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("loginUser");
        return user == null ? "系统" : user.getRealName();
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
