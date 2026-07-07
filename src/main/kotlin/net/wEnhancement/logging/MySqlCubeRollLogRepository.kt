package net.wEnhancement.logging

import com.google.gson.Gson
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import net.wEnhancement.potential.RolledPotential
import java.sql.Connection
import java.sql.PreparedStatement
import java.sql.Timestamp
import java.sql.Types

class MySqlCubeRollLogRepository(
    private val config: CubeRollLogDatabaseConfig
) : CubeRollLogRepository {
    private val gson = Gson()
    private val table = safeTableName(config.table)
    private val lineTable = safeTableName("${config.table}_lines")
    private val dataSource: HikariDataSource

    init {
        val hikari = HikariConfig().apply {
            jdbcUrl = config.jdbcUrl
            username = config.username
            password = config.password
            maximumPoolSize = config.poolSize
            poolName = "WEnhancementCubeLogs"
        }
        dataSource = HikariDataSource(hikari)
    }

    override fun createTable() {
        dataSource.connection.use { connection ->
            connection.createStatement().use { statement ->
                statement.executeUpdate(
                    """
                    CREATE TABLE IF NOT EXISTS `$table` (
                      id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                      event_id CHAR(36) NOT NULL UNIQUE,
                      created_at TIMESTAMP(3) NOT NULL,
                      player_uuid CHAR(36) NOT NULL,
                      player_name VARCHAR(16) NOT NULL,
                      event_type VARCHAR(48) NOT NULL,
                      cube_id VARCHAR(64) NULL,
                      cube_behavior VARCHAR(32) NULL,
                      unlock_id VARCHAR(64) NULL,
                      item_type VARCHAR(32) NULL,
                      equipment_material VARCHAR(64) NULL,
                      before_grade VARCHAR(32) NULL,
                      candidate_grade VARCHAR(32) NULL,
                      after_grade VARCHAR(32) NULL,
                      before_potential_raw TEXT NULL,
                      candidate_potential_raw TEXT NULL,
                      after_potential_raw TEXT NULL,
                      consume_amount INT NOT NULL DEFAULT 0,
                      locked_lines INT NOT NULL DEFAULT 0,
                      server_name VARCHAR(64) NULL,
                      INDEX idx_player_created (player_uuid, created_at),
                      INDEX idx_event_created (event_type, created_at),
                      INDEX idx_cube_created (cube_id, created_at),
                      INDEX idx_after_grade_created (after_grade, created_at)
                    )
                    """.trimIndent()
                )

                statement.executeUpdate(
                    """
                    CREATE TABLE IF NOT EXISTS `$lineTable` (
                      id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                      log_event_id CHAR(36) NOT NULL,
                      potential_role VARCHAR(16) NOT NULL,
                      line_index INT NOT NULL,
                      grade VARCHAR(32) NOT NULL,
                      option_id VARCHAR(96) NOT NULL,
                      option_value INT NOT NULL,
                      INDEX idx_event_role (log_event_id, potential_role),
                      INDEX idx_option (option_id),
                      INDEX idx_grade_option (grade, option_id)
                    )
                    """.trimIndent()
                )
            }
        }
    }

    override fun insertBatch(events: List<CubeRollLogEvent>) {
        if (events.isEmpty()) return

        dataSource.connection.use { connection ->
            val oldAutoCommit = connection.autoCommit
            connection.autoCommit = false

            try {
                insertEvents(connection, events)
                insertLines(connection, events)
                connection.commit()
            } catch (e: Exception) {
                connection.rollback()
                throw e
            } finally {
                connection.autoCommit = oldAutoCommit
            }
        }
    }

    private fun insertEvents(connection: Connection, events: List<CubeRollLogEvent>) {
        connection.prepareStatement(
            """
            INSERT INTO `$table` (
              event_id, created_at, player_uuid, player_name, event_type,
              cube_id, cube_behavior, unlock_id, item_type, equipment_material,
              before_grade, candidate_grade, after_grade,
              before_potential_raw, candidate_potential_raw, after_potential_raw,
              consume_amount, locked_lines, server_name
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent()
        ).use { statement ->
            events.forEach { event ->
                statement.setString(1, event.eventId.toString())
                statement.setTimestamp(2, Timestamp.from(event.createdAt))
                statement.setString(3, event.playerUuid.toString())
                statement.setString(4, event.playerName)
                statement.setString(5, event.eventType.name)
                statement.setNullableString(6, event.cubeId)
                statement.setNullableString(7, event.cubeBehavior)
                statement.setNullableString(8, event.unlockId)
                statement.setNullableString(9, event.itemType)
                statement.setNullableString(10, event.equipmentMaterial)
                statement.setNullableString(11, event.beforePotential.gradeName())
                statement.setNullableString(12, event.candidatePotential.gradeName())
                statement.setNullableString(13, event.afterPotential.gradeName())
                statement.setPotentialRaw(14, event.beforePotential)
                statement.setPotentialRaw(15, event.candidatePotential)
                statement.setPotentialRaw(16, event.afterPotential)
                statement.setInt(17, event.consumeAmount)
                statement.setInt(18, event.lockedLines)
                statement.setNullableString(19, event.serverName)
                statement.addBatch()
            }
            statement.executeBatch()
        }
    }

    private fun insertLines(connection: Connection, events: List<CubeRollLogEvent>) {
        connection.prepareStatement(
            """
            INSERT INTO `$lineTable` (
              log_event_id, potential_role, line_index, grade, option_id, option_value
            ) VALUES (?, ?, ?, ?, ?, ?)
            """.trimIndent()
        ).use { statement ->
            events.forEach { event ->
                statement.addPotentialLines(event, "BEFORE", event.beforePotential)
                statement.addPotentialLines(event, "CANDIDATE", event.candidatePotential)
                statement.addPotentialLines(event, "AFTER", event.afterPotential)
            }
            statement.executeBatch()
        }
    }

    private fun PreparedStatement.addPotentialLines(
        event: CubeRollLogEvent,
        role: String,
        potential: RolledPotential?
    ) {
        if (potential == null) return

        potential.lines.forEachIndexed { index, line ->
            setString(1, event.eventId.toString())
            setString(2, role)
            setInt(3, index)
            setString(4, potential.grade.name)
            setString(5, line.optionId)
            setInt(6, line.value)
            addBatch()
        }
    }

    override fun close() {
        dataSource.close()
    }

    private fun PreparedStatement.setNullableString(index: Int, value: String?) {
        if (value == null) setNull(index, Types.VARCHAR) else setString(index, value)
    }

    private fun PreparedStatement.setPotentialRaw(index: Int, potential: RolledPotential?) {
        if (potential == null) setNull(index, Types.LONGVARCHAR) else setString(index, gson.toJson(potential))
    }

    private fun RolledPotential?.gradeName(): String? {
        return this?.grade?.name
    }

    private fun safeTableName(value: String): String {
        require(value.matches(Regex("[A-Za-z0-9_]+"))) { "Invalid table name: $value" }
        return value
    }
}