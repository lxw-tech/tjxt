package com.tianji.promotion.utils;

import com.tianji.common.exceptions.BizIllegalException;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.redisson.Redisson;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

@Component
@Aspect
@RequiredArgsConstructor
public class MyLockAspect implements Ordered {

    private final RedissonClient redissonClient;

    private final MyLockFactory myLockFactory;

    @Around("@annotation(myLock)")
    public Object tryLock(ProceedingJoinPoint pjp,MyLock myLock) throws Throwable {
        //创建锁对象
        RLock lock = myLockFactory.getLock(myLock.lockType(),myLock.name());
        //尝试获取锁
        boolean isLock = myLock.lockStrategy().tryLock(lock,myLock);
        //判断是否成功
        if(!isLock){
            //失败
            return null;
        }
        try{
            return pjp.proceed();
        }finally {
            lock.unlock();
        }
    }

    @Override
    public int getOrder() {
        return 0;
    }
}
