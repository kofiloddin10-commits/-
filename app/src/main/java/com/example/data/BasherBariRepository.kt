package com.example.data

import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.AdminSettings
import com.example.model.DefaultMenuCatalog
import com.example.model.MenuCategory
import com.example.model.MenuItem
import com.example.model.Order
import com.example.model.OrderItem
import com.example.model.OrderStatus
import com.example.model.PaymentStatus
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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

class BasherBariRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("ব্যবহারকারী লগইন করা নেই।")

    private fun extractFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = extractFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveUserProfile(profile: UserProfile): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(profile.fullName.trim().length in 1..100) { "নাম ১ থেকে ১০০ অক্ষরের মধ্যে হতে হবে।" }
            require(profile.phoneNumber.trim().length in 6..20) { "সঠিক মোবাইল নম্বর লিখুন।" }
            require(profile.district.trim().length in 1..60) { "জেলা নির্বাচন করুন।" }
            require(profile.upazila.trim().length in 1..60) { "উপজেলা নির্বাচন করুন।" }
            require(profile.area.trim().length in 1..120) { "এলাকার নাম লিখুন।" }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            val scopedProfile = profile.copy(userId = uid)
            if (existing.exists()) {
                docRef.update(scopedProfile.toUpdateMap()).await()
            } else {
                docRef.set(scopedProfile.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeMenuItems(): Flow<List<MenuItem>> = flow {
        val uid = requireUserId()
        val path = "menu_items"
        val categories = MenuCategory.entries.map { it.name }
        emitAll(
            db.collection("menu_items")
                .whereIn("category", categories)
                .snapshots()
                .map { snapshot ->
                    val remote = snapshot.toObjects(
                        MenuItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    if (remote.isEmpty()) {
                        DefaultMenuCatalog.signatureItems
                    } else {
                        remote.sortedWith(
                            compareByDescending<MenuItem> { it.popular }
                                .thenBy { it.priceBdt }
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = extractFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun seedDefaultMenuIfAdmin(): Result<Unit> {
        val path = "menu_items"
        return try {
            val uid = requireUserId()
            val categories = MenuCategory.entries.map { it.name }
            val existing = db.collection("menu_items")
                .whereIn("category", categories)
                .limit(1)
                .get()
                .await()
            if (existing.isEmpty) {
                for (item in DefaultMenuCatalog.signatureItems) {
                    db.collection("menu_items")
                        .document(item.id)
                        .set(item.toCreateMap(uid))
                        .await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertMenuItem(item: MenuItem, isNew: Boolean): Result<Unit> {
        val itemId = item.id.ifBlank {
            "item_${System.currentTimeMillis()}"
        }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "menu_items/$itemId"
        return try {
            val uid = requireUserId()
            require(item.nameBn.trim().length in 1..100) { "খাবারের বাংলা নাম লিখুন।" }
            require(item.nameEn.trim().length in 1..100) { "খাবারের ইংরেজি নাম লিখুন।" }
            require(item.priceBdt in 1L..50000L) { "সঠিক মূল্য (৳) লিখুন।" }
            require(item.description.trim().length <= 300) { "বিবরণ ৩০০ অক্ষরের মধ্যে রাখুন।" }

            val docRef = db.collection("menu_items").document(itemId)
            if (isNew || !docRef.get().await().exists()) {
                docRef.set(item.toCreateMap(uid)).await()
            } else {
                docRef.update(item.toUpdateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMenuItem(itemId: String): Result<Unit> {
        val path = "menu_items/$itemId"
        return try {
            requireUserId()
            require(itemId.isNotBlank()) { "আইটেম আইডি পাওয়া যায়নি।" }
            db.collection("menu_items").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeUserOrders(userId: String): Flow<List<Order>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc -> parseOrderSnapshot(doc) }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = extractFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllOrdersForAdmin(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc -> parseOrderSnapshot(doc) }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = extractFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun placeOrder(order: Order): Result<String> {
        var path = "orders"
        return try {
            val uid = requireUserId()
            require(order.items.isNotEmpty() && order.items.size <= 30) { "কার্টে অন্তত একটি খাবার থাকতে হবে।" }
            require(order.customerName.trim().length in 1..100) { "গ্রাহকের নাম লিখুন।" }
            require(order.customerPhone.trim().length in 6..20) { "সঠিক যোগাযোগ নম্বর লিখুন।" }
            require(order.area.trim().length in 1..120) { "ডেলিভারি এলাকার নাম লিখুন।" }

            val docRef = db.collection("orders").document()
            path = docRef.path
            val scopedOrder = order.copy(
                userId = uid,
                status = OrderStatus.PLACED.name
            )
            docRef.set(scopedOrder.toCreateMap()).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrderByCustomer(orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "অর্ডার আইডি সঠিক নয়।" }
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to OrderStatus.CANCELLED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatusByAdmin(
        orderId: String,
        newStatus: OrderStatus,
        estimatedMinutes: Long,
        paymentStatus: PaymentStatus
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "অর্ডার আইডি সঠিক নয়।" }
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to newStatus.name,
                        "estimatedMinutes" to estimatedMinutes.coerceIn(5L, 180L),
                        "paymentStatus" to paymentStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAdminSettings(): Flow<AdminSettings> = flow {
        val uid = requireUserId()
        val path = "admin_settings/primary"
        emitAll(
            db.collection("admin_settings").document("primary")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            AdminSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: AdminSettings()
                    } else {
                        AdminSettings()
                    }
                }
                .catch { error ->
                    val firestoreError = extractFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveAdminSettings(
        adminPhone: String,
        passwordHash: String,
        customPasswordSet: Boolean
    ): Result<Unit> {
        val path = "admin_settings/primary"
        return try {
            val uid = requireUserId()
            val trimmedPhone = adminPhone.trim()
            require(trimmedPhone.length in 6..20) { "সঠিক অ্যাডমিন মোবাইল নম্বর দিন।" }
            require(passwordHash.length == 64) { "পাসওয়ার্ড এনক্রিপশন সঠিক নয়।" }

            val docRef = db.collection("admin_settings").document("primary")
            val settings = AdminSettings(
                id = "primary",
                adminPhone = trimmedPhone,
                passwordHash = passwordHash,
                customPasswordSet = customPasswordSet,
                updatedBy = uid
            )
            if (docRef.get().await().exists()) {
                docRef.update(settings.toUpdateMap(uid)).await()
            } else {
                docRef.set(settings.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun parseOrderSnapshot(doc: DocumentSnapshot): Order? {
        if (!doc.exists()) return null
        val rawItems = (doc.get("items") as? List<*>)?.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            OrderItem(
                itemId = map["itemId"] as? String ?: "",
                nameBn = map["nameBn"] as? String ?: "",
                priceBdt = (map["priceBdt"] as? Number)?.toLong() ?: 0L,
                quantity = (map["quantity"] as? Number)?.toLong() ?: 1L,
                imageKey = map["imageKey"] as? String ?: "img_malai_cha"
            )
        } ?: emptyList()

        return Order(
            id = doc.id,
            userId = doc.getString("userId") ?: "",
            customerName = doc.getString("customerName") ?: "",
            customerPhone = doc.getString("customerPhone") ?: "",
            district = doc.getString("district") ?: "",
            upazila = doc.getString("upazila") ?: "",
            area = doc.getString("area") ?: "",
            addressDetails = doc.getString("addressDetails") ?: "",
            items = rawItems,
            subtotalBdt = (doc.get("subtotalBdt") as? Number)?.toLong() ?: 0L,
            deliveryFeeBdt = (doc.get("deliveryFeeBdt") as? Number)?.toLong() ?: 0L,
            totalBdt = (doc.get("totalBdt") as? Number)?.toLong() ?: 0L,
            paymentMethod = doc.getString("paymentMethod") ?: "COD",
            paymentStatus = doc.getString("paymentStatus") ?: "PENDING",
            paymentTxnId = doc.getString("paymentTxnId") ?: "",
            status = doc.getString("status") ?: "PLACED",
            orderNote = doc.getString("orderNote") ?: "",
            estimatedMinutes = (doc.get("estimatedMinutes") as? Number)?.toLong() ?: 25L,
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }
}
