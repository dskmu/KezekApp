package kz.kezek.booking.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kz.kezek.booking.data.model.User
import kz.kezek.booking.data.remote.Fs
import kz.kezek.booking.data.remote.toUser

class UserRepository(private val db: FirebaseFirestore) {

    suspend fun getUser(uid: String): User? {
        val snapshot = db.collection(Fs.USERS).document(uid).get().await()
        return if (snapshot.exists()) snapshot.toUser() else null
    }

    suspend fun updateContact(uid: String, name: String, phone: String) {
        db.collection(Fs.USERS).document(uid)
            .update(mapOf("name" to name, "phone" to phone))
            .await()
    }
}
