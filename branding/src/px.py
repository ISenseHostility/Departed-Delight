"""Shared palette and pixel helpers for all Departed Delight art.

Everything is drawn on an indexed grid (numpy uint8, 0 = transparent) and only
ever enlarged by a whole number with nearest neighbour.
"""
import math
import os

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
BRANDING = os.path.dirname(HERE)
ROOT = os.path.dirname(BRANDING)
ASSETS = os.path.join(ROOT, "src/main/resources/assets/departeddelight")

# (sprite character, name, hex)
PALETTE = [
    # night: indigo to plum
    ("0", "ink", "0e0b1f"),
    ("1", "night", "171233"),
    ("2", "indigo", "221a49"),
    ("3", "plum", "33255f"),
    ("4", "dusk", "4b3579"),
    ("5", "mauve", "6c4f96"),
    ("6", "lilac", "9d80bd"),
    ("7", "mist", "cdb9e0"),
    # soul: teal to cyan glow
    ("a", "abyss", "10324a"),
    ("b", "deep", "175a6c"),
    ("c", "teal", "2b8f98"),
    ("d", "cyan", "57c6c3"),
    ("e", "pale", "9cebdc"),
    ("f", "glow", "dcfff0"),
    # candle: wood to cream
    ("u", "umber", "2f1620"),
    ("k", "bark", "572a2c"),
    ("w", "wood", "84452f"),
    ("y", "clay", "b8673a"),
    ("m", "amber", "ea9440"),
    ("g", "gold", "ffc65a"),
    ("t", "butter", "ffe594"),
    ("n", "cream", "fff7dc"),
    # accents
    ("x", "wine", "6b1f3d"),
    ("r", "berry", "b23049"),
    ("p", "rose", "ee7a7a"),
    ("q", "pine", "1f3b34"),
    ("s", "moss", "3f6b3e"),
    ("l", "leaf", "7d9f46"),
    ("v", "sprout", "bcd066"),
    # hungry spirits: the soul ramp gone sour
    ("h", "murk", "39705f"),
    ("i", "sickly", "66b089"),
    ("j", "wan", "b2e5a8"),
]
CHAR = {c: i + 1 for i, (c, _, _) in enumerate(PALETTE)}
CHAR["."] = CHAR[" "] = 0
NAME = {n: i + 1 for i, (_, n, _) in enumerate(PALETTE)}
RGB = [(0, 0, 0)] + [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for _, _, h in PALETTE]

BAYER = (np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) + 0.5) / 16
TAU = math.tau


def col(c):
    """Palette index from a sprite character, a colour name or an index."""
    if isinstance(c, str):
        return CHAR[c] if len(c) == 1 else NAME[c]
    return int(c)


def sprite(art, mirror=False, odd=False):
    """ASCII art to index grid. mirror=True appends the flipped right half."""
    rows = [r for r in art.strip("\n").split("\n")]
    w = max(len(r) for r in rows)
    g = np.array([[CHAR[c] for c in r.ljust(w, ".")] for r in rows], np.uint8)
    if mirror:
        right = g[:, ::-1]
        g = np.hstack([g, right[:, 1:] if odd else right])
    return g


def recolor(g, table):
    out = g.copy()
    for a, b in table.items():
        out[g == col(a)] = col(b)
    return out


def dilate(mask, diag=False):
    m = np.pad(mask, 1)
    o = m.copy()
    for dy, dx in [(0, 1), (0, -1), (1, 0), (-1, 0)] + ([(1, 1), (1, -1), (-1, 1), (-1, -1)] if diag else []):
        o |= np.roll(np.roll(m, dy, 0), dx, 1)
    return o


def outlined(g, c, diag=False):
    """Pad by one and add an outline of colour c around the shape."""
    p = np.pad(g, 1)
    o = dilate(g > 0, diag)
    p[(p == 0) & o] = col(c)
    return p


