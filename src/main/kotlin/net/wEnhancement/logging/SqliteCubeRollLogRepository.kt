package net.wEnhancement.logging

import com.google.gson.Gson
import net.wEnhancement.potential.RolledPotential
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement
import java.sql.Timestamp
import java.sql.Types

class SqliteCubeRollLogRepository(
    private val config: CubeRollLogDatabaseConfig,
    dataFolder: File
) : CubeRollLogRepository {
    private val gson = Gson()
    private val table = safeTableName(config.table)
    private val lineTable = safeTableName("${config.table}_lines")
    private val databaseFile = File(dataFolder, config.sqliteFile)

    init {
        databaseFile.parentFile?.mkdirs()
        Class.forName("org.sqlite.JDBC")
    }

    override fun createTable() {
        connection().use { connection ->
            connection.createStatement().use { statement ->
                statement.executeUpdate(
                    """
                    CREATE TABLE IF NOT EXISTS `$table` (
                      id INTEGER PRIMARY KEY AUTOINCREMENT,
                      event_id TEXT NOT NULL UNIQUE,
                      created_at TIMESTAMP NOT NULL,
                      player_uuid TEXT NOT NULL,
                      player_name TEXT NOT NULL,
                      event_type TEXT NOT NULL,
                      cube_id TEXT NULL,
                      cube_behavior TEXT NULL,
                      unlock_id TEXT NULL,
                      item_type TEXT NULL,
                      equipment_material TEXT NULL,
                      before_grade TEXT NULL,
                      candidate_grade TEXT NULL,
                      after_grade TEXT NULL,
                      before_potential_raw TEXT NULL,
                      candidate_potential_raw TEXT NULL,
                      after_potential_raw TEXT NULL,
                      consume_amount INTEGER NOT NULL DEFAULT 0,
                      locked_lines INTEGER NOT NULL DEFAULT 0,
                      server_name TEXT NULL
                    )
                    """.trimIndent()
                )

                statement.executeUpdate(
                    """
                    CREATE TABLE IF NOT EXISTS `$lineTable` (
                      id INTEGER PRIMARY KEY AUTOINCREMENT,
                      log_event_id TEXT NOT NULL,
                      potential_role TEXT NOT NULL,
                      line_index INTEGER NOT NULL,
                      grade TEXT NOT NULL,
                      option_id TEXT NOT NULL,
                      option_value INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_${table}_player_created ON `$table` (player_uuid, created_at)")
                statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_${table}_event_created ON `$table` (event_type, created_at)")
                statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_${table}_cube_created ON `$table` (cube_id, created_at)")
                statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_${table}_after_grade_created ON `$table` (after_grade, created_at)")
                statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_${lineTable}_event_role ON `$lineTable` (log_event_id, potential_role)")
                statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_${lineTable}_option ON `$lineTable` (option_id)")
                statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_${lineTable}_grade_option ON `$lineTable` (grade, option_id)")
            }
        }
    }

    override fun insertBatch(events: List<CubeRollLogEvent>) {
        if (events.isEmpty()) return

        connection().use { connection ->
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
    }

    private fun connection(): Connection {
        return DriverManager.getConnection("jdbc:sqlite:${databaseFile.absolutePath}").also { connection ->
            connection.createStatement().use { statement ->
                statement.executeUpdate("PRAGMA journal_mode=WAL")
                statement.executeUpdate("PRAGMA synchronous=NORMAL")
                statement.executeUpdate("PRAGMA foreign_keys=ON")
            }
        }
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