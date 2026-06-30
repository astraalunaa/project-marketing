-- Generated with gpt-oss (120b) at 11th June 2026
-- Modified by astraalunaa <kaylabridget1112@proton.me>
-- Fixed: removed hardcoded ids on SERIAL columns so the sequence stays in sync
-- ==============================================================
--  DROP existing objects (optional, for a clean run)
-- ==============================================================

DROP TABLE IF EXISTS "Order_Details";
DROP TABLE IF EXISTS "Orders";
DROP TABLE IF EXISTS "Product_Variants";
DROP TABLE IF EXISTS "Products";
DROP TABLE IF EXISTS "Stores";
DROP TABLE IF EXISTS "Addresses";
DROP TABLE IF EXISTS "Users";
DROP TABLE IF EXISTS "Status";
DROP TABLE IF EXISTS "Categories";
DROP TABLE IF EXISTS "ZipCodes";
DROP TABLE IF EXISTS "Subdistricts";
DROP TABLE IF EXISTS "Cities";
DROP TABLE IF EXISTS "States";
DROP TABLE IF EXISTS "User_Roles";

-- ==============================================================
--  1. Schema definition
-- ==============================================================

CREATE TABLE "User_Roles" (
    "role_id"                int          NOT NULL,
    "name"                   varchar(10)  NOT NULL,
    "privilege_moderation"  boolean       DEFAULT false NOT NULL,
    "privilege_admin"       boolean       DEFAULT false NOT NULL,
    "privilege_user_management" boolean  DEFAULT false NOT NULL,
    CONSTRAINT "pk_User_Roles" PRIMARY KEY ("role_id")
);

CREATE TABLE "States" (
    "state_id"  SERIAL NOT NULL,
    "name"      varchar(25) NOT NULL,
    CONSTRAINT "pk_States" PRIMARY KEY ("state_id")
);

CREATE TABLE "Cities" (
    "city_id"  SERIAL NOT NULL,
    "state_id" int    NOT NULL,
    "name"     varchar(25) NOT NULL,
    CONSTRAINT "pk_Cities" PRIMARY KEY ("city_id")
);

CREATE TABLE "Subdistricts" (
    "subdistrict_id" SERIAL NOT NULL,
    "city_id"        int    NOT NULL,
    "name"           varchar(25) NOT NULL,
    CONSTRAINT "pk_Subdistricts" PRIMARY KEY ("subdistrict_id")
);

CREATE TABLE "ZipCodes" (
    "zip_id"        SERIAL NOT NULL,
    "subdistrict_id"int   NOT NULL,
    "zip_code"      int    NOT NULL,
    CONSTRAINT "pk_ZipCodes" PRIMARY KEY ("zip_id")
);

CREATE TABLE "Categories" (
    "category_id" SERIAL NOT NULL,
    "name"        varchar(30) NOT NULL,
    CONSTRAINT "pk_Categories" PRIMARY KEY ("category_id")
);

CREATE TABLE "Status" (
    "status_id" int NOT NULL,
    "name"      varchar(10) NOT NULL,
    CONSTRAINT "pk_Status" PRIMARY KEY ("status_id")
);

CREATE TABLE "Users" (
    "user_id"    SERIAL NOT NULL,
    "role_id"    int    NOT NULL,
    "username"   varchar(20) NOT NULL,
    "displayname"varchar(30) NOT NULL,
    "password"   varchar(60) NOT NULL,
    "email"      varchar(254) NOT NULL,
    CONSTRAINT "pk_Users" PRIMARY KEY ("user_id"),
    CONSTRAINT "uc_Users_username" UNIQUE ("username")
);

CREATE TABLE "Addresses" (
    "address_id" SERIAL NOT NULL,
    "user_id"    int    NOT NULL,
    "full_name"  varchar(30) NOT NULL,
    "street_name"varchar(160) NOT NULL,
    "zip_id"     int    NOT NULL,
    "is_primary" boolean    DEFAULT false NOT NULL,
    "notes"      varchar(200) NULL,
    CONSTRAINT "pk_Addresses" PRIMARY KEY ("address_id")
);

CREATE TABLE "Stores" (
    "store_id"          SERIAL NOT NULL,
    "user_id"           int    NOT NULL,
    "store_address_id"  int    NOT NULL,
    "name"              varchar(160) NOT NULL,
    CONSTRAINT "pk_Stores" PRIMARY KEY ("store_id")
);

