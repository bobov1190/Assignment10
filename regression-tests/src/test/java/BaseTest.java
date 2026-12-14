import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Opens a fresh browser on the version of the app under test before every
 * test, and closes it afterwards, saving a screenshot on the way out.
 *
 * Nothing to edit here. Choose the version on the command line:
 *     mvn test -Dapp=v1        (the default)
 *     mvn test -Dapp=v2
 */
public abstract class BaseTest {

    /** The version under test: the name of a folder in ../app, such as v1 or v2. */
    static final String VERSION = System.getProperty("app", "v1");

    /** true = no browser window. Set it with  -Dheadless=true . */
    static final boolean HEADLESS = Boolean.parseBoolean(System.getProperty("headless", "false"));

    /** The address of the version under test. */
    static String appUrl() {
        return urlOf(VERSION);
    }

    /**
     * The address of any version of the app, found from this project's folder:
     * regression-tests sits next to app, so the files are at ../app/v1/todo.html
     * and ../app/v2/todo.html, on any computer.
     */
    static String urlOf(String version) {
        Path file = Path.of("..", "app", version, "todo.html").toAbsolutePath().normalize();
        if (!Files.exists(file)) {
            throw new IllegalStateException("Cannot find " + file
                    + ". Keep the regression-tests folder next to the app folder, as in the kit,"
                    + " and run the tests from the regression-tests folder.");
        }
        return file.toUri().toString();
    }

    protected WebDriver driver;
    protected TodoPage todo;

    @BeforeEach
    void startBrowser() {
        ChromeOptions options = new ChromeOptions();
        if (HEADLESS) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--window-size=1000,800");
        // Draw every page at 100 %, whatever the laptop's display scaling (125 %, 150 % ...),
        // so screenshots have the same size on every computer.
        options.addArguments("--force-device-scale-factor=1", "--hide-scrollbars");
        driver = new ChromeDriver(options);
        driver.manage().window().setSize(new Dimension(1000, 800));   // the same size every run
        todo = new TodoPage(driver, appUrl());
        todo.open();
    }

    @AfterEach
    void screenshotAndQuit(TestInfo info) throws Exception {
        if (driver == null) {
            return;
        }
        try {
            Path folder = Path.of("screenshots", VERSION);
            Files.createDirectories(folder);
            File image = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
            String name = info.getTestMethod()
                              .map(java.lang.reflect.Method::getName)
                              .orElse("unknown");
            Files.copy(image.toPath(), folder.resolve(name + ".png"),
                       StandardCopyOption.REPLACE_EXISTING);
        } finally {
            driver.quit();
        }
    }
}
