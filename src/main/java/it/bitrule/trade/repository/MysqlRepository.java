package it.bitrule.trade.repository;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import it.bitrule.trade.component.ChangedItemStack;
import lombok.NonNull;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.List;
import java.util.UUID;

public final class MysqlRepository {

    private final @NonNull HikariDataSource dataSource;

    /**
     * Initialize the repository with the given configuration section.
     * This method is called once when the repository is created and needs
     * to be initialized with the database connection parameters.
     * @param username the username to use for the database connection
     * @param password the password to use for the database connection
     * @param dbName the name of the database to use
     * @param address the address of the database server
     */
    public MysqlRepository(
            final @NonNull String username,
            final @NonNull String password,
            final @NonNull String dbName,
            final @NonNull String address
    ) {
        final HikariConfig hikariConfig = new HikariConfig();

        hikariConfig.setDriverClassName("com.mysql.cj.jdbc.Driver");
        hikariConfig.setJdbcUrl("jdbc:mysql://" + address + "/" + dbName);
        hikariConfig.setUsername(username);
        hikariConfig.setPassword(password);
        hikariConfig.setMaximumPoolSize(20);
        hikariConfig.setConnectionTimeout(5000L);
        hikariConfig.setLeakDetectionThreshold(5000L);
        hikariConfig.setPoolName("Drusk Pool");
        hikariConfig.setMinimumIdle(20);
        hikariConfig.setMaxLifetime(240000L);
        hikariConfig.setKeepaliveTime(0L);

        this.dataSource = new HikariDataSource(hikariConfig);

        try (final Connection connection = this.dataSource.getConnection()) {
            // uuid is the Mojang id of the player, and it must be as primary key
            // with varchar(36) type
            final PreparedStatement preparedStatement = connection.prepareStatement(
                    "CREATE TABLE IF NOT EXISTS logs (id VARCHAR(36) PRIMARY KEY, sender_id VARCHAR(36) NOT NULL, receptor_id VARCHAR(36) NOT NULL, msg_index INT NOT NULL, msg LONGTEXT)"
            );
            preparedStatement.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("MysqlRepository: Failed to initialize database", e);
        }
    }

    public void insert(final @NonNull UUID senderId, final @NonNull UUID receptorId, final @NonNull List<ChangedItemStack> changedItemStacks) {
        try (final Connection connection = this.dataSource.getConnection()) {
            final PreparedStatement preparedStatement = connection.prepareStatement(
                    "INSERT INTO logs (id, sender_id, receptor_id, msg_index, msg) VALUES (?, ?, ?, ?, ?)"
            );

            for (int i = 0; i < changedItemStacks.size(); i++) {
                preparedStatement.setString(1, UUID.randomUUID().toString());
                preparedStatement.setString(2, senderId.toString());
                preparedStatement.setString(3, receptorId.toString());
                preparedStatement.setInt(4, i);
                preparedStatement.setString(5, changedItemStacks.get(i).output());

                preparedStatement.addBatch();
            }

            preparedStatement.executeBatch();
        } catch (Exception e) {
            throw new RuntimeException("Failed to insert log", e);
        }
    }
}