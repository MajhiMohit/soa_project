package com.klu.subscription.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.klu.subscription.entity.Subscription;

@Repository
public interface SubscriptionRepository
        extends JpaRepository<Subscription, Long> {

    List<Subscription> findByMemberId(Long memberId);

    List<Subscription> findByStatus(String status);

    @Query("SELECT s FROM Subscription s WHERE UPPER(s.status) = :status AND s.expiryDate < :date")
    List<Subscription> findExpiredSubscriptions(@Param("status") String status, @Param("date") LocalDate date);
}
