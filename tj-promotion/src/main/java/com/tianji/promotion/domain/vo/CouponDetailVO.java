package com.tianji.promotion.domain.vo;

import com.tianji.promotion.enums.CouponStatus;
import com.tianji.promotion.enums.DiscountType;
import com.tianji.promotion.enums.ObtainType;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(description = "优惠券详情数据")
public class CouponDetailVO extends CouponPageVO {

    @ApiModelProperty("使用范围限定，当specific为true时有值")
    private List<Long> scopes;
}