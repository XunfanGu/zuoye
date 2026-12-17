-- =========================================================
-- 诊所双通道挂号系统 数据库脚本 (MySQL 5.7/8.0)
-- 执行方式：mysql -uroot -p < sql/clinic.sql
-- 注意：脚本会重建 clinic 库，请勿在生产库执行
-- =========================================================
DROP DATABASE IF EXISTS clinic;
CREATE DATABASE clinic DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE clinic;

-- 1. 系统用户表
CREATE TABLE sys_user (
    id        INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    username  VARCHAR(50)  NOT NULL UNIQUE COMMENT '登录账号',
    password  VARCHAR(100) NOT NULL COMMENT '密码(演示环境明文)',
    real_name VARCHAR(50)  NOT NULL COMMENT '姓名',
    role      VARCHAR(20)  NOT NULL COMMENT '角色: admin管理员/window收费员/doctor医生',
    doctor_id INT          NULL COMMENT '医生账号关联的医生ID',
    status    TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用'
) ENGINE=InnoDB COMMENT='系统用户表';

-- 2. 科室表
CREATE TABLE dept (
    id        INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    parent_id INT          NULL COMMENT '上级科室ID(为空表示一级科室)',
    name      VARCHAR(50)  NOT NULL UNIQUE COMMENT '科室名称',
    location  VARCHAR(100) NULL COMMENT '科室位置',
    status    TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    KEY idx_dept_parent (parent_id),
    CONSTRAINT fk_dept_parent FOREIGN KEY (parent_id) REFERENCES dept(id)
) ENGINE=InnoDB COMMENT='科室表';

-- 3. 医生表
CREATE TABLE doctor (
    id      INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    name    VARCHAR(50)  NOT NULL COMMENT '医生姓名',
    dept_id INT          NOT NULL COMMENT '所属科室ID',
    title   VARCHAR(50)  NULL COMMENT '职称',
    reg_fee DECIMAL(10,2) NOT NULL DEFAULT 10.00 COMMENT '挂号费(号别价格)',
    status  TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    CONSTRAINT fk_doctor_dept FOREIGN KEY (dept_id) REFERENCES dept(id)
) ENGINE=InnoDB COMMENT='医生表';

-- 4. 病种字典表
CREATE TABLE disease (
    id              INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    name            VARCHAR(80)   NOT NULL COMMENT '病种名称',
    dept_id         INT           NOT NULL COMMENT '所属科室ID',
    treat_fee       DECIMAL(10,2) NOT NULL COMMENT '诊疗费用(元)',
    insurance_ratio DECIMAL(5,2)  NOT NULL DEFAULT 0.70 COMMENT '医保报销比例(0-1)',
    description     VARCHAR(200)  NULL COMMENT '病种说明',
    status          TINYINT       NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    UNIQUE KEY uk_disease (name, dept_id),
    CONSTRAINT fk_disease_dept FOREIGN KEY (dept_id) REFERENCES dept(id)
) ENGINE=InnoDB COMMENT='病种字典表';

-- 5. 患者表
CREATE TABLE patient (
    id           INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    patient_no   VARCHAR(20) NOT NULL UNIQUE COMMENT '门诊号 P0001',
    medical_no   VARCHAR(20) NULL UNIQUE COMMENT '病历号 M000001',
    name         VARCHAR(50) NOT NULL COMMENT '患者姓名',
    id_card      VARCHAR(18) NULL UNIQUE COMMENT '身份证号(无证件患者可为空)',
    temp_no      VARCHAR(30) NULL UNIQUE COMMENT '无证件临时编号',
    archive_type VARCHAR(10) NOT NULL DEFAULT 'normal' COMMENT 'normal正常/temp无证件',
    merged_to    INT         NULL COMMENT '已合并至的患者ID',
    phone        VARCHAR(20) NULL COMMENT '手机号码',
    gender       CHAR(1)     NULL COMMENT '性别: 男/女',
    create_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '建档时间',
    KEY idx_patient_merged (merged_to)
) ENGINE=InnoDB COMMENT='患者档案表';

-- 6. 排班表(号源池)
CREATE TABLE schedule (
    id         INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    doctor_id  INT         NOT NULL COMMENT '医生ID',
    dept_id    INT         NOT NULL COMMENT '科室ID',
    work_date  DATE        NOT NULL COMMENT '出诊日期',
    period     VARCHAR(10) NOT NULL COMMENT 'AM上午/PM下午',
    total_num  INT         NOT NULL COMMENT '总号源',
    remain_num INT         NOT NULL COMMENT '剩余号源',
    CONSTRAINT fk_sch_doctor FOREIGN KEY (doctor_id) REFERENCES doctor(id),
    CONSTRAINT fk_sch_dept   FOREIGN KEY (dept_id)   REFERENCES dept(id),
    UNIQUE KEY uk_sch (doctor_id, work_date, period),
    KEY idx_sch_date (work_date)
) ENGINE=InnoDB COMMENT='排班表';

-- 6.1 排班周期规则表
CREATE TABLE schedule_rule (
    id          INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    doctor_id   INT          NOT NULL COMMENT '医生ID',
    dept_id     INT          NOT NULL COMMENT '科室ID',
    weekdays    VARCHAR(20)  NOT NULL COMMENT '生效星期:1-7,逗号分隔',
    period      VARCHAR(10)  NOT NULL COMMENT 'AM上午/PM下午/ALL全天',
    total_num   INT          NOT NULL DEFAULT 20 COMMENT '每次排班限号数量',
    start_date  DATE         NOT NULL COMMENT '规则开始日期',
    end_date    DATE         NOT NULL COMMENT '规则结束日期',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_rule_doctor (doctor_id),
    KEY idx_rule_status (status),
    CONSTRAINT fk_rule_doctor FOREIGN KEY (doctor_id) REFERENCES doctor(id),
    CONSTRAINT fk_rule_dept FOREIGN KEY (dept_id) REFERENCES dept(id)
) ENGINE=InnoDB COMMENT='排班周期规则表';

