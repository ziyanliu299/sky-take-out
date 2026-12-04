-- =====================================================================
-- CS 5200 Phase 4 - Step 10: DDL Script (dbDDL.sql)
-- Project : Sky Takeout Restaurant Ordering and Management System
-- Group   : Project Group 1
-- DBMS    : MySQL 8.0+
--
-- Creates the full schema mapped from the Step 6 relations:
--   17 tables, indexes, 2 views, 1 function, 1 procedure, 5 triggers.
-- Status values follow the Phase 3 relational algebra
-- (e.g., order_status = 'Completed', payment_status = 'Paid').
--
-- Run order: dbDDL.sql -> dbDML.sql -> dbSQL.sql   (clean up: dbDROP.sql)
-- =====================================================================

CREATE DATABASE IF NOT EXISTS sky_takeout_p4
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE sky_takeout_p4;

-- ---------------------------------------------------------------------
-- 1. Employees and shop
-- ---------------------------------------------------------------------
CREATE TABLE EMPLOYEE (
  employee_id   INT          NOT NULL AUTO_INCREMENT,
  username      VARCHAR(32)  NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  name          VARCHAR(50)  NOT NULL,
  status        TINYINT      NOT NULL DEFAULT 1,          -- 1 active, 0 disabled
  CONSTRAINT pk_employee PRIMARY KEY (employee_id),
  CONSTRAINT uq_employee_username UNIQUE (username),
  CONSTRAINT chk_employee_status CHECK (status IN (0, 1))
);

-- Single-row table: the shop's open/closed status and current delivery fee
CREATE TABLE SHOP (
  shop_id      TINYINT       NOT NULL,
  is_open      TINYINT       NOT NULL DEFAULT 0,          -- 1 open, 0 closed
  delivery_fee DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  CONSTRAINT pk_shop PRIMARY KEY (shop_id),
  CONSTRAINT chk_shop_single_row CHECK (shop_id = 1),
  CONSTRAINT chk_shop_is_open CHECK (is_open IN (0, 1)),
  CONSTRAINT chk_shop_delivery_fee CHECK (delivery_fee >= 0)
);

-- ---------------------------------------------------------------------
-- 2. Menu
-- ---------------------------------------------------------------------
CREATE TABLE CATEGORY (
  category_id   INT         NOT NULL AUTO_INCREMENT,
  category_name VARCHAR(32) NOT NULL,
  category_type TINYINT     NOT NULL,                     -- 1 dishes, 2 set meals
  CONSTRAINT pk_category PRIMARY KEY (category_id),
  CONSTRAINT uq_category_name_type UNIQUE (category_name, category_type),
  CONSTRAINT chk_category_type CHECK (category_type IN (1, 2))
);

CREATE TABLE DISH (
  dish_id     INT           NOT NULL AUTO_INCREMENT,
  dish_name   VARCHAR(64)   NOT NULL,
  price       DECIMAL(10,2) NOT NULL,
  image_url   VARCHAR(255),
  status      TINYINT       NOT NULL DEFAULT 1,           -- 1 available, 0 unavailable
  category_id INT           NOT NULL,
  CONSTRAINT pk_dish PRIMARY KEY (dish_id),
  CONSTRAINT uq_dish_name UNIQUE (dish_name),
  CONSTRAINT chk_dish_price CHECK (price > 0),
  CONSTRAINT chk_dish_status CHECK (status IN (0, 1)),
  CONSTRAINT fk_dish_category FOREIGN KEY (category_id)
    REFERENCES CATEGORY (category_id) ON DELETE RESTRICT
);

CREATE TABLE SET_MEAL (
  setmeal_id   INT           NOT NULL AUTO_INCREMENT,
  setmeal_name VARCHAR(64)   NOT NULL,
  price        DECIMAL(10,2) NOT NULL,
  image_url    VARCHAR(255),
  status       TINYINT       NOT NULL DEFAULT 1,          -- 1 available, 0 unavailable
  category_id  INT           NOT NULL,
  CONSTRAINT pk_set_meal PRIMARY KEY (setmeal_id),
  CONSTRAINT uq_setmeal_name UNIQUE (setmeal_name),
  CONSTRAINT chk_setmeal_price CHECK (price > 0),
  CONSTRAINT chk_setmeal_status CHECK (status IN (0, 1)),
  CONSTRAINT fk_setmeal_category FOREIGN KEY (category_id)
    REFERENCES CATEGORY (category_id) ON DELETE RESTRICT
);

