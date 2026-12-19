package com.revibe.seed;

import com.revibe.entity.Category;
import com.revibe.entity.ContactMessage;
import com.revibe.entity.Listing;
import com.revibe.entity.ListingReport;
import com.revibe.entity.NewsletterSubscriber;
import com.revibe.entity.Order;
import com.revibe.entity.Review;
import com.revibe.entity.User;
import com.revibe.entity.Wishlist;
import com.revibe.entity.WishlistItem;
import com.revibe.enums.ChangeType;
import com.revibe.enums.ItemCondition;
import com.revibe.enums.ListingStatus;
import com.revibe.enums.OrderStatus;
import com.revibe.enums.Role;
import com.revibe.repository.CategoryRepository;
import com.revibe.repository.ContactMessageRepository;
import com.revibe.repository.ListingReportRepository;
import com.revibe.repository.ListingRepository;
import com.revibe.repository.NewsletterSubscriberRepository;
import com.revibe.repository.OrderRepository;
import com.revibe.repository.ReviewRepository;
import com.revibe.repository.UserRepository;
import com.revibe.repository.WishlistItemRepository;
import com.revibe.repository.WishlistRepository;
import com.revibe.enums.NotificationType;
import com.revibe.service.HistoryService;
import com.revibe.service.NotificationService;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * DEVELOPMENT ONLY. Fills an empty database with demo users, listings, orders, reviews, a wishlist and
 * reports so the website never looks empty. It only runs with the "dev" profile and only when there are no
 * users yet. In production (profile "prod") this class is not even created.
 */
