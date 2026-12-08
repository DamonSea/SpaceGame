#!/usr/bin/env python3
"""Composes Star Fire's soundtrack as chiptune .wav files.

Each song is written out below as chords and melody, then synthesized:
  - lead: pulse wave with vibrato and an echo
  - arp: fast chiptune arpeggio of the current chord
  - bass: triangle wave
  - drums: synthesized kick, snare, closed and open hi-hats

Usage:
  python3 tools/compose_music.py                 # writes every song to Sounds/music-<id>.wav
  python3 tools/compose_music.py --out DIR       # writes them somewhere else (for previews)
Needs numpy.
"""
import os
import sys
import wave
import numpy as np

RATE = 22050
HERE = os.path.dirname(os.path.abspath(__file__))
SOUNDS = os.path.join(os.path.dirname(HERE), "Sounds")

NOTE_INDEX = {"C": 0, "D": 2, "E": 4, "F": 5, "G": 7, "A": 9, "B": 11}


# ----------------------------------------------------------------------------
# Notation helpers
# ----------------------------------------------------------------------------

def midi(name):
    """'C#5' -> 73, 'Bb4' -> 70."""
    letter, rest = name[0], name[1:]
    n = NOTE_INDEX[letter]
    if rest[0] == "#":
        n += 1
        rest = rest[1:]
    elif rest[0] == "b":
        n -= 1
        rest = rest[1:]
    return 12 * (int(rest) + 1) + n


def chord_tones(chord):
    """'Am' -> root, minor third, fifth as MIDI notes around octave 3."""
    minor = chord.endswith("m")
    root_name = chord[:-1] if minor else chord
    root = midi(root_name + "3")
    return [root, root + (3 if minor else 4), root + 7]


def parse_bar(text):
    """16 steps per bar. A note starts a note, '-' holds it, '.' is silence.
    Returns a list of (step, length, midi)."""
    tokens = text.split()
    assert len(tokens) == 16, f"bar needs 16 steps, got {len(tokens)}: {text}"
    notes, current = [], None
    for i, tok in enumerate(tokens):
        if tok == "-":
            if current:
                current[1] += 1
        else:
            if current:
                notes.append(tuple(current))
            current = None if tok == "." else [i, 1, midi(tok)]
    if current:
        notes.append(tuple(current))
    return notes


def freq(m):
    return 440.0 * 2 ** ((m - 69) / 12)


# ----------------------------------------------------------------------------
# Instruments
# ----------------------------------------------------------------------------

def adsr(n, attack=0.005, decay=0.08, sustain=0.75, release=0.03):
    t = np.arange(n) / RATE
    env = np.ones(n) * sustain
    a, d = attack, attack + decay
    env[t < a] = t[t < a] / a
    mid = (t >= a) & (t < d)
    env[mid] = 1 - (1 - sustain) * (t[mid] - a) / decay
    r = int(RATE * release)
    if n > r:
        env[-r:] *= np.linspace(1, 0, r)
    return env


def pulse(m, seconds, duty=0.25, vibrato=True, vol=1.0):
    n = int(RATE * seconds)
    t = np.arange(n) / RATE
    f = freq(m) * np.ones(n)
    if vibrato:
        depth = np.clip((t - 0.12) / 0.1, 0, 1) * 0.012   # fades in after the attack
        f = f * (1 + depth * np.sin(2 * np.pi * 5.5 * t))
    dt = f / RATE
    phase = np.cumsum(dt) % 1.0
    # PolyBLEP: rounds off the pulse edges so high notes don't alias into harsh hiss
    wave_ = np.where(phase < duty, 1.0, -1.0)
    wave_ += polyblep(phase, dt)
    wave_ -= polyblep((phase - duty) % 1.0, dt)
    return wave_ * adsr(n) * vol


