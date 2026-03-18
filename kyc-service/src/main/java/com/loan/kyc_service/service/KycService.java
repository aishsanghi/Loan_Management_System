package com.loan.kyc_service.service;

import com.loan.kyc_service.dto.ApplicationResponse;
import com.loan.kyc_service.dto.KycPartialResponse;
import com.loan.kyc_service.dto.KycServiceRequest;
import com.loan.kyc_service.dto.LoanServiceRequest;
import com.loan.kyc_service.model.*;
import com.loan.kyc_service.producer.KycVerifiedProducer;
import com.loan.kyc_service.repository.GovtRecordRepository;
import com.loan.kyc_service.repository.KycRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class KycService {
    @Autowired
    private KycRepository kycRepository;

    @Autowired
    private GovtRecordRepository govtRecordRepository;

    @Autowired
    private RestTemplate restTemplate;
    private final KycVerifiedProducer producer;

    @Value("${user-service.url}")
    private String userServiceUrl;

    @Value("${loan.service.url}")
    private String loanServiceUrl;

    public KycDetails getKycByUserId(String userId) {
        return kycRepository.findByUserId(userId);
    }

    public KycPartialResponse partialValidation(String userId, KycServiceRequest request) {
        KycDetails existing = kycRepository.findByUserId(userId);
        KycDetails kyc;
        if (existing != null && "REJECTED".equals(existing.getVerificationStatus())) {
            existing.setPanNumber(request.getPanNumber());
            existing.setAadhaarNumber(request.getAadhaarNumber());
            existing.setVerificationStatus("PENDING");
            kyc = kycRepository.save(existing);
        } else if (existing == null) {
            kyc = new KycDetails();
            kyc.setUserId(userId);
            kyc.setAadhaarNumber(request.getAadhaarNumber());
            kyc.setPanNumber(request.getPanNumber());
            kyc.setVerificationStatus("PENDING");
            kyc = kycRepository.save(kyc);
        } else{
            kyc=existing;
        }

        Optional<GovtRecord> record = govtRecordRepository
                .findByPanNumberAndAadhaarNumber(
                        kyc.getPanNumber(),
                        kyc.getAadhaarNumber()
                );

        KycPartialResponse response = new KycPartialResponse();
        response.setUserId(userId);
        response.setKycId(kyc.getId());

        if (!record.isPresent()) {
            kyc.setVerificationStatus("REJECTED");
            kyc.setVerificationType("PARTIAL");
            kycRepository.save(kyc);
            response.setStatus("REJECTED");
            response.setMessage("KYC partial verification failed");
            log.info("Partial validation REJECTED for userId: {}", userId);
            return response;
        }
        kyc.setAadhaarVerified(true);
        kyc.setPanVerified(true);
        kyc.setVerificationStatus("PARTIAL_VERIFICATION_COMPLETED");
        kyc.setVerificationType("PARTIAL");
        kycRepository.save(kyc);

        response.setStatus("PARTIAL_VERIFICATION_COMPLETED");
        response.setMessage("Partial KYC done. Complete verification will be triggered.");
        log.info("Partial validation COMPLETED for userId: {}", userId);

        return response;
    }

    @Async
    private void updateUserKycStatus(String userId, String kycStatus) {
        try{
            String url = userServiceUrl + "/users/" + userId + "/kyc-status";

            Map<String, String> request = new HashMap<>();
            request.put("kycStatus", kycStatus);
            restTemplate.put(url, request);
            System.out.println("Updated kycStatus to " + kycStatus + " for user: " + userId);
        } catch (Exception e) {
            System.err.println("Failed to update kycStatus for user " + userId + ": " + e.getMessage());
        }
    }


//    public ApplicationResponse submitAndProcess(String userId, KycServiceRequest request) {
//
//        KycDetails existingKyc = kycRepository.findByUserId(userId);
//        if (existingKyc != null && "VERIFIED".equals(existingKyc.getVerificationStatus())) {
//            log.info("KYC already verified for user: {}, proceeding to loan",userId);
//            return callLoanService(userId, request);
//        }
//        KycDetails kyc;
//        if (existingKyc != null && "REJECTED".equals(existingKyc.getVerificationStatus())) {
//            existingKyc.setPanNumber(request.getPanNumber());
//            existingKyc.setAadhaarNumber(request.getAadhaarNumber());
//            existingKyc.setVerificationStatus("PENDING");
//            kyc = kycRepository.save(existingKyc);
//        }else {
//            // Fresh submission
//            kyc = new KycDetails();
//            kyc.setUserId(userId);
//            kyc.setAadhaarNumber(request.getAadhaarNumber());
//            kyc.setPanNumber(request.getPanNumber());
//            kyc.setVerificationStatus("PENDING");
//            kyc = kycRepository.save(kyc);
//        }
//        KycDetails afterPartial = partialValidation(userId);
//        log.info("Partial validation result: {}", afterPartial.getVerificationStatus());
//
//        // Step 2: If partial failed — stop
//        if ("REJECTED".equals(afterPartial.getVerificationStatus())) {
//            throw new RuntimeException(
//                    "KYC verification failed. Aadhaar/PAN not found in govt records."
//            );
//        }
//        completeVerification(userId);
//        log.info("Complete verification triggered via Kafka for userId: {}", userId);
//
//        // Step 4: Wait for Kafka consumer to finish (poll MongoDB)
//        KycDetails finalKyc = waitForCompleteVerification(userId);
//        log.info("Final KYC status after complete verification: {}",
//                finalKyc.getVerificationStatus());
//
//        // Step 5: Check final result
//        if ("REJECTED".equals(finalKyc.getVerificationStatus())) {
//            throw new RuntimeException(
//                    "Complete KYC verification failed for user: " + userId
//            );
//        }
//
//        log.info("KYC verified for user: {}, calling Loan Service", userId);
//        return callLoanService(userId, request);
//    }

//    private String verifySynchronously(KycDetails kycDetails) {
//        Optional<GovtRecord> record = govtRecordRepository
//                .findByPanNumberAndAadhaarNumber(
//                        kycDetails.getPanNumber(),
//                        kycDetails.getAadhaarNumber()
//                );
//
//        String verificationStatus=record.isPresent()
//                ? "PARTIAL_VERIFICATION_COMPLETED"
//                : "REJECTED";
//
//        kycDetails.setAadhaarVerified(record.isPresent());
//        kycDetails.setPanVerified(record.isPresent());
//        kycDetails.setVerificationStatus(verificationStatus);
//        kycDetails.setVerificationType("PARTIAL");
//        kycRepository.save(kycDetails);
//        if (record.isPresent()) {
//            kycDetails.setAadhaarVerified(true);
//            kycDetails.setPanVerified(true);
//            verificationStatus = "VERIFIED";
//        } else {
//            kycDetails.setAadhaarVerified(false);
//            kycDetails.setPanVerified(false);
//            verificationStatus = "REJECTED";
//        }

//        kycDetails.setVerificationStatus(verificationStatus);
//        kycRepository.save(kycDetails);
//        updateUserKycStatus(kycDetails.getUserId(), verificationStatus);
//
//        return verificationStatus;
//    }

    private ApplicationResponse callLoanService(String userId, KycServiceRequest request) {

        LoanServiceRequest loanRequest = new LoanServiceRequest();
        loanRequest.setUserId(userId);
        loanRequest.setRequestedAmount(request.getRequestedAmount());
        loanRequest.setTenureMonths(request.getTenureMonths());

        String loanUrl = loanServiceUrl + "/api/loans/" + userId + "/offer";

        try {
            ApplicationResponse response = restTemplate.postForObject(
                    loanUrl, loanRequest, ApplicationResponse.class
            );
            if (response != null) {
                response.setKycStatus("VERIFIED");
            }
            return response;
        } catch (Exception e) {
            log.error("Loan service call failed: {}", e.getMessage());
            throw new RuntimeException("Application failed at Loan step: " + e.getMessage());
        }
    }
}

