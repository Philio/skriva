import ObjectiveC
import XCTest

final class RecordDemo: XCTestCase {
    private var app: XCUIApplication!
    private let keyGap: TimeInterval = 0.065
    private let keyDown: TimeInterval = 0.035
    private let beat: UInt32 = 250_000
    private let menuBeat: UInt32 = 600_000
    private let tapHold: TimeInterval = 0.22

    func testRecord() throws {
        app = XCUIApplication()
        app.launchArguments = ["-startEmpty"]
        app.launch()
        sleep(3)

        app.windows.firstMatch.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.3)).tap()
        XCTAssertTrue(app.keyboards.firstMatch.waitForExistence(timeout: 5))
        usleep(beat)

        textStyle("Heading 1")
        type("Monday TODO\n")
        type("Rain later so do the outdoor jobs first")
        usleep(beat)

        let note = text(startingWith: "Rain")
        note.coordinate(withNormalizedOffset: .zero).withOffset(CGVector(dx: 18, dy: note.frame.height / 2)).doubleTap()
        usleep(menuBeat)
        button("Text Colour", "Text Color").press(forDuration: tapHold)
        usleep(menuBeat)
        button("#0066cc").press(forDuration: tapHold)
        usleep(menuBeat)
        note.coordinate(withNormalizedOffset: CGVector(dx: 0.98, dy: 0.5)).press(forDuration: tapHold)
        usleep(beat)
        type("\n")

        textStyle("Heading 2")
        type("Morning\n")
        usleep(beat)
        scrollToolbarToChecklist()
        button("Checklist").press(forDuration: tapHold)
        usleep(beat)
        type("Walk the dog ")
        emoji(search: "dog", symbol: "🐶")
        type("\nPick up the dry cleaning\nAnswer emails\nBuy flowers for Mum ")
        emoji(search: "flowers", symbol: "💐")
        type("\nCall the dentist\n\n")
        usleep(beat)
        scrollToolbarToStart()
        textStyle("Heading 2")
        type("Afternoon\n")
        usleep(beat)
        scrollToolbarToChecklist()
        button("Checklist").press(forDuration: tapHold)
        usleep(beat)
        type("Book train tickets")
        usleep(beat)

        tapCheckbox(beside: "Walk the dog")
        usleep(menuBeat)

        let emails = text(startingWith: "Answer emails")
        synthesizeTaps(Array(repeating: CGPoint(x: emails.frame.minX + 30, y: emails.frame.midY), count: 3))
        usleep(menuBeat)
        button("Cut").press(forDuration: tapHold)
        usleep(beat)
        type("\u{8}\u{8}")
        usleep(menuBeat)

        let tickets = text(startingWith: "Book train tickets")
        screen(CGPoint(x: tickets.frame.maxX - 4, y: tickets.frame.midY)).press(forDuration: tapHold)
        usleep(beat)
        type("\n")
        usleep(beat)
        screen(CGPoint(x: tickets.frame.minX + 30, y: tickets.frame.maxY + tickets.frame.height * 0.9)).press(forDuration: 0.7)
        usleep(menuBeat)
        button("Paste").press(forDuration: tapHold)
        usleep(menuBeat)

        button("Move Blocks", "Move blocks").press(forDuration: tapHold)
        usleep(menuBeat)
        let dentist = text(startingWith: "Call the dentist")
        let first = text(startingWith: "Book train tickets")
        let grip = grips().min { abs($0.frame.midY - dentist.frame.midY) < abs($1.frame.midY - dentist.frame.midY) }!
        let target = CGPoint(x: grip.frame.midX, y: first.frame.minY - first.frame.height * 0.2)
        grip.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5))
            .press(forDuration: 0.4, thenDragTo: screen(target), withVelocity: .slow, thenHoldForDuration: 0.5)
        usleep(menuBeat)
        button("Move Blocks", "Move blocks").press(forDuration: tapHold)
        usleep(4_500_000)
    }

    private func emoji(search query: String, symbol: String) {
        let keyboard = app.keyboards.firstMatch
        let emojiKey = keyboard.buttons["Emoji"].exists ? keyboard.buttons["Emoji"] : app.buttons["Emoji"]
        emojiKey.tap()
        usleep(menuBeat)
        let search = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label ==[c] %@ OR placeholderValue ==[c] %@ OR value ==[c] %@", "Search Emoji", "Search Emoji", "Search Emoji"))
            .firstMatch
        if search.waitForExistence(timeout: 2) {
            search.tap()
        } else {
            let frame = app.keyboards.firstMatch.frame
            screen(CGPoint(x: frame.minX + 120, y: frame.minY + 22)).tap()
        }
        usleep(1_000_000)
        type(query)
        usleep(menuBeat)
        let results = app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", symbol)).allElementsBoundByIndex.filter { $0.isHittable }
        if let result = results.min(by: { $0.frame.minY < $1.frame.minY }) {
            synthesizeTaps([CGPoint(x: result.frame.midX, y: result.frame.midY)])
        } else {
            print("EMOJI no visible \(symbol)")
        }
        usleep(menuBeat)
        let done = app.keyboards.buttons.matching(NSPredicate(format: "label ==[c] %@", "done")).firstMatch
        if done.exists {
            synthesizeTaps([CGPoint(x: done.frame.midX, y: done.frame.midY)])
            usleep(menuBeat)
        }
    }

    private func textStyle(_ name: String) {
        button("Text Style", "Text style").press(forDuration: tapHold)
        usleep(menuBeat)
        let item = app.staticTexts[name].firstMatch.exists ? app.staticTexts[name].firstMatch : app.buttons[name].firstMatch
        item.press(forDuration: tapHold)
        usleep(menuBeat)
    }

    private var toolbarScroll: CGFloat = 0

    private func scrollToolbarToChecklist() {
        let width = app.windows.firstMatch.frame.width
        let checklist = button("Checklist")
        let anchor = button("Bold")
        let frame = checklist.frame
        if frame.width > 0 && frame.minX >= 0 && frame.maxX <= width { return }
        let distance = frame.width > 0 ? frame.maxX - width + 8 : width * 0.6
        print("TOOLBAR checklist \(frame) scrolling \(distance)")
        scrollToolbar(by: distance, y: anchor.frame.midY)
    }

    private func scrollToolbarToStart() {
        guard toolbarScroll > 0 else { return }
        scrollToolbar(by: -toolbarScroll, y: button("Checklist").frame.midY)
    }

    private func scrollToolbar(by distance: CGFloat, y: CGFloat) {
        let width = app.windows.firstMatch.frame.width
        let from = CGPoint(x: distance > 0 ? width * 0.8 : width * 0.2, y: y)
        screen(from).press(forDuration: 0.05, thenDragTo: screen(CGPoint(x: from.x - distance, y: y)), withVelocity: .slow, thenHoldForDuration: 0.3)
        toolbarScroll += distance
        usleep(beat)
    }

    private func tapCheckbox(beside label: String) {
        let row = text(startingWith: label)
        let boxes = app.checkBoxes.allElementsBoundByIndex + app.switches.allElementsBoundByIndex
        if let box = boxes.min(by: { abs($0.frame.midY - row.frame.midY) < abs($1.frame.midY - row.frame.midY) }),
           abs(box.frame.midY - row.frame.midY) < row.frame.height {
            box.press(forDuration: tapHold)
        } else {
            screen(CGPoint(x: row.frame.minX - 16, y: row.frame.midY)).press(forDuration: tapHold)
        }
    }

    private func grips() -> [XCUIElement] {
        let predicate = NSPredicate(format: "label ==[c] %@", "Drag to move")
        return app.descendants(matching: .any).matching(predicate).allElementsBoundByIndex
    }

    private func button(_ labels: String...) -> XCUIElement {
        for label in labels {
            let element = app.buttons[label].firstMatch
            if element.exists { return element }
        }
        let predicate = NSPredicate(format: "label IN %@", labels)
        let element = app.descendants(matching: .any).matching(predicate).firstMatch
        XCTAssertTrue(element.waitForExistence(timeout: 3), "No element labelled \(labels)")
        return element
    }

    private func text(startingWith prefix: String) -> XCUIElement {
        let element = app.staticTexts.matching(NSPredicate(format: "label BEGINSWITH %@", prefix)).firstMatch
        XCTAssertTrue(element.waitForExistence(timeout: 3), "No text starting with \(prefix)")
        return element
    }

    private func screen(_ point: CGPoint) -> XCUICoordinate {
        app.windows.firstMatch.coordinate(withNormalizedOffset: .zero).withOffset(CGVector(dx: point.x, dy: point.y))
    }

    private func type(_ text: String) {
        for (index, line) in text.split(separator: "\n", omittingEmptySubsequences: false).enumerated() {
            if index > 0 { tapKeys(["\n"]) }
            if !line.isEmpty { tapKeys(Array(line).map(String.init)) }
        }
    }

    private func tapKeys(_ characters: [String]) {
        var frames: [String: CGRect] = [:]
        func collect(_ node: XCUIElementSnapshot) {
            if (node.elementType == .key || node.elementType == .button) && frames[node.label] == nil { frames[node.label] = node.frame }
            node.children.forEach(collect)
        }
        if let snapshot = try? app.keyboards.firstMatch.snapshot() { collect(snapshot) }
        var shifted = frames.keys.contains { $0.count == 1 && $0.first!.isUppercase }
        func letterFrame(_ letter: String) -> CGRect? { frames[letter.lowercased()] ?? frames[letter.uppercased()] }
        var points: [CGPoint] = []
        var words: [Int] = []
        var capsLock = false
        for (index, character) in characters.enumerated() {
            let isUpper = character.count == 1 && character.first!.isUppercase
            let nextIsUpper = index + 1 < characters.count && characters[index + 1].first?.isUppercase == true
            if isUpper && nextIsUpper && !capsLock {
                if !shifted { points.append(center(frames["shift"]!)) }
                points.append(center(frames["shift"]!))
                capsLock = true
            }
            if capsLock && !isUpper {
                points.append(center(frames["shift"]!))
                capsLock = false
                shifted = false
            }
            if capsLock {
                points.append(center(letterFrame(character)!))
                continue
            }
            switch character {
            case " ":
                points.append(center(frames["space"]!))
                words.append(points.count)
            case "\n": points.append(center(frames["Return"] ?? frames["return"]!))
            case "\u{8}": points.append(center(frames["delete"]!))
            default:
                let upper = character.first!.isUppercase
                if upper != shifted { points.append(center(frames["shift"]!)) }
                points.append(center(letterFrame(character)!))
                shifted = false
            }
        }
        if capsLock { points.append(center(frames["shift"]!)) }
        var start = 0
        for end in words + [points.count] where end > start {
            synthesizeTaps(Array(points[start..<end]))
            start = end
        }
        usleep(150_000)
    }

    private func center(_ frame: CGRect) -> CGPoint { CGPoint(x: frame.midX, y: frame.midY) }

    private func synthesizeTaps(_ points: [CGPoint]) {
        let recordClass: AnyClass = NSClassFromString("XCSynthesizedEventRecord")!
        let pathClass: AnyClass = NSClassFromString("XCPointerEventPath")!
        typealias InitRecord = @convention(c) (AnyObject, Selector, NSString, Int) -> AnyObject
        typealias InitPath = @convention(c) (AnyObject, Selector, CGPoint, Double) -> AnyObject
        typealias LiftUp = @convention(c) (AnyObject, Selector, Double) -> Void
        typealias AddPath = @convention(c) (AnyObject, Selector, AnyObject) -> Void

        func implementation<T>(_ cls: AnyClass, _ name: String, as _: T.Type) -> (Selector, T) {
            let selector = NSSelectorFromString(name)
            return (selector, unsafeBitCast(class_getMethodImplementation(cls, selector), to: T.self))
        }
        func allocate(_ cls: AnyClass) -> AnyObject {
            (cls as AnyObject).perform(NSSelectorFromString("alloc")).takeUnretainedValue()
        }

        let (initRecordSelector, initRecord) = implementation(recordClass, "initWithName:interfaceOrientation:", as: InitRecord.self)
        let (initPathSelector, initPath) = implementation(pathClass, "initForTouchAtPoint:offset:", as: InitPath.self)
        let (liftSelector, liftUp) = implementation(pathClass, "liftUpAtOffset:", as: LiftUp.self)
        let (addSelector, addPath) = implementation(recordClass, "addPointerEventPath:", as: AddPath.self)

        let record = initRecord(allocate(recordClass), initRecordSelector, "typing" as NSString, 1)
        for (index, point) in points.enumerated() {
            let offset = Double(index) * keyGap
            let path = initPath(allocate(pathClass), initPathSelector, point, offset)
            liftUp(path, liftSelector, offset + keyDown)
            addPath(record, addSelector, path)
        }

        typealias SynthesizeRecord = @convention(c) (AnyObject, Selector, AutoreleasingUnsafeMutablePointer<NSError?>?) -> Bool
        let (synthesizeSelector, synthesize) = implementation(recordClass, "synthesizeWithError:", as: SynthesizeRecord.self)
        var error: NSError?
        if !synthesize(record, synthesizeSelector, &error) { print("TYPING error \(String(describing: error))") }
    }

}
