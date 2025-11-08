package org.example.client.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.example.client.MainApp;
import org.example.client.model.UserSession;
import org.example.client.service.UserService;
import org.example.client.service.UserService.UserDTO;
import org.example.client.util.Protocol;
import org.example.client.util.ToastNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

/**
 * Контроллер для управления пользователями (для администратора)
 */
public class UsersManagementController implements Initializable {
    private static final Logger logger = LoggerFactory.getLogger(UsersManagementController.class);
    
    @FXML
    private Label usersLabel;
    
    @FXML
    private TableView<UserDTO> usersTable;
    
    @FXML
    private TableColumn<UserDTO, Integer> idColumn;
    
    @FXML
    private TableColumn<UserDTO, String> usernameColumn;
    
    @FXML
    private TableColumn<UserDTO, String> emailColumn;
    
    @FXML
    private TableColumn<UserDTO, String> roleColumn;
    
    @FXML
    private TableColumn<UserDTO, String> createdAtColumn;
    
    @FXML
    private Button createButton;
    
    @FXML
    private Button editButton;
    
    @FXML
    private Button deleteButton;
    
    @FXML
    private TextField searchField;
    
    @FXML
    private Button searchButton;
    
    @FXML
    private DatePicker startDatePicker;
    
    @FXML
    private DatePicker endDatePicker;
    
    @FXML
    private Button filterByDateButton;
    
    @FXML
    private Button refreshButton;
    
    private ObservableList<UserDTO> usersData;
    private ObservableList<UserDTO> allUsersData;
    private UserService userService;
    private UserDTO selectedUser = null;
    
    // Храним текущие фильтры
    private String currentSearchTerm = "";
    private LocalDate currentStartDate = null;
    private LocalDate currentEndDate = null;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        userService = MainApp.getUserService();
        usersData = FXCollections.observableArrayList();
        allUsersData = FXCollections.observableArrayList();
        
        // Настройка DatePicker'ов
        if (startDatePicker != null && endDatePicker != null) {
            startDatePicker.setPromptText("Начальная дата");
            endDatePicker.setPromptText("Конечная дата");
        }
        
        // Настройка таблицы пользователей
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        usernameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
        emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
        roleColumn.setCellValueFactory(new PropertyValueFactory<>("role"));
        
        // Настройка колонки даты регистрации с форматированием
        createdAtColumn.setCellValueFactory(cellData -> {
            UserDTO user = cellData.getValue();
            if (user != null) {
                // Возвращаем простую строку для отображения
                return new javafx.beans.property.SimpleStringProperty(
                    user.getCreatedAt() != null ? formatCreatedAt(user.getCreatedAt()) : ""
                );
            }
            return new javafx.beans.property.SimpleStringProperty("");
        });
        
