package org.example.server.database.dao;

import org.example.server.database.DatabaseManager;
import org.example.server.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO для работы с пользователями
 */
public class UserDAO {
    private static final Logger logger = LoggerFactory.getLogger(UserDAO.class);
    private final DatabaseManager dbManager;
    
    public UserDAO(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }
    
    /**
     * Создать нового пользователя
     */
    public boolean createUser(User user) {
        String sql = "INSERT INTO users (username, email, password, role, default_currency) VALUES (?, ?, ?, ?, ?)";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, user.getUsername());
            pstmt.setString(2, user.getEmail());
            pstmt.setString(3, user.getPassword());
            pstmt.setString(4, user.getRole() != null ? user.getRole() : "USER");
            pstmt.setString(5, user.getDefaultCurrency() != null ? user.getDefaultCurrency() : "BYN");
            
                int rowsAffected = pstmt.executeUpdate();
                logger.info("Пользователь создан: {}", user.getUsername());
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при создании пользователя", e);
            return false;
        }
    }
    
    /**
     * Создать пользователя с явным указанием ID (для восстановления из резервной копии)
     */
    public boolean createUserWithId(User user) {
        String sql;
        boolean hasCreatedAt = user.getCreatedAt() != null;
        boolean hasDefaultCurrency = user.getDefaultCurrency() != null && !user.getDefaultCurrency().isEmpty();
        
        if (hasCreatedAt && hasDefaultCurrency) {
            sql = "INSERT INTO users (id, username, email, password, role, default_currency, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)";
        } else if (hasCreatedAt) {
            sql = "INSERT INTO users (id, username, email, password, role, created_at) VALUES (?, ?, ?, ?, ?, ?)";
        } else if (hasDefaultCurrency) {
            sql = "INSERT INTO users (id, username, email, password, role, default_currency) VALUES (?, ?, ?, ?, ?, ?)";
        } else {
            sql = "INSERT INTO users (id, username, email, password, role) VALUES (?, ?, ?, ?, ?)";
        }
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setInt(1, user.getId());
                pstmt.setString(2, user.getUsername());
                pstmt.setString(3, user.getEmail());
                pstmt.setString(4, user.getPassword());
                pstmt.setString(5, user.getRole() != null ? user.getRole() : "USER");
                int paramIndex = 6;
                if (hasDefaultCurrency) {
                    pstmt.setString(paramIndex++, user.getDefaultCurrency());
                }
                if (hasCreatedAt) {
                    pstmt.setTimestamp(paramIndex, java.sql.Timestamp.valueOf(user.getCreatedAt()));
                }
                
                int rowsAffected = pstmt.executeUpdate();
                
                // Обновляем AUTO_INCREMENT, чтобы следующий ID был больше текущего
                if (rowsAffected > 0) {
                    try (PreparedStatement updateAutoIncrement = conn.prepareStatement(
                            "ALTER TABLE users AUTO_INCREMENT = ?")) {
                        int nextId = Math.max(user.getId() + 1, getMaxId() + 1);
                        updateAutoIncrement.setInt(1, nextId);
                        updateAutoIncrement.executeUpdate();
                    }
                }
                
                logger.info("Пользователь создан с ID {}: {}", user.getId(), user.getUsername());
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при создании пользователя с ID", e);
            return false;
        }
    }
    
    /**
     * Получить максимальный ID пользователя
     */
    private int getMaxId() {
        String sql = "SELECT MAX(id) FROM users";
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении максимального ID", e);
        }
        return 0;
    }
    
    /**
     * Найти пользователя по username
     */
    public User findByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setString(1, username);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        return mapResultSetToUser(rs);
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при поиске пользователя по username", e);
        }
        return null;
    }
    
    /**
     * Найти пользователя по ID
     */
    public User findById(int id) {
        String sql = "SELECT * FROM users WHERE id = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setInt(1, id);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        return mapResultSetToUser(rs);
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при поиске пользователя по ID", e);
        }
        return null;
    }
    
    /**
     * Аутентификация пользователя
     */
    public User authenticate(String username, String password) {
        String sql = "SELECT * FROM users WHERE username = ? AND password = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setString(1, username);
                pstmt.setString(2, password);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        User user = mapResultSetToUser(rs);
                        logger.info("Пользователь аутентифицирован: {}", username);
                        return user;
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при аутентификации пользователя", e);
        }
        return null;
    }
    
    /**
     * Получить всех пользователей
     */
    public List<User> getAllUsers() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery()) {
                
                while (rs.next()) {
                    users.add(mapResultSetToUser(rs));
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении списка пользователей", e);
        }
        return users;
    }
    
    /**
     * Проверить существование пользователя по username
     */
    public boolean existsByUsername(String username) {
        return findByUsername(username) != null;
    }
    
    /**
     * Найти пользователя по email
     */
    public User findByEmail(String email) {
        String sql = "SELECT * FROM users WHERE email = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setString(1, email);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        return mapResultSetToUser(rs);
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при поиске пользователя по email", e);
        }
        return null;
    }
    
    /**
     * Проверить существование пользователя по email
     */
    public boolean existsByEmail(String email) {
        return findByEmail(email) != null;
    }
    
    /**
     * Подсчитать количество пользователей в базе данных
     */
    public int countUsers() {
        String sql = "SELECT COUNT(*) FROM users";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery()) {
                
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при подсчете пользователей", e);
        }
        return 0;
    }
    
    /**
     * Обновить пользователя
     */
    public boolean updateUser(User user) {
        // Всегда обновляем все поля, включая default_currency и created_at, если они установлены
        String sql = "UPDATE users SET username = ?, email = ?, password = ?, role = ?";
        boolean hasDefaultCurrency = user.getDefaultCurrency() != null && !user.getDefaultCurrency().isEmpty();
        boolean hasCreatedAt = user.getCreatedAt() != null;
        
        if (hasDefaultCurrency) {
            sql += ", default_currency = ?";
        }
        if (hasCreatedAt) {
            sql += ", created_at = ?";
        }
        sql += " WHERE id = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setString(1, user.getUsername());
                pstmt.setString(2, user.getEmail());
                pstmt.setString(3, user.getPassword());
                pstmt.setString(4, user.getRole() != null ? user.getRole() : "USER");
                int paramIndex = 5;
                if (hasDefaultCurrency) {
                    pstmt.setString(paramIndex++, user.getDefaultCurrency());
                }
                if (hasCreatedAt) {
                    pstmt.setTimestamp(paramIndex++, java.sql.Timestamp.valueOf(user.getCreatedAt()));
                }
                pstmt.setInt(paramIndex, user.getId());
                
                int rowsAffected = pstmt.executeUpdate();
                logger.info("Пользователь обновлен: {} (default_currency={}, created_at={})", 
                    user.getId(), hasDefaultCurrency ? user.getDefaultCurrency() : "null", 
                    hasCreatedAt ? user.getCreatedAt() : "null");
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при обновлении пользователя: userId={}, defaultCurrency={}", 
                user.getId(), user.getDefaultCurrency(), e);
            return false;
        }
    }
    
    /**
     * Обновить роль пользователя
     */
    public boolean updateUserRole(int userId, String role) {
        String sql = "UPDATE users SET role = ? WHERE id = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setString(1, role);
                pstmt.setInt(2, userId);
                
                int rowsAffected = pstmt.executeUpdate();
                logger.info("Роль пользователя {} обновлена на {}", userId, role);
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при обновлении роли пользователя", e);
            return false;
        }
    }
    
    /**
     * Удалить пользователя
     */
    public boolean deleteUser(int id) {
        String sql = "DELETE FROM users WHERE id = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setInt(1, id);
                
                int rowsAffected = pstmt.executeUpdate();
                logger.info("Пользователь удален: {}", id);
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при удалении пользователя", e);
            return false;
        }
    }
    
    /**
     * Маппинг ResultSet в объект User
     */
    private User mapResultSetToUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getInt("id"));
        user.setUsername(rs.getString("username"));
        user.setEmail(rs.getString("email"));
        user.setPassword(rs.getString("password"));
        // Если поле role существует в ResultSet, используем его, иначе USER по умолчанию
        try {
            user.setRole(rs.getString("role"));
        } catch (SQLException e) {
            user.setRole("USER");
        }
        // Получаем главную валюту
        try {
            String defaultCurrency = rs.getString("default_currency");
            user.setDefaultCurrency(defaultCurrency != null ? defaultCurrency : "BYN");
        } catch (SQLException e) {
            // Если поля default_currency нет, используем BYN по умолчанию
            user.setDefaultCurrency("BYN");
        }
        // Получаем дату создания
        try {
            java.sql.Timestamp timestamp = rs.getTimestamp("created_at");
            if (timestamp != null) {
                user.setCreatedAt(timestamp.toLocalDateTime());
            }
        } catch (SQLException e) {
            // Если поля created_at нет, оставляем null
        }
        return user;
    }
}

