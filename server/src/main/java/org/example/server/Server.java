package org.example.server;

import org.example.server.config.ServerConfig;
import org.example.server.database.DatabaseManager;
import org.example.server.database.dao.*;
import org.example.server.service.AnalyticsService;
import org.example.server.service.BackupService;
import org.example.server.service.ExcelReportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Главный класс сервера для TCP Socket соединений
 */
public class Server {
    private static final Logger logger = LoggerFactory.getLogger(Server.class);
    
    private final ServerConfig config;
    private final DatabaseManager dbManager;
    private final UserDAO userDAO;
    private final AccountDAO accountDAO;
    private final CategoryDAO categoryDAO;
    private final TransactionDAO transactionDAO;
    private final BudgetDAO budgetDAO;
    private final ExcelReportService excelReportService;
    private final BackupService backupService;
    private final AnalyticsService analyticsService;
    private ServerSocket serverSocket;
    private final ExecutorService threadPool;
    private final ConcurrentHashMap<Integer, ClientHandler> activeClients;
    private final AtomicBoolean isRunning;
    
    public Server(ServerConfig config) {
        this.config = config;
        this.dbManager = DatabaseManager.getInstance(
                config.getDbHost(), 
                config.getDbPort(), 
                config.getDbName(), 
                config.getDbUser(), 
                config.getDbPassword()
        );
        this.userDAO = new UserDAO(dbManager);
        this.accountDAO = new AccountDAO(dbManager);
        this.categoryDAO = new CategoryDAO(dbManager);
        this.transactionDAO = new TransactionDAO(dbManager);
        this.budgetDAO = new BudgetDAO(dbManager);
        this.excelReportService = new ExcelReportService(transactionDAO);
        this.backupService = new BackupService(dbManager);
        this.analyticsService = new AnalyticsService(transactionDAO, categoryDAO);
        this.threadPool = Executors.newFixedThreadPool(ServerConfig.MAX_CLIENTS);
        this.activeClients = new ConcurrentHashMap<>();
        this.isRunning = new AtomicBoolean(false);
    }
    
    /**
     * Запуск сервера
     */
    public void start() {
        try {
            serverSocket = new ServerSocket(config.getPort());
            isRunning.set(true);
            logger.info("Сервер запущен на порту {}", config.getPort());
            
            // Обработчик для graceful shutdown
            Runtime.getRuntime().addShutdownHook(new Thread(this::stop));
            
            while (isRunning.get()) {
                Socket clientSocket = serverSocket.accept();
                
                if (activeClients.size() >= ServerConfig.MAX_CLIENTS) {
                    logger.warn("Достигнуто максимальное количество клиентов. Отклоняем соединение");
                    clientSocket.close();
                    continue;
                }
                
                ClientHandler clientHandler = new ClientHandler(clientSocket, userDAO, accountDAO, 
                        categoryDAO, transactionDAO, budgetDAO,
                        excelReportService, backupService, analyticsService);
                
                // Сохраняем активного клиента для возможного управления
                activeClients.put(clientHandler.getClientId(), clientHandler);
                
                // Отправляем задачу в пул потоков
                threadPool.submit(() -> {
                    try {
                        clientHandler.run();
                    } finally {
                        // Удаляем клиента из списка активных после его завершения
                        activeClients.remove(clientHandler.getClientId());
                    }
                });
            }
        } catch (IOException e) {
            if (isRunning.get()) {
                logger.error("Ошибка при запуске сервера", e);
            }
        }
    }
    
    /**
     * Остановка сервера
     */
    public void stop() {
        isRunning.set(false);
        logger.info("Остановка сервера...");
        
        // Отключаем всех активных клиентов
        activeClients.values().forEach(ClientHandler::disconnect);
        activeClients.clear();
        
        // Закрываем пул потоков
        threadPool.shutdown();
        try {
            if (!threadPool.awaitTermination(5, java.util.concurrent.TimeUnit.SECONDS)) {
                threadPool.shutdownNow();
            }
        } catch (InterruptedException e) {
            threadPool.shutdownNow();
            Thread.currentThread().interrupt();
        }
        
        // Закрываем серверный сокет
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException e) {
                logger.error("Ошибка при закрытии серверного сокета", e);
            }
        }
        
        // Закрываем соединение с БД
        dbManager.close();
        
        logger.info("Сервер остановлен");
    }
    
    /**
     * Получить количество активных клиентов
     */
    public int getActiveClientsCount() {
        return activeClients.size();
    }
    
    public static void main(String[] args) {
        ServerConfig config = new ServerConfig();
        
        // Можно передать порт через аргументы командной строки
        if (args.length > 0) {
            try {
                int port = Integer.parseInt(args[0]);
                config.setPort(port);
            } catch (NumberFormatException e) {
                logger.warn("Неверный формат порта: {}. Используется порт по умолчанию: {}", args[0], config.getPort());
            }
        }
        
        // ИЗМЕНИТЕ ЗДЕСЬ, ЕСЛИ ХОТИТЕ УКАЗАТЬ ДРУГИЕ ПАРАМЕТРЫ БД:
        // config.setDbUser("ваш_пользователь");
        // config.setDbPassword("ваш_пароль");
        // config.setDbHost("localhost");
        // config.setDbPort(3306);
        // config.setDbName("budget_db");
        
        Server server = new Server(config);
        server.start();
    }
}

