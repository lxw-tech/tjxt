package com.tianji.exam.domain.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * <p>
 * 练习/考试题目VO
 * </p>
 *
 * @author author
 * @since 2026-11-05
 */
@Data
@ApiModel(description = "练习/考试题目信息")
public class ExamVO {

    @ApiModelProperty("考试/测试id")
    private Long id;

    @ApiModelProperty("名称")
    private String name;

    @ApiModelProperty("类型，1：练习，2：考试/测试")
    private Integer type;

    @ApiModelProperty("总分")
    private Integer totalScore;

    @ApiModelProperty("作答时长（分钟）")
    private Integer duration;

    @ApiModelProperty("题目列表")
    private List<ExamQuestionVO> questions;
}