def polyblep(t, dt):
    out = np.zeros_like(t)
    a = t < dt
    x = t[a] / dt[a]
    out[a] = x + x - x * x - 1
    b = t > 1 - dt
    x = (t[b] - 1) / dt[b]
    out[b] = x * x + x + x + 1
    return out


def triangle(m, seconds, vol=1.0):
    n = int(RATE * seconds)
    phase = np.cumsum(np.full(n, freq(m))) / RATE
    return (2 * np.abs(2 * (phase % 1.0) - 1) - 1) * adsr(n, decay=0.05, sustain=0.85, release=0.02) * vol


RNG = np.random.default_rng(2026)


def noise(seconds):
    return RNG.uniform(-1, 1, int(RATE * seconds))


def kick():
    t = np.arange(int(RATE * 0.22)) / RATE
    f = 45 + 110 * np.exp(-t * 30)
    body = np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-t * 11)
    click = noise(0.22) * np.exp(-t * 300) * 0.3
    return body + click


def snare():
    t = np.arange(int(RATE * 0.2)) / RATE
    n = noise(0.2)
    bright = n - np.convolve(n, np.ones(4) / 4, mode="same")   # rough high-pass
    tone = np.sin(2 * np.pi * 185 * t) * np.exp(-t * 25)
    return (bright * 0.9 + n * 0.25) * np.exp(-t * 16) + tone * 0.5


def hat(open_=False):
    length = 0.18 if open_ else 0.05
    t = np.arange(int(RATE * length)) / RATE
    n = noise(length)
    hp = np.diff(n, prepend=0)   # crude high-pass: keeps the hiss
    hp = np.convolve(hp, [0.5, 0.5], mode="same")   # take the harshest edge off
    return hp * np.exp(-t * (14 if open_ else 70)) * 0.22


# ----------------------------------------------------------------------------
# Songs
# ----------------------------------------------------------------------------
# Each section: chords (one per bar), lead bars (16 steps each, or None for no lead),
# and the drum / bass / arp style for that section.

