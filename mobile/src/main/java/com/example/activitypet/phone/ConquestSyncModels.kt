package com.example.activitypet.phone

/**
 * Step 41 foundation for online free-polygon conquest.
 *
 * This file intentionally has no Firebase/Supabase dependency yet, because the app can compile
 * and run without backend credentials. When a backend is selected, map these DTOs to Firestore,
 * Supabase Postgres rows, or a custom REST/WebSocket service.
 */
data class ConquestClaimDto(
    val id: String,
    val cityId: String,
    val ownerUserId: String,
    val ownerName: String,
    val polygon: List<ConquestLatLngDto>,
    val areaMeters2: Double,
    val distanceMeters: Double,
    val steps: Int,
    val fusedScore: Int,
    val power: Int,
    val status: String,
    val revision: Int,
    val capturedAtMs: Long,
)

data class ConquestLatLngDto(
    val lat: Double,
    val lng: Double,
)

data class ConquestPlayerPresenceDto(
    val userId: String,
    val cityId: String,
    val name: String,
    val lat: Double?,
    val lng: Double?,
    val power: Int,
    val online: Boolean,
    val updatedAtMs: Long,
)

interface ConquestSyncGateway {
    suspend fun submitClaim(claim: ConquestClaimDto): Result<String>
    suspend fun updatePresence(presence: ConquestPlayerPresenceDto): Result<Unit>
    suspend fun fetchCityClaims(cityId: String): Result<List<ConquestClaimDto>>
}

class LocalConquestSyncGateway : ConquestSyncGateway {
    private val claims = mutableListOf<ConquestClaimDto>()

    override suspend fun submitClaim(claim: ConquestClaimDto): Result<String> {
        claims.removeAll { it.id == claim.id }
        claims += claim
        return Result.success("local-${claim.id}")
    }

    override suspend fun updatePresence(presence: ConquestPlayerPresenceDto): Result<Unit> {
        return Result.success(Unit)
    }

    override suspend fun fetchCityClaims(cityId: String): Result<List<ConquestClaimDto>> {
        return Result.success(claims.filter { it.cityId == cityId })
    }
}
