package com.example.equipmentleasing.common.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

class KtorEquipmentApi(baseUrl: String = API_BASE_URL) : EquipmentApi {
    private val url = baseUrl.trimEnd('/')
    private val client = HttpClient(Android) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        install(HttpTimeout) {
            requestTimeoutMillis = 8_000
            connectTimeoutMillis = 8_000
            socketTimeoutMillis = 8_000
        }
    }

    override suspend fun listEquipment(category: String?, location: String?): List<EquipmentDto> = client.get("$url/api/equipment") {
        category?.let { parameter("category", it) }
        location?.let { parameter("location", it) }
    }.body()

    override suspend fun createEquipment(request: CreateEquipmentRequestDto, role: String) = client.post("$url/api/manager/equipment") {
        header("X-Demo-Role", role); contentType(ContentType.Application.Json); setBody(request)
    }.body<EquipmentDto>()

    override suspend fun createRentalRequest(request: CreateRentalRequestDto, role: String, userId: String) = client.post("$url/api/rental-requests") {
        header("X-Demo-Role", role); header("X-Demo-User", userId); contentType(ContentType.Application.Json); setBody(request)
    }.body<RentalRequestDto>()

    override suspend fun myRentals(role: String, userId: String) = client.get("$url/api/rentals/me") {
        header("X-Demo-Role", role); header("X-Demo-User", userId)
    }.body<List<RentalRequestDto>>()

    override suspend fun submitRentalReturn(id: String, condition: String, photoBase64: String?, returnPrediction: String?, role: String, userId: String) = client.patch("$url/api/rentals/me/$id/return") {
        header("X-Demo-Role", role); header("X-Demo-User", userId); contentType(ContentType.Application.Json); setBody(SubmitRentalReturnDto(condition, photoBase64, returnPrediction))
    }.body<RentalRequestDto>()

    override suspend fun managerRequests(role: String) = client.get("$url/api/manager/requests") {
        header("X-Demo-Role", role)
    }.body<List<RentalRequestDto>>()

    override suspend fun updateRentalStatus(id: String, status: String, role: String) = client.patch("$url/api/manager/requests/$id") {
        header("X-Demo-Role", role); contentType(ContentType.Application.Json); setBody(UpdateRentalStatusDto(status))
    }.body<RentalRequestDto>()

    override suspend fun adminUsers(role: String) = client.get("$url/api/admin/users") {
        header("X-Demo-Role", role)
    }.body<List<AdminUserDto>>()
}

/** Android emulator route to the host computer using adb reverse. */
const val API_BASE_URL = "http://localhost:8082"

object ApiProvider {
    val equipmentApi: EquipmentApi by lazy { KtorEquipmentApi() }
}
