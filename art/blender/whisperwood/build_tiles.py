"""Build and render the three repeatable PawHero ground materials in Blender.

blender -b -t 2 --python build_tiles.py -- --output . --size 384
"""
import argparse
import math
from pathlib import Path
import random
import sys

import bpy

PERIOD = 8.0
HALF = PERIOD / 2


def srgb(hex_color):
    value = hex_color.removeprefix('#')
    channels = [int(value[i:i+2], 16) / 255 for i in (0, 2, 4)]
    return tuple(c / 12.92 if c <= .04045 else ((c + .055) / 1.055) ** 2.4 for c in channels)


def texture_coords(tree):
    """Fold two world coordinates onto circles for a fully periodic noise texture."""
    geometry = tree.nodes.new('ShaderNodeNewGeometry')
    xy = tree.nodes.new('ShaderNodeSeparateXYZ')
    tree.links.new(geometry.outputs['Position'], xy.inputs[0])
    circle = []
    for axis in ('X', 'Y'):
        phase = tree.nodes.new('ShaderNodeMath')
        phase.operation = 'MULTIPLY'
        phase.inputs[1].default_value = 2 * math.pi / PERIOD
        tree.links.new(xy.outputs[axis], phase.inputs[0])
        for fn in ('COSINE', 'SINE'):
            operation = tree.nodes.new('ShaderNodeMath')
            operation.operation = fn
            tree.links.new(phase.outputs[0], operation.inputs[0])
            circle.append(operation.outputs[0])
    combo = tree.nodes.new('ShaderNodeCombineXYZ')
    for socket, part in zip(combo.inputs, circle):
        tree.links.new(part, socket)
    return combo.outputs[0], circle[3]


