-- =========================================================
-- 门诊挂号系统 增量升级脚本 v3
-- 新增排班周期规则：管理员按周规则自动生成医生未来排班
-- 执行方式：mysql -uroot -p clinic -e "SOURCE sql/upgrade_v3.sql"
-- =========================================================
USE clinic;

CREATE TABLE IF NOT EXISTS schedule_rule (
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

SELECT '增量升级 v3 完成' AS msg;
