import XCTest
@testable import FlagentClient

final class FlagentClientSmokeTests: XCTestCase {
    func testDefaultBasePath() {
        // basePath is process-global and Flagent.builder() overwrites it.
        XCTAssertEqual(FlagentClientAPI.defaultBasePath, "http://localhost:18000/api/v1")
    }

    func testEvalContextAndResultRoundTripFields() {
        let context = EvalContext(entityID: "user1", entityType: "user", flagKey: "demo")
        XCTAssertEqual(context.flagKey, "demo")
        XCTAssertEqual(context.entityID, "user1")

        let enabled = EvalResult(flagID: 1, flagKey: "demo", variantKey: "on")
        XCTAssertEqual(enabled.variantKey, "on")

        let disabled = EvalResult(flagID: 1, flagKey: "demo", variantKey: nil)
        XCTAssertNil(disabled.variantKey)

        let missing = EvalResult(flagID: 0, flagKey: "missing", variantKey: nil)
        XCTAssertEqual(missing.flagID, 0)
        XCTAssertNil(missing.variantKey)
    }
}
