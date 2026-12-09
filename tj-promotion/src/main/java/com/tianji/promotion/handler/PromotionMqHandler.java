package com.tianji.promotion.handler;

import com.tianji.common.autoconfigure.mq.MessageEnvelope;
import com.tianji.common.exceptions.BadRequestException;
import com.tianji.common.exceptions.BizIllegalException;
import com.tianji.promotion.domain.dto.UserCouponDTO;
import com.tianji.promotion.service.IUserCouponService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import static com.tianji.common.constants.MqConstants.Exchange.PROMOTION_EXCHANGE;
import static com.tianji.common.constants.MqConstants.Key.COUPON_RECEIVE;

@Slf4j
@Component
@RequiredArgsConstructor
public class PromotionMqHandler {

    private final IUserCouponService userCouponService;
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "coupon.receive.queue",durable = "true"),
            exchange = @Exchange(name = PROMOTION_EXCHANGE, type = ExchangeTypes.TOPIC),
            key = COUPON_RECEIVE
    ))
    public void listenCouponReceiveMessage(MessageEnvelope<UserCouponDTO> envelope) {
        UserCouponDTO uc = envelope.getData();
        log.debug("收到优惠券领取消息，msgId：{}，data：{}", envelope.getMsgId(), uc);
        try {
            userCouponService.checkAndCreateUserCoupon(uc);
        } catch (BadRequestException | BizIllegalException e) {
            // 重复领取/库存不足/券不存在等终态：视为已消费，避免重复投递无限重试
            log.warn("优惠券领取消息处理为终态，msgId：{}，原因：{}", envelope.getMsgId(), e.getMessage());
        }
    }
}