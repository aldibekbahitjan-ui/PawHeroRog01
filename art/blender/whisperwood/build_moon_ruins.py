"""Render the PawHero lunar ruin kit. Run with Blender 4.3 or newer.

Usage: blender -b -t 1 -P build_moon_ruins.py -- /path/to/output
"""
from math import acos, cos, pi, radians, sin, sqrt, tau
from pathlib import Path
from random import Random
import json
import sys

import bpy
from bpy_extras.object_utils import world_to_camera_view
from mathutils import Vector


OUT = Path(sys.argv[sys.argv.index("--") + 1]).resolve() if "--" in sys.argv else Path(__file__).parent
OUT.mkdir(parents=True, exist_ok=True)
RESOLUTION = 512
ELEVATION = radians(55)
CAMERA_DIRECTION = Vector((0.0, -cos(ELEVATION), sin(ELEVATION)))
RNG = Random(81377)
PALETTE = {}
INFO = {}


def material(name, dark, light, grain=6.0, emissive=0.0, metal=0.0):
    mat = bpy.data.materials.new(name)
    mat.diffuse_color = (*light, 1)
    mat.use_nodes = True
    nodes = mat.node_tree.nodes
    surface = nodes.get("Principled BSDF")
    surface.inputs["Roughness"].default_value = 0.82 - metal * 0.28
    surface.inputs["Metallic"].default_value = metal
    noise = nodes.new("ShaderNodeTexNoise")
    noise.inputs["Scale"].default_value = grain
    noise.inputs["Detail"].default_value = 2.3
    coords = nodes.new("ShaderNodeTexCoord")
    ramp = nodes.new("ShaderNodeValToRGB")
    ramp.color_ramp.elements[0].position = 0.18
    ramp.color_ramp.elements[0].color = (*dark, 1)
    ramp.color_ramp.elements[1].position = 0.83
    ramp.color_ramp.elements[1].color = (*light, 1)
    link = mat.node_tree.links.new
    link(coords.outputs["Object"], noise.inputs["Vector"])
    link(noise.outputs["Fac"], ramp.inputs["Fac"])
    link(ramp.outputs["Color"], surface.inputs["Base Color"])
    bump = nodes.new("ShaderNodeBump")
    bump.inputs["Strength"].default_value = 0.13
    bump.inputs["Distance"].default_value = 0.036
    link(noise.outputs["Fac"], bump.inputs["Height"])
    link(bump.outputs["Normal"], surface.inputs["Normal"])
    if emissive:
        link(ramp.outputs["Color"], surface.inputs["Emission Color"])
        surface.inputs["Emission Strength"].default_value = emissive
    return mat


def create_palette():
    PALETTE.clear()
    PALETTE["stone"] = [
        material("Slate · dusk lavender", (.095, .076, .107), (.34, .27, .33), 5),
        material("Slate · old plum", (.10, .067, .088), (.36, .246, .262), 5),
        material("Slate · moon gray", (.11, .102, .13), (.33, .32, .37), 4),
        material("Slate · warm weathering", (.133, .10, .095), (.39, .32, .31), 7),
        material("Slate · bluish shadow", (.08, .084, .115), (.29, .302, .36), 6),
    ]
    PALETTE["soil"] = material("Dark loam", (.037, .028, .044), (.098, .079, .10), 8)
    PALETTE["gold"] = material("Aged brass", (.20, .078, .021), (.74, .36, .098), 7, .10, .55)
    PALETTE["fire"] = material("Amber rune magic", (.65, .085, .008), (1, .50, .075), 2, 2.5)
    PALETTE["lantern"] = material("Lantern glass", (.9, .23, .028), (1, .68, .26), 2, 4)
    PALETTE["iron"] = material("Dark bronze", (.046, .027, .024), (.18, .097, .07), 7, 0, .5)
    PALETTE["moss"] = [
        material("Forest moss · olive", (.045, .071, .019), (.21, .265, .065), 9),
        material("Forest moss · dark sage", (.033, .065, .033), (.14, .205, .082), 8),
        material("Forest moss · golden tips", (.068, .077, .027), (.28, .281, .077), 7),
    ]
    PALETTE["leaves"] = [
        material("Woodland leaf · burgundy", (.14, .035, .081), (.44, .114, .255), 8),
        material("Woodland leaf · violet", (.10, .023, .122), (.31, .089, .373), 6),
        material("Woodland leaf · rose", (.18, .055, .107), (.48, .141, .248), 7),
    ]
    PALETTE["wood"] = [
        material("Dark oak · varied boards", (r, r * .47, r * .40), (r * 3.8, r * 1.71, r * 1.45), 5)
        for r in (.044, .052, .060, .070)
    ]


