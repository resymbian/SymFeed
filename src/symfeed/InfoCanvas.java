package symfeed;

import java.util.Vector;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Graphics;

/** Plain full-screen text page (about). */
public class InfoCanvas extends BaseCanvas {
    private final String title;
    private final String body;

    public InfoCanvas(SymFeedMidlet midlet, String title, String body) {
        super(midlet);
        this.title = title;
        this.body = body;
        addCommand(backCommand);
        setCommandListener(this);
    }

    protected void paint(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        Ui.frame(g, w, h);
        Ui.header(g, title, null, w);

        Vector lines = Ui.wrap(body, settings().bodyFont(), w - 2 * Ui.PAD);
        int y = contentTop() + 8;
        int max = contentBottom() - 2;
        for (int i = 0; i < lines.size() && y < max; i++) {
            g.setFont(settings().bodyFont());
            g.setColor(Ui.INK);
            g.drawString((String) lines.elementAt(i), Ui.PAD, y,
                    Graphics.TOP | Graphics.LEFT);
            y += settings().bodyFont().getHeight() + 2;
        }
        Ui.softkeys(g, null, "Back", w, h);
    }

    public void commandAction(Command c, Displayable d) {
        if (c == backCommand) {
            midlet.showHome();
        }
    }
}
