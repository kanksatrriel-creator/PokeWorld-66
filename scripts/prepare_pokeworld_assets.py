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
    
