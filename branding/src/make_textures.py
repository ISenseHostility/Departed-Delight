"""In-game textures at native size: items, memorial table, hungry spirit."""
import numpy as np

from px import ASSETS, Canvas, col, save_png, sprite

ITEMS = {
"collar": """
................
....xxxxxxx..d..
..xxkkkkkkkxdfd.
.xrx.......xxd..
xrx.........xrx.
xpx.........xrx.
xrrx.......xrrx.
xrprxx...xxrrrx.
.xrrprrrrrrrrx..
.xxrrrgrrgrrxx..
...xxrrrrrxx....
.....kkgkk......
....kgttgmk.....
....kgtgmyk.....
.....kmmyk......
......kkk.......
""",
"cat_bell": """
................
.222......222...
265622..226562..
2656552256552...
255255775525.d..
.2224566422.dfd.
....25kk52...d..
...kkggggkk.....
..kgtttggggk....
..kgtnttggmk....
.kgtttttgggmk...
.kkkkkkkkkkkk...
.kmggggggmmyk...
..kmgg00gmyk....
...kkm00mkk.....
.....kkkk.......
""",
"saddle_tag": """
................
....uuuuuu......
kkkkuggggmukkkkk
kyyyugkkmmuyyywk
kwkwgggkkmuwkwwk
kkkkugkkmyukkkkk
....ummmyyu..d..
...kkuuuuukkdfd.
..kmyyyyyyywkd..
..kyy77777ywk...
..ky77kkk66wk...
..ky7kyyyk6wk...
..ky7yyyyy6wk...
..ky77yyy66wk...
..kwk7yyy6kkk...
...kkkkkkkkk....
""",
"apron": """
.....777777.....
....7......7.d..
....7......7dfd.
...5555555555d..
...5nnnnnnn75...
...5nnrnrnn75...
...5nnrrrnn75...
.765nnnrnnnt756.
75nnnnnnnnnnt757
7.5nn666666nt756
..5nn6tttt5nt75.
..5nn6tttt5n775.
..5nt655555t775.
..5ccccccccccb5.
..5nttttttttt75.
...55555555555..
""",
"locket": """
..yg......gy....
.y..........y...
.g..........g.d.
..y........y.dfd
...gy.kkk.yg..d.
.....gkgkg......
..kkkkkgkkkkk...
.kgttgkkkggmyk..
kgtntggggggggmk.
kgttgggcdgggmmk.
kgtgggcfedggmmk.
.kgggggdeggmmk..
..kggggggmmmk...
...kmgggmmyk....
....kkmmykk.....
......kkk.......
""",
"recipe_journal": """
................
..qqqqqqqqqqqqd.
.qslllllllllsdfd
.qqgsssssssggsd.
.qqgssssvsvsgsq.
.qqsssssyvvsssq.
.qqsssskmmyvssq.
.qqssskmgmksssq.
.qqsskmgmkssssq.
.qqsskmmksssssq.
.qqgsskkssssgsq.
.qqggsssssrggsq.
.qqqqqqqqqrpqqq.
.qnnnnnnnnrnntq.
.qt7777777rx7q..
..qqqqqqqq.xq...
""",
"hungry_spirit_spawn_egg": """
................
......qqqq......
.....qijjiq.....
....qijjjiiq....
...qijjiiiihq...
...qijiiiiihq...
..qi00iii00ihq..
..qi0g0i0g0ihq..
..qii0iii0iihq..
..qiiiiiiiiihq..
..qi0000000hhq..
..qii0xrrx0hhq..
..qiii0000hhhq..
...qhiihhhhhq...
....qqhhhhqq....
......qqqq......
""",
}

