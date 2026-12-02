package symfeed;

import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Form;
import javax.microedition.lcdui.TextField;

public class AddFeedForm extends Form implements CommandListener {
    private final SymFeedMidlet midlet;
    private final TextField urlField;
    private final Command addCommand = new Command("Add", Command.OK, 1);
    private final Command cancelCommand = new Command("Cancel", Command.CANCEL, 1);

    public AddFeedForm(SymFeedMidlet midlet) {
        super("Add source");
        this.midlet = midlet;
        append("Paste the URL of an RSS or Atom feed. https:// works on phones "
                + "whose firmware supports modern TLS; plain http:// is the "
                + "safe choice on older handsets.");
        urlField = new TextField("Feed URL", "", 250, TextField.URL);
        append(urlField);
        addCommand(addCommand);
        addCommand(cancelCommand);
        setCommandListener(this);
    }

    public void commandAction(Command c, Displayable d) {
        if (c == addCommand) {
            midlet.addFeed(urlField.getString(), this);
        } else if (c == cancelCommand) {
            midlet.showFeedList();
        }
    }
}
