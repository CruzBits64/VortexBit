#!/usr/bin/env python3
"""Generate the launcher UI sound pack as small mono PCM WAVs."""
import math
import random
import struct
import wave
from pathlib import Path

RATE = 22050
OUTPUT = Path(__file__).resolve().parents[1] / 'app_mojo/src/main/res/raw'
# Name, length, partials (start Hz, end Hz, relative gain, delay), transient noise.
PACK = [
    ('bubble_pop', .115, [(360, 810, 1, 0), (745, 1430, .22, .006)], .19),
    ('soft_bubble', .14, [(265, 510, 1, 0), (535, 920, .16, .008)], .035),
    ('double_bubble', .19, [(360, 760, .82, 0), (520, 1190, .91, .056)], .09),
    ('water_drop', .16, [(890, 320, 1, 0), (1670, 695, .23, .008)], .02),
    ('ice_tick', .105, [(2130, 1850, 1, 0), (3380, 2630, .38, .003)], .075),
    ('glass_chime', .24, [(920, 920, 1, 0), (1390, 1390, .46, .003), (2070, 2070, .28, .008)], .02),
    ('wood_tap', .10, [(430, 300, 1, 0), (1190, 710, .25, .003)], .52),
    ('pixel_blip', .09, [(690, 690, 1, 0), (2070, 2070, .28, 0), (3450, 3450, .11, 0)], .0),
    ('orbit', .18, [(335, 1240, .9, 0), (485, 1590, .55, .021)], .0),
    ('arcade', .17, [(440, 440, .85, 0), (660, 660, .88, .046), (880, 880, .55, .082)], .0),
    ('soft_click', .065, [(790, 480, .68, 0)], .9),
    ('sparkle', .24, [(982, 982, .78, 0), (1470, 1470, .65, .043), (1975, 1975, .54, .084)], .07),
]


def generate(name, seconds, partials, noise):
    rng = random.Random(name)
    length = int(RATE * seconds)
    samples = []
    for i in range(length):
        t = i / RATE
        value = rng.uniform(-1, 1) * noise * math.exp(-t / .007)
        for start, end, gain, delay in partials:
            dt = t - delay
            if dt < 0:
                continue
            span = seconds - delay
            phase = (start * dt + (end - start) * dt * dt / (2 * span)) * math.tau
            value += gain * math.sin(phase) * min(1, dt / .002) * math.exp(-dt * 7 / span)
        samples.append(value * min(1, t / .001, (seconds - t) / .015))
    scale = 18000 / max(map(abs, samples))
    with wave.open(str(OUTPUT / f'ui_{name}.wav'), 'wb') as file:
        file.setparams((1, 2, RATE, 0, 'NONE', 'not compressed'))
        file.writeframes(struct.pack(f'<{length}h', *(round(sample * scale) for sample in samples)))


if __name__ == '__main__':
    OUTPUT.mkdir(parents=True, exist_ok=True)
    for effect in PACK:
        generate(*effect)
