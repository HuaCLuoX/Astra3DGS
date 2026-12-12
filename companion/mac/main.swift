import SwiftUI
import AppKit

let scenesDir = URL(
    fileURLWithPath: FileManager.default.homeDirectoryForCurrentUser
        .appendingPathComponent("PicoMemoryScenes").path,
    isDirectory: true
)
let pointerName = "scene.spz"
let selectedName = "selected.txt"
let headsetScenes = "/sdcard/Android/data/com.huac.picomemory/files/scenes"

func listScenes() -> [String] {
    let fm = FileManager.default
    guard let items = try? fm.contentsOfDirectory(atPath: scenesDir.path) else { return [] }
    return items.filter { $0.lowercased().hasSuffix(".spz") && $0 != pointerName }.sorted()
}

func currentScene() -> String {
    let link = scenesDir.appendingPathComponent(pointerName)
    if let dest = try? FileManager.default.destinationOfSymbolicLink(atPath: link.path) {
        return URL(fileURLWithPath: dest).lastPathComponent
    }
    return ""
}

func selectScene(_ name: String) {
    let fm = FileManager.default
    let link = scenesDir.appendingPathComponent(pointerName)
    let target = scenesDir.appendingPathComponent(name)
    try? fm.removeItem(at: link)
    try? fm.createSymbolicLink(at: link, withDestinationURL: target)
}

final class HeadsetSync {
    static let shared = HeadsetSync()
    private let defaults = UserDefaults.standard
    private let adb: String = {
        let home = FileManager.default.homeDirectoryForCurrentUser.path
        let p = "\(home)/Library/Android/sdk/platform-tools/adb"
        return FileManager.default.isExecutableFile(atPath: p) ? p : "/opt/homebrew/bin/adb"
    }()

    var address: String {
        get { defaults.string(forKey: "headsetAddress") ?? "192.168.1.10:5555" }
        set { defaults.set(newValue, forKey: "headsetAddress") }
    }

    private func run(_ args: [String]) -> (Int32, String) {
        let p = Process()
        p.executableURL = URL(fileURLWithPath: adb)
        p.arguments = args
        let pipe = Pipe()
        p.standardOutput = pipe
        p.standardError = pipe
        do {
            try p.run()
            p.waitUntilExit()
            return (p.terminationStatus, String(data: pipe.fileHandleForReading.readDataToEndOfFile(), encoding: .utf8) ?? "")
        } catch { return (-1, error.localizedDescription) }
    }

    private func serial() -> String? {
        var out = run(["devices"]).1
        var lines = out.split(separator: "\n").map(String.init)
        if let w = lines.first(where: { $0.contains(":") && $0.hasSuffix("device") }) {
            return w.split(separator: "\t").first.map(String.init)
        }
        _ = run(["connect", address])
        out = run(["devices"]).1
        lines = out.split(separator: "\n").map(String.init)
        if let w = lines.first(where: { $0.contains(":") && $0.hasSuffix("device") }) {
            return w.split(separator: "\t").first.map(String.init)
        }
        if let u = lines.first(where: { !$0.contains(":") && $0.hasSuffix("device") }) {
            return u.split(separator: "\t").first.map(String.init)
        }
        return nil
    }

    private func openHeadset(_ s: String) {
        _ = run(["-s", s, "shell", "am", "start", "-n", "com.huac.picomemory/.platform.LaunchActivity"])
    }

    private func writeSelection(_ s: String, _ name: String) -> Bool {
        let tmp = FileManager.default.temporaryDirectory.appendingPathComponent("pico-selected.txt")
        do { try name.write(to: tmp, atomically: true, encoding: .utf8) } catch { return false }
        let r = run(["-s", s, "push", tmp.path, "\(headsetScenes)/\(selectedName)"])
        return r.0 == 0
    }

