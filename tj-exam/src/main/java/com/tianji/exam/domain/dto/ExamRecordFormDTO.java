package com.tianji.exam.domain.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * <p>
 * 新增考试记录的请求参数
 * </p>
 *
 * @author author
 * @since 2026-11-05
 */
@Data
@ApiModel(description = "新增考试记录的请求参数")
public class ExamRecordFormDTO {

    @ApiModelProperty("考试id")
    private Long examId;

    @ApiModelProperty("小节id或测试id")
    private Long bizId;

    @ApiModelProperty("类型，1：练习，2：考试/测试")
    private Integer type;
}