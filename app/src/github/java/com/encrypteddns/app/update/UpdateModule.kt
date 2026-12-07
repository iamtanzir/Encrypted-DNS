package com.encrypteddns.app.update

import com.encrypteddns.app.data.datastore.AppPreferences
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val updateModule = module {
    single<AppUpdateController> {
        GitHubUpdateController(
            context = androidContext(),
            httpClient = get(),
            prefs = get<AppPreferences>(),
            modulePrefix = "app-",
        )
    }
}
