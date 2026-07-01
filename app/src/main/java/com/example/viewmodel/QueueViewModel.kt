package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class QueueViewModel(
    application: Application,
    private val repository: QueueRepository
) : AndroidViewModel(application) {

    // Roles: "WELCOME", "CUSTOMER", "STAFF", "ADMIN", "AUDITOR"
    private val _currentRole = MutableStateFlow("WELCOME")
    val currentRole: StateFlow<String> = _currentRole.asStateFlow()

    // Theme state - default to true (Dark Theme) for sleek, high-contrast UI
    private val _isDarkTheme = MutableStateFlow(true)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    fun toggleTheme() {
        _isDarkTheme.value = !_isDarkTheme.value
    }

    // Auto-Simulation Engine - keeps the queue system dynamically active
    private val _isAutoSimEnabled = MutableStateFlow(false)
    val isAutoSimEnabled: StateFlow<Boolean> = _isAutoSimEnabled.asStateFlow()

    fun toggleAutoSim() {
        val newValue = !_isAutoSimEnabled.value
        _isAutoSimEnabled.value = newValue
        if (newValue) {
            startAutoSimulation()
        }
    }

    private fun startAutoSimulation() {
        viewModelScope.launch {
            while (_isAutoSimEnabled.value) {
                kotlinx.coroutines.delay(8000) // update every 8 seconds
                if (!_isAutoSimEnabled.value) break

                val branchList = branches.value
                if (branchList.isNotEmpty()) {
                    val activeBranches = branchList.filter { !it.isPaused }
                    if (activeBranches.isNotEmpty()) {
                        val randomBranch = activeBranches.random()
                        val allTicks = tickets.value
                        val branchTicks = allTicks.filter { it.branchId == randomBranch.id }
                        val activeExists = branchTicks.any { it.status == "ACTIVE" }
                        val pendingTicks = branchTicks.filter { it.status == "PENDING" }

                        if (activeExists && pendingTicks.isNotEmpty()) {
                            callNextTicket(randomBranch.id)
                        } else if (pendingTicks.isNotEmpty()) {
                            callNextTicket(randomBranch.id)
                        } else {
                            createMockTickets(randomBranch.id, 1)
                        }
                    }
                }
            }
        }
    }

    // Login/User State
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    val allUsers: StateFlow<List<User>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active screen navigation/tab state (e.g., inside screens)
    private val _activeTab = MutableStateFlow("DASHBOARD")
    val activeTab: StateFlow<String> = _activeTab.asStateFlow()

    // Booking Wizard State
    private val _selectedBranch = MutableStateFlow<Branch?>(null)
    val selectedBranch: StateFlow<Branch?> = _selectedBranch.asStateFlow()

    private val _selectedService = MutableStateFlow<String?>(null)
    val selectedService: StateFlow<String?> = _selectedService.asStateFlow()

    private val _bookedTicketId = MutableStateFlow<String?>(null)
    val bookedTicketId: StateFlow<String?> = _bookedTicketId.asStateFlow()

    // Staff State
    private val _staffBranchId = MutableStateFlow("1") // Default to Afriland First Bank
    val staffBranchId: StateFlow<String> = _staffBranchId.asStateFlow()

    // Reactive streams from database
    val branches: StateFlow<List<Branch>> = repository.allBranches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tickets: StateFlow<List<Ticket>> = repository.allTickets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLog>> = repository.allAuditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Currently active ticket booked by the customer (if any)
    val myActiveTicket: StateFlow<Ticket?> = combine(tickets, bookedTicketId) { ticketList, activeId ->
        if (activeId == null) {
            // Find any pending or active ticket booked in this session
            ticketList.firstOrNull { it.status == "PENDING" || it.status == "ACTIVE" }
        } else {
            ticketList.firstOrNull { it.id == activeId }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        // Pre-populate branches if empty or missing new ones
        viewModelScope.launch {
            repository.allBranches.first().let { currentList ->
                if (currentList.size < 6) {
                    val defaultBranches = listOf(
                        Branch("1", "Afriland First Bank", "Commercial Avenue, Kumba", "AFB", 0, 12, false),
                        Branch("2", "EcoBank", "Kumba Town, Kumba", "ECO", 0, 18, false),
                        Branch("3", "UBA", "Fiango Branch, Kumba", "UBA", 0, 15, false),
                        Branch("4", "CAMWATER Kumba", "Kumba Town, Kumba", "CAM", 0, 25, false),
                        Branch("5", "ENEO Cameroon", "Commercial Avenue, Kumba", "ENE", 0, 30, false),
                        Branch("6", "Kumba District Hospital", "Fiango, Kumba", "KDH", 0, 10, false)
                    )
                    repository.insertBranches(defaultBranches)
                }
            }

            // Pre-populate default users
            repository.allUsers.first().let { users ->
                if (users.isEmpty()) {
                    val defaultUsers = listOf(
                        User("admin", "admin", "ADMIN", "System Administrator"),
                        User("afriland_staff", "staff", "STAFF", "Afriland Cashier", "1"),
                        User("camwater_staff", "staff", "STAFF", "CAMWATER Teller", "4"),
                        User("hospital_staff", "staff", "STAFF", "Hospital Triage", "6"),
                        User("customer", "customer", "CUSTOMER", "Kumba Resident")
                    )
                    repository.insertUsers(defaultUsers)
                }
            }
        }
    }

    fun setRole(role: String) {
        _currentRole.value = role
        // Also update tab default when role changes
        _activeTab.value = if (role == "STAFF") "STAFF_QUEUE" else if (role == "AUDITOR") "AUDITOR_LOGS" else "DASHBOARD"
    }

    fun setTab(tab: String) {
        _activeTab.value = tab
    }

    fun selectBranch(branch: Branch?) {
        _selectedBranch.value = branch
    }

    fun selectService(service: String?) {
        _selectedService.value = service
    }

    fun setStaffBranch(branchId: String) {
        _staffBranchId.value = branchId
    }

    // Step-by-step interactive booking wizard
    fun bookTicket() {
        val branch = _selectedBranch.value ?: return
        val service = _selectedService.value ?: return

        viewModelScope.launch {
            val allTicks = tickets.value
            val branchTicks = allTicks.filter { it.branchId == branch.id }
            val serialNum = branchTicks.size + 101
            val ticketNumber = "KUM-${branch.code}-$serialNum"

            // Count how many are currently pending in this branch
            val pendingCount = branchTicks.count { it.status == "PENDING" }
            val initialPosition = pendingCount + 1

            val ticketId = UUID.randomUUID().toString()
            val newTicket = Ticket(
                id = ticketId,
                branchId = branch.id,
                branchName = branch.name,
                serviceName = service,
                number = ticketNumber,
                status = "PENDING",
                timestamp = System.currentTimeMillis(),
                position = initialPosition
            )

            repository.insertTicket(newTicket)
            _bookedTicketId.value = ticketId

            // Update branch queue count
            val updatedBranch = branch.copy(currentQueueCount = pendingCount + 1)
            repository.updateBranch(updatedBranch)
        }
    }

    // Call next ticket for a specific branch (triggered by Staff or Simulators)
    fun callNextTicket(branchId: String) {
        viewModelScope.launch {
            val allTicks = tickets.value
            val branchTicks = allTicks.filter { it.branchId == branchId }

            // 1. Resolve current active ticket (if any) to COMPLETED
            val activeTicket = branchTicks.firstOrNull { it.status == "ACTIVE" }
            if (activeTicket != null) {
                repository.updateTicket(activeTicket.copy(status = "COMPLETED", position = 0))
                repository.insertAuditLog(
                    AuditLog(
                        timestamp = System.currentTimeMillis(),
                        action = "TICKET_COMPLETED",
                        details = "Ticket ${activeTicket.number} was completed at ${activeTicket.branchName}."
                    )
                )
            }

            // 2. Find first pending ticket to call/make active
            val pendingTicks = branchTicks.filter { it.status == "PENDING" }.sortedBy { it.timestamp }
            if (pendingTicks.isNotEmpty()) {
                val nextTicket = pendingTicks.first()
                repository.updateTicket(nextTicket.copy(status = "ACTIVE", position = 0))
                repository.insertAuditLog(
                    AuditLog(
                        timestamp = System.currentTimeMillis(),
                        action = "STAFF_CALLED",
                        details = "Staff called ticket ${nextTicket.number} (${nextTicket.serviceName}) to counter."
                    )
                )

                // 3. Shift everyone else up
                val remainingPending = pendingTicks.drop(1)
                remainingPending.forEachIndexed { index, ticket ->
                    repository.updateTicket(ticket.copy(position = index + 1))
                }

                // Update branch queue count
                val branch = branches.value.firstOrNull { it.id == branchId }
                if (branch != null) {
                    repository.updateBranch(branch.copy(currentQueueCount = remainingPending.size))
                }
            } else {
                // No more pending tickets
                val branch = branches.value.firstOrNull { it.id == branchId }
                if (branch != null) {
                    repository.updateBranch(branch.copy(currentQueueCount = 0))
                }
            }
        }
    }

    // Customer can trigger a manual step simulator to bypass time / accelerate simulation
    fun simulateQueueProgress() {
        val active = myActiveTicket.value ?: return
        viewModelScope.launch {
            // Simply call next ticket for the branch of this ticket
            callNextTicket(active.branchId)
        }
    }

    // Staff skip a ticket
    fun skipTicket(ticket: Ticket) {
        viewModelScope.launch {
            repository.updateTicket(ticket.copy(status = "SKIPPED", position = 0))
            repository.insertAuditLog(
                AuditLog(
                    timestamp = System.currentTimeMillis(),
                    action = "TICKET_SKIPPED",
                    details = "Ticket ${ticket.number} was skipped (no-show) at ${ticket.branchName}."
                )
            )

            // Shift positions of remaining pending tickets for this branch
            val allTicks = tickets.value
            val branchTicks = allTicks.filter { it.branchId == ticket.branchId && it.status == "PENDING" }.sortedBy { it.timestamp }
            branchTicks.forEachIndexed { index, t ->
                repository.updateTicket(t.copy(position = index + 1))
            }

            val branch = branches.value.firstOrNull { it.id == ticket.branchId }
            if (branch != null) {
                repository.updateBranch(branch.copy(currentQueueCount = branchTicks.size))
            }
        }
    }

    fun resetWizard() {
        _selectedBranch.value = null
        _selectedService.value = null
        _bookedTicketId.value = null
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllTickets()
            resetWizard()
            // Reset branch counts with all 6 organizations
            val defaultBranches = listOf(
                Branch("1", "Afriland First Bank", "Commercial Avenue, Kumba", "AFB", 0, 12, false),
                Branch("2", "EcoBank", "Kumba Town, Kumba", "ECO", 0, 18, false),
                Branch("3", "UBA", "Fiango Branch, Kumba", "UBA", 0, 15, false),
                Branch("4", "CAMWATER Kumba", "Kumba Town, Kumba", "CAM", 0, 25, false),
                Branch("5", "ENEO Cameroon", "Commercial Avenue, Kumba", "ENE", 0, 30, false),
                Branch("6", "Kumba District Hospital", "Fiango, Kumba", "KDH", 0, 10, false)
            )
            repository.insertBranches(defaultBranches)
        }
    }

    fun login(username: String, passwordHash: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val user = repository.getUserByUsername(username)
            if (user != null && user.passwordHash == passwordHash) {
                _currentUser.value = user
                _currentRole.value = user.role
                if (user.role == "STAFF" && user.branchId != null) {
                    _staffBranchId.value = user.branchId
                }
                _activeTab.value = when (user.role) {
                    "ADMIN" -> "ADMIN_DASHBOARD"
                    "STAFF" -> "STAFF_QUEUE"
                    "AUDITOR" -> "AUDITOR_LOGS"
                    else -> "DASHBOARD"
                }
                repository.insertAuditLog(
                    AuditLog(
                        timestamp = System.currentTimeMillis(),
                        action = "USER_LOGIN",
                        details = "User '${user.fullName}' (${user.role}) logged in successfully."
                    )
                )
                onResult(true, "Welcome, ${user.fullName}!")
            } else {
                onResult(false, "Invalid username or password.")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            val user = _currentUser.value
            if (user != null) {
                repository.insertAuditLog(
                    AuditLog(
                        timestamp = System.currentTimeMillis(),
                        action = "USER_LOGOUT",
                        details = "User '${user.fullName}' logged out."
                    )
                )
            }
            _currentUser.value = null
            _currentRole.value = "WELCOME"
            resetWizard()
        }
    }

    fun togglePauseBranch(branchId: String) {
        viewModelScope.launch {
            val branch = branches.value.firstOrNull { it.id == branchId } ?: return@launch
            val newPauseState = !branch.isPaused
            repository.updateBranch(branch.copy(isPaused = newPauseState))
            repository.insertAuditLog(
                AuditLog(
                    timestamp = System.currentTimeMillis(),
                    action = if (newPauseState) "BRANCH_PAUSED" else "BRANCH_RESUMED",
                    details = "Queue system for '${branch.name}' was ${if (newPauseState) "PAUSED" else "RESUMED"}."
                )
            )
        }
    }

    fun recallPreviousTicket(branchId: String) {
        viewModelScope.launch {
            val allTicks = tickets.value
            val branchTicks = allTicks.filter { it.branchId == branchId }
            
            // Revert active ticket to pending if it exists
            val activeTicket = branchTicks.firstOrNull { it.status == "ACTIVE" }
            if (activeTicket != null) {
                repository.updateTicket(activeTicket.copy(status = "PENDING", position = 1))
            }
            
            // Shift existing pending tickets down in queue
            val pendingTicks = branchTicks.filter { it.status == "PENDING" && it.id != activeTicket?.id }
            pendingTicks.forEach { ticket ->
                repository.updateTicket(ticket.copy(position = ticket.position + 1))
            }
            
            // Find most recently closed (COMPLETED or SKIPPED) ticket to make ACTIVE
            val closedTicks = branchTicks.filter { it.status == "COMPLETED" || it.status == "SKIPPED" }
                .sortedByDescending { it.timestamp }
                
            if (closedTicks.isNotEmpty()) {
                val lastTicket = closedTicks.first()
                repository.updateTicket(lastTicket.copy(status = "ACTIVE", position = 0))
                
                repository.insertAuditLog(
                    AuditLog(
                        timestamp = System.currentTimeMillis(),
                        action = "RECALL_PREVIOUS",
                        details = "Recalled previous ticket ${lastTicket.number} back to active state."
                    )
                )
                
                // Update branch queue count
                val branch = branches.value.firstOrNull { it.id == branchId }
                if (branch != null) {
                    repository.updateBranch(branch.copy(currentQueueCount = pendingTicks.size + 1))
                }
            }
        }
    }

    fun addBranch(name: String, location: String, code: String, avgWaitTime: Int) {
        viewModelScope.launch {
            val newId = UUID.randomUUID().toString()
            val newBranch = Branch(
                id = newId,
                name = name,
                location = location,
                code = code,
                currentQueueCount = 0,
                avgWaitTime = avgWaitTime,
                isPaused = false
            )
            repository.insertBranch(newBranch)
        }
    }

    fun deleteBranch(id: String) {
        viewModelScope.launch {
            repository.deleteBranchById(id)
        }
    }

    fun createMockTickets(branchId: String, count: Int) {
        viewModelScope.launch {
            val branch = branches.value.firstOrNull { it.id == branchId } ?: return@launch
            val currentTickets = tickets.value.filter { it.branchId == branchId && it.status == "PENDING" }
            val startingNum = tickets.value.filter { it.branchId == branchId }.size + 101
            
            val services = when (branch.code) {
                "CAM" -> listOf("Pay Water Bill", "New Connection Request")
                "ENE" -> listOf("Pay Electric Bill", "Prepaid Meter Purchase")
                "KDH" -> listOf("General Consultation", "Pharmacy Refill")
                else -> listOf("Teller Cash & Deposits", "New Account Opening")
            }
            
            for (i in 0 until count) {
                val service = services.random()
                val ticketNum = "KUM-${branch.code}-${startingNum + i}"
                val ticketId = UUID.randomUUID().toString()
                
                val newTicket = Ticket(
                    id = ticketId,
                    branchId = branchId,
                    branchName = branch.name,
                    serviceName = service,
                    number = ticketNum,
                    status = "PENDING",
                    timestamp = System.currentTimeMillis() + i * 1000,
                    position = currentTickets.size + i + 1
                )
                repository.insertTicket(newTicket)
            }
            
            val updatedBranch = branch.copy(currentQueueCount = currentTickets.size + count)
            repository.updateBranch(updatedBranch)
        }
    }

    fun clearSystemLogs() {
        viewModelScope.launch {
            repository.clearAuditLogs()
        }
    }
}

class QueueViewModelFactory(
    private val application: Application,
    private val repository: QueueRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(QueueViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return QueueViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
