package com.service.order_service.event;

import java.math.BigDecimal;

public record PaymentResultEvent(Long orderId, String status, String reason, BigDecimal amount) {

}
