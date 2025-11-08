package org.example.client.service;

import org.example.client.model.UserSession;
import org.example.client.network.ServerClient;
import org.example.client.util.Protocol;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Сервис для работы с транзакциями
 */
public class TransactionService {
    private static final Logger logger = LoggerFactory.getLogger(TransactionService.class);
    private final ServerClient serverClient;
    
    public TransactionService(ServerClient serverClient) {
        this.serverClient = serverClient;
    }
    
    /**
     * Создать транзакцию
     */
    public boolean createTransaction(int accountId, int categoryId, double amount, 
                                    String type, String description, java.time.LocalDate date) {
        int userId = UserSession.getInstance().getUserId();
        String dateStr = date != null ? date.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")) : java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String response = serverClient.sendRequest(
            Protocol.CREATE_TRANSACTION,
            String.valueOf(userId),
            String.valueOf(accountId),
            String.valueOf(categoryId),
            String.valueOf(amount),
            type,
            description != null ? description : "",
            dateStr
        );
        return response.startsWith(Protocol.OK);
    }
    
    /**
     * Получить все транзакции
     */
    public List<TransactionDTO> getTransactions() {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(Protocol.GET_TRANSACTIONS, String.valueOf(userId));
        
        return parseTransactionsResponse(response);
    }
    
    /**
     * Получить транзакции по счету
     */
    public List<TransactionDTO> getTransactionsByAccount(int accountId) {
        String response = serverClient.sendRequest(
            Protocol.GET_TRANSACTIONS_BY_ACCOUNT,
            String.valueOf(accountId)
        );
        return parseTransactionsResponse(response);
    }
    
    /**
     * Получить транзакции за период
     */
    public List<TransactionDTO> getTransactionsByDateRange(String startDate, String endDate) {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(
            Protocol.GET_TRANSACTIONS_BY_DATE_RANGE,
            String.valueOf(userId),
            startDate,
            endDate
        );
        return parseTransactionsResponse(response);
    }
    
    /**
     * Фильтрация транзакций
     */
    public List<TransactionDTO> filterTransactions(String categoryId, String type, 
                                                   String startDate, String endDate) {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(
            Protocol.FILTER_TRANSACTIONS,
            String.valueOf(userId),
            categoryId != null ? categoryId : "",
            type != null ? type : "",
            startDate != null ? startDate : "",
            endDate != null ? endDate : ""
        );
        return parseTransactionsResponse(response);
    }
    
    /**
     * Удалить транзакцию
     */
    public boolean deleteTransaction(int transactionId) {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(
            Protocol.DELETE_TRANSACTION,
            String.valueOf(userId),
            String.valueOf(transactionId)
        );
        return response.startsWith(Protocol.OK);
    }
    
    /**
     * Генерация Excel отчета
     */
    public String generateExcelReport(String startDate, String endDate, String filePath) {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(
            Protocol.GENERATE_EXCEL_REPORT,
            String.valueOf(userId),
            startDate,
            endDate,
            filePath
        );
        
        if (response.startsWith(Protocol.EXCEL_REPORT_READY)) {
            String[] parts = response.split("\\" + Protocol.DELIMITER);
            return parts.length > 1 ? parts[1] : null;
        }
        return null;
    }
    
    private List<TransactionDTO> parseTransactionsResponse(String response) {
        List<TransactionDTO> transactions = new ArrayList<>();
        if (response != null && response.startsWith(Protocol.TRANSACTIONS_LIST)) {
            String[] parts = response.split("\\" + Protocol.DELIMITER, 2);
            if (parts.length > 1 && !parts[1].trim().isEmpty()) {
                String data = parts[1];
                String[] items = data.split(";");
                for (String item : items) {
                    if (item != null && !item.trim().isEmpty()) {
                        String[] fields = item.split("\\" + Protocol.DELIMITER);
                        if (fields.length >= 7) {
                            try {
                                TransactionDTO transaction = new TransactionDTO();
                                transaction.setId(Integer.parseInt(fields[0].trim()));
                                transaction.setAccountId(Integer.parseInt(fields[1].trim()));
                                transaction.setCategoryId(Integer.parseInt(fields[2].trim()));
                                transaction.setType(fields[3].trim());
                                transaction.setAmount(Double.parseDouble(fields[4].trim()));
                                transaction.setDescription(fields.length > 5 ? fields[5].trim() : "");
                                transaction.setDate(fields.length > 6 ? fields[6].trim() : "");
                                transaction.setCurrency(fields.length > 7 ? fields[7].trim() : "BYN");
                                transactions.add(transaction);
                            } catch (NumberFormatException e) {
                                // Пропускаем некорректные записи
                                continue;
                            }
                        }
                    }
                }
            }
        } else if (response != null && response.startsWith(Protocol.ERROR)) {
            logger.warn("Ошибка получения транзакций: {}", response);
        }
        return transactions;
    }
    
    /**
     * DTO для транзакции
     */
    public static class TransactionDTO {
        private int id;
        private int accountId;
        private int categoryId;
        private String type; // INCOME или EXPENSE
        private double amount;
        private String description;
        private String date;
        private String currency; // Валюта транзакции
        
        // Getters and Setters
        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        
        public int getAccountId() { return accountId; }
        public void setAccountId(int accountId) { this.accountId = accountId; }
        
        public int getCategoryId() { return categoryId; }
        public void setCategoryId(int categoryId) { this.categoryId = categoryId; }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        
        public double getAmount() { return amount; }
        public void setAmount(double amount) { this.amount = amount; }
        
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        
        public String getDate() { return date; }
        public void setDate(String date) { this.date = date; }
        
        public String getCurrency() { return currency; }
        public void setCurrency(String currency) { this.currency = currency; }
    }
}

