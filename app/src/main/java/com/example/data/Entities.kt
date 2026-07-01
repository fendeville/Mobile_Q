package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "branches")
data class Branch(
    @PrimaryKey val id: String,
    val name: String,
    val location: String,
    val code: String,
    val currentQueueCount: Int = 0,
    val avgWaitTime: Int = 15,
    val isPaused: Boolean = false
)

@Entity(
    tableName = "tickets",
    indices = [
        androidx.room.Index(value = ["branchId"]),
        androidx.room.Index(value = ["status"])
    ]
)
data class Ticket(
    @PrimaryKey val id: String,
    val branchId: String,
    val branchName: String,
    val serviceName: String,
    val number: String,
    val status: String, // "PENDING", "ACTIVE", "COMPLETED", "SKIPPED"
    val timestamp: Long,
    val position: Int
)

@Entity(tableName = "users")
data class User(
    @PrimaryKey val username: String,
    val passwordHash: String,
    val role: String, // "ADMIN", "STAFF", "CUSTOMER"
    val fullName: String,
    val branchId: String? = null
)

@Entity(tableName = "audit_logs")
data class AuditLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long,
    val action: String,
    val details: String
)