-- M:N relationship CONTAINS between SET_MEAL and DISH
CREATE TABLE SETMEAL_DISH (
  setmeal_id INT NOT NULL,
  dish_id    INT NOT NULL,
  quantity   INT NOT NULL DEFAULT 1,
  CONSTRAINT pk_setmeal_dish PRIMARY KEY (setmeal_id, dish_id),
  CONSTRAINT chk_setmeal_dish_quantity CHECK (quantity >= 1),
  CONSTRAINT fk_smd_setmeal FOREIGN KEY (setmeal_id)
    REFERENCES SET_MEAL (setmeal_id) ON DELETE CASCADE,
  CONSTRAINT fk_smd_dish FOREIGN KEY (dish_id)
    REFERENCES DISH (dish_id) ON DELETE RESTRICT        -- a dish used by a set meal cannot be deleted
);

-- ---------------------------------------------------------------------
-- 3. Customers, addresses, and cart
-- ---------------------------------------------------------------------
CREATE TABLE CUSTOMER (
  customer_id   INT          NOT NULL AUTO_INCREMENT,
  username      VARCHAR(32)  NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  CONSTRAINT pk_customer PRIMARY KEY (customer_id),
  CONSTRAINT uq_customer_username UNIQUE (username)
);

CREATE TABLE ADDRESS (
  address_id      INT          NOT NULL AUTO_INCREMENT,
  customer_id     INT          NOT NULL,
  recipient_name  VARCHAR(50)  NOT NULL,
  recipient_phone VARCHAR(20)  NOT NULL,
  address_detail  VARCHAR(255) NOT NULL,
  is_default      TINYINT      NOT NULL DEFAULT 0,
  CONSTRAINT pk_address PRIMARY KEY (address_id),
  CONSTRAINT chk_address_is_default CHECK (is_default IN (0, 1)),
  CONSTRAINT fk_address_customer FOREIGN KEY (customer_id)
    REFERENCES CUSTOMER (customer_id) ON DELETE CASCADE
);

-- Each cart line refers to exactly one dish or one set meal.
-- (MySQL does not allow referential actions on columns used in CHECK
--  constraints, so dish_id and setmeal_id use the default RESTRICT.)
CREATE TABLE CART_ITEM (
  cart_item_id INT           NOT NULL AUTO_INCREMENT,
  customer_id  INT           NOT NULL,
  dish_id      INT,
  setmeal_id   INT,
  quantity     INT           NOT NULL DEFAULT 1,
  unit_price   DECIMAL(10,2) NOT NULL,                    -- frozen when the item is added
  CONSTRAINT pk_cart_item PRIMARY KEY (cart_item_id),
  CONSTRAINT uq_cart_customer_dish UNIQUE (customer_id, dish_id),
  CONSTRAINT uq_cart_customer_setmeal UNIQUE (customer_id, setmeal_id),
  CONSTRAINT chk_cart_one_item CHECK ((dish_id IS NULL) <> (setmeal_id IS NULL)),
  CONSTRAINT chk_cart_quantity CHECK (quantity >= 1),
  CONSTRAINT chk_cart_unit_price CHECK (unit_price > 0),
  CONSTRAINT fk_cart_customer FOREIGN KEY (customer_id)
    REFERENCES CUSTOMER (customer_id) ON DELETE CASCADE,
  CONSTRAINT fk_cart_dish FOREIGN KEY (dish_id) REFERENCES DISH (dish_id),
  CONSTRAINT fk_cart_setmeal FOREIGN KEY (setmeal_id) REFERENCES SET_MEAL (setmeal_id)
);

-- ---------------------------------------------------------------------
-- 4. Coupons
-- ---------------------------------------------------------------------
CREATE TABLE COUPON (
  coupon_id       INT           NOT NULL AUTO_INCREMENT,
  coupon_code     VARCHAR(32)   NOT NULL,
  discount_amount DECIMAL(10,2) NOT NULL,                 -- fixed-amount discount
  min_spend       DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  start_date      DATE          NOT NULL,
  end_date        DATE          NOT NULL,
  CONSTRAINT pk_coupon PRIMARY KEY (coupon_id),
  CONSTRAINT uq_coupon_code UNIQUE (coupon_code),
  CONSTRAINT chk_coupon_discount CHECK (discount_amount > 0),
  CONSTRAINT chk_coupon_min_spend CHECK (min_spend >= 0),
  CONSTRAINT chk_coupon_dates CHECK (end_date >= start_date)
);

