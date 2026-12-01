package com.pomo

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.NavigationUI
import androidx.navigation.ui.setupWithNavController
import androidx.preference.PreferenceManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.pomo.notifications.AlertsNotifier
import com.pomo.service.PomodoroService
import com.pomo.service.PomodoroServiceStarter
import com.pomo.ui.TimerFragment
import com.pomo.ui.theme.MidnightBackdropBottom
import com.pomo.ui.theme.MidnightBackdropTop
import com.pomo.ui.theme.THEME_MODE_PREF_KEY
import com.pomo.ui.theme.ThemeMode
import com.pomo.ui.theme.pomoColors
import com.pomo.update.ForegroundUpdateCheck
import com.pomo.util.UtilPreferenceManager
import kotlinx.coroutines.launch

public class MainActivity : AppCompatActivity() {
    public var service: PomodoroService? = null
        private set
    public var isBound: Boolean = false
        private set

    public lateinit var prefs: UtilPreferenceManager
        private set

    private lateinit var navView: BottomNavigationView
    private val alertsNotifier: AlertsNotifier by lazy { AlertsNotifier(this) }
    private val foregroundUpdateCheck = ForegroundUpdateCheck()

    // Held as a field: SharedPreferences keeps listeners weakly.
    private val themePrefListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == THEME_MODE_PREF_KEY) applyThemeChrome()
        }

    private val connection =
        object : ServiceConnection {
            override fun onServiceConnected(
                name: ComponentName,
                binder: IBinder,
            ) {
                Log.i(TAG, "PomodoroService connected: ${name.flattenToShortString()}")
                val localBinder = binder as PomodoroService.LocalBinder
                service = localBinder.service
                isBound = true
                updateCurrentFragment()
            }

            override fun onServiceDisconnected(name: ComponentName) {
                Log.w(TAG, "PomodoroService disconnected: ${name.flattenToShortString()}")
                isBound = false
                service = null
            }
        }

    private val stateReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context,
                intent: Intent,
            ) {
                updateCurrentFragment()
                refreshProfileBadge()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.i(
            TAG,
            "MainActivity created. sdk=${Build.VERSION.SDK_INT}, release=${Build.VERSION.RELEASE}, " +
                "manufacturer=${Build.MANUFACTURER}, model=${Build.MODEL}, version=${BuildConfig.VERSION_NAME}",
        )
        setContentView(R.layout.activity_main)

        prefs = UtilPreferenceManager(this)

        // Setup Navigation
        val navHostFragment =
            supportFragmentManager
                .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        navView = findViewById(R.id.nav_view)
        navView.setupWithNavController(navController)
        val bottomNavDestinationIds =
            (0 until navView.menu.size()).map { index -> navView.menu.getItem(index).itemId }.toSet()
        // Detail pages (Settings, Release notes, About, Achievements) hide the bar;
        // they are tasks with a back exit, not top-level destinations.
        navController.addOnDestinationChangedListener { _, destination, _ ->
            navView.visibility =
                if (destination.id in bottomNavDestinationIds) View.VISIBLE else View.GONE
        }
        navView.setOnItemSelectedListener { item ->
            val changedTab = navController.currentDestination?.id != item.itemId
            if (changedTab) {
                navView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            }
            // Do not save a detail page (Settings, Achievements, etc.) as the tab's
            // restorable destination. Returning to a bottom-nav tab should show its root.
            while (navController.currentDestination?.id !in bottomNavDestinationIds) {
                if (!navController.popBackStack()) break
            }
            NavigationUI.onNavDestinationSelected(item, navController)
        }
        navView.setOnItemReselectedListener { }
        applyThemeChrome()
        PreferenceManager.getDefaultSharedPreferences(this)
            .registerOnSharedPreferenceChangeListener(themePrefListener)

        startService()
        requestNotificationPermission()
        handleNavIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNavIntent(intent)
    }

    /** A tapped achievement/update notification carries a nav target; open that screen. */
    private fun handleNavIntent(intent: Intent?) {
        val target = intent?.getStringExtra(AlertsNotifier.EXTRA_NAV_TARGET) ?: return
        // Consume it so a later config change or resume doesn't navigate a second time.
        intent.removeExtra(AlertsNotifier.EXTRA_NAV_TARGET)
        val navController =
            (
                supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as? NavHostFragment
            )?.navController ?: return
        val destination =
            when (target) {
                AlertsNotifier.NAV_TARGET_ACHIEVEMENTS -> R.id.navigation_achievements
                AlertsNotifier.NAV_TARGET_UPDATE -> R.id.navigation_settings
                else -> return
            }
        runCatching { navController.navigate(destination) }
            .onFailure { Log.w(TAG, "Could not open notification target '$target'", it) }
    }

    /**
     * Paints the View-based chrome (bottom nav, window, system bars) from the chosen theme.
     * Compose screens theme themselves; without this the nav bar follows only the system
     * night setting and ignores the Light, Dark and Midnight choices.
     */
    private fun applyThemeChrome() {
        val systemIsDark =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        val colors = prefs.themeMode.pomoColors(systemIsDark)
        val bg = colors.bg.toArgb()
        val midnight = prefs.themeMode == ThemeMode.Midnight
        // Midnight screens sit on a vertical gradient; match each bar to the end it touches.
        val topBar = if (midnight) MidnightBackdropTop.toArgb() else bg
        val bottomBar = if (midnight) MidnightBackdropBottom.toArgb() else bg
        val itemTint =
            ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(colors.focus.toArgb(), colors.onSurfaceMuted.toArgb()),
            )
        navView.setBackgroundColor(bottomBar)
        // Set the label face before the tint: a text appearance carries its own colour.
        val labelStyle =
            if (midnight) {
                R.style.TextAppearance_Pomo_NavLabel_Midnight
            } else {
                R.style.TextAppearance_Pomo_NavLabel
            }
        navView.setItemTextAppearanceActive(labelStyle)
        navView.setItemTextAppearanceInactive(labelStyle)
        navView.itemIconTintList = itemTint
        navView.itemTextColor = itemTint
        navView.itemActiveIndicatorColor = ColorStateList.valueOf(colors.focus.copy(alpha = 0.18f).toArgb())
        window.setBackgroundDrawable(ColorDrawable(bg))
        @Suppress("DEPRECATION")
        window.statusBarColor = topBar
        @Suppress("DEPRECATION")
        window.navigationBarColor = bottomBar
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !colors.isDark
            isAppearanceLightNavigationBars = !colors.isDark
        }
    }

    /** The Achievements page opened, so the member has seen whatever earned the dot; clear it. */
    public fun markAchievementsSeen() {
        prefs.hasUnseenAchievement = false
        refreshProfileBadge()
    }

    private fun refreshProfileBadge() {
        if (!::navView.isInitialized) return
        if (prefs.hasUnseenAchievement) {
            navView.getOrCreateBadge(R.id.navigation_profile)
        } else {
            navView.removeBadge(R.id.navigation_profile)
        }
    }

    private fun maybeCheckForUpdate() {
        if (BuildConfig.APPLICATION_ID != CANONICAL_APPLICATION_ID) return
        lifecycleScope.launch {
            foregroundUpdateCheck.runIfDue(prefs, BuildConfig.VERSION_NAME, alertsNotifier)
        }
    }

    private fun updateCurrentFragment() {
        val service = service ?: return
        lifecycleScope.launch {
            updateCurrentFragment(service.stateSnapshot())
        }
    }

    private fun updateCurrentFragment(state: com.pomo.timer.TimerState) {
        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as? NavHostFragment
        val currentFragment = navHostFragment?.childFragmentManager?.primaryNavigationFragment

        if (currentFragment is TimerFragment) {
            currentFragment.updateUI(state)
        }
    }

    public fun toggleTimer() {
        dispatchTimerCommand("toggle") { toggleTimerBlocking() }
    }

    public fun skipTimer() {
        dispatchTimerCommand("skip") { skipTimerBlocking() }
    }

    public fun resetTimer() {
        dispatchTimerCommand("reset") { resetTimerBlocking() }
    }

    public fun addTime(secondsDelta: Int) {
        dispatchTimerCommand("add_time") { addTimeBlocking(secondsDelta) }
    }

    public fun removeAddedTime(secondsToRemove: Int) {
        dispatchTimerCommand("remove_added_time") { removeAddedTimeBlocking(secondsToRemove) }
    }

    private fun dispatchTimerCommand(
        name: String,
        command: suspend PomodoroService.() -> com.pomo.timer.TimerState,
    ) {
        val boundService = service
        Log.i(TAG, "Timer command requested: $name. isBound=$isBound serviceReady=${boundService != null}")
        if (!isBound || boundService == null) {
            Log.w(TAG, "Ignoring timer command '$name' because PomodoroService is not bound")
            return
        }

        lifecycleScope.launch {
            runCatching { boundService.command() }
                .onSuccess { state ->
                    Log.i(TAG, "Timer command completed in activity: $name status=${state.status}")
                    updateCurrentFragment(state)
                }
                .onFailure { Log.e(TAG, "Timer command failed in activity: $name", it) }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    NOTIFICATION_PERMISSION_REQUEST_CODE,
                )
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // Handle permissions if needed
    }

    private fun startService() {
        val intent = Intent(this, PomodoroService::class.java)
        val started = PomodoroServiceStarter.start(this, intent)
        Log.i(TAG, "PomodoroService start requested. started=$started")

        val bound = bindService(intent, connection, Context.BIND_AUTO_CREATE)
        Log.i(TAG, "PomodoroService bind requested. bound=$bound")
        if (!bound) {
            Log.e(TAG, "PomodoroService bind failed; timer controls will not be available")
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_UP) {
            Log.d(TAG, "Touch up at x=${ev.x.toInt()} y=${ev.y.toInt()}")
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onResume() {
        super.onResume()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(stateReceiver, IntentFilter("com.pomo.STATE_UPDATE"), Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(stateReceiver, IntentFilter("com.pomo.STATE_UPDATE"))
        }

        if (isBound) {
            updateCurrentFragment()
        }
        refreshProfileBadge()
        maybeCheckForUpdate()
    }

    override fun onPause() {
        super.onPause()
        unregisterReceiver(stateReceiver)
    }

    override fun onDestroy() {
        super.onDestroy()
        PreferenceManager.getDefaultSharedPreferences(this)
            .unregisterOnSharedPreferenceChangeListener(themePrefListener)
        if (isBound) {
            unbindService(connection)
            isBound = false
        }
    }

    public companion object {
        private const val TAG: String = "PomoMainActivity"
        private const val NOTIFICATION_PERMISSION_REQUEST_CODE: Int = 1
        private const val CANONICAL_APPLICATION_ID: String = "com.pomo"
    }
}
