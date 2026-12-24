package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LocalPlannerStore
import com.example.data.StudentReminderRepository
import com.example.notifications.ReminderScheduler
import com.example.ui.AppShell
import com.example.ui.theme.StudentReminderTheme
import com.example.util.LocalAppStrings
import com.example.util.ThemeMode
import com.example.util.stringsFor
import com.example.viewmodel.StudentReminderViewModel
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StudentReminderRoot()
        }
    }
}

@Composable
private fun StudentReminderRoot() {
    val viewModel: StudentReminderViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StudentReminderViewModel(
                    repository = StudentReminderRepository(db = db),
                    localStore = LocalPlannerStore(app),
                    reminderScheduler = ReminderScheduler(app),
                )
            }
        },
    )

    val language by viewModel.language.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    StudentReminderTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(LocalAppStrings provides stringsFor(language)) {
            AppShell(viewModel = viewModel)
        }
    }
}
