package symfeed;

import java.util.Vector;
import javax.microedition.lcdui.Graphics;

/**
 * Start screen: the aggregated feed ("All sources") plus every source. Sources
 * can be opened, refreshed, added or removed from here.
 */
public class HomeCanvas extends BaseCanvas {
    private static final int ROW_H = 42;

    private int selected;
    private int scrollY;
    private boolean refreshing;

    public HomeCanvas(SymFeedMidlet midlet) {
        super(midlet);
    }

    private int rowCount() {
        return 1 + midlet.getFeeds().size();
    }

    private int totalArticles() {
        int total = 0;
        for (int i = 0; i < midlet.getFeeds().size(); i++) {
            total += ((Feed) midlet.getFeeds().elementAt(i)).getArticles().size();
        }
        return total;
    }

    private Feed feedAt(int row) {
        int index = row - 1;
        if (index < 0 || index >= midlet.getFeeds().size()) {
            return null;
        }
        return (Feed) midlet.getFeeds().elementAt(index);
    }

    public void rebuild() {
        int max = rowCount();
        if (selected >= max) {
            selected = max - 1;
        }
        if (selected < 0) {
            selected = 0;
        }
        ensureVisible();
        repaint();
    }

    public void setRefreshing(boolean refreshing) {
        this.refreshing = refreshing;
        repaint();
    }

    public void open(int row) {
        if (row == 0) {
            midlet.openAll();
        } else {
            Feed feed = feedAt(row);
            if (feed != null) {
                midlet.openFeed(feed);
            }
        }
    }

    private int viewportHeight() {
        return contentHeight();
    }

    private int maxScroll() {
        int total = rowCount() * ROW_H;
        int max = total - viewportHeight();
        return max < 0 ? 0 : max;
    }

    private void ensureVisible() {
        int top = selected * ROW_H;
        int bottom = top + ROW_H;
        if (top < scrollY) {
            scrollY = top;
        } else if (bottom > scrollY + viewportHeight()) {
            scrollY = bottom - viewportHeight();
        }
        int max = maxScroll();
        if (scrollY > max) {
            scrollY = max;
        }
        if (scrollY < 0) {
            scrollY = 0;
        }
    }

    private void move(int delta) {
        int next = selected + delta;
        if (next < 0 || next >= rowCount()) {
            return;
        }
        selected = next;
        ensureVisible();
        repaint();
    }

    protected void paint(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        Ui.frame(g, w, h);
        Ui.header(g, "symfeed", refreshing ? "refreshing…"
                : midlet.getFeeds().size() + " sources", w);

        if (midlet.getFeeds().size() == 0) {
            g.setFont(settings().titleFont());
            g.setColor(Ui.INK);
            g.drawString("No sources yet", w / 2, h / 2 - 24,
                    Graphics.TOP | Graphics.HCENTER);
            g.setFont(settings().bodyFont());
            g.setColor(Ui.MUTED);
            g.drawString("Options → Add source", w / 2, h / 2,
                    Graphics.TOP | Graphics.HCENTER);
            Ui.softkeys(g, "Options", "Exit", w, h);
            return;
        }

        int top = contentTop();
        int bottom = contentBottom();
        g.setClip(0, top, w, bottom - top);
        int y = top - scrollY;
        for (int i = 0; i < rowCount(); i++) {
            if (y + ROW_H > top && y < bottom) {
                drawRow(g, i, y, w);
            }
            y += ROW_H;
        }
        g.setClip(0, 0, w, h);
        Ui.scrollbar(g, w - 4, top, bottom - top, rowCount() * ROW_H, scrollY,
                bottom - top);
        Ui.softkeys(g, "Options", "Exit", w, h);
    }

    private void drawRow(Graphics g, int row, int y, int w) {
        boolean isSelected = row == selected;
        if (isSelected) {
            g.setColor(Ui.SELECTED);
            g.fillRect(0, y, w, ROW_H);
            g.setColor(Ui.ACCENT);
            g.fillRect(0, y, 3, ROW_H);
        }

        String title;
        String subtitle;
        if (row == 0) {
            title = "All sources";
            int count = totalArticles();
            subtitle = count == 0 ? "Nothing loaded yet"
                    : count + " articles from " + midlet.getFeeds().size() + " sources";
        } else {
            Feed feed = feedAt(row);
            title = feed.getTitle();
            int count = feed.getArticles().size();
            subtitle = count == 0 ? "Not loaded yet" : count + " articles";
        }

        g.setFont(settings().titleFont());
        g.setColor(Ui.INK);
        g.drawString(Ui.clip(title, settings().titleFont(), w - 2 * Ui.PAD),
                Ui.PAD + 4, y + 6, Graphics.TOP | Graphics.LEFT);
        g.setFont(settings().smallFont());
        g.setColor(isSelected ? Ui.ACCENT : Ui.MUTED);
        g.drawString(Ui.clip(subtitle, settings().smallFont(), w - 2 * Ui.PAD - 4),
                Ui.PAD + 4, y + 6 + settings().titleFont().getHeight() + 2,
                Graphics.TOP | Graphics.LEFT);

        g.setColor(Ui.LINE);
        g.fillRect(Ui.PAD, y + ROW_H - 1, w - 2 * Ui.PAD, 1);
    }

    private void openMenu() {
        Vector items = new Vector();
        items.addElement(new MenuCanvas.Item("Open", new Runnable() {
            public void run() {
                open(selected);
            }
        }));
        items.addElement(new MenuCanvas.Item("Add source", new Runnable() {
            public void run() {
                midlet.newSource();
            }
        }));
        items.addElement(new MenuCanvas.Item("Refresh all", new Runnable() {
            public void run() {
                midlet.refreshAll(HomeCanvas.this);
            }
        }));
        items.addElement(new MenuCanvas.Item("Remove source", new Runnable() {
            public void run() {
                midlet.confirmRemove(feedAt(selected));
            }
        }));
        items.addElement(new MenuCanvas.Item("Settings", new Runnable() {
            public void run() {
                midlet.showSettings();
            }
        }));
        items.addElement(new MenuCanvas.Item("About", new Runnable() {
            public void run() {
                midlet.showAbout();
            }
        }));
        items.addElement(new MenuCanvas.Item("Exit", new Runnable() {
            public void run() {
                midlet.exit();
            }
        }));
        midlet.getDisplay().setCurrent(new MenuCanvas(midlet, this, items));
    }

    protected void onLeftSoftkey() {
        openMenu();
    }

    protected void onRightSoftkey() {
        midlet.exit();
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
        } else if (action == FIRE) {
            open(selected);
        } else if (keyCode >= KEY_NUM1 && keyCode <= KEY_NUM9) {
            int row = keyCode - KEY_NUM1;
            if (row < rowCount()) {
                selected = row;
                ensureVisible();
                repaint();
            }
        } else if (keyCode == KEY_STAR) {
            midlet.refreshAll(this);
        }
    }

    protected void keyRepeated(int keyCode) {
        int action = action(keyCode);
        if (action == UP) {
            move(-1);
        } else if (action == DOWN) {
            move(1);
        }
    }

}
