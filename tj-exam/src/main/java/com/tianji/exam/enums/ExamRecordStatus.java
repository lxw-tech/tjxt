package com.tianji.exam.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.tianji.common.enums.BaseEnum;
import lombok.Getter;

/**
 * <p>
 * 考试记录状态
 * </p>
 *
 * @author author
 * @since 2026-11-05
 */
@Getter
public enum ExamRecordStatus implements BaseEnum {
    UNSTARTED(1, "未开始"),
    IN_PROGRESS(2, "进行中"),
    FINISHED(3, "已完成"),
    ;

    @EnumValue
    private final int value;

    private final String desc;

    ExamRecordStatus(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    public static ExamRecordStatus of(Integer value) {
        if (value == null) {
            return null;
        }
        for (ExamRecordStatus status : values()) {
            if (status.equalsValue(value)) {
                return status;
            }
        }
        return null;
    }
}