SONGS = {
    # Heroic and soaring, A minor. Plays first.
    "hyperdrive": dict(
        title="Hyperdrive", bpm=150,
        sections=[
            dict(name="intro", chords="Am Am F G", lead=None, drums="build", bass="eighths", arp=True),
            dict(name="verse", chords="Am F C G Am F G E", drums="beat", bass="eighths", arp=True, lead=[
                "A4 - - - C5 - E5 - D5 - C5 - B4 - C5 -",
                "A4 - - - - - - - . . F4 - A4 - C5 -",
                "E5 - - - D5 - C5 - G4 - - - C5 - E5 -",
                "D5 - - - - - - - B4 - - - G4 - - -",
                "A4 - - - C5 - E5 - A5 - G5 - E5 - C5 -",
                "F5 - - - E5 - C5 - A4 - - - C5 - F5 -",
                "E5 - D5 - - - B4 - G4 - B4 - D5 - - -",
                "E5 - - - - - - - G#4 - - - B4 - - -",
            ]),
            dict(name="chorus", chords="F G Am Am F G C E", drums="drive", bass="gallop", arp=True, double=True, lead=[
                "A5 - - - G5 - F5 - G5 - - - A5 - C6 -",
                "B5 - - - A5 - G5 - D5 - - - G5 - B5 -",
                "C6 - - - B5 - A5 - E5 - - - A5 - - -",
                "A5 - G5 - E5 - C5 - E5 - G5 - A5 - - -",
                "A5 - - - C6 - A5 - G5 - F5 - G5 - A5 -",
                "B5 - - - D6 - B5 - A5 - G5 - D5 - G5 -",
                "C6 - - - - - E6 - D6 - C6 - G5 - E5 -",
                "G#5 - - - - - B5 - E6 - - - - - - -",
            ]),
            dict(name="break", chords="F G Am Am", lead=None, drums="half", bass="eighths", arp=True),
            dict(name="chorus2", repeat="chorus"),
        ]),

    # Dark and driving, D minor, faster. Alternates with Hyperdrive.
    "neon-swarm": dict(
        title="Neon Swarm", bpm=165,
        sections=[
            dict(name="intro", chords="Dm Dm Bb A", lead=None, drums="build", bass="gallop", arp=True),
            dict(name="verse", chords="Dm Dm Bb A Dm C Bb A", drums="drive", bass="gallop", arp=True, lead=[
                "D5 - D5 . F5 - D5 . A5 - G5 - F5 - E5 -",
                "D5 - - - A4 - - - D5 - E5 - F5 - G5 -",
                "F5 - - - D5 - Bb4 - F5 - - - E5 - D5 -",
                "C#5 - - - E5 - - - A5 - - - G5 - E5 -",
                "D5 - D5 . F5 - D5 . A5 - G5 - F5 - A5 -",
                "G5 - - - E5 - C5 - G5 - A5 - G5 - E5 -",
                "F5 - - - D5 - F5 - Bb5 - A5 - G5 - F5 -",
                "E5 - - - C#5 - - - A4 - - - - - - -",
            ]),
            dict(name="chorus", chords="Bb C Dm Dm Bb C A A", drums="drive", bass="gallop", arp=True, double=True, lead=[
                "D6 - - - C6 - Bb5 - F5 - - - Bb5 - D6 -",
                "E6 - - - D6 - C6 - G5 - - - C6 - E6 -",
                "F6 - - - E6 - D6 - A5 - - - D6 - - -",
                "D6 - C6 - A5 - F5 - A5 - C6 - D6 - - -",
                "D6 - - - F6 - D6 - C6 - Bb5 - A5 - Bb5 -",
                "C6 - - - E6 - C6 - Bb5 - A5 - G5 - E5 -",
                "C#6 - - - - - E6 - - - A5 - - - C#6 -",
                "E6 - - - - - - - - - - - . . . .",
            ]),
            dict(name="break", chords="Bb C Dm A", lead=None, drums="half", bass="eighths", arp=True),
            dict(name="chorus2", repeat="chorus"),
        ]),

}


# ----------------------------------------------------------------------------
# Rendering
# ----------------------------------------------------------------------------

def drum_hits(style, bar_in_section, bars_in_section):
    """Returns a list of (step, instrument) for one bar."""
    last = bar_in_section == bars_in_section - 1
    hits = []
    if style == "build":
        hits += [(0, "kick"), (8, "kick")]
        if bar_in_section >= bars_in_section // 2:
            hits += [(s, "hat") for s in range(2, 16, 4)]
        if last:
            hits += [(s, "snare") for s in (12, 13, 14, 15)]
    elif style == "beat":
        hits += [(0, "kick"), (8, "kick"), (10, "kick"), (4, "snare"), (12, "snare")]
        hits += [(s, "hat") for s in range(0, 16, 2)]
    elif style == "drive":
        hits += [(s, "kick") for s in (0, 4, 8, 12)] + [(4, "snare"), (12, "snare")]
        hits += [(s, "hat") for s in range(0, 16, 2)] + [(s, "open") for s in (2, 6, 10, 14)]
        if last:
            hits += [(13, "snare"), (14, "snare"), (15, "snare")]
    elif style == "bounce":
        hits += [(0, "kick"), (6, "kick"), (8, "kick"), (4, "snare"), (12, "snare")]
        hits += [(s, "hat") for s in range(0, 16, 2)] + [(14, "open")]
    elif style == "half":
        hits += [(0, "kick"), (8, "snare")]
        if last:
            hits += [(s, "snare") for s in range(8, 16)]
    return hits


