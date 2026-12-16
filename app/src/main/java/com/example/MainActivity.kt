package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.CustomerSummaryRow
import com.example.data.local.EntryType
import com.example.data.local.LedgerEntryEntity
import com.example.ui.DueBookViewModel
import com.example.ui.components.AddCustomerSheet
import com.example.ui.components.CustomerDetailSheet
import com.example.ui.components.EditEntryDialog
import com.example.ui.components.OperatorSwitcherDialog
import com.example.ui.components.PinLockScreen
import com.example.ui.components.RecordEntryDialog
import com.example.ui.screens.AuditLogScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.MonthlyReportScreen
import com.example.ui.screens.SecurityBackupScreen
import com.example.ui.theme.DueBookTheme
import com.example.util.Formatters

const val ROUTE_LEDGER = "ledger"
const val ROUTE_MONTHLY = "monthly"
const val ROUTE_AUDIT = "audit"
const val ROUTE_SECURITY = "security"

private data class NavTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val dueBookTabs =
  listOf(
    NavTab(
      route = ROUTE_LEDGER,
      label = "Ledger",
      selectedIcon = Icons.Filled.AccountBalanceWallet,
      unselectedIcon = Icons.Outlined.AccountBalanceWallet,
    ),
    NavTab(
      route = ROUTE_MONTHLY,
      label = "Monthly",
      selectedIcon = Icons.Filled.CalendarMonth,
      unselectedIcon = Icons.Outlined.CalendarMonth,
    ),
    NavTab(
      route = ROUTE_AUDIT,
      label = "Audit",
      selectedIcon = Icons.Filled.History,
      unselectedIcon = Icons.Outlined.History,
    ),
    NavTab(
      route = ROUTE_SECURITY,
      label = "Security",
      selectedIcon = Icons.Filled.Security,
      unselectedIcon = Icons.Outlined.Security,
    ),
  )

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent { DueBookTheme { DueBookApp() } }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueBookApp(viewModel: DueBookViewModel = viewModel()) {
  val pinGateReady by viewModel.pinGateReady.collectAsStateWithLifecycle()
  val isAppLocked by viewModel.isAppLocked.collectAsStateWithLifecycle()
  val securityState by viewModel.securityState.collectAsStateWithLifecycle()
  val totals by viewModel.overviewTotals.collectAsStateWithLifecycle()
  val allCustomers by viewModel.allCustomers.collectAsStateWithLifecycle()
  val filteredCustomers by viewModel.filteredCustomers.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val customerFilter by viewModel.customerFilter.collectAsStateWithLifecycle()
  val selectedMonthKey by viewModel.selectedMonthKey.collectAsStateWithLifecycle()
  val monthlySummaries by viewModel.monthlySummaries.collectAsStateWithLifecycle()
  val monthEntries by viewModel.selectedMonthEntries.collectAsStateWithLifecycle()
  val monthBreakdown by viewModel.selectedMonthBreakdown.collectAsStateWithLifecycle()
  val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
  val staffProfiles by viewModel.staffProfiles.collectAsStateWithLifecycle()
  val activeOperator by viewModel.activeOperatorName.collectAsStateWithLifecycle()
  val selectedCustomer by viewModel.selectedCustomerSummary.collectAsStateWithLifecycle()
  val selectedCustomerEntries by viewModel.selectedCustomerEntries.collectAsStateWithLifecycle()
  val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(snackbarMessage) {
    val msg = snackbarMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearSnackbar()
    }
  }

  val exportJsonLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
      if (uri != null) viewModel.exportJsonBackup(uri)
    }

  val exportCsvLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
      if (uri != null) viewModel.exportCsvReport(uri)
    }

  val restoreJsonLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) viewModel.restoreJsonBackup(uri)
    }

  if (!pinGateReady) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}
    return
  }

  if (isAppLocked) {
    PinLockScreen(
      onVerifyPin = { pin, onResult -> viewModel.unlockWithPin(pin, onResult) },
      modifier = Modifier.fillMaxSize(),
    )
    return
  }

  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_LEDGER

  var showAddCustomerSheet by remember { mutableStateOf(false) }
  var pendingEntryCustomer by remember { mutableStateOf<Pair<CustomerSummaryRow, EntryType>?>(null) }
  var editingEntry by remember { mutableStateOf<LedgerEntryEntity?>(null) }
  var showOperatorDialog by remember { mutableStateOf(false) }

  fun navigateToTab(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        CenterAlignedTopAppBar(
          title = {
            Text(
              text =
                when (currentRoute) {
                  ROUTE_LEDGER -> "DueBook"
                  ROUTE_MONTHLY -> "Monthly Hisab"
                  ROUTE_AUDIT -> "Audit Log"
                  ROUTE_SECURITY -> "PIN & Backup"
                  else -> "DueBook"
                },
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
          },
          navigationIcon = {
            Surface(
              onClick = { showOperatorDialog = true },
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(999.dp),
              modifier = Modifier.padding(start = 12.dp).testTag("operator_chip"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.Person,
                  contentDescription = "Active operator",
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = activeOperator,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
          },
          actions = {
            if (securityState.isPinEnabled) {
              IconButton(
                onClick = { viewModel.lockNow() },
                modifier = Modifier.testTag("topbar_lock_button"),
              ) {
                Icon(imageVector = Icons.Filled.Lock, contentDescription = "Lock app")
              }
            }
          },
          colors =
            TopAppBarDefaults.centerAlignedTopAppBarColors(
              containerColor = MaterialTheme.colorScheme.background
            ),
        )
      },
      floatingActionButton = {
        if (currentRoute == ROUTE_LEDGER) {
          ExtendedFloatingActionButton(
            onClick = { showAddCustomerSheet = true },
            icon = { Icon(imageVector = Icons.Filled.PersonAdd, contentDescription = null) },
            text = { Text("Add Customer") },
            modifier = Modifier.testTag("add_customer_fab"),
          )
        }
      },
      bottomBar = {
        if (!useNavigationRail) {
          NavigationBar {
            dueBookTabs.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag("nav_${tab.route}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavigationRail) {
          NavigationRail {
            dueBookTabs.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag("nav_${tab.route}"),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
          NavHost(
            navController = navController,
            startDestination = ROUTE_LEDGER,
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
          ) {
            composable(ROUTE_LEDGER) {
              LedgerScreen(
                totals = totals,
                customers = filteredCustomers,
                searchQuery = searchQuery,
                selectedFilter = customerFilter,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onFilterChange = viewModel::updateCustomerFilter,
                onOpenAddCustomer = { showAddCustomerSheet = true },
                onOpenCustomerDetail = { viewModel.openCustomerDetail(it.customerId) },
                onQuickPay = { pendingEntryCustomer = it to EntryType.PAID },
                onQuickAddDue = { pendingEntryCustomer = it to EntryType.DUE },
              )
            }
            composable(ROUTE_MONTHLY) {
              MonthlyReportScreen(
                selectedMonthKey = selectedMonthKey,
                monthlySummaries = monthlySummaries,
                monthEntries = monthEntries,
                monthBreakdown = monthBreakdown,
                onShiftMonth = viewModel::shiftSelectedMonth,
                onSelectMonth = viewModel::selectMonthKey,
                onOpenCustomer = { customerId -> viewModel.openCustomerDetail(customerId) },
              )
            }
            composable(ROUTE_AUDIT) { AuditLogScreen(logs = auditLogs) }
            composable(ROUTE_SECURITY) {
              SecurityBackupScreen(
                securityState = securityState,
                staffProfiles = staffProfiles,
                totalCustomers = totals.totalCustomers,
                onEnablePin = viewModel::enablePin,
                onChangePin = viewModel::changePin,
                onDisablePin = viewModel::disablePin,
                onToggleLockOnLaunch = viewModel::setLockOnLaunch,
                onLockNow = viewModel::lockNow,
                onSelectStaff = viewModel::selectStaffProfile,
                onAddStaff = viewModel::addStaffProfile,
                onDeleteStaff = viewModel::deleteStaffProfile,
                onExportJsonBackup = {
                  val name = "duebook_backup_${Formatters.formatBackupFileTimestamp()}.json"
                  exportJsonLauncher.launch(name)
                },
                onExportCsvReport = {
                  val name = "duebook_ledger_${Formatters.formatBackupFileTimestamp()}.csv"
                  exportCsvLauncher.launch(name)
                },
                onRestoreJsonBackup = {
                  restoreJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
              )
            }
          }
        }
      }
    }
  }

  if (showAddCustomerSheet) {
    AddCustomerSheet(
      existingCustomers = allCustomers,
      onDismiss = { showAddCustomerSheet = false },
      onSaveCustomer = { id, name, amountTk, onError ->
        viewModel.addCustomerWithInitialDue(
          customerId = id,
          name = name,
          amountText = amountTk,
          onSuccess = { showAddCustomerSheet = false },
          onError = onError,
        )
      },
      onSwitchToAddDue = { existing ->
        showAddCustomerSheet = false
        pendingEntryCustomer = existing to EntryType.DUE
      },
    )
  }

  val activeCustomer = selectedCustomer
  if (activeCustomer != null) {
    CustomerDetailSheet(
      customer = activeCustomer,
      entries = selectedCustomerEntries,
      onDismiss = viewModel::closeCustomerDetail,
      onRecordPayment = { pendingEntryCustomer = activeCustomer to EntryType.PAID },
      onAddDue = { pendingEntryCustomer = activeCustomer to EntryType.DUE },
      onEditEntry = { entry -> editingEntry = entry },
      onDeleteEntry = { entry -> viewModel.deleteEntry(entry.id) },
      onDeleteCustomer = { viewModel.deleteCustomer(activeCustomer.customerId) },
    )
  }

  val entryDialogData = pendingEntryCustomer
  if (entryDialogData != null) {
    RecordEntryDialog(
      customer = entryDialogData.first,
      entryType = entryDialogData.second,
      onDismiss = { pendingEntryCustomer = null },
      onConfirm = { amountText, note, onError ->
        viewModel.recordEntry(
          customerId = entryDialogData.first.customerId,
          type = entryDialogData.second,
          amountText = amountText,
          note = note,
          onSuccess = { pendingEntryCustomer = null },
          onError = onError,
        )
      },
    )
  }

  val entryToEdit = editingEntry
  if (entryToEdit != null) {
    EditEntryDialog(
      entry = entryToEdit,
      onDismiss = { editingEntry = null },
      onSave = { newAmount, newNote, onError ->
        viewModel.updateEntry(
          entryId = entryToEdit.id,
          newAmountText = newAmount,
          newNote = newNote,
          onSuccess = { editingEntry = null },
          onError = onError,
        )
      },
    )
  }

  if (showOperatorDialog) {
    OperatorSwitcherDialog(
      profiles = staffProfiles,
      onDismiss = { showOperatorDialog = false },
      onSelectProfile = viewModel::selectStaffProfile,
      onAddProfile = viewModel::addStaffProfile,
    )
  }
}
