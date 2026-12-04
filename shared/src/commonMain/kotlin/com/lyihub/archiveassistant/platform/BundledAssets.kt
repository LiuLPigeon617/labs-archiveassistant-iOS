package com.lyihub.archiveassistant.platform

import juheshiyi.shared.generated.resources.Res

/**
 * The seed assets the archive ships with, in the names the state store asks for.
 *
 * The Android build kept these in `res/raw` (documents) and `res/drawable` (the five screenshots),
 * which is why the state store carried a raw/drawable discriminator. Both kinds now live in
 * `commonMain/composeResources/files`, so the discriminator is gone and this list is the single
 * source of truth for what has to be present.
 *
 * Kept next to [readBundledAsset] because `commonTest` asserts every name here actually resolves;
 * adding a name to the state-store mapping without adding the file fails the build instead of
 * silently leaving an item with no content.
 */
internal val seedAssetNames: List<String> =
  listOf(
    "mock_ai_hackathon_rules.md",
    "mock_ai_health_vault_readme_cn.md",
    "mock_alipay_sticker_noise.png",
    "mock_alipay_wechat_finance.md",
    "mock_bill_books_readme.md",
    "mock_bill_filter_rules.md",
    "mock_cloud_api_bill.png",
    "mock_d2l_zh_pytorch.pdf",
    "mock_gb_19152_2025_headlamp.pdf",
    "mock_hdr_color_management_notes.md",
    "mock_health_coach_readme.md",
    "mock_low_confidence_quarantine.md",
    "mock_nvidia_blackwell_architecture.pdf",
    "mock_pumpkin_book.pdf",
    "mock_smartwatch_weekly_health.png",
    "mock_studio_quarterly_budget.md",
    "mock_studio_team_roster.md",
    "mock_supplier_contact_card.png",
    "mock_switch_transformer_moe.pdf",
    "mock_vivo_x_fold_video_script.md",
    "mock_xiaoka_health_agent_readme.md",
    "mock_zep_memory_prompt_notes.md",
    "transformer_architecture.png",
  )

/** Where [assetName] lives inside the Compose resource pack. */
internal fun bundledAssetPath(assetName: String): String = "files/$assetName"

/**
 * Reads one seed asset out of the Compose Multiplatform resource pack.
 *
 * The resource plugin compiles `composeResources/files` into every target — Android assets, the iOS
 * app bundle and the JVM classpath — so one lookup replaces the three platform-specific ones that
 * `getIdentifier`, `Bundle.main` and `classLoader` used to need.
 *
 * Returns null when the asset is not bundled. A missing seed asset must degrade to "the item keeps
 * its existing source", never crash the launch path that materialises them.
 */
internal suspend fun readBundledAsset(assetName: String): ByteArray? =
  try {
    Res.readBytes(bundledAssetPath(assetName))
  } catch (error: Exception) {
    // MissingResourceException is an Exception; the reader contract is "null, not throw".
    null
  }

/**
 * Copies a bundled seed asset into the items directory under [outputFileName], unless it is already
 * there.
 *
 * Shared by every target so the copy rule — idempotent, and a no-op when the platform has nowhere to
 * persist — is written once instead of three times.
 */
internal suspend fun materializeBundledAsset(
  assetName: String,
  outputFileName: String,
): String? {
  val store = platformFileStore()
  if (store.itemsDir.isBlank()) return null

  val destination = "${store.itemsDir}/$outputFileName"
  if (store.exists(destination)) return destination

  val bytes = readBundledAsset(assetName) ?: return null
  store.writeBytes(destination, bytes)
  return destination
}
