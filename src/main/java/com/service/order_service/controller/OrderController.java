package com.service.order_service.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.service.order_service.client.ProductClient;
import com.service.order_service.dto.ProductResponse;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
	
	private final ProductClient productClient;

	public OrderController(ProductClient productClient) {
		this.productClient = productClient;
	}
	
	@GetMapping("/check-product/{id}")
	public ProductResponse checkProduct(@PathVariable Long id) {
		return productClient.getProduct(id);
	}
	

	
}
