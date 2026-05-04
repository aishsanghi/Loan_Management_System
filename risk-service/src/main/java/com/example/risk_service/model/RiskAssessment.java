package com.example.risk_service.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;


@Document(collection = "risk_assessments")
@Data
public class RiskAssessment {
    @Id
    private String id;
    private String userId;
    private Double monthlyIncome;
    private Double costOfLiving;
    private Double existingEmiTotal;
    private Double newEmi;
    private Double disposableIncome;
    private Double minimumRequired;
    private String decision;      // APPROVED / REJECTED
    private String reason;
    private LocalDateTime assessedAt;
}
