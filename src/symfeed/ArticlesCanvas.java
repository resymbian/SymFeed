package symfeed;

import java.util.Vector;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * Headline list. With no feed it is the aggregated feed: every source mixed,
 * each row naming where it comes from. Long titles either scroll in place or
 * wrap, depending on the reader setting.
 */
public class ArticlesCanvas extends BaseCanvas implements ImageLoader.Listener {
    static final class Item {
        final Article article;
        final Feed feed;

        Item(Article article, Feed feed) {
            this.article = article;
            this.feed = feed;
        }
    }

    private static final int PHOTO_H = 96;
    private static final int PHOTO_GAP = 6;

    private final Feed feed;

    private final Vector items = new Vector();
    private final Vector heights = new Vector();
    private static final int ROW_PAD = 7;
    private int[] tops = new int[0];
    private int selected;
    private int scrollY;
    private boolean loading;
    private String error;
    private int marqueeOffset;
    private Thread marquee;
    private boolean shown;

    public ArticlesCanvas(SymFeedMidlet midlet, Feed feed) {
        super(midlet);
        this.feed = feed;
        ImageLoader.getInstance().setListener(this);
        rebuild();
    }

    public Feed getFeed() {
        return feed;
    }

    public void setLoading(boolean loading) {
        this.loading = loading;
        if (loading) {
            error = null;
        }
        repaint();
    }

    public void setError(String error) {
        this.error = error;
        repaint();
    }

    public void rebuild() {
        items.removeAllElements();
        heights.removeAllElements();

        if (feed != null) {
            appendArticles(feed);
        } else {
            Vector feeds = midlet.getFeeds();
            int max = 0;
            for (int i = 0; i < feeds.size(); i++) {
                int size = ((Feed) feeds.elementAt(i)).getArticles().size();
                if (size > max) {
                    max = size;
                }
            }
            // Round-robin so the aggregated feed mixes sources instead of
            // showing one source after another.
            for (int index = 0; index < max; index++) {
                for (int i = 0; i < feeds.size(); i++) {
                    Feed source = (Feed) feeds.elementAt(i);
                    if (index < source.getArticles().size()) {
                        items.addElement(new Item((Article) source.getArticles()
                                .elementAt(index), source));
                    }
                }
            }
        }

        recalc();
        if (items.size() == 0) {
            selected = 0;
            scrollY = 0;
        } else if (selected >= items.size()) {
            selected = items.size() - 1;
        }
        ensureVisible();
        repaint();
    }

    private void appendArticles(Feed source) {
        Vector articles = source.getArticles();
        for (int i = 0; i < articles.size(); i++) {
            items.addElement(new Item((Article) articles.elementAt(i), source));
        }
    }

    private int textX() {
        return Ui.PAD + Ui.THUMB + 10;
    }

    private int columnWidth() {
        int width = getWidth() - textX() - Ui.PAD - 4;
        return width < 24 ? 24 : width;
    }

    private void recalc() {
        Font titleFont = settings().titleFont();
        Font smallFont = settings().smallFont();
        int textWidth = columnWidth();
        int total = 0;
        for (int i = 0; i < items.size(); i++) {
            Item item = (Item) items.elementAt(i);
            int rowHeight;
            if (photoAbove(item)) {
                int titleLines = Ui.wrap(item.article.getTitle(), titleFont,
                        getWidth() - 2 * Ui.PAD).size();
                int textHeight = titleLines * (titleFont.getHeight() + 1) + 4
                        + smallFont.getHeight();
                rowHeight = PHOTO_H + PHOTO_GAP + textHeight + 2 * ROW_PAD;
            } else {
                int titleLines = 1;
                if (settings().getTitles() == Settings.TITLES_WRAP) {
                    titleLines = Ui.wrap(item.article.getTitle(), titleFont, textWidth).size();
                }
                int textHeight = titleLines * (titleFont.getHeight() + 1) + 4
                        + smallFont.getHeight();
                rowHeight = (textHeight > Ui.THUMB ? textHeight : Ui.THUMB) + 2 * ROW_PAD;
            }
            heights.addElement(new Integer(rowHeight));
            total += rowHeight;
        }
        tops = new int[items.size() + 1];
        int y = 0;
        for (int i = 0; i < items.size(); i++) {
            tops[i] = y;
            y += ((Integer) heights.elementAt(i)).intValue();
        }
        tops[items.size()] = y;
    }

