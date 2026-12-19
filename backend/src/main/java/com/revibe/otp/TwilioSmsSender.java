package com.revibe.otp;

import com.revibe.exception.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Sends real SMS through Twilio's REST API (no extra library needed).
 * Needs an account SID, an auth token and either a Twilio phone number or a Messaging Service SID.
 * Secrets come from application-local.properties or environment variables and are never logged.
 */
@Component
@ConditionalOnProperty(name = "app.sms.provider", havingValue = "twilio")
public class TwilioSmsSender implements SmsSender {

    private static final Logger log = LoggerFactory.getLogger(TwilioSmsSender.class);

    private final RestClient client;
    private final String accountSid;
    private final String authToken;
    private final String fromNumber;
    private final String messagingServiceSid;

    public TwilioSmsSender(@Value("${app.sms.twilio.account-sid:}") String accountSid,
                           @Value("${app.sms.twilio.auth-token:}") String authToken,
                           @Value("${app.sms.twilio.from-number:}") String fromNumber,
                           @Value("${app.sms.twilio.messaging-service-sid:}") String messagingServiceSid) {
        if (accountSid.isBlank() || authToken.isBlank() || (fromNumber.isBlank() && messagingServiceSid.isBlank())) {
            throw new IllegalStateException("app.sms.provider=twilio needs app.sms.twilio.account-sid, "
                    + "app.sms.twilio.auth-token and app.sms.twilio.from-number (or messaging-service-sid).");
        }
        this.accountSid = accountSid;
        this.authToken = authToken;
        this.fromNumber = fromNumber;
        this.messagingServiceSid = messagingServiceSid;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);
        this.client = RestClient.builder().baseUrl("https://api.twilio.com").requestFactory(factory).build();
    }

    @Override
    public void send(String toNumber, String message) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("To", toNumber);
        if (!messagingServiceSid.isBlank()) {
            form.add("MessagingServiceSid", messagingServiceSid);
        } else {
            form.add("From", fromNumber);
        }
        form.add("Body", message);
        try {
            client.post()
                    .uri("/2010-04-01/Accounts/{sid}/Messages.json", accountSid)
                    .headers(h -> h.setBasicAuth(accountSid, authToken))
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            // Twilio's JSON error explains the reason, for example an unverified trial number
            log.error("Twilio rejected the SMS to {} (HTTP {}): {}", Masking.phone(toNumber),
                    ex.getStatusCode().value(), ex.getResponseBodyAsString());
            throw new ServiceUnavailableException("We could not send the SMS right now. Please try again in a minute.");
        } catch (RestClientException ex) {
            log.error("Could not reach Twilio: {}", ex.getMessage());
            throw new ServiceUnavailableException("We could not send the SMS right now. Please try again in a minute.");
        }
    }
}
