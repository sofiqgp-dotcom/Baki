package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AuditLogEntity
import com.example.data.local.CustomerSummaryRow
import com.example.data.local.DueBookDatabase
import com.example.data.local.EntryType
import com.example.data.local.LedgerEntryEntity
import com.example.data.local.LedgerEntryWithCustomer
import com.example.data.local.MonthlyCustomerBreakdownRow
import com.example.data.local.MonthlySummaryRow
import com.example.data.local.StaffProfileEntity
import com.example.data.repository.LedgerRepository
import com.example.data.security.SecurityPreferences
import com.example.data.security.SecurityState
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class CustomerFilter {
  ALL,
  HAS_DUE,
  SETTLED,
}

data class LedgerOverviewTotals(
  val totalDueGivenTk: Double = 0.0,
  val totalPaidTk: Double = 0.0,
  val totalOutstandingTk: Double = 0.0,
  val totalCustomers: Int = 0,
  val dueCustomerCount: Int = 0,
  val settledCustomerCount: Int = 0,
)

@OptIn(ExperimentalCoroutinesApi::class)
class DueBookViewModel(application: Application) : AndroidViewModel(application) {
  private val database = DueBookDatabase.getInstance(application)
  private val repository = LedgerRepository(database)
  private val securityPrefs = SecurityPreferences(application)

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery

  private val _customerFilter = MutableStateFlow(CustomerFilter.ALL)
  val customerFilter: StateFlow<CustomerFilter> = _customerFilter

  private val _selectedMonthKey = MutableStateFlow(Formatters.currentMonthKey())
  val selectedMonthKey: StateFlow<String> = _selectedMonthKey

  private val _selectedCustomerId = MutableStateFlow<String?>(null)
  val selectedCustomerId: StateFlow<String?> = _selectedCustomerId

  private val _isAppLocked = MutableStateFlow(false)
  val isAppLocked: StateFlow<Boolean> = _isAppLocked

  private val _pinGateReady = MutableStateFlow(false)
  val pinGateReady: StateFlow<Boolean> = _pinGateReady

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage

