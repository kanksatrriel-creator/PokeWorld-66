#!/usr/bin/env python3
"""Prepare POKE WORLD background resources.

When user media is present in media/, the exact supplied artwork replaces both
the home-screen background and the adaptive launcher icon. Otherwise, preserve
the repository's existing background-generation path.
"""
from pathlib import Path
import shutil
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
MEDIA = ROOT / "media" / "pokeworld_winter_background.webp"
RES = ROOT / "ZalithLauncher" / "src" / "main" / "res" / "drawable-nodpi"

if MEDIA.is_file():
    data = MEDIA.read_bytes()
    if not data.startswith(b"RIFF") or data[8:12] != b"WEBP":
        raise SystemExit(f"Invalid WebP artwork: {MEDIA}")
    RES.mkdir(parents=True, exist_ok=True)
    for name in ("pokeworld_winter_background.webp", "poke_world_icon.webp"):
        target = RES / name
        shutil.copyfile(MEDIA, target)
        print(f"Installed supplied Lucario artwork: {target} ({target.stat().st_size} bytes)")
else:
    # Keep the existing built-in artwork preparation behaviour for clean checkouts.
    result = subprocess.run(
        [sys.executable, "-c",
         "from pathlib import Path; import base64; root=Path.cwd(); parts=root/'scripts'/'pokeworld_asset_parts'; out=root/'ZalithLauncher'/'src'/'main'/'res'/'drawable-nodpi'/'pokeworld_winter_background.webp'; chunks=sorted(parts.glob('background_*.b64')); "
         "assert chunks, 'Missing POKE WORLD background chunks'; data=base64.b64decode(''.join(p.read_text(encoding='ascii').strip().replace('=','') for p in chunks) + '=' * (-len(''.join(p.read_text(encoding='ascii').strip().replace('=','') for p in chunks)) % 4)); out.parent.mkdir(parents=True, exist_ok=True); out.write_bytes(data); print(f'Prepared {out} ({len(data)} bytes)')"],
        cwd=ROOT,
    )
    if result.returncode:
        raise SystemExit(result.returncode)
