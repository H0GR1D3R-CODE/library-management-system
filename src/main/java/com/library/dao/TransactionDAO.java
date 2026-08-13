package com.library.dao;

import com.library.model.Transaction;
import com.library.model.TransactionStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Handles all JDBC access to the transactions table. Queries that list
 * transactions join in the book title and member name for display
 * purposes, since the console UI almost always wants those together.
 */
public class TransactionDAO {

    private final Connection connection;

    public TransactionDAO(Connection connection) {
        this.connection = connection;
    }

    public Transaction insert(Transaction tx) {
        String sql = """
                INSERT INTO transactions (book_id, member_id, issue_date, due_date, return_date, fine_amount, status)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, tx.getBookId());
            ps.setInt(2, tx.getMemberId());
            ps.setString(3, tx.getIssueDate().toString());
            ps.setString(4, tx.getDueDate().toString());
            ps.setString(5, tx.getReturnDate() != null ? tx.getReturnDate().toString() : null);
            ps.setDouble(6, tx.getFineAmount());
            ps.setString(7, tx.getStatus().name());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    tx.setId(keys.getInt(1));
                }
            }
            return tx;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to insert transaction", e);
        }
    }

    public boolean update(Transaction tx) {
        String sql = """
                UPDATE transactions SET return_date = ?, fine_amount = ?, status = ?
                WHERE id = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, tx.getReturnDate() != null ? tx.getReturnDate().toString() : null);
            ps.setDouble(2, tx.getFineAmount());
            ps.setString(3, tx.getStatus().name());
            ps.setInt(4, tx.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update transaction id " + tx.getId(), e);
        }
    }

    public Optional<Transaction> findById(int id) {
        String sql = baseSelect() + " WHERE t.id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch transaction id " + id, e);
        }
    }

    /** Currently issued (not yet returned) transactions for a given book. */
    public List<Transaction> findActiveByBook(int bookId) {
        String sql = baseSelect() + " WHERE t.book_id = ? AND t.status = 'ISSUED'";
        return queryList(sql, bookId);
    }

    public List<Transaction> findByMember(int memberId) {
        String sql = baseSelect() + " WHERE t.member_id = ? ORDER BY t.issue_date DESC";
        return queryList(sql, memberId);
    }

    public List<Transaction> findAll() {
        String sql = baseSelect() + " ORDER BY t.issue_date DESC";
        List<Transaction> list = new ArrayList<>();
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch transactions", e);
        }
    }

    public List<Transaction> findOverdue(LocalDate today) {
        String sql = baseSelect() + " WHERE t.status = 'ISSUED' AND t.due_date < ? ORDER BY t.due_date";
        List<Transaction> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, today.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch overdue transactions", e);
        }
    }

    private List<Transaction> queryList(String sql, int param) {
        List<Transaction> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to query transactions", e);
        }
    }

    private String baseSelect() {
        return """
                SELECT t.*, b.title AS book_title, m.name AS member_name
                FROM transactions t
                JOIN books b ON b.id = t.book_id
                JOIN members m ON m.id = t.member_id
                """;
    }

    private Transaction mapRow(ResultSet rs) throws SQLException {
        String returnDateStr = rs.getString("return_date");
        Transaction tx = new Transaction(
                rs.getInt("id"),
                rs.getInt("book_id"),
                rs.getInt("member_id"),
                LocalDate.parse(rs.getString("issue_date")),
                LocalDate.parse(rs.getString("due_date")),
                returnDateStr != null ? LocalDate.parse(returnDateStr) : null,
                rs.getDouble("fine_amount"),
                TransactionStatus.valueOf(rs.getString("status"))
        );
        tx.setBookTitle(rs.getString("book_title"));
        tx.setMemberName(rs.getString("member_name"));
        return tx;
    }
}
