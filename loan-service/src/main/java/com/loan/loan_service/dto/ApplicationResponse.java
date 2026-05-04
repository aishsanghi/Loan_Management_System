package com.loan.loan_service.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApplicationResponse {
    private String userId;
    private String loanId;
    private String offerId;
    private String kycStatus;
    private Double offeredAmount;
    private Double emiAmount;
    private Double interestRate;
    private Integer tenureMonths;
    private String loanStatus;
    private String message;
    public String riskDecision;
    public String riskReason;
    public Double disposableIncome;
}
