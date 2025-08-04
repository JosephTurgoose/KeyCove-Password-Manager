package com.josephturgoose.keycovepasswordmanager

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.core.content.edit
import javax.crypto.SecretKey
import javax.crypto.KeyGenerator
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import java.security.SecureRandom
import android.util.Base64
import android.widget.TextView
import androidx.core.content.ContextCompat
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec



class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // Set Dark mode to false at the beginning.  This variable is meant to be unused.
        val isDarkMode = getSharedPreferences("settings", MODE_PRIVATE).getBoolean("isDarkMode", false)
        getSharedPreferences("settings", MODE_PRIVATE).edit().putBoolean("isDarkMode", false).apply()

        // Main code
        val prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE) //Create storage on device for variables
        val input = findViewById<EditText>(R.id.masterPassInput) //Get User Login input
        val confirmInput = findViewById<EditText>(R.id.confirmMasterPass) //Get confirmed input value
        val logInButton = findViewById<Button>(R.id.loginButton) //Get login button
        val masterPassText = findViewById<TextView>(R.id.MasterPassText)

        if (prefs.getString("master_password", null) != null) {
            confirmInput.visibility = EditText.GONE // Hide Confirm password box after masterpass is set
            masterPassText.setText("Enter your master password to log into the app.")
        }

        logInButton.setOnClickListener { //When you click the login button
            val savedPassword = prefs.getString("master_password", null) //Store masterpassword in the prefs
            val userInput = input.text.toString()
            val confirmText = confirmInput.text.toString()

            if (savedPassword == null) { //Save Master Password if one does not exist
                if (userInput != confirmText) {
                    Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show()
                } else if (isPasswordSecure(userInput)) { //Check password security level
                    val newSalt = ByteArray(16).also { SecureRandom().nextBytes(it) } // Create a salt (random data) when creating the password
                    val encodedSalt = Base64.encodeToString(newSalt, Base64.NO_WRAP) // Save the salt encoded to a string
                    prefs.edit() { // Store this data in the user's system
                        //putString("master_password", userInput)
                        val passwordHash = CryptoHelper.hashPassword(userInput, newSalt)
                        putString("master_password", passwordHash)
                        putString("encryption_salt", encodedSalt)
                        putBoolean("encryption_disabled", false)
                    }
                    CryptoKeyStore.key = CryptoHelper.deriveKeyFromPassword(userInput, newSalt)
                    val keyBytes = CryptoKeyStore.key?.encoded
                    val keyBase64 = if (keyBytes != null) Base64.encodeToString(keyBytes, Base64.NO_WRAP) else "No key"
                    //println("Derived Key from Password: $keyBase64")
                    goToMainPage()
                } else {//Notify user of password requirements
                    val dialog = AlertDialog.Builder(this)
                        .setTitle("Invalid Password")
                        .setMessage("Password must:\n• Be 8+ characters\n• Include upper/lowercase, number, symbol")
                        .setPositiveButton("OK", null)
                        .create()
                    dialog.show()  // Show dialog before modifying buttons
                    val settingsPrefs = getSharedPreferences("settings", MODE_PRIVATE)
                    if (settingsPrefs.getBoolean("isDarkMode", true)) {
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                            .setTextColor(ContextCompat.getColor(this, R.color.white))
                    } else {
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                            .setTextColor(ContextCompat.getColor(this, R.color.black))
                    }
                }
            } else { // password exists
                val encodedSalt = prefs.getString("encryption_salt", null) // This already exists in memory since it is defined above
                val computedHash = CryptoHelper.hashPassword(userInput, Base64.decode(encodedSalt, Base64.NO_WRAP))
                if (computedHash == savedPassword) { //Check password.  If correct, go to main page
                    if (encodedSalt != null) {
                        // enable encryption and decryption
                        val salt = Base64.decode(encodedSalt, Base64.NO_WRAP)
                        CryptoKeyStore.key = CryptoHelper.deriveKeyFromPassword(userInput, salt)
                        val keyBytes = CryptoKeyStore.key?.encoded
                        val keyBase64 = if (keyBytes != null) Base64.encodeToString(keyBytes, Base64.NO_WRAP) else "No key"
                        println("Derived Key from Password: $keyBase64")
                        prefs.edit { putBoolean("encryption_disabled", false) }
                    } else {
                        // disable decryption - all passwords will show random dummy values
                        // fallback: generate dummy key
                        CryptoKeyStore.key = CryptoHelper.generateSecretKey()
                        val keyBytes = CryptoKeyStore.key?.encoded
                        val keyBase64 = if (keyBytes != null) Base64.encodeToString(keyBytes, Base64.NO_WRAP) else "No key"
                        println("Derived Key from Password: $keyBase64")
                        prefs.edit { putBoolean("encryption_disabled", true) }
                    }
                    goToMainPage()
                } else {
                    // Swap passwords for dummies when using the wrong password
                    // Fallback: dummy key and disable encryption
                    CryptoKeyStore.key = CryptoHelper.generateSecretKey()
                    prefs.edit { putBoolean("encryption_disabled", true) }
                    Toast.makeText(this, "Wrong password", Toast.LENGTH_SHORT).show()
                }
            }
            val keyBytes = CryptoKeyStore.key?.encoded
            val keyBase64 = if (keyBytes != null) Base64.encodeToString(keyBytes, Base64.NO_WRAP) else "No key"
            println("SecretKey (Base64): $keyBase64")

        }
    }

    private fun goToMainPage() {
        val intent = Intent(this, MainActivity::class.java)
        intent.putExtra("loggedIn", true)
        startActivity(intent)
        finish() // close this page
    }

    private fun isPasswordSecure(pass: String): Boolean {
        val regex = Regex("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$")
        return regex.matches(pass)
    }
}

