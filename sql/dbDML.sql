-- =====================================================================
-- CS 5200 Phase 4 - Step 11: DML Script (dbDML.sql)
-- Project : Sky Takeout Restaurant Ordering and Management System
-- Group   : Project Group 1
--
-- Populates every table created by dbDDL.sql. Each table has about 7-10
-- rows, except SHOP (a single-row table by design) and CANCELLED_ORDER
-- (it only holds the orders that were actually cancelled).
-- Part B at the end runs UPDATE, DELETE, and CALL statements that
-- exercise the procedure and the triggers.
--
-- Run after dbDDL.sql and before dbSQL.sql.
-- =====================================================================

USE sky_takeout_p4;

-- =====================================================================
-- Part A. Sample data (inserted in foreign-key order)
-- =====================================================================

-- Employees (every active employee is an administrator)
INSERT INTO EMPLOYEE (employee_id, username, password_hash, name, status) VALUES
  (1, 'admin', '$2a$10$8uyUcTPM5GjkJ.c6EYY.ye4zlgchuIxZoJLQq3SgeBlTrgZQg/wC.', 'Ryu Hemingway', 1),
  (2, 'yinfei', '$2a$10$HEKRNlc./M.V.IhdPlvav.VeE.iXiwouwIq2EN2oBWtOhDXrPwEWW', 'Yinfei Lu', 1),
  (3, 'kecheng', '$2a$10$nk/22mys4gFm5ClQt.FeoubUw7XGNfq1GrjDW9imFbBxLxA8wMC0m', 'Kecheng Hu', 1),
  (4, 'ziyan', '$2a$10$Nyfd3JqQus5evCQfuXh1DeweO8peU39dHaVwdwc4iktQHyR3End3m', 'Ziyan Liu', 1),
  (5, 'maria_s', '$2a$10$H/kK0SYhI4/lctLUKCkbRu9qJd9f2V5Be73BkeSBMi7Le5ty.9GIq', 'Maria Santos', 1),
  (6, 'james_o', '$2a$10$VuTg5nL0yUrba4TdvkUvceLb114aR3FQBfJwYk09my84.ViV6wz3u', 'James Okafor', 1),
  (7, 'priya_n', '$2a$10$KQ4aL4d3.HRRODlvPXqYZ.srSVu7MgiM9kXRI4enXhZ06hiiSOlBC', 'Priya Nair', 1),
  (8, 'daniel_r', '$2a$10$iaxhk.WzKW8OFUSZgJgb.OcVbyW2PhurOiT9nj.IDgp10N9dTtBQG', 'Daniel Reyes', 0);

-- Shop status and delivery fee (single row)
INSERT INTO SHOP (shop_id, is_open, delivery_fee) VALUES
  (1, 1, 5.00);

-- Menu categories (category_type: 1 dishes, 2 set meals)
INSERT INTO CATEGORY (category_id, category_name, category_type) VALUES
  (1, 'Mains', 1),
  (2, 'Staples', 1),
  (3, 'Snacks', 1),
  (4, 'Soups', 1),
  (5, 'Drinks', 1),
  (6, 'Desserts', 1),
  (7, 'Combo Meals', 2),
  (8, 'Family Sets', 2);

-- Dishes (status: 1 available, 0 unavailable)
INSERT INTO DISH (dish_id, dish_name, price, image_url, status, category_id) VALUES
  (1, 'Kung Pao Chicken', 28.00, 'https://storage.googleapis.com/sky-takeout-images/dish/1.jpg', 1, 1),
  (2, 'Mapo Tofu', 22.00, 'https://storage.googleapis.com/sky-takeout-images/dish/2.jpg', 1, 1),
  (3, 'Sichuan Boiled Pork Slices', 38.00, 'https://storage.googleapis.com/sky-takeout-images/dish/3.jpg', 1, 1),
  (4, 'Sweet and Sour Pork', 32.00, 'https://storage.googleapis.com/sky-takeout-images/dish/4.jpg', 0, 1),
  (5, 'Shrimp Fried Rice', 24.00, 'https://storage.googleapis.com/sky-takeout-images/dish/5.jpg', 1, 2),
  (6, 'Spicy Noodle Soup', 22.00, 'https://storage.googleapis.com/sky-takeout-images/dish/6.jpg', 1, 4),
  (7, 'Spring Rolls', 12.00, 'https://storage.googleapis.com/sky-takeout-images/dish/7.jpg', 1, 3),
  (8, 'Cola', 5.00, 'https://storage.googleapis.com/sky-takeout-images/dish/8.jpg', 1, 5),
  (9, 'Mango Pudding', 9.00, 'https://storage.googleapis.com/sky-takeout-images/dish/9.jpg', 1, 6),
  (10, 'Hot and Sour Soup', 15.00, 'https://storage.googleapis.com/sky-takeout-images/dish/10.jpg', 0, 4);

