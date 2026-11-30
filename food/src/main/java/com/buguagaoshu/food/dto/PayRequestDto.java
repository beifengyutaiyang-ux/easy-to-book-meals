package com.buguagaoshu.food.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 模拟支付请求（登录订单）
 * <p>
 * requestId 必填，作为幂等键；amount 可选，仅作一致性校验，
 * 实际支付金额永远以服务端订单的 payAmount 为准。
 */
@Data
public class PayRequestDto {

    @NotBlank(message = "requestId不能为空")
    private String requestId;

    /** 可选：客户端看到的应付金额，仅校验，不作扣款依据 */
    private BigDecimal amount;
}
