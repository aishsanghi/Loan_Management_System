package com.loan.user_service.producer;

import com.loan.user_service.dto.KycServiceRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class KycCompleteVerifiProducer {

    @Autowired
    private  KafkaTemplate<String, KycServiceRequest> kafkaTemplate;

    @Value("${kyc.complete.topic}")
    private String topic;

    public void publishCompleteVerification(KycServiceRequest event){
        kafkaTemplate.send(topic,event.getUserId(),event);
        log.info("User Service published complete verification event for userId: {}",
                event.getUserId());
    }
}
