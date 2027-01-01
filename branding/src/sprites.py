"""Hand-placed sprites. One character per pixel, see PALETTE in px.py."""
from px import sprite

# --- ghost wolf, big front view (left half, mirrored) -----------------------
WOLF_HEAD = sprite("""
....cc............
...cddc...........
...cdedc..........
..cdebedc.........
..cdebbedc........
..cdebbbedc.......
..cdebbbbedc..cccc
..cdebbbbbedccdddd
..cdebbbbbeddddddd
..cdeebbbbeddddddd
..cdeebbbeeedddddd
...cdeebeeeeeedddd
...cdeeeeeeeeeeddd
..cdeeeeefffeeeedd
..cdeeeeffffeeeeed
.cdeeeeeeeeeeeeeee
.cdeeeeeeeeeeeeeee
cdeeeeeeeeeeeeefff
cdeeeeeeeeeeeeffff
cdeeeeeeeeeeefffff
.cdeeeeeeeeeefffff
.cdeeeeeeeeeefff00
cdeeeeeeeeeefff000
cdeepppeeeefffff00
.cceepeeeeeffffff0
..cdeeeeeee0ffff00
...cdddeeeee0000ff
....cccddeeeefffff
.......ccdddeeefff
.........cccdddeee
............cccccc
""", mirror=True)

EYE_OPEN = sprite("""
.000.
0ff00
0ff00
00000
000c0
.000.
""")
EYE_HALF = sprite("""
.....
.....
.....
00000
.000.
.....
""")
EYE_SHUT = sprite("""
.....
.....
.000.
0...0
.....
.....
""")

WOLF_PAW = sprite("""
..ccccc..
.cdeeedc.
cdefffedc
cdeffffec
ceebebeec
.cbcbcbc.
""")

COLLAR = sprite("""
xrrrrrrrrrrrrrrrrrrx
.xrrprrrrrrrrrrrrrx.
..xxrrrrryyyrrrrxx..
....xxxxygtgyxxx....
........ygggy.......
.........yyy........
""")

# --- food and table -----------------------------------------------------------
BOWL = sprite("""
.......uuuuuuuuuuuuuu.......
....uuuyyyyyyyyyyyyyyuuu....
..uuyykkkkkkkkkkkkkkkkyyuu..
.uyykwmmttmmmllmmrrmwwwkywu.
.uykmmmtmmmrrmmmmmmttmmmkwu.
.uymmmmmmlmmmmttmmmmmllmmwu.
.uyymmrrmmmmmmttmmlmmmmmywu.
.ummyyyyyyyyyyyyyyyyyyyywwu.
.ukmmmmmmmmyyyyyyyyyyywwwku.
.ukwyyyyyywwwwwwwwwwwwwwkku.
..ukwyygyywwwwwwwwwwwwkkku..
..uukwyyyywwwwwwwwwwwkkkuu..
....ukkwwwwwwwwwwwkkkkku....
.....uuukkkkkkkkkkkkuuu.....
........uuuuuuuuuuuu........
""")

CANDLE = sprite("""
.nnnt.
nnttty
ntnttg
ntttgy
nnttgy
ntttgy
ntttgy
ntttgy
ntttgy
ttttgy
""")

HOLDER = sprite("""
..kgggyyk..
kyggyyyywwk
.kkywwwwkk.
...kkkkk...
""")

FLAMES = [sprite(a) for a in ("""
...g...
...g...
..gtg..
..gtg..
.mtntm.
.mtntm.
.mgnnm.
..mgm..
""", """
.......
..g....
..gg...
..gtg..
.mgttm.
.mtntm.
.mgnnm.
..mgm..
""", """
.......
...g...
..ggg..
..gtg..
.mtntm.
.mtnnm.
.mgnnm.
..mgm..
""", """
.......
....g..
...gg..
..gtg..
.mttgm.
.mtntm.
.mnngm.
..mgm..
""")]
FLICKER = [0, 2, 1, 1, 2, 0, 3, 3, 2, 0, 0, 1, 2, 3, 2, 2]

CRESCENT = sprite("""
.....nnn....
...tnnn.....
..ttnn......
.gttnn......
.gttnn......
.gttnn......
.gtttnn.....
..gtttnn..nn
..gttttnnnn.
...ggtttnn..
.....ggg....
""")

# --- guest portraits ------------------------------------------------------------
WOLF_SMALL = sprite("""
...cc........
..cddc.......
..cdedc......
..cdbedc..ccc
..cdbbedccddd
..cdbbbeedddd
..cdebbeeeddd
..cdeeeeeeedd
.cdeeffeeeeed
.cdeeeeeeeeee
cdeeeeeeeeeff
cdeeeeeeeefff
.cdeeeeeeefff
.cdeeeeeeff00
cdepppeeefff0
.cdepeeefffff
..cdeeee0fff0
...cddeee000f
....ccdddeeee
......ccccccc
""", mirror=True)

