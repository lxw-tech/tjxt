package com.tianji.message.handler;

import com.tianji.api.dto.sms.SmsInfoDTO;
import com.tianji.common.autoconfigure.idempotent.annotations.Idempotent;
import com.tianji.common.autoconfigure.idempotent.constant.IdempotentConstants;
import com.tianji.common.autoconfigure.idempotent.enums.IdempotentStrategy;
import com.tianji.common.autoconfigure.idempotent.enums.IdempotentType;
import com.tianji.common.autoconfigure.mq.MessageEnvelope;
import com.tianji.common.constants.MqConstants;
import com.tianji.message.service.ISmsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SmsMessageHandler {

    private final ISmsService smsService;

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "sms.message.queue", durable = "true"),
            exchange = @Exchange(MqConstants.Exchange.SMS_EXCHANGE),
            key = MqConstants.Key.SMS_MESSAGE
    ))
    @Idempotent(type = IdempotentType.DB,
            bizType = IdempotentConstants.BIZ_TYPE_MQ_CONSUME,
            key = "mq.consume:#{envelope.msgId}",
            onDuplicate = IdempotentStrategy.RETURN)
    public void listenSmsMessage(MessageEnvelope<SmsInfoDTO> envelope){
        SmsInfoDTO smsInfoDTO = envelope.getData();
        log.debug("收到短信发送消息，msgId：{}，data：{}", envelope.getMsgId(), smsInfoDTO);
        smsService.sendMessage(smsInfoDTO);
    }
}