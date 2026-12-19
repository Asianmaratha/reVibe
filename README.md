<div align="center">

# ReVibe: Smart Second-Hand Marketplace

**Buy smart. Sell easy. Reuse more.**

A full-stack marketplace where people list pre-loved items, buy them with **Cash on Delivery**, track every order and get notified at each step.

![Java](https://img.shields.io/badge/Java-17-orange) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-6DB33F) ![React](https://img.shields.io/badge/React-18-61DAFB) ![MySQL](https://img.shields.io/badge/MySQL-8-4479A1) ![JWT](https://img.shields.io/badge/Auth-JWT%20HttpOnly%20cookie-5B4BEA)

![ReVibe home page](docs/screenshots/04-home.png)

</div>

## What is ReVibe?
ReVibe is an OLX-style marketplace for second-hand goods, built end to end as a portfolio project: React frontend, Spring Boot REST API, MySQL database.
Every user can **buy and sell** with one account. Sellers publish listings with photos, buyers place Cash-on-Delivery orders, and both sides get **notifications** as the order moves from *Pending → Confirmed → Shipped → Delivered*. After delivery the buyer can **rate the seller**. An **admin panel** handles users, moderation and reports.

**What makes it more than a CRUD demo**
- **Email OTP verification** at sign-up (real emails over SMTP, codes stored only as hashes, attempt limits and cooldowns)
- **Safe ordering:** row lock + version check so one item can never be sold to two people
- **Notification system:** bell with unread badge, pop-up alerts and a notifications page
- **Secure auth:** JWT in an HttpOnly cookie with CSRF protection, BCrypt passwords, role-based access
- **Admin moderation:** enable or disable users, remove listings, handle reports

## Take a tour (screenshots)
A real walkthrough of one purchase, from sign-up to review. Two users take part: **Rukmini** (buyer) and **Rohit** (seller).

### 1. Sign up and verify the email
New users register with name, email, optional mobile number and city. A 6-digit code is emailed; the account works only after it is verified.

| Sign-up | Verification email |
|---|---|
| ![Sign up](docs/screenshots/01-signup.png) | <img src="docs/screenshots/02-email-otp.jpg" width="260" alt="Verification email"> |

### 2. Log in, browse and discover
Search, category filters, price range, condition and location filters, sorting and pagination all run on the server.

![Login](docs/screenshots/03-login.png)
![Explore with filters](docs/screenshots/05-explore.png)
![Categories](docs/screenshots/06-categories.png)

### 3. The seller lists an item
Rohit adds *Psychology of Money* with a photo, price, original price, condition and city. Image uploads are validated by their real file signature, not just the file name.

![Add new listing](docs/screenshots/07-add-listing.jpg)
![Published listing](docs/screenshots/08-product-published.png)

### 4. The buyer places a Cash-on-Delivery order
Rukmini opens the listing, taps **Buy Now**, and enters the delivery address and phone number. No online payment is involved; she pays the seller when the item arrives.

![Product page with Buy Now](docs/screenshots/09-product-buy.png)
![Confirm your order (COD)](docs/screenshots/10-checkout-cod.png)
![Order pending, with progress tracker](docs/screenshots/11-order-pending.png)

### 5. Notifications keep both sides informed
The buyer is told when the order is placed. The seller instantly gets *"New order received"* and confirms it.

![Seller gets a new-order notification](docs/screenshots/13-seller-notification.png)

As the seller moves the order forward, the buyer sees every step: **placed, confirmed, shipped, delivered**.

![Buyer notifications](docs/screenshots/12-buyer-notifications.png)
![Order delivered](docs/screenshots/14-order-delivered.png)

### 6. Review the seller
Only the buyer of a **delivered** order can leave a review, and only one per order.

![Write a review](docs/screenshots/15-review.png)

## Features
**Public:** Home, Explore (server-side search, filters, sort, pagination), Product details, Categories, About, Contact, Login, Register with email OTP, Seller profile.

**User:** dashboard, notifications, profile, my listings, add and edit listing (multi-image upload), my purchases, my orders (sales), wishlist, my reviews, account settings.

**Seller:** overview, listings, pending orders, sales analytics, listing performance, reviews, listing history.

**Admin:** overview, users (enable or disable), listing moderation, orders, reviews, suspicious-listing reports, analytics, contact messages.

**Rules enforced on the server**
- A seller cannot buy their own item
- One open order per listing at a time (no double selling)
- Reviews only by the buyer of a DELIVERED order, one per order
- A buyer can cancel only before the order is shipped
- Price hint, risk check and recommendations are **rule-based and labelled as such** (no fake AI)

## Tech stack
| Layer | Technology |
|---|---|
| Frontend | React 18, Vite, React Router, Axios, react-hook-form, Recharts, lucide-react |
| Backend | Java 17, Spring Boot 3.3, Spring Security, Spring Data JPA (Hibernate), Bean Validation, Lombok |
| Database | MySQL 8, versioned with Flyway migrations |
| Auth | JWT in an HttpOnly cookie, CSRF double-submit token, BCrypt |
| Email | Spring Mail (SMTP, Gmail App Password) |
| Testing | JUnit 5 + MockMvc integration tests (backend), Vitest + Testing Library (frontend, 36 tests) |
| Docs | Swagger UI (dev profile), `docs/API.md`, `docs/schema.sql` |

## How it fits together
```mermaid
flowchart LR
    B[Browser: React + Vite] -- "/api, cookies" --> A[Spring Boot REST API]
    A --> S[Services: orders, listings, auth, notifications]
    S --> R[(MySQL via JPA + Flyway)]
    S --> M[SMTP: verification emails]
    A --> U[uploads/: listing images]
```
- The React app talks only to `/api` (Vite proxies it to port 8080 in development), so cookies stay same-origin.
- Controllers stay thin; business rules live in services; the database schema is created and versioned by Flyway.

## Run it on your computer
**Install:** JDK 17+, Node 18+, MySQL 8, VS Code (or any IDE).

1. **Database:** open MySQL and run `CREATE DATABASE revibe;` (tables are created automatically by Flyway).
2. **Backend settings:** copy `backend/src/main/resources/application-local.properties.example` to `application-local.properties` in the same folder and put in your MySQL password:
   ```
   spring.datasource.username=root
   spring.datasource.password=YOUR_MYSQL_PASSWORD
   ```
   This file is git-ignored, so your password never goes to GitHub.
3. **Start the backend** (new terminal):
   ```
   cd backend
   ./mvnw spring-boot:run        # on Windows: .\mvnw.cmd spring-boot:run
   ```
   API: http://localhost:8080. With the default `dev` profile, sample data (listings, users, orders, reviews) is created on first start.
4. **Start the frontend** (another terminal):
   ```
   cd frontend
   npm install
   npm run dev
   ```
   Open http://localhost:5173.
5. **Tests:** `cd backend && ./mvnw clean test` and `cd frontend && npm test`.

### Demo accounts (development profile only)
| Role | Email | Password |
|---|---|---|
| User | demo@revibe.com | Demo@1234 |
| Admin | admin@revibe.com | Admin@123 |
| Seller | arjun@revibe.com | Seller@123 |

These exist only in the `dev` profile. In production (`SPRING_PROFILES_ACTIVE=prod`) the seeder, Swagger and demo shortcuts are turned off.

> **Sign-up without any email setup:** by default the verification code is **printed in the backend terminal** (clearly marked `DEV ONLY`), so you can try the whole app without configuring email. See the next section to send real emails.

## Configuration
Important variables: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (32+ characters, required in prod), `COOKIE_SECURE=true` on HTTPS, `CORS_ORIGINS`, `UPLOAD_DIR`. **Never commit real secrets.**

## Email OTP (and optional SMS OTP) at sign-up
Sign-up needs a **real email**: we send a 6-digit code to it and the account works after it is verified. SMS verification of the mobile number is **off by default** (`app.otp.phone-verification-enabled=false`, no cost). Set `PHONE_VERIFICATION_ENABLED=true` plus an SMS provider (Fast2SMS or Twilio) to also require an SMS code. Codes expire in 10 minutes, allow 5 wrong tries, resend has a 60 s cooldown, and only a keyed hash of each code is stored.

**Two modes** (set in `application-local.properties` or env vars):
- `MAIL_PROVIDER=console`, `SMS_PROVIDER=console` (default): **DEV ONLY**. Nothing is really sent; the code is printed in the backend terminal. The backend refuses to start with these under the `prod` profile.
- `MAIL_PROVIDER=smtp` and `SMS_PROVIDER=twilio`: real delivery.

**Real email (Gmail example):** turn on 2-Step Verification, create a 16-letter *App Password*, then set
`MAIL_PROVIDER=smtp`, `spring.mail.host=smtp.gmail.com`, `spring.mail.port=587`, `spring.mail.username=you@gmail.com`, `spring.mail.password=<app password>`, `spring.mail.properties.mail.smtp.auth=true`, `spring.mail.properties.mail.smtp.starttls.enable=true`. (See `application-local.properties.example`.)

**Real SMS for Indian numbers (Fast2SMS):** sign up at fast2sms.com, recharge at least Rs 100, switch on *Quick API Access* in the Dev API page, then set `SMS_PROVIDER=fast2sms` and `FAST2SMS_API_KEY` (or `app.sms.provider=fast2sms`, `app.sms.fast2sms.api-key=...`). Quick SMS needs no DLT paperwork and costs a few rupees per SMS.

**Real SMS (Twilio):** create a Twilio account, set `SMS_PROVIDER=twilio`, `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN` and either `TWILIO_FROM_NUMBER` or `TWILIO_MESSAGING_SERVICE_SID`. Notes: a Twilio *trial* account can only text numbers you verified in the Twilio console; sending to India on a real account needs a paid account and DLT registration. Other SMS providers (MSG91, etc.) can be added as another `SmsSender` class.

Other notes: the `spring-boot-starter-mail` dependency must be in `pom.xml`; admins created by SQL need `email_verified=1, phone_verified=1`; the per-IP rate limiter is in-memory (single server).

## Security: JWT cookie and CSRF (simple explanation)
- After login the server puts the JWT in an **HttpOnly** cookie, so JavaScript (and XSS attacks) cannot read it.
- Cookies are sent automatically by the browser, so another website could try to make your browser send a request (CSRF).
  To stop that we use the **double-submit cookie** pattern: the server also sets a readable `XSRF-TOKEN` cookie; the React app copies it into
  the `X-XSRF-TOKEN` header on every write request. A foreign website cannot read our cookie, so it cannot add the header, and the server rejects it with 403.
- Cookie is `SameSite=Lax` (extra protection) and `Secure` in production.
- Postman/mobile clients can use `Authorization: Bearer <token>` instead (no CSRF needed for header auth).
- Passwords are BCrypt-hashed; the user id and role always come from the verified token, never from the request body.

## Database
Tables: `users, categories, listings, listing_images, orders, reviews, wishlists, wishlist_items, listing_history, listing_reports, contact_messages, newsletter_subscribers, notifications`.
Main relations: user 1—N listings · category 1—N listings · listing 1—N images · listing 1—N orders (only one open at a time) ·
order 1—1 review (unique) · user 1—1 wishlist 1—N items · listing 1—N history/reports. Full SQL: `docs/schema.sql` (the Flyway scripts `V1__schema.sql` + `V3__notifications.sql`).

## API
Full list with examples: [`docs/API.md`](docs/API.md).

## Project structure
```
revibe/
  backend/    Spring Boot project (controller, service, repository, entity, dto, security, otp, seed)
  frontend/   React + Vite project (pages, components, context, services)
  docs/       API.md, schema.sql, screenshots/
```

## Roadmap
Online payments, live chat between buyer and seller, SMS verification of mobile numbers (already supported behind a switch), real ML price suggestion and fraud model behind the existing interfaces (`PriceEstimator`, `ListingRiskChecker`, `RecommendationProvider`), cloud image storage, Docker setup and a live deployment.

## Author
**Rohit Shinde**: built the full stack (React, Spring Boot, MySQL) as a portfolio project.
