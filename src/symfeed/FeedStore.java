package symfeed;

import java.util.Enumeration;
import java.util.Vector;
import javax.microedition.rms.RecordEnumeration;
import javax.microedition.rms.RecordStore;
import javax.microedition.rms.RecordStoreException;

/** Stores the list of sources as "url\ntitle" records in RMS. */
public final class FeedStore {
    private static final String STORE = "symfeed-feeds";

    private FeedStore() {
    }

    public static Vector load() {
        Vector feeds = new Vector();
        RecordStore store = null;
        try {
            store = RecordStore.openRecordStore(STORE, true);
            RecordEnumeration records = store.enumerateRecords(null, null, false);
            while (records.hasNextElement()) {
                int id = records.nextRecordId();
                String record = new String(store.getRecord(id));
                int newline = record.indexOf('\n');
                String url = newline < 0 ? record : record.substring(0, newline);
                String title = newline < 0 ? "" : record.substring(newline + 1);
                if (url.length() > 0) {
                    feeds.addElement(new Feed(url, title));
                }
            }
            records.destroy();
        } catch (RecordStoreException e) {
            System.err.println("symfeed: cannot load sources: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("symfeed: cannot load sources: " + e.getMessage());
        } finally {
            close(store);
        }
        return feeds;
    }

    public static void save(Vector feeds) {
        RecordStore store = null;
        try {
            try {
                RecordStore.deleteRecordStore(STORE);
            } catch (RecordStoreException ignored) {
                // The store did not exist yet.
            }
            store = RecordStore.openRecordStore(STORE, true);
            for (Enumeration e = feeds.elements(); e.hasMoreElements();) {
                Feed feed = (Feed) e.nextElement();
                byte[] record = (feed.getUrl() + "\n" + feed.getTitle()).getBytes();
                store.addRecord(record, 0, record.length);
            }
        } catch (Exception e) {
            System.err.println("symfeed: cannot save sources: " + e.getMessage());
        } finally {
            close(store);
        }
    }

    private static void close(RecordStore store) {
        if (store != null) {
            try {
                store.closeRecordStore();
            } catch (RecordStoreException ignored) {
            }
        }
    }
}
