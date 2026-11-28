
package com.klu.subscription.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SubscriptionExpiryScheduler {

    private final SubscriptionService subscriptionService;

    public SubscriptionExpiryScheduler(
            SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @Scheduled(cron = "0 0 0 * * *")
    public void checkExpiredSubscriptions() {
        subscriptionService.updateExpiredSubscriptions();
    }
}
