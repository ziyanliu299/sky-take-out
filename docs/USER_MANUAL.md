# Sky Takeout — User Manual

CS 5200 Database Management Systems, Fall 2026 — Project Group 1
Ryu Hemingway · Yinfei Lu · Kecheng Hu · Ziyan Liu

This manual is for the team. It explains where the two sites are, how to sign
in, what each page does and why it was built that way, and how to send changes
back if you want something different.

---

## 1. Where it lives

Both sites are served by the same application on Google App Engine, so there
is one address with two entrances.

| Site | Address |
| --- | --- |
| Customer site | https://db-group1-skytakeout.ue.r.appspot.com/ |
| Admin dashboard | https://db-group1-skytakeout.ue.r.appspot.com/admin/ |

The database is MySQL 8 on the `db-server` Compute Engine VM in the same
project. App Engine reaches it over a Serverless VPC connector on its private
address, so the database is not exposed to the public internet.

Nothing needs to be installed to test. Open the links in any browser.

---

## 2. Accounts

Every account below is created by `sql/dbDML.sql`.

### Employees — sign in at `/admin/`

| Username | Name | Notes |
| --- | --- | --- |
| `admin` | Shop Manager | The manager account, not tied to anyone on the team |
| `ryu` | Ryu Hemingway | |
| `yinfei` | Yinfei Lu | |
| `kecheng` | Kecheng Hu | |
| `ziyan` | Ziyan Liu | |
| `maria_s` | Maria Santos | Sample staff |
| `james_o` | James Okafor | Sample staff |
| `priya_n` | Priya Nair | Sample staff |
| `daniel_r` | Daniel Reyes | **Disabled** — signing in with it is refused on purpose |

**Password for all of them: `admin123`**

We each have our own employee account so that all four of us can sign in
during the demonstration.

### Customers — sign in at `/`

| Username | Notes |
| --- | --- |
| `alice_w` | Has two saved addresses and past orders |
| `bob_chen` | |
| `carol_li` | Holds several claimed coupons |
| `frank_h` | Has an order that is out for delivery |
| `david_k`, `emma_z`, `grace_y`, `henry_m` | More sample customers |

**Password for all of them: `customer123`**

You can also create your own account from the customer site; registration only
asks for a username and a password.

---

## 3. How the two sites are put together

### One application, two front ends

```
Browser
  ├── /          Vue 3 customer site
  └── /admin/    Vue 3 admin dashboard
          │
          ▼  REST, JSON, JWT in the Authorization header
   Spring Boot 3.3.5 (Java 17, MyBatis-Plus)
          │
          ▼  JDBC over the private network
   MySQL 8 — database sky_takeout_p4
```

Both Vue builds are packaged inside the same Spring Boot jar, which is why the
sites and the API share one origin. There is no separate frontend server to
start and no cross-origin configuration to get wrong.

Signing in returns a JWT. An employee token can only reach `/api/admin/**` and
a customer token only `/api/user/**`, so the two roles are isolated by the
token itself rather than by hiding buttons in the interface.

### The database does the work

This is the part worth understanding, because it is the point of the project.
Most of the business rules are **not** in Java. They are in the schema we
designed in Phase 2 and built in Phase 4, and the application calls into them.

| What happens | Where it actually lives |
| --- | --- |
| The customer menu | the `v_available_menu` view |
| The cart subtotal | the `fn_cart_subtotal` function |
| Placing an order | the `sp_place_order` stored procedure, in one transaction |
| Deliveries in progress | the `v_active_deliveries` view |
| Order and delivery status staying consistent | five triggers |
| A completed or cancelled order becoming final | `trg_orders_before_update` |
| Writing the `COMPLETED_ORDER` / `CANCELLED_ORDER` rows | `trg_orders_after_update` |
| Refusing a rider who is busy, or an order that is not accepted | `trg_delivery_before_insert` |

