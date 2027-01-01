"""Six 40x40 ghost portrait tiles."""
import numpy as np

import sprites as S
from portraits import portrait
from px import BRANDING, TAU, Canvas, col, round_corners, save_gif, wave
from scene import aura, brush, motes, soul_fade

N = 16
SIZE = 40
MOTES = [(5, 32, 16, .0), (35, 27, 14, .45), (8, 14, 8, .7), (33, 10, 7, .2)]
# x, y of the portrait inside the tile, blink frames
PLACE = {"wolf": (7, 5, (4, 5)), "cat": (8, 7, (10, 11)), "horse": (6, 6, (6, 7)),
         "farmer": (5, 6, (3, 4)), "librarian": (5, 6, (12, 13)), "you": (5, 6, (8, 9))}


def tile():
    cv = Canvas(SIZE, SIZE, "1")
    d = np.hypot(cv.xx - 19.5, cv.yy - 18)
    cv.bands(-d, [(-27, "1"), (-20, "2"), (-16, "2"), (-12, "3"), (0, "3")])
    for a, b, c in ((0, SIZE - 1, "4"),):
        cv.px[a, :] = cv.px[b, :] = cv.px[:, a] = cv.px[:, b] = col(c)
    for x, y in ((1, 1), (1, 38), (38, 1), (38, 38), (2, 1), (1, 2), (37, 1), (38, 2), (1, 37), (2, 38), (38, 37), (37, 38)):
        cv.put(x, y, "4")
    return cv.px


TILE = tile()
CUT = round_corners(np.ones((SIZE, SIZE), np.uint8), 3) == 0


def torso(lay, top, half, t, cx=20):
    """Animal chest that fades into wisps."""
    pts = [(cx - half + 4, top), (cx + half - 4, top), (cx + half, top + 8), (cx + half + 1, 46), (cx - half - 1, 46), (cx - half, top + 8)]
    m = lay.poly_mask(pts)
    lay.px[m] = col("c")
    lay.px[lay.poly_mask([(x + (2 if x < cx else -2), y) for x, y in pts])] = col("d")


def frame(name, i):
    t = i / N
    cv = Canvas(SIZE, SIZE)
    cv.px[:] = TILE
    motes(cv, MOTES, t)
    x, y, blinks = PLACE[name]
    bob = round(1.1 * wave(t, 1))
    lay = Canvas(SIZE, SIZE)
    sway = wave(t, 2)
    if name == "wolf":
        lay.px[:] = brush(lay, [(27, 36), (32, 33), (34 + sway, 27), (33 + 2 * sway, 21)], [2, 3.4, 3, .3], hi="f")
        torso(lay, 23 + bob, 10, t)
    if name == "cat":
        s1 = wave(t, 1)
        lay.px[:] = brush(lay, [(28, 37), (33, 34), (34 + s1, 27), (32 + 2 * s1, 20), (35 + 2.5 * s1, 16)], [2, 2, 1.8, 1.6, 1])
        torso(lay, 23 + bob, 9, t)
    g = portrait(name, 1 if i == blinks[0] - 1 or i == blinks[1] + 1 else (2 if i in blinks else 0))
    if name == "wolf":
        lay.blit(S.COLLAR, 10, 24 + bob)
        if i in (9, 10):
            g[:5, 16:] = np.roll(g[:5, 16:], 1, 1)
    if name == "cat":  # ribbon and bell
        for xx in range(12, 28):
            lay.put(xx, 25 + bob + (1 if 14 < xx < 25 else 0), "x")
            lay.put(xx, 24 + bob + (1 if 14 < xx < 25 else 0), "r")
        lay.blit(S.sprite(".ggm.\ngtggm\ngggmy\n.0mk.\n"), 18, 26 + bob + round(.6 * sway) * 0)
    if name == "horse" and i in (11, 12):
        g[:4, 18:] = np.roll(g[:4, 18:], 1, 1)
    if name not in ("wolf", "cat"):  # let the shoulders run on into the wisps
        g = np.vstack([g, np.repeat(g[-1:], 9, 0)])
    lay.blit(g, x, y + bob)
    if name == "farmer":  # a straw to chew on
        for k, c in enumerate("gggtg"):
            lay.put(24 + k, 27 + bob - (k + (1 if i % 8 < 4 else 0)) // 3, c)
    k = (lay.yy - 31 + 1.8 * np.sin(lay.xx * .75 + 1) * np.sin(lay.xx * .31 + TAU * t)) / 9.0
    lay.px[:] = soul_fade(lay, lay.px, k)
    if name == "librarian":
        lay.blit(S.OPEN_BOOK, 11, 29 + round(1.1 * wave(t, 1, -.1)))
    aura(cv, lay.px > 0, "b", "a")
    cv.blit(lay.px, 0, 0)
    for a in (0, SIZE - 1):  # frame stays on top
        cv.px[a, :] = cv.px[:, a] = col("4")
    for xx, yy in ((1, 1), (1, 38), (38, 1), (38, 38), (2, 1), (1, 2), (37, 1), (38, 2), (1, 37), (2, 38), (38, 37), (37, 38)):
        cv.put(xx, yy, "4")
    cv.px[CUT] = 0
    return cv.px


def main():
    out = {}
    for name in PLACE:
        out[name] = [frame(name, i) for i in range(N)]
        save_gif(out[name], f"{BRANDING}/guest_{name}.gif", 4, 120)
    return out


if __name__ == "__main__":
    main()
