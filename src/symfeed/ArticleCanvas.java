package symfeed;

import java.util.Vector;
import javax.microedition.io.ConnectionNotFoundException;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;

/** Full-screen article: title, source, date and the plain-text body. */
public class ArticleCanvas extends BaseCanvas {
    private static final class Line {
        final String text;
        final Font font;
        final int color;

        Line(String text, Font font, int color) {
            this.text = text;
            this.font = font;
            this.color = color;
        }
    }

    private final Feed feed;
    private final Article article;
    private final Vector lines = new Vector();
    private final Command linkCommand = new Command("Open link", Command.SCREEN, 2);
    private int scrollY;
    private int totalHeight;

    public ArticleCanvas(SymFeedMidlet midlet, Feed feed, Article article) {
        super(midlet);
        this.feed = feed;
        this.article = article;
        addCommand(backCommand);
        if (article.getLink().length() > 0) {
            addCommand(linkCommand);
        }
        setCommandListener(this);
        build();
    }

    private void build() {
        lines.removeAllElements();
        int width = getWidth() - 2 * Ui.PAD;

        add(article.getTitle(), settings().titleFont(), Ui.INK, width);
        blank(4);

        String meta = feed.getTitle();
        String date = Ui.shortDate(article.getDate());
        if (date.length() > 0) {
            meta = meta + " · " + date;
        }
        add(meta, settings().smallFont(), Ui.ACCENT, width);
        blank(10);

        String body = article.getBody();
        if (body.length() == 0) {
            body = "This item has no text. Use Options → Open link to read it "
                    + "in the browser.";
        }
        add(body, settings().bodyFont(), 0xd5e2ec, width);

        totalHeight = 0;
        for (int i = 0; i < lines.size(); i++) {
            Line line = (Line) lines.elementAt(i);
            totalHeight += line.font.getHeight() + 1;
        }
    }

    private void add(String text, Font font, int color, int width) {
        Vector wrapped = Ui.wrap(text, font, width);
        for (int i = 0; i < wrapped.size(); i++) {
            lines.addElement(new Line((String) wrapped.elementAt(i), font, color));
        }
    }

    private void blank(int height) {
        int lineHeight = settings().smallFont().getHeight() + 1;
        int count = height / lineHeight;
        if (count < 1) {
            count = 1;
        }
        for (int i = 0; i < count; i++) {
            lines.addElement(new Line("", settings().smallFont(), Ui.BG));
        }
    }

    private int maxScroll() {
        int max = totalHeight - contentHeight();
        return max < 0 ? 0 : max;
    }

    private void scroll(int delta) {
        scrollY += delta;
        if (scrollY > maxScroll()) {
            scrollY = maxScroll();
        }
        if (scrollY < 0) {
            scrollY = 0;
        }
        repaint();
    }

    protected void layoutChanged() {
        build();
        scrollY = 0;
    }

    protected void paint(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        Ui.frame(g, w, h);
        Ui.header(g, feed.getTitle(), Ui.shortDate(article.getDate()), w);

        int top = contentTop();
        int view = contentBottom() - top;
        g.setClip(0, top, w, view);
        int y = top - scrollY;
        for (int i = 0; i < lines.size(); i++) {
            Line line = (Line) lines.elementAt(i);
            int lineHeight = line.font.getHeight() + 1;
            if (y + lineHeight >= top && y <= top + view) {
                g.setFont(line.font);
                g.setColor(line.color);
                g.drawString(line.text, Ui.PAD, y, Graphics.TOP | Graphics.LEFT);
            }
            y += lineHeight;
        }
        g.setClip(0, 0, w, h);
        Ui.scrollbar(g, w - 3, top, view, totalHeight, scrollY, view);
        Ui.footer(g, "↑↓ scroll · 4/6 page · ← back", w, h);
    }

    protected void keyPressed(int keyCode) {
        int action = action(keyCode);
        int step = settings().bodyFont().getHeight() + 1;
        if (action == UP) {
            scroll(-step);
        } else if (action == DOWN) {
            scroll(step);
        } else if (action == LEFT) {
            midlet.backToArticles(feed);
        } else if (action == FIRE) {
            openLink();
        } else if (keyCode == KEY_NUM4) {
            scroll(-(contentHeight() - step));
        } else if (keyCode == KEY_NUM6) {
            scroll(contentHeight() - step);
        } else if (keyCode == KEY_NUM2) {
            scroll(-step);
        } else if (keyCode == KEY_NUM8) {
            scroll(step);
        }
    }

    protected void keyRepeated(int keyCode) {
        int step = settings().bodyFont().getHeight() + 1;
        int action = action(keyCode);
        if (action == UP) {
            scroll(-step);
        } else if (action == DOWN) {
            scroll(step);
        }
    }

    private void openLink() {
        if (article.getLink().length() == 0) {
            return;
        }
        try {
            midlet.platformRequest(article.getLink());
        } catch (ConnectionNotFoundException e) {
            midlet.alert("Open link", "No browser available for this link.", this);
        } catch (Exception e) {
            midlet.alert("Open link", "Cannot open the link.", this);
        }
    }

    public void commandAction(Command c, Displayable d) {
        if (c == backCommand) {
            midlet.backToArticles(feed);
        } else if (c == linkCommand) {
            openLink();
        }
    }
}
