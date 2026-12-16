
package com.service.order_service.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.service.order_service.entity.IdempotencyRecord;

public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, Long>{
	Optional<IdempotencyRecord>findByUserEmailAndIdempotencyKey(String userEmail, String idempotencyKey);

}
