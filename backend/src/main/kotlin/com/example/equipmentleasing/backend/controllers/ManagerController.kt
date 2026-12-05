package com.example.equipmentleasing.backend.controllers

import com.example.equipmentleasing.backend.models.UpdateRentalStatus
import com.example.equipmentleasing.backend.models.CreateEquipmentRequest
import com.example.equipmentleasing.backend.services.RentalService

class ManagerController(private val rentals: RentalService) {
    fun createEquipment(request: CreateEquipmentRequest) = rentals.addEquipment(request)
    fun requests() = rentals.allRequests()
    fun updateStatus(id: String, update: UpdateRentalStatus) = rentals.updateStatus(id, update.status)
}
