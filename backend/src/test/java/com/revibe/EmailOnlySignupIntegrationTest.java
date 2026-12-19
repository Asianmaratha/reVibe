package com.revibe;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;

/** Sign-up with SMS verification switched off: only the email code is needed and the phone is optional. */
@TestPropertySource(properties = "app.otp.phone-verification-enabled=false")
class EmailOnlySignupIntegrationTest extends IntegrationTestBase {

    private String signUp(Map<String, Object> extra) throws Exception {
        String email = "mail-" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        Map<String, Object> body = new HashMap<>(Map.of("fullName", "Mail Tester", "email", email, "password", "Passw0rd1"));
        body.putAll(extra);
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maskedPhone").value(nullValue()))
                .andExpect(cookie().doesNotExist("revibe_token"));
        return email;
    }

    @Test
    void oneEmailCodeIsEnoughAndNoSmsIsSent() throws Exception {
        String email = signUp(Map.of());
        String code = otp.codeFor(email);
        mvc.perform(post("/api/auth/verify-email").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "otp", code))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true))
                .andExpect(jsonPath("$.user.email").value(email));
    }

    @Test
    void loginIsBlockedUntilTheEmailIsVerified() throws Exception {
        String email = signUp(Map.of());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", "Passw0rd1"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Verification Required"));
    }

    @Test
    void aPhoneNumberCanStillBeGivenButIsNotVerified() throws Exception {
        String email = signUp(Map.of("phone", "9876543210"));
        assertEquals("+919876543210", users.findByEmailIgnoreCase(email).orElseThrow().getPhone());
        assertNull(otp.codeFor("+919876543210"), "no SMS code expected");
    }
}
