package com.service.order_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.service.order_service.dto.ProductResponse;
import com.service.order_service.dto.StockRequest;

@FeignClient(name="product-service", fallbackFactory=ProductClientFallbackFactory.class)
public interface ProductClient {
	
	@GetMapping("/api/products/{id}")
	ProductResponse getProduct(@PathVariable("id") Long id);
	@PostMapping("/api/products/{id}/reduce-stock")
	ProductResponse reduceStock(@PathVariable("id") Long id, @RequestBody StockRequest request);
	@PostMapping("/api/products/{id}/restore-stock")
	ProductResponse restoreStock(@PathVariable("id") Long id, @RequestBody StockRequest request);

}
