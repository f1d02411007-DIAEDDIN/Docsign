package com.hosny.docsign;

import com.hosny.docsign.service.KeyService;
import com.hosny.docsign.ui.MainFrame;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

/**
 * Demo/screenshot driver: creates a real key pair in the (temporary) home
 * directory, opens the main window, and captures it to screenshot.png.
 * Not part of the application — used to produce the README screenshot.
 */
public class ScreenshotMain {
    public static void main(String[] args) throws Exception {
        Files.createDirectories(MainFrame.KEY_DIR);
        KeyService.createKeys(MainFrame.DEFAULT_KEYSTORE, MainFrame.DEFAULT_PUBLIC_KEY,
                "demo-password".toCharArray());

        SwingUtilities.invokeAndWait(() -> new MainFrame().setVisible(true));
        Thread.sleep(2500);

        // find the frame and capture it
        java.awt.Frame[] frames = java.awt.Frame.getFrames();
        for (java.awt.Frame f : frames) {
            if (f.isShowing() && f instanceof MainFrame) {
                Point p = f.getLocationOnScreen();
                Dimension d = f.getSize();
                Robot robot = new Robot();
                BufferedImage img = robot.createScreenCapture(new Rectangle(p, d));
                ImageIO.write(img, "png", new File("screenshot.png"));
                System.out.println("SCREENSHOT SAVED " + d.width + "x" + d.height);
            }
        }
        System.exit(0);
    }
}
