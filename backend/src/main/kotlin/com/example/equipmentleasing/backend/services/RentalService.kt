package com.example.equipmentleasing.backend.services

import com.example.equipmentleasing.backend.models.*
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import java.sql.Connection
import java.sql.DriverManager
import java.util.UUID

interface RentalService {
    fun listEquipment(category: String?, location: String?): List<Equipment>
    fun addEquipment(request: CreateEquipmentRequest): Equipment
    fun createRequest(renterId: String, request: CreateRentalRequest): RentalRequest
    fun rentalsFor(renterId: String): List<RentalRequest>
    fun allRequests(): List<RentalRequest>
    fun submitReturn(renterId: String, id: String, condition: String, photoBase64: String?, returnPrediction: String?): RentalRequest?
    fun updateStatus(id: String, status: String): RentalRequest?
    fun users(): List<AdminUser>
}

class SqliteRentalService : RentalService {
    private val database = EquipmentLeasingDatabase()

    override fun listEquipment(category: String?, location: String?) = database.connection().use { connection ->
        val clauses = mutableListOf<String>()
        if (!category.isNullOrBlank()) clauses += "category LIKE ?"
        if (!location.isNullOrBlank()) clauses += "location LIKE ?"
        val where = if (clauses.isEmpty()) "" else " WHERE ${clauses.joinToString(" AND ")}"
        connection.prepareStatement("SELECT id, name, category, daily_rate_kes, location, available, description, image_base64 FROM equipment$where ORDER BY name").use { statement ->
            var parameter = 1
            if (!category.isNullOrBlank()) statement.setString(parameter++, "%$category%")
            if (!location.isNullOrBlank()) statement.setString(parameter, "%$location%")
            statement.executeQuery().use { result -> buildList { while (result.next()) add(result.toEquipment()) } }
        }
    }

    override fun addEquipment(request: CreateEquipmentRequest): Equipment {
        require(request.name.isNotBlank()) { "Equipment name is required" }
        require(request.category.isNotBlank()) { "Equipment category is required" }
        require(request.location.isNotBlank()) { "Equipment location is required" }
        require(request.dailyRateKes > 0) { "Daily rate must be greater than zero" }
        return database.transaction { connection ->
            val prefix = request.category.uppercase().filter { it.isLetterOrDigit() }.take(3).ifBlank { "EQP" }
            val count = connection.prepareStatement("SELECT COUNT(*) FROM equipment WHERE id LIKE ?").use { statement ->
                statement.setString(1, "$prefix-%")
                statement.executeQuery().use { it.next(); it.getInt(1) }
            }
            val equipment = Equipment("$prefix-${(count + 1).toString().padStart(3, '0')}", request.name.trim(), request.category.trim(), request.dailyRateKes, request.location.trim(), request.available, request.description.trim(), request.imageBase64)
            connection.prepareStatement("INSERT INTO equipment(id, name, category, daily_rate_kes, location, available, description, image_base64) VALUES(?, ?, ?, ?, ?, ?, ?, ?)").use { statement ->
                statement.setString(1, equipment.id); statement.setString(2, equipment.name); statement.setString(3, equipment.category)
                statement.setLong(4, equipment.dailyRateKes); statement.setString(5, equipment.location); statement.setInt(6, equipment.available.toInt())
                statement.setString(7, equipment.description); statement.setString(8, equipment.imageBase64)
                statement.executeUpdate()
            }
            equipment
        }
    }