    func syncAll(status: @escaping (String) -> Void) {
        DispatchQueue.global(qos: .userInitiated).async {
            guard let s = self.serial() else {
                status("连不上头显，检查 Wi-Fi 和无线调试")
                return
            }
            status("已连接 \(s)，推送场景…")
            _ = self.run(["-s", s, "shell", "mkdir", "-p", headsetScenes])
            let files = listScenes()
            var ok = 0
            for name in files {
                let f = scenesDir.appendingPathComponent(name).path
                let r = self.run(["-s", s, "push", f, "\(headsetScenes)/"])
                if r.0 == 0 { ok += 1 }
            }
            self.openHeadset(s)
            status("已推送 \(ok)/\(files.count) 个场景，头显已打开")
        }
    }

    func pushAndOpen(_ name: String, status: @escaping (String) -> Void) {
        DispatchQueue.global(qos: .userInitiated).async {
            guard let s = self.serial() else {
                status("连不上头显，检查 Wi-Fi 和无线调试")
                return
            }
            let file = scenesDir.appendingPathComponent(name).path
            let r = self.run(["-s", s, "push", file, "\(headsetScenes)/"])
            if r.0 != 0 {
                status("推送失败：\(name)")
                return
            }
            _ = self.writeSelection(s, name)
            self.openHeadset(s)
            status("已推送并选中：\(name)")
        }
    }
}

final class Model: ObservableObject {
    @Published var scenes: [String] = listScenes()
    @Published var current: String = currentScene()
    @Published var message: String = ""
    @Published var isTargeted: Bool = false
    @Published var syncStatus: String = "正在连接头显…"
    @Published var headsetAddress: String = HeadsetSync.shared.address

    init() {
        HeadsetSync.shared.syncAll { [weak self] text in
            DispatchQueue.main.async { self?.syncStatus = text }
        }
    }

    func refresh() { scenes = listScenes(); current = currentScene() }

    func play(_ name: String) {
        selectScene(name)
        refresh()
        message = "已选择：\(name)"
        HeadsetSync.shared.pushAndOpen(name) { [weak self] text in
            DispatchQueue.main.async { self?.syncStatus = text }
        }
    }

    func sizeText(_ name: String) -> String {
        let p = scenesDir.appendingPathComponent(name).path
        let attrs = try? FileManager.default.attributesOfItem(atPath: p)
        let bytes = (attrs?[.size] as? NSNumber)?.int64Value ?? 0
        return String(format: "%.1f MB", Double(bytes) / 1_048_576.0)
    }

    func importFile(_ url: URL) {
        let dest = scenesDir.appendingPathComponent(url.lastPathComponent)
        try? FileManager.default.removeItem(at: dest)
        do {
            try FileManager.default.copyItem(at: url, to: dest)
            if url.pathExtension.lowercased() == "sog" {
                let out = dest.deletingPathExtension().appendingPathExtension("spz")
                let p = Process()
                p.executableURL = URL(fileURLWithPath: "/bin/bash")
                p.arguments = [scenesDir.appendingPathComponent("convert_sog.sh").path, dest.path, out.path]
                try? p.run(); p.waitUntilExit()
                try? FileManager.default.removeItem(at: dest)
                if p.terminationStatus != 0 {
                    message = "SOG 转换失败：\(url.lastPathComponent)"
                    refresh(); return
                }
                message = "已转换：\(out.lastPathComponent)"
            } else {
                message = "已添加：\(url.lastPathComponent)"
            }
            refresh()
            HeadsetSync.shared.syncAll { [weak self] text in
                DispatchQueue.main.async { self?.syncStatus = text }
            }
        } catch { message = "添加失败：\(error.localizedDescription)" }
    }

    func add() {
        let panel = NSOpenPanel()
        panel.allowsMultipleSelection = false
        panel.canChooseDirectories = false
        panel.allowedFileTypes = ["spz", "ply", "sog"]
        panel.prompt = "添加"
        guard panel.runModal() == .OK, let url = panel.url else { return }
        importFile(url)
    }

    func saveAddress() {
        HeadsetSync.shared.address = headsetAddress
        HeadsetSync.shared.syncAll { [weak self] text in
            DispatchQueue.main.async { self?.syncStatus = text }
        }
    }
}

