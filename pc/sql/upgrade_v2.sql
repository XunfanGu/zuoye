-- =========================================================
-- 门诊挂号系统 增量升级脚本 v2（在 clinic 库上执行一次）
-- 覆盖未完成清单中“完全未实现”功能所需的最小表结构
-- 执行方式：mysql -uroot -p < sql/upgrade_v2.sql
-- 注意：ADD COLUMN 不支持重复执行，请勿在已升级库上重复运行
-- 字段中文注释：执行完本脚本后可再执行 sql/comment_zh.sql 补齐全部字段注释
-- =========================================================
USE clinic;

-- 58191 科室状态流转 / 58192 科室层级树形展示
ALTER TABLE dept
    ADD COLUMN parent_id INT NULL COMMENT '上级科室ID' AFTER id,
    ADD COLUMN status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用' AFTER location,
    ADD KEY idx_dept_parent (parent_id),
    ADD CONSTRAINT fk_dept_parent FOREIGN KEY (parent_id) REFERENCES dept(id);

-- 58178 无证件/新生儿建档 / 58182 门诊号与病历号映射 / 58184 重复档案合并
ALTER TABLE patient
    MODIFY COLUMN id_card VARCHAR(18) NULL COMMENT '身份证号(无证件患者可为空)',
    ADD COLUMN medical_no VARCHAR(20) NULL COMMENT '病历号' AFTER patient_no,
    ADD COLUMN temp_no VARCHAR(30) NULL COMMENT '无证件临时编号' AFTER id_card,
    ADD COLUMN archive_type VARCHAR(10) NOT NULL DEFAULT 'normal' COMMENT 'normal正常/temp无证件' AFTER temp_no,
    ADD COLUMN merged_to INT NULL COMMENT '已合并至的患者ID' AFTER archive_type,
    ADD UNIQUE KEY uk_patient_medical_no (medical_no),
    ADD UNIQUE KEY uk_patient_temp_no (temp_no),
    ADD KEY idx_patient_merged (merged_to);

-- 58181 多卡证绑定（身份证/医保卡/电子凭证）
CREATE TABLE patient_card (
    id          INT PRIMARY KEY AUTO_INCREMENT,
    patient_id  INT          NOT NULL,
    card_type   VARCHAR(20)  NOT NULL COMMENT 'idcard身份证/medical医保卡/voucher电子凭证',
    card_no     VARCHAR(64)  NOT NULL COMMENT '卡号或凭证码',
    status      TINYINT      NOT NULL DEFAULT 1,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_card (card_type, card_no),
    KEY idx_card_patient (patient_id),
    CONSTRAINT fk_card_patient FOREIGN KEY (patient_id) REFERENCES patient(id)
) ENGINE=InnoDB COMMENT='患者卡证绑定表';

-- 58187 基础信息修改留痕
CREATE TABLE patient_change_log (
    id          INT PRIMARY KEY AUTO_INCREMENT,
    patient_id  INT          NOT NULL,
    field_name  VARCHAR(50)  NOT NULL,
    old_value   VARCHAR(200) NULL,
    new_value   VARCHAR(200) NULL,
    operator    VARCHAR(50)  NULL,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_pcl_patient (patient_id)
) ENGINE=InnoDB COMMENT='患者信息变更日志';

-- 58184 重复档案合并日志
CREATE TABLE patient_merge_log (
    id               INT PRIMARY KEY AUTO_INCREMENT,
    source_id        INT          NOT NULL,
    target_id        INT          NOT NULL,
    moved_registers  INT          NOT NULL DEFAULT 0,
    moved_cards      INT          NOT NULL DEFAULT 0,
    operator         VARCHAR(50)  NULL,
    create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_pml_source (source_id),
    KEY idx_pml_target (target_id)
) ENGINE=InnoDB COMMENT='患者档案合并日志';

-- 58176 医保卡/电子凭证解析
ALTER TABLE insurance_person
    ADD COLUMN card_no VARCHAR(30) NULL COMMENT '医保卡号(模拟)' AFTER id_card,
    ADD COLUMN voucher_code VARCHAR(64) NULL COMMENT '电子凭证码(模拟)' AFTER card_no,
    ADD UNIQUE KEY uk_ip_card (card_no),
    ADD UNIQUE KEY uk_ip_voucher (voucher_code);

UPDATE insurance_person
SET card_no = CONCAT('YB', LPAD(id, 6, '0')),
    voucher_code = CONCAT('EV', id_card)
WHERE card_no IS NULL;

