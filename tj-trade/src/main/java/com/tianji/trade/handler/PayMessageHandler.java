package com.tianji.trade.handler;

import com.tianji.common.autoconfigure.idempotent.annotations.Idempotent;
import com.tianji.common.autoconfigure.idempotent.constant.IdempotentConstants;
import com.tianji.common.autoconfigure.idempotent.enums.IdempotentStrategy;
import com.tianji.common.autoconfigure.idempotent.enums.IdempotentType;
import com.tianji.common.autoconfigure.mq.MessageEnvelope;
import com.tianji.common.constants.MqConstants;
import com.tianji.pay.sdk.dto.PayResultDTO;
import com.tianji.pay.sdk.dto.RefundResultDTO;
import com.tianji.trade.domain.dto.OrderDelayQueryDTO;
import com.tianji.trade.service.IOrderService;
import com.tianji.trade.service.IPayService;
import com.tianji.trade.service.IRefundApplyService;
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
public class PayMessageHandler {

    private final IOrderService orderService;
    private final IRefundApplyService refundApplyService;
    private final IPayService payService;

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "trade.pay.success.queue", durable = "true"),
            exchange = @Exchange(name = MqConstants.Exchange.PAY_EXCHANGE, type = ExchangeTypes.TOPIC),
            key = MqConstants.Key.PAY_SUCCESS
    ))
    public void listenPaySuccess(MessageEnvelope<PayResultDTO> envelope){
        PayResultDTO payResult = envelope.getData();
        log.debug("收到支付成功通知，msgId：{}，data：{}", envelope.getMsgId(), payResult);
        orderService.handlePaySuccess(payResult);
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "trade.refund.result.queue", durable = "true"),
            exchange = @Exchange(name = MqConstants.Exchange.PAY_EXCHANGE, type = ExchangeTypes.TOPIC),
            key = MqConstants.Key.REFUND_CHANGE
    ))
    @Idempotent(type = IdempotentType.DB,
            bizType = IdempotentConstants.BIZ_TYPE_MQ_CONSUME,
            key = "mq.consume:#{envelope.msgId}",
            onDuplicate = IdempotentStrategy.RETURN)
    public void listenRefundResult(MessageEnvelope<RefundResultDTO> envelope){
        RefundResultDTO refundResult = envelope.getData();
        log.debug("收到退款变更成功通知，msgId：{}，data：{}", envelope.getMsgId(), refundResult);
        refundApplyService.handleRefundResult(refundResult);
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "trade.delay.order.query", durable = "true"),
            exchange = @Exchange(name = MqConstants.Exchange.TRADE_DELAY_EXCHANGE, delayed = "true", type = ExchangeTypes.TOPIC),
            key = MqConstants.Key.ORDER_DELAY_KEY
    ))
    public void listenOrderDelayQueryMessage(MessageEnvelope<OrderDelayQueryDTO> envelope){
        OrderDelayQueryDTO message = envelope.getData();
        log.debug("收到订单延迟查询通知，msgId：{}，data：{}", envelope.getMsgId(), message);
        payService.queryPayResult(message);
    }
}