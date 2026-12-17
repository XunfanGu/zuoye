package com.clinic.dao;

import com.clinic.model.FinanceRecord;
import com.clinic.util.DBUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 财务统计：按日汇总挂号费、诊疗结算与退费红冲
 */
public class FinanceDao {

    public Map<String, Object> summary(Date date) {
        Map<String, Object> summary = new HashMap<>();
        String sql = "SELECT COUNT(*) AS record_count, "
                + "COALESCE(SUM(amount),0) AS total, "
                + "COALESCE(SUM(CASE WHEN pay_type = 'cash' THEN amount ELSE 0 END),0) AS cash, "
                + "COALESCE(SUM(CASE WHEN pay_type = 'medical' THEN amount ELSE 0 END),0) AS medical, "
                + "COALESCE(SUM(CASE WHEN pay_type = 'account' THEN amount ELSE 0 END),0) AS account, "
                + "COALESCE(SUM(CASE WHEN amount < 0 THEN amount ELSE 0 END),0) AS refund "
                + "FROM finance_record WHERE DATE(create_time) = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, date);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    summary.put("recordCount", rs.getInt("record_count"));
                    summary.put("total", rs.getBigDecimal("total"));
                    summary.put("cash", rs.getBigDecimal("cash"));
                    summary.put("medical", rs.getBigDecimal("medical"));
                    summary.put("account", rs.getBigDecimal("account"));
                    summary.put("refund", rs.getBigDecimal("refund"));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            summary.put("total", BigDecimal.ZERO);
            summary.put("cash", BigDecimal.ZERO);
            summary.put("medical", BigDecimal.ZERO);
            summary.put("account", BigDecimal.ZERO);
            summary.put("refund", BigDecimal.ZERO);
            summary.put("recordCount", 0);
        }
        return summary;
    }

    public List<FinanceRecord> findByDate(Date date) {
        List<FinanceRecord> list = new ArrayList<>();
        String sql = "SELECT f.id, f.reg_id, f.pay_type, f.amount, f.remark, f.create_time, "
                + "p.name AS patient_name, d.name AS doctor_name, dp.name AS dept_name "
                + "FROM finance_record f "
                + "JOIN register r ON f.reg_id = r.id "
                + "JOIN patient p ON r.patient_id = p.id "
                + "JOIN schedule s ON r.schedule_id = s.id "
                + "JOIN doctor d ON s.doctor_id = d.id "
                + "JOIN dept dp ON s.dept_id = dp.id "
                + "WHERE DATE(f.create_time) = ? ORDER BY f.id DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, date);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    private FinanceRecord mapRow(ResultSet rs) throws java.sql.SQLException {
        FinanceRecord record = new FinanceRecord();
        record.setId(rs.getInt("id"));
        record.setRegId(rs.getInt("reg_id"));
        record.setPayType(rs.getString("pay_type"));
        record.setAmount(rs.getBigDecimal("amount"));
        record.setRemark(rs.getString("remark"));
        record.setCreateTime(rs.getTimestamp("create_time"));
        record.setPatientName(rs.getString("patient_name"));
        record.setDoctorName(rs.getString("doctor_name"));
        record.setDeptName(rs.getString("dept_name"));
        return record;
    }
}
