package com.tianji.exam.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.exam.domain.po.ExamRecordQuestion;
import com.tianji.exam.mapper.ExamRecordQuestionMapper;
import com.tianji.exam.service.IExamRecordQuestionService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 考试记录明细服务实现类
 * </p>
 *
 * @author author
 * @since 2026-11-05
 */
@Service
public class ExamRecordQuestionServiceImpl
        extends ServiceImpl<ExamRecordQuestionMapper, ExamRecordQuestion>
        implements IExamRecordQuestionService {
}