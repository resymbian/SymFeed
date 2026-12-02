package symfeed;

import java.util.Vector;

/**
 * Small, forgiving RSS 2.0 / Atom parser for CLDC. It is not a general XML
 * parser: it scans for the handful of tags a feed reader needs, tolerates
 * unescaped ampersands and strips HTML so the phone shows readable text.
 */
public final class FeedParser {
    private static final int MAX_ITEMS = 25;
    private static final int MAX_BODY = 4000;

    private FeedParser() {
    }

    public static Feed parse(String url, Http.Response response) throws Exception {
        String xml = decode(response.getBody(), response.getContentType());
        String lower = asciiLower(xml);
        boolean atom = lower.indexOf("<feed") >= 0
                && lower.indexOf("<rss") < 0
                && lower.indexOf("<rdf:rdf") < 0;
        String itemTag = atom ? "entry" : "item";

        if (lower.indexOf("<rss") < 0 && lower.indexOf("<feed") < 0
                && lower.indexOf("<rdf:rdf") < 0 && lower.indexOf("<item") < 0
                && lower.indexOf("<entry") < 0) {
            throw new Exception("not an RSS or Atom feed");
        }

        int firstItem = indexOfTag(lower, itemTag, 0);
        String head = firstItem < 0 ? xml : xml.substring(0, firstItem);
        String title = text(head, "title", asciiLower(head), true);
        if (title.length() == 0) {
            title = hostOf(response.getFinalUrl() == null ? url : response.getFinalUrl());
        }

        Vector articles = new Vector();
        Vector blocks = blocks(xml, lower, itemTag);
        for (int i = 0; i < blocks.size() && i < MAX_ITEMS; i++) {
            String block = (String) blocks.elementAt(i);
            String blockLower = asciiLower(block);
            String itemTitle = text(block, "title", blockLower, true);
            String link = link(block, blockLower);
            String body = "";
            body = text(block, "content:encoded", blockLower, false);
            if (body.length() == 0) {
                body = text(block, "content", blockLower, false);
            }
            if (body.length() == 0) {
                body = text(block, "description", blockLower, false);
            }
            if (body.length() == 0) {
                body = text(block, "summary", blockLower, false);
            }
            if (body.length() > MAX_BODY) {
                body = body.substring(0, MAX_BODY) + "…";
            }
            String date = text(block, "pubdate", blockLower, true);
            if (date.length() == 0) {
                date = text(block, "published", blockLower, true);
            }
            if (date.length() == 0) {
                date = text(block, "updated", blockLower, true);
            }
            if (date.length() == 0) {
                date = text(block, "dc:date", blockLower, true);
            }
            if (itemTitle.length() == 0 && body.length() == 0) {
                continue;
            }
            articles.addElement(new Article(itemTitle, link, body, date));
        }

        Feed feed = new Feed(url, title);
        feed.setArticles(articles);
        return feed;
    }

    private static String decode(byte[] data, String contentType) {
        String charset = null;
        if (contentType != null) {
            String type = asciiLower(contentType);
            int pos = type.indexOf("charset=");
            if (pos >= 0) {
                charset = contentType.substring(pos + 8).trim();
                int semicolon = charset.indexOf(';');
                if (semicolon >= 0) {
                    charset = charset.substring(0, semicolon);
                }
                charset = charset.replace('"', ' ').replace('\'', ' ').trim();
            }
        }
        if (charset == null || charset.length() == 0) {
            charset = declaredCharset(data);
        }
        String text;
        try {
            text = charset == null ? new String(data) : new String(data, charset);
        } catch (Exception e) {
            text = new String(data);
        }
        if (text.length() > 0 && text.charAt(0) == '\uFEFF') {
            text = text.substring(1);
        }
        return text;
    }

    private static String declaredCharset(byte[] data) {
        if (data.length >= 3 && (data[0] & 0xFF) == 0xEF
                && (data[1] & 0xFF) == 0xBB && (data[2] & 0xFF) == 0xBF) {
            return "UTF-8";
        }
        int length = data.length < 200 ? data.length : 200;
        String head;
        try {
            head = new String(data, 0, length, "ISO-8859-1");
        } catch (Exception e) {
            return null;
        }
        String lower = asciiLower(head);
        int pos = lower.indexOf("encoding=");
        if (pos < 0) {
            return null;
        }
        int start = pos + 9;
        if (start >= head.length()) {
            return null;
        }
        char quote = head.charAt(start);
        if (quote != '"' && quote != '\'') {
            return null;
        }
        int end = head.indexOf(quote, start + 1);
        if (end < 0) {
            return null;
        }
        return head.substring(start + 1, end).trim();
    }

