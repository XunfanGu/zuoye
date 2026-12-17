package com.clinic.dao;

import com.clinic.model.Patient;
import com.clinic.model.PatientCard;
import com.clinic.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 患者卡证绑定：身份证、医保卡、电子凭证均可映射到同一患者档案。
 */
public class PatientCardDao {

    /**
     * 绑定卡证，已存在相同卡号时返回 false。
     */
    public boolean bind(int patientId, String cardType, String cardNo) {
        String sql = "INSERT INTO patient_card (patient_id, card_type, card_no, status) "
                + "SELECT ?, ?, ?, 1 FROM DUAL WHERE NOT EXISTS "
                + "(SELECT 1 FROM patient_card WHERE card_type = ? AND card_no = ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            ps.setString(2, cardType);
            ps.setString(3, cardNo);
            ps.setString(4, cardType);
            ps.setString(5, cardNo);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public Patient findPatientByCardNo(String cardNo) {
        String sql = "SELECT p.id, p.patient_no, p.medical_no, p.name, p.id_card, p.temp_no, "
                + "p.archive_type, p.merged_to, p.phone, p.gender, p.create_time "
                + "FROM patient_card pc JOIN patient p ON pc.patient_id = p.id "
                + "WHERE pc.card_no = ? AND p.merged_to IS NULL ORDER BY pc.id DESC LIMIT 1";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cardNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? PatientDao.mapRow(rs) : null;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<PatientCard> findByPatient(int patientId) {
        List<PatientCard> list = new ArrayList<>();
        String sql = "SELECT id, patient_id, card_type, card_no, status, create_time "
                + "FROM patient_card WHERE patient_id = ? ORDER BY id";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PatientCard card = new PatientCard();
                    card.setId(rs.getInt("id"));
                    card.setPatientId(rs.getInt("patient_id"));
                    card.setCardType(rs.getString("card_type"));
                    card.setCardNo(rs.getString("card_no"));
                    card.setStatus(rs.getInt("status"));
                    card.setCreateTime(rs.getTimestamp("create_time"));
                    list.add(card);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}
