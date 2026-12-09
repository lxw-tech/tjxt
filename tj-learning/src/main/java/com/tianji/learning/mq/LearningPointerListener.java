package com.tianji.learning.mq;

import com.tianji.common.autoconfigure.mq.MessageEnvelope;
import com.tianji.common.constants.MqConstants;
import com.tianji.learning.enums.PointsRecordType;
import com.tianji.learning.mq.message.SignInMessage;
import com.tianji.learning.service.IPointsRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LearningPointerListener {

    private final IPointsRecordService pointsService;

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "qa.points.queue",durable = "true"),
            exchange = @Exchange(name = MqConstants.Exchange.LEARNING_EXCHANGE,type = ExchangeTypes.TOPIC),
            key = MqConstants.Key.WRITE_REPLY
    ))
    public void listenWriteReplyMessage(MessageEnvelope<Long> envelope) {
        Long userId = envelope.getData();
        log.debug("收到写回答积分消息，msgId：{}，userId：{}", envelope.getMsgId(), userId);
        pointsService.addPointsRecord(userId,5, PointsRecordType.QA);
    }


    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "sign.points.queue",durable = "true"),
            exchange = @Exchange(name = MqConstants.Exchange.LEARNING_EXCHANGE,type = ExchangeTypes.TOPIC),
            key = MqConstants.Key.SIGN_IN
    ))
    public void listenSignInMessage(MessageEnvelope<SignInMessage> envelope) {
        SignInMessage message = envelope.getData();
        log.debug("收到签到积分消息，msgId：{}，data：{}", envelope.getMsgId(), message);
        pointsService.addPointsRecord(message.getUserId(),message.getPoints(), PointsRecordType.SIGN);
    }
}