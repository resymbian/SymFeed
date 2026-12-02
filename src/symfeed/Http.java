package symfeed;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import javax.microedition.io.Connector;
import javax.microedition.io.HttpConnection;

/**
 * Tiny HTTP GET client. Follows a few redirects and refuses to load more than
 * 512 KB, which is plenty for a feed and keeps a bad URL from exhausting the
 * phone's heap.
 */
public final class Http {
    private static final int MAX_BYTES = 512 * 1024;
    private static final int MAX_REDIRECTS = 4;

    private Http() {
    }

    public static final class Response {
        private final byte[] body;
        private final String contentType;
        private final String finalUrl;

        Response(byte[] body, String contentType, String finalUrl) {
            this.body = body;
            this.contentType = contentType;
            this.finalUrl = finalUrl;
        }

        public byte[] getBody() {
            return body;
        }

        public String getContentType() {
            return contentType;
        }

        public String getFinalUrl() {
            return finalUrl;
        }
    }

    public static Response get(String url) throws IOException {
        return get(url, MAX_BYTES);
    }

    /** Raw body for small extra resources such as article thumbnails. */
    public static byte[] getBytes(String url, int maxBytes) throws IOException {
        return get(url, maxBytes).getBody();
    }

    public static Response get(String url, int maxBytes) throws IOException {
        String current = url;
        for (int redirect = 0; redirect <= MAX_REDIRECTS; redirect++) {
            HttpConnection connection = null;
            try {
                connection = (HttpConnection) Connector.open(current, Connector.READ, true);
                connection.setRequestMethod(HttpConnection.GET);
                connection.setRequestProperty("User-Agent", "symfeed/1.1 (resymbian)");
                connection.setRequestProperty("Accept",
                        "application/rss+xml, application/atom+xml, application/xml, text/xml, */*");

                int code = connection.getResponseCode();
                if (code == HttpConnection.HTTP_MOVED_PERM
                        || code == HttpConnection.HTTP_MOVED_TEMP
                        || code == HttpConnection.HTTP_SEE_OTHER
                        || code == 307) {
                    String location = connection.getHeaderField("Location");
                    if (location == null || location.length() == 0) {
                        throw new IOException("HTTP " + code + " without Location");
                    }
                    current = resolve(current, location);
                    continue;
                }
                if (code != HttpConnection.HTTP_OK) {
                    throw new IOException("HTTP " + code);
                }

                String contentType = connection.getHeaderField("Content-Type");
                InputStream in = connection.openInputStream();
                try {
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    byte[] buffer = new byte[2048];
                    int total = 0;
                    int read;
                    while ((read = in.read(buffer)) > 0) {
                        total += read;
                        if (total > maxBytes) {
                            throw new IOException("response is larger than "
                                    + (maxBytes / 1024) + " KB");
                        }
                        out.write(buffer, 0, read);
                    }
                    return new Response(out.toByteArray(), contentType, current);
                } finally {
                    in.close();
                }
            } finally {
                if (connection != null) {
                    connection.close();
                }
            }
        }
        throw new IOException("too many redirects");
    }

    private static String resolve(String base, String location) {
        if (location.startsWith("http://") || location.startsWith("https://")) {
            return location;
        }
        int schemeEnd = base.indexOf("://");
        if (schemeEnd < 0) {
            return location;
        }
        if (location.startsWith("//")) {
            return base.substring(0, schemeEnd + 1) + location;
        }
        int authorityEnd = base.indexOf('/', schemeEnd + 3);
        if (authorityEnd < 0) {
            authorityEnd = base.length();
        }
        if (location.startsWith("/")) {
            return base.substring(0, authorityEnd) + location;
        }
        String withoutQuery = base;
        int query = withoutQuery.indexOf('?');
        if (query >= 0) {
            withoutQuery = withoutQuery.substring(0, query);
        }
        int lastSlash = withoutQuery.lastIndexOf('/');
        if (lastSlash < authorityEnd) {
            return base.substring(0, authorityEnd) + "/" + location;
        }
        return withoutQuery.substring(0, lastSlash + 1) + location;
    }
}