def select_material(key, variant=None):
    value = PALETTE[key]
    if isinstance(value, list):
        return RNG.choice(value) if variant is None else value[variant % len(value)]
    return value


def finish(obj, name, key, bevel, variant=None):
    obj.name = name
    obj.data.materials.append(select_material(key, variant))
    if bevel > 0:
        edge = obj.modifiers.new("Soft sculpted edges", "BEVEL")
        edge.width = bevel
        edge.segments = 2
        edge.limit_method = "ANGLE"
        normals = obj.modifiers.new("Weighted normals", "WEIGHTED_NORMAL")
        normals.keep_sharp = True
    return obj


def block(name, loc, dimensions, key="stone", bevel=.055, rotation=0.0, variant=None):
    bpy.ops.mesh.primitive_cube_add(size=1, location=loc)
    obj = bpy.context.object
    obj.dimensions = dimensions
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    obj.rotation_euler.z = rotation
    return finish(obj, name, key, bevel, variant)


def mesh_object(name, vertices, faces, key, bevel=0, variant=None):
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(vertices, [], faces)
    mesh.update()
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.collection.objects.link(obj)
    return finish(obj, name, key, bevel, variant)


def prism(name, polygon, low, high, key, plane="xy", bevel=0, variant=None):
    def vertex(value, axis):
        u, v = value
        return (u, v, axis) if plane == "xy" else (u, -axis, v)

    size = len(polygon)
    faces = [tuple(range(size - 1, -1, -1)), tuple(range(size, size * 2))]
    faces.extend((i, (i + 1) % size, (i + 1) % size + size, i + size) for i in range(size))
    return mesh_object(name, [vertex(p, axis) for axis in (low, high) for p in polygon],
                       faces, key, bevel, variant)


def line(name, points, key, depth=.014, closed=False):
    data = bpy.data.curves.new(name, "CURVE")
    data.dimensions = "3D"
    data.resolution_u = 2
    data.bevel_depth = depth
    data.bevel_resolution = 1
    spline = data.splines.new("POLY")
    spline.points.add(len(points) - 1)
    for point, source in zip(spline.points, points):
        point.co = (*source, 1)
    spline.use_cyclic_u = closed
    obj = bpy.data.objects.new(name, data)
    bpy.context.collection.objects.link(obj)
    obj.data.materials.append(select_material(key))
    return obj


def ring(name, center, radius, key, depth, plane="xy", count=72):
    x, y, z = center
    pts = []
    for index in range(count):
        a = index * tau / count
        if plane == "xy":
            pts.append((x + radius * cos(a), y + radius * sin(a), z))
        else:
            pts.append((x + radius * cos(a), y, z + radius * sin(a)))
    return line(name, pts, key, depth, closed=True)


def crescent(name, x, level, radius, low, high, key, plane="xz"):
    # Intersect two offset circles and connect their outside and inside arcs.
    d = radius * .58
    inner = radius * .92
    left = (radius ** 2 + d ** 2 - inner ** 2) / (2 * d)
    a = acos(left / radius)
    b = acos((left - d) / inner)
    outside = [(radius * cos(a + (tau - 2 * a) * t / 31),
                radius * sin(a + (tau - 2 * a) * t / 31)) for t in range(32)]
    inside = [(d + inner * cos(tau - b - (tau - 2 * b) * t / 26),
               inner * sin(tau - b - (tau - 2 * b) * t / 26)) for t in range(1, 26)]
    angle = radians(49)
    polygon = [(x + u * cos(angle) - v * sin(angle), level + u * sin(angle) + v * cos(angle))
               for u, v in outside + inside]
    return prism(name, polygon, low, high, key, plane, .012)


def diamond(name, x, level, radius, low, high, key, plane="xz", aspect=.65):
    polygon = [(x + radius * aspect, level), (x, level + radius),
               (x - radius * aspect, level), (x, level - radius)]
    return prism(name, polygon, low, high, key, plane, .006)


def pebble(name, loc, scale, key, variant=None):
    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=2, radius=1, location=loc)
    obj = bpy.context.object
    obj.scale = scale
    obj.rotation_euler.z = RNG.uniform(-pi, pi)
    for face in obj.data.polygons:
        face.use_smooth = True
    return finish(obj, name, key, 0, variant)


