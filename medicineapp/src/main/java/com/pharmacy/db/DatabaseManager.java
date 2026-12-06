package com.pharmacy.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    // Файл pharmacy.db будет создан в корне проекта
    private static final String URL = "jdbc:sqlite:pharmacy.db";

    public static Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(URL);
        // Включаем поддержку внешних ключей (иначе CASCADE не работает)
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    public static void initDatabase() {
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
            System.out.println("SQLite база данных успешно инициализирована.");
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка инициализации БД", e);
        }
    }
}