"""logo.gif, logo.png and the in-game icon.png (one 64x64 master)."""
import numpy as np

import sprites as S
from px import ASSETS, BRANDING, Canvas, bump, col, save_gif, save_png, wave
from scene import aura, brush, flame, halo, motes, soul_fade, stars, steam, wolf_face

N = 20
STILL = 4  # frame used for logo.png and icon.png
STARS = [(6, 5, 1, 0.0), (17, 3, 0, 0.3), (27, 6, 0, 0.7), (4, 19, 0, 0.5), (42, 3, 0, 0.1), (60, 27, 0, 0.8), (37, 1, 0, 0.55)]
MOTES = [(6, 30, 14, 0.1), (58, 46, 16, 0.55), (14, 14, 9, 0.75), (47, 10, 8, 0.35)]


def backdrop():
    cv = Canvas(64, 64, "1")
    d = np.hypot((cv.xx - 33) * 1.0, (cv.yy - 30) * 1.05)
    cv.bands(-d, [(-44, "1"), (-36, "2"), (-29, "2"), (-25, "3"), (-20, "3"), (-16, "4"), (0, "4")])
    return cv.px


BACK = backdrop()


def table(cv):
    cv.rect(0, 53, 63, 63, "w")
    cv.rect(0, 53, 63, 53, "m")
    cv.rect(0, 54, 63, 54, "y")
    cv.rect(0, 59, 63, 59, "k")
    cv.rect(0, 60, 63, 60, "y")
    for x, y in ((3, 56), (10, 57), (50, 56), (57, 57), (22, 62), (44, 62), (5, 62), (59, 63)):
        cv.rect(x, y, x + 5, y, "k")
    # cloth runner
    for y in range(53, 64):
        cv.rect(17, y, 50, y, "n" if y < 62 else "t")
    cv.rect(17, 53, 50, 53, "n")
    cv.rect(17, 54, 17, 63, "t")
    cv.rect(50, 54, 50, 63, "7")
    cv.rect(18, 60, 49, 60, "c")
    for x in range(19, 50, 4):
        cv.put(x, 59, "c")
        cv.put(x + 1, 58, "d")
        cv.put(x + 2, 59, "c")


def frame(i, n=N):
    t = i / n
    cv = Canvas(64, 64)
    cv.px[:] = BACK
    stars(cv, STARS, t)
    cv.blit(S.CRESCENT, 51, 2)
    halo(cv, 8, 34, 14 + (i % 4 == 1), "4", 0.9, over="123")
    halo(cv, 8, 34, 8, "5", 0.7, over="1234")
    motes(cv, MOTES, t)
    bob = round(1.4 * wave(t, 1))
    dip = round(2 * bump(t, 0.45, 0.85))

    # the wolf lives on its own layer so the glow can follow the silhouette
    wolf = Canvas(64, 64)
    w = wave(t, 2)
    wolf.blit(brush(wolf, [(42, 47), (52, 46), (57 + w, 38), (55 + 2.5 * w, 29), (58 + 5 * w, 21)],
                    [3, 5, 4.6, 2.6, 0.3], hi="f", fade=0.5), 0, bob)
    torso = wolf.poly_mask([(23, 32), (45, 32), (50, 41), (53, 56), (15, 56), (18, 41)])
    wolf.px[torso] = col("c")
    wolf.px[wolf.poly_mask([(26, 34), (42, 34), (45, 42), (44, 56), (24, 56), (23, 42)])] = col("d")
    rim = torso & ~(np.roll(torso, 1, 1) & np.roll(torso, -1, 1))
    wolf.px[rim] = col("b")
    wolf.px[:] = soul_fade(wolf, wolf.px, np.where(torso, (wolf.yy - 40) / 20, 0))
    wolf.blit(S.COLLAR, 24, 33 + bob + dip)
    eyes = "shut" if 0.55 <= t < 0.75 else ("half" if i in (3, 10, 15) else "open")
    face = wolf_face(eyes, warm=True)
    if i in (6, 7):  # ear flick
        face[:6, 24:] = np.roll(face[:6, 24:], 1, 1)
    wolf.blit(face, 16, 3 + bob + dip)
    aura(cv, wolf.px > 0)
    cv.blit(wolf.px, 0, 0)

    table(cv)
    vapour = ("e", "e", "7", "7", "6", "6", "5", "5")
    steam(cv, [(24, 47), (21, 43), (23, 39), (18, 36), (16, 32), (11, 28), (14, 22), (14, 17), (10, 13), (10, 7)],
          t, .1, amp=.6, puffs=1.5, fill=.68, colors=vapour)
    steam(cv, [(43, 47), (46, 43), (44, 39), (49, 35), (49, 31), (54, 27), (52, 21), (54, 16)],
          t, .55, amp=.6, puffs=1.4, fill=.66, colors=vapour)
    cv.blit(S.WOLF_PAW, 11, 49)
    cv.blit(S.WOLF_PAW, 48, 49)
    cv.blit(S.BOWL, 20, 44)

    cv.blit(S.HOLDER, 3, 53)
    cv.blit(S.CANDLE, 5, 45)
    cv.blit(S.CANDLE, 5, 41)
    cv.put(8, 40, "0")
    flame(cv, 8, 39, t)
    return cv.px


def main():
    frames = [frame(i) for i in range(N)]
    save_gif(frames, f"{BRANDING}/logo.gif", 8, 100)
    save_png(frames[STILL], f"{BRANDING}/logo.png", 8)
    save_png(frames[STILL], f"{ASSETS}/icon.png", 2)
    return frames


if __name__ == "__main__":
    main()