@main
struct PicoMemoryDesktopApp: App {
    var body: some Scene {
        WindowGroup("Astra 3DGS") {
            ContentView().frame(minWidth: 760, minHeight: 620)
        }
        .windowStyle(.titleBar)
    }
}

struct ContentView: View {
    @StateObject private var model = Model()

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(alignment: .firstTextBaseline) {
                VStack(alignment: .leading, spacing: 4) {
                    Text("PicoMemory").font(.system(size: 28, weight: .semibold))
                    Text("电脑端场景管理 · Wi-Fi ADB 自动推送").font(.system(size: 13)).foregroundStyle(.secondary)
                }
                Spacer()
                Button("添加场景") { model.add() }.buttonStyle(.borderedProminent)
                Button("刷新") { model.refresh() }
            }.padding(24)

            Divider()

            HStack(spacing: 8) {
                Circle().fill(model.current.isEmpty ? Color.secondary : Color.green).frame(width: 9, height: 9)
                Text(model.current.isEmpty ? "当前没有播放场景" : "当前播放：\(model.current)")
                    .font(.system(size: 14, weight: .medium))
                Spacer()
                TextField("头显地址", text: $model.headsetAddress)
                    .textFieldStyle(.roundedBorder)
                    .frame(width: 190)
                Button("连接") { model.saveAddress() }
            }.padding(.horizontal, 24).padding(.vertical, 12)

            Divider()

            if model.scenes.isEmpty {
                VStack(spacing: 12) {
                    Image(systemName: "cube.transparent").font(.system(size: 44)).foregroundStyle(.secondary)
                    Text("还没有场景").font(.title3)
                    Text("点右上角“添加场景”，选择 .spz 文件").foregroundStyle(.secondary)
                }.frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
                List {
                    ForEach(model.scenes, id: \.self) { name in
                        HStack(spacing: 14) {
                            Image(systemName: "cube.transparent").font(.system(size: 22))
                                .foregroundStyle(name == model.current ? Color.green : Color.secondary)
                            VStack(alignment: .leading, spacing: 3) {
                                Text(name).font(.system(size: 15, weight: .medium))
                                Text(model.sizeText(name)).font(.system(size: 12)).foregroundStyle(.secondary)
                            }
                            Spacer()
                            if name == model.current {
                                Text("播放中").font(.system(size: 12, weight: .semibold)).foregroundStyle(.green)
                            }
                            Button("播放") { model.play(name) }.buttonStyle(.bordered)
                        }.padding(.vertical, 6)
                    }
                }.listStyle(.inset)
            }

            Divider()
            HStack(spacing: 8) {
                if model.syncStatus.contains("推送") { ProgressView().controlSize(.small) }
                Text(model.syncStatus).font(.system(size: 11)).foregroundStyle(.secondary).lineLimit(1)
                Spacer()
                Text(model.message.isEmpty ? "目录：\(scenesDir.path)" : model.message)
                    .font(.system(size: 11)).foregroundStyle(.secondary)
                    .lineLimit(1).truncationMode(.middle)
            }.padding(.horizontal, 24).padding(.vertical, 10)
        }
        .background(Color(nsColor: .windowBackgroundColor))
        .onDrop(of: ["public.file-url"], isTargeted: $model.isTargeted) { providers in
            for provider in providers {
                provider.loadObject(ofClass: URL.self) { url, _ in
                    if let url = url {
                        DispatchQueue.main.async { model.importFile(url) }
                    }
                }
            }
            return true
        }
        .overlay {
            if model.isTargeted {
                RoundedRectangle(cornerRadius: 16)
                    .stroke(Color.accentColor, lineWidth: 3)
                    .padding(8)
                    .overlay(
                        Text("松开导入 .spz / .sog")
                            .font(.system(size: 18, weight: .semibold))
                            .padding(18)
                            .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 12))
                    )
            }
        }
    }
}
