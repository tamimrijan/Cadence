package com.cadence.planner

import android.app.Application
import android.content.Context
import com.cadence.planner.data.AcademicRepository
import com.cadence.planner.data.CadenceDatabase
import com.cadence.planner.data.SettingsRepository
import com.cadence.planner.notifications.NotificationChannels
import com.cadence.planner.notifications.ReminderScheduler
import com.cadence.planner.widget.WidgetUpdater

class CadenceApp : Application() {

    val database: CadenceDatabase by lazy { CadenceDatabase(this) }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(this) {
            syncBackgroundHooks()
        }
    }

    val academicRepository: AcademicRepository by lazy {
        AcademicRepository(database) {
            syncBackgroundHooks()
        }
    }

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureCreated(this)
    }

    fun syncBackgroundHooks() {
        ReminderScheduler.rescheduleAll(
            context = this,
            tasks = academicRepository.tasks.value,
            settings = settingsRepository.settings.value,
        )
        WidgetUpdater.refreshAll(this)
    }
}

val Context.graph: CadenceApp
    get() = applicationContext as CadenceApp
