package com.pharmacy.repository;

import com.pharmacy.db.DatabaseManager;
import com.pharmacy.model.Product;
import java.sql.*;
import java.util.*;

public class ProductRepository {
    public Product create(Product product) {
        String sql = "INSERT INTO products (name, price, quantity, supplier_id) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, product.getName());
            stmt.setDouble(2, product.getPrice());
            stmt.setInt(3, product.getQuantity());
            if (product.getSupplierId() != null) stmt.setLong(4, product.getSupplierId());
            else stmt.setNull(4, Types.INTEGER);
            stmt.executeUpdate();
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) product.setId(rs.getLong(1));
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return product;
    }

    public Optional<Product> findById(Long id) {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT * FROM products WHERE id=?")) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return Optional.empty();
    }

    public List<Product> findAll() {
        List<Product> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM products")) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }

    public Optional<Product> update(Long id, Product updated) {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "UPDATE products SET name=?, price=?, quantity=?, supplier_id=? WHERE id=?")) {
            stmt.setString(1, updated.getName());
            stmt.setDouble(2, updated.getPrice());
            stmt.setInt(3, updated.getQuantity());
            if (updated.getSupplierId() != null) stmt.setLong(4, updated.getSupplierId());
            else stmt.setNull(4, Types.INTEGER);
            stmt.setLong(5, id);
            if (stmt.executeUpdate() > 0) {
                updated.setId(id);
                return Optional.of(updated);
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return Optional.empty();
    }

    public boolean delete(Long id) {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement("DELETE FROM products WHERE id=?")) {
            stmt.setLong(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    public List<Product> findBySupplierId(Long supplierId) {
        List<Product> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT * FROM products WHERE supplier_id=?")) {
            stmt.setLong(1, supplierId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }

    private Product map(ResultSet rs) throws SQLException {
        Long supplierId = rs.getLong("supplier_id");
        if (rs.wasNull()) supplierId = null;
        return new Product(rs.getLong("id"), rs.getString("name"),
                rs.getDouble("price"), rs.getInt("quantity"), supplierId);
    }
}