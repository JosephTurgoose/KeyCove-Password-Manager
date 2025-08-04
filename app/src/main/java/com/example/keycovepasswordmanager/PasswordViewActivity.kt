package com.josephturgoose.keycovepasswordmanager

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class PasswordViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getInstance(application).passwordDao()

    fun savePassword(title: String, username: String, password: String, website: String, position: Int, iv: String, tags: String, notes: String) {
        val entry = SavedPasswordEntity(
            title = title,
            username = username,
            password = password,
            website = website,
            position = position,
            iv = iv,
            tags = tags,
            notes = notes
        )

        viewModelScope.launch {
            dao.insert(entry)
        }
    }
}
