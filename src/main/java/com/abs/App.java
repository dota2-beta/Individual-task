package com.abs;

import com.abs.ui.MainFrame;
import liquibase.Contexts;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;

import javax.swing.*;
import java.sql.Connection;
import java.sql.DriverManager;

public class App
{
    public static void main(String[] args) {
        try {
            String url = "jdbc:postgresql://localhost:5432/certificates_db";
            Connection conn = DriverManager.getConnection(url, "admin", "adminpassword");

            Database database = DatabaseFactory.getInstance()
                    .findCorrectDatabaseImplementation(new JdbcConnection(conn));
            Liquibase liquibase = new Liquibase("db/changelog/db.changelog-master.sql",
                    new ClassLoaderResourceAccessor(), database);
            liquibase.update(new Contexts());

            conn.setAutoCommit(true);
            SwingUtilities.invokeLater(() -> new MainFrame(conn).setVisible(true));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
