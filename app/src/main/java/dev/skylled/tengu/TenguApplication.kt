package dev.skylled.tengu

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.ImageDecoderDecoder
import dagger.hilt.android.HiltAndroidApp
import dev.skylled.tengu.git.AndroidSystemReader
import timber.log.Timber
import java.io.File

@HiltAndroidApp
class TenguApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()

        // Debug-only logging. Timber is never planted in release, so raw JGit
        // exception text (which may include remote URLs) cannot leak in prod.
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }

        // Make JGit safe inside the Android sandbox before any git call.
        AndroidSystemReader.install(File(filesDir, "jgit-config"))
    }

    /**
     * Coil's singleton image loader, used by the non-markdown image viewer.
     * ImageDecoderDecoder (API 28+) adds animated GIF / WebP support on top of
     * the static formats Coil handles by default.
     */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .components { add(ImageDecoderDecoder.Factory()) }
            .build()
}
