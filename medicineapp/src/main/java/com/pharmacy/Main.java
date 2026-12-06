package com.pharmacy;

import com.pharmacy.controller.ConsoleController;
import com.pharmacy.db.DatabaseManager;

public class Main {
    public static void main(String[] args) {
        DatabaseManager.initDatabase();
        new ConsoleController().run();
    }
}