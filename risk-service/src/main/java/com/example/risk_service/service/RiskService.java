package com.example.risk_service.service;

import com.example.risk_service.dto.LoanRequestDto;
import com.example.risk_service.dto.RiskResponse;
import com.example.risk_service.dto.User;
import com.example.risk_service.model.CityLivingCost;
import com.example.risk_service.model.ExistingLoan;
import com.example.risk_service.model.RiskAssessment;
import com.example.risk_service.repository.CityLivingCostRepository;
import com.example.risk_service.repository.ExistingLoanRepository;
import com.example.risk_service.repository.RiskAssessmentRepository;
import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class RiskService {

    private final ExistingLoanRepository existingLoanRepository;
    private final CityLivingCostRepository cityLivingCostRepository;
    private final RiskAssessmentRepository riskAssessmentRepository;

    @Value("${user.service.url}")
    private String userServiceUrl;

    private final WebClient webClient = WebClient.create();
    public Mono<RiskResponse> assessRisk(String userId){
        return webClient.get()
                .uri(userServiceUrl+"/users/"+userId)
                .retrieve()
                .bodyToMono(User.class)
                .flatMap(user->{
                    if (user.getAnnualIncome() == null) {
                        return Mono.error(new RuntimeException("User income not found"));
                    }
                    if (user.getCity() == null) {
                        return Mono.error(new RuntimeException("User city not found"));
                    }
                    if (user.getRateOfInterest() == null) {
                        return Mono.error(new RuntimeException("Rate of interest not found"));
                    }

                    double monthlyIncome = user.getAnnualIncome() / 12;

                    return webClient.get()
                            .uri(userServiceUrl + "/users/" + userId + "/loan-request")
                            .retrieve()
                            .bodyToMono(LoanRequestDto.class)
                            .flatMap(loanReq->{
                                double newEmi = calculateEMI(loanReq.getRequestedAmount(),
                                        user.getRateOfInterest(),
                                        loanReq.getTenureMonths()
                                );
                                return performRiskAssessment(userId, user, monthlyIncome, newEmi);
                            });
                });
    }

    private Mono<RiskResponse> performRiskAssessment(String userId, User user, double monthlyIncome, double newEmi) {
        Mono<Double> existingEmiMono = getExistingEmiTotal(userId, user);

        Mono<Double> cityCostMono = cityLivingCostRepository
                .findByCity(user.getCity())
                .map(CityLivingCost::getMonthlyCost)
                .defaultIfEmpty(20000.0);

        return Mono.zip(existingEmiMono,cityCostMono)
                .flatMap(tuple->{
                    double existingEmis = tuple.getT1();
                    log.info("Existing EMI total for userId {} is {}", userId, existingEmis);
                    double costOfLiving = tuple.getT2();
                    double disposableIncome =monthlyIncome - costOfLiving - existingEmis - newEmi;
                    double minimumRequired = monthlyIncome * 0.10;

                    RiskResponse response = new RiskResponse();
                    response.setUserId(userId);
                    response.setMonthlyIncome(monthlyIncome);
                    response.setCostOfLiving(costOfLiving);
                    response.setExistingEmiTotal(existingEmis);
                    response.setNewEmi(newEmi);
                    response.setDisposableIncome(disposableIncome);
                    response.setMinimumRequired(minimumRequired);

                    if (disposableIncome >= minimumRequired) {
                        response.setDecision("APPROVED");
                        response.setReason(String.format(
                                "After all deductions ₹%.0f remains, which is above minimum ₹%.0f",
                                disposableIncome, minimumRequired
                        ));
                    } else {
                        response.setDecision("REJECTED");
                        response.setReason(String.format(
                                "Only ₹%.0f disposable income remains, minimum required is ₹%.0f",
                                disposableIncome, minimumRequired
                        ));
                    }
                    RiskAssessment assessment = new RiskAssessment();
                    assessment.setUserId(userId);
                    assessment.setMonthlyIncome(monthlyIncome);
                    assessment.setCostOfLiving(costOfLiving);
                    assessment.setExistingEmiTotal(existingEmis);
                    assessment.setNewEmi(newEmi);
                    assessment.setDisposableIncome(disposableIncome);
                    assessment.setMinimumRequired(minimumRequired);
                    assessment.setDecision(response.getDecision());
                    assessment.setReason(response.getReason());
                    assessment.setAssessedAt(LocalDateTime.now());

                    return riskAssessmentRepository.save(assessment)
                            .thenReturn(response);
                });
    }

    private Mono<Double> getExistingEmiTotal(String userId, User user) {
        Flux<ExistingLoan> phoneMatches = StringUtils.hasText(user.getPhone())
                ? existingLoanRepository.findByPhoneAndStatus(user.getPhone(), "ACTIVE")
                : Flux.empty();

        Flux<ExistingLoan> emailMatches = StringUtils.hasText(user.getEmail())
                ? existingLoanRepository.findByEmailAndStatus(user.getEmail(), "ACTIVE")
                : Flux.empty();

        Flux<ExistingLoan> contactMatches = Flux.merge(phoneMatches, emailMatches)
                .distinct(this::existingLoanKey);

        return contactMatches
                .switchIfEmpty(existingLoanRepository.findByUserIdAndStatus(userId, "ACTIVE"))
                .map(ExistingLoan::getEmiAmt)
                .filter(emiAmt -> emiAmt != null)
                .reduce(0.0, Double::sum);
    }

    private String existingLoanKey(ExistingLoan existingLoan) {
        if (StringUtils.hasText(existingLoan.getId())) {
            return existingLoan.getId();
        }

        return String.join("|",
                Objects.toString(existingLoan.getUserId(), ""),
                Objects.toString(existingLoan.getPhone(), ""),
                Objects.toString(existingLoan.getEmail(), ""),
                Objects.toString(existingLoan.getBankName(), ""),
                Objects.toString(existingLoan.getLoanType(), ""),
                Objects.toString(existingLoan.getLoanAmt(), ""),
                Objects.toString(existingLoan.getEmiAmt(), "")
        );
    }

    private double calculateEMI(Double principal, Double annualRate, Integer months) {
        double monthlyRate = annualRate / (12 * 100);
        double emi = (principal * monthlyRate * Math.pow(1 + monthlyRate, months))
                / (Math.pow(1 + monthlyRate, months) - 1);
        return Math.round(emi * 100.0) / 100.0;
    }
}
