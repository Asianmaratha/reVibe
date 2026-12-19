package com.revibe;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.revibe.entity.User;
import com.revibe.enums.Role;
import com.revibe.repository.CategoryRepository;
import com.revibe.repository.UserRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Shared helpers for the integration tests. They start the whole application on an in-memory H2 database that is
 * created by the same Flyway scripts as MySQL. Requests are sent with an "Authorization: Bearer" header, which is
 * how Postman talks to the API (browsers use the HttpOnly cookie instead).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTestBase {

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected CategoryRepository categories;
    @Autowired protected UserRepository users;
    @Autowired protected PasswordEncoder encoder;
    @Autowired protected OtpCapture otp;
    @Autowired protected JdbcTemplate jdbc;

    protected record Account(Long id, String email, String password, String token) {
    }

    /** A sign-up that has asked for the codes but has not entered them yet. */
    protected record Pending(String email, String phoneDigits, String password) {
        String phone() {
            return "+91" + phoneDigits;
        }
    }

    protected String randomPhoneDigits() {
        return "9" + String.format("%09d", ThreadLocalRandom.current().nextInt(1_000_000_000));
    }

    /** Calls POST /api/auth/register only: the account exists but is not verified and not logged in. */
    protected Pending registerUnverified(String name) throws Exception {
        String email = name.toLowerCase() + "-" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        Pending pending = new Pending(email, randomPhoneDigits(), "Passw0rd1");
        Map<String, Object> body = Map.of("fullName", name + " Tester", "email", email, "password", pending.password(),
                "phone", pending.phoneDigits());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body))).andExpect(status().isCreated());
        return pending;
    }

    protected MvcResult verify(String channel, String email, String code) throws Exception {
        return mvc.perform(post("/api/auth/verify-" + channel).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "otp", code)))).andReturn();
    }

    /** The full sign-up like a real user: register, read the email code, read the SMS code, done (logged in). */
    protected Account register(String name) throws Exception {
        Pending pending = registerUnverified(name);
        MvcResult emailStep = verify("email", pending.email(), otp.codeFor(pending.email()));
        org.junit.jupiter.api.Assertions.assertEquals(200, emailStep.getResponse().getStatus());
        MvcResult phoneStep = verify("phone", pending.email(), otp.codeFor(pending.phone()));
        org.junit.jupiter.api.Assertions.assertEquals(200, phoneStep.getResponse().getStatus());
        JsonNode node = json.readTree(phoneStep.getResponse().getContentAsString());
        return new Account(node.at("/user/id").asLong(), pending.email(), pending.password(), node.get("token").asText());
    }

    /** Admin accounts can only be created in the database, never through the public register endpoint. */
    protected Account createAdmin() throws Exception {
        String email = "admin-" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        User admin = new User();
        admin.setFullName("Admin Tester");
        admin.setEmail(email);
        admin.setPasswordHash(encoder.encode("Passw0rd1"));
        admin.setRole(Role.ADMIN);
        admin.setEmailVerified(true);
        admin.setPhoneVerified(true);
        users.save(admin);
        return login(email, "Passw0rd1");
    }

    protected Account login(String email, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk()).andReturn();
        JsonNode node = json.readTree(result.getResponse().getContentAsString());
        return new Account(node.at("/user/id").asLong(), email, password, node.get("token").asText());
    }

    protected RequestPostProcessor as(Account account) {
        return request -> {
            request.addHeader("Authorization", "Bearer " + account.token());
            return request;
        };
    }

    protected Long anyCategoryId() {
        return categories.findAll().get(0).getId();
    }

    protected Map<String, Object> listingBody(String title, int price, String condition, String location) {
        Map<String, Object> body = new HashMap<>();
        body.put("title", title);
        body.put("description", "A well maintained item with all original accessories included in the box.");
        body.put("categoryId", anyCategoryId());
        body.put("price", price);
        body.put("originalPrice", price * 2);
        body.put("condition", condition);
        body.put("location", location);
        body.put("imageUrls", List.of("https://example.com/photo.jpg"));
        return body;
    }

    protected Long createListing(Account seller, String title, int price, String condition, String location) throws Exception {
        MvcResult result = mvc.perform(post("/api/listings").with(as(seller)).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(listingBody(title, price, condition, location))))
                .andExpect(status().isCreated()).andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    protected Long createListing(Account seller, String title, int price) throws Exception {
        return createListing(seller, title, price, "GOOD", "Mumbai");
    }

    protected Map<String, Object> orderBody(Long listingId) {
        return Map.of("listingId", listingId, "deliveryAddress", "12 Lotus Residency, MG Road, Mumbai",
                "buyerPhone", "9876543210");
    }
}
