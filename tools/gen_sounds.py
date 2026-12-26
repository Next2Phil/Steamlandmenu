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


def voice(seed, pitch, tract=1.0, speed=1.0, breath=0.05, syllables=5, fall=0.8):
    """Gemurmelte Stimme ohne Worte: ein paar Silben mit wechselnden Vokalen und Satzmelodie."""
    r = np.random.default_rng(seed)
    vowels = ((730, 1090, 2440), (530, 1840, 2480), (270, 2290, 3010), (570, 840, 2410), (300, 870, 2240), (610, 1700, 2500))
    out, last = [], None
    for i in range(syllables):
        v = vowels[r.integers(len(vowels))]
        v = vowels[(vowels.index(v) + 1) % len(vowels)] if v is last else v
        last = v
        dur = r.uniform(0.09, 0.17) / speed * (1.5 if i == syllables - 1 else 1)
        t = np.arange(int(SR * dur)) / SR
        melody = 1 + 0.12 * np.sin(i * 1.7 + seed) + (fall - 1) * i / max(1, syllables - 1)
        f0 = pitch * melody * (1 + 0.05 * np.sin(np.pi * t / dur) + 0.012 * np.sin(2 * np.pi * 5.5 * t))
        phase = 2 * np.pi * np.cumsum(f0) / SR
        sig = np.zeros_like(t)
        for h in range(1, 42):
            f = pitch * melody * h
            if f > 7000:
                break
            amp = sum(a / (1 + ((f - c * tract) / (b * tract)) ** 2) for c, b, a in zip(v, (90, 120, 190), (1.0, 0.55, 0.25)))
            sig += amp / h ** 0.35 * np.sin(phase * h)
        hiss = np.convolve(r.normal(0, 1, t.size), np.ones(3) / 3, "same")
        sig = sig / np.abs(sig).max() + breath * hiss
        env = np.minimum(1, t / 0.018) * np.minimum(1, (dur - t) / 0.045)
        # manche Silben beginnen mit einem weichen Mitlaut
        if r.random() < 0.6:
            n = int(SR * 0.02)
            out.append(0.12 * r.normal(0, 1, n) * np.linspace(0, 1, n))
        out.append(sig * env)
        out.append(np.zeros(int(SR * r.uniform(0.008, 0.03) / speed)))
    sig = np.concatenate(out + [np.zeros(int(SR * 0.05))])
    return np.convolve(sig, np.ones(3) / 3, "same")


VOICES = {"ada": dict(pitch=196, tract=1.08), "bruno": dict(pitch=98, tract=0.9, speed=0.9, breath=0.08), "lotte": dict(pitch=262, tract=1.16, speed=1.25, fall=1.1),
          "kalle": dict(pitch=128, tract=0.96, speed=1.1), "nora": dict(pitch=228, tract=1.12, speed=1.05), "gustav": dict(pitch=112, tract=0.94, speed=0.75, breath=0.16, fall=0.72),
          "kraehe": dict(pitch=174, tract=1.05, speed=0.85, breath=0.5, fall=0.85)}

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


for number, (who, how) in enumerate(VOICES.items()):
    for take in range(3):
        SOUNDS[f"voice_{who}_{take + 1}"] = (0.5, voice(number * 10 + take, syllables=4 + take, **how))


def main(folder):
    for name, (peak, sig) in SOUNDS.items():
        pcm = (sig / np.abs(sig).max() * peak * 32767).astype("<i2").tobytes()
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(SR), "-ac", "1", "-i", "-", "-map_metadata", "-1",
                        "-c:a", "libvorbis", "-q:a", "4", f"{folder}/{name}.ogg"], input=pcm, check=True)


if __name__ == "__main__":
    main(sys.argv[1])
