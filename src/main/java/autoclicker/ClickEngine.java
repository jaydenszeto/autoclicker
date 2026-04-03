package autoclicker;

import com.github.kwhat.jnativehook.GlobalScreen;
import com.github.kwhat.jnativehook.NativeHookException;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import com.github.kwhat.jnativehook.keyboard.NativeKeyListener;

import java.awt.*;
import java.util.Random;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ClickEngine implements NativeKeyListener {

    // Left click CPS range (configurable)
    private volatile int leftMinCPS = 12;
    private volatile int leftMaxCPS = 15;

    // Right click CPS range (configurable)
    private volatile int rightMinCPS = 25;
    private volatile int rightMaxCPS = 30;

    private final NativeClicker clicker;
    private final Random random = new Random();

    // Armed state (F6 toggle)
    private volatile boolean armed = false;

    // Click state
    private volatile boolean leftAutoClicking = false;
    private volatile Thread leftClickThread;
    private volatile boolean rightAutoClicking = false;
    private volatile Thread rightClickThread;

    private Runnable statusCallback;
    private Runnable toggleVisibilityCallback;

    public ClickEngine() throws AWTException {
        this.clicker = NativeClicker.create(new Robot());
        Logger logger = Logger.getLogger(GlobalScreen.class.getPackage().getName());
        logger.setLevel(Level.OFF);
        logger.setUseParentHandlers(false);
    }

    // --- CPS configuration ---

    public void setLeftCPS(int minCPS, int maxCPS) {
        this.leftMinCPS = Math.max(1, minCPS);
        this.leftMaxCPS = Math.max(this.leftMinCPS, maxCPS);
    }

    public void setRightCPS(int minCPS, int maxCPS) {
        this.rightMinCPS = Math.max(1, minCPS);
        this.rightMaxCPS = Math.max(this.rightMinCPS, maxCPS);
    }

    public int getLeftMinCPS() { return leftMinCPS; }
    public int getLeftMaxCPS() { return leftMaxCPS; }
    public int getRightMinCPS() { return rightMinCPS; }
    public int getRightMaxCPS() { return rightMaxCPS; }

    // --- status ---

    public void setStatusCallback(Runnable callback) {
        this.statusCallback = callback;
    }

    public void setToggleVisibilityCallback(Runnable callback) {
        this.toggleVisibilityCallback = callback;
    }

    public boolean isArmed() {
        return armed;
    }

    public boolean isLeftAutoClicking() {
        return leftAutoClicking;
    }

    public boolean isRightAutoClicking() {
        return rightAutoClicking;
    }

    public void start() throws NativeHookException {
        GlobalScreen.registerNativeHook();
        GlobalScreen.addNativeKeyListener(this);
    }

    public void stop() {
        stopLeftClicking();
        stopRightClicking();
        clicker.dispose();
        GlobalScreen.removeNativeKeyListener(this);
        try {
            GlobalScreen.unregisterNativeHook();
        } catch (NativeHookException ignored) {}
    }

    @Override
    public void nativeKeyPressed(NativeKeyEvent e) {
        if (e.getKeyCode() == NativeKeyEvent.VC_F7) {
            if (toggleVisibilityCallback != null) {
                toggleVisibilityCallback.run();
            }
            return;
        }

        if (e.getKeyCode() == NativeKeyEvent.VC_F6) {
            armed = !armed;
            if (!armed) {
                stopLeftClicking();
                stopRightClicking();
            }
            notifyStatus();
        }

        if (!armed) return;

        if (e.getKeyCode() == NativeKeyEvent.VC_Q && !leftAutoClicking) {
            startLeftClicking();
        } else if (e.getKeyCode() == NativeKeyEvent.VC_E && !rightAutoClicking) {
            startRightClicking();
        }
    }

    @Override
    public void nativeKeyReleased(NativeKeyEvent e) {
        if (e.getKeyCode() == NativeKeyEvent.VC_Q) {
            stopLeftClicking();
        } else if (e.getKeyCode() == NativeKeyEvent.VC_E) {
            stopRightClicking();
        }
    }

    private void startLeftClicking() {
        leftAutoClicking = true;
        notifyStatus();
        leftClickThread = new Thread(() -> {
            try {
                int minCPS = leftMinCPS;
                int maxCPS = leftMaxCPS;
                double cpsRange = maxCPS - minCPS;
                double driftCPS = minCPS + random.nextDouble() * cpsRange;
                int clicksUntilDrift = 3 + random.nextInt(6);

                while (leftAutoClicking && !Thread.currentThread().isInterrupted()) {
                    clicker.leftClick();

                    // Re-read CPS in case user changed it
                    minCPS = leftMinCPS;
                    maxCPS = leftMaxCPS;
                    cpsRange = maxCPS - minCPS;

                    // Generate CPS in CPS-space with Gaussian around drift target
                    double stddev = Math.max(1.0, cpsRange / 3.0);
                    double targetCPS = driftCPS + random.nextGaussian() * stddev;
                    targetCPS = Math.max(minCPS, Math.min(maxCPS, targetCPS));

                    long delay = Math.round(1000.0 / targetCPS);
                    Thread.sleep(delay);

                    clicksUntilDrift--;
                    if (clicksUntilDrift <= 0) {
                        driftCPS = minCPS + random.nextDouble() * cpsRange;
                        clicksUntilDrift = 3 + random.nextInt(6);
                    }
                }
            } catch (InterruptedException ignored) {}
        }, "left-clicker");
        leftClickThread.setDaemon(true);
        leftClickThread.start();
    }

    private void stopLeftClicking() {
        leftAutoClicking = false;
        if (leftClickThread != null) {
            leftClickThread.interrupt();
            leftClickThread = null;
        }
        notifyStatus();
    }

    private void startRightClicking() {
        rightAutoClicking = true;
        notifyStatus();
        rightClickThread = new Thread(() -> {
            try {
                int minCPS = rightMinCPS;
                int maxCPS = rightMaxCPS;
                double cpsRange = maxCPS - minCPS;
                double driftCPS = minCPS + random.nextDouble() * cpsRange;
                int clicksUntilDrift = 3 + random.nextInt(6);

                while (rightAutoClicking && !Thread.currentThread().isInterrupted()) {
                    clicker.rightClick();

                    // Re-read CPS in case user changed it
                    minCPS = rightMinCPS;
                    maxCPS = rightMaxCPS;
                    cpsRange = maxCPS - minCPS;

                    // Generate CPS in CPS-space with Gaussian around drift target
                    double stddev = Math.max(1.0, cpsRange / 3.0);
                    double targetCPS = driftCPS + random.nextGaussian() * stddev;
                    targetCPS = Math.max(minCPS, Math.min(maxCPS, targetCPS));

                    long delay = Math.round(1000.0 / targetCPS);
                    Thread.sleep(delay);

                    clicksUntilDrift--;
                    if (clicksUntilDrift <= 0) {
                        driftCPS = minCPS + random.nextDouble() * cpsRange;
                        clicksUntilDrift = 3 + random.nextInt(6);
                    }
                }
            } catch (InterruptedException ignored) {}
        }, "right-clicker");
        rightClickThread.setDaemon(true);
        rightClickThread.start();
    }

    private void stopRightClicking() {
        rightAutoClicking = false;
        if (rightClickThread != null) {
            rightClickThread.interrupt();
            rightClickThread = null;
        }
        notifyStatus();
    }

    private void notifyStatus() {
        if (statusCallback != null) {
            statusCallback.run();
        }
    }
}
