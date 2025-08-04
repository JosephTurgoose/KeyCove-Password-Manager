package com.josephturgoose.keycovepasswordmanager

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.ui.AppBarConfiguration
import com.josephturgoose.keycovepasswordmanager.databinding.ActivitySavedPasswordBinding
import android.widget.TextView
import android.widget.EditText
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import androidx.lifecycle.lifecycleScope
import android.util.Base64
import android.util.Log
import android.view.inputmethod.EditorInfo
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.widget.Toolbar
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.core.content.ContextCompat
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import android.text.method.ScrollingMovementMethod
import android.view.MotionEvent


class SavedPassword : AppCompatActivity() {

    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var binding: ActivitySavedPasswordBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySavedPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val isDarkMode = getSharedPreferences("settings", MODE_PRIVATE).getBoolean("isDarkMode", false)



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
        // Go Back
        backArrow.setOnClickListener(goBack)
        backText.setOnClickListener(goBack)


        // Retrieve data from other activities
        val id = intent.getIntExtra("id", -1) // -1 is default if missing
        val title = intent.getStringExtra("passTitle") ?: ""
        val username = intent.getStringExtra("username") ?: ""
        val password = intent.getStringExtra("password") ?: ""
        val website = intent.getStringExtra("website") ?: ""
        val position = intent.getIntExtra("position", 0)
        val iv = intent.getStringExtra("iv") ?: ""
        val tags = intent.getStringExtra("tags") ?: ""
        val notes = intent.getStringExtra("notes") ?: ""
        // Create Original Password Value
        val originalPassword = SavedPasswordEntity(
            id = id,
            title = title,
            username = username,
            password = password,
            website = website,
            position = position,
            iv = iv,
            tags = tags,
            notes = notes
        )
        // Then show in TextViews:
        binding.passTitle.text = "Title: $title"
        binding.username.text = "Username: $username"
        binding.website.text = "Website: $website"
        binding.tags.text = "Tags: $tags"
        binding.notes.text = "Notes:\n$notes"
        // Password
        val key = CryptoKeyStore.key
        val decryptedPassword = try {
            if (key != null) {
                //println("Using Password: ${password.trim()}, IV: ${iv.trim()}, and KEY: $key")
                CryptoHelper.decrypt(password.trim(), iv.trim(), key)
            } else{
                "Unavailable"
            }
        } catch (e: Exception) {
            Log.e("DecryptionError", "Failure.  Password: $password, IV: $iv, Key: $key", e)
            "Decryption failed"
        }
        binding.password.text = "Password: $decryptedPassword"



        // Get the database to store passwords
        val db = AppDatabase.getInstance(this)

        // Edit password information
        val editPassTitle = findViewById<EditText>(R.id.editPassTitle)
        val editUsername = findViewById<EditText>(R.id.editUsername)
        val editPassword = findViewById<EditText>(R.id.editPassword)
        val editWebsite = findViewById<EditText>(R.id.editWebsite)
        val editTags = findViewById<EditText>(R.id.editTags)
        val editNotes = findViewById<EditText>(R.id.editNotes)
        val deleteButton = findViewById<Button>(R.id.deleteButton)
        val editButton = findViewById<Button>(R.id.editButton)
        val generatePasswordButton = findViewById<Button>(R.id.generatePassword)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val strengthText = findViewById<TextView>(R.id.strengthText)

