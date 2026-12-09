package kz.kezek.booking.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kz.kezek.booking.data.model.Service
import kz.kezek.booking.data.remote.Fs
import kz.kezek.booking.data.remote.asFlow
import kz.kezek.booking.data.remote.toMap
import kz.kezek.booking.data.remote.toService

class ServiceRepository(private val db: FirebaseFirestore) {

    private fun services(masterId: String) =
        db.collection(Fs.MASTERS).document(masterId).collection(Fs.SERVICES)

    /** Список услуг в реальном времени (для кабинета мастера). */
    fun observeServices(masterId: String): Flow<List<Service>> =
        services(masterId).asFlow().map { snapshot ->
            snapshot.documents.map { it.toService(masterId) }.sortedBy { it.title.lowercase() }
        }

    suspend fun getServices(masterId: String): List<Service> =
        services(masterId).get().await().documents
            .map { it.toService(masterId) }
            .sortedBy { it.title.lowercase() }

    suspend fun getService(masterId: String, serviceId: String): Service? {
        val snapshot = services(masterId).document(serviceId).get().await()
        return if (snapshot.exists()) snapshot.toService(masterId) else null
    }

    suspend fun save(service: Service) {
        if (service.id.isBlank()) {
            services(service.masterId).add(service.toMap()).await()
        } else {
            services(service.masterId).document(service.id).set(service.toMap()).await()
        }
    }

    suspend fun delete(masterId: String, serviceId: String) {
        services(masterId).document(serviceId).delete().await()
    }
}
