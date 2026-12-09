package com.tianji.common.autoconfigure.idempotent;

/**
 * 幂等保护的目标业务执行器
 */
@FunctionalInterface
public interface IdempotentExecutor {

    /**
     * 执行业务方法主体
     */
    Object execute() throws Throwable;
}