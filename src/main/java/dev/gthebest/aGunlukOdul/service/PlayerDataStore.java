package dev.gthebest.aGunlukOdul.service;

import dev.gthebest.aGunlukOdul.AGunlukOdul;
import dev.gthebest.aGunlukOdul.model.PlayerRewardData;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PlayerDataStore {

    private final AGunlukOdul plugin;
    private final Map<UUID, PlayerRewardData> cache = new HashMap<>();
    private Connection connection;

    public PlayerDataStore(AGunlukOdul plugin) {
        this.plugin = plugin;
        connect();
        createTable();
        loadCache();
    }

    public PlayerRewardData get(UUID uuid) {
        return cache.computeIfAbsent(uuid, ignored -> PlayerRewardData.empty());
    }

    public void set(UUID uuid, PlayerRewardData data) {
        cache.put(uuid, data);
        String sql = isSqlite()
                ? "INSERT INTO daily_rewards (uuid, last_claim, streak) VALUES (?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET last_claim = excluded.last_claim, streak = excluded.streak"
                : "INSERT INTO daily_rewards (uuid, last_claim, streak) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE last_claim = VALUES(last_claim), streak = VALUES(streak)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, uuid.toString());
            statement.setLong(2, data.lastClaimEpochSecond());
            statement.setInt(3, data.streak());
            statement.executeUpdate();
        } catch (SQLException exception) {
            plugin.getLogger().warning("Player data save failed: " + exception.getMessage());
        }
    }

    public void reset(UUID uuid) {
        cache.remove(uuid);
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM daily_rewards WHERE uuid = ?")) {
            statement.setString(1, uuid.toString());
            statement.executeUpdate();
        } catch (SQLException exception) {
            plugin.getLogger().warning("Player reset failed: " + exception.getMessage());
        }
    }

    public void save() {
    }

    public void close() {
        if (connection == null) {
            return;
        }
        try {
            connection.close();
        } catch (SQLException exception) {
            plugin.getLogger().warning("Database close failed: " + exception.getMessage());
        }
    }

    private void connect() {
        String type = plugin.getConfig().getString("storage.type", "sqlite").toLowerCase();
        try {
            if (type.equals("mysql")) {
                Class.forName("com.mysql.cj.jdbc.Driver");
                String host = plugin.getConfig().getString("storage.mysql.host", "localhost");
                int port = plugin.getConfig().getInt("storage.mysql.port", 3306);
                String database = plugin.getConfig().getString("storage.mysql.database", "dailyreward");
                String username = plugin.getConfig().getString("storage.mysql.username", "root");
                String password = plugin.getConfig().getString("storage.mysql.password", "password");
                String parameters = plugin.getConfig().getString("storage.mysql.parameters", "useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
                connection = DriverManager.getConnection("jdbc:mysql://" + host + ":" + port + "/" + database + "?" + parameters, username, password);
            } else {
                Class.forName("org.sqlite.JDBC");
                File dbFile = new File(plugin.getDataFolder(), plugin.getConfig().getString("storage.sqlite.file", "data.db"));
                plugin.getDataFolder().mkdirs();
                connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Database connection failed", exception);
        }
    }

    private void createTable() {
        String sql = isSqlite()
                ? "CREATE TABLE IF NOT EXISTS daily_rewards (uuid TEXT PRIMARY KEY, last_claim INTEGER NOT NULL, streak INTEGER NOT NULL)"
                : "CREATE TABLE IF NOT EXISTS daily_rewards (uuid VARCHAR(36) PRIMARY KEY, last_claim BIGINT NOT NULL, streak INT NOT NULL)";
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        } catch (SQLException exception) {
            throw new IllegalStateException("Table create failed", exception);
        }
    }

    private void loadCache() {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT uuid, last_claim, streak FROM daily_rewards")) {
            while (resultSet.next()) {
                cache.put(
                        UUID.fromString(resultSet.getString("uuid")),
                        new PlayerRewardData(resultSet.getLong("last_claim"), resultSet.getInt("streak"))
                );
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Player data load failed", exception);
        }
    }

    private boolean isSqlite() {
        return plugin.getConfig().getString("storage.type", "sqlite").equalsIgnoreCase("sqlite");
    }
}
