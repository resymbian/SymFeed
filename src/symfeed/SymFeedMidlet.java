package symfeed;

import java.util.Enumeration;
import java.util.Vector;
import javax.microedition.lcdui.Alert;
import javax.microedition.lcdui.AlertType;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Form;
import javax.microedition.lcdui.Gauge;
import javax.microedition.lcdui.StringItem;
import javax.microedition.midlet.MIDlet;
import javax.microedition.midlet.MIDletStateChangeException;

public class SymFeedMidlet extends MIDlet {
    private Display display;
    private Vector feeds;
    private FeedListForm feedList;
    private boolean currentSet;

    public void startApp() throws MIDletStateChangeException {
        if (display == null) {
            display = Display.getDisplay(this);
        }
        if (feeds == null) {
            feeds = FeedStore.load();
        }
        if (feedList == null) {
            feedList = new FeedListForm(this);
            feedList.rebuild(feeds);
        }
        if (!currentSet) {
            display.setCurrent(feedList);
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

    public void showFeedList() {
        feedList.rebuild(feeds);
        display.setCurrent(feedList);
    }

    public void showAddSource() {
        display.setCurrent(new AddFeedForm(this));
    }

    public void showArticle(Feed feed, Article article) {
        display.setCurrent(new ArticleForm(this, feed, article));
    }

    public void openFeed(final Feed feed) {
        if (feed == null) {
            return;
        }
        display.setCurrent(loading("Loading " + feed.getTitle() + "…"));
        new Thread(new Runnable() {
            public void run() {
                try {
                    Http.Response response = Http.get(feed.getUrl());
                    final Feed parsed = FeedParser.parse(feed.getUrl(), response);
                    feed.setTitle(parsed.getTitle());
                    feed.setArticles(parsed.getArticles());
                    FeedStore.save(feeds);
                    display.callSerially(new Runnable() {
                        public void run() {
                            display.setCurrent(new ArticleListForm(SymFeedMidlet.this, feed));
                        }
                    });
                } catch (final Exception e) {
                    display.callSerially(new Runnable() {
                        public void run() {
                            Displayable next = feed.getArticles().size() > 0
                                    ? (Displayable) new ArticleListForm(SymFeedMidlet.this, feed)
                                    : (Displayable) feedList;
                            alert("Network error", message(e), AlertType.ERROR, next);
                        }
                    });
                }
            }
        }).start();
    }

    public void addFeed(final String rawUrl, final AddFeedForm origin) {
        final String url = normalizeUrl(rawUrl);
        if (url.length() == 0) {
            alert("Add source", "Enter a feed URL.", AlertType.WARNING, origin);
            return;
        }
        if (findFeed(url) != null) {
            alert("Add source", "That source is already in the list.", AlertType.WARNING, origin);
            return;
        }
        display.setCurrent(loading("Checking " + url + "…"));
        new Thread(new Runnable() {
            public void run() {
                try {
                    Http.Response response = Http.get(url);
                    final Feed parsed = FeedParser.parse(url, response);
                    parsed.setTitle(parsed.getTitle());
                    feeds.addElement(parsed);
                    FeedStore.save(feeds);
                    display.callSerially(new Runnable() {
                        public void run() {
                            feedList.rebuild(feeds);
                            alert("Source added", parsed.getTitle(), AlertType.INFO, feedList);
                        }
                    });
                } catch (final Exception e) {
                    display.callSerially(new Runnable() {
                        public void run() {
                            alert("Cannot add source", message(e), AlertType.ERROR, origin);
                        }
                    });
                }
            }
        }).start();
    }

    public void refreshAll() {
        if (feeds.size() == 0) {
            alert("Refresh", "Add a source first.", AlertType.INFO, feedList);
            return;
        }
        display.setCurrent(loading("Refreshing " + feeds.size() + " source(s)…"));
        new Thread(new Runnable() {
            public void run() {
                int ok = 0;
                int failed = 0;
                String firstError = null;
                for (Enumeration e = feeds.elements(); e.hasMoreElements();) {
                    Feed feed = (Feed) e.nextElement();
                    try {
                        Http.Response response = Http.get(feed.getUrl());
                        Feed parsed = FeedParser.parse(feed.getUrl(), response);
                        feed.setTitle(parsed.getTitle());
                        feed.setArticles(parsed.getArticles());
                        ok++;
                    } catch (Exception ex) {
                        failed++;
                        if (firstError == null) {
                            firstError = ex.getMessage();
                        }
                    }
                }
                final int okCount = ok;
                final int failCount = failed;
                final String error = firstError;
                FeedStore.save(feeds);
                display.callSerially(new Runnable() {
                    public void run() {
                        feedList.rebuild(feeds);
                        StringBuffer text = new StringBuffer();
                        text.append(okCount).append(" updated, ")
                                .append(failCount).append(" failed.");
                        if (error != null) {
                            text.append("\n").append(error);
                        }
                        alert("Refresh", text.toString(),
                                failCount > 0 ? AlertType.WARNING : AlertType.INFO,
                                feedList);
                    }
                });
            }
        }).start();
    }

    public void removeFeed(Feed feed) {
        if (feed == null) {
            return;
        }
        feeds.removeElement(feed);
        FeedStore.save(feeds);
        feedList.rebuild(feeds);
        alert("Source removed", feed.getTitle(), AlertType.INFO, feedList);
    }

    public void showAbout() {
        final Form about = new Form("About symfeed");
        about.append(new StringItem(null,
                "symfeed 1.0\nRSS and Atom reader for keypad phones.\n\n"
                + "Sources are stored on the phone. Text is rendered as plain "
                + "text; the original page is not opened automatically.\n\n"
                + "Part of the resymbian collection."));
        about.addCommand(new javax.microedition.lcdui.Command(
                "Back", javax.microedition.lcdui.Command.BACK, 1));
        about.setCommandListener(new javax.microedition.lcdui.CommandListener() {
            public void commandAction(javax.microedition.lcdui.Command c,
                    Displayable d) {
                display.setCurrent(feedList);
            }
        });
        display.setCurrent(about);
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
        for (Enumeration e = feeds.elements(); e.hasMoreElements();) {
            Feed feed = (Feed) e.nextElement();
            if (feed.getUrl().equalsIgnoreCase(url)) {
                return feed;
            }
        }
        return null;
    }

    private static String normalizeUrl(String raw) {
        String url = raw == null ? "" : raw.trim();
        if (url.length() == 0) {
            return "";
        }
        String lower = url.toLowerCase();
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            url = "http://" + url;
        }
        return url;
    }

    private Form loading(String message) {
        Form form = new Form("symfeed");
        form.append(new StringItem(null, message));
        form.append(new Gauge(null, false, Gauge.INDEFINITE, Gauge.CONTINUOUS_RUNNING));
        return form;
    }

    private static String message(Exception e) {
        String text = e.getMessage();
        return text == null || text.length() == 0 ? e.toString() : text;
    }
}