-- ---------------------------------------------------------------------
-- 5. Orders (superclass ORDERS with subclasses COMPLETED_ORDER and
--    CANCELLED_ORDER; ORDER is a reserved word, so the table is ORDERS)
-- ---------------------------------------------------------------------
CREATE TABLE ORDERS (
  order_id          INT           NOT NULL AUTO_INCREMENT,
  order_number      VARCHAR(32)   NOT NULL,
  customer_id       INT           NOT NULL,
  order_time        DATETIME      NOT NULL,
  order_status      ENUM('Pending Payment', 'Awaiting Acceptance', 'Accepted',
                         'Out for Delivery', 'Completed', 'Cancelled')
                                  NOT NULL DEFAULT 'Pending Payment',
  payment_status    ENUM('Unpaid', 'Paid') NOT NULL DEFAULT 'Unpaid',
  payment_time      DATETIME,
  original_amount   DECIMAL(10,2) NOT NULL,
  discount_amount   DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  delivery_fee      DECIMAL(10,2) NOT NULL DEFAULT 0.00,  -- snapshot of SHOP.delivery_fee
  total_amount      DECIMAL(10,2) NOT NULL,
  recipient_name    VARCHAR(50)   NOT NULL,               -- snapshot of the address
  recipient_phone   VARCHAR(20)   NOT NULL,
  recipient_address VARCHAR(255)  NOT NULL,
  CONSTRAINT pk_orders PRIMARY KEY (order_id),
  CONSTRAINT uq_orders_order_number UNIQUE (order_number),
  CONSTRAINT chk_orders_amounts CHECK (original_amount >= 0 AND discount_amount >= 0
                                       AND delivery_fee >= 0
                                       AND discount_amount <= original_amount),
  CONSTRAINT chk_orders_total CHECK (total_amount = original_amount - discount_amount + delivery_fee),
  CONSTRAINT chk_orders_payment CHECK ((payment_status = 'Paid' AND payment_time IS NOT NULL)
                                    OR (payment_status = 'Unpaid' AND payment_time IS NULL)),
  CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id)
    REFERENCES CUSTOMER (customer_id) ON DELETE RESTRICT
);

CREATE TABLE COMPLETED_ORDER (
  order_id        INT      NOT NULL,
  completion_time DATETIME NOT NULL,
  CONSTRAINT pk_completed_order PRIMARY KEY (order_id),
  CONSTRAINT fk_completed_order FOREIGN KEY (order_id)
    REFERENCES ORDERS (order_id) ON DELETE CASCADE
);

CREATE TABLE CANCELLED_ORDER (
  order_id            INT          NOT NULL,
  cancellation_reason VARCHAR(255) NOT NULL,
  CONSTRAINT pk_cancelled_order PRIMARY KEY (order_id),
  CONSTRAINT fk_cancelled_order FOREIGN KEY (order_id)
    REFERENCES ORDERS (order_id) ON DELETE CASCADE
);

-- Weak entity of ORDERS. Name, image, and price are snapshots; dish_id and
-- setmeal_id keep the link to the menu and become NULL if the item is deleted.
CREATE TABLE ORDER_ITEM (
  order_id   INT           NOT NULL,
  item_no    INT           NOT NULL,
  dish_id    INT,
  setmeal_id INT,
  item_name  VARCHAR(64)   NOT NULL,
  item_image VARCHAR(255),
  unit_price DECIMAL(10,2) NOT NULL,
  quantity   INT           NOT NULL,
  CONSTRAINT pk_order_item PRIMARY KEY (order_id, item_no),
  CONSTRAINT chk_order_item_no CHECK (item_no >= 1),
  CONSTRAINT chk_order_item_price CHECK (unit_price > 0),
  CONSTRAINT chk_order_item_quantity CHECK (quantity >= 1),
  CONSTRAINT fk_order_item_order FOREIGN KEY (order_id)
    REFERENCES ORDERS (order_id) ON DELETE CASCADE,
  CONSTRAINT fk_order_item_dish FOREIGN KEY (dish_id)
    REFERENCES DISH (dish_id) ON DELETE SET NULL,
  CONSTRAINT fk_order_item_setmeal FOREIGN KEY (setmeal_id)
    REFERENCES SET_MEAL (setmeal_id) ON DELETE SET NULL
);