def moss_patch(x, y, z, spread=.26, count=7):
    for j in range(count):
        rx = RNG.uniform(.049, .12)
        ry = rx * RNG.uniform(.73, 1.5)
        offset_x = RNG.uniform(-spread, spread)
        offset_y = RNG.uniform(-spread * .45, spread * .45)
        pebble("Moss cushion", (x + offset_x, y + offset_y, z),
               (rx, ry, RNG.uniform(.022, .047)), "moss", j)


def leaves(x, y, z, size=.17, count=5):
    for _ in range(count):
        a = RNG.uniform(0, tau)
        r = size * RNG.uniform(.68, 1.15)
        coords = [(0, 0, 0), (r * .40, -r * .25, r * .09), (r, 0, r * .36),
                  (r * .43, r * .22, r * .10), (r * .47, 0, r * .24)]
        verts = [(x + u * cos(a) - v * sin(a), y + u * sin(a) + v * cos(a), z + h)
                 for u, v, h in coords]
        mesh_object("Broad woodland leaf", verts, [(0, 1, 4), (1, 2, 4), (2, 3, 4), (3, 0, 4)],
                    "leaves")


def lantern(x, y, z):
    block("Lantern foot", (x, y, z - .18), (.2, .2, .07), "iron", .022)
    block("Lantern amber panes", (x, y, z), (.15, .15, .3), "lantern", .02)
    for i in (-1, 1):
        for j in (-1, 1):
            block("Lantern cage rail", (x + i * .085, y + j * .085, z), (.027, .027, .34), "iron", .006)
    block("Lantern roof", (x, y, z + .173), (.205, .205, .065), "gold", .028)
    diamond("Lantern upper finial", x, z + .254, .06, -y - .05, -y + .05, "iron")
    lamp = bpy.data.lights.new("Amber lantern lighting", "POINT")
    lamp.color = (1.0, .40, .14)
    lamp.energy = 11
    lamp.shadow_soft_size = .19
    obj = bpy.data.objects.new("Amber lantern lighting", lamp)
    bpy.context.collection.objects.link(obj)
    obj.location = (x, y - .1, z + .015)


def door_leaf(sign):
    axis = sign * 1.18
    spring = 2.58
    hinge = bpy.data.objects.new("Gate hinge · " + ("east" if sign > 0 else "west"), None)
    bpy.context.collection.objects.link(hinge)
    hinge.location = (axis, 0, 0)
    bpy.context.view_layer.update()

    def parent(obj):
        obj.parent = hinge
        obj.matrix_parent_inverse = hinge.matrix_world.inverted()
        return obj

    for i in range(5):
        x0 = .014 + i * .233
        x1 = x0 + .220
        h0 = spring + sqrt(max(0, 1.18 ** 2 - x0 ** 2)) - .05
        h1 = spring + sqrt(max(0, 1.18 ** 2 - x1 ** 2)) - .05
        rect = [(sign * x0, .26), (sign * x1, .26),
                (sign * x1, h1), (sign * x0, h0)]
        if sign < 0:
            rect.reverse()
        parent(prism("Heavy oak gate board", rect, -.15, .083, "wood", "xz", .025, i + 1))
        for stain in range(2):
            x = sign * (x0 + (.055 if stain == 0 else .15))
            parent(line("Irregular oak grain", [(x, -.087, .45), (x + .012, -.086, 1.12),
                        (x - .009, -.087, 2.2), (x + .004, -.088, h1 - .17)], "iron", .008))
    for z in (.61, 2.40):
        parent(block("Bronze hinge strap", (sign * .60, -.115, z), (1.13, .075, .15), "iron", .036))
        for x in (.16, .44, .74, 1.03):
            parent(pebble("Brass hinge nail", (sign * x, -.172, z), (.038, .026, .037), "gold"))
    x = sign * .17
    parent(ring("Central gate pull", (x, -.18, 1.51), .073, "gold", .019, "xz", 32))
    inner_arc = []
    outer_arc = []
    angle_first = -pi / 2 if sign > 0 else pi / 2
    for i in range(33):
        a = angle_first + pi * i / 32
        outer_arc.append((.63 * cos(a), -.111, 1.72 + .72 * sin(a)))
        inner_arc.append((.54 * cos(a), -.122, 1.72 + .61 * sin(a)))
    parent(line("Golden semicircle inlay", outer_arc, "fire", .015))
    parent(line("Brass semicircle trim", inner_arc, "gold", .018))
    parent(line("Warded door sigil", [(sign * .02, -.133, 2.20), (sign * .34, -.133, 1.72),
                (sign * .02, -.133, 1.15)], "fire", .016))
    parent(diamond("Gate seal diamond", sign * .65, 1.72, .11, .111, .126, "fire"))
    hinge.rotation_euler.z = 0
    hinge.keyframe_insert(data_path="rotation_euler", index=2, frame=1)
    hinge.rotation_euler.z = -sign * radians(84)
    hinge.keyframe_insert(data_path="rotation_euler", index=2, frame=31)


