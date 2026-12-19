# ReVibe API

Base URL: `http://localhost:8080`. Interactive docs (dev only): `http://localhost:8080/swagger-ui.html`.

**Auth.** The browser gets a JWT in an HttpOnly cookie (`revibe_token`). Postman can send `Authorization: Bearer <token>`
(dev profile returns `token` in the login response). Every write request made with the cookie must also send the header
`X-XSRF-TOKEN` with the value of the `XSRF-TOKEN` cookie (see README, "CSRF").

**Errors** always look like:
```json
{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Validation failed", "fieldErrors": { "email": "Enter a valid email address" } }
```

Legend: 🌐 public · 🔑 logged in · 🛡 admin

## Auth
| Method | Path | Access | Notes |
|---|---|---|---|
| POST | /api/auth/register | 🌐 | `{fullName, email, password(8+ chars, letter+digit), phone (Indian mobile, required), city?}` → 201 `{verificationRequired, email, maskedEmail, maskedPhone}`. Creates an UNVERIFIED account, emails one 6-digit code and SMSes another. **No cookie yet.** 409 if email/phone already used by a verified account. 429 too many requests |
| POST | /api/auth/verify-email | 🌐 | `{email, otp}` → `{emailVerified, phoneVerified, completed, user?, token?}`. Cookie + `user` only when this request verified the last missing code. 400 wrong/expired code (5 wrong tries lock the code) |
| POST | /api/auth/verify-phone | 🌐 | same as above, for the SMS code |
| POST | /api/auth/resend-otp | 🌐 | `{email, channel: "EMAIL"\|"PHONE"}` → always 204 (does not reveal whether the email exists). 429 during the 60 s cooldown or after 5 sends/hour |
| POST | /api/auth/login | 🌐 | `{email, password}` → 200 `{user, token?}` + cookie. 401 wrong password, 403 disabled account, **403 `error: "Verification Required"`** when email or phone is not verified yet |
| POST | /api/auth/logout | 🔑 | clears cookie → 204 |
| GET | /api/auth/me | 🔑 | current user |
| GET | /api/auth/csrf | 🌐 | sets the XSRF-TOKEN cookie |

Example: `POST /api/auth/login` `{"email":"demo@revibe.com","password":"Demo@1234"}` →
`{"user":{"id":2,"fullName":"Demo User","email":"demo@revibe.com","role":"USER",...}}`

## Users
| Method | Path | Access |
|---|---|---|
| PUT | /api/users/me | 🔑 update profile |
| PUT | /api/users/me/password | 🔑 `{currentPassword, newPassword}` |
| GET | /api/users/me/dashboard | 🔑 counts for the user dashboard |
| GET | /api/users/{id}/profile | 🌐 public seller profile |
| GET | /api/users/{id}/reviews | 🌐 reviews about a seller |

## Categories & listings
| Method | Path | Access | Notes |
|---|---|---|---|
| GET | /api/categories | 🌐 | |
| GET | /api/listings | 🌐 | params `q, category(slug), condition, location, minPrice, maxPrice, sellerId, sort(newest/price_asc/price_desc/popular), page, size` → `{content,page,size,totalElements,totalPages}` |
| GET | /api/listings/featured, /recent, /trending | 🌐 | |
| GET | /api/listings/{id} | 🌐 | seller contact only if logged in; counts a view (not for the owner) |
| GET | /api/listings/{id}/similar | 🌐 | |
| GET | /api/listings/{id}/price-insight | 🌐 | rule-based average of similar items (NOT AI) |
| GET | /api/listings/mine | 🔑 | my listings |
| GET | /api/listings/{id}/history | 🔑 owner | change history |
| POST | /api/listings/images | 🔑 | multipart `files`, jpg/png/webp, 5 MB each → `{urls}` |
| POST | /api/listings | 🔑 | `{title, description, categoryId, price, originalPrice?, condition, location, imageUrls[]}` → 201 |
| PUT | /api/listings/{id} | 🔑 owner | |
| PATCH | /api/listings/{id}/status | 🔑 owner | `{status: ACTIVE|INACTIVE|SOLD}` |
| DELETE | /api/listings/{id} | 🔑 owner | soft delete → 204; 409 if an order is open |
| POST | /api/listings/{id}/report | 🔑 | `{reason, details?}`; not your own; once per user |

`condition`: NEW, LIKE_NEW, EXCELLENT, GOOD, FAIR.

## Wishlist
| Method | Path | Access |
|---|---|---|
| GET | /api/wishlist | 🔑 |
| GET | /api/wishlist/ids | 🔑 |
| POST | /api/wishlist/{listingId} | 🔑 (409 if already saved) |
| DELETE | /api/wishlist/{listingId} | 🔑 |

## Orders (Cash on Delivery only)
| Method | Path | Access | Notes |
|---|---|---|---|
| POST | /api/orders | 🔑 | `{listingId, deliveryAddress, buyerPhone, note?}`; 400 own listing; 409 not available (row lock + version check) |
| GET | /api/orders/my-purchases | 🔑 | |
| GET | /api/orders/my-sales | 🔑 | |
| GET | /api/orders/{id} | 🔑 buyer/seller/admin | others get 404 |
| PATCH | /api/orders/{id}/status | 🔑 | `{status}`. PENDING→CONFIRMED→SHIPPED→DELIVERED by seller; buyer may CANCEL before shipping; 409 for illegal transitions |

## Reviews
| Method | Path | Access | Notes |
|---|---|---|---|
| POST | /api/reviews | 🔑 buyer | `{orderId, rating 1-5, comment?}`; only DELIVERED orders, once per order |
| GET | /api/reviews/mine | 🔑 | |
| GET | /api/reviews/featured | 🌐 | latest reviews with rating ≥ 4 (real data, for home page) |

## Notifications (🔑, always only your own)
| Method | Path | Notes |
|---|---|---|
| GET | /api/notifications | `?page=0&size=20` newest first → `{content:[{id,type,title,message,link,read,createdAt}],page,size,totalElements,totalPages}` |
| GET | /api/notifications/unread-count | `{count}`, small request used by the navbar bell every 30 s |
| PATCH | /api/notifications/{id}/read | 204; someone else's id gives 404 |
| PATCH | /api/notifications/read-all | 204 |

Created automatically by the server (in the same transaction as the change that caused them):
`WELCOME` (register), `ORDER_PLACED` + `NEW_ORDER` (buy), `ORDER_CONFIRMED`, `ORDER_SHIPPED` (with an *estimated* 3 to 5 day delivery hint),
`ORDER_DELIVERED` + `SALE_COMPLETED`, `ORDER_CANCELLED` (the other side is told), `NEW_REVIEW`, `LISTING_REMOVED` (moderation).

## Seller dashboard (🔑)
`GET /api/seller/overview`, `/analytics`, `/performance`, `/history`

## Contact
`POST /api/contact` `{name,email,subject,message}` 🌐 · `POST /api/newsletter` `{email}` 🌐

## Admin (🛡)
`GET /api/admin/overview` · `GET /api/admin/users` · `PATCH /api/admin/users/{id}/enabled` · `GET /api/admin/listings` ·
`PATCH /api/admin/listings/{id}/status` · `GET /api/admin/orders` · `GET /api/admin/reviews` · `DELETE /api/admin/reviews/{id}` ·
`GET /api/admin/reports` · `PATCH /api/admin/reports/{id}` · `GET /api/admin/messages` · `GET /api/admin/analytics`
