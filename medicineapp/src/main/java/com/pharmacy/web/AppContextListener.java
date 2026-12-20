package com.pharmacy.web;

import com.pharmacy.DemoData;
import com.pharmacy.db.DatabaseManager;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

// Подготовка БД при старте контейнера сервлетов.
@WebListener
public class AppContextListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent event) {
        DatabaseManager.initDatabase();
        DemoData.seed();
        event.getServletContext().log("Pharmacy app started. Database: " + DatabaseManager.getUrl());
    }
}