def bass_notes(style, chord):
    """(step, length, midi) for one bar of bass."""
    root = chord_tones(chord)[0] - 12    # octave 2
    fifth = root + 7
    if style == "eighths":
        return [(s, 2, root + (12 if (s // 2) % 2 else 0)) for s in range(0, 16, 2)]
    if style == "gallop":   # driving 16ths: long-short-short
        out = []
        for beat in range(4):
            s = beat * 4
            out += [(s, 2, root), (s + 2, 1, root + 12), (s + 3, 1, root)]
        return out
    if style == "bounce":
        return [(0, 3, root), (3, 1, root), (4, 2, fifth), (6, 2, root + 12),
                (8, 3, root), (11, 1, root), (12, 2, fifth), (14, 2, root + 12)]
    return []


def render(song):
    step = 60 / song["bpm"] / 4        # one 16th note, in seconds
    sections = []
    by_name = {}
    for sec in song["sections"]:
        if "repeat" in sec:
            sec = by_name[sec["repeat"]]
        by_name[sec["name"]] = sec
        sections.append(sec)
    total_bars = sum(len(s["chords"].split()) for s in sections)
    total = int(RATE * step * 16 * total_bars)

    lead = np.zeros(total + RATE * 2)
    lead_low = np.zeros_like(lead)
    arp = np.zeros_like(lead)
    bass = np.zeros_like(lead)
    drums = np.zeros_like(lead)

    def put(track, sound, start_sec):
        i = int(start_sec * RATE)
        track[i:i + len(sound)] += sound[:len(track) - i]

    drum_sounds = {"kick": kick(), "snare": snare(), "hat": hat(), "open": hat(open_=True)}

    bar = 0
    for sec in sections:
        chords = sec["chords"].split()
        for b, chord in enumerate(chords):
            t0 = bar * 16 * step
            tones = chord_tones(chord)
            # arpeggio: 32nd notes cycling up the chord, an octave or two up
            if sec.get("arp"):
                cycle = [tones[0] + 24, tones[1] + 24, tones[2] + 24, tones[0] + 36]
                for k in range(32):
                    put(arp, pulse(cycle[k % 4], step / 2 * 0.9, duty=0.125, vibrato=False), t0 + k * step / 2)
            for s, length, m in bass_notes(sec["bass"], chord):
                put(bass, triangle(m, length * step * 0.92), t0 + s * step)
            for s, inst in drum_hits(sec["drums"], b, len(chords)):
                put(drums, drum_sounds[inst], t0 + s * step)
            if sec.get("lead"):
                for s, length, m in parse_bar(sec["lead"][b]):
                    dur = length * step * 0.95
                    put(lead, pulse(m, dur, duty=0.25), t0 + s * step)
                    if sec.get("double"):   # chorus: a softer octave-down copy for weight
                        put(lead_low, pulse(m - 12, dur, duty=0.5), t0 + s * step)
            bar += 1

    # Echo on the lead: copies 3 sixteenths and 6 sixteenths later
    d = int(RATE * step * 3)
    wet = lead.copy()
    wet[d:] += lead[:-d] * 0.35
    wet[2 * d:] += lead[:-2 * d] * 0.15

    mix = wet * 0.22 + lead_low * 0.07 + arp * 0.045 + bass * 0.26 + drums * 0.34
    mix = mix[:total]
    # Fold the echo tail past the end back to the start, so the loop is seamless
    tail = (wet[total:total + 2 * d] * 0.20)
    mix[:len(tail)] += tail
    mix = np.tanh(mix * 0.9)                 # light saturation to round off peaks
    return mix * (0.89 / np.max(np.abs(mix)))  # leave a little headroom


def write(path, samples):
    data = (np.clip(samples, -1, 1) * 32767).astype("<i2").tobytes()
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(data)
    print(f"wrote {path} ({len(samples) / RATE:.0f}s)")


if __name__ == "__main__":
    out = SOUNDS
    if "--out" in sys.argv:
        out = sys.argv[sys.argv.index("--out") + 1]
        os.makedirs(out, exist_ok=True)
    for song_id, song in SONGS.items():
        write(os.path.join(out, f"music-{song_id}.wav"), render(song))
