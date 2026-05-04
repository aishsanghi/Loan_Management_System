package com.loan.kyc_service.consumer;

import com.loan.kyc_service.dto.KycServiceRequest;
import com.loan.kyc_service.model.GovtRecord;
import com.loan.kyc_service.model.KycDetails;
import com.loan.kyc_service.producer.KycVerifiedProducer;
import com.loan.kyc_service.repository.GovtRecordRepository;
import com.loan.kyc_service.repository.KycRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class KycVerificationConsumer {

    private final KycRepository kycRepository;
    private final GovtRecordRepository govtRecordRepository;
    private final KycVerifiedProducer kycVerifiedProducer;

    @KafkaListener(
            topics = "${kyc.complete.topic}",
            groupId = "kyc-verification-group"
    )

    public void consume(KycServiceRequest event) {
        log.info("KYC Service received complete verification event for userId: {}",
                event.getUserId());

        try {

            log.info("Starting complete verification for userId: {}...",
                    event.getUserId());
            Thread.sleep(10000);

            Optional<GovtRecord> record = govtRecordRepository
                    .findByPanNumberAndAadhaarNumber(
                            event.getPanNumber(),
                            event.getAadhaarNumber()
                    );
//
            KycDetails kyc = kycRepository.findByUserId(event.getUserId());
            if (kyc == null) {
                log.error("KYC not found for kycId: {}", event.getUserId());
                return;
            }

            if (record.isPresent()) {
                kyc.setAadhaarVerified(true);
                kyc.setPanVerified(true);
                kyc.setVerificationType("COMPLETE");
                kyc.setVerificationStatus("VERIFIED");
                kycRepository.save(kyc);
                log.info("Complete verification PASSED for userId: {}",
                        event.getUserId());

                // Step 5: Publish VERIFIED to User Service via Kafka
                kycVerifiedProducer.publishResult(
                        event.getUserId(),
                        "VERIFIED",
                        "KYC complete verification passed"
                );

            } else {
                kyc.setAadhaarVerified(false);
                kyc.setPanVerified(false);
                kyc.setVerificationStatus("REJECTED");
                kycRepository.save(kyc);
                log.info("Complete verification FAILED for userId: {}",
                        event.getUserId());

                // Step 5: Publish REJECTED to User Service via Kafka
                kycVerifiedProducer.publishResult(
                        event.getUserId(),
                        "REJECTED",
                        "KYC complete verification failed"
                );
            }
        }catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Verification interrupted for userId: {}", event.getUserId());
        }
    }
}
