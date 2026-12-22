"""
The parts every car interior is made of, for Blender. See abitacoli.py.

Metres. The eye is at the origin and looks along +Y with a shifted lens, so
whatever lies on the plane y = D comes out undistorted: that is where the
instruments and the screen are, and one metre there is always PX pixels.
"""
import math
import bpy
import numpy as np

D = 1.1
WIDTH, HEIGHT, LEFT, TOP, PX = 1.6, .75, -.72, -.09, 1600  # what the picture frames on the plane y = D

# ---- Materials


def _bump(nodes, links, shader, kind, scale, strength):
    coords = nodes.new('ShaderNodeNewGeometry')
    if kind == 'leather':
        tex = nodes.new('ShaderNodeTexVoronoi')
        tex.feature = 'SMOOTH_F1'
        out = tex.outputs['Distance']
    else:
        tex = nodes.new('ShaderNodeTexNoise')
        tex.inputs['Detail'].default_value = 3
        out = tex.outputs[0]
    tex.inputs['Scale'].default_value = scale
    links.new(coords.outputs['Position'], tex.inputs['Vector'])
    bump = nodes.new('ShaderNodeBump')
    bump.inputs['Strength'].default_value = strength
    bump.inputs['Distance'].default_value = .001
    links.new(out, bump.inputs['Height'])
    links.new(bump.outputs[0], shader.inputs['Normal'])


