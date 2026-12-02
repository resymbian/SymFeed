package symfeed;

import java.util.Vector;

public class Article {
    private static final String[] NO_IMAGES = new String[0];

    private final String title;
    private final String link;
    private final String body;
    private final String date;
    private final String image;
    private final String[] images;

    public Article(String title, String link, String body, String date,
            String image) {
        this(title, link, body, date, image, null);
    }

    /**
     * @param image the cover picture used in the list rows
     * @param extra every picture found for the item (cover first), if known
     */
    public Article(String title, String link, String body, String date,
            String image, Vector extra) {
        this.title = title == null || title.length() == 0 ? "Untitled" : title;
        this.link = link == null ? "" : link;
        this.body = body == null ? "" : body;
        this.date = date == null ? "" : date;
        this.image = image == null ? "" : image;
        this.images = collectImages(extra);
    }

    private String[] collectImages(Vector extra) {
        Vector out = new Vector();
        addImage(out, image);
        if (extra != null) {
            for (int i = 0; i < extra.size(); i++) {
                addImage(out, (String) extra.elementAt(i));
            }
        }
        if (out.size() == 0) {
            return NO_IMAGES;
        }
        String[] result = new String[out.size()];
        out.copyInto(result);
        return result;
    }

    private static void addImage(Vector out, String url) {
        if (url == null || url.length() == 0 || out.contains(url)) {
            return;
        }
        out.addElement(url);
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

    /** Reader pictures, cover first; empty when the item has none. */
    public String[] getImages() {
        return images;
    }
}
