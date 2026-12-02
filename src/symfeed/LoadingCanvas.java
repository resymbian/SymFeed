package symfeed;

import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Graphics;

/** Small full-screen "working…" screen used while a source is checked. */
public class LoadingCanvas extends BaseCanvas {
    private final String message;
    private boolean shown;
    private int dots;

    public LoadingCanvas(SymFeedMidlet midlet, String message) {
        super(midlet);
        this.message = message;
    }

    protected void paint(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        Ui.frame(g, w, h);
        Ui.header(g, "symfeed", null, w);

        StringBuffer label = new StringBuffer(message);
        for (int i = 0; i < dots; i++) {
            label.append('.');
        }
        g.setFont(settings().bodyFont());
        g.setColor(Ui.INK);
        g.drawString(label.toString(), w / 2, h / 2 - 8,
                Graphics.TOP | Graphics.HCENTER);
        Ui.softkeys(g, null, null, w, h);
        g.setFont(settings().smallFont());
        g.setColor(Ui.MUTED);
        g.drawString("Please wait", w / 2, h - Ui.FOOTER_H
                + (Ui.FOOTER_H - settings().smallFont().getHeight()) / 2,
                Graphics.TOP | Graphics.HCENTER);
    }

    protected void showNotify() {
        shown = true;
        Thread thread = new Thread(new Runnable() {
            public void run() {
                while (shown) {
                    try {
                        Thread.sleep(350);
                    } catch (InterruptedException e) {
                        return;
                    }
                    dots = (dots + 1) % 4;
                    repaint();
                }
            }
        });
        thread.start();
    }

    protected void hideNotify() {
        shown = false;
    }

    public void commandAction(Command c, Displayable d) {
    }
}
