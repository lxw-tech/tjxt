package com.tianji.exam.domain.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * <p>
 * 提交考试答案的请求参数
 * </p>
 *
 * @author author
 * @since 2026-11-05
 */
@Data
@ApiModel(description = "提交考试答案的请求参数")
public class AnswerResultDTO {

    @ApiModelProperty("考试记录id")
    private Long recordId;

    @ApiModelProperty("考试id")
    private Long examId;

    @ApiModelProperty("答题明细")
    private List<AnswerItemDTO> answers;

    @Data
    @ApiModel(description = "题目答题明细")
    public static class AnswerItemDTO {

        @ApiModelProperty("题目id")
        private Long questionId;

        @ApiModelProperty("考生答案")
        private String answer;
    }
}