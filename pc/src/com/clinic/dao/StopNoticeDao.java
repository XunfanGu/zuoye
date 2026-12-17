package com.clinic.dao;

import com.clinic.model.StopNotice;
import com.clinic.util.DBUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 医生停诊后的已挂号患者处理：生成待通知记录，支持转诊到同科室其他号源或直接退号。
 */
public class StopNoticeDao {

    private final RegisterDao registerDao = new RegisterDao();

    /**
     * 医生停诊时，为今日及未来仍处于候诊/就诊中的挂号单生成通知记录。
     */
    public int createForDoctor(int doctorId) {
        String sql = "INSERT IGNORE INTO stop_notice (doctor_id, reg_id, patient_id, message, status) "
                + "SELECT s.doctor_id, r.id, r.patient_id, "
                + "CONCAT('医生停诊，原挂号单 R', r.id, ' 需转诊或退号'), 'PENDING' "
                + "FROM register r JOIN schedule s ON r.schedule_id = s.id "
                + "WHERE s.doctor_id = ? AND s.work_date >= CURDATE() AND r.status IN (1, 4)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            return ps.executeUpdate();
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    public List<StopNotice> findPending() {
        List<StopNotice> list = new ArrayList<>();
        String sql = "SELECT n.id, n.doctor_id, n.reg_id, n.patient_id, n.message, n.status, "
                + "n.action, n.handle_note, n.operator, n.create_time, n.done_time, "
                + "p.patient_no, p.name AS patient_name, p.phone, "
                + "d.name AS doctor_name, s.dept_id, dp.name AS dept_name, s.work_date, s.period "
                + "FROM stop_notice n "
                + "JOIN register r ON n.reg_id = r.id "
                + "JOIN patient p ON n.patient_id = p.id "
                + "JOIN schedule s ON r.schedule_id = s.id "
                + "JOIN doctor d ON n.doctor_id = d.id "
                + "JOIN dept dp ON s.dept_id = dp.id "
                + "WHERE n.status = 'PENDING' ORDER BY n.id";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                StopNotice notice = new StopNotice();
                notice.setId(rs.getInt("id"));
                notice.setDoctorId(rs.getInt("doctor_id"));
                notice.setRegId(rs.getInt("reg_id"));
                notice.setPatientId(rs.getInt("patient_id"));
                notice.setMessage(rs.getString("message"));
                notice.setStatus(rs.getString("status"));
                notice.setAction(rs.getString("action"));
                notice.setHandleNote(rs.getString("handle_note"));
                notice.setOperator(rs.getString("operator"));
                notice.setCreateTime(rs.getTimestamp("create_time"));
                notice.setDoneTime(rs.getTimestamp("done_time"));
                notice.setPatientNo(rs.getString("patient_no"));
                notice.setPatientName(rs.getString("patient_name"));
                notice.setPhone(rs.getString("phone"));
                notice.setDoctorName(rs.getString("doctor_name"));
                notice.setDeptId(rs.getInt("dept_id"));
                notice.setDeptName(rs.getString("dept_name"));
                notice.setWorkDate(rs.getDate("work_date"));
                notice.setPeriod(rs.getString("period"));
                list.add(notice);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    /**
     * 转诊：把原挂号单改到同科室其他医生号源，恢复原号源并扣减新号源。
     */
    public RegisterDao.Result transfer(int noticeId, int newScheduleId, String operator) {
        String noticeSql = "SELECT reg_id, status FROM stop_notice WHERE id = ? FOR UPDATE";
        String regSql = "SELECT status, schedule_id, reg_fee, is_over FROM register WHERE id = ? FOR UPDATE";
        String oldScheduleSql = "SELECT dept_id FROM schedule WHERE id = ?";
        String newScheduleSql = "SELECT s.dept_id, s.remain_num, d.reg_fee "
                + "FROM schedule s JOIN doctor d ON s.doctor_id = d.id "
                + "WHERE s.id = ? AND s.work_date >= CURDATE() FOR UPDATE";
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int regId;
                String noticeStatus;
                try (PreparedStatement ps = conn.prepareStatement(noticeSql)) {
                    ps.setInt(1, noticeId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return new RegisterDao.Result(false, "停诊通知不存在", 0);
                        }
                        regId = rs.getInt("reg_id");
                        noticeStatus = rs.getString("status");
                    }
                }
                if (!"PENDING".equals(noticeStatus)) {
                    conn.rollback();
                    return new RegisterDao.Result(false, "该停诊通知已处理，请勿重复操作", 0);
                }
                int regStatus;
                int oldScheduleId;
                int oldIsOver;
                BigDecimal oldFee;
                try (PreparedStatement ps = conn.prepareStatement(regSql)) {
                    ps.setInt(1, regId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return new RegisterDao.Result(false, "原挂号单不存在", 0);
                        }
                        regStatus = rs.getInt("status");
                        oldScheduleId = rs.getInt("schedule_id");
                        oldFee = rs.getBigDecimal("reg_fee");
                        oldIsOver = rs.getInt("is_over");
                    }
                }
                if (regStatus == 2 || regStatus == 3) {
                    conn.rollback();
                    return new RegisterDao.Result(false, "该挂号单已接诊或已退号，不能再转诊", 0);
                }
                int oldDeptId;
                try (PreparedStatement ps = conn.prepareStatement(oldScheduleSql)) {
                    ps.setInt(1, oldScheduleId);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        oldDeptId = rs.getInt("dept_id");
                    }
                }
                if (newScheduleId == oldScheduleId) {
                    conn.rollback();
                    return new RegisterDao.Result(false, "请选择其他医生的号源进行转诊", 0);
                }
                int newDeptId;
                int remain;
                BigDecimal newFee;
                try (PreparedStatement ps = conn.prepareStatement(newScheduleSql)) {
                    ps.setInt(1, newScheduleId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return new RegisterDao.Result(false, "目标号源不存在或已过期", 0);
                        }
                        newDeptId = rs.getInt("dept_id");
                        remain = rs.getInt("remain_num");
                        newFee = rs.getBigDecimal("reg_fee");
                    }
                }
                if (remain <= 0) {
                    conn.rollback();
                    return new RegisterDao.Result(false, "目标号源已满，请选择其他号源", 0);
                }
                if (newDeptId != oldDeptId) {
                    conn.rollback();
                    return new RegisterDao.Result(false, "转诊仅支持同科室号源", 0);
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE register SET schedule_id = ?, status = 1, call_time = NULL, reg_fee = ? "
                                + "WHERE id = ?")) {
                    ps.setInt(1, newScheduleId);
                    ps.setBigDecimal(2, newFee);
                    ps.setInt(3, regId);
                    ps.executeUpdate();
                }
                String restoreOldSql = oldIsOver == 1
                        ? "UPDATE schedule SET remain_num = remain_num + 1 "
                          + "WHERE id = ? AND remain_num < total_num"
                        : "UPDATE schedule SET remain_num = remain_num + 1 WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(restoreOldSql)) {
                    ps.setInt(1, oldScheduleId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE schedule SET remain_num = remain_num - 1 WHERE id = ?")) {
                    ps.setInt(1, newScheduleId);
                    ps.executeUpdate();
                }
                BigDecimal diff = newFee.subtract(oldFee);
                if (diff.signum() != 0) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO finance_record (reg_id, pay_type, amount, remark) "
                                    + "VALUES (?, 'cash', ?, '停诊转诊号别差价')")) {
                        ps.setInt(1, regId);
                        ps.setBigDecimal(2, diff);
                        ps.executeUpdate();
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE stop_notice SET status = 'DONE', action = 'TRANSFERRED', "
                                + "handle_note = ?, operator = ?, done_time = NOW() WHERE id = ?")) {
                    ps.setString(1, "已转诊至号源 " + newScheduleId + "（电话通知患者）");
                    ps.setString(2, operator);
                    ps.setInt(3, noticeId);
                    ps.executeUpdate();
                }
                conn.commit();
                return new RegisterDao.Result(true, "转诊成功，请电话通知患者新的就诊时间", regId);
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return new RegisterDao.Result(false, "系统繁忙，转诊失败，请重试", 0);
        }
    }

    /**
     * 停诊退号：复用窗口退号退费事务，原因统一记录为医生停诊。
     */
    public RegisterDao.Result refund(int noticeId, String operator) {
        String sql = "SELECT reg_id, status FROM stop_notice WHERE id = ?";
        int regId;
        String status;
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, noticeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return new RegisterDao.Result(false, "停诊通知不存在", 0);
                }
                regId = rs.getInt("reg_id");
                status = rs.getString("status");
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return new RegisterDao.Result(false, "系统繁忙，退号失败", 0);
        }
        if (!"PENDING".equals(status)) {
            return new RegisterDao.Result(false, "该停诊通知已处理，请勿重复操作", 0);
        }
        RegisterDao.Result result = registerDao.refund(regId, "医生停诊，系统代办退号",
                operator, "window");
        if (result.isSuccess()) {
            try (Connection conn = DBUtil.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "UPDATE stop_notice SET status = 'DONE', action = 'REFUNDED', "
                                 + "handle_note = ?, operator = ?, done_time = NOW() WHERE id = ?")) {
                ps.setString(1, "已退号退费，请电话告知患者");
                ps.setString(2, operator);
                ps.setInt(3, noticeId);
                ps.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        return result;
    }
}
