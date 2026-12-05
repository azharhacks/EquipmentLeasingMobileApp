package com.example.equipmentleasing.common.api

import kotlinx.serialization.Serializable

interface EquipmentApi {
    suspend fun listEquipment(category: String? = null, location: String? = null): List<EquipmentDto>
    suspend fun createEquipment(request: CreateEquipmentRequestDto, role: String): EquipmentDto
    suspend fun createRentalRequest(request: CreateRentalRequestDto, role: String, userId: String): RentalRequestDto
    suspend fun myRentals(role: String, userId: String): List<RentalRequestDto>
    suspend fun submitRentalReturn(id: String, condition: String, photoBase64: String?, returnPrediction: String?, role: String, userId: String): RentalRequestDto
    suspend fun managerRequests(role: String): List<RentalRequestDto>
    suspend fun updateRentalStatus(id: String, status: String, role: String): RentalRequestDto
    suspend fun adminUsers(role: String): List<AdminUserDto>
}

@Serializable data class EquipmentDto(val id: String, val name: String, val category: String, val dailyRateKes: Long, val location: String, val available: Boolean, val description: String = "", val imageBase64: String? = null)
@Serializable data class CreateEquipmentRequestDto(val name: String, val category: String, val dailyRateKes: Long, val location: String, val available: Boolean = true, val description: String = "", val imageBase64: String? = null)
@Serializable data class CreateRentalRequestDto(val equipmentId: String, val startDate: String, val endDate: String, val quantity: Int, val projectLocation: String, val phoneNumber: String)
@Serializable data class RentalRequestDto(val id: String, val equipmentId: String, val equipmentName: String, val renterId: String, val renterName: String, val status: String, val startDate: String, val endDate: String, val quantity: Int, val location: String, val returnCondition: String? = null, val returnPhotoBase64: String? = null, val returnPrediction: String? = null)
@Serializable data class UpdateRentalStatusDto(val status: String)
@Serializable data class SubmitRentalReturnDto(val condition: String, val photoBase64: String? = null, val returnPrediction: String? = null)
@Serializable data class AdminUserDto(val id: String, val fullName: String, val role: String, val status: String)
