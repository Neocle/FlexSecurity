package fr.neocle.flexsecurity.database.dao;

import fr.neocle.flexsecurity.database.connection.DatabaseConnection;
import java.sql.Connection;
import java.util.logging.Logger;

public abstract class BaseDao {
    protected static final Logger logger = Logger.getLogger("FlexSecurity");
    protected final DatabaseConnection dbConnection;

    protected BaseDao(DatabaseConnection dbConnection) {
        this.dbConnection = dbConnection;
    }

    protected Connection getConnection() {
        return dbConnection.getConnection();
    }
}