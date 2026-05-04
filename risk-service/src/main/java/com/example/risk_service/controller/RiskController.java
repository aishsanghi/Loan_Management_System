package com.example.risk_service.controller;

import com.example.risk_service.dto.RiskResponse;
import com.example.risk_service.service.RiskService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/risk")
@RequiredArgsConstructor
public class RiskController {
    private final RiskService riskService;

    @PostMapping("/assess/{userId}")
    public Mono<RiskResponse> assessRisk(@PathVariable String userId) {
        return riskService.assessRisk(userId);
    }
}