def weathered(name, colors, scale, detail_scale, bump, periodic=False):
    material = bpy.data.materials.new(name)
    material.diffuse_color = (*srgb(colors[len(colors)//2]), 1)
    material.use_nodes = True
    tree = material.node_tree
    shader = tree.nodes.get('Principled BSDF')
    shader.inputs['Roughness'].default_value = .89
    shader.inputs['Specular IOR Level'].default_value = .22
    if periodic:
        coords, fourth = texture_coords(tree)
    else:
        coords = tree.nodes.new('ShaderNodeTexCoord').outputs['Generated']
    base_noise = tree.nodes.new('ShaderNodeTexNoise')
    base_noise.inputs['Scale'].default_value = scale
    base_noise.inputs['Detail'].default_value = 3.1
    base_noise.inputs['Roughness'].default_value = .65
    bump_noise = tree.nodes.new('ShaderNodeTexNoise')
    bump_noise.inputs['Scale'].default_value = detail_scale
    bump_noise.inputs['Detail'].default_value = 2.3
    for noise in (base_noise, bump_noise):
        if periodic:
            noise.noise_dimensions = '4D'
            tree.links.new(fourth, noise.inputs['W'])
        tree.links.new(coords, noise.inputs['Vector'])
    ramp = tree.nodes.new('ShaderNodeValToRGB')
    stops = [ramp.color_ramp.elements[0], ramp.color_ramp.elements[1]]
    count = len(colors)
    if count > 2:
        stops[1:1] = [ramp.color_ramp.elements.new(i / (count - 1)) for i in range(1, count - 1)]
    for index, (stop, color) in enumerate(zip(stops, colors)):
        stop.position = .21 + index * .59 / (count - 1)
        stop.color = (*srgb(color), 1)
    tree.links.new(base_noise.outputs['Fac'], ramp.inputs['Fac'])
    tree.links.new(ramp.outputs['Color'], shader.inputs['Base Color'])
    relief = tree.nodes.new('ShaderNodeBump')
    relief.inputs['Strength'].default_value = .3
    relief.inputs['Distance'].default_value = bump
    tree.links.new(bump_noise.outputs['Fac'], relief.inputs['Height'])
    tree.links.new(relief.outputs[0], shader.inputs['Normal'])
    return material


def color_mat(name, hex_color):
    mat = bpy.data.materials.new(name)
    mat.diffuse_color = (*srgb(hex_color), 1)
    mat.use_nodes = True
    shader = mat.node_tree.nodes.get('Principled BSDF')
    shader.inputs['Base Color'].default_value = mat.diffuse_color
    shader.inputs['Roughness'].default_value = .91
    shader.inputs['Specular IOR Level'].default_value = .18
    return mat


class DetailMesh:
    """Use a mesh per layer to keep scattered fine details editable and inexpensive."""
    def __init__(self, materials):
        self.verts = []
        self.faces = []
        self.indices = []
        self.materials = materials

    def polygon(self, vertices, faces, material_indices):
        start = len(self.verts)
        self.verts.extend(vertices)
        self.faces.extend(tuple(start + index for index in face) for face in faces)
        self.indices.extend(material_indices)

    def leaf(self, x, y, z, length, width, angle, material, raised=.13):
        dx, dy = math.cos(angle), math.sin(angle)
        points = [
            (0, 0, 0), (.33, .48, .35), (.68, .42, .7), (1, 0, .95),
            (.68, -.42, .7), (.33, -.48, .35), (.49, 0, 1),
        ]
        for px, py in periodic_positions(x, y, length + width):
            verts = [(px + u * length * dx - v * width * dy,
                      py + u * length * dy + v * width * dx, z + h * raised)
                     for u, v, h in points]
            faces = [(i, 6, (i + 1) % 6) for i in range(6)]
            self.polygon(verts, faces, [material] * len(faces))

    def moss(self, x, y, z, size, height, angle, material, rng):
        points = []
        sides = 7
        for i in range(sides):
            phi = angle + i * math.tau / sides
            radius = size * rng.uniform(.72, 1.23)
            points.append((math.cos(phi) * radius, math.sin(phi) * radius, rng.uniform(.02, .26) * height))
        for px, py in periodic_positions(x, y, size * 1.3):
            verts = [(px + dx, py + dy, z + dz) for dx, dy, dz in points]
            verts.append((px + size * .14, py, z + height))
            faces = [(i, (i + 1) % sides, sides) for i in range(sides)]
            self.polygon(verts, faces, [material] * sides)

    def finish(self, name, scene):
        mesh = bpy.data.meshes.new(name)
        mesh.from_pydata(self.verts, [], self.faces)
        mesh.update()
        for mat in self.materials:
            mesh.materials.append(mat)
        for polygon, mat_index in zip(mesh.polygons, self.indices):
            polygon.material_index = mat_index
            polygon.use_smooth = True
        obj = bpy.data.objects.new(name, mesh)
        scene.collection.objects.link(obj)
        return obj


def periodic_positions(x, y, radius):
    """Collect matching copies on opposite edges, without wasting interior geometry."""
    radius += .3  # include shadows from geometry just beyond the tile
    x_offsets = [0]
    y_offsets = [0]
    if x - radius < -HALF:
        x_offsets.append(PERIOD)
    if x + radius > HALF:
        x_offsets.append(-PERIOD)
    if y - radius < -HALF:
        y_offsets.append(PERIOD)
    if y + radius > HALF:
        y_offsets.append(-PERIOD)
    return [(x + dx, y + dy) for dx in x_offsets for dy in y_offsets]


def link_shape(scene, name, vertices, faces, mat, bevel=0):
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(vertices, [], faces)
    mesh.update()
    obj = bpy.data.objects.new(name, mesh)
    scene.collection.objects.link(obj)
    mesh.materials.append(mat)
    if bevel > 0:
        edge = obj.modifiers.new('Rounded chipped edges', 'BEVEL')
        edge.width = bevel
        edge.segments = 3
        edge.limit_method = 'ANGLE'
        normal = obj.modifiers.new('Flat slate face normals', 'WEIGHTED_NORMAL')
        normal.keep_sharp = True
    return obj


def slab(scene, name, center, points, low, high, mat, bevel, rng, wrap=True):
    levels = [rng.uniform(-.025, .028) for _ in points]
    radius = max(max(abs(x), abs(y)) for x, y in points)
    copies = periodic_positions(*center, radius) if wrap else [center]
    for copy, (x, y) in enumerate(copies):
        vertices = [(x + dx, y + dy, low) for dx, dy in points]
        vertices += [(x + dx, y + dy, high + dz) for (dx, dy), dz in zip(points, levels)]
        count = len(points)
        faces = [tuple(reversed(range(count))), tuple(range(count, count * 2))]
        faces += [(i, j, j+count, i+count) for i in range(count) for j in [(i+1) % count]]
        link_shape(scene, f'{name} {copy + 1}', vertices, faces, mat, bevel)


def clip_polygon(points, normal, limit):
    result = []
    nx, ny = normal
    for a, b in zip(points, points[1:] + points[:1]):
        dr_a = a[0] * nx + a[1] * ny - limit
        dr_b = b[0] * nx + b[1] * ny - limit
        if dr_a <= 0:
            result.append(a)
        if (dr_a <= 0) != (dr_b <= 0):
            t = dr_a / (dr_a - dr_b)
            result.append((a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t))
    return result


def slate_field(scene, rng, materials, count, arena):
    """Generate a periodic irregular masonry lattice, with beveled stone geometry."""
    spacing = PERIOD / count
    stagger = spacing * (.34 if arena else .10)
    jitter = spacing * (.15 if arena else .33)
    cells = [(spacing * (col+.5) - HALF + (stagger if row % 2 else -stagger) + rng.uniform(-jitter, jitter),
              spacing * (row+.5) - HALF + rng.uniform(-jitter, jitter))
             for row in range(count) for col in range(count)]
    neighbors = [(x + dx, y + dy) for x, y in cells for dx in (-PERIOD, 0, PERIOD) for dy in (-PERIOD, 0, PERIOD)]
    for i, (x, y) in enumerate(cells):
        points = [(-2, -2), (2, -2), (2, 2), (-2, 2)]
        shrinkage = rng.uniform(.83, .93) if not arena else rng.uniform(.87, .95)
        for px, py in neighbors:
            nx, ny = px - x, py - y
            distance_squared = nx * nx + ny * ny
            if .0001 < distance_squared < 17:
                points = clip_polygon(points, (nx, ny), distance_squared / 2)
        points = [(a * shrinkage, b * shrinkage) for a, b in points]
        if len(points) >= 3 and (arena or rng.random() > .045):
            height = rng.uniform(.10, .185)
            slab(scene, f'Weathered flagstone {i + 1}', (x, y), points, -.044,
                 height, rng.choice(materials), rng.uniform(.064, .093), rng)


def new_scene(name, size):
    scene = bpy.data.scenes.new(name)
    scene.render.engine = 'CYCLES'
    scene.render.threads_mode = 'FIXED'
    scene.render.threads = 2
    scene.cycles.samples = 38
    scene.cycles.use_denoising = False
    scene.cycles.max_bounces = 4
    scene.cycles.diffuse_bounces = 2
    scene.render.resolution_x = scene.render.resolution_y = size
    scene.render.resolution_percentage = 100
    scene.render.image_settings.file_format = 'PNG'
    scene.render.image_settings.color_mode = 'RGB'
    scene.render.film_transparent = False
    scene.view_settings.view_transform = 'AgX'
    scene.view_settings.look = 'AgX - Medium High Contrast'
    scene.view_settings.exposure = -.17
    world = bpy.data.worlds.new('Cool ambient sky')
    world.use_nodes = True
    sky = world.node_tree.nodes.get('Background')
    sky.inputs[0].default_value = (.54, .67, .86, 1)
    sky.inputs[1].default_value = .52
    scene.world = world
    cam_data = bpy.data.cameras.new('Orthographic tile camera')
    cam = bpy.data.objects.new('Orthographic tile camera', cam_data)
    scene.collection.objects.link(cam)
    cam.location = (0, 0, 12)
    cam_data.type = 'ORTHO'
    cam_data.ortho_scale = PERIOD
    scene.camera = cam
    light_data = bpy.data.lights.new('Soft moon key', type='SUN')
    light_data.color = (1, .92, .86)
    light_data.energy = 2.0
    light_data.angle = .33
    light = bpy.data.objects.new('Soft moon key', light_data)
    scene.collection.objects.link(light)
    light.rotation_euler = (.43, -.39, -.12)
    return scene


def make_ground(scene, mode, rng):
    arena = mode == 'arena'
    path = mode == 'path'
    base = weathered(
        'Dark soil between stones' if arena or path else 'Leaf mould and quiet moss',
        ('232A26', '323B34', '44524A', '576257') if arena else
        ('253029', '354437', '4B5946', '667054') if path else
        ('293B35', '364B3F', '4D5D44', '647354', '76805E'),
        1.36 if not (arena or path) else 2.6, 27, .12 if not (arena or path) else .075,
        periodic=True,
    )
    link_shape(scene, 'Continuous repeatable earth', [(-13, -13, 0), (13, -13, 0), (13, 13, 0), (-13, 13, 0)],
               [(0, 1, 2, 3)], base)

    moss_colors = ('364A38', '40503A', '515F40', '5C6646', '657755', '77805A')
    leaf_colors = ('42624C', '527451', '5F7B55', '6D8159', '6B6554', '755863', '815869')
    moss_mats = [color_mat(f'Moss {color}', color) for color in moss_colors]
    leaf_mats = [color_mat(f'Leaf {color}', color) for color in leaf_colors]
    details = DetailMesh(moss_mats + leaf_mats)
    for patch in range(72 if not arena else 43):
        x, y = rng.uniform(-HALF, HALF), rng.uniform(-HALF, HALF)
        radius = rng.uniform(.13, .37)
        for _ in range(rng.randint(6, 13)):
            angle, offset = rng.uniform(0, 2*math.pi), rng.uniform(0, radius)
            px, py = x + math.cos(angle) * offset, y + math.sin(angle) * offset
            sz = rng.uniform(.033, .11)
            details.moss(px, py, -.008, sz, rng.uniform(.026, .055), angle, rng.randrange(len(moss_mats)), rng)
        if not (arena or path) and patch % 3 == 0:
            angle = rng.uniform(0, math.tau)
            for blade in range(rng.randint(3, 6)):
                details.leaf(x, y, .003, rng.uniform(.087, .21), rng.uniform(.038, .076),
                             angle + blade * 1.2, len(moss_mats) + rng.randrange(4), rng.uniform(.037, .104))
    for i in range(32 if not arena else 16):
        x, y = rng.uniform(-HALF, HALF), rng.uniform(-HALF, HALF)
        details.leaf(x, y, .014, rng.uniform(.07, .14), rng.uniform(.055, .11), rng.uniform(0, math.tau),
                     len(moss_mats) + rng.randrange(4, 7), rng.uniform(.009, .04))
    details.finish('Hand-shaped moss tufts and leaf scatter', scene)
    if arena or path:
        swatches = [
            ('3E3D51', '59596D', '787484'), ('444253', '626173', '817E8F'),
            ('464251', '646174', '8E8594'), ('484857', '646575', '828293'),
            ('3E4651', '555E69', '778794'),
        ] if arena else [
            ('4E414E', '746775', '9D9099'), ('534653', '786C75', '9D8F91'),
            ('494452', '706878', '9890A0'), ('454252', '666071', '898498'),
            ('51505B', '73707C', '959099'), ('56504E', '7F7472', 'A4988C'),
        ]
        materials = [weathered(f'Weathered slate {i + 1}', colors, 2.1, 23, .13)
                     for i, colors in enumerate(swatches)]
        slate_field(scene, rng, materials, 7 if arena else 6, arena)
    else:
        stone = weathered('Purple and blue shale flecks', ('30383F', '474853', '6B6872'), 3, 18, .08)
        for i in range(20):
            x, y = rng.uniform(-HALF, HALF), rng.uniform(-HALF, HALF)
            radius = rng.uniform(.04, .115)
            points = [(math.cos(i * math.tau / 7) * radius * rng.uniform(.75, 1.15),
                       math.sin(i * math.tau / 7) * radius * rng.uniform(.68, 1.12)) for i in range(7)]
            slab(scene, 'Small weathered pebble', (x, y), points, -.02, radius * .56, stone, .024, rng)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', type=Path, default=Path('.'))
    parser.add_argument('--size', type=int, default=384)
    parser.add_argument('--only', choices=('forest_floor', 'forest_path', 'arena_floor'))
    argv = sys.argv[sys.argv.index('--')+1:] if '--' in sys.argv else []
    args = parser.parse_args(argv)
    out = args.output.resolve()
    out.mkdir(parents=True, exist_ok=True)
    original = bpy.context.window.scene
    scenes = []
    for i, (filename, mode) in enumerate((('forest_floor', 'forest'), ('forest_path', 'path'), ('arena_floor', 'arena'))):
        if args.only and args.only != filename:
            continue
        scene = new_scene(filename, args.size)
        scenes.append(scene)
        make_ground(scene, mode, random.Random(25311 + i * 4325))
        scene.render.filepath = f'//{filename}.png'
    bpy.context.window.scene = scenes[0]
    bpy.data.scenes.remove(original)
    bpy.ops.wm.save_as_mainfile(filepath=str(out / 'whisperwood_ground.blend'))
    for scene in scenes:
        bpy.context.window.scene = scene
        bpy.ops.render.render(write_still=True)


if __name__ == '__main__':
    main()
