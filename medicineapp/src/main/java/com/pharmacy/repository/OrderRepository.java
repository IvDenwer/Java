package com.pharmacy.repository;

import com.pharmacy.db.DatabaseManager;
import com.pharmacy.model.Order;
import com.pharmacy.model.OrderStatus;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class OrderRepository {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    public Order create(Order order) {
        String sql = "INSERT INTO orders (customer_id, status, total_amount, delivery_address, created_at) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, order.getCustomerId());
            stmt.setString(2, order.getStatus().name());
            stmt.setDouble(3, order.getTotalAmount());
            stmt.setString(4, order.getDeliveryAddress());
            stmt.setString(5, order.getCreatedAt().format(FMT));
            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    order.setId(rs.getLong(1));
                    saveOrderProducts(conn, order.getId(), order.getProductIds());
                }
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return order;
    }

    public Optional<Order> findById(Long id) {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT * FROM orders WHERE id=?")) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Order o = map(rs);
                    o.setProductIds(loadOrderProducts(conn, id));
                    return Optional.of(o);
                }
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return Optional.empty();
    }

    public List<Order> findAll() {
        List<Order> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM orders")) {
            while (rs.next()) {
                Order o = map(rs);
                o.setProductIds(loadOrderProducts(conn, o.getId()));
                list.add(o);
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }

    public Optional<Order> update(Long id, Order updated) {
        String sql = "UPDATE orders SET customer_id=?, status=?, total_amount=?, delivery_address=? WHERE id=?";
        try (Connection conn = DatabaseManager.getConnection()) {
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setLong(1, updated.getCustomerId());
                stmt.setString(2, updated.getStatus().name());
                stmt.setDouble(3, updated.getTotalAmount());
                stmt.setString(4, updated.getDeliveryAddress());
                stmt.setLong(5, id);
                if (stmt.executeUpdate() > 0) {
                    saveOrderProducts(conn, id, updated.getProductIds());
                    updated.setId(id);
                    return Optional.of(updated);
                }
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return Optional.empty();
    }

    public boolean delete(Long id) {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement("DELETE FROM orders WHERE id=?")) {
            stmt.setLong(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    public List<Order> findByCustomerId(Long customerId) {
        List<Order> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT * FROM orders WHERE customer_id=?")) {
            stmt.setLong(1, customerId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Order o = map(rs);
                    o.setProductIds(loadOrderProducts(conn, o.getId()));
                    list.add(o);
                }
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }

    public List<Order> findByStatus(OrderStatus status) {
        List<Order> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT * FROM orders WHERE status=?")) {
            stmt.setString(1, status.name());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Order o = map(rs);
                    o.setProductIds(loadOrderProducts(conn, o.getId()));
                    list.add(o);
                }
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }

    private void saveOrderProducts(Connection conn, Long orderId, List<Long> productIds) throws SQLException {
        try (PreparedStatement del = conn.prepareStatement("DELETE FROM order_products WHERE order_id=?")) {
            del.setLong(1, orderId);
            del.executeUpdate();
        }
        if (productIds != null && !productIds.isEmpty()) {
            try (PreparedStatement ins = conn.prepareStatement(
                    "INSERT INTO order_products (order_id, product_id) VALUES (?, ?)")) {
                for (Long pid : productIds) {
                    ins.setLong(1, orderId);
                    ins.setLong(2, pid);
                    ins.addBatch();
                }
                ins.executeBatch();
            }
        }
    }

    private List<Long> loadOrderProducts(Connection conn, Long orderId) throws SQLException {
        List<Long> ids = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT product_id FROM order_products WHERE order_id=?")) {
            stmt.setLong(1, orderId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) ids.add(rs.getLong("product_id"));
            }
        }
        return ids;
    }

    private Order map(ResultSet rs) throws SQLException {
        Order o = new Order();
        o.setId(rs.getLong("id"));
        o.setCustomerId(rs.getLong("customer_id"));
        o.setStatus(OrderStatus.valueOf(rs.getString("status")));
        o.setTotalAmount(rs.getDouble("total_amount"));
        o.setDeliveryAddress(rs.getString("delivery_address"));
        o.setCreatedAt(LocalDateTime.parse(rs.getString("created_at"), FMT));
        return o;
    }
}