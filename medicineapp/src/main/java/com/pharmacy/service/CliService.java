package com.pharmacy.service;

/**
 * Базовый интерфейс для CLI-компонентов (обработчиков консольных команд),
 * которыми управляет ConsoleController.
 */
public interface CliService {
    /**
     * Возвращает имя основной команды (например, "customer", "order").
     */
    String getCommandName();

    /**
     * Возвращает строку справки по доступным действиям команды.
     */
    String getHelpText();

    /**
     * Обрабатывает действие и аргументы, введённые пользователем.
     *
     * @param action действие (например, "add", "list", "get")
     * @param parts  разбитая по пробелам строка команды
     */
    void handle(String action, String[] parts);
}
