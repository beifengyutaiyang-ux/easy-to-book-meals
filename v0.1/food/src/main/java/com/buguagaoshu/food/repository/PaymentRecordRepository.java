package com.buguagaoshu.food.repository;

import com.buguagaoshu.food.data.PaymentRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRecordRepository extends JpaRepository<PaymentRecord, Long> {

    /** 幂等查询：在（订单、付款人）范围内按幂等键查记录 */
    Optional<PaymentRecord> findByOrderIdAndUserIdAndIdempotencyKey(Long orderId, Long userId,
                                                                    String idempotencyKey);

    /** 查订单最新一条指定状态的支付记录 */
    Optional<PaymentRecord> findFirstByOrderIdAndStatusOrderByCreateTimeDesc(Long orderId, Integer status);

    /** 统计订单的成功支付记录数（验收用：必须恒为 0 或 1） */
    long countByOrderIdAndStatus(Long orderId, Integer status);
}