  val securityState: StateFlow<SecurityState> =
    securityPrefs.securityState.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = SecurityState(),
    )

  val allCustomers: StateFlow<List<CustomerSummaryRow>> =
    repository.customerSummaries.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val filteredCustomers: StateFlow<List<CustomerSummaryRow>> =
    combine(allCustomers, _searchQuery, _customerFilter) { list, query, filter ->
        val trimmed = query.trim().lowercase()
        list.filter { customer ->
          val matchesSearch =
            trimmed.isEmpty() ||
              customer.customerId.contains(trimmed) ||
              customer.name.lowercase().contains(trimmed)
          val matchesFilter =
            when (filter) {
              CustomerFilter.ALL -> true
              CustomerFilter.HAS_DUE -> customer.balanceDueTk > 0.009
              CustomerFilter.SETTLED -> customer.balanceDueTk <= 0.009
            }
          matchesSearch && matchesFilter
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  val overviewTotals: StateFlow<LedgerOverviewTotals> =
    allCustomers
      .map { list ->
        val totalDueGiven = list.sumOf { it.totalDueTk }
        val totalPaid = list.sumOf { it.totalPaidTk }
        val outstanding = list.sumOf { it.balanceDueTk.coerceAtLeast(0.0) }
        val withDue = list.count { it.balanceDueTk > 0.009 }
        val settled = list.count { it.balanceDueTk <= 0.009 }
        LedgerOverviewTotals(
          totalDueGivenTk = totalDueGiven,
          totalPaidTk = totalPaid,
          totalOutstandingTk = outstanding,
          totalCustomers = list.size,
          dueCustomerCount = withDue,
          settledCustomerCount = settled,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LedgerOverviewTotals(),
      )

  val selectedCustomerSummary: StateFlow<CustomerSummaryRow?> =
    combine(allCustomers, _selectedCustomerId) { list, id ->
        if (id == null) null else list.firstOrNull { it.customerId == id }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null,
      )

  val selectedCustomerEntries: StateFlow<List<LedgerEntryEntity>> =
    _selectedCustomerId
      .flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeCustomerEntries(id)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  val monthlySummaries: StateFlow<List<MonthlySummaryRow>> =
    repository.monthlySummaries.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val selectedMonthEntries: StateFlow<List<LedgerEntryWithCustomer>> =
    _selectedMonthKey
      .flatMapLatest { monthKey -> repository.observeEntriesForMonth(monthKey) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  val selectedMonthBreakdown: StateFlow<List<MonthlyCustomerBreakdownRow>> =
    _selectedMonthKey
      .flatMapLatest { monthKey -> repository.observeMonthlyCustomerBreakdown(monthKey) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  val auditLogs: StateFlow<List<AuditLogEntity>> =
    repository.auditLogs.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val staffProfiles: StateFlow<List<StaffProfileEntity>> =
    repository.staffProfiles.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val activeOperatorName: StateFlow<String> =
    staffProfiles
      .map { list -> list.firstOrNull { it.isActive }?.name ?: list.firstOrNull()?.name ?: "Owner" }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "Owner",
      )

  init {
    viewModelScope.launch {
      repository.ensureDefaultOperatorProfile()
      val sec = securityPrefs.securityState.first()
      _isAppLocked.value = sec.isPinEnabled && sec.lockOnLaunch
      _pinGateReady.value = true
    }
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun updateCustomerFilter(filter: CustomerFilter) {
    _customerFilter.value = filter
  }

  fun selectMonthKey(monthKey: String) {
    _selectedMonthKey.value = monthKey
  }

  fun shiftSelectedMonth(delta: Int) {
    _selectedMonthKey.value = Formatters.shiftMonthKey(_selectedMonthKey.value, delta)
  }

  fun openCustomerDetail(customerId: String) {
    _selectedCustomerId.value = customerId
  }

  fun closeCustomerDetail() {
    _selectedCustomerId.value = null
  }

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  fun postMessage(message: String) {
    _snackbarMessage.value = message
  }

  fun addCustomerWithInitialDue(
    customerId: String,
    name: String,
    amountText: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
  ) {
    val parsedAmount = amountText.toDoubleOrNull()
    if (parsedAmount == null || parsedAmount <= 0.0) {
      onError("Enter a valid due amount in Tk.")
      return
    }
    viewModelScope.launch {
      val result =
        repository.addCustomerWithInitialDue(
          customerId = customerId,
          rawName = name,
          initialDueTk = parsedAmount,
          operatorName = activeOperatorName.value,
        )
      result
        .onSuccess {
          _snackbarMessage.value = "Added $name (#$customerId) • ${Formatters.formatTk(parsedAmount)}"
          onSuccess()
        }
        .onFailure { err -> onError(err.message ?: "Could not add customer.") }
    }
  }

  fun recordEntry(
    customerId: String,
    type: EntryType,
    amountText: String,
    note: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
  ) {
    val parsedAmount = amountText.toDoubleOrNull()
    if (parsedAmount == null || parsedAmount <= 0.0) {
      onError("Enter a valid amount in Tk.")
      return
    }
    viewModelScope.launch {
      repository
        .recordEntry(
          customerId = customerId,
          type = type,
          amountTk = parsedAmount,
          note = note,
          operatorName = activeOperatorName.value,
        )
        .onSuccess {
          val label = if (type == EntryType.PAID) "Payment recorded" else "Due added"
          _snackbarMessage.value = "$label: ${Formatters.formatTk(parsedAmount)}"
          onSuccess()
        }
        .onFailure { err -> onError(err.message ?: "Failed to save entry.") }
    }
  }

  fun updateEntry(
    entryId: Long,
    newAmountText: String,
    newNote: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
  ) {
    val parsedAmount = newAmountText.toDoubleOrNull()
    if (parsedAmount == null || parsedAmount <= 0.0) {
      onError("Enter a valid amount in Tk.")
      return
    }
    viewModelScope.launch {
      repository
        .updateEntry(
          entryId = entryId,
          newAmountTk = parsedAmount,
          newNote = newNote,
          operatorName = activeOperatorName.value,
        )
        .onSuccess {
          _snackbarMessage.value = "Entry updated to ${Formatters.formatTk(parsedAmount)}"
          onSuccess()
        }
        .onFailure { err -> onError(err.message ?: "Failed to update entry.") }
    }
  }

  fun deleteEntry(entryId: Long) {
    viewModelScope.launch {
      repository
        .deleteEntry(entryId = entryId, operatorName = activeOperatorName.value)
        .onSuccess { _snackbarMessage.value = "Entry removed and logged in audit history." }
        .onFailure { _snackbarMessage.value = it.message ?: "Could not delete entry." }
    }
  }

  fun deleteCustomer(customerId: String, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      repository
        .deleteCustomer(customerId = customerId, operatorName = activeOperatorName.value)
        .onSuccess {
          if (_selectedCustomerId.value == customerId) {
            _selectedCustomerId.value = null
          }
          _snackbarMessage.value = "Customer #$customerId deleted."
          onDone()
        }
        .onFailure { _snackbarMessage.value = it.message ?: "Could not delete customer." }
    }
  }

  fun addStaffProfile(name: String, role: String) {
    viewModelScope.launch {
      repository
        .addStaffProfile(name, role)
        .onSuccess { _snackbarMessage.value = "Switched active operator to ${name.trim()}." }
        .onFailure { _snackbarMessage.value = it.message ?: "Could not add operator." }
    }
  }

  fun selectStaffProfile(profileId: Long) {
    viewModelScope.launch { repository.selectActiveStaffProfile(profileId) }
  }

  fun deleteStaffProfile(profileId: Long) {
    viewModelScope.launch {
      repository.deleteStaffProfile(profileId).onFailure {
        _snackbarMessage.value = it.message ?: "Cannot remove operator."
      }
    }
  }

  fun unlockWithPin(pin: String, onResult: (Boolean) -> Unit) {
    viewModelScope.launch {
      val ok = securityPrefs.verifyPin(pin)
      if (ok) {
        _isAppLocked.value = false
      }
      onResult(ok)
    }
  }

  fun lockNow() {
    if (securityState.value.isPinEnabled) {
      _isAppLocked.value = true
    }
  }

  fun enablePin(pin: String, onDone: () -> Unit) {
    viewModelScope.launch {
      securityPrefs.enablePin(pin)
      _snackbarMessage.value = "4-digit PIN lock enabled."
      onDone()
    }
  }

  fun changePin(currentPin: String, newPin: String, onResult: (Boolean, String?) -> Unit) {
    viewModelScope.launch {
      if (!securityPrefs.verifyPin(currentPin)) {
        onResult(false, "Current PIN is incorrect.")
        return@launch
      }
      securityPrefs.enablePin(newPin)
      _snackbarMessage.value = "PIN updated successfully."
      onResult(true, null)
    }
  }

  fun disablePin(currentPin: String, onResult: (Boolean, String?) -> Unit) {
    viewModelScope.launch {
      val ok = securityPrefs.disablePin(currentPin)
      if (ok) {
        _isAppLocked.value = false
        _snackbarMessage.value = "PIN lock disabled."
        onResult(true, null)
      } else {
        onResult(false, "Incorrect PIN.")
      }
    }
  }

  fun setLockOnLaunch(enabled: Boolean) {
    viewModelScope.launch { securityPrefs.setLockOnLaunch(enabled) }
  }

  fun exportJsonBackup(uri: Uri) {
    viewModelScope.launch {
      runCatching {
          val json = repository.exportBackupJson(activeOperatorName.value)
          withContext(Dispatchers.IO) {
            getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
              out.write(json.toByteArray(Charsets.UTF_8))
            } ?: throw IllegalStateException("Unable to open destination file.")
          }
          securityPrefs.recordBackupTimestamp()
        }
        .onSuccess { _snackbarMessage.value = "Full JSON backup saved successfully." }
        .onFailure { _snackbarMessage.value = it.message ?: "Backup export failed." }
    }
  }

  fun exportCsvReport(uri: Uri) {
    viewModelScope.launch {
      runCatching {
          val csv = repository.exportLedgerCsv()
          withContext(Dispatchers.IO) {
            getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
              out.write(csv.toByteArray(Charsets.UTF_8))
            } ?: throw IllegalStateException("Unable to open destination file.")
          }
        }
        .onSuccess { _snackbarMessage.value = "CSV ledger report exported." }
        .onFailure { _snackbarMessage.value = it.message ?: "CSV export failed." }
    }
  }

  fun restoreJsonBackup(uri: Uri) {
    viewModelScope.launch {
      runCatching {
          val json =
            withContext(Dispatchers.IO) {
              getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
              } ?: throw IllegalStateException("Unable to read selected backup file.")
            }
          repository.restoreBackupJson(json, activeOperatorName.value).getOrThrow()
        }
        .onSuccess { count ->
          _snackbarMessage.value = "Restored $count customers from backup."
        }
        .onFailure { _snackbarMessage.value = it.message ?: "Restore failed." }
    }
  }
}