-- 7. 挂号记录表
CREATE TABLE register (
    id          INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    patient_id  INT           NOT NULL COMMENT '患者ID',
    schedule_id INT           NOT NULL COMMENT '排班(号源)ID',
    reg_fee     DECIMAL(10,2) NOT NULL COMMENT '挂号费(元)',
    pay_type    VARCHAR(10)   NOT NULL DEFAULT 'cash' COMMENT '挂号费支付方式(挂号时统一现金收取)',
    settle_type VARCHAR(10)   NULL COMMENT '接诊医生指定结算方式: medical医保/cash自费',
    status      TINYINT       NOT NULL DEFAULT 1 COMMENT '状态: 1候诊 2已接诊 3已退号 4就诊中',
    channel     VARCHAR(10)   NOT NULL DEFAULT 'window' COMMENT '挂号渠道: window窗口/kiosk自助机',
    is_over     TINYINT       NOT NULL DEFAULT 0 COMMENT '是否强制加号: 1是 0否',
    refund_reason   VARCHAR(100) NULL COMMENT '退号原因',
    refund_time     DATETIME     NULL COMMENT '退号时间',
    refund_operator VARCHAR(50)  NULL COMMENT '退号操作人',
    receipt_status  TINYINT      NOT NULL DEFAULT 1 COMMENT '票据状态: 1有效 0已作废',
    disease_id  INT           NULL COMMENT '接诊时登记的病种ID',
    treat_fee   DECIMAL(10,2) NULL COMMENT '诊疗费用(元, 取自病种)',
    diagnosis   VARCHAR(200)  NULL COMMENT '医生诊断与医嘱',
    settle_status TINYINT     NOT NULL DEFAULT 0 COMMENT '结算状态: 0未结算 1已结算',
    settle_time DATETIME      NULL COMMENT '结算时间',
    create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '挂号时间',
    call_time   DATETIME      NULL COMMENT '叫号时间',
    visit_time  DATETIME      NULL COMMENT '接诊完成时间',
    CONSTRAINT fk_reg_patient  FOREIGN KEY (patient_id)  REFERENCES patient(id),
    CONSTRAINT fk_reg_schedule FOREIGN KEY (schedule_id) REFERENCES schedule(id),
    CONSTRAINT fk_reg_disease  FOREIGN KEY (disease_id)  REFERENCES disease(id),
    KEY idx_reg_schedule (schedule_id),
    KEY idx_reg_time (create_time)
) ENGINE=InnoDB COMMENT='挂号记录表';

-- 8. 医保结算表
CREATE TABLE settlement (
    id               INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    reg_id           INT           NOT NULL COMMENT '挂号记录ID',
    disease_id       INT           NOT NULL COMMENT '病种ID',
    treat_fee        DECIMAL(10,2) NOT NULL COMMENT '诊疗费(元)',
    insurance_ratio  DECIMAL(5,2)  NOT NULL COMMENT '结算时医保报销比例',
    insurance_amount DECIMAL(10,2) NOT NULL COMMENT '医保基金支付(元)',
    self_amount      DECIMAL(10,2) NOT NULL COMMENT '个人负担合计(元)',
    account_pay      DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '个人账户支付(元)',
    cash_pay         DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '现金自付(元)',
    pay_type         VARCHAR(10)   NOT NULL COMMENT '结算方式: medical医保/cash自费',
    trade_no         VARCHAR(40)   NULL COMMENT '医保结算单号',
    refund_status    TINYINT       NOT NULL DEFAULT 0 COMMENT '退费状态: 0未退费 1已退费',
    refund_time      DATETIME      NULL COMMENT '退费时间',
    operator_name    VARCHAR(50)   NULL COMMENT '结算操作人',
    create_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_st_reg (reg_id),
    CONSTRAINT fk_st_reg     FOREIGN KEY (reg_id)     REFERENCES register(id),
    CONSTRAINT fk_st_disease FOREIGN KEY (disease_id) REFERENCES disease(id)
) ENGINE=InnoDB COMMENT='诊疗结算表';

