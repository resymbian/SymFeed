![Icon](res/icon.png)

# SymFeed

A lightweight RSS/Atom reader for Symbian S60 / J2ME phones.

## Features

- Supports HTTP and HTTPS feeds (HTTPS requires the [nnproject TLS 1.2 patch](https://nnproject.cc/tls/)).
- 4 view modes, image loading, and full-screen reading.
- Built-in source management (`Options → Add source`).

## Install

1. Download `SymFeed-<version>.jar` from [Releases](../../releases).
2. Copy it to your phone and open it from the File Manager.

## Build

Requires JDK 8:

```sh
./tools/bootstrap.sh
./tools/build.sh
```
