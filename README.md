# AquaClean Laundry Management System

## Public homepage

The site now opens on the new AquaClean homepage, not the sign-in form.
Read [HOMEPAGE.md](HOMEPAGE.md) for the homepage routes, features and checks.
For Docker, rebuild with `docker compose up -d --build app` and open
`http://localhost:8080/`. No database changes are needed for the homepage.

## Report management update

Report CRUD and the refreshed dashboard are included. Read
[REPORT-MANAGEMENT.md](REPORT-MANAGEMENT.md) before upgrading an existing database.
Apply `database/02-saved-reports.sql` once before opening Saved reports.
The uploaded project and this update use MySQL; this is not a SQL Server build.

A complete Java web application for managing laundry operations. It uses JSP, JSTL, Bootstrap 5, Java Servlets, a service layer, DAO classes, JDBC and MySQL. It packages as a WAR for Apache Tomcat 10.1.

## Technology

- Java 17
- Apache Tomcat 10.1 (Jakarta Servlet 6)
- Maven 3.9+
- MySQL 8.0+
- JSP + JSTL + Expression Language
- HTML5, CSS3, Bootstrap 5 and vanilla JavaScript
- Chart.js
- MVC + Service + DAO architecture

The request flow is:

```text
JSP -> Servlet -> Service -> DAO -> PreparedStatement/JDBC -> MySQL
```

JSP files contain presentation logic only. SQL is restricted to DAO classes, business rules are in service classes, and request/navigation logic is in servlets.

## Included components

1. Customer Management: registration, login account creation, search, details, editing, deactivation, profile and order history.
2. Order Management: multi-item order entry, services, server-verified totals, search, date/status filtering, updates, cancellation, status tracking and printable receipts.
3. Inventory Management: items, search/filtering, stock additions, order usage, adjustments, atomic balance updates, audit history and low-stock warnings.
4. Pickup & Delivery: scheduling, customer/order linkage, addresses, coordinator assignment, filters and customer-visible tracking.
5. Feedback & Reviews: completed-order eligibility, one review per order, 1–5 stars, seven-day edits, personal deletion, moderation, responses, averages and rating distribution.
6. Reports & Analytics: customer/order/revenue KPIs, monthly revenue, popular services, order statuses, inventory usage, low stock, delivery performance and rating charts.

Authentication uses `HttpSession`, BCrypt password hashes, a CSRF token on every POST form, an authentication filter, and a role authorization filter. Customer data access is additionally checked in the service/controller flow to prevent ID-based access to another customer's records.

## Project structure

```text
laundry-management-system/
├── Dockerfile
├── docker-compose.yml
├── .env.example
├── database/
│   └── laundry_management.sql
├── src/main/java/com/laundry/
│   ├── controller/     Servlets
│   ├── service/        Business rules
│   ├── dao/            PreparedStatement JDBC operations
│   ├── model/          JavaBeans and enums
│   ├── util/           Database, password, validation and web helpers
│   └── filter/         Encoding, CSRF, authentication and authorization
├── src/main/resources/
│   └── database.properties
├── src/main/webapp/
│   ├── assets/css/ and assets/js/
│   └── WEB-INF/views/  Protected JSTL/EL JSP pages
├── pom.xml
└── README.md
```

## 1. Prerequisites

Install:

- JDK 17 (not only a JRE)
- Maven 3.9 or later
- MySQL Server 8.0 or later
- Apache Tomcat 10.1.x
- IntelliJ IDEA Ultimate for built-in Tomcat support. IntelliJ Community can build the WAR, but needs an external Tomcat runner or manual deployment.

Confirm the command-line tools:

```bash
java -version
javac -version
mvn -version
mysql --version
```

## 2. Create and load the database

The SQL file recreates `laundry_management_db`, creates all tables, constraints and indexes, and inserts sample data. Existing data in a database with that name will be removed.

From a terminal in the project folder:

```bash
mysql -u root -p < database/laundry_management.sql
```

Or in MySQL Workbench:

1. Open MySQL Workbench and connect to the local server.
2. Select **File > Open SQL Script**.
3. Open `database/laundry_management.sql`.
4. Click the lightning-bolt **Execute** button.
5. Refresh **Schemas** and confirm `laundry_management_db` appears.

