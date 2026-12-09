package com.tianji.exam.constants;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.tianji.common.enums.BaseEnum;
import lombok.Getter;

@Getter
public enum QuestionType implements BaseEnum {
    // 1：单选题，2：多选题，3：不定向选择题，4：判断题，5：主观题
    RADIO(1, "单选题"),
    MULTI(2, "多选题"),
    UNCERTAINTY(3, "不定向选择题"),
    JUDGE(4, "判断题"),
    SUBJECTIVE(5, "主观题"),
    ;

    @JsonValue
    @EnumValue
    private final int value;

    private final String desc;

    QuestionType(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static QuestionType of(Integer value) {
        if (value == null) {
            return null;
        }
        for (QuestionType type : values()) {
            if (type.equalsValue(value)) {
                return type;
            }
        }
        return null;
    }
}