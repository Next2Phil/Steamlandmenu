"""Erzeugt die eigenen Klänge des Menüs (Messing-Glöckchen, Münzen, Zahnrad-Klick) als Ogg-Dateien.

Aufruf: python3 tools/gen_sounds.py src/main/resources/assets/citybuildmenu/sounds"""
import subprocess
import sys

import numpy as np

SR = 44100
rng = np.random.default_rng(7)


def bell(freq, dur, decay=6.0, bright=1.0):
    """Glöckchen: leicht unharmonische Obertöne, die hohen klingen schneller ab."""
    t = np.arange(int(SR * dur)) / SR
    out = np.zeros_like(t)
    for ratio, amp, d in ((1, 1.0, 1.0), (2.0, 0.45, 1.4), (2.76, 0.30 * bright, 2.0), (5.4, 0.16 * bright, 3.4), (8.9, 0.07 * bright, 5.0)):
        out += amp * np.sin(2 * np.pi * freq * ratio * t) * np.exp(-t * decay * d)
    return out * np.minimum(1, t / 0.002)


def click(dur=0.03, decay=160.0, tone=2600):
    """Kurzes mechanisches Klicken."""
    t = np.arange(int(SR * dur)) / SR
    noise = np.convolve(rng.normal(0, 1, t.size), np.ones(4) / 4, "same")
    return (0.6 * noise + 0.5 * np.sin(2 * np.pi * tone * t)) * np.exp(-t * decay)


def mix(length, *parts):
    out = np.zeros(int(SR * length))
    for start, vol, sig in parts:
        i = int(SR * start)
        n = min(sig.size, out.size - i)
        out[i:i + n] += vol * sig[:n]
    # weicher Ausklang, damit nichts knackt
    n = int(SR * 0.04)
    out[-n:] *= np.linspace(1, 0, n)
    return out


SOUNDS = {
    # zwei Münzen, die aneinanderschlagen
    "money": (0.45, mix(0.5, (0, 0.5, click(0.02, 220, 5200)), (0, 0.55, bell(2093, 0.4, 14, 1.3)), (0.075, 0.6, bell(2794, 0.42, 12, 1.3)))),
    # vier Töne nach oben
    "level": (0.6, mix(1.3, (0, 0.5, bell(523.25, 0.9)), (0.10, 0.5, bell(659.25, 0.9)), (0.20, 0.5, bell(783.99, 0.9)), (0.32, 0.8, bell(1046.5, 0.98, 4.5)))),
    # Zahnrad rastet ein, dann ein heller Akkord
    "quest": (0.6, mix(1.5, (0, 0.6, click(0.03, 130, 1500)), (0.06, 0.4, click(0.03, 130, 1900)), (0.14, 0.55, bell(587.33, 1.3, 4)),
                       (0.17, 0.5, bell(880, 1.3, 4)), (0.20, 0.55, bell(1174.7, 1.3, 4)))),
    # Rohrpost: kurzer Luftstoß und zwei weiche Töne
    "post": (0.5, mix(0.8, (0, 0.5, bell(783.99, 0.5, 9, 0.5)), (0.13, 0.6, bell(1046.5, 0.65, 7, 0.5)))),
    # Bahnhofsgong
    "arrive": (0.5, mix(1.3, (0, 0.6, bell(698.46, 0.9, 5, 0.6)), (0.24, 0.7, bell(523.25, 1.05, 4.5, 0.6)))),
}


def main(folder):
    for name, (peak, sig) in SOUNDS.items():
        pcm = (sig / np.abs(sig).max() * peak * 32767).astype("<i2").tobytes()
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(SR), "-ac", "1", "-i", "-", "-map_metadata", "-1",
                        "-c:a", "libvorbis", "-q:a", "4", f"{folder}/{name}.ogg"], input=pcm, check=True)


if __name__ == "__main__":
    main(sys.argv[1])
