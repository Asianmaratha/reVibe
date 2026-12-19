package com.revibe;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIntegrationTest extends IntegrationTestBase {

    private String registerJson(String email, String password) throws Exception {
        return json.writeValueAsString(Map.of("fullName", "Test User", "email", email, "password", password,
                "phone", randomPhoneDigits()));
    }

    @Test
    void registerCreatesAnUnverifiedAccountAndDoesNotLogTheUserIn() throws Exception {
        String email = "new-" + UUID.randomUUID() + "@test.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(registerJson(email, "Passw0rd1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.verificationRequired").value(true))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.maskedEmail").value(containsString("***")))
                .andExpect(jsonPath("$.maskedPhone").value(containsString("******")))
                .andExpect(jsonPath("$.user").doesNotExist())
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(header().doesNotExist("Set-Cookie"));
        var saved = users.findByEmailIgnoreCase(email).orElseThrow();
        org.junit.jupiter.api.Assertions.assertFalse(saved.isEmailVerified());
        org.junit.jupiter.api.Assertions.assertFalse(saved.isPhoneVerified());
        org.junit.jupiter.api.Assertions.assertNotNull(otp.codeFor(email));
    }

    @Test
    void verifiedSignupGetsAnHttpOnlyCookie() throws Exception {
        Pending pending = registerUnverified("Cookie");
        verify("email", pending.email(), otp.codeFor(pending.email()));
        mvc.perform(post("/api/auth/verify-phone").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", pending.email(), "otp", otp.codeFor(pending.phone())))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true))
                .andExpect(jsonPath("$.user.email").value(pending.email()))
                .andExpect(jsonPath("$.user.role").value("USER"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andExpect(header().string("Set-Cookie", containsString("HttpOnly")))
                .andExpect(header().string("Set-Cookie", containsString("SameSite=Lax")));
    }

    @Test
    void passwordIsStoredAsBcryptHash() throws Exception {
        Account account = register("Hash");
        String stored = users.findByEmailIgnoreCase(account.email()).orElseThrow().getPasswordHash();
        assertTrue(stored.startsWith("$2"), "password must be a BCrypt hash");
        assertTrue(encoder.matches("Passw0rd1", stored));
    }

    @Test
    void registerIgnoresAnyRoleSentByTheClient() throws Exception {
        String email = "sneaky-" + UUID.randomUUID() + "@test.com";
        String body = json.writeValueAsString(Map.of("fullName", "Sneaky", "email", email, "password", "Passw0rd1",
                "phone", randomPhoneDigits(), "role", "ADMIN"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        org.junit.jupiter.api.Assertions.assertEquals(com.revibe.enums.Role.USER,
                users.findByEmailIgnoreCase(email).orElseThrow().getRole());
    }

    @Test
    void registerRejectsDuplicateEmailWith409() throws Exception {
        Account existing = register("Dup");
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(existing.email().toUpperCase(), "Passw0rd1")))
                .andExpect(status().isConflict());
    }

    @Test
    void registerValidatesEmailPasswordAndName() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("fullName", "A", "email", "not-an-email", "password", "short"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.fieldErrors.phone").exists());
    }

    @Test
    void passwordWithoutNumberIsRejected() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("x-" + UUID.randomUUID() + "@test.com", "onlyletters")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void loginWithCorrectPasswordWorksAndWrongPasswordGives401() throws Exception {
        Account account = register("Login");
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", account.email(), "password", "Passw0rd1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.id").value(account.id()));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", account.email(), "password", "WrongPass1"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    void meRequiresLoginAndReturnsCurrentUser() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        Account account = register("Me");
        mvc.perform(get("/api/auth/me").with(as(account)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(account.email()))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void invalidTokenIsTreatedAsAnonymous() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer not.a.real.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void disabledAccountCannotLogIn() throws Exception {
        Account account = register("Disabled");
        var user = users.findByEmailIgnoreCase(account.email()).orElseThrow();
        user.setEnabled(false);
        users.save(user);
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", account.email(), "password", "Passw0rd1"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void logoutClearsTheCookie() throws Exception {
        Account account = register("Logout");
        mvc.perform(post("/api/auth/logout").with(as(account)))
                .andExpect(status().isNoContent())
                .andExpect(header().string("Set-Cookie", containsString("Max-Age=0")));
    }

    @Test
    void adminEndpointsAreRoleProtected() throws Exception {
        Account user = register("Plain");
        Account admin = createAdmin();
        mvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/users").with(as(user))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/users").with(as(admin))).andExpect(status().isOk());
    }

    @Test
    void errorResponsesNeverContainStackTraces() throws Exception {
        mvc.perform(get("/api/listings/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Listing not found."))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(not(containsString("Exception"))));
    }

    @Test
    void cookieAuthenticatedWritesNeedTheCsrfHeader() throws Exception {
        Account account = register("Csrf");
        // same request, but the token travels in a cookie (like a browser) and there is no X-XSRF-TOKEN header
        mvc.perform(post("/api/auth/logout").cookie(new jakarta.servlet.http.Cookie("revibe_token", account.token())))
                .andExpect(status().isForbidden());
    }
}
