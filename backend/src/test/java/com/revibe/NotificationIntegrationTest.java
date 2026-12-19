package com.revibe;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NotificationIntegrationTest extends IntegrationTestBase {

    private Long placeOrder(Account buyer, Long listingId) throws Exception {
        MvcResult r = mvc.perform(post("/api/orders").with(as(buyer)).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(orderBody(listingId)))).andExpect(status().isCreated()).andReturn();
        return json.readTree(r.getResponse().getContentAsString()).get("id").asLong();
    }

    private void setStatus(Account who, Long orderId, String status) throws Exception {
        mvc.perform(patch("/api/orders/" + orderId + "/status").with(as(who)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + status + "\"}")).andExpect(status().isOk());
    }

    private long unread(Account who) throws Exception {
        MvcResult r = mvc.perform(get("/api/notifications/unread-count").with(as(who)))
                .andExpect(status().isOk()).andReturn();
        return json.readTree(r.getResponse().getContentAsString()).get("count").asLong();
    }

    @Test
    void notificationsNeedLogin() throws Exception {
        mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/notifications/unread-count")).andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/notifications/read-all")).andExpect(status().isUnauthorized());
    }

    @Test
    void newUserGetsAWelcomeNotification() throws Exception {
        Account user = register("Welcome");
        mvc.perform(get("/api/notifications").with(as(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].type").value("WELCOME"))
                .andExpect(jsonPath("$.content[0].read").value(false));
        org.junit.jupiter.api.Assertions.assertEquals(1, unread(user));
    }

    @Test
    void placingAnOrderNotifiesBuyerAndSeller() throws Exception {
        Account seller = register("NSeller");
        Account buyer = register("NBuyer");
        Long listingId = createListing(seller, "Notification test camera", 6000);
        placeOrder(buyer, listingId);

        mvc.perform(get("/api/notifications").with(as(buyer)))
                .andExpect(jsonPath("$.content[0].type").value("ORDER_PLACED"))
                .andExpect(jsonPath("$.content[0].message").value(org.hamcrest.Matchers.containsString("Notification test camera")))
                .andExpect(jsonPath("$.content[0].link").value("/orders/purchases"));
        mvc.perform(get("/api/notifications").with(as(seller)))
                .andExpect(jsonPath("$.content[0].type").value("NEW_ORDER"))
                .andExpect(jsonPath("$.content[0].message").value(org.hamcrest.Matchers.containsString("NBuyer Tester")))
                .andExpect(jsonPath("$.content[0].link").value("/seller/pending"));
    }

    @Test
    void everyOrderStepTellsTheBuyer() throws Exception {
        Account seller = register("StepSeller");
        Account buyer = register("StepBuyer");
        Long orderId = placeOrder(buyer, createListing(seller, "Step by step product", 3000));

        setStatus(seller, orderId, "CONFIRMED");
        mvc.perform(get("/api/notifications").with(as(buyer))).andExpect(jsonPath("$.content[0].type").value("ORDER_CONFIRMED"));

        setStatus(seller, orderId, "SHIPPED");
        mvc.perform(get("/api/notifications").with(as(buyer)))
                .andExpect(jsonPath("$.content[0].type").value("ORDER_SHIPPED"))
                .andExpect(jsonPath("$.content[0].message").value(org.hamcrest.Matchers.containsString("Estimated delivery")));

        setStatus(seller, orderId, "DELIVERED");
        mvc.perform(get("/api/notifications").with(as(buyer))).andExpect(jsonPath("$.content[0].type").value("ORDER_DELIVERED"));
        mvc.perform(get("/api/notifications").with(as(seller))).andExpect(jsonPath("$.content[0].type").value("SALE_COMPLETED"));
    }

    @Test
    void cancellingNotifiesTheOtherSide() throws Exception {
        Account seller = register("CancelSeller");
        Account buyer = register("CancelBuyer");
        Long orderId = placeOrder(buyer, createListing(seller, "Cancel notification item", 2500));

        setStatus(buyer, orderId, "CANCELLED");
        mvc.perform(get("/api/notifications").with(as(seller)))
                .andExpect(jsonPath("$.content[0].type").value("ORDER_CANCELLED"))
                .andExpect(jsonPath("$.content[0].message").value(org.hamcrest.Matchers.containsString("buyer cancelled")));
    }

    @Test
    void reviewNotifiesTheSeller() throws Exception {
        Account seller = register("RevSeller");
        Account buyer = register("RevBuyer");
        Long orderId = placeOrder(buyer, createListing(seller, "Review notification item", 2200));
        setStatus(seller, orderId, "CONFIRMED");
        setStatus(seller, orderId, "SHIPPED");
        setStatus(seller, orderId, "DELIVERED");
        mvc.perform(post("/api/reviews").with(as(buyer)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"orderId\":" + orderId + ",\"rating\":4,\"comment\":\"Nice\"}")).andExpect(status().isCreated());

        mvc.perform(get("/api/notifications").with(as(seller)))
                .andExpect(jsonPath("$.content[0].type").value("NEW_REVIEW"))
                .andExpect(jsonPath("$.content[0].message").value(org.hamcrest.Matchers.containsString("4/5")));
    }

    @Test
    void markReadAndMarkAllRead() throws Exception {
        Account seller = register("ReadSeller");
        Account buyer = register("ReadBuyer");
        placeOrder(buyer, createListing(seller, "Read test product", 1500));
        placeOrder(buyer, createListing(seller, "Read test product two", 1600));
        // seller has: welcome + 2 new orders
        org.junit.jupiter.api.Assertions.assertEquals(3, unread(seller));

        MvcResult r = mvc.perform(get("/api/notifications").with(as(seller))).andReturn();
        JsonNode first = json.readTree(r.getResponse().getContentAsString()).at("/content/0");
        mvc.perform(patch("/api/notifications/" + first.get("id").asLong() + "/read").with(as(seller)))
                .andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertEquals(2, unread(seller));

        mvc.perform(patch("/api/notifications/read-all").with(as(seller))).andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertEquals(0, unread(seller));
        mvc.perform(get("/api/notifications").with(as(seller))).andExpect(jsonPath("$.content[0].read").value(true));
    }

    @Test
    void usersCannotTouchEachOthersNotifications() throws Exception {
        Account owner = register("NOwner");
        Account other = register("NOther");
        MvcResult r = mvc.perform(get("/api/notifications").with(as(owner))).andReturn();
        long id = json.readTree(r.getResponse().getContentAsString()).at("/content/0/id").asLong();

        mvc.perform(patch("/api/notifications/" + id + "/read").with(as(other))).andExpect(status().isNotFound());
        org.junit.jupiter.api.Assertions.assertEquals(1, unread(owner));
        mvc.perform(get("/api/notifications").with(as(other))).andExpect(jsonPath("$.content[?(@.id == " + id + ")]").isEmpty());
    }

    @Test
    void failedOrderCreatesNoNotification() throws Exception {
        Account seller = register("FailSeller");
        Long listingId = createListing(seller, "Own item no notification", 1000);
        mvc.perform(post("/api/orders").with(as(seller)).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(orderBody(listingId)))).andExpect(status().isBadRequest());
        org.junit.jupiter.api.Assertions.assertEquals(1, unread(seller)); // only the welcome message
    }
}
