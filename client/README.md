# Клиентское приложение системы учета личного бюджета

JavaFX клиентское приложение для работы с сервером учета личного бюджета.

## Требования

- Java 17 или выше
- Maven 3.6+
- Запущенный сервер на `localhost:8888`

## Быстрый запуск

### Шаг 1: Запустить сервер

В первом терминале:

```bash
cd ../server
mvn exec:java
```

Дождитесь сообщения: `Сервер запущен на порту 8888`

### Шаг 2: Запустить клиент

Во втором терминале:

```bash
mvn org.openjfx:javafx-maven-plugin:0.0.8:run
```

**Альтернативный способ (если Maven плагин не работает на macOS):**

**Важно:** Нужно указывать конкретные JAR-файлы, а не директории, так как в директориях могут быть sources и javadoc JAR-файлы, которые Java видит как дубликаты модулей.

```bash
# 1. Скомпилировать проект
mvn clean compile

# 2. Загрузить зависимости
mvn dependency:resolve

# 3. Определить версию JavaFX и платформу
JAVAFX_VERSION="17.0.2"
JAVAFX_BASE="$HOME/.m2/repository/org/openjfx"

# 4. Определить платформу (macOS обычно mac-aarch64 или mac)
ARCH=$(uname -m)
if [ "$ARCH" = "arm64" ] || [ "$ARCH" = "aarch64" ]; then
    PLATFORM="mac-aarch64"
else
    PLATFORM="mac"
fi

# 5. Найти конкретные JAR-файлы (только платформенные, без sources/javadoc)
JAVAFX_CONTROLS=$(find "$JAVAFX_BASE/javafx-controls/$JAVAFX_VERSION" -name "*${PLATFORM}*.jar" 2>/dev/null | head -1)
JAVAFX_FXML=$(find "$JAVAFX_BASE/javafx-fxml/$JAVAFX_VERSION" -name "*${PLATFORM}*.jar" 2>/dev/null | head -1)
JAVAFX_BASE_JAR=$(find "$JAVAFX_BASE/javafx-base/$JAVAFX_VERSION" -name "*${PLATFORM}*.jar" 2>/dev/null | head -1)
JAVAFX_GRAPHICS=$(find "$JAVAFX_BASE/javafx-graphics/$JAVAFX_VERSION" -name "*${PLATFORM}*.jar" 2>/dev/null | head -1)

# Если не найдены платформенные, попробуем без платформы (обычные JAR)
if [ -z "$JAVAFX_CONTROLS" ]; then
    JAVAFX_CONTROLS=$(find "$JAVAFX_BASE/javafx-controls/$JAVAFX_VERSION" -name "*.jar" 2>/dev/null | grep -v sources | grep -v javadoc | head -1)
fi
if [ -z "$JAVAFX_FXML" ]; then
    JAVAFX_FXML=$(find "$JAVAFX_BASE/javafx-fxml/$JAVAFX_VERSION" -name "*.jar" 2>/dev/null | grep -v sources | grep -v javadoc | head -1)
fi
if [ -z "$JAVAFX_BASE_JAR" ]; then
    JAVAFX_BASE_JAR=$(find "$JAVAFX_BASE/javafx-base/$JAVAFX_VERSION" -name "*.jar" 2>/dev/null | grep -v sources | grep -v javadoc | head -1)
fi
if [ -z "$JAVAFX_GRAPHICS" ]; then
    JAVAFX_GRAPHICS=$(find "$JAVAFX_BASE/javafx-graphics/$JAVAFX_VERSION" -name "*.jar" 2>/dev/null | grep -v sources | grep -v javadoc | head -1)
fi

# 6. Проверить, что все найдены
if [ -z "$JAVAFX_CONTROLS" ] || [ -z "$JAVAFX_FXML" ] || [ -z "$JAVAFX_BASE_JAR" ] || [ -z "$JAVAFX_GRAPHICS" ]; then
    echo "Ошибка: Не все JavaFX модули найдены"
    echo "Выполните: mvn dependency:resolve"
    exit 1
fi

# 7. Объединить пути к конкретным JAR-файлам (директории, где находятся файлы)
JAVAFX_MODULE_PATH="$(dirname "$JAVAFX_CONTROLS"):$(dirname "$JAVAFX_FXML"):$(dirname "$JAVAFX_BASE_JAR"):$(dirname "$JAVAFX_GRAPHICS")"

# 8. Получить classpath
CLASSPATH="target/classes:$(mvn dependency:build-classpath -q -DincludeScope=runtime 2>/dev/null | tail -1)"

# 9. Запустить приложение
java --module-path "$JAVAFX_MODULE_PATH" \
     --add-modules javafx.controls,javafx.fxml \
     --add-opens javafx.base/javafx.util=ALL-UNNAMED \
     --add-opens javafx.controls/javafx.scene.control=ALL-UNNAMED \
     --add-opens javafx.fxml/javafx.fxml=ALL-UNNAMED \
     -cp "$CLASSPATH" \
     org.example.client.MainApp
```

