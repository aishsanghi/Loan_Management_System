package com.loan.user_service.service;

//import com.loan.user_service.dto.ApplicationResponse;
import com.loan.user_service.dto.CustomerRequest;
import com.loan.user_service.dto.KycPartialResponse;
import com.loan.user_service.dto.KycServiceRequest;
import com.loan.user_service.model.User;
import com.loan.user_service.producer.KycCompleteVerifiProducer;
import com.loan.user_service.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Service
public class UserService {
    @Autowired
    private final UserRepository repository;

    @Autowired
    private RestTemplate restTemplate;

    private final KycCompleteVerifiProducer kycCompleteVerifiProducer;

    @Value("${kyc.service.url}")
    private String kycServiceUrl;

    public UserService(UserRepository repository, KycCompleteVerifiProducer kycCompleteVerifiProducer) {
        this.repository = repository;
        this.kycCompleteVerifiProducer = kycCompleteVerifiProducer;
    }

    public User getUserById(String userId) {
        return repository.findById(userId).orElse(null);
    }

    public User updateKycStatus(String userId, String kycStatus){
        User user=repository.findById(userId)
                .orElseThrow(()->new RuntimeException("User not found with this id:"+userId));
        user.setKycStatus(kycStatus);
        return repository.save(user);
    }


    public String processFullApplication(CustomerRequest request) {

        User existingUser = repository.findByEmail(request.getEmail());
        if (existingUser != null) {
            throw new RuntimeException("User already registered with email: " + request.getEmail());
        }

        User existingByPhone = repository.findByPhone(request.getPhone());
        if (existingByPhone != null) {
            throw new RuntimeException("User already registered with phone: " + request.getPhone());
        }

        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setAnnualIncome(request.getAnnualIncome());
        user.setEmploymentType(request.getEmploymentType());
        user.setCity(request.getLoanRequest().getCity());
        user.setRateOfInterest(request.getLoanRequest().getRateOfInterest());
        user.setKycDetailsDto(request.getKycDetails());
        user.setLoanRequestDto(request.getLoanRequest());
        user.setKycStatus("PENDING");
        User savedUser = repository.save(user);

        String kycUrl = kycServiceUrl + "/kyc/partial/" + savedUser.getCustomerId();

        KycServiceRequest kycRequest = new KycServiceRequest();
        kycRequest.setUserId(savedUser.getCustomerId());
        kycRequest.setAadhaarNumber(request.getKycDetails().getAadhaarNumber());
        kycRequest.setPanNumber(request.getKycDetails().getPanNumber());
        kycRequest.setRequestedAmount(request.getLoanRequest().getRequestedAmount());
        kycRequest.setTenureMonths(request.getLoanRequest().getTenureMonths());
        log.info("Sending to KYC: amount={}, tenure={}",
                kycRequest.getRequestedAmount(),
                kycRequest.getTenureMonths());

//        String kycUrl = kycServiceUrl + "/kyc/submit-and-process/" + savedUser.getCustomerId();
        KycPartialResponse kycResponse;
        try {
            kycResponse= restTemplate.postForObject(kycUrl, kycRequest, KycPartialResponse.class);
        } catch (Exception e) {
            throw new RuntimeException("KYC Service call failed: " + e.getMessage());
        }

        if (kycResponse == null ||
                !"PARTIAL_VERIFICATION_COMPLETED".equals(kycResponse.getStatus())) {
            savedUser.setKycStatus("REJECTED");
            repository.save(savedUser);
            throw new RuntimeException("KYC partial verification failed.");
        }

        savedUser.setKycStatus("PARTIAL_VERIFICATION_COMPLETED");
        repository.save(savedUser);
        log.info("Partial KYC done for userId: {}", savedUser.getCustomerId());

        kycRequest.setUserId(savedUser.getCustomerId());
        kycCompleteVerifiProducer.publishCompleteVerification(kycRequest);
        log.info("User Service published complete verification event for userId: {}",
                savedUser.getCustomerId());

        // Step 5: Return immediately to Postman
        return "Partial KYC verification completed. " +
                "Complete verification is in progress via Kafka. " +
                "Loan offer will be generated automatically once fully verified.";
    }

    public User registerUser(CustomerRequest request) {
        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setAnnualIncome(request.getAnnualIncome());
        user.setEmploymentType(request.getEmploymentType());
        user.setCity(request.getLoanRequest().getCity());
        user.setRateOfInterest(request.getLoanRequest().getRateOfInterest());
        user.setKycDetailsDto(request.getKycDetails());
        user.setLoanRequestDto(request.getLoanRequest());

        return repository.save(user);
    }
}
