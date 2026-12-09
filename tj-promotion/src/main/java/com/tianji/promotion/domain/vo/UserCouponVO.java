package com.tianji.promotion.domain.vo;

import com.tianji.promotion.enums.DiscountType;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 用户优惠券展示VO
 * </p>
 *
 * @author author
 * @since 2026-11-05
 */
@Data
@ApiModel(description = "用户优惠券信息")
public class UserCouponVO implements Serializable {

    @ApiModelProperty("用户优惠券id")
    private Long id;

    @ApiModelProperty("优惠券id")
    private Long couponId;

    @ApiModelProperty("优惠券名称")
    private String name;

    @ApiModelProperty("折扣类型，1：满减，2：每满减，3：折扣，4：无门槛")
    private DiscountType discountType;

    @ApiModelProperty("折扣值，满减为金额，折扣为折扣率")
    private Integer discountValue;

    @ApiModelProperty("使用门槛，0为无门槛")
    private Integer thresholdAmount;

    @ApiModelProperty("最高优惠金额")
    private Integer maxDiscountAmount;

    @ApiModelProperty("有效期开始时间")
    private LocalDateTime termBeginTime;

    @ApiModelProperty("有效期结束时间")
    private LocalDateTime termEndTime;

    @ApiModelProperty("用户优惠券状态，1：未使用，2：已使用，3：已失效")
    private Integer status;
}