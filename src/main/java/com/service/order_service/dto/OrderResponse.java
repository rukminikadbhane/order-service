package com.service.order_service.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.service.order_service.entity.Order;
import com.service.order_service.entity.OrderStatus;

public record OrderResponse(Long id, String userEmail, OrderStatus status,
		BigDecimal totalAmount, Instant createdAt, List<OrderItemResponse>items) {
	public static OrderResponse from(Order order) {
		return new OrderResponse(order.getId(), order.getUserEmail(),order.getStatus(),order.getTotalAmount(),order.getCreatedAt(),order.getItems().stream().map(OrderItemResponse:: from).toList());
	}

}
