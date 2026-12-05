package com.example.equipmentleasing.backend.models

import kotlinx.serialization.Serializable

@Serializable data class Equipment(val id: String, val name: String, val category: String, val dailyRateKes: Long, val location: String, val available: Boolean, val description: String = "", val imageBase64: String? = null)
@Serializable data class CreateEquipmentRequest(val name: String, val category: String, val dailyRateKes: Long, val location: String, val available: Boolean = true, val description: String = "", val imageBase64: String? = null)
@Serializable data class CreateRentalRequest(val equipmentId: String, val startDate: String, val endDate: String, val quantity: Int, val projectLocation: String, val phoneNumber: String)
@Serializable data class RentalRequest(val id: String, val equipmentId: String, val equipmentName: String, val renterId: String, val renterName: String, val status: String, val startDate: String, val endDate: String, val quantity: Int, val location: String, val returnCondition: String? = null, val returnPhotoBase64: String? = null, val returnPrediction: String? = null)
@Serializable data class UpdateRentalStatus(val status: String)
@Serializable data class SubmitRentalReturn(val condition: String, val photoBase64: String? = null, val returnPrediction: String? = null)
@Serializable data class AdminUser(val id: String, val fullName: String, val role: String, val status: String)
