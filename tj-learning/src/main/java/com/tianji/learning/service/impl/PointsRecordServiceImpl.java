package com.tianji.learning.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tianji.common.utils.DateUtils;
import com.tianji.learning.domain.po.PointsRecord;
import com.tianji.learning.enums.PointsRecordType;
import com.tianji.learning.mapper.PointsRecordMapper;
import com.tianji.learning.service.IPointsRecordService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * <p>
 * 学习积分记录，每个月底清零 服务实现类
 * </p>
 *
 * @author author
 * @since 2026-10-23
 */
@Service
public class PointsRecordServiceImpl extends ServiceImpl<PointsRecordMapper, PointsRecord> implements IPointsRecordService {

    private PointsRecordMapper pointsMapper;
    @Override
    public void addPointsRecord(Long userId, int points, PointsRecordType type) {
        int maxPoints = type.getMaxPoints();
        int realPoints =points;
        if(maxPoints>0){
            LocalDateTime now = LocalDateTime.now();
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
    }

    private int queryUserPointsByTypeAndDate(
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
}
