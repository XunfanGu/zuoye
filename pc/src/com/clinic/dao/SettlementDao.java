package com.clinic.dao;

import com.clinic.insurance.InsuranceGateway;
import com.clinic.insurance.InsuranceGatewayFactory;
import com.clinic.model.InsuranceTrade;
import com.clinic.model.SettleDetail;
import com.clinic.model.Settlement;
import com.clinic.util.DBUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 诊疗结算：医保走“预结算 -> 正式结算 -> 退费冲正”标准流程，自费直接收取现金。
 */
public class SettlementDao {

    private final InsuranceGateway gateway = InsuranceGatewayFactory.get();

    public static class Result {
        private final boolean success;
        private final String message;
        private final int settlementId;

        public Result(boolean success, String message, int settlementId) {
            this.success = success;
            this.message = message;
            this.settlementId = settlementId;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }

        public int getSettlementId() {
            return settlementId;
        }
    }

    /**
     * 医保预结算：核验参保人、上传费用明细，由模拟医保平台计算基金/账户/现金分担。
     */
    public Result preSettle(int regId, String operator) {
        String regSql = "SELECT r.status, r.settle_status, r.settle_type, r.treat_fee, r.disease_id, "
                + "p.id_card, p.name AS patient_name, dis.name AS disease_name, "
                + "ic.item_code, ic.item_name, ic.category, ic.self_ratio "
                + "FROM register r "
                + "JOIN patient p ON r.patient_id = p.id "
                + "JOIN disease dis ON r.disease_id = dis.id "
                + "LEFT JOIN insurance_catalog ic ON ic.disease_id = dis.id "
                + "WHERE r.id = ?";
        String expireSql = "UPDATE insurance_trade SET status = 'EXPIRED' "
                + "WHERE reg_id = ? AND status = 'PRE_SETTLED'";
        String insertTradeSql = "INSERT INTO insurance_trade "
                + "(reg_id, pre_settle_no, status, person_type, region, total_fee, deductible, "
                + " fund_pay, account_pay, cash_pay, request_json, response_json, sign, expire_time) "
                + "VALUES (?, ?, 'PRE_SETTLED', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String detailSql = "INSERT INTO settle_detail "
                + "(trade_id, item_code, item_name, category, unit_price, quantity, total_amount, "
                + " self_ratio, fund_pay, self_pay) VALUES (?,?,?,?,?,?,?,?,?,?)";

        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int status;
                int settleStatus;
                String settleType;
                BigDecimal treatFee;
                String idCard;
                String diseaseName;
                String itemCode;
                String itemName;
                String category;
                BigDecimal selfRatio;

                try (PreparedStatement ps = conn.prepareStatement(regSql)) {
                    ps.setInt(1, regId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return new Result(false, "挂号单不存在或尚未登记病种", 0);
                        }
                        status = rs.getInt("status");
                        settleStatus = rs.getInt("settle_status");
                        settleType = rs.getString("settle_type");
                        treatFee = rs.getBigDecimal("treat_fee");
                        idCard = rs.getString("id_card");
                        diseaseName = rs.getString("disease_name");
                        itemCode = rs.getString("item_code");
                        itemName = rs.getString("item_name");
                        category = rs.getString("category");
                        selfRatio = rs.getBigDecimal("self_ratio");
                    }
                }
                if (status != 2) {
                    conn.rollback();
                    return new Result(false, "患者尚未完成接诊，不能进行医保预结算", 0);
                }
                if (settleStatus != 0) {
                    conn.rollback();
                    return new Result(false, "该挂号单已结算或已退费，请勿重复操作", 0);
                }
                if (!"medical".equals(settleType)) {
                    conn.rollback();
                    return new Result(false, "接诊医生未指定医保结算，请按自费结算", 0);
                }
                if (treatFee == null) {
                    conn.rollback();
                    return new Result(false, "诊疗费用为空，无法预结算", 0);
                }
                if (itemCode == null) {
                    conn.rollback();
                    return new Result(false, "该病种尚未维护医保目录对照，无法医保结算", 0);
                }
                if (existsSettlement(conn, regId)) {
                    conn.rollback();
                    return new Result(false, "该挂号单已完成结算，请勿重复操作", 0);
                }

