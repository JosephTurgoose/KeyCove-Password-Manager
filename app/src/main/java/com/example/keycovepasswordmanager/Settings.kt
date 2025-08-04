package com.josephturgoose.keycovepasswordmanager

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.SwitchCompat
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.navigation.ui.AppBarConfiguration
import com.josephturgoose.keycovepasswordmanager.databinding.ActivitySettingsBinding
import androidx.core.content.edit
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import android.util.Base64
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch


class Settings : AppCompatActivity() {

    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Dark mode switch
        val darkModeSwitch = findViewById<SwitchCompat>(R.id.darkModeSwitch)
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        val currentMode = AppCompatDelegate.getDefaultNightMode()
        darkModeSwitch.isChecked = (currentMode == AppCompatDelegate.MODE_NIGHT_YES)

        darkModeSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("isDarkMode", isChecked).apply()
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES
                else AppCompatDelegate.MODE_NIGHT_NO
            )
            recreate()
        }


        // Back Button
        val toolbar = findViewById<Toolbar>(R.id.topAppBar)
        toolbar.title = "" // No default title
        // Inflate custom_toolbar.xml into the toolbar
        val customView = layoutInflater.inflate(R.layout.custom_toolbar, toolbar, false)
        toolbar.addView(customView)
        // Set click listeners
        val backArrow = customView.findViewById<ImageView>(R.id.backArrow)
        val backText = customView.findViewById<TextView>(R.id.backText)
        val goBack = View.OnClickListener { finish() }
        backArrow.setOnClickListener(goBack)
        backText.setOnClickListener(goBack)


        // Change Master Password
        val currentMasterPass = findViewById<EditText>(R.id.currentMasterPassField)
        val editMasterPass = findViewById<EditText>(R.id.newMasterPassField)
        val confirmMasterPass = findViewById<EditText>(R.id.confirmNewMasterPassField)
        val saveButton = findViewById<Button>(R.id.saveButton)
        val appPrefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE)
        saveButton.setOnClickListener {
            if (editMasterPass.text.toString() == confirmMasterPass.text.toString())
            {   // Password requirements
                val regex = Regex("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$") // Must contain uppercase, lowercase, number, and symbol
                val isValid = regex.containsMatchIn(editMasterPass.text.toString())
                if (isValid == true)
                {
                    val dialog = MaterialAlertDialogBuilder(this)
                        .setTitle("Confirm New Password?")
                        .setMessage("Are you sure you want to change your master password?\nYou will no longer be able to sign in with your old master password.")
                        .setPositiveButton("Yes") { dialog, which ->
                            val currentPassword = currentMasterPass.text.toString()
                            // Check if current password is correct.
                            val storedSalt = appPrefs.getString("encryption_salt", null)
                            val storedHash = appPrefs.getString("master_password", null)
                            val currentSalt = Base64.decode(storedSalt, Base64.NO_WRAP)
                            val computedHash = CryptoHelper.hashPassword(currentPassword, currentSalt)
                            if (computedHash == storedHash) { // password is correct
                                val newPassword = editMasterPass.text.toString()
                                // Derive old and new keys before changing anything
                                val oldKey = CryptoKeyStore.key ?: CryptoHelper.deriveKeyFromPassword(currentPassword, currentSalt)
                                val newKey = CryptoHelper.deriveKeyFromPassword(newPassword, currentSalt)
                                // Update password hash and key
                                appPrefs.edit {
                                    putString("master_password", CryptoHelper.hashPassword(newPassword, currentSalt))
                                    apply()
                                }
                                CryptoKeyStore.key = newKey
                                // Re-encrypt all stored passwords using oldKey -> decrypt, then newKey -> encrypt
                                lifecycleScope.launch {
                                    val db = AppDatabase.getInstance(applicationContext)
                                    val passwordDao = db.passwordDao()
                                    val allPasswords = passwordDao.getAllOnce()
                                    allPasswords.forEach { entry ->
                                        val decrypted = CryptoHelper.decrypt(entry.password, entry.iv, oldKey)
                                        val (newEncrypted, newIv) = CryptoHelper.encrypt(decrypted, newKey)
                                        val updatedEntry = entry.copy(
                                            password = Base64.encodeToString(newEncrypted, Base64.NO_WRAP),
                                            iv = Base64.encodeToString(newIv, Base64.NO_WRAP)
                                        )
                                        passwordDao.updatePassword(updatedEntry)
                                    }
                                    Toast.makeText(this@Settings, "Passwords re-encrypted", Toast.LENGTH_SHORT).show()
                                    finish()
                                }
                            } else { // current password incorrect
                                Toast.makeText(this@Settings, "Incorrect current password", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .setNegativeButton("No", null)
                        .create()
                    dialog.show()  // Show dialog before modifying buttons
                    val prefs = getSharedPreferences("settings", MODE_PRIVATE)
                    if (prefs.getBoolean("isDarkMode", true)) {
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                            .setTextColor(ContextCompat.getColor(this, R.color.white))
                        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                            .setTextColor(ContextCompat.getColor(this, R.color.white))
                    } else {
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                            .setTextColor(ContextCompat.getColor(this, R.color.black))
                        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                            .setTextColor(ContextCompat.getColor(this, R.color.black))
                    }
                }
                else
                {
                    val dialog = AlertDialog.Builder(this)
                        .setTitle("Invalid Password")
                        .setMessage("Password must:\n• Be 8+ characters\n• Include upper/lowercase, number, symbol")
                        .setPositiveButton("OK", null)
                        .create()
                    dialog.show()  // Show dialog before modifying buttons
                    val prefs = getSharedPreferences("settings", MODE_PRIVATE)
                    if (prefs.getBoolean("isDarkMode", true)) {
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                            .setTextColor(ContextCompat.getColor(this, R.color.white))
                    } else {
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                            .setTextColor(ContextCompat.getColor(this, R.color.black))
                    }
                }
            }
            else
            {
                Toast.makeText(this@Settings, "Password fields must match", Toast.LENGTH_SHORT).show()
            }
        } // End of section for changing the master password



    }
}