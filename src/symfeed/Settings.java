package symfeed;

import javax.microedition.lcdui.Font;
import javax.microedition.rms.RecordStore;

/** Reader preferences, kept in RMS: text size and how long titles behave. */
public final class Settings {
    public static final int SIZE_SMALL = 0;
    public static final int SIZE_MEDIUM = 1;
    public static final int SIZE_LARGE = 2;

    /** Long titles scroll like a carousel in a single row. */
    public static final int TITLES_SCROLL = 0;
    /** Long titles wrap and the row grows until the whole title is shown. */
    public static final int TITLES_WRAP = 1;

    /** The list thumbnail sits to the left of the headline. */
    public static final int LAYOUT_BESIDE = 0;
    /** The lead picture spans the row with the headline underneath it. */
    public static final int LAYOUT_ABOVE = 1;

    private static final String STORE = "symfeed-settings";

    private int textSize = SIZE_MEDIUM;
    private int titles = TITLES_SCROLL;
    private int layout = LAYOUT_BESIDE;

    private Font bodyFont;
    private Font titleFont;
    private Font smallFont;
    private int fontKey = -1;

    public static Settings load() {
        Settings settings = new Settings();
        RecordStore store = null;
        try {
            store = RecordStore.openRecordStore(STORE, true);
            if (store.getNumRecords() > 0) {
                int id = store.getNextRecordID() - 1;
                String record = new String(store.getRecord(id));
                int newline = record.indexOf('\n');
                settings.textSize = parse(record.substring(0, newline < 0
                        ? record.length() : newline), SIZE_MEDIUM);
                if (newline >= 0) {
                    int second = record.indexOf('\n', newline + 1);
                    if (second < 0) {
                        settings.titles = parse(record.substring(newline + 1),
                                TITLES_SCROLL);
                    } else {
                        settings.titles = parse(
                                record.substring(newline + 1, second), TITLES_SCROLL);
                        settings.layout = parse(record.substring(second + 1),
                                LAYOUT_BESIDE);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("symfeed: cannot load settings: " + e);
        } finally {
            close(store);
        }
        return settings;
    }

    private static int parse(String text, int fallback) {
        try {
            return Integer.parseInt(text.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    public void save() {
        RecordStore store = null;
        try {
            try {
                RecordStore.deleteRecordStore(STORE);
            } catch (Exception ignored) {
            }
            store = RecordStore.openRecordStore(STORE, true);
            byte[] data = (textSize + "\n" + titles + "\n" + layout).getBytes();
            store.addRecord(data, 0, data.length);
        } catch (Exception e) {
            System.err.println("symfeed: cannot save settings: " + e);
        } finally {
            close(store);
        }
    }

    private static void close(RecordStore store) {
        if (store != null) {
            try {
                store.closeRecordStore();
            } catch (Exception ignored) {
            }
        }
    }

    public int getTextSize() {
        return textSize;
    }

    public void setTextSize(int textSize) {
        this.textSize = textSize < 0 ? SIZE_LARGE : textSize % 3;
    }

    public int getTitles() {
        return titles;
    }

    public void toggleTitles() {
        titles = titles == TITLES_SCROLL ? TITLES_WRAP : TITLES_SCROLL;
    }

    public String textSizeName() {
        if (textSize == SIZE_SMALL) {
            return "Small";
        }
        return textSize == SIZE_LARGE ? "Large" : "Medium";
    }

    public String titlesName() {
        return titles == TITLES_SCROLL ? "Scroll" : "Wrap";
    }

    public int getLayout() {
        return layout;
    }

    public void toggleLayout() {
        layout = layout == LAYOUT_BESIDE ? LAYOUT_ABOVE : LAYOUT_BESIDE;
    }

    public String layoutName() {
        return layout == LAYOUT_BESIDE ? "Photo left" : "Photo above";
    }

    private int sizeConstant() {
        if (textSize == SIZE_SMALL) {
            return Font.SIZE_SMALL;
        }
        return textSize == SIZE_LARGE ? Font.SIZE_LARGE : Font.SIZE_MEDIUM;
    }

    private void ensureFonts() {
        int key = textSize * 10;
        if (key == fontKey) {
            return;
        }
        bodyFont = Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_PLAIN,
                sizeConstant());
        titleFont = Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_BOLD,
                sizeConstant());
        smallFont = Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_PLAIN,
                Font.SIZE_SMALL);
        fontKey = key;
    }

    public Font bodyFont() {
        ensureFonts();
        return bodyFont;
    }

    public Font titleFont() {
        ensureFonts();
        return titleFont;
    }

    public Font smallFont() {
        ensureFonts();
        return smallFont;
    }
}
