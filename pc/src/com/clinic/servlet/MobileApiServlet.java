package com.clinic.servlet;

import com.clinic.dao.DeptDao;
import com.clinic.dao.DoctorDao;
import com.clinic.dao.InsurancePersonDao;
import com.clinic.dao.PatientDao;
import com.clinic.dao.RegisterDao;
import com.clinic.dao.ScheduleDao;
import com.clinic.model.Dept;
import com.clinic.model.Doctor;
import com.clinic.model.InsurancePerson;
import com.clinic.model.Patient;
import com.clinic.model.RegisterView;
import com.clinic.model.Schedule;
import com.clinic.service.KioskIdentityService;
import com.clinic.util.IdCardResolver;
import com.clinic.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Base64;
import java.util.List;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * 手机端（小程序）JSON 接口。
 * 科室、医生、号源、患者档案、挂号记录均直接读写 clinic 主库；
 * 登录建档时同步参保库与模拟医保平台人员库，挂号与退号复用 PC 端同一套事务逻辑。
 */
@WebServlet("/mapi/*")
public class MobileApiServlet extends HttpServlet {

    private static final String SESSION_PATIENT = "mobilePatientId";

    /** 手机端登录令牌：签名自校验，避免小程序端 Cookie 丢失导致登录态失效。 */
    private static final String TOKEN_SECRET = "clinic-mobile-token-2026";
    private static final long TOKEN_TTL = 7L * 24 * 60 * 60 * 1000;

    private final DeptDao deptDao = new DeptDao();
    private final DoctorDao doctorDao = new DoctorDao();
    private final ScheduleDao scheduleDao = new ScheduleDao();
    private final PatientDao patientDao = new PatientDao();
    private final InsurancePersonDao insurancePersonDao = new InsurancePersonDao();
    private final RegisterDao registerDao = new RegisterDao();
    private final KioskIdentityService identityService = new KioskIdentityService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();

        if ("/ping".equals(path)) {
            write(resp, 200, "{\"success\":true,\"server\":\"clinic-mobile\",\"time\":\""
                    + formatTime(new Timestamp(System.currentTimeMillis())) + "\"}");
        } else if ("/depts".equals(path)) {
            writeDepts(resp);
        } else if ("/doctors".equals(path)) {
            writeDoctors(resp, parseInt(req.getParameter("deptId"), -1));
        } else if ("/schedules".equals(path)) {
            writeSchedules(resp, parseInt(req.getParameter("doctorId"), -1),
                    parseDate(req.getParameter("date")));
        } else if ("/profile".equals(path)) {
            Patient patient = currentPatient(req);
            if (patient == null) {
                writeError(resp, 401, "请先登录");
                return;
            }
            writeProfile(resp, patient, insuranceOf(patient), false, null);
        } else if ("/records".equals(path)) {
            Patient patient = currentPatient(req);
            if (patient == null) {
                writeError(resp, 401, "请先登录");
                return;
            }
            writeRecords(resp, registerDao.findByPatient(patient.getId()));
        } else {
            writeError(resp, 404, "接口不存在");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();

        if ("/login".equals(path)) {
            login(req, resp);
        } else if ("/logout".equals(path)) {
            HttpSession session = req.getSession(false);
            if (session != null) {
                session.removeAttribute(SESSION_PATIENT);
            }
            write(resp, 200, "{\"success\":true,\"message\":\"已退出登录\"}");
        } else if ("/register".equals(path)) {
            register(req, resp);
        } else if ("/refund".equals(path)) {
            refund(req, resp);
        } else {
            writeError(resp, 404, "接口不存在");
        }
    }

