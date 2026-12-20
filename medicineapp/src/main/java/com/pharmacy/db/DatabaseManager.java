package com.pharmacy.db;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

// Подключение к SQLite и создание схемы БД.
// Путь к файлу БД можно переопределить системным свойством
// -Dpharmacy.db.url=jdbc:sqlite:/path/to/file.db
public class DatabaseManager {
    private static final String DEFAULT_URL = buildDefaultUrl();
    private static volatile boolean initialized;

    static {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError("SQLite JDBC driver is not found: " + e.getMessage());
        }
    }

    private DatabaseManager() {
    }

    private static String buildDefaultUrl() {
        String catalinaBase = System.getProperty("catalina.base");
        if (catalinaBase != null && !catalinaBase.isBlank()) {
            String path = Path.of(catalinaBase, "pharmacy.db").toAbsolutePath().toString().replace('\\', '/');
            return "jdbc:sqlite:" + path;
        }
        // Вне Tomcat (mvn jetty:run, консольный запуск) файл создаётся в корне проекта
        return "jdbc:sqlite:pharmacy.db";
    }

    public static String getUrl() {
        return System.getProperty("pharmacy.db.url", DEFAULT_URL);
    }

    public static Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(getUrl());
        try (Statement st = conn.createStatement()) {
            // Включаем поддержку внешних ключей (иначе CASCADE не работает)
            st.execute("PRAGMA foreign_keys = ON;");
            st.execute("PRAGMA busy_timeout = 5000;");
        }
        return conn;
    }

    public static synchronized void initDatabase() {
        if (initialized) {
            return;
        }

        String[] schema = {
            "CREATE TABLE IF NOT EXISTS customers (" +
            "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
            "  name TEXT NOT NULL," +
            "  phone TEXT," +
            "  address TEXT" +
            ")",

            "CREATE TABLE IF NOT EXISTS suppliers (" +
            "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
            "  name TEXT NOT NULL," +
            "  contact_person TEXT," +
            "  phone TEXT" +
            ")",

            "CREATE TABLE IF NOT EXISTS products (" +
            "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
            "  name TEXT NOT NULL," +
            "  price REAL NOT NULL," +
            "  quantity INTEGER NOT NULL," +
            "  supplier_id INTEGER," +
            "  FOREIGN KEY (supplier_id) REFERENCES suppliers(id) ON DELETE SET NULL" +
            ")",

            "CREATE TABLE IF NOT EXISTS orders (" +
            "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
            "  customer_id INTEGER NOT NULL," +
            "  status TEXT NOT NULL DEFAULT 'NEW'," +
            "  total_amount REAL NOT NULL DEFAULT 0," +
            "  delivery_address TEXT," +
            "  created_at TEXT NOT NULL," +
            "  FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE" +
            ")",

            "CREATE TABLE IF NOT EXISTS order_products (" +
            "  order_id INTEGER NOT NULL," +
            "  product_id INTEGER NOT NULL," +
            "  PRIMARY KEY (order_id, product_id)," +
            "  FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE," +
            "  FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE" +
            ")"
        };

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            for (String sql : schema) {
                stmt.execute(sql);
            }
            initialized = true;
            System.out.println("SQLite база данных успешно инициализирована: " + getUrl());
        } catch (SQLException e) {
            throw new IllegalStateException("Ошибка инициализации БД: " + getUrl(), e);
        }
    }
}
