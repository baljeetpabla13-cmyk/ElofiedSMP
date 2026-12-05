package me.elofied.smp.data;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class EloManager {
    private final Connection connection;

    public EloManager(JavaPlugin plugin) throws SQLException {
        File databaseFile = new File(plugin.getDataFolder(), "elo.db");
        File parent = databaseFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new SQLException("Could not create plugin data directory.");
        }
        connection = DriverManager.getConnection("jdbc:sqlite:" + databaseFile.getAbsolutePath());
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS players (uuid TEXT PRIMARY KEY, name TEXT NOT NULL, elo INTEGER NOT NULL DEFAULT 0)");
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS upgrades (uuid TEXT NOT NULL, upgrade_key TEXT NOT NULL, level INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(uuid, upgrade_key))");
        }
    }

    public synchronized int getElo(UUID uuid, String name) {
        ensurePlayer(uuid, name);
        try (PreparedStatement statement = connection.prepareStatement("SELECT elo FROM players WHERE uuid = ?")) {
            statement.setString(1, uuid.toString());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getInt("elo") : 0;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not read player ELO.", exception);
        }
    }

    public synchronized int addElo(UUID uuid, String name, int amount) {
        int current = getElo(uuid, name);
        int updated = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, (long) current + amount));
        setElo(uuid, name, updated);
        return updated;
    }

    public synchronized void setElo(UUID uuid, String name, int amount) {
        int safeAmount = Math.max(0, amount);
        try (PreparedStatement statement = connection.prepareStatement("INSERT INTO players (uuid, name, elo) VALUES (?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET name = excluded.name, elo = excluded.elo")) {
            statement.setString(1, uuid.toString());
            statement.setString(2, name);
            statement.setInt(3, safeAmount);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not update player ELO.", exception);
        }
    }

    public synchronized int getUpgradeLevel(UUID uuid, String key) {
        try (PreparedStatement statement = connection.prepareStatement("SELECT level FROM upgrades WHERE uuid = ? AND upgrade_key = ?")) {
            statement.setString(1, uuid.toString());
            statement.setString(2, key);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getInt("level") : 0;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not read upgrade level.", exception);
        }
    }

    public synchronized void setUpgradeLevel(UUID uuid, String key, int level) {
        try (PreparedStatement statement = connection.prepareStatement("INSERT INTO upgrades (uuid, upgrade_key, level) VALUES (?, ?, ?) ON CONFLICT(uuid, upgrade_key) DO UPDATE SET level = excluded.level")) {
            statement.setString(1, uuid.toString());
            statement.setString(2, key);
            statement.setInt(3, Math.max(0, level));
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not save upgrade level.", exception);
        }
    }

    public synchronized List<LeaderboardEntry> getTopPlayers(int limit) {
        List<LeaderboardEntry> entries = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("SELECT name, elo FROM players ORDER BY elo DESC, name COLLATE NOCASE ASC LIMIT ?")) {
            statement.setInt(1, Math.max(1, limit));
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) entries.add(new LeaderboardEntry(result.getString("name"), result.getInt("elo")));
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not load ELO leaderboard.", exception);
        }
        return entries;
    }

    private void ensurePlayer(UUID uuid, String name) {
        try (PreparedStatement statement = connection.prepareStatement("INSERT INTO players (uuid, name, elo) VALUES (?, ?, 0) ON CONFLICT(uuid) DO UPDATE SET name = excluded.name")) {
            statement.setString(1, uuid.toString());
            statement.setString(2, name);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not create player ELO record.", exception);
        }
    }

    public synchronized void close() {
        try {
            if (!connection.isClosed()) connection.close();
        } catch (SQLException exception) {
            exception.printStackTrace();
        }
    }

    public record LeaderboardEntry(String name, int elo) { }
}