-- 9. 医保参保人（模拟医保平台人员库）
CREATE TABLE insurance_person (
    id              INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    id_card         VARCHAR(18) NOT NULL UNIQUE COMMENT '身份证号',
    card_no         VARCHAR(30) NULL UNIQUE COMMENT '医保卡号(模拟)',
    voucher_code    VARCHAR(64) NULL UNIQUE COMMENT '电子凭证码(模拟)',
    name            VARCHAR(50) NOT NULL COMMENT '参保人姓名',
    person_type     VARCHAR(20) NOT NULL COMMENT '参保类型: employee职工/resident居民',
    region          VARCHAR(50) NOT NULL COMMENT '参保地',
    account_balance DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '个人账户余额(元)',
    status          TINYINT     NOT NULL DEFAULT 1 COMMENT '状态: 1正常 0异常',
    create_time     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB COMMENT='医保参保人表(模拟平台)';

-- 10. 医保目录对照（本地病种 -> 医保项目）
CREATE TABLE insurance_catalog (
    id          INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    disease_id  INT          NOT NULL COMMENT '本地病种ID',
    item_code   VARCHAR(30)  NOT NULL COMMENT '医保项目编码',
    item_name   VARCHAR(80)  NOT NULL COMMENT '医保项目名称',
    category    CHAR(1)      NOT NULL COMMENT '医保类别: 甲/乙类',
    self_ratio  DECIMAL(5,2) NOT NULL DEFAULT 0 COMMENT '乙类先行自付比例',
    UNIQUE KEY uk_ic_disease (disease_id),
    UNIQUE KEY uk_ic_item (item_code),
    CONSTRAINT fk_ic_disease FOREIGN KEY (disease_id) REFERENCES disease(id)
) ENGINE=InnoDB COMMENT='医保目录对照表';

-- 11. 医保交易流水（预结算/正式结算/退费冲正）
CREATE TABLE insurance_trade (
    id               INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    reg_id           INT           NOT NULL COMMENT '挂号记录ID',
    pre_settle_no    VARCHAR(40)   NOT NULL COMMENT '医保预结算流水号',
    settle_no        VARCHAR(40)   NULL COMMENT '医保结算单据号',
    visit_no         VARCHAR(40)   NULL COMMENT '医保就诊ID(退费冲正使用)',
    psn_no           VARCHAR(40)   NULL COMMENT '医保人员编号(退费冲正使用)',
    refund_no        VARCHAR(40)   NULL COMMENT '医保退费冲正流水号',
    status           VARCHAR(20)   NOT NULL DEFAULT 'PRE_SETTLED' COMMENT '交易状态: PRE_SETTLED预结算/SETTLED已结算/REFUNDED已退费/EXPIRED已过期',
    person_type      VARCHAR(20)   NULL COMMENT '参保类型(结算快照)',
    region           VARCHAR(50)   NULL COMMENT '参保地(结算快照)',
    total_fee        DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '医疗总费用(元)',
    deductible       DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '起付线(元)',
    fund_pay         DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '医保基金支付(元)',
    account_pay      DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '个人账户支付(元)',
    cash_pay         DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '现金自付(元)',
    request_json     TEXT          NULL COMMENT '预结算请求报文(模拟)',
    response_json    TEXT          NULL COMMENT '预结算返回报文(模拟)',
    sign             VARCHAR(128)  NULL COMMENT '模拟SM3签名',
    expire_time      DATETIME      NULL COMMENT '预结算有效期',
    create_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    settle_time      DATETIME      NULL COMMENT '正式结算时间',
    refund_time      DATETIME      NULL COMMENT '退费冲正时间',
    UNIQUE KEY uk_it_pre (pre_settle_no),
    KEY idx_it_reg (reg_id),
    CONSTRAINT fk_it_reg FOREIGN KEY (reg_id) REFERENCES register(id)
) ENGINE=InnoDB COMMENT='医保交易流水表';

-- 12. 医保结算费用明细
CREATE TABLE settle_detail (
    id           INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    trade_id     INT           NOT NULL COMMENT '医保交易流水ID',
    item_code    VARCHAR(30)   NOT NULL COMMENT '医保项目编码',
    item_name    VARCHAR(80)   NOT NULL COMMENT '医保项目名称',
    category     CHAR(1)       NOT NULL COMMENT '医保类别: 甲/乙类',
    unit_price   DECIMAL(10,2) NOT NULL COMMENT '单价(元)',
    quantity     INT           NOT NULL DEFAULT 1 COMMENT '数量',
    total_amount DECIMAL(10,2) NOT NULL COMMENT '小计金额(元)',
    self_ratio   DECIMAL(5,2)  NOT NULL DEFAULT 0 COMMENT '先行自付比例',
    fund_pay     DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '基金支付(元)',
    self_pay     DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '个人自付(元)',
    KEY idx_sd_trade (trade_id),
    CONSTRAINT fk_sd_trade FOREIGN KEY (trade_id) REFERENCES insurance_trade(id)
) ENGINE=InnoDB COMMENT='医保费用明细表';

-- 13. 医保日对账记录
CREATE TABLE recon_record (
    id             INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    recon_date     DATE          NOT NULL COMMENT '对账日期',
    trade_count    INT           NOT NULL DEFAULT 0 COMMENT '交易笔数',
    trade_amount   DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '交易总额(元)',
    fund_amount    DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '基金支付总额(元)',
    account_amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '个人账户支付总额(元)',
    cash_amount    DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '现金自付总额(元)',
    status         VARCHAR(10)   NOT NULL COMMENT '对账结果: 平/不平',
    message        VARCHAR(200)  NULL COMMENT '对账说明',
    operator_name  VARCHAR(50)   NULL COMMENT '对账操作人',
    create_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_rr_date (recon_date)
) ENGINE=InnoDB COMMENT='医保日对账记录';

-- 14. 财务流水表(只增不删，负数表示退费红冲)
CREATE TABLE finance_record (
    id          INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    reg_id      INT           NOT NULL COMMENT '挂号记录ID',
    pay_type    VARCHAR(10)   NOT NULL COMMENT '支付方式: medical医保/cash自费',
    amount      DECIMAL(10,2) NOT NULL COMMENT '金额(正数收费 负数退费红冲)',
    remark      VARCHAR(100)  NULL COMMENT '备注',
    create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_fin_reg (reg_id)
) ENGINE=InnoDB COMMENT='财务流水表';

-- 15. 患者卡证绑定（身份证/医保卡/电子凭证）
CREATE TABLE patient_card (
    id          INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    patient_id  INT          NOT NULL COMMENT '患者ID',
    card_type   VARCHAR(20)  NOT NULL COMMENT '卡证类型: idcard身份证/medical医保卡/voucher电子凭证',
    card_no     VARCHAR(64)  NOT NULL COMMENT '卡号或电子凭证码',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 1正常 0停用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '绑定时间',
    UNIQUE KEY uk_card (card_type, card_no),
    KEY idx_card_patient (patient_id),
    CONSTRAINT fk_card_patient FOREIGN KEY (patient_id) REFERENCES patient(id)
) ENGINE=InnoDB COMMENT='患者卡证绑定表';

-- 16. 患者基础信息修改留痕
CREATE TABLE patient_change_log (
    id          INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    patient_id  INT          NOT NULL COMMENT '患者ID',
    field_name  VARCHAR(50)  NOT NULL COMMENT '变更字段名',
    old_value   VARCHAR(200) NULL COMMENT '变更前内容',
    new_value   VARCHAR(200) NULL COMMENT '变更后内容',
    operator    VARCHAR(50)  NULL COMMENT '操作人',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    KEY idx_pcl_patient (patient_id)
) ENGINE=InnoDB COMMENT='患者信息变更日志';

-- 17. 重复档案合并日志
CREATE TABLE patient_merge_log (
    id               INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    source_id        INT          NOT NULL COMMENT '被合并(来源)患者ID',
    target_id        INT          NOT NULL COMMENT '合并目标患者ID',
    moved_registers  INT          NOT NULL DEFAULT 0 COMMENT '迁移的挂号记录数',
    moved_cards      INT          NOT NULL DEFAULT 0 COMMENT '迁移的卡证数',
    operator         VARCHAR(50)  NULL COMMENT '操作人',
    create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    KEY idx_pml_source (source_id),
    KEY idx_pml_target (target_id)
) ENGINE=InnoDB COMMENT='患者档案合并日志';

-- 18. 窗口强制加号授权留痕
CREATE TABLE over_quota_log (
    id           INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    schedule_id  INT          NOT NULL COMMENT '排班ID',
    patient_id   INT          NOT NULL COMMENT '患者ID',
    reg_id       INT          NULL COMMENT '挂号记录ID',
    operator     VARCHAR(50)  NULL COMMENT '授权操作人',
    reason       VARCHAR(100) NULL COMMENT '加号原因',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    KEY idx_oql_reg (reg_id),
    KEY idx_oql_schedule (schedule_id)
) ENGINE=InnoDB COMMENT='窗口强制加号授权留痕';

-- 19. 退款兜底任务（挂号失败/退费异常）
CREATE TABLE refund_task (
    id          INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    reg_id      INT           NULL COMMENT '挂号记录ID',
    task_type   VARCHAR(30)   NOT NULL COMMENT '任务类型: REGISTER_FAIL挂号失败/REFUND_FAIL退款失败/SETTLEMENT_REFUND_FAIL结算退费失败',
    amount      DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '待退款金额(元)',
    reason      VARCHAR(200)  NULL COMMENT '失败或退款原因',
    operator    VARCHAR(50)   NULL COMMENT '操作人',
    status      VARCHAR(20)   NOT NULL DEFAULT 'PENDING' COMMENT '任务状态: PENDING待处理/DONE已处理',
    remark      VARCHAR(200)  NULL COMMENT '处理备注',
    create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    done_time   DATETIME      NULL COMMENT '完成时间',
    KEY idx_rt_status (status)
) ENGINE=InnoDB COMMENT='退款兜底任务表';

-- 20. 退费操作审计日志
CREATE TABLE refund_audit_log (
    id            INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    reg_id        INT           NOT NULL COMMENT '挂号记录ID',
    operator_name VARCHAR(50)   NULL COMMENT '操作人姓名',
    reason        VARCHAR(100)  NULL COMMENT '退费原因',
    amount        DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '退费金额(元)',
    channel       VARCHAR(20)   NULL COMMENT '退费渠道: window窗口/kiosk自助机/settlement结算',
    result        VARCHAR(20)   NOT NULL DEFAULT 'SUCCESS' COMMENT '处理结果: SUCCESS成功/FAIL失败',
    create_time   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    KEY idx_ral_reg (reg_id)
) ENGINE=InnoDB COMMENT='退费操作审计日志';

-- 21. 停诊已挂号患者通知与处理
CREATE TABLE stop_notice (
    id           INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    doctor_id    INT          NOT NULL COMMENT '停诊医生ID',
    reg_id       INT          NOT NULL COMMENT '受影响挂号记录ID',
    patient_id   INT          NOT NULL COMMENT '患者ID',
    message      VARCHAR(200) NULL COMMENT '通知内容',
    status       VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '处理状态: PENDING待处理/DONE已处理',
    action       VARCHAR(20)  NULL COMMENT '处理方式: TRANSFERRED已转诊/REFUNDED已退号',
    handle_note  VARCHAR(200) NULL COMMENT '处理备注',
    operator     VARCHAR(50)  NULL COMMENT '操作人',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    done_time    DATETIME     NULL COMMENT '完成时间',
    UNIQUE KEY uk_notice_reg (reg_id),
    KEY idx_sn_status (status),
    KEY idx_sn_doctor (doctor_id)
) ENGINE=InnoDB COMMENT='停诊通知与处理记录';

-- ========================= 初始化数据 =========================
-- 账号：admin/123456、window360/123456
-- 医生默认账号：姓名拼音首字母 + 123456（初始密码 123456）
INSERT INTO sys_user (username, password, real_name, role, doctor_id) VALUES
('admin',     '123456', '系统管理员',   'admin',  NULL),
('window360', '123456', '窗口收费员-小周', 'window', NULL),
('zw123456',  '123456', '张伟',       'doctor', 1),
('ln123456',  '123456', '李娜',       'doctor', 2),
('wq123456',  '123456', '王强',       'doctor', 3),
('lm123456',  '123456', '刘敏',       'doctor', 4),
('cj123456',  '123456', '陈静',       'doctor', 5),
('zy123456',  '123456', '周洋',       'doctor', 6),
('zl123456',  '123456', '赵磊',       'doctor', 7),
('sl123456',  '123456', '孙丽',       'doctor', 8);

INSERT INTO dept (name, location) VALUES
('内科', '门诊楼 1 层东侧'),
('外科', '门诊楼 2 层西侧'),
('儿科', '门诊楼 1 层西侧'),
('口腔科', '门诊楼 3 层'),
('中医科', '门诊楼 2 层东侧');

INSERT INTO doctor (name, dept_id, title, reg_fee) VALUES
('张伟', 1, '主任医师', 10.00),
('李娜', 1, '副主任医师', 10.00),
('王强', 2, '主任医师', 15.00),
('刘敏', 3, '副主任医师', 12.00),
('陈静', 1, '副主任医师', 10.00),
('周洋', 2, '主治医师', 15.00),
('赵磊', 4, '主治医师', 20.00),
('孙丽', 5, '主任医师', 18.00);

INSERT INTO disease (name, dept_id, treat_fee, insurance_ratio, description) VALUES
('上呼吸道感染（感冒）', 1, 30.00, 0.70, '门诊常见病，医保统筹报销 70%'),
('急性胃肠炎', 1, 45.00, 0.70, '需补液治疗，医保报销 70%'),
('高血压复诊', 1, 25.00, 0.80, '慢病复诊，医保报销 80%'),
('过敏性鼻炎', 1, 28.00, 0.70, '门诊用药治疗，医保报销 70%'),
('腰椎间盘突出', 2, 80.00, 0.60, '理疗与康复，医保报销 60%'),
('皮肤软组织感染', 2, 50.00, 0.65, '清创换药，医保报销 65%'),
('骨折术后复查', 2, 90.00, 0.50, '影像复查，医保报销 50%'),
('小儿发热', 3, 35.00, 0.75, '儿科门诊，医保报销 75%'),
('小儿腹泻', 3, 30.00, 0.75, '儿科补液，医保报销 75%'),
('儿童支气管炎', 3, 42.00, 0.75, '雾化治疗，医保报销 75%');

-- 扩充病种：内科 10 种、外科 9 种、儿科 8 种
INSERT INTO disease (id, name, dept_id, treat_fee, insurance_ratio, description) VALUES
(11, '2型糖尿病复诊',   1, 35.00, 0.80, '慢病复诊，医保报销 80%'),
(12, '冠心病稳定期复诊', 1, 40.00, 0.75, '心血管慢病复诊，医保报销 75%'),
(13, '慢性阻塞性肺疾病', 1, 60.00, 0.70, '肺功能评估与用药指导，医保报销 70%'),
(14, '支气管哮喘',       1, 55.00, 0.70, '哮喘控制评估，医保报销 70%'),
(15, '消化性溃疡',       1, 48.00, 0.70, '抑酸与幽门螺杆菌治疗，医保报销 70%'),
(16, '缺铁性贫血',       1, 38.00, 0.70, '血常规复查与补铁治疗，医保报销 70%'),
(17, '甲状腺功能亢进',   1, 42.00, 0.70, '甲功复查与用药调整，医保报销 70%'),
(18, '尿路感染',         1, 32.00, 0.70, '抗感染治疗，医保报销 70%'),
(19, '高脂血症',         1, 26.00, 0.75, '血脂管理复诊，医保报销 75%'),
(20, '偏头痛',           1, 36.00, 0.70, '头痛评估与对症治疗，医保报销 70%'),
(21, '急性阑尾炎术后复查', 2, 65.00, 0.60, '切口检查与恢复评估，医保报销 60%'),
(22, '腹股沟疝术后复查',   2, 55.00, 0.60, '术后随访，医保报销 60%'),
(23, '急性腰扭伤',         2, 45.00, 0.65, '理疗与康复，医保报销 65%'),
(24, '肩周炎',             2, 50.00, 0.60, '关节松动与理疗，医保报销 60%'),
(25, '膝关节骨性关节炎',   2, 60.00, 0.60, '关节腔治疗与康复，医保报销 60%'),
(26, '痔疮',               2, 70.00, 0.55, '门诊处置，医保报销 55%'),
(27, '体表肿物切除',       2, 120.00, 0.50, '门诊手术，医保报销 50%'),
(28, '烧伤换药',           2, 85.00, 0.55, '创面处理与换药，医保报销 55%'),
(29, '甲沟炎',             2, 35.00, 0.65, '局部处置，医保报销 65%'),
(30, '小儿肺炎',           3, 65.00, 0.75, '儿科抗感染治疗，医保报销 75%'),
(31, '手足口病',           3, 40.00, 0.75, '儿科门诊隔离治疗，医保报销 75%'),
(32, '小儿湿疹',           3, 30.00, 0.75, '皮肤护理与用药，医保报销 75%'),
(33, '儿童过敏性紫癜',     3, 55.00, 0.70, '儿科门诊随访，医保报销 70%'),
(34, '小儿急性喉炎',       3, 45.00, 0.75, '雾化与对症治疗，医保报销 75%'),
(35, '儿童营养不良',       3, 32.00, 0.70, '营养评估与指导，医保报销 70%'),
(36, '小儿泌尿系感染',     3, 38.00, 0.75, '儿科抗感染治疗，医保报销 75%'),
(37, '儿童哮喘',           3, 50.00, 0.70, '哮喘随访与用药指导，医保报销 70%');

-- 扩充病种：口腔科 3 种、中医科 3 种
INSERT INTO disease (id, name, dept_id, treat_fee, insurance_ratio, description) VALUES
(38, '牙龈炎',           4, 45.00, 0.65, '洁治与局部用药，医保报销 65%'),
(39, '龋齿充填',         4, 80.00, 0.55, '树脂充填治疗，医保报销 55%'),
(40, '智齿冠周炎',       4, 60.00, 0.60, '局部冲洗与抗感染，医保报销 60%'),
(41, '颈椎病推拿',       5, 50.00, 0.70, '推拿与理疗，医保报销 70%'),
(42, '失眠调理',         5, 40.00, 0.70, '中药调理与针灸，医保报销 70%'),
(43, '脾胃虚弱调理',     5, 38.00, 0.75, '中药调理，医保报销 75%');


INSERT INTO insurance_catalog (disease_id, item_code, item_name, category, self_ratio) VALUES
(1,  'ZL1001', '一般诊疗服务（呼吸道感染）', '甲', 0.00),
(2,  'ZL1002', '一般诊疗服务（胃肠炎）',   '甲', 0.00),
(3,  'ZL1003', '慢病复诊诊疗服务',         '乙', 0.10),
(4,  'ZL1004', '变应性鼻炎诊疗服务',       '乙', 0.10),
(5,  'ZL1005', '腰椎间盘突出理疗',         '乙', 0.15),
(6,  'ZL2001', '清创换药诊疗服务',         '甲', 0.00),
(7,  'ZL2002', '骨折术后影像复查',         '乙', 0.10),
(8,  'ZL3001', '儿科门诊诊疗服务',         '甲', 0.00),
(9,  'ZL3002', '儿科补液诊疗服务',         '甲', 0.00),
(10, 'ZL3003', '儿童雾化治疗',             '乙', 0.10),
(11, 'ZL1101', '糖尿病复诊诊疗服务',       '乙', 0.10),
(12, 'ZL1102', '冠心病复诊诊疗服务',       '乙', 0.10),
(13, 'ZL1103', '慢阻肺诊疗服务',           '乙', 0.15),
(14, 'ZL1104', '哮喘诊疗服务',             '乙', 0.10),
(15, 'ZL1105', '消化性溃疡诊疗服务',       '甲', 0.00),
(16, 'ZL1106', '贫血诊疗服务',             '甲', 0.00),
(17, 'ZL1107', '甲亢复诊诊疗服务',         '乙', 0.10),
(18, 'ZL1108', '尿路感染诊疗服务',         '甲', 0.00),
(19, 'ZL1109', '血脂管理诊疗服务',         '乙', 0.10),
(20, 'ZL1110', '偏头痛诊疗服务',           '甲', 0.00),
(21, 'ZL1201', '阑尾炎术后复查',           '甲', 0.00),
(22, 'ZL1202', '疝术后复查',               '甲', 0.00),
(23, 'ZL1203', '急性腰扭伤理疗',           '乙', 0.10),
(24, 'ZL1204', '肩周炎理疗',               '乙', 0.10),
(25, 'ZL1205', '膝关节治疗',               '乙', 0.15),
(26, 'ZL1206', '痔疮门诊处置',             '乙', 0.10),
(27, 'ZL1207', '体表肿物切除',             '乙', 0.15),
(28, 'ZL1208', '烧伤换药',                 '乙', 0.10),
(29, 'ZL1209', '甲沟炎处置',               '甲', 0.00),
(30, 'ZL1301', '儿科肺炎诊疗',             '甲', 0.00),
(31, 'ZL1302', '手足口病诊疗',             '甲', 0.00),
(32, 'ZL1303', '小儿湿疹诊疗',             '乙', 0.10),
(33, 'ZL1304', '过敏性紫癜诊疗',           '乙', 0.10),
(34, 'ZL1305', '小儿喉炎诊疗',             '甲', 0.00),
(35, 'ZL1306', '营养评估指导',             '乙', 0.10),
(36, 'ZL1307', '小儿泌尿感染诊疗',         '甲', 0.00),
(37, 'ZL1308', '儿童哮喘诊疗',             '乙', 0.10),
(38, 'ZL1401', '牙龈炎治疗',               '甲', 0.00),
(39, 'ZL1402', '龋齿充填治疗',             '乙', 0.15),
(40, 'ZL1403', '智齿冠周炎处置',           '乙', 0.10),
(41, 'ZL1501', '颈椎推拿治疗',             '乙', 0.10),
(42, 'ZL1502', '失眠中医调理',             '乙', 0.10),
(43, 'ZL1503', '脾胃虚弱中医调理',         '甲', 0.00);

INSERT INTO patient (patient_no, name, id_card, phone, gender) VALUES
('P0001', '王小明', '110101199001011234', '13800001111', '男'),
('P0002', '李小红', '110101199202022345', '13800002222', '女'),
('P0003', '刘建国', '110101196503033456', '13800003333', '男'),
('P0004', '陈雨桐', '110101199807074567', '13800005555', '女'),
('P0005', '赵敏',   '110101199512125678', '13800006666', '女'),
('P0006', '孙浩',   '110101198811186789', '13800007777', '男'),
('P0007', '周欣怡', '110101201806067890', '13800008888', '女'),
('P0008', '吴磊',   '110101199309098901', '13800009999', '男'),
('P0009', '郑爽',   '110101199704049012', '13800010001', '女'),
('P0010', '冯雪',   '110101199105051123', '13800010002', '女'),
('P0011', '陈浩',   '110101201909092234', '13800010003', '男'),
('P0012', '杨帆',   '110101198602023345', '13800010004', '男');

-- 病历号生成与身份证卡证绑定
UPDATE patient SET medical_no = CONCAT('M', LPAD(id, 6, '0'));
INSERT INTO patient_card (patient_id, card_type, card_no, status)
SELECT id, 'idcard', id_card, 1 FROM patient;

-- 参保人员：P0012 未参保，用于测试自费与无参保信息场景
INSERT INTO insurance_person (id_card, name, person_type, region, account_balance) VALUES
('110101199001011234', '王小明', 'employee', '北京市朝阳区', 500.00),
('110101199202022345', '李小红', 'resident', '北京市海淀区', 0.00),
('110101196503033456', '刘建国', 'employee', '北京市西城区', 120.00),
('110101199807074567', '陈雨桐', 'employee', '北京市朝阳区', 300.00),
('110101199512125678', '赵敏',   'resident', '北京市通州区', 0.00),
('110101198811186789', '孙浩',   'employee', '北京市丰台区', 80.00),
('110101201806067890', '周欣怡', 'resident', '北京市朝阳区', 0.00),
('110101199309098901', '吴磊',   'employee', '北京市海淀区', 260.00),
('110101199704049012', '郑爽',   'resident', '北京市昌平区', 0.00),
('110101199105051123', '冯雪',   'employee', '北京市西城区', 150.00),
('110101201909092234', '陈浩',   'resident', '北京市朝阳区', 0.00);

-- 模拟医保卡号与电子凭证码
UPDATE insurance_person
SET card_no = CONCAT('YB', LPAD(id, 6, '0')),
    voucher_code = CONCAT('EV', id_card);

-- 医保卡、电子凭证与患者档案绑定
INSERT INTO patient_card (patient_id, card_type, card_no, status)
SELECT p.id, 'medical', ip.card_no, 1
FROM patient p JOIN insurance_person ip ON p.id_card = ip.id_card;
INSERT INTO patient_card (patient_id, card_type, card_no, status)
SELECT p.id, 'voucher', ip.voucher_code, 1
FROM patient p JOIN insurance_person ip ON p.id_card = ip.id_card;

-- 排班：昨天 / 今天 / 明天 / 后天，每位医生上午、下午各一场
INSERT INTO schedule (doctor_id, dept_id, work_date, period, total_num, remain_num)
SELECT d.id, d.dept_id, DATE_ADD(CURDATE(), INTERVAL x.n DAY), p.period, 20, 20
FROM doctor d
CROSS JOIN (SELECT -1 AS n UNION ALL SELECT 0 UNION ALL SELECT 1 UNION ALL SELECT 2) x
CROSS JOIN (SELECT 'AM' AS period UNION ALL SELECT 'PM') p;

-- 口腔科、中医科号源相对较少
UPDATE schedule SET total_num = 15, remain_num = 15
WHERE dept_id = (SELECT id FROM dept WHERE name = '口腔科');
UPDATE schedule SET total_num = 16, remain_num = 16
WHERE dept_id = (SELECT id FROM dept WHERE name = '中医科');

-- 挂号演示数据：覆盖候诊、就诊中、已接诊待结算、已结算、已退号与历史记录
SET @today = CURDATE();

SET @s_zw_am  = (SELECT s.id FROM schedule s JOIN doctor d ON s.doctor_id = d.id WHERE d.name = '张伟' AND s.work_date = @today AND s.period = 'AM');
SET @s_ln_am  = (SELECT s.id FROM schedule s JOIN doctor d ON s.doctor_id = d.id WHERE d.name = '李娜' AND s.work_date = @today AND s.period = 'AM');
SET @s_wq_am  = (SELECT s.id FROM schedule s JOIN doctor d ON s.doctor_id = d.id WHERE d.name = '王强' AND s.work_date = @today AND s.period = 'AM');
SET @s_wq_pm  = (SELECT s.id FROM schedule s JOIN doctor d ON s.doctor_id = d.id WHERE d.name = '王强' AND s.work_date = @today AND s.period = 'PM');
SET @s_lm_am  = (SELECT s.id FROM schedule s JOIN doctor d ON s.doctor_id = d.id WHERE d.name = '刘敏' AND s.work_date = @today AND s.period = 'AM');
SET @s_lm_pm  = (SELECT s.id FROM schedule s JOIN doctor d ON s.doctor_id = d.id WHERE d.name = '刘敏' AND s.work_date = @today AND s.period = 'PM');
SET @s_cj_am  = (SELECT s.id FROM schedule s JOIN doctor d ON s.doctor_id = d.id WHERE d.name = '陈静' AND s.work_date = @today AND s.period = 'AM');
SET @s_zy_am  = (SELECT s.id FROM schedule s JOIN doctor d ON s.doctor_id = d.id WHERE d.name = '周洋' AND s.work_date = @today AND s.period = 'AM');
SET @s_zl_pm  = (SELECT s.id FROM schedule s JOIN doctor d ON s.doctor_id = d.id WHERE d.name = '赵磊' AND s.work_date = @today AND s.period = 'PM');
SET @s_sl_am  = (SELECT s.id FROM schedule s JOIN doctor d ON s.doctor_id = d.id WHERE d.name = '孙丽' AND s.work_date = @today AND s.period = 'AM');
SET @s_sl_pm  = (SELECT s.id FROM schedule s JOIN doctor d ON s.doctor_id = d.id WHERE d.name = '孙丽' AND s.work_date = @today AND s.period = 'PM');
SET @s_zw_yam = (SELECT s.id FROM schedule s JOIN doctor d ON s.doctor_id = d.id WHERE d.name = '张伟' AND s.work_date = @today - INTERVAL 1 DAY AND s.period = 'AM');
SET @s_ln_ypm = (SELECT s.id FROM schedule s JOIN doctor d ON s.doctor_id = d.id WHERE d.name = '李娜' AND s.work_date = @today - INTERVAL 1 DAY AND s.period = 'PM');

-- 今日候诊
INSERT INTO register (patient_id, schedule_id, reg_fee, pay_type, status, channel, create_time)
VALUES (1, @s_zw_am, 10.00, 'cash', 1, 'window', NOW() - INTERVAL 40 MINUTE);
SET @r1 = LAST_INSERT_ID();

-- 今日已接诊、医保未结算
INSERT INTO register (patient_id, schedule_id, reg_fee, pay_type, status, channel, settle_type,
                      disease_id, treat_fee, diagnosis, call_time, visit_time, create_time)
VALUES (2, @s_ln_am, 10.00, 'cash', 2, 'kiosk', 'medical', 1, 30.00,
        '咽痛、低热两天，考虑病毒性上呼吸道感染，多饮水休息，对症治疗。',
        NOW() - INTERVAL 16 MINUTE, NOW() - INTERVAL 13 MINUTE, NOW() - INTERVAL 20 MINUTE);
SET @r2 = LAST_INSERT_ID();

-- 今日已接诊、自费已结算
INSERT INTO register (patient_id, schedule_id, reg_fee, pay_type, status, channel, settle_type,
                      disease_id, treat_fee, diagnosis, call_time, visit_time, create_time)
VALUES (3, @s_wq_am, 15.00, 'cash', 2, 'window', 'cash', 5, 80.00,
        '腰痛伴右下肢放射痛，予理疗与康复指导，避免久坐负重。',
        NOW() - INTERVAL 80 MINUTE, NOW() - INTERVAL 70 MINUTE, NOW() - INTERVAL 90 MINUTE);
SET @r3 = LAST_INSERT_ID();

-- 今日候诊（自助机）
INSERT INTO register (patient_id, schedule_id, reg_fee, pay_type, status, channel, create_time)
VALUES (4, @s_lm_am, 12.00, 'cash', 1, 'kiosk', NOW() - INTERVAL 25 MINUTE);
SET @r4 = LAST_INSERT_ID();

-- 今日就诊中
INSERT INTO register (patient_id, schedule_id, reg_fee, pay_type, status, channel, call_time, create_time)
VALUES (5, @s_zw_am, 10.00, 'cash', 4, 'window', NOW() - INTERVAL 5 MINUTE, NOW() - INTERVAL 15 MINUTE);
SET @r5 = LAST_INSERT_ID();

-- 今日已接诊、医保已结算
INSERT INTO register (patient_id, schedule_id, reg_fee, pay_type, status, channel, settle_type,
                      disease_id, treat_fee, diagnosis, call_time, visit_time, create_time)
VALUES (6, @s_cj_am, 10.00, 'cash', 2, 'window', 'medical', 11, 35.00,
        '2型糖尿病复诊，空腹血糖控制尚可，维持原方案并复查糖化血红蛋白。',
        NOW() - INTERVAL 110 MINUTE, NOW() - INTERVAL 100 MINUTE, NOW() - INTERVAL 120 MINUTE);
SET @r6 = LAST_INSERT_ID();

-- 今日候诊（儿科下午）
INSERT INTO register (patient_id, schedule_id, reg_fee, pay_type, status, channel, create_time)
VALUES (7, @s_lm_pm, 12.00, 'cash', 1, 'kiosk', NOW() - INTERVAL 12 MINUTE);
SET @r7 = LAST_INSERT_ID();

INSERT INTO register (patient_id, schedule_id, reg_fee, pay_type, status, channel, create_time)
VALUES (8, @s_wq_pm, 15.00, 'cash', 1, 'window', NOW() - INTERVAL 8 MINUTE);
SET @r8 = LAST_INSERT_ID();

-- 今日已接诊、医保已结算
INSERT INTO register (patient_id, schedule_id, reg_fee, pay_type, status, channel, settle_type,
                      disease_id, treat_fee, diagnosis, call_time, visit_time, create_time)
VALUES (9, @s_zy_am, 15.00, 'cash', 2, 'window', 'medical', 24, 50.00,
        '右肩活动受限三个月，肩周炎，予关节松动术并指导功能锻炼。',
        NOW() - INTERVAL 140 MINUTE, NOW() - INTERVAL 130 MINUTE, NOW() - INTERVAL 150 MINUTE);
SET @r9 = LAST_INSERT_ID();

-- 今日已退号（含退号原因与票据作废标记）
INSERT INTO register (patient_id, schedule_id, reg_fee, pay_type, status, channel,
                      refund_reason, refund_time, refund_operator, receipt_status, create_time)
VALUES (10, @s_zy_am, 15.00, 'cash', 3, 'window',
        '患者临时取消就诊', NOW() - INTERVAL 95 MINUTE, '窗口收费员-小周', 0,
        NOW() - INTERVAL 100 MINUTE);
SET @r10 = LAST_INSERT_ID();

INSERT INTO refund_audit_log (reg_id, operator_name, reason, amount, channel, result)
VALUES (@r10, '窗口收费员-小周', '患者临时取消就诊', 15.00, 'window', 'SUCCESS');

-- 今日候诊（口腔科下午）
INSERT INTO register (patient_id, schedule_id, reg_fee, pay_type, status, channel, create_time)
VALUES (11, @s_zl_pm, 20.00, 'cash', 1, 'kiosk', NOW() - INTERVAL 6 MINUTE);
SET @r11 = LAST_INSERT_ID();

-- 今日已接诊、自费未结算
INSERT INTO register (patient_id, schedule_id, reg_fee, pay_type, status, channel, settle_type,
                      disease_id, treat_fee, diagnosis, call_time, visit_time, create_time)
VALUES (12, @s_sl_am, 18.00, 'cash', 2, 'window', 'cash', 41, 50.00,
        '颈肩僵痛伴头晕，颈椎病，予推拿与颈部功能训练。',
        NOW() - INTERVAL 50 MINUTE, NOW() - INTERVAL 45 MINUTE, NOW() - INTERVAL 60 MINUTE);
SET @r12 = LAST_INSERT_ID();

INSERT INTO register (patient_id, schedule_id, reg_fee, pay_type, status, channel, create_time)
VALUES (4, @s_sl_pm, 18.00, 'cash', 1, 'window', NOW() - INTERVAL 18 MINUTE);
SET @r13 = LAST_INSERT_ID();

-- 历史记录（昨天）：自费已结算
INSERT INTO register (patient_id, schedule_id, reg_fee, pay_type, status, channel, settle_type,
                      disease_id, treat_fee, diagnosis, call_time, visit_time, create_time)
VALUES (1, @s_zw_yam, 10.00, 'cash', 2, 'window', 'cash', 4, 28.00,
        '过敏性鼻炎复诊，鼻痒喷嚏较前减轻，继续鼻喷激素治疗。',
        @today - INTERVAL 1 DAY + INTERVAL 9 HOUR + INTERVAL 15 MINUTE,
        @today - INTERVAL 1 DAY + INTERVAL 9 HOUR + INTERVAL 30 MINUTE,
        @today - INTERVAL 1 DAY + INTERVAL 9 HOUR);
SET @r14 = LAST_INSERT_ID();

-- 历史记录（昨天）：医保已结算
INSERT INTO register (patient_id, schedule_id, reg_fee, pay_type, status, channel, settle_type,
                      disease_id, treat_fee, diagnosis, call_time, visit_time, create_time)
VALUES (3, @s_ln_ypm, 10.00, 'cash', 2, 'window', 'medical', 3, 25.00,
        '高血压复诊，血压平稳，继续口服降压药并低盐饮食。',
        @today - INTERVAL 1 DAY + INTERVAL 14 HOUR + INTERVAL 10 MINUTE,
        @today - INTERVAL 1 DAY + INTERVAL 14 HOUR + INTERVAL 25 MINUTE,
        @today - INTERVAL 1 DAY + INTERVAL 14 HOUR);
SET @r15 = LAST_INSERT_ID();

-- 已结算挂号单状态同步
UPDATE register SET settle_status = 1, settle_time = NOW() - INTERVAL 60 MINUTE WHERE id = @r3;
UPDATE register SET settle_status = 1, settle_time = NOW() - INTERVAL 90 MINUTE WHERE id = @r6;
UPDATE register SET settle_status = 1, settle_time = NOW() - INTERVAL 120 MINUTE WHERE id = @r9;
UPDATE register SET settle_status = 1,
    settle_time = @today - INTERVAL 1 DAY + INTERVAL 9 HOUR + INTERVAL 45 MINUTE WHERE id = @r14;
UPDATE register SET settle_status = 1,
    settle_time = @today - INTERVAL 1 DAY + INTERVAL 14 HOUR + INTERVAL 40 MINUTE WHERE id = @r15;

-- 结算单：自费
INSERT INTO settlement (reg_id, disease_id, treat_fee, insurance_ratio, insurance_amount,
                        self_amount, account_pay, cash_pay, pay_type, trade_no, operator_name, create_time)
VALUES (@r3, 5, 80.00, 0.60, 0.00, 80.00, 0.00, 80.00, 'cash', NULL,
        '窗口收费员-小周', NOW() - INTERVAL 60 MINUTE),
       (@r14, 4, 28.00, 0.70, 0.00, 28.00, 0.00, 28.00, 'cash', NULL,
        '窗口收费员-小周', @today - INTERVAL 1 DAY + INTERVAL 9 HOUR + INTERVAL 45 MINUTE);

-- 结算单：医保（基金 + 个人现金，个人账户余额为 0 时全部现金自付）
INSERT INTO settlement (reg_id, disease_id, treat_fee, insurance_ratio, insurance_amount,
                        self_amount, account_pay, cash_pay, pay_type, trade_no, operator_name, create_time)
VALUES (@r6, 11, 35.00, 0.80, 28.00, 7.00, 0.00, 7.00, 'medical',
        CONCAT('YB-T', DATE_FORMAT(NOW(), '%Y%m%d'), '-001'), '窗口收费员-小周', NOW() - INTERVAL 90 MINUTE),
       (@r9, 24, 50.00, 0.60, 30.00, 20.00, 0.00, 20.00, 'medical',
        CONCAT('YB-T', DATE_FORMAT(NOW(), '%Y%m%d'), '-002'), '窗口收费员-小周', NOW() - INTERVAL 120 MINUTE),
       (@r15, 3, 25.00, 0.80, 20.00, 5.00, 0.00, 5.00, 'medical',
        CONCAT('YB-T', DATE_FORMAT(NOW() - INTERVAL 1 DAY, '%Y%m%d'), '-001'), '窗口收费员-小周',
        @today - INTERVAL 1 DAY + INTERVAL 14 HOUR + INTERVAL 40 MINUTE);

-- 医保平台交易流水（已结算）
INSERT INTO insurance_trade (reg_id, pre_settle_no, settle_no, visit_no, psn_no, status,
                             person_type, region, total_fee, deductible, fund_pay, account_pay,
                             cash_pay, expire_time, create_time, settle_time)
VALUES (@r6,
        CONCAT('PRE', DATE_FORMAT(NOW(), '%Y%m%d%H%i%s'), '01'),
        CONCAT('YB-T', DATE_FORMAT(NOW(), '%Y%m%d'), '-001'),
        CONCAT('VISIT', DATE_FORMAT(NOW(), '%Y%m%d'), '001'), 'PSN0006', 'SETTLED',
        'employee', '北京市丰台区', 35.00, 0.00, 28.00, 0.00, 7.00,
        NOW() + INTERVAL 30 MINUTE, NOW() - INTERVAL 95 MINUTE, NOW() - INTERVAL 90 MINUTE);
SET @t6 = LAST_INSERT_ID();

INSERT INTO insurance_trade (reg_id, pre_settle_no, settle_no, visit_no, psn_no, status,
                             person_type, region, total_fee, deductible, fund_pay, account_pay,
                             cash_pay, expire_time, create_time, settle_time)
VALUES (@r9,
        CONCAT('PRE', DATE_FORMAT(NOW(), '%Y%m%d%H%i%s'), '02'),
        CONCAT('YB-T', DATE_FORMAT(NOW(), '%Y%m%d'), '-002'),
        CONCAT('VISIT', DATE_FORMAT(NOW(), '%Y%m%d'), '002'), 'PSN0009', 'SETTLED',
        'resident', '北京市昌平区', 50.00, 0.00, 30.00, 0.00, 20.00,
        NOW() + INTERVAL 30 MINUTE, NOW() - INTERVAL 125 MINUTE, NOW() - INTERVAL 120 MINUTE);
SET @t9 = LAST_INSERT_ID();

INSERT INTO insurance_trade (reg_id, pre_settle_no, settle_no, visit_no, psn_no, status,
                             person_type, region, total_fee, deductible, fund_pay, account_pay,
                             cash_pay, expire_time, create_time, settle_time)
VALUES (@r15,
        CONCAT('PRE', DATE_FORMAT(NOW() - INTERVAL 1 DAY, '%Y%m%d%H%i%s'), '01'),
        CONCAT('YB-T', DATE_FORMAT(NOW() - INTERVAL 1 DAY, '%Y%m%d'), '-001'),
        CONCAT('VISIT', DATE_FORMAT(NOW() - INTERVAL 1 DAY, '%Y%m%d'), '001'), 'PSN0003', 'SETTLED',
        'employee', '北京市西城区', 25.00, 0.00, 20.00, 0.00, 5.00,
        @today - INTERVAL 1 DAY + INTERVAL 15 HOUR,
        @today - INTERVAL 1 DAY + INTERVAL 14 HOUR + INTERVAL 30 MINUTE,
        @today - INTERVAL 1 DAY + INTERVAL 14 HOUR + INTERVAL 40 MINUTE);
SET @t15 = LAST_INSERT_ID();

-- 医保费用明细
INSERT INTO settle_detail (trade_id, item_code, item_name, category, unit_price, quantity,
                           total_amount, self_ratio, fund_pay, self_pay)
VALUES (@t6, 'ZL1101', '糖尿病复诊诊疗服务', '乙', 35.00, 1, 35.00, 0.10, 28.00, 7.00),
       (@t9, 'ZL1204', '肩周炎理疗', '乙', 50.00, 1, 50.00, 0.10, 30.00, 20.00),
       (@t15, 'ZL1003', '慢病复诊诊疗服务', '乙', 25.00, 1, 25.00, 0.10, 20.00, 5.00);

-- 财务流水：挂号费（退号记录不计入）
INSERT INTO finance_record (reg_id, pay_type, amount, remark, create_time)
SELECT r.id, r.pay_type, r.reg_fee, '挂号收费', r.create_time FROM register r WHERE r.status <> 3;

-- 退号红冲
INSERT INTO finance_record (reg_id, pay_type, amount, remark, create_time)
VALUES (@r10, 'cash', -15.00, '退号红冲', NOW() - INTERVAL 95 MINUTE);

-- 财务流水：诊疗结算
INSERT INTO finance_record (reg_id, pay_type, amount, remark, create_time) VALUES
(@r3,  'cash',    80.00, '诊疗结算-自费', NOW() - INTERVAL 60 MINUTE),
(@r14, 'cash',    28.00, '诊疗结算-自费', @today - INTERVAL 1 DAY + INTERVAL 9 HOUR + INTERVAL 45 MINUTE),
(@r6,  'medical', 28.00, '诊疗结算-医保基金支付', NOW() - INTERVAL 90 MINUTE),
(@r6,  'cash',     7.00, '诊疗结算-现金自付', NOW() - INTERVAL 90 MINUTE),
(@r9,  'medical', 30.00, '诊疗结算-医保基金支付', NOW() - INTERVAL 120 MINUTE),
(@r9,  'cash',    20.00, '诊疗结算-现金自付', NOW() - INTERVAL 120 MINUTE),
(@r15, 'medical', 20.00, '诊疗结算-医保基金支付', @today - INTERVAL 1 DAY + INTERVAL 14 HOUR + INTERVAL 40 MINUTE),
(@r15, 'cash',     5.00, '诊疗结算-现金自付', @today - INTERVAL 1 DAY + INTERVAL 14 HOUR + INTERVAL 40 MINUTE);

-- 号源余量按实际挂号同步
UPDATE schedule s
LEFT JOIN (SELECT schedule_id, COUNT(*) AS cnt FROM register WHERE status <> 3 GROUP BY schedule_id) x
       ON x.schedule_id = s.id
SET s.remain_num = s.total_num - COALESCE(x.cnt, 0);

-- 历史对账记录（昨日，账实一致）
INSERT INTO recon_record (recon_date, trade_count, trade_amount, fund_amount,
                          account_amount, cash_amount, status, message, operator_name)
VALUES (@today - INTERVAL 1 DAY, 1, 25.00, 20.00, 0.00, 5.00, '平',
        '平台交易 1 笔，与本地结算一致', '系统管理员');

SELECT '数据库 clinic 初始化完成' AS msg;
