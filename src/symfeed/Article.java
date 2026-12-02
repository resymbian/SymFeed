package symfeed;

public class Article {
    private final String title;
    private final String link;
    private final String body;
    private final String date;
    private final String image;

    public Article(String title, String link, String body, String date,
            String image) {
        this.title = title == null || title.length() == 0 ? "Untitled" : title;
        this.link = link == null ? "" : link;
        this.body = body == null ? "" : body;
        this.date = date == null ? "" : date;
        this.image = image == null ? "" : image;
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

    /** Thumbnail URL advertised by the item, or an empty string. */
    public String getImage() {
        return image;
    }
}
