package org.example.client.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.example.client.MainApp;
import org.example.client.model.UserSession;
import org.example.client.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Главный контроллер приложения
 */
public class MainController implements Initializable {
    private static final Logger logger = LoggerFactory.getLogger(MainController.class);
    
    @FXML
    private VBox sidebar;
    
    @FXML
    private StackPane contentPane;
    
    @FXML
    private Button accountsButton;
    
    @FXML
    private Button categoriesButton;
    
    @FXML
    private Button transactionsButton;
    
    @FXML
    private Button budgetsButton;
    
    @FXML
    private Button analyticsButton;
    
    @FXML
    private Button settingsButton;
    
    @FXML
    private Button usersManagementButton;
    
    @FXML
    private MenuItem exitMenuItem;
    
    private Stage mainStage;
    private Button currentActiveButton;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        logger.info("Главное окно инициализировано");
        
        // Получаем Stage из сцены после инициализации
        if (contentPane.getScene() != null) {
            mainStage = (Stage) contentPane.getScene().getWindow();
        }
        
        // Настройка видимости кнопок в зависимости от роли пользователя
        setupMenuForUserRole();
        
        // Устанавливаем обработчики для кнопок
        setupButtonHandlers();
        
        // Показываем соответствующее содержимое по умолчанию
        if (UserSession.getInstance().isAdmin()) {
            showUsersManagement();
        } else {
            showAccounts();
        }
    }
    
    /**
     * Настройка видимости пунктов меню в зависимости от роли пользователя
     */
    private void setupMenuForUserRole() {
        boolean isAdmin = UserSession.getInstance().isAdmin();
        
        if (isAdmin) {
            // Для админа скрываем все пункты кроме "Настройки" и "Управление пользователями"
            accountsButton.setVisible(false);
            accountsButton.setManaged(false);
            categoriesButton.setVisible(false);
            categoriesButton.setManaged(false);
            transactionsButton.setVisible(false);
            transactionsButton.setManaged(false);
            budgetsButton.setVisible(false);
            budgetsButton.setManaged(false);
            analyticsButton.setVisible(false);
            analyticsButton.setManaged(false);
            
            // Показываем "Управление пользователями"
            if (usersManagementButton != null) {
                usersManagementButton.setVisible(true);
                usersManagementButton.setManaged(true);
            }
        } else {
            // Для обычных пользователей скрываем "Управление пользователями"
            if (usersManagementButton != null) {
                usersManagementButton.setVisible(false);
                usersManagementButton.setManaged(false);
            }
        }
    }
    
    private void setupButtonHandlers() {
        accountsButton.setOnAction(e -> showAccounts());
        categoriesButton.setOnAction(e -> showCategories());
        transactionsButton.setOnAction(e -> showTransactions());
        budgetsButton.setOnAction(e -> showBudgets());
        analyticsButton.setOnAction(e -> showAnalytics());
        settingsButton.setOnAction(e -> showSettings());
        if (usersManagementButton != null) {
            usersManagementButton.setOnAction(e -> showUsersManagement());
        }
    }
    
    @FXML
    private void showAccounts() {
        loadContent("/fxml/AccountsView.fxml", accountsButton);
    }
    
    @FXML
    private void showCategories() {
        loadContent("/fxml/CategoriesView.fxml", categoriesButton);
    }
    
    @FXML
    private void showTransactions() {
        loadContent("/fxml/TransactionsView.fxml", transactionsButton);
    }
    
    @FXML
    private void showBudgets() {
        loadContent("/fxml/BudgetsView.fxml", budgetsButton);
    }
    
    @FXML
    private void showAnalytics() {
        loadContent("/fxml/AnalyticsView.fxml", analyticsButton);
    }
    
    @FXML
    private void showSettings() {
        loadContent("/fxml/SettingsView.fxml", settingsButton);
    }
    
    @FXML
    private void showUsersManagement() {
        if (usersManagementButton != null) {
            loadContent("/fxml/UsersManagementView.fxml", usersManagementButton);
        }
    }
    
    private TransactionsController currentTransactionsController;
    
    private void loadContent(String fxmlFile, Button button) {
        try {
            logger.info("MainController: загрузка содержимого: {}", fxmlFile);
            
            // Обновляем активную кнопку
            if (currentActiveButton != null) {
                currentActiveButton.getStyleClass().remove("active");
            }
            button.getStyleClass().add("active");
            currentActiveButton = button;
            
            // Загружаем содержимое
            java.net.URL resource = MainApp.class.getResource(fxmlFile);
            if (resource == null) {
                logger.error("MainController: ресурс не найден: {}", fxmlFile);
                return;
            }
            
            logger.info("MainController: ресурс найден: {}", resource);
            FXMLLoader loader = new FXMLLoader(resource);
            contentPane.getChildren().clear();
            Parent loadedContent = loader.load();
            contentPane.getChildren().add(loadedContent);
            
            // Получаем контроллер для проверки
            Object controller = loader.getController();
            if (controller != null) {
                logger.info("MainController: контроллер загружен: {}", controller.getClass().getName());
                
                // Сохраняем ссылку на TransactionsController для обновления данных
                if (controller instanceof TransactionsController) {
                    currentTransactionsController = (TransactionsController) controller;
                } else {
                    currentTransactionsController = null;
                }
            } else {
                logger.warn("MainController: контроллер не найден для {}", fxmlFile);
            }
            
            logger.info("MainController: содержимое успешно загружено: {}", fxmlFile);
        } catch (Exception e) {
            logger.error("MainController: ошибка при загрузке содержимого: {}", fxmlFile, e);
        }
    }
    
    /**
     * Получить текущий TransactionsController для обновления данных
     */
    public TransactionsController getCurrentTransactionsController() {
        return currentTransactionsController;
    }
    
    @FXML
    private void handleExit() {
        try {
            // Получаем Stage из сцены, если еще не установлен
            if (mainStage == null && contentPane.getScene() != null) {
                mainStage = (Stage) contentPane.getScene().getWindow();
            }
            
            // Выход из системы
            AuthService authService = MainApp.getAuthService();
            if (authService != null) {
                authService.logout();
            }
            
            // Возвращаемся к экрану входа
            if (mainStage != null) {
                // Закрываем главное окно
                mainStage.close();
                
                // Открываем окно авторизации
                javafx.application.Platform.runLater(() -> {
                    MainApp mainApp = MainApp.getInstance();
                    if (mainApp != null) {
                        mainApp.showAuthWindow();
                    } else {
                        logger.error("Экземпляр MainApp не найден");
                        javafx.application.Platform.exit();
                    }
                });
            } else {
                // Если Stage не найден, закрываем все окна
                javafx.application.Platform.exit();
            }
            
            logger.info("Выход из аккаунта выполнен");
        } catch (Exception e) {
            logger.error("Ошибка при выходе из аккаунта", e);
            javafx.application.Platform.exit();
        }
    }
    
    public void setMainStage(Stage stage) {
        this.mainStage = stage;
    }
}

