package com.tianji.exam.domain.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tianji.exam.enums.ExamRecordStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 考试记录表
 * </p>
 *
 * @author author
 * @since 2026-11-05
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("exam_record")
public class ExamRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 考试记录id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 考试id
     */
    private Long examId;

    /**
     * 小节id
     */
    private Long bizId;

    /**
     * 类型，1：练习，2：考试/测试
     */
    private Integer type;

    /**
     * 状态，1：未开始，2：进行中，3：已完成
     */
    private ExamRecordStatus status;

    /**
     * 得分
     */
    private Integer score;

    /**
     * 考试开始时间
     */
    private LocalDateTime beginTime;

    /**
     * 考试结束时间
     */
    private LocalDateTime endTime;

    /**
     * 交卷时间
     */
    private LocalDateTime submitTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}