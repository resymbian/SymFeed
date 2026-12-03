package symfeed;

import java.util.Vector;
import javax.microedition.lcdui.Alert;
import javax.microedition.lcdui.AlertType;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.midlet.MIDlet;
import javax.microedition.midlet.MIDletStateChangeException;

public class SymFeedMidlet extends MIDlet {
    private Display display;
    private Vector feeds;
    private Settings settings;
    private HomeCanvas home;
    private ArticlesCanvas lastArticles;
    private String lastError;
    private boolean refreshing;
    private boolean currentSet;

    public void startApp() throws MIDletStateChangeException {
        if (display == null) {
            display = Display.getDisplay(this);
        }
        if (feeds == null) {
            feeds = FeedStore.load();
        }
        if (settings == null) {
            settings = Settings.load();
        }
        if (home == null) {
            home = new HomeCanvas(this);
        }
        if (!currentSet) {
            display.setCurrent(home);
            currentSet = true;
        }
    }

    public void pauseApp() {
    }

    public void destroyApp(boolean unconditional) {
    }

    public Display getDisplay() {
        return display;
    }

    public Vector getFeeds() {
        return feeds;
    }

    public Settings getSettings() {
        return settings;
    }

    public void showHome() {
        home.rebuild();
        display.setCurrent(home);
    }

    public void newSource() {
        display.setCurrent(new NewSourceBox(this));
    }

    public void showSettings() {
        display.setCurrent(new SettingsCanvas(this));
    }

    public void showAbout() {
        String version = getAppProperty("MIDlet-Version");
        display.setCurrent(new InfoCanvas(this, "About symfeed",
                "symfeed " + (version == null ? "" : version)
                + "\n\nAn RSS and Atom reader for keypad phones. "
                + "Sources, settings and the aggregated feed live on the phone; "
                + "articles are fetched when you open a source.\n\n"
                + "Text size, long-title scrolling and every source are under "
                + "Options in the main screen.\n\n"
                + "Part of the resymbian collection."));
    }

    public void openAll() {
        showArticles(null);
    }

    public void openFeed(Feed feed) {
        if (feed == null) {
            return;
        }
        showArticles(feed);
    }

    private void showArticles(Feed feed) {
        ArticlesCanvas canvas = new ArticlesCanvas(this, feed);
        lastArticles = canvas;
        display.setCurrent(canvas);
        refresh(canvas, targetsFor(canvas));
    }

    public void reload(final ArticlesCanvas canvas) {
        if (canvas == null) {
            return;
        }
        refresh(canvas, targetsFor(canvas));
    }

    public void backToArticles(Feed feed) {
        if (lastArticles != null) {
            display.setCurrent(lastArticles);
        } else {
            showArticles(feed);
        }
    }

    public void showArticle(Feed feed, Article article) {
        display.setCurrent(new ArticleCanvas(this, feed, article));
    }

    private Vector targetsFor(ArticlesCanvas canvas) {
        Vector targets = new Vector();
        if (canvas.getFeed() != null) {
            targets.addElement(canvas.getFeed());
        } else {
            for (int i = 0; i < feeds.size(); i++) {
                targets.addElement(feeds.elementAt(i));
            }
        }
        return targets;
    }

    private void refresh(final ArticlesCanvas canvas, final Vector targets) {
        if (refreshing) {
            return;
        }
        if (targets.size() == 0) {
            canvas.setLoading(false);
            canvas.setError("Add a source first.");
            return;
        }
        refreshing = true;
        canvas.setLoading(true);
        new Thread(new Runnable() {
            public void run() {
                final int[] result = fetch(targets);
                display.callSerially(new Runnable() {
                    public void run() {
                        refreshing = false;
                        canvas.setLoading(false);
                        canvas.rebuild();
                        if (home != null) {
                            home.rebuild();
                        }
                        if (result[1] > 0) {
                            canvas.setError(result[0] == 0
                                    ? (lastError == null ? "Cannot reach the source"
                                            : lastError)
                                    : result[1] + " source(s) failed");
                        }
                    }
                });
            }
        }).start();
    }

