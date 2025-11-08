package org.example.server.database.dao;

import org.example.server.database.DatabaseManager;
import org.example.server.model.Category;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO для работы с категориями расходов/доходов
 */
public class CategoryDAO {
    private static final Logger logger = LoggerFactory.getLogger(CategoryDAO.class);
    private final DatabaseManager dbManager;
    
    public CategoryDAO(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }
    
    /**
     * Создать новую категорию
     */
    public boolean createCategory(Category category) {
        String sql = "INSERT INTO categories (user_id, name, type, description) VALUES (?, ?, ?, ?)";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setInt(1, category.getUserId());
                pstmt.setString(2, category.getName());
                pstmt.setString(3, category.getType());
                pstmt.setString(4, category.getDescription());
                
                int rowsAffected = pstmt.executeUpdate();
                logger.info("Категория создана: {} для пользователя {}", category.getName(), category.getUserId());
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при создании категории: userId={}, name={}, type={}, description={}", 
                    category.getUserId(), category.getName(), category.getType(), category.getDescription(), e);
            return false;
        }
    }
    
    /**
     * Создать категорию с явным указанием ID (для восстановления из резервной копии)
     */
    public boolean createCategoryWithId(Category category) {
        String sql = "INSERT INTO categories (id, user_id, name, type, description) VALUES (?, ?, ?, ?, ?)";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setInt(1, category.getId());
                pstmt.setInt(2, category.getUserId());
                pstmt.setString(3, category.getName());
                pstmt.setString(4, category.getType());
                pstmt.setString(5, category.getDescription());
                
                int rowsAffected = pstmt.executeUpdate();
                
                // Обновляем AUTO_INCREMENT
                if (rowsAffected > 0) {
                    try (PreparedStatement updateAutoIncrement = conn.prepareStatement(
                            "ALTER TABLE categories AUTO_INCREMENT = ?")) {
                        int nextId = Math.max(category.getId() + 1, getMaxId() + 1);
                        updateAutoIncrement.setInt(1, nextId);
                        updateAutoIncrement.executeUpdate();
                    }
                }
                
                logger.info("Категория создана с ID {}: {} для пользователя {}", category.getId(), category.getName(), category.getUserId());
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при создании категории с ID: categoryId={}, userId={}, name={}", 
                    category.getId(), category.getUserId(), category.getName(), e);
            return false;
        }
    }
    
    /**
     * Получить максимальный ID категории
     */
    private int getMaxId() {
        String sql = "SELECT MAX(id) FROM categories";
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении максимального ID категории", e);
        }
        return 0;
    }
    
    /**
     * Найти категорию по ID
     */
    public Category findById(int id) {
        String sql = "SELECT * FROM categories WHERE id = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setInt(1, id);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        return mapResultSetToCategory(rs);
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при поиске категории по ID", e);
        }
        return null;
    }
    
    /**
     * Получить все категории пользователя
     */
    public List<Category> findByUserId(int userId) {
        List<Category> categories = new ArrayList<>();
        String sql = "SELECT * FROM categories WHERE user_id = ? ORDER BY name";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setInt(1, userId);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        categories.add(mapResultSetToCategory(rs));
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении категорий пользователя", e);
        }
        return categories;
    }
    
    /**
     * Получить категории по типу (INCOME или EXPENSE)
     */
    public List<Category> findByUserIdAndType(int userId, String type) {
        List<Category> categories = new ArrayList<>();
        String sql = "SELECT * FROM categories WHERE user_id = ? AND type = ? ORDER BY name";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setInt(1, userId);
                pstmt.setString(2, type);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        categories.add(mapResultSetToCategory(rs));
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении категорий по типу", e);
        }
        return categories;
    }
    
    /**
     * Обновить категорию
     */
    public boolean updateCategory(Category category) {
        String sql = "UPDATE categories SET name = ?, type = ?, description = ? WHERE id = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setString(1, category.getName());
                pstmt.setString(2, category.getType());
                pstmt.setString(3, category.getDescription());
                pstmt.setInt(4, category.getId());
                
                int rowsAffected = pstmt.executeUpdate();
                logger.info("Категория обновлена: {}", category.getId());
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при обновлении категории", e);
            return false;
        }
    }
    
    /**
     * Удалить категорию
     */
    public boolean deleteCategory(int id) {
        String sql = "DELETE FROM categories WHERE id = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setInt(1, id);
                
                int rowsAffected = pstmt.executeUpdate();
                logger.info("Категория удалена: {}", id);
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при удалении категории", e);
            return false;
        }
    }
    
    /**
     * Маппинг ResultSet в объект Category
     */
    private Category mapResultSetToCategory(ResultSet rs) throws SQLException {
        Category category = new Category();
        category.setId(rs.getInt("id"));
        category.setUserId(rs.getInt("user_id"));
        category.setName(rs.getString("name"));
        category.setType(rs.getString("type"));
        category.setDescription(rs.getString("description"));
        return category;
    }
}