    private int totalHeight() {
        return tops.length == 0 ? 0 : tops[tops.length - 1];
    }

    private int heightAt(int index) {
        return ((Integer) heights.elementAt(index)).intValue();
    }

    private void ensureVisible() {
        if (items.size() == 0) {
            scrollY = 0;
            return;
        }
        int top = tops[selected];
        int bottom = top + heightAt(selected);
        int view = contentHeight();
        if (top < scrollY) {
            scrollY = top;
        } else if (bottom > scrollY + view) {
            scrollY = bottom - view;
        }
        int max = totalHeight() - view;
        if (scrollY > max) {
            scrollY = max;
        }
        if (scrollY < 0) {
            scrollY = 0;
        }
    }

    private void move(int delta) {
        int next = selected + delta;
        if (next < 0 || next >= items.size()) {
            return;
        }
        selected = next;
        marqueeOffset = 0;
        ensureVisible();
        repaint();
    }

    protected void layoutChanged() {
        if (items.size() > 0) {
            heights.removeAllElements();
            recalc();
            ensureVisible();
        }
    }

    protected void paint(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        Ui.frame(g, w, h);
        String title = feed == null ? "All sources" : feed.getTitle();
        String right = loading ? "loading…" : (error != null ? "error"
                : items.size() + " items");
        Ui.header(g, title, right, w);

        if (items.size() == 0) {
            g.setFont(settings().bodyFont());
            g.setColor(Ui.MUTED);
            String message;
            if (loading) {
                message = "Loading…";
            } else if (error != null) {
                g.setColor(Ui.DANGER);
                message = error;
            } else if (feed == null && midlet.getFeeds().size() == 0) {
                message = "No sources yet. Add one from Options.";
            } else {
                message = "No articles in this feed.";
            }
            Vector lines = Ui.wrap(message, settings().bodyFont(), w - 2 * Ui.PAD * 2);
            int y = contentTop() + contentHeight() / 2 - lines.size() * 9;
            for (int i = 0; i < lines.size(); i++) {
                g.drawString((String) lines.elementAt(i), w / 2, y,
                        Graphics.TOP | Graphics.HCENTER);
                y += settings().bodyFont().getHeight() + 1;
            }
            Ui.softkeys(g, "Options", "Back", w, h);
            return;
        }

        int top = contentTop();
        int bottom = contentBottom();
        int view = bottom - top;
        g.setClip(0, top, w, view);
        int y = top - scrollY;
        for (int i = 0; i < items.size(); i++) {
            int rowHeight = heightAt(i);
            if (y + rowHeight > top && y < bottom) {
                drawRow(g, i, y, rowHeight, w);
            }
            y += rowHeight;
        }
        g.setClip(0, 0, w, h);
        Ui.scrollbar(g, w - 4, top, view, totalHeight(), scrollY, view);
        Ui.softkeys(g, "Options", "Back", w, h);
    }

