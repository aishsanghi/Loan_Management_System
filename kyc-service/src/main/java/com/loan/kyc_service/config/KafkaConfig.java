package com.loan.kyc_service.config;

//import com.loan.kyc_service.dto.KycVerifiedEvent;
import org.apache.kafka.clients.admin.NewTopic;
//import org.apache.kafka.clients.producer.ProducerConfig;
//import org.apache.kafka.common.serialization.StringSerializer;
//import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
//import org.springframework.kafka.core.DefaultKafkaProducerFactory;
//import org.springframework.kafka.core.KafkaTemplate;
//import org.springframework.kafka.core.ProducerFactory;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaConfig {

//    @Value("${spring.kafka.bootstrap-servers}")
//    private String bootstrapServers;
//
//    @Bean
//    public ProducerFactory<String, KycVerifiedEvent> producerFactory() {
//        Map<String, Object> config = new HashMap<>();
//        config.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
//        config.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
//        config.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
//                KycVerifiedEventSerializer.class);
//        return new DefaultKafkaProducerFactory<>(config);
//    }

//    @Bean
//    public KafkaTemplate<String, KycVerifiedEvent> kafkaTemplate() {
//        return new KafkaTemplate<>(producerFactory());
//    }
    @Bean
    public NewTopic kycCompleteTopic() {
        return TopicBuilder.name("kyc-complete-verification")
                .partitions(1)
                .replicas(1)
                .build();
    }

    // KYC Service produces to this
    @Bean
    public NewTopic kycVerifiedTopic() {
        return TopicBuilder.name("kyc-verified-notification")
                .partitions(1)
                .replicas(1)
                .build();
    }
}
