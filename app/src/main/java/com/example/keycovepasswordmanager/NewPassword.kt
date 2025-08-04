package com.josephturgoose.keycovepasswordmanager

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.josephturgoose.keycovepasswordmanager.databinding.ActivityNewPasswordBinding
import android.widget.Button
import android.widget.EditText
import android.view.inputmethod.EditorInfo
import android.content.Context
import android.content.res.ColorStateList
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.util.Base64
import android.util.Log
import androidx.appcompat.widget.Toolbar
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.graphics.Color
import android.text.TextWatcher
import android.widget.ProgressBar
import android.text.Editable


class NewPassword : AppCompatActivity() {

    // private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var binding: ActivityNewPasswordBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNewPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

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


        //main vals
        val passTitle = findViewById<EditText>(R.id.passTitle)
        val username = findViewById<EditText>(R.id.username)
        val password = findViewById<EditText>(R.id.password)
        val website = findViewById<EditText>(R.id.websiteInput)
        val tags = findViewById<EditText>(R.id.tags)
        val notes = findViewById<EditText>(R.id.notes)
        val generatePasswordButton = findViewById<Button>(R.id.generatePassword)
        val saveButton = findViewById<Button>(R.id.saveButton)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val strengthText = findViewById<TextView>(R.id.strengthText)


        // Password Strength Bar
        password.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {} // Leave empty for now
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val passwordString = s.toString()
                val score = calculateStrength(passwordString)
                progressBar.progress = score
                val (text, color) = when {
                    score < 30 -> "Weak" to Color.parseColor("#ED2E28") // red
                    score < 60 -> "Medium" to Color.parseColor("#f4cf2c") // yellow
                    score < 80 -> "Good" to Color.parseColor("#2166F3") // blue
                    else -> "Strong" to Color.parseColor("#309c18") // green
                }
                strengthText.text = "Strength: $text"
                progressBar.progressTintList = ColorStateList.valueOf(color)
            }
            override fun afterTextChanged(s: Editable?) {}
        })


        // Generate Password
        generatePasswordButton.setOnClickListener {
            generatePassword(password)
        }

        // Change keyboard enter button to "done" to stop editing text
        val inputs = listOf(passTitle, username, password, website, tags)
        for (x in inputs)
        {
            x.setOnEditorActionListener { v, actionId, event ->
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    // Hide keyboard and clear focus
                    x.clearFocus()
                    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                    imm.hideSoftInputFromWindow(x.windowToken, 0)
                    true
                } else {
                    false
                }
            }
        }

        val db = AppDatabase.getInstance(this)
        // Save password and add to database
        saveButton.setOnClickListener {
            // Require title and password
            if (passTitle.text.isNullOrBlank() || password.text.isNullOrBlank()) { // Make sure the Title and Password are filled in
                Toast.makeText(this, "Title and password required", Toast.LENGTH_SHORT).show()
            }
            else { // Title and password are filled in
                val db = AppDatabase.getInstance(this)
                lifecycleScope.launch {
                    val maxPos = db.passwordDao().getMaxPosition() ?: -1
                    val key = CryptoKeyStore.key
                    //println("KEY Value IS: $key")
                    if (key != null) {
                        val (encryptedPasswordBytes, ivBytes) = CryptoHelper.encrypt(password.text.toString(), key)
                        println("IV BYTE SIZE ${ivBytes.size}")
                        println("ENCRYPTED PASSWORD BYTES AND IV BYTES: ${encryptedPasswordBytes.joinToString()} ..... ${ivBytes.joinToString()}")
                        val encryptedPassword = Base64.encodeToString(encryptedPasswordBytes, Base64.NO_WRAP)
                        val ivString = Base64.encodeToString(ivBytes, Base64.NO_WRAP)
                        Log.d("EncryptionDebug", "Encrypted Password: $encryptedPassword")
                        Log.d("EncryptionDebug", "IV: $ivString")
                        val passwordEntry = SavedPasswordEntity(
                            title = passTitle.text.toString(),
                            username = username.text.toString(),
                            password = encryptedPassword,
                            website = website.text.toString(),
                            position = maxPos + 1,
                            iv = ivString,
                            tags = tags.text.toString(),
                            notes = notes.text.toString()
                        )
                        db.passwordDao().insert(passwordEntry)
                    }
                    finish() // returns you to the MainActivity screen
                }
            }
        }

        // List all of the saved passwords
        lifecycleScope.launch {
            db.passwordDao().getAll().collect { passwords ->
                // Do stuff with the list of passwords here
                //.makeText(this@NewPassword, "Passwords: ${passwords.size}", Toast.LENGTH_SHORT).show()

            }
        }





    }

    fun generatePassword(passwordField: EditText) {
        val symbols = "!@#$%^&*()-_=+[]{}<>?"
        val numbers = "0123456789"
        val lowercase = "abcdefghijklmnopqrstuvwxyz"
        val uppercase = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val allChars = symbols+numbers+lowercase+uppercase

        val length = (12..25).random() // The password that is generated will have anywhere from 12 to 25 charaters

        // Ensure at least one of each required type
        val passwordChars = mutableListOf<Char>()
        passwordChars += symbols.random()
        passwordChars += numbers.random()
        passwordChars += lowercase.random()
        passwordChars += uppercase.random()

        for (i in 4 until length) // Get the rest of the characters
        {
            passwordChars += allChars.random()
        }

        // Shuffle and combine characters into one password
        passwordChars.shuffle()
        val generatedPassword = passwordChars.joinToString("")

        // Set password text
        passwordField.setText(generatedPassword)
    }

//    fun generateIV(): String {
//        val ivBytes = ByteArray(16) // AES block size is 16 bytes
//        SecureRandom().nextBytes(ivBytes)
//        return Base64.encodeToString(ivBytes, Base64.NO_WRAP)
//    }

}


fun calculateStrength(password: String): Int {
    var score = 0
    score += password.length * 5
    if (password.any { it.isUpperCase() }) score += 10
    if (password.any { it.isLowerCase() }) score += 10
    if (password.any { it.isDigit() }) score += 15
    if (password.any { !it.isLetterOrDigit() }) score += 15 // symbols
    if (password.lowercase().contains("password")) score = 0
    score = score.coerceAtMost(100)
    // Penalize for missing character types
    if (!password.any { it.isLowerCase() }) score -= 10
    if (!password.any { it.isUpperCase() }) score -= 10
    if (!password.any { it.isDigit() }) score -= 10
    if (!password.any { !it.isLetterOrDigit() }) score -= 10
    return score.coerceIn(0, 100)
}