# datomic-brain

> **Warning: This project is not usable.** It was built as a personal experiment for giving AI coding agents persistent memory via Datomic. It is published for reference only — there is no support, no stability guarantee, and no intention to make it generally usable.

A persistent knowledge database for AI coding agents. Stores facts, decisions, conventions, and corrections in [Datomic Local](https://docs.datomic.com/datomic-local.html) so they survive across sessions.

## What it does

`brain` is a CLI that wraps a socket server backed by Datomic Local. The JVM starts on first use (~10s cold start) and stays warm for sub-second subsequent calls.

Entries are namespaced key-value pairs with optional metadata (topic, tags, source, confidence level). Datomic's immutable log gives you full history of every entry.

## Architecture

```
brain (bash) → TCP socket → brain.server (Clojure/JVM) → Datomic Local
```

- **`brain`** — Bash CLI wrapper. Builds JSON from flags, auto-starts the server if needed.
- **`brain.server`** — Socket server that keeps the JVM warm. Reads newline-delimited JSON, writes JSON responses.
- **`brain.core`** — All database operations: store, get, search, retract, history.
- **`brain.schema`** — Datomic schema for knowledge entries.

Data lives in `~/.datomic-brain/`.

## Commands

```bash
brain store --key "area/name" --content "..." [--topic T] [--tags a,b] [--source S] [--confidence C]
brain get --key "area/name"
brain search --pattern "regex"
brain topic --topic "name"
brain tag --tag "name"
brain topics
brain keys [--topic "name"]
brain retract --key "area/name"
brain history --key "area/name"
brain server [--port PORT]
brain server-stop
```

## Dependencies

- Clojure 1.12+
- Java 21 (OpenJDK)
- Datomic Local 1.0.291

## License

[MIT](LICENSE)
