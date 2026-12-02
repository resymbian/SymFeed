package symfeed;

import javax.microedition.io.ConnectionNotFoundException;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Form;
import javax.microedition.lcdui.StringItem;

public class ArticleForm extends Form implements CommandListener {
    private final SymFeedMidlet midlet;
    private final Feed feed;
    private final Article article;
    private final Command backCommand = new Command("Back", Command.BACK, 1);
    private final Command linkCommand = new Command("Open link", Command.SCREEN, 2);

    public ArticleForm(SymFeedMidlet midlet, Feed feed, Article article) {
        super("Article");
        this.midlet = midlet;
        this.feed = feed;
        this.article = article;

        StringItem title = new StringItem(null, article.getTitle());
        append(title);

        StringBuffer meta = new StringBuffer(feed.getTitle());
        if (article.getDate().length() > 0) {
            meta.append("\n").append(article.getDate());
        }
        append(new StringItem(null, meta.toString()));

        String body = article.getBody();
        if (body.length() == 0) {
            body = "This item has no text. Use Open link to read it in the browser.";
        }
        append(new StringItem(null, body));

        addCommand(backCommand);
        if (article.getLink().length() > 0) {
            addCommand(linkCommand);
        }
        setCommandListener(this);
    }

    public void commandAction(Command c, Displayable d) {
        if (c == backCommand) {
            midlet.getDisplay().setCurrent(new ArticleListForm(midlet, feed));
        } else if (c == linkCommand) {
            try {
                midlet.platformRequest(article.getLink());
            } catch (ConnectionNotFoundException e) {
                midlet.alert("Open link", "No browser available for this link.",
                        javax.microedition.lcdui.AlertType.WARNING, this);
            }
        }
    }

}