CAT = sprite("""
.cc.........
.cdcc.......
.cdedcc.....
.cdepedccccc
.cdeppeddddb
.cdeppeedbdb
.cdeeeeeebeb
cdeeeeeeeeeb
cdeeeeeeeeee
cdeeeeeeeeee
cdeeeeeeeeee
cbbeeeeeeeff
cdeeeeeeefpp
cbbppeee0ff0
.cdeeeeef00f
..cddeeeefff
...cccddeeee
......cccccc
""", mirror=True)

HORSE = sprite("""
..............cc...cc.......
.............cdec.cdec......
.............cdeeccdeec.....
............cdeeebbbeec.....
...........cdeeebbbbbecc....
..........cdeeeebbbbbbbbc...
.........cdeeeeebbbbbebbbc..
........cdeeeeeeebbeeeebbbc.
.......cdeeeeeeeeeeeeeeebbc.
......cdeeeeeeeeeyeeeeeebbbc
.....cdeeeeeeeeeeyeeeeeebbbc
....cdyeeeeeeeeeeyyeeeeebbbc
...cdefyyeeeeeeeeygyeeedbbbb
..cdeffffyeeeeeeyyyeeeedbbbb
.cdefffffyyeeeeyyeeeeeedbbbc
cdefffffffyyyyyyeeeeeeedbbbc
cdf0ffffffyeeddddeeeeeeddbbc
cdffffffffyddccccdeeeeeedbbc
cdfffffffeydc...cdeeeeeedbbb
.cd0000feeddc...cdeeeeeedbbb
..cdffffddcc....cdeeeeeeddbb
...ccccccc.....cdeeeeeeeddbb
..............cdeeeeeeeeeddb
.............cdeeeeeeeeeeedb
.............cdeeeeeeeeeeedd
............cdeeeeeeeeeeeeed
............cdeeeeeeeeeeeedd
...........cdeeeeeeeeeeeeedd
""")

FARMER = sprite("""
..........uuuuu
.........ugtttt
........ugttttt
........ugtgttt
........ugtttgt
........uxrrrrr
....uuuuuxxxrrr
..uugggtggttgtt
.ugtttgtttgtttt
uggtgtttgtttgtt
.uyywyyywyyywyy
..uubbbbbbbbbbb
.....cdeeeeeeee
.....cdeecceeee
.....cdeeeeeeee
.....cdeeeeeedf
.....cdeeeeeeff
.....cdeeeeedff
.....cdepppedff
.....cdeeeeeddf
......cdeee0edd
......cdeeee000
.......cddeeeee
....cccccddddee
...cddddeeccdde
..cdeeeeeeeeccc
..cdeeeeeeeeeee
.cdeeedeeeeeeee
.cdeeedeeeeeeee
""", mirror=True, odd=True)

LIBRARIAN = sprite("""
...........bbbb
..........bcccc
..........bccdc
...........bbbb
.......bbbbbccc
......bccccccdc
.....bccdccccdd
.....bcdccccdde
.....bccccdeeee
.....bccdeeeeee
.....bcdeeeeeee
.....bcyggggyee
.....cdgfffegyg
.....cdgfeeegef
.....cdgeeeegff
.....cdyggggydf
.....cdepppedff
.....cdeeeeeddf
......cdeeee0dd
......cdeeeee00
.......cddeeeee
....cccccddddee
...cddddeeccdde
..cdeeeeeeedccc
..cdeeeeeeeeeed
.cdeeeeeeeeeeee
.cdeeedeeeeeeee
.cdeeedeeeeeeee
.cdeeedeeeeeeee
""", mirror=True, odd=True)

OPEN_BOOK = sprite("""
.uuuuuu...uuuuuu.
uttttttuuuttttttu
unnnnnntunnnnnntu
un7777ntun7777ntu
unnnnnntunnnnnntu
un777nntun77nnntu
urnnnnntunnnnnnru
urrrrrrruxrrrrrru
.uuuuuuuuuuuuuuu.
""")