CREATE TABLE "Products" (
    "product_id"   SERIAL NOT NULL,
    "store_id"     int    NOT NULL,
    "category_id"  int    NOT NULL,
    "name"         varchar(100) NOT NULL,
    "description"  text NOT NULL,
    CONSTRAINT "pk_Products" PRIMARY KEY ("product_id")
);

CREATE TABLE "Product_Variants" (
    "variant_id"   SERIAL NOT NULL,
    "product_id"   int    NOT NULL,
    "variant_label"varchar(20) NOT NULL,
    "stock"        int    NOT NULL,
    "price"        decimal(20,2) NOT NULL,
    "is_primary"   boolean    DEFAULT false NOT NULL,
    CONSTRAINT "pk_Product_Variants" PRIMARY KEY ("variant_id")
);

CREATE TABLE "Orders" (
    "order_id"    SERIAL NOT NULL,
    "user_id"     int    NOT NULL,
    "address_id"  int    NOT NULL,
    "status_id"   int    NOT NULL,
    "order_date"  timestamp DEFAULT (now() at time zone 'utc') NOT NULL,
    CONSTRAINT "pk_Orders" PRIMARY KEY ("order_id")
);

CREATE TABLE "Order_Details" (
    "order_detail_id" SERIAL NOT NULL,
    "order_id"        int    NOT NULL,
    "variant_id"      int    NOT NULL,
    "quantity"        int    NOT NULL,
    "price"           decimal(20,2) NOT NULL,
    CONSTRAINT "pk_Order_Details" PRIMARY KEY ("order_detail_id")
);

-- ==============================================================
--  2. Foreign‑key constraints
-- ==============================================================

ALTER TABLE "Cities"
    ADD CONSTRAINT "fk_Cities_state_id"
    FOREIGN KEY ("state_id") REFERENCES "States" ("state_id");

ALTER TABLE "Subdistricts"
    ADD CONSTRAINT "fk_Subdistricts_city_id"
    FOREIGN KEY ("city_id") REFERENCES "Cities" ("city_id");

ALTER TABLE "ZipCodes"
    ADD CONSTRAINT "fk_ZipCodes_subdistrict_id"
    FOREIGN KEY ("subdistrict_id") REFERENCES "Subdistricts" ("subdistrict_id");

ALTER TABLE "Users"
    ADD CONSTRAINT "fk_Users_role_id"
    FOREIGN KEY ("role_id") REFERENCES "User_Roles" ("role_id");

ALTER TABLE "Addresses"
    ADD CONSTRAINT "fk_Addresses_user_id"
    FOREIGN KEY ("user_id") REFERENCES "Users" ("user_id"),
    ADD CONSTRAINT "fk_Addresses_zip_id"
    FOREIGN KEY ("zip_id") REFERENCES "ZipCodes" ("zip_id");

ALTER TABLE "Stores"
    ADD CONSTRAINT "fk_Stores_user_id"
    FOREIGN KEY ("user_id") REFERENCES "Users" ("user_id"),
    ADD CONSTRAINT "fk_Stores_store_address_id"
    FOREIGN KEY ("store_address_id") REFERENCES "Addresses" ("address_id");

ALTER TABLE "Products"
    ADD CONSTRAINT "fk_Products_store_id"
    FOREIGN KEY ("store_id") REFERENCES "Stores" ("store_id"),
    ADD CONSTRAINT "fk_Products_category_id"
    FOREIGN KEY ("category_id") REFERENCES "Categories" ("category_id");

ALTER TABLE "Product_Variants"
    ADD CONSTRAINT "fk_Product_Variants_product_id"
    FOREIGN KEY ("product_id") REFERENCES "Products" ("product_id");

ALTER TABLE "Orders"
    ADD CONSTRAINT "fk_Orders_user_id"
    FOREIGN KEY ("user_id") REFERENCES "Users" ("user_id"),
    ADD CONSTRAINT "fk_Orders_address_id"
    FOREIGN KEY ("address_id") REFERENCES "Addresses" ("address_id"),
    ADD CONSTRAINT "fk_Orders_status_id"
    FOREIGN KEY ("status_id") REFERENCES "Status" ("status_id");

