package com.example.risk_service.repository;

import com.example.risk_service.model.CityLivingCost;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Mono;

public interface CityLivingCostRepository  extends ReactiveMongoRepository<CityLivingCost, String> {
    Mono<CityLivingCost> findByCity(String city);
}
