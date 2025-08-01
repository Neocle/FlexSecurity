package fr.neocle.flexsecurity.database.dao;

import fr.neocle.flexsecurity.configs.LanguageManager;
import fr.neocle.flexsecurity.database.connection.DatabaseConnection;
import fr.neocle.flexsecurity.database.models.User;

import java.sql.*;
import java.time.Instant;
import java.util.Map;

public class UserDao extends BaseDao {

    public UserDao(DatabaseConnection dbConnection) {
        super(dbConnection);
    }

    public User createUser(String playerUuid, String discordUserId) {
        String sql = "INSERT INTO users (player_uuid, discord_user_id, created_at, updated_at) VALUES (?, ?, ?, ?)";
        long now = Instant.now().getEpochSecond();

        try (PreparedStatement ps = getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, playerUuid);
            ps.setString(2, discordUserId);
            ps.setLong(3, now);
            ps.setLong(4, now);
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    User user = new User(playerUuid, discordUserId, now, now);
                    user.setId(rs.getLong(1));
                    return user;
                }
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.user.create-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database operation failed", e);
        }
        return null;
    }

    public User findByPlayerUuid(String playerUuid) {
        String sql = "SELECT * FROM users WHERE player_uuid = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, playerUuid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.user.find-by-uuid-failed",
                    Map.of("message", e.getMessage())));
        }
        return null;
    }

    public User findByDiscordUserId(String discordUserId) {
        String sql = "SELECT * FROM users WHERE discord_user_id = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, discordUserId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.user.find-by-discord-id-failed",
                    Map.of("message", e.getMessage())));
        }
        return null;
    }

    public User findById(Long id) {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.user.find-by-id-failed",
                    Map.of("message", e.getMessage())));
        }
        return null;
    }

    public User updatePlayerUuid(Long userId, String playerUuid) {
        String sql = "UPDATE users SET player_uuid = ?, updated_at = ? WHERE id = ?";
        long now = Instant.now().getEpochSecond();

        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, playerUuid);
            ps.setLong(2, now);
            ps.setLong(3, userId);
            ps.executeUpdate();
            return findById(userId);
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.user.update-uuid-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database operation failed", e);
        }
    }

    public User updateDiscordUserId(Long userId, String discordUserId) {
        String sql = "UPDATE users SET discord_user_id = ?, updated_at = ? WHERE id = ?";
        long now = Instant.now().getEpochSecond();

        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, discordUserId);
            ps.setLong(2, now);
            ps.setLong(3, userId);
            ps.executeUpdate();
            return findById(userId);
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.user.update-discord-id-failed",
                    Map.of("message", e.getMessage())));
            throw new RuntimeException("Database operation failed", e);
        }
    }

    public boolean deleteUser(Long userId) {
        String sql = "DELETE FROM users WHERE id = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setLong(1, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.user.delete-failed",
                    Map.of("message", e.getMessage())));
            return false;
        }
    }

    public boolean deleteByIdentifier(String identifier) {
        String sql = "DELETE FROM users WHERE player_uuid = ? OR discord_user_id = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, identifier);
            ps.setString(2, identifier);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            logger.severe(LanguageManager.getMessageString("system.database.dao.user.delete-by-identifier-failed",
                    Map.of("message", e.getMessage())));
            return false;
        }
    }

    private User mapResultSetToUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setPlayerUuid(rs.getString("player_uuid"));
        user.setDiscordUserId(rs.getString("discord_user_id"));
        user.setCreatedAt(rs.getLong("created_at"));
        user.setUpdatedAt(rs.getLong("updated_at"));
        return user;
    }
}