package com.tianji.common.autoconfigure.idempotent;

import com.tianji.common.autoconfigure.idempotent.annotations.Idempotent;
import com.tianji.common.utils.AspectUtils;
import com.tianji.common.utils.StringUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;

import java.lang.reflect.Method;

/**
 * {@code @Idempotent} 注解切面
 *
 * <p>职责：解析 SpEL 幂等键，获取目标方法返回值类型，委托 {@link IdempotentHelper} 完成
 * DB/REDIS 双模式幂等判定与业务分发。
 *
 * <p>使用约束：目标方法须为 public 且由 Spring 代理调用（外部 Service 调用 / MQ 消费代理），
 * 同类自调用或 private 方法不生效。
 */
@Aspect
public class IdempotentAspect {

    private final IdempotentHelper idempotentHelper;

    public IdempotentAspect(IdempotentHelper idempotentHelper) {
        this.idempotentHelper = idempotentHelper;
    }

    @Around("@annotation(annotation)")
    public Object handleIdempotent(ProceedingJoinPoint pjp, Idempotent annotation) throws Throwable {
        // 1. 解析幂等键（支持 #{param.field} 模板；无占位时按字面量处理）
        Method method = AspectUtils.getMethod(pjp);
        String key = AspectUtils.parse(annotation.key(), method, pjp.getArgs());
        if (StringUtils.isBlank(key)) {
            if (annotation.key().contains("#{")) {
                return pjp.proceed();
            }
            key = annotation.key();
        }
        // 2. 目标方法返回值类型，RETURN 语义反序列化结果快照所需
        Class<?> returnType = ((MethodSignature) pjp.getSignature()).getMethod().getReturnType();
        // 3. 委托门面执行双模式幂等
        return idempotentHelper.execute(annotation, key, returnType, pjp::proceed);
    }
}