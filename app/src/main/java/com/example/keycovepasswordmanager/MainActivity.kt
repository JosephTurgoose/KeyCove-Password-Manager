package com.josephturgoose.keycovepasswordmanager
import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import android.content.Intent
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doOnTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import androidx.recyclerview.widget.ItemTouchHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged


private var dataJob: Job? = null

class MainActivity : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView //lateinit mean it will be defined later, rather than when the variable or value is created
    private lateinit var adapter: PasswordAdapter
    companion object {
        var loggedInSession = false
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Tag Searchbar
        val searchBar = findViewById<EditText>(R.id.searchBar)
        searchBar.doOnTextChanged { text, _, _, _ ->
            val tag = text.toString()
            updateFilteredPasswords(tag)
        }

        // Verify login
        loggedInSession = intent.getBooleanExtra("loggedIn", false) || loggedInSession

        // Password Count Limit
        val maxPasswordCount = 1000

        // First Login
        val prefs = getSharedPreferences("MyPrefs", Context.MODE_PRIVATE)
        val firstTime = prefs.getBoolean("firstTimeMain", true)
        if (firstTime) {
            AlertDialog.Builder(this)
                .setTitle("Welcome!")
                .setMessage("This is your password manager.  Tap the + icon to add a new password.\nTap and hold a password, then drag up or down to reorder it")
                .setPositiveButton("OK") { dialog, _ ->
                    dialog.dismiss()
                }
                .show()
            prefs.edit().putBoolean("firstTimeMain", false).apply()
        }

        // Toolbar with + button
        val toolbar: Toolbar = findViewById(R.id.topAppBar)
        setSupportActionBar(toolbar)
        val addButton = findViewById<ImageButton>(R.id.addButton)
        // New Password
        addButton.setOnClickListener {
            if (!loggedInSession) {
                Toast.makeText(this, "Please login correctly", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            lifecycleScope.launch {
                val count = AppDatabase.getInstance(this@MainActivity).passwordDao().countPasswords()
                if (count >= maxPasswordCount) {
                    Toast.makeText(this@MainActivity, "Password limit reached", Toast.LENGTH_SHORT).show()
                } else {
                    val intent = Intent(this@MainActivity, NewPassword::class.java)
                    searchBar.setText("")
                    startActivity(intent)
                }
            }
        }


        // Settings
        val settingsButton = findViewById<ImageButton>(R.id.settingsButton)
        settingsButton.setOnClickListener {
            if (!loggedInSession) {
                Toast.makeText(this, "Please login correctly", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val intent = Intent(this, Settings::class.java)
            searchBar.setText("")
            startActivity(intent)
        }


        recyclerView = findViewById(R.id.passwordRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        val db = AppDatabase.getInstance(this)

        // Initialize adapter with empty list
        adapter = PasswordAdapter(mutableListOf()) { password ->
            //Toast.makeText(this, "Clicked: ${password.title}", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, SavedPassword::class.java).apply {
                putExtra("id", password.id)
                putExtra("passTitle", password.title)
                putExtra("username", password.username)
                putExtra("password", password.password)
                putExtra("website", password.website)
                putExtra("position", password.position)
                putExtra("iv", password.iv)
                putExtra("tags", password.tags)
                putExtra("notes", password.notes)
            }
            searchBar.setText("")
            startActivity(intent)
        }
        recyclerView.adapter = adapter

        // Setup ItemTouchHelper once
        val itemTouchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                val fromPos = viewHolder.adapterPosition
                val toPos = target.adapterPosition
                adapter.moveItem(fromPos, toPos)
                return true
            }
            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                // Not used
            }
            override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
                super.clearView(recyclerView, viewHolder)
                adapter.getPasswordList().forEachIndexed { index, password ->
                    password.position = index
                }
                lifecycleScope.launch {
                    db.passwordDao().updatePasswords(adapter.getPasswordList())
                }
                adapter.notifyDataSetChanged()
                viewHolder.itemView.alpha = 1.0f
                viewHolder.itemView.scaleX = 1.0f
                viewHolder.itemView.scaleY = 1.0f
            }
            override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
                super.onSelectedChanged(viewHolder, actionState)
                if (actionState == ItemTouchHelper.ACTION_STATE_DRAG) {
                    viewHolder?.itemView?.alpha = 0.7f
                    viewHolder?.itemView?.scaleX = 1.05f
                    viewHolder?.itemView?.scaleY = 1.05f
                }
            }
        })
        itemTouchHelper.attachToRecyclerView(recyclerView) //Attach all of this functionality to the recyclerview (list of passwords)
    }

    override fun onResume() {
        super.onResume()
        updateFilteredPasswords("") // load all passwords initially
        val db = AppDatabase.getInstance(this)
        dataJob?.cancel()
        dataJob = lifecycleScope.launch {
            db.passwordDao().getAll()
                .distinctUntilChanged()
                .collect { passwords ->
                    adapter.updateList(passwords)
                }
        }
    }

    private fun updateFilteredPasswords(tag: String) {
        val db = AppDatabase.getInstance(this)
        dataJob?.cancel() // If a previous search is still loading, cancel it
        dataJob = lifecycleScope.launch { // Start coroutine in this file
            if (tag.isBlank()) {
                db.passwordDao().getAll()
                    .collect { adapter.updateList(it) }
            } else {
                db.passwordDao().getPasswordsByTag(tag)
                    .collect { adapter.updateList(it) }
            }
        }
    }



}

