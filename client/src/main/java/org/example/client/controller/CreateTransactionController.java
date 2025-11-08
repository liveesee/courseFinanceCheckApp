package org.example.client.controller;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.example.client.MainApp;
import org.example.client.service.*;
import org.example.client.util.ToastNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.time.LocalDate;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Контроллер для окна создания новой транзакции
 */
public class CreateTransactionController implements Initializable {
    private static final Logger logger = LoggerFactory.getLogger(CreateTransactionController.class);
    
    @FXML
    private ComboBox<AccountService.AccountDTO> accountComboBox;
    
    @FXML
    private ComboBox<CategoryService.CategoryDTO> categoryComboBox;
    
    @FXML
    private TextField amountField;
    
    @FXML
    private TextField currencyField;
    
    @FXML
    private DatePicker datePicker;
    
    @FXML
    private TextArea descriptionArea;
    
    @FXML
    private Button createButton;
    
    @FXML
    private Button cancelButton;
    
    private Stage stage;
    private TransactionService transactionService;
    private AccountService accountService;
    private CategoryService categoryService;
    private String transactionType = "EXPENSE"; // По умолчанию расходы
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        transactionService = MainApp.getTransactionService();
        accountService = MainApp.getAccountService();
        categoryService = MainApp.getCategoryService();
        
        // Загрузка счетов
        loadAccounts();
        
        // Установка даты по умолчанию
        datePicker.setValue(LocalDate.now());
    }
    
    /**
     * Установить тип транзакции и загрузить соответствующие категории
     */
    public void setTransactionType(String type) {
        this.transactionType = type;
        loadCategoriesByType(type);
    }
    
    public void setStage(Stage stage) {
        this.stage = stage;
        // Применяем стили к сцене
        if (stage != null && stage.getScene() != null) {
            stage.getScene().getStylesheets().add(
                getClass().getResource("/styles/application.css").toExternalForm()
            );
        }
    }
    
    private void loadAccounts() {
        List<AccountService.AccountDTO> accounts = accountService.getAccounts();
        accountComboBox.getItems().clear();
        accountComboBox.getItems().addAll(accounts);
        
        // Настройка отображения названий счетов в ComboBox
        accountComboBox.setCellFactory(param -> new javafx.scene.control.ListCell<AccountService.AccountDTO>() {
            @Override
            protected void updateItem(AccountService.AccountDTO item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getName());
                }
            }
        });
        
        // Настройка отображения выбранного значения
        accountComboBox.setButtonCell(new javafx.scene.control.ListCell<AccountService.AccountDTO>() {
            @Override
            protected void updateItem(AccountService.AccountDTO item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getName());
                }
            }
        });
        
        // Добавляем слушатель на выбор счета для автоматического заполнения валюты
        accountComboBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && newVal.getCurrency() != null) {
                currencyField.setText(newVal.getCurrency());
            } else {
                currencyField.setText("");
            }
        });
        
        // Делаем поле валюты только для чтения
        currencyField.setEditable(false);
        currencyField.setStyle("-fx-background-color: #f5f5f5;");
    }
    
    private void loadCategoriesByType(String type) {
        List<CategoryService.CategoryDTO> allCategories = categoryService.getCategories();
        categoryComboBox.getItems().clear();
        
        // Фильтруем категории по типу
        for (CategoryService.CategoryDTO category : allCategories) {
            if (type.equals(category.getType())) {
                categoryComboBox.getItems().add(category);
            }
        }
        
        logger.info("Загружено категорий типа {}: {}", type, categoryComboBox.getItems().size());
    }
    
    @FXML
    private void handleCreate() {
        AccountService.AccountDTO account = accountComboBox.getValue();
        CategoryService.CategoryDTO category = categoryComboBox.getValue();
        String amountText = amountField.getText().trim();
        String description = descriptionArea.getText();
        
        if (account == null) {
            showAlert("Ошибка", "Выберите счет", Alert.AlertType.ERROR);
            return;
        }
        
        if (category == null) {
            showAlert("Ошибка", "Выберите категорию", Alert.AlertType.ERROR);
            return;
        }
        
        if (amountText.isEmpty()) {
            showAlert("Ошибка", "Введите сумму", Alert.AlertType.ERROR);
            return;
        }
        
        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            showAlert("Ошибка", "Неверный формат суммы", Alert.AlertType.ERROR);
            return;
        }
        
        LocalDate selectedDate = datePicker.getValue();
        if (selectedDate == null) {
            showAlert("Ошибка", "Выберите дату транзакции", Alert.AlertType.ERROR);
            return;
        }
        
        try {
            boolean success = transactionService.createTransaction(
                account.getId(),
                category.getId(),
                amount,
                transactionType, // Используем автоматически определенный тип
                description != null ? description : "",
                selectedDate
            );
            
            if (success) {
                logger.info("Транзакция успешно создана: account={}, category={}, amount={}, type={}", 
                    account.getId(), category.getId(), amount, transactionType);
                // Показываем уведомление относительно главного окна
                Stage mainStage = getMainStage();
                if (mainStage != null) {
                    ToastNotification.showSuccess(mainStage, "Транзакция успешно создана");
                }
                if (stage != null) {
                    stage.close();
                }
            } else {
                showAlert("Ошибка", "Не удалось создать транзакцию", Alert.AlertType.ERROR);
            }
        } catch (Exception e) {
            logger.error("Ошибка при создании транзакции", e);
            showAlert("Ошибка", "Ошибка при создании транзакции: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }
    
    @FXML
    private void handleCancel() {
        if (stage != null) {
            stage.close();
        }
    }
    
    private void showAlert(String title, String message, Alert.AlertType type) {
        Stage mainStage = getMainStage();
        if (mainStage != null) {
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
            ToastNotification.show(mainStage, message, notificationType);
        }
    }
    
    /**
     * Получает главное окно приложения
     */
    private Stage getMainStage() {
        if (stage != null && stage.getOwner() != null) {
            return (Stage) stage.getOwner();
        }
        return null;
    }
}

