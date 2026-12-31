package com.rusmotrim.app

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.rusmotrim.app.data.actors.SmotrimActorsFetcher
import com.rusmotrim.app.data.actors.SmotrimActorsKeyer
import com.rusmotrim.app.data.actors.SmotrimActorsRepository
import com.rusmotrim.app.data.api.SmotrimPlatformRepository
import com.rusmotrim.app.data.diagnostics.AppDebugLog
import com.rusmotrim.app.data.download.LocalFileHttpStreamServer
import com.rusmotrim.app.data.download.SmotrimDownloadManager
import com.rusmotrim.app.data.dune.DuneIpControlClient
import com.rusmotrim.app.data.library.SmotrimUserDatabase
import com.rusmotrim.app.data.settings.SmotrimSettingsRepository
import com.rusmotrim.app.data.update.SmotrimAppUpdater
import com.rusmotrim.app.desktop.DesktopContextHolder
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

class SmotrimContainer(application: Application) {
    val settingsRepository = SmotrimSettingsRepository(application)
    val userDatabase = SmotrimUserDatabase(application)
    val apiRepository = SmotrimPlatformRepository()
    val actorsRepository = SmotrimActorsRepository(application)
    val appUpdater = SmotrimAppUpdater(application)
    val duneClient = DuneIpControlClient()
    val localStreamServer = LocalFileHttpStreamServer()
    val downloadManager = SmotrimDownloadManager(
        context = application,
        apiRepository = apiRepository,
        userDatabase = userDatabase,
        settingsRepository = settingsRepository,
    )

    val imageLoader: ImageLoader = run {
        val imgHttp = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", SmotrimPlatformRepository.SMOTRIM_USER_AGENT)
                    .header("Referer", SmotrimPlatformRepository.SMOTRIM_REFERER)
                    .build()
                chain.proceed(req)
            }
            .build()
        ImageLoader.Builder(PlatformContext.INSTANCE)
            .crossfade(false)
            .components {
                add(SmotrimActorsKeyer())
                add(SmotrimActorsFetcher.Factory(actorsRepository, File(application.cacheDir, "actor_thumbs")))
                add(OkHttpNetworkFetcherFactory(callFactory = { imgHttp }))
            }
            .build()
    }
}

class RuSmotrimApp : Application() {
    lateinit var container: SmotrimContainer
        private set

    override fun onCreate() {
        super.onCreate()
        DesktopContextHolder.appInstance = this
        AppDebugLog.init(this)
        container = SmotrimContainer(this)
    }
}
