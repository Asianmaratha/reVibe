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
