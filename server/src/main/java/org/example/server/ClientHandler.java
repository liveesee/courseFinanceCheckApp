package org.example.server;

import org.example.server.database.dao.*;
import org.example.server.handler.RequestHandler;
import org.example.server.service.AnalyticsService;
import org.example.server.service.BackupService;
import org.example.server.service.ExcelReportService;
import org.example.server.util.Protocol;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Обработчик клиентского соединения (работает в отдельном потоке)
 * Обрабатывает запросы для системы учета личного бюджета
 */
public class ClientHandler implements Runnable {
    private static final Logger logger = LoggerFactory.getLogger(ClientHandler.class);
    private static final AtomicInteger clientCounter = new AtomicInteger(0);
    
    private final Socket clientSocket;
    private final int clientId;
    private final RequestHandler requestHandler;
    private PrintWriter out;
    private BufferedReader in;
    private boolean isRunning;
    private Integer currentUserId; // ID текущего авторизованного пользователя
    
    public ClientHandler(Socket socket, UserDAO userDAO, AccountDAO accountDAO, 
                        CategoryDAO categoryDAO, TransactionDAO transactionDAO,
                        BudgetDAO budgetDAO,
                        ExcelReportService excelReportService, BackupService backupService,
                        AnalyticsService analyticsService) {
        this.clientSocket = socket;
        this.clientId = clientCounter.incrementAndGet();
        this.requestHandler = new RequestHandler(userDAO, accountDAO, categoryDAO, 
                                                 transactionDAO, budgetDAO,
                                                 excelReportService, backupService, analyticsService);
        this.isRunning = true;
    }
    
