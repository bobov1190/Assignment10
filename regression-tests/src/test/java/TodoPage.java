import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The todo screen, described once, for both versions of the app.
 *
 * Knows WHERE things are and WHAT a user can do. Every action waits until the
 * screen has been redrawn, so your tests never need a wait or a sleep.
 * Contains no assertions: deciding what should be true is the test's job.
 *
 * Everything from the Assignment 5 page object is here, with the same names,
 * so your Assignment 5 tests run unchanged. The rest is new.
 */
public class TodoPage {

    /* ---- the only place the page structure is written down -------------- */
    private static final By NEW_TODO         = By.className("new-todo");
    private static final By ITEMS            = By.cssSelector(".todo-list li");
    private static final By ITEM_LABELS      = By.cssSelector(".todo-list li label");
    private static final By EDIT_BOX         = By.cssSelector(".todo-list li .edit");
    private static final By COUNTER          = By.className("todo-count");
    private static final By TOGGLE_ALL       = By.className("toggle-all");
    private static final By CLEAR_COMPLETED  = By.className("clear-completed");
    private static final By FOOTER           = By.className("footer");
    private static final By HEADING          = By.tagName("h1");
    private static final By SELECTED_FILTER  = By.cssSelector(".filters a.selected");
    private static final By FILTER_ALL       = By.cssSelector(".filters a[href='#/']");
    private static final By FILTER_ACTIVE    = By.cssSelector(".filters a[href='#/active']");
    private static final By FILTER_COMPLETED = By.cssSelector(".filters a[href='#/completed']");
    /* --------------------------------------------------------------------- */

    /** Long on purpose: a slow version must fail an assertion, not a wait. */
    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    /** Where version 1 keeps its todos in the browser's local storage. */
    private static final String VERSION_1_KEY = "todos-sqa";

    private final WebDriver driver;
    private final WebDriverWait wait;
    private final String url;

    public TodoPage(WebDriver driver, String url) {
        this.driver = driver;
        this.url = url;
        this.wait = new WebDriverWait(driver, TIMEOUT);
    }

    /* ==== OPENING AND RELOADING ========================================== */

    /**
     * Load the page and wait until the input is usable. If the browser is
     * already showing a page of the app, its last save is given a moment to
     * land first (see reload()).
     */
    public TodoPage open() {
        WebElement oldInput = null;
        if (driver.getCurrentUrl().startsWith("file:")) {
            pause(300);
            oldInput = driver.findElement(NEW_TODO);
        }
        driver.get(url);
        if (oldInput != null) {
            wait.until(ExpectedConditions.stalenessOf(oldInput));   // the old page is gone
        }
        wait.until(ExpectedConditions.elementToBeClickable(NEW_TODO));
        return this;
    }

    /**
     * Reload the page, as a user pressing F5 would. Use it to check that
     * something was saved (REQ-09).
     *
     * The short pause is the one deliberate pause in this kit. Chrome writes
     * local storage in the background; a reload in the same instant as the
     * last change can, now and then, start before that write has landed. A
     * real user never reloads that fast, so the pause makes the test behave
     * like a user instead of failing at random.
     */
    public TodoPage reload() {
        pause(300);
        WebElement oldInput = driver.findElement(NEW_TODO);
        driver.navigate().refresh();
        wait.until(ExpectedConditions.stalenessOf(oldInput));          // the old page is gone
        wait.until(ExpectedConditions.elementToBeClickable(NEW_TODO));  // the new one is ready
        return this;
    }

