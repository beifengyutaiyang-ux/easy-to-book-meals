package com.buguagaoshu.food.service;

import cn.dev33.satoken.stp.StpUtil;
import com.buguagaoshu.food.data.DiningTable;
import com.buguagaoshu.food.data.OrderData;
import com.buguagaoshu.food.data.OrderItem;
import com.buguagaoshu.food.data.PaymentRecord;
import com.buguagaoshu.food.enums.OrderStatus;
import com.buguagaoshu.food.enums.PayStatus;
import com.buguagaoshu.food.exception.BusinessException;
import com.buguagaoshu.food.repository.DiningTableRepository;
import com.buguagaoshu.food.repository.OrderDataRepository;
import com.buguagaoshu.food.repository.OrderItemRepository;
import com.buguagaoshu.food.repository.PaymentRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 模拟支付服务（第四阶段新增）
 * <p>
 * 校验顺序（按审查修订方案固定，不可随意调整）：
 * 1. 验证付款人身份（登录态 / 游客二维码）
 * 2. 查询订单并验证付款人对该订单的操作权
 * 3. 对订单行加悲观写锁，串行化并发支付
 * 4. 在（订单、付款人）范围内检查 requestId 幂等
 * 5. 检查订单是否已支付（已支付直接返回原成功记录）
 * 6. 检查订单状态、结算标记与金额
 * 7. 同事务内创建支付记录 + CAS 更新订单支付状态
 * 8. CAS 失败则整事务回滚，不留半成功状态
 * <p>
 * 本阶段仅模拟支付：不接真实渠道、不支持退款。
 */
@Service
public class PaymentService {

    private static final Logger logger = LoggerFactory.getLogger(PaymentService.class);

    private final OrderDataRepository orderDataRepository;
    private final PaymentRecordRepository paymentRecordRepository;
    private final OrderItemRepository orderItemRepository;
    private final DiningTableRepository diningTableRepository;
    private final CouponService couponService;

    public PaymentService(OrderDataRepository orderDataRepository,
                          PaymentRecordRepository paymentRecordRepository,
                          OrderItemRepository orderItemRepository,
                          DiningTableRepository diningTableRepository,
                          CouponService couponService) {
        this.orderDataRepository = orderDataRepository;
        this.paymentRecordRepository = paymentRecordRepository;
        this.orderItemRepository = orderItemRepository;
        this.diningTableRepository = diningTableRepository;
        this.couponService = couponService;
    }

