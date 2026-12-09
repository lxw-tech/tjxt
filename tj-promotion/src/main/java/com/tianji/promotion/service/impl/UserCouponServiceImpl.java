package com.tianji.promotion.service.impl;

import cn.hutool.core.bean.copier.CopyOptions;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tianji.common.autoconfigure.idempotent.annotations.Idempotent;
import com.tianji.common.autoconfigure.idempotent.constant.IdempotentConstants;
import com.tianji.common.autoconfigure.idempotent.enums.IdempotentType;
import com.tianji.common.autoconfigure.mq.RabbitMqHelper;
import com.tianji.common.autoconfigure.redisson.annotations.Lock;
import com.tianji.common.constants.MqConstants;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.domain.query.PageQuery;
import com.tianji.common.exceptions.BadRequestException;
import com.tianji.common.exceptions.BizIllegalException;
import com.tianji.common.utils.BeanUtils;
import com.tianji.common.utils.SPELUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.promotion.constants.PromotionConstants;
import com.tianji.promotion.domain.dto.UserCouponDTO;
import com.tianji.promotion.domain.po.Coupon;
import com.tianji.promotion.domain.po.ExchangeCode;
import com.tianji.promotion.domain.po.UserCoupon;
import com.tianji.promotion.domain.vo.UserCouponVO;
import com.tianji.promotion.enums.UserCouponStatus;
import com.tianji.promotion.mapper.CouponMapper;
import com.tianji.promotion.mapper.UserCouponMapper;
import com.tianji.promotion.service.IExchangeCodeService;
import com.tianji.promotion.service.IUserCouponService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.promotion.utils.CodeUtil;
import com.tianji.promotion.utils.MyLock;
import com.tianji.promotion.utils.RedisLock;
import lombok.RequiredArgsConstructor;
import org.redisson.Redisson;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * <p>
 * 用户领取优惠券的记录，是真正使用的优惠券信息 服务实现类
 * </p>
 *
 * @author author
 * @since 2026-10-30
 */
@Service
@RequiredArgsConstructor
public class UserCouponServiceImpl extends ServiceImpl<UserCouponMapper, UserCoupon> implements IUserCouponService {

    private final CouponMapper couponMapper;

    private final IExchangeCodeService codeService;

    private final StringRedisTemplate redisTemplate;

    private final RabbitMqHelper mqHelper;

    @Lock(name = "lock:coupon:#{couponId}")
    @Override
    public void receiveCoupon(Long couponId) {
        Long userId = UserContext.getUser();
        //查询优惠券
        Coupon coupon = queryCouponByCache(couponId);
        if(coupon == null){
            throw new BadRequestException("优惠券不存在或优惠券未发放");
        }
        //校验发放时间
        LocalDateTime now = LocalDateTime.now();
        if(now.isBefore(coupon.getIssueBeginTime()) || now.isAfter(coupon.getIssueEndTime())){
            throw new BadRequestException("优惠券发放未开始或已结束");
        }
        //校验库存
        if(coupon.getTotalNum() <= 0){
            throw new BadRequestException("优惠券已领完");
        }

        String key = PromotionConstants.USER_COUPON_CACHE_KEY_PREFIX +couponId;
        Long count = redisTemplate.opsForHash().increment(key, userId.toString(), 1);
        //校验并生成优惠券
        if(count > coupon.getUserLimit()){
            throw new BadRequestException("超出限领数量");
        }
        //扣减优惠券库存
        redisTemplate.opsForHash().increment(
                PromotionConstants.COUPON_CACHE_KEY_PREFIX + couponId,"totalNum",-1);

        //发送MQ消息
        UserCouponDTO uc = new UserCouponDTO();
        uc.setCouponId(couponId);
        uc.setUserId(userId);
        mqHelper.send(MqConstants.Exchange.PROMOTION_EXCHANGE,MqConstants.Key.COUPON_RECEIVE,uc);
    }

    private Coupon queryCouponByCache(Long couponId) {

        String key = PromotionConstants.COUPON_CACHE_KEY_PREFIX + couponId;
        Map<Object, Object> objMap = redisTemplate.opsForHash().entries(key);
        if(objMap.isEmpty()){
            return null;
        }
        return BeanUtils.mapToBean(objMap, Coupon.class,false, CopyOptions.create());
    }