ALTER TABLE "Order_Details"
    ADD CONSTRAINT "fk_Order_Details_order_id"
    FOREIGN KEY ("order_id") REFERENCES "Orders" ("order_id"),
    ADD CONSTRAINT "fk_Order_Details_variant_id"
    FOREIGN KEY ("variant_id") REFERENCES "Product_Variants" ("variant_id");

-- ==============================================================
--  3. Reference data (East Java focus)
-- ==============================================================

-- User roles (plain int PK, kept explicit)
INSERT INTO "User_Roles" ("role_id","name","privilege_moderation","privilege_admin","privilege_user_management")
VALUES
  (1,'admin',true,true,true),
  (2,'moderator',true,false,false),
  (3,'user',false,false,false);

-- Provinces (East Java) -- state_id 1 will be assigned by SERIAL
INSERT INTO "States" ("name") VALUES ('East Java');

-- Cities -- city_id 1-5 assigned by SERIAL, in this order
INSERT INTO "Cities" ("state_id","name") VALUES
  (1,'Surabaya'),
  (1,'Malang'),
  (1,'Kediri'),
  (1,'Sidoarjo'),
  (1,'Mojokerto');

-- Sub‑districts (kecamatan) -- subdistrict_id 1-10 assigned by SERIAL, in this order
INSERT INTO "Subdistricts" ("city_id","name") VALUES
  (1,'Sukolilo'),      -- Surabaya
  (1,'Genteng'),       -- Surabaya
  (2,'Lowokwaru'),     -- Malang
  (2,'Blimbing'),      -- Malang
  (3,'Mojo'),          -- Kediri
  (3,'Kota'),          -- Kediri
  (4,'Sidoarjo'),      -- Sidoarjo
  (4,'Waru'),          -- Sidoarjo
  (5,'Mojokerto'),     -- Mojokerto
  (5,'Gedeg');         -- Mojokerto

-- ZIP codes -- zip_id 1-10 assigned by SERIAL, in this order
INSERT INTO "ZipCodes" ("subdistrict_id","zip_code") VALUES
  (1,60286),
  (2,60261),
  (3,65145),
  (4,65121),
  (5,64184),
  (6,64124),
  (7,61215),
  (8,61256),
  (9,61321),
  (10,61334);

-- Product categories (8 categories) -- category_id 1-8 assigned by SERIAL, in this order
INSERT INTO "Categories" ("name") VALUES
  ('Smartphones'),
  ('Laptops'),
  ('Accessories'),
  ('Tablets'),
  ('Audio'),
  ('Gaming'),
  ('Smart Home'),
  ('Wearables');

-- Order status (plain int PK, kept explicit)
INSERT INTO "Status" ("status_id","name") VALUES
  (1,'Pending'),
  (2,'Processing'),
  (3,'Shipped'),
  (4,'Delivered'),
  (5,'Cancelled');

-- ==============================================================
--  4. Core entities (users, addresses, stores, products, variants)
-- ==============================================================

-- Users (8 users total) -- user_id 1-8 assigned by SERIAL, in this order
INSERT INTO "Users" ("role_id","username","displayname","password","email") VALUES
  (1,'alice_admin','Alice Admin','password123','alice@example.com'),
  (2,'bob_mod','Bob Moderator','password123','bob@example.com'),
  (3,'carl_user','Carl User','password123','carl@example.com'),
  (3,'diana_user','Diana Putri','password123','diana@example.com'),
  (3,'eko_user','Eko Nugroho','password123','eko@example.com'),
  (3,'fina_user','Fina Rahma','password123','fina@example.com'),
  (2,'gilang_mod','Gilang Moderator','password123','gilang@example.com'),
  (3,'heni_user','Heni Susanti','password123','heni@example.com');

-- Primary addresses (one per user) -- address_id 1-8 assigned by SERIAL, in this order
INSERT INTO "Addresses" ("user_id","full_name","street_name","zip_id","is_primary","notes") VALUES
  (1,'Alice Admin','Jl. Ahmad Yani 45',1,true,NULL),
  (2,'Bob Moderator','Jl. Basuki Rahmat 12',2,true,'Near the market'),
  (3,'Carl User','Jl. Letjen S. Parman 88',3,true,NULL),
  (4,'Diana Putri','Jl. Raya Darmo 99',1,true,'Apartemen Tower A'),
  (5,'Eko Nugroho','Jl. Tunjungan 55',2,true,NULL),
  (6,'Fina Rahma','Jl. Ijen 77',3,true,'Dekat kampus'),
  (7,'Gilang Moderator','Jl. Brawijaya 33',4,true,'Kantor'),
  (8,'Heni Susanti','Jl. Diponegoro 22',5,true,'Rumah');