-- Weak entity between CUSTOMER and COUPON; order_id is the USED_ON relationship
CREATE TABLE CUSTOMER_COUPON (
  customer_id  INT                     NOT NULL,
  coupon_id    INT                     NOT NULL,
  status       ENUM('Unused', 'Used')  NOT NULL DEFAULT 'Unused',
  claimed_time DATETIME                NOT NULL,
  used_time    DATETIME,
  order_id     INT,
  CONSTRAINT pk_customer_coupon PRIMARY KEY (customer_id, coupon_id),
  CONSTRAINT uq_customer_coupon_order UNIQUE (order_id),  -- at most one coupon per order
  CONSTRAINT chk_customer_coupon_usage CHECK (
       (status = 'Unused' AND used_time IS NULL AND order_id IS NULL)
    OR (status = 'Used' AND used_time IS NOT NULL AND order_id IS NOT NULL)),
  CONSTRAINT fk_cc_customer FOREIGN KEY (customer_id)
    REFERENCES CUSTOMER (customer_id) ON DELETE CASCADE,
  CONSTRAINT fk_cc_coupon FOREIGN KEY (coupon_id) REFERENCES COUPON (coupon_id),
  CONSTRAINT fk_cc_order FOREIGN KEY (order_id) REFERENCES ORDERS (order_id)
);

-- ---------------------------------------------------------------------
-- 6. Delivery
-- ---------------------------------------------------------------------
CREATE TABLE RIDER (
  rider_id     INT         NOT NULL AUTO_INCREMENT,
  rider_name   VARCHAR(50) NOT NULL,
  rider_phone  VARCHAR(20) NOT NULL,
  rider_status TINYINT     NOT NULL DEFAULT 1,            -- 0 disabled, 1 available, 2 busy
  CONSTRAINT pk_rider PRIMARY KEY (rider_id),
  CONSTRAINT uq_rider_phone UNIQUE (rider_phone),
  CONSTRAINT chk_rider_status CHECK (rider_status IN (0, 1, 2))
);

CREATE TABLE DELIVERY (
  delivery_id     INT      NOT NULL AUTO_INCREMENT,
  order_id        INT      NOT NULL,
  rider_id        INT      NOT NULL,
  employee_id     INT      NOT NULL,                      -- the employee who assigned the rider
  assigned_time   DATETIME NOT NULL,
  delivery_status ENUM('Rider Assigned', 'On the Way', 'Delivered')
                           NOT NULL DEFAULT 'Rider Assigned',
  CONSTRAINT pk_delivery PRIMARY KEY (delivery_id),
  CONSTRAINT uq_delivery_order UNIQUE (order_id),          -- at most one delivery per order
  CONSTRAINT fk_delivery_order FOREIGN KEY (order_id) REFERENCES ORDERS (order_id),
  CONSTRAINT fk_delivery_rider FOREIGN KEY (rider_id) REFERENCES RIDER (rider_id),
  CONSTRAINT fk_delivery_employee FOREIGN KEY (employee_id) REFERENCES EMPLOYEE (employee_id)
);

-- ---------------------------------------------------------------------
-- 7. Indexes for frequent searches and reports
--    (primary keys, UNIQUE constraints, and foreign keys are indexed
--     automatically by InnoDB)
-- ---------------------------------------------------------------------
CREATE INDEX idx_orders_status_time   ON ORDERS (order_status, order_time);   -- sales reports, order queues
CREATE INDEX idx_orders_customer_time ON ORDERS (customer_id, order_time);    -- order history
CREATE INDEX idx_dish_category_status ON DISH (category_id, status);          -- menu browsing
CREATE INDEX idx_setmeal_category_status ON SET_MEAL (category_id, status);
CREATE INDEX idx_order_item_name      ON ORDER_ITEM (item_name);              -- best-selling items
CREATE INDEX idx_delivery_status      ON DELIVERY (delivery_status);          -- active deliveries

-- ---------------------------------------------------------------------
-- 8. Views
-- ---------------------------------------------------------------------
-- All menu items currently visible to customers
CREATE VIEW v_available_menu AS
  SELECT 'Dish' AS item_type, d.dish_id AS item_id, d.dish_name AS item_name,
         d.price, d.image_url, c.category_name
  FROM DISH d
  JOIN CATEGORY c ON c.category_id = d.category_id
  WHERE d.status = 1
  UNION ALL
  SELECT 'Set Meal', s.setmeal_id, s.setmeal_name, s.price, s.image_url, c.category_name
  FROM SET_MEAL s
  JOIN CATEGORY c ON c.category_id = s.category_id
  WHERE s.status = 1;

