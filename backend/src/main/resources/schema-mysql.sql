
    create table addresses (
        is_default boolean not null,
        latitude float(53),
        longitude float(53),
        created_at timestamp(6) with time zone,
        updated_at timestamp(6) with time zone,
        postal_code varchar(10) not null,
        id uuid not null,
        user_id uuid not null,
        label varchar(50) not null,
        city varchar(100) not null,
        state varchar(100) not null,
        address_line1 varchar(255) not null,
        address_line2 varchar(255),
        created_by varchar(255),
        updated_by varchar(255),
        primary key (id)
    );

    create table cart_items (
        quantity integer not null,
        unit_price numeric(10,2) not null,
        created_at timestamp(6) with time zone,
        updated_at timestamp(6) with time zone,
        cart_id uuid not null,
        food_item_id uuid not null,
        id uuid not null,
        created_by varchar(255),
        updated_by varchar(255),
        primary key (id),
        constraint uk_cart_food_item unique (cart_id, food_item_id)
    );

    create table carts (
        created_at timestamp(6) with time zone,
        updated_at timestamp(6) with time zone,
        id uuid not null,
        restaurant_id uuid,
        user_id uuid not null unique,
        created_by varchar(255),
        updated_by varchar(255),
        primary key (id)
    );

    create table coupons (
        discount_value numeric(10,2) not null,
        is_active boolean not null,
        maximum_discount numeric(10,2) not null,
        minimum_order_amount numeric(10,2) not null,
        usage_limit integer,
        used_count integer not null,
        created_at timestamp(6) with time zone,
        updated_at timestamp(6) with time zone,
        valid_from timestamp(6) with time zone not null,
        valid_until timestamp(6) with time zone not null,
        id uuid not null,
        code varchar(30) not null unique,
        created_by varchar(255),
        description varchar(255),
        updated_by varchar(255),
        discount_type enum ('FIXED','PERCENTAGE') not null,
        primary key (id)
    );

    create table deliveries (
        estimated_arrival_minutes integer,
        assigned_at timestamp(6) with time zone,
        created_at timestamp(6) with time zone,
        delivered_at timestamp(6) with time zone,
        picked_up_at timestamp(6) with time zone,
        updated_at timestamp(6) with time zone,
        delivery_partner_id uuid,
        id uuid not null,
        order_id uuid not null unique,
        created_by varchar(255),
        updated_by varchar(255),
        status enum ('ASSIGNED','DELIVERED','OUT_FOR_DELIVERY','PICKED_UP','UNASSIGNED') not null,
        primary key (id)
    );

    create table delivery_locations (
        latitude float(53) not null,
        longitude float(53) not null,
        recorded_at timestamp(6) with time zone not null,
        delivery_id uuid not null,
        id uuid not null,
        primary key (id)
    );

    create table delivery_partners (
        current_latitude float(53),
        current_longitude float(53),
        is_available boolean not null,
        is_online boolean not null,
        rating numeric(3,1) not null,
        total_deliveries integer not null,
        created_at timestamp(6) with time zone,
        updated_at timestamp(6) with time zone,
        id uuid not null,
        user_id uuid not null unique,
        vehicle_number varchar(20),
        created_by varchar(255),
        updated_by varchar(255),
        vehicle_type enum ('BICYCLE','BIKE','CAR','SCOOTER') not null,
        primary key (id)
    );

    create table favorites (
        created_at timestamp(6) with time zone,
        updated_at timestamp(6) with time zone,
        id uuid not null,
        restaurant_id uuid not null,
        user_id uuid not null,
        created_by varchar(255),
        updated_by varchar(255),
        primary key (id),
        constraint uk_favorite_user_restaurant unique (user_id, restaurant_id)
    );

    create table food_categories (
        display_order integer not null,
        created_at timestamp(6) with time zone,
        updated_at timestamp(6) with time zone,
        id uuid not null,
        restaurant_id uuid not null,
        name varchar(100) not null,
        created_by varchar(255),
        description varchar(255),
        image varchar(255),
        updated_by varchar(255),
        primary key (id)
    );

    create table food_items (
        is_available boolean not null,
        is_bestseller boolean not null,
        is_vegetarian boolean not null,
        price numeric(10,2) not null,
        rating numeric(38,2),
        created_at timestamp(6) with time zone,
        updated_at timestamp(6) with time zone,
        category_id uuid,
        id uuid not null,
        restaurant_id uuid not null,
        name varchar(150) not null,
        created_by varchar(255),
        customizations TEXT,
        description TEXT,
        image varchar(255),
        ingredients TEXT,
        updated_by varchar(255),
        primary key (id)
    );

    create table notifications (
        is_read boolean not null,
        created_at timestamp(6) with time zone,
        read_at timestamp(6) with time zone,
        updated_at timestamp(6) with time zone,
        id uuid not null,
        order_id uuid,
        user_id uuid not null,
        title varchar(150) not null,
        created_by varchar(255),
        message TEXT not null,
        updated_by varchar(255),
        type enum ('DELIVERY_UPDATE','ORDER_CANCELLED','ORDER_CONFIRMED','ORDER_DELIVERED','ORDER_OUT_FOR_DELIVERY','ORDER_PLACED','ORDER_PREPARING','PAYMENT_FAILED','PAYMENT_SUCCESS','REVIEW_CREATED') not null,
        primary key (id)
    );

    create table order_items (
        quantity integer not null,
        total_price numeric(10,2) not null,
        unit_price numeric(10,2) not null,
        created_at timestamp(6) with time zone,
        updated_at timestamp(6) with time zone,
        food_item_id uuid,
        id uuid not null,
        order_id uuid not null,
        created_by varchar(255),
        customizations TEXT,
        food_name varchar(255) not null,
        updated_by varchar(255),
        primary key (id)
    );

    create table orders (
        delivery_fee numeric(10,2) not null,
        discount numeric(10,2) not null,
        subtotal numeric(10,2) not null,
        tax numeric(10,2) not null,
        total_amount numeric(10,2) not null,
        created_at timestamp(6) with time zone,
        placed_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone,
        coupon_id uuid,
        delivery_address_id uuid,
        id uuid not null,
        restaurant_id uuid not null,
        user_id uuid not null,
        created_by varchar(255),
        special_instructions TEXT,
        updated_by varchar(255),
        status enum ('CANCELLED','CONFIRMED','DELIVERED','OUT_FOR_DELIVERY','PICKED_UP','PLACED','PREPARING','READY_FOR_PICKUP') not null,
        primary key (id)
    );

    create table payments (
        amount numeric(10,2) not null,
        created_at timestamp(6) with time zone,
        paid_at timestamp(6) with time zone,
        updated_at timestamp(6) with time zone,
        id uuid not null,
        order_id uuid not null unique,
        created_by varchar(255),
        transaction_reference varchar(255),
        updated_by varchar(255),
        method enum ('CARD','CASH_ON_DELIVERY','UPI') not null,
        status enum ('FAILED','PENDING','REFUNDED','SUCCESS') not null,
        primary key (id)
    );

    create table restaurant_categories (
        created_at timestamp(6) with time zone,
        updated_at timestamp(6) with time zone,
        id uuid not null,
        name varchar(50) not null unique,
        created_by varchar(255),
        description varchar(255),
        image varchar(255),
        updated_by varchar(255),
        primary key (id)
    );

    create table restaurant_category_mapping (
        category_id uuid not null,
        restaurant_id uuid not null,
        primary key (category_id, restaurant_id)
    );

    create table restaurants (
        delivery_fee numeric(10,2) not null,
        estimated_delivery_max integer,
        estimated_delivery_min integer,
        has_offer boolean not null,
        is_active boolean not null,
        is_open boolean not null,
        latitude float(53),
        longitude float(53),
        rating numeric(3,1) not null,
        review_count integer not null,
        created_at timestamp(6) with time zone,
        updated_at timestamp(6) with time zone,
        price_range varchar(10),
        phone varchar(15),
        id uuid not null,
        owner_id uuid not null,
        offer_text varchar(120),
        opening_hours varchar(120),
        name varchar(150) not null,
        address varchar(255) not null,
        cover_image varchar(255),
        created_by varchar(255),
        description TEXT,
        email varchar(255),
        logo varchar(255),
        updated_by varchar(255),
        primary key (id)
    );

    create table reviews (
        rating integer not null check ((rating<=5) and (rating>=1)),
        created_at timestamp(6) with time zone,
        updated_at timestamp(6) with time zone,
        id uuid not null,
        order_id uuid,
        restaurant_id uuid not null,
        user_id uuid not null,
        comment TEXT,
        created_by varchar(255),
        updated_by varchar(255),
        primary key (id)
    );

    create table users (
        is_active boolean not null,
        created_at timestamp(6) with time zone,
        updated_at timestamp(6) with time zone,
        phone varchar(15) unique,
        id uuid not null,
        name varchar(100) not null,
        created_by varchar(255),
        email varchar(255) not null unique,
        password_hash varchar(255) not null,
        profile_image varchar(255),
        updated_by varchar(255),
        role enum ('ADMIN','CUSTOMER','DELIVERY_PARTNER','RESTAURANT_OWNER') not null,
        primary key (id)
    );

    create index idx_address_user 
       on addresses (user_id);

    create index idx_cart_item_cart 
       on cart_items (cart_id);

    create index idx_delivery_partner 
       on deliveries (delivery_partner_id);

    create index idx_delivery_location_delivery 
       on delivery_locations (delivery_id);

    create index idx_delivery_location_recorded 
       on delivery_locations (delivery_id, recorded_at);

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

    alter table if exists addresses 
       add constraint FK1fa36y2oqhao3wgg2rw1pi459 
       foreign key (user_id) 
       references users;

    alter table if exists cart_items 
       add constraint FKpcttvuq4mxppo8sxggjtn5i2c 
       foreign key (cart_id) 
       references carts;

    alter table if exists cart_items 
       add constraint FKjr4thtqm8skn4hjhlv3phxbbm 
       foreign key (food_item_id) 
       references food_items;

    alter table if exists carts 
       add constraint FK1wwmot9772p901aismub7pd5c 
       foreign key (restaurant_id) 
       references restaurants;

    alter table if exists carts 
       add constraint FKb5o626f86h46m4s7ms6ginnop 
       foreign key (user_id) 
       references users;

    alter table if exists deliveries 
       add constraint FK9xjp2mgqndj08v4llq6mujoa1 
       foreign key (delivery_partner_id) 
       references delivery_partners;

    alter table if exists deliveries 
       add constraint FK7isx0rnbgqr1dcofd5putl6jw 
       foreign key (order_id) 
       references orders;

    alter table if exists delivery_locations 
       add constraint FKc5sia2995eftld4gnw2abhh9p 
       foreign key (delivery_id) 
       references deliveries;

    alter table if exists delivery_partners 
       add constraint FK6rwo25nsq7y9mm5vumhdc0l14 
       foreign key (user_id) 
       references users;

    alter table if exists favorites 
       add constraint FKntby5i9ckfbhd9spu3x1ef5oo 
       foreign key (restaurant_id) 
       references restaurants;

    alter table if exists favorites 
       add constraint FKk7du8b8ewipawnnpg76d55fus 
       foreign key (user_id) 
       references users;

    alter table if exists food_categories 
       add constraint FKfta4qxjexoafe9k4pvnq1om8n 
       foreign key (restaurant_id) 
       references restaurants;

    alter table if exists food_items 
       add constraint FKkbih0j8307q4itpu7vr13jrf9 
       foreign key (category_id) 
       references food_categories;

    alter table if exists food_items 
       add constraint FK1f3re9f14rtkoyghyuhx3cv9l 
       foreign key (restaurant_id) 
       references restaurants;

    alter table if exists notifications 
       add constraint FK6og1jgdhfyqm6mk8v6a1qxias 
       foreign key (order_id) 
       references orders;

    alter table if exists notifications 
       add constraint FK9y21adhxn0ayjhfocscqox7bh 
       foreign key (user_id) 
       references users;

    alter table if exists order_items 
       add constraint FKbmnfj15j0ngros6mbdx7q5c01 
       foreign key (food_item_id) 
       references food_items;

    alter table if exists order_items 
       add constraint FKbioxgbv59vetrxe0ejfubep1w 
       foreign key (order_id) 
       references orders;

    alter table if exists orders 
       add constraint FKn1d1gkxckw648m2n2d5gx0yx5 
       foreign key (coupon_id) 
       references coupons;

    alter table if exists orders 
       add constraint FK3s2t83m5ddty3rgomn94d4ht6 
       foreign key (delivery_address_id) 
       references addresses;

    alter table if exists orders 
       add constraint FK2m9qulf12xm537bku3jnrrbup 
       foreign key (restaurant_id) 
       references restaurants;

    alter table if exists orders 
       add constraint FK32ql8ubntj5uh44ph9659tiih 
       foreign key (user_id) 
       references users;

    alter table if exists payments 
       add constraint FK81gagumt0r8y3rmudcgpbk42l 
       foreign key (order_id) 
       references orders;

    alter table if exists restaurant_category_mapping 
       add constraint FKd30b9ynpgfff5f4x9mhm2cujp 
       foreign key (category_id) 
       references restaurant_categories;

    alter table if exists restaurant_category_mapping 
       add constraint FK1yarhd40ls2kwq81btvjqnmgp 
       foreign key (restaurant_id) 
       references restaurants;

    alter table if exists restaurants 
       add constraint FKp5mmmypepihvmkdb83qwugr4d 
       foreign key (owner_id) 
       references users;

    alter table if exists reviews 
       add constraint FKqwgq1lxgahsxdspnwqfac6sv6 
       foreign key (order_id) 
       references orders;

    alter table if exists reviews 
       add constraint FKsu8ow2q842enesfbqphjrfi5g 
       foreign key (restaurant_id) 
       references restaurants;

    alter table if exists reviews 
       add constraint FKcgy7qjc1r99dp117y9en6lxye 
       foreign key (user_id) 
       references users;
