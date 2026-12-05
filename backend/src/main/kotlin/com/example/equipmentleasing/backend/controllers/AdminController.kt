package com.example.equipmentleasing.backend.controllers

import com.example.equipmentleasing.backend.services.RentalService

class AdminController(private val rentals: RentalService) {
    fun users() = rentals.users()
}
