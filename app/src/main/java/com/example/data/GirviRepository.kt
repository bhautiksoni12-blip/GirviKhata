package com.example.data

import android.content.Context
import com.example.R
import com.example.model.GirviLoan
import com.example.model.GirviTransaction
import com.example.model.LoanStatus
import com.example.model.PaymentMode
import com.example.model.ShopProfile
import com.example.model.TransactionType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GirviRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        return uid
    }

    fun observeShopProfile(userId: String): Flow<ShopProfile> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val docRef = db.collection("users").document(userId)
            .collection("settings").document("profile")
        val path = docRef.path
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        ShopProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: ShopProfile(userId = userId)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveShopProfile(userId: String, profile: ShopProfile): Result<Unit> {
        val docRef = db.collection("users").document(userId)
            .collection("settings").document("profile")
        return try {
            val uid = requireUserId(userId)
            require(profile.shopName.isNotBlank()) { "Shop name is required" }
            docRef.set(profile.toWriteMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeLoans(userId: String): Flow<List<GirviLoan>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val colRef = db.collection("users").document(userId).collection("loans")
        val path = colRef.path
        emitAll(
            colRef.orderBy("pledgeDateMillis", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GirviLoan::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLoan(userId: String, loanId: String): Flow<GirviLoan?> = flow {
        require(userId.isNotBlank() && loanId.isNotBlank()) { "IDs must not be blank" }
        val docRef = db.collection("users").document(userId)
            .collection("loans").document(loanId)
        val path = docRef.path
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            GirviLoan::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String, loanId: String): Flow<List<GirviTransaction>> = flow {
        require(userId.isNotBlank() && loanId.isNotBlank()) { "IDs must not be blank" }
        val colRef = db.collection("users").document(userId)
            .collection("loans").document(loanId)
            .collection("transactions")
        val path = colRef.path
        emitAll(
            colRef.orderBy("txDateMillis", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GirviTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createLoanWithInitialTx(
        userId: String,
        loan: GirviLoan,
        paymentMode: PaymentMode = PaymentMode.CASH
    ): Result<String> {
        val loansCol = db.collection("users").document(userId).collection("loans")
        val loanRef = loansCol.document()
        return try {
            val uid = requireUserId(userId)
            require(loan.customerName.isNotBlank()) { "Customer name is required" }
            require(loan.khataNumber.isNotBlank()) { "Khata number is required" }
            require(loan.items.isNotEmpty()) { "At least one pledged item is required" }
            require(loan.principalAmount > 0.0) { "Principal amount must be positive" }

            val txRef = loanRef.collection("transactions").document()
            val initialTx = GirviTransaction(
                userId = uid,
                loanId = loanRef.id,
                txType = TransactionType.DISBURSEMENT.name,
                amount = loan.principalAmount,
                interestComponent = 0.0,
                principalComponent = loan.principalAmount,
                discountComponent = 0.0,
                paymentMode = paymentMode.name,
                txDateMillis = loan.pledgeDateMillis,
                remarks = "Initial Girvi pledge disbursement"
            )

            val batch = db.batch()
            batch.set(loanRef, loan.toCreateMap(uid))
            batch.set(txRef, initialTx.toCreateMap(uid, loanRef.id))
            batch.commit().await()
            Result.success(loanRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, loanRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateLoanDetails(userId: String, loan: GirviLoan): Result<Unit> {
        val docRef = db.collection("users").document(userId)
            .collection("loans").document(loan.id)
        return try {
            requireUserId(userId)
            require(loan.id.isNotBlank()) { "Loan ID must not be blank" }
            require(LoanStatus.fromRaw(loan.status) == LoanStatus.ACTIVE) {
                "Released Girvi accounts are locked and cannot be edited"
            }
            require(loan.customerName.isNotBlank()) { "Customer name is required" }
            require(loan.items.isNotEmpty()) { "At least one pledged item is required" }
            docRef.update(loan.toEditUpdateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordPaymentOrTopUp(
        userId: String,
        loan: GirviLoan,
        txType: TransactionType,
        amount: Double,
        interestComponent: Double,
        principalComponent: Double,
        paymentMode: PaymentMode,
        txDateMillis: Long,
        remarks: String
    ): Result<Unit> {
        val loanRef = db.collection("users").document(userId)
            .collection("loans").document(loan.id)
        return try {
            val uid = requireUserId(userId)
            require(loan.id.isNotBlank()) { "Loan ID must not be blank" }
            require(LoanStatus.fromRaw(loan.status) == LoanStatus.ACTIVE) {
                "Cannot record transactions on a released Girvi account"
            }
            require(amount > 0.0) { "Amount must be greater than zero" }

            val isTopUp = txType == TransactionType.TOP_UP
            val newPrincipalAmount = if (isTopUp) loan.principalAmount + amount else loan.principalAmount
            val newTopUpAmount = if (isTopUp) loan.topUpAmount + amount else loan.topUpAmount
            val newTotalPaid = if (isTopUp) loan.totalPaidAmount else loan.totalPaidAmount + amount
            val newInterestPaid = if (isTopUp) loan.interestPaidAmount else loan.interestPaidAmount + interestComponent
            val newPrincipalPaid = if (isTopUp) loan.principalPaidAmount else loan.principalPaidAmount + principalComponent

            val txRef = loanRef.collection("transactions").document()
            val tx = GirviTransaction(
                userId = uid,
                loanId = loan.id,
                txType = txType.name,
                amount = amount,
                interestComponent = if (isTopUp) 0.0 else interestComponent,
                principalComponent = if (isTopUp) amount else principalComponent,
                discountComponent = 0.0,
                paymentMode = paymentMode.name,
                txDateMillis = txDateMillis,
                remarks = remarks
            )

            val batch = db.batch()
            batch.update(
                loanRef,
                mapOf(
                    "principalAmount" to newPrincipalAmount,
                    "topUpAmount" to newTopUpAmount,
                    "totalPaidAmount" to newTotalPaid,
                    "interestPaidAmount" to newInterestPaid,
                    "principalPaidAmount" to newPrincipalPaid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(txRef, tx.toCreateMap(uid, loan.id))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, loanRef.path)
            Result.failure(e)
        }
    }

    suspend fun settleAndReleaseLoan(
        userId: String,
        loan: GirviLoan,
        finalCashReceived: Double,
        interestSettled: Double,
        principalSettled: Double,
        discountAmount: Double,
        paymentMode: PaymentMode,
        releaseDateMillis: Long,
        remarks: String
    ): Result<Unit> {
        val loanRef = db.collection("users").document(userId)
            .collection("loans").document(loan.id)
        return try {
            val uid = requireUserId(userId)
            require(loan.id.isNotBlank()) { "Loan ID must not be blank" }
            require(LoanStatus.fromRaw(loan.status) == LoanStatus.ACTIVE) {
                "Girvi is already released"
            }
            require(releaseDateMillis > 0L) { "Valid release date required" }

            val txRef = loanRef.collection("transactions").document()
            val tx = GirviTransaction(
                userId = uid,
                loanId = loan.id,
                txType = TransactionType.SETTLEMENT.name,
                amount = finalCashReceived.coerceAtLeast(0.0),
                interestComponent = interestSettled.coerceAtLeast(0.0),
                principalComponent = principalSettled.coerceAtLeast(0.0),
                discountComponent = discountAmount.coerceAtLeast(0.0),
                paymentMode = paymentMode.name,
                txDateMillis = releaseDateMillis,
                remarks = remarks.ifBlank { "Full settlement & item release" }
            )

            val batch = db.batch()
            batch.update(
                loanRef,
                mapOf(
                    "status" to LoanStatus.RELEASED.name,
                    "releasedDateMillis" to releaseDateMillis,
                    "totalPaidAmount" to (loan.totalPaidAmount + finalCashReceived.coerceAtLeast(0.0)),
                    "interestPaidAmount" to (loan.interestPaidAmount + interestSettled.coerceAtLeast(0.0)),
                    "principalPaidAmount" to (loan.principalPaidAmount + principalSettled.coerceAtLeast(0.0)),
                    "discountAmount" to (loan.discountAmount + discountAmount.coerceAtLeast(0.0)),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(txRef, tx.toCreateMap(uid, loan.id))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, loanRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteLoanAndTransactions(userId: String, loanId: String): Result<Unit> {
        val loanRef = db.collection("users").document(userId)
            .collection("loans").document(loanId)
        return try {
            requireUserId(userId)
            require(loanId.isNotBlank()) { "Loan ID must not be blank" }
            val txSnap = loanRef.collection("transactions").get().await()
            val batch = db.batch()
            txSnap.documents.forEach { doc -> batch.delete(doc.reference) }
            batch.delete(loanRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, loanRef.path)
            Result.failure(e)
        }
    }
}