## 3. Configure JDBC

Edit `src/main/resources/database.properties`:

```properties
db.url=jdbc:mysql://localhost:3306/laundry_management_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
db.username=root
db.password=
db.driver=com.mysql.cj.jdbc.Driver
```

Enter the password of your local MySQL account after `db.password=`. Do not commit a real production password.

For a deployed environment, properties can be overridden without editing the WAR:

```bash
export LAUNDRY_DB_URL='jdbc:mysql://localhost:3306/laundry_management_db?useSSL=false&serverTimezone=UTC'
export LAUNDRY_DB_USERNAME='laundry_app'
export LAUNDRY_DB_PASSWORD='your-secure-password'
```

## 4. Build the WAR

From the project folder:

```bash
mvn clean test package
```

The deployable file is created at:

```text
target/laundry-management.war
```

Copy the WAR into Tomcat's `webapps` folder and start Tomcat. Then open:

```text
http://localhost:8080/laundry-management/
```

## 5. Run with Docker

Docker builds the WAR with Java 17 and Maven, deploys it as Tomcat's root application, starts MySQL 8.4, and imports `database/laundry_management.sql` when the database volume is first created.

From the project folder, run:

```bash
docker compose up --build -d
```

Wait until both services report healthy/running:

```bash
docker compose ps
```

Then open:

```text
http://localhost:8080/
```

The root address always opens the sign-in page. The dashboard is protected and appears only after a successful login.

Docker database connection details:

```text
Host: 127.0.0.1
Port: 3306
Database: laundry_management_db
Username: laundry
Password: laundry123
```

Stop the services with:

```bash
docker compose down
```

After changing Java, JSP, CSS, or Docker files, rebuild the application container:

```bash
docker compose up -d --build --force-recreate app
```

If a red request error appears, reproduce it once and inspect the Java exception:

```bash
docker compose logs --tail=150 app
```

To recreate the sample database from the SQL file, run:

```bash
docker compose down -v
docker compose up --build
```

The `-v` option permanently removes registered customers, orders, and all other data. Use it only when you intentionally need a fresh sample database. Copy `.env.example` to `.env` if you want to change ports or local Docker credentials before creating the volume.

## 6. Configure IntelliJ IDEA and Tomcat 10.1

### Open and import the Maven project

1. Open IntelliJ IDEA.
2. Choose **Open** and select this `laundry-management-system` folder.
3. Trust the project when prompted.
4. Wait for Maven dependencies to download.
5. Open **File > Project Structure > Project**.
6. Set **SDK** to JDK 17 and **Language level** to 17.
7. In the Maven tool window, click **Reload All Maven Projects**.

### Add Tomcat

1. Download and extract Apache Tomcat 10.1 from the Apache Tomcat website.
2. In IntelliJ, open **Settings/Preferences > Build, Execution, Deployment > Application Servers**.
3. Click **+**, select **Tomcat Server**, and choose the extracted Tomcat home directory.
4. Open **Run > Edit Configurations**.
5. Click **+ > Tomcat Server > Local**.
6. Name it `Laundry Tomcat` and select the Tomcat 10.1 application server.
7. Open the **Deployment** tab and click **+**.
8. Select `laundry-management-system:war exploded`.
9. Set the application context to `/laundry-management`.
10. In **Server**, set the HTTP port to `8080` and choose **Update classes and resources** for the update action.
11. Click **Apply**, then **Run**.
12. Open `http://localhost:8080/laundry-management/`.

If the WAR artifact is not listed, open **File > Project Structure > Artifacts**, click **+ > Web Application: Exploded > From Modules**, select this Maven module, apply, and return to the run configuration.

## Demo accounts

All sample accounts use the password `password`. Change these credentials before using the project beyond demonstration.

| Role | Email |
|---|---|
| Administrator | `admin@laundry.lk` |
| Receptionist | `reception@laundry.lk` |
| Laundry Staff | `laundry.staff@laundry.lk` |
| Inventory Manager | `inventory@laundry.lk` |
| Delivery Coordinator | `delivery@laundry.lk` |
| Customer | `ayesha@example.com` |
| Customer | `dinesh@example.com` |

