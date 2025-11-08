package org.example.client.network;

import org.example.client.util.Protocol;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * Клиент для подключения к серверу и обмена сообщениями
 */
public class ServerClient {
    private static final Logger logger = LoggerFactory.getLogger(ServerClient.class);
    
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private String serverHost;
    private int serverPort;
    private boolean isConnected = false;
    
    public ServerClient(String host, int port) {
        this.serverHost = host;
        this.serverPort = port;
    }
    
    /**
     * Подключение к серверу
     */
    public boolean connect() {
        try {
            socket = new Socket(serverHost, serverPort);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            isConnected = true;
            logger.info("Подключено к серверу {}:{}", serverHost, serverPort);
            
            // Читаем приветственное сообщение от сервера
            String welcomeMessage = in.readLine();
            if (welcomeMessage != null) {
                logger.debug("Приветственное сообщение от сервера: {}", welcomeMessage);
            }
            
            return true;
        } catch (IOException e) {
            logger.error("Ошибка подключения к серверу", e);
            isConnected = false;
            return false;
        }
    }
    
    /**
     * Отправка запроса на сервер
     */
    public String sendRequest(String command, String... params) {
        // Проверяем и переподключаемся при необходимости
        if (!isConnected || socket == null || socket.isClosed()) {
            if (!connect()) {
                return Protocol.ERROR + Protocol.DELIMITER + "Нет соединения с сервером";
            }
        }
        
        try {
            // Проверяем, что потоки валидны
            if (out == null || in == null) {
                logger.error("Потоки ввода/вывода не инициализированы");
                if (!connect()) {
                    return Protocol.ERROR + Protocol.DELIMITER + "Не удалось восстановить соединение";
                }
            }
            
            // Очищаем буфер от возможных приветственных сообщений перед отправкой запроса
            // Проверяем, есть ли данные в буфере (не блокирующий вызов)
            if (in.ready()) {
                String bufferedMessage = in.readLine();
                if (bufferedMessage != null) {
                    logger.debug("Очищен буфер: {}", bufferedMessage);
                    // Если это не приветственное сообщение, это может быть предыдущий ответ
                    // В этом случае можем его проигнорировать или залогировать
                }
            }
            
            StringBuilder request = new StringBuilder(command);
            for (String param : params) {
                request.append(Protocol.DELIMITER);
                // Даже если параметр null или пустой, добавляем его (как пустую строку)
                // Это важно для правильной обработки пустых описаний
                if (param != null) {
                    request.append(param);
                }
                // Если param == null, просто добавляем пустую строку (ничего не добавляем после DELIMITER)
            }
            
            // Отправляем запрос
            out.println(request.toString());
            out.flush(); // Принудительная отправка
            logger.debug("Отправлен запрос: {}", request.toString());
            
            // Читаем ответ
            String response = in.readLine();
            if (response != null) {
                response = response.trim(); // Убираем лишние пробелы
                logger.debug("Получен ответ: {}", response);
                
                // Если получили приветственное сообщение вместо ответа, читаем еще раз
                if (response.startsWith(Protocol.OK + Protocol.DELIMITER + "Подключение установлено")) {
                    logger.debug("Получено приветственное сообщение, читаем следующий ответ");
                    response = in.readLine();
                    if (response != null) {
                        response = response.trim();
                        logger.debug("Получен реальный ответ: {}", response);
                    } else {
                        logger.warn("После приветственного сообщения не получен ответ");
                        return Protocol.ERROR + Protocol.DELIMITER + "Не получен ответ после приветствия";
                    }
                }
                
                return response;
            } else {
                logger.warn("Пустой ответ от сервера");
                isConnected = false;
                return Protocol.ERROR + Protocol.DELIMITER + "Пустой ответ от сервера";
            }
        } catch (IOException e) {
            logger.error("Ошибка при отправке запроса: {}", e.getMessage(), e);
            isConnected = false;
            // Пытаемся переподключиться
            try {
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
            } catch (IOException closeEx) {
                logger.error("Ошибка при закрытии сокета", closeEx);
            }
            return Protocol.ERROR + Protocol.DELIMITER + "Ошибка связи с сервером";
        }
    }
    
    /**
     * Отключение от сервера
     */
    public void disconnect() {
        try {
            if (out != null) {
                out.close();
                out = null;
            }
            if (in != null) {
                in.close();
                in = null;
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
            socket = null;
            isConnected = false;
            logger.info("Отключено от сервера");
        } catch (IOException e) {
            logger.error("Ошибка при отключении", e);
        }
    }
    
    public boolean isConnected() {
        return isConnected && socket != null && !socket.isClosed();
    }
}

