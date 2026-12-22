"""
The interiors behind the dashboards, one function each. Run with Blender:

  blender -b -P abitacoli.py -- <name> <folder> [scale] [samples]

It leaves <name>-plancia.png (the car, without the wheel but with its shadow)
and <name>-volante.png (the wheel); componi.py turns them into the app's pictures.
No car maker's badge appears on them.
"""
import math
import os
import sys
import bpy
import numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from studio import *

# From the windscreen over the edge down to the knees.
SIDE = [(2.0, -.38), (1.7, -.356), (1.4, -.337), (1.21, -.334), (1.15, -.344), (1.132, -.37), (1.145, -.41), (1.165, -.45),
        (1.17, -.50), (1.155, -.54), (1.11, -.565), (1.09, -.605), (1.12, -.73), (1.2, -1.05)]
at = lambda i: i / (len(SIDE) - 1)


def bonnet(mat, z=-.43, crown=.03, wings=0):
    """What one sees of it over the dash; [wings] raises the mudguards."""
    xs, ys = np.linspace(-1.7, 2.1, 160), np.linspace(1.9, 3.6, 50)
    bell = lambda x, c, w: math.exp(-((x - c) / w) ** 2)
    top = lambda x: z + crown * (1 - ((x - .25) / 1.5) ** 2) + wings * (bell(x, -.75, .36) + bell(x, 1.25, .36))
    grid([[(x, y, top(x) - .022 * (y - 1.9) ** 2 - max(0, 2.1 - y) * 1.2) for x in xs] for y in ys], mat)


def spokes(wheel, sides, y, thick, mat, bevel=.004):
    for o in sides:
        cut([o], y, thick, bevel, mat)
        cut([np.asarray(o)[::-1] * (-1, 1)], y, thick, bevel, mat)


def buttons(places, y, mat, w=.013, h=.009):
    for x, z in places:
        for s in (-1, 1):
            box(s * x, y, z, w, .008, h, .0025, mat)


