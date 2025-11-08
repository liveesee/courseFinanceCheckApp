package org.example.client.controller;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.example.client.MainApp;
import org.example.client.service.UserService;
import org.example.client.service.UserService.UserDTO;
import org.example.client.util.Protocol;
import org.example.client.util.ToastNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Контроллер для окна редактирования пользователя
 */
public class EditUserController implements Initializable {
    private static final Logger logger = LoggerFactory.getLogger(EditUserController.class);
    
    @FXML
    private TextField usernameField;
    
    @FXML
    private TextField emailField;
    
    @FXML
    private PasswordField passwordField;
    
    @FXML
    private ComboBox<String> roleComboBox;
    
    @FXML
    private Button saveButton;
    
    @FXML
    private Button cancelButton;
    
    private Stage stage;
    private UserService userService;
    private UserDTO user;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        userService = MainApp.getUserService();
        
        // Заполнение ComboBox ролей
        roleComboBox.getItems().addAll(Protocol.ROLE_USER, Protocol.ROLE_ADMIN);
    }
    
    public void setStage(Stage stage) {
        this.stage = stage;
    }
    
    public void setUser(UserDTO user) {
        this.user = user;
        if (user != null) {
            usernameField.setText(user.getUsername());
            emailField.setText(user.getEmail());
            roleComboBox.setValue(user.getRole());
            // Пароль не заполняем - пользователь может оставить пустым, чтобы не менять
        }
    }
    
    @FXML
    private void handleSave() {
        if (user == null) {
            showAlert("Ошибка", "Пользователь не выбран", Alert.AlertType.ERROR);
            return;
        }
        
        String username = usernameField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        String role = roleComboBox.getValue();
        
        if (username.isEmpty()) {
            showAlert("Ошибка", "Введите имя пользователя", Alert.AlertType.ERROR);
            return;
        }
        
        if (email.isEmpty() || !email.contains("@")) {
            showAlert("Ошибка", "Введите корректный email адрес", Alert.AlertType.ERROR);
            return;
        }
        
        // Пароль проверяем только если он указан
        if (!password.isEmpty() && password.length() < 2) {
            showAlert("Ошибка", "Пароль должен содержать не менее 2 символов", Alert.AlertType.ERROR);
            return;
        }
        
        try {
            // Если пароль пустой, передаем null
            String passwordToUpdate = password.isEmpty() ? null : password;
            boolean success = userService.updateUser(user.getId(), username, email, passwordToUpdate, role);
            if (success) {
                logger.info("Пользователь успешно обновлен: ID={}", user.getId());
                // Показываем уведомление относительно главного окна
                Stage mainStage = getMainStage();
                if (mainStage != null) {
                    ToastNotification.showSuccess(mainStage, "Пользователь успешно обновлен");
                }
                if (stage != null) {
                    stage.close();
                }
            } else {
                showAlert("Ошибка", "Не удалось обновить пользователя", Alert.AlertType.ERROR);
            }
        } catch (Exception e) {
            logger.error("Ошибка при обновлении пользователя", e);
            showAlert("Ошибка", "Ошибка при обновлении пользователя: " + e.getMessage(), Alert.AlertType.ERROR);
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

