-- 通用幂等记录表（各服务库各建一张）
-- 与 Step 0 已在 tj_pay / tj_trade / tj_promotion 执行的 DDL 保持一致，IF NOT EXISTS 可重复执行。
CREATE TABLE IF NOT EXISTS `idempotent_record` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT,
  `biz_type`    VARCHAR(40) NOT NULL COMMENT '业务类型，如 mq.consume',
  `biz_id`      VARCHAR(64) NOT NULL COMMENT '幂等键（去前缀也可只存标识），与 biz_type 构成唯一',
  `result`      TEXT        NULL COMMENT '首次执行结果快照（JSON），重复时原样返回',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '首次处理时间',
  `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_biz_type_biz_id` (`biz_type`, `biz_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通用幂等记录表';