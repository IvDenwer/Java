package com.pharmacy.repository;

import com.pharmacy.db.DatabaseManager;
import com.pharmacy.model.Supplier;
import java.sql.*;
import java.util.*;

public class SupplierRepository {
    public Supplier create(Supplier supplier) {
        String sql = "INSERT INTO suppliers (name, contact_person, phone) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, supplier.getName());
            stmt.setString(2, supplier.getContactPerson());
            stmt.setString(3, supplier.getPhone());
            stmt.executeUpdate();
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) supplier.setId(rs.getLong(1));
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return supplier;
    }

    public Optional<Supplier> findById(Long id) {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT * FROM suppliers WHERE id=?")) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return Optional.empty();
    }

    public List<Supplier> findAll() {
        List<Supplier> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM suppliers")) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }

    public Optional<Supplier> update(Long id, Supplier updated) {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "UPDATE suppliers SET name=?, contact_person=?, phone=? WHERE id=?")) {
            stmt.setString(1, updated.getName());
            stmt.setString(2, updated.getContactPerson());
            stmt.setString(3, updated.getPhone());
            stmt.setLong(4, id);
            if (stmt.executeUpdate() > 0) {
                updated.setId(id);
                return Optional.of(updated);
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return Optional.empty();
    }

    public boolean delete(Long id) {
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement("DELETE FROM suppliers WHERE id=?")) {
            stmt.setLong(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    private Supplier map(ResultSet rs) throws SQLException {
        return new Supplier(rs.getLong("id"), rs.getString("name"),
                rs.getString("contact_person"), rs.getString("phone"));
    }
}