class Canvas:
    def __init__(self, w, h, fill=0):
        self.w, self.h = w, h
        self.px = np.full((h, w), col(fill), np.uint8)
        self.yy, self.xx = np.mgrid[0:h, 0:w]
        self.bayer = np.tile(BAYER, (h // 4 + 1, w // 4 + 1))[:h, :w]

    def put(self, x, y, c):
        x, y = int(x), int(y)
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[y, x] = col(c)

    def rect(self, x0, y0, x1, y1, c):
        """Inclusive corners."""
        self.px[max(0, y0):max(0, y1 + 1), max(0, x0):max(0, x1 + 1)] = col(c)

    def mask(self, m, c, density=1.0):
        """Fill a boolean mask; density may be an array (ordered dither)."""
        self.px[m & (self.bayer < density)] = col(c)

    def disc(self, cx, cy, rx, ry=None, c="n", density=1.0):
        ry = rx if ry is None else ry
        m = ((self.xx - cx) / rx) ** 2 + ((self.yy - cy) / ry) ** 2 <= 1
        self.mask(m, c, density)

    def poly_mask(self, pts):
        m = np.zeros((self.h, self.w), bool)
        x, y = self.xx, self.yy
        n = len(pts)
        for i in range(n):
            (x0, y0), (x1, y1) = pts[i], pts[(i + 1) % n]
            if y0 == y1:
                continue
            cross = (y0 > y) != (y1 > y)
            m ^= cross & (x < (x1 - x0) * (y - y0) / (y1 - y0) + x0)
        return m

    def blit(self, g, x, y, flip=False, opacity=None):
        """Draw a sprite. opacity: None, a number, or a per-row list (dithered)."""
        if flip:
            g = g[:, ::-1]
        x, y = int(x), int(y)
        h, w = g.shape
        x0, y0, x1, y1 = max(0, x), max(0, y), min(self.w, x + w), min(self.h, y + h)
        if x0 >= x1 or y0 >= y1:
            return
        s = g[y0 - y:y1 - y, x0 - x:x1 - x]
        m = s > 0
        if opacity is not None:
            o = np.broadcast_to(np.asarray(opacity, float).reshape(-1, 1), (h, 1))[y0 - y:y1 - y]
            m = m & (self.bayer[y0:y1, x0:x1] < o)
        t = self.px[y0:y1, x0:x1]
        t[m] = s[m]

    def bands(self, field, stops):
        """Ordered-dither bands. field: 2D values; stops: [(value, colour), ...]."""
        v = np.clip(field, stops[0][0], stops[-1][0])
        for (a, ca), (b, cb) in zip(stops, stops[1:]):
            m = (v >= a) & (v <= b)
            k = (v - a) / (b - a)
            self.px[m] = np.where(k > self.bayer, col(cb), col(ca))[m]


def round_corners(g, r=3):
    """Cut pixel-stepped corners out of a tile (r = 2, 3 or 4)."""
    cuts = {2: [2, 1], 3: [3, 1, 1], 4: [4, 2, 1, 1]}[r]
    g = g.copy()
    h = g.shape[0]
    for i, n in enumerate(cuts):
        for y in (i, h - 1 - i):
            g[y, :n] = 0
            g[y, -n:] = 0
    return g


# --- time helpers: t runs 0..1 over one loop -------------------------------

def wave(t, cycles=1, phase=0.0):
    return math.sin(TAU * (t * cycles + phase))


def ease(k):
    k = min(1, max(0, k))
    return k * k * (3 - 2 * k)


def bump(t, a, b, soft=0.25):
    """0 outside [a, b], eased plateau of 1 inside."""
    if not a <= t <= b:
        return 0.0
    k = (t - a) / (b - a)
    return ease(min(k, 1 - k) / soft)


# --- output ------------------------------------------------------------------

def scale(g, k):
    return np.repeat(np.repeat(g, k, 0), k, 1)


def to_rgba(g):
    lut = np.array([(0, 0, 0, 0)] + [c + (255,) for c in RGB[1:]], np.uint8)
    return Image.fromarray(lut[g])


def save_png(g, path, k=1):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    to_rgba(scale(g, k)).save(path, optimize=True)


def save_gif(frames, path, k, ms=100):
    """Lossless indexed GIF with one shared global palette, endless loop."""
    os.makedirs(os.path.dirname(path), exist_ok=True)
    flat = [v for c in RGB for v in c]
    flat += [0] * (64 * 3 - len(flat))
    ims = []
    for g in frames:
        im = Image.fromarray(scale(g, k))
        im.putpalette(flat)
        im.info["transparency"] = 0
        ims.append(im)
    moving_alpha = any(((a == 0) != (b == 0)).any() for a, b in zip(frames, frames[1:]))
    ims[0].save(path, save_all=True, append_images=ims[1:], loop=0, duration=ms,
                disposal=2 if moving_alpha else 1, transparency=0, optimize=False)