def make_gate():
    for i, (z, width, depth) in enumerate(((.04, 4.97, 2.02), (.135, 4.85, 1.65), (.221, 4.64, 1.24))):
        for j in range(8):
            w = width / 8
            block("Threshold slate step", ((j - 3.5) * w, -.15 + i * .11, z),
                  (w - .012, depth, .11), "stone", .044, RNG.uniform(-.024, .024), j + i)
    for sign in (-1, 1):
        x = sign * 1.71
        for z, wh, d in ((.33, 1.19, 1.15), (.5, 1.05, .95), (.66, .93, .88)):
            block("Gate pier plinth", (x, .035, z), (wh, d, .18), "stone", .045, variant=3)
        for j in range(5):
            z = .88 + j * .375
            block("Gate pier coursed masonry", (x + RNG.uniform(-.033, .033), .04, z),
                  (.94 + RNG.uniform(-.035, .035), .91, .355), "stone", .053,
                  RNG.uniform(-.04, .04), j)
        for z, w, d in ((2.59, 1.14, 1.08), (2.73, 1.25, 1.20), (2.88, 1.11, 1.04)):
            block("Pier crown cornice", (x, 0, z), (w, d, .17), "stone", .053, variant=4)
        block("Amber rune tablet", (x, -.466, 1.28), (.39, .10, .58), "stone", .055, variant=4)
        diamond("Lower pier seal", x, 1.29, .173, .52, .54, "fire")
        line("Carved vertical embellishment", [(x, -.535, .89), (x, -.535, .99)], "gold", .014)
        line("Lantern iron bracket", [(x, -.46, 2.59), (x, -.71, 2.61), (x, -.74, 2.56),
             (x, -.74, 2.44)], "iron", .029)
        lantern(x, -.74, 2.22)
        moss_patch(x - sign * .43, -.60, .258, .23, 8)
        moss_patch(x + sign * .39, -.40, .42, .14, 6)
        leaves(x - sign * .76, -.62, .22, .21, 5)
        for j in range(3):
            pebble("Threshold rubble", (x + sign * RNG.uniform(.52, .72), RNG.uniform(-.78, -.52), .13),
                   (RNG.uniform(.1, .23), .15, .14), "stone", j + 1)

    for i in range(11):
        n = 11
        a0 = i * pi / n + .009
        a1 = (i + 1) * pi / n - .009
        rin = 1.18
        rout = 1.69 + RNG.uniform(-.035, .035)
        pts = [(rin * cos(a0), 2.59 + rin * sin(a0)),
               (rout * cos(a0), 2.59 + rout * sin(a0)),
               (rout * cos(a1), 2.59 + rout * sin(a1)),
               (rin * cos(a1), 2.59 + rin * sin(a1))]
        prism("Individually shaped arch voussoir", pts, -.40, .41, "stone", "xz", .055, i)
        a = (a0 + a1) * .5
        if i in (1, 2, 8, 9):
            moss_patch(rout * cos(a), -.29, 2.59 + rout * sin(a), .10, 4)
        if i % 2:
            diamond("Brass voussoir stud", 1.48 * cos(a), 2.59 + 1.48 * sin(a),
                    .045, .413, .437, "gold")

    points = [(1.315 * cos(a * pi / 64), -.428, 2.59 + 1.315 * sin(a * pi / 64)) for a in range(65)]
    line("Fine brass fillet along arch", points, "gold", .014)
    for sign in (-1, 1):
        line("Fine brass fillet along jamb", [(sign * 1.315, -.438, .61), (sign * 1.315, -.429, 2.59)],
             "gold", .014)

    block("Lunar keystone pedestal", (0, -.035, 4.21), (.59, .73, .39), "stone", .056, variant=3)
    crescent("Crescent moon of the forest gate", -.04, 4.48, .43, .46, .64, "gold")
    crescent("Luminous crescent filigree", -.04, 4.48, .36, .642, .666, "fire")
    diamond("Keystone star", .118, 4.576, .074, .661, .694, "lantern", aspect=.86)
    door_leaf(-1)
    door_leaf(1)


