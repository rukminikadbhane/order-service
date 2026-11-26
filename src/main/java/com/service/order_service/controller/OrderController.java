package com.service.order_service.controller;


import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.service.order_service.dto.CreateOrderRequest;
import com.service.order_service.dto.OrderResponse;
import com.service.order_service.service.IdempotentOrderService;
import com.service.order_service.service.OrderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
	
	private final OrderService orderService;
	private final IdempotentOrderService idempotentOrderService;
	
	
	public OrderController(OrderService orderService, IdempotentOrderService idempotentOrderService) {
		super();
		this.orderService = orderService;
		this.idempotentOrderService = idempotentOrderService;
	}
    @PostMapping
    public ResponseEntity<OrderResponse> create(
            @RequestHeader("X-User-Email") String userEmail,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request) {
        IdempotentOrderService.Result result = idempotentOrderService.create(userEmail, idempotencyKey, request);
        if (result.replayed()) {
            return ResponseEntity.ok().header("Idempotent-Replay", "true").body(result.order());
        }
        return ResponseEntity.created(URI.create("/api/orders/" + result.order().id())).body(result.order());
    }
	@GetMapping
	public List<OrderResponse>myOrders(@RequestHeader("X-User-Email") String userEmail){
		return orderService.getMyOrders(userEmail);
	}
	@GetMapping("/{id}")
	public OrderResponse get(@PathVariable Long id, @RequestHeader("X-User-Email") String userEmail) {
		return orderService.getMyOrder(id,userEmail );
	}
	@PostMapping("/{id}/cancel")
	public OrderResponse cancel(@PathVariable Long id, @RequestHeader("X-User-Email") String userEmail) {
		return orderService.cancelOrder(id, userEmail);
	}
	
	}

	

