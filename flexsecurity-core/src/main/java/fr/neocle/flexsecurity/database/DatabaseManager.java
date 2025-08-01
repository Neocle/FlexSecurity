package fr.neocle.flexsecurity.database;

import fr.neocle.flexsecurity.configs.LanguageManager;
import fr.neocle.flexsecurity.database.dao.TwoFaCodesDao;
import fr.neocle.flexsecurity.database.dao.TwoFaSessionsDao;
import fr.neocle.flexsecurity.database.connection.DatabaseConnection;
import fr.neocle.flexsecurity.database.dao.UserDao;
import fr.neocle.flexsecurity.database.dao.VerificationCodesDao;

import java.sql.SQLException;
import java.util.Map;
import java.util.logging.Logger;

public class DatabaseManager implements AutoCloseable {
    private static final Logger logger = Logger.getLogger("FlexSecurity");

    private final DatabaseConnection dbConnection;
    private final UserDao userDao;
    private final VerificationCodesDao verificationCodesDao;
    private final TwoFaCodesDao twoFaCodesDao;
    private final TwoFaSessionsDao twoFaSessionsDao;

    public DatabaseManager(String dbPath) {
        try {
            this.dbConnection = new DatabaseConnection(dbPath);
            this.userDao = new UserDao(dbConnection);
            this.verificationCodesDao = new VerificationCodesDao(dbConnection, userDao);
            this.twoFaCodesDao = new TwoFaCodesDao(dbConnection, userDao);
            this.twoFaSessionsDao = new TwoFaSessionsDao(dbConnection, userDao);

            logger.info(LanguageManager.getMessageString("system.database.manager.initialized-success"));
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.manager.initialization-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database initialization failed", e);
        }
    }

    public UserDao getUserDao() {
        return userDao;
    }

    public VerificationCodesDao getVerificationCodesDao() {
        return verificationCodesDao;
    }

    public TwoFaCodesDao getTwoFaCodesDao() {
        return twoFaCodesDao;
    }

    public TwoFaSessionsDao getTwoFaSessionsDao() {
        return twoFaSessionsDao;
    }

    public DatabaseConnection getDbConnection() {
        return dbConnection;
    }

    @Override
    public void close() {
        try {
            if (dbConnection != null) {
                dbConnection.close();
                logger.info(LanguageManager.getMessageString("system.database.manager.connection-closed"));
            }
        } catch (SQLException e) {
            logger.warning(LanguageManager.getMessageString("system.database.manager.connection-close-failed",
                    Map.of("message", e.getMessage())));
        }
    }
}