## Role permissions

| Role | Access |
|---|---|
| Administrator | Every component and report |
| Receptionist | Customers and orders |
| Laundry Staff | View orders and update laundry progress |
| Inventory Manager | Inventory items and stock transactions |
| Delivery Coordinator | Pickup/delivery schedules and statuses |
| Customer | Own profile, orders, deliveries and feedback only |

## Important business rules

- The server recalculates order totals; browser totals are only a preview.
- Order status changes must follow the allowed workflow.
- Delivered and cancelled order details cannot be edited.
- Stock changes lock the inventory record inside a transaction, preventing lost updates.
- Usage cannot make stock negative and must reference an order.
- A delivery record is unique per order.
- Feedback is accepted only for the customer's own completed/delivered order.
- The database unique key and DAO query both prevent a second feedback record for the same order.
- Customer feedback can be edited for seven days and returns to pending moderation after editing.

## Troubleshooting

### Cannot connect to the database

- Make sure MySQL is running.
- Confirm the username and password in `database.properties`.
- Confirm that the SQL script created `laundry_management_db`.
- Check that MySQL is listening on port 3306.

### HTTP 404 after starting Tomcat

- Confirm the deployment context is `/laundry-management`.
- Confirm the URL includes that context.
- Run `mvn clean package` and redeploy the WAR.
- Use Tomcat 10.1, not Tomcat 9; this project imports `jakarta.servlet.*`.

### JSTL tag errors

- Reload Maven dependencies.
- Do not manually add old `javax.servlet` or JSTL 1.x JAR files to Tomcat.
- Clean Tomcat's work directory, rebuild, and redeploy.

### Page opens but looks unstyled

- Confirm `http://localhost:8080/laundry-management/assets/css/app.css` displays CSS instead of the login page.
- Clean and redeploy the updated WAR. `LoginServlet` must be mapped only to `/login`; mapping it to `/` captures static CSS and JavaScript requests.
- Hard-refresh the browser after redeployment: `Command+Shift+R` on macOS or `Ctrl+F5` on Windows.

### Port 8080 already in use

Change the HTTP port in the IntelliJ Tomcat run configuration, for example to 8081, and open the matching URL.

## Production hardening notes

This is a complete educational project. For internet-facing deployment, also use HTTPS, a restricted MySQL user, secure/`SameSite` session-cookie configuration at the container or reverse proxy, centralized audit logging, automated backups, rate limiting, password reset/change screens, pagination for large tables, and integration tests against an isolated database.


## Design Pattern used

### Singleton Pattern – DatabaseManager
The project uses the **Singleton Pattern** in `com.laundry.util.DatabaseManager`.

- Only one `DatabaseManager` instance is created.
- All DAO classes continue to call `DatabaseUtil.getConnection()`.
- `DatabaseUtil` delegates the connection request to the single `DatabaseManager`.
- A new JDBC connection is still opened for each database operation; the application does **not** share one connection between requests.

**Why we use it:** database configuration and connection creation are centralized in one place, avoiding repeated configuration-loading logic.

## Reports & Analytics
The database now contains:
- `saved_reports` for administrator-created report definitions.
- `vw_monthly_revenue` for revenue analytics.
- `vw_service_usage` for service usage analytics.
- `vw_inventory_usage` for inventory consumption analytics.
- `vw_delivery_performance` for delivery performance analytics.

The Reports page reads these database views and displays charts/tables for revenue, order status, popular services, inventory usage, delivery performance, customer ratings and low-stock items.

## Customer-requested delivery workflow
Delivery is now request-based:
1. Customer selects a READY or COMPLETED order.
2. Customer submits a pickup/delivery request.
3. The request is stored with status `REQUESTED` and the requesting customer user.
4. A delivery coordinator schedules and manages the request.
5. Only after a valid delivery request exists can the order become `DELIVERED`.

A customer cannot create a delivery request for another customer's order, and staff cannot mark an order as delivered without a delivery request.

### Existing database
For an already-created database, run `database/02-saved-reports.sql` once to add the new report/analytics objects and delivery-request column. A fresh database can use `database/laundry_management.sql` directly.
