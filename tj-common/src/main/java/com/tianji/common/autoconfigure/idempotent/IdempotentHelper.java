package com.tianji.common.autoconfigure.idempotent;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tianji.common.autoconfigure.idempotent.annotations.Idempotent;
import com.tianji.common.autoconfigure.idempotent.enums.IdempotentStrategy;
import com.tianji.common.autoconfigure.idempotent.enums.IdempotentType;
import com.tianji.common.autoconfigure.idempotent.mapper.IdempotentRecordMapper;
import com.tianji.common.autoconfigure.idempotent.po.IdempotentRecord;
import com.tianji.common.exceptions.BadRequestException;
import com.tianji.common.utils.JsonUtils;
import com.tianji.common.utils.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.TimeUnit;

/**
 * 幂等控制门面
 *
 * <p>对外提供 {@link #execute(Idempotent, String, Class, IdempotentExecutor)}（注解场景）与
 * {@link #execute(IdempotentType, String, String, long, IdempotentStrategy, String, boolean, Class, IdempotentExecutor)}
 * （编程式场景，如 MQ 消费基类）两个入口。
 *
 * <p>载体按需注入（{@link ObjectProvider}），服务缺少对应依赖时仅在真正使用时才报错，不影响启动。
 */
@Slf4j
public class IdempotentHelper {

    private static final String PLACEHOLDER_VALUE = "1";

    private final IdempotentProperties properties;
    private final ObjectProvider<TransactionTemplate> transactionTemplateProvider;
    private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;
    private final ObjectProvider<RedissonClient> redissonClientProvider;
    private final ObjectProvider<IdempotentRecordMapper> mapperProvider;

    public IdempotentHelper(IdempotentProperties properties,
                            ObjectProvider<TransactionTemplate> transactionTemplateProvider,
                            ObjectProvider<StringRedisTemplate> redisTemplateProvider,
                            ObjectProvider<RedissonClient> redissonClientProvider,
                            ObjectProvider<IdempotentRecordMapper> mapperProvider) {
        this.properties = properties;
        this.transactionTemplateProvider = transactionTemplateProvider;
        this.redisTemplateProvider = redisTemplateProvider;
        this.redissonClientProvider = redissonClientProvider;
        this.mapperProvider = mapperProvider;
    }

    /**
     * 注解场景入口（由 {@link IdempotentAspect} 调用）
     *
     * @param annotation  幂等注解属性
     * @param key         SpEL 解析后的幂等键
     * @param returnType  目标方法返回值类型，RETURN 语义反序列化结果快照时使用，可为 null
     * @param executor    目标业务方法
     */
    public Object execute(Idempotent annotation, String key, Class<?> returnType, IdempotentExecutor executor) throws Throwable {
        return execute(annotation.type(), annotation.bizType(), key, annotation.expire(), annotation.onDuplicate(),
                annotation.failMessage(), annotation.lock(), returnType, executor);
    }

    /**
     * 编程式入口（供非注解场景手动调用，如 MQ 消费基类、网关拦截器）
     *
     * @param type        幂等载体
     * @param bizType     幂等记录 biz_type，使用 {@link com.tianji.common.autoconfigure.idempotent.constant.IdempotentConstants} 常量
     * @param key         幂等键
     * @param expire      Redis 模式 TTL（秒），<=0 使用全局默认
     * @param strategy    重复语义
     * @param failMessage FAIL 模式异常文案
     * @param lock        是否先叠加分布式锁
     * @param returnType  目标方法返回值类型，可为 null
     * @param executor    目标业务方法
     */
    public Object execute(IdempotentType type, String bizType, String key, long expire,
                          IdempotentStrategy strategy, String failMessage, boolean lock,
                          Class<?> returnType, IdempotentExecutor executor) throws Throwable {
        if (StringUtils.isBlank(bizType)) {
            throw new IllegalArgumentException("幂等 bizType 不能为空");
        }
        if (StringUtils.isBlank(key)) {
            throw new IllegalArgumentException("幂等 key 为空，请检查 @Idempotent 的 SpEL 表达式是否解析出键");
        }
        final String bizId = key.trim();
        IdempotentExecutor inner = () -> {
            switch (type) {
                case DB:
                    return executeWithDb(bizType, bizId, strategy, failMessage, returnType, executor);
                case REDIS:
                    return executeWithRedis(bizId, expire, strategy, failMessage, returnType, executor);
                default:
                    throw new IllegalArgumentException("不支持的幂等载体：" + type);
            }
        };
        if (lock) {
            // 锁先于载体获取，避免并发同时进入业务方法
            return executeWithLock(buildLockKey(bizId), strategy, failMessage, returnType, inner);
        }
        return inner.execute();
    }

