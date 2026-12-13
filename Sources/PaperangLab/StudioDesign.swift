import SwiftUI

/// EFDS 1.0.2 Graphite roles for native application chrome.
enum StudioDesign {
    static let canvas = paired(0xF7F7F8, 0x1C1C1E)
    static let surface = paired(0xFFFFFF, 0x2C2C2E)
    static let container = paired(0xEDEDEF, 0x363638)
    static let outline = paired(0xDADADD, 0x444449)
    static let accent = paired(0x48699D, 0xA2B9DC)
    static let onAccent = paired(0xFFFFFF, 0x202C40)
    static let muted = paired(0x606068, 0xB0B0B5)
    static let error = paired(0xA33E49, 0xF0A4AD)
    static let warning = paired(0x885516, 0xE4BE7B)
    static let success = paired(0x276749, 0x98D4B0)

    private static func paired(_ light: UInt32, _ dark: UInt32) -> Color {
        Color(nsColor: NSColor(name: nil) { appearance in
            let hex = appearance.bestMatch(from: [.aqua, .darkAqua]) == .darkAqua ? dark : light
            return NSColor(srgbRed: Double((hex >> 16) & 255) / 255,
                           green: Double((hex >> 8) & 255) / 255,
                           blue: Double(hex & 255) / 255, alpha: 1)
        })
    }
}

struct StudioPrimaryButton: ButtonStyle {
    @Environment(\.isEnabled) private var enabled
    @Environment(\.isFocused) private var focused

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.callout.weight(.semibold))
            .foregroundStyle(enabled ? StudioDesign.onAccent : StudioDesign.muted)
            .padding(.horizontal, 12)
            .frame(minHeight: 28)
            .background(
                enabled ? StudioDesign.accent.opacity(configuration.isPressed ? 0.9 : 1) : StudioDesign.container,
                in: RoundedRectangle(cornerRadius: 8)
            )
            .overlay {
                if focused {
                    RoundedRectangle(cornerRadius: 8)
                        .strokeBorder(StudioDesign.onAccent, lineWidth: 2)
                        .padding(2)
                        .allowsHitTesting(false)
                        .accessibilityHidden(true)
                }
            }
    }
}

struct StudioGroupStyle: GroupBoxStyle {
    func makeBody(configuration: Configuration) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            configuration.label
                .font(.headline)
                .accessibilityAddTraits(.isHeader)
            configuration.content
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(16)
        .background(StudioDesign.surface, in: RoundedRectangle(cornerRadius: 16))
        .overlay {
            RoundedRectangle(cornerRadius: 16)
                .strokeBorder(StudioDesign.outline)
                .allowsHitTesting(false)
                .accessibilityHidden(true)
        }
    }
}

enum StudioAppearance: String, CaseIterable, Identifiable {
    case system, light, dark

    var id: Self { self }
    var title: String {
        switch self {
        case .system: "System"
        case .light: "Light"
        case .dark: "Dark"
        }
    }
    var scheme: ColorScheme? {
        switch self {
        case .system: nil
        case .light: .light
        case .dark: .dark
        }
    }
}

enum StudioLanguage: String, CaseIterable, Identifiable {
    case system
    case chinese = "zh-CN"
    case english = "en"
    case japanese = "ja"
    case swedish = "sv"

    var id: Self { self }
    var menuLabel: String {
        switch self {
        case .system: label("System")
        case .chinese: "简体中文"
        case .english: "English"
        case .japanese: "日本語"
        case .swedish: "Svenska"
        }
    }

    func label(_ key: String) -> String {
        let identifier: String
        if self == .system {
            let language = Locale.preferredLanguages.first(where: { ["zh", "ja", "sv", "en"].contains(Locale(identifier: $0).language.languageCode?.identifier ?? "") }) ?? "en"
            let base = Locale(identifier: language).language.languageCode?.identifier ?? "en"
            identifier = base == "zh" ? "zh-CN" : base
        } else {
            identifier = rawValue
        }
        if identifier == "zh-CN" && key.unicodeScalars.contains(where: { (0x4E00...0x9FFF).contains($0.value) }) { return key }
        guard let path = Bundle.main.path(forResource: identifier, ofType: "lproj"),
              let bundle = Bundle(path: path) else { return key }
        return bundle.localizedString(forKey: key, value: key, table: "Studio")
    }
}

struct StudioSettings: View {
    @AppStorage("studio.appearance") private var appearance = StudioAppearance.system
    @AppStorage("studio.language") private var language = StudioLanguage.system

    var body: some View {
        Form {
            Section(language.label("Appearance")) {
                Picker(language.label("Theme"), selection: $appearance) {
                    ForEach(StudioAppearance.allCases) { option in
                        Text(language.label(option.title)).tag(option)
                    }
                }
                Picker(language.label("Language"), selection: $language) {
                    ForEach(StudioLanguage.allCases) { option in
                        Text(option == .system ? language.label("System") : option.menuLabel).tag(option)
                    }
                }
            }
            Section(language.label("About Paperang Studio")) {
                Image(nsImage: NSApp.applicationIconImage)
                    .resizable().frame(width: 48, height: 48)
                    .accessibilityHidden(true)
                Text(language.label("Print, compose and preview slips for the Paperang P2."))
                LabeledContent(language.label("Version"), value: AppIdentity.version)
                if let build = Bundle.main.infoDictionary?["CFBundleVersion"] as? String {
                    LabeledContent(language.label("Build"), value: build)
                }
                Link("GitHub", destination: URL(string: "https://github.com/ELT17604/Paperang-Studio")!)
                Text(AppIdentity.copyright).foregroundStyle(.secondary)
            }
        }
        .formStyle(.grouped)
        .preferredColorScheme(appearance.scheme)
        .frame(minWidth: 360, idealWidth: 440)
    }
}

/// Resolve display text only. Preset keys, protocol values and print content stay unchanged.
func ui(_ key: String) -> String {
    let setting = UserDefaults.standard.string(forKey: "studio.language") ?? "system"
    return (StudioLanguage(rawValue: setting) ?? .system).label(key)
}
