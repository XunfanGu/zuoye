package com.clinic.service;

import com.clinic.dao.InsurancePersonDao;
import com.clinic.dao.PatientDao;
import com.clinic.insurance.MedicarePlatformPersonDao;
import com.clinic.model.InsurancePerson;
import com.clinic.model.Patient;
import com.clinic.util.IdCardResolver;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

/**
 * 自助终端身份核验：库内无档案时由系统识别身份信息，患者补充手机号后完成建档；
 * 参保身份与参保地区按身份证特征自动匹配。
 */
public class KioskIdentityService {

    private final PatientDao patientDao = new PatientDao();
    private final InsurancePersonDao insurancePersonDao = new InsurancePersonDao();
    private final MedicarePlatformPersonDao platformPersonDao = new MedicarePlatformPersonDao();

    /**
     * 多介质身份解析：身份证号直接使用；医保卡号或电子凭证码先在模拟参保库中映射为身份证号。
     */
    public String resolveIdCard(String credential) throws SQLException {
        String value = credential == null ? "" : credential.trim().toUpperCase();
        if (value.isEmpty()) {
            return null;
        }
        if (IdCardResolver.isFormatValid(value)) {
            return value;
        }
        InsurancePerson person = insurancePersonDao.findByCredential(value);
        return person == null ? null : person.getIdCard();
    }

    /**
     * 查询身份：已建档直接返回；未建档返回待补全资料的临时档案，不落库。
     */
    public Identity prepare(String idCard) throws SQLException {
        Patient patient = patientDao.findByIdCard(idCard);
        if (patient != null) {
            return new Identity(patient, ensureInsurance(patient), false, true);
        }
        Patient draft = new Patient();
        draft.setName(IdCardResolver.resolveName(idCard));
        draft.setIdCard(idCard);
        draft.setGender(IdCardResolver.resolveGender(idCard));
        InsurancePerson preview = IdCardResolver.resolveInsured(idCard)
                ? buildInsurance(idCard, draft.getName()) : null;
        return new Identity(draft, preview, false, false);
    }

    /**
     * 患者补充手机号后完成建档，并写入参保信息。
     */
    public Identity complete(String idCard, String phone) throws SQLException {
        Patient patient = patientDao.findByIdCard(idCard);
        boolean autoCreated = false;
        if (patient == null) {
            Patient draft = new Patient();
            draft.setName(IdCardResolver.resolveName(idCard));
            draft.setIdCard(idCard);
            draft.setPhone(phone);
            draft.setGender(IdCardResolver.resolveGender(idCard));
            try {
                patientDao.insert(draft);
                autoCreated = true;
            } catch (SQLIntegrityConstraintViolationException duplicate) {
                // 并发场景下其他终端已完成建档
            }
            patient = patientDao.findByIdCard(idCard);
            if (patient == null) {
                throw new SQLException("身份核验失败，请稍后重试");
            }
            if (!autoCreated && (patient.getPhone() == null || patient.getPhone().isEmpty())) {
                patientDao.updatePhone(patient.getId(), phone, "自助终端");
                patient.setPhone(phone);
            }
        }
        return new Identity(patient, ensureInsurance(patient), autoCreated, true);
    }

    private InsurancePerson ensureInsurance(Patient patient) throws SQLException {
        if (patient.getIdCard() == null || !IdCardResolver.isFormatValid(patient.getIdCard())) {
            return null;
        }
        InsurancePerson insurance = insurancePersonDao.findByIdCard(patient.getIdCard());
        if (insurance == null && IdCardResolver.resolveInsured(patient.getIdCard())) {
            InsurancePerson draft = buildInsurance(patient.getIdCard(), patient.getName());
            try {
                insurancePersonDao.insert(draft);
            } catch (SQLIntegrityConstraintViolationException duplicate) {
                // 参保信息已由其他渠道写入
            }
            insurance = insurancePersonDao.findByIdCard(patient.getIdCard());
        }
        if (insurance != null) {
            if (insurance.getCardNo() != null && !insurance.getCardNo().isEmpty()) {
                patientDao.bindCard(patient.getId(), "medical", insurance.getCardNo());
            }
            if (insurance.getVoucherCode() != null && !insurance.getVoucherCode().isEmpty()) {
                patientDao.bindCard(patient.getId(), "voucher", insurance.getVoucherCode());
            }
            // 同步到模拟医保平台人员库，保证静默建档后可直接进行医保结算
            platformPersonDao.upsert(insurance);
        }
        return insurance;
    }

    private InsurancePerson buildInsurance(String idCard, String name) {
        InsurancePerson person = new InsurancePerson();
        person.setIdCard(idCard);
        person.setName(name);
        person.setPersonType(IdCardResolver.resolvePersonType(idCard));
        person.setRegion(IdCardResolver.resolveRegion(idCard));
        person.setAccountBalance(IdCardResolver.resolveAccountBalance(idCard));
        person.setStatus(1);
        return person;
    }

    public static class Identity {
        private final Patient patient;
        private final InsurancePerson insurance;
        private final boolean autoCreated;
        private final boolean registered;

        public Identity(Patient patient, InsurancePerson insurance, boolean autoCreated, boolean registered) {
            this.patient = patient;
            this.insurance = insurance;
            this.autoCreated = autoCreated;
            this.registered = registered;
        }

        public Patient getPatient() {
            return patient;
        }

        public InsurancePerson getInsurance() {
            return insurance;
        }

        public boolean isAutoCreated() {
            return autoCreated;
        }

        public boolean isRegistered() {
            return registered;
        }
    }
}
