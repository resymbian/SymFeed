package symfeed;

import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.TextBox;
import javax.microedition.lcdui.TextField;

/** URL entry. The field starts with https:// so it is already filled in. */
public class NewSourceBox extends TextBox implements CommandListener {
    private final SymFeedMidlet midlet;
    private final Command addCommand = new Command("Add", Command.OK, 1);
    private final Command cancelCommand = new Command("Cancel", Command.CANCEL, 1);

    public NewSourceBox(SymFeedMidlet midlet) {
        super("New source", "https://", 300, TextField.URL);
        this.midlet = midlet;
        addCommand(addCommand);
        addCommand(cancelCommand);
        setCommandListener(this);
    }

    public void commandAction(Command c, Displayable d) {
        if (c == addCommand) {
            midlet.addSource(getString(), this);
        } else if (c == cancelCommand) {
            midlet.showHome();
        }
    }
}
