package com.tianji.learning.mq;

import com.tianji.api.dto.trade.OrderBasicDTO;
import com.tianji.common.autoconfigure.idempotent.annotations.Idempotent;
import com.tianji.common.autoconfigure.idempotent.constant.IdempotentConstants;
import com.tianji.common.autoconfigure.idempotent.enums.IdempotentStrategy;
import com.tianji.common.autoconfigure.idempotent.enums.IdempotentType;
import com.tianji.common.autoconfigure.mq.MessageEnvelope;
import com.tianji.common.constants.MqConstants;
import com.tianji.common.utils.CollUtils;
import com.tianji.learning.service.ILearningLessonService;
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
public class LessonChangeListener {

    private final ILearningLessonService lessonService;

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "learning.lesson.pay.queue", durable = "true"),
            exchange = @Exchange(name = MqConstants.Exchange.ORDER_EXCHANGE,type = ExchangeTypes.TOPIC),
            key = MqConstants.Key.ORDER_PAY_KEY
    ))
    @Idempotent(type = IdempotentType.DB,
            bizType = IdempotentConstants.BIZ_TYPE_MQ_CONSUME,
            key = "mq.consume:#{envelope.msgId}",
            onDuplicate = IdempotentStrategy.RETURN)
    public void listenLessonPay(MessageEnvelope<OrderBasicDTO> envelope) {
        //1.健壮性处理
        OrderBasicDTO order = envelope.getData();
        if(order == null || order.getUserId() == null || CollUtils.isEmpty(order.getCourseIds())) {
            log.error("接收到目前消息有误，订单数据为空，msgId：{}", envelope.getMsgId());
            return;
        }

        //2.添加课程
        log.debug("监听到用户{}的订单{}，需要添加课程{}到课表中，msgId：{}",order.getUserId(),order.getOrderId(),order.getCourseIds(), envelope.getMsgId());
        lessonService.addUserLessons(order.getUserId(),order.getCourseIds());
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "learning.lesson.refund.queue", durable = "true"),
            exchange = @Exchange(name = MqConstants.Exchange.ORDER_EXCHANGE,type = ExchangeTypes.TOPIC),
            key = MqConstants.Key.ORDER_REFUND_KEY
    ))
    public void RefundDelete(MessageEnvelope<OrderBasicDTO> envelope) {
        //1.健壮性处理
        OrderBasicDTO order = envelope.getData();
        if(order == null || order.getUserId() == null || CollUtils.isEmpty(order.getCourseIds())) {
            log.error("接收到目前消息有误，退款消息为空，msgId：{}", envelope.getMsgId());
            return;
        }
        //2.删除课程
        log.debug("监听到用户{}的退款，需要从课表中删除课程{}，msgId：{}",order.getUserId(),order.getCourseIds(), envelope.getMsgId());
        lessonService.deleteUserLessons(order.getUserId(),order.getCourseIds());
    }
}