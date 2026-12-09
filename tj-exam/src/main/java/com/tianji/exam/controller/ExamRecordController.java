package com.tianji.exam.controller;

import com.tianji.exam.domain.dto.AnswerResultDTO;
import com.tianji.exam.domain.dto.ExamRecordFormDTO;
import com.tianji.exam.domain.vo.ExamRecordVO;
import com.tianji.exam.service.IExamRecordService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 考试记录相关接口
 * </p>
 *
 * @author author
 * @since 2026-11-05
 */
@Api(tags = "考试记录相关接口")
@RequiredArgsConstructor
@RestController
@RequestMapping("/exam-records")
public class ExamRecordController {

    private final IExamRecordService examRecordService;

    @ApiOperation("新增考试记录，考试或测试开始时保存基本信息，返回记录id")
    @PostMapping
    public Long addExamRecord(@RequestBody ExamRecordFormDTO dto) {
        return examRecordService.addExamRecord(dto);
    }

    @ApiOperation("提交考试记录，保存答案并交卷")
    @PostMapping("/details")
    public ExamRecordVO submitExamRecord(@RequestBody AnswerResultDTO dto) {
        return examRecordService.submitExamRecord(dto);
    }
}