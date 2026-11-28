package com.klu.subscription;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.klu.subscription.client.AttendanceClient;
import com.klu.subscription.client.MemberClient;
import com.klu.subscription.dto.MemberResponse;
import com.klu.subscription.entity.Subscription;
import com.klu.subscription.repository.SubscriptionRepository;
import com.klu.subscription.service.SubscriptionService;

class SubscriptionServiceApplicationTests {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private MemberClient memberClient;

    @Mock
    private AttendanceClient attendanceClient;

    private SubscriptionService subscriptionService;
    private AutoCloseable mocks;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        subscriptionService = new SubscriptionService(
                subscriptionRepository, memberClient, attendanceClient);
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    @Test
    @DisplayName("Should return all subscriptions using AssertJ")
    void testGetAllSubscriptions() {
        Subscription s1 = new Subscription(1L, "MONTHLY",
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 10, 1), "ACTIVE");
        Subscription s2 = new Subscription(2L, "YEARLY",
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2027, 9, 1), "ACTIVE");

        when(subscriptionRepository.findAll()).thenReturn(Arrays.asList(s1, s2));

        List<Subscription> result = subscriptionService.getAllSubscriptions();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getPlanType()).isEqualTo("MONTHLY");
        assertThat(result.get(1).getPlanType()).isEqualTo("YEARLY");
        verify(subscriptionRepository).findAll();
    }

    @Test
    @DisplayName("Should return subscription by ID")
    void testGetSubscriptionById() {
        Subscription subscription = new Subscription(1L, "MONTHLY",
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 10, 1), "ACTIVE");

        when(subscriptionRepository.findById(1L)).thenReturn(Optional.of(subscription));

        Subscription result = subscriptionService.getSubscriptionById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getPlanType()).isEqualTo("MONTHLY");
    }

    @Test
    @DisplayName("Should find subscriptions by member ID")
    void testGetSubscriptionsByMemberId() {
        Subscription s = new Subscription(1L, "QUARTERLY", LocalDate.now(), LocalDate.now().plusMonths(3), "ACTIVE");
        when(subscriptionRepository.findByMemberId(1L)).thenReturn(List.of(s));

        List<Subscription> result = subscriptionService.getSubscriptionsByMemberId(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getPlanType()).isEqualTo("QUARTERLY");
        verify(subscriptionRepository).findByMemberId(1L);
    }

    @Test
    @DisplayName("Should find subscriptions by status")
    void testGetSubscriptionsByStatus() {
        Subscription s = new Subscription(2L, "MONTHLY", LocalDate.now(), LocalDate.now().plusMonths(1), "ACTIVE");
        when(subscriptionRepository.findByStatus("ACTIVE")).thenReturn(List.of(s));

        List<Subscription> result = subscriptionService.getSubscriptionsByStatus("ACTIVE");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo("ACTIVE");
        verify(subscriptionRepository).findByStatus("ACTIVE");
    }

    @Test
    @DisplayName("Should create subscription verifying member with OpenFeign")
    void testCreateSubscription() {
        Subscription subscription = new Subscription(1L, "MONTHLY", null, null, null);

        MemberResponse member = new MemberResponse();
        member.setId(1L);

        when(memberClient.getMemberById(1L)).thenReturn(member);
        when(subscriptionRepository.save(any(Subscription.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Subscription result = subscriptionService.createSubscription(subscription);

        assertThat(result).isNotNull();
        assertThat(result.getMemberId()).isEqualTo(1L);
        assertThat(result.getPlanType()).isEqualTo("MONTHLY");
        assertThat(result.getStatus()).isEqualTo("ACTIVE");
        assertThat(result.getStartDate()).isEqualTo(LocalDate.now());
        assertThat(result.getExpiryDate()).isEqualTo(LocalDate.now().plusMonths(1));

        verify(memberClient).getMemberById(1L);
        verify(subscriptionRepository).save(subscription);
    }

    @Test
    @DisplayName("Should renew an existing subscription extending its expiry")
    void testRenewSubscription() {
        LocalDate initialExpiry = LocalDate.now().plusDays(10);
        Subscription existing = new Subscription(1L, "MONTHLY",
                LocalDate.now().minusDays(20),
                initialExpiry, "ACTIVE");
        existing.setId(10L);

        when(subscriptionRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Subscription renewed = subscriptionService.renewSubscription(10L);

        assertThat(renewed).isNotNull();
        assertThat(renewed.getStatus()).isEqualTo("ACTIVE");
        assertThat(renewed.getExpiryDate()).isEqualTo(initialExpiry.plusMonths(1));
        verify(subscriptionRepository).save(existing);
    }

    @Test
    @DisplayName("Should query and mark expired subscriptions using repository custom query")
    void testUpdateExpiredSubscriptions() {
        Subscription expired = new Subscription(1L, "MONTHLY",
                LocalDate.now().minusMonths(2),
                LocalDate.now().minusDays(5), "ACTIVE");

        when(subscriptionRepository.findExpiredSubscriptions(eq("ACTIVE"), any(LocalDate.class)))
                .thenReturn(List.of(expired));

        subscriptionService.updateExpiredSubscriptions();

        assertThat(expired.getStatus()).isEqualTo("EXPIRED");
        verify(subscriptionRepository).findExpiredSubscriptions(eq("ACTIVE"), any(LocalDate.class));
    }

    @Test
    @DisplayName("Should delete subscription")
    void testDeleteSubscription() {
        when(subscriptionRepository.existsById(1L)).thenReturn(true);

        subscriptionService.deleteSubscription(1L);

        verify(subscriptionRepository).deleteById(1L);
    }

    @Test
    @DisplayName("Should fetch cross-service member details using Feign client")
    void testGetMemberDetails() {
        MemberResponse member = new MemberResponse();
        member.setId(1L);
        member.setName("Test Member");

        when(memberClient.getMemberById(1L)).thenReturn(member);

        MemberResponse result = subscriptionService.getMemberDetails(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("Test Member");
        verify(memberClient).getMemberById(1L);
    }
}
