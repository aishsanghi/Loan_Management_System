package com.example.risk_service.repository;

import com.example.risk_service.model.ExistingLoan;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;

public interface ExistingLoanRepository extends ReactiveMongoRepository<ExistingLoan,String> {
    Flux<ExistingLoan> findByUserIdAndStatus(String userId,String status);
}
