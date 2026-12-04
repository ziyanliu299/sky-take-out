-- =====================================================================
-- CS 5200 Phase 4 - Step 13: SQL Queries (dbSQL.sql)
-- Project : Sky Takeout Restaurant Ordering and Management System
-- Group   : Project Group 1
--
-- SQL versions of the Phase 3 (Step 7) relational algebra queries.
-- Each query has its English version in a comment, followed by the SQL and
-- the expected output. The expected output assumes the database was built
-- with dbDDL.sql followed by dbDML.sql (including Part B).
--
-- Requirement coverage:
--   * Joins of more than 2 relations : Queries 5, 6, 10, 14
--   * GROUP BY + HAVING + ORDER BY   : Queries 4 and 18
--   * Subqueries                     : Query 6 (inline view), Query 13a (nested NOT EXISTS)
-- =====================================================================

USE sky_takeout_p4;

-- The relational algebra uses NOW() and a reporting period [T_start, T_end).
-- They are fixed here so that the expected output is reproducible.
-- In the application, @now would simply be NOW().
SET @now          = CAST('2026-11-20 12:00:00' AS DATETIME);
SET @period_start = CAST('2026-11-01 00:00:00' AS DATETIME);
SET @period_end   = CAST('2026-11-21 00:00:00' AS DATETIME);


/* ---------------------------------------------------------------------
   Query 4 (Phase 3 RA Query 4): What are the most frequently ordered menu items
   in the past 30 days? Only completed orders are counted, and only items sold
   at least twice are listed.
   Features: Join (2 relations), aggregate with GROUP BY, HAVING, and ORDER BY
   --------------------------------------------------------------------- */
SELECT oi.item_name,
       SUM(oi.quantity)           AS total_sold,
       COUNT(DISTINCT o.order_id) AS order_count
FROM ORDERS o
JOIN ORDER_ITEM oi ON oi.order_id = o.order_id
WHERE o.order_status = 'Completed'
  AND o.order_time >= DATE_SUB(@now, INTERVAL 30 DAY)
GROUP BY oi.item_name
HAVING SUM(oi.quantity) >= 2
ORDER BY total_sold DESC, oi.item_name;
/* Expected output:
   +-------------------+------------+-------------+
   | item_name         | total_sold | order_count |
   +-------------------+------------+-------------+
   | Kung Pao Chicken  |          4 |           3 |
   | Shrimp Fried Rice |          4 |           3 |
   | Cola              |          2 |           1 |
   | Mango Pudding     |          2 |           2 |
   +-------------------+------------+-------------+
   4 rows in set
*/

/* ---------------------------------------------------------------------
   Query 5 (Phase 3 RA Query 5): What previously ordered menu items are currently
   available for customer alice_w (customer_id = 1) to order again?
   Items are shown with their current menu price.
   Features: Join (3 relations: ORDERS, ORDER_ITEM, DISH / SET_MEAL), UNION
   --------------------------------------------------------------------- */
SELECT 'Dish' AS item_type, d.dish_id AS item_id, d.dish_name AS item_name, d.price
FROM ORDERS o
JOIN ORDER_ITEM oi ON oi.order_id = o.order_id
JOIN DISH d        ON d.dish_id = oi.dish_id
WHERE o.customer_id = 1 AND d.status = 1
UNION
SELECT 'Set Meal', s.setmeal_id, s.setmeal_name, s.price
FROM ORDERS o
JOIN ORDER_ITEM oi ON oi.order_id = o.order_id
JOIN SET_MEAL s    ON s.setmeal_id = oi.setmeal_id
WHERE o.customer_id = 1 AND s.status = 1
ORDER BY item_type, item_name;
/* Expected output:
   +-----------+---------+-------------------+-------+
   | item_type | item_id | item_name         | price |
   +-----------+---------+-------------------+-------+
   | Dish      |       1 | Kung Pao Chicken  | 28.00 |
   | Dish      |       9 | Mango Pudding     | 10.00 |
   | Dish      |       5 | Shrimp Fried Rice | 24.00 |
   | Dish      |       6 | Spicy Noodle Soup | 22.00 |
   | Dish      |       7 | Spring Rolls      | 12.00 |
   | Set Meal  |       4 | Noodle Lunch Set  | 26.00 |
   +-----------+---------+-------------------+-------+
   6 rows in set
*/

