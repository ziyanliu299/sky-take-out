package com.sky.takeout.service;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The nine queries from dbSQL.sql (Step 13), which are the SQL versions of the
 * Phase 3 relational algebra. They are held here as a fixed catalogue rather
 * than accepted as free text: the application decides which statement runs and
 * every user-supplied value travels as a bound parameter, so the query console
 * cannot be used to run arbitrary SQL.
 *
 * Each parameter's default is the constant used in dbSQL.sql, so running a
 * query with the defaults reproduces the expected output recorded in the
 * Phase 4 submission.
 */
@Component
public class QueryCatalog {

    /** One bindable input of a query. */
    public record Param(String name, String label, String type, String defaultValue) {}

    /** A catalogued query: the English question, the SQL, and its inputs. */
    public record QueryDef(String id, String title, String question, String features,
                           String sql, List<Param> params) {}

    private static final String INT = "integer";
    private static final String DECIMAL = "decimal";
    private static final String DATETIME = "datetime";
    private static final String DATE = "date";

    private final List<QueryDef> queries = List.of(

            new QueryDef("Q4",
                    "Most frequently ordered items",
                    "What are the most frequently ordered menu items in the past 30 days? "
                            + "Only completed orders are counted, and only items sold at least "
                            + "twice are listed.",
                    "Join of 2 relations, aggregate with GROUP BY, HAVING and ORDER BY",
                    """
                    SELECT oi.item_name,
                           SUM(oi.quantity)           AS total_sold,
                           COUNT(DISTINCT o.order_id) AS order_count
                    FROM ORDERS o
                    JOIN ORDER_ITEM oi ON oi.order_id = o.order_id
                    WHERE o.order_status = 'Completed'
                      AND o.order_time >= DATE_SUB(?, INTERVAL ? DAY)
                      AND o.order_time <= ?
                    GROUP BY oi.item_name
                    HAVING SUM(oi.quantity) >= ?
                    ORDER BY total_sold DESC, oi.item_name""",
                    List.of(new Param("asOf", "Reference time", DATETIME, "2026-11-20 12:00:00"),
                            new Param("days", "Days to look back", INT, "30"),
                            new Param("asOf2", "Reference time (upper bound)", DATETIME, "2026-11-20 12:00:00"),
                            new Param("minSold", "Minimum quantity sold", INT, "2"))),

            new QueryDef("Q5",
                    "Reorderable items for a customer",
                    "What previously ordered menu items are currently available for this "
                            + "customer to order again? Items are shown with their current menu price.",
                    "Join of 3 relations (ORDERS, ORDER_ITEM, DISH / SET_MEAL), UNION",
                    """
                    SELECT 'Dish' AS item_type, d.dish_id AS item_id, d.dish_name AS item_name, d.price
                    FROM ORDERS o
                    JOIN ORDER_ITEM oi ON oi.order_id = o.order_id
                    JOIN DISH d        ON d.dish_id = oi.dish_id
                    WHERE o.customer_id = ? AND d.status = 1
                    UNION
                    SELECT 'Set Meal', s.setmeal_id, s.setmeal_name, s.price
                    FROM ORDERS o
                    JOIN ORDER_ITEM oi ON oi.order_id = o.order_id
                    JOIN SET_MEAL s    ON s.setmeal_id = oi.setmeal_id
                    WHERE o.customer_id = ? AND s.status = 1
                    ORDER BY item_type, item_name""",
                    List.of(new Param("customerId", "Customer id", INT, "1"),
                            new Param("customerId2", "Customer id (set meals)", INT, "1"))),

            new QueryDef("Q6",
                    "Usable coupons for the current cart",
                    "Which coupons has this customer claimed that are unused, currently valid, "
                            + "and whose minimum spend is met by the current cart subtotal?",
                    "Join, subquery (inline view that computes the cart subtotal)",
                    """
                    SELECT c.coupon_id, c.coupon_code, c.discount_amount, c.min_spend, cart.subtotal
                    FROM CUSTOMER_COUPON cc
                    JOIN COUPON c ON c.coupon_id = cc.coupon_id
                    CROSS JOIN (SELECT COALESCE(SUM(ci.quantity * ci.unit_price), 0) AS subtotal
                                FROM CART_ITEM ci
                                WHERE ci.customer_id = ?) AS cart
                    WHERE cc.customer_id = ?
                      AND cc.status = 'Unused'
                      AND c.start_date <= ?
                      AND c.end_date   >= ?
                      AND cart.subtotal >= c.min_spend
                    ORDER BY c.discount_amount DESC""",
                    List.of(new Param("customerId", "Customer id (cart)", INT, "3"),
                            new Param("customerId2", "Customer id (coupons)", INT, "3"),
                            new Param("onDate", "Valid on date", DATE, "2026-11-20"),
                            new Param("onDate2", "Valid on date (upper bound)", DATE, "2026-11-20"))),

            new QueryDef("Q10",
                    "Delivery status of one order",
                    "What is the current delivery status and the assigned rider of this "
                            + "customer's order?",
                    "Join of 3 relations (ORDERS, DELIVERY, RIDER)",
                    """
                    SELECT o.order_number, o.order_status, d.delivery_status,
                           r.rider_name, r.rider_phone, d.assigned_time
                    FROM ORDERS o
                    JOIN DELIVERY d ON d.order_id = o.order_id
                    JOIN RIDER r    ON r.rider_id = d.rider_id
                    WHERE o.customer_id = ? AND o.order_id = ?""",
                    List.of(new Param("customerId", "Customer id", INT, "6"),
                            new Param("orderId", "Order id", INT, "12"))),

            new QueryDef("Q13a",
                    "Accepted orders with no rider yet",
                    "Which accepted orders are still waiting for a rider to be assigned?",
                    "Nested subquery (NOT EXISTS), which implements the set difference in the RA",
                    """
                    SELECT o.order_id, o.order_number, o.order_time, o.recipient_address
                    FROM ORDERS o
                    WHERE o.order_status = 'Accepted'
                      AND NOT EXISTS (SELECT 1
                                      FROM DELIVERY d
                                      WHERE d.order_id = o.order_id)
                    ORDER BY o.order_time""",
                    List.of()),

            new QueryDef("Q13b",
                    "Riders available for assignment",
                    "Which riders are available to be assigned?",
                    "Selection and projection",
                    """
                    SELECT rider_id, rider_name, rider_phone
                    FROM RIDER
                    WHERE rider_status = 1
                    ORDER BY rider_id""",
                    List.of()),

            new QueryDef("Q14",
                    "Active deliveries in progress",
                    "What active deliveries are currently in progress, including the "
                            + "associated order, assigned rider, and delivery status?",
                    "Join of 3 relations (DELIVERY, ORDERS, RIDER)",
                    """
                    SELECT d.delivery_id, o.order_number, o.order_status, r.rider_name,
                           r.rider_phone, d.delivery_status, o.recipient_address
                    FROM DELIVERY d
                    JOIN ORDERS o ON o.order_id = d.order_id
                    JOIN RIDER r  ON r.rider_id = d.rider_id
                    WHERE d.delivery_status IN ('Rider Assigned', 'On the Way')
                    ORDER BY d.assigned_time""",
                    List.of()),

            new QueryDef("Q17",
                    "Sales revenue for a reporting period",
                    "What are the total sales revenue and the number of completed orders "
                            + "during the reporting period?",
                    "Aggregate query",
                    """
                    SELECT COUNT(*)          AS completed_orders,
                           SUM(total_amount) AS revenue
                    FROM ORDERS
                    WHERE order_status = 'Completed'
                      AND order_time >= ?
                      AND order_time <  ?""",
                    List.of(new Param("periodStart", "Period start", DATETIME, "2026-11-01 00:00:00"),
                            new Param("periodEnd", "Period end (exclusive)", DATETIME, "2026-11-21 00:00:00"))),

            new QueryDef("Q18",
                    "Best-selling items by sales amount",
                    "What are the best-selling menu items during the reporting period? "
                            + "Items are ranked by sales amount, and only items above the "
                            + "sales threshold are listed.",
                    "Join, aggregate with GROUP BY, HAVING and ORDER BY",
                    """
                    SELECT oi.item_name,
                           SUM(oi.quantity)                 AS total_sold,
                           SUM(oi.unit_price * oi.quantity) AS sales_amount
                    FROM ORDERS o
                    JOIN ORDER_ITEM oi ON oi.order_id = o.order_id
                    WHERE o.order_status = 'Completed'
                      AND o.order_time >= ?
                      AND o.order_time <  ?
                    GROUP BY oi.item_name
                    HAVING SUM(oi.unit_price * oi.quantity) >= ?
                    ORDER BY sales_amount DESC""",
                    List.of(new Param("periodStart", "Period start", DATETIME, "2026-11-01 00:00:00"),
                            new Param("periodEnd", "Period end (exclusive)", DATETIME, "2026-11-21 00:00:00"),
                            new Param("minSales", "Minimum sales amount", DECIMAL, "50")))
    );

    public List<QueryDef> all() {
        return queries;
    }

    public QueryDef byId(String id) {
        return queries.stream()
                .filter(query -> query.id().equalsIgnoreCase(id))
                .findFirst()
                .orElse(null);
    }

    /** The catalogue keyed by id, for callers that look queries up repeatedly. */
    public Map<String, QueryDef> indexed() {
        return queries.stream().collect(Collectors.toMap(QueryDef::id, query -> query));
    }
}
