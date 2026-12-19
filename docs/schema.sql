-- ReVibe database schema (MySQL 8). Managed by Flyway.
-- Never edit this file after it has run once; add V3__..., V4__... for changes.

CREATE TABLE users (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    phone         VARCHAR(20),
    city          VARCHAR(100),
    avatar_url    VARCHAR(300),
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE categories (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(60)  NOT NULL,
    slug        VARCHAR(60)  NOT NULL,
    icon        VARCHAR(40)  NOT NULL,
    description VARCHAR(200),
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    CONSTRAINT uk_categories_name UNIQUE (name),
    CONSTRAINT uk_categories_slug UNIQUE (slug)
);

CREATE TABLE listings (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    seller_id      BIGINT        NOT NULL,
    category_id    BIGINT        NOT NULL,
    title          VARCHAR(150)  NOT NULL,
    description    VARCHAR(2000) NOT NULL,
    price          DECIMAL(12,2) NOT NULL,
    original_price DECIMAL(12,2),
    item_condition VARCHAR(20)   NOT NULL,
    location       VARCHAR(100)  NOT NULL,
    status         VARCHAR(20)   NOT NULL,
    view_count     INT           NOT NULL DEFAULT 0,
    version        BIGINT        NOT NULL DEFAULT 0,
    created_at     DATETIME(6)   NOT NULL,
    updated_at     DATETIME(6)   NOT NULL,
    CONSTRAINT fk_listings_seller   FOREIGN KEY (seller_id)   REFERENCES users (id),
    CONSTRAINT fk_listings_category FOREIGN KEY (category_id) REFERENCES categories (id),
    CONSTRAINT ck_listings_price CHECK (price > 0)
);
CREATE INDEX idx_listings_status_created ON listings (status, created_at);
CREATE INDEX idx_listings_category ON listings (category_id);
CREATE INDEX idx_listings_seller ON listings (seller_id);
CREATE INDEX idx_listings_price ON listings (price);
CREATE INDEX idx_listings_location ON listings (location);

CREATE TABLE listing_images (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    listing_id BIGINT       NOT NULL,
    image_url  VARCHAR(500) NOT NULL,
    is_primary BOOLEAN      NOT NULL DEFAULT FALSE,
    sort_order INT          NOT NULL DEFAULT 0,
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    CONSTRAINT fk_images_listing FOREIGN KEY (listing_id) REFERENCES listings (id) ON DELETE CASCADE
);
CREATE INDEX idx_images_listing ON listing_images (listing_id);

CREATE TABLE orders (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    listing_id        BIGINT        NOT NULL,
    buyer_id          BIGINT        NOT NULL,
    seller_id         BIGINT        NOT NULL,
    price_at_purchase DECIMAL(12,2) NOT NULL,
    status            VARCHAR(20)   NOT NULL,
    delivery_address  VARCHAR(500)  NOT NULL,
    buyer_phone       VARCHAR(20)   NOT NULL,
    note              VARCHAR(500),
    created_at        DATETIME(6)   NOT NULL,
    updated_at        DATETIME(6)   NOT NULL,
    CONSTRAINT fk_orders_listing FOREIGN KEY (listing_id) REFERENCES listings (id),
    CONSTRAINT fk_orders_buyer   FOREIGN KEY (buyer_id)   REFERENCES users (id),
    CONSTRAINT fk_orders_seller  FOREIGN KEY (seller_id)  REFERENCES users (id)
);
CREATE INDEX idx_orders_buyer ON orders (buyer_id);
CREATE INDEX idx_orders_seller ON orders (seller_id);
CREATE INDEX idx_orders_listing_status ON orders (listing_id, status);

CREATE TABLE reviews (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id    BIGINT        NOT NULL,
    reviewer_id BIGINT        NOT NULL,
    seller_id   BIGINT        NOT NULL,
    rating      INT           NOT NULL,
    comment     VARCHAR(1000),
    created_at  DATETIME(6)   NOT NULL,
    updated_at  DATETIME(6)   NOT NULL,
    CONSTRAINT uk_reviews_order UNIQUE (order_id),
    CONSTRAINT fk_reviews_order    FOREIGN KEY (order_id)    REFERENCES orders (id),
    CONSTRAINT fk_reviews_reviewer FOREIGN KEY (reviewer_id) REFERENCES users (id),
    CONSTRAINT fk_reviews_seller   FOREIGN KEY (seller_id)   REFERENCES users (id),
    CONSTRAINT ck_reviews_rating CHECK (rating BETWEEN 1 AND 5)
);
CREATE INDEX idx_reviews_seller ON reviews (seller_id);

CREATE TABLE wishlists (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT      NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_wishlists_user UNIQUE (user_id),
    CONSTRAINT fk_wishlists_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE wishlist_items (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    wishlist_id BIGINT      NOT NULL,
    listing_id  BIGINT      NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    updated_at  DATETIME(6) NOT NULL,
    CONSTRAINT uk_wishlist_item UNIQUE (wishlist_id, listing_id),
    CONSTRAINT fk_wi_wishlist FOREIGN KEY (wishlist_id) REFERENCES wishlists (id) ON DELETE CASCADE,
    CONSTRAINT fk_wi_listing  FOREIGN KEY (listing_id)  REFERENCES listings (id) ON DELETE CASCADE
);
CREATE INDEX idx_wi_listing ON wishlist_items (listing_id);

CREATE TABLE listing_history (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    listing_id  BIGINT        NOT NULL,
    changed_by  BIGINT        NOT NULL,
    change_type VARCHAR(30)   NOT NULL,
    old_values  VARCHAR(2000),
    new_values  VARCHAR(2000),
    created_at  DATETIME(6)   NOT NULL,
    updated_at  DATETIME(6)   NOT NULL,
    CONSTRAINT fk_history_listing FOREIGN KEY (listing_id) REFERENCES listings (id),
    CONSTRAINT fk_history_user    FOREIGN KEY (changed_by) REFERENCES users (id)
);
CREATE INDEX idx_history_listing ON listing_history (listing_id);

CREATE TABLE listing_reports (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    listing_id  BIGINT        NOT NULL,
    reporter_id BIGINT        NOT NULL,
    reason      VARCHAR(60)   NOT NULL,
    details     VARCHAR(1000),
    status      VARCHAR(20)   NOT NULL,
    created_at  DATETIME(6)   NOT NULL,
    updated_at  DATETIME(6)   NOT NULL,
    CONSTRAINT uk_report_listing_reporter UNIQUE (listing_id, reporter_id),
    CONSTRAINT fk_reports_listing  FOREIGN KEY (listing_id)  REFERENCES listings (id),
    CONSTRAINT fk_reports_reporter FOREIGN KEY (reporter_id) REFERENCES users (id)
);
CREATE INDEX idx_reports_status ON listing_reports (status);

CREATE TABLE contact_messages (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(100)  NOT NULL,
    email      VARCHAR(150)  NOT NULL,
    message    VARCHAR(2000) NOT NULL,
    created_at DATETIME(6)   NOT NULL,
    updated_at DATETIME(6)   NOT NULL
);

CREATE TABLE newsletter_subscribers (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    email      VARCHAR(150) NOT NULL,
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    CONSTRAINT uk_newsletter_email UNIQUE (email)
);
-- In-app notifications (order updates, new orders, reviews, moderation)
CREATE TABLE notifications (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    type       VARCHAR(40)  NOT NULL,
    title      VARCHAR(150) NOT NULL,
    message    VARCHAR(500) NOT NULL,
    link       VARCHAR(200),
    read_at    DATETIME(6),
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id)
);
CREATE INDEX idx_notifications_user_created ON notifications (user_id, created_at);
CREATE INDEX idx_notifications_user_unread ON notifications (user_id, read_at);

-- Email + phone verification with one-time codes (OTP)
ALTER TABLE users ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD COLUMN phone_verified BOOLEAN NOT NULL DEFAULT FALSE;

-- Accounts that existed before OTP verification was added keep working.
UPDATE users SET email_verified = TRUE, phone_verified = TRUE;

-- Only a keyed hash of each code is stored, never the code itself.
CREATE TABLE otp_codes (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    channel    VARCHAR(10)  NOT NULL,
    code_hash  VARCHAR(64)  NOT NULL,
    expires_at DATETIME(6)  NOT NULL,
    attempts   INT          NOT NULL DEFAULT 0,
    used       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    CONSTRAINT fk_otp_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
CREATE INDEX idx_otp_user_channel ON otp_codes (user_id, channel, created_at);
