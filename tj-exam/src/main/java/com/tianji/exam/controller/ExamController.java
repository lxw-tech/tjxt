package com.tianji.exam.controller;

import com.tianji.common.domain.dto.PageDTO;
import com.tianji.exam.domain.dto.AnswerResultDTO;
import com.tianji.exam.domain.dto.ExamFormDTO;
import com.tianji.exam.domain.query.ExamRecordPageQuery;
import com.tianji.exam.domain.vo.ExamRecordVO;
import com.tianji.exam.domain.vo.ExamVO;
import com.tianji.exam.service.IExamService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 考试相关接口
 * </p>
 *
 * @author author
 * @since 2026-11-05
 */
@Api(tags = "考试相关接口")
@RequiredArgsConstructor
@RestController
@RequestMapping("/exams")
public class ExamController {

    private final IExamService examService;

    @ApiOperation("根据小节或测试id获取练习")
    @PostMapping
    public ExamVO queryExam(@RequestBody ExamFormDTO dto) {
        return examService.queryExam(dto);
    }

    @ApiOperation("提交考试答案，考试或测试提交时保存答案信息")
    @PostMapping("/details")
    public ExamRecordVO submitAnswer(@RequestBody AnswerResultDTO dto) {
        return examService.submitAnswer(dto);
    }

    @ApiOperation("分页查询我的考试记录")
    @GetMapping("/page")
    public PageDTO<ExamRecordVO> queryExamRecords(ExamRecordPageQuery query) {
        return examService.queryExamRecords(query);
    }

    @ApiOperation("查询我的考试记录详情")
    @GetMapping("/{id}")
    public ExamRecordVO queryExamRecordDetail(
            @ApiParam("考试记录id") @PathVariable("id") Long id) {
        return examService.queryExamRecordDetail(id);
    }
}