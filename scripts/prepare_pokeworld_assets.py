#!/usr/bin/env python3
from pathlib import Path
import base64

ROOT = Path(__file__).resolve().parents[1]
PARTS = ROOT / "scripts" / "pokeworld_asset_parts"
OUT = ROOT / "ZalithLauncher" / "src" / "main" / "res" / "drawable-nodpi" / "pokeworld_winter_background.webp"
chunks = sorted(PARTS.glob("background_*.b64"))
if not chunks:
    raise SystemExit("Missing POKE WORLD background chunks")
encoded = "".join(p.read_text(encoding="ascii").strip().replace("=", "") for p in chunks)
encoded += "=" * (-len(encoded) % 4)
data = base64.b64decode(encoded, validate=True)
OUT.parent.mkdir(parents=True, exist_ok=True)
OUT.write_bytes(data)
print(f"Prepared {OUT} ({len(data)} bytes)")
