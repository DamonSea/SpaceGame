#!/usr/bin/env python3
"""Generates Star Fire's background music and power-up sound as .wav files.

Writes Sounds/music.wav (a looping chiptune, ~26 s), Sounds/powerup.wav and Sounds/dash.wav.
Re-run it after changing the notes below. Needs numpy.
"""
import os
import wave
import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
SOUNDS = os.path.join(os.path.dirname(HERE), "Sounds")
RATE = 22050
BPM = 150
EIGHTH = 60 / BPM / 2  # seconds per eighth note


def freq(note):
    """MIDI note number -> Hz (69 = A4)."""
    return 440.0 * 2 ** ((note - 69) / 12)


def square(f, dur, duty=0.5, vol=0.25):
    t = np.arange(int(RATE * dur)) / RATE
    wave_ = np.where((t * f) % 1.0 < duty, 1.0, -1.0) * vol
    return envelope(wave_)


def triangle(f, dur, vol=0.35):
    t = np.arange(int(RATE * dur)) / RATE
    wave_ = (2 * np.abs(2 * ((t * f) % 1.0) - 1) - 1) * vol
    return envelope(wave_, release=0.3)


def noise(dur, vol=0.12, decay=40):
    n = int(RATE * dur)
    t = np.arange(n) / RATE
    return np.random.default_rng(len(t)).uniform(-1, 1, n) * vol * np.exp(-t * decay)


def kick(dur, vol=0.5):
    t = np.arange(int(RATE * dur)) / RATE
    f = 120 * np.exp(-t * 25) + 40
    return np.sin(2 * np.pi * np.cumsum(f) / RATE) * vol * np.exp(-t * 12)


def envelope(x, attack=0.005, release=0.15):
    n = len(x)
    a = max(1, int(RATE * attack))
    r = max(1, int(n * release))
    env = np.ones(n)
    env[:a] = np.linspace(0, 1, a)
    env[-r:] = np.linspace(1, 0, r)
    return x * env


def place(track, sound, start_sec):
    i = int(start_sec * RATE)
    end = min(len(track), i + len(sound))
    track[i:end] += sound[:end - i]


# A minor: Am - F - C - G, twice through (16 bars of 4/4)
CHORDS = [57, 53, 48, 55]                 # roots: A3, F3, C3, G3
ARP = {57: [69, 72, 76], 53: [65, 69, 72], 48: [64, 67, 72], 55: [67, 71, 74]}

# Lead melody, 8 eighth notes per bar (None = rest). First half, then a higher answer.
MELODY_A = [
    [76, None, 74, 72, 74, None, 72, 69],
    [72, None, 69, 65, 69, None, 72, 74],
    [76, None, 79, 76, 74, 72, None, 72],
    [74, None, 71, 67, 71, 74, 79, None],
]
MELODY_B = [
    [81, None, 79, 76, 79, 81, 84, None],
    [84, 81, None, 77, 81, None, 77, 76],
    [79, None, 76, 72, 76, 79, 84, 83],
    [83, None, 79, 74, 71, 74, 79, None],
]

bars = 16
total = bars * 8 * EIGHTH
song = np.zeros(int(RATE * total) + RATE)

for bar in range(bars):
    root = CHORDS[bar % 4]
    bar_start = bar * 8 * EIGHTH
    section = MELODY_A if (bar // 4) % 2 == 0 else MELODY_B
    melody = section[bar % 4]
    for step in range(8):
        t = bar_start + step * EIGHTH
        # bass: root and octave, bouncing on eighth notes
        bass_note = root - 12 + (12 if step % 2 else 0)
        place(song, triangle(freq(bass_note), EIGHTH * 0.95), t)
        # quiet arpeggio underneath for shimmer
        arp = ARP[root][step % 3]
        place(song, square(freq(arp + 12), EIGHTH * 0.5, duty=0.125, vol=0.05), t)
        # lead
        note = melody[step]
        if note is not None:
            place(song, square(freq(note), EIGHTH * 0.9, duty=0.25, vol=0.13), t)
        # drums: kick on beats 1 and 3, hats on offbeats, snare-ish noise on 2 and 4
        if step in (0, 4):
            place(song, kick(0.18), t)
        if step % 2 == 1:
            place(song, noise(0.05, vol=0.06, decay=80), t)
        if step in (2, 6) and bar >= 4:
            place(song, noise(0.12, vol=0.14, decay=25), t)

song = song[:int(RATE * total)]  # trim so the loop point is exactly on the beat


def write(path, samples):
    peak = np.max(np.abs(samples))
    if peak > 0.95:
        samples = samples * (0.95 / peak)
    data = (samples * 32767).astype("<i2").tobytes()
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(data)
    print(f"wrote {path} ({len(samples) / RATE:.1f}s)")


write(os.path.join(SOUNDS, "music.wav"), song)

# Power-up pickup: quick rising arpeggio
pu = np.zeros(int(RATE * 0.35))
for i, n in enumerate([72, 76, 79, 84, 88]):
    place(pu, square(freq(n), 0.07, duty=0.25, vol=0.3), i * 0.05)
write(os.path.join(SOUNDS, "powerup.wav"), pu)

# Dash: a quick airy whoosh (filtered noise sweeping up then down) with a soft rising zip
dur = 0.32
n = int(RATE * dur)
t = np.arange(n) / RATE
raw = np.random.default_rng(7).uniform(-1, 1, n)
whoosh = np.zeros(n)
y = 0.0
for i in range(n):
    # one-pole low-pass whose cutoff opens up quickly then closes again
    k = 0.04 + 0.5 * np.sin(np.pi * min(1.0, i / n * 1.4)) ** 2
    y += k * (raw[i] - y)
    whoosh[i] = y
env = np.minimum(1, t / 0.02) * np.exp(-t * 9)
zip_ = np.sin(2 * np.pi * np.cumsum(300 + 900 * t / dur) / RATE) * 0.12 * np.exp(-t * 14)
write(os.path.join(SOUNDS, "dash.wav"), whoosh * env * 1.6 + zip_)
