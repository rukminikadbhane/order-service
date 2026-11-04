package com.service.order_service.dto;

import java.math.BigDecimal;


import com.service.order_service.entity.OrderItem;

public record OrderItemResponse(Long productId, String productName, BigDecimal unitPrice, int quantity) {
	
	public static OrderItemResponse from(OrderItem item) {
		return new OrderItemResponse(item.getProductId(), item.getProductName(), item.getUnitPrice(), item.getQuantity());
	}

}
