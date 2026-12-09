package com.tianji.learning.controller;


import com.tianji.common.domain.dto.PageDTO;
import com.tianji.learning.domain.query.NoteAdminPageQuery;
import com.tianji.learning.domain.vo.NoteAdminVO;
import com.tianji.learning.service.INoteAdminService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 学习笔记管理端 前端控制器
 * </p>
 *
 * @author author
 * @since 2026-11-03
 */
@RestController
@RequestMapping("/admin/notes")
@Api(tags = "管理端笔记接口")
@RequiredArgsConstructor
public class NoteAdminController {

    private final INoteAdminService noteAdminService;

    @GetMapping("/page")
    @ApiOperation(value = "管理端分页查询笔记", notes = "支持按课程名称、显示状态、发布时间区间筛选")
    public PageDTO<NoteAdminVO> pageQuery(NoteAdminPageQuery query){
        return noteAdminService.pageQuery(query);
    }

    @GetMapping("/{id}")
    @ApiOperation(value = "管理端查询笔记详情", notes = "返回笔记内容、作者、章节、分类、引用人等信息")
    @ApiImplicitParam(name = "id", value = "笔记id", required = true, dataTypeClass = Long.class, paramType = "path")
    public NoteAdminVO queryById(@PathVariable("id") Long id){
        return noteAdminService.queryById(id);
    }

    @PutMapping("/{id}/hidden/{hidden}")
    @ApiOperation(value = "隐藏或显示指定笔记", notes = "hidden 为 true 表示隐藏，false 表示显示")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "id", value = "笔记id", required = true, dataTypeClass = Long.class, paramType = "path"),
            @ApiImplicitParam(name = "hidden", value = "是否隐藏", required = true, dataTypeClass = Boolean.class, paramType = "path")
    })
    public void hiddenOrShow(@PathVariable("id") Long id, @PathVariable("hidden") Boolean hidden){
        noteAdminService.hiddenOrShow(id, hidden);
    }
}