-- Set meals
INSERT INTO SET_MEAL (setmeal_id, setmeal_name, price, image_url, status, category_id) VALUES
  (1, 'Kung Pao Combo', 35.00, 'https://storage.googleapis.com/sky-takeout-images/setmeal/1.jpg', 1, 7),
  (2, 'Mapo Tofu Combo', 29.00, 'https://storage.googleapis.com/sky-takeout-images/setmeal/2.jpg', 1, 7),
  (3, 'Boiled Pork Combo', 45.00, 'https://storage.googleapis.com/sky-takeout-images/setmeal/3.jpg', 1, 7),
  (4, 'Noodle Lunch Set', 26.00, 'https://storage.googleapis.com/sky-takeout-images/setmeal/4.jpg', 1, 7),
  (5, 'Family Feast for Four', 128.00, 'https://storage.googleapis.com/sky-takeout-images/setmeal/5.jpg', 1, 8),
  (6, 'Couple''s Dinner', 78.00, 'https://storage.googleapis.com/sky-takeout-images/setmeal/6.jpg', 1, 8),
  (7, 'Sweet and Sour Combo', 40.00, 'https://storage.googleapis.com/sky-takeout-images/setmeal/7.jpg', 0, 7),
  (8, 'Snack Platter', 30.00, 'https://storage.googleapis.com/sky-takeout-images/setmeal/8.jpg', 1, 8);

-- Dishes contained in each set meal
INSERT INTO SETMEAL_DISH (setmeal_id, dish_id, quantity) VALUES
  (1, 1, 1),
  (1, 5, 1),
  (1, 8, 1),
  (2, 2, 1),
  (2, 5, 1),
  (3, 3, 1),
  (3, 5, 1),
  (3, 8, 1),
  (4, 6, 1),
  (4, 7, 1),
  (5, 1, 1),
  (5, 2, 1),
  (5, 3, 1),
  (5, 5, 2),
  (5, 8, 4),
  (6, 1, 1),
  (6, 9, 2),
  (7, 4, 1),
  (7, 5, 1),
  (8, 7, 2),
  (8, 9, 1);

-- Customers (password hashes are placeholder bcrypt strings)
INSERT INTO CUSTOMER (customer_id, username, password_hash) VALUES
  (1, 'alice_w', '$2a$10$yHM41yHs1fYYM9m0xbso8eXjuMxrMoQgm2Hcr2OaOEKcd7rh0MKXy'),
  (2, 'bob_chen', '$2a$10$4CwMrNokeKZ7yfApW6jyi.hHZ42gKut6VNupR81BSTk7uKcysUg0S'),
  (3, 'carol_li', '$2a$10$W5gKLIWyTun48Khunm2t9e/XIMe9JnV0A29R5wE4YyV4AaaPuCSly'),
  (4, 'david_k', '$2a$10$zfpMNDJcxnPiItPeuWjxjOS3leDW0Pjfe9cH0SKDX698k4lWmhRM.'),
  (5, 'emma_z', '$2a$10$Mx04HKtEe4HIY9WtF22.GeVrhhEw3AwDhVM/Bk1uvX7dEY11CZU7m'),
  (6, 'frank_h', '$2a$10$A2M0CIJ0Aysak05bGInzbeEYqWGhDWTuL73kp5LdmuRRhyMvJgE0C'),
  (7, 'grace_y', '$2a$10$HLt1CRAHHUGnDbpDuaPPFumfmYRqdhUijGHzajnDs5P5x4YUDwUve'),
  (8, 'henry_m', '$2a$10$NNtqFCZJMBout.A5.Zu1A.fkNFGFP147OfwNWhDgQMlPPYQ3EO9OC');