-- Deliveries in progress, with order and rider details (Phase 3 RA Query 14)
CREATE VIEW v_active_deliveries AS
  SELECT d.delivery_id, o.order_id, o.order_number, o.order_status,
         r.rider_name, r.rider_phone, d.delivery_status, d.assigned_time,
         o.recipient_address
  FROM DELIVERY d
  JOIN ORDERS o ON o.order_id = d.order_id
  JOIN RIDER r  ON r.rider_id = d.rider_id
  WHERE d.delivery_status IN ('Rider Assigned', 'On the Way');

-- ---------------------------------------------------------------------
-- 9. Function and procedure
-- ---------------------------------------------------------------------
DELIMITER $$

-- Current cart subtotal of a customer (0.00 for an empty cart)
CREATE FUNCTION fn_cart_subtotal(p_customer_id INT)
RETURNS DECIMAL(10,2)
READS SQL DATA
BEGIN
  DECLARE v_subtotal DECIMAL(10,2);
  SELECT COALESCE(SUM(quantity * unit_price), 0.00)
    INTO v_subtotal
    FROM CART_ITEM
   WHERE customer_id = p_customer_id;
  RETURN v_subtotal;
END$$

-- Places an order from the customer's cart as ONE atomic transaction:
-- create the order, copy the cart lines into ORDER_ITEM (with snapshots),
-- apply and consume the coupon, and clear the cart. Any error rolls back.
CREATE PROCEDURE sp_place_order(
  IN  p_customer_id INT,
  IN  p_address_id  INT,
  IN  p_coupon_id   INT,        -- NULL when no coupon is used
  OUT p_order_id    INT
)
BEGIN
  DECLARE v_is_open   TINYINT;
  DECLARE v_fee       DECIMAL(10,2);
  DECLARE v_subtotal  DECIMAL(10,2);
  DECLARE v_discount  DECIMAL(10,2) DEFAULT 0.00;
  DECLARE v_min_spend DECIMAL(10,2);
  DECLARE v_name      VARCHAR(50);
  DECLARE v_phone     VARCHAR(20);
  DECLARE v_address   VARCHAR(255);

  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    RESIGNAL;
  END;

  START TRANSACTION;

  SELECT is_open, delivery_fee INTO v_is_open, v_fee FROM SHOP WHERE shop_id = 1;
  IF v_is_open IS NULL OR v_is_open = 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'The shop is closed.';
  END IF;

  SET v_subtotal = fn_cart_subtotal(p_customer_id);
  IF v_subtotal = 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'The cart is empty.';
  END IF;

  SELECT recipient_name, recipient_phone, address_detail
    INTO v_name, v_phone, v_address
    FROM ADDRESS
   WHERE address_id = p_address_id AND customer_id = p_customer_id;
  IF v_name IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Invalid delivery address.';
  END IF;

  IF p_coupon_id IS NOT NULL THEN
    SELECT c.discount_amount, c.min_spend
      FROM CUSTOMER_COUPON cc
      JOIN COUPON c ON c.coupon_id = cc.coupon_id
     WHERE cc.customer_id = p_customer_id
       AND cc.coupon_id = p_coupon_id
       AND cc.status = 'Unused'
       AND CURDATE() BETWEEN c.start_date AND c.end_date
       FOR UPDATE
      INTO v_discount, v_min_spend;               -- locks the coupon row
    IF v_min_spend IS NULL THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'The coupon is not valid for this customer.';
    END IF;
    IF v_subtotal < v_min_spend THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'The order does not meet the coupon minimum spend.';
    END IF;
    SET v_discount = LEAST(v_discount, v_subtotal);
  END IF;

  INSERT INTO ORDERS (order_number, customer_id, order_time, order_status, payment_status,
                      payment_time, original_amount, discount_amount, delivery_fee,
                      total_amount, recipient_name, recipient_phone, recipient_address)
  VALUES (CONCAT('SO', DATE_FORMAT(NOW(), '%Y%m%d%H%i%s'), LPAD(p_customer_id, 4, '0')),
          p_customer_id, NOW(), 'Pending Payment', 'Unpaid', NULL,
          v_subtotal, v_discount, v_fee, v_subtotal - v_discount + v_fee,
          v_name, v_phone, v_address);
  SET p_order_id = LAST_INSERT_ID();

  INSERT INTO ORDER_ITEM (order_id, item_no, dish_id, setmeal_id, item_name,
                          item_image, unit_price, quantity)
  SELECT p_order_id,
         ROW_NUMBER() OVER (ORDER BY ci.cart_item_id),
         ci.dish_id, ci.setmeal_id,
         COALESCE(d.dish_name, s.setmeal_name),
         COALESCE(d.image_url, s.image_url),
         ci.unit_price, ci.quantity
    FROM CART_ITEM ci
    LEFT JOIN DISH d     ON d.dish_id = ci.dish_id
    LEFT JOIN SET_MEAL s ON s.setmeal_id = ci.setmeal_id
   WHERE ci.customer_id = p_customer_id;

  IF p_coupon_id IS NOT NULL THEN
    UPDATE CUSTOMER_COUPON
       SET status = 'Used', used_time = NOW(), order_id = p_order_id
     WHERE customer_id = p_customer_id AND coupon_id = p_coupon_id;
  END IF;

  DELETE FROM CART_ITEM WHERE customer_id = p_customer_id;

  COMMIT;