-- Stores (8 stores total) -- store_id 1-8 assigned by SERIAL, in this order
INSERT INTO "Stores" ("user_id","store_address_id","name") VALUES
  (1,1,'TechHub Surabaya'),
  (2,2,'GadgetZone Malang'),
  (3,3,'ByteStore Kediri'),
  (4,4,'Diana Electronics'),
  (5,5,'Eko Computer Shop'),
  (6,6,'Fina Gadget Store'),
  (7,7,'Gilang Tech Center'),
  (8,8,'Heni Mobile Mart');

-- Products (21 products total) -- product_id 1-21 assigned by SERIAL, in this order
INSERT INTO "Products" ("store_id","category_id","name","description") VALUES
  -- Store 1 (TechHub Surabaya)
  (1,1,'XPhone X10','Flagship 6.5‑inch OLED smartphone with 120 Hz display and 5G.'),
  (1,2,'NoteBook Pro 15','15‑inch laptop with Intel i7, 16 GB RAM, 512 GB SSD.'),
  -- Store 2 (GadgetZone Malang)
  (2,1,'ZPhone Z5','Mid‑range 6.2‑inch phone, dual‑camera, 4 GB RAM.'),
  (2,3,'Wireless Earbuds','Bluetooth 5.0, noise‑cancelling, 24 h battery.'),
  -- Store 3 (ByteStore Kediri)
  (3,2,'SlimBook Air','13‑inch ultrabook, ARM processor, 8 GB RAM.'),
  (3,3,'USB‑C Hub','7‑port hub with HDMI 4K, SD card reader.'),
  -- Store 4 (Diana Electronics)
  (4,4,'iPad Air M1','10.9-inch tablet with M1 chip, 64GB storage'),
  (4,5,'Sony WH-1000XM5','Premium noise-cancelling headphones'),
  (4,6,'PS5 Digital Edition','Next-gen gaming console'),
  -- Store 5 (Eko Computer Shop)
  (5,2,'Dell XPS 13','13.4-inch laptop, Intel i7, 16GB RAM'),
  (5,4,'Samsung Galaxy Tab S8','11-inch tablet with S Pen'),
  (5,6,'Xbox Series X','4K gaming console'),
  -- Store 6 (Fina Gadget Store)
  (6,1,'iPhone 15 Pro Max','6.7-inch OLED, A17 Pro chip'),
  (6,5,'AirPods Pro 2','Active noise cancellation, USB-C'),
  (6,7,'Google Nest Hub','7-inch smart display'),
  -- Store 7 (Gilang Tech Center)
  (7,3,'Anker 100W Charger','GaN charger with 4 ports'),
  (7,7,'Ring Video Doorbell','1080p HD video doorbell'),
  (7,8,'Apple Watch Series 9','Smartwatch with health features'),
  -- Store 8 (Heni Mobile Mart)
  (8,1,'Samsung Galaxy S24','6.2-inch Dynamic AMOLED'),
  (8,4,'Lenovo Tab P11','11-inch tablet, 4GB RAM'),
  (8,8,'Xiaomi Smart Band 8','Fitness tracker with AMOLED');