    @Override
    public void run() {
        try {
            out = new PrintWriter(clientSocket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            
            logger.info("Клиент #{} подключился: {}", clientId, clientSocket.getRemoteSocketAddress());
            sendResponse(Protocol.OK + Protocol.DELIMITER + "Подключение установлено");
            
            String inputLine;
            while (isRunning && (inputLine = in.readLine()) != null) {
                if (inputLine.trim().isEmpty()) {
                    continue;
                }
                
                logger.debug("Получен запрос от клиента #{}: {}", clientId, inputLine);
                String response = processRequest(inputLine);
                sendResponse(response);
                
                if (response.startsWith(Protocol.LOGOUT)) {
                    break;
                }
            }
        } catch (IOException e) {
            if (isRunning) {
                logger.error("Ошибка при работе с клиентом #{}", clientId, e);
            }
        } finally {
            closeConnection();
        }
    }
    
    /**
     * Обработка входящего запроса
     */
    private String processRequest(String request) {
        // Используем split с limit -1 чтобы сохранить пустые элементы в конце
        // Это важно для правильной обработки пустых описаний и других параметров
        String[] parts = request.split("\\" + Protocol.DELIMITER, -1);
        if (parts.length == 0) {
            return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат запроса";
        }
        
        String command = parts[0];
        
        try {
            switch (command) {
                // Аутентификация
                case Protocol.LOGIN:
                    if (parts.length >= 3) {
                        String response = requestHandler.handleLogin(parts[1], parts[2]);
                        if (response.startsWith(Protocol.AUTH_SUCCESS)) {
                            String[] responseParts = response.split("\\" + Protocol.DELIMITER);
                            if (responseParts.length >= 2) {
                                currentUserId = Integer.parseInt(responseParts[1]);
                            }
                        }
                        return response;
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды LOGIN";
                    
                case Protocol.REGISTER:
                    if (parts.length >= 4) {
                        return requestHandler.handleRegister(parts[1], parts[2], parts[3]);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды REGISTER";
                    
                case Protocol.LOGOUT:
                    isRunning = false;
                    return Protocol.OK + Protocol.DELIMITER + "Выход выполнен";
                
                // Счета
                case Protocol.CREATE_ACCOUNT:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 5) {
                        // Формат: CREATE_ACCOUNT|userId|name|type|balance|currency
                        String name = parts[2];
                        String type = parts[3];
                        double balance = Double.parseDouble(parts[4]);
                        String currency = parts.length >= 6 ? parts[5] : "RUB";
                        return requestHandler.handleCreateAccount(currentUserId, name, type, balance, currency);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды CREATE_ACCOUNT";
                    
                case Protocol.GET_ACCOUNTS:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    return requestHandler.handleGetAccounts(currentUserId);
                    
                case Protocol.UPDATE_ACCOUNT_BALANCE:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 3) {
                        int accountId = Integer.parseInt(parts[1]);
                        double newBalance = Double.parseDouble(parts[2]);
                        return requestHandler.handleUpdateAccountBalance(accountId, newBalance);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды UPDATE_ACCOUNT_BALANCE";
                    
                case Protocol.DELETE_ACCOUNT:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 2) {
                        int accountId = Integer.parseInt(parts[1]);
                        return requestHandler.handleDeleteAccount(currentUserId, accountId);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды DELETE_ACCOUNT";
                    
                case Protocol.SEARCH_ACCOUNTS:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 2) {
                        // Формат: SEARCH_ACCOUNTS|userId|searchTerm|sortBy|sortOrder
                        String searchTerm = parts.length >= 3 ? parts[2] : "";
                        String sortBy = parts.length >= 4 ? parts[3] : "name";
                        String sortOrder = parts.length >= 5 ? parts[4] : "ASC";
                        return requestHandler.handleSearchAccounts(currentUserId, searchTerm, sortBy, sortOrder);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды SEARCH_ACCOUNTS";
                
                // Категории
                case Protocol.CREATE_CATEGORY:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 5) {
                        // Формат: CREATE_CATEGORY|userId|name|type|description
                        // Описание может быть пустым
                        String name = parts[2];
                        String type = parts[3];
                        // Описание всегда в parts[4], даже если пустое
                        // Если parts.length == 5 и parts[4] пустая, это значит описание пустое
                        String description = "";
                        if (parts.length > 4) {
                            description = parts[4];
                            // Если есть дополнительные части (описание содержит |), объединяем их
                            if (parts.length > 5) {
                                StringBuilder descBuilder = new StringBuilder(description);
                                for (int i = 5; i < parts.length; i++) {
                                    descBuilder.append(Protocol.DELIMITER).append(parts[i]);
                                }
                                description = descBuilder.toString();
                            }
                        }
                        // Если description null, устанавливаем пустую строку
                        if (description == null) {
                            description = "";
                        }
                        return requestHandler.handleCreateCategory(currentUserId, name, type, description);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды CREATE_CATEGORY";
                    
                case Protocol.GET_CATEGORIES:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    return requestHandler.handleGetCategories(currentUserId);
                    
                case Protocol.GET_CATEGORIES_BY_TYPE:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 2) {
                        return requestHandler.handleGetCategoriesByType(currentUserId, parts[1]);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды GET_CATEGORIES_BY_TYPE";
                    
                case Protocol.DELETE_CATEGORY:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 3) {
                        // Формат: DELETE_CATEGORY|userId|categoryId
                        try {
                            int categoryId = Integer.parseInt(parts[2]);
                            return requestHandler.handleDeleteCategory(currentUserId, categoryId);
                        } catch (NumberFormatException e) {
                            return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат ID категории";
                        }
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды DELETE_CATEGORY";
                
                // Транзакции
                case Protocol.CREATE_TRANSACTION:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 7) {
                        // Формат: CREATE_TRANSACTION|userId|accountId|categoryId|amount|type|description|date
                        int accountId = Integer.parseInt(parts[2]);
                        int categoryId = Integer.parseInt(parts[3]);
                        double amount = Double.parseDouble(parts[4]);
                        String type = parts[5];
                        String description = parts.length >= 7 ? (parts[6] != null ? parts[6] : "") : "";
                        String dateStr = parts.length >= 8 ? parts[7] : null;
                        return requestHandler.handleCreateTransaction(currentUserId, accountId, categoryId, amount, type, description, dateStr);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды CREATE_TRANSACTION";
                    
                case Protocol.GET_TRANSACTIONS:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    return requestHandler.handleGetTransactions(currentUserId);
                    
                case Protocol.GET_TRANSACTIONS_BY_ACCOUNT:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 2) {
                        int accountId = Integer.parseInt(parts[1]);
                        return requestHandler.handleGetTransactionsByAccount(currentUserId, accountId);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды GET_TRANSACTIONS_BY_ACCOUNT";
                    
                case Protocol.GET_TRANSACTIONS_BY_DATE_RANGE:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 4) {
                        // parts[0] = команда, parts[1] = userId (игнорируется, используется currentUserId), 
                        // parts[2] = startDate, parts[3] = endDate
                        return requestHandler.handleGetTransactionsByDateRange(currentUserId, parts[2], parts[3]);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды GET_TRANSACTIONS_BY_DATE_RANGE";
                    
                case Protocol.DELETE_TRANSACTION:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 3) {
                        // Формат: DELETE_TRANSACTION|userId|transactionId
                        try {
                            int transactionId = Integer.parseInt(parts[2]);
                            return requestHandler.handleDeleteTransaction(currentUserId, transactionId);
                        } catch (NumberFormatException e) {
                            return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат ID транзакции";
                        }
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды DELETE_TRANSACTION";
                
                // Бюджеты
                case Protocol.CREATE_BUDGET:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 7) {
                        // Формат: CREATE_BUDGET|userId|name|startDate|endDate|totalAmount|currency|categoryId
                        try {
                            String name = parts[2];
                            String startDate = parts[3];
                            String endDate = parts[4];
                            double totalAmount = Double.parseDouble(parts[5]);
                            String currency = parts.length >= 7 ? parts[6] : "RUB";
                            Integer categoryId = null;
                            if (parts.length >= 8 && !parts[7].isEmpty()) {
                                try {
                                    categoryId = Integer.parseInt(parts[7]);
                                } catch (NumberFormatException e) {
                                    // categoryId может быть пустым
                                }
                            }
                            return requestHandler.handleCreateBudget(currentUserId, name, startDate, endDate, totalAmount, currency, categoryId);
                        } catch (NumberFormatException e) {
                            return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат суммы";
                        }
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды CREATE_BUDGET";
                    
                case Protocol.UPDATE_BUDGET:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 8) {
                        // Формат: UPDATE_BUDGET|userId|budgetId|name|startDate|endDate|totalAmount|currency|categoryId
                        try {
                            int budgetId = Integer.parseInt(parts[2]);
                            String name = parts[3];
                            String startDate = parts[4];
                            String endDate = parts[5];
                            double totalAmount = Double.parseDouble(parts[6]);
                            String currency = parts.length >= 8 ? parts[7] : "RUB";
                            Integer categoryId = null;
                            if (parts.length >= 9 && !parts[8].isEmpty()) {
                                try {
                                    categoryId = Integer.parseInt(parts[8]);
                                } catch (NumberFormatException e) {
                                    // categoryId может быть пустым
                                }
                            }
                            return requestHandler.handleUpdateBudget(currentUserId, budgetId, name, startDate, endDate, totalAmount, currency, categoryId);
                        } catch (NumberFormatException e) {
                            return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат ID бюджета или суммы";
                        }
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды UPDATE_BUDGET";
                    
                case Protocol.GET_BUDGETS:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    return requestHandler.handleGetBudgets(currentUserId);
                    
                case Protocol.GET_ACTIVE_BUDGETS:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    return requestHandler.handleGetActiveBudgets(currentUserId);
                    
                case Protocol.DELETE_BUDGET:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 3) {
                        // Формат: DELETE_BUDGET|userId|budgetId
                        try {
                            int budgetId = Integer.parseInt(parts[2]);
                            return requestHandler.handleDeleteBudget(currentUserId, budgetId);
                        } catch (NumberFormatException e) {
                            return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат ID бюджета";
                        }
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды DELETE_BUDGET";
                
                // Поиск и фильтрация
                case Protocol.FILTER_TRANSACTIONS:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 2) {
                        String categoryId = parts.length >= 2 ? parts[1] : "";
                        String type = parts.length >= 3 ? parts[2] : "";
                        String startDate = parts.length >= 4 ? parts[3] : "";
                        String endDate = parts.length >= 5 ? parts[4] : "";
                        return requestHandler.handleFilterTransactions(currentUserId, categoryId, type, startDate, endDate);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды FILTER_TRANSACTIONS";
                
                // Excel отчеты
                case Protocol.GENERATE_EXCEL_REPORT:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 4) {
                        String startDate = parts[1];
                        String endDate = parts[2];
                        String filePath = parts[3];
                        return requestHandler.handleGenerateExcelReport(currentUserId, startDate, endDate, filePath);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды GENERATE_EXCEL_REPORT";
                
                // Аналитика
                case Protocol.GET_EXPENSE_BY_CATEGORY:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 4) {
                        // parts[0] = команда, parts[1] = userId, parts[2] = startDate, parts[3] = endDate
                        return requestHandler.handleGetExpenseByCategory(currentUserId, parts[2], parts[3]);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды GET_EXPENSE_BY_CATEGORY";
                    
                case Protocol.GET_INCOME_BY_CATEGORY:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 4) {
                        // parts[0] = команда, parts[1] = userId, parts[2] = startDate, parts[3] = endDate
                        return requestHandler.handleGetIncomeByCategory(currentUserId, parts[2], parts[3]);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды GET_INCOME_BY_CATEGORY";
                    
                case Protocol.GET_MONTHLY_STATISTICS:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 2) {
                        int months = Integer.parseInt(parts[1]);
                        return requestHandler.handleGetMonthlyStatistics(currentUserId, months);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды GET_MONTHLY_STATISTICS";
                    
                // Резервное копирование (только для администратора)
                case Protocol.BACKUP_DATA:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 2) {
                        String data = parts[1];
                        // Если это число (userId), то получаем данные пользователя в JSON
                        try {
                            int userId = Integer.parseInt(data);
                            return requestHandler.handleGetUserDataForBackup(currentUserId, userId);
                        } catch (NumberFormatException e) {
                            // Если не число, то это директория для создания резервной копии
                            return requestHandler.handleBackupData(currentUserId, data);
                        }
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды BACKUP_DATA";
                    
                case Protocol.GET_USER_PASSWORD_FOR_BACKUP:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 2) {
                        try {
                            int userId = Integer.parseInt(parts[1]);
                            return requestHandler.handleGetUserPasswordForBackup(currentUserId, userId);
                        } catch (NumberFormatException e) {
                            return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат ID пользователя";
                        }
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды GET_USER_PASSWORD_FOR_BACKUP";
                    
                case Protocol.RESTORE_DATA:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 3) {
                        // Формат: RESTORE_DATA|userId|jsonContent
                        // parts[0] = RESTORE_DATA
                        // parts[1] = userId
                        // parts[2+] = jsonContent (может быть разбит на части, если содержит |)
                        
                        // Собираем все части после userId обратно в JSON строку
                        // (на случай если JSON содержит символ |)
                        StringBuilder jsonBuilder = new StringBuilder(parts[2]);
                        for (int i = 3; i < parts.length; i++) {
                            jsonBuilder.append(Protocol.DELIMITER).append(parts[i]);
                        }
                        String jsonContent = jsonBuilder.toString();
                        
                        if (jsonContent == null || jsonContent.trim().isEmpty()) {
                            return Protocol.ERROR + Protocol.DELIMITER + "Данные не указаны";
                        }
                        
                        // Проверяем, что это валидный JSON (начинается с {)
                        if (!jsonContent.trim().startsWith("{")) {
                            return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат данных. Ожидается JSON.";
                        }
                        
                        // Обрабатываем JSON
                        return requestHandler.handleRestoreDataFromJson(currentUserId, jsonContent);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды RESTORE_DATA";
                
                // Административные функции
                case Protocol.CREATE_USER:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 4) {
                        return requestHandler.handleCreateUser(currentUserId, parts[1], parts[2], parts[3], 
                            parts.length >= 5 ? parts[4] : Protocol.ROLE_USER);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды CREATE_USER";
                    
                case Protocol.DELETE_USER:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 2) {
                        int userId = Integer.parseInt(parts[1]);
                        return requestHandler.handleDeleteUser(currentUserId, userId);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды DELETE_USER";
                    
                case Protocol.GET_ALL_USERS:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    return requestHandler.handleGetAllUsers(currentUserId);
                    
                case Protocol.GET_USER:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 2) {
                        try {
                            int userId = Integer.parseInt(parts[1]);
                            return requestHandler.handleGetUser(userId);
                        } catch (NumberFormatException e) {
                            return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат ID пользователя";
                        }
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды GET_USER";
                    
                case Protocol.UPDATE_DEFAULT_CURRENCY:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 3) {
                        try {
                            int userId = Integer.parseInt(parts[1]);
                            String defaultCurrency = parts[2];
                            // Пользователь может обновлять только свою главную валюту
                            if (userId != currentUserId) {
                                return Protocol.ERROR + Protocol.DELIMITER + "Недостаточно прав доступа";
                            }
                            return requestHandler.handleUpdateDefaultCurrency(userId, defaultCurrency);
                        } catch (NumberFormatException e) {
                            return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат ID пользователя";
                        }
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды UPDATE_DEFAULT_CURRENCY";
                    
                case Protocol.UPDATE_USER:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 5) {
                        // Формат: UPDATE_USER|userId|username|email|password
                        int userId = Integer.parseInt(parts[1]);
                        String username = parts[2];
                        String email = parts[3];
                        String password = parts[4];
                        // Пользователь может обновлять только свой профиль
                        if (userId != currentUserId) {
                            return Protocol.ERROR + Protocol.DELIMITER + "Недостаточно прав доступа";
                        }
                        return requestHandler.handleUpdateUserProfile(userId, username, email, password);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды UPDATE_USER";
                    
                case Protocol.UPDATE_USER_ADMIN:
                    if (currentUserId == null) {
                        return Protocol.ERROR + Protocol.DELIMITER + "Необходима авторизация";
                    }
                    if (parts.length >= 6) {
                        // Формат: UPDATE_USER_ADMIN|userId|username|email|password|role
                        int userId = Integer.parseInt(parts[1]);
                        String username = parts[2];
                        String email = parts[3];
                        String password = parts[4];
                        String role = parts[5];
                        return requestHandler.handleUpdateUser(currentUserId, userId, username, email, password, role);
                    }
                    return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат команды UPDATE_USER_ADMIN";
                    
                default:
                    return Protocol.ERROR + Protocol.DELIMITER + "Неизвестная команда: " + command;
            }
        } catch (NumberFormatException e) {
            logger.error("Ошибка парсинга числовых параметров", e);
            return Protocol.ERROR + Protocol.DELIMITER + "Неверный формат параметров";
        } catch (Exception e) {
            logger.error("Ошибка при обработке запроса", e);
            return Protocol.ERROR + Protocol.DELIMITER + "Внутренняя ошибка сервера";
        }
    }
    
    /**
     * Отправка ответа клиенту
     */
    private void sendResponse(String response) {
        if (out != null && !out.checkError()) {
            out.println(response);
            logger.debug("Отправлен ответ клиенту #{}: {}", clientId, response);
        }
    }
    
    /**
     * Закрытие соединения с клиентом
     */
    private void closeConnection() {
        isRunning = false;
        try {
            if (in != null) in.close();
            if (out != null) out.close();
            if (clientSocket != null && !clientSocket.isClosed()) {
                clientSocket.close();
            }
            logger.info("Клиент #{} отключен", clientId);
        } catch (IOException e) {
            logger.error("Ошибка при закрытии соединения с клиентом #{}", clientId, e);
        }
    }
    
    /**
     * Принудительное отключение клиента
     */
    public void disconnect() {
        isRunning = false;
        closeConnection();
    }
    
    public int getClientId() {
        return clientId;
    }
    
    public Integer getCurrentUserId() {
        return currentUserId;
    }
}