    /** 登录用户支付自己的订单 */
    @Transactional(rollbackFor = Exception.class)
    public PaymentRecord payByUser(Long orderId, String requestId, BigDecimal clientAmount) {
        // 1. 身份：登录态由控制器 @SaCheckLogin 保证，这里取登录用户
        Long userId = StpUtil.getLoginIdAsLong();
        // 2. 订单与权限（未加锁的预检；加锁后还会复检归属）
        OrderData preview = orderDataRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(404, "订单不存在"));
        if (!userId.equals(preview.getUserId())) {
            throw new BusinessException(403, "无权支付该订单");
        }
        return doPay(orderId, userId, requestId, clientAmount);
    }

    /** 游客凭餐桌二维码支付扫码订单 */
    @Transactional(rollbackFor = Exception.class)
    public PaymentRecord payByGuest(Long orderId, String qrCodeKey, String requestId, BigDecimal clientAmount) {
        // 1+2. 身份与权限：订单所属餐桌的 qrCodeKey 必须与请求一致
        OrderData preview = orderDataRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(404, "订单不存在"));
        if (preview.getTableId() == null) {
            throw new BusinessException(400, "该订单不是扫码堂食订单");
        }
        DiningTable table = diningTableRepository.findById(preview.getTableId())
                .orElseThrow(() -> new BusinessException(404, "餐桌不存在"));
        if (!qrCodeKey.equals(table.getQrCodeKey())) {
            throw new BusinessException(403, "二维码标识不匹配，无权支付该订单");
        }
        // 游客订单的付款人即订单挂载的游客用户
        return doPay(orderId, preview.getUserId(), requestId, clientAmount);
    }

    // 注意：事务由 payByUser / payByGuest 的 @Transactional 提供（同类自调用不走代理，
    // 故事务注解必须加在入口方法上）
    public PaymentRecord doPay(Long orderId, Long payerUserId, String requestId, BigDecimal clientAmount) {
        if (requestId == null || requestId.isBlank()) {
            throw new BusinessException(400, "requestId不能为空");
        }
        // 3. 悲观写锁加载订单
        OrderData order = orderDataRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new BusinessException(404, "订单不存在"));
        if (!payerUserId.equals(order.getUserId())) {
            throw new BusinessException(403, "无权支付该订单");
        }
        // 4. 幂等：同订单同付款人同 requestId 已成功，直接返回原记录
        var existing = paymentRecordRepository
                .findByOrderIdAndUserIdAndIdempotencyKey(orderId, payerUserId, requestId);
        if (existing.isPresent() && existing.get().getStatus() == PaymentRecord.STATUS_SUCCESS) {
            return existing.get();
        }
        // 5. 终态订单拒绝新的支付请求（同 requestId 的重试已在第 4 步返回原记录）
        OrderStatus status = OrderStatus.fromCode(order.getStatus());
        if (status == OrderStatus.CANCELLED) {
            throw new BusinessException(400, "订单已取消，无法支付");
        }
        if (status == OrderStatus.COMPLETED) {
            throw new BusinessException(400, "订单已完成，无法支付");
        }
        // 6. 已支付：返回已有成功记录（接口级幂等，不重复生成）
        if (order.getPayStatus() != null && order.getPayStatus() == PayStatus.PAID.getCode()) {
            return paymentRecordRepository
                    .findFirstByOrderIdAndStatusOrderByCreateTimeDesc(orderId, PaymentRecord.STATUS_SUCCESS)
                    .orElseThrow(() -> new BusinessException(500, "订单已支付但支付记录缺失"));
        }
        // 7. 结算标记 / 出餐 / 金额校验
        if (order.getSettleTime() == null) {
            throw new BusinessException(400, "订单尚未结算，无法支付");
        }
        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);
        boolean hasUnserved = items.stream().anyMatch(i -> i.getStatus() != null
                && i.getStatus() == OrderItem.STATUS_NORMAL
                && (i.getServed() == null || i.getServed() == 0));
        if (hasUnserved) {
            throw new BusinessException(400, "菜品尚未全部出餐，无法支付");
        }
        BigDecimal payAmount = order.getPayAmount() == null ? BigDecimal.ZERO : order.getPayAmount();
        if (clientAmount != null && clientAmount.compareTo(payAmount) != 0) {
            throw new BusinessException(400, "支付金额与订单应付金额不一致");
        }
        // 7.5 第六阶段：支付时核销优惠券（与收款同事务，保证原子一致）
        // 券已被其他订单核销时 use() 抛错，整个支付事务回滚：不留支付记录、
        // 不更新支付状态、券状态不变。锁顺序为 订单行锁 → 券行锁，与 completeOrder
        // 路径（不预先锁订单、只锁券）不存在反向获取，无死锁环。
        if (order.getCouponCode() != null && !order.getCouponCode().isBlank()) {
            couponService.use(order.getStoreId(), order.getCouponCode(), order.getId(),
                    order.getOrderNo(), order.getContactPhone());
        }
        // 8. 写支付记录 + CAS 更新订单支付状态
        long now = System.currentTimeMillis();
        PaymentRecord record = new PaymentRecord();
        record.setPaymentNo("MP" + now + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000)));
        record.setOrderId(order.getId());
        record.setOrderNo(order.getOrderNo());
        record.setStoreId(order.getStoreId());
        record.setUserId(payerUserId);
        record.setAmount(payAmount);
        record.setChannel(PaymentRecord.CHANNEL_MOCK);
        record.setStatus(PaymentRecord.STATUS_SUCCESS);
        record.setIdempotencyKey(requestId);
        record.setPayTime(now);
        record.setCreateTime(now);
        record.setUpdateTime(now);
        paymentRecordRepository.save(record);

        int updated = orderDataRepository.markPaidIfUnpaid(orderId);
        if (updated != 1) {
            // 9. CAS 失败：抛错回滚，支付记录一并回滚，不留半成功状态
            throw new BusinessException(409, "订单支付状态已变更，请刷新后重试");
        }
        logger.info("模拟支付成功: paymentNo={}, orderNo={}, amount={}",
                record.getPaymentNo(), order.getOrderNo(), payAmount);
        return record;
    }

    /** 支付状态查询（仅订单本人） */
    public PaymentRecord latestSuccess(Long orderId, Long userId) {
        OrderData order = orderDataRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(404, "订单不存在"));
        if (!userId.equals(order.getUserId())) {
            throw new BusinessException(403, "无权查看该订单支付状态");
        }
        return paymentRecordRepository
                .findFirstByOrderIdAndStatusOrderByCreateTimeDesc(orderId, PaymentRecord.STATUS_SUCCESS)
                .orElse(null);
    }
}