    override fun createRequest(renterId: String, request: CreateRentalRequest): RentalRequest {
        require(request.quantity > 0) { "Quantity must be positive" }
        require(request.startDate <= request.endDate) { "End date must not be before start date" }
        return database.transaction { connection ->
            val item = connection.prepareStatement("SELECT name, available FROM equipment WHERE id = ?").use { statement ->
                statement.setString(1, request.equipmentId)
                statement.executeQuery().use { result ->
                    require(result.next()) { "Equipment not found" }
                    result.getString("name") to (result.getInt("available") == 1)
                }
            }
            require(item.second) { "Equipment is not currently available" }
            val renterName = connection.prepareStatement("SELECT full_name FROM users WHERE id = ?").use { statement ->
                statement.setString(1, renterId)
                statement.executeQuery().use { result -> if (result.next()) result.getString(1) else "Renter" }
            }
            val rental = RentalRequest("REQ-${UUID.randomUUID().toString().take(8).uppercase()}", request.equipmentId, item.first, renterId, renterName, "PENDING", request.startDate, request.endDate, request.quantity, request.projectLocation)
            connection.prepareStatement("INSERT INTO rental_requests(id, equipment_id, equipment_name, renter_id, renter_name, status, start_date, end_date, quantity, location, phone_number) VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)").use { statement ->
                statement.setString(1, rental.id); statement.setString(2, rental.equipmentId); statement.setString(3, rental.equipmentName)
                statement.setString(4, rental.renterId); statement.setString(5, rental.renterName); statement.setString(6, rental.status)
                statement.setString(7, rental.startDate); statement.setString(8, rental.endDate); statement.setInt(9, rental.quantity)
                statement.setString(10, rental.location); statement.setString(11, request.phoneNumber)
                statement.executeUpdate()
            }
            rental
        }
    }

    override fun rentalsFor(renterId: String) = database.connection().use { connection ->
        connection.prepareStatement("SELECT * FROM rental_requests WHERE renter_id = ? ORDER BY rowid DESC").use { statement ->
            statement.setString(1, renterId)
            statement.executeQuery().use { result -> buildList { while (result.next()) add(result.toRentalRequest()) } }
        }
    }

    override fun allRequests() = database.connection().use { connection ->
        connection.createStatement().use { statement ->
            statement.executeQuery("SELECT * FROM rental_requests ORDER BY rowid DESC").use { result -> buildList { while (result.next()) add(result.toRentalRequest()) } }
        }
    }

    override fun submitReturn(renterId: String, id: String, condition: String, photoBase64: String?, returnPrediction: String?): RentalRequest? {
        val note = condition.trim()
        require(note.isNotEmpty()) { "Please describe the equipment condition" }
        require(note.length <= 1000) { "Condition note must be 1000 characters or fewer" }
        require(photoBase64 == null || photoBase64.length <= 1_500_000) { "Return photo is too large. Please choose a smaller image." }
        require(returnPrediction == null || returnPrediction.length <= 120) { "Photo prediction is too long" }
        return database.transaction { connection ->
            val existing = connection.prepareStatement("SELECT * FROM rental_requests WHERE id = ? AND renter_id = ?").use { statement ->
                statement.setString(1, id)
                statement.setString(2, renterId)
                statement.executeQuery().use { result -> if (result.next()) result.toRentalRequest() else null }
            } ?: return@transaction null
            require(existing.status == "ACTIVE") { "Only active rentals can be returned" }
            connection.prepareStatement("UPDATE rental_requests SET status = ?, return_condition = ?, return_photo_base64 = ?, return_prediction = ? WHERE id = ? AND renter_id = ? AND status = ?").use { statement ->
                statement.setString(1, "RETURN_REQUESTED")
                statement.setString(2, note)
                statement.setString(3, photoBase64)
                statement.setString(4, returnPrediction)
                statement.setString(5, id)
                statement.setString(6, renterId)
                statement.setString(7, "ACTIVE")
                require(statement.executeUpdate() == 1) { "Rental return could not be submitted" }
            }
            existing.copy(status = "RETURN_REQUESTED", returnCondition = note, returnPhotoBase64 = photoBase64, returnPrediction = returnPrediction)
        }
    }

