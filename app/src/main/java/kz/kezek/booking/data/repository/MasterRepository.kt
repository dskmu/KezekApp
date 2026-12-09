package kz.kezek.booking.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import kz.kezek.booking.data.model.MasterProfile
import kz.kezek.booking.data.model.WorkingDay
import kz.kezek.booking.data.remote.Fs
import kz.kezek.booking.data.remote.profileFields
import kz.kezek.booking.data.remote.scheduleFields
import kz.kezek.booking.data.remote.toFirestore
import kz.kezek.booking.data.remote.toMaster

class MasterRepository(private val db: FirebaseFirestore) {

    private val masters get() = db.collection(Fs.MASTERS)

    suspend fun getMaster(id: String): MasterProfile? {
        val snapshot = masters.document(id).get().await()
        return if (snapshot.exists()) snapshot.toMaster() else null
    }

    /**
     * Каталог мастеров. Фильтр по категории и поиск выполняются на устройстве:
     * данных немного, а составные индексы Firestore не понадобятся.
     */
    suspend fun getActiveMasters(): List<MasterProfile> =
        masters.whereEqualTo("active", true).get().await().documents.map { it.toMaster() }

    /**
     * Сохраняет профиль. При первом создании добавляет рейтинг и график по умолчанию.
     * При редактировании меняет только поля профиля (merge), рейтинг не трогает.
     */
    suspend fun saveProfile(profile: MasterProfile, isNew: Boolean) {
        val data = HashMap<String, Any>(profile.profileFields())
        if (isNew) {
            data["ratingSum"] = 0L
            data["ratingCount"] = 0L
            data.putAll(profile.scheduleFields())
        }
        masters.document(profile.id).set(data, SetOptions.merge()).await()
    }

    suspend fun saveSchedule(masterId: String, workingHours: Map<Int, WorkingDay>, daysOff: List<String>) {
        masters.document(masterId)
            .update(mapOf("workingHours" to workingHours.toFirestore(), "daysOff" to daysOff))
            .await()
    }

    /** Имя и телефон мастера дублируются в публичный профиль, если он уже создан. */
    suspend fun updateContact(masterId: String, name: String, phone: String) {
        val ref = masters.document(masterId)
        if (ref.get().await().exists()) {
            ref.update(mapOf("name" to name, "phone" to phone, "searchName" to name.lowercase())).await()
        }
    }
}