-- Delivery addresses (customer 1 has two addresses, one default)
INSERT INTO ADDRESS (address_id, customer_id, recipient_name, recipient_phone, address_detail, is_default) VALUES
  (1, 1, 'Alice Wang', '(408) 555-0101', '125 Market St, San Jose, CA 95113', 1),
  (2, 1, 'Alice Wang', '(408) 555-0101', '2001 Gateway Pl, Suite 300, San Jose, CA 95110', 0),
  (3, 2, 'Bob Chen', '(408) 555-0102', '88 S 4th St, Apt 12, San Jose, CA 95112', 1),
  (4, 3, 'Carol Li', '(408) 555-0103', '410 Park Ave, San Jose, CA 95110', 1),
  (5, 4, 'David Kim', '(408) 555-0104', '1550 The Alameda, San Jose, CA 95126', 1),
  (6, 5, 'Emma Zhao', '(408) 555-0105', '300 N 1st St, Apt 5B, San Jose, CA 95112', 1),
  (7, 6, 'Frank Hall', '(408) 555-0106', '75 E Santa Clara St, San Jose, CA 95113', 1),
  (8, 7, 'Grace Yang', '(408) 555-0107', '950 Willow St, San Jose, CA 95125', 1),
  (9, 8, 'Henry Moore', '(408) 555-0108', '2290 Lincoln Ave, San Jose, CA 95125', 1);

-- Current shopping carts (unit_price is frozen when the item is added)
INSERT INTO CART_ITEM (cart_item_id, customer_id, dish_id, setmeal_id, quantity, unit_price) VALUES
  (1, 3, 3, NULL, 1, 38.00),
  (2, 3, NULL, 1, 1, 35.00),
  (3, 8, 1, NULL, 2, 28.00),
  (4, 8, 8, NULL, 2, 5.00),
  (5, 5, 6, NULL, 1, 22.00),
  (6, 7, NULL, 5, 1, 128.00),
  (7, 2, 9, NULL, 2, 9.00),
  (8, 2, 7, NULL, 1, 12.00);

-- Coupons (fixed-amount discounts with a minimum spend and a validity window)
INSERT INTO COUPON (coupon_id, coupon_code, discount_amount, min_spend, start_date, end_date) VALUES
  (1, 'WELCOME5', 5.00, 20.00, '2026-01-01', '2027-12-31'),
  (2, 'SAVE10', 10.00, 60.00, '2026-11-01', '2026-11-30'),
  (3, 'FALL8', 8.00, 40.00, '2026-10-01', '2026-11-30'),
  (4, 'LUNCH3', 3.00, 15.00, '2026-11-01', '2026-12-31'),
  (5, 'FAMILY20', 20.00, 120.00, '2026-11-15', '2026-12-15'),
  (6, 'SUMMER6', 6.00, 30.00, '2026-06-01', '2026-08-31'),
  (7, 'HOLIDAY15', 15.00, 100.00, '2026-12-20', '2027-01-05'),
  (8, 'VIP12', 12.00, 50.00, '2026-11-01', '2027-01-31');

