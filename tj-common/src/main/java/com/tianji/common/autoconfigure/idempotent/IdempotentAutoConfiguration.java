package com.tianji.common.autoconfigure.idempotent;

import com.tianji.common.autoconfigure.idempotent.annotations.Idempotent;
import com.tianji.common.autoconfigure.idempotent.mapper.IdempotentRecordMapper;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.mapper.MapperFactoryBean;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 幂等组件自动装配
 *
 * <p>通过 {@code spring.factories} 注册；Helper 对载体依赖使用
 * {@link ObjectProvider}，服务缺少 Redis/MyBatis 时不强制启动失败。
 */
@Configuration
@ConditionalOnClass(Idempotent.class)
@EnableConfigurationProperties(IdempotentProperties.class)
public class IdempotentAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public IdempotentHelper idempotentHelper(IdempotentProperties properties,
                                             ObjectProvider<TransactionTemplate> transactionTemplateProvider,
                                             ObjectProvider<StringRedisTemplate> redisTemplateProvider,
                                             ObjectProvider<RedissonClient> redissonClientProvider,
                                             ObjectProvider<IdempotentRecordMapper> mapperProvider) {
        return new IdempotentHelper(properties, transactionTemplateProvider, redisTemplateProvider,
                redissonClientProvider, mapperProvider);
    }

    @Bean
    @ConditionalOnMissingBean
    public IdempotentAspect idempotentAspect(IdempotentHelper idempotentHelper) {
        return new IdempotentAspect(idempotentHelper);
    }

    /**
     * DB 载体的 Mapper 注册：各服务的 {@code @MapperScan} 只扫自身包，
     * 幂等表的 Mapper 位于 tj-common，须在此显式注册为 Bean。
     */
    @Configuration
    @ConditionalOnClass(SqlSessionFactory.class)
    static class IdempotentMapperConfiguration {

        @Bean
        @ConditionalOnMissingBean
        public MapperFactoryBean<IdempotentRecordMapper> idempotentRecordMapper(SqlSessionFactory sqlSessionFactory) {
            MapperFactoryBean<IdempotentRecordMapper> factoryBean = new MapperFactoryBean<>(IdempotentRecordMapper.class);
            factoryBean.setSqlSessionFactory(sqlSessionFactory);
            return factoryBean;
        }
    }
}