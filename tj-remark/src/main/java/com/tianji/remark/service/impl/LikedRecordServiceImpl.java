package com.tianji.remark.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tianji.api.dto.remark.LikeTimesDTO;
import com.tianji.common.autoconfigure.mq.RabbitMqHelper;
import com.tianji.common.utils.BeanUtils;
import com.tianji.common.utils.StringUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.remark.domain.dto.LikeRecordFormDTO;
import com.tianji.remark.domain.po.LikedRecord;
import com.tianji.remark.mapper.LikedRecordMapper;
import com.tianji.remark.service.ILikedRecordService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.tianji.common.constants.MqConstants.Exchange.LIKE_RECORD_EXCHANGE;
import static com.tianji.common.constants.MqConstants.Key.LIKED_TIMES_KEY_TEMPLATE;

/**
 * <p>
 * 点赞记录表 服务实现类
 * </p>
 *
 * @author author
 * @since 2026-10-23
 */
//@Service
@RequiredArgsConstructor
public class LikedRecordServiceImpl extends ServiceImpl<LikedRecordMapper, LikedRecord> implements ILikedRecordService {

    private final RabbitMqHelper mqHelper;
    @Override
    public void addLikeRecord(LikeRecordFormDTO likeRecordFormDTO) {

        boolean succuess =likeRecordFormDTO.getLiked() ? like(likeRecordFormDTO) : unlike(likeRecordFormDTO);
        if(!succuess){
            return;
        }
        //统计点赞总数
        Integer likeTimes = lambdaQuery()
                .eq(LikedRecord::getBizId, likeRecordFormDTO.getBizId())
                .eq(LikedRecord::getBizType, likeRecordFormDTO.getBizType()).count();
        //发送MQ通知
        mqHelper.send(
                LIKE_RECORD_EXCHANGE,
                StringUtils.format(LIKED_TIMES_KEY_TEMPLATE,likeRecordFormDTO.getBizType()),
                LikeTimesDTO.of(likeRecordFormDTO.getBizId(), likeTimes));
    }

    @Override
    public Set<Long> isBizLiked(String bizType, List<Long> bizIds) {
        Long userId = UserContext.getUser();
        List<LikedRecord> list = lambdaQuery()
                .in(LikedRecord::getBizId, bizIds)
                .eq(LikedRecord::getBizType, bizType)
                .eq(LikedRecord::getUserId, userId)
                .list();
        return list.stream().map(LikedRecord::getBizId).collect(Collectors.toSet());
    }

    @Override
    public void readLikedTimesAndSendMessage(String bizType, int maxBizSize) {

    }

    private boolean unlike(LikeRecordFormDTO likeRecordFormDTO) {
        return remove(Wrappers.<LikedRecord>lambdaQuery()
                .eq(LikedRecord::getUserId, UserContext.getUser())
                .eq(LikedRecord::getBizType, likeRecordFormDTO.getBizType())
                .eq(LikedRecord::getBizId, likeRecordFormDTO.getBizId()));
    }

    private boolean like(LikeRecordFormDTO likeRecordFormDTO) {
        Integer count = lambdaQuery()
                .eq(LikedRecord::getUserId, UserContext.getUser())
                .eq(LikedRecord::getBizType, likeRecordFormDTO.getBizType())
                .eq(LikedRecord::getBizId, likeRecordFormDTO.getBizId()).count();
        if(count > 0)
        {
            return false;
        }
        LikedRecord record = BeanUtils.copyBean(likeRecordFormDTO, LikedRecord.class);
        record.setUserId(UserContext.getUser());
        save(record);
        return true;
    }
}