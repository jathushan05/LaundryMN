# Project Changes – Simple Explanation

## 1. Reports & Analytics
We added a proper database layer for Reports & Analytics.

### Database additions
- `saved_reports` table – stores saved report filters.
- `vw_monthly_revenue` – revenue analytics.
- `vw_service_usage` – most-used laundry services.
- `vw_inventory_usage` – inventory consumption.
- `vw_delivery_performance` – delivery performance.

The existing Reports page can now use these database objects.

## 2. Delivery is customer-request based
The correct workflow is:

**Customer → Request Delivery → REQUESTED → Coordinator schedules → Delivery → DELIVERED**

A customer can request delivery only for their own `READY` or `COMPLETED` order.

A delivery request stores `requested_by_user_id`, so the system knows which customer made the request.

Administrators/delivery coordinators manage and update an existing request. They do not create a delivery request on behalf of a customer.

The system also prevents an order from becoming `DELIVERED` if no delivery request exists.

## 3. Design Pattern
We use the **Singleton Design Pattern** in `com.laundry.util.DatabaseManager`.

The Singleton controls the database manager/configuration object. It is not a single permanent JDBC connection; a fresh connection can be opened and closed for each database operation. `DatabaseUtil` delegates to the Singleton so existing DAO code can continue using the same database utility.

A JUnit test (`DatabaseManagerSingletonTest`) demonstrates that repeated calls to `getInstance()` return the same object.

See `DESIGN_PATTERN.md` for the implementation explanation, structure, code evidence, and viva answers.

## 4. Important
For a fresh database, run:

`database/laundry_management.sql`

For an already-existing database, run once:

`database/02-saved-reports.sql`

The ZIP intentionally does not include the old `target` folder because it contained stale compiled classes that did not match the source code.
