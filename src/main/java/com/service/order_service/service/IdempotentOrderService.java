package com.service.order_service.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.service.order_service.dto.CreateOrderRequest;
import com.service.order_service.dto.OrderResponse;
import com.service.order_service.entity.IdempotencyRecord;
import com.service.order_service.entity.Order;
import com.service.order_service.repository.IdempotencyRecordRepository;
import com.service.order_service.repository.OrderRepository;


@Service
public class IdempotentOrderService {
	public record Result(OrderResponse order, boolean replayed) {
		
	}
	private final OrderService orderService;
	private final IdempotencyRecordRepository records;
	private final OrderRepository orderRepository;
	
	public IdempotentOrderService(OrderService orderService, IdempotencyRecordRepository records,
			OrderRepository orderRepository) {
		super();
		this.orderService = orderService;
		this.records = records;
		this.orderRepository = orderRepository;
	}
	@Transactional
	public Result create(String userEmail, String key, CreateOrderRequest request) {
		if(key==null || key.isBlank()) {
			return new Result(orderService.createOrder(userEmail, request), false);
			
		}
		 var existing = records.findByUserEmailAndIdempotencyKey(userEmail, key);
	        if (existing.isPresent()) {
	            Order order = orderRepository.findById(existing.get().getOrderId()).orElseThrow();
	            return new Result(OrderResponse.from(order), true);
	        }
			OrderResponse created=orderService.createOrder(userEmail, request);
			records.save(new IdempotencyRecord(userEmail, key, created.id()));
			return new Result(created, false);
		
	}
	
}
