package com.example.equipmentleasing.backend.controllers

import com.example.equipmentleasing.backend.models.CreateRentalRequest
import com.example.equipmentleasing.backend.services.RentalService

class RentalController(private val rentals: RentalService) {
    fun listEquipment(category: String?, location: String?) = rentals.listEquipment(category, location)
    fun createRequest(renterId: String, request: CreateRentalRequest) = rentals.createRequest(renterId, request)
    fun myRentals(renterId: String) = rentals.rentalsFor(renterId)
    fun submitReturn(renterId: String, id: String, condition: String, photoBase64: String?, returnPrediction: String?) = rentals.submitReturn(renterId, id, condition, photoBase64, returnPrediction)
}
