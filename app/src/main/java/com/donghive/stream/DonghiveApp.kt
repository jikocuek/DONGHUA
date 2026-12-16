package com.donghive.stream

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache

/** Coil memakai OkHttp dengan Referer + User-Agent supaya thumbnail tidak diblokir hotlink-protection. */
class DonghiveApp : Application(), ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .okHttpClient {
            Repo.client.newBuilder().addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("Referer", Repo.BASE + "/")
                        .header("User-Agent", Repo.UA)
                        .header("Accept", "image/avif,image/webp,image/*,*/*;q=0.8")
                        .build(),
                )
            }.build()
        }
        .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.25).build() }
        .diskCache { DiskCache.Builder().directory(cacheDir.resolve("img")).maxSizePercent(0.02).build() }
        .crossfade(300)
        .respectCacheHeaders(false)
        .build()
}
