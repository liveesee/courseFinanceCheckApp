package org.example.client.controller;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.*;
import org.example.client.MainApp;
import org.example.client.model.UserSession;
import org.example.client.service.TransactionService.TransactionDTO;
import org.example.client.network.ServerClient;
import org.example.client.service.TransactionService;
import org.example.client.service.AuthService;
import org.example.client.util.Protocol;
import org.example.client.util.ToastNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import org.example.client.service.UserService;
import org.example.client.service.UserService.UserDTO;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

/**
 * Контроллер для настроек приложения
 */
public class SettingsController implements Initializable {
    private static final Logger logger = LoggerFactory.getLogger(SettingsController.class);
    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    
    @FXML
    private Label titleLabel;
    
    @FXML
    private Label userInfoLabel;
    
    @FXML
    private TextField usernameField;
    
    @FXML
    private TextField emailField;
    
    @FXML
    private Button editProfileButton;
    
    @FXML
    private Button saveProfileButton;
    
    @FXML
    private Button cancelProfileButton;
    
    @FXML
    private PasswordField currentPasswordField;
    
    @FXML
    private PasswordField newPasswordField;
    
    @FXML
    private PasswordField confirmPasswordField;
    
    @FXML
    private Button editPasswordButton;
    
    @FXML
    private Button savePasswordButton;
    
    @FXML
    private Button cancelPasswordButton;
    
    @FXML
    private Button exportDataButton;
    
    @FXML
    private Button backupButton;
    
    @FXML
    private Button restoreButton;
    
    @FXML
    private Button logoutButton;
    
    @FXML
    private VBox adminSection;
    
    @FXML
    private VBox profileSection;
    
    @FXML
    private VBox securitySection;
    
    @FXML
    private VBox exportDataSection;
    
    @FXML
    private VBox currencySection;
    
    @FXML
    private ComboBox<String> defaultCurrencyComboBox;
    
    @FXML
    private Button editCurrencyButton;
    
    @FXML
    private Button saveCurrencyButton;
    
    @FXML
    private Button cancelCurrencyButton;
    
    private ServerClient serverClient;
    private UserSession userSession;
    
    // Сохраняем оригинальные значения для отмены
    private String originalUsername;
    private String originalEmail;
    private String originalDefaultCurrency;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        logger.info("SettingsController: initialize() вызван");
        
