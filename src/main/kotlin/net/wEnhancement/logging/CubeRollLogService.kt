package net.wEnhancement.logging

import net.wEnhancement.WEnhancement
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference


class CubeRollLogService(
    plugin: WEnhancement
): AutoCloseable {
    private val logger = plugin.logger
    private val config = CubeRollLogDatabaseConfig.from(plugin)
    private val queue = LinkedBlockingQueue<CubeRollLogEvent>(config.maxQueueSize)
    private val repository = AtomicReference<CubeRollLogRepository?>(null)
    private val flushRequested = AtomicBoolean(false)
    private val closed = AtomicBoolean(false)
    private val executor: ScheduledExecutorService?

    init {
        executor = if (config.enabled) {
            Executors.newSingleThreadScheduledExecutor { runnable ->
                Thread(runnable, "WEnhancement-CubeRollLogs").apply { isDaemon = true }
            }
        } else {
            null
        }

        if(executor != null) {
            executor.execute {
                try {
                    val repo = MySqlCubeRollLogRepository(config)
                    repo.createTable()
                    repository.set(repo)
                    logger.info("Cube roll DB logging enabled.")
                    flushLoop()
                } catch(e: Exception) {
                    logger.warning("Cube roll DB logging disabled: ${e.message}")
                }
            }

            executor.scheduleWithFixedDelay(
                { flushLoop() },
                config.flushIntervalMillis,
                config.flushIntervalMillis,
                TimeUnit.MILLISECONDS
            )
        }
    }

    fun enqueue(event: CubeRollLogEvent) {
        if(!config.enabled || closed.get()) return

        val eventWithServer = if(event.serverName == null) {
            event.copy(serverName = config.serverName)
        } else {
            event
        }

        if(!queue.offer(eventWithServer)) {
            logger.warning("Cube roll log queue is full. Dropping ${event.eventType} log.")
            return
        }

        if(queue.size >= config.batchSize) {
            requestFlush()
        }
    }

    private fun requestFlush() {
        val worker = executor ?: return
        if(!flushRequested.compareAndSet(false, true)) return

        worker.execute {
            try {
                flushLoop()
            } finally {
                flushRequested.set(false)
            }
        }
    }

    private fun flushLoop() {
        val repo = repository.get() ?: return

        while(queue.isNotEmpty()) {
            val batch = mutableListOf<CubeRollLogEvent>()
            queue.drainTo(batch, config.batchSize)
            if(batch.isEmpty()) break

            try {
                repo.insertBatch(batch)
            } catch(e: Exception) {
                logger.warning("Failed to insert cube roll logs: ${e.message}")
            }
        }
    }

    override fun close() {
        if(!closed.compareAndSet(false, true)) return

        val worker = executor
        if(worker == null) return

        try {
            val future = worker.submit {
                flushLoop()
                repository.getAndSet(null)?.close()
            }
            future.get(config.shutdownFlushTimeoutMillis, TimeUnit.MILLISECONDS)
        } catch(e: Exception) {
            logger.warning("Timed out while flushing cube roll logs: ${e.message}")
        } finally {
            worker.shutdownNow()
        }
    }
}