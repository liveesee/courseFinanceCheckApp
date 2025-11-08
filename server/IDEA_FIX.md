# Исправление проблемы с импортами SLF4J в IntelliJ IDEA

## Проблема
IDEA не распознает импорты `org.slf4j.Logger` и `org.slf4j.LoggerFactory`

## Решения

### Решение 1: Обновить Maven проект в IDEA (самое важное!)

1. **Откройте Maven панель в IDEA:**
   - View → Tool Windows → Maven
   - Или нажмите справа на вкладку "Maven"

2. **Обновите проект:**
   - Нажмите на иконку обновления (🔄) в панели Maven
   - Или кликните правой кнопкой на проект → Maven → Reload Project
   - Или используйте горячую клавишу: `Ctrl+Shift+O` (Windows/Linux) или `Cmd+Shift+I` (Mac)

3. **Импортируйте изменения из Maven:**
   - File → Settings → Build, Execution, Deployment → Build Tools → Maven → Importing
   - Убедитесь, что включено "Import Maven projects automatically"

### Решение 2: Переиндексировать проект

1. **Invalidate Caches:**
   - File → Invalidate Caches / Restart...
   - Выберите "Invalidate and Restart"

2. **Переиндексировать:**
   - File → Settings → Build, Execution, Deployment → Compiler
   - Нажмите "Clear" и пересоберите проект

### Решение 3: Синхронизировать зависимости вручную

1. Откройте терминал в IDEA или внешний терминал
2. Выполните:
   ```bash
   cd /Users/ivankisel/Documents/University/5sem/zCOURSE/prod/server
   mvn clean install
   ```

3. В IDEA: File → Invalidate Caches / Restart...

### Решение 4: Проверить настройки SDK проекта

1. **Проверьте SDK:**
   - File → Project Structure → Project
   - Убедитесь, что выбран Java 17 или выше

2. **Проверьте Modules:**
   - File → Project Structure → Modules
   - Убедитесь, что модуль видит все зависимости

### Решение 5: Пересоздать файлы IDEA (если ничего не помогло)

1. Закройте IDEA
2. Удалите папки `.idea` в корне проекта (если есть)
3. Откройте проект снова через `File → Open` → выберите `pom.xml`
4. IDEA пересоздаст конфигурацию проекта

### Решение 6: Проверить, что зависимости скачаны

Выполните в терминале:
```bash
mvn dependency:tree | grep slf4j
```

Должно вывести:
```
[INFO] +- org.slf4j:slf4j-api:jar:1.7.36:compile
[INFO] +- org.slf4j:slf4j-simple:jar:1.7.36:compile
```

## Проверка

После применения решений:

1. Откройте любой файл с импортами SLF4J
2. Импорты должны быть без ошибок
3. При наведении на `Logger` или `LoggerFactory` должна быть подсказка с классом

## Альтернатива (если проблемы продолжаются)

Если IDEA все еще не видит зависимости, можно использовать старую версию SLF4J:

В `pom.xml` измените версии на:
```xml
<version>1.7.36</version>
```

Эта версия более стабильна и лучше поддерживается IDEA.