def _rgba(colour):
    """From the #rrggbb of a screen to the linear light of a renderer."""
    values = [int(colour[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    return [v / 12.92 if v <= .04045 else ((v + .055) / 1.055) ** 2.4 for v in values] + [1]


def material(colour, rough=.5, metal=0, coat=0, bump=None, glow=0):
    m = bpy.data.materials.new('m')
    m.use_nodes = True
    nodes, links = m.node_tree.nodes, m.node_tree.links
    s = nodes['Principled BSDF']
    s.inputs['Base Color'].default_value = _rgba(colour)
    s.inputs['Roughness'].default_value = rough
    s.inputs['Metallic'].default_value = metal
    s.inputs['Coat Weight'].default_value = coat
    s.inputs['Coat Roughness'].default_value = .04
    if glow:
        s.inputs['Emission Color'].default_value = _rgba(colour)
        s.inputs['Emission Strength'].default_value = glow
    if bump:
        _bump(nodes, links, s, *bump)
    return m


leather = lambda colour, rough=.46: material(colour, rough, bump=('leather', 520, .35))
plastic = lambda colour, rough=.62: material(colour, rough, bump=('noise', 1400, .25))
suede = lambda colour: material(colour, .95, bump=('noise', 2600, .7))
chrome = lambda: material('#e8eaec', .07, 1)
steel = lambda colour='#b9bcc0', rough=.28: material(colour, rough, 1)
gloss = lambda colour='#050506': material(colour, .06, coat=1)
paint = lambda colour: material(colour, .32, .35, coat=1)


def wood(dark, light, scale=9, coat=.8):
    m = material(dark, .38, coat=coat)
    nodes, links = m.node_tree.nodes, m.node_tree.links
    coords, stretch = nodes.new('ShaderNodeNewGeometry'), nodes.new('ShaderNodeMapping')
    stretch.inputs['Scale'].default_value = (1.2, 14, 14)
    noise, ramp = nodes.new('ShaderNodeTexNoise'), nodes.new('ShaderNodeValToRGB')
    noise.inputs['Scale'].default_value = scale
    noise.inputs['Detail'].default_value = 9
    noise.inputs['Distortion'].default_value = 1.1
    ramp.color_ramp.elements[0].position, ramp.color_ramp.elements[1].position = .36, .66
    ramp.color_ramp.elements[0].color, ramp.color_ramp.elements[1].color = _rgba(dark), _rgba(light)
    links.new(coords.outputs['Position'], stretch.inputs[0])
    links.new(stretch.outputs[0], noise.inputs['Vector'])
    links.new(noise.outputs[0], ramp.inputs[0])
    links.new(ramp.outputs[0], nodes['Principled BSDF'].inputs['Base Color'])
    return m


def carbon(cell=.0042):
    """A twill weave: two directions of glossy thread."""
    m = material('#0c0d0f', .3, coat=1)
    nodes, links = m.node_tree.nodes, m.node_tree.links
    coords = nodes.new('ShaderNodeNewGeometry')
    split = nodes.new('ShaderNodeSeparateXYZ')
    links.new(coords.outputs['Position'], split.inputs[0])

    def math_(op, a, b=None):
        n = nodes.new('ShaderNodeMath')
        n.operation = op
        for i, v in enumerate([a, b]):
            if v is None:
                continue
            if isinstance(v, (int, float)):
                n.inputs[i].default_value = v
            else:
                links.new(v, n.inputs[i])
        return n.outputs[0]
    row = math_('FLOOR', math_('DIVIDE', split.outputs[2], cell))
    column = math_('FLOOR', math_('DIVIDE', split.outputs[0], cell))
    twill = math_('LESS_THAN', math_('FLOORED_MODULO', math_('ADD', row, column), 4), 2)
    ramp = nodes.new('ShaderNodeValToRGB')
    ramp.color_ramp.elements[0].color, ramp.color_ramp.elements[1].color = _rgba('#0b0c0e'), _rgba('#3b3e44')
    links.new(twill, ramp.inputs[0])
    links.new(ramp.outputs[0], nodes['Principled BSDF'].inputs['Base Color'])
    return m


# ---- Shapes

_parent = None


def _add(data, name, mat, smooth=True):
    o = bpy.data.objects.new(name, data)
    bpy.context.scene.collection.objects.link(o)
    if mat:
        data.materials.append(mat)
    if smooth and hasattr(data, 'polygons'):
        data.polygons.foreach_set('use_smooth', [True] * len(data.polygons))
    if _parent:
        o.parent = _parent
    return o


def grid(points, mat, closed=False, name='grid'):
    """A smooth surface through rows of points; [closed] joins the last point of a row to its first."""
    p = np.asarray(points, float)
    rows, n = p.shape[:2]
    faces = [(r * n + i, r * n + (i + 1) % n, (r + 1) * n + (i + 1) % n, (r + 1) * n + i)
             for r in range(rows - 1) for i in range(n if closed else n - 1)]
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(p.reshape(-1, 3).tolist(), [], faces)
    mesh.update()
    return _add(mesh, name, mat)


def spline(points, n, closed=False):
    """Catmull-Rom through [points], [n] to a stretch."""
    p = np.asarray(points, float)
    p = np.vstack([p[-1], p, p[0], p[1]]) if closed else np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    out = []
    for i in range(1, len(p) - 2):
        a, b, c, d = p[i - 1:i + 3]
        for t in np.arange(n) / n:
            out.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    if not closed:
        out.append(p[-2])
    return np.array(out)


def rounded(cx, cz, w, h, r, n=10):
    """The outline of a rounded rectangle, counterclockwise from its right side."""
    r = min(r, w / 2 - 1e-4, h / 2 - 1e-4)
    out = []
    for i, (sx, sz) in enumerate([(1, 1), (-1, 1), (-1, -1), (1, -1)]):
        for a in np.linspace(i * 90, i * 90 + 90, n):
            t = math.radians(a)
            out.append((cx + sx * (w / 2 - r) + r * math.cos(t), cz + sz * (h / 2 - r) + r * math.sin(t)))
    return np.array(out)


def ellipse(cx, cz, rx, rz, n=96):
    t = np.linspace(0, 2 * math.pi, n, endpoint=False)
    return np.column_stack([cx + rx * np.cos(t), cz + rz * np.sin(t)])


def cut(outlines, y, thick, bevel, mat):
    """A sheet facing the eye, its front at [y]; outlines inside others are holes."""
    curve = bpy.data.curves.new('cut', 'CURVE')
    curve.dimensions, curve.fill_mode = '2D', 'BOTH'
    curve.extrude, curve.bevel_depth, curve.bevel_resolution = max(thick / 2 - bevel, 0), bevel, 4
    curve.offset = -bevel
    for outline in outlines:
        s = curve.splines.new('POLY')
        s.points.add(len(outline) - 1)
        for q, (x, z) in zip(s.points, outline):
            q.co = (x, z, 0, 1)
        s.use_cyclic_u = True
    o = _add(curve, 'cut', mat)
    o.rotation_euler = (math.pi / 2, 0, 0)
    o.location = (0, y + thick / 2, 0)
    return o


def box(x, y, z, w, d, h, r, mat, turn=(0, 0, 0)):
    bpy.ops.mesh.primitive_cube_add(size=1)
    o = bpy.context.object
    o.data.transform(__import__('mathutils').Matrix.Diagonal((w, d, h, 1)))
    o.location, o.rotation_euler = (x, y, z), turn
    o.data.materials.append(mat)
    bevel = o.modifiers.new('b', 'BEVEL')
    bevel.width, bevel.segments = min(r, w / 2.01, d / 2.01, h / 2.01), 5
    o.data.polygons.foreach_set('use_smooth', [True] * 6)
    o.modifiers.new('n', 'WEIGHTED_NORMAL')
    if _parent:
        o.parent = _parent
    return o


def tube(path, radius, mat, closed=False, squash=1, sides=20):
    """A tube along [path]; [radius] is a number or one for each point."""
    p = np.asarray(path, float)
    tangent = np.roll(p, -1, 0) - np.roll(p, 1, 0) if closed else np.gradient(p, axis=0)
    tangent /= np.linalg.norm(tangent, axis=1)[:, None]
    side = np.cross(tangent, (0, 1, 0))
    side /= np.linalg.norm(side, axis=1)[:, None] + 1e-9
    other = np.cross(side, tangent)
    r = np.broadcast_to(radius, len(p))
    a = np.linspace(0, 2 * math.pi, sides, endpoint=False)
    rows = [q + k * (np.outer(np.cos(a), s) + squash * np.outer(np.sin(a), o)) for q, k, s, o in zip(p, r, side, other)]
    if closed:
        rows.append(rows[0])
    return grid(rows, mat, True, 'tube')


def ring(cx, y, cz, r, thick, mat, squash=1):
    return tube([(cx + a, y, cz + b) for a, b in ellipse(0, 0, r, r, 128)], thick, mat, True, squash)


def stitches(path, mat, pitch=.0075, size=.0009):
    """A seam: short threads one after the other."""
    p = np.asarray(path, float)
    far = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=1))])
    points = lambda s: np.column_stack([np.interp(s, far, p[:, i]) for i in range(3)])
    starts = np.arange(0, far[-1] - pitch, pitch)
    a, b = points(starts), points(starts + pitch * .68)
    vertices, faces = [], []
    for u, v in zip(a, b):
        along = (v - u) / (np.linalg.norm(v - u) + 1e-9)
        s = np.cross(along, (0, 1, 0))
        s /= np.linalg.norm(s) + 1e-9
        t = np.cross(s, along)
        for q, k in ((u, .3), ((u + v) / 2, 1), (v, .3)):
            vertices += [q + size * k * (math.cos(w) * s + math.sin(w) * t) for w in np.arange(6) * math.pi / 3]
        n = len(vertices) - 18
        faces += [(n + r * 6 + i, n + r * 6 + (i + 1) % 6, n + r * 6 + 6 + (i + 1) % 6, n + r * 6 + 6 + i)
                  for r in (0, 1) for i in range(6)]
    mesh = bpy.data.meshes.new('seam')
    mesh.from_pydata([list(v) for v in vertices], [], faces)
    return _add(mesh, 'seam', mat)


