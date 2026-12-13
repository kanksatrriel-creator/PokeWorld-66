#!/usr/bin/env python3
"""Restore the original supplied Lucario winter artwork into POKE WORLD resources."""
from pathlib import Path
import base64
import hashlib

ROOT = Path(__file__).resolve().parents[1]
PARTS = ROOT / "scripts" / "pokeworld_asset_parts"
EXPECTED_SHA256 = "d2a61d75c0016333c78731ad2b6c775be02610ceffef556ec429bf675667d7d2"

chunks = sorted(PARTS.glob("lucario_background_*.b64"))
if not chunks:
    raise SystemExit("Missing supplied Lucario background chunks")

encoded = "".join(path.read_text(encoding="ascii").strip() for path in chunks)
data = base64.b64decode(encoded, validate=True)
actual_sha256 = hashlib.sha256(data).hexdigest()
if actual_sha256 != EXPECTED_SHA256:
    raise SystemExit(f"Lucario artwork checksum mismatch: {actual_sha256}")
if not data.startswith(b"RIFF") or data[8:12] != b"WEBP":
    raise SystemExit("Supplied Lucario artwork is not a valid WebP image")

resources = ROOT / "ZalithLauncher" / "src" / "main" / "res" / "drawable-nodpi"
resources.mkdir(parents=True, exist_ok=True)
outputs = (
    resources / "pokeworld_winter_background.webp",
    resources / "poke_world_icon.webp",
)
for output in outputs:
    output.write_bytes(data)
    print(f"Prepared {output} ({len(data)} bytes)")
