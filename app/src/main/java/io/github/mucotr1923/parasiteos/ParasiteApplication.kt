package io.github.mucotr1923.parasiteos

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import io.github.mucotr1923.parasiteos.work.ShadowWorkScheduler

@HiltAndroidApp
class ParasiteApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Idempotent: keeps the unique periodic purge + weekly report jobs.
        ShadowWorkScheduler.schedule(this)
    }
}
