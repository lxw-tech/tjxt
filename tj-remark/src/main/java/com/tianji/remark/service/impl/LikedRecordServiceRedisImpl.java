package com.tianji.remark.service.impl;

import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.api.dto.remark.LikeTimesDTO;
import com.tianji.common.autoconfigure.mq.RabbitMqHelper;
import com.tianji.common.utils.BeanUtils;
import com.tianji.common.utils.StringUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.remark.constants.RedisConstants;
import com.tianji.remark.domain.dto.LikeRecordFormDTO;
import com.tianji.remark.domain.po.LikedRecord;
import com.tianji.remark.mapper.LikedRecordMapper;
import com.tianji.remark.service.ILikedRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.StringRedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.tianji.common.constants.MqConstants.Exchange.LIKE_RECORD_EXCHANGE;
import static com.tianji.common.constants.MqConstants.Key.LIKED_TIMES_KEY_TEMPLATE;
import static com.tianji.remark.constants.RedisConstants.LIKES_BIZ_KEY_TEMPLATE;
import static com.tianji.remark.constants.RedisConstants.LIKES_TIMES_KEY_PREFIX;

/**
 * <p>
 * 点赞记录表 服务实现类
 * </p>
 *
 * @author author
 * @since 2026-10-23
 */
@Service
@RequiredArgsConstructor
public class LikedRecordServiceRedisImpl extends ServiceImpl<LikedRecordMapper, LikedRecord> implements ILikedRecordService {

    private final RabbitMqHelper mqHelper;
    private final StringRedisTemplate redisTemplate;
    @Override
    public void addLikeRecord(LikeRecordFormDTO likeRecordFormDTO) {

        boolean success =likeRecordFormDTO.getLiked() ? like(likeRecordFormDTO) : unlike(likeRecordFormDTO);
        if(!success){
            return;
        }
        //统计点赞总数
        String key = StringUtils.format(LIKES_BIZ_KEY_TEMPLATE, likeRecordFormDTO.getBizType(), likeRecordFormDTO.getBizId());
        Long likeTimes  = redisTemplate.opsForSet().size(key);
        if(likeTimes == null){
            return;
        }
        //缓存点赞总数到Redis
        String key1 = LIKES_TIMES_KEY_PREFIX + likeRecordFormDTO.getBizType();
        redisTemplate.opsForZSet().add(key1, String.valueOf(likeRecordFormDTO.getBizId()),likeTimes);
    }

    @Override
    public Set<Long> isBizLiked(String bizType, List<Long> bizIds) {
        Long userId = UserContext.getUser();
        List<Object> objects = redisTemplate.executePipelined((RedisCallback<Object>) connection -> {
            StringRedisConnection src = (StringRedisConnection) connection;
            for (Long bizId : bizIds) {
                src.sIsMember(StringUtils.format(LIKES_BIZ_KEY_TEMPLATE, bizType, bizId), String.valueOf(userId));
            }
            return null;
        });

        return IntStream.range(0, objects.size())
                .filter(i -> (boolean) objects.get(i))
                .mapToObj(bizIds::get)
                .collect(Collectors.toSet());
    }

    @Override
    public void readLikedTimesAndSendMessage(String bizType, int maxBizSize) {
        //读取并移除Redis中缓存的点赞总数
        String key =RedisConstants.LIKES_TIMES_KEY_PREFIX + bizType;
        Set<ZSetOperations.TypedTuple<String>> tuples = redisTemplate.opsForZSet().popMin(key, maxBizSize);
        if(CollectionUtils.isEmpty(tuples)){
            return;
        }
        //数据转换
        List<LikeTimesDTO> list = new ArrayList<>(tuples.size());
        for (ZSetOperations.TypedTuple<String> tuple : tuples) {
            String bizId = tuple.getValue();
            Double likeTimes = tuple.getScore();
            if(bizId == null || likeTimes == null){
                continue;
            }
            list.add(LikeTimesDTO.of(Long.valueOf(bizId),likeTimes.intValue()));
        }
        //发送MQ消息
        mqHelper.send(
                LIKE_RECORD_EXCHANGE,
                StringUtils.format(LIKED_TIMES_KEY_TEMPLATE ,bizType),
                list);
    }



    private boolean unlike(LikeRecordFormDTO likeRecordFormDTO) {
        Long userId = UserContext.getUser();
        //获取key
        String key = StringUtils.format(LIKES_BIZ_KEY_TEMPLATE, likeRecordFormDTO.getBizType(), likeRecordFormDTO.getBizId());
        //执行SREM命令
        Long result = redisTemplate.opsForSet().remove(key, userId.toString());
        return result != null && result > 0;
    }

    private boolean like(LikeRecordFormDTO likeRecordFormDTO) {
        Long userId = UserContext.getUser();
        //获取key
        String key = StringUtils.format(LIKES_BIZ_KEY_TEMPLATE, likeRecordFormDTO.getBizType(), likeRecordFormDTO.getBizId());
        //执行SADD命令
        Long result = redisTemplate.opsForSet().add(key, userId.toString());
        return result != null && result > 0;
    }
}