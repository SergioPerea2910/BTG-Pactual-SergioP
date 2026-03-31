package com.btg.pactual.fondos.service.impl;

import com.btg.pactual.fondos.model.Client;
import com.btg.pactual.fondos.model.Fund;
import com.btg.pactual.fondos.model.NotificationPreference;
import com.btg.pactual.fondos.model.Transaction;
import com.btg.pactual.fondos.service.NotificationService;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.Body;
import software.amazon.awssdk.services.ses.model.Content;
import software.amazon.awssdk.services.ses.model.Destination;
import software.amazon.awssdk.services.ses.model.Message;
import software.amazon.awssdk.services.ses.model.SendEmailRequest;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Slf4j
public class SnsNotificationServiceImpl implements NotificationService {

    private static final String EMAIL_SUBJECT = "BTG Pactual - Confirmacion de suscripcion";
    private static final Locale COLOMBIA_LOCALE = Locale.forLanguageTag("es-CO");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final SnsClient snsClient;
    private final SesClient sesClient;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${aws.ses.email-enabled:false}")
    private boolean sesEmailEnabled;

    @Value("${aws.sns.email-topic-arn:}")
    private String emailTopicArn;

    @Value("${aws.sns.sms-enabled:false}")
    private boolean smsEnabled;

    @Value("${app.notifications.email.from:no-reply@btg-pactual.local}")
    private String senderEmail;

    @Value("${app.notifications.fallback-enabled:true}")
    private boolean fallbackEnabled;

    @Override
    public void sendSubscriptionNotification(
            Client client,
            Fund fund,
            NotificationPreference notificationPreference,
            Transaction transaction) {
        String plainTextMessage = buildPlainTextMessage(client, fund, transaction);
        String htmlMessage = buildHtmlMessage(client, fund, transaction);

        if (notificationPreference == NotificationPreference.EMAIL) {
            sendEmailNotification(client, plainTextMessage, htmlMessage);
            return;
        }

        sendSmsNotification(client, plainTextMessage);
    }

    private void sendEmailNotification(Client client, String plainTextMessage, String htmlMessage) {
        try {
            if (isSmtpConfigured()) {
                JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
                if (mailSender != null && StringUtils.hasText(client.getEmail())) {
                    MimeMessage mimeMessage = mailSender.createMimeMessage();
                    MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
                    helper.setFrom(senderEmail);
                    helper.setTo(client.getEmail());
                    helper.setSubject(EMAIL_SUBJECT);
                    helper.setText(plainTextMessage, htmlMessage);
                    mailSender.send(mimeMessage);
                    log.info("Notificacion EMAIL enviada por SMTP a {}", client.getEmail());
                    return;
                }
            }

            if (sesEmailEnabled && hasEmailRoute(client.getEmail())) {
                sesClient.sendEmail(SendEmailRequest.builder()
                        .source(senderEmail)
                        .destination(Destination.builder()
                                .toAddresses(client.getEmail())
                                .build())
                        .message(Message.builder()
                                .subject(Content.builder()
                                        .data(EMAIL_SUBJECT)
                                        .build())
                                .body(Body.builder()
                                        .text(Content.builder()
                                                .data(plainTextMessage)
                                                .build())
                                        .html(Content.builder()
                                                .data(htmlMessage)
                                                .build())
                                        .build())
                                .build())
                        .build());
                log.info("Notificacion EMAIL enviada por SES a {}", client.getEmail());
                return;
            }

            if (StringUtils.hasText(emailTopicArn)) {
                snsClient.publish(PublishRequest.builder()
                        .topicArn(emailTopicArn)
                        .subject(EMAIL_SUBJECT)
                        .message(plainTextMessage)
                        .build());
                log.info("Notificacion EMAIL publicada en SNS topic {}", emailTopicArn);
                return;
            }
        } catch (Exception ex) {
            log.warn("No fue posible enviar la notificacion EMAIL: {}", ex.getMessage());
        }

        fallback("EMAIL", client.getEmail(), plainTextMessage);
    }

    private void sendSmsNotification(Client client, String message) {
        try {
            if (smsEnabled && StringUtils.hasText(client.getPhoneNumber())) {
                snsClient.publish(PublishRequest.builder()
                        .phoneNumber(client.getPhoneNumber().replace(" ", ""))
                        .message(message)
                        .build());
                log.info("Notificacion SMS enviada a {}", client.getPhoneNumber());
                return;
            }
        } catch (Exception ex) {
            log.warn("No fue posible enviar la notificacion SMS: {}", ex.getMessage());
        }

        fallback("SMS", client.getPhoneNumber(), message);
    }

    private boolean isSmtpConfigured() {
        return StringUtils.hasText(mailHost);
    }

    private boolean hasEmailRoute(String recipientEmail) {
        return StringUtils.hasText(senderEmail) && StringUtils.hasText(recipientEmail);
    }

    private String buildPlainTextMessage(Client client, Fund fund, Transaction transaction) {
        return String.format(
                """
                Hola %s,

                Tu suscripcion al fondo %s fue exitosa.

                Resumen:
                - Monto vinculado: %s
                - Transaccion: %s
                - Fecha: %s
                - Canal: %s

                Gracias por usar BTG Pactual.
                """,
                safeValue(client.getName()),
                fund.getName(),
                formatCurrency(transaction.getAmount()),
                transaction.getId(),
                transaction.getTimestamp() != null ? transaction.getTimestamp().format(DATE_FORMATTER) : "No disponible",
                transaction.getNotificationPreference() != null ? transaction.getNotificationPreference().name() : "EMAIL"
        ).trim();
    }

