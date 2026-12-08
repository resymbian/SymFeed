![Icon](res/icon.png)

# SymFeed

A small RSS/Atom reader for symbian s60 phones.

Can use http or https.  

**Built on GH Actions, reproducible builds**

## Features

Has all features needed on a RSS reader:  
- 4 view modes
- Loads images and format  
- Easy to use, full screen and much more  
- Install it to see all features

## Install

1. Download the .jar
2. Install the .jar on the phone

## Using sources

Open **Options → Add source**; the field is already filled with `https://`.
Type the rest of the feed URL, for example:

```
https://hnrss.org/frontpage
https://feeds.bbci.co.uk/news/rss.xml
```

For https support you need the famous nnproject tls patch. Guides comng soon to the resymbian project.

## Controls  

(Is very easy to use, not needed to learn this)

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
