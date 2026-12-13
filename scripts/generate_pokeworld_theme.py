#!/usr/bin/env python3
"""Use the supplied entrance MP3 when present; otherwise generate the fallback loop."""
from pathlib import Path
import shutil
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
SUPPLIED = ROOT / "media" / "pokeworld_theme.mp3"
RAW = ROOT / "ZalithLauncher" / "src" / "main" / "res" / "raw"

if SUPPLIED.is_file():
    data = SUPPLIED.read_bytes()
    if not (data.startswith(b"ID3") or (len(data) > 2 and data[0] == 0xFF and (data[1] & 0xE0) == 0xE0)):
        raise SystemExit(f"Invalid MP3 file: {SUPPLIED}")
    RAW.mkdir(parents=True, exist_ok=True)
    target = RAW / "pokeworld_theme.mp3"
    shutil.copyfile(SUPPLIED, target)
    old_wav = RAW / "pokeworld_theme.wav"
    if old_wav.exists():
        old_wav.unlink()
    print(f"Installed supplied entrance music: {target} ({target.stat().st_size} bytes)")
else:
    subprocess.run(
        [sys.executable, "-c",
         "import math, os, struct, wave; from pathlib import Path; RATE=22050; BPM=112; BEAT=60.0/BPM; BARS=8; DURATION=BARS*4*BEAT; TOTAL=int(RATE*DURATION); samples=[0.0]*TOTAL; "
         "def midi(n): return 440.0*(2.0**((n-69)/12.0))\n"
         "def add_note(note,start,length,volume,wave_kind='sine',decay=2.0):\n first=int(start*RATE); last=min(TOTAL,int((start+length)*RATE));\n if last<=first:return\n freq=midi(note); count=last-first; fade=max(1,int(min(0.012,length/4)*RATE)); phase=0.0\n for j in range(count):\n  t=j/RATE; phase+=2.0*math.pi*freq/RATE; v=(1.0 if math.sin(phase)>=0 else -1.0) if wave_kind=='square' else (2.0/math.pi*math.asin(math.sin(phase))) if wave_kind=='triangle' else math.sin(phase)+0.2*math.sin(2*phase); env=math.exp(-decay*t); env*=j/fade if j<fade else 1.0; env*=(count-j)/fade if j>=count-fade else 1.0; samples[first+j]+=volume*env*v\n"
         "chords=[(50,54,57),(45,49,52),(47,50,54),(43,47,50)]\n"
         "for bar in range(BARS):\n chord=chords[bar%4]; start=bar*4*BEAT\n for note in chord:add_note(note,start,4*BEAT,0.025,'sine',0.12)\n for step in range(8):add_note(chord[(step//2)%3]+12,start+step*0.5*BEAT,0.38*BEAT,0.045,'sine',3.2)\n for step in range(4):add_note(chord[0]-12,start+step*BEAT,0.28*BEAT,0.09,'triangle',5.0)\n"
         "hook=[74,78,81,86,83,81,78,74,76,78,81,83,81,78,76,74,78,81,86,88,86,83,81,78,76,78,81,83,78,76,74,73]\n"
         "for i,note in enumerate(hook):add_note(note,i*0.5*BEAT,0.42*BEAT,0.105,'square',2.3)\n"
         "out=ROOT/'ZalithLauncher'/'src'/'main'/'res'/'raw'/'pokeworld_theme.wav'; out.parent.mkdir(parents=True,exist_ok=True); peak=max(1.0,max(abs(x) for x in samples)/0.82)\n"
         "with wave.open(str(out),'wb') as wav:\n wav.setnchannels(1); wav.setsampwidth(2); wav.setframerate(RATE); fade=int(0.45*RATE); frames=bytearray()\n for i,v in enumerate(samples):\n  if i<fade:v*=i/fade\n  elif i>=TOTAL-fade:v*=(TOTAL-i)/fade\n  v=math.tanh((v/peak)*1.4); frames.extend(struct.pack('<h',int(max(-1.0,min(1.0,v))*32767)))\n wav.writeframes(frames)\nprint(f'Generated {out}: {DURATION:.1f}s')"],
        cwd=ROOT,
    ).check_returncode()