    private void drawRow(Graphics g, int index, int y, int rowHeight, int w) {
        Item item = (Item) items.elementAt(index);
        boolean isSelected = index == selected;
        Font titleFont = settings().titleFont();
        Font smallFont = settings().smallFont();
        int textX = textX();
        int textWidth = columnWidth();
        int lineHeight = titleFont.getHeight() + 1;

        if (isSelected) {
            g.setColor(Ui.SELECTED);
            g.fillRect(0, y, w, rowHeight);
            g.setColor(Ui.ACCENT);
            g.fillRect(0, y, 3, rowHeight);
        }

        if (photoAbove(item)) {
            drawPhotoAbove(g, item, y, rowHeight, w, titleFont, smallFont);
            return;
        }

        // Every block is measured first so wrapped titles never run over the
        // source line or into the next row.
        Vector lines = null;
        int titleLines = 1;
        if (settings().getTitles() == Settings.TITLES_WRAP) {
            lines = Ui.wrap(item.article.getTitle(), titleFont, textWidth);
            titleLines = lines.size();
        }
        int textHeight = titleLines * lineHeight + 4 + smallFont.getHeight();
        int textTop = y + (rowHeight - textHeight) / 2;

        drawThumb(g, item, Ui.PAD, y + (rowHeight - Ui.THUMB) / 2);

        g.setFont(titleFont);
        g.setColor(Ui.INK);
        if (lines != null) {
            int lineY = textTop;
            for (int i = 0; i < lines.size(); i++) {
                g.drawString((String) lines.elementAt(i), textX, lineY,
                        Graphics.TOP | Graphics.LEFT);
                lineY += lineHeight;
            }
        } else if (isSelected
                && Ui.needsMarquee(item.article.getTitle(), titleFont, textWidth)) {
            Ui.marquee(g, item.article.getTitle(), titleFont, textX, textTop,
                    textWidth, marqueeOffset);
        } else {
            g.drawString(Ui.clip(item.article.getTitle(), titleFont, textWidth),
                    textX, textTop, Graphics.TOP | Graphics.LEFT);
        }

        drawMeta(g, item, textTop + titleLines * lineHeight + 4, textX, textWidth);

        g.setColor(Ui.LINE);
        g.fillRect(textX, y + rowHeight - 1, w - textX - Ui.PAD, 1);
    }

    private boolean photoAbove(Item item) {
        return settings().getLayout() == Settings.LAYOUT_ABOVE
                && item.article.getImage().length() > 0;
    }

    /** Photo across the row, then the headline and its source below it. */
    private void drawPhotoAbove(Graphics g, Item item, int y, int rowHeight,
            int w, Font titleFont, Font smallFont) {
        int width = w - 2 * Ui.PAD;
        int photoY = y + ROW_PAD;
        String url = item.article.getImage();
        Image image = ImageLoader.getInstance().getLarge(url, width);

        if (image == null && !ImageLoader.getInstance().isMissing(url, width)) {
            ImageLoader.getInstance().requestLarge(url, width, PHOTO_H);
        }

        if (image != null) {
            int ix = Ui.PAD + (width - image.getWidth()) / 2;
            int iy = photoY + (PHOTO_H - image.getHeight()) / 2;
            g.setColor(Ui.LINE);
            g.drawRect(ix, iy, image.getWidth() - 1, image.getHeight() - 1);
            g.drawImage(image, ix, iy, Graphics.TOP | Graphics.LEFT);
        } else {
            g.setColor(Ui.PANEL);
            g.fillRect(Ui.PAD, photoY, width, PHOTO_H);
            g.setColor(Ui.LINE);
            g.drawRect(Ui.PAD, photoY, width - 1, PHOTO_H - 1);
            g.setFont(settings().smallFont());
            g.setColor(Ui.MUTED);
            g.drawString("Loading picture…", w / 2, photoY + PHOTO_H / 2,
                    Graphics.TOP | Graphics.HCENTER);
        }

        int textY = photoY + PHOTO_H + PHOTO_GAP;
        int lineHeight = titleFont.getHeight() + 1;
        Vector lines = Ui.wrap(item.article.getTitle(), titleFont, width);

        g.setFont(titleFont);
        g.setColor(Ui.INK);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString((String) lines.elementAt(i), Ui.PAD, textY,
                    Graphics.TOP | Graphics.LEFT);
            textY += lineHeight;
        }

        drawMeta(g, item, textY + 4, Ui.PAD, width);

