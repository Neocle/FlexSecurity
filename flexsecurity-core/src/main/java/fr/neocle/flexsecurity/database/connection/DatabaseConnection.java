package fr.neocle.flexsecurity.database.connection;

import java.sql.*;
import java.util.Map;
import java.util.logging.Logger;
import fr.neocle.flexsecurity.configs.LanguageManager;

public class DatabaseConnection {
    private static final Logger logger = Logger.getLogger("FlexSecurity");
    private final Connection connection;
    private final String dbPath;

    public DatabaseConnection(String dbPath) throws SQLException {
        this.dbPath = dbPath;
        this.connection = initializeConnection();
        createTables();
    }

    private Connection initializeConnection() throws SQLException {
        try {
            String jdbcUrl = "jdbc:h2:" + dbPath + ";MODE=MYSQL";
            Connection conn = DriverManager.getConnection(jdbcUrl, "sa", "");
            logger.info(LanguageManager.getMessageString("system.database.connection.connected-success",
                    Map.of("path", dbPath)));
            return conn;
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.connection.connection-failed",
                    Map.of("message", e.getMessage())));
            throw e;
        }
    }

    private void createTables() throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    player_uuid VARCHAR(36) UNIQUE,
                    discord_user_id VARCHAR(255) UNIQUE,
                    created_at BIGINT NOT NULL,
                    updated_at BIGINT NOT NULL
                )
            """);

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_users_player_uuid ON users(player_uuid)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_users_discord_user_id ON users(discord_user_id)");

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS verification_codes (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    code VARCHAR(255) NOT NULL UNIQUE,
                    user_id BIGINT,
                    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                    created_at BIGINT NOT NULL,
                    used_at BIGINT NULL,
                    expires_at BIGINT NOT NULL,
                    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                )
            """);

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_verification_codes_code ON verification_codes(code)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_verification_codes_status ON verification_codes(status)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_verification_codes_expires_at ON verification_codes(expires_at)");

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS twofa_codes (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    code VARCHAR(255) NOT NULL,
                    user_id BIGINT NOT NULL,
                    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
                    created_at BIGINT NOT NULL,
                    used_at BIGINT NULL,
                    expires_at BIGINT NOT NULL,
                    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                )
            """);

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_twofa_codes_user_code ON twofa_codes(user_id, code)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_twofa_codes_status ON twofa_codes(status)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_twofa_codes_expires_at ON twofa_codes(expires_at)");

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS twofa_sessions (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    user_id BIGINT NOT NULL,
                    session_token VARCHAR(255) NOT NULL UNIQUE,
                    created_at BIGINT NOT NULL,
                    expires_at BIGINT NOT NULL,
                    last_activity BIGINT NOT NULL,
                    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                )
            """);

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_twofa_sessions_user_id ON twofa_sessions(user_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_twofa_sessions_token ON twofa_sessions(session_token)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_twofa_sessions_expires_at ON twofa_sessions(expires_at)");

            logger.info(LanguageManager.getMessageString("system.database.connection.tables-created-success"));
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.connection.tables-creation-failed",
                    Map.of("message", e.getMessage())));
            throw e;
        }
    }

    public Connection getConnection() {
        return connection;
    }

    public void close() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
    }
}