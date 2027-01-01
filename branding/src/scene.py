"""Animated building blocks shared by the logo and the banner."""
import math

import numpy as np

import sprites as S
from px import Canvas, NAME, TAU, bump, col, dilate, ease, wave


def flame(cv, cx, base, t, phase=0):
    """Candle flame, centred on cx with its foot on row base."""
    n = len(S.FLICKER)
    f = S.FLICKER[int(t * n + phase) % n]
    cv.blit(S.FLAMES[f], cx - 3, base - 7)
    return f


def halo(cv, cx, cy, r, c, density=0.5, over=None):
    """Two-step dithered light around a flame, only replacing colours in over."""
    d = np.hypot(cv.xx - cx, (cv.yy - cy))
    k = np.where(d < r * 0.6, density, np.where(d < r, density * 0.5, 0))
    m = (k > cv.bayer)
    if over is not None:
        m &= np.isin(cv.px, [col(o) for o in over])
    cv.px[m] = col(c)


def steam(cv, pts, t, phase=0.0, amp=1.6, puffs=2, fill=0.55, colors=("n", "n", "7", "7", "6", "5")):
    """Steam ribbon along a path; seamless because puffs move whole cycles."""
    steps = 90
    for i in range(steps):
        k = i / steps
        s = (k * puffs - t + phase) % 1.0
        if s > fill:
            continue
        x, y = spline(pts, k)
        x += amp * (0.4 + k) * math.sin(TAU * (k * 2.3 - t + phase))
        c = colors[min(len(colors) - 1, int(k * len(colors)))]
        cv.put(round(x), round(y), c)
        u = s / fill
        if 0.1 < u < 0.85 and k < 0.85:  # puffs are thin at both ends
            cv.put(round(x) + 1, round(y), c)
        if 0.25 < u < 0.6 and k < 0.6:
            cv.put(round(x) + 2, round(y), colors[min(len(colors) - 1, int(k * len(colors)) + 1)])


def motes(cv, seeds, t, colors=("b", "c", "e")):
    """Soul motes drifting up in small loops. seeds: (x, y, drift, phase)."""
    for x, y, drift, ph in seeds:
        u = (t + ph) % 1.0
        glow = math.sin(math.pi * u)
        px = x + 2.2 * wave(u, 1, ph)
        py = y - drift * u
        if glow < 0.2:
            continue
        cx, cy = round(px), round(py)
        if glow > 0.72:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                cv.put(cx + dx, cy + dy, colors[0])
        cv.put(cx, cy, colors[2] if glow > 0.55 else colors[1])


def stars(cv, seeds, t):
    """seeds: (x, y, size, phase)."""
    for x, y, size, ph in seeds:
        b = 0.5 + 0.5 * wave(t, 1, ph)
        cv.put(x, y, "n" if b > 0.6 else ("7" if b > 0.2 else "5"))
        if size and b > 0.75:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                cv.put(x + dx, y + dy, "5")


def spline(pts, k):
    """Point on a Catmull-Rom curve through pts, k in 0..1."""
    u = k * (len(pts) - 1)
    j = min(int(u), len(pts) - 2)
    f = u - j
    a, b = pts[max(j - 1, 0)], pts[j]
    c, d = pts[j + 1], pts[min(j + 2, len(pts) - 1)]
    return tuple(0.5 * (2 * q + (r - p) * f + (2 * p - 5 * q + 4 * r - s) * f * f
                        + (3 * q - p - 3 * r + s) * f ** 3) for p, q, r, s in zip(a, b, c, d))


def brush(cv, pts, radii, shades="ced", hi=None, fade=None):
    """Tapered fur stroke: (outline, base, shade), lit from the upper left.

    fade: k after which the stroke steps down to darker soul tones (ghost wisps).
    """
    best = np.full((cv.h, cv.w), 9e9)
    side = np.zeros((cv.h, cv.w))
    along = np.zeros((cv.h, cv.w))
    n = 48
    for i in range(n + 1):
        k = i / n
        x, y = spline(pts, k)
        rad = max(0.1, np.interp(k, np.linspace(0, 1, len(radii)), radii))
        v = np.hypot(cv.xx - x, cv.yy - y) / rad
        m = v < best
        best[m] = v[m]
        side[m] = (((cv.xx - x) * 0.6 + (cv.yy - y) * 0.8) / rad)[m]
        along[m] = k
    body = best <= 1
    out = np.zeros_like(cv.px)
    out[body] = col(shades[1])
    out[body & (side > 0.35)] = col(shades[2])
    if hi:
        out[body & (side < -0.45)] = col(hi)
    rim = dilate(body)[1:-1, 1:-1] & ~body
    out[rim] = col(shades[0])
    if fade is not None:
        out = soul_fade(cv, out, (along - fade) / (1 - fade))
    return out


DARKER = {col(a): col(b) for a, b in (("f", "e"), ("e", "d"), ("d", "c"), ("c", "b"), ("b", "a"))}
FADING = {**DARKER, col("n"): col("f"), col("t"): col("e")}  # cloth joins the soul ramp as it fades


def soul_fade(cv, g, k, steps=4):
    """Step soul colours darker as k goes 0..1, then dissolve with dither."""
    out = g.copy()
    for s in range(1, steps + 1):
        m = (k * (steps + 1) > s - 0.5 + cv.bayer) & (out > 0)
        src = out.copy()
        for a, b in FADING.items():
            out[m & (src == a)] = b
    out[(k > 0.55 + 0.45 * cv.bayer)] = 0
    return out


def aura(cv, mask, c="b", c2="a"):
    """Checkered two-pixel glow hugging a silhouette."""
    d1 = dilate(mask)[1:-1, 1:-1]
    d2 = dilate(d1, True)[1:-1, 1:-1]
    odd = (cv.xx + cv.yy) % 2 == 0
    cv.px[d2 & ~d1 & odd] = col(c2)
    cv.px[d1 & ~mask & odd] = col(c)


def wolf_face(eyes="open", warm=False):
    """Big wolf head with chosen eyes. Highlights stay top-left on both eyes."""
    cv = Canvas(36, 31)
    cv.blit(S.WOLF_HEAD, 0, 0)
    e = {"open": S.EYE_OPEN, "half": S.EYE_HALF, "shut": S.EYE_SHUT}[eyes]
    cv.blit(e, 6, 15)
    cv.blit(e, 25, 15)
    if warm:  # candle light catching the left rim
        g = cv.px
        for y in range(13, 29):
            xs = np.flatnonzero(g[y])
            x = xs[0]
            g[y, x] = col("m")
            g[y, x + 1] = col("t")
    return cv.px
