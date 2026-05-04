package com.example.risk_service.model;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "city_costs")
public class CityLivingCost {
    @Id
    private String Id;
    private String city;
    private Double monthlyCost;
}
