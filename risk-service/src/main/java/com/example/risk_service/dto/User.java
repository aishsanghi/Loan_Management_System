package com.example.risk_service.dto;

import lombok.Data;

@Data
public class User {
    private String customerId;
    private String name;
    private String email;
    private String phone;
    private String kycStatus;
    private Double annualIncome;
    private String employmentType;
    private String city;
    private Double rateOfInterest;
    private LoanRequestDto loanRequestDto;
}
