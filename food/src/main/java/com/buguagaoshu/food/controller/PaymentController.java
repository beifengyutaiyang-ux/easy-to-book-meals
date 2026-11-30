package com.buguagaoshu.food.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.buguagaoshu.food.data.OrderData;
import com.buguagaoshu.food.data.PaymentRecord;
import com.buguagaoshu.food.dto.GuestPayRequestDto;
import com.buguagaoshu.food.dto.PayRequestDto;
import com.buguagaoshu.food.dto.ResponseDetails;
import com.buguagaoshu.food.repository.OrderDataRepository;
import com.buguagaoshu.food.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 模拟支付控制器（第四阶段新增）
 * <p>
 * 仅模拟支付，不接真实渠道；不支持退款。
 */
@RestController
@RequestMapping("/api/order")
public class PaymentController {

    private final PaymentService paymentService;
    private final OrderDataRepository orderDataRepository;

    public PaymentController(PaymentService paymentService, OrderDataRepository orderDataRepository) {
        this.paymentService = paymentService;
        this.orderDataRepository = orderDataRepository;
    }

    /** 登录用户支付自己的订单 */
    @SaCheckLogin
    @PostMapping("/pay/{id}")
    public ResponseDetails pay(@PathVariable Long id, @Valid @RequestBody PayRequestDto dto) {
        PaymentRecord record = paymentService.payByUser(id, dto.getRequestId(), dto.getAmount());
        return ResponseDetails.ok().put("data", record);
    }

    /** 游客凭餐桌二维码支付扫码订单 */
    @PostMapping("/guest-pay/{id}")
    public ResponseDetails guestPay(@PathVariable Long id, @Valid @RequestBody GuestPayRequestDto dto) {
        PaymentRecord record = paymentService.payByGuest(id, dto.getQrCodeKey(),
                dto.getRequestId(), dto.getAmount());
        return ResponseDetails.ok().put("data", record);
    }

    /** 查询订单支付状态（仅订单本人） */
    @SaCheckLogin
    @GetMapping("/pay/status/{id}")
    public ResponseDetails payStatus(@PathVariable Long id) {
        Long userId = StpUtil.getLoginIdAsLong();
        OrderData order = orderDataRepository.findById(id)
                .orElseThrow(() -> new com.buguagaoshu.food.exception.BusinessException(404, "订单不存在"));
        PaymentRecord record = paymentService.latestSuccess(id, userId);
        Map<String, Object> data = new HashMap<>();
        data.put("orderId", order.getId());
        data.put("payStatus", order.getPayStatus());
        data.put("payAmount", order.getPayAmount());
        data.put("settleTime", order.getSettleTime());
        data.put("payment", record);
        return ResponseDetails.ok().put("data", data);
    }
}
