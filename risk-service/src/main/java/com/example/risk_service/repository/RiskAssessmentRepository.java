package com.example.risk_service.repository;

import com.example.risk_service.model.RiskAssessment;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

public interface RiskAssessmentRepository extends ReactiveCrudRepository<RiskAssessment, Long> {
    Mono<RiskAssessment> findTopByUserIdOrderByAssessedAtDesc(String userId);
}