package org.example.client.controller;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.example.client.MainApp;
import org.example.client.service.AuthService;
import org.example.client.util.ToastNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Контроллер для окна авторизации и регистрации
 */
public class AuthController implements Initializable {
    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);
    
    private MainApp mainApp;
    private Stage authStage;
    
    @FXML
    private AnchorPane authPane;
    
    @FXML
    private VBox loginForm;
    
    @FXML
    private VBox registerForm;
    
    @FXML
    private TextField loginUsernameField;
    
    @FXML
    private PasswordField loginPasswordField;
    
    @FXML
    private Button loginButton;
    
    @FXML
    private Hyperlink registerLink;
    
    @FXML
    private TextField registerUsernameField;
    
    @FXML
    private TextField registerEmailField;
    
    @FXML
    private PasswordField registerPasswordField;
    
    @FXML
    private Button registerButton;
    
    @FXML
    private Hyperlink loginLink;
    
    @FXML
    private void handleLogin() {
        String username = loginUsernameField.getText().trim();
        String password = loginPasswordField.getText();
        
        if (username.isEmpty() || password.isEmpty()) {
            showAlert("Ошибка", "Заполните все поля", Alert.AlertType.ERROR);
            return;
        }
        
        AuthService authService = MainApp.getAuthService();
        if (authService.login(username, password)) {
            logger.info("Пользователь {} успешно авторизован", username);
            mainApp.showMainWindow(authStage);
        } else {
            showAlert("Ошибка авторизации", "Неверное имя пользователя или пароль", Alert.AlertType.ERROR);
            loginPasswordField.clear();
        }
    }
    
    @FXML
    private void handleRegister() {
        String username = registerUsernameField.getText().trim();
        String email = registerEmailField.getText().trim();
        String password = registerPasswordField.getText();
        
        if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            showAlert("Ошибка", "Заполните все поля", Alert.AlertType.ERROR);
            return;
        }
        
        if (!email.contains("@")) {
            showAlert("Ошибка", "Неверный формат email", Alert.AlertType.ERROR);
            return;
        }
        
        AuthService authService = MainApp.getAuthService();
        if (authService.register(username, email, password)) {
            showAlert("Успех", "Регистрация прошла успешно. Теперь вы можете войти.", Alert.AlertType.INFORMATION);
            registerUsernameField.clear();
            registerEmailField.clear();
            registerPasswordField.clear();
            // Переключаемся на форму входа после успешной регистрации
            showLoginForm();
        } else {
            showAlert("Ошибка регистрации", "Пользователь с таким именем или email уже существует", Alert.AlertType.ERROR);
        }
    }
    
    @FXML
    private void showLoginForm() {
        loginForm.setVisible(true);
        loginForm.setManaged(true);
        registerForm.setVisible(false);
        registerForm.setManaged(false);
        // Очищаем поля регистрации
        registerUsernameField.clear();
        registerEmailField.clear();
        registerPasswordField.clear();
    }
    
    @FXML
    private void showRegisterForm() {
        registerForm.setVisible(true);
        registerForm.setManaged(true);
        loginForm.setVisible(false);
        loginForm.setManaged(false);
        // Очищаем поля входа
        loginUsernameField.clear();
        loginPasswordField.clear();
    }
    
    private void showAlert(String title, String message, Alert.AlertType type) {
        if (authStage != null) {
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
            ToastNotification.show(authStage, message, notificationType);
        }
    }
    
    public void setMainApp(MainApp mainApp) {
        this.mainApp = mainApp;
    }
    
    public void setAuthStage(Stage authStage) {
        this.authStage = authStage;
    }
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Инициализация формы
    }
}