-- Product variants (33 variants total) -- variant_id 1-33 assigned by SERIAL, in this order
INSERT INTO "Product_Variants" ("product_id","variant_label","stock","price","is_primary") VALUES
  -- Product 1
  (1,'128 GB – Black',   25, 8500000.00,true),
  (1,'256 GB – Silver',  12,10200000.00,false),
  -- Product 2
  (2,'8 GB RAM – Gray',   8,15300000.00,true),
  (2,'16 GB RAM – Black', 4,18750000.00,false),
  -- Product 3
  (3,'64 GB – Blue',     30, 4200000.00,true),
  -- Product 4
  (4,'Standard',         45,  750000.00,true),
  -- Product 5
  (5,'8 GB – Gold',      10,12500000.00,true),
  -- Product 6
  (6,'Standard',         60,  350000.00,true),
  -- Product 7
  (7,'64GB - Space Gray',15,10500000.00,true),
  (7,'256GB - Silver',   8,13500000.00,false),
  -- Product 8
  (8,'Black',           20, 4200000.00,true),
  (8,'Silver',          15, 4200000.00,false),
  -- Product 9
  (9,'Standard',        10, 8500000.00,true),
  -- Product 10
  (10,'16GB/512GB - Silver', 7,18500000.00,true),
  (10,'32GB/1TB - Black',    3,22500000.00,false),
  -- Product 11
  (11,'128GB - Graphite',12, 9500000.00,true),
  (11,'256GB - Silver',   6,11000000.00,false),
  -- Product 12
  (12,'Standard',         8, 7800000.00,true),
  -- Product 13
  (13,'128GB - Natural', 20,18500000.00,true),
  (13,'256GB - Blue',    12,20500000.00,false),
  -- Product 14
  (14,'Standard',        30, 2800000.00,true),
  -- Product 15
  (15,'Chalk',           15, 1500000.00,true),
  (15,'Charcoal',        10, 1500000.00,false),
  -- Product 16
  (16,'Standard',        45,  550000.00,true),
  -- Product 17
  (17,'Standard',        12, 2500000.00,true),
  -- Product 18
  (18,'41mm - Midnight',  8, 8500000.00,true),
  (18,'45mm - Starlight', 5, 9500000.00,false),
  -- Product 19
  (19,'128GB - Violet',  18,12500000.00,true),
  (19,'256GB - Cream',   10,14000000.00,false),
  -- Product 20
  (20,'4GB/64GB',        20, 3200000.00,true),
  (20,'6GB/128GB',        8, 4500000.00,false),
  -- Product 21
  (21,'Black',           25,  450000.00,true),
  (21,'Pink',            15,  450000.00,false);

-- ==============================================================
--  5. Sample orders and details (30 orders total)
-- ==============================================================

-- order_id 1-30 assigned by SERIAL, in this order
INSERT INTO "Orders" ("user_id","address_id","status_id","order_date") VALUES
  -- Order untuk User 3 (Carl) - 5 order
  (3,3,4,'2024-12-01 09:15:00'),
  (3,3,3,'2024-12-03 14:20:00'),
  (3,3,2,'2024-12-05 10:30:00'),
  (3,3,1,'2024-12-08 09:45:00'),
  (3,3,5,'2024-12-10 16:10:00'),

  -- Order untuk User 4 (Diana) - 5 order
  (4,4,4,'2024-12-02 08:15:00'),
  (4,4,3,'2024-12-04 13:30:00'),
  (4,4,2,'2024-12-06 10:00:00'),
  (4,4,1,'2024-12-09 15:45:00'),
  (4,4,4,'2024-12-11 09:20:00'),

  -- Order untuk User 5 (Eko) - 5 order
  (5,5,4,'2024-12-02 11:30:00'),
  (5,5,3,'2024-12-04 10:15:00'),
  (5,5,2,'2024-12-07 14:00:00'),
  (5,5,1,'2024-12-09 08:30:00'),
  (5,5,5,'2024-12-12 16:45:00'),

  -- Order untuk User 6 (Fina) - 5 order
  (6,6,4,'2024-12-03 09:00:00'),
  (6,6,3,'2024-12-05 12:30:00'),
  (6,6,2,'2024-12-08 17:15:00'),
  (6,6,1,'2024-12-10 10:00:00'),
  (6,6,4,'2024-12-13 08:45:00'),

  -- Order untuk User 7 (Gilang) - 5 order
  (7,7,4,'2024-12-04 14:00:00'),
  (7,7,3,'2024-12-06 16:30:00'),
  (7,7,2,'2024-12-09 13:15:00'),
  (7,7,1,'2024-12-11 11:00:00'),
  (7,7,5,'2024-12-14 10:30:00'),

  -- Order untuk User 8 (Heni) - 5 order
  (8,8,4,'2024-12-05 10:00:00'),
  (8,8,3,'2024-12-07 15:30:00'),
  (8,8,2,'2024-12-10 12:00:00'),
  (8,8,1,'2024-12-12 14:15:00'),
  (8,8,4,'2024-12-15 09:30:00');

