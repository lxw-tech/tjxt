package com.tianji.exam.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.exceptions.BadRequestException;
import com.tianji.common.utils.BeanUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.exam.domain.dto.AnswerResultDTO;
import com.tianji.exam.domain.dto.ExamFormDTO;
import com.tianji.exam.domain.po.*;
import com.tianji.exam.domain.query.ExamRecordPageQuery;
import com.tianji.exam.domain.vo.ExamQuestionVO;
import com.tianji.exam.domain.vo.ExamRecordVO;
import com.tianji.exam.domain.vo.ExamVO;
import com.tianji.exam.enums.ExamRecordStatus;
import com.tianji.exam.mapper.ExamMapper;
import com.tianji.exam.mapper.ExamRecordMapper;
import com.tianji.exam.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 * 考试相关服务实现类
 * </p>
 *
 * @author author
 * @since 2026-11-05
 */
@Service
@RequiredArgsConstructor
public class ExamServiceImpl extends ServiceImpl<ExamMapper, Exam> implements IExamService {

    private final IQuestionBizService questionBizService;

    private final IQuestionService questionService;

    private final IQuestionDetailService  questionDetailService;

    private final IExamRecordQuestionService  examRecordQuestionService;

    private final IExamRecordService examRecordService;

    @Override
    public ExamVO queryExam(ExamFormDTO dto) {
        ExamVO vo = new ExamVO();
        Exam one = lambdaQuery().eq(Exam::getBizId, dto.getBizId())
                .eq(Exam::getType, dto.getType()).one();
        if(one == null){
            throw new BadRequestException("考试不存在");
        }
        vo.setId(one.getId());
        vo.setName(one.getName());
        vo.setDuration(one.getDuration());
        vo.setType(one.getType());
        vo.setTotalScore(one.getTotalScore());
        List<Long> questionIds = questionBizService.lambdaQuery()
                .eq(QuestionBiz::getBizId, dto.getBizId())
                .list().stream().map(QuestionBiz::getQuestionId).collect(Collectors.toList());

        List<ExamQuestionVO> questions = new ArrayList<>();
        for (Long questionId : questionIds) {
            Question question = questionService.lambdaQuery().eq(Question::getId, questionId).one();
            QuestionDetail questionDetail = questionDetailService
                    .lambdaQuery().eq(QuestionDetail::getId, questionId).one();
            ExamQuestionVO questionVo = new ExamQuestionVO();
            questionVo.setId(questionId);
            questionVo.setName(question.getName());
            questionVo.setType(question.getType());
            questionVo.setOptions(questionDetail.getOptions());
            questions.add(questionVo);
        }
        vo.setQuestions(questions);
        return vo;
    }

    @Override
    public ExamRecordVO submitAnswer(AnswerResultDTO dto) {
        // 保存作答明细、自动判分并更新考试记录状态，返回作答结果
        return examRecordService.submitExamRecord(dto);
    }

    @Override
    public PageDTO<ExamRecordVO> queryExamRecords(ExamRecordPageQuery query) {
        Page<ExamRecord> page = examRecordService.lambdaQuery()
                .eq(ExamRecord::getUserId,UserContext.getUser())
                .eq(query.getType() != null, ExamRecord::getType, query.getType())
                .eq(query.getStatus() != null, ExamRecord::getStatus, query.getStatus())
                .page(query.toMpPageDefaultSortByCreateTimeDesc());
        List<ExamRecord> records = page.getRecords();
        if(records == null || records.isEmpty()){
            return PageDTO.empty(page);
        }
        List<ExamRecordVO> voList = new ArrayList<>(records.size());
        //查询考试名称
        Set<Long> examIds = records.stream().map(ExamRecord::getExamId).collect(Collectors.toSet());
        List<Exam> examList = lambdaQuery().in(Exam::getId, examIds).list();
        Map<Long, String> examName = examList.stream().collect(Collectors.toMap(Exam::getId, Exam::getName));
        for (ExamRecord record : records) {
            ExamRecordVO vo = BeanUtils.copyBean(record, ExamRecordVO.class);
            vo.setStatus(ExamRecordStatus.of(record.getStatus() == null ? null : record.getStatus().getValue()));
            vo.setExamName(examName.get(record.getExamId()));
            voList.add(vo);
        }
        return PageDTO.of(page, voList);
    }

    @Override
    public ExamRecordVO queryExamRecordDetail(Long id) {
        Long userId = UserContext.getUser();
        ExamRecord one = examRecordService.lambdaQuery()
                .eq(ExamRecord::getUserId, userId)
                .eq(ExamRecord::getId, id).one();
        if(one == null){
            throw new BadRequestException("考试记录不存在");
        }
        ExamRecordVO vo = BeanUtils.copyBean(one, ExamRecordVO.class);
        vo.setStatus(ExamRecordStatus.of(one.getStatus() == null ? null : one.getStatus().getValue()));
        Exam exam = getById(one.getExamId());
        if(exam == null){
            throw new BadRequestException("考试不存在");
        }
        vo.setExamName(exam.getName());
        return vo;
    }
}