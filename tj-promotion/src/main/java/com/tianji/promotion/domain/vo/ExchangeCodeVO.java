package com.tianji.promotion.domain.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@ApiModel(description = "兑换码分页数据")
public class ExchangeCodeVO {

    @ApiModelProperty("兑换码id，即序列号")
    private Integer id;

    @ApiModelProperty("兑换码")
    private String code;

    @ApiModelProperty("兑换码状态， 1：待兑换，2：已兑换，3：已结束")
    private Integer status;

    @ApiModelProperty("兑换人id")
    private Long userId;

    @ApiModelProperty("兑换码目标id，例如兑换优惠券，该id则是优惠券的配置id")
    private Long exchangeTargetId;

    @ApiModelProperty("创建时间")
    private LocalDateTime createTime;

    @ApiModelProperty("兑换码过期时间")
    private LocalDateTime expiredTime;
}