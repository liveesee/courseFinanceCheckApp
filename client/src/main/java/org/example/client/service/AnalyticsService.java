package org.example.client.service;

import org.example.client.model.UserSession;
import org.example.client.network.ServerClient;
import org.example.client.util.Protocol;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * Сервис для получения аналитических данных (графики и диаграммы)
 */
public class AnalyticsService {
    private static final Logger logger = LoggerFactory.getLogger(AnalyticsService.class);
    private final ServerClient serverClient;
    
    public AnalyticsService(ServerClient serverClient) {
        this.serverClient = serverClient;
    }
    
    /**
     * Получить расходы по категориям
     */
    public Map<String, Double> getExpensesByCategory(String startDate, String endDate) {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(
            Protocol.GET_EXPENSE_BY_CATEGORY,
            String.valueOf(userId),
            startDate,
            endDate
        );
        
        Map<String, Double> result = parseAnalyticsResponse(response);
        return result;
    }
    
    /**
     * Получить доходы по категориям
     */
    public Map<String, Double> getIncomeByCategory(String startDate, String endDate) {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(
            Protocol.GET_INCOME_BY_CATEGORY,
            String.valueOf(userId),
            startDate,
            endDate
        );
        
        Map<String, Double> result = parseAnalyticsResponse(response);
        return result;
    }
    
    private Map<String, Double> parseAnalyticsResponse(String response) {
        Map<String, Double> data = new HashMap<>();
        if (response != null && response.startsWith(Protocol.ANALYTICS_DATA)) {
            String[] parts = response.split("\\" + Protocol.DELIMITER, 2);
            if (parts.length > 1 && !parts[1].trim().isEmpty()) {
                String[] items = parts[1].split(";");
                for (String item : items) {
                    if (item != null && !item.trim().isEmpty()) {
                        String[] fields = item.split("\\" + Protocol.DELIMITER);
                        if (fields.length >= 2) {
                            try {
                                String category = fields[0].trim();
                                double amount = Double.parseDouble(fields[1].trim());
                                data.put(category, amount);
                            } catch (NumberFormatException e) {
                                logger.warn("Ошибка парсинга аналитических данных: {}", item, e);
                            }
                        }
                    }
                }
            }
        } else if (response != null && response.startsWith(Protocol.ERROR)) {
            logger.warn("Ошибка от сервера при получении аналитики: {}", response);
        }
        return data;
    }
}

