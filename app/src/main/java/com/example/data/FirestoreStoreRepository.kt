package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CurrencyType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreStoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> safeSnapshotFlow(
        uid: String,
        path: String,
        upstream: Flow<T>
    ): Flow<T> = upstream.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    fun observeProfile(userId: String): Flow<UserProfileDoc?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user profile read." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            safeSnapshotFlow(
                uid = uid,
                path = docRef.path,
                upstream = docRef.snapshots().map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfileDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
            )
        )
    }

    fun observeCart(userId: String): Flow<List<CartItemDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user cart read." }
        val colRef = db.collection("users").document(uid).collection("cart")
        emitAll(
            safeSnapshotFlow(
                uid = uid,
                path = colRef.path,
                upstream = colRef.snapshots().map { snapshot ->
                    snapshot.toObjects(
                        CartItemDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            )
        )
    }

    fun observeFavorites(userId: String): Flow<List<FavoriteDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user favorites read." }
        val colRef = db.collection("users").document(uid).collection("favorites")
        emitAll(
            safeSnapshotFlow(
                uid = uid,
                path = colRef.path,
                upstream = colRef.snapshots().map { snapshot ->
                    snapshot.toObjects(
                        FavoriteDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            )
        )
    }

    fun observeAddresses(userId: String): Flow<List<AddressDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user addresses read." }
        val colRef = db.collection("users").document(uid).collection("addresses")
        emitAll(
            safeSnapshotFlow(
                uid = uid,
                path = colRef.path,
                upstream = colRef.snapshots().map { snapshot ->
                    snapshot.toObjects(
                        AddressDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            )
        )
    }

    fun observeOrders(userId: String): Flow<List<OrderDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user orders read." }
        val colRef = db.collection("users").document(uid).collection("orders")
        emitAll(
            safeSnapshotFlow(
                uid = uid,
                path = colRef.path,
                upstream = colRef.snapshots().map { snapshot ->
                    snapshot.toObjects(
                        OrderDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            )
        )
    }

    fun observeReviews(userId: String): Flow<List<ReviewDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user reviews read." }
        val colRef = db.collection("users").document(uid).collection("reviews")
        emitAll(
            safeSnapshotFlow(
                uid = uid,
                path = colRef.path,
                upstream = colRef.snapshots().map { snapshot ->
                    snapshot.toObjects(
                        ReviewDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            )
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val cleanName = displayName.trim().take(60).ifBlank { "عميل أمين الدبعي" }
                val cleanEmail = email.trim().take(120)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "currency" to CurrencyType.SAR.code,
                    "darkMode" to false,
                    "notificationsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(fields: Map<String, Any>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val payload = fields.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setCartQuantity(productId: String, newQuantity: Int): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cart/$productId"
        return try {
            val uid = requireUserId()
            require(productId.isNotBlank() && productId.length <= 128) { "Invalid productId" }
            val docRef = db.collection("users").document(uid).collection("cart").document(productId)
            docPath = docRef.path
            if (newQuantity <= 0) {
                docRef.delete().await()
            } else {
                val boundedQty = newQuantity.coerceIn(1, 99)
                val snap = docRef.get().await()
                if (snap.exists()) {
                    docRef.update(
                        mapOf(
                            "quantity" to boundedQty,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(
                        mapOf(
                            "userId" to uid,
                            "productId" to productId,
                            "quantity" to boundedQty,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearCart(productIds: List<String>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cart"
        return try {
            val uid = requireUserId()
            val cartCol = db.collection("users").document(uid).collection("cart")
            docPath = cartCol.path
            val batch = db.batch()
            productIds.forEach { pid ->
                batch.delete(cartCol.document(pid))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(productId: String, currentlyFavorite: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/favorites/$productId"
        return try {
            val uid = requireUserId()
            require(productId.isNotBlank() && productId.length <= 128) { "Invalid productId" }
            val docRef = db.collection("users").document(uid).collection("favorites").document(productId)
            docPath = docRef.path
            if (currentlyFavorite) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "productId" to productId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addAddress(label: String, city: String, details: String): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/addresses"
        return try {
            val uid = requireUserId()
            val cleanLabel = label.trim().take(50).ifBlank { "المنزل" }
            val cleanCity = city.trim().take(60).ifBlank { "صنعاء" }
            val cleanDetails = details.trim().take(200)
            require(cleanDetails.isNotEmpty()) { "Address details required" }
            val docRef = db.collection("users").document(uid).collection("addresses").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "label" to cleanLabel,
                    "city" to cleanCity,
                    "details" to cleanDetails,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createOrder(
        orderNumber: String,
        totalFormatted: String,
        totalSar: Double,
        itemCount: Int,
        summary: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("orders").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "orderNumber" to orderNumber.take(40),
                    "totalFormatted" to totalFormatted.take(60),
                    "totalSar" to totalSar.coerceAtLeast(0.0),
                    "itemCount" to itemCount.coerceIn(1, 500),
                    "status" to "pending",
                    "summary" to summary.take(2000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addReview(
        productId: String,
        authorName: String,
        stars: Int,
        comment: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reviews"
        return try {
            val uid = requireUserId()
            require(productId.isNotBlank() && productId.length <= 128) { "Invalid productId" }
            val docRef = db.collection("users").document(uid).collection("reviews").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "productId" to productId,
                    "authorName" to authorName.trim().take(60).ifBlank { "عميل المتجر" },
                    "stars" to stars.coerceIn(1, 5),
                    "comment" to comment.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