    override fun updateStatus(id: String, status: String): RentalRequest? {
        require(status in setOf("APPROVED", "REJECTED", "ACTIVE", "COMPLETED")) { "Unsupported rental status" }
        return database.transaction { connection ->
            val existing = connection.prepareStatement("SELECT * FROM rental_requests WHERE id = ?").use { statement ->
                statement.setString(1, id)
                statement.executeQuery().use { result -> if (result.next()) result.toRentalRequest() else null }
            } ?: return@transaction null

            val allowed = when (existing.status) {
                "PENDING" -> setOf("APPROVED", "REJECTED")
                "APPROVED" -> setOf("ACTIVE", "REJECTED")
                "RETURN_REQUESTED" -> setOf("COMPLETED")
                else -> emptySet()
            }
            require(status in allowed) { "Cannot change rental from ${existing.status} to $status" }

            if (status == "APPROVED") {
                connection.prepareStatement("UPDATE equipment SET available = 0 WHERE id = ? AND available = 1").use { statement ->
                    statement.setString(1, existing.equipmentId)
                    require(statement.executeUpdate() == 1) { "Equipment is no longer available" }
                }
            } else if ((status == "REJECTED" && existing.status == "APPROVED") || status == "COMPLETED") {
                connection.prepareStatement("UPDATE equipment SET available = 1 WHERE id = ?").use { statement -> statement.setString(1, existing.equipmentId); statement.executeUpdate() }
            }

            connection.prepareStatement("UPDATE rental_requests SET status = ? WHERE id = ?").use { statement -> statement.setString(1, status); statement.setString(2, id); statement.executeUpdate() }
            existing.copy(status = status)
        }
    }

    override fun users() = database.connection().use { connection ->
        connection.createStatement().use { statement ->
            statement.executeQuery("SELECT id, full_name, role, status FROM users ORDER BY full_name").use { result -> buildList { while (result.next()) add(AdminUser(result.getString("id"), result.getString("full_name"), result.getString("role"), result.getString("status"))) } }
        }
    }
}

private class EquipmentLeasingDatabase {
    private val directory = Path.of(System.getProperty("user.dir"), "backend", "data")
    private val databaseFile = directory.resolve("equipment-leasing.db")
    private val jdbcUrl = "jdbc:sqlite:${databaseFile.toAbsolutePath()}"

    init {
        Files.createDirectories(directory)
        Class.forName("org.sqlite.JDBC")
        connection().use { connection ->
            connection.createStatement().use { statement ->
                statement.execute("PRAGMA foreign_keys = ON")
                statement.execute("CREATE TABLE IF NOT EXISTS equipment (id TEXT PRIMARY KEY, name TEXT NOT NULL, category TEXT NOT NULL, daily_rate_kes INTEGER NOT NULL CHECK(daily_rate_kes > 0), location TEXT NOT NULL, available INTEGER NOT NULL DEFAULT 1)")
                val equipmentColumns = statement.executeQuery("PRAGMA table_info(equipment)").use { result -> buildSet { while (result.next()) add(result.getString("name")) } }
                if ("description" !in equipmentColumns) statement.execute("ALTER TABLE equipment ADD COLUMN description TEXT NOT NULL DEFAULT ''")
                if ("image_base64" !in equipmentColumns) statement.execute("ALTER TABLE equipment ADD COLUMN image_base64 TEXT")
                statement.execute("CREATE TABLE IF NOT EXISTS users (id TEXT PRIMARY KEY, full_name TEXT NOT NULL, role TEXT NOT NULL, status TEXT NOT NULL)")
                statement.execute("CREATE TABLE IF NOT EXISTS rental_requests (id TEXT PRIMARY KEY, equipment_id TEXT NOT NULL REFERENCES equipment(id), equipment_name TEXT NOT NULL, renter_id TEXT NOT NULL REFERENCES users(id), renter_name TEXT NOT NULL, status TEXT NOT NULL, start_date TEXT NOT NULL, end_date TEXT NOT NULL, quantity INTEGER NOT NULL CHECK(quantity > 0), location TEXT NOT NULL, phone_number TEXT NOT NULL, return_condition TEXT, return_photo_base64 TEXT, return_prediction TEXT)")
                val rentalColumns = statement.executeQuery("PRAGMA table_info(rental_requests)").use { result -> buildSet { while (result.next()) add(result.getString("name")) } }
                if ("return_condition" !in rentalColumns) statement.execute("ALTER TABLE rental_requests ADD COLUMN return_condition TEXT")
                if ("return_photo_base64" !in rentalColumns) statement.execute("ALTER TABLE rental_requests ADD COLUMN return_photo_base64 TEXT")
                if ("return_prediction" !in rentalColumns) statement.execute("ALTER TABLE rental_requests ADD COLUMN return_prediction TEXT")
            }
        }
        seedUsers()
        seedEquipmentOrImportLegacyFile()
    }

