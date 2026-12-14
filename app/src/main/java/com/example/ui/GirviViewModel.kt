package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GirviRepository
import com.example.domain.GirviCalculator
import com.example.domain.LoanLiveSummary
import com.example.model.GirviLoan
import com.example.model.GirviTransaction
import com.example.model.LoanStatus
import com.example.model.MetalType
import com.example.model.PaymentMode
import com.example.model.ShopProfile
import com.example.model.TransactionType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class LoanFilter(val label: String, val hindiLabel: String) {
    ALL("All", "Sabhi"),
    ACTIVE("Active", "Chalu"),
    OVERDUE("Overdue", "Due"),
    RELEASED("Released", "Chhuta"),
    GOLD("Gold", "Sona"),
    SILVER("Silver", "Chandi")
}

enum class LoanSort(val label: String) {
    NEWEST("Newest First"),
    HIGHEST_DUE("Highest Payable"),
    OLDEST("Oldest First"),
    OVERDUE_FIRST("Overdue First")
}

data class LoanWithSummary(
    val loan: GirviLoan,
    val summary: LoanLiveSummary
)

data class DashboardMetrics(
    val activeCount: Int = 0,
    val overdueCount: Int = 0,
    val releasedCount: Int = 0,
    val totalActivePrincipal: Double = 0.0,
    val totalAccruedInterest: Double = 0.0,
    val totalPayableToday: Double = 0.0,
    val totalGoldNetGrams: Double = 0.0,
    val totalSilverNetGrams: Double = 0.0,
    val totalCollateralValue: Double = 0.0,
    val totalReleasedPrincipal: Double = 0.0,
    val totalInterestCollected: Double = 0.0
)

