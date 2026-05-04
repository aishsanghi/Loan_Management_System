package com.loan.kyc_service.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class KycVerificationEvent {
    private String userId;
    private String kycId;
    private String aadhaarNumber;
    private String panNumber;
}