    private static Vector blocks(String xml, String lower, String tag) {
        Vector result = new Vector();
        int pos = 0;
        String open = "<" + tag;
        String close = "</" + tag + ">";
        while (pos < lower.length()) {
            int start = indexOfTag(lower, tag, pos);
            if (start < 0) {
                break;
            }
            int openEnd = lower.indexOf('>', start);
            if (openEnd < 0) {
                break;
            }
            int end = lower.indexOf(close, openEnd);
            if (end < 0) {
                break;
            }
            result.addElement(xml.substring(openEnd + 1, end));
            pos = end + close.length();
        }
        return result;
    }

    private static String link(String block, String lower) {
        int start = indexOfTag(lower, "link", 0);
        if (start < 0) {
            return "";
        }
        int tagEnd = lower.indexOf('>', start);
        if (tagEnd < 0) {
            return "";
        }
        String tag = block.substring(start, tagEnd);
        int href = asciiLower(tag).indexOf("href=");
        if (href >= 0) {
            int valueStart = start + href + 5;
            if (valueStart < block.length()) {
                char quote = block.charAt(valueStart);
                if (quote == '"' || quote == '\'') {
                    int valueEnd = block.indexOf(quote, valueStart + 1);
                    if (valueEnd > valueStart) {
                        return decodeEntities(block.substring(valueStart + 1, valueEnd)).trim();
                    }
                }
            }
        }
        int close = lower.indexOf("</link>", tagEnd);
        if (close < 0) {
            return "";
        }
        return clean(block.substring(tagEnd + 1, close), true);
    }

    private static String text(String block, String tag, String lower, boolean inline) {
        int start = indexOfTag(lower, tag, 0);
        if (start < 0) {
            return "";
        }
        int openEnd = lower.indexOf('>', start);
        if (openEnd < 0) {
            return "";
        }
        int close = lower.indexOf("</" + tag + ">", openEnd);
        if (close < 0) {
            return "";
        }
        return clean(block.substring(openEnd + 1, close), inline);
    }

    private static int indexOfTag(String lower, String tag, int from) {
        int pos = from;
        String needle = "<" + tag;
        while (pos < lower.length()) {
            int found = lower.indexOf(needle, pos);
            if (found < 0) {
                return -1;
            }
            int after = found + needle.length();
            char c = after < lower.length() ? lower.charAt(after) : ' ';
            if (c == ' ' || c == '>' || c == '/' || c == '\t'
                    || c == '\n' || c == '\r') {
                return found;
            }
            pos = found + 1;
        }
        return -1;
    }

    private static String clean(String raw, boolean inline) {
        String text = raw;
        text = replace(text, "<![CDATA[", "");
        text = replace(text, "]]>", "");
        // Decode first: Atom often carries escaped HTML (&lt;p&gt;...), and
        // that markup should be stripped too. Scripts created by this decode
        // are removed right after.
        text = decodeEntities(text);
        text = removeElement(text, "script");
        text = removeElement(text, "style");

        text = replaceIgnoreCase(text, "<br", "\n<br");
        text = replaceIgnoreCase(text, "</p>", "\n");
        text = replaceIgnoreCase(text, "</div>", "\n");
        text = replaceIgnoreCase(text, "</li>", "\n");
        text = replaceIgnoreCase(text, "</h1>", "\n");
        text = replaceIgnoreCase(text, "</h2>", "\n");
        text = replaceIgnoreCase(text, "</h3>", "\n");
        text = replaceIgnoreCase(text, "</tr>", "\n");

        text = stripTags(text);
        text = decodeEntities(text);
        text = normalize(text, inline);
        return text;
    }

    private static String removeElement(String src, String tag) {
        String lower = asciiLower(src);
        String open = "<" + tag;
        String close = "</" + tag + ">";
        int start = indexOfTag(lower, tag, 0);
        while (start >= 0) {
            int end = lower.indexOf(close, start);
            if (end < 0) {
                break;
            }
            src = src.substring(0, start) + src.substring(end + close.length());
            lower = asciiLower(src);
            start = indexOfTag(lower, tag, 0);
        }
        return src;
    }

