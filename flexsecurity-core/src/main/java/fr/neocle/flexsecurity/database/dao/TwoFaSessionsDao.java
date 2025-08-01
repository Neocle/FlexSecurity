package fr.neocle.flexsecurity.database.dao;

import fr.neocle.flexsecurity.configs.ConfigManager;
import fr.neocle.flexsecurity.configs.LanguageManager;
import fr.neocle.flexsecurity.database.connection.DatabaseConnection;
import fr.neocle.flexsecurity.database.models.SessionInfo;
import fr.neocle.flexsecurity.database.models.User;
import fr.neocle.flexsecurity.utils.DurationUtil;

import java.sql.*;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public class TwoFaSessionsDao extends BaseDao {

    private final UserDao userDao;

    public TwoFaSessionsDao(DatabaseConnection dbConnection, UserDao userDao) {
        super(dbConnection);
        this.userDao = userDao;
    }

    public String create2faSession(String playerUuid) {
        User user = userDao.findByPlayerUuid(playerUuid);
        if (user == null) {
            throw new RuntimeException(LanguageManager.getMessageString("system.database.dao.twofa-sessions.user-not-found",
                    Map.of("uuid", playerUuid)));
        }

        String expiryConfig = ConfigManager.getString("2fa.sessions-expiry-time");
        long durationSeconds = DurationUtil.parseDurationMillis(expiryConfig) / 1000L;
        long now = Instant.now().getEpochSecond();
        long expiresAt = now + durationSeconds;
        String sessionToken = UUID.randomUUID().toString();

        String deleteSql = "DELETE FROM twofa_sessions WHERE user_id = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(deleteSql)) {
            ps.setLong(1, user.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-sessions.delete-existing-failed",
                    Map.of("message", e.getMessage())));
        }

        String sql = "INSERT INTO twofa_sessions (user_id, session_token, created_at, expires_at, last_activity) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setLong(1, user.getId());
            ps.setString(2, sessionToken);
            ps.setLong(3, now);
            ps.setLong(4, expiresAt);
            ps.setLong(5, now);
            ps.executeUpdate();
            return sessionToken;
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-sessions.create-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database operation failed", e);
        }
    }

    public boolean is2faSessionValid(String playerUuid) {
        String sql = """
            SELECT ts.expires_at FROM twofa_sessions ts
            JOIN users u ON ts.user_id = u.id
            WHERE u.player_uuid = ?
        """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, playerUuid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    long expiresAt = rs.getLong("expires_at");
                    return Instant.now().getEpochSecond() < expiresAt;
                }
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-sessions.check-validity-failed",
                    Map.of("message", e.getMessage())));
        }
        return false;
    }

    public boolean is2faSessionValidByToken(String sessionToken) {
        String sql = "SELECT expires_at FROM twofa_sessions WHERE session_token = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, sessionToken);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    long expiresAt = rs.getLong("expires_at");
                    return Instant.now().getEpochSecond() < expiresAt;
                }
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-sessions.check-validity-by-token-failed",
                    Map.of("message", e.getMessage())));
        }
        return false;
    }

    public void updateSessionActivity(String sessionToken) {
        String sql = "UPDATE twofa_sessions SET last_activity = ? WHERE session_token = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setLong(1, Instant.now().getEpochSecond());
            ps.setString(2, sessionToken);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-sessions.update-activity-failed",
                    Map.of("message", e.getMessage())));
        }
    }

    public void removeExpired2faSessions() {
        long now = Instant.now().getEpochSecond();
        String sql = "DELETE FROM twofa_sessions WHERE expires_at <= ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setLong(1, now);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-sessions.remove-expired-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database operation failed", e);
        }
    }

    public void remove2faSession(String playerUuid) {
        String sql = "DELETE FROM twofa_sessions WHERE user_id = (SELECT id FROM users WHERE player_uuid = ?)";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, playerUuid);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-sessions.remove-session-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database operation failed", e);
        }
    }

    public void remove2faSessionByToken(String sessionToken) {
        String sql = "DELETE FROM twofa_sessions WHERE session_token = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, sessionToken);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-sessions.remove-by-token-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database operation failed", e);
        }
    }

    public SessionInfo get2faSessionInfo(String playerUuid) {
        String sql = """
            SELECT ts.session_token, ts.created_at, ts.expires_at, ts.last_activity, u.player_uuid
            FROM twofa_sessions ts
            JOIN users u ON ts.user_id = u.id
            WHERE u.player_uuid = ?
        """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, playerUuid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new SessionInfo(
                            rs.getString("player_uuid"),
                            rs.getString("session_token"),
                            rs.getLong("created_at"),
                            rs.getLong("expires_at")
                    );
                }
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-sessions.get-info-failed",
                    Map.of("message", e.getMessage())));
        }
        return null;
    }

    public String getPlayerUuidBySessionToken(String sessionToken) {
        String sql = """
            SELECT u.player_uuid FROM users u
            JOIN twofa_sessions ts ON u.id = ts.user_id
            WHERE ts.session_token = ?
        """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, sessionToken);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("player_uuid") : null;
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-sessions.get-uuid-by-token-failed",
                    Map.of("message", e.getMessage())));
            return null;
        }
    }
}