                InsuranceGateway.Person person;
                try {
                    person = gateway.verifyPerson(idCard);
                } catch (InsuranceGateway.InsuranceException e) {
                    conn.rollback();
                    return new Result(false, e.getMessage(), 0);
                }

                InsuranceGateway.Item item = new InsuranceGateway.Item();
                item.code = itemCode;
                item.name = itemName == null ? diseaseName : itemName;
                item.category = category == null ? "甲" : category;
                item.unitPrice = treatFee;
                item.quantity = 1;
                item.selfRatio = selfRatio == null ? BigDecimal.ZERO : selfRatio;

                InsuranceGateway.PreSettleRequest request = new InsuranceGateway.PreSettleRequest();
                request.regId = regId;
                request.person = person;
                request.operator = operator;
                request.items.add(item);

                InsuranceGateway.PreSettleResult pre;
                try {
                    pre = gateway.preSettle(request);
                } catch (InsuranceGateway.InsuranceException e) {
                    conn.rollback();
                    return new Result(false, e.getMessage(), 0);
                }

                try (PreparedStatement ps = conn.prepareStatement(expireSql)) {
                    ps.setInt(1, regId);
                    ps.executeUpdate();
                }
                int tradeId;
                try (PreparedStatement ps = conn.prepareStatement(insertTradeSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, regId);
                    ps.setString(2, pre.preSettleNo);
                    ps.setString(3, person.personType);
                    ps.setString(4, person.region);
                    ps.setBigDecimal(5, pre.totalFee);
                    ps.setBigDecimal(6, pre.deductible);
                    ps.setBigDecimal(7, pre.fundPay);
                    ps.setBigDecimal(8, pre.accountPay);
                    ps.setBigDecimal(9, pre.cashPay);
                    ps.setString(10, pre.requestJson);
                    ps.setString(11, pre.responseJson);
                    ps.setString(12, pre.sign);
                    ps.setTimestamp(13, pre.expireTime);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        tradeId = keys.getInt(1);
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(detailSql)) {
                    for (InsuranceGateway.ItemResult itemResult : pre.items) {
                        ps.setInt(1, tradeId);
                        ps.setString(2, itemResult.code);
                        ps.setString(3, itemResult.name);
                        ps.setString(4, itemResult.category);
                        ps.setBigDecimal(5, itemResult.unitPrice);
                        ps.setInt(6, itemResult.quantity);
                        ps.setBigDecimal(7, itemResult.totalAmount);
                        ps.setBigDecimal(8, itemResult.selfRatio);
                        ps.setBigDecimal(9, itemResult.fundPay);
                        ps.setBigDecimal(10, itemResult.selfPay);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                conn.commit();
                return new Result(true, "医保预结算成功：基金支付 ￥" + pre.fundPay
                        + "，个人账户 ￥" + pre.accountPay + "，现金自付 ￥" + pre.cashPay
                        + "。请在 " + pre.expireTime.toLocalDateTime().toLocalTime().withNano(0)
                        + " 前确认结算", tradeId);
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return new Result(false, "系统繁忙，医保预结算失败，请重试", 0);
        }
    }

