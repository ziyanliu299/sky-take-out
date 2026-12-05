# Phase 5 demonstration script

Ten minutes: eight to demonstrate, two for questions. The handout deducts
marks for running over, so the timings below are deliberately tight and every
section names who speaks.

Open two browser tabs before you start:

- **Customer site** — the deployed root URL
- **Admin dashboard** — the same URL with `/admin/`

Sign the dashboard in as `admin` / `admin123` beforehand and leave it on the
Overview page. Leave the customer tab signed out, so the login is part of the
demonstration.

### Reset the data before the real run

Rehearsing changes the database. Section 3 assigns a rider, which makes that
rider busy and puts a delivery in progress, and those are exactly the rows
Q13b and Q14 report. Run through the demo twice without resetting and the
query results will no longer match the expected output printed in the Phase 4
report — which is the single most convincing thing we show.

So after any rehearsal, restore the sample data:

```bash
gcloud compute ssh db-server --project=db-group1-skytakeout --zone=us-east1-b
sudo mysql < ~/dbDROP.sql
sudo mysql < ~/dbDDL.sql
sudo mysql < ~/dbDML.sql
sudo mysql < ~/fix_vm_hashes.sql    # real BCrypt hashes for the demo accounts
exit
```

Then confirm on the **SQL Queries** page that Q4 returns 4 rows, Q13b returns
6 and Q14 returns 1. If those three are right, everything else is too.

Leave about five minutes for this before the session starts.

---

## 1. Introduction — 1 minute 30 — *Ryu*

What the system is: a food-ordering and restaurant-management system with two
roles, customers who order and employees who run the shop.

Show the Database page on the dashboard while you talk, so the numbers back up
the claim:

> This is the database we designed in Phase 2 and built in Phase 4 — seventeen
> relations, two views, a function, a stored procedure and five triggers, all
> running on MySQL on Google Cloud. The application is a Spring Boot API with
> two Vue front ends, deployed on App Engine.

Say the one thing that frames the whole demo:

> Most of the business rules live in the database rather than in Java. You will
> see the stored procedure run a checkout as one transaction, and you will see
> triggers refuse operations that would break the design.

---

## 2. Customer flow — 1 minute 30 — *Yinfei*

On the **customer tab**:

1. **Register** a new account — any username, password at least six
   characters. This writes a CUSTOMER row.
2. **Menu** — point out that the list comes from the `v_available_menu` view,
   which unions the available dishes and set meals with their category names.
3. Add two or three items to the cart.
4. **Cart** — the subtotal is not computed in Java; it comes from the
   `fn_cart_subtotal` function.
5. **Addresses** — add one address (this is also a CRUD operation).
6. Back on **Cart**, choose the address, leave the coupon empty for now, and
   press **Place Order**.

Say what just happened:

> That one button called `sp_place_order`. Inside a single transaction it
> checked that the shop was open, read the cart subtotal, validated the
> address, inserted the order and its items with price snapshots, numbered the
> items, and emptied the cart. If any step had failed, none of it would have
> been written.

7. On **Orders**, press **Pay now**. The status moves from *Pending Payment*
   to *Awaiting Acceptance*.

---

## 3. Admin flow and the triggers — 1 minute 30 — *Kecheng*

Switch to the **dashboard tab**:

1. **Orders** — the new order is at the top, awaiting acceptance. Press the
   tick to accept it.
2. **Delivery** — the order now appears in the assignment list, which is
   literally the first half of Phase 3 query 13: accepted orders with no
   delivery row. The rider list beside it is the second half.
3. Assign a rider. Then go to **Riders** and show that the rider is now
   *Busy* — nothing in the application did that, `trg_delivery_after_insert`
   did.
4. Back on **Delivery**, press the pickup button. Show on **Orders** that the
   order is now *Out for Delivery* — `trg_delivery_after_update` moved it.
5. Press the deliver button. The order becomes *Completed* and the rider is
   free again.
6. Open the order and point at the footnote:

> This line says a COMPLETED_ORDER row exists. That is the specialization from
> our EER diagram, and `trg_orders_after_update` wrote it. The application
> never touches that table.

---

## 4. CRUD and invalid input — 1 minute — *Yinfei*

Stay on the dashboard. Do these quickly, one after another.