    /**
     * Fill the list with "Todo 1" ... "Todo N", all active, by writing them
     * straight into local storage in the VERSION 1 format and reloading.
     * Version 2 converts version 1 data when it opens, so this works for both.
     *
     * Use it to set up big lists for performance tests: typing 200 todos one
     * by one would take minutes. Call it FIRST in a test, before you add
     * anything by hand.
     */
    public TodoPage seed(int howMany) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 1; i <= howMany; i++) {
            if (i > 1) {
                json.append(',');
            }
            json.append("{\"title\":\"Todo ").append(i).append("\",\"completed\":false}");
        }
        json.append(']');
        ((JavascriptExecutor) driver).executeScript(
                "localStorage.setItem(arguments[0], arguments[1]);", VERSION_1_KEY, json.toString());
        reload();
        wait.until(d -> d.findElements(ITEMS).size() == howMany);
        return this;
    }

    /* ==== ACTIONS (all from Assignment 5, plus new ones) ================== */

    /** Type a title and press Enter. */
    public TodoPage add(String title) {
        int before = items().size();
        driver.findElement(NEW_TODO).sendKeys(title + Keys.ENTER);
        if (!title.trim().isEmpty()) {
            wait.until(d -> d.findElements(ITEMS).size() == before + 1);
        }
        return this;
    }

    /** Tick (or untick) the checkbox of the item at that position, counting from 0. */
    public TodoPage toggle(int index) {
        WebElement item = items().get(index);
        item.findElement(By.className("toggle")).click();
        wait.until(ExpectedConditions.stalenessOf(item));      // the list has been redrawn
        return this;
    }

    /** Press the x of the item at that position. */
    public TodoPage delete(int index) {
        int before = items().size();
        items().get(index).findElement(By.className("destroy")).click();
        wait.until(d -> d.findElements(ITEMS).size() == before - 1);
        return this;
    }

    /** NEW. Tick "Mark all as complete" (REQ-03). Tick it again to make all active. */
    public TodoPage toggleAll() {
        WebElement first = items().get(0);
        driver.findElement(TOGGLE_ALL).click();
        wait.until(ExpectedConditions.stalenessOf(first));
        return this;
    }

    /** NEW. Press "Clear completed" (REQ-08). */
    public TodoPage clearCompleted() {
        WebElement first = items().get(0);
        driver.findElement(CLEAR_COMPLETED).click();
        wait.until(ExpectedConditions.stalenessOf(first));
        return this;
    }

    public TodoPage showActive()    { return filterBy(FILTER_ACTIVE); }
    public TodoPage showCompleted() { return filterBy(FILTER_COMPLETED); }
    public TodoPage showAll()       { return filterBy(FILTER_ALL); }

    /** Click a filter and wait until the list has been redrawn with it selected. */
    private TodoPage filterBy(By link) {
        driver.findElement(link).click();
        wait.until(ExpectedConditions.attributeContains(link, "class", "selected"));
        return this;
    }

    /** NEW. Double-click the item, type a new title, press Enter (REQ-06). "" empties it. */
    public TodoPage edit(int index, String newTitle) {
        WebElement box = startEditing(index);
        box.sendKeys(newTitle + Keys.ENTER);
        wait.until(ExpectedConditions.invisibilityOfElementLocated(EDIT_BOX));
        return this;
    }

    /** NEW. Double-click the item, type a new title, then press Escape instead of Enter. */
    public TodoPage editThenEscape(int index, String newTitle) {
        WebElement box = startEditing(index);
        box.sendKeys(newTitle + Keys.ESCAPE);
        wait.until(ExpectedConditions.invisibilityOfElementLocated(EDIT_BOX));
        return this;
    }

    /** NEW. Double-click the item, type a new title, then click somewhere else on the page. */
    public TodoPage editThenClickAway(int index, String newTitle) {
        WebElement box = startEditing(index);
        box.sendKeys(newTitle);
        driver.findElement(HEADING).click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(EDIT_BOX));
        return this;
    }

    /** Opens the edit box and empties it, so whatever is typed next replaces the old title. */
    private WebElement startEditing(int index) {
        WebElement label = driver.findElements(ITEM_LABELS).get(index);
        new Actions(driver).doubleClick(label).perform();
        WebElement box = wait.until(ExpectedConditions.visibilityOfElementLocated(EDIT_BOX));
        ((JavascriptExecutor) driver).executeScript("arguments[0].select();", box);
        box.sendKeys(Keys.BACK_SPACE);
        return box;
    }

    /* ==== READINGS ======================================================== */

    public List<WebElement> items() {
        return driver.findElements(ITEMS);
    }

    public int count() {
        return items().size();
    }

    /** The titles on screen, in order, as a person sees them. */
    public List<String> titles() {
        return driver.findElements(ITEM_LABELS).stream()
                     .map(WebElement::getText)
                     .collect(Collectors.toList());
    }

    /**
     * The titles exactly as stored in the page, spaces included. titles()
     * cannot show spaces at the ends of a title: getText() returns what a
     * person would see, and those spaces are invisible.
     */
    public List<String> storedTitles() {
        return driver.findElements(ITEM_LABELS).stream()
                     .map(e -> e.getDomProperty("textContent"))
                     .collect(Collectors.toList());
    }

    /** True when the item at that position is shown as completed. */
    public boolean isCompleted(int index) {
        String classes = items().get(index).getDomAttribute("class");
        return classes != null && classes.contains("completed");
    }

    /** The text of the counter at the bottom, such as "2 items left". */
    public String counterText() {
        return driver.findElement(COUNTER).getText();
    }

    /** NEW. Is the footer (counter, filters, Clear completed) shown? REQ-01 */
    public boolean footerShown() {
        return driver.findElement(FOOTER).isDisplayed();
    }

    /** NEW. Is the "Clear completed" button shown? REQ-08 */
    public boolean clearCompletedShown() {
        return driver.findElement(CLEAR_COMPLETED).isDisplayed();
    }

    /** NEW. Is "Mark all as complete" ticked? REQ-03 */
    public boolean toggleAllTicked() {
        return driver.findElement(TOGGLE_ALL).isSelected();
    }

    /** NEW. The name of the highlighted filter: "All", "Active" or "Completed". REQ-10 */
    public String selectedFilter() {
        return driver.findElement(SELECTED_FILTER).getText();
    }

    /**
     * NEW. One CSS property of the first element matching a CSS selector, as
     * the browser computed it. For UI checks, for example
     *     todo.style(".todo-count", "color")               ->  "rgba(119, 119, 119, 1)"
     *     todo.style(".footer", "background-color")
     *     todo.style(".todo-list li label", "text-decoration-line")
     */
    public String style(String cssSelector, String property) {
        return driver.findElement(By.cssSelector(cssSelector)).getCssValue(property);
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