-- Orders (amounts, delivery fee, and recipient details are snapshots;
--  total_amount = original_amount - discount_amount + delivery_fee)
INSERT INTO ORDERS (order_id, order_number, customer_id, order_time, order_status, payment_status, payment_time, original_amount, discount_amount, delivery_fee, total_amount, recipient_name, recipient_phone, recipient_address) VALUES
  (1, 'SO202610221210000001', 1, '2026-10-22 12:10:00', 'Completed', 'Paid', '2026-10-22 12:11:30', 82.00, 0.00, 5.00, 87.00, 'Alice Wang', '(408) 555-0101', '125 Market St, San Jose, CA 95113'),
  (2, 'SO202610251830000003', 3, '2026-10-25 18:30:00', 'Completed', 'Paid', '2026-10-25 18:31:10', 60.00, 5.00, 5.00, 60.00, 'Carol Li', '(408) 555-0103', '410 Park Ave, San Jose, CA 95110'),
  (3, 'SO202610281900000002', 2, '2026-10-28 19:00:00', 'Completed', 'Paid', '2026-10-28 19:01:05', 128.00, 0.00, 5.00, 133.00, 'Bob Chen', '(408) 555-0102', '88 S 4th St, Apt 12, San Jose, CA 95112'),
  (4, 'SO202611011145000004', 4, '2026-11-01 11:45:00', 'Completed', 'Paid', '2026-11-01 11:46:20', 70.00, 0.00, 5.00, 75.00, 'David Kim', '(408) 555-0104', '1550 The Alameda, San Jose, CA 95126'),
  (5, 'SO202611021205000001', 1, '2026-11-02 12:05:00', 'Completed', 'Paid', '2026-11-02 12:05:50', 35.00, 3.00, 5.00, 37.00, 'Alice Wang', '(408) 555-0101', '2001 Gateway Pl, Suite 300, San Jose, CA 95110'),
  (6, 'SO202611051920000005', 5, '2026-11-05 19:20:00', 'Completed', 'Paid', '2026-11-05 19:21:00', 78.00, 10.00, 5.00, 73.00, 'Emma Zhao', '(408) 555-0105', '300 N 1st St, Apt 5B, San Jose, CA 95112'),
  (7, 'SO202611081300000006', 6, '2026-11-08 13:00:00', 'Cancelled', 'Unpaid', NULL, 29.00, 0.00, 5.00, 34.00, 'Frank Hall', '(408) 555-0106', '75 E Santa Clara St, San Jose, CA 95113'),
  (8, 'SO202611092200000008', 8, '2026-11-09 22:00:00', 'Cancelled', 'Unpaid', NULL, 38.00, 0.00, 5.00, 43.00, 'Henry Moore', '(408) 555-0108', '2290 Lincoln Ave, San Jose, CA 95125'),
  (9, 'SO202611101840000007', 7, '2026-11-10 18:40:00', 'Completed', 'Paid', '2026-11-10 18:41:15', 87.00, 0.00, 5.00, 92.00, 'Grace Yang', '(408) 555-0107', '950 Willow St, San Jose, CA 95125'),
  (10, 'SO202611121230000002', 2, '2026-11-12 12:30:00', 'Cancelled', 'Unpaid', NULL, 18.00, 0.00, 5.00, 23.00, 'Bob Chen', '(408) 555-0102', '88 S 4th St, Apt 12, San Jose, CA 95112'),
  (11, 'SO202611181200000004', 4, '2026-11-18 12:00:00', 'Out for Delivery', 'Paid', '2026-11-18 12:01:00', 52.00, 0.00, 5.00, 57.00, 'David Kim', '(408) 555-0104', '1550 The Alameda, San Jose, CA 95126'),
  (12, 'SO202611181220000006', 6, '2026-11-18 12:20:00', 'Accepted', 'Paid', '2026-11-18 12:21:00', 45.00, 0.00, 5.00, 50.00, 'Frank Hall', '(408) 555-0106', '75 E Santa Clara St, San Jose, CA 95113'),
  (13, 'SO202611181235000001', 1, '2026-11-18 12:35:00', 'Accepted', 'Paid', '2026-11-18 12:36:00', 46.00, 0.00, 5.00, 51.00, 'Alice Wang', '(408) 555-0101', '2001 Gateway Pl, Suite 300, San Jose, CA 95110'),
  (14, 'SO202611181240000005', 5, '2026-11-18 12:40:00', 'Awaiting Acceptance', 'Paid', '2026-11-18 12:40:45', 44.00, 0.00, 5.00, 49.00, 'Emma Zhao', '(408) 555-0105', '300 N 1st St, Apt 5B, San Jose, CA 95112');

