package com.tianji.exam.domain.query;

import com.tianji.common.domain.query.PageQuery;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p>
 * 考试记录分页查询条件
 * </p>
 *
 * @author author
 * @since 2026-11-05
 */
@EqualsAndHashCode(callSuper = true)
@Data
@ApiModel(description = "考试记录分页查询条件")
public class ExamRecordPageQuery extends PageQuery {

    @ApiModelProperty("类型，1：练习，2：考试/测试")
    private Integer type;

    @ApiModelProperty("记录状态，1：未开始，2：进行中，3：已完成/已交卷")
    private Integer status;
}