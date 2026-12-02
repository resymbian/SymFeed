package symfeed;

import java.util.Vector;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.List;

public class ArticleListForm extends List implements CommandListener {
    private final SymFeedMidlet midlet;
    private final Feed feed;
    private final Command openCommand = new Command("Open", Command.OK, 1);
    private final Command refreshCommand = new Command("Refresh", Command.SCREEN, 2);
    private final Command backCommand = new Command("Back", Command.BACK, 1);

    public ArticleListForm(SymFeedMidlet midlet, Feed feed) {
        super(shortTitle(feed.getTitle()), List.IMPLICIT);
        this.midlet = midlet;
        this.feed = feed;
        addCommand(openCommand);
        addCommand(refreshCommand);
        addCommand(backCommand);
        setCommandListener(this);

        Vector articles = feed.getArticles();
        if (articles.size() == 0) {
            append("(no articles in this feed)", null);
        } else {
            for (int i = 0; i < articles.size(); i++) {
                Article article = (Article) articles.elementAt(i);
                append(clip(article.getTitle(), 70), null);
            }
        }
    }

    private Article articleAt(int index) {
        Vector articles = feed.getArticles();
        if (index < 0 || index >= articles.size()) {
            return null;
        }
        return (Article) articles.elementAt(index);
    }

    public void commandAction(Command c, Displayable d) {
        if (c == backCommand) {
            midlet.showFeedList();
        } else if (c == refreshCommand) {
            midlet.openFeed(feed);
        } else if (c == openCommand || c == List.SELECT_COMMAND) {
            Article article = articleAt(getSelectedIndex());
            if (article != null) {
                midlet.showArticle(feed, article);
            }
        }
    }

    private static String shortTitle(String title) {
        return clip(title, 28);
    }

    private static String clip(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }
}