    /**
     * 身份证 + 手机号登录：已建档校验手机号，未建档自动建档，
     * 同时写入参保信息并同步模拟医保平台人员库。
     */
    private void login(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String idCard = trim(req.getParameter("idCard")).toUpperCase();
        String phone = trim(req.getParameter("phone"));
        if (!IdCardResolver.isFormatValid(idCard)) {
            writeError(resp, 400, "请输入正确的 18 位身份证号");
            return;
        }
        if (!phone.matches("1[3-9]\\d{9}")) {
            writeError(resp, 400, "请输入正确的 11 位手机号码");
            return;
        }
        try {
            Patient existing = patientDao.findByIdCard(idCard);
            if (existing != null) {
                String archivedPhone = existing.getPhone();
                if (archivedPhone != null && !archivedPhone.isEmpty() && !archivedPhone.equals(phone)) {
                    writeError(resp, 400, "手机号与已建档信息不一致，请核对后重试");
                    return;
                }
                if (archivedPhone == null || archivedPhone.isEmpty()) {
                    patientDao.updatePhone(existing.getId(), phone, "手机端");
                }
            }
            KioskIdentityService.Identity identity = identityService.complete(idCard, phone);
            req.getSession(true).setAttribute(SESSION_PATIENT, identity.getPatient().getId());
            String token = issueToken(identity.getPatient().getId());
            writeProfile(resp, identity.getPatient(), identity.getInsurance(),
                    identity.isAutoCreated(), token);
        } catch (SQLException e) {
            e.printStackTrace();
            writeError(resp, 500, "档案核验失败，请稍后重试");
        }
    }

    /**
     * 手机端挂号：复用 PC 端事务挂号，渠道记为 mobile，挂号费同样现金记账。
     */
    private void register(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Patient patient = currentPatient(req);
        if (patient == null) {
            writeError(resp, 401, "请先登录后再挂号");
            return;
        }
        int scheduleId = parseInt(req.getParameter("scheduleId"), -1);
        if (scheduleId <= 0) {
            writeError(resp, 400, "请选择号源");
            return;
        }
        RegisterDao.Result result = registerDao.create(patient.getId(), scheduleId, "mobile", false,
                patient.getName() + "（手机端）", "");
        if (!result.isSuccess()) {
            writeError(resp, 400, result.getMessage());
            return;
        }
        RegisterView view = registerDao.findById(result.getRegId());
        StringBuilder json = new StringBuilder("{\"success\":true,\"message\":\"")
                .append(JsonUtil.escape(result.getMessage())).append("\",\"data\":")
                .append(registerJson(view)).append("}");
        write(resp, 200, json.toString());
    }

    /**
     * 手机端退号：仅允许操作本人挂号单，退号原因必填，时间窗与红冲逻辑复用 PC 端。
     */
    private void refund(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Patient patient = currentPatient(req);
        if (patient == null) {
            writeError(resp, 401, "请先登录");
            return;
        }
        int regId = parseInt(req.getParameter("regId"), -1);
        String reason = trim(req.getParameter("reason"));
        if (regId <= 0) {
            writeError(resp, 400, "退号参数错误");
            return;
        }
        if (reason.isEmpty()) {
            writeError(resp, 400, "请填写退号原因");
            return;
        }
        RegisterView view = registerDao.findById(regId);
        if (view == null) {
            writeError(resp, 400, "挂号单不存在");
            return;
        }
        if (view.getPatientId() != patient.getId()) {
            writeError(resp, 403, "只能操作本人的挂号单");
            return;
        }
        RegisterDao.Result result = registerDao.refund(regId, reason,
                patient.getName() + "（手机端）", "mobile");
        if (!result.isSuccess()) {
            writeError(resp, 400, result.getMessage());
            return;
        }
        write(resp, 200, "{\"success\":true,\"message\":\"" + JsonUtil.escape(result.getMessage()) + "\"}");
    }

