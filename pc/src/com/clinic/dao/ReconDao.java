package com.clinic.dao;

import com.clinic.model.ReconRecord;
import com.clinic.util.DBUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 医保日对账：比对平台交易流水与本地结算单
 */
public class ReconDao {

    public ReconRecord summary(Date date) {
        ReconRecord record = new ReconRecord();
        record.setReconDate(date);
        String tradeSql = "SELECT COUNT(*) AS cnt, COALESCE(SUM(total_fee),0) AS total, "
                + "COALESCE(SUM(fund_pay),0) AS fund, COALESCE(SUM(account_pay),0) AS account, "
                + "COALESCE(SUM(cash_pay),0) AS cash "
                + "FROM insurance_trade WHERE status = 'SETTLED' AND DATE(settle_time) = ?";
        String settleSql = "SELECT COUNT(*) AS cnt, COALESCE(SUM(insurance_amount),0) AS fund, "
                + "COALESCE(SUM(self_amount),0) AS self "
                + "FROM settlement WHERE pay_type = 'medical' AND refund_status = 0 "
                + "AND DATE(create_time) = ?";
        try (Connection conn = DBUtil.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(tradeSql)) {
                ps.setDate(1, date);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        record.setTradeCount(rs.getInt("cnt"));
                        record.setTradeAmount(rs.getBigDecimal("total"));
                        record.setFundAmount(rs.getBigDecimal("fund"));
                        record.setAccountAmount(rs.getBigDecimal("account"));
                        record.setCashAmount(rs.getBigDecimal("cash"));
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(settleSql)) {
                ps.setDate(1, date);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        record.setSettlementCount(rs.getInt("cnt"));
                        record.setSettlementFund(rs.getBigDecimal("fund"));
                        record.setSettlementSelf(rs.getBigDecimal("self"));
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            record.setStatus("不平");
            record.setMessage("对账查询失败：" + e.getMessage());
            return record;
        }

        boolean sameCount = record.getTradeCount() == record.getSettlementCount();
        boolean sameFund = record.getFundAmount().compareTo(record.getSettlementFund()) == 0;
        // 本地结算金额 = 基金支付 + 个人负担（个人负担含个人账户与现金）
        BigDecimal localTotal = record.getSettlementFund().add(record.getSettlementSelf());
        boolean sameTotal = record.getTradeAmount().compareTo(localTotal) == 0;
        boolean balanced = sameCount && sameFund && sameTotal;
        record.setBalanced(balanced);
        record.setStatus(balanced ? "平" : "不平");
        record.setMessage(balanced
                ? "平台交易 " + record.getTradeCount() + " 笔，与本地结算一致"
                : "存在差异：平台 " + record.getTradeCount() + " 笔/￥" + record.getTradeAmount()
                + "，本地 " + record.getSettlementCount() + " 笔/￥" + localTotal);
        return record;
    }

    public int save(ReconRecord record, String operator) {
        String sql = "INSERT INTO recon_record (recon_date, trade_count, trade_amount, fund_amount, "
                + "account_amount, cash_amount, status, message, operator_name) VALUES (?,?,?,?,?,?,?,?,?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setDate(1, record.getReconDate());
            ps.setInt(2, record.getTradeCount());
            ps.setBigDecimal(3, record.getTradeAmount());
            ps.setBigDecimal(4, record.getFundAmount());
            ps.setBigDecimal(5, record.getAccountAmount());
            ps.setBigDecimal(6, record.getCashAmount());
            ps.setString(7, record.getStatus());
            ps.setString(8, record.getMessage());
            ps.setString(9, operator);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    public List<ReconRecord> findRecent(int limit) {
        List<ReconRecord> list = new ArrayList<>();
        String sql = "SELECT * FROM recon_record ORDER BY id DESC LIMIT ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ReconRecord r = new ReconRecord();
                    r.setId(rs.getInt("id"));
                    r.setReconDate(rs.getDate("recon_date"));
                    r.setTradeCount(rs.getInt("trade_count"));
                    r.setTradeAmount(rs.getBigDecimal("trade_amount"));
                    r.setFundAmount(rs.getBigDecimal("fund_amount"));
                    r.setAccountAmount(rs.getBigDecimal("account_amount"));
                    r.setCashAmount(rs.getBigDecimal("cash_amount"));
                    r.setStatus(rs.getString("status"));
                    r.setMessage(rs.getString("message"));
                    r.setOperatorName(rs.getString("operator_name"));
                    r.setCreateTime(rs.getTimestamp("create_time"));
                    list.add(r);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }
}
