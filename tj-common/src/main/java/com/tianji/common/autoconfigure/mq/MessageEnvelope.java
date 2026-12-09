package com.tianji.common.autoconfigure.mq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 消息统一信封，所有 MQ 消息的载体
 * @param <T> 业务数据类型
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MessageEnvelope<T> {

    /**
     * 消息唯一标识，用于消费端幂等判重
     */
    private String msgId;

    /**
     * 链路追踪 ID，与消息头 requestId 保持一致
     */
    private String traceId;

    /**
     * 消息发送时间（毫秒时间戳）
     */
    private Long sendTime;

    /**
     * 业务数据
     */
    private T data;
}