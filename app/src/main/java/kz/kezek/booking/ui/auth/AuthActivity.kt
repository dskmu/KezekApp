package kz.kezek.booking.ui.auth

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kz.kezek.booking.databinding.ActivityAuthBinding
import kz.kezek.booking.ui.common.applySystemBarsPadding
import kz.kezek.booking.ui.main.MainActivity

/**
 * Стартовая Activity: заставка, вход и регистрация.
 * Если пользователь уже вошёл, заставка держится, пока грузится профиль,
 * а затем сразу открывается MainActivity.
 */
class AuthActivity : AppCompatActivity() {

    private val viewModel: AuthViewModel by viewModels { AuthViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { viewModel.isCheckingSession }

        enableEdgeToEdge()
        val binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.session.filterNotNull().collect { session ->
                    startActivity(MainActivity.createIntent(this@AuthActivity, session.role, session.needsSetup))
                    finish()
                }
            }
        }
    }
}