    public void refreshAll(final HomeCanvas view) {
        if (refreshing) {
            return;
        }
        if (feeds.size() == 0) {
            alert("Refresh", "Add a source first.", AlertType.INFO, view);
            return;
        }
        final Vector targets = new Vector();
        for (int i = 0; i < feeds.size(); i++) {
            targets.addElement(feeds.elementAt(i));
        }
        refreshing = true;
        view.setRefreshing(true);
        new Thread(new Runnable() {
            public void run() {
                final int[] result = fetch(targets);
                display.callSerially(new Runnable() {
                    public void run() {
                        refreshing = false;
                        view.setRefreshing(false);
                        view.rebuild();
                        if (home != null) {
                            home.rebuild();
                        }
                        if (result[1] > 0) {
                            alert("Refresh", result[0] + " updated, " + result[1]
                                    + " failed.\n" + (lastError == null ? ""
                                            : lastError),
                                    result[0] == 0 ? AlertType.ERROR
                                            : AlertType.WARNING, home);
                        }
                    }
                });
            }
        }).start();
    }

    /** Fetches and parses every target; returns {updated, failed}. */
    private int[] fetch(Vector targets) {
        int ok = 0;
        int failed = 0;
        lastError = null;
        for (int i = 0; i < targets.size(); i++) {
            Feed feed = (Feed) targets.elementAt(i);
            try {
                Http.Response response = Http.get(feed.getUrl());
                Feed parsed = FeedParser.parse(feed.getUrl(), response);
                feed.setTitle(parsed.getTitle());
                feed.setArticles(parsed.getArticles());
                ok++;
            } catch (Exception e) {
                failed++;
                if (lastError == null) {
                    lastError = message(e);
                }
            }
        }
        if (ok > 0) {
            FeedStore.save(feeds);
        }
        return new int[]{ok, failed};
    }

    public void addSource(final String rawUrl, final NewSourceBox origin) {
        final String url = normalizeUrl(rawUrl);
        if (url.length() == 0) {
            alert("New source", "Enter a feed URL.", AlertType.WARNING, origin);
            return;
        }
        if (findFeed(url) != null) {
            alert("New source", "That source is already in the list.",
                    AlertType.WARNING, origin);
            return;
        }
        display.setCurrent(new LoadingCanvas(this, "Checking source"));
        new Thread(new Runnable() {
            public void run() {
                try {
                    Http.Response response = Http.get(url);
                    final Feed parsed = FeedParser.parse(url, response);
                    feeds.addElement(parsed);
                    FeedStore.save(feeds);
                    display.callSerially(new Runnable() {
                        public void run() {
                            showHome();
                            alert("Source added", parsed.getTitle(),
                                    AlertType.INFO, home);
                        }
                    });
                } catch (final Exception e) {
                    display.callSerially(new Runnable() {
                        public void run() {
                            display.setCurrent(origin);
                            alert("Cannot add source", message(e),
                                    AlertType.ERROR, origin);
                        }
                    });
                }
            }
        }).start();
    }

    public void confirmRemove(final Feed feed) {
        if (feed == null) {
            alert("Remove source", "Select a source, not \"All sources\".",
                    AlertType.INFO, home);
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
                    feeds.removeElement(feed);
                    FeedStore.save(feeds);
                    home.rebuild();
                    display.setCurrent(home);
                } else {
                    display.setCurrent(home);
                }
            }
        });
        display.setCurrent(alert, home);
    }

    public void alert(String title, String text, Displayable next) {
        alert(title, text, AlertType.INFO, next);
    }

    public void alert(String title, String text, AlertType type, Displayable next) {
        Alert alert = new Alert(title, text, null, type);
        alert.setTimeout(type == AlertType.ERROR ? 6000 : 3000);
        display.setCurrent(alert, next);
    }

    public void exit() {
        destroyApp(true);
        notifyDestroyed();
    }

    private Feed findFeed(String url) {
        for (int i = 0; i < feeds.size(); i++) {
            Feed feed = (Feed) feeds.elementAt(i);
            if (feed.getUrl().equalsIgnoreCase(url)) {
                return feed;
            }
        }
        return null;
    }

    /** Adds https:// when the user typed a bare host, since that is the default. */
    private static String normalizeUrl(String raw) {
        String url = raw == null ? "" : raw.trim();
        if (url.length() == 0) {
            return "";
        }
        String lower = url.toLowerCase();
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            url = "https://" + url;
            lower = url.toLowerCase();
        }
        if (lower.equals("http://") || lower.equals("https://")) {
            return "";
        }
        return url;
    }

    private static String message(Exception e) {
        String text = e.getMessage();
        return text == null || text.length() == 0 ? e.toString() : text;
    }
}
