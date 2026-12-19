package com.revibe;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ListingIntegrationTest extends IntegrationTestBase {

    @Test
    void anonymousUserCannotCreateListing() throws Exception {
        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(listingBody("Some phone", 1000, "GOOD", "Pune"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createListingReturnsDetailAndIgnoresSellerIdFromClient() throws Exception {
        Account seller = register("Seller");
        Map<String, Object> body = listingBody("Nice laptop for sale", 25000, "EXCELLENT", "Delhi");
        body.put("sellerId", 1); // must be ignored: the seller always comes from the security context
        mvc.perform(post("/api/listings").with(as(seller)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.seller.id").value(seller.id()))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.owner").value(true))
                .andExpect(jsonPath("$.discountPercent").value(50));
    }

    @Test
    void validationRejectsBadListingData() throws Exception {
        Account seller = register("Validator");
        Map<String, Object> body = listingBody("abc", 0, "GOOD", "Pune");
        body.put("description", "too short");
        body.put("originalPrice", null);
        body.put("imageUrls", java.util.List.of());
        mvc.perform(post("/api/listings").with(as(seller)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.description").exists())
                .andExpect(jsonPath("$.fieldErrors.price").exists())
                .andExpect(jsonPath("$.fieldErrors.imageUrls").exists());
    }

    @Test
    void originalPriceCannotBeLowerThanSellingPrice() throws Exception {
        Account seller = register("Pricey");
        Map<String, Object> body = listingBody("Camera with lens", 5000, "GOOD", "Pune");
        body.put("originalPrice", 4000);
        mvc.perform(post("/api/listings").with(as(seller)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void imageLinksMustBeHttpsOrOurOwnUploads() throws Exception {
        Account seller = register("Images");
        Map<String, Object> body = listingBody("Bike with gears", 5000, "GOOD", "Pune");
        body.put("imageUrls", java.util.List.of("javascript:alert(1)"));
        mvc.perform(post("/api/listings").with(as(seller)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sellerCanEditOwnListingAndHistoryIsRecorded() throws Exception {
        Account seller = register("Editor");
        Long id = createListing(seller, "Old title here", 3000);
        Map<String, Object> changed = listingBody("New title here", 2500, "GOOD", "Mumbai");
        mvc.perform(put("/api/listings/" + id).with(as(seller)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(changed)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("New title here"))
                .andExpect(jsonPath("$.price").value(2500));
        mvc.perform(get("/api/listings/" + id + "/history").with(as(seller)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.changeType == 'UPDATED')]").exists())
                .andExpect(jsonPath("$[?(@.changeType == 'CREATED')]").exists());
    }

    @Test
    void otherUsersCannotEditDeleteOrChangeStatusOfAListing() throws Exception {
        Account owner = register("Owner");
        Account intruder = register("Intruder");
        Long id = createListing(owner, "Owner's gaming console", 20000);

        mvc.perform(put("/api/listings/" + id).with(as(intruder)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(listingBody("Hacked title here", 1, "GOOD", "X"))))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/listings/" + id).with(as(intruder))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/listings/" + id + "/status").with(as(intruder)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SOLD\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/listings/" + id + "/history").with(as(intruder))).andExpect(status().isForbidden());
    }

    @Test
    void deletingHidesTheListingFromEveryone() throws Exception {
        Account owner = register("Deleter");
        Long id = createListing(owner, "Table to be deleted", 1500);
        mvc.perform(delete("/api/listings/" + id).with(as(owner))).andExpect(status().isNoContent());
        mvc.perform(get("/api/listings/" + id)).andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/" + id).with(as(owner))).andExpect(status().isNotFound());
    }

    @Test
    void sellerCanPauseAndMarkSold() throws Exception {
        Account owner = register("Status");
        Long id = createListing(owner, "Speaker to pause", 2000);
        mvc.perform(patch("/api/listings/" + id + "/status").with(as(owner)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("INACTIVE"));
        // inactive listings are hidden from the public
        mvc.perform(get("/api/listings/" + id)).andExpect(status().isNotFound());
        mvc.perform(patch("/api/listings/" + id + "/status").with(as(owner)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SOLD\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SOLD"));
        // sellers cannot use moderation-only statuses
        mvc.perform(patch("/api/listings/" + id + "/status").with(as(owner)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REMOVED\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void viewCountIncreasesForVisitorsButNotForTheOwner() throws Exception {
        Account owner = register("Views");
        Long id = createListing(owner, "Counted product here", 900);
        mvc.perform(get("/api/listings/" + id));
        mvc.perform(get("/api/listings/" + id).with(as(owner)));
        mvc.perform(get("/api/listings/" + id).with(as(owner)))
                .andExpect(jsonPath("$.viewCount").value(1));
    }

    @Test
    void contactDetailsAreOnlyVisibleToLoggedInUsers() throws Exception {
        Account owner = register("Contact");
        Account buyer = register("Viewer");
        Long id = createListing(owner, "Contact test product", 900);
        mvc.perform(get("/api/listings/" + id))
                .andExpect(jsonPath("$.seller.contactEmail").doesNotExist());
        mvc.perform(get("/api/listings/" + id).with(as(buyer)))
                .andExpect(jsonPath("$.seller.contactEmail").value(owner.email()));
    }

    // ---------------------------------------------------------------- search & filters

    @Test
    void searchFiltersSortsAndPaginatesOnTheServer() throws Exception {
        Account seller = register("Search");
        String key = "zq" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        createListing(seller, key + " alpha phone", 10000, "LIKE_NEW", "Mumbai");
        createListing(seller, key + " beta phone", 20000, "GOOD", "Mumbai");
        createListing(seller, key + " gamma phone", 30000, "GOOD", "Delhi");

        mvc.perform(get("/api/listings").param("q", key))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(3));
        mvc.perform(get("/api/listings").param("q", key).param("condition", "GOOD"))
                .andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(get("/api/listings").param("q", key).param("location", "delhi"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value(key + " gamma phone"));
        mvc.perform(get("/api/listings").param("q", key).param("minPrice", "15000").param("maxPrice", "25000"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value(key + " beta phone"));
        mvc.perform(get("/api/listings").param("q", key).param("sort", "price_desc"))
                .andExpect(jsonPath("$.content[0].price").value(30000));
        mvc.perform(get("/api/listings").param("q", key).param("sort", "price_asc"))
                .andExpect(jsonPath("$.content[0].price").value(10000));
        mvc.perform(get("/api/listings").param("q", key).param("size", "2").param("page", "1"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void searchMatchesDescriptionAndCategorySlugAndSeller() throws Exception {
        Account seller = register("Slug");
        String key = "kw" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        Map<String, Object> body = listingBody("Plain product name", 1200, "FAIR", "Pune");
        body.put("description", "This description mentions the unique word " + key + " for searching purposes.");
        mvc.perform(post("/api/listings").with(as(seller)).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body))).andExpect(status().isCreated());

        mvc.perform(get("/api/listings").param("q", key)).andExpect(jsonPath("$.totalElements").value(1));
        String slug = categories.findById((Long) body.get("categoryId")).orElseThrow().getSlug();
        mvc.perform(get("/api/listings").param("q", key).param("category", slug)).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/listings").param("q", key).param("category", "no-such-category")).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/listings").param("sellerId", String.valueOf(seller.id()))).andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void searchTreatsPercentSignsLiterally() throws Exception {
        mvc.perform(get("/api/listings").param("q", "%"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void invalidPriceRangeIsRejected() throws Exception {
        mvc.perform(get("/api/listings").param("minPrice", "500").param("maxPrice", "100"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/listings").param("condition", "BROKEN"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void categoriesAreAvailableToEveryone() throws Exception {
        mvc.perform(get("/api/categories"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(10));
    }

    @Test
    void reportingRulesAreEnforced() throws Exception {
        Account owner = register("Reported");
        Account reporter = register("Reporter");
        Long id = createListing(owner, "Suspicious looking product", 500);
        String report = "{\"reason\":\"Looks like a scam\",\"details\":\"Price is too good to be true\"}";
        mvc.perform(post("/api/listings/" + id + "/report").with(as(reporter)).contentType(MediaType.APPLICATION_JSON).content(report))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/listings/" + id + "/report").with(as(reporter)).contentType(MediaType.APPLICATION_JSON).content(report))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/listings/" + id + "/report").with(as(owner)).contentType(MediaType.APPLICATION_JSON).content(report))
                .andExpect(status().isBadRequest());
    }
}
