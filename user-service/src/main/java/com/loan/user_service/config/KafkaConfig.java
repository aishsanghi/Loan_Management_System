package com.loan.user_service.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic kycCompleteTopic(){
        return TopicBuilder.name("kyc-complete-verification")
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic kycVerifiedTopic() {
        return TopicBuilder.name("kyc-verified-notification")
                .partitions(1)
                .replicas(1)
                .build();
    }
}