    private String buildHtmlMessage(Client client, Fund fund, Transaction transaction) {
        String clientName = escapeHtml(safeValue(client.getName()));
        String fundName = escapeHtml(fund.getName());
        String transactionId = escapeHtml(transaction.getId());
        String amount = escapeHtml(formatCurrency(transaction.getAmount()));
        String timestamp = escapeHtml(
                transaction.getTimestamp() != null ? transaction.getTimestamp().format(DATE_FORMATTER) : "No disponible");
        String channel = escapeHtml(
                transaction.getNotificationPreference() != null ? transaction.getNotificationPreference().name() : "EMAIL");

        return """
                <!DOCTYPE html>
                <html lang="es">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>Confirmacion de suscripcion</title>
                </head>
                <body style="margin:0;padding:24px;background:#f4efe6;font-family:Arial,Helvetica,sans-serif;color:#14233b;">
                  <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="max-width:640px;margin:0 auto;background:#fffaf2;border-radius:24px;overflow:hidden;border:1px solid #e7dbc8;">
                    <tr>
                      <td style="padding:28px 32px;background:linear-gradient(135deg,#173a62 0%%,#0f2642 100%%);color:#ffffff;">
                        <div style="display:inline-block;padding:10px 14px;border:1px solid rgba(255,255,255,0.18);border-radius:14px;font-weight:700;letter-spacing:0.18em;">BTG</div>
                        <h1 style="margin:18px 0 8px;font-size:28px;line-height:1.1;">Tu suscripcion fue confirmada</h1>
                        <p style="margin:0;font-size:15px;line-height:1.6;color:rgba(255,255,255,0.82);">
                          Hola %s, registramos correctamente tu apertura de fondo y aqui tienes el detalle de la operacion.
                        </p>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:28px 32px;">
                        <div style="margin-bottom:20px;padding:18px 20px;border-radius:18px;background:#f7f1e6;border:1px solid #eedfc8;">
                          <div style="font-size:12px;font-weight:700;letter-spacing:0.1em;text-transform:uppercase;color:#6c7a8d;margin-bottom:8px;">Fondo vinculado</div>
                          <div style="font-size:24px;font-weight:700;color:#173a62;">%s</div>
                        </div>

                        <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="border-collapse:separate;border-spacing:0 12px;">
                          <tr>
                            <td style="padding:16px 18px;border-radius:16px;background:#ffffff;border:1px solid #e7dbc8;">
                              <div style="font-size:12px;font-weight:700;letter-spacing:0.1em;text-transform:uppercase;color:#6c7a8d;margin-bottom:6px;">Monto</div>
                              <div style="font-size:20px;font-weight:700;color:#14233b;">%s</div>
                            </td>
                            <td style="width:12px;"></td>
                            <td style="padding:16px 18px;border-radius:16px;background:#ffffff;border:1px solid #e7dbc8;">
                              <div style="font-size:12px;font-weight:700;letter-spacing:0.1em;text-transform:uppercase;color:#6c7a8d;margin-bottom:6px;">Canal</div>
                              <div style="font-size:20px;font-weight:700;color:#14233b;">%s</div>
                            </td>
                          </tr>
                          <tr>
                            <td style="padding:16px 18px;border-radius:16px;background:#ffffff;border:1px solid #e7dbc8;">
                              <div style="font-size:12px;font-weight:700;letter-spacing:0.1em;text-transform:uppercase;color:#6c7a8d;margin-bottom:6px;">Fecha</div>
                              <div style="font-size:18px;font-weight:700;color:#14233b;">%s</div>
                            </td>
                            <td style="width:12px;"></td>
                            <td style="padding:16px 18px;border-radius:16px;background:#ffffff;border:1px solid #e7dbc8;">
                              <div style="font-size:12px;font-weight:700;letter-spacing:0.1em;text-transform:uppercase;color:#6c7a8d;margin-bottom:6px;">Transaccion</div>
                              <div style="font-size:16px;font-weight:700;color:#14233b;word-break:break-word;">%s</div>
                            </td>
                          </tr>
                        </table>

                        <p style="margin:20px 0 0;font-size:14px;line-height:1.7;color:#617086;">
                          Puedes volver al portal para revisar tu saldo actualizado, los fondos activos y el historial completo de movimientos.
                        </p>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:20px 32px;background:#fcf8f0;border-top:1px solid #eedfc8;font-size:12px;line-height:1.7;color:#7a8798;">
                        Mensaje generado automaticamente por BTG Pactual Fondos para validacion del flujo de notificaciones.
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """.formatted(clientName, fundName, amount, channel, timestamp, transactionId);
    }

    private String formatCurrency(Double amount) {
        NumberFormat formatter = NumberFormat.getCurrencyInstance(COLOMBIA_LOCALE);
        formatter.setMaximumFractionDigits(0);
        formatter.setMinimumFractionDigits(0);
        return formatter.format(amount != null ? amount : 0);
    }

    private String safeValue(String value) {
        return StringUtils.hasText(value) ? value.trim() : "cliente";
    }

    private String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private void fallback(String channel, String destination, String message) {
        if (!fallbackEnabled) {
            return;
        }

        log.info("Fallback de notificacion {} para {}: {}", channel, destination, message);
    }
}
