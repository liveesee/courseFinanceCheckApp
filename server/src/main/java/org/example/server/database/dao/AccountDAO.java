package org.example.server.database.dao;

import org.example.server.database.DatabaseManager;
import org.example.server.model.Account;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO для работы со счетами пользователей
 */
public class AccountDAO {
    private static final Logger logger = LoggerFactory.getLogger(AccountDAO.class);
    private final DatabaseManager dbManager;
    
    public AccountDAO(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }
    
    /**
     * Создать новый счет
     */
    public boolean createAccount(Account account) {
        String sql = "INSERT INTO accounts (user_id, name, account_type, balance, currency) VALUES (?, ?, ?, ?, ?)";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setInt(1, account.getUserId());
                pstmt.setString(2, account.getName());
                pstmt.setString(3, account.getType());
                pstmt.setDouble(4, account.getBalance());
                pstmt.setString(5, account.getCurrency());
                
                int rowsAffected = pstmt.executeUpdate();
                logger.info("Счет создан: {} для пользователя {}", account.getName(), account.getUserId());
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при создании счета: userId={}, name={}, type={}, balance={}, currency={}", 
                    account.getUserId(), account.getName(), account.getType(), account.getBalance(), account.getCurrency(), e);
            return false;
        }
    }
    
    /**
     * Создать счет с явным указанием ID (для восстановления из резервной копии)
     */
    public boolean createAccountWithId(Account account) {
        String sql = "INSERT INTO accounts (id, user_id, name, account_type, balance, currency) VALUES (?, ?, ?, ?, ?, ?)";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setInt(1, account.getId());
                pstmt.setInt(2, account.getUserId());
                pstmt.setString(3, account.getName());
                pstmt.setString(4, account.getType());
                pstmt.setDouble(5, account.getBalance());
                pstmt.setString(6, account.getCurrency());
                
                int rowsAffected = pstmt.executeUpdate();
                
                // Обновляем AUTO_INCREMENT
                if (rowsAffected > 0) {
                    try (PreparedStatement updateAutoIncrement = conn.prepareStatement(
                            "ALTER TABLE accounts AUTO_INCREMENT = ?")) {
                        int nextId = Math.max(account.getId() + 1, getMaxId() + 1);
                        updateAutoIncrement.setInt(1, nextId);
                        updateAutoIncrement.executeUpdate();
                    }
                }
                
                logger.info("Счет создан с ID {}: {} для пользователя {}", account.getId(), account.getName(), account.getUserId());
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при создании счета с ID: accountId={}, userId={}, name={}", 
                    account.getId(), account.getUserId(), account.getName(), e);
            return false;
        }
    }
    
    /**
     * Получить максимальный ID счета
     */
    private int getMaxId() {
        String sql = "SELECT MAX(id) FROM accounts";
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении максимального ID счета", e);
        }
        return 0;
    }
    
    /**
     * Найти счет по ID
     */
    public Account findById(int id) {
        String sql = "SELECT * FROM accounts WHERE id = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setInt(1, id);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        return mapResultSetToAccount(rs);
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при поиске счета по ID", e);
        }
        return null;
    }
    
    /**
     * Получить все счета пользователя
     */
    public List<Account> findByUserId(int userId) {
        List<Account> accounts = new ArrayList<>();
        String sql = "SELECT * FROM accounts WHERE user_id = ? ORDER BY created_at DESC";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setInt(1, userId);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        accounts.add(mapResultSetToAccount(rs));
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении счетов пользователя", e);
        }
        return accounts;
    }
    
    /**
     * Обновить счет
     */
    public boolean updateAccount(Account account) {
        String sql = "UPDATE accounts SET name = ?, account_type = ?, balance = ?, currency = ? WHERE id = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setString(1, account.getName());
                pstmt.setString(2, account.getType());
                pstmt.setDouble(3, account.getBalance());
                pstmt.setString(4, account.getCurrency());
                pstmt.setInt(5, account.getId());
                
                int rowsAffected = pstmt.executeUpdate();
                logger.info("Счет обновлен: {}", account.getId());
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при обновлении счета", e);
            return false;
        }
    }
    
    /**
     * Обновить баланс счета
     */
    public boolean updateBalance(int accountId, double newBalance) {
        String sql = "UPDATE accounts SET balance = ? WHERE id = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setDouble(1, newBalance);
                pstmt.setInt(2, accountId);
                
                int rowsAffected = pstmt.executeUpdate();
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при обновлении баланса счета", e);
            return false;
        }
    }
    
    /**
     * Поиск счетов с фильтрацией и сортировкой
     */
    public List<Account> searchAccounts(int userId, String searchTerm, String sortBy, String sortOrder) {
        List<Account> accounts = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM accounts WHERE user_id = ?");
        
        if (searchTerm != null && !searchTerm.trim().isEmpty()) {
            sql.append(" AND (name LIKE ? OR account_type LIKE ?)");
        }
        
        // Валидация sortBy для предотвращения SQL injection
        String validSortBy = validateSortBy(sortBy);
        sql.append(" ORDER BY ").append(validSortBy);
        if ("DESC".equalsIgnoreCase(sortOrder)) {
            sql.append(" DESC");
        } else {
            sql.append(" ASC");
        }
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
                
                int paramIndex = 1;
                pstmt.setInt(paramIndex++, userId);
                
                if (searchTerm != null && !searchTerm.trim().isEmpty()) {
                    String searchPattern = "%" + searchTerm + "%";
                    pstmt.setString(paramIndex++, searchPattern);
                    pstmt.setString(paramIndex++, searchPattern);
                }
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        accounts.add(mapResultSetToAccount(rs));
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при поиске счетов: userId={}, searchTerm={}, sortBy={}, sortOrder={}", 
                    userId, searchTerm, sortBy, sortOrder, e);
        }
        return accounts;
    }
    
    /**
     * Удалить счет
     */
    public boolean deleteAccount(int id) {
        String sql = "DELETE FROM accounts WHERE id = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setInt(1, id);
                
                int rowsAffected = pstmt.executeUpdate();
                logger.info("Счет удален: {}", id);
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при удалении счета", e);
            return false;
        }
    }
    
    /**
     * Валидация имени колонки для сортировки
     */
    private String validateSortBy(String sortBy) {
        if (sortBy == null || sortBy.trim().isEmpty()) {
            return "created_at";
        }
        
        // Разрешенные колонки для сортировки
        String[] allowedColumns = {"id", "name", "account_type", "balance", "currency", "created_at"};
        String normalizedSortBy = sortBy.trim().toLowerCase();
        
        for (String col : allowedColumns) {
            if (col.equals(normalizedSortBy)) {
                return col;
            }
        }
        
        // По умолчанию сортируем по дате создания
        return "created_at";
    }
    
    /**
     * Маппинг ResultSet в объект Account
     */
    private Account mapResultSetToAccount(ResultSet rs) throws SQLException {
        Account account = new Account();
        account.setId(rs.getInt("id"));
        account.setUserId(rs.getInt("user_id"));
        account.setName(rs.getString("name"));
        account.setType(rs.getString("account_type"));
        account.setBalance(rs.getDouble("balance"));
        account.setCurrency(rs.getString("currency"));
        return account;
    }
}
