package symfeed;

import java.util.Vector;
import javax.microedition.io.ConnectionNotFoundException;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * Full-screen reader: headline, the cover picture, the text and any other
 * pictures the item carries, on a white page.
 */
public class ArticleCanvas extends BaseCanvas implements ImageLoader.Listener {
    private static final int TEXT = 0;
    private static final int IMAGE = 1;
    private static final int GAP = 2;

    private static final int PLACEHOLDER_H = 96;

    private static final class Block {
        int kind;
        String text;
        Font font;
        int color;
        String url;
        int height;
        int y;

        static Block line(String text, Font font, int color, int height) {
            Block block = new Block();
            block.kind = TEXT;
            block.text = text;
            block.font = font;
            block.color = color;
            block.height = height;
            return block;
        }

        static Block picture(String url, int height) {
            Block block = new Block();
            block.kind = IMAGE;
            block.url = url;
            block.height = height;
            return block;
        }

        static Block gap(int height) {
            Block block = new Block();
            block.kind = GAP;
            block.height = height;
            return block;
        }
    }

    private final Feed feed;
    private final Article article;
    private final Vector blocks = new Vector();
    private int scrollY;
    private int totalHeight;
    private int imageWidth = 1;

    public ArticleCanvas(SymFeedMidlet midlet, Feed feed, Article article) {
        super(midlet);
        this.feed = feed;
        this.article = article;
        build();
    }

    private int contentWidth() {
        int width = getWidth() - 2 * Ui.PAD;
        return width < 20 ? 20 : width;
    }

    private int imageMaxHeight() {
        int height = getHeight() / 2;
        return height < 80 ? 80 : height;
    }

    private void build() {
        blocks.removeAllElements();
        imageWidth = contentWidth();
        int width = imageWidth;

        addText(article.getTitle(), settings().titleFont(), Ui.INK, width);
        gap(8);

        String[] images = article.getImages();
        if (images.length > 0) {
            addPicture(images[0], width);
            gap(12);
        }

        String body = article.getBody();
        if (body.length() == 0) {
            addText("This item has no text. Use Options → Open link to read it "
                    + "in the browser.", settings().bodyFont(), Ui.MUTED, width);
        } else {
            addText(body, settings().bodyFont(), Ui.BODY, width);
        }

        for (int i = 1; i < images.length; i++) {
            gap(12);
            addPicture(images[i], width);
        }
        gap(10);

        totalHeight = 0;
        for (int i = 0; i < blocks.size(); i++) {
            Block block = (Block) blocks.elementAt(i);
            block.y = totalHeight;
            totalHeight += block.height;
        }
        int max = totalHeight - contentHeight();
        if (scrollY > max) {
            scrollY = max < 0 ? 0 : max;
        }
    }

    private void addText(String text, Font font, int color, int width) {
        Vector wrapped = Ui.wrap(text, font, width);
        int lineHeight = font.getHeight() + 1;
        for (int i = 0; i < wrapped.size(); i++) {
            blocks.addElement(Block.line((String) wrapped.elementAt(i), font,
                    color, lineHeight));
        }
    }

    private void addPicture(String url, int width) {
        ImageLoader loader = ImageLoader.getInstance();
        Image image = loader.getLarge(url, width);
        if (image == null && loader.isMissing(url, width)) {
            return;
        }
        if (image == null) {
            loader.requestLarge(url, width, imageMaxHeight());
        }
        int height = image == null ? PLACEHOLDER_H : image.getHeight();
        blocks.addElement(Block.picture(url, height));
    }

    private void gap(int height) {
        blocks.addElement(Block.gap(height));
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

    protected void showNotify() {
        ImageLoader.getInstance().setListener(this);
        if (blocks.size() > 0) {
            build();
        }
    }

    protected void paint(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        Ui.frame(g, w, h);
        Ui.header(g, feed.getTitle(), Ui.shortDate(article.getDate()), w);

        int top = contentTop();
        int view = contentBottom() - top;
        g.setClip(0, top, w, view);

        for (int i = 0; i < blocks.size(); i++) {
            Block block = (Block) blocks.elementAt(i);
            int y = top + block.y - scrollY;
            if (y + block.height < top || y > top + view) {
                continue;
            }
            if (block.kind == TEXT) {
                g.setFont(block.font);
                g.setColor(block.color);
                g.drawString(block.text, Ui.PAD, y, Graphics.TOP | Graphics.LEFT);
            } else if (block.kind == IMAGE) {
                drawPicture(g, block, y, w);
            }
        }
        g.setClip(0, 0, w, h);

        Ui.scrollbar(g, w - 4, top, view, totalHeight, scrollY, view);
        Ui.softkeys(g, "Options", "Back", w, h);
    }

    private void drawPicture(Graphics g, Block block, int y, int w) {
        Image image = ImageLoader.getInstance().getLarge(block.url, imageWidth);
        if (image == null) {
            int x = Ui.PAD;
            g.setColor(Ui.PANEL);
            g.fillRect(x, y, imageWidth, block.height);
            g.setColor(Ui.LINE);
            g.drawRect(x, y, imageWidth - 1, block.height - 1);
            g.setFont(settings().smallFont());
            g.setColor(Ui.MUTED);
            g.drawString("Loading picture…", w / 2, y + block.height / 2,
                    Graphics.TOP | Graphics.HCENTER);
            return;
        }
        int x = Ui.PAD + (imageWidth - image.getWidth()) / 2;
        g.setColor(Ui.LINE);
        g.drawRect(x, y, image.getWidth() - 1, image.getHeight() - 1);
        g.drawImage(image, x, y, Graphics.TOP | Graphics.LEFT);
    }

    /** Called from the downloader thread: relayout on the UI thread. */
    public void imageLoaded() {
        midlet.getDisplay().callSerially(new Runnable() {
            public void run() {
                build();
                repaint();
            }
        });
    }

    private void openMenu() {
        Vector menu = new Vector();
        if (article.getLink().length() > 0) {
            menu.addElement(new MenuCanvas.Item("Open link", new Runnable() {
                public void run() {
                    openLink();
                }
            }));
        }
        menu.addElement(new MenuCanvas.Item("Back", new Runnable() {
            public void run() {
                midlet.backToArticles(feed);
            }
        }));
        midlet.getDisplay().setCurrent(new MenuCanvas(midlet, this, menu));
    }

    protected void onLeftSoftkey() {
        openMenu();
    }

    protected void onRightSoftkey() {
        midlet.backToArticles(feed);
    }

    protected void keyPressed(int keyCode) {
        if (handleSoftkey(keyCode)) {
            return;
        }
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

}
