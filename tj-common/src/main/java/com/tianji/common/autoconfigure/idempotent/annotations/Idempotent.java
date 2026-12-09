package com.tianji.common.autoconfigure.idempotent.annotations;

import com.tianji.common.autoconfigure.idempotent.enums.IdempotentStrategy;
import com.tianji.common.autoconfigure.idempotent.enums.IdempotentType;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 幂等控制注解
 *
 * <p>通过 AOP 在方法执行前完成幂等判定：
 * <ul>
 *     <li>DB 模式：INSERT 幂等记录，撞唯一约束说明重复</li>
 *     <li>Redis 模式：SET key NX EX 占位，占位失败说明重复</li>
 * </ul>
 * 重复后按 {@link IdempotentStrategy} 返回结果快照或抛异常。
 *
 * <p>使用约束：
 * <ul>
 *     <li>标注在 public 方法上，且需由 Spring 代理调用（外部 Service 调用），自调用不生效</li>
 *     <li>DB 模式下幂等 INSERT 与业务方法需处于同一事务，AOP 应保证切面在 {@code @Transactional} 内执行</li>
 * </ul>
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Idempotent {

    /**
     * 载体类型，默认 Redis
     */
    IdempotentType type() default IdempotentType.REDIS;

    /**
     * 幂等记录的业务类型，对应幂等表 biz_type 字段，使用 tj-common 常量
     */
    String bizType();

    /**
     * 幂等键模板，支持 {@code #{参数名.字段}} 占位 SpEL，从方法参数解析，
     * 如 {@code "order:#{dto.orderNo}"}、{@code "mq:consume:#{msg.msgId}"}；
     * 无 {@code #{}} 占位时按字面量处理。
     */
    String key();

    /**
     * Redis 模式下的 TTL（秒），-1 表示使用全局默认（{@code tj.idempotent.default-expire}）
     */
    long expire() default -1;

    /**
     * 重复时的语义，默认返回首次结果快照
     */
    IdempotentStrategy onDuplicate() default IdempotentStrategy.RETURN;

    /**
     * FAIL 模式下的异常提示文案
     */
    String failMessage() default "请勿重复提交";

    /**
     * 是否先叠加分布式锁（复用 Redisson {@code RLock}），避免并发同时进入业务方法
     */
    boolean lock() default false;
}