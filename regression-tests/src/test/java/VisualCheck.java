import org.openqa.selenium.By;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.WebDriver;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * A small visual regression check: compares a screenshot of the todo app with
 * an approved one (the baseline) and fails when too much of it has changed.
 *
 * Only the app itself is photographed (the box with the class "app"), not the
 * whole window, and BaseTest draws every page at 100 %. So the picture is the
 * same size on any screen, any window size and any display scaling.
 *
 *   First run on v1:   the screenshot is saved as  baseline/NAME.png  and the
 *                      check passes. That image is now the approved look.
 *   Every later run:   the new screenshot is compared with the baseline. If it
 *                      differs, the check fails and writes two pictures:
 *                         visual/NAME-actual.png   what the screen looks like now
 *                         visual/NAME-diff.png     the baseline, with every
 *                                                  changed pixel painted red
 *
 * A failure is a question for a person, not an answer: open the two pictures
 * and decide. If the change is intended (it is in the change log), say so in
 * your analysis and copy the actual picture over the baseline to approve it.
 * If it is not intended, it is a defect.
 *
 * Make the baseline and the later runs on the same laptop: another computer
 * draws fonts slightly differently. On a new laptop, delete baseline/ and run
 * the suite on v1 again.
 */
public final class VisualCheck {

    private static final Path BASELINE = Path.of("baseline");
    private static final Path OUTPUT = Path.of("visual");

    /** A pixel counts as changed when a colour channel moves by more than this (0 to 255). */
    private static final int TOLERANCE = 16;

    /**
     * The share of pixels that may change before the check fails: 0.1 %.
     * A blinking text cursor is far below it; a missing word is far above it.
     */
    private static final double MAX_CHANGED_SHARE = 0.001;

    private VisualCheck() {
    }

    /** Compare the app as it looks now with baseline/NAME.png. */
    public static void matchesBaseline(WebDriver driver, String name) {
        try {
            byte[] png = driver.findElement(By.cssSelector(".app")).getScreenshotAs(OutputType.BYTES);
            BufferedImage actual = ImageIO.read(new ByteArrayInputStream(png));
            Files.createDirectories(BASELINE);
            Files.createDirectories(OUTPUT);
            Path baseline = BASELINE.resolve(name + ".png");

            if (!Files.exists(baseline)) {
                if (!"v1".equals(BaseTest.VERSION)) {
                    fail("There is no baseline for '" + name + "' yet. Run the suite on v1 first"
                            + " (mvn test -Dapp=v1): the v1 screens are the approved look.");
                }
                ImageIO.write(actual, "png", baseline.toFile());
                return;
            }

            BufferedImage expected = ImageIO.read(baseline.toFile());
            int w = expected.getWidth();
            int h = expected.getHeight();
            if (actual.getWidth() != w || actual.getHeight() != h) {
                fail(name + ": the screenshot is " + actual.getWidth() + "x" + actual.getHeight()
                        + " but the baseline is " + w + "x" + h + ". The baseline was made on another"
                        + " computer or with the old kit: delete the baseline folder and run v1 again.");
            }

            BufferedImage diff = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            long changed = 0;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int e = expected.getRGB(x, y);
                    int a = actual.getRGB(x, y);
                    if (differs(e, a)) {
                        changed++;
                        diff.setRGB(x, y, 0xFF0000);
                    } else {
                        diff.setRGB(x, y, faded(e));
                    }
                }
            }

            double share = (double) changed / ((long) w * h);
            if (share > MAX_CHANGED_SHARE) {
                ImageIO.write(actual, "png", OUTPUT.resolve(name + "-actual.png").toFile());
                ImageIO.write(diff, "png", OUTPUT.resolve(name + "-diff.png").toFile());
                fail(String.format("%s: %.2f%% of the app differs from the baseline."
                        + " Open visual/%s-diff.png (red = changed) and visual/%s-actual.png, and decide:"
                        + " intended change, or defect?", name, share * 100, name, name));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean differs(int p, int q) {
        return Math.abs(((p >> 16) & 0xFF) - ((q >> 16) & 0xFF)) > TOLERANCE
            || Math.abs(((p >> 8) & 0xFF) - ((q >> 8) & 0xFF)) > TOLERANCE
            || Math.abs((p & 0xFF) - (q & 0xFF)) > TOLERANCE;
    }

    /** The baseline pixel, washed out, so the red marks stand out on the diff picture. */
    private static int faded(int p) {
        int r = 255 - (255 - ((p >> 16) & 0xFF)) / 3;
        int g = 255 - (255 - ((p >> 8) & 0xFF)) / 3;
        int b = 255 - (255 - (p & 0xFF)) / 3;
        return (r << 16) | (g << 8) | b;
    }
}
