package symfeed;

public class Article {
    private final String title;
    private final String link;
    private final String body;
    private final String date;

    public Article(String title, String link, String body, String date) {
        this.title = title == null || title.length() == 0 ? "Untitled" : title;
        this.link = link == null ? "" : link;
        this.body = body == null ? "" : body;
        this.date = date == null ? "" : date;
    }

    public String getTitle() {
        return title;
    }

    public String getLink() {
        return link;
    }

    public String getBody() {
        return body;
    }

    public String getDate() {
        return date;
    }
}
