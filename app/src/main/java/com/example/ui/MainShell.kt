package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.GirviRepository
import com.example.data.performSignOut
import com.example.ui.screens.AddEditLoanScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LoanDetailScreen
import com.example.ui.screens.LoanListScreen
import com.example.ui.screens.ReportsSettingsScreen
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_KHATA = "khata_book"
const val ROUTE_CALCULATOR = "calculator"
const val ROUTE_REPORTS = "reports"
const val ROUTE_ADD_LOAN = "add_loan"
const val ROUTE_EDIT_LOAN = "edit_loan/{loanId}"
const val ROUTE_LOAN_DETAIL = "loan_detail/{loanId}"

private data class BottomTab(
    val route: String,
    val label: String,
    val hindiLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val MAIN_TABS = listOf(
    BottomTab(ROUTE_DASHBOARD, "Vault", "Vault", Icons.Filled.Home, Icons.Outlined.Home),
    BottomTab(ROUTE_KHATA, "Khata", "Khata", Icons.Filled.Book, Icons.Outlined.Book),
    BottomTab(ROUTE_CALCULATOR, "Byaj Calc", "Byaj Calc", Icons.Filled.Calculate, Icons.Outlined.Calculate),
    BottomTab(ROUTE_REPORTS, "Reports", "Hisab", Icons.Filled.Analytics, Icons.Outlined.Analytics)
)

@Composable
fun MainShell(
    currentUserId: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewModel: GirviViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GirviViewModel(GirviRepository(db), currentUserId)
            }
        }
    )

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val shopProfile by viewModel.shopProfile.collectAsStateWithLifecycle()
    val loansState by viewModel.loansState.collectAsStateWithLifecycle()
    val filteredLoansState by viewModel.filteredLoansState.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val selectedSort by viewModel.selectedSort.collectAsStateWithLifecycle()
    val hinglish by viewModel.hinglishMode.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val isTopLevelRoute = currentRoute in MAIN_TABS.map { it.route }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (isTopLevelRoute && !useRail) {
                    NavigationBar {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(if (hinglish) tab.hindiLabel else tab.label) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentRoute == ROUTE_DASHBOARD || currentRoute == ROUTE_KHATA) {
                    FloatingActionButton(
                        onClick = { navController.navigate(ROUTE_ADD_LOAN) },
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.testTag("fab_new_girvi")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "New Girvi Account")
                    }
                }
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevelRoute && useRail) {
                    NavigationRail {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(if (hinglish) tab.hindiLabel else tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                shopProfile = shopProfile,
                                metrics = metrics,
                                loansState = loansState,
                                hinglish = hinglish,
                                onAddNewGirvi = { navController.navigate(ROUTE_ADD_LOAN) },
                                onOpenLoanDetail = { id -> navController.navigate("loan_detail/$id") },
                                onOpenOverdueList = {
                                    viewModel.selectFilter(LoanFilter.OVERDUE)
                                    navigateTopLevel(ROUTE_KHATA)
                                },
                                onOpenAllLoans = {
                                    viewModel.selectFilter(LoanFilter.ALL)
                                    navigateTopLevel(ROUTE_KHATA)
                                },
                                onOpenCalculator = { navigateTopLevel(ROUTE_CALCULATOR) },
                                onOpenReports = { navigateTopLevel(ROUTE_REPORTS) }
                            )
                        }

                        composable(ROUTE_KHATA) {
                            LoanListScreen(
                                loansState = filteredLoansState,
                                searchQuery = searchQuery,
                                selectedFilter = selectedFilter,
                                selectedSort = selectedSort,
                                hinglish = hinglish,
                                onSearchChange = viewModel::updateSearchQuery,
                                onFilterSelect = viewModel::selectFilter,
                                onSortSelect = viewModel::selectSort,
                                onOpenLoanDetail = { id -> navController.navigate("loan_detail/$id") }
                            )
                        }

                        composable(ROUTE_CALCULATOR) {
                            CalculatorScreen(
                                shopProfile = shopProfile,
                                hinglish = hinglish
                            )
                        }

                        composable(ROUTE_REPORTS) {
                            ReportsSettingsScreen(
                                shopProfile = shopProfile,
                                metrics = metrics,
                                loansState = loansState,
                                userEmail = userEmail,
                                hinglish = hinglish,
                                isBusy = isBusy,
                                onToggleHinglish = viewModel::toggleHinglishMode,
                                onSaveProfile = { profile -> viewModel.saveShopProfile(profile) },
                                onSignOut = { performSignOut(context, scope) }
                            )
                        }

                        composable(ROUTE_ADD_LOAN) {
                            AddEditLoanScreen(
                                existingLoan = null,
                                suggestedKhataNumber = viewModel.suggestedNextKhataNumber(),
                                shopProfile = shopProfile,
                                isBusy = isBusy,
                                hinglish = hinglish,
                                onBack = { navController.popBackStack() },
                                onSaveNew = { loan, mode ->
                                    viewModel.createLoan(loan, mode) { newId ->
                                        navController.popBackStack()
                                        navController.navigate("loan_detail/$newId")
                                    }
                                },
                                onSaveEdit = {}
                            )
                        }

                        composable(
                            route = ROUTE_EDIT_LOAN,
                            arguments = listOf(navArgument("loanId") { type = NavType.StringType })
                        ) { backStack ->
                            val loanId = backStack.arguments?.getString("loanId").orEmpty()
                            val existing = (loansState as? UiState.Success)?.data
                                ?.firstOrNull { it.loan.id == loanId }?.loan
                            AddEditLoanScreen(
                                existingLoan = existing,
                                suggestedKhataNumber = existing?.khataNumber ?: "",
                                shopProfile = shopProfile,
                                isBusy = isBusy,
                                hinglish = hinglish,
                                onBack = { navController.popBackStack() },
                                onSaveNew = { _, _ -> },
                                onSaveEdit = { updated ->
                                    viewModel.updateLoan(updated) {
                                        navController.popBackStack()
                                    }
                                }
                            )
                        }

                        composable(
                            route = ROUTE_LOAN_DETAIL,
                            arguments = listOf(navArgument("loanId") { type = NavType.StringType })
                        ) { backStack ->
                            val loanId = backStack.arguments?.getString("loanId").orEmpty()
                            val detailFlow = remember(loanId) { viewModel.observeLoanDetail(loanId) }
                            val txFlow = remember(loanId) { viewModel.observeLoanTransactions(loanId) }
                            val detailState by detailFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
                            val txState by txFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)

                            LoanDetailScreen(
                                loanState = detailState,
                                transactionsState = txState,
                                shopProfile = shopProfile,
                                isBusy = isBusy,
                                hinglish = hinglish,
                                onBack = { navController.popBackStack() },
                                onEditLoan = { loan -> navController.navigate("edit_loan/${loan.id}") },
                                onRecordPaymentOrTopUp = { loan, type, amt, intC, prinC, mode, dateMillis, rem ->
                                    viewModel.recordPaymentOrTopUp(
                                        loan, type, amt, intC, prinC, mode, dateMillis, rem
                                    ) {}
                                },
                                onSettleAndRelease = { loan, cash, intS, prinS, disc, mode, dateMillis, rem ->
                                    viewModel.settleAndRelease(
                                        loan, cash, intS, prinS, disc, mode, dateMillis, rem
                                    ) {}
                                },
                                onDeleteLoan = { id ->
                                    viewModel.deleteLoan(id) {
                                        navController.popBackStack()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
