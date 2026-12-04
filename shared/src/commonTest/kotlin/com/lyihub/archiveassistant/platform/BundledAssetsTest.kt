package com.lyihub.archiveassistant.platform

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The seed assets moved from `:app/src/main/res` into `commonMain/composeResources/files`, so the
 * names the state store asks for and the files the resource pack ships have to stay identical.
 * `readBundledAsset` runs against the real generated resource loader here, which is what makes
 * these tests catch a renamed or forgotten file rather than just checking a list against itself.
 */
class BundledAssetsTest {
  @Test
  fun resourcePathAlwaysTargetsTheFilesDirectory() {
    assertEquals("files/mock_bill_books_readme.md", bundledAssetPath("mock_bill_books_readme.md"))
  }

  @Test
  fun resourcePathKeepsTheExtension() {
    assertEquals("files/mock_d2l_zh_pytorch.pdf", bundledAssetPath("mock_d2l_zh_pytorch.pdf"))
  }

  @Test
  fun everySeedAssetNameIsUnique() {
    assertEquals(seedAssetNames.size, seedAssetNames.toSet().size)
  }

  @Test
  fun seedAssetsCoverEveryExtensionTheStateStoreNeeds() {
    val extensions = seedAssetNames.map { it.substringAfterLast('.') }.toSet()
    assertEquals(setOf("md", "pdf", "png"), extensions)
  }

  @Test
  fun everySeedAssetIsActuallyBundled() = runTest {
    val missing = seedAssetNames.filter { readBundledAsset(it) == null }
    assertTrue(missing.isEmpty(), "not bundled: $missing")
  }

  @Test
  fun everySeedAssetHasBytes() = runTest {
    seedAssetNames.forEach { name ->
      val bytes = readBundledAsset(name)
      assertNotNull(bytes, "$name resolved to nothing")
      assertTrue(bytes.isNotEmpty(), "$name is empty")
    }
  }

  @Test
  fun anUnknownAssetResolvesToNullInsteadOfThrowing() = runTest {
    assertEquals(null, readBundledAsset("mock_this_file_does_not_exist.md"))
  }
}