/* ---------------------------------------------------------------------
   Query 6 (Phase 3 RA Query 6): Which coupons has customer carol_li
   (customer_id = 3) claimed that are unused, currently valid, and whose
   minimum spend is met by her current cart subtotal?
   Features: Join, subquery (inline view that computes the cart subtotal)
   --------------------------------------------------------------------- */
SELECT c.coupon_id, c.coupon_code, c.discount_amount, c.min_spend, cart.subtotal
FROM CUSTOMER_COUPON cc
JOIN COUPON c ON c.coupon_id = cc.coupon_id
CROSS JOIN (SELECT COALESCE(SUM(ci.quantity * ci.unit_price), 0) AS subtotal
            FROM CART_ITEM ci
            WHERE ci.customer_id = 3) AS cart
WHERE cc.customer_id = 3
  AND cc.status = 'Unused'
  AND c.start_date <= DATE(@now)
  AND c.end_date   >= DATE(@now)
  AND cart.subtotal >= c.min_spend
ORDER BY c.discount_amount DESC;
/* Expected output:
   +-----------+-------------+-----------------+-----------+----------+
   | coupon_id | coupon_code | discount_amount | min_spend | subtotal |
   +-----------+-------------+-----------------+-----------+----------+
   |         8 | VIP12       |           12.00 |     50.00 |    73.00 |
   |         2 | SAVE10      |           10.00 |     60.00 |    73.00 |
   |         3 | FALL8       |            8.00 |     40.00 |    73.00 |
   +-----------+-------------+-----------------+-----------+----------+
   3 rows in set
*/

/* ---------------------------------------------------------------------
   Query 10 (Phase 3 RA Query 10): What is the current delivery status and the
   assigned rider of order 12, placed by customer frank_h (customer_id = 6)?
   Features: Join (3 relations: ORDERS, DELIVERY, RIDER)
   --------------------------------------------------------------------- */
SELECT o.order_number, o.order_status, d.delivery_status,
       r.rider_name, r.rider_phone, d.assigned_time
FROM ORDERS o
JOIN DELIVERY d ON d.order_id = o.order_id
JOIN RIDER r    ON r.rider_id = d.rider_id
WHERE o.customer_id = 6 AND o.order_id = 12;
/* Expected output:
   +----------------------+--------------+-----------------+------------+----------------+---------------------+
   | order_number         | order_status | delivery_status | rider_name | rider_phone    | assigned_time       |
   +----------------------+--------------+-----------------+------------+----------------+---------------------+
   | SO202611181220000006 | Accepted     | Rider Assigned  | Kevin Diaz | (408) 555-0203 | 2026-11-18 12:35:00 |
   +----------------------+--------------+-----------------+------------+----------------+---------------------+
   1 row in set
*/

/* ---------------------------------------------------------------------
   Query 13a (Phase 3 RA Query 13, part 1): Which accepted orders are still
   waiting for a rider to be assigned?
   Features: Nested subquery (NOT EXISTS), which implements the set difference in the RA
   --------------------------------------------------------------------- */
SELECT o.order_id, o.order_number, o.order_time, o.recipient_address
FROM ORDERS o
WHERE o.order_status = 'Accepted'
  AND NOT EXISTS (SELECT 1
                  FROM DELIVERY d
                  WHERE d.order_id = o.order_id)
ORDER BY o.order_time;
/* Expected output:
   +----------+----------------------+---------------------+------------------------------------------------+
   | order_id | order_number         | order_time          | recipient_address                              |
   +----------+----------------------+---------------------+------------------------------------------------+
   |       13 | SO202611181235000001 | 2026-11-18 12:35:00 | 2001 Gateway Pl, Suite 300, San Jose, CA 95110 |
   +----------+----------------------+---------------------+------------------------------------------------+
   1 row in set
*/

