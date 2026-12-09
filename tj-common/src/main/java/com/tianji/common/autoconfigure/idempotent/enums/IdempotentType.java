package com.tianji.common.autoconfigure.idempotent.enums;

/**
 * 幂等载体类型
 */
public enum IdempotentType {

    /**
     * 数据库幂等表（唯一约束兜底并发，适合强一致、跨请求长时间场景，如 MQ 消费）
     */
    DB,

    /**
     * Redis 占位（SETNX + TTL，适合短时间窗口的接口防重，如前端重复提交）
     */
    REDIS
}