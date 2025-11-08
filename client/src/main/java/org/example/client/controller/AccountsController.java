package org.example.client.controller;

import javafx.fxml.FXMLLoader;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.example.client.MainApp;
import org.example.client.service.AccountService;
import org.example.client.service.AccountService.AccountDTO;
import org.example.client.util.ToastNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Контроллер для работы со счетами
 */
public class AccountsController implements Initializable {
    private static final Logger logger = LoggerFactory.getLogger(AccountsController.class);
    
    @FXML
    private VBox cashAccountsBox;
    
    @FXML
    private VBox creditAccountsBox;
    
    @FXML
    private VBox savingsAccountsBox;
    
    @FXML
    private VBox investmentAccountsBox;
    
    @FXML
    private Label cashTotalLabel;
    
    @FXML
    private Label creditTotalLabel;
    
    @FXML
    private Label savingsTotalLabel;
    
    @FXML
    private Label investmentTotalLabel;
    
    @FXML
    private Button createButton;
    
    @FXML
    private Button deleteButton;
    
    @FXML
    private TextField searchField;
    
    @FXML
    private Button searchButton;
    
    @FXML
    private Button refreshButton;
    
    private AccountService accountService;
    private org.example.client.network.ServerClient serverClient;
    private AccountDTO selectedAccount = null;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        accountService = MainApp.getAccountService();
        serverClient = MainApp.getServerClient();
        
        // Отключаем фокус и обводку у всех card элементов
        disableCardFocus();
        