def rossa():
    red, black = leather('#8e0f0c', .42), leather('#121213')
    fibre, dark, alu = carbon(), plastic('#0b0b0c'), steel()
    thread = material('#d8b25a', .6)
    dash = Dash(SIDE, black, lambda x, y: .02 * math.exp(-(x / .3) ** 2))
    dash.band(-1.15, 1.3, at(6.1), at(8.7), red, .012, .01)
    dash.band(.30, 1.3, at(6.4), at(7.6), fibre, .017, .008)
    dash.seam(at(4.4), thread)
    dash.seam(at(8.95), thread)
    bonnet(paint('#b00c07'), -.415, .02, .05)
    inner = rounded(0, -.322, .40, .152, .07)
    shell = spline([(-.235, -.33), (-.19, -.245), (-.09, -.212), (0, -.200), (.09, -.212), (.19, -.245), (.235, -.33),
                    (.19, -.405), (0, -.418), (-.19, -.405)], 12, True)[::-1]
    start = np.argmin(np.arctan2(shell[:, 1] + .322, shell[:, 0]) ** 2)
    shell = np.roll(shell, -start, 0)
    hood(resample(inner), resample(shell), black, dark)
    stitches([(x, .995 + .02, z) for x, z in resample(shell * 1)[5:75]], thread)
    cut([inner], D + .001, .004, .0005, gloss())
    ring(0, D - .012, -.319, .0735, .0035, steel('#d9dbdd', .16))
    screen(.505, -.330, .27, .158, dark, gloss())
    for x in (-.40, .27 + .50, 1.0):
        turbine(x, -.47, .040, 1.125, alu, dark, dark)
    turbine(.33, -.48, .032, 1.125, alu, dark, dark)
    for i in range(3):
        box(.45 + i * .055, 1.12, -.487, .036, .02, .024, .005, steel('#a9acb0'))

    w = Wheel(0, -.525, .362)
    path, radius = w.rim(black, .0158, .1, .16, fibre, ((-38, 38),))
    w.seam(path, radius, material('#c8120c', .6), 40, 156)
    w.seam(path, radius, material('#c8120c', .6), -156, -40)
    spokes(w, [spline([(.03, .036), (.09, .036), (.15, .044), (.196, .052), (.198, .018), (.16, -.004), (.11, -.02), (.05, -.034), (.03, -.036)], 8, True)],
           -.002, .012, fibre)
    cut([spline([(-.03, -.03), (.03, -.03), (.022, -.09), (.03, -.178), (-.03, -.178), (-.022, -.09)], 8, True)], .0, .012, .004, fibre)
    w.airbag(spline([(.064, .022), (.045, .05), (0, .056), (-.045, .05), (-.064, .022), (-.05, -.03), (0, -.054), (.05, -.03)], 12, True), black)
    cut([ellipse(0, .004, .0135, .0165)], -.037, .004, .0015, material('#e8b800', .3, .2, 1))
    buttons([(.085, .024), (.103, .026), (.121, .029)], -.007, dark)
    # The red start button, and the knob that says how one drives.
    cut([ellipse(-.092, -.004, .0125, .0125)], -.012, .010, .003, material('#c40d08', .3, coat=1))
    ring(-.092, -.006, -.004, .0145, .0018, alu)
    cut([ellipse(.092, -.006, .0125, .0125)], -.010, .010, .003, dark)
    ring(.092, -.006, -.006, .0145, .0018, alu)
    box(.092, -.016, -.006, .005, .010, .022, .002, material('#c40d08', .3, coat=1), (0, .5, 0))
    for i in range(9):
        t = math.radians((i - 4) * 5.6)
        r = w.r
        box(r * math.sin(t), -.0165, r * math.cos(t), .0085, .003, .0042, .001,
            material(['#17d13a', '#ffb400', '#ff1a08'][i // 3], .4, glow=5 if i < 5 else .4), (0, t, 0))
    for s in (-1, 1):
        cut([spline([(s * .105, .075), (s * .15, .085), (s * .175, .04), (s * .165, -.03), (s * .13, -.05), (s * .115, 0)], 8, True)], .03, .004, .0015, fibre)
    w.done()
    studio('sunset.exr', .8, 60, 4)


def resample(outline, n=160):
    """The same outline in [n] even steps, from its right side round: what a cowl needs of its two edges."""
    o = np.asarray(outline, float)
    c = (o.max(0) + o.min(0)) / 2
    a = np.unwrap(np.arctan2(o[:, 1] - c[1], o[:, 0] - c[0]))
    if a[-1] < a[0]:
        o, a = o[::-1], a[::-1]
    a = a - 2 * math.pi * round(a[0] / (2 * math.pi))
    want = np.linspace(0, 2 * math.pi, n, endpoint=False)
    a3, o3 = np.concatenate([a - 2 * math.pi, a, a + 2 * math.pi]), np.vstack([o, o, o])
    order = np.argsort(a3)
    return np.column_stack([np.interp(want, a3[order], o3[order, i]) for i in (0, 1)])


def elettrica():
    white, black = leather('#e4e2de', .5), plastic('#17181a')
    satin, dark = steel('#c4c7ca', .3), plastic('#0c0d0e')
    walnut = wood('#6b4a30', '#a67c55', 7, .15)
    dash = Dash(SIDE, black)
    dash.band(-1.15, 1.3, at(6.0), at(8.9), white, .010, .01)
    dash.band(-1.15, 1.3, at(5.55), at(6.55), walnut, .020, .006)
    dash.band(-1.15, 1.3, at(5.28), at(5.5), dark, .008, .002)
    dash.band(-1.15, 1.3, at(6.62), at(6.72), material('#fff1dc', .4, glow=2.2), .013, .0015)
    dash.seam(at(8.4), material('#b9b6b0', .7), by=.011)
    bonnet(paint('#d9dcdf'), -.425, .02, .03)
    box(.45, 1.125, -.44, .10, .03, .12, .01, dark)
    screen(.45, -.335, .45, .262, satin, gloss(), .012, .007, .010)

    w = Wheel(-.165, -.535, .335)
    path, radius = w.rim(leather('#1b1c1e', .5), .0162, .05, .14)
    w.seam(path, radius, material('#3c3e41', .7))
    arm = spline([(.02, .024), (.08, .022), (.14, .026), (.187, .032), (.188, -.004), (.14, -.018), (.08, -.028), (.02, -.03)], 8, True)
    spokes(w, [arm], .0, .012, gloss('#0b0b0c'))
    spokes(w, [spline([(.06, -.027), (.13, -.018), (.187, -.004), (.187, -.009), (.13, -.024), (.06, -.033)], 6, True)], -.004, .008, satin, .0015)
    cut([spline([(-.034, -.02), (.034, -.02), (.026, -.09), (.03, -.175), (-.03, -.175), (-.026, -.09)], 8, True)], .002, .012, .004, gloss('#0b0b0c'))
    w.airbag(spline([(.062, .012), (.05, .036), (0, .040), (-.05, .036), (-.062, .012), (-.046, -.036), (0, -.050), (.046, -.036)], 12, True), leather('#1b1c1e', .55), dome=.016)
    for s in (-1, 1):
        box(s * .098, -.008, .001, .013, .012, .021, .005, steel('#8d9195', .35))
        for i in range(5):
            box(s * .098, -.0145, .001 + (i - 2) * .0036, .012, .002, .0011, .0004, dark)
    w.done()
    studio('interior.exr', 1.1, 200, 5)


def spider():
    green, tan = paint('#123a26'), leather('#9a5a2c', .5)
    bright, dark = chrome(), material('#0a0a0a', .5)
    thread = material('#e9d2ae', .7)
    face = [(2.0, -.30), (1.7, -.272), (1.4, -.252), (1.20, -.243), (1.125, -.243), (1.100, -.256), (1.104, -.275), (1.108, -.33),
            (1.108, -.40), (1.106, -.455), (1.112, -.485), (1.15, -.50), (1.25, -.58), (1.3, -1.05)]
    dash = Dash(face, green)
    dash.band(-1.15, 1.3, at(.2), at(5.8), tan, .008, .004)
    dash.band(-1.15, 1.3, at(9.6), at(11), tan, .008, .004)
    dash.seam(at(5.35), thread, by=.0085)
    dash.band(-1.15, 1.3, at(5.85), at(5.98), bright, .003, .001)
    bonnet(green, -.41, .02, .055)
    for x, z, r in ((-.107, -.352, .086), (.107, -.352, .086), (.385, -.352, .046), (.495, -.352, .046), (.605, -.352, .046)):
        ring(x, 1.098, z, r + .005, .0062, bright)
        cut([ellipse(x, z, r + .002, r + .002)], D - .0005, .004, .0005, dark)
    for i in range(5):
        x = .36 + i * .068
        box(x, 1.09, -.437, .007, .03, .017, .002, bright, (.5, 0, 0))
        ring(x, 1.103, -.437, .008, .0015, bright)
    for x in (-.43, .80):
        turbine(x, -.36, .036, 1.098, bright, bright, dark, 8)
    cut([rounded(1.07, -.375, .34, .13, .012)], 1.100, .008, .003, green)
    box(1.07, 1.09, -.33, .05, .012, .012, .004, bright)

    w = Wheel(0, -.520, .345)
    rim = wood('#3a1a0a', '#8a4a20', 16, 1)
    path = w.path()
    tube(path, .0098, rim, True, 1.15, 28)
    for a in range(0, 360, 20):
        t = math.radians(a + 10)
        q = np.array([w.r * math.sin(t), -.0112, w.r * math.cos(t)])
        cut([ellipse(q[0], q[2], .0022, .0022, 16)], -.0118, .002, .0006, bright)
    polished = steel('#d5d7d8', .2)
    for a in (90, 180, 270):
        t = math.radians(a)
        turn = np.array([[math.cos(t), math.sin(t)], [-math.sin(t), math.cos(t)]])
        blade = spline([(-.022, .03), (-.013, .08), (-.012, .14), (-.019, w.r - .001), (.019, w.r - .001), (.012, .14), (.013, .08), (.022, .03)], 6, True)
        holes = [ellipse(0, y, k, k, 32)[::-1] for y, k in ((.075, .0068), (.099, .0060), (.121, .0053), (.141, .0047))]
        cut([o @ turn.T for o in [blade] + holes], .0, .003, .0008, polished)
    cut([ellipse(0, 0, .044, .044)], -.006, .012, .002, polished)
    cut([ellipse(0, 0, .030, .030)], -.018, .014, .005, material('#0d0d0e', .2, coat=1))
    ring(0, -.016, 0, .031, .0022, bright)
    for i in range(9):
        t = math.radians(i * 40)
        cut([ellipse(.038 * math.sin(t), .038 * math.cos(t), .0026, .0026, 16)], -.008, .003, .0008, bright)
    w.done()
    studio('forest.exr', .9, 120, 5)


def crossover():
    black, grey = plastic('#141517'), leather('#4a4e55', .5)
    satin, dark = steel('#b4b8bc', .3), plastic('#0b0c0d')
    thread = material('#c9ced4', .7)
    dash = Dash(SIDE, leather('#17181a', .55), lambda x, y: .012 * math.exp(-(x / .32) ** 2))
    dash.band(-1.15, 1.3, at(6.3), at(8.9), grey, .012, .012)
    dash.band(-1.15, 1.3, at(5.95), at(6.25), satin, .012, .003)
    dash.seam(at(4.3), thread)
    dash.seam(at(6.9), thread, by=.0125)
    dash.band(-1.15, 1.3, at(8.95), at(9.05), material('#3fa9ff', .4, glow=2.5), .006, .0015)
    bonnet(paint('#0e3a6b'), -.415, .03, .03)
    inner, outer = rounded(0, -.325, .372, .148, .022), rounded(0, -.322, .416, .19, .045)
    hood(resample(inner), resample(outer), leather('#17181a', .55), dark)
    cut([inner], D + .001, .004, .0005, gloss())
    screen(.520, -.325, .315, .180, dark, gloss(), .012, .008)
    for x, wide in ((-.42, .105), (.445, .125), (.600, .125), (1.02, .12)):
        vent(x, -.475, wide, .038, 1.13, satin, dark, dark, .008, 3)

    w = Wheel(0, -.515, .355)
    path, radius = w.rim(leather('#18191b', .5), .0160, .10, .2)
    w.seam(path, radius, thread)
    spokes(w, [spline([(.03, .034), (.09, .034), (.15, .036), (.197, .043), (.199, .004), (.16, -.012), (.11, -.028), (.05, -.04), (.03, -.04)], 8, True)], .0, .014, gloss('#101113'))
    spokes(w, [spline([(.066, -.032), (.12, -.026), (.17, -.008), (.199, .006), (.199, .001), (.17, -.014), (.12, -.033), (.066, -.040)], 6, True)], -.005, .010, satin, .0015)
    cut([spline([(-.036, -.03), (.036, -.03), (.03, -.09), (.05, -.176), (-.05, -.176), (-.03, -.09)], 8, True),
         spline([(-.018, -.07), (-.018, -.10), (-.028, -.155), (.028, -.155), (.018, -.10), (.018, -.07)], 8, True)], .002, .012, .004, satin)
    w.airbag(spline([(.066, .02), (.052, .046), (0, .052), (-.052, .046), (-.066, .02), (-.052, -.034), (0, -.056), (.052, -.034)], 12, True), leather('#1a1b1d', .55))
    ring(0, -.0335, .003, .0135, .0016, chrome())
    for s in (-1, 1):
        cut([rounded(s * .108, .006, .046, .034, .012)], -.006, .008, .002, plastic('#1d1f22'))
        ring(s * .108, -.0095, .006, .0095, .0012, satin)
        buttons([(.092, .008), (.124, .008)], -.0085, dark, .008, .012)
    w.done()
    studio('city.exr', .9, 30, 5)


def toro():
    cloth, black = suede('#1c1d1f'), leather('#101112', .5)
    fibre, dark, lime = carbon(), plastic('#0a0a0b'), material('#8fd400', .5)
    dash = Dash(SIDE, cloth, lambda x, y: .02 * max(0, 1 - abs(x) / .5))
    dash.band(-1.15, 1.3, at(6.0), at(6.5), fibre, .014, .002)
    dash.band(-1.15, 1.3, at(6.6), at(8.9), black, .010, .008)
    dash.band(-1.15, 1.3, at(6.51), at(6.6), lime, .012, .001)
    dash.seam(at(4.3), lime)
    dash.seam(at(8.3), lime, by=.0105)
    bonnet(paint('#6cae00'), -.415, .015, .055)
    corner = lambda pts: np.vstack([np.linspace(a, b, 14, endpoint=False) for a, b in zip(np.array(pts, float), np.roll(np.array(pts, float), -1, 0))])
    inner = corner([(.20, -.30), (.165, -.248), (-.165, -.248), (-.20, -.30), (-.20, -.362), (-.165, -.396), (.165, -.396), (.20, -.362)])
    outer = corner([(.245, -.30), (.185, -.216), (-.185, -.216), (-.245, -.30), (-.245, -.375), (-.19, -.418), (.19, -.418), (.245, -.375)])
    hood(resample(inner), resample(outer), cloth, dark)
    cut([inner], D + .001, .004, .0005, gloss())
    screen(.512, -.330, .285, .165, dark, gloss(), .004)
    hexagon = lambda x, z, r: np.array([(x + r * math.cos(math.radians(a)), z + r * math.sin(math.radians(a))) for a in range(0, 360, 60)])
    for x in (-.42, .435, .590, 1.02):
        cut([hexagon(x, -.478, .046), hexagon(x, -.478, .037)[::-1]], 1.125, .014, .002, fibre)
        cut([hexagon(x, -.478, .040)], 1.165, .003, .0005, dark)
        for i in range(3):
            box(x, 1.14, -.478 + (i - 1) * .018, .066 - abs(i - 1) * .012, .02, .0022, .0008, steel('#6d7276'), (.4, 0, 0))
        cut([hexagon(x, -.478, .0375), hexagon(x, -.478, .0355)[::-1]], 1.123, .003, .0005, lime)

    w = Wheel(0, -.522, .362)
    path, radius = w.rim(suede('#17181a'), .0158, .17, .2, fibre, ((58, 84), (-84, -58), (-7, 7)))
    w.seam(path, radius, lime, 8, 172)
    w.seam(path, radius, lime, -172, -8)
    spokes(w, [corner([(.04, .036), (.12, .030), (.194, .050), (.199, .014), (.15, -.010), (.12, -.034), (.05, -.040)])], -.002, .012, fibre, .002)
    cut([corner([(-.04, -.03), (.04, -.03), (.022, -.075), (.045, -.166), (-.045, -.166), (-.022, -.075)]),
         corner([(-.010, -.085), (-.026, -.155), (.026, -.155), (.010, -.085)])], .0, .012, .002, fibre)
    w.airbag(corner([(.066, .012), (.046, .050), (-.046, .050), (-.066, .012), (-.040, -.046), (0, -.060), (.040, -.046)]), black, dome=.017)
    cut([corner([(0, .022), (.017, .014), (.013, -.012), (0, -.022), (-.013, -.012), (-.017, .014)])], -.034, .004, .001, material('#c9a24a', .25, 1))
    buttons([(.086, .016), (.104, .018), (.122, .022)], -.007, dark, .012, .010)
    cut([hexagon(0, -.108, .0105)], -.008, .010, .002, material('#c40d08', .3, coat=1))
    for s in (-1, 1):
        cut([corner([(s * .108, .078), (s * .155, .088), (s * .176, .04), (s * .160, -.04), (s * .125, -.052)])], .03, .004, .001, fibre)
    w.done()
    studio('city.exr', 1.0, 200, 7)


def berlina():
    cream, brown = leather('#cfc0a8', .5), leather('#3b2a20', .5)
    oak = wood('#2e2119', '#5d4431', 6, .25)
    satin, dark = steel('#cfd1d3', .22), plastic('#0d0d0e')
    thread = material('#8a7862', .7)
    glow = material('#7c5cff', .4, glow=4)
    dash = Dash(SIDE, brown)
    dash.band(-1.15, 1.3, at(6.2), at(8.8), oak, .012, .010)
    dash.band(-1.15, 1.3, at(8.95), at(10.8), cream, .012, .012)
    dash.band(-1.15, 1.3, at(6.02), at(6.16), glow, .008, .0015)
    dash.band(-1.15, 1.3, at(8.82), at(8.93), satin, .012, .001)
    dash.seam(at(4.3), thread)
    dash.seam(at(9.4), thread, by=.0125)
    bonnet(paint('#20242b'), -.415, .035, .03)
    # A single sheet of glass, from the driver to the middle.
    box(.250, D + .012, -.325, .926, .016, .176, .008, satin)
    cut([rounded(.250, -.325, .916, .168, .022)], D - .001, .003, .0012, gloss())
    for x in (.420, .530, .640, -.42, 1.02):
        turbine(x, -.478, .034, 1.125, satin, satin, dark, 12)

    w = Wheel(0, -.515, .352)
    path, radius = w.rim(brown, .0155, .06, .14)
    w.seam(path, radius, thread)
    for z0, z1 in ((.034, .046), (-.010, .010)):
        spokes(w, [spline([(.04, z0), (.11, z0), (.196, z1), (.198, z1 - .021), (.11, z0 - .020), (.04, z0 - .022)], 8, True)], -.002, .010, gloss('#0c0c0d'))
        spokes(w, [spline([(.06, z0 - .018), (.12, z0 - .017), (.197, z1 - .018), (.197, z1 - .0215), (.12, z0 - .0205), (.06, z0 - .0215)], 6, True)], -.004, .005, satin, .001)
    cut([spline([(-.03, -.03), (.03, -.03), (.022, -.09), (.034, -.182), (-.034, -.182), (-.022, -.09)], 8, True),
         spline([(-.013, -.06), (-.011, -.10), (-.020, -.162), (.020, -.162), (.011, -.10), (.013, -.06)], 8, True)], .0, .010, .003, satin)
    w.airbag(ellipse(0, .002, .061, .058), brown, dome=.02)
    ring(0, -.014, .002, .0605, .0018, satin)
    buttons([(.085, .025), (.103, .027), (.121, .029), (.085, -.018), (.103, -.017), (.121, -.014)], -.007, dark, .012, .008)
    w.done()
    studio('courtyard.exr', .9, 0, 5)


def auto():
    """The car on the electric one's screen, seen from behind; it has a picture of its own."""
    body, glass, dark = material('#c9cdd1', .35, .1, coat=.6), material('#15181c', .12, coat=1), material('#0c0d0e', .7)
    red = material('#e0100a', .3, glow=.8)
    # Along the car, from the tail: place, half width, foot, shoulder, bulge.
    hull = [(0, .74, .42, .86), (.05, .84, .33, .95), (.25, .90, .28, .99), (.9, .93, .24, .97), (2.0, .93, .22, .93), (3.2, .92, .22, .90),
            (4.1, .89, .24, .80), (4.55, .78, .28, .68), (4.7, .60, .34, .58)]
    rows = []
    for y, wide, low, high in spline(hull, 8):
        a = np.linspace(0, 2 * math.pi, 96, endpoint=False)
        power = lambda v: np.sign(v) * np.abs(v) ** .55
        middle = (low + high) / 2
        rows.append(np.column_stack([wide * power(np.cos(a)), np.full(96, y), middle + (high - low) / 2 * power(np.sin(a))]))
    grid([np.tile(rows[0].mean(0), (96, 1))] + rows + [np.tile(rows[-1].mean(0), (96, 1))], body, True)
    # The cabin: glass with a painted roof.
    def cabin(stations, mat, by=0):
        rows = []
        for y, foot, top, z0, z1 in spline(stations, 8):
            half = [(foot + by, z0), (foot * .97 + by, z0 + (z1 - z0) * .3), (top * 1.06 + by, z0 + (z1 - z0) * .75), (top * .8, z1 - .015 + by), (top * .4, z1 + by), (0, z1 + .006 + by)]
            half = spline(half, 6)
            rows.append([(x, y, z) for x, z in half] + [(-x, y, z) for x, z in half[::-1][1:]])
        grid(rows, mat)
    cabin([(.38, .72, .66, .93, .96), (.8, .78, .62, .93, 1.17), (1.3, .80, .60, .93, 1.36), (2.0, .81, .60, .92, 1.44), (2.7, .80, .58, .91, 1.36), (3.5, .74, .56, .89, .95)], glass)
    for s in (-1, 1):
        for y in (.95, 3.85):
            tyre = box(s * .80, y, .33, .24, .66, .66, .3, dark)
        box(s * .60, -.012, .845, .34, .05, .045, .02, red, (0, s * -.10, 0))
        box(s * .90, 3.0, .96, .20, .10, .11, .04, body)
        box(s * .45, .0, .42, .30, .06, .05, .02, dark)
    box(0, .03, .37, 1.0, .10, .12, .04, dark)
    box(0, -.012, .66, .50, .02, .11, .008, material('#f4f4f2', .5))
    studio('studio.exr', 1.1, 180, 0)
    eye = bpy.context.scene.camera
    eye.data.shift_x = eye.data.shift_y = 0
    eye.data.lens = 70
    eye.location, eye.rotation_euler = (0, -7.4, 3.1), (math.radians(74.5), 0, 0)


CARS = {f.__name__: f for f in (elettrica, rossa, spider, crossover, toro, berlina, auto)}

if __name__ == '__main__':
    name, folder, *rest = sys.argv[sys.argv.index('--') + 1:]
    bpy.ops.wm.read_factory_settings(use_empty=True)
    CARS[name]()
    photograph(os.path.join(folder, name), float(rest[0]) if rest else 1, int(rest[1]) if len(rest) > 1 else 96)
