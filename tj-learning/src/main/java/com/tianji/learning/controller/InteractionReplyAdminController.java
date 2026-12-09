package com.tianji.learning.controller;


import com.tianji.common.domain.dto.PageDTO;
import com.tianji.learning.domain.query.ReplyPageQuery;
import com.tianji.learning.domain.vo.ReplyVO;
import com.tianji.learning.service.IInteractionReplyService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 互动提问的问题表 前端控制器
 * </p>
 *
 * @author author
 * @since 2026-10-22
 */
@RestController
@RequestMapping("/admin/replies")
@Api(tags = "管理端回答或评论的相关接口")
@RequiredArgsConstructor
public class InteractionReplyAdminController {

    private final IInteractionReplyService replyService;

    @ApiOperation("管理端分页查询评论或回答")
    @GetMapping("/page")
    public PageDTO<ReplyVO> pageQueryAdmin(ReplyPageQuery query){
        return replyService.pageQueryAdmin(query);
    }

    @ApiOperation("管理端根据id查询回答或评论详情")
    @ApiImplicitParam(name = "id", value = "回答或评论id", required = true, dataTypeClass = Long.class, paramType = "path")
    @GetMapping("/{id}")
    public ReplyVO queryReplyAdminById(@PathVariable("id") Long id){
        return replyService.queryReplyAdminById(id);
    }

    @ApiOperation("隐藏或显示指定回答或评论")
    @ApiImplicitParam(name = "id", value = "回答或评论id", required = true, dataTypeClass = Long.class, paramType = "path")
    @PutMapping("/{id}/hidden/{hidden}")
    public void hiddenOrShow(@PathVariable("id") Long id, @PathVariable("hidden") Boolean hidden){
        replyService.hiddenOrShow(id, hidden);
    }
}