"""banner.gif and banner.png: the memorial table at night, 320x110 art."""
import numpy as np

import sprites as S
from lettering import BIG, draw_text, draw_tiny, glyph, tiny_width
from portraits import portrait
from px import BRANDING, Canvas, bump, col, ease, recolor, save_gif, save_png, wave
from scene import DARKER, aura, brush, flame, halo, motes, soul_fade, stars, steam, wolf_face

N = 24
W, H = 320, 110
CX = 245          # middle of the table
TOP = 74          # back edge of the table top

STARS = [(8, 7, 0, .1), (24, 4, 1, .5), (47, 9, 0, .8), (70, 5, 0, .3), (93, 8, 0, .65), (118, 4, 1, .05),
         (141, 9, 0, .4), (160, 5, 0, .9), (176, 14, 0, .2), (187, 30, 0, .75), (199, 7, 1, .6), (214, 19, 0, .0),
         (229, 6, 0, .45), (252, 12, 0, .85), (268, 5, 0, .25), (171, 44, 0, .55), (5, 42, 0, .7), (6, 70, 0, .15),
         (316, 44, 0, .35), (277, 30, 0, .5), (208, 46, 0, .95), (15, 60, 1, .9)]
MOTES = [(183, 60, 20, .0), (206, 40, 16, .35), (275, 36, 14, .7), (318, 66, 20, .2), (172, 96, 16, .55),
         (60, 98, 14, .15), (118, 100, 16, .6), (14, 94, 18, .85), (230, 30, 14, .5), (300, 50, 12, .9)]


def noise(x, seed=0):
    """Small repeatable hash in 0..1 for grass and wood detail."""
    v = np.sin(np.asarray(x, float) * 12.9898 + seed * 78.233) * 43758.5453
    return v - np.floor(v)


def backdrop():
    cv = Canvas(W, H, "1")
    # sky: dark at the top, plum towards the horizon and around the table
    glow = np.hypot((cv.xx - CX) / 1.25, cv.yy - 62)
    sky = np.maximum(cv.yy / 92.0, 1.05 - glow / 62.0)
    cv.bands(sky, [(0, "1"), (.34, "1"), (.44, "2"), (.66, "2"), (.78, "3"), (1.0, "3")])
    # moon with a banded halo
    mx, my = 297, 20
    d = np.hypot(cv.xx - mx, cv.yy - my)
    for r, c, dens in ((27, "3", .5), (22, "4", .5), (18, "4", 1), (15, "5", .5)):
        cv.mask(d < r, c, dens)
    cv.mask(d < 12.5, "t")
    cv.mask(np.hypot(cv.xx - mx + 2, cv.yy - my + 2) < 10.5, "n")
    for x, y, r in ((301, 15, 2.3), (293, 24, 2.8), (303, 24, 1.6), (292, 15, 1.3)):
        cv.mask(np.hypot(cv.xx - x, cv.yy - y) < r, "t")
        cv.mask((np.hypot(cv.xx - x, cv.yy - y) < r) & (np.hypot(cv.xx - x - 1, cv.yy - y - 1) >= r), "g")
    # far hills
    x = np.arange(W)
    hill = (74 - 7 * np.sin(x / 31.0 + 0.6) - 4 * np.sin(x / 13.0 + 2)).astype(int)
    cv.px[(cv.yy >= hill[None, :]) & (cv.yy < H)] = col("2")
    cv.px[(cv.yy == hill[None, :])] = col("4")
    near = (84 + 2 * np.sin(x / 23.0) + 1.5 * np.sin(x / 9.0)).astype(int)
    cv.px[(cv.yy >= near[None, :])] = col("q")
    # fence
    for fy in (78, 84):
        cv.rect(0, fy, W - 1, fy + 1, "k")
        cv.rect(0, fy, W - 1, fy, "w")
    for fx in range(4, W, 17):
        cv.rect(fx, 74, fx + 3, 92, "k")
        cv.rect(fx, 74, fx, 91, "w")
        cv.rect(fx + 1, 73, fx + 2, 73, "w")
    # grass
    ground = 90 + (1.5 * np.sin(x / 11.0) + 1.5 * np.sin(x / 5.3 + 1)).astype(int)
    cv.px[cv.yy >= ground[None, :]] = col("q")
    for gx in range(W):
        n = noise(gx, 1)
        if n > .45:
            cv.rect(gx, ground[gx] - int(n * 4), gx, ground[gx], "q")
        if n > .7:
            cv.put(gx, ground[gx] - int(n * 4) + 1, "s")
    light = np.hypot((cv.xx - CX) / 1.9, (cv.yy - 92) * 1.6)
    grass = (cv.px == col("q")) & (cv.yy > 90)
    cv.mask(grass & (light < 40), "s", np.clip(1.2 - light / 40, 0, .75))
    for i in range(150):
        gx, gy = int(noise(i, 2) * W), 93 + int(noise(i, 3) * 16)
        cv.rect(gx, gy - 1, gx, gy, "l" if light[min(gy, H - 1), gx] < 32 else "s")
        cv.put(gx + 1, gy, "s")
    cv.rect(0, H - 2, W - 1, H - 1, "q")
    return cv.px


