
package com.klu.subscription.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.klu.subscription.client.AttendanceClient;
import com.klu.subscription.client.MemberClient;
import com.klu.subscription.dto.AttendanceResponse;
import com.klu.subscription.dto.MemberResponse;
import com.klu.subscription.entity.Subscription;
import com.klu.subscription.repository.SubscriptionRepository;

@Service
public class SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final MemberClient memberClient;
    private final AttendanceClient attendanceClient;

    public SubscriptionService(
            SubscriptionRepository subscriptionRepository,
            MemberClient memberClient,
            AttendanceClient attendanceClient) {

        this.subscriptionRepository = subscriptionRepository;
        this.memberClient = memberClient;
        this.attendanceClient = attendanceClient;
    }

    // Get all subscriptions
    @Transactional(readOnly = true)
    public List<Subscription> getAllSubscriptions() {
        return subscriptionRepository.findAll();
    }

    // Get subscription by ID
    @Transactional(readOnly = true)
    public Subscription getSubscriptionById(Long id) {
        validateId(id);
        return subscriptionRepository.findById(id).orElse(null);
    }

    // Get subscriptions by member ID
    @Transactional(readOnly = true)
    public List<Subscription> getSubscriptionsByMemberId(Long memberId) {
        validateMemberId(memberId);
        return subscriptionRepository.findByMemberId(memberId);
    }

    // Get subscriptions by status
    @Transactional(readOnly = true)
    public List<Subscription> getSubscriptionsByStatus(String status) {

        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Status is required");
        }

        return subscriptionRepository.findByStatus(
                status.trim().toUpperCase());
    }

    // Create subscription
    @Transactional
    public Subscription createSubscription(Subscription subscription) {

        if (subscription == null) {
            throw new IllegalArgumentException(
                    "Subscription details are required");
        }

        validateMemberId(subscription.getMemberId());
        validatePlan(subscription.getPlanType());

        // Verify member through Member Service Feign Client
        verifyMemberExists(subscription.getMemberId());

        LocalDate start = LocalDate.now();

        subscription.setStartDate(start);

        subscription.setExpiryDate(
                start.plusMonths(
                        getPlanMonths(subscription.getPlanType())));

        subscription.setStatus("ACTIVE");

        return subscriptionRepository.save(subscription);
    }

    // Update subscription
    @Transactional
    public Subscription updateSubscription(
            Long id, Subscription subscription) {

        validateId(id);

        if (subscription == null) {
            throw new IllegalArgumentException(
                    "Subscription details are required");
        }

        Subscription existing =
                subscriptionRepository.findById(id).orElse(null);

        if (existing == null) {
            return null;
        }

        if (subscription.getMemberId() != null) {

            validateMemberId(subscription.getMemberId());

            verifyMemberExists(subscription.getMemberId());

            existing.setMemberId(subscription.getMemberId());
        }

        if (subscription.getPlanType() != null
                && !subscription.getPlanType().isBlank()) {

            validatePlan(subscription.getPlanType());

            existing.setPlanType(
                    subscription.getPlanType().trim().toUpperCase());
        }

        if (subscription.getStartDate() != null) {
            existing.setStartDate(subscription.getStartDate());
        }

        if (subscription.getExpiryDate() != null) {
            existing.setExpiryDate(subscription.getExpiryDate());
        }

        if (existing.getStartDate() != null
                && existing.getExpiryDate() != null
                && existing.getExpiryDate().isBefore(
                        existing.getStartDate())) {

            throw new IllegalArgumentException(
                    "Expiry date cannot be before start date");
        }

        if (subscription.getStatus() != null
                && !subscription.getStatus().isBlank()) {

            String status =
                    subscription.getStatus().trim().toUpperCase();

            if (!List.of("ACTIVE", "EXPIRED", "CANCELLED")
                    .contains(status)) {

                throw new IllegalArgumentException(
                        "Status must be ACTIVE, EXPIRED or CANCELLED");
            }

            existing.setStatus(status);
        }

        return subscriptionRepository.save(existing);
    }

    // Renew subscription
    @Transactional
    public Subscription renewSubscription(Long id) {

        validateId(id);

        Subscription existing =
                subscriptionRepository.findById(id).orElse(null);

        if (existing == null) {
            return null;
        }

        validatePlan(existing.getPlanType());

        LocalDate today = LocalDate.now();

        LocalDate renewalStart =
                existing.getExpiryDate() != null
                        && existing.getExpiryDate().isAfter(today)
                        ? existing.getExpiryDate()
                        : today;

        existing.setStartDate(renewalStart);

        existing.setExpiryDate(
                renewalStart.plusMonths(
                        getPlanMonths(existing.getPlanType())));

        existing.setStatus("ACTIVE");

        return subscriptionRepository.save(existing);
    }

    // Update expired subscriptions
    @Transactional
    public void updateExpiredSubscriptions() {

        LocalDate today = LocalDate.now();

        List<Subscription> expiredSubscriptions =
                subscriptionRepository.findExpiredSubscriptions(
                        "ACTIVE", today);

        for (Subscription subscription : expiredSubscriptions) {
            subscription.setStatus("EXPIRED");
        }
    }

    // Delete subscription
    @Transactional
    public void deleteSubscription(Long id) {

        validateId(id);

        if (subscriptionRepository.existsById(id)) {
            subscriptionRepository.deleteById(id);
        }
    }

    // MEMBER SERVICE FEIGN INTEGRATION
    @Transactional(readOnly = true)
    public MemberResponse getMemberDetails(Long memberId) {

        validateMemberId(memberId);

        return memberClient.getMemberById(memberId);
    }

    // ATTENDANCE SERVICE FEIGN INTEGRATION
    @Transactional(readOnly = true)
    public List<AttendanceResponse> getAttendanceHistory(
            Long memberId) {

        validateMemberId(memberId);

        return attendanceClient.getAttendanceHistory(memberId);
    }

    // Verify member exists through Member Service
    private void verifyMemberExists(Long memberId) {

        MemberResponse member =
                memberClient.getMemberById(memberId);

        if (member == null || member.getId() == null) {

            throw new IllegalArgumentException(
                    "Member does not exist");
        }
    }

    // Validate member ID
    private void validateMemberId(Long memberId) {

        if (memberId == null || memberId <= 0) {

            throw new IllegalArgumentException(
                    "A valid member ID is required");
        }
    }

    // Validate subscription ID
    private void validateId(Long id) {

        if (id == null || id <= 0) {

            throw new IllegalArgumentException(
                    "A valid subscription ID is required");
        }
    }

    // Validate subscription plan
    private void validatePlan(String planType) {
        getPlanMonths(planType);
    }

    // Get plan duration
    private int getPlanMonths(String planType) {

        if (planType == null || planType.isBlank()) {

            throw new IllegalArgumentException(
                    "Subscription plan is required");
        }

        return switch (planType.trim().toUpperCase()) {

            case "MONTHLY" -> 1;

            case "QUARTERLY" -> 3;

            case "YEARLY" -> 12;

            default -> throw new IllegalArgumentException(
                    "Invalid plan. Use MONTHLY, QUARTERLY or YEARLY");
        };
    }
}