        createdAtColumn.setCellFactory(column -> {
            TableCell<UserDTO, String> cell = new TableCell<UserDTO, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        setText(item);
                        setAlignment(javafx.geometry.Pos.CENTER);
                        setStyle("-fx-alignment: center;");
                    }
                }
            };
            return cell;
        });
        
        // Центрирование данных в колонках
        idColumn.setCellFactory(column -> {
            TableCell<UserDTO, Integer> cell = new TableCell<UserDTO, Integer>() {
                @Override
                protected void updateItem(Integer item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        setText(String.valueOf(item));
                        setAlignment(javafx.geometry.Pos.CENTER);
                        setStyle("-fx-alignment: center;");
                    }
                }
            };
            return cell;
        });
        
        usernameColumn.setCellFactory(column -> {
            TableCell<UserDTO, String> cell = new TableCell<UserDTO, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        setText(item);
                        setAlignment(javafx.geometry.Pos.CENTER);
                        setStyle("-fx-alignment: center;");
                    }
                }
            };
            return cell;
        });
        
        emailColumn.setCellFactory(column -> {
            TableCell<UserDTO, String> cell = new TableCell<UserDTO, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        setText(item);
                        setAlignment(javafx.geometry.Pos.CENTER);
                        setStyle("-fx-alignment: center;");
                    }
                }
            };
            return cell;
        });
        
        roleColumn.setCellFactory(column -> {
            TableCell<UserDTO, String> cell = new TableCell<UserDTO, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        setText(item);
                        setAlignment(javafx.geometry.Pos.CENTER);
                        setStyle("-fx-alignment: center;");
                    }
                }
            };
            return cell;
        });
        
        // Настройка автоматического растягивания колонок на всю ширину таблицы
        usersTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        
        // Устанавливаем минимальную ширину колонок и пропорциональное масштабирование
        idColumn.setMinWidth(50);
        idColumn.prefWidthProperty().bind(usersTable.widthProperty().multiply(0.08));
        
        usernameColumn.setMinWidth(100);
        usernameColumn.prefWidthProperty().bind(usersTable.widthProperty().multiply(0.22));
        
        emailColumn.setMinWidth(150);
        emailColumn.prefWidthProperty().bind(usersTable.widthProperty().multiply(0.35));
        
        roleColumn.setMinWidth(80);
        roleColumn.prefWidthProperty().bind(usersTable.widthProperty().multiply(0.15));
        
        createdAtColumn.setMinWidth(150);
        createdAtColumn.prefWidthProperty().bind(usersTable.widthProperty().multiply(0.20));
        
        // Отключаем горизонтальный скроллбар
        usersTable.skinProperty().addListener((obs, oldSkin, newSkin) -> {
            if (newSkin != null) {
                javafx.scene.control.ScrollBar hScrollBar = (javafx.scene.control.ScrollBar) usersTable.lookup(".scroll-bar:horizontal");
                if (hScrollBar != null) {
                    hScrollBar.setVisible(false);
                    hScrollBar.setManaged(false);
                }
            }
        });
        
        usersTable.setItems(usersData);
        
        // Настройка стилей строк в зависимости от роли и обработка кликов
        usersTable.setRowFactory(tv -> {
            TableRow<UserDTO> row = new TableRow<UserDTO>() {
                @Override
                protected void updateItem(UserDTO user, boolean empty) {
                    super.updateItem(user, empty);
                    if (empty || user == null) {
                        setStyle("");
                    } else {
                        // Выделяем строки с ролью ADMIN желтым цветом
                        if (Protocol.ROLE_ADMIN.equals(user.getRole())) {
                            // Используем более спокойный желтый цвет
                            if (isSelected()) {
                                // При выделении комбинируем желтый фон с цветом выделения
                                setStyle("-fx-background-color: #fff9e6, #cce5ff; -fx-background-insets: 0, 1;");
                            } else {
                                setStyle("-fx-background-color: #fff9e6;");
                            }
                        } else {
                            setStyle("");
                        }
                    }
                }
            };
            
            // Обработка кликов для снятия выделения
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 1 && row.isEmpty()) {
                    usersTable.getSelectionModel().clearSelection();
                }
            });
            
            // Обновляем стиль при изменении выделения
            row.selectedProperty().addListener((obs, wasSelected, isNowSelected) -> {
                if (!row.isEmpty()) {
                    UserDTO user = row.getItem();
                    if (user != null && Protocol.ROLE_ADMIN.equals(user.getRole())) {
                        if (isNowSelected) {
                            row.setStyle("-fx-background-color: #fff9e6, #cce5ff; -fx-background-insets: 0, 1;");
                        } else {
                            row.setStyle("-fx-background-color: #fff9e6;");
                        }
                    }
                }
            });
            
            return row;
        });
        
        usersTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            selectedUser = newVal;
            logger.info("Выбран пользователь: {}", newVal != null ? newVal.getUsername() : "null");
            // Обновляем доступность кнопок редактирования и удаления
            updateButtonStates();
        });
        
        loadUsers();
        updateButtonStates();
    }
    
    /**
     * Обновляет состояние кнопок в зависимости от выбранного пользователя
     */
    private void updateButtonStates() {
        boolean hasSelection = selectedUser != null;
        editButton.setDisable(!hasSelection);
        deleteButton.setDisable(!hasSelection);
    }
    
    @FXML
    private void handleCreateUser() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/CreateUserView.fxml"));
            Parent root = loader.load();
            
            CreateUserController controller = loader.getController();
            
            Scene scene = new Scene(root, 450, 380);
            scene.getStylesheets().add(getClass().getResource("/styles/application.css").toExternalForm());
            
            Stage stage = new Stage();
            stage.setTitle("Создать нового пользователя");
            stage.setScene(scene);
            stage.setMinWidth(450);
            stage.setMinHeight(380);
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(createButton.getScene().getWindow());
            
            controller.setStage(stage);
            
            stage.setOnCloseRequest(e -> {
                loadUsers();
            });
            
            stage.showAndWait();
            
            loadUsers();
        } catch (Exception e) {
            logger.error("Ошибка при открытии окна создания пользователя", e);
            javafx.stage.Stage stage = (javafx.stage.Stage) createButton.getScene().getWindow();
            ToastNotification.showError(stage, "Не удалось открыть окно создания пользователя");
        }
    }
    
    @FXML
    private void handleEditUser() {
        if (selectedUser == null) {
            javafx.stage.Stage stage = (javafx.stage.Stage) editButton.getScene().getWindow();
            ToastNotification.showWarning(stage, "Выберите пользователя для редактирования");
            return;
        }
        
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/EditUserView.fxml"));
            Parent root = loader.load();
            
            EditUserController controller = loader.getController();
            controller.setUser(selectedUser);
            
            Scene scene = new Scene(root, 450, 380);
            scene.getStylesheets().add(getClass().getResource("/styles/application.css").toExternalForm());
            
            Stage stage = new Stage();
            stage.setTitle("Редактировать пользователя");
            stage.setScene(scene);
            stage.setMinWidth(450);
            stage.setMinHeight(380);
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(editButton.getScene().getWindow());
            
            controller.setStage(stage);
            
            stage.setOnCloseRequest(e -> {
                loadUsers();
            });
            
            stage.showAndWait();
            
            loadUsers();
        } catch (Exception e) {
            logger.error("Ошибка при открытии окна редактирования пользователя", e);
            javafx.stage.Stage stage = (javafx.stage.Stage) editButton.getScene().getWindow();
            ToastNotification.showError(stage, "Не удалось открыть окно редактирования пользователя");
        }
    }
    
    @FXML
    private void handleDeleteUser() {
        if (selectedUser == null) {
            javafx.stage.Stage stage = (javafx.stage.Stage) deleteButton.getScene().getWindow();
            ToastNotification.showWarning(stage, "Выберите пользователя для удаления");
            return;
        }
        
        // Проверяем, не пытается ли админ удалить сам себя
        int currentUserId = UserSession.getInstance().getUserId();
        if (selectedUser.getId() == currentUserId) {
            javafx.stage.Stage stage = (javafx.stage.Stage) deleteButton.getScene().getWindow();
            ToastNotification.showError(stage, "Администратор не может удалить сам себя");
            return;
        }
        
        // Подтверждение удаления
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Подтверждение удаления");
        alert.setHeaderText("Удалить пользователя?");
        alert.setContentText("Вы уверены, что хотите удалить пользователя \"" + selectedUser.getUsername() + "\"?");
        
        javafx.stage.Stage alertStage = (javafx.stage.Stage) alert.getDialogPane().getScene().getWindow();
        alertStage.initOwner(deleteButton.getScene().getWindow());
        
        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    boolean success = userService.deleteUser(selectedUser.getId());
                    if (success) {
                        logger.info("Пользователь удален: ID={}", selectedUser.getId());
                        javafx.stage.Stage stage = (javafx.stage.Stage) deleteButton.getScene().getWindow();
                        ToastNotification.showSuccess(stage, "Пользователь успешно удален");
                        selectedUser = null;
                        loadUsers();
                        updateButtonStates();
                    } else {
                        javafx.stage.Stage stage = (javafx.stage.Stage) deleteButton.getScene().getWindow();
                        ToastNotification.showError(stage, "Не удалось удалить пользователя");
                    }
                } catch (Exception e) {
                    logger.error("Ошибка при удалении пользователя", e);
                    javafx.stage.Stage stage = (javafx.stage.Stage) deleteButton.getScene().getWindow();
                    ToastNotification.showError(stage, "Ошибка при удалении пользователя: " + e.getMessage());
                }
            }
        });
    }
    
    @FXML
    private void handleRefresh() {
        // Сбрасываем фильтры
        searchField.clear();
        startDatePicker.setValue(null);
        endDatePicker.setValue(null);
        currentSearchTerm = "";
        currentStartDate = null;
        currentEndDate = null;
        loadUsers();
    }
    
    private void loadUsers() {
        try {
            List<UserDTO> users = userService.getAllUsers();
            allUsersData.clear();
            allUsersData.addAll(users);
            logger.info("Загружено пользователей: {}", users.size());
            
            // Применяем текущий фильтр поиска
            filterUsers();
            
            if (allUsersData.isEmpty()) {
                javafx.stage.Stage stage = (javafx.stage.Stage) refreshButton.getScene().getWindow();
                ToastNotification.showInfo(stage, "Нет пользователей для отображения");
            }
        } catch (Exception e) {
            logger.error("Ошибка при загрузке пользователей", e);
            javafx.stage.Stage stage = (javafx.stage.Stage) refreshButton.getScene().getWindow();
            ToastNotification.showError(stage, "Ошибка при загрузке пользователей: " + e.getMessage());
        }
    }
    
    /**
     * Фильтрует пользователей по поисковому запросу и датам
     */
    private void filterUsers() {
        // Сохраняем текущие фильтры
        currentSearchTerm = searchField.getText().trim().toLowerCase();
        
        usersData.clear();
        
        // Применяем все фильтры
        for (UserDTO user : allUsersData) {
            boolean matches = true;
            
            // Фильтр по поисковому запросу
            if (!currentSearchTerm.isEmpty()) {
                boolean searchMatches = false;
                if (user.getUsername() != null && user.getUsername().toLowerCase().contains(currentSearchTerm)) {
                    searchMatches = true;
                }
                if (!searchMatches && user.getEmail() != null && user.getEmail().toLowerCase().contains(currentSearchTerm)) {
                    searchMatches = true;
                }
                if (!searchMatches) {
                    matches = false;
                }
            }
            
            // Фильтр по дате регистрации
            if (matches && (currentStartDate != null || currentEndDate != null)) {
                if (user.getCreatedAt() != null) {
                    LocalDate userCreatedDate = user.getCreatedAt().toLocalDate();
                    
                    // Проверяем начальную дату
                    if (currentStartDate != null && userCreatedDate.isBefore(currentStartDate)) {
                        matches = false;
                    }
                    
                    // Проверяем конечную дату
                    if (matches && currentEndDate != null && userCreatedDate.isAfter(currentEndDate)) {
                        matches = false;
                    }
                } else {
                    // Если у пользователя нет даты создания и задан фильтр по дате, исключаем его
                    matches = false;
                }
            }
            
            if (matches) {
                usersData.add(user);
            }
        }
        
        logger.info("Отфильтровано пользователей: {} из {}", usersData.size(), allUsersData.size());
    }
    
    @FXML
    private void handleSearch() {
        filterUsers();
    }
    
    @FXML
    private void handleFilterByDate() {
        // Получаем даты из DatePicker'ов
        LocalDate startDate = startDatePicker.getValue();
        LocalDate endDate = endDatePicker.getValue();
        
        // Проверяем корректность диапазона дат
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            javafx.stage.Stage stage = (javafx.stage.Stage) filterByDateButton.getScene().getWindow();
            ToastNotification.showError(stage, "Начальная дата не может быть позже конечной даты");
            return;
        }
        
        // Сохраняем фильтры по дате
        currentStartDate = startDate;
        currentEndDate = endDate;
        
        // Применяем фильтры
        filterUsers();
        
        if (startDate != null || endDate != null) {
            logger.info("Применен фильтр по дате: с {} по {}", startDate, endDate);
        }
    }
    
    /**
     * Форматирует дату регистрации в формат "1 Янв 2025 - 17:00"
     */
    private String formatCreatedAt(LocalDateTime dateTime) {
        if (dateTime == null) {
            return "";
        }
        
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
        String time = dateTime.format(timeFormatter);
        
        int day = dateTime.getDayOfMonth();
        String month = dateTime.getMonth().getDisplayName(TextStyle.SHORT, new Locale("ru"));
        int year = dateTime.getYear();
        
        return String.format("%d %s %d - %s", day, month, year, time);
    }
}

