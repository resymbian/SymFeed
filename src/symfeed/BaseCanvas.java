package symfeed;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Displayable;

/** Full-screen canvas base: no Symbian chrome, shared margins and commands. */
abstract class BaseCanvas extends Canvas implements CommandListener {
    protected final SymFeedMidlet midlet;
    protected final Command openCommand = new Command("Open", Command.OK, 1);
    protected final Command backCommand = new Command("Back", Command.BACK, 1);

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
}
