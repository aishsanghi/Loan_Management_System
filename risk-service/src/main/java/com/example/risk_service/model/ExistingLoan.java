package com.example.risk_service.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "fin1")
public class ExistingLoan {

    @Id
    private String Id;
    private String userId;
    private String phone;
    private String email;
    private String bankName;
    private String loanType;
    private String status;
    private Double emiAmt;
    private Double loanAmt;
}
