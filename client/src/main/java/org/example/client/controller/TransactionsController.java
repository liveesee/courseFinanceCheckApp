package org.example.client.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXMLLoader;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.example.client.MainApp;
import org.example.client.service.*;
import org.example.client.service.TransactionService.TransactionDTO;
import org.example.client.util.ToastNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Контроллер для работы с транзакциями
 */
public class TransactionsController implements Initializable {
    private static final Logger logger = LoggerFactory.getLogger(TransactionsController.class);
    
    @FXML
    private Button incomeButton;
    
    @FXML
    private Button expenseButton;
    
    @FXML
    private Label categorySummaryLabel;
    
    @FXML
    private TableView<CategorySummary> categorySummaryTable;
    
    @FXML
    private TableColumn<CategorySummary, String> categoryNameColumn;
    
    @FXML
    private TableColumn<CategorySummary, Double> categoryAmountColumn;
    
    @FXML
    private Label transactionsHistoryLabel;
    
    @FXML
    private TableView<TransactionDTO> transactionsTable;
    
    @FXML
    private TableColumn<TransactionDTO, String> dateColumn;
    
    @FXML
    private TableColumn<TransactionDTO, String> categoryColumn;
    
    @FXML
    private TableColumn<TransactionDTO, Double> amountColumn;
    
    @FXML
    private TableColumn<TransactionDTO, String> descriptionColumn;
    
    @FXML
    private Button createButton;
    
    @FXML
    private Button deleteButton;
    
    private ObservableList<CategorySummary> categorySummaryData;
    private ObservableList<TransactionDTO> transactionsData;
    private TransactionService transactionService;
    private CategoryService categoryService;
    private AccountService accountService;
    private org.example.client.network.ServerClient serverClient;
    private TransactionDTO selectedTransaction = null;
    private String currentTransactionType = "EXPENSE"; // Храним текущий тип транзакции
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        transactionService = MainApp.getTransactionService();
        categoryService = MainApp.getCategoryService();
        accountService = MainApp.getAccountService();
        serverClient = MainApp.getServerClient();
        
        categorySummaryData = FXCollections.observableArrayList();
        transactionsData = FXCollections.observableArrayList();
        
        // Настройка таблицы сумм по категориям
        categoryNameColumn.setCellValueFactory(new PropertyValueFactory<>("categoryName"));
        categoryAmountColumn.setCellValueFactory(new PropertyValueFactory<>("totalAmount"));
        
