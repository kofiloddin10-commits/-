package com.example.model

import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MenuCategory(val labelBn: String) {
    CHA("চা ও পানীয়"),
    NASTA("রুটি ও নাশতা"),
    SPECIAL("বাঁশের স্পেশাল");

    companion object {
        fun fromRaw(raw: String?): MenuCategory =
            entries.firstOrNull { it.name == raw } ?: CHA
    }
}

enum class PaymentMethod(val labelBn: String, val subtitleBn: String, val isOnlineGateway: Boolean) {
    COD("ক্যাশ অন ডেলিভারি", "হাতে খাবার পেয়ে নগদ টাকা পরিশোধ", false),
    BKASH("বিকাশ (bKash)", "তাৎক্ষণিক অনলাইন ওয়ালেট পেমেন্ট", true),
    NAGAD("নগদ (Nagad)", "নিরাপদ মোবাইল পেমেন্ট গেটওয়ে", true),
    ROCKET("রকেট (Rocket)", "DBBL মোবাইল ব্যাংকিং পেমেন্ট", true),
    CARD("ডেবিট / ক্রেডিট কার্ড", "Visa, Mastercard অনলাইন পেমেন্ট", true);

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: COD
    }
}

enum class PaymentStatus(val labelBn: String) {
    PENDING("বকেয়া (COD)"),
    PAID("পরিশোধিত");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class OrderStatus(val labelBn: String, val stepIndex: Int) {
    PLACED("অর্ডার গৃহীত", 0),
    PREPARING("প্রস্তুত হচ্ছে", 1),
    ON_THE_WAY("রাইডার পথে", 2),
    DELIVERED("ডেলিভারি সম্পন্ন", 3),
    CANCELLED("বাতিল", -1);

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PLACED
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phoneNumber: String = "",
    val phoneVerified: Boolean = false,
    val district: String = "ঢাকা",
    val upazila: String = "ধানমন্ডি",
    val area: String = "",
    val addressDetails: String = "",
    val email: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "fullName" to fullName.trim(),
            "phoneNumber" to phoneNumber.trim(),
            "phoneVerified" to phoneVerified,
            "district" to district.trim(),
            "upazila" to upazila.trim(),
            "area" to area.trim(),
            "addressDetails" to addressDetails.trim().ifBlank { null },
            "email" to email.trim().ifBlank { null },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toUpdateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "fullName" to fullName.trim(),
            "phoneNumber" to phoneNumber.trim(),
            "phoneVerified" to phoneVerified,
            "district" to district.trim(),
            "upazila" to upazila.trim(),
            "area" to area.trim(),
            "addressDetails" to addressDetails.trim(),
            "email" to email.trim().ifBlank { null },
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class MenuItem(
    @DocumentId val id: String = "",
    val nameBn: String = "",
    val nameEn: String = "",
    val category: String = MenuCategory.CHA.name,
    val description: String = "",
    val priceBdt: Long = 0L,
    val imageKey: String = "img_malai_cha",
    val available: Boolean = true,
    val popular: Boolean = false,
    val prepMinutes: Long = 10L,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): MenuCategory = MenuCategory.fromRaw(category)

    fun toCreateMap(adminUid: String): Map<String, Any> = mapOf(
        "nameBn" to nameBn.trim(),
        "nameEn" to nameEn.trim(),
        "category" to category,
        "description" to description.trim(),
        "priceBdt" to priceBdt,
        "imageKey" to imageKey,
        "available" to available,
        "popular" to popular,
        "prepMinutes" to prepMinutes.coerceIn(1L, 180L),
        "updatedBy" to adminUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(adminUid: String): Map<String, Any> = mapOf(
        "nameBn" to nameBn.trim(),
        "nameEn" to nameEn.trim(),
        "category" to category,
        "description" to description.trim(),
        "priceBdt" to priceBdt,
        "imageKey" to imageKey,
        "available" to available,
        "popular" to popular,
        "prepMinutes" to prepMinutes.coerceIn(1L, 180L),
        "updatedBy" to adminUid,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class OrderItem(
    val itemId: String = "",
    val nameBn: String = "",
    val priceBdt: Long = 0L,
    val quantity: Long = 1L,
    val imageKey: String = "img_malai_cha"
) {
    fun toMap(): Map<String, Any> = mapOf(
        "itemId" to itemId,
        "nameBn" to nameBn,
        "priceBdt" to priceBdt,
        "quantity" to quantity,
        "imageKey" to imageKey
    )
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val district: String = "",
    val upazila: String = "",
    val area: String = "",
    val addressDetails: String = "",
    val items: List<OrderItem> = emptyList(),
    val subtotalBdt: Long = 0L,
    val deliveryFeeBdt: Long = 0L,
    val totalBdt: Long = 0L,
    val paymentMethod: String = PaymentMethod.COD.name,
    val paymentStatus: String = PaymentStatus.PENDING.name,
    val paymentTxnId: String = "",
    val status: String = OrderStatus.PLACED.name,
    val orderNote: String = "",
    val estimatedMinutes: Long = 25L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): OrderStatus = OrderStatus.fromRaw(status)
    fun paymentMethodEnum(): PaymentMethod = PaymentMethod.fromRaw(paymentMethod)
    fun paymentStatusEnum(): PaymentStatus = PaymentStatus.fromRaw(paymentStatus)

    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "customerName" to customerName.trim(),
            "customerPhone" to customerPhone.trim(),
            "district" to district.trim(),
            "upazila" to upazila.trim(),
            "area" to area.trim(),
            "addressDetails" to addressDetails.trim().ifBlank { null },
            "items" to items.map { it.toMap() },
            "subtotalBdt" to subtotalBdt,
            "deliveryFeeBdt" to deliveryFeeBdt,
            "totalBdt" to totalBdt,
            "paymentMethod" to paymentMethod,
            "paymentStatus" to paymentStatus,
            "paymentTxnId" to paymentTxnId,
            "status" to OrderStatus.PLACED.name,
            "orderNote" to orderNote.trim().ifBlank { null },
            "estimatedMinutes" to estimatedMinutes.coerceIn(5L, 180L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

data class CartItem(
    val itemId: String,
    val nameBn: String,
    val priceBdt: Long,
    val quantity: Int,
    val imageKey: String
)

fun drawableResForImageKey(imageKey: String): Int = when (imageKey) {
    "img_malai_cha" -> R.drawable.img_malai_cha
    "img_dudh_cha" -> R.drawable.img_dudh_cha
    "img_malai_ruti" -> R.drawable.img_malai_ruti
    "img_hero_banner" -> R.drawable.img_hero_banner
    else -> R.drawable.img_malai_cha
}

object DefaultMenuCatalog {
    val imageOptions = listOf(
        "img_malai_cha" to "মালাই চা",
        "img_dudh_cha" to "দুধ চা",
        "img_malai_ruti" to "মালাই রুটি",
        "img_hero_banner" to "বাঁশের বাড়ি স্পেশাল"
    )

    val signatureItems: List<MenuItem> = listOf(
        MenuItem(
            id = "malai_cha_special",
            nameBn = "স্পেশাল মালাই চা",
            nameEn = "Special Malai Cha",
            category = MenuCategory.CHA.name,
            description = "মাটির কাপে ঘন দুধের সর, পেস্তা ও এলাচের ঘ্রাণে বাঁশের বাড়ির সিগনেচার মালাই চা।",
            priceBdt = 60L,
            imageKey = "img_malai_cha",
            available = true,
            popular = true,
            prepMinutes = 10L
        ),
        MenuItem(
            id = "dudh_cha_classic",
            nameBn = "খাঁটি দুধ চা",
            nameEn = "Classic Dudh Cha",
            category = MenuCategory.CHA.name,
            description = "সিলেটের চা পাতা ও খাঁটি গরুর দুধে ধীর আঁচে জ্বাল দেওয়া ঐতিহ্যবাহী দুধ চা।",
            priceBdt = 35L,
            imageKey = "img_dudh_cha",
            available = true,
            popular = true,
            prepMinutes = 8L
        ),
        MenuItem(
            id = "malai_ruti_bamboo",
            nameBn = "বাঁশের মালাই রুটি",
            nameEn = "Bamboo Malai Ruti",
            category = MenuCategory.NASTA.name,
            description = "মচমচে লেয়ার্ড পরোটা-রুটির ওপর ঘন ক্ষীরসা মালাই ও বাদামের প্রলেপ।",
            priceBdt = 85L,
            imageKey = "img_malai_ruti",
            available = true,
            popular = true,
            prepMinutes = 12L
        ),
        MenuItem(
            id = "tandoori_matir_cha",
            nameBn = "তন্দুরি মাটির চা",
            nameEn = "Tandoori Matir Cha",
            category = MenuCategory.CHA.name,
            description = "কয়লার তাপে পোড়া মাটির ভাঁড়ে ধোঁয়াটে স্বাদের স্পেশাল মশলা দুধ চা।",
            priceBdt = 55L,
            imageKey = "img_dudh_cha",
            available = true,
            popular = false,
            prepMinutes = 12L
        ),
        MenuItem(
            id = "shahi_paratha_dim",
            nameBn = "ঘি পরোটা ও ডিম ভাজি",
            nameEn = "Ghee Paratha & Egg",
            category = MenuCategory.NASTA.name,
            description = "খাঁটি ঘিয়ে ভাজা নরম পরোটা ও কাঁচামরিচ-পেঁয়াজ দেওয়া ডিম পোঁচ।",
            priceBdt = 75L,
            imageKey = "img_malai_ruti",
            available = true,
            popular = false,
            prepMinutes = 15L
        ),
        MenuItem(
            id = "bamboo_biryani_combo",
            nameBn = "বাঁশের হাঁড়ি চিকেন বিরিয়ানি",
            nameEn = "Bamboo Handi Biryani",
            category = MenuCategory.SPECIAL.name,
            description = "বাঁশের চোঙে দমে রান্না করা সুগন্ধি চিনিগুঁড়া চাল ও দেশি মুরগির স্পেশাল বিরিয়ানি।",
            priceBdt = 240L,
            imageKey = "img_hero_banner",
            available = true,
            popular = true,
            prepMinutes = 25L
        ),
        MenuItem(
            id = "cha_ruti_adda_combo",
            nameBn = "আড্ডা কম্বো (২ মালাই চা + ২ মালাই রুটি)",
            nameEn = "Adda Combo",
            category = MenuCategory.SPECIAL.name,
            description = "বন্ধুদের আড্ডা বা পরিবারের বিকেলের নাস্তার জন্য সেরা সাশ্রয়ী কম্বো প্যাক।",
            priceBdt = 260L,
            imageKey = "img_hero_banner",
            available = true,
            popular = true,
            prepMinutes = 15L
        )
    )
}

object BangladeshLocations {
    const val ADMIN_EMAIL = "kofiloddin10@gmail.com"
    const val ADMIN_VIRTUAL_BD_NUMBER = "01726054249"
    const val ADMIN_VIRTUAL_BD_DISPLAY = "+880 1726-054249"
    const val DEFAULT_ADMIN_PASSWORD = "123456"

    val districtUpazilas: Map<String, List<String>> = linkedMapOf(
        "ঢাকা" to listOf("ধানমন্ডি", "গুলশান", "বনানী", "মিরপুর", "উত্তরা", "মোহাম্মদপুর", "মতিঝিল", "সাভার", "কেরানীগঞ্জ"),
        "চট্টগ্রাম" to listOf("কোতোয়ালী", "পাঁচলাইশ", "হালিশহর", "পতেঙ্গা", "আগ্রাবাদ", "সীতাকুণ্ড", "হাটহাজারী"),
        "সিলেট" to listOf("সিলেট সদর", "দক্ষিণ সুরমা", "জৈন্তাপুর", "গোলাপগঞ্জ", "বিয়ানীবাজার"),
        "রাজশাহী" to listOf("বোয়ালিয়া", "মতিহার", "রাজপাড়া", "পবা", "গোদাগাড়ী"),
        "খুলনা" to listOf("খুলনা সদর", "সোনাডাঙ্গা", "খালিশপুর", "দৌলতপুর", "ডুমুরিয়া"),
        "কুমিল্লা" to listOf("কুমিল্লা সদর", "সদর দক্ষিণ", "দাউদকান্দি", "চৌদ্দগ্রাম"),
        "গাজীপুর" to listOf("গাজীপুর সদর", "টঙ্গী", "কালিয়াকৈর", "শ্রীপুর"),
        "নারায়ণগঞ্জ" to listOf("নারায়ণগঞ্জ সদর", "সিদ্ধিরগঞ্জ", "ফতুল্লা", "রূপগঞ্জ"),
        "ময়মনসিংহ" to listOf("ময়মনসিংহ সদর", "ত্রিশাল", "ভালুকা", "মুক্তাগাছা"),
        "বরিশাল" to listOf("বরিশাল সদর", "বাকেরগঞ্জ", "উজিরপুর"),
        "রংপুর" to listOf("রংপুর সদর", "মিঠাপুকুর", "পীরগঞ্জ")
    )

    val districtCoordinates: Map<String, Pair<Double, Double>> = mapOf(
        "ঢাকা" to (23.8103 to 90.4125),
        "চট্টগ্রাম" to (22.3569 to 91.7832),
        "সিলেট" to (24.8949 to 91.8687),
        "রাজশাহী" to (24.3745 to 88.6042),
        "খুলনা" to (22.8456 to 89.5403),
        "কুমিল্লা" to (23.4607 to 91.1809),
        "গাজীপুর" to (24.0023 to 90.4264),
        "নারায়ণগঞ্জ" to (23.6238 to 90.5000),
        "ময়মনসিংহ" to (24.7471 to 90.4203),
        "বরিশাল" to (22.7010 to 90.3535),
        "রংপুর" to (25.7439 to 89.2752)
    )

    fun isValidBangladeshiMobile(phone: String): Boolean {
        val cleaned = phone.replace(Regex("[\\s\\-]"), "")
        return Regex("^(?:\\+?88)?01[3-9]\\d{8}$").matches(cleaned)
    }

    fun normalizeBangladeshiMobile(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return when {
            digits.startsWith("8801") && digits.length == 13 -> digits.substring(2)
            else -> digits
        }
    }

    fun hashAdminPassword(rawPassword: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(rawPassword.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}

@Keep
@IgnoreExtraProperties
data class AdminSettings(
    @DocumentId val id: String = "",
    val adminPhone: String = BangladeshLocations.ADMIN_VIRTUAL_BD_NUMBER,
    val passwordHash: String = BangladeshLocations.hashAdminPassword(BangladeshLocations.DEFAULT_ADMIN_PASSWORD),
    val customPasswordSet: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(adminUid: String): Map<String, Any> = mapOf(
        "adminPhone" to adminPhone,
        "passwordHash" to passwordHash,
        "customPasswordSet" to customPasswordSet,
        "updatedBy" to adminUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(adminUid: String): Map<String, Any> = mapOf(
        "adminPhone" to adminPhone,
        "passwordHash" to passwordHash,
        "customPasswordSet" to customPasswordSet,
        "updatedBy" to adminUid,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
