package com.ovelin.space

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.widget.Toast
import kotlin.concurrent.thread
import com.ovelin.space.ui.SharedGallery
import kotlinx.coroutines.runBlocking
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.ovelin.space.data.WorkspaceDatabase
import com.ovelin.space.data.WorkspaceRepository
import com.ovelin.space.engine.BlackBoxEngine
import com.ovelin.space.engine.VirtualizationEngine
import java.io.File
import com.ovelin.space.ui.OvelinSpaceApp
import com.ovelin.space.ui.OvelinSpaceTheme
import com.ovelin.space.location.AtbaraMockLocationProvider

class MainActivity : ComponentActivity() {
    private val dao by lazy { WorkspaceDatabase.getInstance(applicationContext).workspaceDao() }
    private val repository by lazy { WorkspaceRepository(applicationContext, dao) }
    private val engine: VirtualizationEngine by lazy {
        BlackBoxEngine(applicationContext, dao, File(applicationContext.filesDir, "ovelin-space"))
    }

    private val allFilesAccessLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { }

    private val clonePermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    private val legacyStoragePermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestStorageAccessIfNeeded()
        handleIncomingShare(intent)
        setContent {
            OvelinSpaceTheme {
                OvelinSpaceApp(repository, engine)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShare(intent)
    }

    /** Photos/videos shared to Iskander (from the real gallery or any app) go into the shared gallery. */
    @Suppress("DEPRECATION")
    private fun handleIncomingShare(intent: Intent?) {
        if (intent == null) return
        val uris: List<Uri> = when (intent.action) {
            Intent.ACTION_SEND -> listOfNotNull(intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
            Intent.ACTION_SEND_MULTIPLE -> intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
            else -> return
        }
        // Consume it so a rotation / recreate doesn't import the same files again.
        intent.action = Intent.ACTION_MAIN
        if (uris.isEmpty()) return
        val appContext = applicationContext
        thread(name = "shared-gallery-import") {
            val added = runBlocking { SharedGallery.import(appContext, uris) }
            runOnUiThread {
                Toast.makeText(
                    appContext,
                    "تمت إضافة $added من ${uris.size} إلى المعرض المشترك / Added $added of ${uris.size} to the shared gallery",
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AtbaraMockLocationProvider.restoreIfEnabled(this)
        // The "All files access" grant happens in a separate Settings screen; re-check when the
        // user comes back instead of making them restart the app.
        requestStorageAccessIfNeeded()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()) {
            requestClonePermissionsOnce()
        }
    }

    /**
     * Clones run under this app's identity, so microphone (voice messages), camera and
     * notification permissions are checked against Iskander itself. Asked once, after storage.
     */
    private fun requestClonePermissionsOnce() {
        val prefs = getSharedPreferences("host_prefs", MODE_PRIVATE)
        if (prefs.getBoolean("asked_clone_permissions_v1", false)) return
        val wanted = mutableListOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT >= 33) wanted.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = wanted.filter {
            ContextCompat.checkSelfPermission(this, it) != android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        prefs.edit().putBoolean("asked_clone_permissions_v1", true).apply()
        if (missing.isNotEmpty()) clonePermissionLauncher.launch(missing.toTypedArray())
    }

    /**
     * Every cloned app's gallery picker, "save photo", and "set as profile picture" reads real
     * Android storage permissions checked against THIS app's identity (a clone runs under
     * Iskander's own UID). Without this granted, those always come back empty — not a bug in the
     * cloned app, a missing permission in the host. Asks once; harmless to call repeatedly.
     */
    private fun requestStorageAccessIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                runCatching {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:$packageName"),
                    )
                    allFilesAccessLauncher.launch(intent)
                }.recoverCatching {
                    allFilesAccessLauncher.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                }
            }
        } else {
            val needed = listOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ).filter {
                ContextCompat.checkSelfPermission(this, it) != android.content.pm.PackageManager.PERMISSION_GRANTED
            }
            if (needed.isNotEmpty()) {
                legacyStoragePermissionLauncher.launch(needed.toTypedArray())
            }
        }
    }
}
