package com.example.data

import kotlinx.coroutines.flow.Flow

class QueueRepository(private val queueDao: QueueDao) {

    val allBranches: Flow<List<Branch>> = queueDao.getAllBranches()
    val allTickets: Flow<List<Ticket>> = queueDao.getAllTickets()
    val allAuditLogs: Flow<List<AuditLog>> = queueDao.getAllAuditLogs()
    val allUsers: Flow<List<User>> = queueDao.getAllUsers()

    suspend fun insertBranches(branches: List<Branch>) {
        queueDao.insertBranches(branches)
    }

    suspend fun insertBranch(branch: Branch) {
        queueDao.insertBranch(branch)
        val log = AuditLog(
            timestamp = System.currentTimeMillis(),
            action = "BRANCH_CREATED",
            details = "New organization branch '${branch.name}' (${branch.code}) created at ${branch.location}."
        )
        queueDao.insertAuditLog(log)
    }

    suspend fun deleteBranchById(id: String) {
        queueDao.deleteBranchById(id)
        val log = AuditLog(
            timestamp = System.currentTimeMillis(),
            action = "BRANCH_DELETED",
            details = "Organization branch ID $id deleted from the system."
        )
        queueDao.insertAuditLog(log)
    }

    suspend fun insertTicket(ticket: Ticket) {
        queueDao.insertTicket(ticket)
        val log = AuditLog(
            timestamp = System.currentTimeMillis(),
            action = "TICKET_BOOKED",
            details = "Ticket ${ticket.number} booked for ${ticket.serviceName} at ${ticket.branchName}."
        )
        queueDao.insertAuditLog(log)
    }

    suspend fun updateTicket(ticket: Ticket) {
        queueDao.updateTicket(ticket)
    }

    suspend fun clearAllTickets() {
        queueDao.clearAllTickets()
        val log = AuditLog(
            timestamp = System.currentTimeMillis(),
            action = "SYSTEM_RESET",
            details = "All active queue tickets have been cleared from the system."
        )
        queueDao.insertAuditLog(log)
    }

    suspend fun clearAuditLogs() {
        queueDao.clearAuditLogs()
        val log = AuditLog(
            timestamp = System.currentTimeMillis(),
            action = "LOGS_CLEARED",
            details = "System administrator cleared all audit logs."
        )
        queueDao.insertAuditLog(log)
    }

    suspend fun insertAuditLog(log: AuditLog) {
        queueDao.insertAuditLog(log)
    }

    suspend fun updateBranch(branch: Branch) {
        queueDao.updateBranch(branch)
    }

    fun getPendingTicketsForBranch(branchId: String): Flow<List<Ticket>> {
        return queueDao.getPendingTicketsForBranch(branchId)
    }

    suspend fun getUserByUsername(username: String): User? {
        return queueDao.getUserByUsername(username)
    }

    suspend fun insertUser(user: User) {
        queueDao.insertUser(user)
    }

    suspend fun insertUsers(users: List<User>) {
        queueDao.insertUsers(users)
    }

    suspend fun deleteUser(username: String) {
        queueDao.deleteUser(username)
    }
}