# ---- Parts of a car

class Dash:
    """The body across the car: the same side view everywhere, unless [lift] changes it."""
    X = (-1.15, 1.3)

    def __init__(self, side, mat, lift=lambda x, y: 0):
        self.side, self.lift = spline(side, 14), lift
        xs = np.linspace(*self.X, 260)
        grid([self.row(x, self.side) for x in xs], mat)

    def row(self, x, side):
        return [(x, y, z + self.lift(x, y)) for y, z in side]

    def _off(self, by):
        t = np.gradient(self.side, axis=0)
        t /= np.linalg.norm(t, axis=1)[:, None]
        return self.side + by * np.column_stack([t[:, 1], -t[:, 0]])

    def band(self, x0, x1, t0, t1, mat, by=.004, r=.006):
        """A strip laid on it, from one place of the side view to another (0 the windscreen, 1 the knees)."""
        n = len(self.side) - 1
        t = np.linspace(t0, t1, 26)
        inside, outside = self._off(-.004), self._off(by)
        at = lambda s: np.column_stack([np.interp(t * n, np.arange(n + 1), s[:, i]) for i in (0, 1)])
        low, high = at(inside), at(outside)
        edge = np.clip(np.minimum(np.arange(26), np.arange(26)[::-1]) / 2.5, 0, 1)
        across = (1 - (1 - edge) ** 2) ** .5
        xs = np.concatenate([x0 + r * np.linspace(0, 1, 5), np.linspace(x0 + r, x1 - r, 160), x1 - r * np.linspace(1, 0, 5)])
        rows = []
        for x in xs:
            k = np.clip(min(x - x0, x1 - x) / r, 0, 1)
            k = (1 - (1 - k) ** 2) ** .5
            rows.append(self.row(x, low + (high - low) * (across * k)[:, None]))
        return grid(rows, mat)

    def seam(self, t, mat, x0=None, x1=None, by=.0006):
        i = round(t * (len(self.side) - 1))
        y, z = self._off(by)[i]
        return stitches([(x, y, z + self.lift(x, y)) for x in np.linspace(x0 or self.X[0], x1 or self.X[1], 400)], mat)


