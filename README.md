![Icon](res/icon.png)

# SymFeed

A small RSS/Atom reader for keypad phones, built for the Nokia E51
(240×320, MIDP 2.0 / CLDC 1.1) and the rest of the
[resymbian](https://github.com/resymbian) collection.

It fetches feeds over HTTP(S), shows a clean headline list, and renders each
item as wrapped, readable text with the HTML removed. No scripts, no ads, no
web view.

## Features

- **Add any RSS 2.0 / Atom source** by URL. The feed title is read from the
  feed and stored with the source.
- **Source management**: add, remove, refresh one or refresh all. Sources are
  kept on the phone in RMS, so they survive closing the app.
- **Readable articles**: title, source, date and plain-text body (paragraphs
  and line breaks preserved, HTML stripped, entities decoded).
- **Forgiving parser**: handles RSS 2.0, RSS 1.0 style `<item>` blocks, Atom,
  CDATA, `content:encoded`, escaped HTML, unescaped ampersands and the common
  date tags. No external XML library, so the JAR stays small.
- **Sane limits**: 25 items per feed, 4,000 characters per article, 512 KB per
  download.

## Install

1. Download `SymFeed-<version>.jar` and `.jad` from the latest release.
2. Copy both to the phone and open the `.jad` from the File Manager. If the
   handset rejects the JAD, open the `.jar` directly.
3. Launch **SymFeed** from the application menu, then **Options → Add source**.

## Using sources

Paste the feed URL, for example:

```
https://hnrss.org/frontpage
http://feeds.bbci.co.uk/news/rss.xml
```

The app fetches it immediately to check that it is a feed and to read its
title. `https://` depends on the phone's TLS support: S60 3rd Edition firmware
often cannot negotiate modern certificates/ciphers, so an `http://` mirror is
the reliable choice on an E51.

## Controls

| Screen | Key / menu | Action |
| --- | --- | --- |
| Sources | OK | Open the selected source |
| Sources | Options → Add source | Add an RSS/Atom URL |
| Sources | Options → Refresh all | Fetch every source |
| Sources | Options → Remove | Delete a source (asks first) |
| Sources | Options → About / Exit | Info / close the app |
| Articles | OK | Read the item |
| | Options → Refresh | Reload this source |
| | Back | Return to the sources |
| Article | Back | Return to the headline list |
| | Options → Open link | Hand the item URL to the phone browser |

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

- Text is stored in memory per feed; nothing is cached to disk beyond the
  source list.
- Feeds that return only a headline with no description show a short
  "open the link" hint.
- `http://` and `https://` permissions are optional in the JAD so the app can
  still be installed on a phone that only supports one of them.
