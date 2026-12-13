#!/usr/bin/env python3
"""Generate an original playful retro-fantasy loop for POKE WORLD."""
import math, os, struct, wave

RATE = 22050
BPM = 112
BEAT = 60.0 / BPM
BARS = 8
DURATION = BARS * 4 * BEAT
TOTAL = int(RATE * DURATION)
samples = [0.0] * TOTAL

def midi(n):
    return 440.0 * (2.0 ** ((n - 69) / 12.0))

def add_note(note, start, length, volume, wave_kind="sine", decay=2.0):
    first = int(start * RATE)
    last = min(TOTAL, int((start + length) * RATE))
    if last <= first:
        return
    freq = midi(note)
    count = last - first
    fade = max(1, int(min(0.012, length / 4) * RATE))
    phase = 0.0
    for j in range(count):
        t = j / RATE
        phase += 2.0 * math.pi * freq / RATE
        if wave_kind == "square":
            v = 1.0 if math.sin(phase) >= 0 else -1.0
        elif wave_kind == "triangle":
            v = 2.0 / math.pi * math.asin(math.sin(phase))
        elif wave_kind == "bell":
            v = math.sin(phase) + 0.28 * math.sin(2.01 * phase) + 0.12 * math.sin(3.9 * phase)
        else:
            v = math.sin(phase) + 0.2 * math.sin(2 * phase)
        env = math.exp(-decay * t)
        if j < fade:
            env *= j / fade
        if j >= count - fade:
            env *= (count - j) / fade
        samples[first + j] += volume * env * v

chords = [(50,54,57), (45,49,52), (47,50,54), (43,47,50)]
for bar in range(BARS):
    chord = chords[bar % 4]
    start = bar * 4 * BEAT
    for note in chord:
        add_note(note, start, 4 * BEAT, 0.025, "sine", 0.12)
    for step in range(8):
        add_note(chord[(step // 2) % 3] + 12, start + step * 0.5 * BEAT,
                 0.38 * BEAT, 0.045, "bell", 3.2)
    for step in range(4):
        add_note(chord[0] - 12, start + step * BEAT, 0.28 * BEAT,
                 0.09, "triangle", 5.0)

# Original bright adventure hook: playful, bouncy, and loop-friendly.
hook = [74,78,81,86,83,81,78,74, 76,78,81,83,81,78,76,74,
        78,81,86,88,86,83,81,78, 76,78,81,83,78,76,74,73]
for i, note in enumerate(hook):
    start = i * 0.5 * BEAT
    add_note(note, start, 0.42 * BEAT, 0.105, "square", 2.3)
    if i % 4 == 0:
        add_note(note - 12, start, 0.4 * BEAT, 0.035, "triangle", 2.8)

# Tiny sparkle accents on alternate bars.
for bar in range(2, BARS, 2):
    start = bar * 4 * BEAT
    for offset, note in enumerate((90, 93, 97, 93)):
        add_note(note, start + offset * BEAT, 0.22 * BEAT, 0.025, "bell", 5.0)

peak = max(1.0, max(abs(x) for x in samples) / 0.82)
out = "ZalithLauncher/src/main/res/raw/pokeworld_theme.wav"
os.makedirs(os.path.dirname(out), exist_ok=True)
with wave.open(out, "wb") as wav:
    wav.setnchannels(1)
    wav.setsampwidth(2)
    wav.setframerate(RATE)
    frames = bytearray()
    fade = int(0.45 * RATE)
    for i, value in enumerate(samples):
        if i < fade:
            value *= i / fade
        elif i >= TOTAL - fade:
            value *= (TOTAL - i) / fade
        value = math.tanh((value / peak) * 1.4)
        frames.extend(struct.pack("<h", int(max(-1.0, min(1.0, value)) * 32767)))
    wav.writeframes(frames)
print(f"Generated {out}: {DURATION:.1f}s")
