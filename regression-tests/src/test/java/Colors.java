import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Colors {

    private static final Pattern NUMBER = Pattern.compile("[\\d.]+");

    private Colors() {
    }

    public static String textColor(WebDriver driver, String selector) {
        return (String) ((JavascriptExecutor) driver).executeScript(
                "return getComputedStyle(document.querySelector(arguments[0])).color;", selector);
    }

    public static String backgroundBehind(WebDriver driver, String selector) {
        return (String) ((JavascriptExecutor) driver).executeScript(
                "var e = document.querySelector(arguments[0]);"
                + "while (e) {"
                + "  var c = getComputedStyle(e).backgroundColor;"
                + "  var m = c.match(/[\\d.]+/g);"
                + "  if (m && (m.length < 4 || parseFloat(m[3]) > 0)) return c;"
                + "  e = e.parentElement;"
                + "}"
                + "return 'rgb(255, 255, 255)';", selector);
    }

    public static String plain(String css) {
        double[] c = parse(css);
        return String.format(Locale.ROOT, "rgb(%d,%d,%d)", (int) c[0], (int) c[1], (int) c[2]);
    }

    public static double contrast(String foreground, String background) {
        double a = luminance(parse(foreground));
        double b = luminance(parse(background));
        double lighter = Math.max(a, b);
        double darker = Math.min(a, b);
        return (lighter + 0.05) / (darker + 0.05);
    }

    private static double[] parse(String css) {
        Matcher m = NUMBER.matcher(css);
        double[] v = new double[3];
        for (int i = 0; i < 3 && m.find(); i++) {
            v[i] = Double.parseDouble(m.group());
        }
        return v;
    }

    private static double luminance(double[] rgb) {
        double[] l = new double[3];
        for (int i = 0; i < 3; i++) {
            double s = rgb[i] / 255.0;
            l[i] = s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * l[0] + 0.7152 * l[1] + 0.0722 * l[2];
    }
}