    // ==================== 载体实现 ====================

    /**
     * DB 模式：幂等 INSERT 与业务方法处于同一事务（TransactionTemplate），
     * 撞唯一索引 {@code uk_biz_type_biz_id} 说明重复，按语义处理。
     */
    private Object executeWithDb(String bizType, String bizId, IdempotentStrategy strategy,
                                 String failMessage, Class<?> returnType, IdempotentExecutor executor) throws Throwable {
        TransactionTemplate transactionTemplate = transactionTemplateProvider.getIfAvailable();
        IdempotentRecordMapper mapper = mapperProvider.getIfAvailable();
        if (transactionTemplate == null || mapper == null) {
            throw new IllegalStateException("DB 幂等载体不可用：缺少 TransactionTemplate 或 IdempotentRecordMapper，"
                    + "请确认服务已引入 Spring 事务与 MyBatis-Plus 并注册幂等 Mapper");
        }
        try {
            return transactionTemplate.execute(new TransactionCallback<Object>() {
                @Override
                public Object doInTransaction(TransactionStatus status) {
                    try {
                        IdempotentRecord record = new IdempotentRecord();
                        record.setBizType(bizType);
                        record.setBizId(bizId);
                        // 首次插入；并发下撞唯一约束抛 DuplicateKeyException
                        mapper.insert(record);
                    } catch (DuplicateKeyException e) {
                        // 已有记录：说明本键已处理过，走重复语义
                        return handleDbDuplicate(mapper, bizType, bizId, strategy, failMessage, returnType);
                    }
                    Object businessResult;
                    try {
                        businessResult = executor.execute();
                    } catch (Throwable t) {
                        // 业务异常整体回滚，插入记录一并回滚，下次重试可重新插入
                        if (t instanceof RuntimeException) {
                            throw (RuntimeException) t;
                        }
                        status.setRollbackOnly();
                        throw new WrappedThrowable(t);
                    }
                    // 同事务写结果快照，重复请求可直接返回
                    if (businessResult != null) {
                        IdempotentRecord update = new IdempotentRecord();
                        update.setResult(JsonUtils.toJsonStr(businessResult));
                        mapper.update(update, Wrappers.<IdempotentRecord>lambdaUpdate()
                                .eq(IdempotentRecord::getBizType, bizType)
                                .eq(IdempotentRecord::getBizId, bizId));
                    }
                    return businessResult;
                }
            });
        } catch (WrappedThrowable e) {
            throw e.getCause();
        }
    }

    /**
     * Redis 模式：SET key NX EX 占位，占位成功执行方法并快照结果，失败走重复语义；
     * 业务抛出异常时释放占位键允许重试，成功则依赖 TTL 自然过期兜底。
     */
    private Object executeWithRedis(String bizId, long expire, IdempotentStrategy strategy,
                                    String failMessage, Class<?> returnType, IdempotentExecutor executor) throws Throwable {
        StringRedisTemplate redis = redisTemplateProvider.getIfAvailable();
        if (redis == null) {
            throw new IllegalStateException("Redis 幂等载体不可用：缺少 StringRedisTemplate，"
                    + "请确认服务已引入 spring-boot-starter-data-redis");
        }
        long ttl = expire > 0 ? expire : properties.getDefaultExpire();
        String key = properties.getKeyPrefix() + bizId;
        Boolean success = redis.opsForValue().setIfAbsent(key, PLACEHOLDER_VALUE, ttl, TimeUnit.SECONDS);
        if (success == null || !success) {
            return handleRedisDuplicate(redis, key, strategy, failMessage, returnType);
        }
        try {
            Object result = executor.execute();
            if (result != null) {
                redis.opsForValue().set(key + properties.getResultKeySuffix(),
                        JsonUtils.toJsonStr(result), ttl, TimeUnit.SECONDS);
            }
            return result;
        } catch (Throwable t) {
            // 业务失败释放占位键，允许重试
            redis.delete(key);
            throw t;
        }
    }

