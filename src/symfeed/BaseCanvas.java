package symfeed;

import javax.microedition.lcdui.Canvas;

/**
 * Full-screen canvas base.
 *
 * The phone's soft keys are handled as ordinary key presses instead of MIDP
 * Commands: when a full-screen Canvas carries commands, S60 folds all of them
 * into one Options menu, so the custom "Options"/"Back" labels at the bottom
 * would lie and both soft keys would open the same menu. With no commands,
 * KEY_DEVICE1 (-6) and KEY_DEVICE2 (-7) arrive here and can do exactly what
 * the footer says.
 */
abstract class BaseCanvas extends Canvas {
    protected static final int SOFTKEY_LEFT = -6;   // EKeyDevice1 / left soft key
    protected static final int SOFTKEY_RIGHT = -7;  // EKeyDevice2 / right soft key

    protected final SymFeedMidlet midlet;

    BaseCanvas(SymFeedMidlet midlet) {
        this.midlet = midlet;
        setFullScreenMode(true);
    }

    protected Settings settings() {
        return midlet.getSettings();
    }

    protected int contentTop() {
        return Ui.HEADER_H + 2;
    }

    protected int contentBottom() {
        return getHeight() - Ui.FOOTER_H - 2;
    }

    protected int contentHeight() {
        return contentBottom() - contentTop();
    }

    protected void sizeChanged(int w, int h) {
        layoutChanged();
        repaint();
    }

    protected void layoutChanged() {
    }

    protected int action(int keyCode) {
        return getGameAction(keyCode);
    }

    /** Called at the top of each screen's keyPressed. */
    protected boolean handleSoftkey(int keyCode) {
        if (keyCode == SOFTKEY_LEFT) {
            onLeftSoftkey();
            return true;
        }
        if (keyCode == SOFTKEY_RIGHT) {
            onRightSoftkey();
            return true;
        }
        return false;
    }

    /** Left soft key: the action named in the footer (Options, Change, ...). */
    protected void onLeftSoftkey() {
    }

    /** Right soft key: normally Back or Exit. */
    protected void onRightSoftkey() {
    }
}
