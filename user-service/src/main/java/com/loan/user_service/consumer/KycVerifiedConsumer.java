package com.loan.user_service.consumer;

import com.loan.user_service.dto.ApplicationResponse;
import com.loan.user_service.dto.KycVerifiedEvent;
import com.loan.user_service.dto.LoanRequest;
import com.loan.user_service.dto.LoanRequestDto;
import com.loan.user_service.model.User;
import com.loan.user_service.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Component
@RequiredArgsConstructor
public class KycVerifiedConsumer {
    private final UserRepository userRepository;
    private final RestTemplate restTemplate;

    @Value("${loan.service.url}")
    private String loanServiceUrl;

    @KafkaListener(
            topics = "${kyc.verified.topic}",
            groupId = "user-service-group"
    )

    public void consume(KycVerifiedEvent event) {
        log.info("User Service received KYC result for userId: {} status: {}",
                event.getUserId(), event.getStatus());

        User user = userRepository.findById(event.getUserId()).orElse(null);
        if (user == null) {
            log.error("User not found for userId: {}", event.getUserId());
            return;
        }

        if ("VERIFIED".equals(event.getStatus())) {
            // Update status
            user.setKycStatus("VERIFIED");
            userRepository.save(user);
            log.info("User kycStatus updated to VERIFIED for userId: {}",
                    event.getUserId());
            triggerLoanService(event.getUserId());
        } else {
            user.setKycStatus("REJECTED");
            userRepository.save(user);
            log.info("User kycStatus updated to REJECTED for userId: {}",
                    event.getUserId());
        }
    }

    private void triggerLoanService(String userId) {
        String loanUrl = loanServiceUrl + "/api/loans/" + userId + "/offer";
        try {
            User user = userRepository.findById(userId).orElse(null);
            if (user == null) {
                log.error("User not found for userId: {}", userId);
                return;
            }


            LoanRequest loanRequest = new LoanRequest();
            loanRequest.setUserId(userId);
            loanRequest.setRequestedAmount(user.getLoanRequestDto().getRequestedAmount());
            loanRequest.setTenureMonths(user.getLoanRequestDto().getTenureMonths());

            ApplicationResponse response = restTemplate.postForObject(
                    loanUrl,
                    loanRequest,
                    ApplicationResponse.class
            );
            if (response != null) {
                log.info("Loan offer generated for userId: {} offerId: {}",
                        userId, response.getOfferId());
            }
        } catch (Exception e) {
            log.error("Loan Service call failed for userId: {} error: {}",
                    userId, e.getMessage());
        }
    }
}
