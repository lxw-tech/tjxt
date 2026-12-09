package com.tianji.learning.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.tianji.common.autoconfigure.mq.RabbitMqHelper;
import com.tianji.common.constants.MqConstants;
import com.tianji.common.exceptions.BadRequestException;
import com.tianji.common.exceptions.BizIllegalException;
import com.tianji.common.utils.BooleanUtils;
import com.tianji.common.utils.DateUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.learning.constant.RedisConstants;
import com.tianji.learning.domain.po.SignRecord;
import com.tianji.learning.domain.vo.SignResultVO;
import com.tianji.learning.mapper.SignRecordMapper;
import com.tianji.learning.mq.message.SignInMessage;
import com.tianji.learning.service.ISignRecordService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.connection.BitFieldSubCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 签到记录表 服务实现类
 * </p>
 *
 * @author author
 * @since 2026-10-23
 */
@Service
@RequiredArgsConstructor
public class SignRecordServiceImpl extends ServiceImpl<SignRecordMapper, SignRecord> implements ISignRecordService {

    private final StringRedisTemplate redisTemplate;
    private final RabbitMqHelper mqHelper;
    @Override
    public SignResultVO addSignRecords() {
        //签到
        Long userId = UserContext.getUser();
        LocalDate now = LocalDate.now();

        String key = RedisConstants.SIGN_RECORD_KEY_PREFIX
                + userId
                + now.format(DateUtils.SIGN_DATE_SUFFIX_FORMATTER);

        int offset = now.getDayOfMonth() - 1;

        Boolean exists = redisTemplate.opsForValue().setBit(key, offset, true);
        if (BooleanUtils.isTrue(exists)) {
            throw new BizIllegalException("不允许重复签到");
        }
        //计算连续签到天数
        int signDays = countSignDays(key,now.getDayOfMonth());
        //计算签到得分
        int rewardPoints = 0;
        switch (signDays) {
            case 7:
                rewardPoints =10;
                break;
            case 14:
                rewardPoints = 20;
                break;
            case 28:
                rewardPoints = 40;
                break;
        }
        //保存积分明细记录
        mqHelper.send(
                MqConstants.Exchange.LEARNING_EXCHANGE,
                MqConstants.Key.SIGN_IN,
                SignInMessage.of(userId,rewardPoints + 1));
        //封装返回
        SignResultVO vo = new SignResultVO();
        vo.setSignDays(signDays);
        vo.setRewardPoints(rewardPoints);
        return vo;
    }

    private int countSignDays(String key, int len) {
        //获取签到记录
        List<Long> result = redisTemplate.opsForValue()
                .bitField(key, BitFieldSubCommands.create().get(
                        BitFieldSubCommands.BitFieldType.unsigned(len)).valueAt(0));
        if(CollUtil.isEmpty(result)){
            return 0;
        }
        int num = result.get(0).intValue();
        //定义一个计数器
        int count = 0;
        //循环，与1做与运算
        while((num & 1) == 1) {
            count ++;
            num >>>= 1;
        }
        return count;
    }

    @Override
    public List<SignRecord> queryMySignRecords() {
        Long userId = UserContext.getUser();
        LocalDate now = LocalDate.now();
        String key = RedisConstants
                .SIGN_RECORD_KEY_PREFIX +  userId + now.format(DateUtils.SIGN_DATE_SUFFIX_FORMATTER);
        String bits = redisTemplate.opsForValue().get(key);
        if(bits == null){
            return new ArrayList<>();
        }
        return getMonthSignRecord(bits,userId);
    }

    private List<SignRecord> getMonthSignRecord(String bits,Long userId) {
        char[] chars = bits.toCharArray();
        LocalDate now = LocalDate.now();
        List<SignRecord> records = new ArrayList<>();
        for (int i = 0; i < chars.length; i++) {
            if(chars[i] == '1') {
                LocalDate date  = LocalDate.of(now.getYear(),now.getMonth(),i+1);
                //封装成一个SignRecord
                SignRecord record = new SignRecord();
                record.setUserId(userId);
                record.setYear(Year.of(date.getYear()));   // 2026
                record.setMonth(date.getMonthValue());      // 11
                record.setDate(date);                       // 2026-11-01
                record.setIsBackup(false);
                records.add(record);
            }
        }
        return records;
    }
}