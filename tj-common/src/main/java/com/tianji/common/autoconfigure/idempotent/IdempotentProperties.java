package com.tianji.common.autoconfigure.idempotent;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 幂等组件全局配置
 *
 * <p>配置前缀：{@code tj.idempotent}
 */
@Data
@ConfigurationProperties(prefix = "tj.idempotent")
public class IdempotentProperties {

    /**
     * Redis 模式默认 TTL（秒），{@code expire <= 0} 时生效
     */
    private long defaultExpire = 30L;

    /**
     * Redis 占位键前缀
     */
    private String keyPrefix = "idem:";

    /**
     * 结果缓存 key 后缀（Redis RETURN 语义）
     */
    private String resultKeySuffix = ":result";

    /**
     * 叠加分布式锁时的等待时间（秒），默认 1 秒
     */
    private long lockWaitTime = 1L;
}