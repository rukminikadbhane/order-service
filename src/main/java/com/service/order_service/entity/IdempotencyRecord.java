package com.service.order_service.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "idempotency_records", uniqueConstraints = @UniqueConstraint(columnNames = { "user_email", "idempotency_key" }))
public class IdempotencyRecord {

	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	private Long id;
	
	@Column(name="user_email", nullable=false)
	private String userEmail;
	
	@Column(name="idempotency_key", nullable=false, length=100)
	private String idempotencyKey;
	
	@Column(name="order_id",  nullable=false)
	private Long orderId;
	@Column(name="created_at", nullable=false)
	private Instant createdAt=Instant.now();
	
	protected IdempotencyRecord() {
		
	}
	public IdempotencyRecord(String userEmail, String idempotencyKey, Long orderId) {
	this.userEmail=userEmail;
	this.idempotencyKey=idempotencyKey;
	this.orderId=orderId;
	}
	
	public Long getOrderId() {
		return orderId;
	}
	

}
