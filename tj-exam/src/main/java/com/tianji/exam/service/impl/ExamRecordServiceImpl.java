package com.tianji.exam.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.common.utils.StringUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.exam.domain.dto.AnswerResultDTO;
import com.tianji.exam.domain.dto.ExamRecordFormDTO;
import com.tianji.exam.domain.po.ExamRecord;
import com.tianji.exam.domain.po.ExamRecordQuestion;
import com.tianji.exam.domain.po.Question;
import com.tianji.exam.domain.po.QuestionDetail;
import com.tianji.exam.domain.vo.ExamRecordVO;
import com.tianji.exam.enums.ExamRecordStatus;
import com.tianji.exam.mapper.ExamRecordMapper;
import com.tianji.exam.service.IExamRecordQuestionService;
import com.tianji.exam.service.IExamRecordService;
import com.tianji.exam.service.IQuestionDetailService;
import com.tianji.exam.service.IQuestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 考试记录服务实现类
 * </p>
 *
 * @author author
 * @since 2026-11-05
 */
@Service
@RequiredArgsConstructor
public class ExamRecordServiceImpl
        extends ServiceImpl<ExamRecordMapper, ExamRecord>
        implements IExamRecordService {

    private final IExamRecordQuestionService examRecordQuestionService;

    private final IQuestionService questionService;

    private final IQuestionDetailService questionDetailService;

    @Override
    public Long addExamRecord(ExamRecordFormDTO dto) {
        // 新增考试记录并返回记录id
        ExamRecord record = new ExamRecord();
        record.setUserId(UserContext.getUser());
        record.setExamId(dto.getExamId());
        record.setBizId(dto.getBizId());
        record.setType(dto.getType());
        record.setStatus(ExamRecordStatus.IN_PROGRESS);
        record.setBeginTime(LocalDateTime.now());
        this.save(record);   // 继承自 ServiceImpl，自动回填雪花id
        return record.getId();
    }

    @Override
    public ExamRecordVO submitExamRecord(AnswerResultDTO dto) {
        // 1.批量查询题目分值 与 标准答案
        List<java.lang.Long> questionIds = dto.getAnswers().stream()
                .map(AnswerResultDTO.AnswerItemDTO::getQuestionId)
                .collect(Collectors.toList());
        Map<Long, Question> questionMap = questionService.listByIds(questionIds).stream()
                .collect(Collectors.toMap(Question::getId, q -> q));
        Map<Long, QuestionDetail> detailMap = questionDetailService.listByIds(questionIds).stream()
                .collect(Collectors.toMap(QuestionDetail::getId, d -> d));

        // 2.逐题判分并保存明细，累加总分
        int totalScore = 0;
        List<ExamRecordQuestion> list = new ArrayList<>(dto.getAnswers().size());
        for (AnswerResultDTO.AnswerItemDTO answer : dto.getAnswers()) {
            ExamRecordQuestion eq = new ExamRecordQuestion();
            eq.setRecordId(dto.getRecordId());
            eq.setQuestionId(answer.getQuestionId());
            eq.setAnswer(answer.getAnswer());
            QuestionDetail detail = detailMap.get(answer.getQuestionId());
            // 有标准答案且一致，判为正确并得该题满分；客观题不匹配或主观题先记0分
            if (detail != null && StringUtils.equals(detail.getAnswer(), answer.getAnswer())) {
                eq.setCorrectFlag(1);
                Question q = questionMap.get(answer.getQuestionId());
                int score = q != null && q.getScore() != null ? q.getScore() : 0;
                eq.setScore(score);
                totalScore += score;
            } else {
                eq.setCorrectFlag(0);
                eq.setScore(0);
            }
            list.add(eq);
        }
        examRecordQuestionService.saveBatch(list);

        // 3.更新主记录：已完成并回写总分
        ExamRecord record = this.getById(dto.getRecordId());
        if (record != null) {
            record.setScore(totalScore);
            record.setEndTime(LocalDateTime.now());
            record.setSubmitTime(LocalDateTime.now());
            record.setStatus(ExamRecordStatus.FINISHED);
            this.updateById(record);
        }
        return toVO(record);
    }

    private ExamRecordVO toVO(ExamRecord record) {
        if (record == null) {
            return null;
        }
        ExamRecordVO vo = new ExamRecordVO();
        vo.setId(record.getId());
        vo.setExamId(record.getExamId());
        vo.setType(record.getType());
        vo.setScore(record.getScore());
        vo.setStatus(ExamRecordStatus.of(record.getStatus() == null ? null : record.getStatus().getValue()));
        vo.setBeginTime(record.getBeginTime());
        vo.setEndTime(record.getEndTime());
        vo.setSubmitTime(record.getSubmitTime());
        return vo;
    }
}