package com.tianji.promotion.service.impl;

import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.tianji.api.dto.promotion.CouponDiscountDTO;
import com.tianji.api.dto.promotion.OrderCourseDTO;
import com.tianji.common.utils.CollUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.promotion.domain.po.Coupon;
import com.tianji.promotion.domain.po.CouponScope;
import com.tianji.promotion.mapper.UserCouponMapper;
import com.tianji.promotion.service.ICouponScopeService;
import com.tianji.promotion.service.IDiscountService;
import com.tianji.promotion.strategy.discount.Discount;
import com.tianji.promotion.strategy.discount.DiscountStrategy;
import com.tianji.promotion.utils.PermuteUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class IDiscountServiceImpl implements IDiscountService {

    private final UserCouponMapper userCouponMapper;

    private final ICouponScopeService scopeService;

    private final Executor discountSolutionExecutor;
    @Override
    public List<CouponDiscountDTO> findDiscountSolution(List<OrderCourseDTO> orderCourses) {

        //查询我的所有可用优惠券
        List<Coupon> coupons = userCouponMapper.queryMyCoupons(UserContext.getUser());
        if(CollectionUtils.isEmpty(coupons)){
            return Collections.emptyList();
        }
        //初筛
        int totalAmount = orderCourses.stream().mapToInt(OrderCourseDTO::getPrice).sum();
        List<Coupon> availableCoupons = coupons.stream()
                .filter(c -> DiscountStrategy.getDiscount(c.getDiscountType()).canUse(totalAmount, c))
                .collect(Collectors.toList());
        if(CollectionUtils.isEmpty(availableCoupons)){
            return Collections.emptyList();
        }

        Map<Coupon,List<OrderCourseDTO>> availableCouponMap = findAvailableCoupon(availableCoupons,orderCourses);
        if(CollectionUtils.isEmpty(availableCouponMap)){
            return Collections.emptyList();
        }
        availableCoupons = new ArrayList<>(availableCouponMap.keySet());
        List<List<Coupon>> solutions = PermuteUtil.permute(availableCoupons);
        //添加单券的方案
        for (Coupon c : availableCoupons) {
            solutions.add(List.of(c));
        }

        List<CouponDiscountDTO> list =Collections.synchronizedList(new ArrayList<>(solutions.size()));

        CountDownLatch latch = new CountDownLatch(solutions.size());
        for (List<Coupon> solution : solutions) {
            CompletableFuture
                    .supplyAsync(() -> calculateSolutionDiscount(availableCouponMap,orderCourses,solution))
                    .thenAccept(dto ->{
                        list.add(dto);
                        latch.countDown();
                    });
        }
        try {
            latch.await(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            log.error("优惠方案计算被中断,{}",e.getMessage());
        }
        //筛选最优解
        return findBestSolution(list);
    }

    private List<CouponDiscountDTO> findBestSolution(List<CouponDiscountDTO> list) {
        Map<String,CouponDiscountDTO> moreDiscountMap = new HashMap<>();
        Map<Integer,CouponDiscountDTO> lessCouponMap = new HashMap<>();
        for (CouponDiscountDTO solution : list) {
            //计算当前方案id组合
            String ids = solution.getIds().stream()
                    .sorted(Long::compare).map(String::valueOf).collect(Collectors.joining(","));
            //比较用券相同时，优惠金额是否最大
            CouponDiscountDTO best = moreDiscountMap.get(ids);
            if(best != null && best.getDiscountAmount() >= solution.getDiscountAmount()){
                continue;
            }
            //比较金额相同时，用券数量最少
            best = lessCouponMap.get(solution.getDiscountAmount());
            int size = solution.getIds().size();
            if (size > 1 && best != null && best.getIds().size() <= size){
                //当前方案用券过多，放弃
                continue;
            }
            moreDiscountMap.put(ids,solution);
            lessCouponMap.put(solution.getDiscountAmount(),solution);
            //更新最优解
        }
        Collection<CouponDiscountDTO> bestSolutions = CollUtils
                .intersection(moreDiscountMap.values(), lessCouponMap.values());
        //排序返回
        return bestSolutions.stream()
                .sorted(Comparator.comparingInt(CouponDiscountDTO::getDiscountAmount).reversed())
                .collect(Collectors.toList());
    }

    private CouponDiscountDTO calculateSolutionDiscount(
            Map<Coupon, List<OrderCourseDTO>> couponMap, List<OrderCourseDTO> courses, List<Coupon> solution) {
        CouponDiscountDTO dto = new CouponDiscountDTO();
        Map<Long, Integer> detailMap = courses.stream()
                .collect(Collectors.toMap(OrderCourseDTO::getId, o -> 0));
        for (Coupon coupon : solution) {
            List<OrderCourseDTO> availableCourses = couponMap.get(coupon);
            int totalAmount = availableCourses.stream()
                    .mapToInt(oc -> oc.getPrice() - detailMap.get(oc.getId())).sum();
            Discount discount = DiscountStrategy.getDiscount(coupon.getDiscountType());
            if(!discount.canUse(totalAmount,coupon)){
                continue;
            }
            int discountAmount = discount.calculateDiscount(totalAmount, coupon);
            calculateDiscountDetail(detailMap,availableCourses,totalAmount,discountAmount);
            dto.getIds().add(coupon.getId());
            dto.getRules().add(discount.getRule(coupon));
            dto.setDiscountAmount(discountAmount + dto.getDiscountAmount());
        }
        return dto;
    }

    private void calculateDiscountDetail(
            Map<Long, Integer> detailMap, List<OrderCourseDTO> courses,
            int totalAmount, int discountAmount) {

        int times = 0;
        int remainDiscount = discountAmount;
        for (OrderCourseDTO course : courses) {
            times++;
            int discount = 0;
            if(times ==courses.size()){
                 discount= remainDiscount;
            }else{
                 discount = discountAmount * (course.getPrice() - detailMap.get(course.getId())) / totalAmount;
                remainDiscount -= discount;
            }
            detailMap.put(course.getId(), discount + detailMap.get(course.getId()) );
        }
    }

    private Map<Coupon, List<OrderCourseDTO>> findAvailableCoupon(
            List<Coupon> coupons, List<OrderCourseDTO> courses) {

        Map<Coupon,List<OrderCourseDTO>> map = new HashMap<>(coupons.size());
        for (Coupon coupon : coupons) {
            //找出优惠券的可用课程
            List<OrderCourseDTO> availableCourse = courses;
            if(coupon.getSpecific()){

                List<CouponScope> scopes = scopeService.lambdaQuery().eq(CouponScope::getCouponId, coupon.getId()).list();
                //获取范围对应的分类id
                Set<Long> scopeIds = scopes.stream().map(CouponScope::getBizId).collect(Collectors.toSet());
                //筛选课程
                availableCourse = courses.stream().filter(c ->scopeIds.contains(c.getCateId()))
                        .collect(Collectors.toList());
            }
            if(CollectionUtils.isEmpty(availableCourse)){
                continue;
            }
            //计算课程总价
            int totalAmount = availableCourse.stream().mapToInt(OrderCourseDTO::getPrice).sum();
            //判断课程是否可用
            Discount discount = DiscountStrategy.getDiscount(coupon.getDiscountType());
            if(discount.canUse(totalAmount,coupon)) {
                map.put(coupon,availableCourse);
            }
        }
        return map;
    }
}
