
package com.klu.subscription.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.klu.subscription.entity.Subscription;
import com.klu.subscription.service.SubscriptionService;

@RestController
@RequestMapping("/subscriptions")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    public SubscriptionController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @GetMapping
    public ResponseEntity<List<Subscription>> getAllSubscriptions() {
        return ResponseEntity.ok(
                subscriptionService.getAllSubscriptions());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Subscription> getSubscriptionById(
            @PathVariable Long id) {

        Subscription subscription =
                subscriptionService.getSubscriptionById(id);

        if (subscription == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(subscription);
    }

    @GetMapping("/member/{memberId}/all")
    public ResponseEntity<List<Subscription>> getSubscriptionsByMemberId(
            @PathVariable Long memberId) {

        return ResponseEntity.ok(
                subscriptionService.getSubscriptionsByMemberId(memberId));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<Subscription>> getSubscriptionsByStatus(
            @PathVariable String status) {

        return ResponseEntity.ok(
                subscriptionService.getSubscriptionsByStatus(status));
    }

    @PostMapping
    public ResponseEntity<Subscription> createSubscription(
            @RequestBody Subscription subscription) {

        Subscription created =
                subscriptionService.createSubscription(subscription);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Subscription> updateSubscription(
            @PathVariable Long id,
            @RequestBody Subscription subscription) {

        Subscription updated =
                subscriptionService.updateSubscription(id, subscription);

        if (updated == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(updated);
    }

    @PutMapping("/{id}/renew")
    public ResponseEntity<Subscription> renewSubscription(
            @PathVariable Long id) {

        Subscription renewed =
                subscriptionService.renewSubscription(id);

        if (renewed == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(renewed);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSubscription(
            @PathVariable Long id) {

        if (subscriptionService.getSubscriptionById(id) == null) {
            return ResponseEntity.notFound().build();
        }

        subscriptionService.deleteSubscription(id);

        return ResponseEntity.noContent().build();
    }

    // Member Service Feign integration
    @GetMapping("/member/{memberId}")
    public ResponseEntity<?> getMemberDetails(
            @PathVariable Long memberId) {

        return ResponseEntity.ok(
                subscriptionService.getMemberDetails(memberId));
    }

    // Attendance Service Feign integration
    @GetMapping("/attendance/member/{memberId}")
    public ResponseEntity<?> getAttendanceHistory(
            @PathVariable Long memberId) {

        return ResponseEntity.ok(
                subscriptionService.getAttendanceHistory(memberId));
    }
}