Pressing **Place Order** sends one call. Inside the procedure the database
checks that the shop is open, reads the cart subtotal, validates the address,
locks and validates the coupon, writes the order and its item lines with price
snapshots, numbers those lines with `ROW_NUMBER()`, marks the coupon used and
empties the cart — all or nothing. If any step fails, nothing is written.

When a rule refuses something, the message you see on screen is the message
the database raised. We pass it through rather than rewriting it.

---

## 4. The customer site, page by page

Open the root address. The header shows whether the shop is open; the tabs
along the bottom switch pages.

**Menu** — every dish and set meal currently on sale, each with a picture and
a price. The pills across the top filter by category. The list comes from the
`v_available_menu` view, so anything an employee marks unavailable disappears
here immediately. The `+` button adds one to the cart; if you are not signed
in it sends you to the sign-in page first.

**Cart** — your lines with a stepper to change quantity. The **Items subtotal**
is read from `fn_cart_subtotal`, the same function the checkout procedure uses,
so what you see is what you will be charged. Below it, choose a delivery
address and optionally a coupon, then press **Place Order**.

**Orders** — your orders newest first, with their items, the amounts and the
delivery address. A new order starts as *Pending Payment*; **Pay now**
simulates payment and moves it to *Awaiting Acceptance*. **Cancel order** is
offered only while cancelling is still allowed.

**Coupons** — coupons on offer that you have not claimed, and the ones you
hold. Claiming writes a `CUSTOMER_COUPON` row. A coupon is spent inside the
checkout procedure, which is also what marks it used and records which order
used it.

**Addresses** — your address book. One address is the default. Placing an
order copies the chosen address onto the order, so editing or deleting it
later does not change where a past order says it went.

---

## 5. The admin dashboard, page by page

Open `/admin/` and sign in with an employee account. The header shows who is
signed in, the current delivery fee, and a switch that opens or closes the
shop. Closing the shop makes the checkout procedure refuse new orders.

**Overview** — order counts per status and completed revenue, aggregated over
the `ORDERS` relation.

**Categories, Dishes, Set Meals** — the menu. Full create, edit, delete, and
for dishes and set meals a switch for availability. Set meals also manage
their member dishes, which is the `SETMEAL_DISH` many-to-many relationship
with its quantity attribute.

**Orders** — the order queue, filterable by status. Opening one shows its item
lines and the amount breakdown, and at the bottom it names the
`COMPLETED_ORDER` or `CANCELLED_ORDER` row if the triggers have written one.
The tick accepts an order; the slash cancels it and asks for a reason, which
is what ends up in `CANCELLED_ORDER.cancellation_reason`.

**Delivery** — assigning a rider and following the delivery. The two dropdowns
at the top are literally the two halves of our Phase 3 query 13: accepted
orders with no delivery row yet, and riders who are available. The table below
is read from `v_active_deliveries`.

**Riders** — rider records. You can enable or disable a rider, but you cannot
set one busy by hand: the delivery triggers own that.

**Coupons** — coupon records: the discount, the minimum spend and the validity
window.

**Employees** — staff accounts. Passwords are stored as BCrypt hashes and are
never sent back to the browser.

**SQL Queries** — this page exists because Step 14 requires that queries are
executed from inside the application. It lists the nine queries from
`sql/dbSQL.sql`, which are the SQL versions of our Phase 3 relational algebra.
Each one shows its English question, the SQL text, and an input for every
parameter. Running it shows the columns, the rows, the row count and how long
it took.

Every parameter defaults to the constant the script uses, so running a query
untouched reproduces the expected output printed in our Phase 4 report. Only
these nine statements can run, and user input is converted to its declared
type and bound as a parameter, so the console cannot execute arbitrary SQL.

**Database** — the schema as it actually exists, read from `information_schema`:
the tables, the two views, the function and procedure, the five triggers, the
indexes and the CHECK constraints. Each object has a **Show source** button
that prints its real definition.