    /**
     * 叠加分布式锁：获取不到锁说明同键请求正在处理，直接走重复语义。
     */
    private Object executeWithLock(String lockKey, IdempotentStrategy strategy, String failMessage,
                                   Class<?> returnType, IdempotentExecutor executor) throws Throwable {
        RedissonClient redisson = redissonClientProvider.getIfAvailable();
        if (redisson == null) {
            throw new IllegalStateException("启用 lock 时缺少 RedissonClient");
        }
        RLock lock = redisson.getLock(lockKey);
        boolean locked;
        try {
            locked = lock.tryLock(properties.getLockWaitTime(), TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw e;
        }
        if (!locked) {
            return handleConcurrentDuplicate(strategy, failMessage, returnType);
        }
        try {
            return executor.execute();
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    // ==================== 重复处理 ====================

    /**
     * DB 重复：FAIL 抛异常；RETURN 查结果快照反序列化返回（无快照返回 null）。
     * 此方法在事务内执行，仅查询无写操作。
     */
    private Object handleDbDuplicate(IdempotentRecordMapper mapper, String bizType, String bizId,
                                     IdempotentStrategy strategy, String failMessage, Class<?> returnType) {
        if (strategy == IdempotentStrategy.FAIL) {
            throw new BadRequestException(resolveFailMessage(failMessage));
        }
        IdempotentRecord record = mapper.selectOne(Wrappers.<IdempotentRecord>lambdaQuery()
                .eq(IdempotentRecord::getBizType, bizType)
                .eq(IdempotentRecord::getBizId, bizId)
                .last("limit 1"));
        if (record == null || StringUtils.isBlank(record.getResult())) {
            return null;
        }
        return deserializeResult(record.getResult(), returnType);
    }

    /**
     * Redis 重复：FAIL 抛异常；RETURN 读结果缓存，无缓存（首次请求仍在执行）返回 null。
     */
    private Object handleRedisDuplicate(StringRedisTemplate redis, String key, IdempotentStrategy strategy,
                                        String failMessage, Class<?> returnType) {
        if (strategy == IdempotentStrategy.FAIL) {
            throw new BadRequestException(resolveFailMessage(failMessage));
        }
        String resultJson = redis.opsForValue().get(key + properties.getResultKeySuffix());
        if (StringUtils.isBlank(resultJson)) {
            return null;
        }
        return deserializeResult(resultJson, returnType);
    }

    /**
     * 锁抢占失败：并发下同键请求正在处理，直接走重复语义。
     */
    private Object handleConcurrentDuplicate(IdempotentStrategy strategy, String failMessage, Class<?> returnType) {
        if (strategy == IdempotentStrategy.FAIL) {
            throw new BadRequestException(resolveFailMessage(failMessage));
        }
        return null;
    }

    // ==================== 工具 ====================

    /**
     * 结果快照反序列化
     */
    private Object deserializeResult(String json, Class<?> type) {
        if (StringUtils.isBlank(json)) {
            return null;
        }
        if (type == null || type == void.class || type == Void.class) {
            return JsonUtils.parseObj(json);
        }
        if (type == String.class) {
            return json;
        }
        return JsonUtils.toBean(json, type);
    }

    private String resolveFailMessage(String failMessage) {
        return StringUtils.isBlank(failMessage) ? "请勿重复提交" : failMessage;
    }

    private String buildLockKey(String bizId) {
        return properties.getKeyPrefix() + "lock:" + bizId;
    }

    /**
     * 包装业务方法抛出的受检异常，使其能安全穿过 TransactionTemplate 并保持回滚
     */
    private static class WrappedThrowable extends RuntimeException {
        WrappedThrowable(Throwable cause) {
            super(cause);
        }
    }
}