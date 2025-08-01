package fr.neocle.flexsecurity.database.dao;

import fr.neocle.flexsecurity.configs.ConfigManager;
import fr.neocle.flexsecurity.configs.LanguageManager;
import fr.neocle.flexsecurity.database.connection.DatabaseConnection;
import fr.neocle.flexsecurity.database.models.User;
import fr.neocle.flexsecurity.utils.DurationUtil;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class TwoFaCodesDao extends BaseDao {

    private final UserDao userDao;

    public TwoFaCodesDao(DatabaseConnection dbConnection, UserDao userDao) {
        super(dbConnection);
        this.userDao = userDao;
    }

    public void store2FaCode(String code, String playerUuid) {
        User user = userDao.findByPlayerUuid(playerUuid);
        if (user == null) {
            throw new RuntimeException(LanguageManager.getMessageString("system.database.dao.twofa-codes.user-not-found",
                    Map.of("uuid", playerUuid)));
        }

        String expiryConfig = ConfigManager.getString("2fa.codes-expiry-time");
        long durationSeconds = DurationUtil.parseDurationMillis(expiryConfig) / 1000L;
        long now = Instant.now().getEpochSecond();
        long expiresAt = now + durationSeconds;

        String sql = "INSERT INTO twofa_codes (code, user_id, status, created_at, expires_at) VALUES (?, ?, 'ACTIVE', ?, ?)";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setLong(2, user.getId());
            ps.setLong(3, now);
            ps.setLong(4, expiresAt);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-codes.store-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database operation failed", e);
        }
    }

    public boolean validate2faCode(String code, String playerUuid) {
        String sql = """
            SELECT tc.* FROM twofa_codes tc
            JOIN users u ON tc.user_id = u.id
            WHERE tc.code = ? AND u.player_uuid = ? AND tc.status = 'ACTIVE' AND tc.expires_at > ?
        """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setString(2, playerUuid);
            ps.setLong(3, Instant.now().getEpochSecond());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-codes.validate-failed",
                    Map.of("message", e.getMessage())));
            return false;
        }
    }

    public void remove2faCode(String playerUuid, String code) {
        String sql = """
            DELETE FROM twofa_codes
            WHERE code = ? AND user_id = (SELECT id FROM users WHERE player_uuid = ?)
        """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setString(2, playerUuid);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-codes.remove-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database operation failed", e);
        }
    }

    public void mark2faCodeAsUsed(String code, String playerUuid) {
        String sql = """
            UPDATE twofa_codes SET status = 'USED', used_at = ?
            WHERE code = ? AND user_id = (SELECT id FROM users WHERE player_uuid = ?)
        """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setLong(1, Instant.now().getEpochSecond());
            ps.setString(2, code);
            ps.setString(3, playerUuid);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-codes.mark-used-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database operation failed", e);
        }
    }

    public String get2faCodeForPlayer(String playerUuid) {
        String sql = """
            SELECT tc.code FROM twofa_codes tc
            JOIN users u ON tc.user_id = u.id
            WHERE u.player_uuid = ? AND tc.status = 'ACTIVE' AND tc.expires_at > ?
            ORDER BY tc.created_at DESC LIMIT 1
        """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, playerUuid);
            ps.setLong(2, Instant.now().getEpochSecond());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("code") : null;
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-codes.get-code-failed",
                    Map.of("message", e.getMessage())));
            return null;
        }
    }

    public List<String> getExpired2faPlayers() {
        long now = Instant.now().getEpochSecond();
        List<String> expired = new ArrayList<>();

        String sql = """
            SELECT DISTINCT u.player_uuid FROM users u
            JOIN twofa_codes tc ON u.id = tc.user_id
            WHERE tc.status = 'ACTIVE' AND tc.expires_at <= ?
        """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setLong(1, now);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String playerUuid = rs.getString("player_uuid");
                    if (playerUuid != null) {
                        expired.add(playerUuid);
                    }
                }
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-codes.get-expired-players-failed",
                    Map.of("message", e.getMessage())));
        }
        return expired;
    }

    public void deleteExpired2faCodes() {
        long now = Instant.now().getEpochSecond();

        String updateSql = "UPDATE twofa_codes SET status = 'EXPIRED' WHERE expires_at <= ? AND status = 'ACTIVE'";
        try (PreparedStatement ps = getConnection().prepareStatement(updateSql)) {
            ps.setLong(1, now);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-codes.mark-expired-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database operation failed", e);
        }

        String deleteSql = "DELETE FROM twofa_codes WHERE status = 'EXPIRED' AND created_at < ?";
        long cutoffTime = now - (24 * 60 * 60);
        try (PreparedStatement ps = getConnection().prepareStatement(deleteSql)) {
            ps.setLong(1, cutoffTime);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.twofa-codes.delete-old-expired-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database operation failed", e);
        }
    }
}