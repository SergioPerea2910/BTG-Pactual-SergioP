package com.btg.pactual.fondos.service.impl;

import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Fund;
import com.btg.pactual.fondos.model.NotificationPreference;
import com.btg.pactual.fondos.model.Role;
import com.btg.pactual.fondos.model.Transaction;
import com.btg.pactual.fondos.model.TransactionType;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.SendEmailRequest;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SnsNotificationServiceImplTest {

    @Mock
    private SnsClient snsClient;

    @Mock
    private SesClient sesClient;

    @Mock
    private ObjectProvider<JavaMailSender> mailSenderProvider;

    @Mock
    private JavaMailSender mailSender;

    private SnsNotificationServiceImpl notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new SnsNotificationServiceImpl(snsClient, sesClient, mailSenderProvider);
        ReflectionTestUtils.setField(notificationService, "mailHost", "");
        ReflectionTestUtils.setField(notificationService, "sesEmailEnabled", false);
        ReflectionTestUtils.setField(notificationService, "emailTopicArn", "");
        ReflectionTestUtils.setField(notificationService, "smsEnabled", false);
        ReflectionTestUtils.setField(notificationService, "senderEmail", "sergiperp@gmail.com");
        ReflectionTestUtils.setField(notificationService, "fallbackEnabled", false);
    }

    @Test
    void shouldSendEmailThroughSmtpWhenConfigured() throws Exception {
        ReflectionTestUtils.setField(notificationService, "mailHost", "smtp.example.com");
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        notificationService.sendSubscriptionNotification(
                buildClient(),
                buildFund(),
                NotificationPreference.EMAIL,
                buildTransaction(NotificationPreference.EMAIL)
        );

        verify(mailSender).send(any(MimeMessage.class));
        verify(sesClient, never()).sendEmail(any(SendEmailRequest.class));
    }

    @Test
    void shouldSendEmailThroughSesWhenEnabled() {
        ReflectionTestUtils.setField(notificationService, "sesEmailEnabled", true);

        notificationService.sendSubscriptionNotification(
                buildClient(),
                buildFund(),
                NotificationPreference.EMAIL,
                buildTransaction(NotificationPreference.EMAIL)
        );

        ArgumentCaptor<SendEmailRequest> requestCaptor = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(sesClient).sendEmail(requestCaptor.capture());
        assertThat(requestCaptor.getValue().source()).isEqualTo("sergiperp@gmail.com");
        assertThat(requestCaptor.getValue().destination().toAddresses()).containsExactly("sergio@example.com");
    }

    @Test
    void shouldPublishEmailInSnsTopicWhenSesIsDisabled() {
        ReflectionTestUtils.setField(notificationService, "emailTopicArn", "arn:aws:sns:us-east-1:123456789012:btg");

        notificationService.sendSubscriptionNotification(
                buildClient(),
                buildFund(),
                NotificationPreference.EMAIL,
                buildTransaction(NotificationPreference.EMAIL)
        );

        ArgumentCaptor<PublishRequest> requestCaptor = ArgumentCaptor.forClass(PublishRequest.class);
        verify(snsClient).publish(requestCaptor.capture());
        assertThat(requestCaptor.getValue().topicArn()).isEqualTo("arn:aws:sns:us-east-1:123456789012:btg");
    }

    @Test
    void shouldSendSmsRemovingSpacesFromPhoneNumber() {
        ReflectionTestUtils.setField(notificationService, "smsEnabled", true);

        notificationService.sendSubscriptionNotification(
                buildClient(),
                buildFund(),
                NotificationPreference.SMS,
                buildTransaction(NotificationPreference.SMS)
        );

        ArgumentCaptor<PublishRequest> requestCaptor = ArgumentCaptor.forClass(PublishRequest.class);
        verify(snsClient).publish(requestCaptor.capture());
        assertThat(requestCaptor.getValue().phoneNumber()).isEqualTo("+573001112233");
    }

    private Client buildClient() {
        return Client.builder()
                .id("client-1")
                .name("Sergio Perea")
                .email("sergio@example.com")
                .phoneNumber("+57 300 111 2233")
                .password("encoded")
                .role(Role.USER)
                .active(true)
                .activeSubscriptions(new ArrayList<>())
                .build();
    }

    private Fund buildFund() {
        return Fund.builder()
                .id("1")
                .name("FPV_BTG_PACTUAL_RECAUDADORA")
                .minimumAmount(75000.0)
                .category("FPV")
                .build();
    }

    private Transaction buildTransaction(NotificationPreference preference) {
        return Transaction.builder()
                .id("tx-1")
                .clientId("client-1")
                .fundId("1")
                .fundName("FPV_BTG_PACTUAL_RECAUDADORA")
                .amount(75000.0)
                .type(TransactionType.OPEN)
                .notificationPreference(preference)
                .timestamp(LocalDateTime.of(2026, 3, 31, 8, 0))
                .build();
    }
}