object CryptoHelper {
    private const val ALGORITHM = "AES/CBC/PKCS5Padding"
    private const val KEY_SIZE = 256

    fun encrypt(data: String, key: SecretKey): Pair<ByteArray, ByteArray> {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")  // Use PKCS7Padding to match key generation
        cipher.init(Cipher.ENCRYPT_MODE, key) // No IV provided here
        val encrypted = cipher.doFinal(data.toByteArray(Charsets.UTF_8))
        val iv = cipher.iv // Get system-generated IV
        return Pair(encrypted, iv)
    }
    fun decrypt(encryptedData: String, ivString: String, secretKey: SecretKey): String {
        if (ivString.isEmpty()) println("IV string is empty")
        if (encryptedData.isEmpty()) println("Password/Encrypted Data is empty")
        return try {
            val cipher = Cipher.getInstance(ALGORITHM)
            val iv = Base64.decode(ivString, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, IvParameterSpec(iv))
            val decoded = Base64.decode(encryptedData, Base64.NO_WRAP)
            String(cipher.doFinal(decoded), Charsets.UTF_8)
        } catch (e: Exception) {
            // Return gibberish (raw decoded bytes as string)
            val decoded = Base64.decode(encryptedData, Base64.NO_WRAP)
            String(decoded, Charsets.UTF_8)
        }
    }
    fun generateSecretKey(): SecretKey {
        val keyGen = KeyGenerator.getInstance("AES")
        keyGen.init(256)
        return keyGen.generateKey()
    }
    fun deriveKeyFromPassword(password: String, salt: ByteArray): SecretKey {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, 65536, 256)
        val tmp = factory.generateSecret(spec)
        return SecretKeySpec(tmp.encoded, "AES")
    }
    fun hashPassword(password: String, salt: ByteArray): String {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, 65536, 256)
        val hash = factory.generateSecret(spec).encoded
        return Base64.encodeToString(hash, Base64.NO_WRAP)
    }
}

object CryptoKeyStore {
    var key: SecretKey? = null
}

