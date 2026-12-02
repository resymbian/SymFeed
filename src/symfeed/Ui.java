package symfeed;

import java.util.Vector;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;

/** Shared colours, layout numbers and text helpers for the custom screens. */
public final class Ui {
    public static final int BG = 0x0b1117;
    public static final int PANEL = 0x121b24;
    public static final int SELECTED = 0x1b2c3a;
    public static final int INK = 0xe9f1f7;
    public static final int MUTED = 0x93a6b5;
    public static final int ACCENT = 0x3ddc97;
    public static final int LINE = 0x1c2a36;

    public static final int HEADER_H = 24;
    public static final int FOOTER_H = 16;
    public static final int PAD = 8;
    public static final int THUMB = 44;

    private Ui() {
    }

    public static void frame(Graphics g, int w, int h) {
        g.setColor(BG);
        g.fillRect(0, 0, w, h);
    }

    public static void header(Graphics g, String title, String right, int w) {
        g.setColor(PANEL);
        g.fillRect(0, 0, w, HEADER_H);
        g.setColor(LINE);
        g.fillRect(0, HEADER_H - 1, w, 1);

        Font font = Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_BOLD,
                Font.SIZE_SMALL);
        g.setFont(font);
        g.setColor(INK);
        g.drawString(clip(title, font, w - 24), PAD, 6, Graphics.TOP | Graphics.LEFT);
        if (right != null && right.length() > 0) {
            g.setFont(Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_PLAIN,
                    Font.SIZE_SMALL));
            g.setColor(MUTED);
            g.drawString(right, w - PAD, 6, Graphics.TOP | Graphics.RIGHT);
        }
    }

    public static void footer(Graphics g, String hint, int w, int h) {
        g.setColor(LINE);
        g.fillRect(0, h - FOOTER_H, w, 1);
        g.setFont(Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_PLAIN,
                Font.SIZE_SMALL));
        g.setColor(MUTED);
        g.drawString(hint, w / 2, h - FOOTER_H + 3, Graphics.TOP | Graphics.HCENTER);
    }

    public static void scrollbar(Graphics g, int x, int top, int h, int content,
            int y, int viewport) {
        if (content <= viewport || h <= 0) {
            return;
        }
        int bar = viewport * h / content;
        if (bar < 12) {
            bar = 12;
        }
        int max = content - viewport;
        int pos = top + y * (h - bar) / max;
        g.setColor(LINE);
        g.fillRect(x, top, 2, h);
        g.setColor(ACCENT);
        g.fillRect(x, pos, 2, bar);
    }

    public static Vector wrap(String text, Font font, int width) {
        Vector out = new Vector();
        if (text == null) {
            out.addElement("");
            return out;
        }
        int start = 0;
        int length = text.length();
        while (start <= length) {
            int newline = text.indexOf('\n', start);
            String paragraph = newline < 0 ? text.substring(start)
                    : text.substring(start, newline);
            wrapParagraph(paragraph, font, width, out);
            if (newline < 0) {
                break;
            }
            start = newline + 1;
        }
        if (out.size() == 0) {
            out.addElement("");
        }
        return out;
    }

    private static void wrapParagraph(String text, Font font, int width,
            Vector out) {
        if (text.length() == 0) {
            out.addElement("");
            return;
        }
        StringBuffer line = new StringBuffer();
        int i = 0;
        while (i < text.length()) {
            while (i < text.length()
                    && (text.charAt(i) == ' ' || text.charAt(i) == '\t')) {
                i++;
            }
            int wordStart = i;
            while (i < text.length() && text.charAt(i) != ' '
                    && text.charAt(i) != '\t') {
                i++;
            }
            if (wordStart == i) {
                break;
            }
            String word = text.substring(wordStart, i);
            String candidate = line.length() == 0 ? word
                    : line.toString() + " " + word;
            if (font.stringWidth(candidate) <= width) {
                line.setLength(0);
                line.append(candidate);
            } else if (line.length() == 0) {
                // A single word wider than the screen: break it by characters.
                String rest = word;
                while (rest.length() > 0) {
                    int take = 1;
                    while (take < rest.length()
                            && font.stringWidth(rest.substring(0, take + 1)) <= width) {
                        take++;
                    }
                    out.addElement(rest.substring(0, take));
                    rest = rest.substring(take);
                }
            } else {
                out.addElement(line.toString());
                line.setLength(0);
                line.append(word);
                if (font.stringWidth(word) > width) {
                    String rest = line.toString();
                    line.setLength(0);
                    while (rest.length() > 0) {
                        int take = 1;
                        while (take < rest.length()
                                && font.stringWidth(rest.substring(0, take + 1)) <= width) {
                            take++;
                        }
                        out.addElement(rest.substring(0, take));
                        rest = rest.substring(take);
                    }
                }
            }
        }
        if (line.length() > 0) {
            out.addElement(line.toString());
        }
    }

    public static String clip(String text, Font font, int width) {
        if (text == null) {
            return "";
        }
        if (font.stringWidth(text) <= width) {
            return text;
        }
        int end = text.length();
        while (end > 1 && font.stringWidth(text.substring(0, end) + "…") > width) {
            end--;
        }
        return text.substring(0, end) + "…";
    }

    public static void marquee(Graphics g, String text, Font font, int x, int y,
            int width, int offset) {
        if (text == null || text.length() == 0) {
            return;
        }
        if (font.stringWidth(text) <= width) {
            g.setFont(font);
            g.drawString(text, x, y, Graphics.TOP | Graphics.LEFT);
            return;
        }
        int gap = width / 4;
        if (gap < 20) {
            gap = 20;
        }
        int total = font.stringWidth(text) + gap;
        int shift = offset % total;
        int height = font.getHeight() + 2;
        g.setClip(x, y, width, height);
        g.setFont(font);
        g.drawString(text, x - shift, y, Graphics.TOP | Graphics.LEFT);
        g.drawString(text, x - shift + total, y, Graphics.TOP | Graphics.LEFT);
        g.setClip(0, 0, 4096, 4096);
    }

    public static boolean needsMarquee(String text, Font font, int width) {
        return text != null && font.stringWidth(text) > width;
    }

    /** First line of the article date, only when it has something readable. */
    public static String shortDate(String date) {
        if (date == null) {
            return "";
        }
        String value = date.trim();
        if (value.length() == 0) {
            return "";
        }
        if (value.length() > 16) {
            value = value.substring(0, 16);
        }
        return value;
    }
}
