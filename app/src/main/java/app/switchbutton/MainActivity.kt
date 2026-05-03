package app.switchbutton

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import app.switchbutton.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val userManager by lazy { getSystemService(Context.USER_SERVICE) as UserManager }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.openSettings.setOnClickListener {
            val intent = Intent("android.settings.MANAGED_PROFILE_SETTINGS")
            if (intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
            } else {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }

        binding.requestHomeRole.setOnClickListener { requestHomeRole() }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val workUser = findWorkProfile()
        if (workUser == null) {
            binding.status.text = getString(R.string.status_no_work_profile)
            binding.toggle.isEnabled = false
            binding.toggle.setOnCheckedChangeListener(null)
            binding.toggle.isChecked = false
            return
        }

        val quiet = userManager.isQuietModeEnabled(workUser)
        binding.toggle.setOnCheckedChangeListener(null)
        binding.toggle.isChecked = !quiet
        binding.toggle.isEnabled = true
        binding.status.text = getString(
            if (quiet) R.string.status_disabled else R.string.status_enabled
        )

        binding.toggle.setOnCheckedChangeListener { _, isChecked ->
            val targetQuiet = !isChecked
            try {
                val changed = userManager.requestQuietModeEnabled(targetQuiet, workUser)
                if (!changed) {
                    Toast.makeText(
                        this,
                        R.string.toast_credential_required,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: SecurityException) {
                Toast.makeText(this, R.string.toast_need_launcher, Toast.LENGTH_LONG).show()
                refresh()
            }
        }
    }

    private fun findWorkProfile(): UserHandle? {
        val me = Process.myUserHandle()
        return userManager.userProfiles.firstOrNull { it != me }
    }

    private fun requestHomeRole() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            return
        }
        val rm = getSystemService(RoleManager::class.java)
        if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
            if (rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                Toast.makeText(this, R.string.toast_already_launcher, Toast.LENGTH_SHORT).show()
                return
            }
            startActivity(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
        } else {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }
    }
}
