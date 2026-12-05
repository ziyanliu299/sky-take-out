# Sky Takeout — Restaurant Ordering and Management System

CS 5200 Database Management Systems, Fall 2026 — Project Group 1
Ryu Hemingway, Yinfei Lu, Kecheng Hu, Ziyan Liu

A food-ordering and restaurant-management system built on the database designed
in Phases 2 to 4 of this project. Customers browse the menu, keep a cart and an
address book, claim coupons, place and pay for orders, and follow the delivery.
Employees manage the menu, staff, coupons and riders, work the order queue,
assign deliveries, and run the project's SQL queries from inside the
application.

## Architecture

| Layer | Technology |
| --- | --- |
| Database | MySQL 8.0 on a Compute Engine VM (Google Cloud) |
| Backend | Java 17, Spring Boot 3.3.5, MyBatis-Plus, Spring Security, JWT |
| Frontend | Vue 3 and Vite — a customer site and an admin dashboard |
| Hosting | Google App Engine standard, reaching MySQL over a Serverless VPC connector |

Both Vue builds are served by the Spring Boot application, so the customer
site, the dashboard and the REST API share one origin.

## The database is the design

The schema in `sql/dbDDL.sql` is the Phase 4 submission: 17 relations with
CHECK constraints and ENUM status columns, the ORDERS specialization into
COMPLETED_ORDER and CANCELLED_ORDER, six indexes, two views, a function, a
procedure and five triggers.

The application deliberately leaves the database's own work to the database:

- **Checkout** calls `sp_place_order`, which validates the shop status, the
  cart, the address and the coupon, writes ORDERS and ORDER_ITEM, consumes the
  coupon and clears the cart, all in one transaction.
- **The cart subtotal** comes from `fn_cart_subtotal`.
- **The customer menu** is read from `v_available_menu`, and deliveries in
  progress from `v_active_deliveries`.
- **Order and delivery status** are kept consistent by the triggers. Assigning
  a rider is rejected unless the rider is available and the order is accepted;
  moving a delivery to `On the Way` or `Delivered` pushes the order to
  `Out for Delivery` or `Completed`; reaching a final status writes the
  matching subclass row; and a completed or cancelled order can never change
  again.

When any of those rules rejects an operation, the message the database raised
is what the user sees.

## SQL scripts

| File | Purpose |
| --- | --- |
| `sql/dbDDL.sql` | Creates `sky_takeout_p4` with every table, index, view, routine and trigger |
| `sql/dbDML.sql` | Sample data for every relation, plus statements that exercise the procedure and triggers |
| `sql/dbSQL.sql` | The nine queries from the Phase 3 relational algebra, with their expected output |
| `sql/dbDROP.sql` | Drops every object and the database |

Load them in this order:

```bash
mysql -u root -p < sql/dbDDL.sql
mysql -u root -p < sql/dbDML.sql
mysql -u root -p -t < sql/dbSQL.sql
```

## Demo accounts

Created by `sql/dbDML.sql`.

| Role | Username | Password |
| --- | --- | --- |
| Employee — shop manager | `admin` | `admin123` |
| Employee — team members | `ryu`, `yinfei`, `kecheng`, `ziyan` | `admin123` |
| Employee — other staff | `maria_s`, `james_o`, `priya_n` | `admin123` |
| Customer | `alice_w`, `bob_chen`, `carol_li`, `frank_h` | `customer123` |

`admin` is the shop's manager account and is not tied to anyone on the team;
each of us has an ordinary employee account of our own. `daniel_r` also exists
but is disabled, which is what the sign-in page refuses when you try it.

## Running it locally

You need JDK 17, Node 18 or newer, and a MySQL 8 server.

1. **Create the database.** Either point at the project's Cloud VM or run one
   locally, for example with Docker:

   ```bash
   docker run -d --name sky-mysql -e MYSQL_ROOT_PASSWORD=devpass -p 3307:3306 mysql:8.0
   docker exec -i sky-mysql mysql -uroot -pdevpass < sql/dbDDL.sql
   docker exec -i sky-mysql mysql -uroot -pdevpass < sql/dbDML.sql
   ```

2. **Start the backend.** It reads its connection settings from the
   environment, so nothing secret lives in the repository:

   ```bash
   export DB_URL="jdbc:mysql://127.0.0.1:3307/sky_takeout_p4?useUnicode=true&characterEncoding=utf-8&serverTimezone=America/New_York&useSSL=false&allowPublicKeyRetrieval=true"
   export DB_USERNAME=root
   export DB_PASSWORD=devpass
   mvn spring-boot:run
   ```

   The backend listens on `http://localhost:8080`.

3. **Start the frontends.** Each dev server proxies `/api` to the backend:

   ```bash
   cd frontend && npm install && npm run dev       # dashboard on :5173
   cd user-frontend && npm install && npm run dev  # customer site on :5174
   ```

## Deploying to Google App Engine

```bash
./build-frontends.sh                 # builds both Vue apps into the jar
mvn package -DskipTests

mkdir -p target/deploy
cp target/sky-take-out-0.0.1-SNAPSHOT.jar target/deploy/
cp app.yaml.example target/deploy/app.yaml   # fill in the real values

gcloud app deploy target/deploy/app.yaml --project=<project> --no-promote
# check the version's own URL, then send traffic to it:
gcloud app services set-traffic default --splits=<version>=1 --project=<project>
```

`app.yaml` holds the database password and the JWT secret, so it is listed in
`.gitignore` and never committed.

Once deployed, the customer site is at `/` and the admin dashboard at `/admin/`.

## Where the course requirements live

- **CRUD** — categories, dishes, set meals, employees, coupons and riders on
  the dashboard; addresses and the cart on the customer site.
- **Query execution and results** — the dashboard's **SQL Queries** page runs
  the nine statements from `sql/dbSQL.sql`. Each one shows its English
  question, its SQL, an input per parameter, and the resulting columns, rows,
  row count and elapsed time. Only these statements can run and every value is
  bound as a parameter, so the console cannot execute arbitrary SQL. Leaving
  the defaults reproduces the expected output recorded in the Phase 4 report.
- **Schema inspection** — the dashboard's **Database** page reads
  `information_schema` and shows the tables, views, routines, triggers, indexes
  and CHECK constraints that are actually present, with `SHOW CREATE` behind
  each one.
- **Error handling** — invalid input is refused with a sentence explaining
  why, whether the rule lives in the application, in a CHECK constraint, in a
  foreign key, or in a trigger.