    @Transactional
    @Override
    @Idempotent(type = IdempotentType.DB,
            bizType = IdempotentConstants.BIZ_TYPE_COUPON_RECEIVE,
            key = "coupon.receive:#{uc.userId}:#{uc.couponId}")
    public void checkAndCreateUserCoupon(UserCouponDTO uc) {
        Coupon coupon = couponMapper.selectById(uc.getCouponId());
        if(coupon == null){
            throw new BizIllegalException("优惠券不存在");
        }

            //已发放优惠券数量 + 1
            int i = couponMapper.incrIssueNum(coupon.getId());
            if (i == 0) {
                throw new BizIllegalException("库存不足");
            }
            //生成用户券，唯一索引 uk_user_id_coupon_id 兜底并发，撞索引视为重复领取
            try {
                saveUserCoupon(uc.getUserId(), coupon);
            } catch (DuplicateKeyException e) {
                throw new BadRequestException("请勿重复领取该优惠券");
            }
        }

    @Override
    @Transactional
    public void exchangeCoupon(String code) {
        long serialNum = CodeUtil.parseCode(code);
        boolean exchanged = codeService.updateExchangeMark(serialNum,true);
        if(exchanged){
            throw new BizIllegalException("兑换码已经被兑换过了");
        }
        try{
            ExchangeCode one = codeService.getById(serialNum);
            if(one == null){
                throw new BadRequestException("兑换码不存在");
            }
            LocalDateTime now = LocalDateTime.now();
            if(now.isAfter(one.getExpiredTime())){
                throw new BadRequestException("兑换码已过期");
            }
            Coupon coupon = couponMapper.selectById(one.getExchangeTargetId());
            Long userId = UserContext.getUser();
            UserCouponDTO uc = new UserCouponDTO();
            uc.setCouponId(one.getExchangeTargetId());
            uc.setUserId(userId);
            checkAndCreateUserCoupon(uc);

            //更新兑换码状态
            codeService.lambdaUpdate()
                    .set(ExchangeCode::getUserId, userId)
                    .setSql("status = 2")
                    .eq(ExchangeCode::getId,serialNum)
                    .update();
        }catch (Exception e){
            codeService.updateExchangeMark(serialNum,false);
            throw e;
        }

    }

    private void saveUserCoupon(Long userId, Coupon coupon) {
        UserCoupon userCoupon = new UserCoupon();
        userCoupon.setUserId(userId);
        userCoupon.setCouponId(coupon.getId());
        LocalDateTime termBeginTime = coupon.getTermBeginTime();
        LocalDateTime termEndTime = coupon.getTermEndTime();
        if (termBeginTime == null) {
            termBeginTime = LocalDateTime.now();
            termEndTime = termBeginTime.plusDays(coupon.getTermDays());
        }
        userCoupon.setTermBeginTime(termBeginTime);
        userCoupon.setTermEndTime(termEndTime);
        userCoupon.setStatus(UserCouponStatus.UNUSED);
        save(userCoupon);
    }

    @Override
    public PageDTO<UserCouponVO> queryMyCouponPage(PageQuery query) {
        Long userId = UserContext.getUser();
        Page<UserCoupon> page = lambdaQuery().eq(UserCoupon::getUserId, userId)
                .page(query.toMpPageDefaultSortByCreateTimeDesc());
        List<UserCoupon> userCoupons = page.getRecords();
        if(userCoupons == null || userCoupons.isEmpty()){
            return PageDTO.empty(page);
        }
        List<Coupon> couponList = new ArrayList<>();
        userCoupons.stream().map(UserCoupon::getCouponId).forEach(couponId -> {
            Coupon coupon = couponMapper.selectById(couponId);
            couponList.add(coupon);
        });
        Map<Long, Coupon> couponMap = couponList
                .stream().collect(Collectors.toMap(Coupon::getId, coupon -> coupon));
        List<UserCouponVO> voList = new ArrayList<>();
        for (UserCoupon userCoupon : userCoupons) {
            UserCouponVO vo = BeanUtils.copyProperties(userCoupon, UserCouponVO.class);
            vo.setName(couponMap.get(userCoupon.getCouponId()).getName());
            vo.setDiscountType(couponMap.get(userCoupon.getCouponId()).getDiscountType());
            vo.setDiscountValue(couponMap.get(userCoupon.getCouponId()).getDiscountValue());
            vo.setMaxDiscountAmount(couponMap.get(userCoupon.getCouponId()).getMaxDiscountAmount());
            vo.setThresholdAmount(couponMap.get(userCoupon.getCouponId()).getThresholdAmount());
            voList.add(vo);
        }
        return PageDTO.of(page, voList);
    }
}