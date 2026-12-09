package com.tianji.learning.domain.query;

import com.tianji.common.domain.query.PageQuery;
import com.tianji.common.utils.DateUtils;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Data
@ApiModel(description = "管理端笔记分页查询条件")
public class NoteAdminPageQuery extends PageQuery {
    @ApiModelProperty(value = "笔记状态：0-显示，1-隐藏", example = "0")
    private Integer hidden;
    @ApiModelProperty(value = "课程名称搜索关键字", example = "Redis")
    private String name;
    @ApiModelProperty(value = "发布时间区间的开始时间", example = "2022-7-18 19:52:36")
    @DateTimeFormat(pattern = DateUtils.DEFAULT_DATE_TIME_FORMAT)
    private LocalDateTime beginTime;
    @DateTimeFormat(pattern = DateUtils.DEFAULT_DATE_TIME_FORMAT)
    @ApiModelProperty(value = "发布时间区间的结束时间", example = "2022-7-18 19:52:36")
    private LocalDateTime endTime;
}