BACK = backdrop()


def props(cv, t):
    """Garden rows and pumpkins in the foreground."""
    cv.rect(0, 103, 163, 105, "u")
    cv.rect(0, 103, 163, 103, "k")
    for k, x in enumerate(range(3, 158, 13)):
        sway = round(.8 * wave(t, 1, k * .13))
        cv.blit(S.CROP[:4], x + sway, 96)
        cv.blit(S.CROP[4:], x, 100)
    cv.blit(S.PUMPKIN, 168, 95)
    cv.blit(S.PUMPKIN, 306, 97)


def table(cv):
    x0, x1 = CX - 50, CX + 50
    # shade on the grass
    cv.mask(((cv.xx - CX) / 60.0) ** 2 + ((cv.yy - 105) / 4.0) ** 2 <= 1, "q")
    for lx in (x0 + 4, x1 - 10):
        cv.rect(lx, TOP + 12, lx + 6, TOP + 30, "w")
        cv.rect(lx, TOP + 12, lx + 1, TOP + 30, "y")
        cv.rect(lx + 5, TOP + 12, lx + 6, TOP + 30, "k")
        cv.rect(lx, TOP + 13, lx + 6, TOP + 14, "u")
        cv.rect(lx - 1, TOP + 30, lx + 7, TOP + 30, "u")
    for i in range(8):  # top, seen slightly from above
        cv.rect(x0 + 3 - i // 2, TOP + i, x1 - 3 + i // 2, TOP + i, "y")
    cv.rect(x0 + 3, TOP, x1 - 3, TOP, "w")
    for k in range(8):
        a = x0 + 4 + k * 12
        cv.rect(a, TOP + 2 + 3 * (k % 2), a + 6, TOP + 2 + 3 * (k % 2), "w")
    cv.rect(x0, TOP + 8, x1, TOP + 8, "m")
    cv.rect(x0, TOP + 9, x1, TOP + 11, "w")
    cv.rect(x0, TOP + 12, x1, TOP + 12, "u")
    for k in range(6):
        a = x0 + 6 + k * 16
        cv.rect(a, TOP + 10, a + 7, TOP + 10, "k")
    # runner over the front edge
    a, b = CX - 24, CX + 24
    for y in range(TOP + 1, TOP + 21):
        cv.rect(a, y, b, y, "n")
        cv.rect(a, y, a, y, "t")
        cv.rect(b - 1, y, b, y, "7")
    cv.rect(a, TOP + 9, b, TOP + 9, "t")
    cv.rect(a + 1, TOP + 11, b - 1, TOP + 11, "c")
    cv.rect(a + 1, TOP + 19, b - 1, TOP + 19, "c")
    for k in range(a + 3, b - 3, 6):  # embroidered tulips, gap for the keepsake
        if CX - 9 < k < CX + 8:
            continue
        for dx, dy, c in ((0, 13, "r"), (2, 13, "r"), (0, 14, "r"), (1, 14, "p"), (2, 14, "r"), (1, 15, "c"),
                          (0, 16, "d"), (1, 16, "c"), (2, 16, "d"), (1, 17, "c")):
            cv.put(k + dx, TOP + dy, c)
    for k in range(a, b + 1, 2):  # fringe
        cv.rect(k, TOP + 21, k, TOP + 22, "n" if k % 4 else "t")


def candle(cv, x, tall, t, phase):
    cv.blit(S.HOLDER[1:], x - 5, TOP + 1)
    y = TOP - tall
    cv.blit(S.CANDLE[:tall + 2], x - 3, y)
    cv.put(x, y - 1, "0")
    flame(cv, x, y - 2, t, phase)


CANDLES = [(CX - 43, 10, 0), (CX - 34, 6, 5), (CX + 34, 6, 9), (CX + 43, 10, 3)]


def ghostly(g, steps=1):
    """Push a portrait into the background by darkening its soul tones."""
    out = g.copy()
    for _ in range(steps):
        src = out.copy()
        for a, b in DARKER.items():
            out[src == a] = b
    return out


def guests(cv, t):
    """Cat and farmer, dimmer and behind the table."""
    lay = Canvas(W, H)
    by = round(1.2 * wave(t, 1, .3))
    sw = wave(t, 1)
    lay.px[:] = brush(lay, [(176, 86), (167, 80), (167 + sw, 70), (172 + 3 * sw, 62)], [3, 2.6, 2.2, 1.6], shades="bcb")
    lay.blit(brush(lay, [(186, 76), (186, 84), (184, 94)], [7, 9, 6], shades="bcb", fade=.35), 0, by)
    cat = ghostly(portrait("cat", 2 if 12 <= t * N < 14 else 0))
    lay.blit(cat, 172, 58 + by)
    fy = round(1.2 * wave(t, 1, .75))
    man = recolor(ghostly(portrait("farmer", 2 if 5 <= t * N < 7 else 0)), {"t": "g", "g": "y", "r": "x", "y": "w"})
    k = (np.arange(man.shape[0]) - 20) / 14.0
    sub = Canvas(man.shape[1], man.shape[0])
    man = soul_fade(sub, man, np.repeat(k[:, None], man.shape[1], 1))
    lay.blit(man, 291, 48 + fy)
    aura(cv, lay.px > 0, "a", "a")
    cv.blit(lay.px, 0, 0)


def presence(i):
    """Wolf opacity over the loop: here, dissolves, returns."""
    return {17: .8, 18: .5, 19: .22, 20: 0, 21: .25, 22: .55, 23: .82}.get(i, 1)


def side_steam(cv, t):
    """Curls that slip past either side of the wolf's head."""
    steam(cv, [(CX - 9, 66), (CX - 13, 60), (CX - 20, 52), (CX - 21, 42), (CX - 19, 34), (CX - 24, 24)], t, .1, amp=1.7, puffs=1.4, fill=.6)
    steam(cv, [(CX + 9, 66), (CX + 13, 60), (CX + 20, 52), (CX + 19, 42), (CX + 24, 26)], t, .6, amp=1.7, puffs=1.4, fill=.6)


def wolf(cv, i, t):
    p = presence(i)
    if p == 0:
        side_steam(cv, t)
        return
    eat = 3 <= i <= 12
    dip = 5 if eat else (3 if i in (2, 13) else 0)
    chew = (i % 2) if eat else 0
    bob = round(1.2 * wave(t, 1, .1)) - (round((1 - p) * 5) if i > 16 else 0)
    lay = Canvas(W, H)
    w = wave(t, 4)
    lay.px[:] = brush(lay, [(CX + 10, 80), (CX + 21, 76), (CX + 27 + w, 66), (CX + 26 + 3 * w, 56), (CX + 30 + 6 * w, 47)],
                      [3, 5, 4.8, 2.8, .3], hi="f", fade=.5)
    # trailing lower body, seen under the table
    for dx, ph in ((-1, 0), (1, .5)):
        s = 2 * wave(t, 1, ph)
        b = brush(lay, [(CX + dx * 20, 84), (CX + dx * 31, 89), (CX + dx * 35 + s, 96), (CX + dx * 42 + s, 101)],
                  [7, 5, 3, .5], shades="bcb", fade=.15)
        lay.blit(b, 0, 0)
    body = lay.poly_mask([(CX - 11, 62), (CX + 12, 62), (CX + 18, 71), (CX + 20, 80), (CX - 20, 80), (CX - 17, 71)])
    lay.px[body] = col("c")
    lay.px[lay.poly_mask([(CX - 8, 62), (CX + 9, 62), (CX + 12, 72), (CX + 10, 80), (CX - 9, 80), (CX - 11, 72)])] = col("d")
    lay.blit(S.COLLAR, CX - 10, 63 + bob + dip)
    eyes = "shut" if eat or i in (13, 14) else ("half" if i == 2 else "open")
    face = wolf_face(eyes)
    if 14 <= i <= 16:  # happy lick
        face[25:28, 17:20] = np.array([[col("p")] * 3, [col("p")] * 3, [0, col("r"), 0]], np.uint8) | 0
        face[27, 17] = face[27, 19] = col("f")
    if i in (8, 9, 15):
        face[:6, 24:] = np.roll(face[:6, 24:], 1, 1)
    lay.blit(face, CX - 18, 33 + bob + dip + chew)
    if p == 1:
        aura(cv, lay.px > 0)
    side_steam(cv, t)
    cv.blit(lay.px, 0, 0, opacity=p)


def title(cv, t):
    g = -20 + 260 * ease(min(1, t / .6))
    # a little ghost slips out from behind the T
    gx, gy = 152 + wave(t, 1, .2), 49 + 1.6 * wave(t, 1)
    lay = Canvas(W, H)
    lay.px[:] = brush(lay, [(138, 66), (145, 69), (152, 67), (gx + 6, gy + 9)], [.6, 1.6, 2.6, 3.8], shades="ced")
    lay.blit(S.TITLE_GHOST, round(gx), round(gy))
    if 9 <= t * N < 11:
        for ex in (5, 9):
            lay.put(round(gx) + ex, round(gy) + 5, "e")
    aura(cv, lay.px > 0, "b", "a")
    cv.blit(lay.px, 0, 0)
    draw_text(cv, BIG, "DEPARTED", 8, 15, glint=g)
    at = draw_text(cv, BIG, "DELIGHT", 21, 50, glint=g - 22)
    # the I is a candle
    _, x, y = at[3]
    m = glyph(BIG, "I")
    h, w = m.shape
    for yy in range(h):
        for xx in range(w):
            if not m[yy, xx]:
                continue
            c = "n" if xx < 4 else ("t" if xx < 7 else "g")
            if yy >= h - 3:
                c = ("g", "m", "y")[yy - h + 3]
            elif xx == 8 or (xx == 1 and yy > 10):
                c = "m" if xx == 8 else "t"
            cv.put(x + xx, y + yy, c)
    for xx, yy in ((2, 7), (2, 8), (2, 9), (6, 5), (6, 6), (7, 9), (7, 10), (7, 11)):  # wax drips
        cv.put(x + xx, y + yy, "t" if xx == 2 else "g")
    cv.rect(x + 4, y + 1, x + 5, y + 2, "0")
    flame(cv, x + 5, y + 1, t, 7)
    s = "A FARMER'S DELIGHT ADDON"
    draw_tiny(cv, s, 8 + (153 - tiny_width(s)) // 2, 84, "e")


def frame(i, n=N):
    t = i / n
    cv = Canvas(W, H)
    cv.px[:] = BACK
    stars(cv, STARS, t)
    for x, tall, ph in CANDLES:
        halo(cv, x, TOP - tall - 5, 15 + (int(t * N + ph) % 5 == 1), "4", .7, over="123")
        halo(cv, x, TOP - tall - 5, 8, "5", .5, over="1234")
    motes(cv, MOTES, t)
    guests(cv, t)
    wolf(cv, i, t)
    table(cv)
    if presence(i) < .6:  # the table waits: steam rises from the middle
        steam(cv, [(CX, 64), (CX - 2, 54), (CX + 2, 44), (CX, 34)], t, .35, amp=2, puffs=1.6, fill=.5)
    if presence(i) > .5:
        for px_ in (CX - 23, CX + 14):
            cv.blit(S.WOLF_PAW, px_, TOP - 4)
    cv.blit(S.BOWL, CX - 14, TOP - 10)
    cv.blit(S.KEEPSAKE_COLLAR, CX - 6, TOP + 8)
    cv.blit(S.SPOON, CX + 21, TOP + 4)
    for x, tall, ph in CANDLES:
        candle(cv, x, tall, t, ph)
    props(cv, t)
    title(cv, t)
    return cv.px


def main():
    frames = [frame(i) for i in range(N)]
    save_gif(frames, f"{BRANDING}/banner.gif", 4, 110)
    save_png(frames[14], f"{BRANDING}/banner.png", 4)
    return frames


if __name__ == "__main__":
    main()
