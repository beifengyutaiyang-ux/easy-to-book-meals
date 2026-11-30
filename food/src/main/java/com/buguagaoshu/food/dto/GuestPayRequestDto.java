package com.buguagaoshu.food.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 模拟支付请求（游客扫码订单）
 * <p>
 * 凭餐桌 qrCodeKey 校验身份，与 guest-create / guest-current 同一信任模型。
 */
@Data
public class GuestPayRequestDto {

    @NotBlank(message = "requestId不能为空")
    private String requestId;

    @NotBlank(message = "餐桌二维码标识不能为空")
    private String qrCodeKey;

    /** 可选：仅校验，不作扣款依据 */
    private BigDecimal amount;
}