        g.setColor(Ui.LINE);
        g.fillRect(Ui.PAD, y + rowHeight - 1, width, 1);
    }

    /** Source name on the left, date on the right, never on top of each other. */
    private void drawMeta(Graphics g, Item item, int y, int x, int width) {
        Font smallFont = settings().smallFont();
        String date = Ui.shortDate(item.article.getDate());
        String source = feed == null ? item.feed.getTitle() : "";

        g.setFont(smallFont);
        if (source.length() > 0) {
            int room = width;
            if (date.length() > 0) {
                room = width - smallFont.stringWidth(date) - 10;
            }
            g.setColor(Ui.ACCENT);
            g.drawString(Ui.clip(source, smallFont, room), x, y,
                    Graphics.TOP | Graphics.LEFT);
        }
        if (date.length() > 0) {
            g.setColor(Ui.MUTED);
            g.drawString(date, x + width, y, Graphics.TOP | Graphics.RIGHT);
        }
    }

    private void drawThumb(Graphics g, Item item, int x, int y) {
        String url = item.article.getImage();
        Image image = ImageLoader.getInstance().get(url);
        if (image == null && url.length() > 0) {
            ImageLoader.getInstance().request(url);
        }
        if (image != null) {
            int ix = x + (Ui.THUMB - image.getWidth()) / 2;
            int iy = y + (Ui.THUMB - image.getHeight()) / 2;
            g.drawImage(image, ix, iy, Graphics.TOP | Graphics.LEFT);
            return;
        }
        g.setColor(Ui.PANEL);
        g.fillRect(x, y, Ui.THUMB, Ui.THUMB);
        g.setColor(Ui.LINE);
        g.drawRect(x, y, Ui.THUMB - 1, Ui.THUMB - 1);
        String initial = item.feed.getTitle();
        if (initial.length() > 0) {
            initial = initial.substring(0, 1).toUpperCase();
        }
        g.setFont(settings().titleFont());
        g.setColor(Ui.MUTED);
        g.drawString(initial, x + Ui.THUMB / 2, y + (Ui.THUMB
                - settings().titleFont().getHeight()) / 2,
                Graphics.TOP | Graphics.HCENTER);
    }

    public void imageLoaded() {
        repaint();
    }

    private boolean selectedNeedsMarquee() {
        if (settings().getTitles() != Settings.TITLES_SCROLL
                || selected < 0 || selected >= items.size()) {
            return false;
        }
        Item item = (Item) items.elementAt(selected);
        if (photoAbove(item)) {
            return false;
        }
        int textWidth = columnWidth();
        return Ui.needsMarquee(item.article.getTitle(), settings().titleFont(),
                textWidth);
    }

    protected void showNotify() {
        shown = true;
        ImageLoader.getInstance().setListener(this);
        if (settings().getTitles() != Settings.TITLES_SCROLL) {
            return;
        }
        marquee = new Thread(new Runnable() {
            public void run() {
                while (shown) {
                    try {
                        Thread.sleep(120);
                    } catch (InterruptedException e) {
                        return;
                    }
                    marqueeOffset += 3;
                    if (selectedNeedsMarquee()) {
                        repaint();
                    }
                }
            }
        });
        marquee.start();
    }

    protected void hideNotify() {
        shown = false;
        marquee = null;
    }

    private void openSelected() {
        if (selected < 0 || selected >= items.size()) {
            return;
        }
        Item item = (Item) items.elementAt(selected);
        midlet.showArticle(item.feed, item.article);
    }

    private void openMenu() {
        Vector menu = new Vector();
        menu.addElement(new MenuCanvas.Item("Open", new Runnable() {
            public void run() {
                openSelected();
            }
        }));
        menu.addElement(new MenuCanvas.Item("Refresh", new Runnable() {
            public void run() {
                midlet.reload(ArticlesCanvas.this);
            }
        }));
        menu.addElement(new MenuCanvas.Item("All sources", new Runnable() {
            public void run() {
                midlet.showHome();
            }
        }));
        menu.addElement(new MenuCanvas.Item("Back", new Runnable() {
            public void run() {
                midlet.showHome();
            }
        }));
        midlet.getDisplay().setCurrent(new MenuCanvas(midlet, this, menu));
    }

    protected void onLeftSoftkey() {
        openMenu();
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
            midlet.showHome();
        } else if (action == FIRE) {
            openSelected();
        } else if (keyCode >= KEY_NUM1 && keyCode <= KEY_NUM9) {
            int index = keyCode - KEY_NUM1;
            if (index < items.size()) {
                selected = index;
                marqueeOffset = 0;
                ensureVisible();
                repaint();
            }
        } else if (keyCode == KEY_STAR) {
            midlet.reload(this);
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
