package com.tianji.promotion.service.impl;

import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.exceptions.BadRequestException;
import com.tianji.common.exceptions.BizIllegalException;
import com.tianji.common.utils.BeanUtils;
import com.tianji.common.utils.DateUtils;
import com.tianji.common.utils.StringUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.promotion.constants.PromotionConstants;
import com.tianji.promotion.domain.dto.CouponFormDTO;
import com.tianji.promotion.domain.dto.CouponIssueFormDTO;
import com.tianji.promotion.domain.po.Coupon;
import com.tianji.promotion.domain.po.CouponScope;
import com.tianji.promotion.domain.po.ExchangeCode;
import com.tianji.promotion.domain.po.UserCoupon;
import com.tianji.promotion.domain.query.CouponQuery;
import com.tianji.promotion.domain.vo.CouponDetailVO;
import com.tianji.promotion.domain.vo.CouponPageVO;
import com.tianji.promotion.domain.vo.CouponVO;
import com.tianji.promotion.enums.CouponStatus;
import com.tianji.promotion.enums.ObtainType;
import com.tianji.promotion.enums.UserCouponStatus;
import com.tianji.promotion.mapper.CouponMapper;
import com.tianji.promotion.service.ICouponScopeService;
import com.tianji.promotion.service.ICouponService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.promotion.service.IExchangeCodeService;
import com.tianji.promotion.service.IUserCouponService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static com.tianji.promotion.enums.CouponStatus.*;

/**
 * <p>
 * 优惠券的规则信息 服务实现类
 * </p>
 *
 * @author author
 * @since 2026-10-29
 */
@Service
@RequiredArgsConstructor
public class CouponServiceImpl extends ServiceImpl<CouponMapper, Coupon> implements ICouponService {

    private final ICouponScopeService scopeService;
    private final IExchangeCodeService codeService;
    private final IUserCouponService userCouponService;
    private final StringRedisTemplate redisTemplate;
    @Override
    @Transactional
    public void addCoupon(CouponFormDTO dto) {
        //保存优惠卷
        Coupon coupon = BeanUtils.copyBean(dto, Coupon.class);
        coupon.setType(1);
        save(coupon);

        if(!dto.getSpecific()){
            return;
        }
        Long couponId = coupon.getId();
        //保存限定范围
        List<Long> scopes = dto.getScopes();
        if(CollectionUtils.isEmpty(scopes)){
            throw new BadRequestException("限定范围不能为空");
        }
        //转换PO
        List<CouponScope> list = scopes.stream()
                .map(bizId -> new CouponScope().setBizId(bizId).setCouponId(couponId))
                .collect(Collectors.toList());
        for (CouponScope scope : list) {
            scope.setType(1);
        }
        scopeService.saveBatch(list);
    }

    @Override
    @Transactional
    public void updateCoupon(CouponFormDTO dto) {
        // 1.校验优惠券是否存在
        Long id = dto.getId();
        if (id == null) {
            throw new BadRequestException("优惠券id不能为空");
        }
        Coupon coupon = getById(id);
        if (coupon == null) {
            throw new BadRequestException("优惠券不存在");
        }
        // 2.更新优惠券基本信息
        Coupon c = BeanUtils.copyBean(dto, Coupon.class);
        //保留原始类型(type保留字段，使用原有值)
        c.setType(coupon.getType());
        updateById(c);
        // 3.更新限定范围：先删除旧的scope
        scopeService.lambdaUpdate().eq(CouponScope::getCouponId, id).remove();
        Boolean specific = dto.getSpecific();
        if (specific == null || Boolean.FALSE.equals(specific)) {
            return;
        }
        // 4.保存新的限定范围
        List<Long> scopes = dto.getScopes();
        if (CollectionUtils.isEmpty(scopes)) {
            throw new BadRequestException("限定范围不能为空");
        }
        List<CouponScope> list = scopes.stream()
                .map(bizId -> new CouponScope().setBizId(bizId).setCouponId(id))
                .collect(Collectors.toList());
        for (CouponScope scope : list) {
            scope.setType(1);
        }
        scopeService.saveBatch(list);
    }

    @Override
    @Transactional
    public void deleteCoupon(Long id) {
        // 1.校验优惠券是否存在
        Coupon coupon = getById(id);
        if (coupon == null) {
            throw new BadRequestException("优惠券不存在");
        }
        // 2.校验状态，仅待发放状态允许删除
        if (coupon.getStatus() != CouponStatus.DRAFT) {
            throw new BizIllegalException("仅待发放状态的优惠券可以删除");
        }
        // 3.删除优惠券限定范围
        scopeService.lambdaUpdate().eq(CouponScope::getCouponId, id).remove();
        // 4.删除兑换码（若为兑换码方式发放）
        codeService.lambdaUpdate().eq(ExchangeCode::getExchangeTargetId, id).remove();
        // 5.删除优惠券
        removeById(id);
    }

    @Override
    public PageDTO<CouponPageVO> queryCouponByPage(CouponQuery query) {
        Integer status = query.getStatus();
        String name = query.getName();
        Integer type = query.getType();
        Page<Coupon> page = lambdaQuery()
                .eq(type != null, Coupon::getDiscountType, type)
                .eq(status != null, Coupon::getStatus, status)
                .like(StringUtils.isNotBlank(name), Coupon::getName, name)
                .page(query.toMpPageDefaultSortByCreateTimeDesc());
        List<Coupon> records = page.getRecords();
        if(CollectionUtils.isEmpty(records)){
            return PageDTO.empty(page);
        }
        List<CouponPageVO> vos = BeanUtils.copyList(records, CouponPageVO.class);
        return PageDTO.of(page,vos);
    }

