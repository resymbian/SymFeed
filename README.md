![Icon](res/icon.png)

# SymFeed

A small RSS/Atom reader for keypad phones, built for the Nokia E51
(240×320, MIDP 2.0 / CLDC 1.1) and the rest of the
[resymbian](https://github.com/resymbian) collection.

It fetches feeds over HTTP(S) and draws its own full-screen interface: a
start screen, an aggregated headline list with thumbnails and source names,
and a light, paper-like reader that shows the article pictures. No scripts,
no ads, no web view.

## Features

- **Full-screen UI of its own.** Every screen is a canvas on a white page:
  a header, the scrolling list, a thin scrollbar and soft-key labels in the
  bottom corners (`Options` on the left, `Back`/`Exit` on the right), like the
  phone's own keys. No Symbian forms or hint lines in the way.
- **Aggregated feed.** *All sources* mixes every feed round-robin, and each
  row shows the source name next to the title and its picture, so you do not
  have to enter a source to see what is new.
- **Two list layouts.** *Photo left* (default) keeps the square thumbnail
  beside the headline; **Photo above** puts the lead picture across the row
  and the headline, source and date underneath it. Switch with **Options →
  Settings → News layout**.
- **Thumbnails.** Images advertised by the item (`media:thumbnail`,
  `media:content`, image enclosures, Atom image links or the first `<img>` in
  the description) are downloaded lazily and cropped to a square.
- **Article pictures.** The reader opens with the cover picture and then the
  other pictures the item carries (`media:content`, image enclosures and every
  `<img>` in the body, relative URLs resolved), scaled to the screen width.
  Pictures that fail to download disappear instead of leaving a hole.
- **Readable text size.** Small / Medium / Large in **Options → Settings**;
  the headline list and the reader both follow it.
- **Long titles.** Choose how a title that does not fit behaves:
  - *Scroll* (default): the selected title moves like a carousel, in one row.
  - *Wrap*: the row grows and shows the whole title at once, with the source
    and date on their own line below so they never overlap the text.
- **HTTPS by default.** The new-source box already contains `https://` and
  you can edit it; typing a bare host adds `https://` automatically.
- **Encoding fixes.** The charset is read from the HTTP header, then from the
  XML declaration; if they lie, the bytes decide (UTF-8 validation, Windows-1252
  fallback). Named HTML entities (`&ntilde;`, `&eacute;`, curly quotes, dashes)
  are decoded too.
- **Source management**: add, remove, refresh one or refresh all. Sources are
  kept on the phone in RMS, so they survive closing the app.
- **Forgiving parser**: handles RSS 2.0, RSS 1.0 style `<item>` blocks, Atom,
  CDATA, `content:encoded`, escaped HTML, unescaped ampersands and the common
  date tags. No external XML library, so the JAR stays small.

## Install

1. Download `SymFeed-<version>.jar` and `.jad` from the latest release.
2. Copy both to the phone and open the `.jad` from the File Manager. If the
   handset rejects the JAD, open the `.jar` directly.
3. Launch **SymFeed** from the application menu, then **Options → Add source**.

## Using sources

Open **Options → Add source**; the field is already filled with `https://`.
Type the rest of the feed URL, for example:

```
https://hnrss.org/frontpage
https://feeds.bbci.co.uk/news/rss.xml
```

The app fetches it immediately to check that it is a feed and to read its
title. `https://` depends on the phone's TLS support: S60 3rd Edition firmware
often cannot negotiate modern certificates/ciphers, so for an old handset an
`http://` URL may still be the only one that works. Edit the prefix when that
is the case; a bare host defaults to `https://`.

## Controls

| Screen | Key / menu | Action |
| --- | --- | --- |
| Sources | D-pad ↑ / ↓ | Move the selection |
| | OK | Open *All sources* or the selected source |
| | `1`–`9` | Jump to a row |
| | `*` | Refresh every source |
| | Options (left key) | Add source, Refresh all, Settings, Remove source, About, Exit |
| | Exit (right key) | Close the app |
| Headlines | D-pad ↑ / ↓ | Move the selection (long titles scroll when selected) |
| | OK | Read the item |
| | ← (D-pad left) | Back to the sources |
| | `*` | Refresh this view |
| | Options (left key) | Open, Refresh, Back |
| | Back (right key) | Back to the sources |
| Article | D-pad ↑ / ↓ or `2` / `8` | Scroll |
| | `4` / `6` | Page up / down |
| | OK / Options → Open link | Hand the item URL to the phone browser |
| | ← or Back (right key) | Back to the headlines |
| Settings | ↑ / ↓ | Move |
| | ← / → or OK | Change the value / activate |
| | Change (left key) | Change the selected value |
| | Back (right key) | Back to the sources |

The bottom bar is drawn by the app: the left label belongs to the phone's
left key (the Options menu) and the right label to its right key (Back/Exit),
so no screen needs a line explaining which key does what.

Settings (text size, long-title behaviour and the news layout) are stored in
RMS and apply to every source.

## Build

JDK 8 is required (`-source 1.3`); the pinned CLDC/MIDP stubs and ProGuard are
downloaded into `sdk/`.

```sh
./tools/bootstrap.sh
./tools/build.sh
```

Output:

```
dist/SymFeed-<version>.jar
dist/SymFeed-<version>.jad
```

The MIDlet is compiled against MicroEmulator's CLDC/MIDP API stubs and
preverified with ProGuard `-microedition`. The version lives in
[`VERSION`](VERSION); a pushed tag `v<version>` must match it.

CI (`.github/workflows/build.yml`) builds on every push to `main` and
publishes the JAR, JAD and `SHA256SUMS` to the release tagged `v<version>`.

## Notes

- Articles live in memory per source; the source list and settings are the
  only things stored on the phone.
- Thumbnails are cached in memory (up to 60) and skipped when the phone runs
  out of heap.
- Feeds that return only a headline with no description show a short
  "open the link" hint.
- `http://` and `https://` permissions are optional in the JAD so the app can
  still be installed on a phone that only supports one of them.
