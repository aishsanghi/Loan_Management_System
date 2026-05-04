package com.loan.kyc_service.dto;

import lombok.Data;

@Data
public class KycPartialResponse {
    private String userId;
    private String kycId;
    private String status;
    private String message;
}