---

## 6. What to try, including the parts meant to fail

Half of what Step 15 asks us to demonstrate is error handling, so these paths
are worth testing deliberately.

| Try this | What should happen | Which rule stops it |
| --- | --- | --- |
| Sign in as `daniel_r` | refused, account disabled | the application |
| Add a dish priced `-5` | *The price must be greater than zero* | the application, and `chk_dish_price` behind it |
| Add a second dish named `Kung Pao Chicken` | *That value is already taken* | `uq_dish_name` |
| Delete a category that still holds dishes | refused, and it counts them | foreign key `ON DELETE RESTRICT` |
| Register with the username `ab` | too short | the application |
| Register as `alice_w` | already taken | the application |
| Place an order with an empty cart | *The cart is empty.* | `sp_place_order` |
| Close the shop, then place an order | *The shop is closed.* | `sp_place_order` |
| Use a coupon below its minimum spend | refused, naming the minimum | `sp_place_order` |
| Assign a rider to an order not yet accepted | *Only accepted orders can be assigned a rider.* | `trg_delivery_before_insert` |
| Assign a rider who is already out | *The rider is not available.* | `trg_delivery_before_insert` |
| Cancel an order that is already completed | *A completed or cancelled order cannot change status.* | `trg_orders_before_update` |
| On **SQL Queries**, type `abc` into a numeric parameter | *must be a number* | the query console |

The last four messages are not ours. They are raised inside the database with
`SIGNAL` and passed straight through.

### A full round trip

1. On the customer site, register an account, add a couple of items, add an
   address, claim a coupon, place the order and pay for it.
2. On the dashboard, accept it under **Orders**.
3. Under **Delivery**, assign a rider. Check **Riders**: that rider is now
   *Busy*, set by `trg_delivery_after_insert`.
4. Mark the delivery picked up. The order becomes *Out for Delivery*.
5. Mark it delivered. The order becomes *Completed* and the rider is free
   again. Open the order: a `COMPLETED_ORDER` row now exists.

**One caution.** Walking that round trip changes the data the queries report:
a rider becomes busy and a delivery appears in progress, which is exactly what
Q13b and Q14 count. If you want the **SQL Queries** page to match the numbers
in our Phase 4 report, look at it *before* running the delivery flow, or ask
for the sample data to be reloaded afterwards. `docs/DEMO.md` has the reload
steps.

---

## 7. What was built, and what was changed

We started from Ryu's reference project, `ryuhemingway/sky-take-out-en`. It
gave us a working Spring Boot and Vue structure to build on, but its schema was
not ours: fifteen lowercase tables with no views, no stored routines and no
triggers, inherited from the open-source project it came from.

Our Phase 4 submission designed something different and stricter — seventeen
relations with CHECK constraints and ENUM status columns, the `ORDERS`
specialization into `COMPLETED_ORDER` and `CANCELLED_ORDER`, six indexes, two
views, a function, a procedure and five triggers. The application was not
running on it.

So the data and service layers were rebuilt on our own design rather than the
design being bent to fit the code:

- All seventeen relations are mapped one for one, including the two subclass
  tables that previously had no counterpart. Ids are `INT` and the order and
  delivery statuses use the ENUM words from our Phase 3 relational algebra.
- Work the design puts in the database stays there. Checkout calls
  `sp_place_order`; cancelling passes its reason through the session variable
  the trigger reads; assigning a rider inserts a `DELIVERY` row and lets the
  triggers validate and cascade.
- Two pages were added for Step 14: the query console and the schema browser.
- Both front ends were rewritten against the new API, and errors from the
  database are now shown to the user instead of being swallowed.

Features that were **not** in our submitted design were removed, so that what
runs matches what we documented: coupon stock, customer profile fields,
category sort order and enable/disable, dish descriptions, order remarks,
reminders and soft deletes, rider pickup timestamps, and WebSocket
notifications.

