package org.example.client.controller;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.example.client.MainApp;
import org.example.client.service.AccountService;
import org.example.client.util.ToastNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Контроллер для окна создания нового счета
 */
public class CreateAccountController implements Initializable {
    private static final Logger logger = LoggerFactory.getLogger(CreateAccountController.class);
    
    @FXML
    private TextField nameField;
    
    @FXML
    private ComboBox<String> typeComboBox;
    
    @FXML
    private TextField balanceField;
    
    @FXML
    private ComboBox<String> currencyComboBox;
    
    @FXML
    private Button createButton;
    
    @FXML
    private Button cancelButton;
    
    private Stage stage;
    private AccountService accountService;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        accountService = MainApp.getAccountService();
        
        // Заполнение ComboBox типов счетов (без CARD)
        typeComboBox.getItems().addAll("CASH", "CREDIT", "SAVINGS", "INVESTMENT");
        typeComboBox.setValue("CASH");
        
        // Заполнение ComboBox валют (только BYN, USD, EUR, RUB, PLN, CNY)
        currencyComboBox.getItems().addAll("BYN", "USD", "EUR", "RUB", "PLN", "CNY");
        currencyComboBox.setValue("BYN");
        
        // Установка значения по умолчанию для баланса
        balanceField.setText("0.0");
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
    
    @FXML
    private void handleCreate() {
        String name = nameField.getText().trim();
        String type = typeComboBox.getValue();
        String balanceText = balanceField.getText().trim();
        String currency = currencyComboBox.getValue();
        
        if (name.isEmpty()) {
            showAlert("Ошибка", "Введите название счета", Alert.AlertType.ERROR);
            return;
        }
        
        if (type == null || type.isEmpty()) {
            showAlert("Ошибка", "Выберите тип счета", Alert.AlertType.ERROR);
            return;
        }
        
        if (currency == null || currency.isEmpty()) {
            showAlert("Ошибка", "Выберите валюту", Alert.AlertType.ERROR);
            return;
        }
        
        double balance = 0.0;
        if (!balanceText.isEmpty()) {
            try {
                balance = Double.parseDouble(balanceText);
            } catch (NumberFormatException e) {
                showAlert("Ошибка", "Неверный формат баланса", Alert.AlertType.ERROR);
                return;
            }
        }
        
        try {
            boolean success = accountService.createAccount(name, type, balance, currency);
            if (success) {
                logger.info("Счет успешно создан: {} ({})", name, type);
                // Показываем уведомление относительно главного окна
                Stage mainStage = getMainStage();
                if (mainStage != null) {
                    ToastNotification.showSuccess(mainStage, "Счет успешно создан");
                }
                if (stage != null) {
                    stage.close();
                }
            } else {
                showAlert("Ошибка", "Не удалось создать счет", Alert.AlertType.ERROR);
            }
        } catch (Exception e) {
            logger.error("Ошибка при создании счета", e);
            showAlert("Ошибка", "Ошибка при создании счета: " + e.getMessage(), Alert.AlertType.ERROR);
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

