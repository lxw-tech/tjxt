package com.tianji.common.autoconfigure.idempotent.enums;

/**
 * 重复时的语义
 */
public enum IdempotentStrategy {

    /**
     * 重复时不报错，返回首次执行的结果快照（需要载体支持结果存储）
     */
    RETURN,

    /**
     * 重复时直接抛异常提示，由调用方统一转义为业务错误
     */
    FAIL
}