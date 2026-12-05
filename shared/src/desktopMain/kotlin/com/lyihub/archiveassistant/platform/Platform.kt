package com.lyihub.archiveassistant.platform

import java.io.File

actual fun platformLogger(): Logger = JvmLogger()

actual fun platformFileStore(): PlatformFileStore = JvmFileStore()

private class JvmLogger : Logger {
  override fun d(tag: String, message: String) = println("[$tag] D: $message")

  override fun w(tag: String, message: String) = println("[$tag] W: $message")

  override fun e(tag: String, message: String, throwable: Throwable?) {
    println("[$tag] E: $message ${throwable?.message.orEmpty()}")
  }
}

/** JVM target exists for compile verification and unit tests; storage is rooted in a temp dir. */
private class JvmFileStore : PlatformFileStore {
  private val root: File = File(System.getProperty("java.io.tmpdir"), "archiveassistant").also {
    it.mkdirs()
  }

  override val itemsDir: String
    get() = File(root, "items").also { it.mkdirs() }.absolutePath

  override val modelsDir: String
    get() = File(root, "models").also { it.mkdirs() }.absolutePath

  override val stateDir: String
    get() = File(root, "state").also { it.mkdirs() }.absolutePath

  override suspend fun exists(path: String): Boolean = File(path).exists()

  override suspend fun writeBytes(path: String, bytes: ByteArray) {
    File(path).also { it.parentFile?.mkdirs() }.writeBytes(bytes)
  }

  override suspend fun readBytes(path: String): ByteArray? =
    File(path).takeIf { it.exists() }?.readBytes()
}

/**
 * JVM has no app bundle; the Compose resource plugin puts `composeResources/files` on the classpath,
 * so the shared reader finds the same seed assets the packaged targets do.
 */
actual class BundledAssetReader {
  actual suspend fun materialize(assetName: String, outputFileName: String): String? =
    materializeBundledAsset(assetName, outputFileName)
}
