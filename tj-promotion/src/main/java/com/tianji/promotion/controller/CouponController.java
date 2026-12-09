package com.tianji.promotion.controller;


import com.tianji.common.domain.dto.PageDTO;
import com.tianji.promotion.domain.dto.CouponFormDTO;
import com.tianji.promotion.domain.dto.CouponIssueFormDTO;
import com.tianji.promotion.domain.query.CouponQuery;
import com.tianji.promotion.domain.vo.CouponDetailVO;
import com.tianji.promotion.domain.vo.CouponPageVO;
import com.tianji.promotion.domain.vo.CouponVO;
import com.tianji.promotion.service.ICouponService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * <p>
 * 优惠券的规则信息 前端控制器
 * </p>
 *
 * @author author
 * @since 2026-10-29
 */
@RestController
@RequestMapping("/coupons")
@RequiredArgsConstructor
@Api(tags = "优惠卷相关接口")
public class CouponController {

    private final ICouponService  couponService;

    @PostMapping
    @ApiOperation("新增优惠卷")
    public void addCoupon(@RequestBody @Valid CouponFormDTO dto) {
        couponService.addCoupon(dto);
    }

    @PutMapping("/{id}")
    @ApiOperation("修改优惠券")
    public void updateCoupon(@ApiParam("优惠券id") @PathVariable("id") Long id,
                             @RequestBody @Valid CouponFormDTO dto) {
        dto.setId(id);
        couponService.updateCoupon(dto);
    }

    @GetMapping("/page")
    @ApiOperation("分页查询优惠券接口")
    public PageDTO<CouponPageVO> queryCouponByPage(CouponQuery query) {
        return couponService.queryCouponByPage(query);
    }

    @GetMapping("/{id}")
    @ApiOperation("根据id查询优惠券详情")
    public CouponDetailVO queryCouponById(@ApiParam("优惠券id") @PathVariable("id") Long id) {
        return couponService.queryCouponDetail(id);
    }

    @DeleteMapping("/{id}")
    @ApiOperation("删除优惠券")
    public void deleteCoupon(@ApiParam("优惠券id") @PathVariable("id") Long id) {
        couponService.deleteCoupon(id);
    }

    @PutMapping("/{id}/issue")
    @ApiOperation("发放优惠券")
    public void beginIssue(@RequestBody @Valid CouponIssueFormDTO dto) {
        couponService.beginIssue(dto);
    }

    @PutMapping("/{id}/pause")
    @ApiOperation("暂停发放优惠券")
    public void pauseIssue(@ApiParam("优惠券id") @PathVariable("id") Long id) {
        couponService.pauseIssue(id);
    }

    @GetMapping("/list")
    @ApiOperation("查询发放中的优惠券列表")
    public List<CouponVO> queryIssuingCoupons(){
        return couponService.queryIssuingCoupons();
    }


}