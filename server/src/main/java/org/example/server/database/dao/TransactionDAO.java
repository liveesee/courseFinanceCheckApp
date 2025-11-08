package org.example.server.database.dao;

import org.example.server.database.DatabaseManager;
import org.example.server.model.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO для работы с транзакциями
 */
public class TransactionDAO {
    private static final Logger logger = LoggerFactory.getLogger(TransactionDAO.class);
    private final DatabaseManager dbManager;
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    public TransactionDAO(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }
    
    /**
     * Создать новую транзакцию
     */
    public boolean createTransaction(Transaction transaction) {
        String sql = "INSERT INTO transactions (user_id, account_id, category_id, type, amount, description, transaction_date) VALUES (?, ?, ?, ?, ?, ?, ?)";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setInt(1, transaction.getUserId());
                pstmt.setInt(2, transaction.getAccountId());
                pstmt.setInt(3, transaction.getCategoryId());
                pstmt.setString(4, transaction.getType());
                pstmt.setDouble(5, transaction.getAmount());
                pstmt.setString(6, transaction.getDescription());
                
                String dateStr = transaction.getTransactionDate() != null 
                        ? transaction.getTransactionDate().format(formatter)
                        : LocalDateTime.now().format(formatter);
                pstmt.setString(7, dateStr);
                
                int rowsAffected = pstmt.executeUpdate();
                logger.info("Транзакция создана: {} {} для пользователя {}", 
                        transaction.getType(), transaction.getAmount(), transaction.getUserId());
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при создании транзакции: userId={}, accountId={}, categoryId={}, type={}, amount={}", 
                    transaction.getUserId(), transaction.getAccountId(), transaction.getCategoryId(), 
                    transaction.getType(), transaction.getAmount(), e);
            return false;
        }
    }
    
    /**
     * Создать транзакцию с явным указанием ID (для восстановления из резервной копии)
     */
    public boolean createTransactionWithId(Transaction transaction) {
        String sql = "INSERT INTO transactions (id, user_id, account_id, category_id, type, amount, description, transaction_date) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setInt(1, transaction.getId());
                pstmt.setInt(2, transaction.getUserId());
                pstmt.setInt(3, transaction.getAccountId());
                pstmt.setInt(4, transaction.getCategoryId());
                pstmt.setString(5, transaction.getType());
                pstmt.setDouble(6, transaction.getAmount());
                pstmt.setString(7, transaction.getDescription());
                
                String dateStr = transaction.getTransactionDate() != null 
                        ? transaction.getTransactionDate().format(formatter)
                        : LocalDateTime.now().format(formatter);
                pstmt.setString(8, dateStr);
                
                int rowsAffected = pstmt.executeUpdate();
                
                // Обновляем AUTO_INCREMENT
                if (rowsAffected > 0) {
                    try (PreparedStatement updateAutoIncrement = conn.prepareStatement(
                            "ALTER TABLE transactions AUTO_INCREMENT = ?")) {
                        int nextId = Math.max(transaction.getId() + 1, getMaxId() + 1);
                        updateAutoIncrement.setInt(1, nextId);
                        updateAutoIncrement.executeUpdate();
                    }
                }
                
                logger.info("Транзакция создана с ID {}: {} {} для пользователя {}", 
                        transaction.getId(), transaction.getType(), transaction.getAmount(), transaction.getUserId());
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при создании транзакции с ID: transactionId={}, userId={}, accountId={}, categoryId={}", 
                    transaction.getId(), transaction.getUserId(), transaction.getAccountId(), transaction.getCategoryId(), e);
            return false;
        }
    }
    
    /**
     * Получить максимальный ID транзакции
     */
    private int getMaxId() {
        String sql = "SELECT MAX(id) FROM transactions";
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении максимального ID транзакции", e);
        }
        return 0;
    }
    
    /**
     * Найти транзакцию по ID
     */
    public Transaction findById(int id) {
        String sql = "SELECT * FROM transactions WHERE id = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setInt(1, id);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        return mapResultSetToTransaction(rs);
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при поиске транзакции по ID", e);
        }
        return null;
    }
    
    /**
     * Получить все транзакции пользователя
     */
    public List<Transaction> findByUserId(int userId) {
        List<Transaction> transactions = new ArrayList<>();
        String sql = "SELECT * FROM transactions WHERE user_id = ? ORDER BY transaction_date DESC";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setInt(1, userId);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        transactions.add(mapResultSetToTransaction(rs));
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении транзакций пользователя", e);
        }
        return transactions;
    }
    
    /**
     * Получить транзакции по счету
     */
    public List<Transaction> findByAccountId(int accountId) {
        List<Transaction> transactions = new ArrayList<>();
        String sql = "SELECT * FROM transactions WHERE account_id = ? ORDER BY transaction_date DESC";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setInt(1, accountId);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        transactions.add(mapResultSetToTransaction(rs));
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении транзакций по счету", e);
        }
        return transactions;
    }
    
    /**
     * Получить транзакции по категории
     */
    public List<Transaction> findByCategoryId(int categoryId) {
        List<Transaction> transactions = new ArrayList<>();
        String sql = "SELECT * FROM transactions WHERE category_id = ? ORDER BY transaction_date DESC";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setInt(1, categoryId);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        transactions.add(mapResultSetToTransaction(rs));
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении транзакций по категории", e);
        }
        return transactions;
    }
    
    /**
     * Получить сумму транзакций по категории за период
     */
    public double getTotalByCategoryAndPeriod(int categoryId, String startDate, String endDate) {
        String sql = "SELECT COALESCE(SUM(amount), 0) as total FROM transactions WHERE category_id = ? AND transaction_date >= ? AND transaction_date <= ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setInt(1, categoryId);
                pstmt.setString(2, startDate);
                pstmt.setString(3, endDate);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        return rs.getDouble("total");
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при подсчете суммы транзакций", e);
        }
        return 0.0;
    }
    
    /**
     * Обновить транзакцию
     */
    public boolean updateTransaction(Transaction transaction) {
        String sql = "UPDATE transactions SET account_id = ?, category_id = ?, type = ?, amount = ?, description = ?, transaction_date = ? WHERE id = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setInt(1, transaction.getAccountId());
                pstmt.setInt(2, transaction.getCategoryId());
                pstmt.setString(3, transaction.getType());
                pstmt.setDouble(4, transaction.getAmount());
                pstmt.setString(5, transaction.getDescription());
                
                String dateStr = transaction.getTransactionDate() != null 
                        ? transaction.getTransactionDate().format(formatter)
                        : LocalDateTime.now().format(formatter);
                pstmt.setString(6, dateStr);
                pstmt.setInt(7, transaction.getId());
                
                int rowsAffected = pstmt.executeUpdate();
                logger.info("Транзакция обновлена: {}", transaction.getId());
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при обновлении транзакции", e);
            return false;
        }
    }
    
    /**
     * Удалить транзакцию
     */
    public boolean deleteTransaction(int id) {
        String sql = "DELETE FROM transactions WHERE id = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setInt(1, id);
                
                int rowsAffected = pstmt.executeUpdate();
                logger.info("Транзакция удалена: {}", id);
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при удалении транзакции", e);
            return false;
        }
    }
    
    /**
     * Маппинг ResultSet в объект Transaction
     */
    private Transaction mapResultSetToTransaction(ResultSet rs) throws SQLException {
        Transaction transaction = new Transaction();
        transaction.setId(rs.getInt("id"));
        transaction.setUserId(rs.getInt("user_id"));
        transaction.setAccountId(rs.getInt("account_id"));
        transaction.setCategoryId(rs.getInt("category_id"));
        transaction.setType(rs.getString("type"));
        transaction.setAmount(rs.getDouble("amount"));
        transaction.setDescription(rs.getString("description"));
        
        String timestampStr = rs.getString("transaction_date");
        if (timestampStr != null) {
            transaction.setTransactionDate(LocalDateTime.parse(timestampStr, formatter));
        }
        
        return transaction;
    }
}
