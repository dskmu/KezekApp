package kz.kezek.booking.ui.main

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import kz.kezek.booking.KezekApp
import kz.kezek.booking.R
import kz.kezek.booking.data.model.Role
import kz.kezek.booking.databinding.ActivityMainBinding
import kotlin.math.max

/**
 * Основная Activity после входа. В зависимости от роли подключает
 * граф навигации и нижнее меню клиента или мастера.
 * Все экраны — фрагменты внутри NavHostFragment (single-activity подход).
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private lateinit var appBarConfiguration: AppBarConfiguration

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        val role = Role.from(intent.getStringExtra(EXTRA_ROLE))
        (application as KezekApp).container.currentRole = role

        val navHost = supportFragmentManager.findFragmentById(R.id.navHost) as NavHostFragment
        navController = navHost.navController
        navController.setGraph(if (role == Role.MASTER) R.navigation.master_graph else R.navigation.client_graph)

        binding.bottomNav.menu.clear()
        binding.bottomNav.inflateMenu(if (role == Role.MASTER) R.menu.menu_master else R.menu.menu_client)

        val topLevel = if (role == Role.MASTER) {
            setOf(R.id.masterTodayFragment, R.id.masterScheduleFragment, R.id.servicesFragment, R.id.profileFragment)
        } else {
            setOf(R.id.catalogFragment, R.id.myBookingsFragment, R.id.profileFragment)
        }
        appBarConfiguration = AppBarConfiguration(topLevel)
        setupActionBarWithNavController(navController, appBarConfiguration)
        binding.bottomNav.setupWithNavController(navController)

        // Нижнее меню видно только на главных вкладках.
        navController.addOnDestinationChangedListener { _, destination, _ ->
            binding.bottomNav.isVisible = destination.id in topLevel
            ViewCompat.requestApplyInsets(binding.root)
        }
        setupInsets()

        val needsSetup = intent.getBooleanExtra(EXTRA_NEEDS_SETUP, false)
        if (savedInstanceState == null && role == Role.MASTER && needsSetup) {
            navController.navigate(R.id.masterSetupFragment, bundleOf("initial" to true))
        }
        if (role == Role.CLIENT) requestNotificationPermission()
    }

    private fun setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            // Когда нижнее меню видно, оно само добавляет отступ под панель навигации.
            val bottom = if (binding.bottomNav.isVisible) ime.bottom else max(bars.bottom, ime.bottom)
            view.setPadding(bars.left, bars.top, bars.right, bottom)
            insets
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onSupportNavigateUp(): Boolean =
        navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()

    companion object {
        private const val EXTRA_ROLE = "role"
        private const val EXTRA_NEEDS_SETUP = "needs_setup"

        fun createIntent(context: Context, role: Role, needsSetup: Boolean): Intent =
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_ROLE, role.name)
                .putExtra(EXTRA_NEEDS_SETUP, needsSetup)
    }
}
