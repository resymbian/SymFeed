package symfeed;

import java.io.IOException;
import java.util.Vector;
import javax.microedition.lcdui.Image;

/**
 * Downloads article thumbnails one at a time on a background thread, keeps a
 * small in-memory cache and crops each image to a square for the list rows.
 */
public final class ImageLoader implements Runnable {
    public interface Listener {
        void imageLoaded();
    }

    private static final int MAX_IMAGE_BYTES = 200 * 1024;
    private static final int CACHE_LIMIT = 60;

    private static ImageLoader instance;

    private final java.util.Hashtable cache = new java.util.Hashtable();
    private final java.util.Hashtable missing = new java.util.Hashtable();
    private final Vector queue = new Vector();
    private Thread thread;
    private Listener listener;

    private ImageLoader() {
    }

    public static ImageLoader getInstance() {
        if (instance == null) {
            instance = new ImageLoader();
        }
        return instance;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public Image get(String url) {
        if (url == null || url.length() == 0) {
            return null;
        }
        return (Image) cache.get(url);
    }

    public void request(String url) {
        if (url == null || url.length() == 0 || cache.containsKey(url)
                || missing.containsKey(url) || queue.contains(url)) {
            return;
        }
        queue.addElement(url);
        if (thread == null) {
            thread = new Thread(this);
            thread.start();
        }
    }

    public void run() {
        while (true) {
            String url;
            synchronized (queue) {
                if (queue.size() == 0) {
                    thread = null;
                    return;
                }
                url = (String) queue.elementAt(0);
                queue.removeElementAt(0);
            }
            try {
                byte[] data = Http.getBytes(url, MAX_IMAGE_BYTES);
                Image source = Image.createImage(data, 0, data.length);
                cache.put(url, square(source));
                if (cache.size() > CACHE_LIMIT) {
                    cache.clear();
                    cache.put(url, square(source));
                }
            } catch (Throwable t) {
                missing.put(url, url);
            }
            Listener target = listener;
            if (target != null) {
                target.imageLoaded();
            }
        }
    }

    private static Image square(Image source) {
        int width = source.getWidth();
        int height = source.getHeight();
        int size = width < height ? width : height;
        if (size > Ui.THUMB) {
            size = Ui.THUMB;
        }
        int x = (width - size) / 2;
        int y = (height - size) / 2;
        if (size == width && size == height) {
            return source;
        }
        return Image.createImage(source, x, y, size, size, 0);
    }
}
