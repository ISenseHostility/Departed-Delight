"""The six guests as idling ghost portraits (used for tiles and the banner)."""
import numpy as np

import sprites as S
from px import Canvas, col
from scene import soul_fade

EYES = {  # open, half, shut: drawn into the blank face
    "wolf": ["000/f00/000/000", ".../000/f00/000", ".../.0./0.0/..."],
    "cat": [".00./0f00/0000/.00.", "..../0000/0f00/.00.", "..../.00./0..0/...."],
    "horse": [".00./0f00/0000/.00.", "..../0000/0f00/.00.", "..../..../0..0/.00."],
    "farmer": ["00/f0/00", "../00/f0", "../00/.."],
    "librarian": ["00/f0/00", "../00/f0", "../00/.."],
    "you": ["00/f0/00/00", "../00/f0/00", "../../00/.."],
}
EYE_AT = {"wolf": [(5, 10), (18, 10)], "cat": [(4, 7), (16, 7)], "horse": [(11, 8)],
          "farmer": [(8, 14), (19, 14)], "librarian": [(9, 12), (18, 12)], "you": [(8, 15), (19, 15)]}
ART = {"wolf": S.WOLF_SMALL, "cat": S.CAT, "horse": S.HORSE, "farmer": S.FARMER,
       "librarian": S.LIBRARIAN, "you": S.YOU}


def eye(art):
    return S.sprite(art.replace("/", "\n"))


def portrait(name, blink=0):
    g = ART[name].copy()
    cv = Canvas(g.shape[1], g.shape[0])
    cv.px[:] = g
    for x, y in EYE_AT[name]:
        cv.blit(eye(EYES[name][blink]), x, y)
    return cv.px
