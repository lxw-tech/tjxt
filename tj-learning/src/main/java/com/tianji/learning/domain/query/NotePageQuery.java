package com.tianji.learning.domain.query;

import com.tianji.common.domain.query.PageQuery;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
@ApiModel(description = "笔记分页查询条件")
public class NotePageQuery extends PageQuery {

    @ApiModelProperty(value = "是否管理员查询", example = "false")
    private Boolean admin;

    @ApiModelProperty(value = "是否只查询自己的笔记", example = "true")
    private Boolean onlyMine;

    @ApiModelProperty(value = "课程ID", example = "2")
    private Long courseId;

    @ApiModelProperty(value = "小节ID", example = "25")
    private Long sectionId;
}