    fun connection(): Connection = DriverManager.getConnection(jdbcUrl).also { it.createStatement().use { statement -> statement.execute("PRAGMA foreign_keys = ON") } }

    fun <T> transaction(block: (Connection) -> T): T = connection().use { connection ->
        connection.autoCommit = false
        try { block(connection).also { connection.commit() } }
        catch (cause: Exception) { connection.rollback(); throw cause }
    }

    private fun seedUsers() = connection().use { connection ->
        val seeds = listOf(
            AdminUser("renter-1", "Daniel Otieno", "RENTER", "ACTIVE"),
            AdminUser("renter-2", "Grace Wanjiru", "RENTER", "ACTIVE"),
            AdminUser("manager-1", "Oliver Mwangi", "MANAGER", "ACTIVE"),
            AdminUser("renter-3", "Brian K. M.", "RENTER", "SUSPENDED")
        )
        connection.prepareStatement("INSERT OR IGNORE INTO users(id, full_name, role, status) VALUES(?, ?, ?, ?)").use { statement ->
            seeds.forEach { user -> statement.setString(1, user.id); statement.setString(2, user.fullName); statement.setString(3, user.role); statement.setString(4, user.status); statement.addBatch() }
            statement.executeBatch()
        }
    }

    private fun seedEquipmentOrImportLegacyFile() {
        val count = connection().use { connection -> connection.createStatement().use { statement -> statement.executeQuery("SELECT COUNT(*) FROM equipment").use { it.next(); it.getInt(1) } } }
        if (count > 0) return
        val legacyFile = directory.resolve("equipment.json")
        val items = if (Files.exists(legacyFile)) {
            Json { ignoreUnknownKeys = true }.decodeFromString<List<Equipment>>(Files.readString(legacyFile))
        } else listOf(
            Equipment("EX-001", "CAT 320 Excavator", "Excavators", 18_000, "Nairobi", true),
            Equipment("EX-002", "JCB 3CX Backhoe", "Loaders", 12_500, "Kiambu", true),
            Equipment("GEN-003", "Generator 100KVA", "Generators", 8_000, "Nairobi", true),
            Equipment("TRK-004", "Tipper Truck", "Trucks", 15_000, "Nairobi", false)
        )
        transaction { connection ->
            connection.prepareStatement("INSERT OR IGNORE INTO equipment(id, name, category, daily_rate_kes, location, available, description, image_base64) VALUES(?, ?, ?, ?, ?, ?, ?, ?)").use { statement ->
                items.forEach { item -> statement.setString(1, item.id); statement.setString(2, item.name); statement.setString(3, item.category); statement.setLong(4, item.dailyRateKes); statement.setString(5, item.location); statement.setInt(6, item.available.toInt()); statement.setString(7, item.description); statement.setString(8, item.imageBase64); statement.addBatch() }
                statement.executeBatch()
            }
        }
    }
}

private fun java.sql.ResultSet.toEquipment() = Equipment(getString("id"), getString("name"), getString("category"), getLong("daily_rate_kes"), getString("location"), getInt("available") == 1, getString("description") ?: "", getString("image_base64"))
private fun java.sql.ResultSet.toRentalRequest() = RentalRequest(getString("id"), getString("equipment_id"), getString("equipment_name"), getString("renter_id"), getString("renter_name"), getString("status"), getString("start_date"), getString("end_date"), getInt("quantity"), getString("location"), getString("return_condition"), getString("return_photo_base64"), getString("return_prediction"))
private fun Boolean.toInt() = if (this) 1 else 0
