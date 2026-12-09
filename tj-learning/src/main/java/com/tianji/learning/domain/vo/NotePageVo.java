package com.tianji.learning.domain.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@ApiModel(description = "用户端笔记分页数据")
public class NotePageVo {

    @ApiModelProperty("笔记id")
    private Long id;

    @ApiModelProperty("笔记内容")
    private String content;

    @ApiModelProperty("笔记对应的视频秒数")
    private Integer noteMoment;

    @ApiModelProperty("是否私密笔记")
    private Boolean isPrivate;

    @ApiModelProperty(value = "创建时间", example = "2022-7-18 19:52:36")
    private LocalDateTime createTime;

    @ApiModelProperty("作者id")
    private Long authorId;

    @ApiModelProperty("作者昵称")
    private String authorName;

    @ApiModelProperty("作者头像")
    private String authorIcon;

    @ApiModelProperty("当前用户是否已采集")
    private Boolean isGathered;

    @ApiModelProperty("当前用户是否已点赞")
    private Boolean liked;

    @ApiModelProperty("点赞次数")
    private Integer likedTimes;

    @ApiModelProperty("被采集次数")
    private Integer usedTimes;

    @ApiModelProperty("是否被隐藏")
    private Boolean hidden;
}