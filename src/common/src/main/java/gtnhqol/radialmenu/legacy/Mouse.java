package gtnhqol.radialmenu.legacy;

//#if <=26.2
import org.lwjgl.glfw.GLFW;
//#else
import org.lwjgl.sdl.SDLMouse;
//#endif

/** Mouse state as the original's library gave it: positions in window pixels, y counted from the bottom. */
public final class Mouse {

    private static int wheel;
    private static int eventX;
    private static int eventY;

    private Mouse() {}

    static void setEvent(double x, double y, double guiScaleX, double guiScaleY, int wheelDelta) {
        eventX = (int) (x * guiScaleX);
        eventY = Mc.displayHeight() - (int) (y * guiScaleY) - 1;
        wheel = wheelDelta;
    }

    public static int getEventDWheel() {
        return wheel;
    }

    public static int getEventX() {
        return eventX;
    }

    public static int getEventY() {
        return eventY;
    }

    public static int getButtonCount() {
        return 8;
    }

    /** {@code button} is the game's own number for it, as a key binding holds it. */
    public static boolean isButtonDown(int button) {
        //#if <=26.2
        return GLFW.glfwGetMouseButton(Mc.window(), button) == GLFW.GLFW_PRESS;
        //#else
        if (button <= 0 || button > 31) return false;
        return (SDLMouse.SDL_GetMouseState((java.nio.FloatBuffer) null, null) & (1 << (button - 1))) != 0;
        //#endif
    }

    public static void setCursorPosition(int x, int y) {
        //#if <=26.2
        GLFW.glfwSetCursorPos(Mc.window(), x, Mc.displayHeight() - y);
        //#else
        SDLMouse.SDL_WarpMouseInWindow(Mc.window(), x, Mc.displayHeight() - y);
        //#endif
    }
}
