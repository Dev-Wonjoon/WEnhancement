package net.wEnhancement.logging

interface CubeRollLogRepository : AutoCloseable {
    fun createTable()
    fun insertBatch(events: List<CubeRollLogEvent>)
}