def broken_ring(name, z, radius, height, idx, count=10, broken=False):
    lower = [((radius + RNG.uniform(-.028, .028)) * cos(a * tau / count),
              (radius + RNG.uniform(-.028, .028)) * sin(a * tau / count), z)
             for a in range(count)]
    upper = [(x * RNG.uniform(.95, 1.075), y * RNG.uniform(.95, 1.075),
              z + height + RNG.uniform(-.14, .14) if broken else z + height + RNG.uniform(-.025, .022))
             for x, y, _ in lower]
    # The fractured top uses triangles around a recessed uneven center.
    top_center = (0, 0, z + height - (.12 if broken else .002))
    faces = [tuple(range(count - 1, -1, -1))]
    faces.extend((a, (a + 1) % count, (a + 1) % count + count, a + count) for a in range(count))
    faces.extend((a + count, (a + 1) % count + count, count * 2) for a in range(count))
    return mesh_object(name, lower + upper + [top_center], faces, "stone", .033, idx)


def make_column():
    block("Fragmented column base lower slab", (0, 0, .11), (1.48, 1.25, .21), "stone", .095, .07, 3)
    block("Column base upper slab", (-.045, .027, .31), (1.11, .99, .22), "stone", .065, -.075, 4)
    broken_ring("Engraved lower column collar", .40, .48, .17, 3)
    broken_ring("Fluted column shaft lower fragment", .574, .414, .43, 2)
    broken_ring("Fluted column shaft upper fragment", 1.008, .407, .50, 0, broken=True)
    for angle in (-2.49, -2.10, -1.73, -1.38, -1.01, -.66):
        x, y = cos(angle) * .418, sin(angle) * .42
        line("Incised stone flute", [(x, y, .67), (x * .993, y * .993, 1.04),
             (x * 1.007, y * 1.007, 1.28)], "soil", .020)
    diamond("Faded brass lozenge", -.012, .48, .082, .475, .499, "gold")
    line("Crack in base", [(-.44, -.581, .203), (-.392, -.623, .18), (-.374, -.64, .151),
                           (-.265, -.648, .14)], "soil", .017)
    moss_patch(-.42, -.39, .423, .19, 7)
    moss_patch(.29, -.38, .405, .15, 6)
    moss_patch(.36, .19, 1.44, .11, 4)
    leaves(-.56, -.51, .145, .24, 5)
    leaves(.38, .26, .215, .16, 4)
    for i in range(5):
        pebble("Fragments fallen from shaft", (RNG.uniform(.48, .82), RNG.uniform(-.52, -.19), .12),
               (RNG.uniform(.10, .21), .13, RNG.uniform(.08, .18)), "stone", i)


def make_wall():
    block("Collapsed wall footing", (0, .02, .095), (3.10, .87, .17), "stone", .077, -.02, 4)
    for row, course in enumerate([[(x, .62) for x in (-1.21, -.60, .02, .64, 1.25)],
                                  [(-1.0, .71), (-.30, .69), (.34, .58), (.93, .61)],
                                  [(-.83, .83), (-.04, .69), (.56, .47)]]):
        for index, (x, w) in enumerate(course):
            block("Broken wall masonry course", (x, RNG.uniform(-.045, .065), .243 + row * .256),
                  (w - .028, .66 - row * .045, RNG.uniform(.207, .265)), "stone", .062,
                  RNG.uniform(-.11, .11), row + index)
    for x, y, z, amount in ((-1.14, -.18, .807, .23), (-.32, -.243, .833, .23),
                            (.44, -.15, .808, .31), (1.08, -.18, .57, .21)):
        moss_patch(x, y, z, amount, 8)
    for x, y in ((-1.38, -.29), (-.88, -.46), (.61, -.35), (1.24, -.30)):
        leaves(x, y, .147, .20, 5)
    for index in range(5):
        pebble("Wall rubble · foreground", (RNG.uniform(.90, 1.64), RNG.uniform(-.50, -.32), .12),
               (RNG.uniform(.10, .21), .14, RNG.uniform(.1, .17)), "stone", index)
    line("Fractured mortar line", [(-.57, -.325, .772), (-.54, -.333, .697), (-.58, -.333, .637),
                                    (-.52, -.36, .523)], "soil", .015)


