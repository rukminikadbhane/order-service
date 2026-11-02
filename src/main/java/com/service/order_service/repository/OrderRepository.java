package com.service.order_service.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.service.order_service.entity.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {
	List<Order>findByUserEmailOrderByCreatedAtDesc(String userEmail);

}