-- Order lines (order 1 keeps the old price 22.00 of Shrimp Fried Rice and the
--  now-unavailable Sweet and Sour Pork, which shows the snapshot design)
INSERT INTO ORDER_ITEM (order_id, item_no, dish_id, setmeal_id, item_name, item_image, unit_price, quantity) VALUES
  (1, 1, 1, NULL, 'Kung Pao Chicken', 'https://storage.googleapis.com/sky-takeout-images/dish/1.jpg', 28.00, 1),
  (1, 2, 5, NULL, 'Shrimp Fried Rice', 'https://storage.googleapis.com/sky-takeout-images/dish/5.jpg', 22.00, 1),
  (1, 3, 4, NULL, 'Sweet and Sour Pork', 'https://storage.googleapis.com/sky-takeout-images/dish/4.jpg', 32.00, 1),
  (2, 1, 3, NULL, 'Sichuan Boiled Pork Slices', 'https://storage.googleapis.com/sky-takeout-images/dish/3.jpg', 38.00, 1),
  (2, 2, 6, NULL, 'Spicy Noodle Soup', 'https://storage.googleapis.com/sky-takeout-images/dish/6.jpg', 22.00, 1),
  (3, 1, NULL, 5, 'Family Feast for Four', 'https://storage.googleapis.com/sky-takeout-images/setmeal/5.jpg', 128.00, 1),
  (4, 1, 2, NULL, 'Mapo Tofu', 'https://storage.googleapis.com/sky-takeout-images/dish/2.jpg', 22.00, 1),
  (4, 2, 5, NULL, 'Shrimp Fried Rice', 'https://storage.googleapis.com/sky-takeout-images/dish/5.jpg', 24.00, 2),
  (5, 1, NULL, 4, 'Noodle Lunch Set', 'https://storage.googleapis.com/sky-takeout-images/setmeal/4.jpg', 26.00, 1),
  (5, 2, 9, NULL, 'Mango Pudding', 'https://storage.googleapis.com/sky-takeout-images/dish/9.jpg', 9.00, 1),
  (6, 1, 1, NULL, 'Kung Pao Chicken', 'https://storage.googleapis.com/sky-takeout-images/dish/1.jpg', 28.00, 2),
  (6, 2, 7, NULL, 'Spring Rolls', 'https://storage.googleapis.com/sky-takeout-images/dish/7.jpg', 12.00, 1),
  (6, 3, 8, NULL, 'Cola', 'https://storage.googleapis.com/sky-takeout-images/dish/8.jpg', 5.00, 2),
  (7, 1, NULL, 2, 'Mapo Tofu Combo', 'https://storage.googleapis.com/sky-takeout-images/setmeal/2.jpg', 29.00, 1),
  (8, 1, 3, NULL, 'Sichuan Boiled Pork Slices', 'https://storage.googleapis.com/sky-takeout-images/dish/3.jpg', 38.00, 1),
  (9, 1, NULL, 6, 'Couple''s Dinner', 'https://storage.googleapis.com/sky-takeout-images/setmeal/6.jpg', 78.00, 1),
  (9, 2, 9, NULL, 'Mango Pudding', 'https://storage.googleapis.com/sky-takeout-images/dish/9.jpg', 9.00, 1),
  (10, 1, 9, NULL, 'Mango Pudding', 'https://storage.googleapis.com/sky-takeout-images/dish/9.jpg', 9.00, 2),
  (11, 1, 1, NULL, 'Kung Pao Chicken', 'https://storage.googleapis.com/sky-takeout-images/dish/1.jpg', 28.00, 1),
  (11, 2, 5, NULL, 'Shrimp Fried Rice', 'https://storage.googleapis.com/sky-takeout-images/dish/5.jpg', 24.00, 1),
  (12, 1, NULL, 3, 'Boiled Pork Combo', 'https://storage.googleapis.com/sky-takeout-images/setmeal/3.jpg', 45.00, 1),
  (13, 1, 6, NULL, 'Spicy Noodle Soup', 'https://storage.googleapis.com/sky-takeout-images/dish/6.jpg', 22.00, 1),
  (13, 2, 7, NULL, 'Spring Rolls', 'https://storage.googleapis.com/sky-takeout-images/dish/7.jpg', 12.00, 2),
  (14, 1, 2, NULL, 'Mapo Tofu', 'https://storage.googleapis.com/sky-takeout-images/dish/2.jpg', 22.00, 2);

-- Coupons claimed by customers (order_id records the USED_ON relationship)
INSERT INTO CUSTOMER_COUPON (customer_id, coupon_id, status, claimed_time, used_time, order_id) VALUES
  (1, 4, 'Used', '2026-11-01 10:00:00', '2026-11-02 12:05:00', 5),
  (2, 4, 'Unused', '2026-11-08 11:00:00', NULL, NULL),
  (3, 1, 'Used', '2026-10-20 09:00:00', '2026-10-25 18:30:00', 2),
  (3, 2, 'Unused', '2026-11-03 08:00:00', NULL, NULL),
  (3, 3, 'Unused', '2026-10-15 08:00:00', NULL, NULL),
  (3, 5, 'Unused', '2026-11-15 09:00:00', NULL, NULL),
  (3, 6, 'Unused', '2026-07-01 09:00:00', NULL, NULL),
  (3, 8, 'Unused', '2026-11-05 09:00:00', NULL, NULL),
  (5, 2, 'Used', '2026-11-04 09:30:00', '2026-11-05 19:20:00', 6),
  (8, 1, 'Unused', '2026-11-10 09:00:00', NULL, NULL);

