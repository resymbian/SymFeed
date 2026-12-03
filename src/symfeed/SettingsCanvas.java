package symfeed;

import java.util.Vector;
import javax.microedition.lcdui.Graphics;

/** Reader settings: text size, long-title carousel, about. */
public class SettingsCanvas extends BaseCanvas {
    private static final int ROW_H = 40;
    private static final int ROW_SIZE = 0;
    private static final int ROW_TITLES = 1;
    private static final int ROW_LAYOUT = 2;
    private static final int ROW_ABOUT = 3;
    private static final int ROW_BACK = 4;
    private static final int ROW_COUNT = 5;

    private int selected;

    public SettingsCanvas(SymFeedMidlet midlet) {
        super(midlet);
    }

    protected void paint(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        Ui.frame(g, w, h);
        Ui.header(g, "Settings", null, w);

        int top = contentTop();
        for (int row = 0; row < ROW_COUNT; row++) {
            int y = top + row * ROW_H;
            boolean isSelected = row == selected;
            if (isSelected) {
                g.setColor(Ui.SELECTED);
                g.fillRect(0, y, w, ROW_H);
                g.setColor(Ui.ACCENT);
                g.fillRect(0, y, 3, ROW_H);
            }
            g.setFont(settings().bodyFont());
            g.setColor(Ui.INK);
            g.drawString(label(row), Ui.PAD + 4, y + 10,
                    Graphics.TOP | Graphics.LEFT);
            String value = value(row);
            if (value.length() > 0) {
                g.setFont(settings().smallFont());
                g.setColor(isSelected ? Ui.ACCENT : Ui.MUTED);
                g.drawString(value, w - Ui.PAD, y + 12, Graphics.TOP | Graphics.RIGHT);
            }
            g.setColor(Ui.LINE);
            g.fillRect(Ui.PAD, y + ROW_H - 1, w - 2 * Ui.PAD, 1);
        }

        g.setFont(settings().smallFont());
        g.setColor(Ui.MUTED);
        Vector notes = Ui.wrap("News can show the picture beside the headline or "
                + "above it, with the title underneath.", settings().smallFont(),
                w - 2 * Ui.PAD);
        int y = top + ROW_COUNT * ROW_H + 12;
        for (int i = 0; i < notes.size(); i++) {
            g.drawString((String) notes.elementAt(i), Ui.PAD, y,
                    Graphics.TOP | Graphics.LEFT);
            y += settings().smallFont().getHeight() + 1;
        }

        Ui.softkeys(g, "Change", "Back", w, h);
    }

    private String label(int row) {
        switch (row) {
            case ROW_SIZE:
                return "Text size";
            case ROW_TITLES:
                return "Long titles";
            case ROW_LAYOUT:
                return "News layout";
            case ROW_ABOUT:
                return "About symfeed";
            default:
                return "Back";
        }
    }

    private String value(int row) {
        if (row == ROW_SIZE) {
            return settings().textSizeName();
        }
        if (row == ROW_TITLES) {
            return settings().titlesName();
        }
        if (row == ROW_LAYOUT) {
            return settings().layoutName();
        }
        return "";
    }

    private void change(int direction) {
        if (selected == ROW_SIZE) {
            settings().setTextSize(settings().getTextSize() + direction);
        } else if (selected == ROW_TITLES) {
            settings().toggleTitles();
        } else if (selected == ROW_LAYOUT) {
            settings().toggleLayout();
        }
        settings().save();
        repaint();
    }

    private void move(int delta) {
        selected += delta;
        if (selected < 0) {
            selected = ROW_BACK;
        } else if (selected > ROW_BACK) {
            selected = 0;
        }
        repaint();
    }

    protected void onLeftSoftkey() {
        change(1);
    }

    protected void onRightSoftkey() {
        midlet.showHome();
    }

    protected void keyPressed(int keyCode) {
        if (handleSoftkey(keyCode)) {
            return;
        }
        int action = action(keyCode);
        if (action == UP) {
            move(-1);
        } else if (action == DOWN) {
            move(1);
        } else if (action == LEFT) {
            change(-1);
        } else if (action == RIGHT) {
            change(1);
        } else if (action == FIRE) {
            activate();
        }
    }

    private void activate() {
        if (selected == ROW_SIZE || selected == ROW_TITLES
                || selected == ROW_LAYOUT) {
            change(1);
        } else if (selected == ROW_ABOUT) {
            midlet.showAbout();
        } else {
            midlet.showHome();
        }
    }
}
