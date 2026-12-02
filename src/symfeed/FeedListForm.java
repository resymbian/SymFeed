package symfeed;

import java.util.Vector;
import javax.microedition.lcdui.Alert;
import javax.microedition.lcdui.AlertType;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.List;

public class FeedListForm extends List implements CommandListener {
    private final SymFeedMidlet midlet;
    private final Command openCommand = new Command("Open", Command.OK, 1);
    private final Command addSourceCommand = new Command("Add source", Command.SCREEN, 1);
    private final Command refreshCommand = new Command("Refresh all", Command.SCREEN, 2);
    private final Command removeCommand = new Command("Remove", Command.SCREEN, 3);
    private final Command aboutCommand = new Command("About", Command.SCREEN, 4);
    private final Command exitCommand = new Command("Exit", Command.EXIT, 5);

    public FeedListForm(SymFeedMidlet midlet) {
        super("symfeed", List.IMPLICIT);
        this.midlet = midlet;
        addCommand(openCommand);
        addCommand(addSourceCommand);
        addCommand(refreshCommand);
        addCommand(removeCommand);
        addCommand(aboutCommand);
        addCommand(exitCommand);
        setCommandListener(this);
    }

    public void rebuild(Vector feeds) {
        deleteAll();
        if (feeds.size() == 0) {
            append("(no sources — Options → Add source)", null);
            return;
        }
        for (int i = 0; i < feeds.size(); i++) {
            Feed feed = (Feed) feeds.elementAt(i);
            append(feed.getTitle(), null);
        }
    }

    private Feed feedAt(int index) {
        Vector feeds = midlet.getFeeds();
        if (index < 0 || index >= feeds.size()) {
            return null;
        }
        return (Feed) feeds.elementAt(index);
    }

    public void commandAction(Command c, Displayable d) {
        if (c == exitCommand) {
            midlet.exit();
        } else if (c == addSourceCommand) {
            midlet.showAddSource();
        } else if (c == refreshCommand) {
            midlet.refreshAll();
        } else if (c == aboutCommand) {
            midlet.showAbout();
        } else if (c == removeCommand) {
            confirmRemove(feedAt(getSelectedIndex()));
        } else if (c == openCommand || c == List.SELECT_COMMAND) {
            Feed feed = feedAt(getSelectedIndex());
            if (feed != null) {
                midlet.openFeed(feed);
            }
        }
    }

    private void confirmRemove(final Feed feed) {
        if (feed == null) {
            return;
        }
        final Alert alert = new Alert("Remove source",
                "Remove \"" + feed.getTitle() + "\" from the list?",
                null, AlertType.CONFIRMATION);
        alert.addCommand(new Command("Remove", Command.OK, 1));
        alert.addCommand(new Command("Cancel", Command.CANCEL, 2));
        alert.setCommandListener(new CommandListener() {
            public void commandAction(Command c, Displayable d) {
                if (c.getCommandType() == Command.OK) {
                    midlet.removeFeed(feed);
                } else {
                    midlet.getDisplay().setCurrent(FeedListForm.this);
                }
            }
        });
        midlet.getDisplay().setCurrent(alert, this);
    }
}