-- Subclass rows for historical orders (later status changes are handled by
--  trg_orders_after_update)
INSERT INTO COMPLETED_ORDER (order_id, completion_time) VALUES
  (1, '2026-10-22 12:58:00'),
  (2, '2026-10-25 19:20:00'),
  (3, '2026-10-28 19:52:00'),
  (4, '2026-11-01 12:30:00'),
  (5, '2026-11-02 12:48:00'),
  (6, '2026-11-05 20:05:00'),
  (9, '2026-11-10 19:31:00');
INSERT INTO CANCELLED_ORDER (order_id, cancellation_reason) VALUES
  (7, 'Customer cancelled before payment'),
  (8, 'Payment timeout: automatically cancelled after 30 minutes'),
  (10, 'Customer cancelled before payment');

-- Riders (rider_status: 0 disabled, 1 available, 2 busy). Riders 2 and 3 are set
--  to Busy automatically by trg_delivery_after_insert below.
INSERT INTO RIDER (rider_id, rider_name, rider_phone, rider_status) VALUES
  (1, 'Tom Baker', '(408) 555-0201', 1),
  (2, 'Lucy Park', '(408) 555-0202', 1),
  (3, 'Kevin Diaz', '(408) 555-0203', 1),
  (4, 'Nina Patel', '(408) 555-0204', 1),
  (5, 'Omar Ali', '(408) 555-0205', 1),
  (6, 'Sara Kim', '(408) 555-0206', 0),
  (7, 'Leo Wang', '(408) 555-0207', 1),
  (8, 'Maya Chen', '(408) 555-0208', 1);

-- Deliveries (one per order; delivery 9 is a new assignment checked by
--  trg_delivery_before_insert)
INSERT INTO DELIVERY (delivery_id, order_id, rider_id, employee_id, assigned_time, delivery_status) VALUES
  (1, 1, 1, 2, '2026-10-22 12:25:00', 'Delivered'),
  (2, 2, 4, 2, '2026-10-25 18:45:00', 'Delivered'),
  (3, 3, 5, 3, '2026-10-28 19:15:00', 'Delivered'),
  (4, 4, 1, 3, '2026-11-01 12:00:00', 'Delivered'),
  (5, 5, 7, 2, '2026-11-02 12:20:00', 'Delivered'),
  (6, 6, 4, 4, '2026-11-05 19:35:00', 'Delivered'),
  (7, 9, 8, 2, '2026-11-10 18:55:00', 'Delivered'),
  (8, 11, 2, 3, '2026-11-18 12:15:00', 'On the Way'),
  (9, 12, 3, 4, '2026-11-18 12:35:00', 'Rider Assigned');

-- =====================================================================
-- Part B. Other DML statements that exercise the procedure and triggers
-- =====================================================================

-- B1. Customer henry_m (id 8) places an order from his cart with coupon
--     WELCOME5 (id 1), using the stored procedure. In one transaction it
--     creates a new 'Pending Payment' order, copies the 2 cart lines into
--     ORDER_ITEM, marks the coupon as used, and clears his cart.
CALL sp_place_order(8, 9, 1, @new_order_id);
SELECT @new_order_id AS new_order_id;

-- B2. Henry cancels the new order before paying.
--     trg_orders_after_update inserts the row into CANCELLED_ORDER.
SET @cancel_reason = 'Customer cancelled before payment';
UPDATE ORDERS SET order_status = 'Cancelled' WHERE order_id = @new_order_id;
SET @cancel_reason = NULL;

-- B3. Rider Lucy Park delivers order 11.
--     trg_delivery_after_update sets the order to 'Completed' and Lucy back
--     to Available; trg_orders_after_update then inserts the row into
--     COMPLETED_ORDER.
UPDATE DELIVERY SET delivery_status = 'Delivered' WHERE order_id = 11;

-- B4. Customer bob_chen (id 2) removes Spring Rolls from his cart.
DELETE FROM CART_ITEM WHERE cart_item_id = 8;

-- B5. The restaurant raises the price of Mango Pudding. Existing cart lines
--     and past orders keep their stored prices.
UPDATE DISH SET price = 10.00 WHERE dish_id = 9;