YOU = sprite("""
.......77nnnnnn
.....77nnnnnnnn
....7nnnnnnnnnn
....7nnntnnnnnt
....7nntnnnnntn
.....7nntnnntnn
......7nnnnnnnn
......7tttttttt
......7nnnnnnnn
.....ccbbbbbbbb
....cccbbcbbbcb
....cbbcbbbccbb
....cbbdcbdeecb
....cbceeeeeeee
....cdeeeeeeeee
....cdeeeeeeeee
....cdeeeeeeeee
....cdeeeeeeeee
....cdeeeeeeeed
....cdepppeeeee
....cddeeee0eee
.....cddeeee000
......cccddeeee
.....ccccccdddd
...ccdddeenntcc
..cdeeeeeennnnn
..cdeeeeeennnnn
.cdeeedeeennnnn
.cdeeedeeetnnnn
""", mirror=True, odd=True)

SPIRIT = sprite("""
......ccccc......
....ccdddddcc....
...cdddeeeeddc...
..cddeeeeeeeddc..
..cdeeeeeeeeedc..
.cdd00eeeee00ddc.
.cde0g00e00g0edc.
.cdee0g0e0g0eedc.
.cdeeeeeeeeeeedc.
.cdde0000000eddc.
.cdde0xxrxx0eddc.
..cdd0xrprx0ddc..
..cdde00000eddc..
...cddnnnnnddc...
..ccddnrnrnddcc..
.cddcdnnnnndcddc.
..cc.cdntndc.cc..
.....cddnddc.....
......cddcdc.....
.......cc.c......
""")

KEEPSAKE_COLLAR = sprite("""
..xrrrrrrrx..
.xrxxxxxxxrx.
xrx.......xrx
xpr.......rrx
.xrpprrrrrrx.
..xxrrrrrxx..
....kgtgk....
....kgtmk....
.....kkk.....
""")

SPOON = sprite("""
.ymm.........
ymggwyyyyyyyy
.kwwk.kkkkkkk
""")

TITLE_GHOST = sprite("""
....ccccc...
..ccdeeedcc.
.cdeeffeeedc
.ceeffeeeeec
cdeeeeeeeeec
cdeee0eee0ec
cdeee0eee0ec
cddepee0eepc
.cdeeeeeeeec
.ccdeeeeedc.
...ccddecc..
.....ccc....
""")

PUMPKIN = sprite("""
......sl....
......s.....
..kkkyskkk..
.kmmymmymyk.
kmgmymmymmyk
kmgmymmymmyk
kmmmymmymmwk
kymmymmymywk
.kwyywyywwk.
..kkkkkkkk..
""")

CROP = sprite("""
..v...v.
.lv..vl.
..lvvl..
l..ll.v.
.ls.lsl.
..lssl..
...ss...
""")

# --- header icons -------------------------------------------------------------------
ICON_CLUE = sprite("""
...............kkk..
.uuuuuuuuuuu..kmmyk.
unnnnnnnnnnnukmgmmyk
unttttttttttukmgmmyk
unnncccnnnnnukmmmmyk
unncttccnt7nukymmywk
unntnnccnnnnu.kyywk.
unnnnccnnt7nu..kyk..
unnnccnnnnnnu..kyk..
unnnnnnnnt7nu..kyk..
unnnccnnnnnnu..kyk..
untttttttttnu..kyk..
unn7777777nnu..kyk..
unnnnnnnnnnnu..kyk..
unn7777nnnnnu..kyk..
utttttttttttu..kyk..
.u.uu.uu.uu.u..kyk..
...............kwk..
................k...
""")

ICON_PAW = sprite("""
.....cc....cc.....
....cddc..cddc....
....ceec..ceec....
....cefc..cefc....
.cc.cddc..cddc.cc.
cddc.cc....cc.cddc
ceec..........ceec
cefc..cccccc..cefc
cddc.cddddddc.cddc
.cc.cdeeeeeedc.cc.
...cdeeffffeedc...
...cdeefffffedc...
..cddeeffffeeddc..
..cddeeeeeeeeddc..
..cdddeeddeedddc..
...cddddccddddc...
....cccc..cccc....
""")

ICON_FEAST = sprite("""
......77777.......
....77nnnnn66.....
...7nnnnnnnn76....
..7nnn77nnnnn76...
..7nn7nnnnnnn76...
.7nnnnnnnnnn7n76..
.7nnnnnnnnnnnn76..
.7nnnnn7nnnnnn76..
.76nnnnnnn.......7
..7nnnnn..........
..67nnn...kkkkk...
...677..kkymlmykk.
....6..kmmtmmrmmmk
.......kyyyyyyyywk
.......kmyyywwwwkk
.......ukwwwwwwkku
........ukkwwkkku.
..........uuuuu...
""")

ICON_STEAM = [sprite(a) for a in ("""
..6...
.77...
.77...
..77..
..77..
""", """
......
.6....
.77...
.77...
..77..
""", """
......
..6...
..77..
.77...
.77...
""", """
...6..
..77..
..77..
.77...
.77...
""")]
