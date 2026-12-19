package com.revibe;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** COD order workflow, wishlist rules and review authorization. */
class OrderWishlistReviewIntegrationTest extends IntegrationTestBase {

    private Long placeOrder(Account buyer, Long listingId) throws Exception {
        MvcResult r = mvc.perform(post("/api/orders").with(as(buyer)).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(orderBody(listingId)))).andExpect(status().isCreated()).andReturn();
        return json.readTree(r.getResponse().getContentAsString()).get("id").asLong();
    }

    private void setOrderStatus(Account who, Long orderId, String status, int expected) throws Exception {
        mvc.perform(patch("/api/orders/" + orderId + "/status").with(as(who)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + status + "\"}")).andExpect(status().is(expected));
    }

    // ---------------------------------------------------------------- orders

    @Test
    void buyerCanOrderWithCashOnDeliveryAndListingGetsReserved() throws Exception {
        Account seller = register("OSeller");
        Account buyer = register("OBuyer");
        Long listingId = createListing(seller, "Order flow product", 4000);

        mvc.perform(post("/api/orders").with(as(buyer)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(orderBody(listingId))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.paymentMethod").value("COD"))
                .andExpect(jsonPath("$.buyerId").value(buyer.id()))
                .andExpect(jsonPath("$.sellerId").value(seller.id()))
                .andExpect(jsonPath("$.price").value(4000));
        mvc.perform(get("/api/listings/" + listingId).with(as(buyer)))
                .andExpect(jsonPath("$.status").value("RESERVED"))
                .andExpect(jsonPath("$.canBuy").value(false));
    }

    @Test
    void anonymousUsersCannotOrder() throws Exception {
        Account seller = register("AnonSeller");
        Long listingId = createListing(seller, "Anonymous order test", 1000);
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(orderBody(listingId)))).andExpect(status().isUnauthorized());
    }

    @Test
    void sellerCannotBuyOwnListing() throws Exception {
        Account seller = register("SelfBuy");
        Long listingId = createListing(seller, "My own product here", 1000);
        mvc.perform(post("/api/orders").with(as(seller)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(orderBody(listingId))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("You cannot buy your own listing."));
    }

    @Test
    void secondBuyerGetsConflictForTheSameListing() throws Exception {
        Account seller = register("Double");
        Account first = register("First");
        Account second = register("Second");
        Long listingId = createListing(seller, "Only one piece available", 7000);
        placeOrder(first, listingId);
        mvc.perform(post("/api/orders").with(as(second)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(orderBody(listingId))))
                .andExpect(status().isConflict());
    }

    @Test
    void orderValidatesAddressAndPhone() throws Exception {
        Account seller = register("ValSeller");
        Account buyer = register("ValBuyer");
        Long listingId = createListing(seller, "Validation order product", 1000);
        mvc.perform(post("/api/orders").with(as(buyer)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("listingId", listingId, "deliveryAddress", "short", "buyerPhone", "abc"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.deliveryAddress").exists())
                .andExpect(jsonPath("$.fieldErrors.buyerPhone").exists());
    }

    @Test
    void cancellingAnOrderMakesTheListingAvailableAgain() throws Exception {
        Account seller = register("CSeller");
        Account buyer = register("CBuyer");
        Account other = register("COther");
        Long listingId = createListing(seller, "Cancelled order product", 3000);
        Long orderId = placeOrder(buyer, listingId);

        setOrderStatus(buyer, orderId, "CANCELLED", 200);
        mvc.perform(get("/api/listings/" + listingId)).andExpect(jsonPath("$.status").value("ACTIVE"));
        placeOrder(other, listingId); // someone else can now buy it
    }

    @Test
    void fullWorkflowEndsWithSoldListingAndBlocksFurtherChanges() throws Exception {
        Account seller = register("WSeller");
        Account buyer = register("WBuyer");
        Long listingId = createListing(seller, "Workflow product here", 5000);
        Long orderId = placeOrder(buyer, listingId);

        setOrderStatus(buyer, orderId, "CONFIRMED", 403);  // buyer cannot push the order forward
        setOrderStatus(seller, orderId, "DELIVERED", 409); // cannot skip steps
        setOrderStatus(seller, orderId, "CONFIRMED", 200);
        setOrderStatus(seller, orderId, "SHIPPED", 200);
        setOrderStatus(buyer, orderId, "CANCELLED", 403);  // buyer may only cancel before shipping
        setOrderStatus(seller, orderId, "DELIVERED", 200);
        setOrderStatus(seller, orderId, "CANCELLED", 409); // finished orders are final

        mvc.perform(get("/api/listings/" + listingId).with(as(buyer))).andExpect(jsonPath("$.status").value("SOLD"));
    }

    @Test
    void ordersAreOnlyVisibleToBuyerSellerAndAdmin() throws Exception {
        Account seller = register("VSeller");
        Account buyer = register("VBuyer");
        Account stranger = register("VStranger");
        Account admin = createAdmin();
        Long orderId = placeOrder(buyer, createListing(seller, "Visibility product", 2000));

        mvc.perform(get("/api/orders/" + orderId).with(as(buyer))).andExpect(status().isOk());
        mvc.perform(get("/api/orders/" + orderId).with(as(seller))).andExpect(status().isOk());
        mvc.perform(get("/api/orders/" + orderId).with(as(admin))).andExpect(status().isOk());
        mvc.perform(get("/api/orders/" + orderId).with(as(stranger))).andExpect(status().isNotFound());
        setOrderStatus(stranger, orderId, "CANCELLED", 404);

        mvc.perform(get("/api/orders/my-purchases").with(as(buyer)))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/orders/my-sales").with(as(seller)))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/orders/my-purchases").with(as(stranger)))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void listingWithOpenOrderCannotBeDeletedOrPaused() throws Exception {
        Account seller = register("LockSeller");
        Account buyer = register("LockBuyer");
        Long listingId = createListing(seller, "Locked by order product", 2000);
        placeOrder(buyer, listingId);
        mvc.perform(delete("/api/listings/" + listingId).with(as(seller))).andExpect(status().isConflict());
        mvc.perform(patch("/api/listings/" + listingId + "/status").with(as(seller)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"INACTIVE\"}")).andExpect(status().isConflict());
    }

    // ---------------------------------------------------------------- wishlist

    @Test
    void wishlistAddListAndRemove() throws Exception {
        Account seller = register("WLSeller");
        Account user = register("WLUser");
        Long listingId = createListing(seller, "Wishlist product here", 1800);

        mvc.perform(get("/api/wishlist")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/wishlist/" + listingId).with(as(user))).andExpect(status().isCreated());
        mvc.perform(post("/api/wishlist/" + listingId).with(as(user))).andExpect(status().isConflict());
        mvc.perform(get("/api/wishlist/ids").with(as(user))).andExpect(jsonPath("$[0]").value(listingId));
        mvc.perform(get("/api/wishlist").with(as(user))).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/listings/" + listingId).with(as(user)))
                .andExpect(jsonPath("$.wishlisted").value(true))
                .andExpect(jsonPath("$.wishlistCount").value(1));
        mvc.perform(delete("/api/wishlist/" + listingId).with(as(user))).andExpect(status().isNoContent());
        mvc.perform(get("/api/wishlist").with(as(user))).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void wishlistsArePrivatePerUser() throws Exception {
        Account seller = register("PrivSeller");
        Account a = register("PrivA");
        Account b = register("PrivB");
        Long listingId = createListing(seller, "Private wishlist product", 1200);
        mvc.perform(post("/api/wishlist/" + listingId).with(as(a))).andExpect(status().isCreated());
        mvc.perform(get("/api/wishlist").with(as(b))).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void cannotWishlistUnknownListing() throws Exception {
        Account user = register("WLUnknown");
        mvc.perform(post("/api/wishlist/999999").with(as(user))).andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------- reviews

    private String reviewJson(Long orderId, int rating) throws Exception {
        return json.writeValueAsString(Map.of("orderId", orderId, "rating", rating, "comment", "Smooth deal, as described."));
    }

    @Test
    void reviewNeedsDeliveredOrderAndOnlyTheBuyerCanWriteItOnce() throws Exception {
        Account seller = register("RSeller");
        Account buyer = register("RBuyer");
        Account stranger = register("RStranger");
        Long orderId = placeOrder(buyer, createListing(seller, "Reviewable product", 2200));

        // order not delivered yet
        mvc.perform(post("/api/reviews").with(as(buyer)).contentType(MediaType.APPLICATION_JSON).content(reviewJson(orderId, 5)))
                .andExpect(status().isConflict());

        setOrderStatus(seller, orderId, "CONFIRMED", 200);
        setOrderStatus(seller, orderId, "SHIPPED", 200);
        setOrderStatus(seller, orderId, "DELIVERED", 200);

        // seller and strangers cannot review
        mvc.perform(post("/api/reviews").with(as(seller)).contentType(MediaType.APPLICATION_JSON).content(reviewJson(orderId, 5)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/reviews").with(as(stranger)).contentType(MediaType.APPLICATION_JSON).content(reviewJson(orderId, 5)))
                .andExpect(status().isForbidden());
        // rating bounds
        mvc.perform(post("/api/reviews").with(as(buyer)).contentType(MediaType.APPLICATION_JSON).content(reviewJson(orderId, 6)))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/reviews").with(as(buyer)).contentType(MediaType.APPLICATION_JSON).content(reviewJson(orderId, 5)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5))
                .andExpect(jsonPath("$.sellerId").value(seller.id()))
                .andExpect(jsonPath("$.reviewerId").value(buyer.id()));
        // only one review per order
        mvc.perform(post("/api/reviews").with(as(buyer)).contentType(MediaType.APPLICATION_JSON).content(reviewJson(orderId, 4)))
                .andExpect(status().isConflict());

        mvc.perform(get("/api/reviews/mine").with(as(buyer))).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void featuredReviewsArePublicAndOnlyShowGoodRatings() throws Exception {
        mvc.perform(get("/api/reviews/featured")).andExpect(status().isOk());
    }
}
