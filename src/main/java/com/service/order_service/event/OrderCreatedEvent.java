package com.service.order_service.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderCreatedEvent(
		Long orderId,
		String userEmail,
		BigDecimal totalAmount,
		Instant createdAt,
		List<Item>items){
	public record Item(Long productId, int quantity, BigDecimal unitPrice) {

}
}