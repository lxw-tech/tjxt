 -- Step 5 领券防重唯一索引（执行一次）
-- 目的：user_coupon 同一 (user_id, coupon_id) 只允许一条，与 userLimit=1 语义对齐，做并发跨链路的最终兜底。
--
-- 注意：
-- 1. 先执行「核对&清理」语句，确认无重复数据后再执行「加索引」语句；
-- 2. 若已存在重复数据，先合并去重（保留最早一条），再执行加索引语句；
-- 3. MySQL 不支持 `ADD INDEX IF NOT EXISTS`，本脚本仅执行一次，重复执行会报常见 duplicate 索引错误，可忽略。

-- ============ 1. 核对：查询存量重复（应返回 0 行） ============
SELECT user_id, coupon_id, COUNT(*) AS cnt
FROM user_coupon
GROUP BY user_id, coupon_id
HAVING cnt > 1;

-- ============ 2. 加唯一索引（确认无重复后执行） ============
ALTER TABLE `user_coupon` ADD UNIQUE KEY `uk_user_id_coupon_id` (`user_id`, `coupon_id`);