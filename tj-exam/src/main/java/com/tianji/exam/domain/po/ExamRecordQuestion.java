package com.tianji.exam.domain.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 考试逐题作答明细表
 * </p>
 *
 * @author author
 * @since 2026-11-05
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("exam_record_question")
public class ExamRecordQuestion implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 考试记录id
     */
    private Long recordId;

    /**
     * 题目id
     */
    private Long questionId;

    /**
     * 用户答案
     */
    private String answer;

    /**
     * 该题得分
     */
    private Integer score;

    /**
     * 是否正确，0：错，1：对
     */
    private Integer correctFlag;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}