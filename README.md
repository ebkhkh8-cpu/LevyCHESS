# LevyCHESS

An Android chess game prototype with legal chess rules, Stockfish-powered play, player-inspired profiles, a Magnus Carlsen game-derived move book, configurable CHIP strength, visual mods, and easter eggs.

## Build

Every push to `main` runs GitHub Actions. The workflow:
1. Downloads the official Stockfish 19 Android ARM64 universal release binary and NNUE network files.
2. Downloads the PGN Mentor Carlsen player collection and builds a compact position-to-move book from all Magnus Carlsen games present in that collection.
3. Builds the debug APK and uploads it as `LevyCHESS-debug-apk`.

Open **Actions → Android APK → latest successful run → Artifacts** to get the APK.

## Chess engine and Magnus profile

- Stockfish 19 is the main local UCI engine.
- Magnus first consults a move-frequency book generated from the Carlsen PGN collection; positions absent from that book fall back to Stockfish.
- This is game-derived opening/move-book behavior, not neural-network training and not a claim that the app reproduces Carlsen's thought process.
- Other named profiles use different Stockfish skill/depth settings. They are playful presets, not official replicas or verified ratings.
- CHIP's Elo slider maps to an approximate Stockfish skill/depth preset; it is not an official Elo calibration.

## Mods and features

- Legal moves, check, checkmate, stalemate, castling, en passant, and promotion via Chesslib.
- Board themes, legal-move hints, board flip, sound preference, and Chaos Challenge setting.
- Mod Workshop: create and save custom Unicode/emoji piece skins, enable or disable them, and import/export piece-set JSON through the clipboard.
- Custom game modes: save multiple named starting positions using FEN and choose the opponent skill level; saved modes can be loaded again.
- Levy and Mittens secret avatar counters.
- The current mod system supports visual piece skins and saved FEN-based starting-position modes. It does not yet support new piece movement algorithms, arbitrary executable plugins, or image-file piece packs.

## Third-party components and data

- Stockfish 19: GPL-3.0-or-later. Corresponding source: https://github.com/official-stockfish/Stockfish/tree/sf_19
- Chesslib: https://github.com/bhlangonijr/chesslib
- Carlsen PGN collection: PGN Mentor player downloads, https://www.pgnmentor.com/files.html (Carlsen collection). The workflow processes the downloaded collection at build time and does not commit the raw PGN archive.

## Current limitations

The Carlsen book only supplies a move when the exact position appears in the source games; otherwise Magnus uses Stockfish. The book is a move-frequency reference, not a trained neural model. The supplied Levy and Mittens secret-avatar images are bundled as WebP assets and shown after ten selections of the corresponding bot.
