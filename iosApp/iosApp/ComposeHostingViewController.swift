import SharedKit
import SwiftUI
import UIKit

/// Bridges the shared Compose root into SwiftUI.
///
/// This used to render a SwiftUI stand-in, because `SharedKit` exposed no
/// `ComposeUIViewController` factory and the Compose UI had not been migrated into the shared
/// module. `:shared` now ships `IosComposeRoot.makeViewController()`, so the real Compose tree is
/// hosted here.
///
/// Sizing note that will keep mattering as panes land: `ComposeUIViewController` does not report a
/// reliable intrinsic content size, so the view is always pinned with explicit constraints. Relying
/// on self-sizing collapses it to zero height.
///
/// Container note: the controller below is only a container. `ComposeUIViewController` states its
/// own supported orientations, and this module's `Info.plist` allows iPad multitasking, so a
/// container that inherited the default (portrait-only) rules would silently break landscape. The
/// overrides forward to the child instead of hard-coding a set.
///
/// Landscape note: forwarding the orientation mask is not enough on an iPad that allows multiple
/// windows. On iPadOS a mask only says which orientations are *permitted*; the window is sized by
/// the scene geometry, so a portrait window stays 2064x2752 however permissive the mask is. Run
/// 47508073761 proved that the expensive way. The only API that actually asks the window to turn is
/// `UIWindowScene.requestGeometryUpdate(_:)` (iOS 16+), which is why `viewDidAppear` calls it when
/// the smoke test passed `--landscape`.
final class ArchiveComposeHostingViewController: UIViewController {
  private let compose: UIViewController

  init(compose: UIViewController) {
    self.compose = compose
    super.init(nibName: nil, bundle: nil)
  }

  @available(*, unavailable)
  required init?(coder: NSCoder) {
    fatalError("init(coder:) has not been implemented")
  }

  override func viewDidLoad() {
    super.viewDidLoad()

    addChild(compose)
    view.addSubview(compose.view)
    compose.view.translatesAutoresizingMaskIntoConstraints = false
    NSLayoutConstraint.activate([
      compose.view.topAnchor.constraint(equalTo: view.topAnchor),
      compose.view.bottomAnchor.constraint(equalTo: view.bottomAnchor),
      compose.view.leadingAnchor.constraint(equalTo: view.leadingAnchor),
      compose.view.trailingAnchor.constraint(equalTo: view.trailingAnchor),
    ])
    compose.didMove(toParent: self)
  }

  override func viewDidAppear(_ animated: Bool) {
    super.viewDidAppear(animated)
    requestLandscapeIfAsked()
  }

  /// Asks the window scene for a landscape geometry when the smoke test launched with `--landscape`.
  ///
  /// This is deliberately a *request*: the system may refuse it (multitasking rules, a user grab,
  /// a stage-manager layout), which is exactly why the smoke test asserts the captured PNG's width
  /// against its height instead of trusting the launch argument. Nothing in the product calls this
  /// path - it is gated on a debug flag that no shipping code passes.
  private func requestLandscapeIfAsked() {
    guard LaunchOptions.forceLandscape else { return }
    guard let scene = view.window?.windowScene else {
      NSLog("[landscape] no window scene yet; the orientation request cannot be issued.")
      return
    }
    NSLog("[landscape] requesting landscape geometry on %@", scene.session.persistentIdentifier)
    scene.requestGeometryUpdate(.iOS(interfaceOrientations: .landscape)) { error in
      NSLog("[landscape] the geometry update was refused: %@", error.localizedDescription)
    }
  }

  override var supportedInterfaceOrientations: UIInterfaceOrientationMask {
    compose.supportedInterfaceOrientations
  }

  override var shouldAutorotate: Bool {
    compose.shouldAutorotate
  }
}

extension ArchiveComposeHostingViewController {
  struct Representable: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> ArchiveComposeHostingViewController {
      ArchiveComposeHostingViewController(compose: IosComposeRoot.shared.makeViewController())
    }

    func updateUIViewController(
      _ uiViewController: ArchiveComposeHostingViewController,
      context: Context
    ) {
      // State flows through the shared Kotlin store, so no imperative update is needed here.
    }
  }
}
