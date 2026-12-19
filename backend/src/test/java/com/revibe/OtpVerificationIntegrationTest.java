package com.revibe;

import com.revibe.otp.Masking;
import com.revibe.service.AuthService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Email OTP + phone OTP at sign-up. The codes are read from OtpCapture instead of a real inbox / phone. */
class OtpVerificationIntegrationTest extends IntegrationTestBase {

    private ResultActions verifyAs(String channel, String email, String code) throws Exception {
        return mvc.perform(post("/api/auth/verify-" + channel).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "otp", code))));
    }

    private ResultActions resend(String email, String channel) throws Exception {
        return mvc.perform(post("/api/auth/resend-otp").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "channel", channel))));
    }

    private ResultActions loginAs(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", password))));
    }

    private String wrongCodeFor(String realCode) {
        return realCode.equals("000000") ? "111111" : "000000";
    }

    /** Pretends that the cooldown time has passed. */
    private void letCooldownPass() {
        jdbc.update("update otp_codes set created_at = DATEADD('MINUTE', -2, created_at)");
    }

    @Test
    void cannotLogInUntilBothCodesAreVerified() throws Exception {
        Pending p = registerUnverified("Steps");

        loginAs(p.email(), p.password()).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Verification Required"));

        verifyAs("email", p.email(), otp.codeFor(p.email()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emailVerified").value(true))
                .andExpect(jsonPath("$.phoneVerified").value(false))
                .andExpect(jsonPath("$.completed").value(false))
                .andExpect(jsonPath("$.user").doesNotExist())
                .andExpect(header().doesNotExist("Set-Cookie"));
        loginAs(p.email(), p.password()).andExpect(status().isForbidden());

        verifyAs("phone", p.email(), otp.codeFor(p.phone()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true))
                .andExpect(jsonPath("$.token").isNotEmpty());
        loginAs(p.email(), p.password()).andExpect(status().isOk());
    }

    @Test
    void wrongPasswordStillGives401NotTheVerificationHint() throws Exception {
        Pending p = registerUnverified("Hint");
        loginAs(p.email(), "WrongPass1").andExpect(status().isUnauthorized());
    }

    @Test
    void completingVerificationSendsTheWelcomeNotification() throws Exception {
        Account account = register("Welcomed");
        mvc.perform(get("/api/notifications").with(as(account)))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].type").value("WELCOME"));
    }

    @Test
    void wrongCodeIsRejectedAndTheTriesLeftAreCounted() throws Exception {
        Pending p = registerUnverified("Wrong");
        String wrong = wrongCodeFor(otp.codeFor(p.email()));
        verifyAs("email", p.email(), wrong).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Incorrect code. 4 tries left."));
        verifyAs("email", p.email(), wrong).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Incorrect code. 3 tries left."));
        // the right code still works while tries are left
        verifyAs("email", p.email(), otp.codeFor(p.email())).andExpect(status().isOk())
                .andExpect(jsonPath("$.emailVerified").value(true));
    }

    @Test
    void afterFiveWrongGuessesEvenTheRightCodeIsRefusedUntilANewOneIsRequested() throws Exception {
        Pending p = registerUnverified("Locked");
        String realBefore = otp.codeFor(p.email());
        String wrong = wrongCodeFor(realBefore);
        for (int i = 0; i < 5; i++) {
            verifyAs("email", p.email(), wrong).andExpect(status().isBadRequest());
        }
        verifyAs("email", p.email(), realBefore).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Too many wrong attempts")));

        // asking again right away is blocked by the cooldown ...
        resend(p.email(), "EMAIL").andExpect(status().isTooManyRequests());
        // ... and works after the cooldown, with a new code
        letCooldownPass();
        resend(p.email(), "EMAIL").andExpect(status().isNoContent());
        verifyAs("email", p.email(), otp.codeFor(p.email())).andExpect(status().isOk())
                .andExpect(jsonPath("$.emailVerified").value(true));
    }

    @Test
    void anOldCodeStopsWorkingWhenANewOneIsSent() throws Exception {
        Pending p = registerUnverified("Replaced");
        String oldCode = otp.codeFor(p.email());
        letCooldownPass();
        resend(p.email(), "EMAIL").andExpect(status().isNoContent());
        String newCode = otp.codeFor(p.email());
        if (!oldCode.equals(newCode)) {
            verifyAs("email", p.email(), oldCode).andExpect(status().isBadRequest());
        }
        verifyAs("email", p.email(), newCode).andExpect(status().isOk());
    }

    @Test
    void expiredCodeIsRejected() throws Exception {
        Pending p = registerUnverified("Expired");
        jdbc.update("update otp_codes set expires_at = DATEADD('MINUTE', -30, expires_at)");
        verifyAs("email", p.email(), otp.codeFor(p.email())).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("expired")));
    }

    @Test
    void anEmailCodeDoesNotWorkForThePhone() throws Exception {
        Pending p = registerUnverified("Channel");
        String emailCode = otp.codeFor(p.email());
        String phoneCode = otp.codeFor(p.phone());
        if (!emailCode.equals(phoneCode)) {
            verifyAs("phone", p.email(), emailCode).andExpect(status().isBadRequest());
        }
        verifyAs("phone", p.email(), phoneCode).andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneVerified").value(true));
    }

    @Test
    void aFullyVerifiedAccountCannotBeLoggedInWithAJunkCode() throws Exception {
        Account account = register("Junk");
        verifyAs("email", account.email(), "123456").andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(false))
                .andExpect(jsonPath("$.user").doesNotExist())
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(header().doesNotExist("Set-Cookie"));
        verifyAs("phone", account.email(), "123456").andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(false))
                .andExpect(header().doesNotExist("Set-Cookie"));
    }

    @Test
    void verifyingAnUnknownEmailGivesTheSameKindOfError() throws Exception {
        verifyAs("email", "nobody-here@test.com", "123456").andExpect(status().isBadRequest());
    }

    @Test
    void codeMustBeSixDigits() throws Exception {
        Pending p = registerUnverified("Digits");
        verifyAs("email", p.email(), "12345").andExpect(status().isBadRequest());
        verifyAs("email", p.email(), "abcdef").andExpect(status().isBadRequest());
    }

    @Test
    void resendNeverRevealsWhichEmailsHaveAccounts() throws Exception {
        resend("nobody-at-all@test.com", "EMAIL").andExpect(status().isNoContent());
        Account done = register("Resent");
        resend(done.email(), "EMAIL").andExpect(status().isNoContent()); // already verified: nothing is sent
        Pending p = registerUnverified("Resent2");
        resend(p.email(), "PHONE").andExpect(status().isTooManyRequests()); // a code was just sent
        mvc.perform(post("/api/auth/resend-otp").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + p.email() + "\",\"channel\":\"FAX\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void anUnfinishedSignupCanBeStartedAgainWithNewDetails() throws Exception {
        Pending first = registerUnverified("Again");
        verifyAs("email", first.email(), otp.codeFor(first.email())).andExpect(status().isOk());
        letCooldownPass();

        String newPhone = randomPhoneDigits();
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("fullName", "Again Tester", "email", first.email(),
                                "password", "NewPassw0rd", "phone", newPhone))))
                .andExpect(status().isCreated());

        // nothing from the first attempt is trusted: both parts must be verified again
        loginAs(first.email(), "NewPassw0rd").andExpect(status().isForbidden());
        loginAs(first.email(), first.password()).andExpect(status().isUnauthorized());
        verifyAs("email", first.email(), otp.codeFor(first.email())).andExpect(status().isOk());
        verifyAs("phone", first.email(), otp.codeFor("+91" + newPhone)).andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true));
        loginAs(first.email(), "NewPassw0rd").andExpect(status().isOk());
    }

    @Test
    void aVerifiedAccountCannotBeTakenOverByRegisteringAgain() throws Exception {
        Account owner = register("Owner");
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("fullName", "Thief", "email", owner.email(),
                                "password", "Hacked123", "phone", randomPhoneDigits()))))
                .andExpect(status().isConflict());
        loginAs(owner.email(), owner.password()).andExpect(status().isOk());
    }

    @Test
    void aVerifiedPhoneNumberBelongsToOneAccountOnly() throws Exception {
        Account first = register("PhoneOwner");
        String digits = users.findByEmailIgnoreCase(first.email()).orElseThrow().getPhone().substring(3);
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("fullName", "Second Tester",
                                "email", "second-" + System.nanoTime() + "@test.com",
                                "password", "Passw0rd1", "phone", digits))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("already registered")));
    }

    @Test
    void phoneNumberMustBeAValidIndianMobile() throws Exception {
        for (String bad : new String[] {"12345", "5876543210", "98765abcde", "98765 43210"}) {
            mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsString(Map.of("fullName", "Bad Phone", "email",
                                    "bad-" + System.nanoTime() + "@test.com", "password", "Passw0rd1", "phone", bad))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.phone").exists());
        }
    }

    @Test
    void differentWaysOfTypingTheNumberAreStoredInOneFormat() throws Exception {
        String digits = randomPhoneDigits();
        String email = "format-" + System.nanoTime() + "@test.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("fullName", "Format Tester", "email", email,
                                "password", "Passw0rd1", "phone", "+91" + digits))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maskedPhone").value("+91 ******" + digits.substring(6)));
        assertEquals("+91" + digits, users.findByEmailIgnoreCase(email).orElseThrow().getPhone());
        assertEquals("+919876543210", AuthService.normalizePhone("09876543210"));
        assertEquals("+919876543210", AuthService.normalizePhone("919876543210"));
        assertEquals("+919876543210", AuthService.normalizePhone("98765-43210"));
    }

    @Test
    void otpCodesAreStoredOnlyAsHashes() throws Exception {
        Pending p = registerUnverified("Hashed");
        String code = otp.codeFor(p.email());
        String stored = jdbc.queryForObject("select code_hash from otp_codes where channel = 'EMAIL' and user_id = "
                + "(select id from users where email = ?)", String.class, p.email());
        org.junit.jupiter.api.Assertions.assertNotEquals(code, stored);
        assertEquals(64, stored.length());
    }

    @Test
    void verifiedPhoneCannotBeSwappedInTheProfile() throws Exception {
        Account account = register("Profile");
        String current = users.findByEmailIgnoreCase(account.email()).orElseThrow().getPhone();

        mvc.perform(put("/api/users/me").with(as(account)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("fullName", "Profile Renamed", "phone", current, "city", "Pune"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Profile Renamed"));
        mvc.perform(put("/api/users/me").with(as(account)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("fullName", "Profile Renamed", "phone", "9123456789", "city", "Pune"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("cannot be changed")));
    }

    @Test
    void maskingHidesMostOfTheAddress() {
        assertEquals("r***@gmail.com", Masking.email("rohit@gmail.com"));
        assertEquals("+91 ******3210", Masking.phone("+919876543210"));
    }
}
