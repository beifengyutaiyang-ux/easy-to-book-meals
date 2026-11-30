package com.buguagaoshu.food.data;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 支付记录（第四阶段模拟支付新增）
 * <p>
 * 一条记录对应一次支付尝试。同一订单可以有多条记录（失败/重试），
 * 但成功记录最多一条，由 PaymentService 的悲观锁 + CAS 更新保证。
 * 幂等键在（订单、付款人）范围内唯一，不同用户/订单互不影响。
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "payment_record_table",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_payment_no", columnNames = {"paymentNo"}),
                @UniqueConstraint(name = "uk_payment_idempotency",
                        columnNames = {"orderId", "userId", "idempotencyKey"})
        },
        indexes = {
                @Index(name = "idx_payment_order", columnList = "orderId"),
                @Index(name = "idx_payment_store", columnList = "storeId")
        })
public class PaymentRecord {

    /** 待支付 */
    public static final int STATUS_PENDING = 0;
    /** 支付成功 */
    public static final int STATUS_SUCCESS = 1;
    /** 已退款（本阶段仅保留状态，不实现退款流程） */
    public static final int STATUS_REFUNDED = 2;
    /** 支付失败 */
    public static final int STATUS_FAILED = 3;

    /** 模拟支付渠道 */
    public static final String CHANNEL_MOCK = "MOCK";

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    /** 支付单号（唯一） */
    @Column(nullable = false, length = 40)
    private String paymentNo;

    /** 关联订单 ID（逻辑外键 → order_table.id） */
    @Column(nullable = false)
    private Long orderId;

    /** 冗余订单号，便于对账 */
    private String orderNo;

    /** 冗余门店 ID，便于按店统计 */
    private Long storeId;

    /** 付款人用户 ID（游客订单为游客用户 ID） */
    @Column(nullable = false)
    private Long userId;

    /** 支付金额，成功时必须等于订单当时 payAmount */
    @Column(nullable = false)
    private BigDecimal amount;

    /** 支付渠道：MOCK（预留 WECHAT/ALIPAY） */
    private String channel = CHANNEL_MOCK;

    /** 支付状态：0 待支付 / 1 成功 / 2 已退款 / 3 失败 */
    private Integer status = STATUS_PENDING;

    /** 客户端幂等键（必填），与 orderId+userId 组成唯一约束 */
    private String idempotencyKey;

    /** 支付成功时间（毫秒时间戳） */
    private Long payTime;

    private Long createTime;

    private Long updateTime;
}
