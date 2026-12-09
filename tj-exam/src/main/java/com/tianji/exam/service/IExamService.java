package com.tianji.exam.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.exam.domain.dto.AnswerResultDTO;
import com.tianji.exam.domain.dto.ExamFormDTO;
import com.tianji.exam.domain.po.Exam;
import com.tianji.exam.domain.po.QuestionBiz;
import com.tianji.exam.domain.query.ExamRecordPageQuery;
import com.tianji.exam.domain.vo.ExamRecordVO;
import com.tianji.exam.domain.vo.ExamVO;

/**
 * <p>
 * 考试相关服务接口
 * </p>
 *
 * @author author
 * @since 2026-11-05
 */
public interface IExamService extends IService<Exam> {

    /**
     * 根据小节或测试id获取练习/考试
     */
    ExamVO queryExam(ExamFormDTO dto);

    /**
     * 提交考试答案，保存答案信息并返回结果
     */
    ExamRecordVO submitAnswer(AnswerResultDTO dto);

    /**
     * 分页查询我的考试记录
     */
    PageDTO<ExamRecordVO> queryExamRecords(ExamRecordPageQuery query);

    /**
     * 查询考试记录详情
     */
    ExamRecordVO queryExamRecordDetail(Long id);
}