/* ---------------------------------------------------------------------
   Query 13b (Phase 3 RA Query 13, part 2): Which riders are available to be
   assigned?
   Features: Selection and projection
   --------------------------------------------------------------------- */
SELECT rider_id, rider_name, rider_phone
FROM RIDER
WHERE rider_status = 1
ORDER BY rider_id;
/* Expected output:
   +----------+------------+----------------+
   | rider_id | rider_name | rider_phone    |
   +----------+------------+----------------+
   |        1 | Tom Baker  | (408) 555-0201 |
   |        2 | Lucy Park  | (408) 555-0202 |
   |        4 | Nina Patel | (408) 555-0204 |
   |        5 | Omar Ali   | (408) 555-0205 |
   |        7 | Leo Wang   | (408) 555-0207 |
   |        8 | Maya Chen  | (408) 555-0208 |
   +----------+------------+----------------+
   6 rows in set
*/

/* ---------------------------------------------------------------------
   Query 14 (Phase 3 RA Query 14): What active deliveries are currently in
   progress, including the associated order, assigned rider, and delivery
   status?
   Features: Join (3 relations: DELIVERY, ORDERS, RIDER)
   --------------------------------------------------------------------- */
SELECT d.delivery_id, o.order_number, o.order_status, r.rider_name,
       r.rider_phone, d.delivery_status, o.recipient_address
FROM DELIVERY d
JOIN ORDERS o ON o.order_id = d.order_id
JOIN RIDER r  ON r.rider_id = d.rider_id
WHERE d.delivery_status IN ('Rider Assigned', 'On the Way')
ORDER BY d.assigned_time;
/* Expected output:
   +-------------+----------------------+--------------+------------+----------------+-----------------+-----------------------------------------+
   | delivery_id | order_number         | order_status | rider_name | rider_phone    | delivery_status | recipient_address                       |
   +-------------+----------------------+--------------+------------+----------------+-----------------+-----------------------------------------+
   |           9 | SO202611181220000006 | Accepted     | Kevin Diaz | (408) 555-0203 | Rider Assigned  | 75 E Santa Clara St, San Jose, CA 95113 |
   +-------------+----------------------+--------------+------------+----------------+-----------------+-----------------------------------------+
   1 row in set
*/

/* ---------------------------------------------------------------------
   Query 17 (Phase 3 RA Query 17): What are the total sales revenue and the
   number of completed orders during the reporting period
   [@period_start, @period_end)?
   Features: Aggregate query
   --------------------------------------------------------------------- */
SELECT COUNT(*)          AS completed_orders,
       SUM(total_amount) AS revenue
FROM ORDERS
WHERE order_status = 'Completed'
  AND order_time >= @period_start
  AND order_time <  @period_end;
/* Expected output:
   +------------------+---------+
   | completed_orders | revenue |
   +------------------+---------+
   |                5 |  334.00 |
   +------------------+---------+
   1 row in set
*/

/* ---------------------------------------------------------------------
   Query 18 (Phase 3 RA Query 18): What are the best-selling menu items during
   the reporting period? Items are ranked by sales amount, and only items with
   sales of at least 50.00 are listed.
   Features: Join, aggregate with GROUP BY, HAVING, and ORDER BY
   --------------------------------------------------------------------- */
SELECT oi.item_name,
       SUM(oi.quantity)                 AS total_sold,
       SUM(oi.unit_price * oi.quantity) AS sales_amount
FROM ORDERS o
JOIN ORDER_ITEM oi ON oi.order_id = o.order_id
WHERE o.order_status = 'Completed'
  AND o.order_time >= @period_start
  AND o.order_time <  @period_end
GROUP BY oi.item_name
HAVING SUM(oi.unit_price * oi.quantity) >= 50
ORDER BY sales_amount DESC;
/* Expected output:
   +-------------------+------------+--------------+
   | item_name         | total_sold | sales_amount |
   +-------------------+------------+--------------+
   | Kung Pao Chicken  |          3 |        84.00 |
   | Couple's Dinner   |          1 |        78.00 |
   | Shrimp Fried Rice |          3 |        72.00 |
   +-------------------+------------+--------------+
   3 rows in set
*/
