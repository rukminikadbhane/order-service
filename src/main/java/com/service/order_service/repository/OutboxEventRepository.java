package com.service.order_service.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.service.order_service.entity.OutboxEvent;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long>{
	List<OutboxEvent>findTop50BySentAtIsNullOrderByIdAsc();

}