def hood(inner, outer, mat, lining, front=.985, back=1.5, sink=.05, face=D):
    """The cowl around the instruments: a tunnel, a rolled lip and a body going back into the dash."""
    inner, outer = np.asarray(inner), np.asarray(outer)
    at = lambda o, y, dz=0: np.column_stack([o[:, 0], np.full(len(o), y), o[:, 1] + dz])
    grid([at(inner, face + .002), at(inner, front + .012)], lining, True)
    rows = [at(inner, front + .012)]
    for a in np.linspace(0, math.pi, 12):
        rows.append(at(inner + (outer - inner) * (1 - math.cos(a)) / 2, front + .012 - .012 * math.sin(a)))
    middle = outer.mean(0)
    for t in np.linspace(.04, 1, 24):
        rows.append(at(middle + (outer - middle) * (1 - .22 * t * t), front + .012 + (back - front) * t, -sink * t * t))
    return grid(rows, mat, True, 'hood')


def screen(cx, cz, w, h, body, glass, r=.012, border=.007, depth=.014):
    """A display standing on the dash; the picture goes on w x h."""
    box(cx, D + .001 + depth / 2, cz, w + border * 2 + .004, depth, h + border * 2 + .004, .006, body)
    cut([rounded(cx, cz, w + border * 2, h + border * 2, r)], D - .001, .003, .0012, glass)


def vent(cx, cz, w, h, y, frame, slat, dark, r=.01, rows=4, tab=None):
    cut([rounded(cx, cz, w + .012, h + .012, r + .004), rounded(cx, cz, w, h, r)[::-1]], y, .012, .0025, frame)
    box(cx, y + .05, cz, w + .006, .004, h + .006, .001, dark)
    for i in range(rows):
        box(cx, y + .016, cz + h * ((i + .5) / rows - .5), w, .022, .0022, .001, slat, (.35, 0, 0))
    box(cx, y + .008, cz, .012, .012, .012, .003, tab or frame)


def turbine(cx, cz, r, y, frame, blade, dark, blades=10):
    ring(cx, y, cz, r, .0045, frame)
    ring(cx, y + .004, cz, r * .82, .0018, frame)
    cut([ellipse(cx, cz, r * 1.02, r * 1.02)], y + .03, .004, .001, dark)
    for i in range(blades):
        a = i * 360 / blades
        t = math.radians(a)
        box(cx + r * .54 * math.sin(t), y + .008, cz + r * .54 * math.cos(t), .0035, .016, r * .72, .001, blade, (0, t, 0))
    cut([ellipse(cx, cz, r * .22, r * .22)], y - .003, .012, .003, frame)


class Wheel:
    """The steering wheel, on layers of its own picture so that it can turn. [x], [z] as seen on the plane y = D."""
    Y = .62

    def __init__(self, x, z, r):
        global _parent
        k = self.Y / D
        self.r, self.x, self.z = r * k, x, z
        _parent = self.hub = bpy.data.objects.new('wheel', None)
        bpy.context.scene.collection.objects.link(self.hub)
        self.hub.location = (x * k, self.Y, z * k)

    def done(self):
        global _parent
        _parent = None
        bpy.context.view_layer.update()

    def path(self, flat=0, extra=0, n=240):
        """The middle of the rim, from the top clockwise; [flat] cuts its foot."""
        out = []
        for a in np.linspace(0, 2 * math.pi, n, endpoint=False):
            r = self.r + extra
            z = r * math.cos(a)
            foot = -(self.r * (1 - flat) + extra)
            if flat:
                z = foot + .011 * math.log(1 + math.exp((z - foot) / .011))
            out.append((r * math.sin(a), 0, z))
        return np.array(out)

    def rim(self, mat, thick=.0155, flat=0, grips=0, other=None, where=()):
        """[grips] swells it under the thumbs; [other] covers the stretches [where], in degrees from the top."""
        path = self.path(flat)
        a = np.degrees(np.arctan2(path[:, 0], path[:, 2]))
        swell = lambda at: np.exp(-((np.abs(a) - at) / 11) ** 2)
        radius = thick * (1 + grips * (swell(68) + .5 * swell(112)))
        tube(path, radius, mat, True, 1.12, 28)
        for low, high in where:
            pick = np.flatnonzero((a >= low) & (a <= high))
            pick = pick[np.argsort(a[pick])]
            tube(path[pick], radius[pick] * 1.035, other, False, 1.12, 28)
        return path, radius

    def seam(self, path, radius, mat, low=-180, high=180):
        inward = path * (1 - (radius[:, None] * .93) / np.linalg.norm(path, axis=1)[:, None])
        inward[:, 1] = -radius * .55
        a = np.degrees(np.arctan2(path[:, 0], path[:, 2]))
        pick = (a > low) & (a < high)
        order = np.argsort(a[pick])
        stitches(inward[pick][order], mat, .0062, .0007)

    def airbag(self, outline, mat, y=-.012, dome=.02):
        """The soft cover in the middle: an outline swelling towards the driver."""
        o = np.asarray(outline)
        c = o.mean(0)
        rows = [np.column_stack([(c + (o - c) * s)[:, 0], np.full(len(o), y - dome * (1 - s ** 3.2) + (.012 if s == 1 else 0)),
                                 (c + (o - c) * s)[:, 1]]) for s in [.001, .15, .3, .45, .6, .72, .82, .9, .95, .985, 1]]
        grid(rows, mat, True)
        back = np.column_stack([o[:, 0], np.full(len(o), y + .04), o[:, 1]])
        grid([rows[-1], back], mat, True)


