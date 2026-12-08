#!/usr/bin/env python3
"""Generates Star Fire's sound effects as .wav files.

Writes Sounds/powerup.wav and Sounds/dash.wav. (The music is made by compose_music.py.)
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