**CRUD:** on **Dishes**, add a dish, edit its price, toggle it unavailable,
then delete it. That is all four operations in about fifteen seconds.

**Then show four refusals**, naming where each rule lives:

| Try this | What is refused | Where the rule lives |
| --- | --- | --- |
| Add a dish priced `-5` | *The price must be greater than zero* | application, and `chk_dish_price` behind it |
| Add a dish named `Kung Pao Chicken` | *That value is already taken* | `uq_dish_name` |
| Delete a category that still holds dishes | names how many dishes block it | foreign key `ON DELETE RESTRICT` |
| On **Orders**, cancel an order that is already completed | *A completed or cancelled order cannot change status* | `trg_orders_before_update` |

The point to make out loud:

> The last message is not ours. That sentence is raised by a trigger with
> SIGNAL, and the application passes it straight through to the user.

---

## 5. Query execution — 1 minute 30 — *Ziyan*

Open **SQL Queries**. This is the page the application exists for.

> Step 14 asks that users execute the project's SQL queries and view the
> results inside the application. These are the nine queries from our Phase 4
> submission, which are the SQL versions of the Phase 3 relational algebra.

1. **Q4** — read the English question aloud, show the SQL, press **Run**.
   Four rows. Point out that these are exactly the rows recorded as expected
   output in the Phase 4 report, because the parameter defaults are the same
   constants the script used.
2. **Q6** — mention the inline view that computes the cart subtotal, and run it.
3. **Q18** — change **Minimum sales amount** from `50` to `200` and run it
   again, to show the parameter really reaches the HAVING clause.
4. Type `abc` into a numeric parameter and run: *must be a number*.

> Only these nine statements can run, and every value is bound as a parameter,
> so this console cannot be used to execute arbitrary SQL.

Then open **Database** for fifteen seconds: the Triggers tab, press **Show
source** on `trg_delivery_after_update`, and let the grader see the code that
has been driving the whole demonstration.

---

## 6. Conclusion — 1 minute — *Ryu and Ziyan*

What the course taught us and where it shows:

- **EER to relations** — the ORDERS specialization is not decoration; the
  subclass tables are written by a trigger and the demo showed the row appear.
- **Normalization and constraints** — price snapshots on ORDER_ITEM keep an
  order's history correct after the menu changes, and CHECK constraints keep
  amounts consistent.
- **Transactions** — checkout is one procedure rather than five application
  calls, so a half-written order is impossible.
- **Indexes** — the reporting queries are indexed on `(order_status,
  order_time)` and `item_name`.

Challenges, honestly:

- The reference project we started from had a different, looser schema, so we
  rebuilt the data and service layers onto our own design rather than bending
  the design to the code.
- Deciding how much logic belonged in the database. We moved checkout and all
  status transitions into the procedure and the triggers, which made the Java
  layer small and the rules impossible to bypass.

What we would do next: cover the triggers with automated tests, and measure
the reporting queries with `EXPLAIN` before and after the indexes.

---

## Questions to expect

**Why put logic in triggers instead of the application?**
Any client reaching this database gets the same rules. The order queue, the
delivery flow and the subclass tables cannot drift apart, even if someone runs
an UPDATE by hand.

**Is the query console an SQL injection risk?**
No. The nine statements are fixed in the application; a user only supplies
values for declared parameters, which are converted to their declared type and
bound as JDBC placeholders. There is no path that concatenates input into SQL.

**Why is ORDER_ITEM keyed on (order_id, item_no)?**
It is a weak entity of ORDERS. The item number is only meaningful inside its
order, and the procedure assigns it with `ROW_NUMBER()` at checkout.

**Why store `recipient_name` on ORDERS when ADDRESS already has it?**
It is a snapshot. If a customer later edits or deletes that address, the order
must still show where it was actually delivered.

**What happens if two orders try to use the same coupon at once?**
`sp_place_order` locks the CUSTOMER_COUPON row with `FOR UPDATE` before
checking it, and `CUSTOMER_COUPON` has a UNIQUE constraint on `order_id`, so
one coupon can be spent on at most one order.

**Where is the data?**
MySQL 8 on a Compute Engine VM, reachable only from the App Engine connector
range — it is not exposed to the public internet.