END$$

-- ---------------------------------------------------------------------
-- 10. Triggers
-- ---------------------------------------------------------------------
-- Completed and Cancelled are final states and cannot be changed.
CREATE TRIGGER trg_orders_before_update
BEFORE UPDATE ON ORDERS
FOR EACH ROW
BEGIN
  IF OLD.order_status IN ('Completed', 'Cancelled')
     AND NEW.order_status <> OLD.order_status THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'A completed or cancelled order cannot change status.';
  END IF;
END$$

-- Keeps the subclass tables in sync with the order status (disjoint specialization).
-- A cancellation reason can be passed in the session variable @cancel_reason.
CREATE TRIGGER trg_orders_after_update
AFTER UPDATE ON ORDERS
FOR EACH ROW
BEGIN
  IF NEW.order_status <> OLD.order_status THEN
    IF NEW.order_status = 'Completed' THEN
      INSERT INTO COMPLETED_ORDER (order_id, completion_time)
      VALUES (NEW.order_id, NOW())
      ON DUPLICATE KEY UPDATE completion_time = completion_time;
    ELSEIF NEW.order_status = 'Cancelled' THEN
      INSERT INTO CANCELLED_ORDER (order_id, cancellation_reason)
      VALUES (NEW.order_id, COALESCE(@cancel_reason, 'Cancelled'))
      ON DUPLICATE KEY UPDATE cancellation_reason = cancellation_reason;
    END IF;
  END IF;
END$$

-- A new assignment needs an Available rider and an Accepted order.
CREATE TRIGGER trg_delivery_before_insert
BEFORE INSERT ON DELIVERY
FOR EACH ROW
BEGIN
  IF NEW.delivery_status = 'Rider Assigned' THEN
    IF (SELECT rider_status FROM RIDER WHERE rider_id = NEW.rider_id) <> 1 THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'The rider is not available.';
    END IF;
    IF (SELECT order_status FROM ORDERS WHERE order_id = NEW.order_id) <> 'Accepted' THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Only accepted orders can be assigned a rider.';
    END IF;
  END IF;
END$$

-- A rider with a delivery in progress becomes Busy.
CREATE TRIGGER trg_delivery_after_insert
AFTER INSERT ON DELIVERY
FOR EACH ROW
BEGIN
  IF NEW.delivery_status <> 'Delivered' THEN
    UPDATE RIDER SET rider_status = 2 WHERE rider_id = NEW.rider_id;
  END IF;
END$$

-- Keeps the order status and rider status in step with the delivery status.
CREATE TRIGGER trg_delivery_after_update
AFTER UPDATE ON DELIVERY
FOR EACH ROW
BEGIN
  IF NEW.delivery_status <> OLD.delivery_status THEN
    IF NEW.delivery_status = 'On the Way' THEN
      UPDATE ORDERS SET order_status = 'Out for Delivery' WHERE order_id = NEW.order_id;
    ELSEIF NEW.delivery_status = 'Delivered' THEN
      UPDATE ORDERS SET order_status = 'Completed' WHERE order_id = NEW.order_id;
      UPDATE RIDER  SET rider_status = 1 WHERE rider_id = NEW.rider_id;
    END IF;
  END IF;
END$$

DELIMITER ;
