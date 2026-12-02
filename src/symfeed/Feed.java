package symfeed;

import java.util.Vector;

public class Feed {
    private final String url;
    private String title;
    private Vector articles;

    public Feed(String url, String title) {
        this.url = url;
        this.title = title;
        this.articles = new Vector();
    }

    public String getUrl() {
        return url;
    }

    public String getTitle() {
        return title == null || title.length() == 0 ? url : title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Vector getArticles() {
        return articles;
    }

    public void setArticles(Vector articles) {
        this.articles = articles;
    }
}
