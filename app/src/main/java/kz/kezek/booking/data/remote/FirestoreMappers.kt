package kz.kezek.booking.data.remote

import com.google.firebase.firestore.DocumentSnapshot
import kz.kezek.booking.data.model.Booking
import kz.kezek.booking.data.model.BookingStatus
import kz.kezek.booking.data.model.Category
import kz.kezek.booking.data.model.MasterProfile
import kz.kezek.booking.data.model.Review
import kz.kezek.booking.data.model.Role
import kz.kezek.booking.data.model.Service
import kz.kezek.booking.data.model.TimeInterval
import kz.kezek.booking.data.model.User
import kz.kezek.booking.data.model.WorkingDay

/** Названия коллекций Firestore в одном месте. */
object Fs {
    const val USERS = "users"
    const val MASTERS = "masters"
    const val SERVICES = "services"
    const val BOOKINGS = "bookings"
    const val DAY_SCHEDULES = "daySchedules"
    const val REVIEWS = "reviews"

    fun dayId(masterId: String, date: String): String = "${masterId}_$date"
}

/*
 * Преобразование документов Firestore в модели и обратно выполняется вручную.
 * Так видно, какие поля хранятся в базе, и не нужны пустые конструкторы
 * и аннотации, которых требует автоматический toObject().
 */

private fun DocumentSnapshot.str(field: String): String = getString(field) ?: ""
private fun DocumentSnapshot.int(field: String, default: Int = 0): Int = getLong(field)?.toInt() ?: default
private fun DocumentSnapshot.long(field: String, default: Long = 0L): Long = getLong(field) ?: default
private fun DocumentSnapshot.bool(field: String, default: Boolean = false): Boolean = getBoolean(field) ?: default

// ---------- User ----------

fun DocumentSnapshot.toUser(): User = User(
    uid = id,
    name = str("name"),
    phone = str("phone"),
    email = str("email"),
    role = Role.from(getString("role")),
    createdAt = long("createdAt")
)

fun User.toMap(): Map<String, Any> = mapOf(
    "name" to name,
    "phone" to phone,
    "email" to email,
    "role" to role.name,
    "createdAt" to createdAt
)

// ---------- Master ----------

fun DocumentSnapshot.toMaster(): MasterProfile {
    val rawHours = get("workingHours") as? Map<*, *>
    val hours: Map<Int, WorkingDay> = if (rawHours == null) {
        WorkingDay.defaultWeek()
    } else {
        (1..7).associateWith { day ->
            val m = rawHours[day.toString()] as? Map<*, *>
            if (m == null) {
                WorkingDay(false, 10 * 60, 16 * 60)
            } else {
                WorkingDay(
                    enabled = m["enabled"] as? Boolean ?: false,
                    startMin = (m["start"] as? Number)?.toInt() ?: (9 * 60),
                    endMin = (m["end"] as? Number)?.toInt() ?: (18 * 60)
                )
            }
        }
    }
    val daysOff = (get("daysOff") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
    return MasterProfile(
        id = id,
        name = str("name"),
        phone = str("phone"),
        category = Category.from(getString("category")),
        description = str("description"),
        address = str("address"),
        slotStep = int("slotStep", 30),
        workingHours = hours,
        daysOff = daysOff,
        ratingSum = long("ratingSum"),
        ratingCount = long("ratingCount"),
        active = bool("active", true)
    )
}

/** Поля профиля, которые мастер редактирует сам (без рейтинга). */
fun MasterProfile.profileFields(): Map<String, Any> = mapOf(
    "name" to name,
    "phone" to phone,
    "category" to category.name,
    "description" to description,
    "address" to address,
    "slotStep" to slotStep,
    "active" to active,
    "searchName" to name.lowercase()
)

fun MasterProfile.scheduleFields(): Map<String, Any> = mapOf(
    "workingHours" to workingHours.toFirestore(),
    "daysOff" to daysOff
)

fun Map<Int, WorkingDay>.toFirestore(): Map<String, Any> = entries.associate { (day, wd) ->
    day.toString() to mapOf("enabled" to wd.enabled, "start" to wd.startMin, "end" to wd.endMin)
}

// ---------- Service ----------

fun DocumentSnapshot.toService(masterId: String): Service = Service(
    id = id,
    masterId = masterId,
    title = str("title"),
    durationMin = int("durationMin", 30),
    price = long("price"),
    active = bool("active", true)
)

fun Service.toMap(): Map<String, Any> = mapOf(
    "title" to title,
    "durationMin" to durationMin,
    "price" to price,
    "active" to active
)

// ---------- Booking ----------

fun DocumentSnapshot.toBooking(): Booking = Booking(
    id = id,
    clientId = str("clientId"),
    clientName = str("clientName"),
    clientPhone = str("clientPhone"),
    masterId = str("masterId"),
    masterName = str("masterName"),
    masterPhone = str("masterPhone"),
    masterAddress = str("masterAddress"),
    serviceId = str("serviceId"),
    serviceTitle = str("serviceTitle"),
    price = long("price"),
    durationMin = int("durationMin"),
    date = str("date"),
    startMin = int("startMin"),
    endMin = int("endMin"),
    startAtMillis = long("startAtMillis"),
    status = BookingStatus.from(getString("status")),
    cancelledBy = str("cancelledBy"),
    cancelReason = str("cancelReason"),
    reviewed = bool("reviewed"),
    createdAt = long("createdAt")
)

fun Booking.toMap(): Map<String, Any> = mapOf(
    "clientId" to clientId,
    "clientName" to clientName,
    "clientPhone" to clientPhone,
    "masterId" to masterId,
    "masterName" to masterName,
    "masterPhone" to masterPhone,
    "masterAddress" to masterAddress,
    "serviceId" to serviceId,
    "serviceTitle" to serviceTitle,
    "price" to price,
    "durationMin" to durationMin,
    "date" to date,
    "startMin" to startMin,
    "endMin" to endMin,
    "startAtMillis" to startAtMillis,
    "status" to status.name,
    "cancelledBy" to cancelledBy,
    "cancelReason" to cancelReason,
    "reviewed" to reviewed,
    "createdAt" to createdAt
)

// ---------- Day schedule ----------

fun DocumentSnapshot.toBusyIntervals(): List<TimeInterval> {
    if (!exists()) return emptyList()
    val raw = get("busy") as? List<*> ?: return emptyList()
    return raw.mapNotNull { item ->
        val m = item as? Map<*, *> ?: return@mapNotNull null
        val start = (m["start"] as? Number)?.toInt() ?: return@mapNotNull null
        val end = (m["end"] as? Number)?.toInt() ?: return@mapNotNull null
        TimeInterval(m["bookingId"] as? String ?: "", start, end)
    }
}

fun TimeInterval.toMap(): Map<String, Any> = mapOf(
    "bookingId" to bookingId,
    "start" to start,
    "end" to end
)

// ---------- Review ----------

fun DocumentSnapshot.toReview(): Review = Review(
    id = id,
    masterId = str("masterId"),
    clientId = str("clientId"),
    clientName = str("clientName"),
    rating = int("rating"),
    text = str("text"),
    createdAt = long("createdAt")
)
