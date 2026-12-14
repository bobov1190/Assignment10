import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Assignment 8: the regression suite for the todo app.
 *
 * THREE worked examples, one of each kind the assignment asks for:
 * functional, UI and performance. Each carries a @Tag, so you can run
 * parts of the suite:
 *
 *     mvn test -Dapp=v1                      everything, on version 1
 *     mvn test -Dapp=v2 -Dgroups=smoke       only the smoke tests, on version 2
 *     mvn test -Dapp=v2 -DexcludedGroups=perf   everything except performance
 *
 * Copy your Assignment 5 tests into this folder too (TodoTest.java): the page
 * object has the same methods, so they run unchanged. Then write the rest.
 *
 * Every test starts on an empty list, in a fresh browser, on the version you
 * chose with -Dapp. Version 1 runs first: it must be all green, because it is
 * the baseline every later run is compared with.
 *
 * ---------------------------------------------------------------------------
 * NEW IN THE PAGE OBJECT (the variable is called  todo )
 *
 *   todo.edit(0, "New title")          double-click, type, Enter
 *   todo.editThenEscape(0, "...")      double-click, type, Escape
 *   todo.editThenClickAway(0, "...")   double-click, type, click elsewhere
 *   todo.toggleAll()                   tick "Mark all as complete"
 *   todo.clearCompleted()              press "Clear completed"
 *   todo.reload()                      reload the page, like F5
 *   todo.seed(200)                     start with Todo 1 ... Todo 200 (call it first)
 *
 *   todo.footerShown()   todo.clearCompletedShown()   todo.toggleAllTicked()
 *   todo.selectedFilter()                  "All", "Active" or "Completed"
 *   todo.style(".todo-count", "color")     a CSS value, for UI checks
 *
 * HELPERS
 *   VisualCheck.matchesBaseline(driver, "name")   compare the screen with the approved one
 *   PerfLog.time(() -> ...)   PerfLog.record("what", ms)   PerfLog.median("v1", "what")
 *
 * OPENING THE OTHER VERSION in the same browser (the data stays):
 *   new TodoPage(driver, urlOf("v1")).open()
 * ---------------------------------------------------------------------------
 */
class RegressionTest extends BaseTest {

    /* ---- Functional: the one journey that must always work ---------------- */

    @Test
    @Tag("smoke")
    @DisplayName("REQ-02  A new todo appears in the list")
    void addingATodoPutsItInTheList() {
        todo.add("Buy milk");

        assertEquals(List.of("Buy milk"), todo.titles(),
                     "The new todo should be the only one in the list");
    }

    /* ---- UI: does the screen look as approved? ----------------------------- */

    @Test
    @Tag("ui")
    @DisplayName("UI  The start screen looks as approved")
    void startScreenLooksAsApproved() {
        VisualCheck.matchesBaseline(driver, "start-screen");
    }

    /* ---- Performance: measured, logged, and checked against NFR-02 -------- */

    @Test
    @Tag("perf")
    @DisplayName("NFR-02  With 50 todos, a new todo appears within one second")
    void addingWithTwoHundredTodosIsQuick() {
        todo.seed(100);

        long ms = PerfLog.time(() -> todo.add("One more"));
        PerfLog.record("add with 100 todos", ms);

        assertTrue(ms < 1000, "Adding took " + ms + " ms; NFR-02 allows 1000 ms");
    }

    @Test
    @Tag("perf")
    @DisplayName("NFR-02  With 50 todos, a new todo appears within one second")
    void editingWithTwoHundredTodosIsQuick() {
        todo.seed(200);

        long ms = PerfLog.time(() -> todo.edit(0, "nn"));
        PerfLog.record("add with 100 todos", ms);

        assertTrue(ms < 1000, "Adding took " + ms + " ms; NFR-02 allows 1000 ms");
    }
}
