package autoclicker;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;

import java.awt.*;
import java.awt.event.InputEvent;
import java.util.List;

/**
 * Cross-platform mouse click dispatcher.
 * On macOS: uses JNA -> CoreGraphics to bypass Robot's stale-position bug.
 * On Windows/Linux: uses java.awt.Robot (works fine there).
 */
public class NativeClicker {

    private static final boolean IS_MAC =
            System.getProperty("os.name", "").toLowerCase().contains("mac");

    // CoreGraphics constants
    private static final int kCGEventSourceStateHIDSystemState = 1;
    private static final int kCGHIDEventTap = 0;
    private static final int kCGEventLeftMouseDown = 1;
    private static final int kCGEventLeftMouseUp = 2;
    private static final int kCGEventRightMouseDown = 3;
    private static final int kCGEventRightMouseUp = 4;
    private static final int kCGMouseButtonLeft = 0;
    private static final int kCGMouseButtonRight = 1;

    // Non-mac fallback
    private final Robot robot;

    // Mac-specific (null on other platforms)
    private CoreGraphicsLib cg;
    private CoreFoundationLib cf;
    private Pointer eventSource;

    public static NativeClicker create(Robot robot) {
        return new NativeClicker(robot);
    }

    private NativeClicker(Robot robot) {
        this.robot = robot;
        if (IS_MAC) {
            try {
                cg = Native.load("/System/Library/Frameworks/CoreGraphics.framework/CoreGraphics",
                        CoreGraphicsLib.class);
                cf = Native.load("/System/Library/Frameworks/CoreFoundation.framework/CoreFoundation",
                        CoreFoundationLib.class);
                eventSource = cg.CGEventSourceCreate(kCGEventSourceStateHIDSystemState);
                if (eventSource == null) {
                    System.err.println("[NativeClicker] CGEventSourceCreate returned null — " +
                            "check Accessibility permissions. Falling back to Robot.");
                    cg = null;
                    cf = null;
                }
            } catch (UnsatisfiedLinkError e) {
                System.err.println("[NativeClicker] Failed to load CoreGraphics: " + e.getMessage() +
                        ". Falling back to Robot.");
                cg = null;
                cf = null;
                eventSource = null;
            }
        }
    }

    public void leftClick() {
        if (IS_MAC && cg != null) {
            postClick(kCGEventLeftMouseDown, kCGEventLeftMouseUp, kCGMouseButtonLeft);
        } else {
            robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
            robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        }
    }

    public void rightClick() {
        if (IS_MAC && cg != null) {
            postClick(kCGEventRightMouseDown, kCGEventRightMouseUp, kCGMouseButtonRight);
        } else {
            robot.mousePress(InputEvent.BUTTON3_DOWN_MASK);
            robot.mouseRelease(InputEvent.BUTTON3_DOWN_MASK);
        }
    }

    public void dispose() {
        if (eventSource != null && cf != null) {
            cf.CFRelease(eventSource);
            eventSource = null;
        }
    }

    private void postClick(int downType, int upType, int button) {
        CGPoint.ByValue pos = getCurrentMousePosition();

        Pointer mouseDown = cg.CGEventCreateMouseEvent(eventSource, downType, pos, button);
        cg.CGEventPost(kCGHIDEventTap, mouseDown);
        cf.CFRelease(mouseDown);

        Pointer mouseUp = cg.CGEventCreateMouseEvent(eventSource, upType, pos, button);
        cg.CGEventPost(kCGHIDEventTap, mouseUp);
        cf.CFRelease(mouseUp);
    }

    private CGPoint.ByValue getCurrentMousePosition() {
        Pointer event = cg.CGEventCreate(null);
        CGPoint.ByValue pos = cg.CGEventGetLocation(event);
        cf.CFRelease(event);
        return pos;
    }

    // --- JNA structures and interfaces ---

    public static class CGPoint extends Structure {
        public double x;
        public double y;

        @Override
        protected List<String> getFieldOrder() {
            return List.of("x", "y");
        }

        public static class ByValue extends CGPoint implements Structure.ByValue {}
    }

    interface CoreGraphicsLib extends Library {
        Pointer CGEventSourceCreate(int stateID);
        Pointer CGEventCreate(Pointer source);
        CGPoint.ByValue CGEventGetLocation(Pointer event);
        Pointer CGEventCreateMouseEvent(Pointer source, int mouseType, CGPoint.ByValue pos, int mouseButton);
        void CGEventPost(int tap, Pointer event);
    }

    interface CoreFoundationLib extends Library {
        void CFRelease(Pointer cf);
    }
}