    /**
     * 诊疗结算：锁行防重复；医保必须存在有效预结算流水，金额以医保平台返回为准。
     */
    public Result settle(int regId, String operator) {
        String lockSql = "SELECT r.id, r.status, r.settle_status, r.treat_fee, r.disease_id, r.settle_type, "
                + "pat.id_card, dis.insurance_ratio "
                + "FROM register r JOIN disease dis ON r.disease_id = dis.id "
                + "JOIN patient pat ON r.patient_id = pat.id "
                + "WHERE r.id = ? FOR UPDATE";
        String tradeSql = "SELECT id, pre_settle_no, total_fee, fund_pay, account_pay, cash_pay, status, expire_time "
                + "FROM insurance_trade WHERE reg_id = ? AND status = 'PRE_SETTLED' "
                + "ORDER BY id DESC LIMIT 1 FOR UPDATE";
        String insertSettleSql = "INSERT INTO settlement "
                + "(reg_id, disease_id, treat_fee, insurance_ratio, insurance_amount, self_amount, "
                + " account_pay, cash_pay, pay_type, trade_no, operator_name) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String updateRegSql = "UPDATE register SET settle_status = 1, settle_time = NOW() "
                + "WHERE id = ? AND settle_status = 0";
        String updateTradeSql = "UPDATE insurance_trade SET status = 'SETTLED', settle_no = ?, "
                + "visit_no = ?, psn_no = ?, settle_time = NOW() WHERE id = ?";
        String expireTradeSql = "UPDATE insurance_trade SET status = 'EXPIRED' WHERE id = ?";
        String financeSql = "INSERT INTO finance_record (reg_id, pay_type, amount, remark) VALUES (?, ?, ?, ?)";

        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                BigDecimal treatFee;
                BigDecimal ratio;
                int diseaseId;
                int status;
                int settleStatus;
                String settleType;
                String idCard;

                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, regId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return new Result(false, "该挂号单尚未登记病种，无法结算", 0);
                        }
                        status = rs.getInt("status");
                        settleStatus = rs.getInt("settle_status");
                        treatFee = rs.getBigDecimal("treat_fee");
                        ratio = rs.getBigDecimal("insurance_ratio");
                        diseaseId = rs.getInt("disease_id");
                        settleType = rs.getString("settle_type");
                        idCard = rs.getString("id_card");
                    }
                }

                if (status != 2) {
                    conn.rollback();
                    return new Result(false, "患者尚未接诊，不能结算", 0);
                }
                if (settleStatus != 0) {
                    conn.rollback();
                    return new Result(false, "该挂号单已完成结算或已退费，请勿重复操作", 0);
                }
                if (treatFee == null) {
                    conn.rollback();
                    return new Result(false, "诊疗费用为空，无法结算", 0);
                }
                if (!"medical".equals(settleType) && !"cash".equals(settleType)) {
                    conn.rollback();
                    return new Result(false, "接诊医生尚未指定结算方式，无法结算", 0);
                }
                if (existsSettlement(conn, regId)) {
                    conn.rollback();
                    return new Result(false, "该挂号单已完成结算，请勿重复操作", 0);
                }

                boolean medical = "medical".equals(settleType);
                BigDecimal insurance;
                BigDecimal account = BigDecimal.ZERO.setScale(2);
                BigDecimal cash;
                BigDecimal self;
                String tradeNo = null;
                String visitNo = null;
                String psnNo = null;
                int tradeId = 0;
                String preSettleNo = null;

                if (medical) {
                    int tId;
                    String preNo;
                    java.sql.Timestamp expire;
                    try (PreparedStatement ps = conn.prepareStatement(tradeSql)) {
                        ps.setInt(1, regId);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                conn.rollback();
                                return new Result(false, "请先完成医保预结算，再确认结算", 0);
                            }
                            tId = rs.getInt("id");
                            preNo = rs.getString("pre_settle_no");
                            expire = rs.getTimestamp("expire_time");
                        }
                    }
                    if (expire != null && expire.before(new java.sql.Timestamp(System.currentTimeMillis()))) {
                        try (PreparedStatement ps = conn.prepareStatement(expireTradeSql)) {
                            ps.setInt(1, tId);
                            ps.executeUpdate();
                        }
                        conn.commit();
                        return new Result(false, "预结算已过期，请重新进行医保预结算", 0);
                    }
                    InsuranceGateway.SettleResult settled;
                    try {
                        settled = gateway.settle(preNo);
                    } catch (InsuranceGateway.InsuranceException e) {
                        // 模拟平台流水丢失或过期时，同步失效本地预结算，页面回到可重新预结算状态
                        try (PreparedStatement ps = conn.prepareStatement(expireTradeSql)) {
                            ps.setInt(1, tId);
                            ps.executeUpdate();
                        }
                        conn.commit();
                        return new Result(false, e.getMessage(), 0);
                    }
                    tradeId = tId;
                    preSettleNo = preNo;
                    insurance = settled.fundPay;
                    account = settled.accountPay;
                    cash = settled.cashPay;
                    tradeNo = settled.settleNo;
                    visitNo = settled.visitNo;
                    psnNo = settled.psnNo;
                    self = account.add(cash).setScale(2, RoundingMode.HALF_UP);
                } else {
                    insurance = BigDecimal.ZERO.setScale(2);
                    cash = treatFee;
                    self = treatFee;
                }

                int settlementId;
                try (PreparedStatement ps = conn.prepareStatement(insertSettleSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, regId);
                    ps.setInt(2, diseaseId);
                    ps.setBigDecimal(3, treatFee);
                    ps.setBigDecimal(4, ratio);
                    ps.setBigDecimal(5, insurance);
                    ps.setBigDecimal(6, self);
                    ps.setBigDecimal(7, account);
                    ps.setBigDecimal(8, cash);
                    ps.setString(9, settleType);
                    ps.setString(10, tradeNo);
                    ps.setString(11, operator);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        settlementId = keys.getInt(1);
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(updateRegSql)) {
                    ps.setInt(1, regId);
                    if (ps.executeUpdate() == 0) {
                        conn.rollback();
                        return new Result(false, "结算失败，状态已变更，请刷新后重试", 0);
                    }
                }

                if (medical) {
                    if (insurance.compareTo(BigDecimal.ZERO) > 0) {
                        insertFinance(conn, financeSql, regId, "medical", insurance, "诊疗结算-医保基金支付");
                    }
                    if (account.compareTo(BigDecimal.ZERO) > 0) {
                        insertFinance(conn, financeSql, regId, "account", account, "诊疗结算-个人账户支付");
                    }
                    if (cash.compareTo(BigDecimal.ZERO) > 0) {
                        insertFinance(conn, financeSql, regId, "cash", cash, "诊疗结算-现金自付");
                    }
                    try (PreparedStatement ps = conn.prepareStatement(updateTradeSql)) {
                        ps.setString(1, tradeNo);
                        ps.setString(2, visitNo);
                        ps.setString(3, psnNo);
                        ps.setInt(4, tradeId);
                        ps.executeUpdate();
                    }
                } else {
                    insertFinance(conn, financeSql, regId, "cash", treatFee, "诊疗结算-自费");
                }

                // 个人账户支付后同步扣减参保人余额，手机端「我的」实时读取该字段
                if (medical && account.compareTo(BigDecimal.ZERO) > 0) {
                    adjustAccountBalance(conn, idCard, account.negate());
                }

                conn.commit();
                if (medical) {
                    return new Result(true, "医保结算成功：基金 ￥" + insurance + "，个人账户 ￥" + account
                            + "，现金 ￥" + cash + "，医保结算单号 " + tradeNo
                            + (preSettleNo == null ? "" : "（预结算流水 " + preSettleNo + "）"), settlementId);
                }
                return new Result(true, "结算成功：自费支付 ￥" + cash, settlementId);
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return new Result(false, "系统繁忙，结算失败，请重试", 0);
        }
    }

    /**
     * 医保退费冲正：先向医保平台冲正，再写负数财务流水，最后标记本地结算已退费。
     */
    public Result refund(int regId, String operator) {
        String lockSql = "SELECT st.id, st.pay_type, st.refund_status, st.insurance_amount, st.self_amount, "
                + "st.account_pay, st.cash_pay, st.trade_no, r.settle_status, pat.id_card "
                + "FROM settlement st JOIN register r ON st.reg_id = r.id "
                + "JOIN patient pat ON r.patient_id = pat.id "
                + "WHERE st.reg_id = ? FOR UPDATE";
        String financeSql = "INSERT INTO finance_record (reg_id, pay_type, amount, remark) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String payType;
                int refundStatus;
                BigDecimal fund;
                BigDecimal account;
                BigDecimal cash;
                String tradeNo;
                int settleStatus;
                String idCard;
                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, regId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return new Result(false, "该挂号单尚未结算，无法退费", 0);
                        }
                        payType = rs.getString("pay_type");
                        refundStatus = rs.getInt("refund_status");
                        fund = rs.getBigDecimal("insurance_amount");
                        account = rs.getBigDecimal("account_pay");
                        cash = rs.getBigDecimal("cash_pay");
                        tradeNo = rs.getString("trade_no");
                        settleStatus = rs.getInt("settle_status");
                        idCard = rs.getString("id_card");
                    }
                }
                if (!"medical".equals(payType) || tradeNo == null) {
                    conn.rollback();
                    return new Result(false, "仅医保结算支持退费冲正，自费结算请走窗口退号流程", 0);
                }
                if (refundStatus == 1 || settleStatus == 2) {
                    conn.rollback();
                    return new Result(false, "该结算单已退费，请勿重复操作", 0);
                }

                String visitNo;
                String psnNo;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT visit_no, psn_no FROM insurance_trade "
                                + "WHERE reg_id = ? AND settle_no = ? AND status = 'SETTLED' "
                                + "ORDER BY id DESC LIMIT 1")) {
                    ps.setInt(1, regId);
                    ps.setString(2, tradeNo);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next() || rs.getString("visit_no") == null
                                || rs.getString("psn_no") == null) {
                            conn.rollback();
                            return new Result(false, "医保结算就诊信息缺失，无法退费冲正，请核对医保平台交易", 0);
                        }
                        visitNo = rs.getString("visit_no");
                        psnNo = rs.getString("psn_no");
                    }
                }

                InsuranceGateway.RefundRequest request = new InsuranceGateway.RefundRequest();
                request.settleNo = tradeNo;
                request.visitNo = visitNo;
                request.psnNo = psnNo;
                request.totalFee = fund.add(account).add(cash);
                request.fundPay = fund;
                request.accountPay = account;
                request.cashPay = cash;
                request.operator = operator;
                InsuranceGateway.RefundResult refund;
                try {
                    refund = gateway.refund(request);
                } catch (InsuranceGateway.InsuranceException e) {
                    conn.rollback();
                    return new Result(false, e.getMessage(), 0);
                }

                if (fund.compareTo(BigDecimal.ZERO) > 0) {
                    insertFinance(conn, financeSql, regId, "medical", fund.negate(), "医保退费冲正-基金");
                }
                if (account.compareTo(BigDecimal.ZERO) > 0) {
                    insertFinance(conn, financeSql, regId, "account", account.negate(), "医保退费冲正-个人账户");
                }
                if (cash.compareTo(BigDecimal.ZERO) > 0) {
                    insertFinance(conn, financeSql, regId, "cash", cash.negate(), "医保退费冲正-现金");
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE settlement SET refund_status = 1, refund_time = NOW() WHERE reg_id = ?")) {
                    ps.setInt(1, regId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE insurance_trade SET status = 'REFUNDED', refund_no = ?, refund_time = NOW() "
                                + "WHERE reg_id = ? AND settle_no = ?")) {
                    ps.setString(1, refund.refundNo);
                    ps.setInt(2, regId);
                    ps.setString(3, tradeNo);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE register SET settle_status = 2 WHERE id = ?")) {
                    ps.setInt(1, regId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO refund_audit_log (reg_id, operator_name, reason, amount, channel, result) "
                                + "VALUES (?, ?, '医保退费冲正', ?, 'settlement', 'SUCCESS')")) {
                    ps.setInt(1, regId);
                    ps.setString(2, operator);
                    ps.setBigDecimal(3, fund.add(account).add(cash));
                    ps.executeUpdate();
                }

                // 退费冲正后把个人账户金额退回参保人余额
                if (account.compareTo(BigDecimal.ZERO) > 0) {
                    adjustAccountBalance(conn, idCard, account);
                }

                conn.commit();
                return new Result(true, "医保退费冲正成功：基金 -￥" + fund + "，个人账户 -￥" + account
                        + "，现金 -￥" + cash + "，退费流水号 " + refund.refundNo, 0);
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new RefundTaskDao().enqueue(regId, "SETTLEMENT_REFUND_FAIL", BigDecimal.ZERO,
                    "医保退费冲正异常兜底", operator);
            return new Result(false, "系统繁忙，退费失败，已登记退款兜底任务，请稍后在财务页处理", 0);
        }
    }

    /**
     * 调整参保人个人账户余额：负数扣减、正数退回，余额最低为 0。
     */
    private void adjustAccountBalance(Connection conn, String idCard, BigDecimal delta) throws SQLException {
        if (idCard == null || delta == null || delta.signum() == 0) {
            return;
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE insurance_person SET account_balance = GREATEST(account_balance + ?, 0) WHERE id_card = ?")) {
            ps.setBigDecimal(1, delta);
            ps.setString(2, idCard);
            ps.executeUpdate();
        }
    }

    private boolean existsSettlement(Connection conn, int regId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM settlement WHERE reg_id = ?")) {
            ps.setInt(1, regId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void insertFinance(Connection conn, String sql, int regId, String payType,
                               BigDecimal amount, String remark) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, regId);
            ps.setString(2, payType);
            ps.setBigDecimal(3, amount);
            ps.setString(4, remark);
            ps.executeUpdate();
        }
    }

    public InsuranceTrade findTradeByRegId(int regId) {
        String sql = "SELECT * FROM insurance_trade WHERE reg_id = ? ORDER BY id DESC LIMIT 1";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, regId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapTrade(rs) : null;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<SettleDetail> findDetailsByTradeId(int tradeId) {
        List<SettleDetail> list = new ArrayList<>();
        String sql = "SELECT * FROM settle_detail WHERE trade_id = ? ORDER BY id";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tradeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SettleDetail d = new SettleDetail();
                    d.setId(rs.getInt("id"));
                    d.setTradeId(rs.getInt("trade_id"));
                    d.setItemCode(rs.getString("item_code"));
                    d.setItemName(rs.getString("item_name"));
                    d.setCategory(rs.getString("category"));
                    d.setUnitPrice(rs.getBigDecimal("unit_price"));
                    d.setQuantity(rs.getInt("quantity"));
                    d.setTotalAmount(rs.getBigDecimal("total_amount"));
                    d.setSelfRatio(rs.getBigDecimal("self_ratio"));
                    d.setFundPay(rs.getBigDecimal("fund_pay"));
                    d.setSelfPay(rs.getBigDecimal("self_pay"));
                    list.add(d);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    private InsuranceTrade mapTrade(ResultSet rs) throws SQLException {
        InsuranceTrade t = new InsuranceTrade();
        t.setId(rs.getInt("id"));
        t.setRegId(rs.getInt("reg_id"));
        t.setPreSettleNo(rs.getString("pre_settle_no"));
        t.setSettleNo(rs.getString("settle_no"));
        t.setRefundNo(rs.getString("refund_no"));
        t.setStatus(rs.getString("status"));
        t.setPersonType(rs.getString("person_type"));
        t.setRegion(rs.getString("region"));
        t.setTotalFee(rs.getBigDecimal("total_fee"));
        t.setDeductible(rs.getBigDecimal("deductible"));
        t.setFundPay(rs.getBigDecimal("fund_pay"));
        t.setAccountPay(rs.getBigDecimal("account_pay"));
        t.setCashPay(rs.getBigDecimal("cash_pay"));
        t.setSign(rs.getString("sign"));
        t.setExpireTime(rs.getTimestamp("expire_time"));
        t.setCreateTime(rs.getTimestamp("create_time"));
        t.setSettleTime(rs.getTimestamp("settle_time"));
        t.setRefundTime(rs.getTimestamp("refund_time"));
        return t;
    }

    public Settlement findByRegId(int regId) {
        String sql = "SELECT st.id, st.reg_id, st.disease_id, dis.name AS disease_name, "
                + "st.treat_fee, st.insurance_ratio, st.insurance_amount, st.self_amount, "
                + "st.account_pay, st.cash_pay, st.pay_type, st.trade_no, st.refund_status, st.refund_time, "
                + "st.operator_name, st.create_time "
                + "FROM settlement st JOIN disease dis ON st.disease_id = dis.id "
                + "WHERE st.reg_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, regId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Settlement st = new Settlement();
                st.setId(rs.getInt("id"));
                st.setRegId(rs.getInt("reg_id"));
                st.setDiseaseId(rs.getInt("disease_id"));
                st.setDiseaseName(rs.getString("disease_name"));
                st.setTreatFee(rs.getBigDecimal("treat_fee"));
                st.setInsuranceRatio(rs.getBigDecimal("insurance_ratio"));
                st.setInsuranceAmount(rs.getBigDecimal("insurance_amount"));
                st.setSelfAmount(rs.getBigDecimal("self_amount"));
                st.setAccountPay(rs.getBigDecimal("account_pay"));
                st.setCashPay(rs.getBigDecimal("cash_pay"));
                st.setPayType(rs.getString("pay_type"));
                st.setTradeNo(rs.getString("trade_no"));
                st.setRefundStatus(rs.getInt("refund_status"));
                st.setRefundTime(rs.getTimestamp("refund_time"));
                st.setOperatorName(rs.getString("operator_name"));
                st.setCreateTime(rs.getTimestamp("create_time"));
                return st;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
