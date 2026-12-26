#!/usr/bin/env python3
"""Build a compact Carlsen move book from every game in the PGN Mentor Carlsen PGN."""
import collections
import gzip
import hashlib
import pathlib
import sys
import chess
import chess.pgn

def is_carlsen(name: str) -> bool:
    value = name.lower().replace(",", " ")
    return "carlsen" in value and "magnus" in value

def key_for(board: chess.Board) -> str:
    # First four FEN fields identify the position, including castling and en-passant rights.
    canonical = " ".join(board.fen().split()[:4])
    return hashlib.sha256(canonical.encode("utf-8")).hexdigest()

def main(source: str, target: str) -> None:
    counts = collections.defaultdict(collections.Counter)
    games = 0
    carlsen_turns = 0
    with open(source, "r", encoding="utf-8", errors="replace") as stream:
        while game := chess.pgn.read_game(stream):
            white = is_carlsen(game.headers.get("White", ""))
            black = is_carlsen(game.headers.get("Black", ""))
            if not (white or black):
                continue
            games += 1
            board = game.board()
            for move in game.mainline_moves():
                if (board.turn and white) or ((not board.turn) and black):
                    counts[key_for(board)][board.uci(move)] += 1
                    carlsen_turns += 1
                board.push(move)

    output = pathlib.Path(target)
    output.parent.mkdir(parents=True, exist_ok=True)
    with gzip.open(output, "wt", encoding="ascii", newline="\n", compresslevel=9) as stream:
        for position, moves in sorted(counts.items()):
            # Most frequently played move for this exact position; stable lexical tie-break.
            best = sorted(moves.items(), key=lambda item: (-item[1], item[0]))[0][0]
            stream.write(position + " " + best + "\n")

    print(f"Carlsen games processed: {games}")
    print(f"Carlsen turns indexed: {carlsen_turns}")
    print(f"Unique positions in book: {len(counts)}")
    print(f"Compressed book bytes: {output.stat().st_size}")
    if games == 0 or not counts:
        raise SystemExit("No Magnus Carlsen games were recognized in the PGN file.")

if __name__ == "__main__":
    if len(sys.argv) != 3:
        raise SystemExit("Usage: build_magnus_book.py input.pgn output.tsv.gz")
    main(sys.argv[1], sys.argv[2])
