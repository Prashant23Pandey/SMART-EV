package com.smartev.repository;

import com.smartev.exception.DatabaseException;
import com.smartev.model.Payment;
import com.smartev.model.PaymentFactory;
import com.smartev.model.PaymentMethod;
import com.smartev.model.PaymentStatus;
import com.smartev.util.JdbcUtil;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC data-access for the {@code payments} table. */
@Repository
public class PaymentRepository {

    private final DataSource dataSource;

    public PaymentRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private Payment mapRow(ResultSet rs) throws SQLException {
        PaymentMethod method = PaymentMethod.valueOf(rs.getString("payment_method"));
        Payment p = PaymentFactory.create(method, rs.getInt("booking_id"), rs.getDouble("amount"));
        p.setPaymentId(rs.getInt("payment_id"));
        p.setPaymentStatus(PaymentStatus.valueOf(rs.getString("payment_status")));
        p.setPaymentDate(JdbcUtil.getLocalDateTime(rs, "payment_date"));
        p.setReference(JdbcUtil.getString(rs, "reference"));
        p.setInvoiceNumber(JdbcUtil.getString(rs, "invoice_number"));
        return p;
    }

    public int save(Payment p) {
        String sql = "INSERT INTO payments (booking_id, amount, payment_method, payment_status, payment_date, reference, invoice_number) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getBookingId());
            ps.setDouble(2, p.getAmount());
            ps.setString(3, p.getPaymentMethod().name());
            ps.setString(4, p.getPaymentStatus().name());
            ps.setTimestamp(5, JdbcUtil.toSqlTimestamp(p.getPaymentDate()));
            ps.setString(6, p.getReference());
            ps.setString(7, p.getInvoiceNumber() != null ? p.getInvoiceNumber() : "INV-" + System.currentTimeMillis());
            ps.executeUpdate();
            int id = JdbcUtil.getGeneratedKey(ps);
            p.setPaymentId(id);
            return id;
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while saving payment.", e);
        }
    }

    public Optional<Payment> findByBooking(int bookingId) {
        String sql = "SELECT * FROM payments WHERE booking_id = ? ORDER BY payment_id DESC";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while finding payment.", e);
        }
        return Optional.empty();
    }

    public List<Payment> findAll() {
        String sql = "SELECT * FROM payments ORDER BY payment_id DESC";
        List<Payment> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while listing payments.", e);
        }
        return list;
    }

    public void updateStatus(int paymentId, PaymentStatus status) {
        String sql = "UPDATE payments SET payment_status = ? WHERE payment_id = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, paymentId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while updating payment.", e);
        }
    }

    /** Total revenue from successful payments. */
    public double sumSuccessAmount() {
        String sql = "SELECT COALESCE(SUM(amount), 0) FROM payments WHERE payment_status = 'SUCCESS'";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return Math.round(rs.getDouble(1) * 100.0) / 100.0;
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while calculating revenue.", e);
        }
    }

    /** Today's revenue. */
    public double sumTodaySuccess() {
        String sql = "SELECT COALESCE(SUM(amount), 0) FROM payments WHERE payment_status = 'SUCCESS' "
                   + "AND CAST(payment_date AS DATE) = CURRENT_DATE";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return Math.round(rs.getDouble(1) * 100.0) / 100.0;
        } catch (SQLException e) {
            throw new DatabaseException("Unable to connect to database while calculating today's revenue.", e);
        }
    }
}
