import SwiftUI
import FlagentClient
import FlagentEnhanced
import FlagentDebugUI

@main
struct FlagentDebugHostApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}

struct ContentView: View {
    @State private var baseURL = "http://127.0.0.1:18000/api/v1"
    @State private var manager = FlagentManager()
    @State private var showSettings = false

    var body: some View {
        DebugView(manager: manager, flagsProvider: {
            try await FlagentDebugFlags.loadFromSnapshot()
        })
        .id(ObjectIdentifier(manager))
        .overlay(alignment: .topLeading) {
            Button(action: { showSettings = true }) {
                Text("URL")
                    .font(.caption)
                    .fontWeight(.semibold)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 6)
                    .background(Color(red: 0.055, green: 0.647, blue: 0.914))
                    .foregroundColor(.white)
                    .cornerRadius(8)
            }
            .padding(.leading, 16)
            .padding(.top, 8)
        }
        .sheet(isPresented: $showSettings) {
            NavigationView {
                Form {
                    TextField("Base URL", text: $baseURL)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                    Button("Reconnect") {
                        connect()
                        showSettings = false
                    }
                }
                .navigationBarTitle("Backend", displayMode: .inline)
            }
            .preferredColorScheme(.dark)
        }
        .preferredColorScheme(.dark)
        .onAppear { connect() }
    }

    private func connect() {
        let url = baseURL.trimmingCharacters(in: .whitespacesAndNewlines)
        _ = Flagent.builder()
            .baseURL(url)
            .cache(enable: true)
            .build()
        manager = FlagentManager()
    }
}