Two fixes to the sample data were needed to make it usable:

- `password_hash` held placeholder strings, so no seeded account could
  actually sign in. Every one now has a real BCrypt hash.
- `image_url` pointed at a Cloud Storage bucket that does not exist, so the
  menu had no pictures. Each dish and set meal now has an illustration
  generated from its name and served by the application.

---

## 8. The code

Everything is in **one** repository — backend, both front ends and the SQL
scripts. There is no separate frontend repository.

**https://github.com/ziyanliu299/sky-take-out**

| Path | What is there |
| --- | --- |
| `src/main/java/com/sky/takeout/` | Spring Boot backend: `entity`, `mapper`, `controller`, `service`, `security`, `config`, `common` |
| `src/main/resources/application.yml` | Backend configuration; the database URL and credentials come from the environment |
| `frontend/` | Vue 3 admin dashboard, served at `/admin/` |
| `user-frontend/` | Vue 3 customer site, served at `/` |
| `sql/` | `dbDDL.sql`, `dbDML.sql`, `dbSQL.sql`, `dbDROP.sql` — the Phase 4 scripts |
| `tools/make-menu-images.py` | Generates the menu illustrations from the dish names |
| `build-frontends.sh` | Builds both Vue apps into the jar |
| `deploy-prepare.sh` | Packages the jar and writes the App Engine descriptor |
| `docs/DEMO.md` | The eight-minute demonstration script |
| `docs/USER_MANUAL.md` | This document |

`app.yaml` is deliberately **not** committed: it holds the database password
and the JWT secret. `app.yaml.example` shows its shape, and
`deploy-prepare.sh` generates the real one at deploy time.

### Running it on your own machine

You need JDK 17, Node 18 or newer, and a MySQL 8 server. `README.md` has the
full steps; in short:

```bash
# 1. a database
docker run -d --name sky-mysql -e MYSQL_ROOT_PASSWORD=devpass -p 3307:3306 mysql:8.0
docker exec -i sky-mysql mysql -uroot -pdevpass < sql/dbDDL.sql
docker exec -i sky-mysql mysql -uroot -pdevpass < sql/dbDML.sql

# 2. the backend, on http://localhost:8080
export DB_URL="jdbc:mysql://127.0.0.1:3307/sky_takeout_p4?useUnicode=true&characterEncoding=utf-8&serverTimezone=America/New_York&useSSL=false&allowPublicKeyRetrieval=true"
export DB_USERNAME=root
export DB_PASSWORD=devpass
mvn spring-boot:run

# 3. the two front ends
cd frontend      && npm install && npm run dev   # dashboard on :5173
cd user-frontend && npm install && npm run dev   # customer site on :5174
```

JDK 17 specifically: this project's Lombok does not work on newer JDKs.

---

## 9. If you want to change something

The repository is private, so you need to be added before you can see it. Ask
Ziyan; adding someone takes a moment.

Once you have access there are two ways to work, and which one you want
depends on how much you plan to change.

**Small comments and questions.** Open an issue on the repository, or just
message the group. For anything that is a question rather than a change, this
is the quickest route.

**Actual edits.** Please work on a branch and open a pull request rather than
pushing straight to `main`. The live site is deployed from `main`, and all four
of us are testing against it, so a direct push can change what everyone else is
looking at mid-test.

```bash
git clone https://github.com/ziyanliu299/sky-take-out.git
cd sky-take-out
git checkout -b your-change

# ... edit ...

git commit -am "what you changed and why"
git push -u origin your-change
# then open a pull request on GitHub
```

A note on what *not* to change casually: the files in `sql/` are our Phase 4
submission. If a change needs the schema altered, say so in the pull request,
because the script, the running database and the expected output in our report
all have to move together.

Deployment is a separate step from merging. Nothing you push goes live until
someone runs the deploy, so merging is safe.