    private static String stripTags(String src) {
        StringBuffer out = new StringBuffer(src.length());
        boolean inTag = false;
        for (int i = 0; i < src.length(); i++) {
            char c = src.charAt(i);
            if (c == '<') {
                inTag = true;
            } else if (c == '>') {
                inTag = false;
                out.append(' ');
            } else if (!inTag) {
                out.append(c);
            }
        }
        return out.toString();
    }

    private static String decodeEntities(String src) {
        StringBuffer out = new StringBuffer(src.length());
        int i = 0;
        while (i < src.length()) {
            char c = src.charAt(i);
            if (c == '&') {
                int semicolon = src.indexOf(';', i + 1);
                if (semicolon > i && semicolon - i <= 12) {
                    String entity = src.substring(i + 1, semicolon);
                    String decoded = entity(entity);
                    if (decoded != null) {
                        out.append(decoded);
                        i = semicolon + 1;
                        continue;
                    }
                }
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }

    private static String entity(String name) {
        if (name.equals("amp")) return "&";
        if (name.equals("lt")) return "<";
        if (name.equals("gt")) return ">";
        if (name.equals("quot")) return "\"";
        if (name.equals("apos")) return "'";
        if (name.equals("nbsp")) return " ";
        try {
            if (name.startsWith("#x") || name.startsWith("#X")) {
                int code = Integer.parseInt(name.substring(2), 16);
                return code > 0 && code <= 0xFFFF ? String.valueOf((char) code) : "";
            }
            if (name.startsWith("#")) {
                int code = Integer.parseInt(name.substring(1));
                return code > 0 && code <= 0xFFFF ? String.valueOf((char) code) : "";
            }
        } catch (NumberFormatException ignored) {
        }
        return null;
    }

    private static String normalize(String src, boolean inline) {
        StringBuffer out = new StringBuffer(src.length());
        boolean space = false;
        int newlines = 0;
        for (int i = 0; i < src.length(); i++) {
            char c = src.charAt(i);
            if (c == '\r') {
                continue;
            }
            if (c == '\n') {
                while (out.length() > 0 && out.charAt(out.length() - 1) == ' ') {
                    out.deleteCharAt(out.length() - 1);
                }
                if (inline) {
                    if (out.length() > 0) {
                        space = true;
                    }
                } else if (newlines < 2) {
                    out.append('\n');
                    newlines++;
                }
                space = false;
            } else if (c == ' ' || c == '\t') {
                space = true;
            } else {
                if (space && out.length() > 0
                        && out.charAt(out.length() - 1) != '\n') {
                    out.append(' ');
                }
                out.append(c);
                space = false;
                newlines = 0;
            }
        }
        String result = out.toString().trim();
        return result;
    }

    private static String replace(String src, String find, String replacement) {
        StringBuffer out = new StringBuffer(src.length());
        int pos = 0;
        while (true) {
            int found = src.indexOf(find, pos);
            if (found < 0) {
                out.append(src.substring(pos));
                break;
            }
            out.append(src.substring(pos, found)).append(replacement);
            pos = found + find.length();
        }
        return out.toString();
    }

    private static String replaceIgnoreCase(String src, String find, String replacement) {
        String lower = asciiLower(src);
        String needle = asciiLower(find);
        StringBuffer out = new StringBuffer(src.length());
        int pos = 0;
        while (true) {
            int found = lower.indexOf(needle, pos);
            if (found < 0) {
                out.append(src.substring(pos));
                break;
            }
            out.append(src.substring(pos, found)).append(replacement);
            pos = found + needle.length();
        }
        return out.toString();
    }

    private static String asciiLower(String value) {
        char[] chars = value.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            if (chars[i] >= 'A' && chars[i] <= 'Z') {
                chars[i] = (char) (chars[i] + 32);
            }
        }
        return new String(chars);
    }

    private static String hostOf(String url) {
        int scheme = url.indexOf("://");
        int start = scheme < 0 ? 0 : scheme + 3;
        int slash = url.indexOf('/', start);
        String host = slash < 0 ? url.substring(start) : url.substring(start, slash);
        if (host.startsWith("www.")) {
            host = host.substring(4);
        }
        return host.length() == 0 ? url : host;
    }
}
