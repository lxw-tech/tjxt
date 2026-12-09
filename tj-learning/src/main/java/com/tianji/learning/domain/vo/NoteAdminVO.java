package com.tianji.learning.domain.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
@Data
@ApiModel(description = "管理端笔记信息")
public class NoteAdminVO {
    @ApiModelProperty("笔记id")
    private Long id;
    @ApiModelProperty("课程名称")
    private String courseName;
    @ApiModelProperty("章名称")
    private String chapterName;
    @ApiModelProperty("节名称")
    private String sectionName;
    @ApiModelProperty("笔记内容")
    private String content;
    @ApiModelProperty("笔记作者昵称")
    private String authorName;
    @ApiModelProperty("笔记作者手机号")
    private String authorPhone;
    @ApiModelProperty("笔记对应视频秒数")
    private Integer noteMoment;
    @ApiModelProperty("被引用次数")
    private Integer usedTimes;
    @ApiModelProperty("点赞次数（前端字段名为 answerAmount）")
    private Integer answerAmount;
    @ApiModelProperty("三级分类名称，中间用/隔开")
    private String categoryNames;
    @ApiModelProperty("引用（采集）人信息")
    private List<String> gathers;
    @ApiModelProperty(value = "创建时间", example = "2022-7-18 19:52:36")
    private LocalDateTime createTime;
    @ApiModelProperty("是否被隐藏：0-显示，1-隐藏")
    private Integer hidden;
}