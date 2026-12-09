package com.tianji.exam.domain.vo;

import com.tianji.exam.enums.ExamRecordStatus;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 考试记录VO
 * </p>
 *
 * @author author
 * @since 2026-11-05
 */
@Data
@ApiModel(description = "考试记录信息")
public class ExamRecordVO implements Serializable {

    @ApiModelProperty("考试记录id")
    private Long id;

    @ApiModelProperty("考试/测试id")
    private Long examId;

    @ApiModelProperty("考试/测试名称")
    private String examName;

    @ApiModelProperty("类型，1：练习，2：考试/测试")
    private Integer type;

    @ApiModelProperty("得分")
    private Integer score;

    @ApiModelProperty("记录状态，1：未开始，2：进行中，3：已完成/已交卷")
    private ExamRecordStatus status;

    @ApiModelProperty("考试开始时间")
    private LocalDateTime beginTime;

    @ApiModelProperty("考试结束时间")
    private LocalDateTime endTime;

    @ApiModelProperty("提交时间")
    private LocalDateTime submitTime;
}