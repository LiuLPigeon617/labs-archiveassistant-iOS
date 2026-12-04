package com.lyihub.archiveassistant.platform

import android.content.Context
import android.util.Log
import java.io.File

/** Set once from Application.onCreate; the shared module has no other way to reach a Context. */
object AndroidPlatformContext {
  @Volatile var applicationContext: Context? = null

  fun require(): Context =
    requireNotNull(applicationContext) { "AndroidPlatformContext.applicationContext not set" }
}

actual fun platformLogger(): Logger = AndroidLogger()

actual fun platformFileStore(): PlatformFileStore = AndroidFileStore()

private class AndroidLogger : Logger {
  override fun d(tag: String, message: String) = Log.d(tag, message)

  override fun w(tag: String, message: String) = Log.w(tag, message)

  override fun e(tag: String, message: String, throwable: Throwable?) {
    Log.e(tag, message, throwable)
  }
}

private class AndroidFileStore : PlatformFileStore {
  private val filesDir: File
    get() = AndroidPlatformContext.require().filesDir

  override val itemsDir: String
    get() = File(filesDir, "items").also { it.mkdirs() }.absolutePath

  override val modelsDir: String
    get() = File(filesDir, "models").also { it.mkdirs() }.absolutePath

  override val stateDir: String
    get() = File(filesDir, "state").also { it.mkdirs() }.absolutePath

  override suspend fun exists(path: String): Boolean = File(path).exists()

  override suspend fun writeBytes(path: String, bytes: ByteArray) {
    File(path).also { it.parentFile?.mkdirs() }.writeBytes(bytes)
  }

  override suspend fun readBytes(path: String): ByteArray? =
    File(path).takeIf { it.exists() }?.readBytes()
}

/**
 * Seed assets come from the Compose resource pack rather than `res/raw`, so Android needs no
 * `getIdentifier` lookup any more: the same `composeResources/files` entries are packaged into the
 * Android assets by the resource plugin.
 */
actual class BundledAssetReader {
  actual suspend fun materialize(assetName: String, outputFileName: String): String? =
    materializeBundledAsset(assetName, outputFileName)
}
