"""Rebuild the six original cues using only Python's standard library."""
import math
import random
import struct
import wave
from pathlib import Path

RATE = 44100
OUT = Path(__file__).resolve().parents[1] / "src/main/resources/sounds"
OUT.mkdir(parents=True, exist_ok=True)
rng = random.Random(421)
mix = [0.0] * (RATE * 7)


def tone(start, note, duration, voice, gain=1.0, bend=0):
    phase = 0
    for i in range(int(RATE * duration)):
        t = i / RATE
        u = t / duration
        pitch = note + bend * u + 0.12 * math.sin(36 * t) * u
        if voice == "boing":
            pitch += 6 * math.sin(52 * t) * math.exp(-8 * t)
        if voice == "horn":
            pitch -= 1.4 * math.exp(-70 * t)
        phase += math.tau * 440 * 2 ** ((pitch - 69) / 12) / RATE
        p = phase
        if voice == "coin":
            v = (math.sin(p) + .43 * math.sin(2.73*p) + .18 * math.sin(4.21*p)) * math.exp(-7*u)
        elif voice == "pop":
            v = (math.sin(p) + .4 * rng.uniform(-1, 1)) * math.exp(-6*u)
        elif voice == "horn":
            v = math.tanh(1.7 * math.sin(p) + .66 * math.sin(2*p) + .45 * math.sin(3*p))
        elif voice == "duck":
            v = math.sin(p + (1.7 + math.sin(12*t)) * math.sin(2*p)) * (1-.5*u)
        else:
            v = math.sin(p + 1.1 * math.sin(p)) * math.exp(-2*u)
        env = min(1, t * 170, (duration - t) * 24)
        mix[round(start * RATE) + i] += gain * v * env


def save(name, seconds):
    size = int(RATE * seconds)
    for i in range(round(.105 * RATE), size):
        mix[i] += .14 * mix[i - round(.105 * RATE)]
    scale = 23000 / max(map(abs, mix))
    with wave.open(str(OUT / (name + ".wav")), "wb") as wav:
        wav.setparams((1, 2, RATE, 0, "NONE", "NONE"))
        wav.writeframes(b"".join(struct.pack("<h", round(v * scale)) for v in mix[:size]))
    mix[:] = [0.0] * len(mix)


# The till hiccups twice before paying out.
for i, n in enumerate([79, 86, 79, 86, 91]):
    t = [0, .085, .27, .355, .64][i]
    tone(t, 49, .09, "pop", .45, -15)
    tone(t, n, .82, "coin")
tone(.62, 59, .65, "boing", .48, 12)
save("normalchest", 1.85)

# A spring-loaded crown goes flying.
tone(0, 42, .53, "boing", 1, 31)
for i, n in enumerate([74, 78, 81, 90]):
    tone(.39 + i*.12, n, .47, "coin", .6)
tone(1.05, 76, .46, "duck", .68, 9)
save("ffa_mypurple", 2.0)

# Two horns argue over the odd coin, then agree.
for t, n in [(0, 60), (.19, 67), (.38, 64), (.54, 71), (.82, 62), (.98, 69)]:
    tone(t, n, .165, "horn", .66, 1 if n < 67 else -1)
for n in (60, 64, 72):
    tone(1.28, n, .53, "horn", .45)
tone(1.72, 91, .68, "coin", .8)
save("split_mypurple", 2.72)

# A disappointed duck deflates.
tone(0, 69, .19, "duck", .8, -3)
tone(.24, 65, .66, "duck", 1, -18)
tone(.98, 50, .25, "boing", .65, -12)
save("ffa_teammatepurple", 1.65)

# Royal entrance, tiny squeak, full brass finale.
for i, n in enumerate([45, 52, 57, 61, 64]):
    tone(i*.14, n, .16, "horn", .77)
    tone(i*.14, 42, .14, "pop", .65, -12)
tone(.97, 84, .21, "boing", .55, -5)
for t, chord, length in [(1.46, (50, 57, 66), .34), (1.86, (52, 59, 68), .21),
                         (2.15, (45, 57, 64, 73), 1.02)]:
    for n in chord:
        tone(t, n, length, "horn", .46)
    tone(t, 43, .28, "pop", 1, -16)
for i, n in enumerate([81, 85, 88, 93]):
    tone(2.58 + i*.125, n, .89, "coin", .59)
save("megarare", 4.22)

# Alternating snare strokes accelerate into a double accent and a short room tail.
for hit in range(24):
    u = hit / 23
    start = 1.16 * (1.36*u - .36*u*u)
    accent = hit == 23
    strength = (.28 + .54*u) * (1 if hit % 2 else .85)
    if accent:
        start += .065
        strength = 1.12
    pitch = (185 + 9*(hit % 2)) * rng.uniform(.98, 1.02)
    low = high = 0
    for i in range(round(.38*RATE)):
        t = i / RATE
        low += .12 * (rng.uniform(-1, 1) - low)
        high += .55 * (low - high)
        buzz = (low - high) * 7 * math.exp(-t * (19 if accent else 33))
        head = math.sin(math.tau*(pitch*t + .38*(1-math.exp(-135*t))))
        body = (.68*head + .29*math.sin(math.tau*1.61*pitch*t))*math.exp(-36*t)
        mix[round(start*RATE)+i] += strength * min(1, 900*t) * (body+buzz)
save("entrance", 1.72)

# Both Split slots start with the same celebration and can be replaced independently.
(OUT / "split_teammatepurple.wav").write_bytes((OUT / "split_mypurple.wav").read_bytes())
