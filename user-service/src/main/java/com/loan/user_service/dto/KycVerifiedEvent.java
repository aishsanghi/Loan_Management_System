package com.loan.user_service.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class KycVerifiedEvent {
    private String userId;
    private String status;
    private String message;
}
