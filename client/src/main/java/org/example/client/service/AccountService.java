package org.example.client.service;

import org.example.client.model.UserSession;
import org.example.client.network.ServerClient;
import org.example.client.util.Protocol;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Сервис для работы со счетами
 */
public class AccountService {
    private static final Logger logger = LoggerFactory.getLogger(AccountService.class);
    private final ServerClient serverClient;
    
    public AccountService(ServerClient serverClient) {
        this.serverClient = serverClient;
    }
    
    /**
     * Создать счет
     */
    public boolean createAccount(String name, String type, double balance, String currency) {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(
            Protocol.CREATE_ACCOUNT,
            String.valueOf(userId),
            name,
            type,
            String.valueOf(balance),
            currency != null ? currency : "BYN"
        );
        boolean success = response != null && response.startsWith(Protocol.OK);
        if (!success && response != null) {
            logger.warn("Ошибка создания счета: {}", response);
        }
        return success;
    }
    
    /**
     * Получить все счета пользователя
     */
    public List<AccountDTO> getAccounts() {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(Protocol.GET_ACCOUNTS, String.valueOf(userId));
        
        List<AccountDTO> accounts = new ArrayList<>();
        if (response != null && response.startsWith(Protocol.ACCOUNTS_LIST)) {
            String[] parts = response.split("\\" + Protocol.DELIMITER, 2);
            if (parts.length > 1 && !parts[1].trim().isEmpty()) {
                String data = parts[1];
                String[] items = data.split(";");
                for (String item : items) {
                    if (item != null && !item.trim().isEmpty()) {
                        String[] fields = item.split("\\" + Protocol.DELIMITER);
                        if (fields.length >= 5) {
                            try {
                                AccountDTO account = new AccountDTO();
                                account.setId(Integer.parseInt(fields[0].trim()));
                                account.setName(fields[1].trim());
                                account.setType(fields[2].trim());
                                account.setBalance(Double.parseDouble(fields[3].trim()));
                                account.setCurrency(fields[4].trim());
                                accounts.add(account);
                            } catch (NumberFormatException e) {
                                // Пропускаем некорректные записи
                                continue;
                            }
                        }
                    }
                }
            }
        } else if (response != null && response.startsWith(Protocol.ERROR)) {
            logger.warn("Ошибка получения счетов: {}", response);
        }
        return accounts;
    }
    
    /**
     * Поиск счетов
     */
    public List<AccountDTO> searchAccounts(String searchTerm, String sortBy, String sortOrder) {
        int userId = UserSession.getInstance().getUserId();
        String response = serverClient.sendRequest(
            Protocol.SEARCH_ACCOUNTS,
            String.valueOf(userId),
            searchTerm != null ? searchTerm : "",
            sortBy != null ? sortBy : "name",
            sortOrder != null ? sortOrder : "ASC"
        );
        
        List<AccountDTO> accounts = new ArrayList<>();
        if (response != null && response.startsWith(Protocol.ACCOUNTS_LIST)) {
            String[] parts = response.split("\\" + Protocol.DELIMITER, 2);
            if (parts.length > 1 && !parts[1].trim().isEmpty()) {
                String data = parts[1];
                String[] items = data.split(";");
                for (String item : items) {
                    if (item != null && !item.trim().isEmpty()) {
                        String[] fields = item.split("\\" + Protocol.DELIMITER);
                        if (fields.length >= 5) {
                            try {
                                AccountDTO account = new AccountDTO();
                                account.setId(Integer.parseInt(fields[0].trim()));
                                account.setName(fields[1].trim());
                                account.setType(fields[2].trim());
                                account.setBalance(Double.parseDouble(fields[3].trim()));
                                account.setCurrency(fields[4].trim());
                                accounts.add(account);
                            } catch (NumberFormatException e) {
                                // Пропускаем некорректные записи
                                continue;
                            }
                        }
                    }
                }
            }
        }
        return accounts;
    }
    
    /**
     * Обновить баланс счета
     */
    public boolean updateBalance(int accountId, double newBalance) {
        String response = serverClient.sendRequest(
            Protocol.UPDATE_ACCOUNT_BALANCE,
            String.valueOf(accountId),
            String.valueOf(newBalance)
        );
        return response.startsWith(Protocol.OK);
    }
    
    /**
     * Удалить счет
     */
    public boolean deleteAccount(int accountId) {
        String response = serverClient.sendRequest(Protocol.DELETE_ACCOUNT, String.valueOf(accountId));
        return response.startsWith(Protocol.OK);
    }
    
    /**
     * DTO для счета
     */
    public static class AccountDTO {
        private int id;
        private String name;
        private String type;
        private double balance;
        private String currency;
        
        // Getters and Setters
        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        
        public double getBalance() { return balance; }
        public void setBalance(double balance) { this.balance = balance; }
        
        public String getCurrency() { return currency; }
        public void setCurrency(String currency) { this.currency = currency; }
    }
}

