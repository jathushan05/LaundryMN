# Design Pattern Used in the Laundry Management System

## Singleton Design Pattern

### Where it is used
The project uses the Singleton Design Pattern in:

`src/main/java/com/laundry/util/DatabaseManager.java`

`DatabaseManager` is responsible for loading the database configuration and creating JDBC connections when the application needs them.

### Why Singleton is suitable
The whole application needs one central database manager/configuration. If every DAO created its own database manager object, the same configuration-management logic would be duplicated.

The Singleton gives the application one shared `DatabaseManager` object while still opening a fresh JDBC connection for each database operation.

**Important:** the Singleton is the manager/configuration object, not one permanent JDBC connection. This is safer because JDBC connections can be closed after each operation.

### How it is implemented
1. The constructor is `private`, so other classes cannot create `new DatabaseManager()` directly.
2. A static `instance` variable stores the single object.
3. `getInstance()` creates the object only the first time it is called.
4. Later calls return the same object.
5. `DatabaseUtil.getConnection()` delegates to `DatabaseManager.getInstance().getConnection()` so existing DAO classes can continue using the common database utility.

### Simple structure

```text
UserDAO -----------\
CustomerDAO --------\
OrderDAO ------------> DatabaseUtil -> DatabaseManager (Singleton) -> MySQL
DeliveryDAO --------/
ReportDAO ----------/
InventoryDAO -------/
```

### Evidence in the code

```java
private static volatile DatabaseManager instance;

private DatabaseManager() {
    // load database configuration
}

public static DatabaseManager getInstance() {
    if (instance == null) {
        synchronized (DatabaseManager.class) {
            if (instance == null) {
                instance = new DatabaseManager();
            }
        }
    }
    return instance;
}
```

The project also contains `DatabaseManagerSingletonTest`, which checks that two calls to `getInstance()` return the same object.

## Viva answer

**Q: Which design pattern did you use?**

A: We used the **Singleton Design Pattern** in the `DatabaseManager` class.

**Q: Why did you use it?**

A: We need a central database manager throughout the application. Singleton ensures that only one `DatabaseManager` object is created and reused by the different DAO classes. This avoids unnecessary duplicate manager objects and centralizes database configuration.

**Q: Is the JDBC connection itself a Singleton?**

A: No. `DatabaseManager` is the Singleton. It creates a JDBC connection when required, and the connection can be closed after the database operation.
