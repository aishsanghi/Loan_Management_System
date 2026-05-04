package com.loan.kyc_service.producer;
import com.loan.kyc_service.dto.KycVerifiedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component

public class KycVerifiedProducer {
    @Autowired
    private KafkaTemplate<String, KycVerifiedEvent> kafkaTemplate;

    @Value("${kyc.verified.topic}")
    private String verifiedTopic;

    public void publishResult(String userId, String status, String message) {
        KycVerifiedEvent event = new KycVerifiedEvent(userId, status, message);
        kafkaTemplate.send(verifiedTopic, userId, event);
        log.info("KYC Service published result to User Service — userId: {} status: {}",
                userId, status);
    }
}