        // Set horizontal scroll on textviews
        binding.passTitle.setHorizontallyScrolling(true)
        binding.passTitle.setMovementMethod(ScrollingMovementMethod.getInstance())
        binding.username.setHorizontallyScrolling(true)
        binding.username.setMovementMethod(ScrollingMovementMethod.getInstance())
        binding.password.setHorizontallyScrolling(true)
        binding.password.setMovementMethod(ScrollingMovementMethod.getInstance())
        binding.website.setHorizontallyScrolling(true)
        binding.website.setMovementMethod(ScrollingMovementMethod.getInstance())
        binding.tags.setHorizontallyScrolling(true)
        binding.tags.setMovementMethod(ScrollingMovementMethod.getInstance())
        // Fix vertical scrolling
        binding.passTitle.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    v.parent.requestDisallowInterceptTouchEvent(true)
                }
                MotionEvent.ACTION_UP -> {
                    v.parent.requestDisallowInterceptTouchEvent(false)
                    v.performClick() // <-- This fixes the warning
                }
            }
            false
        }
        binding.username.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    v.parent.requestDisallowInterceptTouchEvent(true)
                }
                MotionEvent.ACTION_UP -> {
                    v.parent.requestDisallowInterceptTouchEvent(false)
                    v.performClick() // <-- This fixes the warning
                }
            }
            false
        }
        binding.password.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    v.parent.requestDisallowInterceptTouchEvent(true)
                }
                MotionEvent.ACTION_UP -> {
                    v.parent.requestDisallowInterceptTouchEvent(false)
                    v.performClick() // <-- This fixes the warning
                }
            }
            false
        }
        binding.website.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    v.parent.requestDisallowInterceptTouchEvent(true)
                }
                MotionEvent.ACTION_UP -> {
                    v.parent.requestDisallowInterceptTouchEvent(false)
                    v.performClick() // <-- This fixes the warning
                }
            }
            false
        }
        binding.tags.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    v.parent.requestDisallowInterceptTouchEvent(true)
                }
                MotionEvent.ACTION_UP -> {
                    v.parent.requestDisallowInterceptTouchEvent(false)
                    v.performClick() // <-- This fixes the warning
                }
            }
            false
        }


        // Change keyboard enter button to "done" to stop editing text
        val inputs = listOf(editPassTitle, editUsername, editPassword, editWebsite, editTags)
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

        // Password Strength Bar
        editPassword.addTextChangedListener(object : TextWatcher {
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

        // Fill EditTexts with current values without the prefixes
        binding.editPassTitle.setText(binding.passTitle.text.removePrefix("Title: ").trim())
        binding.editUsername.setText(binding.username.text.removePrefix("Username: ").trim())
        binding.editPassword.setText(binding.password.text.removePrefix("Password: ").trim())
        binding.editWebsite.setText(binding.website.text.removePrefix("Website: ").trim())
        binding.editTags.setText(binding.tags.text.removePrefix("Tags: ").trim())
        binding.editNotes.setText(binding.notes.text.removePrefix("Notes:\n").trim())

        // When editing
        editButton.setOnClickListener {
            if (decryptedPassword == "Decryption failed" || decryptedPassword == "Unavailable") {
                Toast.makeText(this, "Cannot edit: password is unavailable or decryption failed", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            // Show EditTexts
            binding.editPassTitle.visibility = View.VISIBLE
            binding.editUsername.visibility = View.VISIBLE
            binding.editPassword.visibility = View.VISIBLE
            binding.editWebsite.visibility = View.VISIBLE
            binding.editTags.visibility = View.VISIBLE
            binding.editNotes.visibility = View.VISIBLE
            // Hide TextViews
            binding.passTitle.visibility = View.GONE
            binding.username.visibility = View.GONE
            binding.password.visibility = View.GONE
            binding.website.visibility = View.GONE
            binding.tags.visibility = View.GONE
            binding.notes.visibility = View.GONE
            // Hide Edit button, show delete button
            binding.editButton.visibility = View.GONE
            binding.deleteButton.visibility = View.VISIBLE
            // Show Generate Password Button
            generatePasswordButton.visibility = View.VISIBLE
            // Show Progress Bar stuff
            progressBar.visibility = View.VISIBLE
            strengthText.visibility = View.VISIBLE
        }

        // Save edits
        val saveButton = findViewById<Button>(R.id.saveButton)
        saveButton.setOnClickListener {
            if (editPassTitle.text.isNullOrBlank() || editPassword.text.isNullOrBlank()) { // Make sure the Title and Password are filled in
                Toast.makeText(this, "Title and password required", Toast.LENGTH_SHORT).show()
            }
            else {
                val dialog = MaterialAlertDialogBuilder(this)
                    .setTitle("Confirm Save")
                    .setMessage("Are you sure you want to save your changes?")
                    .setPositiveButton("Yes") { dialog, which ->
                        val key = CryptoKeyStore.key
                        if (key != null)
                        {
                            val (encryptedPasswordBytes, ivBytes) = CryptoHelper.encrypt(editPassword.text.toString(), key)
                            val encryptedPassword = Base64.encodeToString(encryptedPasswordBytes, Base64.DEFAULT)
                            val ivString = Base64.encodeToString(ivBytes, Base64.DEFAULT)
                            // Save Logic
                            val updatedPasswordInfo = SavedPasswordEntity(
                                id = originalPassword.id,
                                title = editPassTitle.text.toString(),
                                username = editUsername.text.toString(),
                                password = encryptedPassword,
                                website = editWebsite.text.toString(),
                                position = originalPassword.position,
                                iv = ivString,
                                tags = editTags.text.toString(),
                                notes = editNotes.text.toString()
                            )
                            lifecycleScope.launch {
                                db.passwordDao().updatePassword(updatedPasswordInfo)
                                finish() // Return to main screen
                            }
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
        }


        // Delete password
        deleteButton.setOnClickListener {
            val dialog = MaterialAlertDialogBuilder(this)
                .setTitle("Confirm Delete")
                .setMessage("Are you sure you want to PERMANENTLY DELETE this password?")
                .setPositiveButton("Yes") { dialog, which ->
                    // Delete Logic
                    lifecycleScope.launch {
                        db.passwordDao().delete(originalPassword)
                        setResult(RESULT_OK)
                        finish() // Closes the screen and returns to the main screen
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


        // Generate new password
        generatePasswordButton.setOnClickListener {
            generatePassword(editPassword)
        }
    }



    fun generatePassword(passwordField: EditText) {
        val symbols = "!@#$%^&*()-_=+[]{}<>?"
        val numbers = "0123456789"
        val lowercase = "abcdefghijklmnopqrstuvwxyz"
        val uppercase = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val allChars = symbols+numbers+lowercase+uppercase

        val length = (12..25).random() // The password that is generated will have anywhere from 12 to 22 charaters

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


}///////

// Class for password information
@Entity(tableName = "saved_passwords")
data class SavedPasswordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val username: String,
    val password: String, // Encrypted
    val website: String,
    var position: Int,
    val iv: String, // Encoded Base-64 IV
    val tags: String,
    val notes: String
)

// Password Data Access Object
@Dao
interface PasswordDao {
    @Insert
    suspend fun insert(password: SavedPasswordEntity)

    @Query("SELECT * FROM saved_passwords ORDER BY position ASC")
    fun getAll(): Flow<List<SavedPasswordEntity>> //Flow is asynchronous, so we don't need to use suspend here

    @Update
    suspend fun updatePassword(password: SavedPasswordEntity)

    @Update
    suspend fun updatePasswords(passwords: List<SavedPasswordEntity>)

    @Query("SELECT MAX(position) FROM saved_passwords")
    suspend fun getMaxPosition(): Int?

    @Query("SELECT * FROM saved_passwords WHERE LOWER(tags) LIKE '%' || LOWER(:tag) || '%' ORDER BY position ASC")
    fun getPasswordsByTag(tag: String): Flow<List<SavedPasswordEntity>>

    @Query("SELECT * FROM saved_passwords")
    suspend fun getAllOnce(): List<SavedPasswordEntity>

    @Delete
    suspend fun delete(password: SavedPasswordEntity)

    @Query("SELECT COUNT(*) FROM saved_passwords")
    suspend fun countPasswords(): Int

}