# ---- The photograph

def studio(light='interior.exr', strength=1.0, turn=0, sun=3.0, key=(0.6, -0.4, 1.4)):
    scene = bpy.context.scene
    camera = bpy.data.cameras.new('eye')
    camera.sensor_width, camera.sensor_fit = 36, 'HORIZONTAL'
    camera.lens = 36 * D / WIDTH
    camera.shift_x = (LEFT + WIDTH / 2) / WIDTH
    camera.shift_y = (TOP - HEIGHT / 2) / WIDTH
    camera.clip_start = .01
    eye = bpy.data.objects.new('eye', camera)
    eye.rotation_euler = (math.pi / 2, 0, 0)
    scene.collection.objects.link(eye)
    scene.camera = eye

    world = bpy.data.worlds.new('w')
    scene.world = world
    world.use_nodes = True
    nodes, links = world.node_tree.nodes, world.node_tree.links
    image = nodes.new('ShaderNodeTexEnvironment')
    folder = bpy.utils.system_resource('DATAFILES', path='studiolights/world')
    image.image = bpy.data.images.load(f'{folder}/{light}')
    mapping, coords = nodes.new('ShaderNodeMapping'), nodes.new('ShaderNodeTexCoord')
    mapping.inputs['Rotation'].default_value = (0, 0, math.radians(turn))
    links.new(coords.outputs['Generated'], mapping.inputs[0])
    links.new(mapping.outputs[0], image.inputs[0])
    links.new(image.outputs[0], nodes['Background'].inputs[0])
    nodes['Background'].inputs[1].default_value = strength

    # Daylight through the windscreen, soft, and a little from behind the driver.
    for place, size, power, aim in ((key, 1.0, 9 * sun, (.2, 1.1, -.4)), ((-1.0, .1, .5), .6, 2.2 * sun, (0, 1.0, -.45))):
        lamp = bpy.data.lights.new('lamp', 'AREA')
        lamp.size, lamp.energy = size, power
        o = bpy.data.objects.new('lamp', lamp)
        o.location = place
        v = __import__('mathutils').Vector(aim) - o.location
        o.rotation_euler = v.to_track_quat('-Z', 'Y').to_euler()
        scene.collection.objects.link(o)


def photograph(path, scale, samples):
    """Two pictures: the car without the wheel, though with its shadow, and the wheel alone."""
    scene = bpy.context.scene
    r = scene.render
    r.engine = 'CYCLES'
    c = scene.cycles
    c.samples, c.use_denoising, c.max_bounces, c.caustics_reflective = samples, True, 6, False
    c.sample_clamp_indirect = 4
    r.film_transparent = True
    r.resolution_x, r.resolution_y = int(WIDTH * PX), int(HEIGHT * PX)
    r.resolution_percentage = int(scale * 100)
    r.image_settings.file_format, r.image_settings.color_mode = 'PNG', 'RGBA'
    scene.view_settings.view_transform = 'AgX'
    scene.view_settings.look = 'AgX - Medium High Contrast'
    on_wheel = lambda o: o.name == 'wheel' or (o.parent and on_wheel(o.parent))
    shapes = [o for o in scene.objects if o.type in ('MESH', 'CURVE')]
    for name, wanted in (('plancia', False), ('volante', True)):
        for o in shapes:
            o.visible_camera = bool(on_wheel(o)) == wanted
        r.filepath = f'{path}-{name}.png'
        bpy.ops.render.render(write_still=True)
