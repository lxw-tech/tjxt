package com.tianji.common.autoconfigure.idempotent.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 通用幂等记录表实体（各服务库各建一张 <pre>idempotent_record</pre>）
 */
@Data
@TableName("idempotent_record")
public class IdempotentRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 业务类型，如 mq.consume，与唯一索引配合判重
     */
    private String bizType;

    /**
     * 幂等键，与 biz_type 构成唯一
     */
    private String bizId;

    /**
     * 首次执行结果快照（JSON），重复时原样返回
     */
    private String result;

    /**
     * 首次处理时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}