**Или проще - использовать только платформенные JAR напрямую:**

```bash
mvn clean compile
mvn dependency:resolve

# Для macOS (ARM64)
java --module-path \
  "$HOME/.m2/repository/org/openjfx/javafx-controls/17.0.2:$HOME/.m2/repository/org/openjfx/javafx-fxml/17.0.2:$HOME/.m2/repository/org/openjfx/javafx-base/17.0.2:$HOME/.m2/repository/org/openjfx/javafx-graphics/17.0.2" \
  --add-modules javafx.controls,javafx.fxml \
  --add-opens javafx.base/javafx.util=ALL-UNNAMED \
  --add-opens javafx.controls/javafx.scene.control=ALL-UNNAMED \
  --add-opens javafx.fxml/javafx.fxml=ALL-UNNAMED \
  -cp "target/classes:$(mvn dependency:build-classpath -q -DincludeScope=runtime 2>/dev/null | tail -1)" \
  org.example.client.MainApp
```

**НО:** Если у вас есть sources JAR в этих директориях, нужно либо удалить их, либо указать конкретные JAR-файлы.

**Решение проблемы "Two versions of module":**

Нужно удалить sources и javadoc JAR-файлы из директорий модулей или использовать другой подход - указать конкретные файлы в classpath вместо module-path.

## Структура проекта

```
client/
├── src/main/java/org/example/client/
│   ├── MainApp.java                 # Главное приложение
│   ├── controller/                  # JavaFX контроллеры
│   ├── service/                     # Сервисы для работы с сервером
│   ├── network/                     # Сетевое соединение
│   ├── model/                       # Модели данных
│   └── util/                        # Утилиты (Protocol)
├── src/main/resources/fxml/         # FXML файлы для UI
└── pom.xml                          # Maven конфигурация
```

## Функциональность

- Регистрация и авторизация пользователей
- Управление счетами
- Управление транзакциями
- Управление бюджетами и лимитами
- Аналитика (графики и диаграммы)
- Уведомления и напоминания
- Экспорт данных в Excel

## Решение проблем

### Ошибка: "JavaFX runtime components are missing"

Используйте правильный способ запуска через Maven плагин:
```bash
mvn org.openjfx:javafx-maven-plugin:0.0.8:run
```

### Ошибка: "Connection refused"

Убедитесь, что сервер запущен на порту 8888.

### Ошибка: "NSException" или "Module javafx.fxml not found" на macOS

**Причина:** JavaFX модули находятся в разных директориях в Maven repository.

**Решение:** Используйте альтернативный способ запуска (см. Шаг 2 выше), который правильно объединяет пути ко всем модулям:

- `javafx-controls`
- `javafx-fxml`
- `javafx-base`
- `javafx-graphics`

Все эти модули должны быть в `--module-path`, объединенные через двоеточие (`:`).

## Настройка подключения

По умолчанию клиент подключается к `localhost:8888`.

Для изменения настроек отредактируйте константы в `MainApp.java`:

```java
private static final String SERVER_HOST = "localhost";
private static final int SERVER_PORT = 8888;
```