@Component
@Profile("dev")
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DevDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    public static final String ADMIN_EMAIL = "admin@revibe.com";
    public static final String ADMIN_PASSWORD = "Admin@123";
    public static final String DEMO_EMAIL = "demo@revibe.com";
    public static final String DEMO_PASSWORD = "Demo@1234";
    private static final String SELLER_PASSWORD = "Seller@123";

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ListingRepository listingRepository;
    private final OrderRepository orderRepository;
    private final ReviewRepository reviewRepository;
    private final WishlistRepository wishlistRepository;
    private final WishlistItemRepository wishlistItemRepository;
    private final ListingReportRepository reportRepository;
    private final ContactMessageRepository contactRepository;
    private final NewsletterSubscriberRepository newsletterRepository;
    private final HistoryService historyService;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final NotificationService notifications;

    public DevDataSeeder(UserRepository userRepository, CategoryRepository categoryRepository,
                         ListingRepository listingRepository, OrderRepository orderRepository,
                         ReviewRepository reviewRepository, WishlistRepository wishlistRepository,
                         WishlistItemRepository wishlistItemRepository, ListingReportRepository reportRepository,
                         ContactMessageRepository contactRepository,
                         NewsletterSubscriberRepository newsletterRepository, HistoryService historyService,
                         PasswordEncoder passwordEncoder, JdbcTemplate jdbc, TransactionTemplate tx,
                         NotificationService notifications) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.listingRepository = listingRepository;
        this.orderRepository = orderRepository;
        this.reviewRepository = reviewRepository;
        this.wishlistRepository = wishlistRepository;
        this.wishlistItemRepository = wishlistItemRepository;
        this.reportRepository = reportRepository;
        this.contactRepository = contactRepository;
        this.newsletterRepository = newsletterRepository;
        this.historyService = historyService;
        this.passwordEncoder = passwordEncoder;
        this.jdbc = jdbc;
        this.tx = tx;
        this.notifications = notifications;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("Seeder skipped: database already has users.");
            return;
        }
        tx.executeWithoutResult(status -> seed());
        log.info("Demo data created. Admin: {} / {}   Demo user: {} / {}", ADMIN_EMAIL, ADMIN_PASSWORD, DEMO_EMAIL, DEMO_PASSWORD);
    }

    // ----------------------------------------------------------------------------------------------

    private record Item(String title, String description, String category, int price, Integer original,
                        ItemCondition condition, String location, int seller, String keywords, int views,
                        ListingStatus status) {
    }

    private void seed() {
        // index 0 = demo user, 1..5 = other sellers
        List<User> people = new ArrayList<>();
        people.add(user("Riya Sharma", DEMO_EMAIL, DEMO_PASSWORD, Role.USER, "Mumbai", "9820012345", 55));
        people.add(user("Arjun Mehta", "arjun@revibe.com", SELLER_PASSWORD, Role.USER, "Delhi", "9811122233", 50));
        people.add(user("Priya Nair", "priya@revibe.com", SELLER_PASSWORD, Role.USER, "Bengaluru", "9845011122", 46));
        people.add(user("Karan Singh", "karan@revibe.com", SELLER_PASSWORD, Role.USER, "Pune", "9822233344", 40));
        people.add(user("Sneha Iyer", "sneha@revibe.com", SELLER_PASSWORD, Role.USER, "Chennai", "9840099887", 33));
        people.add(user("Vikram Rao", "vikram@revibe.com", SELLER_PASSWORD, Role.USER, "Hyderabad", "9848877665", 28));
        user("Aarav Admin", ADMIN_EMAIL, ADMIN_PASSWORD, Role.ADMIN, "Mumbai", "9000000000", 60);

        Map<String, Category> categories = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(Category::getSlug, Function.identity()));

        List<Item> items = items();
        List<Listing> listings = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            listings.add(createListing(items.get(i), i, people, categories));
        }

        createOrdersAndReviews(items, listings, people);
        createWishlists(listings, people);
        createReportsAndMessages(listings, people);
    }

    private User user(String name, String email, String password, Role role, String city, String phone, int daysAgo) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(password));
        u.setRole(role);
        u.setCity(city);
        u.setPhone(phone);
        u.setEmailVerified(true);
        u.setPhoneVerified(true);
        u = userRepository.saveAndFlush(u);
        notifications.send(u.getId(), NotificationType.WELCOME, "Welcome to ReVibe",
                "Your account is ready. Browse items, save favourites or list something you want to sell.", "/explore");
        backdate("users", u.getId(), LocalDateTime.now().minusDays(daysAgo + 120L));
        return u;
    }

    private Listing createListing(Item it, int index, List<User> people, Map<String, Category> categories) {
        Listing l = new Listing();
        User seller = people.get(it.seller());
        l.setSeller(seller);
        l.setCategory(categories.get(it.category()));
        l.setTitle(it.title());
        l.setDescription(it.description());
        l.setPrice(BigDecimal.valueOf(it.price()));
        l.setOriginalPrice(it.original() == null ? null : BigDecimal.valueOf(it.original()));
        l.setItemCondition(it.condition());
        l.setLocation(it.location());
        l.setStatus(ListingStatus.ACTIVE);
        l.setViewCount(it.views());
        String[] words = it.keywords().split(",");
        List<String> images = new ArrayList<>();
        for (int k = 0; k < 3; k++) {
            // keyword based public photos. "lock" keeps the same picture on every reload.
            images.add("https://loremflickr.com/800/600/" + words[0] + (words.length > 1 ? "," + words[1] : "")
                    + "?lock=" + (index * 10 + k + 1));
        }
        l.replaceImages(images);
        l = listingRepository.saveAndFlush(l);
        historyService.record(l, seller, ChangeType.CREATED, null,
                HistoryService.map("title", l.getTitle(), "price", l.getPrice(), "status", "ACTIVE"));
        if (index % 6 == 2 && it.original() != null) {
            historyService.record(l, seller, ChangeType.UPDATED, HistoryService.map("price", it.price() + 1500),
                    HistoryService.map("price", l.getPrice()));
        }
        backdate("listings", l.getId(), LocalDateTime.now().minusHours(index * 29L + 5));
        return l;
    }

    private void createOrdersAndReviews(List<Item> items, List<Listing> listings, List<User> people) {
        String[] comments = {
                "Exactly as described. Smooth handover, would buy again!",
                "Great condition and very polite seller. Highly recommended.",
                "Item was cleaner than I expected. Quick and honest dealing.",
                "Packed really well and delivered on time. Thank you!",
                "Good product, small scratches as mentioned. Fair price.",
                "Seller answered all my questions patiently. Smooth experience."};
        int[] ratings = {5, 4, 5, 5, 4, 3};
        int reviewNo = 0;
        int monthOffset = 0;
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            Listing l = listings.get(i);
            if (it.status() == ListingStatus.ACTIVE) {
                continue;
            }
            User seller = people.get(it.seller());
            User buyer = people.get((it.seller() + 5) % 6);
            OrderStatus os = it.status() == ListingStatus.SOLD ? OrderStatus.DELIVERED
                    : (it.title().startsWith("Bosch") ? OrderStatus.PENDING : OrderStatus.SHIPPED);
            Order o = saveOrder(l, buyer, seller, os, "Flat 12, Lotus Residency, MG Road, " + buyer.getCity());
            LocalDateTime when = LocalDateTime.now().minusDays(monthOffset * 28L + 3);
            if (os == OrderStatus.DELIVERED) {
                monthOffset = (monthOffset + 1) % 6;
            }
            backdate("orders", o.getId(), when);
            l.setStatus(it.status());
            listingRepository.saveAndFlush(l);
            if (os == OrderStatus.DELIVERED && reviewNo < comments.length) {
                Review r = new Review();
                r.setOrder(o);
                r.setReviewer(buyer);
                r.setSeller(seller);
                r.setRating(ratings[reviewNo]);
                r.setComment(comments[reviewNo]);
                r = reviewRepository.saveAndFlush(r);
                backdate("reviews", r.getId(), when.plusDays(2));
                reviewNo++;
            }
        }
        // a cancelled order: the listing went back to ACTIVE
        Order cancelled = saveOrder(listings.get(5), people.get(0), people.get(items.get(5).seller()),
                OrderStatus.CANCELLED, "Flat 12, Lotus Residency, MG Road, Mumbai");
        backdate("orders", cancelled.getId(), LocalDateTime.now().minusDays(9));
    }

    private Order saveOrder(Listing l, User buyer, User seller, OrderStatus status, String address) {
        Order o = new Order();
        o.setListing(l);
        o.setBuyer(buyer);
        o.setSeller(seller);
        o.setPriceAtPurchase(l.getPrice());
        o.setStatus(status);
        o.setDeliveryAddress(address);
        o.setBuyerPhone(buyer.getPhone());
        o.setNote("Please call before delivery.");
        o = orderRepository.saveAndFlush(o);
        seedOrderNotifications(o, l, buyer, seller, status);
        return o;
    }

    /** Demo notifications that match the demo order, so the bell is not empty on the first run. */
    private void seedOrderNotifications(Order o, Listing l, User buyer, User seller, OrderStatus status) {
        String title = l.getTitle();
        switch (status) {
            case PENDING -> {
                notifications.send(buyer.getId(), NotificationType.ORDER_PLACED, "Order placed",
                        "Your order for \"" + title + "\" is placed. You pay cash on delivery.", "/orders/purchases");
                notifications.send(seller.getId(), NotificationType.NEW_ORDER, "New order received",
                        buyer.getFullName() + " wants to buy \"" + title + "\". Please confirm the order.", "/seller/pending");
            }
            case SHIPPED -> {
                notifications.send(buyer.getId(), NotificationType.ORDER_SHIPPED, "Order shipped",
                        "Your order for \"" + title + "\" is on its way. Estimated delivery: 3 to 5 days.", "/orders/purchases");
                notifications.send(seller.getId(), NotificationType.NEW_ORDER, "New order received",
                        buyer.getFullName() + " ordered \"" + title + "\".", "/orders/sales");
            }
            case DELIVERED -> {
                notifications.send(buyer.getId(), NotificationType.ORDER_DELIVERED, "Order delivered",
                        "Your order for \"" + title + "\" was delivered. Please rate the seller.", "/orders/purchases");
                notifications.send(seller.getId(), NotificationType.SALE_COMPLETED, "Sale completed",
                        "\"" + title + "\" was delivered to " + buyer.getFullName() + ".", "/orders/sales");
            }
            case CANCELLED -> notifications.send(seller.getId(), NotificationType.ORDER_CANCELLED, "Order cancelled",
                    "The buyer cancelled the order for \"" + title + "\". Your listing is active again.", "/orders/sales");
            default -> { }
        }
    }

    private void createWishlists(List<Listing> listings, List<User> people) {
        wishlist(people.get(0), listings, 0, 2, 6, 12, 16);
        wishlist(people.get(1), listings, 3, 10, 11);
        wishlist(people.get(2), listings, 0, 3, 10);
    }

    private void wishlist(User u, List<Listing> listings, int... indexes) {
        Wishlist w = new Wishlist();
        w.setUser(u);
        w = wishlistRepository.saveAndFlush(w);
        for (int idx : indexes) {
            if (listings.get(idx).getSeller().getId().equals(u.getId())) {
                continue;
            }
            WishlistItem item = new WishlistItem();
            item.setWishlist(w);
            item.setListing(listings.get(idx));
            wishlistItemRepository.save(item);
        }
    }

    private void createReportsAndMessages(List<Listing> listings, List<User> people) {
        Listing suspicious = listings.get(listings.size() - 1);
        report(suspicious, people.get(0), "Looks like a scam", "Price is unrealistic and the seller asks for advance payment.");
        report(suspicious, people.get(2), "Suspicious pricing", "Brand new iPhone 15 Pro Max for 9,999 cannot be real.");
        report(listings.get(15), people.get(3), "Wrong category", "This should be under Home Appliances.");

        ContactMessage m1 = new ContactMessage();
        m1.setName("Rohit Verma");
        m1.setEmail("rohit@example.com");
        m1.setMessage("Hi team, how do I get a verified seller badge? Loving the platform so far!");
        contactRepository.save(m1);
        ContactMessage m2 = new ContactMessage();
        m2.setName("Ananya Das");
        m2.setEmail("ananya@example.com");
        m2.setMessage("Is there a way to bulk upload listings? I am clearing out my old books.");
        contactRepository.save(m2);

        for (String e : List.of("hello@example.com", "student@example.com")) {
            NewsletterSubscriber s = new NewsletterSubscriber();
            s.setEmail(e);
            newsletterRepository.save(s);
        }
    }

    private void report(Listing l, User reporter, String reason, String details) {
        ListingReport r = new ListingReport();
        r.setListing(l);
        r.setReporter(reporter);
        r.setReason(reason);
        r.setDetails(details);
        reportRepository.save(r);
    }

    /** Auditing always writes "now". For nicer charts and "recently listed" ordering we move the dates back. */
    private void backdate(String table, Long id, LocalDateTime when) {
        Timestamp ts = Timestamp.valueOf(when);
        jdbc.update("update " + table + " set created_at = ?, updated_at = ? where id = ?", ts, ts, id);
    }

    // ----------------------------------------------------------------------------------------------

    private List<Item> items() {
        ItemCondition LN = ItemCondition.LIKE_NEW, EX = ItemCondition.EXCELLENT, GD = ItemCondition.GOOD, FR = ItemCondition.FAIR;
        ListingStatus A = ListingStatus.ACTIVE, S = ListingStatus.SOLD, R = ListingStatus.RESERVED;
        return List.of(
            new Item("iPhone 13 (128GB) Midnight", "Used for 14 months with a case and screen guard from day one. Battery health 91%, no scratches, Face ID works perfectly. Box, cable and invoice included.", "mobiles", 38500, 59900, EX, "Mumbai", 1, "iphone,smartphone", 540, A),
            new Item("Samsung Galaxy S21 FE 5G", "6GB/128GB in Graphite. Great camera and a smooth AMOLED display. Minor wear on the frame, screen is spotless. Original charger available.", "mobiles", 21000, 54999, GD, "Delhi", 2, "samsung,phone", 310, A),
            new Item("OnePlus 9 Pro 256GB", "Morning Mist colour, 12GB RAM. Hasselblad camera still amazing. Used carefully, always with a case. Warp charger and box included.", "mobiles", 27500, 64999, LN, "Bengaluru", 3, "smartphone,mobile", 205, A),
            new Item("MacBook Air M1 (8GB / 256GB)", "Space Gray, 112 battery cycles. Perfect for students and office work. Keyboard and trackpad are like new. Original charger and invoice available.", "laptops", 52000, 92900, EX, "Mumbai", 0, "macbook,laptop", 780, A),
            new Item("Dell XPS 13 (i7, 16GB, 512GB SSD)", "Premium ultrabook with a bright 13.4 inch display. Small dent on the lid corner, everything else works flawlessly. Comes with the original 65W charger.", "laptops", 48000, 135000, GD, "Pune", 4, "dell,laptop", 190, A),
            new Item("HP Pavilion Gaming Laptop GTX 1650", "Ryzen 5, 8GB RAM, 512GB SSD. Plays most esports titles smoothly. Fans cleaned recently. Includes a cooling pad and a gaming mouse.", "laptops", 34500, 68000, GD, "Hyderabad", 5, "gaming,laptop", 260, A),
            new Item("Sony WH-1000XM4 Wireless Headphones", "Industry leading noise cancelling. Used lightly for office calls. Ear pads in great shape. Comes with the hard case and all cables.", "accessories", 11500, 29990, LN, "Chennai", 2, "headphones", 430, A),
            new Item("Canon EOS 200D DSLR + 18-55mm lens", "Shutter count under 9,000. Perfect starter camera for photography and vlogging. Includes two batteries, a 64GB card and a camera bag.", "electronics", 29500, 55000, GD, "Mumbai", 1, "camera,dslr", 300, A),
            new Item("Samsung 43 inch 4K Smart TV", "Crystal 4K UHD display with built-in streaming apps. Moving cities so selling. Wall mount and remote included. No dead pixels.", "electronics", 18500, 42000, GD, "Delhi", 3, "television", 150, A),
            new Item("Apple Watch Series 6 GPS 44mm", "Blue aluminium case with a sport band. Battery easily lasts a full day. Includes two extra straps and the magnetic charger.", "accessories", 17500, 43900, EX, "Bengaluru", 4, "smartwatch", 275, A),
            new Item("PlayStation 5 Disc Edition", "Console in perfect working condition with one DualSense controller and three games. Purchased last year, always kept in a ventilated shelf.", "gaming", 36000, 49990, EX, "Pune", 0, "playstation,console", 610, A),
            new Item("Xbox Series S + extra controller", "512GB digital console with two controllers and a 3 month Game Pass code still unused. Great for casual gaming.", "gaming", 20500, 34990, GD, "Hyderabad", 1, "xbox,console", 220, A),
            new Item("Nintendo Switch OLED White", "Barely used, perfect OLED screen with a tempered glass already fitted. Comes with a carry case and two popular games.", "gaming", 22000, 34999, LN, "Chennai", 5, "nintendo,gaming", 340, A),
            new Item("Wooden 3-Seater Sofa (Sheesham)", "Solid sheesham wood frame with thick cushions in grey fabric. Very comfortable and sturdy. Buyer arranges pickup, I can help with loading.", "furniture", 14500, 32000, GD, "Mumbai", 2, "sofa", 120, A),
            new Item("Ergonomic Office Chair with Lumbar Support", "Mesh back, adjustable arms and height. Used for work from home for one year. Wheels are smooth and the gas lift is strong.", "furniture", 5200, 11500, EX, "Bengaluru", 3, "office,chair", 95, A),
            new Item("Queen Size Bed with Storage", "Engineered wood bed with hydraulic storage underneath. Mattress not included. Some scratches on the side panel, hence the price.", "furniture", 12000, 28000, FR, "Delhi", 4, "bed,bedroom", 80, A),
            new Item("LG 7kg Front Load Washing Machine", "Inverter motor, very quiet. Serviced six months ago. Works perfectly, selling because we are upgrading to a bigger capacity.", "home-appliances", 15500, 34000, GD, "Pune", 5, "washing,machine", 140, A),
            new Item("IFB 25L Convection Microwave", "Bake, grill and reheat. Used mainly for reheating so the interior is spotless. Comes with the grill rack and a baking tray.", "home-appliances", 6200, 14500, EX, "Hyderabad", 0, "microwave", 90, A),
            new Item("Philips Air Fryer HD9200", "Used only a handful of times. Makes crispy snacks with very little oil. Basket is clean and non-stick coating is intact.", "home-appliances", 3400, 8995, LN, "Chennai", 1, "airfryer,kitchen", 160, A),
            new Item("Hybrid Mountain Bike 21-speed", "Aluminium frame, front suspension, disc brakes. Recently serviced with new tyres. Ideal for city rides and weekend trails.", "sports", 8500, 19500, GD, "Bengaluru", 2, "bicycle,mountainbike", 200, A),
            new Item("Yonex Badminton Racket Set (2 rackets)", "Two graphite rackets with covers and a pack of shuttles. Strings were changed last month. Great for club level play.", "sports", 2200, 5400, EX, "Mumbai", 3, "badminton,racket", 70, A),
            new Item("Adjustable Dumbbell Set 20kg", "Rubber coated plates with a chrome bar. No rust. Perfect for a home workout corner. Local pickup preferred.", "sports", 2800, 6000, GD, "Delhi", 4, "dumbbell,fitness", 110, A),
            new Item("Levi's Leather Biker Jacket (Size M)", "Genuine leather jacket in black. Worn only for a couple of winters. Zips and lining are perfect. Smells fresh, no cracks.", "fashion", 3800, 9500, EX, "Pune", 5, "leather,jacket", 130, A),
            new Item("Nike Air Max 270 (UK 9)", "Authentic pair with original box. Cleaned and sanitised. Soles still have plenty of life left, light creasing on the toe box.", "fashion", 4200, 12995, GD, "Hyderabad", 0, "sneakers,shoes", 210, A),
            new Item("Harry Potter Complete Box Set (7 books)", "Paperback edition in a collector's slipcase. All pages intact, only the box has slight wear. A great gift for a young reader.", "books", 2400, 6500, GD, "Chennai", 1, "books,fantasy", 175, A),
            new Item("Engineering Mathematics Textbook Bundle", "Four books covering first and second year engineering mathematics. Some highlighting inside, all pages present.", "books", 900, 2600, FR, "Mumbai", 2, "textbooks,books", 60, A),
            new Item("Kindle Paperwhite 11th Gen 16GB", "Waterproof, warm light, weeks of battery. Comes with a fabric cover. Includes a few hundred books already loaded.", "electronics", 7900, 14999, EX, "Bengaluru", 3, "kindle,ereader", 145, A),
            new Item("JBL Flip 5 Bluetooth Speaker", "Powerful sound and fully waterproof. Teal colour, battery still lasts around 10 hours. Charging cable included.", "electronics", 4200, 9999, GD, "Delhi", 4, "speaker,bluetooth", 105, A),
            new Item("iPad 9th Gen 64GB Wi-Fi", "Space Gray with a smart cover. Used for online classes and note taking. Screen is spotless. Sold, delivered to the buyer.", "mobiles", 22500, 33900, EX, "Pune", 5, "ipad,tablet", 250, S),
            new Item("Fujifilm Instax Mini 11 Camera", "Instant camera in Ice White with a pack of films. Fun for parties and travel. Sold to a happy buyer.", "electronics", 3300, 6999, LN, "Mumbai", 1, "camera,polaroid", 85, S),
            new Item("boAt Rockerz 450 Headphones", "Bluetooth on-ear headphones with deep bass. Battery lasts 15 hours. Sold and delivered.", "accessories", 900, 2490, GD, "Chennai", 0, "headphones", 50, S),
            new Item("Study Table with Drawers", "Sturdy engineered wood table with two drawers and a shelf. Ideal for a student room. Sold and delivered.", "furniture", 3200, 7500, GD, "Hyderabad", 2, "desk,table", 70, S),
            new Item("Cosco Football Size 5 with Pump", "Match quality football, barely used, comes with a hand pump. Sold and delivered.", "sports", 600, 1400, EX, "Bengaluru", 3, "football", 40, S),
            new Item("Ray-Ban Aviator Classic Sunglasses", "Gold frame with green lenses, includes the original case and cloth. Sold and delivered.", "accessories", 4800, 10500, EX, "Delhi", 4, "sunglasses", 120, S),
            new Item("Bosch Mixer Grinder 750W", "Three stainless steel jars, strong motor, used for two years. Order placed, waiting for seller confirmation.", "home-appliances", 2500, 5200, GD, "Pune", 5, "blender,kitchen", 55, R),
            new Item("Realme Pad Mini 4/64GB", "Lightweight tablet with a bright display, great for reading and videos. Order has been shipped to the buyer.", "mobiles", 8900, 14999, GD, "Mumbai", 1, "tablet", 60, R),
            new Item("BRAND NEW iPhone 15 Pro Max urgent sale", "Sealed box piece, urgent sale. Pay in advance using a gift card to confirm, no inspection possible. Only whatsapp.", "mobiles", 9999, 159900, LN, "Delhi", 5, "iphone", 40, A)
        );
    }
}
