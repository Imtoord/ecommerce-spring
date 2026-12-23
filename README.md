# E-commerce REST API — Spring Boot

A Java 21 / Spring Boot 3 port of Tarek's Node.js e-commerce API
([Imtoord/E-commerce](https://github.com/Imtoord/E-commerce), Express + MongoDB).
Same product, same endpoints, same response shapes — built the way a Spring
application is built: controllers, services, repositories, DTOs, entities, a
`@ControllerAdvice`, Flyway migrations and a MockMvc test suite.

## What it does

| Area | Endpoints |
| --- | --- |
| Auth | signup, login, logout (revokes just the token used) |
| Users | own profile, update, change password; admin: list, create, read, update, deactivate, change password |
| Catalog | categories, subcategories (also nested under a category), brands, products (also nested under a category), keyword search |
| Reviews | list per product, create (one per user per product), read, update, delete; product `averageRating` and `reviewCount` recomputed on every change |
| Cart | add a product, list, read, update quantity, remove an item, clear, apply a coupon |
| Orders | check out the cart (cash), list own orders, read one |
| Wishlist | add, remove, list (populated products) |
| Addresses | add, remove, list |
| Coupons | CRUD (percentage off, expiry checked when applied) |
| Password reset | request a reset link by email, token-protected HTML form to set a new password |

Roles: `user` and `admin`. Everything that writes catalog data, users or coupons
requires an admin; a customer can only touch their own cart, orders, wishlist,
addresses and reviews.

## Stack

- Java 21, Spring Boot 3.3.5, Maven
- Spring Web, Spring Data JPA (Hibernate 6), Spring Security (stateless JWT), Bean Validation
- MySQL 8, Flyway for the schema (`src/main/resources/db/migration`)
- JJWT 0.12 for tokens, BCrypt (cost 10, same as the Node app) for passwords
- JUnit 5 + MockMvc + AssertJ; tests run the real migrations on H2 in MySQL mode
- docker-compose: MySQL + API, one command

## Run it

### With docker-compose (one command)

```bash
cp .env.example .env      # optional: change the passwords and the JWT secret
docker compose up --build
```

API on <http://localhost:8080>, MySQL on 3306. Flyway creates the schema on the
first start and the demo seed fills it (see below). Uploaded images live in the
`uploads` volume.

### Locally, without Docker

```bash
# a MySQL 8 server must be running and the database created
export SPRING_DATASOURCE_URL='jdbc:mysql://localhost:3306/ecommerce?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
export SPRING_DATASOURCE_USERNAME=ecommerce
export SPRING_DATASOURCE_PASSWORD=ecommerce
export APP_JWT_SECRET='a-random-string-of-at-least-32-bytes-long'

./mvnw spring-boot:run          # or: mvn spring-boot:run
```

### Configuration

| Variable | Default | Meaning |
| --- | --- | --- |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://localhost:3306/ecommerce...` | JDBC URL |
| `SPRING_DATASOURCE_USERNAME` / `_PASSWORD` | `ecommerce` | DB credentials |
| `APP_JWT_SECRET` | a development placeholder | HS256 secret, **at least 32 bytes**; the app refuses to start otherwise |
| `APP_JWT_EXPIRES_IN` | `7d` | token lifetime, jsonwebtoken style (`7d`, `12h`, `30m`) |
| `APP_HOST` | `http://localhost:8080` | used to build absolute image URLs |
| `APP_UPLOADS_DIR` | `uploads` | where uploaded images are written |
| `APP_SEED_ENABLED` | `true` | load the demo data when the users table is empty |
| `APP_ERROR_INCLUDE_STACK` | `false` | include a stack trace in the error body |
| `MAIL_HOST` / `MAIL_PORT` / `MAIL_USERNAME` / `MAIL_PASSWORD` | empty | reset-password mail; when empty the reset link is logged instead of sent |

## Seeded demo data

Loaded once, when the `users` table is empty (`APP_SEED_ENABLED=true`):

| Account | Password | Role |
| --- | --- | --- |
| `admin@shop.test` | `Admin@12345` | admin |
| `tarek@shop.test` | `Customer@12345` | user |

Plus 3 categories, 5 subcategories, 4 brands, 6 products (with images, colours
and one review), and the coupons `SAVE10` (10% off) and `WELCOME5` (5% off).

```bash
TOKEN=$(curl -s localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"admin@shop.test","password":"Admin@12345"}' | jq -r .data.token)
curl -s localhost:8080/api/products | jq '.pagination, .data[0].title'
```

## API conventions

Send the token as `Authorization: Bearer <token>`.

Successful responses keep the Node shapes:

```json
{ "success": true, "data": { "...": "..." } }
{ "success": true, "message": "Category create successfully", "data": { "...": "..." } }
{ "success": true, "results": 6, "pagination": { "total": 6, "page": 1, "limit": 100, "pages": 1, "next": null, "prev": null }, "data": [ "..." ] }
```

Errors always come back in the Node envelope:

```json
{ "err": { "status": "fail", "statusCode": 404, "message": "Product not found" } }
```

List endpoints accept the Node query features:

| Parameter | Example | Effect |
| --- | --- | --- |
| `page`, `limit` | `?page=2&limit=10` | pagination (default page 1, limit 100) |
| `sort` | `?sort=-createdAt,price` | `-field` is descending, `field:desc` also works |
| `fields` | `?fields=title,price` | keeps only those keys, like Mongoose `.select()` |
| `keyword` | `?keyword=backpack` | title/description (products) or name (others) |
| equality | `?category=3&brand=2` | an association filters on its id |
| ranges | `?price[gte]=100&price[lte]=500` | `gte`, `gt`, `lte`, `lt`, `ne`, `like` |

## Endpoints

### Auth

```bash
# signup -> 201 { success, data: { user, token } }
curl -s -X POST localhost:8080/api/auth/signup -H 'Content-Type: application/json' -d '{
  "username": "sara", "email": "sara@example.com", "password": "Password@123",
  "firstName": "Sara", "lastName": "Ali"
}'

# login -> 200, username or email
curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"sara","password":"Password@123"}'

# logout -> 200, revokes this token only
curl -s -X DELETE localhost:8080/api/auth/logout -H "Authorization: Bearer $TOKEN"
```

Example signup response:

```json
{
  "success": true,
  "data": {
    "user": {
      "id": 7, "username": "sara", "email": "sara@example.com",
      "firstName": "Sara", "lastName": "Ali", "slug": "sara",
      "profileImage": "http://localhost:8080/users/av.png",
      "active": true, "role": "user", "wishList": [],
      "addresses": [], "createdAt": "2026-12-23T06:40:12.114Z", "updatedAt": "2026-12-23T06:40:12.114Z"
    },
    "token": "eyJhbGciOiJIUzUxMiJ9..."
  }
}
```

### Categories, subcategories, brands

| Method | Path | Access |
| --- | --- | --- |
| GET | `/api/categories` | token required (as in the Node router) |
| POST | `/api/categories` | admin, JSON or multipart (`name`, `image` or a `file` upload) |
| GET/PUT/DELETE | `/api/categories/{id}` | read public, write admin |
| GET | `/api/categories/{categoryId}/subcategories` | public |
| POST | `/api/categories/{categoryId}/subcategories` | admin |
| GET | `/api/subcategories`, `/api/subcategories/{id}` | public |
| POST/PUT/DELETE | `/api/subcategories`, `/api/subcategories/{id}` | admin |
| GET | `/api/brands`, `/api/brands/{id}` | public |
| POST/PUT/DELETE | `/api/brands`, `/api/brands/{id}` | admin |

```bash
curl -s -X POST localhost:8080/api/categories -H "Authorization: Bearer $ADMIN" \
  -H 'Content-Type: application/json' -d '{"name":"Books","image":"https://example.com/books.png"}'
# {"success":true,"message":"Category create successfully","data":{"id":4,"name":"Books","slug":"books",...}}

# multipart with a real image file
curl -s -X POST localhost:8080/api/categories -H "Authorization: Bearer $ADMIN" \
  -F 'name=Books' -F 'file=@cover.png'
```

### Products

| Method | Path | Access |
| --- | --- | --- |
| GET | `/api/products`, `/api/categories/{categoryId}/products` | public |
| GET | `/api/products/search?keyword=...` | public |
| GET | `/api/products/{id}` | public, includes the reviews |
| POST | `/api/products` | admin, JSON or multipart (`imageCover`, `images`) |
| PUT/DELETE | `/api/products/{id}` | admin |

```bash
curl -s -X POST localhost:8080/api/products -H "Authorization: Bearer $ADMIN" \
  -H 'Content-Type: application/json' -d '{
    "title": "Clean Code",
    "description": "A handbook of agile software craftsmanship, 464 pages, paperback.",
    "quantity": 12, "price": 320.00, "priceAfterDiscount": 299.00,
    "imageCover": "https://example.com/clean-code.jpg",
    "categoryId": 4, "subcategoryIds": [], "colors": ["White"]
  }'
```

Validation rules carried over from the Node Joi schema: the description needs at
least 20 characters, `price` cannot be negative, `priceAfterDiscount` must be
lower than `price`, a subcategory must belong to the product's category, and the
category and brand must exist.

### Reviews

```bash
curl -s -X POST localhost:8080/api/products/1/reviews -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"title":"Great","rating":5}'
# {"success":true,"message":"Review create successfully","data":{"id":2,"rating":5,...}}

curl -s localhost:8080/api/products/1 | jq '{averageRating: .data.averageRating, reviewCount: .data.reviewCount}'
# { "averageRating": 5.00, "reviewCount": 2 }
```

One review per user per product (`400 You already reviewed this product!!!!`), and
only the author or an admin can change one.

### Cart, coupon, checkout

```bash
# add a product (the quantity defaults to 1 and adds up on repeat calls)
curl -s -X POST localhost:8080/api/addToCarts -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"productId":1,"quantity":2}'

# apply a coupon -> total_price_after_discount
curl -s -X PUT localhost:8080/api/addToCarts/applycoupon -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"coupon":"SAVE10"}'

# check out -> order, stock decremented, sold incremented, cart emptied
curl -s -X POST localhost:8080/api/orders -H "Authorization: Bearer $TOKEN"
```

Cart response (Node field names kept):

```json
{
  "success": true,
  "message": "Product added to cart successfully",
  "data": {
    "id": 3,
    "user_id": { "id": 2, "username": "tarek" },
    "products": [
      { "id": 5, "product_id": { "id": 1, "name": "Fjallraven Foldsack No. 1 Backpack", "image": "...", "imageCover": "...", "price": 109.95 }, "quantity": 2 }
    ],
    "total_price": 219.90,
    "coupon_name": "SAVE10",
    "total_price_after_discount": 197.91,
    "createdAt": "...", "updatedAt": "..."
  }
}
```

Order response:

```json
{
  "success": true,
  "data": {
    "id": 4, "user": { "id": 2, "username": "tarek" },
    "cartItems": [ { "id": 6, "product_id": { "id": 1, "name": "..." }, "quantity": 2, "color": null, "price": 109.95 } ],
    "taxPrice": 0, "shippingPrice": 0, "total_price": 219.90,
    "paymentMethod": "cash", "isPaid": false, "paidAt": null,
    "isDelivered": false, "deliveredAt": null,
    "createdAt": "...", "updatedAt": "..."
  }
}
```

### Users, wishlist, addresses, coupons

| Method | Path | Access |
| --- | --- | --- |
| GET | `/api/users/me` | own profile |
| PUT | `/api/users/updateUser` | own profile |
| PUT | `/api/users/changePassword` | own password, returns a fresh token and closes the old sessions |
| GET/POST | `/api/users` | admin |
| GET/PUT/DELETE | `/api/users/{id}` | admin (DELETE toggles `active`) |
| DELETE | `/api/users/un-active/{id}` | admin |
| POST | `/api/users/changePassword/{id}` | admin |
| GET/POST | `/api/wishList` | own wishlist |
| DELETE | `/api/wishList/{productId}` | own wishlist |
| GET/POST | `/api/addresses` | own addresses |
| DELETE | `/api/addresses/{addressId}` | own addresses |
| GET | `/api/coupons`, `/api/coupons/{id}` | public |
| POST/PUT/DELETE | `/api/coupons`, `/api/coupons/{id}` | admin |

### Password reset

```bash
curl -s -X POST localhost:8080/api/forgetpassword -H 'Content-Type: application/json' \
  -d '{"email":"tarek@shop.test"}'
# {"success":true,"message":"Email sent successfully."}
```

The link opens an HTML form (`GET /api/forgetpassword/{email}/{token}`) and
`POST` on the same path sets the new password. The token is a one-hour JWT signed
with the app secret plus the current password hash, so it dies when the password
changes. Without mail configured the link is written to the log.

## Tests

```bash
mvn test
```

37 tests in 6 suites (`mvn -q test` for less noise):

| Suite | Covers |
| --- | --- |
| `AuthFlowTest` | signup, duplicate and validation failures, login by username and email, `/me`, bad token, logout revoking one token, password change revoking the rest |
| `CatalogTest` | admin-only writes, product validation, subcategory/category rule, pagination, sorting, `price[gte]` filters, `fields`, search, delete, public catalogue |
| `ReviewTest` | average rating recomputation, duplicate review, rating bounds, ownership |
| `CartOrderTest` | quantity accumulation, coupon totals, checkout side effects, missing cart, order privacy |
| `WishlistAddressTest` | wishlist add/list/duplicate/remove, addresses add/list/remove, validation |
| `ErrorHandlingTest` | `GET /`, unknown route 404, malformed JSON, bad path variable, public coupons |

The tests run against H2 in MySQL mode using the real Flyway migration, then
Hibernate validates the entities against that schema (`ddl-auto=validate`), so a
migration that drifts from the entities fails the build instead of production.

## Layout

```
src/main/java/com/tarek/ecommerce/
  config/        AppProperties, SecurityConfig, WebConfig (uploads), DataSeeder
  security/      JwtService, JwtAuthenticationFilter, AuthUser
  controller/    one per resource, plus RootController
  service/       business logic, transactions
  repository/    Spring Data JPA repositories (+ JpaSpecificationExecutor)
  entity/        JPA entities
  dto/request/   validated request bodies
  dto/response/  response records with the Node field names
  exception/     ApiException, GlobalExceptionHandler, error envelope, 404 controller
  util/          ApiFeatures (paging/filter/sort/fields), Responses, Slugs, ResponseShaper
src/main/resources/
  application.yml, application-test.yml
  db/migration/V1__init.sql
src/test/java/com/tarek/ecommerce/
  ApiTestSupport + 6 test suites
```

## How this differs from the Node version

Kept on purpose: endpoint paths (including `/api/addToCarts`), the
`{success, data}` / `{err:{status,statusCode,message}}` envelopes, the pagination
block, the query-parameter syntax, snake_case cart fields, camelCase order fields,
and the "can not found GET => /x" 404.

Changed, with the reason:

| Node behaviour | Here | Why |
| --- | --- | --- |
| Mongo `ObjectId` strings (`_id`, 24 hex chars) | auto-increment `Long` ids (`id`) | relational keys; the API shape is otherwise the same |
| Joi validation errors answered `401` | `400` | a bad request body is a client error; the message text is kept |
| `password` hash returned by signup | never returned | leaking a hash is a defect, not a feature |
| orders router defined but never mounted in `routes/index.js` | `/api/orders` is mounted | dead code in the original; the routes are what the README documents |
| `GET /api/addToCarts` returned every cart in the database | scoped to the caller (admins may pass `?userId=`) | the Node version leaked other users' carts |
| `GET /api/orders/{id}` had no ownership check | owner or admin only | same leak |
| `PUT /api/addToCarts/applycoupon` documented in the README, missing in the router | implemented | the order code already read `total_price_after_discount`, so the field existed in spirit |
| wrong current password answered `200 {message:...}` | `401` | same message, honest status |
| sharp image resizing into `uploads/` | `ImageIO` resize to the same sizes (categories 1000², brands 400², products 2000×1333 cover + 800×700 gallery, avatars 226²) | no native dependency needed |
| EJS views for the reset password pages | inline HTML from the controller | one less view layer |
| no seed data (the repo shipped a `product.json` seeder) | idempotent seed on first start | a clone should work immediately |

Not reproduced: the Stripe experiment under the repo's old `src/` folder (that
code is not mounted by the Node `app.js` and was superseded), MongoDB-specific
operators beyond the `gte/gt/lte/lt/ne/like` set, and the EJS email templates.
