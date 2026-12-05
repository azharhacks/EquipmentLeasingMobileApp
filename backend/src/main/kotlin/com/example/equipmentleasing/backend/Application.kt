package com.example.equipmentleasing.backend

import com.example.equipmentleasing.backend.routes.configureApi
import com.example.equipmentleasing.backend.routes.configureApiErrors
import com.example.equipmentleasing.backend.services.SqliteRentalService
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.*
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import kotlinx.serialization.json.Json

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8082
    embeddedServer(Netty, host = "0.0.0.0", port = port, module = Application::module).start(wait = true)
}

fun Application.module() {
    val service = SqliteRentalService()
    install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    configureApiErrors()
    configureApi(service)
}