-- order_detail_id assigned by SERIAL; variant_id/order_id values below assume
-- the SERIAL sequences above produced 1..N in insertion order, matching the
-- original hand-numbered ids exactly.
INSERT INTO "Order_Details" ("order_id","variant_id","quantity","price") VALUES
  -- Order 1 (Carl)
  (1,1,1,8500000.00),
  (1,6,3,750000.00),

  -- Order 2 (Carl)
  (2,5,2,4200000.00),

  -- Order 3 (Carl)
  (3,8,1,350000.00),
  (3,11,1,4200000.00),

  -- Order 4 (Carl)
  (4,1,1,8500000.00),
  (4,14,1,18500000.00),

  -- Order 5 (Carl) - Cancelled
  (5,5,1,4200000.00),

  -- Order 6 (Diana)
  (6,9,1,10500000.00),
  (6,21,2,2800000.00),

  -- Order 7 (Diana)
  (7,13,1,8500000.00),

  -- Order 8 (Diana)
  (8,16,1,9500000.00),
  (8,24,1,550000.00),

  -- Order 9 (Diana)
  (9,19,1,18500000.00),

  -- Order 10 (Diana)
  (10,22,1,1500000.00),
  (10,26,1,8500000.00),

  -- Order 11 (Eko)
  (11,14,1,18500000.00),
  (11,28,1,12500000.00),

  -- Order 12 (Eko)
  (12,10,1,13500000.00),

  -- Order 13 (Eko)
  (13,18,1,7800000.00),
  (13,32,2,450000.00),

  -- Order 14 (Eko)
  (14,30,1,3200000.00),

  -- Order 15 (Eko) - Cancelled
  (15,15,1,22500000.00),

  -- Order 16 (Fina)
  (16,20,1,20500000.00),
  (16,25,1,2500000.00),

  -- Order 17 (Fina)
  (17,12,1,4200000.00),

  -- Order 18 (Fina)
  (18,17,1,11000000.00),
  (18,33,2,450000.00),

  -- Order 19 (Fina)
  (19,11,1,4200000.00),

  -- Order 20 (Fina)
  (20,29,1,14000000.00),
  (20,31,1,4500000.00),

  -- Order 21 (Gilang)
  (21,26,1,8500000.00),
  (21,30,2,3200000.00),

  -- Order 22 (Gilang)
  (22,9,1,10500000.00),

  -- Order 23 (Gilang)
  (23,23,1,1500000.00),
  (23,28,2,12500000.00),

  -- Order 24 (Gilang)
  (24,16,1,9500000.00),

  -- Order 25 (Gilang) - Cancelled
  (25,19,1,18500000.00),

  -- Order 26 (Heni)
  (26,14,1,18500000.00),
  (26,24,2,550000.00),

  -- Order 27 (Heni)
  (27,21,1,2800000.00),

  -- Order 28 (Heni)
  (28,27,1,9500000.00),
  (28,32,1,450000.00),

  -- Order 29 (Heni)
  (29,10,1,13500000.00),

  -- Order 30 (Heni)
  (30,15,1,22500000.00),
  (30,25,1,2500000.00);

-- ==============================================================
--  6. Data Validation Queries
-- ==============================================================

-- Check master data counts
SELECT 'Master Data Counts:' as "Info";
SELECT 'Total Users: ' || COUNT(*) FROM "Users"
UNION ALL
SELECT 'Total Stores: ' || COUNT(*) FROM "Stores"
UNION ALL
SELECT 'Total Categories: ' || COUNT(*) FROM "Categories"
UNION ALL
SELECT 'Total Products: ' || COUNT(*) FROM "Products"
UNION ALL
SELECT 'Total Product Variants: ' || COUNT(*) FROM "Product_Variants"
UNION ALL
SELECT 'Total Orders: ' || COUNT(*) FROM "Orders"
UNION ALL
SELECT 'Total Order Details: ' || COUNT(*) FROM "Order_Details";

-- Summary by status
SELECT
  s."name" as "Status",
  COUNT(o."order_id") as "Total Orders"
FROM "Orders" o
JOIN "Status" s ON o."status_id" = s."status_id"
GROUP BY s."name", s."status_id"
ORDER BY s."status_id";

-- Summary by user
SELECT
  u."displayname" as "User",
  COUNT(o."order_id") as "Total Orders",
  SUM(od."quantity" * od."price") as "Total Spending"
FROM "Users" u
LEFT JOIN "Orders" o ON u."user_id" = o."user_id"
LEFT JOIN "Order_Details" od ON o."order_id" = od."order_id"
WHERE u."user_id" >= 3
GROUP BY u."user_id", u."displayname"
ORDER BY "Total Spending" DESC NULLS LAST;

-- ==============================================================
--  End of script
-- ==============================================================