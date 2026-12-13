"""Normalize and deduplicate licensed text sources into BOTCORE JSONL training data.

Input files must be owned, public-domain, or explicitly licensed for model training.
This script intentionally does not download data or scrape websites.
"""
import argparse, hashlib, json, re
from pathlib import Path

def normalize(text: str) -> str:
    text = text.replace("\\x00", " ")
    text = re.sub(r"\\s+", " ", text).strip()
    return text

def main():
    p = argparse.ArgumentParser()
    p.add_argument("--input-dir", required=True)
    p.add_argument("--output", default="data/processed/train.jsonl")
    p.add_argument("--min-chars", type=int, default=80)
    p.add_argument("--max-chars", type=int, default=12000)
    a = p.parse_args()
    root = Path(a.input_dir)
    out = Path(a.output)
    out.parent.mkdir(parents=True, exist_ok=True)
    seen, written = set(), 0
    with out.open("w", encoding="utf-8") as dst:
        for path in sorted(root.rglob("*")):
            if not path.is_file() or path.suffix.lower() not in {".txt", ".md"}:
                continue
            for raw in path.read_text(encoding="utf-8", errors="ignore").splitlines():
                text = normalize(raw)
                if not a.min_chars <= len(text) <= a.max_chars:
                    continue
                digest = hashlib.sha256(text.casefold().encode("utf-8")).hexdigest()
                if digest in seen:
                    continue
                seen.add(digest)
                dst.write(json.dumps({"text": text}, ensure_ascii=False) + "\\n")
                written += 1
    print(f"Wrote {written:,} unique training examples to {out}")

if __name__ == "__main__":
    main()
