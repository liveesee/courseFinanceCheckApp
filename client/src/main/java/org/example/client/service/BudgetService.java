package org.example.client.service;

import org.example.client.model.UserSession;
import org.example.client.network.ServerClient;
import org.example.client.util.Protocol;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Сервис для работы с бюджетами
 */
public class BudgetService {
    private static final Logger logger = LoggerFactory.getLogger(BudgetService.class);
    private final ServerClient serverClient;
    
    public BudgetService(ServerClient serverClient) {
        this.serverClient = serverClient;
    }
    
    /**
     * Создать бюджет
     */
    public boolean createBudget(String name, String startDate, String endDate, 
                                double totalAmount, String currency, Integer categoryId) {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(
            Protocol.CREATE_BUDGET,
            String.valueOf(userId),
            name,
            startDate,
            endDate,
            String.valueOf(totalAmount),
            currency != null ? currency : "BYN",
            categoryId != null ? String.valueOf(categoryId) : ""
        );
        return response.startsWith(Protocol.OK);
    }
    
    /**
     * Получить все бюджеты
     */
    public List<BudgetDTO> getBudgets() {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(Protocol.GET_BUDGETS, String.valueOf(userId));
        
        List<BudgetDTO> budgets = new ArrayList<>();
        if (response != null && response.startsWith(Protocol.BUDGETS_LIST)) {
            String[] parts = response.split("\\" + Protocol.DELIMITER, 2);
            if (parts.length > 1 && !parts[1].trim().isEmpty()) {
                String data = parts[1];
                String[] items = data.split(";");
                for (String item : items) {
                    if (item != null && !item.trim().isEmpty()) {
                        String[] fields = item.split("\\" + Protocol.DELIMITER);
                        if (fields.length >= 6) {
                            try {
                                BudgetDTO budget = new BudgetDTO();
                                budget.setId(Integer.parseInt(fields[0].trim()));
                                budget.setName(fields[1].trim());
                                budget.setStartDate(fields[2].trim());
                                budget.setEndDate(fields[3].trim());
                                budget.setTotalAmount(Double.parseDouble(fields[4].trim()));
                                budget.setCurrency(fields[5].trim());
                                
                                // Парсим categoryId (может быть пустым)
                                if (fields.length >= 7 && !fields[6].trim().isEmpty()) {
                                    try {
                                        budget.setCategoryId(Integer.parseInt(fields[6].trim()));
                                    } catch (NumberFormatException e) {
                                        // categoryId может быть пустым
                                    }
                                }
                                
                                // Парсим spentAmount (может быть пустым)
                                if (fields.length >= 8 && !fields[7].trim().isEmpty()) {
                                    try {
                                        budget.setSpentAmount(Double.parseDouble(fields[7].trim()));
                                    } catch (NumberFormatException e) {
                                        // spentAmount может быть пустым
                                    }
                                }
                                
                                budgets.add(budget);
                            } catch (NumberFormatException e) {
                                // Пропускаем некорректные записи
                                continue;
                            }
                        }
                    }
                }
            }
        } else if (response != null && response.startsWith(Protocol.ERROR)) {
            logger.warn("Ошибка получения бюджетов: {}", response);
        }
        return budgets;
    }
    
    /**
     * Обновить бюджет
     */
    public boolean updateBudget(int budgetId, String name, String startDate, String endDate, 
                                double totalAmount, String currency, Integer categoryId) {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(
            Protocol.UPDATE_BUDGET,
            String.valueOf(userId),
            String.valueOf(budgetId),
            name,
            startDate,
            endDate,
            String.valueOf(totalAmount),
            currency != null ? currency : "BYN",
            categoryId != null ? String.valueOf(categoryId) : ""
        );
        return response.startsWith(Protocol.OK);
    }
    
    /**
     * Удалить бюджет
     */
    public boolean deleteBudget(int budgetId) {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(
            Protocol.DELETE_BUDGET,
            String.valueOf(userId),
            String.valueOf(budgetId)
        );
        return response.startsWith(Protocol.OK);
    }
    
    /**
     * DTO для бюджета
     */
    public static class BudgetDTO {
        private int id;
        private String name;
        private String startDate;
        private String endDate;
        private double totalAmount;
        private String currency;
        private Integer categoryId;
        private double spentAmount;
        
        // Getters and Setters
        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        
        public String getStartDate() { return startDate; }
        public void setStartDate(String startDate) { this.startDate = startDate; }
        
        public String getEndDate() { return endDate; }
        public void setEndDate(String endDate) { this.endDate = endDate; }
        
        public double getTotalAmount() { return totalAmount; }
        public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }
        
        public String getCurrency() { return currency; }
        public void setCurrency(String currency) { this.currency = currency; }
        
        public Integer getCategoryId() { return categoryId; }
        public void setCategoryId(Integer categoryId) { this.categoryId = categoryId; }
        
        public double getSpentAmount() { return spentAmount; }
        public void setSpentAmount(double spentAmount) { this.spentAmount = spentAmount; }
        
        /**
         * Вычислить прогресс заполнения бюджета (0.0 - 1.0)
         */
        public double getProgress() {
            if (totalAmount <= 0) return 0.0;
            double progress = spentAmount / totalAmount;
            return Math.min(1.0, Math.max(0.0, progress));
        }
    }
}

