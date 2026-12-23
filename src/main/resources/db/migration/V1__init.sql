-- E-commerce schema. Written to run unchanged on MySQL 8 and on H2 in MySQL mode
-- (the tests run these migrations and then validate the JPA entities against them).

CREATE TABLE users (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    username            VARCHAR(50)  NOT NULL,
    email               VARCHAR(150) NOT NULL,
    password            VARCHAR(100) NOT NULL,
    password_changed_at TIMESTAMP(6) NULL,
    first_name          VARCHAR(60)  NULL,
    last_name           VARCHAR(60)  NULL,
    slug                VARCHAR(60)  NULL,
    profile_image       VARCHAR(255) NULL,
    active              BOOLEAN      NOT NULL DEFAULT TRUE,
    role                VARCHAR(10)  NOT NULL DEFAULT 'user',
    created_at          TIMESTAMP(6) NULL,
    updated_at          TIMESTAMP(6) NULL,
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_slug UNIQUE (slug)
);

CREATE TABLE addresses (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT       NOT NULL,
    city    VARCHAR(80)  NOT NULL,
    phone   VARCHAR(20)  NOT NULL,
    alias   VARCHAR(40)  NOT NULL,
    details VARCHAR(255) NOT NULL,
    CONSTRAINT fk_addresses_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE user_tokens (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    token      VARCHAR(512) NOT NULL,
    created_at TIMESTAMP(6) NULL,
    CONSTRAINT uk_user_tokens_token UNIQUE (token),
    CONSTRAINT fk_user_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE categories (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    slug       VARCHAR(120) NULL,
    image      VARCHAR(255) NULL,
    created_at TIMESTAMP(6) NULL,
    updated_at TIMESTAMP(6) NULL,
    CONSTRAINT uk_categories_name UNIQUE (name),
    CONSTRAINT uk_categories_slug UNIQUE (slug)
);

CREATE TABLE subcategories (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    slug        VARCHAR(120) NULL,
    category_id BIGINT       NOT NULL,
    created_at  TIMESTAMP(6) NULL,
    updated_at  TIMESTAMP(6) NULL,
    CONSTRAINT uk_subcategories_name UNIQUE (name),
    CONSTRAINT fk_subcategories_category FOREIGN KEY (category_id) REFERENCES categories (id)
);

CREATE TABLE brands (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    slug       VARCHAR(120) NULL,
    image      VARCHAR(255) NULL,
    created_at TIMESTAMP(6) NULL,
    updated_at TIMESTAMP(6) NULL,
    CONSTRAINT uk_brands_name UNIQUE (name),
    CONSTRAINT uk_brands_slug UNIQUE (slug)
);

CREATE TABLE products (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    title                VARCHAR(200)   NOT NULL,
    slug                 VARCHAR(220)   NULL,
    description          VARCHAR(2000)  NOT NULL,
    quantity             INT            NOT NULL,
    sold                 INT            NOT NULL DEFAULT 0,
    price                DECIMAL(10, 2) NOT NULL,
    price_after_discount DECIMAL(10, 2) NULL,
    image_cover          VARCHAR(255)   NOT NULL,
    category_id          BIGINT         NOT NULL,
    brand_id             BIGINT         NULL,
    average_rating       DECIMAL(3, 2)  NULL,
    review_count         INT            NOT NULL DEFAULT 0,
    created_at           TIMESTAMP(6)   NULL,
    updated_at           TIMESTAMP(6)   NULL,
    CONSTRAINT uk_products_title UNIQUE (title),
    CONSTRAINT uk_products_slug UNIQUE (slug),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (id),
    CONSTRAINT fk_products_brand FOREIGN KEY (brand_id) REFERENCES brands (id)
);

CREATE TABLE product_colors (
    product_id BIGINT      NOT NULL,
    color      VARCHAR(40) NULL,
    CONSTRAINT fk_product_colors_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE
);

CREATE TABLE product_images (
    product_id BIGINT       NOT NULL,
    image_url  VARCHAR(255) NULL,
    CONSTRAINT fk_product_images_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE
);

CREATE TABLE product_subcategories (
    product_id     BIGINT NOT NULL,
    subcategory_id BIGINT NOT NULL,
    PRIMARY KEY (product_id, subcategory_id),
    CONSTRAINT fk_product_subcategories_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE,
    CONSTRAINT fk_product_subcategories_subcategory FOREIGN KEY (subcategory_id) REFERENCES subcategories (id)
);

CREATE TABLE carts (
    id                         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id                    BIGINT         NOT NULL,
    total_price                DECIMAL(12, 2) NOT NULL DEFAULT 0,
    coupon_name                VARCHAR(50)    NULL,
    total_price_after_discount DECIMAL(12, 2) NULL,
    created_at                 TIMESTAMP(6)   NULL,
    updated_at                 TIMESTAMP(6)   NULL,
    CONSTRAINT uk_carts_user UNIQUE (user_id),
    CONSTRAINT fk_carts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE cart_items (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    cart_id    BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity   INT    NOT NULL DEFAULT 1,
    CONSTRAINT fk_cart_items_cart FOREIGN KEY (cart_id) REFERENCES carts (id) ON DELETE CASCADE,
    CONSTRAINT fk_cart_items_product FOREIGN KEY (product_id) REFERENCES products (id)
);

CREATE TABLE orders (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id        BIGINT         NOT NULL,
    tax_price      DECIMAL(12, 2) NOT NULL DEFAULT 0,
    shipping_price DECIMAL(12, 2) NOT NULL DEFAULT 0,
    total_price    DECIMAL(12, 2) NOT NULL,
    payment_method VARCHAR(10)    NOT NULL DEFAULT 'cash',
    is_paid        BOOLEAN        NOT NULL DEFAULT FALSE,
    paid_at        TIMESTAMP(6)   NULL,
    is_delivered   BOOLEAN        NOT NULL DEFAULT FALSE,
    delivered_at   TIMESTAMP(6)   NULL,
    created_at     TIMESTAMP(6)   NULL,
    updated_at     TIMESTAMP(6)   NULL,
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE order_items (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id   BIGINT         NOT NULL,
    product_id BIGINT         NOT NULL,
    quantity   INT            NOT NULL,
    color      VARCHAR(40)    NULL,
    price      DECIMAL(10, 2) NOT NULL,
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE,
    CONSTRAINT fk_order_items_product FOREIGN KEY (product_id) REFERENCES products (id)
);

CREATE TABLE reviews (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    title      VARCHAR(150) NULL,
    rating     INT          NOT NULL,
    user_id    BIGINT       NOT NULL,
    product_id BIGINT       NOT NULL,
    created_at TIMESTAMP(6) NULL,
    updated_at TIMESTAMP(6) NULL,
    CONSTRAINT uk_reviews_user_product UNIQUE (user_id, product_id),
    CONSTRAINT fk_reviews_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_reviews_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE
);

CREATE TABLE coupons (
    id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    name     VARCHAR(50)   NOT NULL,
    expired  TIMESTAMP(6)  NOT NULL,
    discount DECIMAL(5, 2) NOT NULL,
    CONSTRAINT uk_coupons_name UNIQUE (name)
);

CREATE TABLE user_wishlist (
    user_id    BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, product_id),
    CONSTRAINT fk_user_wishlist_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_wishlist_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE
);
