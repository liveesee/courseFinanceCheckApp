package org.example.server.service;

import org.example.server.database.dao.CategoryDAO;
import org.example.server.database.dao.TransactionDAO;
import org.example.server.model.Category;
import org.example.server.model.Transaction;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Сервис для предоставления аналитических данных (графики и диаграммы)
 */
public class AnalyticsService {
    private final TransactionDAO transactionDAO;
    private final CategoryDAO categoryDAO;
    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    
    public AnalyticsService(TransactionDAO transactionDAO, CategoryDAO categoryDAO) {
        this.transactionDAO = transactionDAO;
        this.categoryDAO = categoryDAO;
    }
    
    /**
     * Получить расходы по категориям (для круговой диаграммы)
     */
    public Map<String, Double> getExpensesByCategory(int userId, String startDate, String endDate) {
        Map<String, Double> expensesByCategory = new HashMap<>();
        List<Transaction> transactions = transactionDAO.findByUserId(userId);
        
        if (startDate == null || endDate == null || startDate.trim().isEmpty() || endDate.trim().isEmpty()) {
            return expensesByCategory;
        }
        
        LocalDate start;
        LocalDate end;
        try {
            start = LocalDate.parse(startDate, dateFormatter);
            end = LocalDate.parse(endDate, dateFormatter);
        } catch (Exception e) {
            return expensesByCategory;
        }
        
        Map<Integer, String> categoryNames = categoryDAO.findByUserId(userId).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName, (k1, k2) -> k1));
        
        // Обрабатываем все транзакции расходов в указанном диапазоне
        for (Transaction t : transactions) {
            // Проверяем тип транзакции
            if (t.getType() == null || !t.getType().equals("EXPENSE")) {
                continue;
            }
            
            // Проверяем дату транзакции
            if (t.getTransactionDate() == null) {
                continue;
            }
            
            LocalDate transDate = t.getTransactionDate().toLocalDate();
            
            // Сравниваем даты: транзакция должна быть в диапазоне [start, end] включительно
            if (transDate.isBefore(start) || transDate.isAfter(end)) {
                continue;
            }
            
            // Получаем название категории
            String categoryName = categoryNames.getOrDefault(t.getCategoryId(), "Unknown");
            
            // Суммируем суммы по категориям
            expensesByCategory.merge(categoryName, t.getAmount(), Double::sum);
        }
        
        return expensesByCategory;
    }
    
    /**
     * Получить доходы по категориям (для круговой диаграммы)
     */
    public Map<String, Double> getIncomeByCategory(int userId, String startDate, String endDate) {
        Map<String, Double> incomeByCategory = new HashMap<>();
        List<Transaction> transactions = transactionDAO.findByUserId(userId);
        
        if (startDate == null || endDate == null || startDate.trim().isEmpty() || endDate.trim().isEmpty()) {
            return incomeByCategory;
        }
        
        LocalDate start;
        LocalDate end;
        try {
            start = LocalDate.parse(startDate, dateFormatter);
            end = LocalDate.parse(endDate, dateFormatter);
        } catch (Exception e) {
            return incomeByCategory;
        }
        
        Map<Integer, String> categoryNames = categoryDAO.findByUserId(userId).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName, (k1, k2) -> k1));
        
        // Обрабатываем все транзакции доходов в указанном диапазоне
        for (Transaction t : transactions) {
            // Проверяем тип транзакции
            if (t.getType() == null || !t.getType().equals("INCOME")) {
                continue;
            }
            
            // Проверяем дату транзакции
            if (t.getTransactionDate() == null) {
                continue;
            }
            
            LocalDate transDate = t.getTransactionDate().toLocalDate();
            
            // Сравниваем даты: транзакция должна быть в диапазоне [start, end] включительно
            if (transDate.isBefore(start) || transDate.isAfter(end)) {
                continue;
            }
            
            // Получаем название категории
            String categoryName = categoryNames.getOrDefault(t.getCategoryId(), "Unknown");
            
            // Суммируем суммы по категориям
            incomeByCategory.merge(categoryName, t.getAmount(), Double::sum);
        }
        
        return incomeByCategory;
    }
    
    /**
     * Получить месячную статистику (для графика)
     */
    public Map<String, Map<String, Double>> getMonthlyStatistics(int userId, int months) {
        Map<String, Map<String, Double>> monthlyStats = new LinkedHashMap<>();
        List<Transaction> transactions = transactionDAO.findByUserId(userId);
        
        LocalDate now = LocalDate.now();
        for (int i = months - 1; i >= 0; i--) {
            LocalDate monthStart = now.minusMonths(i).withDayOfMonth(1);
            LocalDate monthEnd;
            
            // Для текущего месяца ограничиваем до сегодня, для остальных - до конца месяца
            if (monthStart.getYear() == now.getYear() && monthStart.getMonth() == now.getMonth()) {
                monthEnd = now;
            } else {
                monthEnd = monthStart.withDayOfMonth(monthStart.lengthOfMonth());
            }
            
            String monthKey = monthStart.format(DateTimeFormatter.ofPattern("yyyy-MM"));
            Map<String, Double> stats = new HashMap<>();
            stats.put("income", 0.0);
            stats.put("expense", 0.0);
            
            // Обрабатываем все транзакции в указанном месяце
            for (Transaction t : transactions) {
                // Проверяем тип транзакции
                if (t.getType() == null) {
                    continue;
                }
                
                // Проверяем дату транзакции
                if (t.getTransactionDate() == null) {
                    continue;
                }
                
                LocalDate transDate = t.getTransactionDate().toLocalDate();
                
                // Сравниваем даты: транзакция должна быть в диапазоне [monthStart, monthEnd] включительно
                if (transDate.isBefore(monthStart) || transDate.isAfter(monthEnd)) {
                    continue;
                }
                
                // Суммируем суммы по типу транзакции
                String key = t.getType().toLowerCase();
                stats.merge(key, t.getAmount(), Double::sum);
            }
            
            stats.put("balance", stats.get("income") - stats.get("expense"));
            monthlyStats.put(monthKey, stats);
        }
        
        return monthlyStats;
    }
    
    
    /**
     * Получить тренд расходов (для графика)
     */
    public Map<String, Double> getSpendingTrend(int userId, int days) {
        Map<String, Double> trend = new LinkedHashMap<>();
        List<Transaction> transactions = transactionDAO.findByUserId(userId);
        
        LocalDate now = LocalDate.now();
        for (int i = days - 1; i >= 0; i--) {
            LocalDate date = now.minusDays(i);
            String dateKey = date.format(dateFormatter);
            
            double totalExpense = transactions.stream()
                    .filter(t -> t.getType() != null && t.getType().equals("EXPENSE"))
                    .filter(t -> {
                        if (t.getTransactionDate() == null) return false;
                        LocalDate transDate = t.getTransactionDate().toLocalDate();
                        return transDate.equals(date);
                    })
                    .mapToDouble(Transaction::getAmount)
                    .sum();
            
            trend.put(dateKey, totalExpense);
        }
        
        return trend;
    }
}

