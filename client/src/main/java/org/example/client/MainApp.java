package org.example.client;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.example.client.controller.AuthController;
import org.example.client.controller.MainController;
import org.example.client.network.ServerClient;
import org.example.client.service.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Главное приложение JavaFX для системы учета личного бюджета
 */
public class MainApp extends Application {
    private static final Logger logger = LoggerFactory.getLogger(MainApp.class);
    
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 8888;
    
    private static MainApp instance;
    private static ServerClient serverClient;
    private static AuthService authService;
    private static AccountService accountService;
    private static CategoryService categoryService;
    private static TransactionService transactionService;
    private static BudgetService budgetService;
    private static AnalyticsService analyticsService;
    private static UserService userService;
    private static MainController mainController;
    
    @Override
    public void start(Stage primaryStage) {
        try {
            // Сохраняем экземпляр приложения
            instance = this;
            
            // Инициализация сервисов
            initializeServices();
            
            // Загружаем окно авторизации
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/AuthView.fxml"));
            Parent root = loader.load();
            
            AuthController controller = loader.getController();
            controller.setMainApp(this);
            controller.setAuthStage(primaryStage);
            
            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/styles/application.css").toExternalForm());
            primaryStage.setTitle("Система учета личного бюджета - Вход");
            primaryStage.setScene(scene);
            primaryStage.setMinWidth(600);
            primaryStage.setMinHeight(500);
            primaryStage.setResizable(true);
            primaryStage.centerOnScreen();
            primaryStage.show();
            
            logger.info("Приложение запущено");
        } catch (Exception e) {
            logger.error("Ошибка при запуске приложения", e);
        }
    }
    
    private void initializeServices() {
        serverClient = new ServerClient(SERVER_HOST, SERVER_PORT);
        authService = new AuthService(serverClient);
        accountService = new AccountService(serverClient);
        categoryService = new CategoryService(serverClient);
        transactionService = new TransactionService(serverClient);
        budgetService = new BudgetService(serverClient);
        analyticsService = new AnalyticsService(serverClient);
        userService = new UserService(serverClient);
    }
    
    public void showMainWindow(Stage authStage) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/MainView.fxml"));
            Parent root = loader.load();
            
            // Получаем контроллер для установки Stage
            MainController controller = loader.getController();
            mainController = controller; // Сохраняем ссылку на MainController
            
            Scene scene = new Scene(root, 1200, 800);
            scene.getStylesheets().add(getClass().getResource("/styles/application.css").toExternalForm());
            Stage mainStage = new Stage();
            mainStage.setTitle("Система учета личного бюджета");
            mainStage.setScene(scene);
            
            // Устанавливаем Stage в контроллер
            controller.setMainStage(mainStage);
            
            mainStage.show();
            
            // Закрываем окно авторизации
            if (authStage != null) {
                authStage.close();
            }
        } catch (Exception e) {
            logger.error("Ошибка при открытии главного окна", e);
        }
    }
    
    @Override
    public void stop() {
        if (serverClient != null) {
            serverClient.disconnect();
        }
        logger.info("Приложение закрыто");
    }
    
    // Static getters для доступа к сервисам из контроллеров
    public static ServerClient getServerClient() {
        return serverClient;
    }
    
    public static AuthService getAuthService() {
        return authService;
    }
    
    public static AccountService getAccountService() {
        return accountService;
    }
    
    public static CategoryService getCategoryService() {
        return categoryService;
    }
    
    public static TransactionService getTransactionService() {
        return transactionService;
    }
    
    public static BudgetService getBudgetService() {
        return budgetService;
    }
    
    public static AnalyticsService getAnalyticsService() {
        return analyticsService;
    }
    
    public static UserService getUserService() {
        return userService;
    }
    
    /**
     * Получить экземпляр приложения
     */
    public static MainApp getInstance() {
        return instance;
    }
    
    /**
     * Получить MainController для обновления данных
     */
    public static MainController getMainController() {
        return mainController;
    }
    
    /**
     * Показать окно авторизации (используется при выходе из аккаунта)
     */
    public void showAuthWindow() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/AuthView.fxml"));
            Parent root = loader.load();
            
            AuthController controller = loader.getController();
            controller.setMainApp(this);
            
            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/styles/application.css").toExternalForm());
            Stage authStage = new Stage();
            authStage.setTitle("Система учета личного бюджета - Вход");
            authStage.setScene(scene);
            authStage.setMinWidth(600);
            authStage.setMinHeight(500);
            authStage.setResizable(true);
            authStage.centerOnScreen();
            
            // Устанавливаем Stage в контроллер, чтобы он мог закрыть окно после входа
            controller.setAuthStage(authStage);
            
            authStage.show();
            
            logger.info("Окно авторизации открыто");
        } catch (Exception e) {
            logger.error("Ошибка при открытии окна авторизации", e);
        }
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}

