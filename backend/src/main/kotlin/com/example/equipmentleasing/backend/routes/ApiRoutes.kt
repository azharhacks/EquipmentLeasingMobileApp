package com.example.equipmentleasing.backend.routes

import com.example.equipmentleasing.backend.controllers.*
import com.example.equipmentleasing.backend.models.*
import com.example.equipmentleasing.backend.services.RentalService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

private class ForbiddenRole : RuntimeException()

fun Application.configureApi(rentals: RentalService) {
    val renter = RentalController(rentals)
    val manager = ManagerController(rentals)
    val admin = AdminController(rentals)

    routing {
        get("/api/health") { call.respond(mapOf("status" to "ok")) }
        get("/api/equipment") {
            call.respond(renter.listEquipment(call.request.queryParameters["category"], call.request.queryParameters["location"]))
        }
        post("/api/manager/equipment") {
            call.requireRole("MANAGER")
            call.respond(HttpStatusCode.Created, manager.createEquipment(call.receive<CreateEquipmentRequest>()))
        }
        post("/api/rental-requests") {
            call.requireRole("RENTER")
            call.respond(HttpStatusCode.Created, renter.createRequest(call.demoUserId(), call.receive<CreateRentalRequest>()))
        }
        get("/api/rentals/me") {
            call.requireRole("RENTER")
            call.respond(renter.myRentals(call.demoUserId()))
        }
        patch("/api/rentals/me/{id}/return") {
            call.requireRole("RENTER")
            val id = call.parameters["id"] ?: return@patch call.respond(HttpStatusCode.BadRequest)
            val body = call.receive<SubmitRentalReturn>()
            val updated = renter.submitReturn(call.demoUserId(), id, body.condition, body.photoBase64, body.returnPrediction)
                ?: return@patch call.respond(HttpStatusCode.NotFound)
            call.respond(updated)
        }
        get("/api/manager/requests") {
            call.requireRole("MANAGER")
            call.respond(manager.requests())
        }
        patch("/api/manager/requests/{id}") {
            call.requireRole("MANAGER")
            val id = call.parameters["id"] ?: return@patch call.respond(HttpStatusCode.BadRequest)
            val updated = manager.updateStatus(id, call.receive<UpdateRentalStatus>())
                ?: return@patch call.respond(HttpStatusCode.NotFound)
            call.respond(updated)
        }
        get("/api/admin/users") {
            call.requireRole("ADMIN")
            call.respond(admin.users())
        }
    }
}

private fun ApplicationCall.requireRole(expected: String) {
    if (request.headers["X-Demo-Role"]?.uppercase() != expected) throw ForbiddenRole()
}

private fun ApplicationCall.demoUserId() = request.headers["X-Demo-User"] ?: "renter-1"

fun Application.configureApiErrors() {
    install(io.ktor.server.plugins.statuspages.StatusPages) {
        exception<ForbiddenRole> { call, _ -> call.respondText("Role cannot access this endpoint", status = HttpStatusCode.Forbidden) }
        exception<IllegalArgumentException> { call, cause -> call.respondText(cause.message ?: "Invalid request", status = HttpStatusCode.BadRequest) }
    }
}
