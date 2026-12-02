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

    private static final String[] ENTITY_NAMES = {
        "quot", "apos", "nbsp", "iexcl", "cent", "pound", "curren", "yen",
        "sect", "uml", "copy", "ordf", "laquo", "not", "shy", "reg", "macr",
        "deg", "plusmn", "sup2", "sup3", "acute", "micro", "para", "middot",
        "cedil", "sup1", "ordm", "raquo", "frac14", "frac12", "frac34",
        "iquest", "Agrave", "Aacute", "Acirc", "Atilde", "Auml", "Aring",
        "AElig", "Ccedil", "Egrave", "Eacute", "Ecirc", "Euml", "Igrave",
        "Iacute", "Icirc", "Iuml", "ETH", "Ntilde", "Ograve", "Oacute",
        "Ocirc", "Otilde", "Ouml", "times", "Oslash", "Ugrave", "Uacute",
        "Ucirc", "Uuml", "Yacute", "THORN", "szlig", "agrave", "aacute",
        "acirc", "atilde", "auml", "aring", "aelig", "ccedil", "egrave",
        "eacute", "ecirc", "euml", "igrave", "iacute", "icirc", "iuml",
        "eth", "ntilde", "ograve", "oacute", "ocirc", "otilde", "ouml",
        "divide", "oslash", "ugrave", "uacute", "ucirc", "uuml", "yacute",
        "thorn", "yuml", "OElig", "oelig", "Scaron", "scaron", "Yuml",
        "fnof", "circ", "tilde", "ensp", "emsp", "thinsp", "zwnj", "zwj",
        "lrm", "rlm", "ndash", "mdash", "lsquo", "rsquo", "sbquo", "ldquo",
        "rdquo", "bdquo", "dagger", "Dagger", "permil", "lsaquo", "rsaquo",
        "bull", "hellip", "prime", "Prime", "oline", "frasl", "euro",
        "trade", "larr", "uarr", "rarr", "darr", "harr", "rArr"
    };

    private static final String[] ENTITY_VALUES = {
        "\"", "'", " ", "\u00a1", "\u00a2", "\u00a3", "\u00a4", "\u00a5",
        "\u00a7", "\u00a8", "\u00a9", "\u00aa", "\u00ab", "\u00ac", "",
        "\u00ae", "\u00af", "\u00b0", "\u00b1", "\u00b2", "\u00b3", "\u00b4",
        "\u00b5", "\u00b6", "\u00b7", "\u00b8", "\u00b9", "\u00ba",
        "\u00bb", "\u00bc", "\u00bd", "\u00be", "\u00bf", "\u00c0",
        "\u00c1", "\u00c2", "\u00c3", "\u00c4", "\u00c5", "\u00c6",
        "\u00c7", "\u00c8", "\u00c9", "\u00ca", "\u00cb", "\u00cc",
        "\u00cd", "\u00ce", "\u00cf", "\u00d0", "\u00d1", "\u00d2",
        "\u00d3", "\u00d4", "\u00d5", "\u00d6", "\u00d7", "\u00d8",
        "\u00d9", "\u00da", "\u00db", "\u00dc", "\u00dd", "\u00de",
        "\u00df", "\u00e0", "\u00e1", "\u00e2", "\u00e3", "\u00e4",
        "\u00e5", "\u00e6", "\u00e7", "\u00e8", "\u00e9", "\u00ea",
        "\u00eb", "\u00ec", "\u00ed", "\u00ee", "\u00ef", "\u00f0",
        "\u00f1", "\u00f2", "\u00f3", "\u00f4", "\u00f5", "\u00f6",
        "\u00f7", "\u00f8", "\u00f9", "\u00fa", "\u00fb", "\u00fc",
        "\u00fd", "\u00fe", "\u00ff", "\u0152", "\u0153", "\u0160",
        "\u0161", "\u0178", "\u0192", "\u02c6", "\u02dc", "\u2002",
        "\u2003", "\u2009", "\u200c", "\u200d", "\u200e", "\u200f",
        "\u2013", "\u2014", "\u2018", "\u2019", "\u201a", "\u201c",
        "\u201d", "\u201e", "\u2020", "\u2021", "\u2030", "\u2039",
        "\u203a", "\u2022", "\u2026", "\u2032", "\u2033", "\u203e",
        "\u2044", "\u20ac", "\u2122", "\u2190", "\u2191", "\u2192",
        "\u2193", "\u2194", "\u21d2"
    };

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
            Vector bodyImages = new Vector();
            String body = text(block, "content:encoded", blockLower, false, bodyImages);
            if (body.length() == 0) {
                body = text(block, "content", blockLower, false, bodyImages);
            }
            if (body.length() == 0) {
                body = text(block, "description", blockLower, false, bodyImages);
            }
            if (body.length() == 0) {
                body = text(block, "summary", blockLower, false, bodyImages);
            }
            if (body.length() > MAX_BODY) {
                body = body.substring(0, MAX_BODY) + "\u2026";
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
            String image = imageUrl(block, blockLower);
            if (itemTitle.length() == 0 && body.length() == 0) {
                continue;
            }
            mediaImages(block, blockLower, bodyImages);
            String base = response.getFinalUrl() == null ? url
                    : response.getFinalUrl();
            Vector images = resolveImages(bodyImages, base, link);
            if (image.length() > 0) {
                image = resolveUrl(image, base);
            } else if (images.size() > 0) {
                image = (String) images.elementAt(0);
            }
            articles.addElement(new Article(itemTitle, link, body, date, image,
                    images));
        }

        Feed feed = new Feed(url, title);
        feed.setArticles(articles);
        return feed;
    }

    // --- character decoding -------------------------------------------------

    private static String decode(byte[] data, String contentType) {
        if (data.length >= 3 && (data[0] & 0xFF) == 0xEF
                && (data[1] & 0xFF) == 0xBB && (data[2] & 0xFF) == 0xBF) {
            return fromBytes(data, 3, "UTF-8");
        }
        if (data.length >= 2 && (data[0] & 0xFF) == 0xFF
                && (data[1] & 0xFF) == 0xFE) {
            return fromBytes(data, 2, "UTF-16LE");
        }
        if (data.length >= 2 && (data[0] & 0xFF) == 0xFE
                && (data[1] & 0xFF) == 0xFF) {
            return fromBytes(data, 2, "UTF-16BE");
        }

        String declared = charsetOf(contentType);
        if (declared == null) {
            declared = declaredCharset(data);
        }
        String charset = normalize(declared);
        boolean utf8 = "UTF-8".equals(charset) || "UTF8".equals(charset);
        boolean latin = charset != null
                && (charset.indexOf("8859-1") >= 0 || charset.indexOf("8859-15") >= 0
                || charset.indexOf("1252") >= 0 || charset.indexOf("LATIN") >= 0);

        // Many servers declare ISO-8859-1 for what is really UTF-8, and a few
        // declare UTF-8 for a latin-1 file. Trust the bytes when they disagree.
        if (latin && utf8Valid(data) && hasHighBytes(data)) {
            return fromBytes(data, 0, "UTF-8");
        }
        if (latin) {
            // ISO-8859-1 labels usually carry Windows-1252 punctuation.
            return cp1252(data, 0);
        }
        if (utf8 && !utf8Valid(data)) {
            return cp1252(data, 0);
        }
        if (charset == null) {
            return utf8Valid(data) ? fromBytes(data, 0, "UTF-8") : cp1252(data, 0);
        }
        try {
            String text = fromBytes(data, 0, charset);
            if (text.length() > 0 && text.charAt(0) == '\uFEFF') {
                text = text.substring(1);
            }
            return text;
        } catch (Exception e) {
            return cp1252(data, 0);
        }
    }

    private static String fromBytes(byte[] data, int offset, String charset) {
        try {
            return new String(data, offset, data.length - offset, charset);
        } catch (Exception e) {
            return cp1252(data, offset);
        }
    }

    /** Windows-1252, which is what most "ISO-8859-1" blogs actually send. */
    private static String cp1252(byte[] data, int offset) {
        StringBuffer out = new StringBuffer(data.length - offset);
        for (int i = offset; i < data.length; i++) {
            int b = data[i] & 0xFF;
            switch (b) {
                case 0x80: out.append('\u20ac'); break;
                case 0x82: out.append('\u201a'); break;
                case 0x83: out.append('\u0192'); break;
                case 0x84: out.append('\u201e'); break;
                case 0x85: out.append('\u2026'); break;
                case 0x86: out.append('\u2020'); break;
                case 0x87: out.append('\u2021'); break;
                case 0x88: out.append('\u02c6'); break;
                case 0x89: out.append('\u2030'); break;
                case 0x8a: out.append('\u0160'); break;
                case 0x8b: out.append('\u2039'); break;
                case 0x8c: out.append('\u0152'); break;
                case 0x8e: out.append('\u017d'); break;
                case 0x91: out.append('\u2018'); break;
                case 0x92: out.append('\u2019'); break;
                case 0x93: out.append('\u201c'); break;
                case 0x94: out.append('\u201d'); break;
                case 0x95: out.append('\u2022'); break;
                case 0x96: out.append('\u2013'); break;
                case 0x97: out.append('\u2014'); break;
                case 0x98: out.append('\u02dc'); break;
                case 0x99: out.append('\u2122'); break;
                case 0x9a: out.append('\u0161'); break;
                case 0x9b: out.append('\u203a'); break;
                case 0x9c: out.append('\u0153'); break;
                case 0x9e: out.append('\u017e'); break;
                case 0x9f: out.append('\u0178'); break;
                default:
                    if (b < 0x80) {
                        out.append((char) b);
                    } else {
                        out.append((char) (0x80 + (b - 0x80)));
                    }
            }
        }
        return out.toString();
    }

    private static boolean hasHighBytes(byte[] data) {
        for (int i = 0; i < data.length; i++) {
            if ((data[i] & 0xFF) >= 0x80) {
                return true;
            }
        }
        return false;
    }

    private static boolean utf8Valid(byte[] data) {
        int i = 0;
        boolean valid = true;
        while (i < data.length) {
            int b = data[i] & 0xFF;
            int extra;
            if (b < 0x80) {
                i++;
                continue;
            } else if (b >= 0xC2 && b <= 0xDF) {
                extra = 1;
            } else if (b >= 0xE0 && b <= 0xEF) {
                extra = 2;
            } else if (b >= 0xF0 && b <= 0xF4) {
                extra = 3;
            } else {
                return false;
            }
            if (i + extra >= data.length) {
                return valid;
            }
            for (int k = 1; k <= extra; k++) {
                int c = data[i + k] & 0xFF;
                if (c < 0x80 || c > 0xBF) {
                    return false;
                }
            }
            i += extra + 1;
        }
        return valid;
    }

    private static String charsetOf(String contentType) {
        if (contentType == null) {
            return null;
        }
        String type = asciiLower(contentType);
        int pos = type.indexOf("charset=");
        if (pos < 0) {
            return null;
        }
        String charset = contentType.substring(pos + 8).trim();
        int semicolon = charset.indexOf(';');
        if (semicolon >= 0) {
            charset = charset.substring(0, semicolon);
        }
        charset = charset.replace('"', ' ').replace('\'', ' ').trim();
        return charset.length() == 0 ? null : charset;
    }

    private static String declaredCharset(byte[] data) {
        int length = data.length < 400 ? data.length : 400;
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

    private static String normalize(String charset) {
        if (charset == null || charset.length() == 0) {
            return null;
        }
        String name = charset.trim();
        if (name.length() > 30) {
            name = name.substring(0, 30);
        }
        return asciiLower(name).toUpperCase();
    }

    // --- feed structure -----------------------------------------------------

    private static Vector blocks(String xml, String lower, String tag) {
        Vector result = new Vector();
        int pos = 0;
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
        while (start >= 0) {
            int tagEnd = lower.indexOf('>', start);
            if (tagEnd < 0) {
                return "";
            }
            String tag = block.substring(start, tagEnd);
            String tagLower = asciiLower(tag);
            if (tagLower.indexOf("rel=\"alternate\"") >= 0
                    || tagLower.indexOf("rel='alternate'") >= 0
                    || tagLower.indexOf("rel=") < 0) {
                String href = attribute(tag, "href");
                if (href.length() > 0) {
                    return href;
                }
            }
            int close = lower.indexOf("</link>", tagEnd);
            if (close < 0 || tagLower.indexOf("href=") >= 0) {
                // Not the alternate link (Atom <link rel="self" ...> and the
                // like): keep looking.
                start = indexOfTag(lower, "link", tagEnd);
                continue;
            }
            String inner = clean(block.substring(tagEnd + 1, close), true);
            if (inner.length() > 0) {
                return inner;
            }
            start = indexOfTag(lower, "link", close + 7);
        }
        return "";
    }

    private static String text(String block, String tag, String lower, boolean inline) {
        return text(block, tag, lower, inline, null);
    }

    /** Also collects the <img> URLs inside the element into {@code images}. */
    private static String text(String block, String tag, String lower, boolean inline,
            Vector images) {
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
        return clean(block.substring(openEnd + 1, close), inline, images);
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

    private static String imageUrl(String block, String lower) {
        String found = tagUrl(block, lower, "media:thumbnail", false);
        if (found.length() == 0) {
            found = tagUrl(block, lower, "media:content", true);
        }
        if (found.length() == 0) {
            found = tagUrl(block, lower, "enclosure", true);
        }
        if (found.length() == 0) {
            found = tagUrl(block, lower, "link", true);
        }
        if (found.length() == 0) {
            found = tagUrl(block, lower, "img", false);
        }
        return found;
    }

    private static String tagUrl(String block, String lower, String tag,
            boolean requireImage) {
        int start = indexOfTag(lower, tag, 0);
        while (start >= 0) {
            int end = lower.indexOf('>', start);
            if (end < 0) {
                return "";
            }
            String tagText = block.substring(start, end);
            String tagLower = asciiLower(tagText);
            String url = attribute(tagText, "url");
            if (url.length() == 0) {
                url = attribute(tagText, "src");
            }
            if (url.length() == 0) {
                url = attribute(tagText, "href");
            }
            boolean imageType = tagLower.indexOf("image/") >= 0
                    || tagLower.indexOf(".jpg") >= 0
                    || tagLower.indexOf(".jpeg") >= 0
                    || tagLower.indexOf(".png") >= 0
                    || tagLower.indexOf(".gif") >= 0
                    || tagLower.indexOf(".webp") >= 0;
            if (url.length() > 0 && (!requireImage || imageType
                    || looksLikeImage(url))) {
                return url;
            }
            start = indexOfTag(lower, tag, end);
        }
        return "";
    }

    private static String attribute(String tagText, String name) {
        String lower = asciiLower(tagText);
        int pos = lower.indexOf(name + "=");
        if (pos < 0) {
            return "";
        }
        int valueStart = pos + name.length() + 1;
        if (valueStart >= tagText.length()) {
            return "";
        }
        char quote = tagText.charAt(valueStart);
        if (quote == '"' || quote == '\'') {
            int valueEnd = tagText.indexOf(quote, valueStart + 1);
            if (valueEnd <= valueStart) {
                return "";
            }
            return decodeEntities(tagText.substring(valueStart + 1, valueEnd)).trim();
        }
        int valueEnd = valueStart;
        while (valueEnd < tagText.length() && tagText.charAt(valueEnd) != ' '
                && tagText.charAt(valueEnd) != '>') {
            valueEnd++;
        }
        return tagText.substring(valueStart, valueEnd).trim();
    }

    private static boolean looksLikeImage(String url) {
        String lower = asciiLower(url);
        return lower.indexOf(".jpg") >= 0 || lower.indexOf(".jpeg") >= 0
                || lower.indexOf(".png") >= 0 || lower.indexOf(".gif") >= 0
                || lower.indexOf(".webp") >= 0 || lower.indexOf(".bmp") >= 0;
    }

    // --- pictures -----------------------------------------------------------

    private static final int MAX_IMAGES = 5;

    /** <img src> inside an item body (CDATA or escaped HTML). */
    private static void collectImageTags(String html, Vector out) {
        if (out == null) {
            return;
        }
        String lower = asciiLower(html);
        int pos = 0;
        while (pos < lower.length() && out.size() < MAX_IMAGES * 2) {
            int start = indexOfTag(lower, "img", pos);
            if (start < 0) {
                return;
            }
            int end = lower.indexOf('>', start);
            if (end < 0) {
                return;
            }
            String tag = html.substring(start, end);
            String url = attribute(tag, "src");
            if (url.length() == 0) {
                url = attribute(tag, "data-src");
            }
            addCandidate(out, url);
            pos = end + 1;
        }
    }

    /** media:content, media:thumbnail, image enclosures and image links. */
    private static void mediaImages(String block, String lower, Vector out) {
        collectTagImages(block, lower, "media:content", true, out);
        collectTagImages(block, lower, "media:thumbnail", false, out);
        collectTagImages(block, lower, "enclosure", true, out);
        collectTagImages(block, lower, "link", true, out);
    }

    private static void collectTagImages(String block, String lower, String tag,
            boolean requireImage, Vector out) {
        int start = indexOfTag(lower, tag, 0);
        while (start >= 0 && out.size() < MAX_IMAGES * 2) {
            int end = lower.indexOf('>', start);
            if (end < 0) {
                return;
            }
            String tagText = block.substring(start, end);
            String tagLower = asciiLower(tagText);
            String url = attribute(tagText, "url");
            if (url.length() == 0) {
                url = attribute(tagText, "src");
            }
            if (url.length() == 0) {
                url = attribute(tagText, "href");
            }
            boolean imageType = tagLower.indexOf("image/") >= 0
                    || tagLower.indexOf(".jpg") >= 0
                    || tagLower.indexOf(".jpeg") >= 0
                    || tagLower.indexOf(".png") >= 0
                    || tagLower.indexOf(".gif") >= 0
                    || tagLower.indexOf(".webp") >= 0;
            if (url.length() > 0 && (!requireImage || imageType
                    || looksLikeImage(url))) {
                addCandidate(out, url);
            }
            start = indexOfTag(lower, tag, end);
        }
    }

    /** Relative src attributes are common on blogs; make them absolute. */
    private static Vector resolveImages(Vector found, String base, String itemLink) {
        Vector out = new Vector();
        for (int i = 0; i < found.size() && out.size() < MAX_IMAGES; i++) {
            String raw = (String) found.elementAt(i);
            String url = resolveUrl(raw, base);
            if (url.length() == 0 && itemLink != null) {
                url = resolveUrl(raw, itemLink);
            }
            addImage(out, url);
        }
        return out;
    }

    private static String resolveUrl(String url, String base) {
        if (url == null) {
            return "";
        }
        String value = url.trim();
        if (value.length() == 0) {
            return "";
        }
        String lower = asciiLower(value);
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return value;
        }
        if (base == null || base.length() == 0) {
            return value;
        }
        int scheme = base.indexOf("://");
        if (scheme < 0) {
            return value;
        }
        if (value.startsWith("//")) {
            return base.substring(0, scheme + 1) + value;
        }
        if (value.startsWith("/")) {
            int slash = base.indexOf('/', scheme + 3);
            String host = slash < 0 ? base : base.substring(0, slash);
            return host + value;
        }
        int lastSlash = base.lastIndexOf('/');
        if (lastSlash > scheme + 2) {
            return base.substring(0, lastSlash + 1) + value;
        }
        return base + "/" + value;
    }

    private static void addCandidate(Vector out, String url) {
        if (out == null || url == null) {
            return;
        }
        String value = url.trim();
        if (value.length() == 0 || out.contains(value)) {
            return;
        }
        String lower = asciiLower(value);
        if (lower.startsWith("data:") || lower.indexOf("feedburner") >= 0
                || lower.indexOf("doubleclick") >= 0
                || lower.indexOf("scorecardresearch") >= 0) {
            return;
        }
        out.addElement(value);
    }

    private static void addImage(Vector out, String url) {
        if (url == null || out.size() >= MAX_IMAGES) {
            return;
        }
        String value = url.trim();
        String lower = asciiLower(value);
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            return;
        }
        if (!out.contains(value)) {
            out.addElement(value);
        }
    }

    // --- text cleanup -------------------------------------------------------

    private static String clean(String raw, boolean inline) {
        return clean(raw, inline, null);
    }

    private static String clean(String raw, boolean inline, Vector images) {
        String text = raw;
        text = replace(text, "<![CDATA[", "");
        text = replace(text, "]]>", "");
        // Decode first: Atom often carries escaped HTML (&lt;p&gt;...), and
        // that markup should be stripped too. Scripts created by this decode
        // are removed right after.
        text = decodeEntities(text);
        text = removeElement(text, "script");
        text = removeElement(text, "style");
        collectImageTags(text, images);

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
        if (name.equals("amp")) {
            return "&";
        }
        if (name.equals("lt")) {
            return "<";
        }
        if (name.equals("gt")) {
            return ">";
        }
        for (int i = 0; i < ENTITY_NAMES.length; i++) {
            if (ENTITY_NAMES[i].equals(name)) {
                return ENTITY_VALUES[i];
            }
        }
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
        return out.toString().trim();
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
