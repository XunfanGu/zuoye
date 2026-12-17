package com.clinic.dao;

import com.clinic.model.Patient;
import com.clinic.model.PatientChangeLog;
import com.clinic.model.PatientCard;
import com.clinic.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class PatientDao {

    private static final String BASE_SQL =
            "SELECT p.id, p.patient_no, p.medical_no, p.name, p.id_card, p.temp_no, "
            + "p.archive_type, p.merged_to, p.phone, p.gender, p.create_time FROM patient p ";

    private final PatientCardDao patientCardDao = new PatientCardDao();

    public Patient findByIdCard(String idCard) {
        String sql = BASE_SQL + "WHERE p.id_card = ? AND p.merged_to IS NULL";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idCard);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 按身份证、医保卡或电子凭证查询患者档案。
     */
    public Patient findByCredential(String credential) {
        Patient patient = findByIdCard(credential);
        if (patient != null) {
            return patient;
        }
        return patientCardDao.findPatientByCardNo(credential);
    }

    public Patient findById(int id) {
        String sql = BASE_SQL + "WHERE p.id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 按门诊号、病历号、身份证、临时编号或绑定卡号查询患者。
     */
    public Patient findByNoOrIdCard(String keyword) {
        String sql = BASE_SQL
                + "WHERE p.merged_to IS NULL AND (p.patient_no = ? OR p.medical_no = ? "
                + "OR p.id_card = ? OR p.temp_no = ? "
                + "OR EXISTS (SELECT 1 FROM patient_card pc WHERE pc.patient_id = p.id AND pc.card_no = ?)) "
                + "ORDER BY p.id LIMIT 1";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 1; i <= 5; i++) {
                ps.setString(i, keyword);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 新增患者，返回生成的 P0001 格式门诊号。
     * 无证件患者允许身份证为空，系统生成临时编号并以 temp 类型归档；
     * 同时生成病历号，并把身份证、医保卡、电子凭证绑定到患者卡证表。
     */
    public String insert(Patient patient) throws SQLException {
        String nextNoSql = "SELECT IFNULL(MAX(CAST(SUBSTRING(patient_no, 2) AS UNSIGNED)), 0) + 1 FROM patient";
        String insertSql = "INSERT INTO patient (patient_no, medical_no, name, id_card, temp_no, "
                + "archive_type, phone, gender) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        String bindIdCardSql = "INSERT IGNORE INTO patient_card (patient_id, card_type, card_no, status) "
                + "VALUES (?, 'idcard', ?, 1)";
        String bindInsuranceSql = "INSERT IGNORE INTO patient_card (patient_id, card_type, card_no, status) "
                + "SELECT ?, 'medical', card_no, 1 FROM insurance_person "
                + "WHERE id_card = ? AND card_no IS NOT NULL";
        String bindVoucherSql = "INSERT IGNORE INTO patient_card (patient_id, card_type, card_no, status) "
                + "SELECT ?, 'voucher', voucher_code, 1 FROM insurance_person "
                + "WHERE id_card = ? AND voucher_code IS NOT NULL";
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int next;
                try (Statement st = conn.createStatement();
                     ResultSet rs = st.executeQuery(nextNoSql)) {
                    rs.next();
                    next = rs.getInt(1);
                }
                String patientNo = String.format("P%04d", next);
                String medicalNo = String.format("M%06d", next);

                String idCard = patient.getIdCard();
                if (idCard != null) {
                    idCard = idCard.trim().toUpperCase();
                    if (idCard.isEmpty()) {
                        idCard = null;
                    }
                }
                String tempNo = patient.getTempNo();
                if (idCard == null && (tempNo == null || tempNo.trim().isEmpty())) {
                    tempNo = "T" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                            + String.format("%04d", next % 10000);
                }
                String archiveType = idCard == null ? "temp" : "normal";

                int patientId;
                try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, patientNo);
                    ps.setString(2, medicalNo);
                    ps.setString(3, patient.getName());
                    if (idCard == null) {
                        ps.setNull(4, java.sql.Types.VARCHAR);
                    } else {
                        ps.setString(4, idCard);
                    }
                    ps.setString(5, idCard == null ? tempNo : null);
                    ps.setString(6, archiveType);
                    ps.setString(7, patient.getPhone());
                    ps.setString(8, patient.getGender());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        patientId = keys.getInt(1);
                    }
                }
                if (idCard != null) {
                    try (PreparedStatement ps = conn.prepareStatement(bindIdCardSql)) {
                        ps.setInt(1, patientId);
                        ps.setString(2, idCard);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = conn.prepareStatement(bindInsuranceSql)) {
                        ps.setInt(1, patientId);
                        ps.setString(2, idCard);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = conn.prepareStatement(bindVoucherSql)) {
                        ps.setInt(1, patientId);
                        ps.setString(2, idCard);
                        ps.executeUpdate();
                    }
                }
                conn.commit();
                return patientNo;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public boolean bindCard(int patientId, String cardType, String cardNo) {
        return patientCardDao.bind(patientId, cardType, cardNo);
    }

    public List<PatientCard> findCards(int patientId) {
        return patientCardDao.findByPatient(patientId);
    }

    public void updatePhone(int patientId, String phone) throws SQLException {
        updatePhone(patientId, phone, "系统");
    }

    /**
     * 修改手机号并写入变更留痕。
     */
    public void updatePhone(int patientId, String phone, String operator) throws SQLException {
        String selectSql = "SELECT phone FROM patient WHERE id = ? FOR UPDATE";
        String updateSql = "UPDATE patient SET phone = ? WHERE id = ?";
        String logSql = "INSERT INTO patient_change_log (patient_id, field_name, old_value, new_value, operator) "
                + "VALUES (?, 'phone', ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String oldPhone;
                try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                    ps.setInt(1, patientId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return;
                        }
                        oldPhone = rs.getString(1);
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setString(1, phone);
                    ps.setInt(2, patientId);
                    ps.executeUpdate();
                }
                if (oldPhone == null ? phone != null : !oldPhone.equals(phone)) {
                    try (PreparedStatement ps = conn.prepareStatement(logSql)) {
                        ps.setInt(1, patientId);
                        ps.setString(2, oldPhone);
                        ps.setString(3, phone);
                        ps.setString(4, operator == null ? "系统" : operator);
                        ps.executeUpdate();
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /**
     * 重复档案合并：挂号记录与卡证迁移到目标档案，源档案保留并标记 merged_to。
     */
    public String merge(String sourceNo, String targetNo, String operator) {
        String lockSql = BASE_SQL + "WHERE (p.patient_no = ? OR p.medical_no = ?) "
                + "AND p.merged_to IS NULL FOR UPDATE";
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Patient source = lockByNo(conn, lockSql, sourceNo);
                Patient target = lockByNo(conn, lockSql, targetNo);
                if (source == null) {
                    conn.rollback();
                    return "源档案不存在或已合并";
                }
                if (target == null) {
                    conn.rollback();
                    return "目标档案不存在或已合并";
                }
                if (source.getId() == target.getId()) {
                    conn.rollback();
                    return "源档案与目标档案不能相同";
                }

                int movedRegisters;
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE register SET patient_id = ? WHERE patient_id = ?")) {
                    ps.setInt(1, target.getId());
                    ps.setInt(2, source.getId());
                    movedRegisters = ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE pc FROM patient_card pc JOIN patient_card t "
                                + "ON t.card_type = pc.card_type AND t.card_no = pc.card_no "
                                + "AND t.patient_id = ? WHERE pc.patient_id = ?")) {
                    ps.setInt(1, target.getId());
                    ps.setInt(2, source.getId());
                    ps.executeUpdate();
                }
                int movedCards;
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE patient_card SET patient_id = ? WHERE patient_id = ?")) {
                    ps.setInt(1, target.getId());
                    ps.setInt(2, source.getId());
                    movedCards = ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE patient SET merged_to = ? WHERE id = ?")) {
                    ps.setInt(1, target.getId());
                    ps.setInt(2, source.getId());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO patient_merge_log (source_id, target_id, moved_registers, "
                                + "moved_cards, operator) VALUES (?, ?, ?, ?, ?)")) {
                    ps.setInt(1, source.getId());
                    ps.setInt(2, target.getId());
                    ps.setInt(3, movedRegisters);
                    ps.setInt(4, movedCards);
                    ps.setString(5, operator);
                    ps.executeUpdate();
                }
                conn.commit();
                return "合并成功：" + source.getPatientNo() + " → " + target.getPatientNo()
                        + "，迁移挂号记录 " + movedRegisters + " 条、卡证 " + movedCards + " 条";
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return "系统繁忙，档案合并失败，请重试";
        }
    }

    private Patient lockByNo(Connection conn, String sql, String no) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, no);
            ps.setString(2, no);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public List<Patient> findRecent(int limit) {
        List<Patient> list = new ArrayList<>();
        String sql = BASE_SQL + "WHERE p.merged_to IS NULL ORDER BY p.id DESC LIMIT ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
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

    /**
     * 按姓名模糊检索，用于发现重复档案。
     */
    public List<Patient> findByNameLike(String name) {
        List<Patient> list = new ArrayList<>();
        String sql = BASE_SQL + "WHERE p.merged_to IS NULL AND p.name LIKE ? ORDER BY p.id";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + name + "%");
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

    /**
     * 最近的基础信息变更留痕，用于窗口端展示。
     */
    public List<PatientChangeLog> findRecentChangeLogs(int limit) {
        List<PatientChangeLog> list = new ArrayList<>();
        String sql = "SELECT c.id, c.patient_id, p.name AS patient_name, c.field_name, "
                + "c.old_value, c.new_value, c.operator, c.create_time "
                + "FROM patient_change_log c JOIN patient p ON c.patient_id = p.id "
                + "ORDER BY c.id DESC LIMIT ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PatientChangeLog log = new PatientChangeLog();
                    log.setId(rs.getInt("id"));
                    log.setPatientId(rs.getInt("patient_id"));
                    log.setPatientName(rs.getString("patient_name"));
                    log.setFieldName(rs.getString("field_name"));
                    log.setOldValue(rs.getString("old_value"));
                    log.setNewValue(rs.getString("new_value"));
                    log.setOperator(rs.getString("operator"));
                    log.setCreateTime(rs.getTimestamp("create_time"));
                    list.add(log);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<PatientChangeLog> findChangeLogs(int patientId, int limit) {
        List<PatientChangeLog> list = new ArrayList<>();
        String sql = "SELECT id, patient_id, field_name, old_value, new_value, operator, create_time "
                + "FROM patient_change_log WHERE patient_id = ? ORDER BY id DESC LIMIT ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PatientChangeLog log = new PatientChangeLog();
                    log.setId(rs.getInt("id"));
                    log.setPatientId(rs.getInt("patient_id"));
                    log.setFieldName(rs.getString("field_name"));
                    log.setOldValue(rs.getString("old_value"));
                    log.setNewValue(rs.getString("new_value"));
                    log.setOperator(rs.getString("operator"));
                    log.setCreateTime(rs.getTimestamp("create_time"));
                    list.add(log);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public static Patient mapRow(ResultSet rs) throws SQLException {
        Patient p = new Patient();
        p.setId(rs.getInt("id"));
        p.setPatientNo(rs.getString("patient_no"));
        p.setMedicalNo(rs.getString("medical_no"));
        p.setName(rs.getString("name"));
        p.setIdCard(rs.getString("id_card"));
        p.setTempNo(rs.getString("temp_no"));
        p.setArchiveType(rs.getString("archive_type"));
        int mergedTo = rs.getInt("merged_to");
        p.setMergedTo(rs.wasNull() ? null : mergedTo);
        p.setPhone(rs.getString("phone"));
        p.setGender(rs.getString("gender"));
        p.setCreateTime(rs.getTimestamp("create_time"));
        return p;
    }
}
