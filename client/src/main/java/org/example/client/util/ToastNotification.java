package org.example.client.util;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Popup;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Утилитный класс для показа toast-уведомлений в правом нижнем углу окна
 */
public class ToastNotification {
    private static final double TOAST_WIDTH = 350;
    private static final double TOAST_HEIGHT = 80;
    private static final double ANIMATION_DURATION = 300; // миллисекунды
    private static final double DISPLAY_DURATION = 3000; // миллисекунды
    
    /**
     * Показывает toast-уведомление
     * @param stage Главное окно приложения
     * @param message Текст сообщения
     * @param type Тип уведомления (SUCCESS, ERROR, WARNING, INFO)
     */
    public static void show(Stage stage, String message, NotificationType type) {
        if (stage == null || message == null || message.trim().isEmpty()) {
            return;
        }
        
        // Создаем Popup для toast-уведомления
        Popup popup = new Popup();
        popup.setAutoHide(false);
        popup.setAutoFix(false);
        
        // Создаем контейнер для уведомления
        StackPane container = new StackPane();
        container.setPrefSize(TOAST_WIDTH, TOAST_HEIGHT);
        container.getStyleClass().add("toast-notification");
        container.getStyleClass().add("toast-" + type.name().toLowerCase());
        
        // Создаем метку с текстом
        Label label = new Label(message);
        label.setWrapText(true);
        label.setMaxWidth(TOAST_WIDTH - 40);
        label.setAlignment(Pos.CENTER);
        label.getStyleClass().add("toast-label");
        
        container.getChildren().add(label);
        popup.getContent().add(container);
        
        // Устанавливаем начальное состояние (справа за экраном)
        container.setTranslateX(TOAST_WIDTH);
        container.setOpacity(0);
        
        // Позиционируем в правом нижнем углу
        double x = stage.getX() + stage.getWidth() - TOAST_WIDTH - 20;
        double y = stage.getY() + stage.getHeight() - TOAST_HEIGHT - 20;
        popup.show(stage, x, y);
        
        // Анимация появления (сдвиг справа и появление)
        TranslateTransition slideIn = new TranslateTransition(Duration.millis(ANIMATION_DURATION), container);
        slideIn.setFromX(TOAST_WIDTH);
        slideIn.setToX(0);
        
        FadeTransition fadeIn = new FadeTransition(Duration.millis(ANIMATION_DURATION), container);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        
        // Пауза перед исчезновением
        PauseTransition pause = new PauseTransition(Duration.millis(DISPLAY_DURATION));
        
        // Анимация исчезновения
        TranslateTransition slideOut = new TranslateTransition(Duration.millis(ANIMATION_DURATION), container);
        slideOut.setFromX(0);
        slideOut.setToX(TOAST_WIDTH);
        
        FadeTransition fadeOut = new FadeTransition(Duration.millis(ANIMATION_DURATION), container);
        fadeOut.setFromValue(1);
        fadeOut.setToValue(0);
        
        // Последовательная анимация: появление -> пауза -> исчезновение
        SequentialTransition sequence = new SequentialTransition(
            new javafx.animation.ParallelTransition(slideIn, fadeIn),
            pause,
            new javafx.animation.ParallelTransition(slideOut, fadeOut)
        );
        
        sequence.setOnFinished(e -> popup.hide());
        sequence.play();
    }
    
    /**
     * Получает Stage из любого Node
     */
    public static Stage getStage(Node node) {
        if (node == null) {
            return null;
        }
        javafx.scene.Scene scene = node.getScene();
        if (scene == null) {
            return null;
        }
        return (Stage) scene.getWindow();
    }
    
    /**
     * Показывает toast-уведомление с типом SUCCESS
     */
    public static void showSuccess(Stage stage, String message) {
        show(stage, message, NotificationType.SUCCESS);
    }
    
    /**
     * Показывает toast-уведомление с типом ERROR
     */
    public static void showError(Stage stage, String message) {
        show(stage, message, NotificationType.ERROR);
    }
    
    /**
     * Показывает toast-уведомление с типом WARNING
     */
    public static void showWarning(Stage stage, String message) {
        show(stage, message, NotificationType.WARNING);
    }
    
    /**
     * Показывает toast-уведомление с типом INFO
     */
    public static void showInfo(Stage stage, String message) {
        show(stage, message, NotificationType.INFO);
    }
    
    /**
     * Типы уведомлений
     */
    public enum NotificationType {
        SUCCESS,
        ERROR,
        WARNING,
        INFO
    }
}

