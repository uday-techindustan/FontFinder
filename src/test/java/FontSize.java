import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import javax.swing.*;
import java.awt.Font;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;

public class FontSize {

    static JTextArea textArea;
    static String BASE_URL = "https://newfrontiercu.wpenginepowered.com/";

    public static void main(String[] args) throws InterruptedException {

        // UI
        JFrame frame = new JFrame("Font Audit Report");
        textArea = new JTextArea();
        textArea.setEditable(false);
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));

        frame.add(new JScrollPane(textArea));
        frame.setSize(1000, 600);
        frame.setVisible(true);

        WebDriver driver = new ChromeDriver();

        // 🔥 Open site
        driver.get(BASE_URL);
        Thread.sleep(3000);

        // 🔐 Login ONCE
        driver.findElement(By.xpath("//input[@type='password']")).sendKeys("DefinitelyNot123!");
        driver.findElement(By.xpath("//button[normalize-space()='Continue']")).click();
        Thread.sleep(4000);

        // 🔗 Collect links
        Set<String> links = getAllLinks(driver);
        Set<String> visited = new HashSet<>();

        append("Total Links Found: " + links.size());

        for (String url : links) {

            if (visited.contains(url)) continue;

            try {
                append("\n\n🌐 Visiting: " + url);

                driver.get(url);
                Thread.sleep(3000);

                visited.add(url);

                // 📱 Run for all devices
                testForScreenSize(driver, 1920, 1080, "Desktop");
                testForScreenSize(driver, 1024, 768, "Tablet");
                testForScreenSize(driver, 375, 812, "Mobile");

            } catch (Exception e) {
                append("⚠️ Failed: " + url);
            }
        }

        driver.quit();
    }

    // 🔗 Collect links
    public static Set<String> getAllLinks(WebDriver driver) {
        List<WebElement> links = driver.findElements(By.tagName("a"));
        Set<String> urls = new HashSet<>();

        for (WebElement link : links) {
            try {
                String url = link.getAttribute("href");

                if (url != null && url.startsWith("http")
                        && url.contains("newfrontiercu")
                        && !url.contains("#")
                        && !url.contains("mailto")
                        && !url.contains("tel")) {

                    urls.add(url);
                }

            } catch (Exception ignored) {}
        }

        return urls;
    }

    public static void testForScreenSize(WebDriver driver, int width, int height, String device) throws InterruptedException {

        driver.manage().window().setSize(new Dimension(width, height));
        Thread.sleep(2000);

        append("\n----------------------------------");
        append("Page: " + driver.getCurrentUrl());
        append("Device: " + device);
        append("----------------------------------");

        List<WebElement> elements = driver.findElements(By.xpath("//*"));

        Set<String> tags = new HashSet<>();
        for (WebElement el : elements) {
            tags.add(el.getTagName());
        }

        JavascriptExecutor js = (JavascriptExecutor) driver;

        for (String tag : tags) {

            if (!tag.matches("h[1-6]|p|span|a|li|label")) continue;

            List<WebElement> tagElements = driver.findElements(By.tagName(tag));
            if (tagElements.size() == 0) continue;

            Map<WebElement, String> map = new HashMap<>();

            for (WebElement el : tagElements) {
                try {
                    String font = el.getCssValue("font-size") + " | " + el.getCssValue("font-family");
                    map.put(el, font);
                } catch (Exception ignored) {}
            }

            // Count fonts
            Map<String, Integer> countMap = new HashMap<>();
            for (String f : map.values()) {
                countMap.put(f, countMap.getOrDefault(f, 0) + 1);
            }

            // Find expected font
            String expected = null;
            int max = 0;

            for (Map.Entry<String, Integer> e : countMap.entrySet()) {
                if (e.getValue() > max) {
                    max = e.getValue();
                    expected = e.getKey();
                }
            }

            if (countMap.size() <= 1) continue;

            append("\nTAG: " + tag.toUpperCase() + " | Expected: " + expected);

            boolean hasMismatch = false;
            boolean scrolled = false;

            for (Map.Entry<WebElement, String> entry : map.entrySet()) {

                WebElement el = entry.getKey();
                String actual = entry.getValue();

                if (!actual.equals(expected)) {
                    hasMismatch = true;

                    try {
                        js.executeScript(
                                "arguments[0].style.border='3px solid red';" +
                                        "arguments[0].style.backgroundColor='yellow';",
                                el
                        );

                        if (!scrolled) {
                            js.executeScript("arguments[0].scrollIntoView(true);", el);
                            scrolled = true;
                        }

                        String text = el.getText().trim();
                        if (text.length() > 40) text = text.substring(0, 40);

                        append("Text: " + text + " | Font: " + actual);

                    } catch (Exception ignored) {}
                }
            }

            // 📸 ONE screenshot per tag
            if (hasMismatch) {

                String overlay = "TAG: " + tag.toUpperCase()
                        + " | Expected: " + expected
                        + " | Device: " + device;

                addOverlay(driver, overlay);
                Thread.sleep(800);

                String name = tag + "_" + device + "_" + System.currentTimeMillis();
                captureScreenshot(driver, name);

                removeOverlay(driver);
            }
        }
    }

    // 📸 Screenshot
    public static void captureScreenshot(WebDriver driver, String name) {
        try {
            File src = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
            File dir = new File("screenshots");
            if (!dir.exists()) dir.mkdir();

            File dest = new File("screenshots/" + name + ".png");
            Files.copy(src.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);

            append("📸 Saved: " + dest.getAbsolutePath());

        } catch (Exception e) {
            append("Screenshot error");
        }
    }

    // 🏷 Overlay
    public static void addOverlay(WebDriver driver, String text) {
        ((JavascriptExecutor) driver).executeScript(
                "var d=document.createElement('div');" +
                        "d.id='overlay';" +
                        "d.innerText=arguments[0];" +
                        "d.style.position='fixed';" +
                        "d.style.top='10px';d.style.left='10px';" +
                        "d.style.zIndex='99999';" +
                        "d.style.background='black';" +
                        "d.style.color='white';" +
                        "d.style.padding='10px';" +
                        "document.body.appendChild(d);",
                text
        );
    }

    public static void removeOverlay(WebDriver driver) {
        ((JavascriptExecutor) driver).executeScript(
                "var el=document.getElementById('overlay'); if(el) el.remove();"
        );
    }

    public static void append(String text) {
        textArea.append(text + "\n");
        textArea.setCaretPosition(textArea.getDocument().getLength());
    }
}