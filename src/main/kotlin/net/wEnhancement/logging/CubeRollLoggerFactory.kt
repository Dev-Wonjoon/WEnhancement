package net.wEnhancement.logging

object CubeRollLoggerFactory {
    fun create(config: CubeRollHttpLoggerConfig): CubeRollLogger {
        if(!config.enabled || config.backendUrl.isBlank()) {
            return NoopCubeRollLogger
        }

        return AsyncHttpCubeRollLogger(
            encoder = CubeRollLogJsonEncoder(),
            httpClient = JdkCubeRollLogHttpClient(config)
        )
    }
}