def annulus_tile(r0, r1, a0, a1, z, idx):
    angle_count = max(2, round((a1 - a0) * 14))
    inside = [(r0 * cos(a0 + (a1 - a0) * j / angle_count),
               r0 * sin(a0 + (a1 - a0) * j / angle_count)) for j in range(angle_count + 1)]
    outside = [(r1 * cos(a0 + (a1 - a0) * j / angle_count),
                r1 * sin(a0 + (a1 - a0) * j / angle_count)) for j in range(angle_count, -1, -1)]
    return prism("Inlaid wedge flagstone", list(reversed(inside + outside)), .018, z,
                 "stone", "xy", .018, idx)


def make_seal():
    base = [(3.56 * cos(a * tau / 96), 3.56 * sin(a * tau / 96)) for a in range(96)]
    prism("Circular foundation of arena mosaic", base, -.038, .034, "soil", "xy", .022)
    center = [(1.048 * cos(a * tau / 72), 1.048 * sin(a * tau / 72)) for a in range(72)]
    prism("Central lunar mosaic slate", center, .025, .078, "stone", "xy", .019, 4)
    bands = ((1.075, 1.57, 14), (1.595, 2.23, 18), (2.258, 2.88, 24), (2.91, 3.54, 30))
    for row, (r0, r1, n) in enumerate(bands):
        # Break up the concentric seams with an offset in each ring.
        phase = row * .14
        for i in range(n):
            perturb = RNG.uniform(-.014, .014)
            a0 = i * tau / n + .005 + phase
            a1 = (i + 1) * tau / n - .005 + phase
            annulus_tile(r0 + perturb, r1 + perturb, a0, a1,
                         RNG.uniform(.06, .087), RNG.choice((0, 0, 1, 2, 3, 4)))
            if row == 3 and i % 5 in (0, 1):
                a = (a0 + a1) * .5
                moss_patch(3.31 * cos(a), 3.31 * sin(a), .084, .12, 5)
            if row == 3 and i % 5 == 1:
                leaves(3.47 * cos(a), 3.47 * sin(a), .093, .15, 4)
    for r, width in ((1.00, .017), (1.11, .012), (1.53, .025), (2.84, .017), (3.39, .012)):
        ring("Weathered brass inlay", (0, 0, .101), r, "gold", width)
    crescent("Moon seal center", -.06, .03, .68, .088, .114, "gold", "xy")
    diamond("Moon seal center star", .27, .21, .18, .095, .122, "gold", "xy", aspect=.72)
    for i in range(12):
        a = tau * i / 12
        r = 2.49 if i % 3 == 0 else 2.58
        w = .16 if i % 3 == 0 else .082
        verts = [(sin(a) * u + cos(a) * v, -cos(a) * u + sin(a) * v)
                 for u, v in [(0, r + w * 1.77), (w, r), (0, r - w * 1.77), (-w, r)]]
        prism("Compass-point emblem inlay", verts, .085, .112, "gold", "xy", .008)
    for i in range(6):
        a = i * tau / 6 + .39
        line("Weathered fracture", [(r * cos(a + offset), r * sin(a + offset), .105)
             for r, offset in ((3.51, 0), (3.27, -.027), (3.06, -.015), (2.76, -.044),
                                (2.58, -.03))], "soil", .013)


def lighting():
    def area(name, location, energy, hue, dimensions):
        lamp = bpy.data.lights.new(name, "AREA")
        lamp.energy = energy
        lamp.color = hue
        lamp.shape = "DISK"
        lamp.size = dimensions
        obj = bpy.data.objects.new(name, lamp)
        bpy.context.collection.objects.link(obj)
        obj.location = location
        obj.rotation_euler = (-obj.location).to_track_quat("-Z", "Y").to_euler()

    area("Warm softbox", (-4.5, -5.5, 8), 1100, (1, .78, .61), 5.2)
    area("Cool moon rim", (4, 1, 6), 970, (.51, .62, 1), 4.3)
    area("Neutral front bounce", (.3, -6, 4), 220, (.85, .81, 1), 5.2)