        // Центрирование данных в колонках
        categoryNameColumn.setCellFactory(column -> createCenteredCell());
        categoryAmountColumn.setCellFactory(column -> {
            TableCell<CategorySummary, Double> cell = new TableCell<CategorySummary, Double>() {
                @Override
                protected void updateItem(Double item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        // Получаем главную валюту пользователя
                        String defaultCurrency = getDefaultCurrency();
                        setText(String.format("%.2f %s", item, defaultCurrency));
                        setAlignment(javafx.geometry.Pos.CENTER);
                        setStyle("-fx-alignment: center;");
                    }
                }
            };
            return cell;
        });
        
        // Настройка автоматического растягивания колонок на всю ширину таблицы
        categorySummaryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        
        // Устанавливаем минимальную ширину колонок и пропорциональное масштабирование
        categoryNameColumn.setMinWidth(100);
        categoryNameColumn.prefWidthProperty().bind(categorySummaryTable.widthProperty().multiply(0.5));
        
        categoryAmountColumn.setMinWidth(100);
        categoryAmountColumn.prefWidthProperty().bind(categorySummaryTable.widthProperty().multiply(0.5));
        
        // Отключаем горизонтальный скроллбар
        categorySummaryTable.skinProperty().addListener((obs, oldSkin, newSkin) -> {
            if (newSkin != null) {
                javafx.scene.control.ScrollBar hScrollBar = (javafx.scene.control.ScrollBar) categorySummaryTable.lookup(".scroll-bar:horizontal");
                if (hScrollBar != null) {
                    hScrollBar.setVisible(false);
                    hScrollBar.setManaged(false);
                }
            }
        });
        
        categorySummaryTable.setItems(categorySummaryData);
        categorySummaryTable.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        
        // Снимаем выделение при клике на пустое место таблицы
        categorySummaryTable.setRowFactory(tv -> {
            TableRow<CategorySummary> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 1 && row.isEmpty()) {
                    categorySummaryTable.getSelectionModel().clearSelection();
                }
            });
            return row;
        });
        
        categorySummaryTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            // При выборе в таблице "Суммы по категориям" снимаем выбор с таблицы "История транзакций"
            if (newVal != null) {
                transactionsTable.getSelectionModel().clearSelection();
                selectedTransaction = null;
                logger.info("Выбрана категория: {}", newVal.getCategoryName());
            }
        });
        
        // Настройка таблицы истории транзакций
        dateColumn.setCellValueFactory(new PropertyValueFactory<>("date"));
        categoryColumn.setCellValueFactory(cellData -> {
            TransactionDTO transaction = cellData.getValue();
            // Получаем название категории по ID
            String categoryName = getCategoryNameById(transaction.getCategoryId());
            return new javafx.beans.property.SimpleStringProperty(categoryName);
        });
        amountColumn.setCellValueFactory(new PropertyValueFactory<>("amount"));
        descriptionColumn.setCellValueFactory(new PropertyValueFactory<>("description"));
        
        // Увеличиваем высоту строк таблицы
        transactionsTable.setFixedCellSize(60);
        
        // Центрирование данных во всех колонках
        dateColumn.setCellFactory(column -> createFormattedDateCell());
        categoryColumn.setCellFactory(column -> createCenteredTransactionCell());
        amountColumn.setCellFactory(column -> {
            TableCell<TransactionDTO, Double> cell = new TableCell<TransactionDTO, Double>() {
                @Override
                protected void updateItem(Double item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        // Получаем валюту из транзакции
                        TransactionDTO transaction = getTableRow().getItem();
                        String currency = transaction != null && transaction.getCurrency() != null 
                            ? transaction.getCurrency() 
                            : "RUB";
                        setText(String.format("%.2f %s", item, currency));
                        setAlignment(javafx.geometry.Pos.CENTER);
                        setStyle("-fx-alignment: center;");
                    }
                }
            };
            return cell;
        });
        descriptionColumn.setCellFactory(column -> createCenteredTransactionCell());
        
        // Настройка автоматического растягивания колонок на всю ширину таблицы
        transactionsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        
        // Устанавливаем минимальную ширину колонок и пропорциональное масштабирование
        dateColumn.setMinWidth(120);
        dateColumn.prefWidthProperty().bind(transactionsTable.widthProperty().multiply(0.20));
        
        categoryColumn.setMinWidth(100);
        categoryColumn.prefWidthProperty().bind(transactionsTable.widthProperty().multiply(0.20));
        
        amountColumn.setMinWidth(100);
        amountColumn.prefWidthProperty().bind(transactionsTable.widthProperty().multiply(0.25));
        
        descriptionColumn.setMinWidth(150);
        descriptionColumn.prefWidthProperty().bind(transactionsTable.widthProperty().multiply(0.35));
        
        // Отключаем горизонтальный скроллбар
        transactionsTable.skinProperty().addListener((obs, oldSkin, newSkin) -> {
            if (newSkin != null) {
                javafx.scene.control.ScrollBar hScrollBar = (javafx.scene.control.ScrollBar) transactionsTable.lookup(".scroll-bar:horizontal");
                if (hScrollBar != null) {
                    hScrollBar.setVisible(false);
                    hScrollBar.setManaged(false);
                }
            }
        });
        
        transactionsTable.setItems(transactionsData);
        transactionsTable.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        
        // Снимаем выделение при клике на пустое место таблицы
        transactionsTable.setRowFactory(tv -> {
            TableRow<TransactionDTO> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 1 && row.isEmpty()) {
                    transactionsTable.getSelectionModel().clearSelection();
                    selectedTransaction = null;
                }
            });
            return row;
        });
        
        transactionsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            // При выборе в таблице "История транзакций" снимаем выбор с таблицы "Суммы по категориям"
            if (newVal != null) {
                categorySummaryTable.getSelectionModel().clearSelection();
            }
            selectedTransaction = newVal;
            if (newVal != null) {
                logger.info("Выбрана транзакция: ID={}, Тип={}, Сумма={}", newVal.getId(), newVal.getType(), newVal.getAmount());
            } else {
                logger.info("Выбор транзакции снят");
            }
        });
        
        // Устанавливаем активную кнопку по умолчанию
        expenseButton.getStyleClass().add("active");
        
        // Загружаем данные по умолчанию (расходы)
        showExpense();
    }
    
    @FXML
    private void handleCreateTransaction() {
        try {
            // Используем сохраненный тип транзакции
            String currentType = currentTransactionType;
            
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/CreateTransactionView.fxml"));
            Parent root = loader.load();
            
            CreateTransactionController controller = loader.getController();
            
            // Устанавливаем тип транзакции и загружаем соответствующие категории
            controller.setTransactionType(currentType);
            
            Scene scene = new Scene(root, 450, 400);
            scene.getStylesheets().add(getClass().getResource("/styles/application.css").toExternalForm());
            
            Stage stage = new Stage();
            String title = currentType.equals("INCOME") ? "Создать доход" : "Создать расход";
            stage.setTitle(title);
            stage.setScene(scene);
            stage.setMinWidth(450);
            stage.setMinHeight(400);
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(createButton.getScene().getWindow());
            
            controller.setStage(stage);
            
            stage.setOnCloseRequest(e -> {
                // Обновляем список транзакций после закрытия окна
                loadTransactionsByType(currentType);
            });
            
            stage.showAndWait();
            
            // Обновляем список транзакций после закрытия окна
            loadTransactionsByType(currentType);
        } catch (Exception e) {
            logger.error("Ошибка при открытии окна создания транзакции", e);
            showAlert("Ошибка", "Не удалось открыть окно создания транзакции", Alert.AlertType.ERROR);
        }
    }
    
    @FXML
    private void handleDeleteTransaction() {
        if (selectedTransaction == null) {
            logger.warn("Попытка удаления транзакции: транзакция не выбрана");
            showAlert("Ошибка", "Выберите транзакцию для удаления", Alert.AlertType.WARNING);
            return;
        }
        
        int transactionId = selectedTransaction.getId();
        logger.info("Попытка удаления транзакции: ID={}, Тип={}, Сумма={}", 
            transactionId, selectedTransaction.getType(), selectedTransaction.getAmount());
        
        if (transactionService.deleteTransaction(transactionId)) {
            logger.info("Транзакция успешно удалена: ID={}", transactionId);
            showAlert("Успех", "Транзакция успешно удалена", Alert.AlertType.INFORMATION);
            selectedTransaction = null;
            loadTransactionsByType(currentTransactionType);
        } else {
            logger.error("Не удалось удалить транзакцию: ID={}", transactionId);
            showAlert("Ошибка", "Не удалось удалить транзакцию", Alert.AlertType.ERROR);
        }
    }
    
    @FXML
    private void showIncome() {
        currentTransactionType = "INCOME";
        updateButtonStyles(incomeButton, expenseButton);
        categorySummaryLabel.setText("Суммы по категориям");
        transactionsHistoryLabel.setText("История транзакций");
        loadTransactionsByType("INCOME");
    }
    
    @FXML
    private void showExpense() {
        currentTransactionType = "EXPENSE";
        updateButtonStyles(expenseButton, incomeButton);
        categorySummaryLabel.setText("Суммы по категориям");
        transactionsHistoryLabel.setText("История транзакций");
        loadTransactionsByType("EXPENSE");
    }
    
    private void updateButtonStyles(Button activeButton, Button inactiveButton) {
        // Удаляем "active" из обеих кнопок, чтобы избежать дублирования
        activeButton.getStyleClass().removeAll("active");
        inactiveButton.getStyleClass().removeAll("active");
        
        // Убеждаемся, что у обеих кнопок есть класс "tab-button"
        if (!activeButton.getStyleClass().contains("tab-button")) {
            activeButton.getStyleClass().add("tab-button");
        }
        if (!inactiveButton.getStyleClass().contains("tab-button")) {
            inactiveButton.getStyleClass().add("tab-button");
        }
        
        // Добавляем "active" только к активной кнопке
        activeButton.getStyleClass().add("active");
    }
    
    private void loadTransactionsByType(String type) {
        try {
            List<TransactionDTO> allTransactions = transactionService.getTransactions();
            
            // Фильтруем транзакции по типу
            List<TransactionDTO> filteredTransactions = allTransactions.stream()
                    .filter(t -> type.equals(t.getType()))
                    .collect(Collectors.toList());
            
            // Загружаем в таблицу истории
            transactionsData.clear();
            transactionsData.addAll(filteredTransactions);
            
            // Группируем по категориям и суммируем
            Map<Integer, Double> categoryTotals = new HashMap<>();
            Map<Integer, String> categoryNames = new HashMap<>();
            
            // Получаем названия категорий
            List<CategoryService.CategoryDTO> categories = categoryService.getCategories();
            for (CategoryService.CategoryDTO category : categories) {
                categoryNames.put(category.getId(), category.getName());
            }
            
            // Получаем главную валюту пользователя
            String defaultCurrency = getDefaultCurrency();
            
            // Получаем все счета для конвертации валют
            List<AccountService.AccountDTO> accounts = accountService.getAccounts();
            Map<Integer, String> accountCurrencies = new HashMap<>();
            for (AccountService.AccountDTO account : accounts) {
                accountCurrencies.put(account.getId(), account.getCurrency());
            }
            
            // Суммируем транзакции по категориям с конвертацией в главную валюту
            for (TransactionDTO transaction : filteredTransactions) {
                int categoryId = transaction.getCategoryId();
                double amount = transaction.getAmount();
                String transactionCurrency = transaction.getCurrency();
                
                // Конвертируем сумму в главную валюту
                double convertedAmount = convertCurrency(amount, transactionCurrency, defaultCurrency);
                
                categoryTotals.merge(categoryId, convertedAmount, Double::sum);
            }
            
            // Загружаем в таблицу сумм по категориям
            categorySummaryData.clear();
            for (Map.Entry<Integer, Double> entry : categoryTotals.entrySet()) {
                String categoryName = categoryNames.getOrDefault(entry.getKey(), "Unknown");
                categorySummaryData.add(new CategorySummary(categoryName, entry.getValue()));
            }
            
            // Сортируем по сумме (по убыванию)
            categorySummaryData.sort((a, b) -> Double.compare(b.getTotalAmount(), a.getTotalAmount()));
            
            logger.info("Загружено транзакций типа {}: {}, категорий: {}", type, filteredTransactions.size(), categorySummaryData.size());
        } catch (Exception e) {
            logger.error("Ошибка при загрузке транзакций типа {}", type, e);
            showAlert("Ошибка", "Не удалось загрузить транзакции: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }
    
    private String getCategoryNameById(int categoryId) {
        List<CategoryService.CategoryDTO> categories = categoryService.getCategories();
        return categories.stream()
                .filter(cat -> cat.getId() == categoryId)
                .findFirst()
                .map(CategoryService.CategoryDTO::getName)
                .orElse("Unknown");
    }
    
    /**
     * Создает центрированную ячейку таблицы для CategorySummary
     */
    private <T> TableCell<T, String> createCenteredCell() {
        return new TableCell<T, String>() {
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
    }
    
    /**
     * Создает центрированную ячейку таблицы для TransactionDTO
     */
    private TableCell<TransactionDTO, String> createCenteredTransactionCell() {
        return new TableCell<TransactionDTO, String>() {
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
    }
    
    /**
     * Создает ячейку с форматированной датой в формате "1 Янв 2025\n17:00"
     */
    private TableCell<TransactionDTO, String> createFormattedDateCell() {
        return new TableCell<TransactionDTO, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    try {
                        String formattedDate = formatDate(item);
                        setText(formattedDate);
                        setAlignment(javafx.geometry.Pos.CENTER);
                        setStyle("-fx-alignment: center; -fx-text-alignment: center;");
                    } catch (Exception e) {
                        // Если не удалось распарсить дату, показываем исходное значение
                        setText(item);
                        setAlignment(javafx.geometry.Pos.CENTER);
                        setStyle("-fx-alignment: center;");
                    }
                }
            }
        };
    }
    
    /**
     * Форматирует дату в формат "1 Янв 2025\n17:00"
     */
    private String formatDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return "";
        }
        
        try {
            // Пробуем разные форматы даты
            LocalDateTime dateTime = null;
            DateTimeFormatter[] formatters = {
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd")
            };
            
            for (DateTimeFormatter formatter : formatters) {
                try {
                    if (dateStr.contains(" ")) {
                        dateTime = LocalDateTime.parse(dateStr, formatter);
                    } else {
                        LocalDate date = LocalDate.parse(dateStr, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                        dateTime = date.atStartOfDay();
                    }
                    break;
                } catch (Exception e) {
                    // Пробуем следующий формат
                }
            }
            
            if (dateTime == null) {
                return dateStr;
            }
            
            // Форматируем дату: "1 Янв 2025"
            int day = dateTime.getDayOfMonth();
            String month = dateTime.getMonth().getDisplayName(TextStyle.SHORT, new Locale("ru"));
            int year = dateTime.getYear();
            
            // Форматируем время: "17:00"
            int hour = dateTime.getHour();
            int minute = dateTime.getMinute();
            String time = String.format("%02d:%02d", hour, minute);
            
            // Объединяем с переносом строки
            return String.format("%d %s %d\n%s", day, month, year, time);
        } catch (Exception e) {
            logger.warn("Не удалось распарсить дату: {}", dateStr, e);
            return dateStr;
        }
    }
    
    /**
     * DTO для суммы по категории
     */
    public static class CategorySummary {
        private String categoryName;
        private double totalAmount;
        
        public CategorySummary(String categoryName, double totalAmount) {
            this.categoryName = categoryName;
            this.totalAmount = totalAmount;
        }
        
        public String getCategoryName() {
            return categoryName;
        }
        
        public void setCategoryName(String categoryName) {
            this.categoryName = categoryName;
        }
        
        public double getTotalAmount() {
            return totalAmount;
        }
        
        public void setTotalAmount(double totalAmount) {
            this.totalAmount = totalAmount;
        }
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
                // Определяем по заголовку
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
        if (transactionsTable != null) {
            return ToastNotification.getStage(transactionsTable);
        }
        if (createButton != null) {
            return ToastNotification.getStage(createButton);
        }
        return null;
    }
    
    /**
     * Получает главную валюту пользователя
     */
    private String getDefaultCurrency() {
        try {
            org.example.client.model.UserSession userSession = org.example.client.model.UserSession.getInstance();
            if (userSession.isLoggedIn()) {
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
     * Курсы на 7 ноября 2025 года (примерные, основанные на типичных курсах НБ РБ)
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
        Map<String, Double> exchangeRatesToBYN = new HashMap<>();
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
    
    /**
     * Обновляет таблицу сумм по категориям
     * Вызывается после изменения главной валюты
     */
    public void refreshCategorySummary() {
        if (currentTransactionType != null) {
            loadTransactionsByType(currentTransactionType);
        }
    }
}