    private void writeDepts(HttpServletResponse resp) throws IOException {
        List<Dept> depts = deptDao.findActive();
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < depts.size(); i++) {
            Dept dept = depts.get(i);
            if (i > 0) {
                json.append(",");
            }
            json.append("{\"id\":").append(dept.getId())
                    .append(",\"name\":\"").append(JsonUtil.escape(dept.getName())).append("\"")
                    .append(",\"location\":\"").append(JsonUtil.escape(dept.getLocation())).append("\"}");
        }
        json.append("]");
        write(resp, 200, json.toString());
    }

    private void writeDoctors(HttpServletResponse resp, int deptId) throws IOException {
        List<Doctor> doctors = deptId > 0 ? doctorDao.findByDept(deptId) : doctorDao.findAll();
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < doctors.size(); i++) {
            Doctor doctor = doctors.get(i);
            if (i > 0) {
                json.append(",");
            }
            json.append("{\"id\":").append(doctor.getId())
                    .append(",\"name\":\"").append(JsonUtil.escape(doctor.getName())).append("\"")
                    .append(",\"title\":\"").append(JsonUtil.escape(doctor.getTitle())).append("\"")
                    .append(",\"regFee\":\"").append(doctor.getRegFee().toPlainString()).append("\"}");
        }
        json.append("]");
        write(resp, 200, json.toString());
    }

    private void writeSchedules(HttpServletResponse resp, int doctorId, java.sql.Date date)
            throws IOException {
        List<Schedule> schedules = doctorId > 0
                ? scheduleDao.findByDoctorAndDate(doctorId, date)
                : scheduleDao.findAvailableByDate(date);
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < schedules.size(); i++) {
            Schedule schedule = schedules.get(i);
            if (i > 0) {
                json.append(",");
            }
            json.append("{\"id\":").append(schedule.getId())
                    .append(",\"period\":\"").append(JsonUtil.escape(schedule.getPeriod())).append("\"")
                    .append(",\"periodText\":\"").append(JsonUtil.escape(schedule.getPeriodText())).append("\"")
                    .append(",\"workDate\":\"").append(schedule.getWorkDate()).append("\"")
                    .append(",\"deptName\":\"").append(JsonUtil.escape(schedule.getDeptName())).append("\"")
                    .append(",\"doctorName\":\"").append(JsonUtil.escape(schedule.getDoctorName())).append("\"")
                    .append(",\"totalNum\":").append(schedule.getTotalNum())
                    .append(",\"remainNum\":").append(schedule.getRemainNum())
                    .append(",\"regFee\":\"").append(schedule.getRegFee().toPlainString()).append("\"}");
        }
        json.append("]");
        write(resp, 200, json.toString());
    }

    private void writeRecords(HttpServletResponse resp, List<RegisterView> records) throws IOException {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < records.size(); i++) {
            if (i > 0) {
                json.append(",");
            }
            json.append(registerJson(records.get(i)));
        }
        json.append("]");
        write(resp, 200, json.toString());
    }

    private void writeProfile(HttpServletResponse resp, Patient patient, InsurancePerson insurance,
                              boolean autoCreated, String token) throws IOException {
        StringBuilder json = new StringBuilder("{\"success\":true");
        json.append(",\"autoCreated\":").append(autoCreated);
        if (token != null) {
            json.append(",\"token\":\"").append(JsonUtil.escape(token)).append("\"");
        }
        json.append(",\"patientId\":").append(patient.getId());
        json.append(",\"name\":\"").append(JsonUtil.escape(patient.getName())).append("\"");
        json.append(",\"patientNo\":\"").append(JsonUtil.escape(patient.getPatientNo())).append("\"");
        json.append(",\"medicalNo\":\"").append(JsonUtil.escape(
                patient.getMedicalNo() == null ? "" : patient.getMedicalNo())).append("\"");
        json.append(",\"idCardMask\":\"").append(JsonUtil.escape(patient.getIdCardMask())).append("\"");
        json.append(",\"phoneMask\":\"").append(JsonUtil.escape(patient.getPhoneMask())).append("\"");
        json.append(",\"gender\":\"").append(JsonUtil.escape(patient.getGender())).append("\"");
        json.append(",\"insurance\":").append(insuranceJson(insurance));
        json.append("}");
        write(resp, 200, json.toString());
    }

    private String insuranceJson(InsurancePerson insurance) {
        if (insurance == null) {
            return "null";
        }
        return "{\"personTypeText\":\"" + JsonUtil.escape(insurance.getPersonTypeText()) + "\""
                + ",\"region\":\"" + JsonUtil.escape(insurance.getRegion()) + "\""
                + ",\"cardNo\":\"" + JsonUtil.escape(insurance.getCardNo()) + "\""
                + ",\"accountBalance\":\"" + insurance.getAccountBalance().toPlainString() + "\""
                + ",\"statusText\":\"" + (insurance.getStatus() == 1 ? "正常" : "异常") + "\"}";
    }

    private String registerJson(RegisterView view) {
        return "{\"id\":" + view.getId()
                + ",\"regNo\":\"R" + String.format("%06d", view.getId()) + "\""
                + ",\"status\":" + view.getStatus()
                + ",\"statusText\":\"" + JsonUtil.escape(view.getStatusText()) + "\""
                + ",\"deptName\":\"" + JsonUtil.escape(view.getDeptName()) + "\""
                + ",\"doctorName\":\"" + JsonUtil.escape(view.getDoctorName()) + "\""
                + ",\"doctorTitle\":\"" + JsonUtil.escape(view.getDoctorTitle()) + "\""
                + ",\"workDate\":\"" + (view.getWorkDate() == null ? "" : view.getWorkDate().toString()) + "\""
                + ",\"periodText\":\"" + JsonUtil.escape(view.getPeriodText()) + "\""
                + ",\"regFee\":\"" + (view.getRegFee() == null ? "0.00" : view.getRegFee().toPlainString()) + "\""
                + ",\"payTypeText\":\"" + JsonUtil.escape(view.getPayTypeText()) + "\""
                + ",\"settleTypeText\":\"" + JsonUtil.escape(view.getSettleTypeText()) + "\""
                + ",\"settleStatusText\":\"" + JsonUtil.escape(view.getSettleStatusText()) + "\""
                + ",\"channelText\":\"" + JsonUtil.escape(view.getChannelText()) + "\""
                + ",\"createTime\":\"" + formatTime(view.getCreateTime()) + "\""
                + ",\"refundReason\":\"" + JsonUtil.escape(view.getRefundReason()) + "\""
                + ",\"diseaseName\":\"" + JsonUtil.escape(view.getDiseaseName()) + "\""
                + ",\"diagnosis\":\"" + JsonUtil.escape(view.getDiagnosis()) + "\""
                + ",\"refundable\":" + (view.getStatus() == 1) + "}";
    }

    private InsurancePerson insuranceOf(Patient patient) {
        if (patient.getIdCard() == null) {
            return null;
        }
        return insurancePersonDao.findByIdCard(patient.getIdCard());
    }

    /**
     * 解析当前就诊人：优先校验请求头登录令牌，兼容旧会话方式。
     */
    private Patient currentPatient(HttpServletRequest req) {
        Integer patientId = patientIdFromToken(req.getHeader("X-Mobile-Token"));
        if (patientId == null) {
            HttpSession session = req.getSession(false);
            Object value = session == null ? null : session.getAttribute(SESSION_PATIENT);
            if (value instanceof Integer) {
                patientId = (Integer) value;
            }
        }
        return patientId == null ? null : patientDao.findById(patientId);
    }

    /**
     * 签发登录令牌：patientId:过期时间 + HMAC-SHA256 签名，Base64URL 编码。
     */
    private String issueToken(int patientId) {
        String payload = patientId + ":" + (System.currentTimeMillis() + TOKEN_TTL);
        return encode(payload.getBytes(StandardCharsets.UTF_8)) + "." + encode(sign(payload));
    }

    private Integer patientIdFromToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            return null;
        }
        String[] parts = token.trim().split("\\.");
        if (parts.length != 2) {
            return null;
        }
        try {
            String payload = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            byte[] signature = Base64.getUrlDecoder().decode(parts[1]);
            if (!MessageDigest.isEqual(signature, sign(payload))) {
                return null;
            }
            String[] fields = payload.split(":");
            if (fields.length != 2 || System.currentTimeMillis() > Long.parseLong(fields[1])) {
                return null;
            }
            return Integer.parseInt(fields[0]);
        } catch (Exception e) {
            return null;
        }
    }

    private byte[] sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(TOKEN_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("令牌签名失败", e);
        }
    }

    private String encode(byte[] data) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(data);
    }

    private String formatTime(Timestamp time) {
        return time == null ? "" : new SimpleDateFormat("yyyy-MM-dd HH:mm").format(time);
    }

    /**
     * 就诊日期缺省或非法按今日处理，且禁止选择过去日期。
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

    private int parseInt(String value, int defaultValue) {
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        write(resp, status, "{\"success\":false,\"message\":\"" + JsonUtil.escape(message) + "\"}");
    }

    private void write(HttpServletResponse resp, int status, String body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        try (PrintWriter out = resp.getWriter()) {
            out.print(body);
        }
    }
}
