"""Section header strips (320x28 art) and the divider strip (320x12 art)."""
import numpy as np

import sprites as S
from lettering import SMALL, draw_text, layout
from px import BRANDING, Canvas, col, recolor, round_corners, save_gif, wave
from scene import aura, flame, halo, motes, stars

N = 16
W, H = 320, 28


def strip(w, h, r):
    cv = Canvas(w, h, "1")
    cv.bands(1 - np.abs(cv.xx - w / 2) / (w / 2) + 0.15 * (cv.yy / h), [(0, "1"), (.3, "1"), (.55, "2"), (1.2, "2")])
    for y in (0, h - 1):
        cv.rect(0, y, w - 1, y, "4")
    for x in (0, w - 1):
        cv.rect(x, 0, x, h - 1, "4")
    cut = round_corners(np.ones((h, w), np.uint8), r) == 0
    inner = ~cut & (np.roll(cut, 1, 0) | np.roll(cut, -1, 0) | np.roll(cut, 1, 1) | np.roll(cut, -1, 1))
    cv.px[inner] = col("4")
    return cv.px, cut


STRIP, CUT = strip(W, H, 4)


def icon(cv, kind, x, t, i):
    bob = round(.9 * wave(t, 1))
    if kind == "clue":
        cv.blit(S.ICON_CLUE, x - 2, 5 + bob)
    elif kind == "paw":
        lay = Canvas(W, H)
        lay.blit(S.ICON_PAW, x, 5 + bob)
        aura(cv, lay.px > 0)
        cv.blit(lay.px, 0, 0)
    elif kind == "spirit":
        lay = Canvas(W, H)
        g = recolor(S.SPIRIT, {"c": "h", "d": "i", "e": "j"})
        if i % 8 in (5, 6):  # grumble: the mouth snaps shut
            g[9:13, 5:12] = S.sprite("jjjjjjj\n0000000\njjjjjjj\niijjjii\n")
        lay.blit(g, x, 4 + bob)
        aura(cv, lay.px > 0, "h", "q")
        cv.blit(lay.px, 0, 0)
    elif kind == "feast":
        halo(cv, x + 7, 10, 11, "4", .9, over="12")
        cv.blit(S.ICON_FEAST, x, 5)
        cv.blit(S.ICON_STEAM[i * 4 // N], x + 11, 9)
    elif kind == "candle":
        halo(cv, x + 9, 9, 11 + (i % 5 == 1), "4", .9, over="12")
        cv.blit(S.HOLDER, x + 4, 21)
        cv.blit(S.CANDLE, x + 6, 13)
        cv.put(x + 9, 12, "0")
        flame(cv, x + 9, 11, t)


HEADERS = {
    "how_it_works": ("HOW IT WORKS", "clue"),
    "the_guests": ("THE GUESTS", "paw"),
    "hungry_spirits": ("HUNGRY SPIRITS", "spirit"),
    "feast_night": ("FEAST NIGHT", "feast"),
    "versions": ("VERSIONS", "candle"),
}


def garland(cv, a, b, t, flip):
    """Little vine between the strip edge and the words, with pulsing motes."""
    if b - a < 12:
        return
    y0 = 14
    for x in range(a, b + 1):
        k = (b - x) if flip else (x - a)
        y = y0 + round(1.4 * np.sin(k / 4.0))
        cv.put(x, y, "s")
        if k % 9 == 4:
            s = 1 if (k // 9) % 2 else -1
            cv.put(x, y + s, "l")
            cv.put(x + (-1 if flip else 1), y + s, "l")
            cv.put(x + (-1 if flip else 1), y + 2 * s, "v")
    run = round((b - a) * t)  # a spark runs along the vine towards the words
    if 1 < run < b - a - 1:
        x = b - run if flip else a + run
        y = y0 + round(1.4 * np.sin(run / 4.0))
        back = 1 if flip else -1
        cv.put(x, y, "f")
        cv.put(x + back, y0 + round(1.4 * np.sin((run - 1) / 4.0)), "d")
        cv.put(x + 2 * back, y0 + round(1.4 * np.sin((run - 2) / 4.0)), "c")
    end = b + 2 if not flip else a - 2
    lit = wave(t, 1, 0 if flip else .5) > 0
    cv.put(end, y0, "f" if lit else "d")
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        cv.put(end + dx, y0 + dy, "d" if lit else "b")


def header(key, i):
    text, kind = HEADERS[key]
    t = i / N
    cv = Canvas(W, H)
    cv.px[:] = STRIP
    _, tw = layout(SMALL, text, 2, 7)
    total = 18 + 8 + tw
    x = (W - total) // 2
    stars(cv, [(14, 7, 0, .1), (29, 21, 0, .6), (46, 6, 0, .35), (W - 14, 21, 0, .2), (W - 30, 6, 0, .75), (W - 47, 21, 0, .5)], t)
    garland(cv, 12, x - 12, t, False)
    garland(cv, x + total + 10, W - 13, t, True)
    icon(cv, kind, x, t, i)
    draw_text(cv, SMALL, text, x + 26, 6, depth=2, space=7, glint=x + 20 + (tw + 22) * t, halo=None)
    cv.px[CUT] = 0
    return cv.px


# --- divider -------------------------------------------------------------------------

DW, DH = 320, 12
DSTRIP, DCUT = strip(DW, DH, 3)
SPARK = [S.sprite(a) for a in (".g.\n.t.\nmnm\n", "...\n.g.\nmnm\n", ".g.\n.tg\nmnm\n", "g..\n.t.\nmnm\n")]
SEQ = [0, 1, 0, 2, 2, 0, 3, 1, 0, 0, 2, 1, 3, 3, 0, 1]


def divider(i):
    t = i / N
    cv = Canvas(DW, DH)
    cv.px[:] = DSTRIP
    for x in range(8, DW - 8):  # vine
        y = 7 + round(1.3 * np.sin((x - 160) * np.pi / 16))
        cv.put(x, y, "s")
        if (x - 160) % 16 in (4, 12):
            s = -1 if (x - 160) % 32 < 16 else 1
            cv.put(x, y + s, "l")
            cv.put(x + 1, y + s, "v")
    for k, x in enumerate(range(16, DW, 32)):
        cv.rect(x - 2, 3, x + 2, 9, "3" if SEQ[(i + 5 * k) % 16] else "2")
        cv.rect(x - 1, 6, x + 1, 9, "t")
        cv.rect(x - 1, 6, x - 1, 9, "n")
        cv.rect(x + 1, 7, x + 1, 9, "g")
        cv.rect(x - 2, 10, x + 2, 10, "y")
        cv.blit(SPARK[SEQ[(i + 5 * k) % 16]], x - 1, 2)
        cv.put(x, 5, "0")
    for k, x in enumerate(range(32, DW - 8, 32)):  # soul motes light up one after another
        g = wave(t, 1, -k / 5)
        y = 5 - round(1.2 * wave(t, 1, -k / 5 - .1))
        if g > -.2:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                cv.put(x + dx, y + dy, "c" if g > .5 else "b")
        cv.put(x, y, "f" if g > .5 else ("e" if g > -.2 else "c"))
    for a in (0, DH - 1):
        cv.rect(0, a, DW - 1, a, "4")
    cv.px[DCUT] = 0
    return cv.px


def main():
    for key in HEADERS:
        save_gif([header(key, i) for i in range(N)], f"{BRANDING}/header_{key}.gif", 3, 110)
    save_gif([divider(i) for i in range(N)], f"{BRANDING}/divider.gif", 4, 110)


if __name__ == "__main__":
    main()