BLOCKS = {
"memorial_table_top": """
yyyyyyyyyyyyyyyy
ywwwwwywwwwwwwwy
ywkkwwwwwwkkkwwy
ywwwwwkkwwwwwwwy
ykkkkkkkkkkkkkky
cncncnkkkkncncnc
nnnnnknnnnknymnn
nrnrnkn77nknywnn
nnrnnkn77nknwnnn
ndcdnknnnnknwnnn
7c7c7nkkkkn7c7c7
yuuuuuuuuuuuuuuy
ywwwwwwwwkkwwwwy
ywwkkkwwwwwwwwwy
ywwwwwwwwwwkkwwy
yyyyyyyyyyyyyyyy
""",
"memorial_table_side": """
yyyyyyyyyyyyyyyy
wwwkkwwwwwwwkkww
kkkkkkkkkkkkkkkk
.....nnnnn7.....
.....nrnrn7.....
.....nnrnn7.....
.....ndcdn7.....
.....cccccc.....
.....n.n.n......
................
................
................
................
................
................
................
""",
"memorial_table_bottom": """
wwwwwwwkwwwwwwww
wkkwwwwkwwwkkkww
wwwwwwwkwwwwwwww
uuuuuuuuuuuuuuuu
wwwkwwwwwwwwwwkw
wwwkwwkkwwwwwwkw
wwwkwwwwwwwkkwkw
uuuuuuuuuuuuuuuu
wwwwwwwwwkwwwwww
wwkkkwwwwkwwkkww
wwwwwwwwwkwwwwww
uuuuuuuuuuuuuuuu
wwwwkwwwwwwwwkww
wkwwkwwwkkkwwkww
wwwwkwwwwwwwwkww
uuuuuuuuuuuuuuuu
""",
"memorial_table_leg": """
ywykywykywykywyk
ywykywwkywykywyk
ywwkywykywykywwk
ywwkykykywwkywwk
ykykywykywwkywyk
ywykywykywykykyk
ywykywykykykywyk
ywykywwkywykywyk
ywwkywwkywykywwk
ywykywykywykywyk
ykykywykywwkywyk
ywykykykywykywyk
ywykywykywykywwk
ywwkywykywykywyk
ywkkywkkywkkywkk
kkkukkkukkkukkku
""",
}


def spirit():
    """Vex UV layout, 32x32. Keys are the top-left corner of each face."""
    cv = Canvas(32, 32)
    faces = {
        # head 5x5x5 at (0, 0)
        (5, 0): "hijih/ijjji/jjjjj/ijjji/hijih",         # top
        (10, 0): "qhhhq/hqqqh/hqqqh/hqqqh/qhhhq",        # bottom
        (0, 5): "hhiij/hiiij/hhiii/qhiih/.qhhq",          # right
        (5, 5): "ijjji/0gjg0/ijhji/i000i/h0r0h",          # front
        (10, 5): "jiihh/jiiih/iiihh/hiihq/qhhq.",         # left
        (15, 5): "hiiih/hiihh/hhiih/qhhhq/.qhq.",         # back
        # body 3x4x2 at (0, 10)
        (2, 10): "iji/hih", (5, 10): "qhq/hqh",
        (0, 12): "hi/hh/hi/qh", (2, 12): "nnn/nrn/tn7/hnh", (5, 12): "ih/hh/ih/hq", (7, 12): "nhn/hih/hhh/qhq",
        # robe 3x5x2 at (0, 16)
        (2, 16): "hih/hhh", (5, 16): "qqq/qqq",
        (0, 18): "hi/hh/qh/.h/.q", (2, 18): "h7h/hih/ihi/h.h/q.q", (5, 18): "ih/hh/hq/h./..", (7, 18): "hih/hhh/qhh/h.q/..q",
        # right arm 2x4x2 at (23, 0)
        (25, 0): "ij/hi", (27, 0): "jj/ij",
        (23, 2): "hi/hh/hi/ij", (25, 2): "ij/hi/hi/jj", (27, 2): "ih/hh/ih/ji", (29, 2): "hi/hh/hh/ij",
        # left arm 2x4x2 at (23, 6)
        (25, 6): "ji/ih", (27, 6): "jj/ji",
        (23, 8): "hi/hh/hi/ij", (25, 8): "ji/ih/ih/jj", (27, 8): "ih/hh/ih/ji", (29, 8): "ih/hh/hh/ji",
    }
    wing = sprite(".qhh.q..\nhijiihq.\nhiijjih.\n.hhiiiih\n..q.hi.h\n".replace(" ", ""))
    for (x, y), art in faces.items():
        cv.blit(sprite(art.replace("/", "\n")), x, y)
    cv.blit(wing, 24, 22)               # left face: root on the left edge
    cv.blit(wing, 16, 22, flip=True)    # right face: root on the right edge
    return cv.px


def all_textures():
    out = {f"textures/item/{k}.png": sprite(v) for k, v in ITEMS.items()}
    out.update({f"textures/block/{k}.png": sprite(v) for k, v in BLOCKS.items()})
    out["textures/entity/hungry_spirit.png"] = spirit()
    return out


def main():
    for path, g in all_textures().items():
        want = 32 if "entity" in path else 16
        assert g.shape == (want, want), (path, g.shape)
        save_png(g, f"{ASSETS}/{path}")


if __name__ == "__main__":
    main()
