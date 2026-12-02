package symfeed;

import java.util.Vector;
import javax.microedition.lcdui.Image;

/**
 * Downloads pictures one at a time on a background thread and keeps a small
 * in-memory cache. List thumbnails are cropped square; reader pictures are
 * scaled to the screen width, since MIDP cannot scale while drawing.
 */
public final class ImageLoader implements Runnable {
    public interface Listener {
        void imageLoaded();
    }

    private static final int MAX_IMAGE_BYTES = 200 * 1024;
    private static final int CACHE_LIMIT = 60;

    private static final int KIND_THUMB = 0;
    private static final int KIND_LARGE = 1;

    private static final class Job {
        final String url;
        final int kind;
        final int width;
        final int maxHeight;

        Job(String url, int kind, int width, int maxHeight) {
            this.url = url;
            this.kind = kind;
            this.width = width;
            this.maxHeight = maxHeight;
        }

        boolean matches(String other) {
            return url.equals(other) && kind == KIND_LARGE;
        }
    }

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

    private static String thumbKey(String url) {
        return "t:" + url;
    }

    private static String largeKey(String url, int width) {
        return "l" + width + ":" + url;
    }

    public Image get(String url) {
        if (url == null || url.length() == 0) {
            return null;
        }
        return (Image) cache.get(thumbKey(url));
    }

    public void request(String url) {
        if (url == null || url.length() == 0 || cache.containsKey(thumbKey(url))
                || missing.containsKey(thumbKey(url)) || queued(url)) {
            return;
        }
        enqueue(new Job(url, KIND_THUMB, Ui.THUMB, Ui.THUMB));
    }

    /** A picture sized for the reader, at most width x maxHeight. */
    public Image getLarge(String url, int width) {
        if (url == null || url.length() == 0) {
            return null;
        }
        return (Image) cache.get(largeKey(url, width));
    }

    /** True when the download or the decode failed, so no retry is needed. */
    public boolean isMissing(String url, int width) {
        return url != null && missing.containsKey(largeKey(url, width));
    }

    public void requestLarge(String url, int width, int maxHeight) {
        if (url == null || url.length() == 0) {
            return;
        }
        String key = largeKey(url, width);
        if (cache.containsKey(key) || missing.containsKey(key) || queued(url)) {
            return;
        }
        enqueue(new Job(url, KIND_LARGE, width, maxHeight));
    }

    private boolean queued(String url) {
        for (int i = 0; i < queue.size(); i++) {
            if (((Job) queue.elementAt(i)).matches(url)) {
                return true;
            }
        }
        return false;
    }

    private void enqueue(Job job) {
        queue.addElement(job);
        if (thread == null) {
            thread = new Thread(this);
            thread.start();
        }
    }

    public void run() {
        while (true) {
            Job job;
            synchronized (queue) {
                if (queue.size() == 0) {
                    thread = null;
                    return;
                }
                job = (Job) queue.elementAt(0);
                queue.removeElementAt(0);
            }

            String key = job.kind == KIND_THUMB ? thumbKey(job.url)
                    : largeKey(job.url, job.width);
            try {
                byte[] data = Http.getBytes(job.url, MAX_IMAGE_BYTES);
                Image source = Image.createImage(data, 0, data.length);
                Image ready = job.kind == KIND_THUMB
                        ? square(source)
                        : fit(source, job.width, job.maxHeight);
                cache.put(key, ready);
                if (cache.size() > CACHE_LIMIT) {
                    cache.clear();
                    cache.put(key, ready);
                }
            } catch (Throwable t) {
                // Out of memory or a broken file: do not ask for it again.
                missing.put(key, key);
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

    /** Nearest-neighbour scale, keeping the aspect ratio. */
    private static Image fit(Image source, int maxWidth, int maxHeight) {
        int width = source.getWidth();
        int height = source.getHeight();
        if (width <= 0 || height <= 0) {
            return source;
        }
        int limitW = maxWidth < 1 ? 1 : maxWidth;
        int limitH = maxHeight < 1 ? 1 : maxHeight;
        if (width <= limitW && height <= limitH) {
            return source;
        }
        int outW;
        int outH;
        if (width * limitH > height * limitW) {
            outW = limitW;
            outH = height * limitW / width;
        } else {
            outH = limitH;
            outW = width * limitH / height;
        }
        if (outW < 1) {
            outW = 1;
        }
        if (outH < 1) {
            outH = 1;
        }
        int[] pixels = new int[width * height];
        source.getRGB(pixels, 0, width, 0, 0, width, height);
        int[] scaled = new int[outW * outH];
        for (int y = 0; y < outH; y++) {
            int sourceRow = (y * height / outH) * width;
            int targetRow = y * outW;
            for (int x = 0; x < outW; x++) {
                scaled[targetRow + x] = pixels[sourceRow + x * width / outW];
            }
        }
        return Image.createRGBImage(scaled, outW, outH, true);
    }
}
