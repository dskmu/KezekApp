package kz.kezek.booking.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kz.kezek.booking.data.model.Role
import kz.kezek.booking.data.model.User
import kz.kezek.booking.data.remote.Fs
import kz.kezek.booking.data.remote.toMap
import kz.kezek.booking.domain.AppException

/** Регистрация, вход и выход через Firebase Authentication. */
class AuthRepository(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore
) {

    val currentUid: String?
        get() = auth.currentUser?.uid

    fun requireUid(): String = currentUid ?: throw AppException("Сессия истекла. Войдите снова")

    suspend fun login(email: String, password: String): String {
        auth.signInWithEmailAndPassword(email.trim(), password).await()
        return requireUid()
    }

    /**
     * Создаёт аккаунт в Firebase Auth и документ users/{uid}.
     * Если записать профиль не удалось, аккаунт удаляется,
     * чтобы не остался «пустой» пользователь без профиля.
     */
    suspend fun register(name: String, phone: String, email: String, password: String, role: Role): User {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val firebaseUser = result.user ?: throw AppException("Не удалось создать аккаунт")
        val user = User(
            uid = firebaseUser.uid,
            name = name.trim(),
            phone = phone,
            email = email.trim(),
            role = role,
            createdAt = System.currentTimeMillis()
        )
        try {
            db.collection(Fs.USERS).document(user.uid).set(user.toMap()).await()
        } catch (e: Exception) {
            runCatching { firebaseUser.delete().await() }
            throw e
        }
        return user
    }

    suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    fun logout() {
        auth.signOut()
    }
}
