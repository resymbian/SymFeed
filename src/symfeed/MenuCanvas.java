package symfeed;

import java.util.Vector;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Graphics;

/**
 * In-app menu opened by the left soft key. It is a normal canvas rather than a
 * MIDP command menu so the hardware left/right keys keep the behaviour printed
 * in the footer: Select and Back.
 */
public class MenuCanvas extends BaseCanvas {
    static final class Item {
        final String label;
        final Runnable action;

        Item(String label, Runnable action) {
            this.label = label;
            this.action = action;
        }
    }

    private static final int ROW_H = 38;

    private final Displayable owner;
    private final Vector items;
    private int selected;

    MenuCanvas(SymFeedMidlet midlet, Displayable owner, Vector items) {
        super(midlet);
        this.owner = owner;
        this.items = items;
    }

    protected void paint(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        Ui.frame(g, w, h);
        Ui.header(g, "Options", null, w);

        int top = contentTop();
        for (int i = 0; i < items.size(); i++) {
            int y = top + i * ROW_H;
            if (y + ROW_H > contentBottom()) {
                break;
            }
            boolean isSelected = i == selected;
            if (isSelected) {
                g.setColor(Ui.SELECTED);
                g.fillRect(0, y, w, ROW_H);
                g.setColor(Ui.ACCENT);
                g.fillRect(0, y, 3, ROW_H);
            }
            Item item = (Item) items.elementAt(i);
            g.setFont(settings().bodyFont());
            g.setColor(Ui.INK);
            g.drawString(item.label, Ui.PAD + 4, y + 9,
                    Graphics.TOP | Graphics.LEFT);
            g.setColor(Ui.LINE);
            g.fillRect(Ui.PAD, y + ROW_H - 1, w - 2 * Ui.PAD, 1);
        }

        Ui.softkeys(g, "Select", "Back", w, h);
    }

    private void move(int delta) {
        selected += delta;
        if (selected < 0) {
            selected = items.size() - 1;
        }
        else if (selected >= items.size()) {
            selected = 0;
        }
        repaint();
    }

    private void activate() {
        if (selected < 0 || selected >= items.size()) {
            return;
        }
        Item item = (Item) items.elementAt(selected);
        midlet.getDisplay().setCurrent(owner);
        item.action.run();
    }

    private void close() {
        midlet.getDisplay().setCurrent(owner);
    }

    protected void onLeftSoftkey() {
        activate();
    }

    protected void onRightSoftkey() {
        close();
    }

    protected void keyPressed(int keyCode) {
        if (handleSoftkey(keyCode)) {
            return;
        }
        int action = action(keyCode);
        if (action == UP) {
            move(-1);
        }
        else if (action == DOWN) {
            move(1);
        }
        else if (action == FIRE) {
            activate();
        }
    }
}
