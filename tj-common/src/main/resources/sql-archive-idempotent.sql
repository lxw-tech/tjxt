-- 幂等记录表清理策略（各服务库各执行一份）
-- 目标：归档超过保留期的 idempotent_record 旧记录，防止业务量增长导致表膨胀与失效。
-- 保留期约定：
--   普通业务（下单/领券/mq.consume 等）：30 天
--   支付回调相关场景（如 pay.notify 需支撑长期对账重查）：90 天
-- 用法：
--   1) 在幂等表所在库执行本脚本（幂等，可重复执行）
--   2) 手工只跑一次：
--        CALL archive_idempotent_records(30);   -- 普通库
--        CALL archive_idempotent_records(90);   -- 支付回调库（如 tj_pay）
--   3) 定时调用（任选其一）：
--        a) xxl-job：新增通用任务，调度表达式每天 03:00，执行脚本中 CALL 语句
--        b) MySQL Event：见文末注释事件示例
--   归档 = 先 INSERT..SELECT 复制到归档表，再 DELETE；同事务，失败整体回滚。
--   归档表不建唯一键（记录已不可变），数据只增不改。

-- 1. 归档表（与 idempotent_record 同构，去唯一索引）
CREATE TABLE IF NOT EXISTS `idempotent_record_archive` (
  `id`          BIGINT      NOT NULL,
  `biz_type`    VARCHAR(40) NOT NULL COMMENT '业务类型，如 mq.consume',
  `biz_id`      VARCHAR(64) NOT NULL COMMENT '幂等键',
  `result`      TEXT        NULL COMMENT '首次执行结果快照（JSON）',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '首次处理时间',
  `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_archive_biz_retention` (`biz_type`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='幂等记录归档表（无唯一约束，只增不改）';

-- 2. 归档存储过程（事务内完成复制 + 删除）
DELIMITER $$
DROP PROCEDURE IF EXISTS `archive_idempotent_records`$$
CREATE PROCEDURE `archive_idempotent_records`(IN p_retention_days INT)
BEGIN
    DECLARE p_cutoff DATETIME;
    IF p_retention_days IS NULL OR p_retention_days <= 0 THEN
        SET p_retention_days = 30;
    END IF;
    SET p_cutoff = DATE_SUB(NOW(), INTERVAL p_retention_days DAY);

    START TRANSACTION;
    -- 2.1 复制到期记录到归档表
    INSERT INTO `idempotent_record_archive`
        (`id`, `biz_type`, `biz_id`, `result`, `create_time`, `update_time`)
    SELECT `id`, `biz_type`, `biz_id`, `result`, `create_time`, `update_time`
    FROM `idempotent_record`
    WHERE `create_time` < p_cutoff;
    -- 2.2 删除原表到期记录
    DELETE FROM `idempotent_record`
    WHERE `create_time` < p_cutoff;
    COMMIT;
END$$
DELIMITER ;

-- 3. 调用示例（按库选用保留期）
-- CALL archive_idempotent_records(30);
-- CALL archive_idempotent_records(90);

-- 4. 可选：MySQL Event 定时调度（每天 03:00 归档 30 天前数据）
-- CREATE EVENT IF NOT EXISTS `ev_archive_idempotent_daily`
--   ON SCHEDULE EVERY 1 DAY STARTS TIMESTAMP(CURRENT_DATE, '03:00:00')
--   ON COMPLETION PRESERVE
--   COMMENT '每天凌晨归档幂等表到期数据'
--   DO CALL archive_idempotent_records(30);