    @Override
    public CouponDetailVO queryCouponDetail(Long id) {
        // 1.查询优惠券
        Coupon coupon = getById(id);
        if (coupon == null) {
            throw new BadRequestException("优惠券不存在");
        }
        // 2.拷贝基础信息
        CouponDetailVO vo = BeanUtils.copyBean(coupon, CouponDetailVO.class);
        // 3.查询使用范围
        if (Boolean.TRUE.equals(coupon.getSpecific())) {
            List<Long> scopes = scopeService.lambdaQuery()
                    .eq(CouponScope::getCouponId, id)
                    .list()
                    .stream()
                    .map(CouponScope::getBizId)
                    .collect(Collectors.toList());
            vo.setScopes(scopes);
        }
        return vo;
    }

    @Transactional
    @Override
    public void beginIssue(CouponIssueFormDTO dto) {
        Coupon coupon = getById(dto.getId());
        if(coupon == null){
            throw new BadRequestException("优惠券不存在");
        }
        if(coupon.getStatus() != CouponStatus.DRAFT && coupon.getStatus() != PAUSE) {
            throw new BizIllegalException("优惠券状态错误");
        }

        LocalDateTime issueBeginTime = dto.getIssueBeginTime();
        LocalDateTime now = LocalDateTime.now();
        //开始发放时间为null || 开始时间<= now
        boolean isBegin = issueBeginTime == null || !issueBeginTime.isAfter(now);
        //更新优惠券
        //拷贝属性到PO
        Coupon c = BeanUtils.copyBean(dto, Coupon.class);
        if(isBegin){
            c.setStatus(ISSUING);
            c.setIssueBeginTime(now);
        }else{
            c.setStatus(UN_ISSUE);
        }
        updateById(c);
        if(isBegin){
            coupon.setIssueBeginTime(c.getIssueBeginTime());
            coupon.setIssueEndTime(c.getIssueEndTime());
            cacheCouponInfo(coupon);
        }

        //判断是否需要去生成兑换码,优惠券类型必须是兑换码，优惠券状态必须是待发放
        if(coupon.getObtainWay() == ObtainType.ISSUE && coupon.getStatus() == CouponStatus.DRAFT){
            coupon.setIssueBeginTime(c.getIssueBeginTime());
            coupon.setIssueEndTime(c.getIssueEndTime());
            codeService.asyncGenerateCode(coupon);
        }
    }

    private void cacheCouponInfo(Coupon coupon) {
        //组织数据
        Map<String,String> map = new HashMap<>(4);
        map.put("issueBeginTime", String.valueOf(DateUtils.toEpochMilli(coupon.getIssueBeginTime())));
        map.put("issueEndTime", String.valueOf(DateUtils.toEpochMilli(coupon.getIssueEndTime())));
        map.put("totalNum",String.valueOf(coupon.getTotalNum()));
        map.put("userLimit",String.valueOf(coupon.getUserLimit()));
        //写缓存
        redisTemplate.opsForHash().putAll(PromotionConstants.COUPON_CACHE_KEY_PREFIX + coupon.getId(),map);
    }

    @Override
    public List<CouponVO> queryIssuingCoupons() {
        //查询发放中优惠券列表
        List<Coupon> coupons = lambdaQuery()
                .eq(Coupon::getStatus, ISSUING)
                .eq(Coupon::getObtainWay, ObtainType.PUBLIC)
                .list();
        if(CollectionUtils.isEmpty(coupons)){
            return Collections.emptyList();
        }
        //统计当前已经领取优惠券的信息
        List<Long> cIds = coupons.stream().map(Coupon::getId).collect(Collectors.toList());
        //查询当前用户已经领取的优惠券的数据
        List<UserCoupon> userCoupons = userCouponService.lambdaQuery()
                .eq(UserCoupon::getUserId, UserContext.getUser())
                .in(UserCoupon::getCouponId, cIds).list();
        //统计当前用户对优惠券的已经领取的数量
        Map<Long, Long> issuedMap = userCoupons.stream()
                .collect(Collectors.groupingBy(UserCoupon::getCouponId, Collectors.counting()));
        //统计当前用户对优惠券的已经领取并且未使用的数量
        Map<Long, Long> unusedMap = userCoupons.stream()
                .filter(uc -> uc.getStatus() == UserCouponStatus.UNUSED)
                .collect(Collectors.groupingBy(UserCoupon::getCouponId, Collectors.counting()));
        //封装VO
        List<CouponVO> list = new ArrayList<>(coupons.size());
        for (Coupon c : coupons) {
            CouponVO vo = BeanUtils.copyBean(c, CouponVO.class);
            list.add(vo);
            //当前已被领取的数量 < 优惠券总数量 && 当前用户领取的数量 < 每人限领数量
            vo.setAvailable(
                    c.getIssueNum() < c.getTotalNum()
                    && issuedMap.getOrDefault(c.getId(),0L) < c.getUserLimit()
            );

            //是否可以使用：当前用户已经领取并且未使用的优惠券数量 > 0
            vo.setReceived(unusedMap.getOrDefault(c.getId(),0L)  > 0);
        }
        return list;
    }

    @Override
    @Transactional
    public void pauseIssue(Long id) {
        Coupon coupon = getById(id);
        if(coupon == null){
            throw new BadRequestException("优惠券不存在");
        }

        CouponStatus status = coupon.getStatus();
        if(status != UN_ISSUE && status != ISSUING){
            return;
        }

        boolean success = lambdaUpdate()
                .set(Coupon::getStatus, PAUSE)
                .eq(Coupon::getId, id)
                .in(Coupon::getStatus, UN_ISSUE, ISSUING)
                .update();
        if(!success) {
            log.error("重复暂停优惠券");
        }

        redisTemplate.delete(PromotionConstants.COUPON_CACHE_KEY_PREFIX + id);
    }


}