-- 58211 窗口强制加号（超挂） / 58229 退号原因 / 58241 原票据作废
ALTER TABLE register
    ADD COLUMN is_over TINYINT NOT NULL DEFAULT 0 COMMENT '1强制加号' AFTER channel,
    ADD COLUMN refund_reason VARCHAR(100) NULL COMMENT '退号原因' AFTER status,
    ADD COLUMN refund_time DATETIME NULL COMMENT '退号时间' AFTER refund_reason,
    ADD COLUMN refund_operator VARCHAR(50) NULL COMMENT '退号操作人' AFTER refund_time,
    ADD COLUMN receipt_status TINYINT NOT NULL DEFAULT 1 COMMENT '1票据有效 0已作废' AFTER refund_operator;

-- 58211 强制加号授权留痕
CREATE TABLE over_quota_log (
    id           INT PRIMARY KEY AUTO_INCREMENT,
    schedule_id  INT          NOT NULL,
    patient_id   INT          NOT NULL,
    reg_id       INT          NULL,
    operator     VARCHAR(50)  NULL,
    reason       VARCHAR(100) NULL,
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_oql_reg (reg_id),
    KEY idx_oql_schedule (schedule_id)
) ENGINE=InnoDB COMMENT='窗口强制加号授权留痕';

-- 58225 挂号失败自动退款兜底 / 58233 退款异常兜底处理
CREATE TABLE refund_task (
    id          INT PRIMARY KEY AUTO_INCREMENT,
    reg_id      INT           NULL,
    task_type   VARCHAR(30)   NOT NULL COMMENT 'REGISTER_FAIL/REFUND_FAIL/SETTLEMENT_REFUND_FAIL',
    amount      DECIMAL(10,2) NOT NULL DEFAULT 0,
    reason      VARCHAR(200)  NULL,
    operator    VARCHAR(50)   NULL,
    status      VARCHAR(20)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/DONE',
    remark      VARCHAR(200)  NULL,
    create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    done_time   DATETIME      NULL,
    KEY idx_rt_status (status)
) ENGINE=InnoDB COMMENT='退款兜底任务表';

-- 58242 退费操作审计日志
CREATE TABLE refund_audit_log (
    id            INT PRIMARY KEY AUTO_INCREMENT,
    reg_id        INT           NOT NULL,
    operator_name VARCHAR(50)   NULL,
    reason        VARCHAR(100)  NULL,
    amount        DECIMAL(10,2) NOT NULL DEFAULT 0,
    channel       VARCHAR(20)   NULL COMMENT 'window/kiosk/settlement',
    result        VARCHAR(20)   NOT NULL DEFAULT 'SUCCESS',
    create_time   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_ral_reg (reg_id)
) ENGINE=InnoDB COMMENT='退费操作审计日志';

-- 58206 停诊已挂号患者通知与处理
CREATE TABLE stop_notice (
    id           INT PRIMARY KEY AUTO_INCREMENT,
    doctor_id    INT          NOT NULL,
    reg_id       INT          NOT NULL,
    patient_id   INT          NOT NULL,
    message      VARCHAR(200) NULL,
    status       VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/DONE',
    action       VARCHAR(20)  NULL COMMENT 'TRANSFERRED/REFUNDED',
    handle_note  VARCHAR(200) NULL,
    operator     VARCHAR(50)  NULL,
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    done_time    DATETIME     NULL,
    UNIQUE KEY uk_notice_reg (reg_id),
    KEY idx_sn_status (status),
    KEY idx_sn_doctor (doctor_id)
) ENGINE=InnoDB COMMENT='停诊通知与处理记录';

-- 历史数据补齐：病历号、卡证绑定
UPDATE patient SET medical_no = CONCAT('M', LPAD(id, 6, '0')) WHERE medical_no IS NULL;

INSERT IGNORE INTO patient_card (patient_id, card_type, card_no, status)
SELECT id, 'idcard', id_card, 1 FROM patient WHERE id_card IS NOT NULL AND id_card <> '';

INSERT IGNORE INTO patient_card (patient_id, card_type, card_no, status)
SELECT p.id, 'medical', ip.card_no, 1
FROM patient p JOIN insurance_person ip ON p.id_card = ip.id_card
WHERE ip.card_no IS NOT NULL;

INSERT IGNORE INTO patient_card (patient_id, card_type, card_no, status)
SELECT p.id, 'voucher', ip.voucher_code, 1
FROM patient p JOIN insurance_person ip ON p.id_card = ip.id_card
WHERE ip.voucher_code IS NOT NULL;

-- 演示退号记录补齐原因与票据作废状态
UPDATE register
SET refund_reason = '演示数据-患者主动退号',
    refund_time = NOW() - INTERVAL 95 MINUTE,
    refund_operator = '窗口收费员-小周',
    receipt_status = 0
WHERE status = 3 AND refund_reason IS NULL;

SELECT '增量升级 v2 完成' AS msg;
