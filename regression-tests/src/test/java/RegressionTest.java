import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class RegressionTest extends BaseTest {

    private static final long NFR_02_MS = 1000;
    private static final double MIN_CONTRAST = 3.0;

    /* ---- REQ-02 add ------------------------------------------------------- */

    @Test
    @Tag("smoke")
    @Tag("add")
    @DisplayName("REQ-02  A new todo appears in the list")
    void addingATodoPutsItInTheList() {
        todo.add("Buy milk");

        assertEquals(List.of("Buy milk"), todo.titles(),
                     "The new todo should be the only one in the list");
    }

    @Test
    @Tag("add")
    @DisplayName("REQ-02  Spaces at both ends of a title are removed")
    void titleIsTrimmed() {
        todo.add("   Buy milk   ");

        assertEquals(List.of("Buy milk"), todo.storedTitles());
    }

    @Test
    @Tag("add")
    @DisplayName("REQ-02  A title of only spaces adds nothing")
    void blankTitleAddsNothing() {
        todo.add("   ");

        assertEquals(0, todo.count(), "A blank title must not create a todo");
    }

    @Test
    @Tag("add")
    @DisplayName("REQ-02  Spaces inside a title are kept")
    void spacesInsideATitleAreKept() {
        todo.add("Call   Ana");

        assertEquals(List.of("Call   Ana"), todo.storedTitles());
    }

    /* ---- REQ-04 complete -------------------------------------------------- */

    @Test
    @Tag("smoke")
    @Tag("complete")
    @DisplayName("REQ-04  Ticking a todo completes it")
    void completingATodoTicksIt() {
        todo.add("Buy milk").add("Call Ana");

        todo.toggle(0);

        assertTrue(todo.isCompleted(0), "The ticked todo should be completed");
        assertFalse(todo.isCompleted(1), "The other todo should stay active");
    }

    @Test
    @Tag("complete")
    @DisplayName("REQ-04  A completed todo has a crossed-out title")
    void completedTitleIsCrossedOut() {
        todo.add("Buy milk");

        todo.toggle(0);

        assertEquals("line-through", todo.style(".todo-list li label", "text-decoration-line"));
    }

    /* ---- REQ-05 delete ---------------------------------------------------- */

    @Test
    @Tag("smoke")
    @Tag("delete")
    @DisplayName("REQ-05  Deleting a todo removes only that todo")
    void deletingATodoRemovesOnlyThatOne() {
        todo.add("Buy milk").add("Call Ana").add("Walk the dog");

        todo.delete(1);

        assertEquals(List.of("Buy milk", "Walk the dog"), todo.titles());
    }

    @Test
    @Tag("delete")
    @Tag("persistence")
    @DisplayName("REQ-05  A deleted todo stays deleted after a reload")
    void deleteSurvivesReload() {
        todo.add("Buy milk").add("Call Ana");
        todo.delete(0);

        todo.reload();

        assertEquals(List.of("Call Ana"), todo.titles());
    }

    /* ---- REQ-06 edit ------------------------------------------------------ */

    @Test
    @Tag("edit")
    @DisplayName("REQ-06  Enter saves the new title")
    void editWithEnterSavesTheTitle() {
        todo.add("Buy milk");

        todo.edit(0, "Buy bread");

        assertEquals(List.of("Buy bread"), todo.titles());
    }

    @Test
    @Tag("edit")
    @DisplayName("REQ-06  Escape keeps the old title")
    void escapeKeepsTheOldTitle() {
        todo.add("Buy milk");

        todo.editThenEscape(0, "Buy bread");

        assertEquals(List.of("Buy milk"), todo.titles());
    }

    @Test
    @Tag("edit")
    @DisplayName("REQ-06  Clicking away saves the new title")
    void clickingAwaySavesTheTitle() {
        todo.add("Buy milk");

        todo.editThenClickAway(0, "Buy bread");

        assertEquals(List.of("Buy bread"), todo.titles());
    }

    @Test
    @Tag("edit")
    @DisplayName("REQ-06  An edited title is trimmed")
    void editedTitleIsTrimmed() {
        todo.add("Buy milk");

        todo.edit(0, "   Buy bread   ");

        assertEquals(List.of("Buy bread"), todo.storedTitles());
    }

    @Test
    @Tag("edit")
    @DisplayName("REQ-06  An empty title deletes the todo")
    void emptyTitleDeletesTheTodo() {
        todo.add("Buy milk").add("Call Ana");

        todo.edit(0, "");

        assertEquals(List.of("Call Ana"), todo.titles());
    }

    @Test
    @Tag("edit")
    @Tag("filters")
    @DisplayName("REQ-06  Editing inside a filtered list changes the right todo")
    void editInAFilteredListChangesTheRightTodo() {
        todo.add("Buy milk").add("Call Ana").add("Walk the dog");
        todo.toggle(0);
        todo.showActive();

        todo.edit(1, "Walk the cat");

        assertEquals(List.of("Call Ana", "Walk the cat"), todo.titles());
        todo.showAll();
        assertEquals(List.of("Buy milk", "Call Ana", "Walk the cat"), todo.titles());
    }

    @Test
    @Tag("edit")
    @Tag("persistence")
    @DisplayName("REQ-06  An edited title is still there after a reload")
    void editSurvivesReload() {
        todo.add("Buy milk");
        todo.edit(0, "Buy bread");

        todo.reload();

        assertEquals(List.of("Buy bread"), todo.titles());
    }

    /* ---- REQ-03 mark all -------------------------------------------------- */

    @Test
    @Tag("toggleall")
    @DisplayName("REQ-03  Mark all completes every todo, and again undoes it")
    void markAllCompletesEverythingAndUndoesIt() {
        todo.add("Buy milk").add("Call Ana");

        todo.toggleAll();
        assertTrue(todo.isCompleted(0) && todo.isCompleted(1), "Every todo should be completed");
        assertTrue(todo.toggleAllTicked(), "Mark all should be ticked");

        todo.toggleAll();
        assertFalse(todo.isCompleted(0) || todo.isCompleted(1), "Every todo should be active again");
        assertFalse(todo.toggleAllTicked(), "Mark all should be unticked");
    }

    /* ---- REQ-08 clear completed ------------------------------------------- */

    @Test
    @Tag("clear")
    @DisplayName("REQ-08  Clear completed removes the completed todos only")
    void clearCompletedRemovesTheCompletedTodos() {
        todo.add("Buy milk").add("Call Ana").add("Walk the dog");
        todo.toggle(0);
        todo.toggle(2);

        todo.clearCompleted();

        assertEquals(List.of("Call Ana"), todo.titles());
    }

    @Test
    @Tag("clear")
    @DisplayName("REQ-08  Clear completed is hidden while nothing is completed")
    void clearCompletedIsHiddenWhenNothingIsDone() {
        todo.add("Buy milk");
        assertFalse(todo.clearCompletedShown(), "Nothing is completed yet");

        todo.toggle(0);

        assertTrue(todo.clearCompletedShown(), "One todo is completed");
    }

    /* ---- REQ-07 counter --------------------------------------------------- */

    @Test
    @Tag("counter")
    @DisplayName("REQ-07  The counter with no todos left")
    void counterWithZero() {
        todo.add("Buy milk");

        todo.toggle(0);

        assertEquals("0 items left", todo.counterText());
    }

    @Test
    @Tag("counter")
    @DisplayName("REQ-07  The counter with one todo left")
    void counterWithOne() {
        todo.add("Buy milk");

        assertEquals("1 item left", todo.counterText());
    }

    @Test
    @Tag("counter")
    @DisplayName("REQ-07  The counter with two todos left")
    void counterWithTwo() {
        todo.add("Buy milk").add("Call Ana");

        assertEquals("2 items left", todo.counterText());
    }

    /* ---- REQ-10 filters --------------------------------------------------- */

    @Test
    @Tag("filters")
    @DisplayName("REQ-10  Active shows only active todos, All shows everything")
    void activeFilterShowsOnlyActiveTodos() {
        todo.add("Buy milk").add("Call Ana").add("Walk the dog");
        todo.toggle(1);

        todo.showActive();
        assertEquals(List.of("Buy milk", "Walk the dog"), todo.titles());

        todo.showAll();
        assertEquals(List.of("Buy milk", "Call Ana", "Walk the dog"), todo.titles());
    }

    @Test
    @Tag("filters")
    @DisplayName("REQ-10  Completed shows only completed todos")
    void completedFilterShowsOnlyCompletedTodos() {
        todo.add("Buy milk").add("Call Ana").add("Walk the dog");
        todo.toggle(1);

        todo.showCompleted();

        assertEquals(List.of("Call Ana"), todo.titles());
        assertEquals("Completed", todo.selectedFilter());
    }

    @Test
    @Tag("filters")
    @Tag("persistence")
    @DisplayName("REQ-10  The chosen filter is still applied after a reload")
    void filterSurvivesReload() {
        todo.add("Buy milk").add("Call Ana");
        todo.toggle(1);
        todo.showCompleted();

        todo.reload();

        assertEquals("Completed", todo.selectedFilter());
        assertEquals(List.of("Call Ana"), todo.titles());
    }

    /* ---- REQ-09 persistence ----------------------------------------------- */

    @Test
    @Tag("smoke")
    @Tag("persistence")
    @DisplayName("REQ-09  Todos and their state are still there after a reload")
    void todosSurviveReload() {
        todo.add("Buy milk").add("Call Ana");
        todo.toggle(1);

        todo.reload();

        assertEquals(List.of("Buy milk", "Call Ana"), todo.titles());
        assertFalse(todo.isCompleted(0), "'Buy milk' was active");
        assertTrue(todo.isCompleted(1), "'Call Ana' was completed");
    }

    @Test
    @Tag("persistence")
    @DisplayName("REQ-09  A list made in version 1 opens unchanged")
    void versionOneListOpensUnchanged() {
        TodoPage inVersionOne = new TodoPage(driver, urlOf("v1")).open();
        inVersionOne.add("Buy milk").add("Call Ana");
        inVersionOne.toggle(1);

        TodoPage inTestedVersion = new TodoPage(driver, appUrl()).open();

        assertEquals(List.of("Buy milk", "Call Ana"), inTestedVersion.titles(),
                     "Titles and order should be kept");
        assertTrue(inTestedVersion.isCompleted(1), "'Call Ana' was completed in version 1");
        assertFalse(inTestedVersion.isCompleted(0), "'Buy milk' was active in version 1");
    }

    /* ---- Change 1: created date ------------------------------------------- */

    @Test
    @Tag("created")
    @DisplayName("Change 1  A new todo shows today as its created date")
    void createdDateShowsToday() {
        assumeFalse("v1".equals(VERSION), "Version 1 has no created date");
        todo.add("Buy milk");

        String tooltip = driver.findElement(By.cssSelector(".todo-list li .when")).getDomAttribute("title");

        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH));
        assertNotNull(tooltip, "The todo has no created tooltip");
        assertTrue(tooltip.contains(today), "The tooltip says '" + tooltip + "', expected " + today);
    }

    /* ---- UI --------------------------------------------------------------- */

    @Test
    @Tag("ui")
    @DisplayName("UI  The start screen looks as approved")
    void startScreenLooksAsApproved() {
        VisualCheck.matchesBaseline(driver, "start-screen");
    }

    @Test
    @Tag("ui")
    @DisplayName("UI  A screen with todos in it looks as approved")
    void listScreenLooksAsApproved() {
        todo.add("Buy milk").add("Call Ana").add("Walk the dog");
        todo.toggle(1);

        VisualCheck.matchesBaseline(driver, "list-screen");
    }

    @Test
    @Tag("ui")
    @Tag("counter")
    @DisplayName("UI  The counter can be read on the footer")
    void counterIsReadable() {
        todo.add("Buy milk").add("Call Ana");

        assertReadable(".todo-count");
    }

    @Test
    @Tag("ui")
    @Tag("filters")
    @DisplayName("UI  The filter links and Clear completed can be read on the footer")
    void footerLinksAreReadable() {
        todo.add("Buy milk").add("Call Ana");
        todo.toggle(0);

        assertReadable(".filters a");
        assertReadable(".clear-completed");
    }

    private void assertReadable(String selector) {
        String text = Colors.textColor(driver, selector);
        String background = Colors.backgroundBehind(driver, selector);
        double contrast = Colors.contrast(text, background);
        assertTrue(contrast >= MIN_CONTRAST, String.format(Locale.ROOT,
                "%s is %s on %s, contrast %.2f:1; at least %.1f:1 is needed",
                selector, Colors.plain(text), Colors.plain(background), contrast, MIN_CONTRAST));
    }

    /* ---- NFR-02 performance ----------------------------------------------- */

    @Test
    @Tag("perf")
    @DisplayName("NFR-02  With 50 todos, adding a todo takes less than one second")
    void addingWith50Todos() {
        todo.seed(50);

        long ms = PerfLog.time(() -> todo.add("One more"));
        PerfLog.record("add with 50 todos", ms);

        assertWithinNfr("Adding", ms);
    }

    @Test
    @Tag("perf")
    @DisplayName("NFR-02  With 100 todos, adding a todo takes less than one second")
    void addingWith100Todos() {
        todo.seed(100);

        long ms = PerfLog.time(() -> todo.add("One more"));
        PerfLog.record("add with 100 todos", ms);

        assertWithinNfr("Adding", ms);
    }

    @Test
    @Tag("perf")
    @DisplayName("NFR-02  With 200 todos, adding a todo takes less than one second")
    void addingWith200Todos() {
        todo.seed(200);

        long ms = PerfLog.time(() -> todo.add("One more"));
        PerfLog.record("add with 200 todos", ms);

        assertWithinNfr("Adding", ms);
    }

    @Test
    @Tag("perf")
    @DisplayName("NFR-02  With 200 todos, completing a todo takes less than one second")
    void completingWith200Todos() {
        todo.seed(200);

        long ms = PerfLog.time(() -> todo.toggle(0));
        PerfLog.record("complete with 200 todos", ms);

        assertWithinNfr("Completing", ms);
    }

    @Test
    @Tag("perf")
    @DisplayName("NFR-02  With 200 todos, deleting a todo takes less than one second")
    void deletingWith200Todos() {
        todo.seed(200);

        long ms = PerfLog.time(() -> todo.delete(0));
        PerfLog.record("delete with 200 todos", ms);

        assertWithinNfr("Deleting", ms);
    }

    @Test
    @Tag("perf")
    @DisplayName("NFR-02  With 200 todos, switching a filter takes less than one second")
    void filteringWith200Todos() {
        todo.seed(200);

        long ms = PerfLog.time(() -> todo.showActive());
        PerfLog.record("filter with 200 todos", ms);

        assertWithinNfr("Filtering", ms);
    }

    @Test
    @Tag("perf")
    @DisplayName("NFR-02  With 200 todos, editing a todo takes less than one second")
    void editingWith200Todos() {
        todo.seed(200);

        long ms = PerfLog.time(() -> todo.edit(0, "Edited"));
        PerfLog.record("edit with 200 todos", ms);

        assertWithinNfr("Editing", ms);
    }

    private void assertWithinNfr(String action, long ms) {
        assertTrue(ms < NFR_02_MS, action + " took " + ms + " ms; NFR-02 allows " + NFR_02_MS + " ms");
    }
}