def frame_camera(scene, frames, include_curves=True):
    bpy.ops.object.camera_add()
    camera = bpy.context.object
    camera.name = "Gameplay sprite camera · 55° orthographic"
    scene.camera = camera
    camera.data.type = "ORTHO"
    orientation = (-CAMERA_DIRECTION).to_track_quat("-Z", "Y")
    camera.rotation_euler = orientation.to_euler()
    u = orientation @ Vector((1, 0, 0))
    v = orientation @ Vector((0, 1, 0))
    bx, by = [], []
    for frame in frames:
        scene.frame_set(frame)
        depsgraph = bpy.context.evaluated_depsgraph_get()
        for obj in scene.objects:
            if obj.type != "MESH" and (obj.type != "CURVE" or not include_curves):
                continue
            evaluated = obj.evaluated_get(depsgraph)
            for coordinate in evaluated.bound_box:
                p = evaluated.matrix_world @ Vector(coordinate)
                bx.append(p.dot(u))
                by.append(p.dot(v))
    camera.data.ortho_scale = max(max(bx) - min(bx), max(by) - min(by)) * 1.11
    camera.location = CAMERA_DIRECTION * 20 + u * ((min(bx) + max(bx)) / 2) + v * ((min(by) + max(by)) / 2)
    bpy.context.view_layer.update()
    return camera


def build(filename, maker, renders):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene = bpy.context.scene
    scene.name = "PawHero · " + filename.replace("_", " ").title()
    scene.render.engine = "CYCLES"
    scene.cycles.samples = 42
    scene.cycles.adaptive_threshold = .075
    scene.cycles.adaptive_min_samples = 10
    scene.cycles.max_bounces = 5
    scene.cycles.diffuse_bounces = 3
    scene.cycles.use_denoising = False
    scene.render.threads_mode = "FIXED"
    scene.render.threads = 1
    scene.render.image_settings.file_format = "PNG"
    scene.render.image_settings.color_mode = "RGBA"
    scene.render.film_transparent = True
    scene.render.resolution_x = RESOLUTION
    scene.render.resolution_y = RESOLUTION
    scene.render.resolution_percentage = 100
    scene.world = bpy.data.worlds.new("Moonlit ambient light")
    scene.world.use_nodes = True
    bg = scene.world.node_tree.nodes.get("Background")
    bg.inputs[0].default_value = (.39, .43, .53, 1)
    bg.inputs[1].default_value = .31
    scene.view_settings.view_transform = "AgX"
    scene.view_settings.look = "AgX - Medium High Contrast"
    create_palette()
    maker()
    lighting()
    # Surface engravings in the column are contained by the stone silhouette.
    # Frame that prop with the mesh so Blender curve bounds do not add excess space.
    camera = frame_camera(scene, [frame for _, frame in renders], include_curves=filename != "broken_column")
    anchor = world_to_camera_view(scene, camera, Vector((0, 0, 0)))
    scene.frame_end = 31 if len(renders) > 1 else 1
    for name, frame in renders:
        INFO[name + ".png"] = {
            "width": RESOLUTION, "height": RESOLUTION,
            "anchor": [round(anchor.x, 5), round(1 - anchor.y, 5)],
            "cameraElevationDeg": 55,
            "orthographicSpan": round(camera.data.ortho_scale, 5),
            "source": filename + ".blend", "frame": frame,
        }
    scene.frame_set(renders[0][1])
    scene.render.filepath = "//" + renders[0][0] + ".png"
    bpy.ops.object.select_all(action="DESELECT")
    bpy.context.view_layer.objects.active = camera
    for screen in bpy.data.screens:
        for area in screen.areas:
            if area.type == "VIEW_3D":
                area.spaces.active.region_3d.view_perspective = "CAMERA"
    bpy.context.preferences.filepaths.save_version = 0
    bpy.ops.wm.save_as_mainfile(filepath=str(OUT / (filename + ".blend")), compress=True)
    (OUT / "anchors.json").write_text(json.dumps(INFO, indent=2) + "\n", encoding="utf-8")
    for name, frame in renders:
        scene.frame_set(frame)
        scene.render.filepath = str(OUT / f"{name}.png")
        bpy.ops.render.render(write_still=True)


def main():
    build("moon_gate", make_gate, [("gate_closed", 1), ("gate_open", 31)])
    build("broken_column", make_column, [("column", 1)])
    build("ruin_wall", make_wall, [("wall", 1)])
    build("lunar_seal", make_seal, [("seal", 1)])


if __name__ == "__main__":
    main()
