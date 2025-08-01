package fr.neocle.flexsecurity.database.dao;

import fr.neocle.flexsecurity.configs.ConfigManager;
import fr.neocle.flexsecurity.configs.LanguageManager;
import fr.neocle.flexsecurity.database.connection.DatabaseConnection;
import fr.neocle.flexsecurity.database.models.User;
import fr.neocle.flexsecurity.utils.DurationUtil;

import java.sql.*;
import java.time.Instant;
import java.util.Map;

public class VerificationCodesDao extends BaseDao {

    private final UserDao userDao;

    public VerificationCodesDao(DatabaseConnection dbConnection, UserDao userDao) {
        super(dbConnection);
        this.userDao = userDao;
    }

    public void storeCode(String code, String discordUserId) {
        User user = userDao.findByDiscordUserId(discordUserId);
        if (user == null) {
            user = userDao.createUser(null, discordUserId);
        }

        String expiryConfig = ConfigManager.getString("verification.codes-expiry-time");
        long durationSeconds = DurationUtil.parseDurationMillis(expiryConfig) / 1000L;
        long now = Instant.now().getEpochSecond();
        long expiresAt = now + durationSeconds;

        String sql = "INSERT INTO verification_codes (code, user_id, status, created_at, expires_at) VALUES (?, ?, 'PENDING', ?, ?)";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setLong(2, user.getId());
            ps.setLong(3, now);
            ps.setLong(4, expiresAt);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.verification-codes.store-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database operation failed", e);
        }
    }

    public boolean validateCode(String code) {
        String sql = "SELECT * FROM verification_codes WHERE code = ? AND status = 'PENDING' AND expires_at > ?";
        long now = Instant.now().getEpochSecond();

        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setLong(2, now);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.verification-codes.validate-failed",
                    Map.of("message", e.getMessage())));
            return false;
        }
    }

    public void markCodeAsUsed(String code) {
        String sql = "UPDATE verification_codes SET status = 'USED', used_at = ? WHERE code = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setLong(1, Instant.now().getEpochSecond());
            ps.setString(2, code);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.verification-codes.mark-used-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database operation failed", e);
        }
    }

    public void associateCodeWithPlayer(String code, String playerUuid) {
        String sql = """
            UPDATE users SET player_uuid = ?, updated_at = ?
            WHERE id = (SELECT user_id FROM verification_codes WHERE code = ?)
        """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, playerUuid);
            ps.setLong(2, Instant.now().getEpochSecond());
            ps.setString(3, code);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.verification-codes.associate-with-player-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database operation failed", e);
        }
    }

    public String getDiscordUserIdByCode(String code) {
        String sql = """
            SELECT u.discord_user_id FROM users u
            JOIN verification_codes vc ON u.id = vc.user_id
            WHERE vc.code = ?
        """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("discord_user_id") : null;
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.verification-codes.get-discord-id-by-code-failed",
                    Map.of("message", e.getMessage())));
            return null;
        }
    }

    public String getDiscordUserIdByUUID(String uuid) {
        User user = userDao.findByPlayerUuid(uuid);
        return user != null ? user.getDiscordUserId() : null;
    }

    public String getCurrentCodeForUser(String discordUserId) {
        String sql = """
            SELECT vc.code FROM verification_codes vc
            JOIN users u ON vc.user_id = u.id
            WHERE u.discord_user_id = ? AND vc.status = 'PENDING' AND vc.expires_at > ?
            ORDER BY vc.created_at DESC LIMIT 1
        """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, discordUserId);
            ps.setLong(2, Instant.now().getEpochSecond());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("code") : null;
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.verification-codes.get-current-code-failed",
                    Map.of("message", e.getMessage())));
            return null;
        }
    }

    public String getCodeForPlayer(String playerUuid) {
        String sql = """
            SELECT vc.code FROM verification_codes vc
            JOIN users u ON vc.user_id = u.id
            WHERE u.player_uuid = ?
            ORDER BY vc.created_at DESC LIMIT 1
        """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, playerUuid);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("code") : null;
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.verification-codes.get-code-for-player-failed",
                    Map.of("message", e.getMessage())));
            return null;
        }
    }

    public String getPlayerUuidFromDiscordUserId(String discordUserId) {
        User user = userDao.findByDiscordUserId(discordUserId);
        return user != null ? user.getPlayerUuid() : null;
    }

    public String getPlayerUuidByCode(String code) {
        String sql = """
            SELECT u.player_uuid FROM users u
            JOIN verification_codes vc ON u.id = vc.user_id
            WHERE vc.code = ?
        """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("player_uuid") : null;
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.verification-codes.get-uuid-by-code-failed",
                    Map.of("message", e.getMessage())));
            return null;
        }
    }

    public boolean hasUserUsedCode(String discordUserId, String code) {
        String sql = """
            SELECT vc.status FROM verification_codes vc
            JOIN users u ON vc.user_id = u.id
            WHERE u.discord_user_id = ? AND vc.code = ?
        """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, discordUserId);
            ps.setString(2, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && "USED".equals(rs.getString("status"));
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.verification-codes.check-user-used-code-failed",
                    Map.of("message", e.getMessage())));
            return false;
        }
    }

    public boolean isVerified(String code) {
        String sql = """
            SELECT u.player_uuid, u.discord_user_id FROM users u
            JOIN verification_codes vc ON u.id = vc.user_id
            WHERE vc.code = ?
        """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("player_uuid") != null && rs.getString("discord_user_id") != null;
                }
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.verification-codes.check-verified-failed",
                    Map.of("message", e.getMessage())));
        }
        return false;
    }

    public boolean isCodeAssociatedWithUser(String discordUserId) {
        String sql = """
            SELECT vc.status FROM verification_codes vc
            JOIN users u ON vc.user_id = u.id
            WHERE u.discord_user_id = ? AND vc.status = 'PENDING' AND vc.expires_at > ?
        """;
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, discordUserId);
            ps.setLong(2, Instant.now().getEpochSecond());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.verification-codes.check-associated-failed",
                    Map.of("message", e.getMessage())));
            return false;
        }
    }

    public void deleteExpiredCodes() {
        long now = Instant.now().getEpochSecond();

        String updateSql = "UPDATE verification_codes SET status = 'EXPIRED' WHERE expires_at <= ? AND status = 'PENDING'";
        try (PreparedStatement ps = getConnection().prepareStatement(updateSql)) {
            ps.setLong(1, now);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.verification-codes.mark-expired-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database operation failed", e);
        }

        String deleteSql = "DELETE FROM verification_codes WHERE status = 'EXPIRED' AND created_at < ?";
        long cutoffTime = now - (24 * 60 * 60);
        try (PreparedStatement ps = getConnection().prepareStatement(deleteSql)) {
            ps.setLong(1, cutoffTime);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.verification-codes.delete-old-expired-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database operation failed", e);
        }
    }

    public boolean deleteUser(String identifier) {
        return userDao.deleteByIdentifier(identifier);
    }
}