#!/usr/bin/env python3
"""Install the user-supplied POKE WORLD entrance music as an Android raw resource."""
from pathlib import Path
import base64
import hashlib

ROOT = Path(__file__).resolve().parents[1]
PARTS = ROOT / "scripts" / "pokeworld_asset_parts"
EXPECTED_SHA256 = "7c0796b6747e80526bfea7d41b15d72222bb0e545dddc3b4a428b210eee5881e"

chunks = sorted(PARTS.glob("pokeworld_music_*.b64"))
if not chunks:
    raise SystemExit("Missing POKE WORLD entrance music chunks")

encoded = "".join(path.read_text(encoding="ascii").strip() for path in chunks)
data = base64.b64decode(encoded, validate=True)
actual_sha256 = hashlib.sha256(data).hexdigest()
if actual_sha256 != EXPECTED_SHA256:
    raise SystemExit(f"POKE WORLD music checksum mismatch: {actual_sha256}")
if not data.startswith(b"ID3") and not (len(data) > 2 and data[0] == 0xFF and (data[1] & 0xE0) == 0xE0):
    raise SystemExit("POKE WORLD entrance music is not a valid MP3 stream")

output = ROOT / "ZalithLauncher" / "src" / "main" / "res" / "raw" / "pokeworld_theme.mp3"
output.parent.mkdir(parents=True, exist_ok=True)
output.write_bytes(data)
legacy_wav = output.with_suffix(".wav")
if legacy_wav.exists():
    legacy_wav.unlink()
print(f"Prepared {output} ({len(data)} bytes)")