        try {
            serverClient = MainApp.getServerClient();
            userSession = UserSession.getInstance();
            
            logger.info("SettingsController: сервисы получены, userSession.isLoggedIn() = {}", userSession.isLoggedIn());
            
            // Загружаем информацию о пользователе
            loadUserInfo();
            
            // Инициализация ComboBox с валютами (только BYN, USD, EUR, RUB, PLN, CNY)
            if (defaultCurrencyComboBox != null) {
                defaultCurrencyComboBox.getItems().addAll("BYN", "USD", "EUR", "RUB", "PLN", "CNY");
                defaultCurrencyComboBox.setEditable(false);
                defaultCurrencyComboBox.setDisable(true);
            }
            
            // Управление видимостью секций в зависимости от роли
            if (userSession.isAdmin()) {
                // Для админа: скрываем секции профиля, безопасности, главной валюты и экспорта данных, показываем раздел администратора
                if (profileSection != null) {
                    profileSection.setVisible(false);
                    profileSection.setManaged(false);
                }
                if (securitySection != null) {
                    securitySection.setVisible(false);
                    securitySection.setManaged(false);
                }
                if (currencySection != null) {
                    currencySection.setVisible(false);
                    currencySection.setManaged(false);
                }
                if (exportDataSection != null) {
                    exportDataSection.setVisible(false);
                    exportDataSection.setManaged(false);
                }
                if (adminSection != null) {
                    adminSection.setVisible(true);
                    adminSection.setManaged(true);
                }
                if (titleLabel != null) {
                    titleLabel.setText("Настройки приложения (Администратор)");
                }
                logger.info("Открыт раздел администратора для пользователя: {}", userSession.getUsername());
            } else {
                // Для обычного пользователя: показываем секции профиля, безопасности и главной валюты, скрываем раздел администратора
                if (profileSection != null) {
                    profileSection.setVisible(true);
                    profileSection.setManaged(true);
                }
                if (securitySection != null) {
                    securitySection.setVisible(true);
                    securitySection.setManaged(true);
                }
                if (currencySection != null) {
                    currencySection.setVisible(true);
                    currencySection.setManaged(true);
                }
                if (adminSection != null) {
                    adminSection.setVisible(false);
                    adminSection.setManaged(false);
                }
                
                // Загружаем главную валюту пользователя
                loadDefaultCurrency();
                
                // Заполняем поля профиля только для обычных пользователей
                if (userSession.isLoggedIn()) {
                    originalUsername = userSession.getUsername();
                    originalEmail = userSession.getEmail();
                    
                    logger.info("SettingsController: заполняем поля - username={}, email={}", originalUsername, originalEmail);
                    
                    if (usernameField != null && emailField != null) {
                        usernameField.setText(originalUsername);
                        emailField.setText(originalEmail);
                        
                        // Применяем стили для видимых границ (даже для нередактируемых полей)
                        usernameField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px;");
                        emailField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px;");
                        
                        logger.info("SettingsController: поля заполнены и стили применены");
                    } else {
                        logger.error("SettingsController: usernameField или emailField равны null!");
                    }
                } else {
                    logger.warn("SettingsController: пользователь не авторизован");
                }
                
                // Применяем стили для полей паролей
                if (currentPasswordField != null) {
                    currentPasswordField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px;");
                    currentPasswordField.setEditable(false);
                    currentPasswordField.setMouseTransparent(false);
                    currentPasswordField.setFocusTraversable(false);
                }
                if (newPasswordField != null) {
                    newPasswordField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px;");
                    newPasswordField.setEditable(false);
                    newPasswordField.setMouseTransparent(false);
                    newPasswordField.setFocusTraversable(false);
                }
                if (confirmPasswordField != null) {
                    confirmPasswordField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px;");
                    confirmPasswordField.setEditable(false);
                    confirmPasswordField.setMouseTransparent(false);
                    confirmPasswordField.setFocusTraversable(false);
                }
                
                if (titleLabel != null) {
                    titleLabel.setText("Настройки приложения");
                }
                logger.info("Открыт раздел пользователя для: {}", userSession.getUsername());
            }
            
            logger.info("SettingsController: инициализация завершена успешно");
        } catch (Exception e) {
            logger.error("SettingsController: ошибка при инициализации", e);
        }
    }
    
    /**
     * Загружает информацию о пользователе
     */
    private void loadUserInfo() {
        if (userSession.isLoggedIn()) {
            String role = userSession.getRole();
            String username = userSession.getUsername();
            String email = userSession.getEmail();
            
            userInfoLabel.setText(String.format("Пользователь: %s (%s) | Роль: %s", 
                username, email, role));
        } else {
            userInfoLabel.setText("Не удалось загрузить информацию о пользователе");
        }
    }
    
    /**
     * Загружает главную валюту пользователя
     */
    private void loadDefaultCurrency() {
        try {
            // Получаем информацию о пользователе с сервера
            String response = serverClient.sendRequest(
                Protocol.GET_USER,
                String.valueOf(userSession.getUserId())
            );
            
            if (response != null && response.startsWith(Protocol.OK)) {
                String[] parts = response.split("\\" + Protocol.DELIMITER);
                if (parts.length > 4) {
                    String defaultCurrency = parts[4].trim();
                    if (defaultCurrency != null && !defaultCurrency.isEmpty()) {
                        originalDefaultCurrency = defaultCurrency;
                        if (defaultCurrencyComboBox != null) {
                            defaultCurrencyComboBox.setValue(defaultCurrency);
                        }
                    } else {
                        originalDefaultCurrency = "RUB";
                        if (defaultCurrencyComboBox != null) {
                            defaultCurrencyComboBox.setValue("RUB");
                        }
                    }
                } else {
                    originalDefaultCurrency = "RUB";
                    if (defaultCurrencyComboBox != null) {
                        defaultCurrencyComboBox.setValue("RUB");
                    }
                }
            } else {
                originalDefaultCurrency = "RUB";
                if (defaultCurrencyComboBox != null) {
                    defaultCurrencyComboBox.setValue("RUB");
                }
            }
        } catch (Exception e) {
            logger.error("Ошибка при загрузке главной валюты", e);
            originalDefaultCurrency = "RUB";
            if (defaultCurrencyComboBox != null) {
                defaultCurrencyComboBox.setValue("RUB");
            }
        }
    }
    
    /**
     * Активация режима редактирования главной валюты
     */
    @FXML
    private void handleEditCurrency() {
        if (defaultCurrencyComboBox == null || editCurrencyButton == null || 
            saveCurrencyButton == null || cancelCurrencyButton == null) {
            return;
        }
        // Сохраняем оригинальное значение
        originalDefaultCurrency = defaultCurrencyComboBox.getValue();
        
        // Активируем редактирование
        defaultCurrencyComboBox.setDisable(false);
        
        // Показываем кнопки сохранения и отмены
        editCurrencyButton.setVisible(false);
        editCurrencyButton.setManaged(false);
        saveCurrencyButton.setVisible(true);
        saveCurrencyButton.setManaged(true);
        cancelCurrencyButton.setVisible(true);
        cancelCurrencyButton.setManaged(true);
    }
    
    /**
     * Отмена редактирования главной валюты
     */
    @FXML
    private void handleCancelCurrency() {
        if (defaultCurrencyComboBox == null || editCurrencyButton == null || 
            saveCurrencyButton == null || cancelCurrencyButton == null) {
            return;
        }
        // Восстанавливаем оригинальное значение
        defaultCurrencyComboBox.setValue(originalDefaultCurrency);
        
        // Деактивируем редактирование
        defaultCurrencyComboBox.setDisable(true);
        
        // Показываем кнопку редактирования
        editCurrencyButton.setVisible(true);
        editCurrencyButton.setManaged(true);
        saveCurrencyButton.setVisible(false);
        saveCurrencyButton.setManaged(false);
        cancelCurrencyButton.setVisible(false);
        cancelCurrencyButton.setManaged(false);
    }
    
    /**
     * Обработка сохранения главной валюты
     */
    @FXML
    private void handleSaveCurrency() {
        if (defaultCurrencyComboBox == null || editCurrencyButton == null || 
            saveCurrencyButton == null || cancelCurrencyButton == null) {
            return;
        }
        String newCurrency = defaultCurrencyComboBox.getValue();
        
        // Валидация
        if (newCurrency == null || newCurrency.trim().isEmpty()) {
            showAlert("Ошибка", "Выберите валюту.");
            return;
        }
        
        try {
            // Отправляем запрос на обновление главной валюты
            String response = serverClient.sendRequest(
                Protocol.UPDATE_DEFAULT_CURRENCY,
                String.valueOf(userSession.getUserId()),
                newCurrency
            );
            
            if (response != null && response.startsWith(Protocol.OK)) {
                // Обновляем оригинальное значение
                originalDefaultCurrency = newCurrency;
                
                // Деактивируем редактирование
                defaultCurrencyComboBox.setDisable(true);
                
                // Показываем кнопку редактирования
                editCurrencyButton.setVisible(true);
                editCurrencyButton.setManaged(true);
                saveCurrencyButton.setVisible(false);
                saveCurrencyButton.setManaged(false);
                cancelCurrencyButton.setVisible(false);
                cancelCurrencyButton.setManaged(false);
                
                // Показываем уведомление об успехе
                Stage mainStage = getStage();
                if (mainStage != null) {
                    ToastNotification.showSuccess(mainStage, "Главная валюта успешно обновлена");
                }
                
                // Обновляем таблицу сумм по категориям в меню "Транзакции", если оно открыто
                refreshTransactionsIfOpen();
            } else {
                showAlert("Ошибка", "Не удалось обновить главную валюту.");
            }
        } catch (Exception e) {
            logger.error("Ошибка при обновлении главной валюты", e);
            showAlert("Ошибка", "Ошибка при обновлении главной валюты: " + e.getMessage());
        }
    }
    
    /**
     * Активация режима редактирования профиля
     */
    @FXML
    private void handleEditProfile() {
        if (usernameField == null || emailField == null || editProfileButton == null || 
            saveProfileButton == null || cancelProfileButton == null) {
            return;
        }
        // Сохраняем оригинальные значения
        originalUsername = usernameField.getText();
        originalEmail = emailField.getText();
        
        // Активируем редактирование
        usernameField.setEditable(true);
        emailField.setEditable(true);
        
        // Обновляем стили для редактируемых полей
        usernameField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-background-color: #ffffff;");
        emailField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-background-color: #ffffff;");
        
        // Показываем кнопки сохранения и отмены
        editProfileButton.setVisible(false);
        editProfileButton.setManaged(false);
        saveProfileButton.setVisible(true);
        saveProfileButton.setManaged(true);
        cancelProfileButton.setVisible(true);
        cancelProfileButton.setManaged(true);
    }
    
    /**
     * Отмена редактирования профиля
     */
    @FXML
    private void handleCancelProfile() {
        if (usernameField == null || emailField == null || editProfileButton == null || 
            saveProfileButton == null || cancelProfileButton == null) {
            return;
        }
        // Восстанавливаем оригинальные значения
        usernameField.setText(originalUsername);
        emailField.setText(originalEmail);
        
        // Деактивируем редактирование
        usernameField.setEditable(false);
        emailField.setEditable(false);
        
        // Обновляем стили для нередактируемых полей
        usernameField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-background-color: #f5f5f7;");
        emailField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-background-color: #f5f5f7;");
        
        // Показываем кнопку редактирования
        editProfileButton.setVisible(true);
        editProfileButton.setManaged(true);
        saveProfileButton.setVisible(false);
        saveProfileButton.setManaged(false);
        cancelProfileButton.setVisible(false);
        cancelProfileButton.setManaged(false);
    }
    
    /**
     * Обработка обновления профиля
     */
    @FXML
    private void handleUpdateProfile() {
        if (usernameField == null || emailField == null || editProfileButton == null || 
            saveProfileButton == null || cancelProfileButton == null) {
            return;
        }
        String newUsername = usernameField.getText().trim();
        String newEmail = emailField.getText().trim();
        
        // Валидация
        if (newUsername.isEmpty()) {
            showAlert("Ошибка", "Имя пользователя не может быть пустым.");
            return;
        }
        
        if (newEmail.isEmpty() || !newEmail.contains("@")) {
            showAlert("Ошибка", "Введите корректный email адрес.");
            return;
        }
        
        try {
            // Отправляем запрос на обновление пользователя
            String response = serverClient.sendRequest(
                Protocol.UPDATE_USER,
                String.valueOf(userSession.getUserId()),
                newUsername,
                newEmail,
                "" // Пароль не изменяем
            );
            
            if (response != null && response.startsWith(Protocol.OK)) {
                // Обновляем сессию
                userSession.login(
                    userSession.getUserId(),
                    newUsername,
                    newEmail,
                    userSession.getRole()
                );
                
                // Обновляем оригинальные значения
                originalUsername = newUsername;
                originalEmail = newEmail;
                
                // Обновляем информацию о пользователе
                loadUserInfo();
                
                // Деактивируем редактирование
                usernameField.setEditable(false);
                emailField.setEditable(false);
                
                // Обновляем стили для нередактируемых полей
                usernameField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-background-color: #f5f5f7;");
                emailField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-background-color: #f5f5f7;");
                
                // Показываем кнопку редактирования
                editProfileButton.setVisible(true);
                editProfileButton.setManaged(true);
                saveProfileButton.setVisible(false);
                saveProfileButton.setManaged(false);
                cancelProfileButton.setVisible(false);
                cancelProfileButton.setManaged(false);
                
                showAlert("Успех", "Профиль успешно обновлен.");
                logger.info("Профиль пользователя {} обновлен", userSession.getUserId());
            } else {
                String errorMessage = response != null && response.contains(Protocol.DELIMITER) 
                    ? response.split("\\" + Protocol.DELIMITER, 2)[1] 
                    : "Не удалось обновить профиль.";
                showAlert("Ошибка", errorMessage);
            }
        } catch (Exception e) {
            logger.error("Ошибка при обновлении профиля", e);
            showAlert("Ошибка", "Произошла ошибка при обновлении профиля: " + e.getMessage());
        }
    }
    
    /**
     * Активация режима редактирования пароля
     */
    @FXML
    private void handleEditPassword() {
        if (currentPasswordField == null || newPasswordField == null || confirmPasswordField == null ||
            editPasswordButton == null || savePasswordButton == null || cancelPasswordButton == null) {
            return;
        }
        // Активируем редактирование
        currentPasswordField.setEditable(true);
        newPasswordField.setEditable(true);
        confirmPasswordField.setEditable(true);
        
        // Включаем возможность взаимодействия с полями
        currentPasswordField.setMouseTransparent(false);
        newPasswordField.setMouseTransparent(false);
        confirmPasswordField.setMouseTransparent(false);
        currentPasswordField.setFocusTraversable(true);
        newPasswordField.setFocusTraversable(true);
        confirmPasswordField.setFocusTraversable(true);
        
        // Обновляем стили для редактируемых полей
        currentPasswordField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-background-color: #ffffff;");
        newPasswordField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-background-color: #ffffff;");
        confirmPasswordField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-background-color: #ffffff;");
        
        // Очищаем поля
        currentPasswordField.clear();
        newPasswordField.clear();
        confirmPasswordField.clear();
        
        // Показываем кнопки сохранения и отмены
        editPasswordButton.setVisible(false);
        editPasswordButton.setManaged(false);
        savePasswordButton.setVisible(true);
        savePasswordButton.setManaged(true);
        cancelPasswordButton.setVisible(true);
        cancelPasswordButton.setManaged(true);
    }
    
    /**
     * Отмена редактирования пароля
     */
    @FXML
    private void handleCancelPassword() {
        if (currentPasswordField == null || newPasswordField == null || confirmPasswordField == null ||
            editPasswordButton == null || savePasswordButton == null || cancelPasswordButton == null) {
            return;
        }
        // Очищаем поля
        currentPasswordField.clear();
        newPasswordField.clear();
        confirmPasswordField.clear();
        
        // Деактивируем редактирование
        currentPasswordField.setEditable(false);
        newPasswordField.setEditable(false);
        confirmPasswordField.setEditable(false);
        
        // Настраиваем поля для отображения подсказки
        currentPasswordField.setMouseTransparent(false);
        newPasswordField.setMouseTransparent(false);
        confirmPasswordField.setMouseTransparent(false);
        currentPasswordField.setFocusTraversable(false);
        newPasswordField.setFocusTraversable(false);
        confirmPasswordField.setFocusTraversable(false);
        
        // Обновляем стили для нередактируемых полей
        currentPasswordField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-background-color: #f5f5f7;");
        newPasswordField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-background-color: #f5f5f7;");
        confirmPasswordField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-background-color: #f5f5f7;");
        
        // Показываем кнопку редактирования
        editPasswordButton.setVisible(true);
        editPasswordButton.setManaged(true);
        savePasswordButton.setVisible(false);
        savePasswordButton.setManaged(false);
        cancelPasswordButton.setVisible(false);
        cancelPasswordButton.setManaged(false);
    }
    
    /**
     * Обработка изменения пароля
     */
    @FXML
    private void handleChangePassword() {
        if (currentPasswordField == null || newPasswordField == null || confirmPasswordField == null ||
            editPasswordButton == null || savePasswordButton == null || cancelPasswordButton == null) {
            return;
        }
        String currentPassword = currentPasswordField.getText();
        String newPassword = newPasswordField.getText();
        String confirmPassword = confirmPasswordField.getText();
        
        // Валидация
        if (currentPassword.isEmpty()) {
            showAlert("Ошибка", "Введите текущий пароль.");
            return;
        }
        
        if (newPassword.isEmpty() || newPassword.length() < 2) {
            showAlert("Ошибка", "Новый пароль должен содержать не менее 2 символов.");
            return;
        }
        
        if (!newPassword.equals(confirmPassword)) {
            showAlert("Ошибка", "Новые пароли не совпадают.");
            return;
        }
        
        try {
            // Проверяем текущий пароль через логин
            String loginResponse = serverClient.sendRequest(
                Protocol.LOGIN,
                userSession.getUsername(),
                currentPassword
            );
            
            if (loginResponse == null || !loginResponse.startsWith(Protocol.AUTH_SUCCESS)) {
                showAlert("Ошибка", "Текущий пароль неверен.");
                return;
            }
            
            // Обновляем пароль через UPDATE_USER
            String response = serverClient.sendRequest(
                Protocol.UPDATE_USER,
                String.valueOf(userSession.getUserId()),
                userSession.getUsername(),
                userSession.getEmail(),
                newPassword
            );
            
            if (response != null && response.startsWith(Protocol.OK)) {
                // Очищаем поля
                currentPasswordField.clear();
                newPasswordField.clear();
                confirmPasswordField.clear();
                
                // Деактивируем редактирование
                currentPasswordField.setEditable(false);
                newPasswordField.setEditable(false);
                confirmPasswordField.setEditable(false);
                
                // Настраиваем поля для отображения подсказки
                currentPasswordField.setMouseTransparent(false);
                newPasswordField.setMouseTransparent(false);
                confirmPasswordField.setMouseTransparent(false);
                currentPasswordField.setFocusTraversable(false);
                newPasswordField.setFocusTraversable(false);
                confirmPasswordField.setFocusTraversable(false);
                
                // Обновляем стили для нередактируемых полей
                currentPasswordField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-background-color: #f5f5f7;");
                newPasswordField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-background-color: #f5f5f7;");
                confirmPasswordField.setStyle("-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-background-color: #f5f5f7;");
                
                // Показываем кнопку редактирования
                editPasswordButton.setVisible(true);
                editPasswordButton.setManaged(true);
                savePasswordButton.setVisible(false);
                savePasswordButton.setManaged(false);
                cancelPasswordButton.setVisible(false);
                cancelPasswordButton.setManaged(false);
                
                showAlert("Успех", "Пароль успешно изменен.");
                logger.info("Пароль пользователя {} изменен", userSession.getUserId());
            } else {
                String errorMessage = response != null && response.contains(Protocol.DELIMITER) 
                    ? response.split("\\" + Protocol.DELIMITER, 2)[1] 
                    : "Не удалось изменить пароль.";
                showAlert("Ошибка", errorMessage);
            }
        } catch (Exception e) {
            logger.error("Ошибка при изменении пароля", e);
            showAlert("Ошибка", "Произошла ошибка при изменении пароля: " + e.getMessage());
        }
    }
    
    /**
     * Обработка экспорта данных
     */
    @FXML
    private void handleExportData() {
        try {
            // Выбираем место сохранения файла
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Экспорт всех данных");
            fileChooser.setInitialFileName("Все_данные_" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            
            FileChooser.ExtensionFilter extFilter = new FileChooser.ExtensionFilter("Excel файлы (*.xlsx)", "*.xlsx");
            fileChooser.getExtensionFilters().add(extFilter);
            fileChooser.setSelectedExtensionFilter(extFilter);
            
            File file = fileChooser.showSaveDialog(exportDataButton.getScene().getWindow());
            
            if (file != null) {
                String filePath = file.getAbsolutePath();
                if (!filePath.endsWith(".xlsx")) {
                    filePath += ".xlsx";
                }
                
                // Используем TransactionService для получения всех транзакций
                TransactionService transactionService = MainApp.getTransactionService();
                
                // Получаем все транзакции без фильтрации по дате
                List<TransactionDTO> transactions = transactionService.getTransactions();
                
                if (transactions == null || transactions.isEmpty()) {
                    Stage stage = getStage();
                    if (stage != null) {
                        ToastNotification.showInfo(stage, "Нет данных для экспорта.");
                    }
                    logger.warn("Список транзакций пуст или null");
                    return;
                }
                
                logger.info("Получено транзакций для экспорта: {}", transactions.size());
                
                // Определяем период для отображения в файле
                LocalDate startDate = LocalDate.now().minusYears(10); // 10 лет назад
                LocalDate endDate = LocalDate.now().plusYears(1); // 1 год вперед
                String startDateStr = startDate.format(dateFormatter);
                String endDateStr = endDate.format(dateFormatter);
                
                // Создаем Excel файл локально на клиенте
                exportTransactionsToExcel(transactions, filePath, startDateStr, endDateStr);
                
                showAlert("Успех", "Данные успешно экспортированы в файл:\n" + filePath);
                logger.info("Данные экспортированы в файл: {}", filePath);
            }
        } catch (Exception e) {
            logger.error("Ошибка при экспорте данных", e);
            showAlert("Ошибка", "Произошла ошибка при экспорте данных: " + e.getMessage());
        }
    }
    
    /**
     * Экспорт транзакций в Excel файл
     */
    private void exportTransactionsToExcel(List<TransactionDTO> transactions, String filePath, 
                                           String startDateStr, String endDateStr) throws IOException {
        // Создаем Excel файл
        XSSFWorkbook workbook = new XSSFWorkbook();
        
        // Создаем стили
        CellStyle headerStyle = workbook.createCellStyle();
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setFontHeightInPoints((short) 12);
        headerStyle.setFont(headerFont);
        headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        headerStyle.setBorderBottom(BorderStyle.THIN);
        headerStyle.setBorderTop(BorderStyle.THIN);
        headerStyle.setBorderLeft(BorderStyle.THIN);
        headerStyle.setBorderRight(BorderStyle.THIN);
        headerStyle.setAlignment(HorizontalAlignment.CENTER);
        
        CellStyle dataStyle = workbook.createCellStyle();
        dataStyle.setBorderBottom(BorderStyle.THIN);
        dataStyle.setBorderTop(BorderStyle.THIN);
        dataStyle.setBorderLeft(BorderStyle.THIN);
        dataStyle.setBorderRight(BorderStyle.THIN);
        
        // Создаем лист для транзакций
        XSSFSheet sheet = workbook.createSheet("Транзакции");
        
        // Создаем заголовки
        Row headerRow = sheet.createRow(0);
        String[] headers = {"ID", "Дата", "Тип", "Категория", "Сумма", "Описание", "Счет"};
        for (int i = 0; i < headers.length; i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }
        
        // Заполняем данными
        int rowNum = 1;
        double totalIncome = 0;
        double totalExpense = 0;
        
        for (TransactionDTO transaction : transactions) {
            Row row = sheet.createRow(rowNum++);
            
            row.createCell(0).setCellValue(transaction.getId());
            row.createCell(1).setCellValue(transaction.getDate() != null ? transaction.getDate() : "");
            row.createCell(2).setCellValue(transaction.getType() != null ? transaction.getType() : "");
            row.createCell(3).setCellValue("Категория ID: " + transaction.getCategoryId());
            row.createCell(4).setCellValue(transaction.getAmount());
            row.createCell(5).setCellValue(transaction.getDescription() != null ? transaction.getDescription() : "");
            row.createCell(6).setCellValue("Счет ID: " + transaction.getAccountId());
            
            // Применяем стили к ячейкам
            for (int i = 0; i < headers.length; i++) {
                row.getCell(i).setCellStyle(dataStyle);
            }
            
            // Подсчитываем суммы
            if ("INCOME".equals(transaction.getType())) {
                totalIncome += transaction.getAmount();
            } else if ("EXPENSE".equals(transaction.getType())) {
                totalExpense += transaction.getAmount();
            }
        }
        
        // Добавляем итоговую строку
        Row totalRow = sheet.createRow(rowNum);
        org.apache.poi.ss.usermodel.Cell totalLabelCell = totalRow.createCell(0);
        totalLabelCell.setCellValue("ИТОГО:");
        totalLabelCell.setCellStyle(headerStyle);
        
        org.apache.poi.ss.usermodel.Cell totalIncomeCell = totalRow.createCell(3);
        totalIncomeCell.setCellValue("Доходы: " + totalIncome);
        totalIncomeCell.setCellStyle(headerStyle);
        
        org.apache.poi.ss.usermodel.Cell totalExpenseCell = totalRow.createCell(4);
        totalExpenseCell.setCellValue("Расходы: " + totalExpense);
        totalExpenseCell.setCellStyle(headerStyle);
        
        org.apache.poi.ss.usermodel.Cell balanceCell = totalRow.createCell(5);
        balanceCell.setCellValue("Баланс: " + (totalIncome - totalExpense));
        balanceCell.setCellStyle(headerStyle);
        
        // Добавляем информацию о периоде
        Row periodRow = sheet.createRow(rowNum + 1);
        org.apache.poi.ss.usermodel.Cell periodLabelCell = periodRow.createCell(0);
        periodLabelCell.setCellValue("Период:");
        periodLabelCell.setCellStyle(dataStyle);
        
        org.apache.poi.ss.usermodel.Cell periodValueCell = periodRow.createCell(1);
        periodValueCell.setCellValue(startDateStr + " - " + endDateStr);
        periodValueCell.setCellStyle(dataStyle);
        
        // Автоматически подгоняем ширину столбцов
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
        
        // Сохраняем файл
        try (FileOutputStream fileOut = new FileOutputStream(filePath)) {
            workbook.write(fileOut);
        }
        
        workbook.close();
        
        logger.info("Транзакции успешно экспортированы в файл: {}", filePath);
    }
    
    /**
     * Обработка резервного копирования (для администратора)
     * Сохраняет данные всех пользователей в Excel файл
     */
    @FXML
    private void handleBackup() {
        try {
            // Выбираем место для сохранения файла
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Сохранить резервную копию");
            fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Excel файлы", "*.xlsx")
            );
            fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Все файлы", "*.*")
            );
            
            // Устанавливаем имя файла по умолчанию
            String defaultFileName = "backup_" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + ".xlsx";
            fileChooser.setInitialFileName(defaultFileName);
            
            File file = fileChooser.showSaveDialog(backupButton.getScene().getWindow());
            if (file == null) {
                return; // Пользователь отменил выбор
            }
            
            // Получаем всех пользователей
            UserService userService = MainApp.getUserService();
            List<UserDTO> users = userService.getAllUsers();
            
            if (users.isEmpty()) {
                javafx.stage.Stage stage = (javafx.stage.Stage) backupButton.getScene().getWindow();
                ToastNotification.showWarning(stage, "Нет пользователей для резервного копирования");
                return;
            }
            
            // Создаем Excel файл
            XSSFWorkbook workbook = new XSSFWorkbook();
            
            // Создаем стили
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setFontHeightInPoints((short) 12);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            
            CellStyle dataStyle = workbook.createCellStyle();
            dataStyle.setBorderBottom(BorderStyle.THIN);
            dataStyle.setBorderTop(BorderStyle.THIN);
            dataStyle.setBorderLeft(BorderStyle.THIN);
            dataStyle.setBorderRight(BorderStyle.THIN);
            
            // Лист "Users"
            XSSFSheet usersSheet = workbook.createSheet("Users");
            Row usersHeaderRow = usersSheet.createRow(0);
            String[] usersHeaders = {"ID", "Username", "Email", "Password", "Role", "CreatedAt"};
            for (int i = 0; i < usersHeaders.length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = usersHeaderRow.createCell(i);
                cell.setCellValue(usersHeaders[i]);
                cell.setCellStyle(headerStyle);
            }
            
            // Лист "Accounts"
            XSSFSheet accountsSheet = workbook.createSheet("Accounts");
            Row accountsHeaderRow = accountsSheet.createRow(0);
            String[] accountsHeaders = {"ID", "UserId", "Name", "Type", "Balance", "Currency"};
            for (int i = 0; i < accountsHeaders.length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = accountsHeaderRow.createCell(i);
                cell.setCellValue(accountsHeaders[i]);
                cell.setCellStyle(headerStyle);
            }
            
            // Лист "Categories"
            XSSFSheet categoriesSheet = workbook.createSheet("Categories");
            Row categoriesHeaderRow = categoriesSheet.createRow(0);
            String[] categoriesHeaders = {"ID", "UserId", "Name", "Type", "Description"};
            for (int i = 0; i < categoriesHeaders.length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = categoriesHeaderRow.createCell(i);
                cell.setCellValue(categoriesHeaders[i]);
                cell.setCellStyle(headerStyle);
            }
            
            // Лист "Transactions"
            XSSFSheet transactionsSheet = workbook.createSheet("Transactions");
            Row transactionsHeaderRow = transactionsSheet.createRow(0);
            String[] transactionsHeaders = {"ID", "UserId", "AccountId", "CategoryId", "Amount", "Type", "Description", "Date"};
            for (int i = 0; i < transactionsHeaders.length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = transactionsHeaderRow.createCell(i);
                cell.setCellValue(transactionsHeaders[i]);
                cell.setCellStyle(headerStyle);
            }
            
            // Лист "Budgets"
            XSSFSheet budgetsSheet = workbook.createSheet("Budgets");
            Row budgetsHeaderRow = budgetsSheet.createRow(0);
            String[] budgetsHeaders = {"ID", "UserId", "Name", "StartDate", "EndDate", "TotalAmount", "Currency", "CategoryId"};
            for (int i = 0; i < budgetsHeaders.length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = budgetsHeaderRow.createCell(i);
                cell.setCellValue(budgetsHeaders[i]);
                cell.setCellStyle(headerStyle);
            }
            
            int usersRowNum = 1;
            int accountsRowNum = 1;
            int categoriesRowNum = 1;
            int transactionsRowNum = 1;
            int budgetsRowNum = 1;
            
            // Для каждого пользователя получаем его данные через сервер
            for (UserDTO user : users) {
                // Получаем пароль пользователя через сервер для резервной копии
                String passwordResponse = serverClient.sendRequest(
                    Protocol.GET_USER_PASSWORD_FOR_BACKUP,
                    String.valueOf(user.getId())
                );
                String password = "";
                if (passwordResponse != null && passwordResponse.startsWith(Protocol.OK)) {
                    String[] parts = passwordResponse.split("\\" + Protocol.DELIMITER, 2);
                    if (parts.length > 1) {
                        password = parts[1];
                    }
                }
                
                // Записываем пользователя
                Row userRow = usersSheet.createRow(usersRowNum++);
                userRow.createCell(0).setCellValue(user.getId());
                userRow.createCell(1).setCellValue(user.getUsername());
                userRow.createCell(2).setCellValue(user.getEmail());
                userRow.createCell(3).setCellValue(password); // Сохраняем пароль
                userRow.createCell(4).setCellValue(user.getRole());
                userRow.createCell(5).setCellValue(user.getCreatedAt() != null ? 
                    user.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : "");
                
                // Получаем данные пользователя через сервер
                String userDataResponse = serverClient.sendRequest(
                    Protocol.BACKUP_DATA,
                    String.valueOf(user.getId())
                );
                
                // Парсим ответ от сервера
                if (userDataResponse != null && userDataResponse.startsWith(Protocol.BACKUP_SUCCESS)) {
                    String userDataJson = userDataResponse.contains(Protocol.DELIMITER) 
                        ? userDataResponse.split("\\" + Protocol.DELIMITER, 2)[1] 
                        : "{}";
                    
                    Gson gson = new Gson();
                    try {
                        Map<String, Object> parsedUserData = gson.fromJson(userDataJson, Map.class);
                        if (parsedUserData != null) {
                            // Записываем счета
                            if (parsedUserData.containsKey("accounts")) {
                                List<Map<String, Object>> accounts = (List<Map<String, Object>>) parsedUserData.get("accounts");
                                for (Map<String, Object> account : accounts) {
                                    Row row = accountsSheet.createRow(accountsRowNum++);
                                    row.createCell(0).setCellValue(account.get("id") != null ? ((Double) account.get("id")).intValue() : 0);
                                    row.createCell(1).setCellValue(user.getId());
                                    row.createCell(2).setCellValue(account.get("name").toString());
                                    row.createCell(3).setCellValue(account.get("type").toString());
                                    row.createCell(4).setCellValue(account.get("balance") != null ? ((Number) account.get("balance")).doubleValue() : 0.0);
                                    row.createCell(5).setCellValue(account.get("currency").toString());
                                }
                            }
                            
                            // Записываем категории
                            if (parsedUserData.containsKey("categories")) {
                                List<Map<String, Object>> categories = (List<Map<String, Object>>) parsedUserData.get("categories");
                                for (Map<String, Object> category : categories) {
                                    Row row = categoriesSheet.createRow(categoriesRowNum++);
                                    row.createCell(0).setCellValue(category.get("id") != null ? ((Double) category.get("id")).intValue() : 0);
                                    row.createCell(1).setCellValue(user.getId());
                                    row.createCell(2).setCellValue(category.get("name").toString());
                                    row.createCell(3).setCellValue(category.get("type").toString());
                                    row.createCell(4).setCellValue(category.get("description") != null ? category.get("description").toString() : "");
                                }
                            }
                            
                            // Записываем транзакции
                            if (parsedUserData.containsKey("transactions")) {
                                List<Map<String, Object>> transactions = (List<Map<String, Object>>) parsedUserData.get("transactions");
                                for (Map<String, Object> transaction : transactions) {
                                    Row row = transactionsSheet.createRow(transactionsRowNum++);
                                    row.createCell(0).setCellValue(transaction.get("id") != null ? ((Number) transaction.get("id")).intValue() : 0);
                                    row.createCell(1).setCellValue(user.getId());
                                    row.createCell(2).setCellValue(transaction.get("accountId") != null ? ((Number) transaction.get("accountId")).intValue() : 0);
                                    row.createCell(3).setCellValue(transaction.get("categoryId") != null ? ((Number) transaction.get("categoryId")).intValue() : 0);
                                    row.createCell(4).setCellValue(transaction.get("amount") != null ? ((Number) transaction.get("amount")).doubleValue() : 0.0);
                                    row.createCell(5).setCellValue(transaction.get("type").toString());
                                    row.createCell(6).setCellValue(transaction.get("description") != null ? transaction.get("description").toString() : "");
                                    row.createCell(7).setCellValue(transaction.get("date").toString());
                                }
                            }
                            
                            // Записываем бюджеты
                            if (parsedUserData.containsKey("budgets")) {
                                List<Map<String, Object>> budgets = (List<Map<String, Object>>) parsedUserData.get("budgets");
                                for (Map<String, Object> budget : budgets) {
                                    Row row = budgetsSheet.createRow(budgetsRowNum++);
                                    row.createCell(0).setCellValue(budget.get("id") != null ? ((Number) budget.get("id")).intValue() : 0);
                                    row.createCell(1).setCellValue(user.getId());
                                    row.createCell(2).setCellValue(budget.get("name").toString());
                                    row.createCell(3).setCellValue(budget.get("startDate").toString());
                                    row.createCell(4).setCellValue(budget.get("endDate").toString());
                                    row.createCell(5).setCellValue(budget.get("totalAmount") != null ? ((Number) budget.get("totalAmount")).doubleValue() : 0.0);
                                    row.createCell(6).setCellValue(budget.get("currency").toString());
                                    row.createCell(7).setCellValue(budget.get("categoryId") != null ? ((Number) budget.get("categoryId")).intValue() : 0);
                                }
                            }
                        }
                    } catch (Exception e) {
                        logger.warn("Не удалось распарсить данные пользователя {}: {}", user.getId(), e.getMessage());
                    }
                }
            }
            
            // Автоматически подгоняем ширину колонок
            for (int i = 0; i < usersHeaders.length; i++) {
                usersSheet.autoSizeColumn(i);
            }
            for (int i = 0; i < accountsHeaders.length; i++) {
                accountsSheet.autoSizeColumn(i);
            }
            for (int i = 0; i < categoriesHeaders.length; i++) {
                categoriesSheet.autoSizeColumn(i);
            }
            for (int i = 0; i < transactionsHeaders.length; i++) {
                transactionsSheet.autoSizeColumn(i);
            }
            for (int i = 0; i < budgetsHeaders.length; i++) {
                budgetsSheet.autoSizeColumn(i);
            }
            
            // Сохраняем Excel файл
            try (FileOutputStream outputStream = new FileOutputStream(file)) {
                workbook.write(outputStream);
            }
            workbook.close();
            
            javafx.stage.Stage stage = (javafx.stage.Stage) backupButton.getScene().getWindow();
            ToastNotification.showSuccess(stage, "Резервная копия успешно создана: " + file.getAbsolutePath());
            logger.info("Резервная копия создана: {}", file.getAbsolutePath());
            
        } catch (Exception e) {
            logger.error("Ошибка при создании резервной копии", e);
            javafx.stage.Stage stage = (javafx.stage.Stage) backupButton.getScene().getWindow();
            ToastNotification.showError(stage, "Ошибка при создании резервной копии: " + e.getMessage());
        }
    }
    
    /**
     * Обработка восстановления данных (для администратора)
     * Восстанавливает данные из Excel файла, созданного при резервном копировании
     */
    @FXML
    private void handleRestore() {
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Подтверждение");
        confirmAlert.setHeaderText("Восстановление данных");
        confirmAlert.setContentText("Вы уверены, что хотите восстановить данные из резервной копии? Все текущие данные будут заменены.");
        
        javafx.stage.Stage alertStage = (javafx.stage.Stage) confirmAlert.getDialogPane().getScene().getWindow();
        alertStage.initOwner(restoreButton.getScene().getWindow());
        
        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    // Выбираем файл резервной копии
                    FileChooser fileChooser = new FileChooser();
                    fileChooser.setTitle("Выберите файл резервной копии");
                    fileChooser.getExtensionFilters().add(
                        new FileChooser.ExtensionFilter("Excel файлы", "*.xlsx")
                    );
                    fileChooser.getExtensionFilters().add(
                        new FileChooser.ExtensionFilter("Все файлы", "*.*")
                    );
                    
                    File file = fileChooser.showOpenDialog(restoreButton.getScene().getWindow());
                    
                    if (file == null) {
                        return; // Пользователь отменил выбор
                    }
                    
                    // Проверяем, что файл существует
                    if (!file.exists()) {
                        javafx.stage.Stage stage = (javafx.stage.Stage) restoreButton.getScene().getWindow();
                        ToastNotification.showError(stage, "Файл не найден");
                        return;
                    }
                    
                    // Читаем Excel файл
                    XSSFWorkbook workbook = new XSSFWorkbook(new FileInputStream(file));
                    
                    // Проверяем наличие необходимых листов
                    if (workbook.getSheet("Users") == null || 
                        workbook.getSheet("Accounts") == null ||
                        workbook.getSheet("Categories") == null ||
                        workbook.getSheet("Transactions") == null ||
                        workbook.getSheet("Budgets") == null) {
                        javafx.stage.Stage stage = (javafx.stage.Stage) restoreButton.getScene().getWindow();
                        ToastNotification.showError(stage, "Неверный формат файла резервной копии");
                        workbook.close();
                        return;
                    }
                    
                    // Читаем данные из Excel и преобразуем в JSON для отправки на сервер
                    Gson gson = new Gson();
                    Map<String, Object> backupData = new HashMap<>();
                    List<Map<String, Object>> usersData = new ArrayList<>();
                    
                    // Читаем пользователей
                    XSSFSheet usersSheet = workbook.getSheet("Users");
                    
                    // Вспомогательная функция для безопасного чтения ячеек
                    java.util.function.Function<org.apache.poi.ss.usermodel.Cell, String> getCellString = cell -> {
                        if (cell == null) return "";
                        try {
                            if (cell.getCellType() == org.apache.poi.ss.usermodel.CellType.STRING) {
                                return cell.getStringCellValue();
                            } else if (cell.getCellType() == org.apache.poi.ss.usermodel.CellType.NUMERIC) {
                                return String.valueOf((int) cell.getNumericCellValue());
                            } else {
                                return cell.toString();
                            }
                        } catch (Exception e) {
                            return "";
                        }
                    };
                    
                    java.util.function.Function<org.apache.poi.ss.usermodel.Cell, Double> getCellNumeric = cell -> {
                        if (cell == null) return 0.0;
                        try {
                            if (cell.getCellType() == org.apache.poi.ss.usermodel.CellType.NUMERIC) {
                                return cell.getNumericCellValue();
                            } else if (cell.getCellType() == org.apache.poi.ss.usermodel.CellType.STRING) {
                                return Double.parseDouble(cell.getStringCellValue());
                            } else {
                                return 0.0;
                            }
                        } catch (Exception e) {
                            return 0.0;
                        }
                    };
                    
                    // getLastRowNum() возвращает индекс последней строки (0-based), поэтому используем <=
                    int lastRowNum = usersSheet.getLastRowNum();
                    logger.debug("Чтение пользователей: всего строк в листе Users = {}", lastRowNum);
                    
                    // Определяем структуру файла: проверяем заголовки
                    Row headerRow = usersSheet.getRow(0);
                    boolean hasPasswordColumn = false;
                    if (headerRow != null) {
                        for (int col = 0; col <= headerRow.getLastCellNum(); col++) {
                            org.apache.poi.ss.usermodel.Cell headerCell = headerRow.getCell(col);
                            if (headerCell != null && "Password".equalsIgnoreCase(getCellString.apply(headerCell))) {
                                hasPasswordColumn = true;
                                break;
                            }
                        }
                    }
                    
                    for (int i = 1; i <= lastRowNum; i++) {
                        Row row = usersSheet.getRow(i);
                        if (row == null) continue;
                        
                        // Проверяем, что все необходимые ячейки существуют
                        // Минимум 5 колонок: ID, Username, Email, Role, CreatedAt
                        // Если есть колонка Password - 6 колонок
                        if (row.getCell(0) == null || row.getCell(1) == null || 
                            row.getCell(2) == null || row.getCell(3) == null) {
                            continue;
                        }
                        
                        int oldUserId = getCellNumeric.apply(row.getCell(0)).intValue();
                        String username = getCellString.apply(row.getCell(1));
                        String email = getCellString.apply(row.getCell(2));
                        
                        // Определяем индексы колонок в зависимости от наличия колонки Password
                        String password;
                        String role;
                        String createdAt;
                        
                        if (hasPasswordColumn) {
                            // Новый формат: ID, Username, Email, Password, Role, CreatedAt
                            if (row.getCell(3) == null || row.getCell(4) == null) {
                                continue;
                            }
                            password = getCellString.apply(row.getCell(3)); // Читаем пароль из файла
                            role = getCellString.apply(row.getCell(4));
                            createdAt = row.getCell(5) != null ? getCellString.apply(row.getCell(5)) : "";
                        } else {
                            // Старый формат: ID, Username, Email, Role, CreatedAt (без Password)
                            if (row.getCell(3) == null) {
                                continue;
                            }
                            password = ""; // Пароль будет сгенерирован на сервере
                            role = getCellString.apply(row.getCell(3));
                            createdAt = row.getCell(4) != null ? getCellString.apply(row.getCell(4)) : "";
                        }
                        
                        // Проверяем, существует ли пользователь через сервер
                        // (проверка будет выполнена на сервере при восстановлении)
                        
                        Map<String, Object> userData = new HashMap<>();
                        userData.put("id", oldUserId);
                        userData.put("username", username);
                        userData.put("email", email);
                        userData.put("password", password); // Сохраняем пароль из файла
                        userData.put("role", role);
                        userData.put("createdAt", createdAt);
                        
                        // Читаем счета пользователя
                        List<Map<String, Object>> accounts = new ArrayList<>();
                        XSSFSheet accountsSheet = workbook.getSheet("Accounts");
                        
                        for (int j = 1; j <= accountsSheet.getLastRowNum(); j++) {
                            Row accountRow = accountsSheet.getRow(j);
                            if (accountRow == null) continue;
                            
                            // Проверяем, что все необходимые ячейки существуют
                            if (accountRow.getCell(0) == null || accountRow.getCell(1) == null ||
                                accountRow.getCell(2) == null || accountRow.getCell(3) == null ||
                                accountRow.getCell(4) == null || accountRow.getCell(5) == null) {
                                continue;
                            }
                            
                            int accountUserId = getCellNumeric.apply(accountRow.getCell(1)).intValue();
                            if (accountUserId != oldUserId) continue;
                            
                            int oldAccountId = getCellNumeric.apply(accountRow.getCell(0)).intValue();
                            String name = getCellString.apply(accountRow.getCell(2));
                            String type = getCellString.apply(accountRow.getCell(3));
                            double balance = getCellNumeric.apply(accountRow.getCell(4));
                            String currency = getCellString.apply(accountRow.getCell(5));
                            
                            Map<String, Object> account = new HashMap<>();
                            account.put("id", oldAccountId);
                            account.put("name", name);
                            account.put("type", type);
                            account.put("balance", balance);
                            account.put("currency", currency);
                            accounts.add(account);
                        }
                        userData.put("accounts", accounts);
                        
                        // Читаем категории пользователя
                        List<Map<String, Object>> categories = new ArrayList<>();
                        XSSFSheet categoriesSheet = workbook.getSheet("Categories");
                        
                        for (int j = 1; j <= categoriesSheet.getLastRowNum(); j++) {
                            Row categoryRow = categoriesSheet.getRow(j);
                            if (categoryRow == null) continue;
                            
                            // Проверяем, что все необходимые ячейки существуют
                            if (categoryRow.getCell(0) == null || categoryRow.getCell(1) == null ||
                                categoryRow.getCell(2) == null || categoryRow.getCell(3) == null) {
                                continue;
                            }
                            
                            int categoryUserId = getCellNumeric.apply(categoryRow.getCell(1)).intValue();
                            if (categoryUserId != oldUserId) continue;
                            
                            int oldCategoryId = getCellNumeric.apply(categoryRow.getCell(0)).intValue();
                            String name = getCellString.apply(categoryRow.getCell(2));
                            String type = getCellString.apply(categoryRow.getCell(3));
                            String description = categoryRow.getCell(4) != null ? getCellString.apply(categoryRow.getCell(4)) : "";
                            
                            Map<String, Object> category = new HashMap<>();
                            category.put("id", oldCategoryId);
                            category.put("name", name);
                            category.put("type", type);
                            category.put("description", description);
                            categories.add(category);
                        }
                        userData.put("categories", categories);
                        
                        // Читаем транзакции пользователя
                        List<Map<String, Object>> transactions = new ArrayList<>();
                        XSSFSheet transactionsSheet = workbook.getSheet("Transactions");
                        
                        for (int j = 1; j <= transactionsSheet.getLastRowNum(); j++) {
                            Row transactionRow = transactionsSheet.getRow(j);
                            if (transactionRow == null) continue;
                            
                            // Проверяем, что все необходимые ячейки существуют
                            if (transactionRow.getCell(0) == null || transactionRow.getCell(1) == null || 
                                transactionRow.getCell(2) == null || transactionRow.getCell(3) == null ||
                                transactionRow.getCell(4) == null || transactionRow.getCell(5) == null || 
                                transactionRow.getCell(7) == null) {
                                continue;
                            }
                            
                            int transactionUserId = getCellNumeric.apply(transactionRow.getCell(1)).intValue();
                            if (transactionUserId != oldUserId) continue;
                            
                            int transactionId = getCellNumeric.apply(transactionRow.getCell(0)).intValue();
                            int accountId = getCellNumeric.apply(transactionRow.getCell(2)).intValue();
                            int categoryId = getCellNumeric.apply(transactionRow.getCell(3)).intValue();
                            double amount = getCellNumeric.apply(transactionRow.getCell(4));
                            String type = getCellString.apply(transactionRow.getCell(5));
                            String description = transactionRow.getCell(6) != null ? getCellString.apply(transactionRow.getCell(6)) : "";
                            String date = getCellString.apply(transactionRow.getCell(7));
                            
                            Map<String, Object> transaction = new HashMap<>();
                            transaction.put("id", transactionId);
                            transaction.put("accountId", accountId);
                            transaction.put("categoryId", categoryId);
                            transaction.put("amount", amount);
                            transaction.put("type", type);
                            transaction.put("description", description);
                            transaction.put("date", date);
                            transactions.add(transaction);
                        }
                        userData.put("transactions", transactions);
                        
                        // Читаем бюджеты пользователя
                        List<Map<String, Object>> budgets = new ArrayList<>();
                        XSSFSheet budgetsSheet = workbook.getSheet("Budgets");
                        
                        for (int j = 1; j <= budgetsSheet.getLastRowNum(); j++) {
                            Row budgetRow = budgetsSheet.getRow(j);
                            if (budgetRow == null) continue;
                            
                            // Проверяем, что все необходимые ячейки существуют
                            if (budgetRow.getCell(0) == null || budgetRow.getCell(1) == null || 
                                budgetRow.getCell(2) == null || budgetRow.getCell(3) == null ||
                                budgetRow.getCell(4) == null || budgetRow.getCell(5) == null || 
                                budgetRow.getCell(6) == null) {
                                continue;
                            }
                            
                            int budgetUserId = getCellNumeric.apply(budgetRow.getCell(1)).intValue();
                            if (budgetUserId != oldUserId) continue;
                            
                            int budgetId = getCellNumeric.apply(budgetRow.getCell(0)).intValue();
                            String name = getCellString.apply(budgetRow.getCell(2));
                            String startDate = getCellString.apply(budgetRow.getCell(3));
                            String endDate = getCellString.apply(budgetRow.getCell(4));
                            double totalAmount = getCellNumeric.apply(budgetRow.getCell(5));
                            String currency = getCellString.apply(budgetRow.getCell(6));
                            int categoryId = budgetRow.getCell(7) != null ? getCellNumeric.apply(budgetRow.getCell(7)).intValue() : 0;
                            
                            Map<String, Object> budget = new HashMap<>();
                            budget.put("id", budgetId);
                            budget.put("name", name);
                            budget.put("startDate", startDate);
                            budget.put("endDate", endDate);
                            budget.put("totalAmount", totalAmount);
                            budget.put("currency", currency);
                            budget.put("categoryId", categoryId > 0 ? categoryId : null);
                            budgets.add(budget);
                        }
                        userData.put("budgets", budgets);
                        
                        usersData.add(userData);
                    }
                    
                    backupData.put("users", usersData);
                    workbook.close();
                    
                    // Преобразуем в JSON для отправки на сервер
                    String jsonContent = gson.toJson(backupData);
                    String jsonForTransmission = jsonContent.replaceAll("\\r\\n|\\r|\\n", " ");
                    
                    logger.info("Восстановление данных: найдено {} пользователей в файле", usersData.size());
                    for (Map<String, Object> userData : usersData) {
                        List<?> accounts = (List<?>) userData.get("accounts");
                        List<?> categories = (List<?>) userData.get("categories");
                        List<?> transactions = (List<?>) userData.get("transactions");
                        List<?> budgets = (List<?>) userData.get("budgets");
                        logger.info("Пользователь ID={}, username={}, email={}: {} счетов, {} категорий, {} транзакций, {} бюджетов",
                            userData.get("id"),
                            userData.get("username"),
                            userData.get("email"),
                            accounts != null ? accounts.size() : 0,
                            categories != null ? categories.size() : 0,
                            transactions != null ? transactions.size() : 0,
                            budgets != null ? budgets.size() : 0);
                    }
                    
                    // Отправляем JSON на сервер для восстановления
                    String responseStr = serverClient.sendRequest(
                        Protocol.RESTORE_DATA,
                        String.valueOf(userSession.getUserId()),
                        jsonForTransmission
                    );
                    
                    if (responseStr != null && responseStr.startsWith(Protocol.RESTORE_SUCCESS)) {
                        javafx.stage.Stage stage = (javafx.stage.Stage) restoreButton.getScene().getWindow();
                        ToastNotification.showSuccess(stage, "Данные успешно восстановлены из резервной копии");
                        logger.info("Данные восстановлены из файла: {}", file.getAbsolutePath());
                    } else {
                        String errorMessage = responseStr != null && responseStr.contains(Protocol.DELIMITER) 
                            ? responseStr.split("\\" + Protocol.DELIMITER, 2)[1] 
                            : "Не удалось восстановить данные.";
                        javafx.stage.Stage stage = (javafx.stage.Stage) restoreButton.getScene().getWindow();
                        ToastNotification.showError(stage, "Ошибка восстановления: " + errorMessage);
                        logger.error("Ошибка при восстановлении данных: {}", errorMessage);
                    }
                } catch (java.io.IOException e) {
                    logger.error("Ошибка при чтении файла резервной копии", e);
                    javafx.stage.Stage stage = (javafx.stage.Stage) restoreButton.getScene().getWindow();
                    ToastNotification.showError(stage, "Ошибка при чтении файла: " + e.getMessage());
                } catch (Exception e) {
                    logger.error("Ошибка при восстановлении данных", e);
                    javafx.stage.Stage stage = (javafx.stage.Stage) restoreButton.getScene().getWindow();
                    ToastNotification.showError(stage, "Ошибка при восстановлении данных: " + e.getMessage());
                }
            }
        });
    }
    
    /**
     * Показывает toast-уведомление
     */
    private void showAlert(String title, String message) {
        Stage stage = getStage();
        if (stage != null) {
            // Определяем тип уведомления по заголовку
            ToastNotification.NotificationType type = ToastNotification.NotificationType.INFO;
            if (title.contains("Ошибка") || title.contains("Ошибка")) {
                type = ToastNotification.NotificationType.ERROR;
            } else if (title.contains("Успех") || title.contains("Успешно")) {
                type = ToastNotification.NotificationType.SUCCESS;
            } else if (title.contains("Предупреждение") || title.contains("Внимание")) {
                type = ToastNotification.NotificationType.WARNING;
            }
            ToastNotification.show(stage, message, type);
        }
    }
    
    /**
     * Получает Stage из контроллера
     */
    private Stage getStage() {
        if (titleLabel != null) {
            return ToastNotification.getStage(titleLabel);
        }
        if (exportDataButton != null) {
            return ToastNotification.getStage(exportDataButton);
        }
        return null;
    }
    
    /**
     * Обновляет таблицу сумм по категориям в меню "Транзакции", если оно открыто
     */
    private void refreshTransactionsIfOpen() {
        try {
            // Получаем MainController через MainApp
            MainController mainController = MainApp.getMainController();
            if (mainController != null) {
                TransactionsController transactionsController = mainController.getCurrentTransactionsController();
                if (transactionsController != null) {
                    // Обновляем данные
                    javafx.application.Platform.runLater(() -> {
                        transactionsController.refreshCategorySummary();
                    });
                }
            }
        } catch (Exception e) {
            logger.warn("Не удалось обновить таблицу сумм по категориям: {}", e.getMessage());
        }
    }
    
    /**
     * Обработка выхода из аккаунта
     */
    @FXML
    private void handleLogout() {
        try {
            // Получаем Stage из сцены
            Stage currentStage = (Stage) logoutButton.getScene().getWindow();
            
            // Выход из системы
            AuthService authService = MainApp.getAuthService();
            if (authService != null) {
                authService.logout();
            }
            
            // Закрываем текущее окно
            currentStage.close();
            
            // Открываем окно авторизации
            javafx.application.Platform.runLater(() -> {
                MainApp mainApp = MainApp.getInstance();
                if (mainApp != null) {
                    mainApp.showAuthWindow();
                    logger.info("Выход из аккаунта выполнен");
                } else {
                    logger.error("Экземпляр MainApp не найден");
                    javafx.application.Platform.exit();
                }
            });
        } catch (Exception e) {
            logger.error("Ошибка при выходе из аккаунта", e);
            javafx.application.Platform.exit();
        }
    }
}
