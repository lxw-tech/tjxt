package com.tianji.learning.domain.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 笔记 DTO
 */
@Data
@ApiModel(description = "笔记请求参数")
public class NoteDTO  {

    @ApiModelProperty(value = "课程ID")
    private Long courseId;

    @ApiModelProperty(value = "章节ID")
    private Long chapterId;

    @ApiModelProperty(value = "小节ID")
    private Long sectionId;

    @ApiModelProperty(value = "笔记内容")
    private String content;

    @ApiModelProperty(value = "是否私密")
    private Boolean isPrivate;

    @ApiModelProperty(value = "笔记对应的视频秒数")
    private Integer noteMoment;
}