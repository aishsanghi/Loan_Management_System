package com.example.risk_service.dto;

import lombok.Data;

@Data
public class RiskResponse {
    private String userId;
    private String decision;
    private String reason;
    private Double monthlyIncome;
    private Double costOfLiving;
    private Double existingEmiTotal;
    private Double newEmi;
    private Double disposableIncome;
    private Double minimumRequired;
}
