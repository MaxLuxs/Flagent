import XCTest
@testable import FlagentDebugUI

final class FlagentDebugUISmokeTests: XCTestCase {
    func testFlagRowStoresIdentity() {
        let row = FlagRow(key: "demo", id: 7, enabled: false, variantKeys: ["on"])
        XCTAssertEqual(row.key, "demo")
        XCTAssertEqual(row.id, 7)
        XCTAssertFalse(row.enabled)
        XCTAssertEqual(row.variantKeys, ["on"])
    }

    func testTokensPrimaryIsDefined() {
        _ = FlagentTokens.Colors.primary
    }
}
