package com.tianji.promotion.controller;


import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.domain.query.PageQuery;
import com.tianji.promotion.domain.vo.ExchangeCodeVO;
import com.tianji.promotion.service.IExchangeCodeService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 兑换码 前端控制器
 * </p>
 *
 * @author author
 * @since 2026-10-29
 */
@RestController
@RequestMapping("/codes")
@RequiredArgsConstructor
@Api(tags = "兑换码相关接口")
public class ExchangeCodeController {

    private final IExchangeCodeService codeService;

    @ApiOperation("获取兑换码分页列表")
    @GetMapping("/page")
    public PageDTO<ExchangeCodeVO> queryCodePage(PageQuery query,
                                                 @ApiParam("兑换码目标id，即优惠券id") @RequestParam(value = "exchangeTargetId", required = false) Long exchangeTargetId) {
        return codeService.queryCodePage(query, exchangeTargetId);
    }
}