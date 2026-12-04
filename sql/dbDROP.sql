-- =====================================================================
-- CS 5200 Phase 4 - Step 12: Drop Script (dbDROP.sql)
-- Project : Sky Takeout Restaurant Ordering and Management System
-- Group   : Project Group 1
--
-- Drops every object created by dbDDL.sql so the database can be rebuilt
-- from a clean state (dbDDL.sql -> dbDML.sql). Every statement uses
-- IF EXISTS, so the script can be run safely more than once.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS sky_takeout_p4;
USE sky_takeout_p4;

-- 1. Views
DROP VIEW IF EXISTS v_active_deliveries;
DROP VIEW IF EXISTS v_available_menu;

-- 2. Triggers
DROP TRIGGER IF EXISTS trg_delivery_after_update;
DROP TRIGGER IF EXISTS trg_delivery_after_insert;
DROP TRIGGER IF EXISTS trg_delivery_before_insert;
DROP TRIGGER IF EXISTS trg_orders_after_update;
DROP TRIGGER IF EXISTS trg_orders_before_update;

-- 3. Procedure and function
DROP PROCEDURE IF EXISTS sp_place_order;
DROP FUNCTION IF EXISTS fn_cart_subtotal;

-- 4. Tables, children before parents (foreign-key order).
--    Dropping a table also drops its indexes and constraints:
--    idx_orders_status_time, idx_orders_customer_time, idx_dish_category_status,
--    idx_setmeal_category_status, idx_order_item_name, idx_delivery_status.
DROP TABLE IF EXISTS DELIVERY;
DROP TABLE IF EXISTS RIDER;
DROP TABLE IF EXISTS CUSTOMER_COUPON;
DROP TABLE IF EXISTS ORDER_ITEM;
DROP TABLE IF EXISTS CANCELLED_ORDER;
DROP TABLE IF EXISTS COMPLETED_ORDER;
DROP TABLE IF EXISTS ORDERS;
DROP TABLE IF EXISTS COUPON;
DROP TABLE IF EXISTS CART_ITEM;
DROP TABLE IF EXISTS ADDRESS;
DROP TABLE IF EXISTS CUSTOMER;
DROP TABLE IF EXISTS SETMEAL_DISH;
DROP TABLE IF EXISTS SET_MEAL;
DROP TABLE IF EXISTS DISH;
DROP TABLE IF EXISTS CATEGORY;
DROP TABLE IF EXISTS SHOP;
DROP TABLE IF EXISTS EMPLOYEE;

-- 5. Finally, remove the (now empty) database itself.
DROP DATABASE IF EXISTS sky_takeout_p4;
