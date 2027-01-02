import SwiftUI
import UIKit
import ClavierTuner

// The iPhone app shows the tuner's screens, which are Kotlin (the ui module); MainViewController
// (TunerEntry) builds the app around the phone's microphone, settings and lifecycle (MainViewController.kt).
struct TunerView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        TunerEntry.shared.viewController()
    }
    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

// The end of the public test (Peter, 15 Dec 2026, the evening Apple approved the app: "distribute a foss version to
// testflight that effectively shuts the app down"). Two things must both hold, or the tuner runs as ever: the build was
// made as the test's last (ClavierTestEnded, set by build.yml's test_ended for that one build, 1242 of 17 Dec 2026; the
// workflow has no such input since 2 Jan 2027, so no later build sets it), and this copy came from
// TestFlight, whose receipt is named sandboxReceipt. A copy bought in the App Store never shows this, whatever its build.
// The words are here and not in the app's table because the tuner, which holds the table, is not started.
enum TestEnded {
    static let store = URL(string: "https://apps.apple.com/app/clavier-tuner/id6832129305")!

    static var holds: Bool {
        let flag = (Bundle.main.object(forInfoDictionaryKey: "ClavierTestEnded") as? String) ?? ""
        return flag == "YES" && Bundle.main.appStoreReceiptURL?.lastPathComponent == "sandboxReceipt"
    }

    static var words: (title: String, text: String, button: String) {
        switch Locale.preferredLanguages.first?.prefix(2) {
        case "de": return ("Der Test ist beendet",
                           "Danke fürs Testen. Clavier Tuner ist jetzt im App Store erhältlich; diese Testversion stimmt nicht mehr.",
                           "Im App Store ansehen")
        case "fr": return ("Le test est terminé",
                           "Merci d’avoir testé. Clavier Tuner est désormais disponible sur l’App Store ; cette version de test n’accorde plus.",
                           "Voir sur l’App Store")
        default: return ("The test has ended",
                         "Thank you for testing. Clavier Tuner is now available on the App Store; this test version no longer tunes.",
                         "View on the App Store")
        }
    }
}

struct TestEndedView: View {
    var body: some View {
        let w = TestEnded.words
        VStack(spacing: 24) {
            Text("clavier tuner").font(.system(size: 34, weight: .bold, design: .serif)).foregroundColor(.white)
            Text(w.title).font(.title2).bold().foregroundColor(.white)
            Text(w.text).font(.body).foregroundColor(.white.opacity(0.85))
                .multilineTextAlignment(.center).fixedSize(horizontal: false, vertical: true)
            Link(w.button, destination: TestEnded.store)
                .font(.headline).foregroundColor(.black)
                .padding(.horizontal, 28).padding(.vertical, 14)
                .background(Color(red: 1.0, green: 150.0 / 255.0, blue: 48.0 / 255.0))
                .clipShape(Capsule())
        }
        .padding(40)
        .frame(maxWidth: 640)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color.black)
    }
}

@main
struct ClavierTunerApp: App {
    var body: some Scene {
        WindowGroup {
            if TestEnded.holds {
                TestEndedView()
                    .ignoresSafeArea()
                    .preferredColorScheme(.dark)
                    .statusBarHidden(true)
            } else {
                TunerView()
                    .ignoresSafeArea()
                    .preferredColorScheme(.dark)
                    .statusBarHidden(true)
            }
        }
    }
}
