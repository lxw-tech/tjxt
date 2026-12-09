package com.tianji.learning.controller;


import com.fasterxml.jackson.databind.util.LinkedNode;
import com.tianji.api.dto.remark.LikeRecordFormDTO;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.learning.domain.dto.NoteDTO;
import com.tianji.learning.domain.query.NotePageQuery;
import com.tianji.learning.domain.vo.NotePageVo;
import com.tianji.learning.service.INoteService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiModelProperty;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

/**
 * <p>
 * 用户端笔记表 前端控制器
 * </p>
 *
 * @author author
 * @since 2026-11-03
 */
@RestController
@RequestMapping("/notes")
@Api(tags = "笔记接口")
@RequiredArgsConstructor
public class NoteController {

    private final INoteService noteService;

    @PostMapping
    @ApiOperation("新增笔记")
    public void addNotes(@RequestBody @Valid NoteDTO dto){
        noteService.addNotes(dto);
    }

    @GetMapping("/page")
    @ApiOperation("分页查询笔记")
    public PageDTO<NotePageVo>  queryPageNote(@ModelAttribute NotePageQuery pageQuery){
        return noteService.queryPageNote(pageQuery);
    }

    @PutMapping("/{id}")
    @ApiOperation("更新笔记")
    public void updateNote(@PathVariable("id") Long id, @RequestBody @Valid NoteDTO dto){
        noteService.updateNote(id,dto);
    }

    @DeleteMapping("/{id}")
    @ApiOperation("删除笔记")
    public void deleteNote(@PathVariable("id") Long id){
        noteService.deleteNote(id);
    }

    @PostMapping("/gathers/{id}")
    @ApiOperation("采集笔记")
    public void collectNote(@PathVariable("id") Long id){
        noteService.collectNote(id);
    }

    @DeleteMapping("/gathers/{id}")
    @ApiOperation("取消采集笔记")
    public void unNotesGathers(@PathVariable("id") Long id){
        noteService.unNotesGathers(id);
    }


    @PostMapping("/{id}/{liked}")
    @ApiOperation("笔记点赞")
    public void likeNote(@PathVariable("id") Long id, @PathVariable("liked") Boolean liked){
        noteService.likeNote(id,liked);
    }

}
