package com.tianji.learning.controller;


import com.tianji.common.domain.dto.PageDTO;
import com.tianji.learning.domain.dto.ReplyDTO;
import com.tianji.learning.domain.query.ReplyPageQuery;
import com.tianji.learning.domain.vo.ReplyVO;
import com.tianji.learning.service.IInteractionReplyService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

/**
 * <p>
 * 互动问题的回答或评论 前端控制器
 * </p>
 *
 * @author author
 * @since 2026-10-22
 */
@RestController
@RequestMapping("/replies")
@Api(tags = "评论相关功能")
@RequiredArgsConstructor
public class InteractionReplyController {

    private final IInteractionReplyService replyService;

    @ApiOperation("新增评论或回答")
    @PostMapping
    public void addReply(@Valid @RequestBody ReplyDTO replyDTO) {
        replyService.addReply(replyDTO);
    }

    @ApiOperation("用户端分页查询问题下的回答列表")
    @GetMapping("/page")
    public PageDTO<ReplyVO> pageQuery(ReplyPageQuery replyPageQuery) {
        return replyService.pageQuery(replyPageQuery);
    }
}