class GirviViewModel(
    private val repository: GirviRepository,
    val currentUserId: String
) : ViewModel() {

    private val _hinglishMode = MutableStateFlow(false)
    val hinglishMode: StateFlow<Boolean> = _hinglishMode.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(LoanFilter.ALL)
    val selectedFilter: StateFlow<LoanFilter> = _selectedFilter.asStateFlow()

    private val _selectedSort = MutableStateFlow(LoanSort.NEWEST)
    val selectedSort: StateFlow<LoanSort> = _selectedSort.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val shopProfile: StateFlow<ShopProfile> = repository.observeShopProfile(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing shop profile", firestoreError ?: error)
            emit(ShopProfile(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ShopProfile(userId = currentUserId)
        )

    val loansState: StateFlow<UiState<List<LoanWithSummary>>> = repository.observeLoans(currentUserId)
        .map<List<GirviLoan>, UiState<List<LoanWithSummary>>> { loans ->
            val now = System.currentTimeMillis()
            val mapped = loans.map { loan ->
                LoanWithSummary(
                    loan = loan,
                    summary = GirviCalculator.calculateLoanSummary(loan, now)
                )
            }
            UiState.Success(mapped)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing Girvi loans", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load Girvi ledger"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val filteredLoansState: StateFlow<UiState<List<LoanWithSummary>>> = combine(
        loansState,
        _searchQuery,
        _selectedFilter,
        _selectedSort
    ) { state, query, filter, sort ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val q = query.trim().lowercase()
                val filtered = state.data.filter { item ->
                    val matchesFilter = when (filter) {
                        LoanFilter.ALL -> true
                        LoanFilter.ACTIVE -> LoanStatus.fromRaw(item.loan.status) == LoanStatus.ACTIVE
                        LoanFilter.OVERDUE -> item.summary.isOverdue
                        LoanFilter.RELEASED -> LoanStatus.fromRaw(item.loan.status) == LoanStatus.RELEASED
                        LoanFilter.GOLD -> MetalType.fromRaw(item.loan.metalCategory) == MetalType.GOLD
                        LoanFilter.SILVER -> MetalType.fromRaw(item.loan.metalCategory) == MetalType.SILVER
                    }
                    val matchesQuery = q.isEmpty() ||
                        item.loan.customerName.lowercase().contains(q) ||
                        item.loan.khataNumber.lowercase().contains(q) ||
                        item.loan.customerPhone.lowercase().contains(q) ||
                        item.loan.customerAddress.lowercase().contains(q) ||
                        item.loan.items.any { it.name.lowercase().contains(q) }
                    matchesFilter && matchesQuery
                }
                val sorted = when (sort) {
                    LoanSort.NEWEST -> filtered.sortedByDescending { it.loan.pledgeDateMillis }
                    LoanSort.HIGHEST_DUE -> filtered.sortedByDescending { it.summary.netPayableToday }
                    LoanSort.OLDEST -> filtered.sortedBy { it.loan.pledgeDateMillis }
                    LoanSort.OVERDUE_FIRST -> filtered.sortedWith(
                        compareByDescending<LoanWithSummary> { it.summary.isOverdue }
                            .thenByDescending { it.summary.overdueDays }
                            .thenByDescending { it.summary.netPayableToday }
                    )
                }
                UiState.Success(sorted)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    val dashboardMetrics: StateFlow<DashboardMetrics> = loansState
        .map { state ->
            if (state !is UiState.Success) {
                DashboardMetrics()
            } else {
                val all = state.data
                val active = all.filter { LoanStatus.fromRaw(it.loan.status) == LoanStatus.ACTIVE }
                val released = all.filter { LoanStatus.fromRaw(it.loan.status) == LoanStatus.RELEASED }
                var goldGrams = 0.0
                var silverGrams = 0.0
                active.forEach { entry ->
                    entry.loan.items.forEach { pledged ->
                        when (MetalType.fromRaw(pledged.metalType)) {
                            MetalType.GOLD -> goldGrams += pledged.netWeightGrams
                            MetalType.SILVER -> silverGrams += pledged.netWeightGrams
                            else -> {}
                        }
                    }
                }
                DashboardMetrics(
                    activeCount = active.size,
                    overdueCount = active.count { it.summary.isOverdue },
                    releasedCount = released.size,
                    totalActivePrincipal = active.sumOf { it.summary.principalRemaining },
                    totalAccruedInterest = active.sumOf { it.summary.interestRemaining },
                    totalPayableToday = active.sumOf { it.summary.netPayableToday },
                    totalGoldNetGrams = goldGrams,
                    totalSilverNetGrams = silverGrams,
                    totalCollateralValue = active.sumOf { it.loan.estimatedCollateralValue },
                    totalReleasedPrincipal = released.sumOf { it.loan.principalAmount },
                    totalInterestCollected = all.sumOf { it.loan.interestPaidAmount }
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = DashboardMetrics()
        )

    fun observeLoanDetail(loanId: String): Flow<UiState<LoanWithSummary?>> {
        return repository.observeLoan(currentUserId, loanId)
            .map<GirviLoan?, UiState<LoanWithSummary?>> { loan ->
                if (loan == null) {
                    UiState.Success(null)
                } else {
                    UiState.Success(
                        LoanWithSummary(
                            loan = loan,
                            summary = GirviCalculator.calculateLoanSummary(loan)
                        )
                    )
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load loan detail"))
            }
    }

    fun observeLoanTransactions(loanId: String): Flow<UiState<List<GirviTransaction>>> {
        return repository.observeTransactions(currentUserId, loanId)
            .map<List<GirviTransaction>, UiState<List<GirviTransaction>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load transactions"))
            }
    }

    fun toggleHinglishMode(enabled: Boolean) {
        _hinglishMode.value = enabled
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectFilter(filter: LoanFilter) {
        _selectedFilter.value = filter
    }

    fun selectSort(sort: LoanSort) {
        _selectedSort.value = sort
    }

    fun suggestedNextKhataNumber(): String {
        val currentCount = (loansState.value as? UiState.Success)?.data?.size ?: 0
        return "GK-${(currentCount + 101)}"
    }

    fun saveShopProfile(profile: ShopProfile, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveShopProfile(currentUserId, profile)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _events.tryEmit("Shop settings & metal rates saved")
                    onDone()
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to save settings")
                }
            )
        }
    }

    fun createLoan(loan: GirviLoan, paymentMode: PaymentMode, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createLoanWithInitialTx(currentUserId, loan, paymentMode)
            _isBusy.value = false
            result.fold(
                onSuccess = { newId ->
                    _events.tryEmit("Girvi account ${loan.khataNumber} created")
                    onCreated(newId)
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to create Girvi account")
                }
            )
        }
    }

    fun updateLoan(loan: GirviLoan, onUpdated: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateLoanDetails(currentUserId, loan)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _events.tryEmit("Girvi account updated")
                    onUpdated()
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to update Girvi account")
                }
            )
        }
    }

    fun recordPaymentOrTopUp(
        loan: GirviLoan,
        txType: TransactionType,
        amount: Double,
        interestComponent: Double,
        principalComponent: Double,
        paymentMode: PaymentMode,
        txDateMillis: Long,
        remarks: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.recordPaymentOrTopUp(
                userId = currentUserId,
                loan = loan,
                txType = txType,
                amount = amount,
                interestComponent = interestComponent,
                principalComponent = principalComponent,
                paymentMode = paymentMode,
                txDateMillis = txDateMillis,
                remarks = remarks
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    val label = if (txType == TransactionType.TOP_UP) "Top-up recorded" else "Payment recorded"
                    _events.tryEmit(label)
                    onDone()
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Transaction failed")
                }
            )
        }
    }

    fun settleAndRelease(
        loan: GirviLoan,
        finalCashReceived: Double,
        interestSettled: Double,
        principalSettled: Double,
        discountAmount: Double,
        paymentMode: PaymentMode,
        releaseDateMillis: Long,
        remarks: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.settleAndReleaseLoan(
                userId = currentUserId,
                loan = loan,
                finalCashReceived = finalCashReceived,
                interestSettled = interestSettled,
                principalSettled = principalSettled,
                discountAmount = discountAmount,
                paymentMode = paymentMode,
                releaseDateMillis = releaseDateMillis,
                remarks = remarks
            )
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _events.tryEmit("Girvi settled & released")
                    onDone()
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Settlement failed")
                }
            )
        }
    }

    fun deleteLoan(loanId: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteLoanAndTransactions(currentUserId, loanId)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _events.tryEmit("Girvi account deleted")
                    onDeleted()
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to delete Girvi account")
                }
            )
        }
    }

    private companion object {
        const val TAG = "GirviVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
