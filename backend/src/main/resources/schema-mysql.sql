-- CraveFlow MySQL 8.0 & TiDB Production Schema
-- Safe execution: disables FK checks during creation
SET FOREIGN_KEY_CHECKS = 0;

create table if not exists addresses (
        is_default bit not null,
        is_deleted bit not null,
        latitude float(53),
        longitude float(53),
        created_at datetime(6),
        updated_at datetime(6),
        postal_code varchar(10) not null,
        id binary(16) not null,
        user_id binary(16) not null,
        label varchar(50) not null,
        city varchar(100) not null,
        state varchar(100) not null,
        address_line1 varchar(255) not null,
        address_line2 varchar(255),
        created_by varchar(255),
        updated_by varchar(255),
        primary key (id)
    ) engine=InnoDB;

    create table if not exists cart_items (
        quantity integer not null,
        unit_price decimal(10,2) not null,
        created_at datetime(6),
        updated_at datetime(6),
        cart_id binary(16) not null,
        food_item_id binary(16) not null,
        id binary(16) not null,
        created_by varchar(255),
        updated_by varchar(255),
        primary key (id)
    ) engine=InnoDB;

    create table if not exists carts (
        created_at datetime(6),
        updated_at datetime(6),
        id binary(16) not null,
        restaurant_id binary(16),
        user_id binary(16) not null,
        created_by varchar(255),
        updated_by varchar(255),
        primary key (id)
    ) engine=InnoDB;

    create table if not exists coupons (
        discount_value decimal(10,2) not null,
        is_active bit not null,
        maximum_discount decimal(10,2) not null,
        minimum_order_amount decimal(10,2) not null,
        usage_limit integer,
        used_count integer not null,
        created_at datetime(6),
        updated_at datetime(6),
        valid_from datetime(6) not null,
        valid_until datetime(6) not null,
        id binary(16) not null,
        code varchar(30) not null,
        created_by varchar(255),
        description varchar(255),
        updated_by varchar(255),
        discount_type enum ('FIXED','PERCENTAGE') not null,
        primary key (id)
    ) engine=InnoDB;

    create table if not exists deliveries (
        estimated_arrival_minutes integer,
        assigned_at datetime(6),
        created_at datetime(6),
        delivered_at datetime(6),
        picked_up_at datetime(6),
        updated_at datetime(6),
        delivery_partner_id binary(16),
        id binary(16) not null,
        order_id binary(16) not null,
        created_by varchar(255),
        updated_by varchar(255),
        status enum ('ASSIGNED','DELIVERED','OUT_FOR_DELIVERY','PICKED_UP','UNASSIGNED') not null,
        primary key (id)
    ) engine=InnoDB;

    create table if not exists delivery_locations (
        latitude float(53) not null,
        longitude float(53) not null,
        recorded_at datetime(6) not null,
        delivery_id binary(16) not null,
        id binary(16) not null,
        primary key (id)
    ) engine=InnoDB;

    create table if not exists delivery_partners (
        current_latitude float(53),
        current_longitude float(53),
        is_available bit not null,
        is_online bit not null,
        rating decimal(3,1) not null,
        total_deliveries integer not null,
        created_at datetime(6),
        updated_at datetime(6),
        id binary(16) not null,
        user_id binary(16) not null,
        vehicle_number varchar(20),
        created_by varchar(255),
        updated_by varchar(255),
        vehicle_type enum ('BICYCLE','BIKE','CAR','SCOOTER') not null,
        primary key (id)
    ) engine=InnoDB;

    create table if not exists favorites (
        created_at datetime(6),
        updated_at datetime(6),
        id binary(16) not null,
        restaurant_id binary(16) not null,
        user_id binary(16) not null,
        created_by varchar(255),
        updated_by varchar(255),
        primary key (id)
    ) engine=InnoDB;

    create table if not exists food_categories (
        display_order integer not null,
        created_at datetime(6),
        updated_at datetime(6),
        id binary(16) not null,
        restaurant_id binary(16) not null,
        name varchar(100) not null,
        created_by varchar(255),
        description varchar(255),
        image varchar(255),
        updated_by varchar(255),
        primary key (id)
    ) engine=InnoDB;

    create table if not exists food_items (
        is_available bit not null,
        is_bestseller bit not null,
        is_vegetarian bit not null,
        price decimal(10,2) not null,
        rating decimal(38,2),
        created_at datetime(6),
        updated_at datetime(6),
        category_id binary(16),
        id binary(16) not null,
        restaurant_id binary(16) not null,
        name varchar(150) not null,
        created_by varchar(255),
        customizations TEXT,
        description TEXT,
        image varchar(255),
        ingredients TEXT,
        updated_by varchar(255),
        primary key (id)
    ) engine=InnoDB;

    create table if not exists notifications (
        is_read bit not null,
        created_at datetime(6),
        read_at datetime(6),
        updated_at datetime(6),
        id binary(16) not null,
        order_id binary(16),
        user_id binary(16) not null,
        title varchar(150) not null,
        created_by varchar(255),
        message TEXT not null,
        updated_by varchar(255),
        type enum ('DELIVERY_UPDATE','ORDER_CANCELLED','ORDER_CONFIRMED','ORDER_DELIVERED','ORDER_OUT_FOR_DELIVERY','ORDER_PLACED','ORDER_PREPARING','PAYMENT_FAILED','PAYMENT_SUCCESS','REVIEW_CREATED') not null,
        primary key (id)
    ) engine=InnoDB;

    create table if not exists order_items (
        quantity integer not null,
        total_price decimal(10,2) not null,
        unit_price decimal(10,2) not null,
        created_at datetime(6),
        updated_at datetime(6),
        food_item_id binary(16),
        id binary(16) not null,
        order_id binary(16) not null,
        created_by varchar(255),
        customizations TEXT,
        food_name varchar(255) not null,
        updated_by varchar(255),
        primary key (id)
    ) engine=InnoDB;

    create table if not exists orders (
        delivery_fee decimal(10,2) not null,
        discount decimal(10,2) not null,
        subtotal decimal(10,2) not null,
        tax decimal(10,2) not null,
        total_amount decimal(10,2) not null,
        created_at datetime(6),
        placed_at datetime(6) not null,
        updated_at datetime(6),
        confirmed_at datetime(6),
        preparing_at datetime(6),
        ready_for_pickup_at datetime(6),
        dispatched_at datetime(6),
        delivered_at datetime(6),
        cancelled_at datetime(6),
        delivery_address_snapshot varchar(500),
        coupon_id binary(16),
        delivery_address_id binary(16),
        id binary(16) not null,
        restaurant_id binary(16) not null,
        user_id binary(16) not null,
        created_by varchar(255),
        special_instructions TEXT,
        updated_by varchar(255),
        status enum ('CANCELLED','CONFIRMED','DELIVERED','OUT_FOR_DELIVERY','PICKED_UP','PLACED','PREPARING','READY_FOR_PICKUP') not null,
        primary key (id)
    ) engine=InnoDB;

    create table if not exists payments (
        amount decimal(10,2) not null,
        created_at datetime(6),
        paid_at datetime(6),
        updated_at datetime(6),
        id binary(16) not null,
        order_id binary(16) not null,
        created_by varchar(255),
        transaction_reference varchar(255),
        updated_by varchar(255),
        method enum ('CARD','CASH_ON_DELIVERY','UPI') not null,
        status enum ('FAILED','PENDING','REFUNDED','SUCCESS') not null,
        primary key (id)
    ) engine=InnoDB;

    create table if not exists restaurant_categories (
        created_at datetime(6),
        updated_at datetime(6),
        id binary(16) not null,
        name varchar(50) not null,
        created_by varchar(255),
        description varchar(255),
        image varchar(255),
        updated_by varchar(255),
        primary key (id)
    ) engine=InnoDB;

    create table if not exists restaurant_category_mapping (
        category_id binary(16) not null,
        restaurant_id binary(16) not null,
        primary key (category_id, restaurant_id)
    ) engine=InnoDB;

    create table if not exists restaurants (
        delivery_fee decimal(10,2) not null,
        estimated_delivery_max integer,
        estimated_delivery_min integer,
        has_offer bit not null,
        is_active bit not null,
        is_open bit not null,
        latitude float(53),
        longitude float(53),
        rating decimal(3,1) not null,
        review_count integer not null,
        created_at datetime(6),
        updated_at datetime(6),
        price_range varchar(10),
        phone varchar(15),
        id binary(16) not null,
        owner_id binary(16) not null,
        offer_text varchar(120),
        opening_hours varchar(120),
        name varchar(150) not null,
        address varchar(255) not null,
        serviceable_localities varchar(500),
        cover_image varchar(255),
        created_by varchar(255),
        description TEXT,
        email varchar(255),
        logo varchar(255),
        updated_by varchar(255),
        primary key (id)
    ) engine=InnoDB;

    create table if not exists reviews (
        rating integer not null,
        created_at datetime(6),
        updated_at datetime(6),
        id binary(16) not null,
        order_id binary(16),
        restaurant_id binary(16) not null,
        user_id binary(16) not null,
        comment TEXT,
        created_by varchar(255),
        updated_by varchar(255),
        primary key (id)
    ) engine=InnoDB;

    create table if not exists users (
        is_active bit not null,
        created_at datetime(6),
        updated_at datetime(6),
        phone varchar(15),
        id binary(16) not null,
        name varchar(100) not null,
        created_by varchar(255),
        email varchar(255) not null,
        password_hash varchar(255) not null,
        profile_image varchar(255),
        updated_by varchar(255),
        role varchar(20) not null,
        primary key (id)
    ) engine=InnoDB;

    create index idx_address_user 
       on addresses (user_id);

    create index idx_cart_item_cart 
       on cart_items (cart_id);

    alter table cart_items 
       add constraint uk_cart_food_item unique (cart_id, food_item_id);

    alter table carts 
       add constraint idx_cart_user unique (user_id);

    alter table coupons 
       add constraint idx_coupon_code unique (code);

    create index idx_delivery_partner 
       on deliveries (delivery_partner_id);

    alter table deliveries 
       add constraint idx_delivery_order unique (order_id);

    create index idx_delivery_location_delivery 
       on delivery_locations (delivery_id);

    create index idx_delivery_location_recorded 
       on delivery_locations (delivery_id, recorded_at);

    alter table delivery_partners 
       add constraint idx_delivery_partner_user unique (user_id);

    alter table favorites 
       add constraint uk_favorite_user_restaurant unique (user_id, restaurant_id);

    create index idx_food_category_restaurant 
       on food_categories (restaurant_id);

    create index idx_food_item_restaurant 
       on food_items (restaurant_id);

    create index idx_food_item_category 
       on food_items (category_id);

    create index idx_food_item_restaurant_available 
       on food_items (restaurant_id, is_available);

    create index idx_notification_user 
       on notifications (user_id);

    create index idx_notification_user_read 
       on notifications (user_id, is_read);

    create index idx_notification_order 
       on notifications (order_id);

    create index idx_order_item_order 
       on order_items (order_id);

    create index idx_order_user 
       on orders (user_id);

    create index idx_order_restaurant 
       on orders (restaurant_id);

    create index idx_order_status 
       on orders (status);

    create index idx_payment_order 
       on payments (order_id);

    alter table payments 
       add constraint UK8vo36cen604as7etdfwmyjsxt unique (order_id);

    alter table restaurant_categories 
       add constraint UK3rvbsp1kusejwmshr0ks2gji5 unique (name);

    create index idx_restaurant_name 
       on restaurants (name);

    create index idx_restaurant_owner 
       on restaurants (owner_id);

    create index idx_restaurant_location 
       on restaurants (latitude, longitude);

    create index idx_restaurant_active_rating 
       on restaurants (is_active, rating);

    create index idx_review_user 
       on reviews (user_id);

    create index idx_review_restaurant 
       on reviews (restaurant_id);

    alter table users 
       add constraint idx_user_email unique (email);

    alter table users 
       add constraint idx_user_phone unique (phone);

    alter table addresses 
       add constraint FK1fa36y2oqhao3wgg2rw1pi459 
       foreign key (user_id) 
       references users (id);

    alter table cart_items 
       add constraint FKpcttvuq4mxppo8sxggjtn5i2c 
       foreign key (cart_id) 
       references carts (id);

    alter table cart_items 
       add constraint FKjr4thtqm8skn4hjhlv3phxbbm 
       foreign key (food_item_id) 
       references food_items (id);

    alter table carts 
       add constraint FK1wwmot9772p901aismub7pd5c 
       foreign key (restaurant_id) 
       references restaurants (id);

    alter table carts 
       add constraint FKb5o626f86h46m4s7ms6ginnop 
       foreign key (user_id) 
       references users (id);

    alter table deliveries 
       add constraint FK9xjp2mgqndj08v4llq6mujoa1 
       foreign key (delivery_partner_id) 
       references delivery_partners (id);

    alter table deliveries 
       add constraint FK7isx0rnbgqr1dcofd5putl6jw 
       foreign key (order_id) 
       references orders (id);

    alter table delivery_locations 
       add constraint FKc5sia2995eftld4gnw2abhh9p 
       foreign key (delivery_id) 
       references deliveries (id);

    alter table delivery_partners 
       add constraint FK6rwo25nsq7y9mm5vumhdc0l14 
       foreign key (user_id) 
       references users (id);

    alter table favorites 
       add constraint FKntby5i9ckfbhd9spu3x1ef5oo 
       foreign key (restaurant_id) 
       references restaurants (id);

    alter table favorites 
       add constraint FKk7du8b8ewipawnnpg76d55fus 
       foreign key (user_id) 
       references users (id);

    alter table food_categories 
       add constraint FKfta4qxjexoafe9k4pvnq1om8n 
       foreign key (restaurant_id) 
       references restaurants (id);

    alter table food_items 
       add constraint FKkbih0j8307q4itpu7vr13jrf9 
       foreign key (category_id) 
       references food_categories (id);

    alter table food_items 
       add constraint FK1f3re9f14rtkoyghyuhx3cv9l 
       foreign key (restaurant_id) 
       references restaurants (id);

    alter table notifications 
       add constraint FK6og1jgdhfyqm6mk8v6a1qxias 
       foreign key (order_id) 
       references orders (id);

    alter table notifications 
       add constraint FK9y21adhxn0ayjhfocscqox7bh 
       foreign key (user_id) 
       references users (id);

    alter table order_items 
       add constraint FKbmnfj15j0ngros6mbdx7q5c01 
       foreign key (food_item_id) 
       references food_items (id);

    alter table order_items 
       add constraint FKbioxgbv59vetrxe0ejfubep1w 
       foreign key (order_id) 
       references orders (id);

    alter table orders 
       add constraint FKn1d1gkxckw648m2n2d5gx0yx5 
       foreign key (coupon_id) 
       references coupons (id);

    alter table orders 
       add constraint FK3s2t83m5ddty3rgomn94d4ht6 
       foreign key (delivery_address_id) 
       references addresses (id);

    alter table orders 
       add constraint FK2m9qulf12xm537bku3jnrrbup 
       foreign key (restaurant_id) 
       references restaurants (id);

    alter table orders 
       add constraint FK32ql8ubntj5uh44ph9659tiih 
       foreign key (user_id) 
       references users (id);

    alter table payments 
       add constraint FK81gagumt0r8y3rmudcgpbk42l 
       foreign key (order_id) 
       references orders (id);

    alter table restaurant_category_mapping 
       add constraint FKd30b9ynpgfff5f4x9mhm2cujp 
       foreign key (category_id) 
       references restaurant_categories (id);

    alter table restaurant_category_mapping 
       add constraint FK1yarhd40ls2kwq81btvjqnmgp 
       foreign key (restaurant_id) 
       references restaurants (id);

    alter table restaurants 
       add constraint FKp5mmmypepihvmkdb83qwugr4d 
       foreign key (owner_id) 
       references users (id);

    alter table reviews 
       add constraint FKqwgq1lxgahsxdspnwqfac6sv6 
       foreign key (order_id) 
       references orders (id);

    alter table reviews 
       add constraint FKsu8ow2q842enesfbqphjrfi5g 
       foreign key (restaurant_id) 
       references restaurants (id);

    alter table reviews 
       add constraint FKcgy7qjc1r99dp117y9en6lxye 
       foreign key (user_id) 
       references users (id);

SET FOREIGN_KEY_CHECKS = 1;
