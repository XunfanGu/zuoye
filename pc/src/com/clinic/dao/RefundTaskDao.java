package com.clinic.dao;

import com.clinic.model.RefundTask;
import com.clinic.util.DBUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * 退款兜底任务：事务失败时登记待处理任务，管理端核实后关闭。
 */
public class RefundTaskDao {

    public void enqueue(Integer regId, String taskType, BigDecimal amount,
                        String reason, String operator) {
        String sql = "INSERT INTO refund_task (reg_id, task_type, amount, reason, operator, status) "
                + "VALUES (?, ?, ?, ?, ?, 'PENDING')";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (regId == null || regId <= 0) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, regId);
            }
            ps.setString(2, taskType);
            ps.setBigDecimal(3, amount == null ? BigDecimal.ZERO : amount);
            ps.setString(4, reason);
            ps.setString(5, operator);
            ps.executeUpdate();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public List<RefundTask> findPending(int limit) {
        List<RefundTask> list = new ArrayList<>();
        String sql = "SELECT id, reg_id, task_type, amount, reason, operator, status, remark, "
                + "create_time, done_time FROM refund_task WHERE status = 'PENDING' "
                + "ORDER BY id DESC LIMIT ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    RefundTask task = new RefundTask();
                    task.setId(rs.getInt("id"));
                    int regId = rs.getInt("reg_id");
                    task.setRegId(rs.wasNull() ? null : regId);
                    task.setTaskType(rs.getString("task_type"));
                    task.setAmount(rs.getBigDecimal("amount"));
                    task.setReason(rs.getString("reason"));
                    task.setOperator(rs.getString("operator"));
                    task.setStatus(rs.getString("status"));
                    task.setRemark(rs.getString("remark"));
                    task.setCreateTime(rs.getTimestamp("create_time"));
                    task.setDoneTime(rs.getTimestamp("done_time"));
                    list.add(task);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean markDone(int id, String remark, String operator) {
        String sql = "UPDATE refund_task SET status = 'DONE', remark = ?, done_time = NOW(), "
                + "operator = CONCAT(IFNULL(operator, ''), ' / ', ?) "
                + "WHERE id = ? AND status = 'PENDING'";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, remark);
            ps.setString(2, operator);
            ps.setInt(3, id);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
