import XCTest

final class DebugConsoleUITests: XCTestCase {
    private var app: XCUIApplication!

    override func setUp() {
        continueAfterFailure = false
        app = XCUIApplication()
        app.launch()
    }

    func testFlagsLoadAndTapEvaluates() {
        XCTAssertTrue(app.staticTexts["exp_dark_mode"].waitForExistence(timeout: 8))
        XCTAssertTrue(app.otherElements["flags-card"].exists || app.staticTexts["new_android_ui"].exists)
        app.staticTexts["new_android_ui"].tap()
        let result = app.descendants(matching: .any)["result-card"]
        if !result.waitForExistence(timeout: 8) {
            XCTFail(app.debugDescription)
        }
        XCTAssertTrue(app.staticTexts["on"].waitForExistence(timeout: 2))
        XCTAssertTrue(app.staticTexts["new_android_ui"].exists)
    }

    func testOverrideChangesResultWithoutRetypingKey() {
        let override = app.descendants(matching: .any)["override-new_android_ui"]
        if !override.waitForExistence(timeout: 8) {
            XCTFail(app.debugDescription)
        }
        override.tap()
        let disabled = app.descendants(matching: .any)["override-option-disabled"]
        XCTAssertTrue(disabled.waitForExistence(timeout: 2))
        disabled.tap()
        XCTAssertTrue(app.descendants(matching: .any)["clear-override-new_android_ui"].waitForExistence(timeout: 4))
        app.staticTexts["new_android_ui"].tap()
        XCTAssertTrue(app.descendants(matching: .any)["result-card"].waitForExistence(timeout: 8))
        XCTAssertTrue(app.staticTexts["disabled"].waitForExistence(timeout: 2))
    }

    func testSearchAndCacheTabs() {
        XCTAssertTrue(app.textFields["flags-search"].waitForExistence(timeout: 8))
        app.textFields["flags-search"].tap()
        app.textFields["flags-search"].typeText("payments")
        XCTAssertTrue(app.staticTexts["payments_v2"].waitForExistence(timeout: 2))
        XCTAssertFalse(app.staticTexts["exp_dark_mode"].exists)

        app.buttons["tab-cache"].tap()
        XCTAssertTrue(app.buttons["clear-cache-button"].waitForExistence(timeout: 2))
        app.buttons["clear-cache-button"].tap()
        XCTAssertTrue(app.buttons["evict-expired-button"].exists)
    }
}
