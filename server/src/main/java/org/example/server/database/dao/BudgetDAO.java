package org.example.server.database.dao;

import org.example.server.database.DatabaseManager;
import org.example.server.model.Budget;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO для работы с бюджетами
 */
public class BudgetDAO {
    private static final Logger logger = LoggerFactory.getLogger(BudgetDAO.class);
    private final DatabaseManager dbManager;
    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    
    public BudgetDAO(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }
    
    /**
     * Создать новый бюджет
     */
    public boolean createBudget(Budget budget) {
        String sql = "INSERT INTO budgets (user_id, name, start_date, end_date, total_amount, currency, category_id) VALUES (?, ?, ?, ?, ?, ?, ?)";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setInt(1, budget.getUserId());
                pstmt.setString(2, budget.getName());
                pstmt.setString(3, budget.getStartDate().format(dateFormatter));
                pstmt.setString(4, budget.getEndDate().format(dateFormatter));
                pstmt.setDouble(5, budget.getTotalAmount());
                pstmt.setString(6, budget.getCurrency());
                if (budget.getCategoryId() != null) {
                    pstmt.setInt(7, budget.getCategoryId());
                } else {
                    pstmt.setNull(7, java.sql.Types.INTEGER);
                }
                
                int rowsAffected = pstmt.executeUpdate();
                logger.info("Бюджет создан: {} для пользователя {}", budget.getName(), budget.getUserId());
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при создании бюджета: userId={}, name={}, startDate={}, endDate={}, totalAmount={}, currency={}", 
                    budget.getUserId(), budget.getName(), budget.getStartDate(), budget.getEndDate(), 
                    budget.getTotalAmount(), budget.getCurrency(), e);
            return false;
        }
    }
    
    /**
     * Создать бюджет с явным указанием ID (для восстановления из резервной копии)
     */
    public boolean createBudgetWithId(Budget budget) {
        String sql = "INSERT INTO budgets (id, user_id, name, start_date, end_date, total_amount, currency, category_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setInt(1, budget.getId());
                pstmt.setInt(2, budget.getUserId());
                pstmt.setString(3, budget.getName());
                pstmt.setString(4, budget.getStartDate().format(dateFormatter));
                pstmt.setString(5, budget.getEndDate().format(dateFormatter));
                pstmt.setDouble(6, budget.getTotalAmount());
                pstmt.setString(7, budget.getCurrency());
                if (budget.getCategoryId() != null) {
                    pstmt.setInt(8, budget.getCategoryId());
                } else {
                    pstmt.setNull(8, java.sql.Types.INTEGER);
                }
                
                int rowsAffected = pstmt.executeUpdate();
                
                // Обновляем AUTO_INCREMENT
                if (rowsAffected > 0) {
                    try (PreparedStatement updateAutoIncrement = conn.prepareStatement(
                            "ALTER TABLE budgets AUTO_INCREMENT = ?")) {
                        int nextId = Math.max(budget.getId() + 1, getMaxId() + 1);
                        updateAutoIncrement.setInt(1, nextId);
                        updateAutoIncrement.executeUpdate();
                    }
                }
                
                logger.info("Бюджет создан с ID {}: {} для пользователя {}", budget.getId(), budget.getName(), budget.getUserId());
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при создании бюджета с ID: budgetId={}, userId={}, name={}", 
                    budget.getId(), budget.getUserId(), budget.getName(), e);
            return false;
        }
    }
    
    /**
     * Получить максимальный ID бюджета
     */
    private int getMaxId() {
        String sql = "SELECT MAX(id) FROM budgets";
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении максимального ID бюджета", e);
        }
        return 0;
    }
    
    /**
     * Найти бюджет по ID
     */
    public Budget findById(int id) {
        String sql = "SELECT * FROM budgets WHERE id = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setInt(1, id);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        return mapResultSetToBudget(rs);
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при поиске бюджета по ID", e);
        }
        return null;
    }
    
    /**
     * Получить все бюджеты пользователя
     */
    public List<Budget> findByUserId(int userId) {
        List<Budget> budgets = new ArrayList<>();
        String sql = "SELECT * FROM budgets WHERE user_id = ? ORDER BY start_date DESC";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setInt(1, userId);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        budgets.add(mapResultSetToBudget(rs));
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении бюджетов пользователя", e);
        }
        return budgets;
    }
    
    /**
     * Получить активные бюджеты пользователя (текущая дата в пределах периода)
     */
    public List<Budget> findActiveBudgets(int userId) {
        List<Budget> budgets = new ArrayList<>();
        String currentDate = LocalDate.now().format(dateFormatter);
        String sql = "SELECT * FROM budgets WHERE user_id = ? AND start_date <= ? AND end_date >= ? ORDER BY start_date DESC";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setInt(1, userId);
                pstmt.setString(2, currentDate);
                pstmt.setString(3, currentDate);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        budgets.add(mapResultSetToBudget(rs));
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении активных бюджетов", e);
        }
        return budgets;
    }
    
    /**
     * Обновить бюджет
     */
    public boolean updateBudget(Budget budget) {
        String sql = "UPDATE budgets SET name = ?, start_date = ?, end_date = ?, total_amount = ?, currency = ?, category_id = ? WHERE id = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setString(1, budget.getName());
                pstmt.setString(2, budget.getStartDate().format(dateFormatter));
                pstmt.setString(3, budget.getEndDate().format(dateFormatter));
                pstmt.setDouble(4, budget.getTotalAmount());
                pstmt.setString(5, budget.getCurrency());
                if (budget.getCategoryId() != null) {
                    pstmt.setInt(6, budget.getCategoryId());
                } else {
                    pstmt.setNull(6, java.sql.Types.INTEGER);
                }
                pstmt.setInt(7, budget.getId());
                
                int rowsAffected = pstmt.executeUpdate();
                logger.info("Бюджет обновлен: {}", budget.getId());
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при обновлении бюджета", e);
            return false;
        }
    }
    
    /**
     * Удалить бюджет
     */
    public boolean deleteBudget(int id) {
        String sql = "DELETE FROM budgets WHERE id = ?";
        
        try {
            Connection conn = dbManager.getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
                pstmt.setInt(1, id);
                
                int rowsAffected = pstmt.executeUpdate();
                logger.info("Бюджет удален: {}", id);
                return rowsAffected > 0;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при удалении бюджета", e);
            return false;
        }
    }
    
    /**
     * Маппинг ResultSet в объект Budget
     */
    private Budget mapResultSetToBudget(ResultSet rs) throws SQLException {
        Budget budget = new Budget();
        budget.setId(rs.getInt("id"));
        budget.setUserId(rs.getInt("user_id"));
        budget.setName(rs.getString("name"));
        
        String startDateStr = rs.getString("start_date");
        if (startDateStr != null) {
            budget.setStartDate(LocalDate.parse(startDateStr, dateFormatter));
        }
        
        String endDateStr = rs.getString("end_date");
        if (endDateStr != null) {
            budget.setEndDate(LocalDate.parse(endDateStr, dateFormatter));
        }
        
        budget.setTotalAmount(rs.getDouble("total_amount"));
        budget.setCurrency(rs.getString("currency"));
        
        int categoryId = rs.getInt("category_id");
        if (!rs.wasNull()) {
            budget.setCategoryId(categoryId);
        }
        
        return budget;
    }
    
    /**
     * Получить сумму транзакций по категории за период бюджета
     */
    public double getSpentAmountByCategory(int categoryId, LocalDate startDate, LocalDate endDate) {
        // Используем TransactionDAO для получения суммы
        // Этот метод будет вызываться из RequestHandler
        return 0.0; // Временная заглушка, логика будет в RequestHandler
    }
}
