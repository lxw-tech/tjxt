package com.tianji.common.autoconfigure.idempotent.constant;

/**
 * 幂等组件常量
 *
 * <p>biz_type 口径汇总表（对应设计文档 §二.3）：各服务必须复用这里的常量，
 * 禁止自定义任意字符串，避免撞键/歧义。
 */
public interface IdempotentConstants {

    /**
     * 公共结果缓存 key 后缀（Redis RETURN 语义下拼接在占位键后）
     */
    String RESULT_KEY_SUFFIX = ":result";

    /**
     * Redis 占位键前缀
     */
    String KEY_PREFIX = "idem:";

    /**
     * 叠加分布式锁时的锁 key 前缀
     */
    String LOCK_KEY_PREFIX = "idem:lock:";

    /**
     * 前端/移动端提交换提交防重
     */
    String BIZ_TYPE_HTTP_SUBMIT = "http.submit";

    /**
     * MQ 消费通用判重
     */
    String BIZ_TYPE_MQ_CONSUME = "mq.consume";

    /**
     * 支付回调幂等
     */
    String BIZ_TYPE_PAY_NOTIFY = "pay.notify";

    /**
     * 退款回调幂等
     */
    String BIZ_TYPE_REFUND_NOTIFY = "refund.notify";

    /**
     * 优惠券/兑换码领取幂等
     */
    String BIZ_TYPE_COUPON_RECEIVE = "coupon.receive";

    /**
     * 签到幂等
     */
    String BIZ_TYPE_SIGN_IN = "sign.in";
}