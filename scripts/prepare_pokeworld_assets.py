#!/usr/bin/env python3
"""Use the provided Lucario artwork when present; otherwise retain the original background pipeline."""
from pathlib import Path
import shutil

ROOT = Path(__file__).resolve().parents[1]
SUPPLIED = ROOT / "media" / "pokeworld_winter_background.webp"
RES = ROOT / "ZalithLauncher" / "src" / "main" / "res" / "drawable-nodpi"

if SUPPLIED.is_file():
    data = SUPPLIED.read_bytes()
    if not data.startswith(b"RIFF") or data[8:12] != b"WEBP":
        raise SystemExit(f"Invalid WebP artwork: {SUPPLIED}")
    RES.mkdir(parents=True, exist_ok=True)
    for name in ("pokeworld_winter_background.webp", "poke_world_icon.webp"):
        target = RES / name
        shutil.copyfile(SUPPLIED, target)
        print(f"Installed {target} ({target.stat().st_size} bytes)")
else:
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
    


# Reassemble the supplied POKE WORLD home-screen reference from text-safe chunks.
import base64
import hashlib

REFERENCE = ROOT / "media" / "pokeworld_home_reference.webp"
REFERENCE_PARTS = ROOT / "scripts" / "pokeworld_reference_fixed_parts"
if REFERENCE.is_file():
    reference_data = REFERENCE.read_bytes()
else:
    reference_chunks = sorted(REFERENCE_PARTS.glob("reference_*.b64"))
    if not reference_chunks:
        raise SystemExit("Missing POKE WORLD home-screen reference image")
    encoded = "".join(p.read_text(encoding="ascii").strip() for p in reference_chunks)
    # The reference is split into fixed-size text chunks; the final joined
    # base64 stream may omit its terminal padding. Restore it before decoding.
    encoded += "=" * (-len(encoded) % 4)
    reference_data = base64.b64decode(encoded, validate=True)

if not reference_data.startswith(b"RIFF") or reference_data[8:12] != b"WEBP":
    raise SystemExit("Invalid WebP POKE WORLD home-screen reference")
declared_size = int.from_bytes(reference_data[4:8], "little") + 8
if declared_size != len(reference_data):
    raise SystemExit(
        f"Truncated POKE WORLD reference: RIFF declares {declared_size} bytes, got {len(reference_data)}"
    )
reference_sha256 = hashlib.sha256(reference_data).hexdigest()
if reference_sha256 != "f6a1e67d15eb0274d2263968b0366ca8f867fb49cfbe2906973478c221c4401f":
    raise SystemExit(f"Unexpected POKE WORLD reference SHA-256: {reference_sha256}")
RES.mkdir(parents=True, exist_ok=True)
RAW_RES = ROOT / "ZalithLauncher" / "src" / "main" / "res" / "raw"
RAW_RES.mkdir(parents=True, exist_ok=True)
target = RAW_RES / "pokeworld_reference_screen.webp"
target.write_bytes(reference_data)
print(f"Installed {target} ({target.stat().st_size} bytes)")
