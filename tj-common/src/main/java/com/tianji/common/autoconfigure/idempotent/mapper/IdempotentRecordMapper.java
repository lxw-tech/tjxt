package com.tianji.common.autoconfigure.idempotent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tianji.common.autoconfigure.idempotent.po.IdempotentRecord;

/**
 * 幂等记录 Mapper
 *
 * <p>写入依赖表唯一索引 {@code uk_biz_type_biz_id} 兜底并发：
 * 首次插入成功，重复插入抛 {@link org.springframework.dao.DuplicateKeyException}，
 * 由切面捕获后按 RETURN/FAIL 语义处理。
 */
public interface IdempotentRecordMapper extends BaseMapper<IdempotentRecord> {
}