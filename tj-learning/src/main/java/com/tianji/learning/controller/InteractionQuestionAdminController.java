package com.tianji.learning.controller;


import com.tianji.common.domain.dto.PageDTO;
import com.tianji.learning.domain.dto.QuestionFormDTO;
import com.tianji.learning.domain.query.QuestionAdminPageQuery;
import com.tianji.learning.domain.query.QuestionPageQuery;
import com.tianji.learning.domain.vo.QuestionAdminVO;
import com.tianji.learning.domain.vo.QuestionVO;
import com.tianji.learning.service.IInteractionQuestionService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

/**
 * <p>
 * 互动提问的问题表 前端控制器
 * </p>
 *
 * @author author
 * @since 2026-10-22
 */
@RestController
@RequestMapping("/admin/questions")
@Api(tags = "互动问答的相关接口")
@RequiredArgsConstructor
public class InteractionQuestionAdminController {

    private final IInteractionQuestionService QuestionService;

    @ApiOperation("管理端分页查询互动问题")
    @GetMapping("/page")
    public PageDTO<QuestionAdminVO> queryQuestionPageAdmin(QuestionAdminPageQuery query){
        return QuestionService.queryQuestionPageAdmin(query);
    }

    @ApiOperation("管理端根据id查询问题详情")
    @GetMapping("{id}")
    public QuestionAdminVO queryQuestionAdminById(@PathVariable("id") Long id){
        return QuestionService.queryQuestionAdminById(id);
    }

    @ApiOperation("隐藏或显示指定问题")
    @GetMapping("{id}/hidden/{hidden}")
    public void hiddenOrShowQuestion(@PathVariable("id") Long id, @PathVariable("hidden") boolean hidden) {
        QuestionService.hiddenOrShowQuestion(id,hidden);
    }



}
