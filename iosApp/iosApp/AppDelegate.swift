import SharedKit
import UIKit

/// Minimal app delegate.
///
/// SwiftUI apps normally need no delegate, but one is retained for two reasons.
///
/// First, the Kotlin shared module needs an early, well-defined place to install platform hooks
/// before any view loads: Swift must provide the file and bundle implementations that the shared
/// kernel calls, and that has to happen before the first state store is constructed.
///
/// Second, it is the one object UIKit asks for a launch-time orientation mask, which is how the
/// simulator smoke test reaches an iPad in landscape (see below).
///
/// Wired up through `@UIApplicationDelegateAdaptor` in `ArchiveAssistantApp`.
class AppDelegate: NSObject, UIApplicationDelegate {
  func application(
    _ application: UIApplication,
    didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
  ) -> Bool {
    IosPlatformBootstrap.install()
    IosAppBridge.shared.doInit()
    return true
  }

  /// Answers the launch-time orientation mask the simulator smoke test asks for.
  ///
  /// This is the only lever that reaches an iPad in landscape on the CI runner: `simctl` has no
  /// rotation command, `devicectl` has no orientation subcommand, and the Info.plist mask alone is
  /// ignored on iPadOS' resizable-window model (run 40064146914 proved that the expensive way: with
  /// a landscape-only plist the iPad still produced a 2064x2752 portrait image).
  ///
  /// A mask returned from here is consulted before the first frame, so UIKit lays the window out
  /// wide instead of merely allowing a later rotation. Info.plist already allows every orientation,
  /// so the default branch only restores that permissive set.
  func application(
    _ application: UIApplication,
    supportedInterfaceOrientationsFor window: UIWindow?
  ) -> UIInterfaceOrientationMask {
    LaunchOptions.forceLandscape ? .landscape : .all
  }
}
