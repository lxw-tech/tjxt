package com.tianji.exam.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.tianji.exam.domain.dto.AnswerResultDTO;
import com.tianji.exam.domain.dto.ExamRecordFormDTO;
import com.tianji.exam.domain.po.ExamRecord;
import com.tianji.exam.domain.vo.ExamRecordVO;

/**
 * <p>
 * 考试记录服务接口
 * </p>
 *
 * @author author
 * @since 2026-11-05
 */
public interface IExamRecordService extends IService<ExamRecord> {

    /**
     * 新增考试记录，返回考试记录id
     */
    Long addExamRecord(ExamRecordFormDTO dto);

    /**
     * 提交考试记录
     */
    ExamRecordVO submitExamRecord(AnswerResultDTO dto);
}