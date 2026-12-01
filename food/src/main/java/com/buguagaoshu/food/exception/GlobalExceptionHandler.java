package com.buguagaoshu.food.exception;

import cn.dev33.satoken.exception.SaTokenException;
import com.buguagaoshu.food.dto.ResponseDetails;
import com.buguagaoshu.food.enums.ReturnCodeEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@RestControllerAdvice(basePackages = {"com.buguagaoshu.food.controller"})
public class GlobalExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseDetails handleBusinessException(BusinessException e) {
        logger.warn("业务异常: {}", e.getMessage());
        return ResponseDetails.ok(e.getCode(), e.getMessage());
    }

    /**
     * B2 阶段一修正轮：请求体绑定失败。
     * 反序列化期间抛出的 BusinessException（如菜品信息数组含非字符串元素）会被
     * Jackson 包一层再由 Spring 包一层，默认会落到通用异常处理变成 500“系统内部错误”，
     * 明确的校验信息就丢了。这里沿原因链找回 BusinessException，原样返回其 code 与
     * message；找不到的按 400“请求数据格式不正确”返回。
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseDetails handleNotReadableException(HttpMessageNotReadableException e) {
        Throwable cause = e.getCause();
        while (cause != null) {
            if (cause instanceof BusinessException businessException) {
                logger.warn("请求数据校验失败: {}", businessException.getMessage());
                return ResponseDetails.ok(businessException.getCode(), businessException.getMessage());
            }
            cause = cause.getCause();
        }
        logger.warn("请求数据格式不正确: {}", e.getMessage());
        return ResponseDetails.ok(400, "请求数据格式不正确");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseDetails handleIllegalArgumentException(IllegalArgumentException e) {
        logger.warn("参数异常: {}", e.getMessage());
        return ResponseDetails.ok(400, e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseDetails handleException(Exception e) {
        logger.error("系统异常: ", e);
        return ResponseDetails.ok(ReturnCodeEnum.FAIL.getCode(), "系统内部错误");
    }

    @ExceptionHandler(SaTokenException.class)
    public ResponseDetails handSaTokenException(SaTokenException e) {
        logger.info("账号登录或权限异常：{} {}", e.getMessage(), e.getCode());
        return ResponseDetails.ok(ReturnCodeEnum.FORBIDDEN);
    }
}
