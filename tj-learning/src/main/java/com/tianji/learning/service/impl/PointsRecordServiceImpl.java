package com.tianji.learning.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tianji.api.client.user.UserClient;
import com.tianji.api.dto.user.UserDTO;
import com.tianji.common.utils.*;
import com.tianji.learning.constant.RedisConstants;
import com.tianji.learning.domain.po.PointsBoard;
import com.tianji.learning.domain.po.PointsRecord;
import com.tianji.learning.domain.query.PointsBoardQuery;
import com.tianji.learning.domain.vo.PointsBoardItemVO;
import com.tianji.learning.domain.vo.PointsBoardVO;
import com.tianji.learning.domain.vo.PointsStatisticsVO;
import com.tianji.learning.enums.PointsRecordType;
import com.tianji.learning.mapper.PointsBoardMapper;
import com.tianji.learning.mapper.PointsRecordMapper;
import com.tianji.learning.service.IPointsRecordService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.core.BoundZSetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import javax.validation.constraints.Min;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 学习积分记录，每个月底清零 服务实现类
 * </p>
 *
 * @author author
 * @since 2026-10-23
 */
@Service
@RequiredArgsConstructor
public class PointsRecordServiceImpl extends ServiceImpl<PointsRecordMapper, PointsRecord> implements IPointsRecordService {
    
    private final StringRedisTemplate redisTemplate;


    @Override
    public void addPointsRecord(Long userId, int points, PointsRecordType type) {
        LocalDateTime now = LocalDateTime.now();
        int maxPoints = type.getMaxPoints();
        int realPoints =points;
        if(maxPoints>0){

            LocalDateTime start = DateUtils.getDayStartTime(now);
            LocalDateTime end = DateUtils.getDayEndTime(now);

            int currentPoints = queryUserPointsByTypeAndDate(userId,type,start,end);
            if(currentPoints >= maxPoints){
                return;
            }

            if(currentPoints + points > maxPoints){
                realPoints =maxPoints - currentPoints;
            }
        }
        PointsRecord record = new PointsRecord();
        record.setUserId(userId);
        record.setPoints(realPoints);
        record.setType(type);
        save(record);

        //累计积分数据到Redis的zset中
        String key = RedisConstants.POINTS_RECORD_KEY_PREFIX + now.format(DateUtils.POINTS_BOARD_SUFFIX_FORMATTER);
        redisTemplate.opsForZSet().incrementScore(key,userId.toString(),realPoints);
    }

    @Override
    public Integer queryUserPointsByTypeAndDate(
            Long userId, PointsRecordType type, LocalDateTime start, LocalDateTime end) {
        QueryWrapper<PointsRecord> wrapper = new QueryWrapper<>();
        wrapper.lambda()
                .eq(PointsRecord::getUserId,userId)
                .eq(type != null,PointsRecord::getType,type)
                .between(start!= null && end != null,PointsRecord::getCreateTime,start,end);
        Integer points = getBaseMapper().queryUserPointsByTypeAndDate(wrapper);
        //判断并返回
        return points == null ? 0 : points;
    }


    @Override
    public List<PointsStatisticsVO> queryMyPointsToday() {
        Long userId = UserContext.getUser();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = DateUtils.getDayStartTime(now);
        LocalDateTime end = DateUtils.getDayEndTime(now);

        //构建查询条件
        QueryWrapper<PointsRecord> wrapper = new QueryWrapper<>();
        wrapper.lambda()
                .eq(PointsRecord::getUserId,userId)
                .between(true,PointsRecord::getCreateTime,start,end);

        List<PointsRecord> list = getBaseMapper().queryUserPointsByDate(wrapper);

        if(CollUtils.isEmpty(list)){
            return CollUtils.emptyList();
        }

        List<PointsStatisticsVO> vos = new ArrayList<>();

        for (PointsRecord p : list) {
            PointsStatisticsVO vo = new PointsStatisticsVO();
            vo.setType(p.getType().getDesc());
            vo.setMaxPoints(p.getType().getMaxPoints());
            vo.setPoints(p.getPoints());
            vos.add(vo);
        }
        return vos;
    }
}