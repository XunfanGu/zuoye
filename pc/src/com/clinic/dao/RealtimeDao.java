package com.clinic.dao;

import com.clinic.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * 实时数据版本号：页面轮询该版本，发生变化时自动刷新。
 */
public class RealtimeDao {

    public String version(String scope, Integer doctorId) {
        try (Connection conn = DBUtil.getConnection()) {
            if ("doctor".equals(scope)) {
                return doctorVersion(conn, doctorId);
            }
            if ("window".equals(scope)) {
                return windowVersion(conn);
            }
            if ("kiosk".equals(scope)) {
                return kioskVersion(conn);
            }
            return adminVersion(conn);
        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }

    private String doctorVersion(Connection conn, Integer doctorId) throws Exception {
        String sql = "SELECT CONCAT(COUNT(*), ':', IFNULL(SUM(r.status), 0), ':', "
                + "IFNULL(MAX(r.id), 0), ':', "
                + "IFNULL(MAX(COALESCE(r.visit_time, r.call_time)), ''), ':', "
                + "IFNULL(MAX(r.settle_time), ''), ':', "
                + "IFNULL(SUM(CASE WHEN r.status = 2 AND r.settle_status = 0 THEN 1 ELSE 0 END), 0)) "
                + "FROM register r JOIN schedule s ON r.schedule_id = s.id "
                + "WHERE s.doctor_id = ? AND s.work_date = CURDATE()";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId == null ? -1 : doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : "";
            }
        }
    }

    private String windowVersion(Connection conn) throws Exception {
        String sql = "SELECT CONCAT("
                + "(SELECT COUNT(*) FROM register WHERE status = 2 AND settle_status = 0), ':', "
                + "(SELECT IFNULL(MAX(id), 0) FROM register), ':', "
                + "(SELECT IFNULL(SUM(status), 0) FROM register), ':', "
                + "(SELECT IFNULL(MAX(settle_time), '') FROM register), ':', "
                + "(SELECT IFNULL(MAX(id), 0) FROM finance_record), ':', "
                + "(SELECT IFNULL(SUM(remain_num), 0) FROM schedule WHERE work_date = CURDATE()))";
        return queryString(conn, sql);
    }

    private String kioskVersion(Connection conn) throws Exception {
        String sql = "SELECT CONCAT("
                + "(SELECT IFNULL(SUM(remain_num), 0) FROM schedule WHERE work_date = CURDATE()), ':', "
                + "(SELECT IFNULL(MAX(id), 0) FROM register), ':', "
                + "(SELECT IFNULL(MAX(id), 0) FROM finance_record))";
        return queryString(conn, sql);
    }

    private String adminVersion(Connection conn) throws Exception {
        String sql = "SELECT CONCAT("
                + "(SELECT COUNT(*) FROM register), ':', "
                + "(SELECT IFNULL(MAX(id), 0) FROM register), ':', "
                + "(SELECT IFNULL(SUM(status), 0) FROM register), ':', "
                + "(SELECT IFNULL(MAX(id), 0) FROM finance_record), ':', "
                + "(SELECT IFNULL(MAX(settle_time), '') FROM register), ':', "
                + "(SELECT COUNT(*) FROM doctor), ':', "
                + "(SELECT IFNULL(SUM(status), 0) FROM doctor), ':', "
                + "(SELECT IFNULL(MAX(id), 0) FROM doctor), ':', "
                + "(SELECT COUNT(*) FROM dept), ':', "
                + "(SELECT IFNULL(MAX(id), 0) FROM dept), ':', "
                + "(SELECT COUNT(*) FROM disease), ':', "
                + "(SELECT IFNULL(SUM(status), 0) FROM disease), ':', "
                + "(SELECT COUNT(*) FROM schedule), ':', "
                + "(SELECT IFNULL(SUM(remain_num), 0) FROM schedule WHERE work_date = CURDATE()), ':', "
                + "(SELECT COUNT(*) FROM sys_user), ':', "
                + "(SELECT IFNULL(MAX(id), 0) FROM sys_user))";
        return queryString(conn, sql);
    }

    private String queryString(Connection conn, String sql) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getString(1) : "";
        }
    }
}