        loadAccounts();
    }
    
    private void disableCardFocus() {
        // Находим все элементы с классом card и отключаем фокус и обводку
        javafx.application.Platform.runLater(() -> {
            try {
                if (refreshButton != null && refreshButton.getScene() != null) {
                    Parent root = refreshButton.getScene().getRoot();
                    root.lookupAll(".card").forEach(node -> {
                        if (node instanceof javafx.scene.layout.Region) {
                            javafx.scene.layout.Region region = (javafx.scene.layout.Region) node;
                            region.setFocusTraversable(false);
                            region.setStyle(region.getStyle() + 
                                " -fx-border-color: transparent !important;" +
                                " -fx-border-width: 0px !important;" +
                                " -fx-effect: null !important;" +
                                " -fx-background-insets: 0 !important;" +
                                " -fx-border-insets: 0 !important;");
                        }
                    });
                }
            } catch (Exception e) {
                // Игнорируем ошибки, если элемент еще не загружен
                logger.debug("Не удалось отключить фокус у card элементов: {}", e.getMessage());
            }
        });
    }
    
    @FXML
    private void handleCreateAccount() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/CreateAccountView.fxml"));
            Parent root = loader.load();
            
            CreateAccountController controller = loader.getController();
            
            Scene scene = new Scene(root, 450, 380);
            scene.getStylesheets().add(getClass().getResource("/styles/application.css").toExternalForm());
            
            Stage stage = new Stage();
            stage.setTitle("Создать новый счет");
            stage.setScene(scene);
            stage.setMinWidth(450);
            stage.setMinHeight(380);
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(createButton.getScene().getWindow());
            
            controller.setStage(stage);
            
            stage.setOnCloseRequest(e -> {
                // Обновляем список счетов после закрытия окна
                loadAccounts();
            });
            
            stage.showAndWait();
            
            // Обновляем список счетов после закрытия окна
            loadAccounts();
        } catch (Exception e) {
            logger.error("Ошибка при открытии окна создания счета", e);
            showAlert("Ошибка", "Не удалось открыть окно создания счета", Alert.AlertType.ERROR);
        }
    }
    
    @FXML
    private void handleDeleteAccount() {
        if (selectedAccount == null) {
            showAlert("Ошибка", "Выберите счет для удаления", Alert.AlertType.WARNING);
            return;
        }
        
        if (accountService.deleteAccount(selectedAccount.getId())) {
            showAlert("Успех", "Счет успешно удален", Alert.AlertType.INFORMATION);
            selectedAccount = null;
            loadAccounts();
        } else {
            showAlert("Ошибка", "Не удалось удалить счет", Alert.AlertType.ERROR);
        }
    }
    
    @FXML
    private void handleSearch() {
        String searchTerm = searchField.getText().trim();
        List<AccountDTO> results = accountService.searchAccounts(searchTerm, "name", "ASC");
        displayAccounts(results);
    }
    
    @FXML
    private void handleRefresh() {
        loadAccounts();
    }
    
    private void loadAccounts() {
        try {
            List<AccountDTO> accounts = accountService.getAccounts();
            if (accounts != null && !accounts.isEmpty()) {
                displayAccounts(accounts);
                logger.info("Загружено счетов: {}", accounts.size());
            } else {
                clearAccountsDisplay();
                logger.warn("Список счетов пуст");
            }
        } catch (Exception e) {
            logger.error("Ошибка при загрузке счетов", e);
            showAlert("Ошибка", "Не удалось загрузить счета: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }
    
    private void displayAccounts(List<AccountDTO> accounts) {
        // Очищаем все секции
        clearAccountsDisplay();
        
        // Получаем главную валюту пользователя
        String defaultCurrency = getDefaultCurrency();
        
        // Суммы по типам счетов в главной валюте
        double cashTotal = 0.0;
        double creditTotal = 0.0;
        double savingsTotal = 0.0;
        double investmentTotal = 0.0;
        
        // Группируем счета по типам и суммируем балансы
        for (AccountDTO account : accounts) {
            String type = account.getType();
            double balance = account.getBalance();
            String currency = account.getCurrency();
            
            // Конвертируем баланс в главную валюту
            double convertedBalance = convertCurrency(balance, currency, defaultCurrency);
            
            // Создаем HBox для каждой строки счета
            HBox accountRow = new HBox(10);
            accountRow.setAlignment(Pos.CENTER_LEFT);
            accountRow.setPadding(new Insets(5, 10, 5, 10));
            accountRow.getStyleClass().add("account-row");
            accountRow.setOnMouseClicked(e -> {
                // Выделяем счет для удаления
                selectAccount(account, accountRow);
                logger.info("Выбран счет: {}", account.getName());
            });
            
            // Название счета слева
            Label nameLabel = new Label(account.getName());
            nameLabel.setStyle("-fx-font-size: 16px;");
            
            // Баланс и валюта справа
            Label balanceLabel = new Label(String.format("%.2f %s", 
                account.getBalance(), account.getCurrency()));
            balanceLabel.setStyle("-fx-font-size: 16px;");
            
            // Spacer для выравнивания баланса справа
            HBox spacer = new HBox();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            
            accountRow.getChildren().addAll(nameLabel, spacer, balanceLabel);
            
            switch (type) {
                case "CASH":
                    cashAccountsBox.getChildren().add(accountRow);
                    cashTotal += convertedBalance;
                    break;
                case "CREDIT":
                    creditAccountsBox.getChildren().add(accountRow);
                    creditTotal += convertedBalance;
                    break;
                case "SAVINGS":
                    savingsAccountsBox.getChildren().add(accountRow);
                    savingsTotal += convertedBalance;
                    break;
                case "INVESTMENT":
                    investmentAccountsBox.getChildren().add(accountRow);
                    investmentTotal += convertedBalance;
                    break;
                case "CARD":
                    // CARD счета можно добавить в CASH секцию или игнорировать
                    cashAccountsBox.getChildren().add(accountRow);
                    cashTotal += convertedBalance;
                    break;
                default:
                    // Если тип не совпадает, добавляем в CASH
                    logger.debug("Неизвестный тип счета: {}, добавляем в CASH", type);
                    cashAccountsBox.getChildren().add(accountRow);
                    cashTotal += convertedBalance;
                    break;
            }
        }
        
        // Обновляем заголовки с суммами
        updateTotalLabels(cashTotal, creditTotal, savingsTotal, investmentTotal, defaultCurrency);
    }
    
    /**
     * Обновляет заголовки с суммами по типам счетов
     */
    private void updateTotalLabels(double cashTotal, double creditTotal, 
                                   double savingsTotal, double investmentTotal, 
                                   String defaultCurrency) {
        if (cashTotalLabel != null) {
            cashTotalLabel.setText(String.format("%.2f %s", cashTotal, defaultCurrency));
        }
        if (creditTotalLabel != null) {
            creditTotalLabel.setText(String.format("%.2f %s", creditTotal, defaultCurrency));
        }
        if (savingsTotalLabel != null) {
            savingsTotalLabel.setText(String.format("%.2f %s", savingsTotal, defaultCurrency));
        }
        if (investmentTotalLabel != null) {
            investmentTotalLabel.setText(String.format("%.2f %s", investmentTotal, defaultCurrency));
        }
    }
    
    /**
     * Получает главную валюту пользователя
     */
    private String getDefaultCurrency() {
        try {
            org.example.client.model.UserSession userSession = org.example.client.model.UserSession.getInstance();
            if (userSession.isLoggedIn() && serverClient != null) {
                String response = serverClient.sendRequest(
                    org.example.client.util.Protocol.GET_USER,
                    String.valueOf(userSession.getUserId())
                );
                
                if (response != null && response.startsWith(org.example.client.util.Protocol.OK)) {
                    String[] parts = response.split("\\" + org.example.client.util.Protocol.DELIMITER);
                    if (parts.length > 4) {
                        String defaultCurrency = parts[4].trim();
                        if (defaultCurrency != null && !defaultCurrency.isEmpty()) {
                            return defaultCurrency;
                        }
                    }
                }
            }
        } catch (Exception e) {
            logger.error("Ошибка при получении главной валюты", e);
        }
        return "BYN"; // По умолчанию
    }
    
    /**
     * Конвертирует сумму из одной валюты в другую
     * Использует курсы валют НБ РБ к BYN (базовая валюта)
     */
    private double convertCurrency(double amount, String fromCurrency, String toCurrency) {
        if (fromCurrency == null || toCurrency == null) {
            return amount;
        }
        
        if (fromCurrency.equals(toCurrency)) {
            return amount;
        }
        
        // Курсы валют НБ РБ к BYN (базовая валюта Беларуси)
        // 1 единица валюты = X BYN
        java.util.Map<String, Double> exchangeRatesToBYN = new java.util.HashMap<>();
        exchangeRatesToBYN.put("BYN", 1.0);      // Базовая валюта
        exchangeRatesToBYN.put("USD", 3.25);     // 1 USD = 3.25 BYN
        exchangeRatesToBYN.put("EUR", 3.55);     // 1 EUR = 3.55 BYN
        exchangeRatesToBYN.put("RUB", 0.036);    // 1 RUB = 0.036 BYN
        exchangeRatesToBYN.put("PLN", 0.82);     // 1 PLN = 0.82 BYN
        exchangeRatesToBYN.put("CNY", 0.47);     // 1 CNY = 0.47 BYN
        
        // Получаем курсы
        Double fromRate = exchangeRatesToBYN.get(fromCurrency.toUpperCase());
        Double toRate = exchangeRatesToBYN.get(toCurrency.toUpperCase());
        
        // Если валюта не найдена, используем курс 1:1
        if (fromRate == null || toRate == null) {
            logger.warn("Курс валюты не найден: from={}, to={}, используем 1:1", fromCurrency, toCurrency);
            return amount;
        }
        
        // Конвертируем: сначала в BYN, затем в целевую валюту
        double amountInBYN = amount * fromRate;
        double convertedAmount = amountInBYN / toRate;
        
        return convertedAmount;
    }
    
    private void clearAccountsDisplay() {
        cashAccountsBox.getChildren().clear();
        creditAccountsBox.getChildren().clear();
        savingsAccountsBox.getChildren().clear();
        investmentAccountsBox.getChildren().clear();
        selectedAccount = null;
    }
    
    /**
     * Выделить счет для удаления
     */
    private void selectAccount(AccountDTO account, HBox accountRow) {
        // Снимаем выделение со всех счетов
        for (VBox box : new VBox[]{cashAccountsBox, creditAccountsBox, savingsAccountsBox, investmentAccountsBox}) {
            for (javafx.scene.Node node : box.getChildren()) {
                if (node instanceof HBox) {
                    node.getStyleClass().remove("account-row-selected");
                }
            }
        }
        
        // Выделяем выбранный счет
        selectedAccount = account;
        accountRow.getStyleClass().add("account-row-selected");
    }
    
    private void showAlert(String title, String message, Alert.AlertType type) {
        Stage stage = getStage();
        if (stage != null) {
            // Преобразуем Alert.AlertType в NotificationType
            ToastNotification.NotificationType notificationType = ToastNotification.NotificationType.INFO;
            if (type == Alert.AlertType.ERROR) {
                notificationType = ToastNotification.NotificationType.ERROR;
            } else if (type == Alert.AlertType.WARNING) {
                notificationType = ToastNotification.NotificationType.WARNING;
            } else if (type == Alert.AlertType.INFORMATION) {
                if (title.contains("Успех") || title.contains("Успешно")) {
                    notificationType = ToastNotification.NotificationType.SUCCESS;
                } else {
                    notificationType = ToastNotification.NotificationType.INFO;
                }
            }
            ToastNotification.show(stage, message, notificationType);
        }
    }
    
    /**
     * Получает Stage из контроллера
     */
    private Stage getStage() {
        if (createButton != null) {
            return ToastNotification.getStage(createButton);
        }
        return null;
    }
}

