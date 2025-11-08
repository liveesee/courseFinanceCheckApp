# Проверка связей между FXML и контроллерами

## SettingsController

### Поля в FXML (SettingsView.fxml):
- `fx:id="titleLabel"` → `@FXML private Label titleLabel;` ✓
- `fx:id="userInfoLabel"` → `@FXML private Label userInfoLabel;` ✓
- `fx:id="usernameField"` → `@FXML private TextField usernameField;` ✓
- `fx:id="emailField"` → `@FXML private TextField emailField;` ✓
- `fx:id="editProfileButton"` → `@FXML private Button editProfileButton;` ✓
- `fx:id="saveProfileButton"` → `@FXML private Button saveProfileButton;` ✓
- `fx:id="cancelProfileButton"` → `@FXML private Button cancelProfileButton;` ✓
- `fx:id="currentPasswordField"` → `@FXML private PasswordField currentPasswordField;` ✓
- `fx:id="newPasswordField"` → `@FXML private PasswordField newPasswordField;` ✓
- `fx:id="confirmPasswordField"` → `@FXML private PasswordField confirmPasswordField;` ✓
- `fx:id="editPasswordButton"` → `@FXML private Button editPasswordButton;` ✓
- `fx:id="savePasswordButton"` → `@FXML private Button savePasswordButton;` ✓
- `fx:id="cancelPasswordButton"` → `@FXML private Button cancelPasswordButton;` ✓
- `fx:id="exportDataButton"` → `@FXML private Button exportDataButton;` ✓
- `fx:id="adminSection"` → `@FXML private VBox adminSection;` ✓
- `fx:id="backupButton"` → `@FXML private Button backupButton;` ✓
- `fx:id="restoreButton"` → `@FXML private Button restoreButton;` ✓

### Методы в FXML:
- `onAction="#handleEditProfile"` → `@FXML private void handleEditProfile()` ✓
- `onAction="#handleUpdateProfile"` → `@FXML private void handleUpdateProfile()` ✓
- `onAction="#handleCancelProfile"` → `@FXML private void handleCancelProfile()` ✓
- `onAction="#handleEditPassword"` → `@FXML private void handleEditPassword()` ✓
- `onAction="#handleChangePassword"` → `@FXML private void handleChangePassword()` ✓
- `onAction="#handleCancelPassword"` → `@FXML private void handleCancelPassword()` ✓
- `onAction="#handleExportData"` → `@FXML private void handleExportData()` ✓
- `onAction="#handleBackup"` → `@FXML private void handleBackup()` ✓
- `onAction="#handleRestore"` → `@FXML private void handleRestore()` ✓

### Контроллер:
- `fx:controller="org.example.client.controller.SettingsController"` ✓
- `implements Initializable` ✓
- `@Override public void initialize(URL location, ResourceBundle resources)` ✓

## ExportDialogController

### Поля в FXML (ExportDialog.fxml):
- `fx:id="fileNameField"` → `@FXML private TextField fileNameField;` ✓
- `fx:id="fileTypeComboBox"` → `@FXML private ComboBox<String> fileTypeComboBox;` ✓
- `fx:id="cancelButton"` → `@FXML private Button cancelButton;` ✓
- `fx:id="exportButton"` → `@FXML private Button exportButton;` ✓

### Методы в FXML:
- `onAction="#handleCancel"` → `@FXML private void handleCancel()` ✓
- `onAction="#handleExport"` → `@FXML private void handleExport()` ✓

### Контроллер:
- `fx:controller="org.example.client.controller.ExportDialogController"` ✓
- `@FXML private void initialize()` ✓ (метод инициализации через @FXML)

## AnalyticsController

### Поля в FXML (AnalyticsView.fxml):
- `fx:id="overallButton"` → `@FXML private Button overallButton;` ✓
- `fx:id="incomeButton"` → `@FXML private Button incomeButton;` ✓
- `fx:id="expenseButton"` → `@FXML private Button expenseButton;` ✓
- `fx:id="startDatePicker"` → `@FXML private DatePicker startDatePicker;` ✓
- `fx:id="endDatePicker"` → `@FXML private DatePicker endDatePicker;` ✓
- `fx:id="pieChart"` → `@FXML private PieChart pieChart;` ✓
- `fx:id="exportButton"` → `@FXML private Button exportButton;` ✓

### Методы в FXML:
- `onAction="#showOverall"` → `@FXML private void showOverall()` ✓
- `onAction="#showIncome"` → `@FXML private void showIncome()` ✓
- `onAction="#showExpense"` → `@FXML private void showExpense()` ✓
- `onAction="#onDateChanged"` → `@FXML private void onDateChanged()` ✓
- `onAction="#showExportDialog"` → `@FXML private void showExportDialog()` ✓

### Контроллер:
- `fx:controller="org.example.client.controller.AnalyticsController"` ✓
- `implements Initializable` ✓
- `@Override public void initialize(URL location, ResourceBundle resources)` ✓

## Загрузка ресурсов

### FXML файлы:
- `/fxml/SettingsView.fxml` → `MainApp.class.getResource("/fxml/SettingsView.fxml")` ✓
- `/fxml/ExportDialog.fxml` → `getClass().getResource("/fxml/ExportDialog.fxml")` ✓
- `/fxml/AnalyticsView.fxml` → `MainApp.class.getResource("/fxml/AnalyticsView.fxml")` ✓

### CSS файлы:
- `/styles/application.css` → `getClass().getResource("/styles/application.css").toExternalForm()` ✓

## Вывод

Все связи между FXML и контроллерами правильные. Если изменения не применяются, возможные причины:

1. **Приложение не перезапущено** - нужно полностью закрыть и запустить заново
2. **Кэш не очищен** - выполнить `mvn clean compile`
3. **Ресурсы не скопированы** - проверить `target/classes/fxml/` и `target/classes/styles/`
4. **Стили не применяются** - проверить загрузку CSS в Scene

