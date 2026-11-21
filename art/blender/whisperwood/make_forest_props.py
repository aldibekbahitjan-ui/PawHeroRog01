"""Build editable Blender props and render PawHero RGBA sprites; Blender 4.3+.

blender -b -t 2 -P make_forest_props.py -- OUTPUT_FOLDER
"""
import json
import math
from pathlib import Path
import random
import sys

import bpy
from bpy_extras.object_utils import world_to_camera_view
from mathutils import Vector

RNG = random.Random(619705)
ROOT = Path(sys.argv[sys.argv.index("--") + 1]).resolve() if "--" in sys.argv else Path(__file__).resolve().parent
ROOT.mkdir(parents=True, exist_ok=True)
MATERIALS = {}
ELEVATION = math.radians(55)


def linear(hex_color):
    rgb = [int(hex_color[i:i + 2], 16) / 255 for i in (0, 2, 4)]
    return tuple(c / 12.92 if c < .04045 else ((c + .055) / 1.055) ** 2.4 for c in rgb)


def material(name, dark, light=None, scale=7.0, bump=.13, emissive=0, stretch=(1, 1, 1)):
    if name in MATERIALS:
        return MATERIALS[name]
    mat = bpy.data.materials.new(name)
    mat.diffuse_color = (*linear(dark), 1)
    mat.use_nodes = True
    nodes = mat.node_tree.nodes
    links = mat.node_tree.links
    bsdf = nodes.get("Principled BSDF")
    bsdf.inputs["Base Color"].default_value = mat.diffuse_color
    bsdf.inputs["Roughness"].default_value = .79
    bsdf.inputs["Specular IOR Level"].default_value = .25
    if light:
        tex = nodes.new("ShaderNodeTexNoise")
        coords = nodes.new("ShaderNodeTexCoord")
        vector = nodes.new("ShaderNodeVectorMath")
        vector.operation = "MULTIPLY"
        vector.inputs[1].default_value = stretch
        links.new(coords.outputs["Object"], vector.inputs[0])
        links.new(vector.outputs[0], tex.inputs["Vector"])
        tex.inputs["Scale"].default_value = scale
        tex.inputs["Detail"].default_value = 2.4
        tex.inputs["Roughness"].default_value = .67
        ramp = nodes.new("ShaderNodeValToRGB")
        ramp.color_ramp.elements[0].position = .24
        ramp.color_ramp.elements[0].color = mat.diffuse_color
        ramp.color_ramp.elements[1].position = .76
        ramp.color_ramp.elements[1].color = (*linear(light), 1)
        links.new(tex.outputs["Fac"], ramp.inputs["Fac"])
        links.new(ramp.outputs["Color"], bsdf.inputs["Base Color"])
        rough = nodes.new("ShaderNodeBump")
        rough.inputs["Strength"].default_value = bump
        rough.inputs["Distance"].default_value = .035
        links.new(tex.outputs["Fac"], rough.inputs["Height"])
        links.new(rough.outputs["Normal"], bsdf.inputs["Normal"])
    if emissive:
        bsdf.inputs["Emission Color"].default_value = mat.diffuse_color
        bsdf.inputs["Emission Strength"].default_value = emissive
    MATERIALS[name] = mat
    return mat


def mesh(name, vertices, faces, mat, smooth=True):
    data = bpy.data.meshes.new(name)
    data.from_pydata(vertices, [], faces)
    data.update()
    obj = bpy.data.objects.new(name, data)
    bpy.context.scene.collection.objects.link(obj)
    data.materials.append(mat)
    if smooth:
        for face in data.polygons:
            face.use_smooth = True
    return obj


def bevel(obj, width, segments=2):
    mod = obj.modifiers.new("Soft cut edges", "BEVEL")
    mod.width = width
    mod.segments = segments
    mod = obj.modifiers.new("Face normals", "WEIGHTED_NORMAL")
    mod.keep_sharp = True
    return obj


def box(name, position, scale, mat, angle=0, radius=.035):
    x, y, z = (s / 2 for s in scale)
    verts = [(-x,-y,-z), (x,-y,-z), (x,y,-z), (-x,y,-z),
             (-x,-y,z), (x,-y,z), (x,y,z), (-x,y,z)]
    obj = mesh(name, verts, [(0,3,2,1),(4,5,6,7),(0,1,5,4),(1,2,6,5),(2,3,7,6),(3,0,4,7)], mat)
    obj.location = position
    obj.rotation_euler.y = angle
    return bevel(obj, radius)


def tube(name, points, radii, mat, sides=8, ridges=False):
    verts = []
    centers = list(map(Vector, points))
    spin = RNG.uniform(0, 6.283)
    waves = [RNG.uniform(.88, 1.11) for _ in range(sides)] if ridges else [1] * sides
    for index, (center, rad) in enumerate(zip(centers, radii)):
        tangent = (centers[min(index + 1, len(centers) - 1)] - centers[max(0, index - 1)]).normalized()
        basis = tangent.cross(Vector((0, 1, 0))).normalized()
        if basis.length < .1:
            basis = tangent.cross(Vector((1, 0, 0))).normalized()
        other = tangent.cross(basis)
        for j in range(sides):
            angle = math.tau * j / sides + spin
            verts.append(center + rad * waves[j] * (math.cos(angle) * basis + math.sin(angle) * other))
    faces = [tuple(reversed(range(sides)))]
    for ring in range(len(centers) - 1):
        for j in range(sides):
            i = ring * sides + j
            k = ring * sides + (j + 1) % sides
            faces.append((i, k, k + sides, i + sides))
    faces.append(tuple(len(verts) - sides + j for j in range(sides)))
    return mesh(name, verts, faces, mat)


def blob(name, position, radius, mat, subdiv=2, roughness=.17):
    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=subdiv, radius=1, location=position)
    obj = bpy.context.object
    obj.name = name
    for v in obj.data.vertices:
        xyz = v.co.copy()
        local = math.sin(xyz.x * 9 + xyz.z * 6) * math.cos(xyz.y * 7 - xyz.z * 4)
        s = 1 + RNG.uniform(-roughness, roughness) * .3 + roughness * local
        v.co = Vector((xyz.x * radius[0] * s, xyz.y * radius[1] * s, xyz.z * radius[2] * s))
    obj.data.materials.append(mat)
    for poly in obj.data.polygons:
        poly.use_smooth = True
    return obj


def leaf(name, position, length, width, angle, mat, lift=.22, side=None):
    if side is None:
        axis = Vector((math.cos(angle), math.sin(angle), lift)).normalized()
    else:
        axis = Vector(side).normalized()
    flank = Vector((-math.sin(angle), math.cos(angle), RNG.uniform(-.23, .23))).normalized()
    anchor = Vector(position)
    up = Vector((0, 0, 1))
    coordinates = [(0, 0, 0), (.27, -.73, .02), (.56, -1, .02), (.81, -.62, -.04),
                   (1, 0, -.13), (.8, .6, -.02), (.55, .95, .04), (.25, .71, .03), (.47, 0, .12)]
    verts = [anchor + length * x * axis + width * y * flank + length * z * up
             for x, y, z in coordinates]
    faces = [(8, i, (i + 1) % 8) for i in range(8)]
    leaf_batch.setdefault(mat, []).append((verts, faces))


leaf_batch = {}


def flush_leaves():
    for mat, instances in leaf_batch.items():
        verts, faces = [], []
        for lv, lf in instances:
            faces.extend(tuple(i + len(verts) for i in f) for f in lf)
            verts.extend(lv)
        if verts:
            model = mesh(f"Foliage • {mat.name}", verts, faces, mat)
            mod = model.modifiers.new("Leaf thickness", "SOLIDIFY")
            mod.thickness = .012
    leaf_batch.clear()


def grass(x, y, z, size=.22, count=5):
    colors = [material("Fern • pine", "354840", "708562", 9),
              material("Fern • lime", "566341", "A0A768", 10),
              material("Fern • jade", "3A5B4B", "719680", 7)]
    rotation = RNG.uniform(0, math.tau)
    for index in range(count):
        angle = rotation + math.tau * index / count + RNG.uniform(-.18, .18)
        length = size * RNG.uniform(.6, 1.25)
        leaf("Grass", (x, y, z), length, length * .16, angle, RNG.choice(colors), lift=RNG.uniform(.1, 1.5))


def fungus(x, y, z, size, rose=False):
    base = material("Mushroom stem", "9C765E", "F1C79C", 15)
    cap = material("Mushroom cap • plum" if rose else "Mushroom cap • saffron",
                   "A03865" if rose else "B65729", "E8718A" if rose else "F5B569", 14)
    tube("Mushroom stalk", [(x,y,z), (x+.06*size,y,z+.57*size)], [.16*size,.11*size], base)
    blob("Mushroom bonnet", (x+.06*size, y, z+.63*size), (size*.57,size*.5,size*.22), cap)
    for angle in [1.1, 3.3, 5.4]:
        blob("Bonnet dot", (x+.06*size+math.cos(angle)*size*.24,y+math.sin(angle)*size*.22,z+.81*size),
             (size*.07,size*.066,size*.025), base)


def tree(variant):
    bark = material("Bark • mulberry", "382226", "89634C", 5, .26, stretch=(2.5, 2.5, .29))
    bark_inner = material("Bark • tawny grain", "583837", "A87758", 7, .19, stretch=(2.5, 2.5, .26))
    bark_dark = material("Bark • dark grain", "31242E", "64413A", 6, .2, stretch=(2.5, 2.5, .26))
    moss = material("Forest moss", "4C5940", "88936B", 9, .33)
    crown_palettes = [
        ("4F214C","87286C"), ("742857","BA477D"), ("893666","C75E91"),
        ("5C2E72","9D56A0"), ("683060","B33B78"), ("904768","D57699"),
    ]
    colors = [material(f"Leaf • {i + 1}", *row, scale=6.5, bump=.052)
              for i, row in enumerate(crown_palettes)]

    bend = 1 if variant == 0 else -1
    path = [(0,0,-.09), (.07*bend,-.01,.35), (-.11*bend,.11,.82),
            (-.23*bend,.18,1.34), (-.1*bend,.2,1.84), (.24*bend,.22,2.28),
            (.35*bend,.24,2.7), (.23*bend,.3,3.12)]
    radii = [.42,.33,.27,.24,.2,.16,.115,.047]
    tube("Spiral trunk", path, radii, bark, 14, True)

    for n in range(9):
        verts = []
        for i, (x, y, z) in enumerate(path[:-1]):
            radius = radii[i] * .981
            angle = n * math.tau / 9 + i * .27 + .12 * math.sin(n + i)
            verts.append((x + math.cos(angle) * radius, y + math.sin(angle) * radius, z))
        tube("Long spiral grain", verts, [.024,.026,.019,.024,.014,.011,.003],
             bark_inner if n % 3 else bark_dark, 5)

    for i in range(8):
        theta = .38 + i * math.tau / 8 + RNG.uniform(-.21, .21)
        length = RNG.uniform(.58, 1.09)
        def point(distance, height, angle):
            return (math.cos(angle) * distance, math.sin(angle) * distance, height)
        tube("Knotted roots",
             [point(.14,.27,theta), point(.38,.07,theta), point(length*.74,.015,theta+.13),
              point(length,-.025,theta+.27)], [.17,.125,.07,.021], bark, 9, True)
        if i % 2:
            p = point(length*.78,.04,theta+.14)
            grass(p[0], p[1], p[2], RNG.uniform(.22,.31))
            blob("Moss cushion", p, (.19,.12,.05), moss)
    twig_palette = [
        (-1.13, .06, 2.48, .82), (1.01,-.25, 2.58,.91), (-.60,.65, 2.91,.75),
        (.79,.5, 2.95,.73), (-.22,-.49, 2.88,.79), (.15,.1, 3.4,.83), (1.32,.09,2.76,.60),
    ] if variant == 0 else [
        (-1.05,.04,2.11,.66), (-1.28,.37,2.47,.73), (-.35,-.35,2.66,.82),
        (.65,-.08,2.55,.77), (.93,.48,2.7,.63), (-.23,.51,3.03,.75),
    ]
    for i, (x, y, z, size) in enumerate(twig_palette):
        root_index = min(6, 3 + i % 4)
        q = Vector(path[root_index])
        target = Vector((x,y,z))
        branch = [q, q.lerp(target,.31)+Vector((0,0,.03)), q.lerp(target,.62)+Vector((0,0,-.12)), target]
        tube("Spreading branch", branch, [.138,.115,.073,.022], bark, 10, True)
        for j in (-1, 1):
            base = branch[2]
            vx, vy = x-base.x, y-base.y
            side = Vector((-vy*j*.57, vx*j*.57, .33))
            tube("Forked twig", [base, base.lerp(target,.26)+side*.38, target+side], [.061,.038,.008], bark_inner, 7)
        subcrown = (size * (.98 + .08 * i % 2), size*.79, size*.52)
        # Individual overlapping leaf fans form the bulk of a crown. Small dense internal
        # clumps keep its depth opaque when viewed from above or in an alternate render.
        for k in range(4):
            ang = math.tau * k / 4 + .5*i
            pos = (x+math.cos(ang)*size*.3, y+math.sin(ang)*size*.27, z+.08 + .07*k)
            blob("Understory leaf mass", pos, (size*.52,size*.47,size*.33),
                 colors[(i + k + variant*2) % 5], 3, .18)
        for j in range(92):
            ang = RNG.uniform(0, math.tau)
            h = RNG.uniform(-.65, 1)
            r = math.sqrt(1-h*h) * RNG.uniform(.74, 1.03)
            at = (x + math.cos(ang)*r*subcrown[0]*.8, y + math.sin(ang)*r*subcrown[1]*.8, z+.18+h*subcrown[2])
            length = size * RNG.uniform(.23,.47)
            shade = (i + j % 4 + variant) % 6
            if h < .1 and j % 3:
                shade = (0, 3, 4)[j % 3]
            leaf("Lunar cherry leaf", at, length, length * RNG.uniform(.245, .42), ang + RNG.uniform(-.55,.55),
                 colors[shade], lift=RNG.uniform(-.44,.23))

    for x, y, s in [(-.52,-.30,.24), (-.58,-.49,.16), (.39,-.48,.20)]:
        fungus(x*bend, y, 0, s, i % 2 == 0)


def stone_cluster():
    colors = [material("Stone • violet slate", "414052", "8B8393", 5.4, .27),
              material("Stone • blue slate", "404C59", "79848B", 7.3, .3),
              material("Stone • old porphyry", "474051", "8A7485", 5.8, .27)]
    moss = [material("Moss • rock lichen", "515C37", "A3A873", 13, .32),
            material("Moss • damp shadow", "434D39", "7D9169", 16, .24)]
    for i, (x, y, z, sx, sy, sz) in enumerate([
            (-.26,.15,.40,.57,.41,.61), (.39,.02,.25,.48,.39,.42),
            (-.55,-.25,.15,.31,.22,.27), (.22,-.36,.11,.26,.20,.16),
            (.68,.31,.13,.25,.28,.22), (-.65,.32,.14,.21,.29,.24),
            (.1,.49,.115,.35,.24,.20)]):
        radius = (sx,sy,sz)
        obj = blob("Weather-rounded erratic", (x,y,z), radius, colors[i%3], 3, .19)
        for vertex in obj.data.vertices:
            # Broad broken facets below the moss line and a flatter top.
            v = vertex.co
            v.z = min(v.z, sz*(.79 + v.x * .18))
            v.x *= .92 + abs(v.z)*.18
        ob = bevel(obj, .015, 2)
        ob.modifiers.remove(ob.modifiers[-1])
        if i < 5:
            verts = [tuple(v.co + Vector((x,y,z))) for v in obj.data.vertices]
            faces = [tuple(p.vertices) for p in obj.data.polygons
                     if all(obj.data.vertices[n].co.z > sz*(.37 + .28 * math.sin(n*.73)) for n in p.vertices)]
            if faces:
                verts = [(a+(a-x)*.021,b+(b-y)*.021,c+.016) for a,b,c in verts]
                mat = moss[i%2]
                tuft = mesh("Lichen cap", verts, faces, mat)
                solid = tuft.modifiers.new("Moss depth", "SOLIDIFY")
                solid.thickness = .025
        for _ in range(3 if i < 2 else 1):
            grass(x+RNG.uniform(-.28,.28), y-RNG.uniform(.23,.42), .012, RNG.uniform(.13,.36))
    rune = material("Quiet carved jade", "728C6C", emissive=.22)
    # Place the spiral against the tilted front of the main boulder.
    points = []
    for i in range(29):
        t = i / 28
        a = t*math.tau*1.25
        r = .018+.13*t
        dx, dz = r*math.cos(a), r*math.sin(a)
        points.append((-.25+dx, -.26+dx*dx*.2+dz*.23, .48+dz))
    tube("Old trail rune", points, [.016]*len(points), rune, 6)
    for x,y,s in [(.58,-.34,.17), (.69,-.42,.12),(-.65,-.33,.13)]:
        fungus(x,y,0,s,True)


def amber_lantern(x, y, z, size=1):
    steel = material("Lantern • bronze", "504136", "A4744A", 12)
    glass = material("Lantern • amber light", "FFB24B", emissive=.82)
    gold = material("Lantern • worn brass", "8C623A", "BE9259", 9)
    for dx in (-.10,.10):
        for dy in (-.10,.10):
            box("Lantern mullion", (x+dx*size,y+dy*size,z), (.033*size,.033*size,.33*size), steel, radius=.008)
    box("Lantern amber glass", (x,y,z), (.172*size,.172*size,.27*size), glass, radius=.016)
    box("Lantern foot", (x,y,z-.18*size), (.27*size,.27*size,.065*size), steel, radius=.019)
    box("Lantern eave", (x,y,z+.17*size), (.285*size,.285*size,.054*size), gold, radius=.016)
    box("Lantern cap", (x,y,z+.198*size), (.18*size,.18*size,.032*size), steel, radius=.010)
    blob("Lantern cap button", (x,y,z+.225*size), (.049*size,.047*size,.05*size), gold)


def bridge():
    wood = [material("Bridge plank • " + str(i + 1), dark, light, 6.5, .23, stretch=(.33,2.4,1.2))
            for i,(dark,light) in enumerate([("673E33","B28366"),("7E4A36","C79A72"),("774F3B","AF8967"),
                                            ("583B31","A97858"),("845436","BC9869")])]
    beam = material("Bridge • aged oak", "4E322B", "976B4E", 7, .18, stretch=(.30,2.6,1.1))
    beam_grain = material("Bridge • worn corners", "8D6744", "B69A6E", 12, .15)
    iron = material("Bridge iron pegs", "514137", "88715C", 11)
    stone = material("Bridge • weathered stones", "514A58", "8C7E85", 9, .24)
    moss = material("Bridge • roadside moss", "495C3D", "899669", 14, .2)
    rope = material("Bridge • hemp cord", "6A523A", "C4AC78", 15)
    run = 1.74
    def deck(x):
        return .14 + .46 * max(0, 1 - (x / run)**2)
    planks = 16
    for i in range(planks):
        x = -run + (2 * run) * (i + .5) / planks
        slope = -.92*x / run**2
        w = (2*run/planks) * .965
        y = RNG.uniform(-.027,.022)
        box("Individual rounded plank", (x, y, deck(x)), (w,1.47+RNG.uniform(-.07,.06),.13),
                    wood[i % 5], -math.atan(slope), .027)
        for side_y in (-.61,.61):
            blob("Black iron nail", (x,side_y,deck(x)+.066), (.034,.026,.012), iron, 1, .04)
        for grain in range(2):
            xx = x + RNG.uniform(-.062, .062)
            yp = RNG.uniform(-.52,.23)
            z = deck(xx)+.066
            tube("Weathered plank grain", [(xx,yp,z),(xx+.016,yp+.12,z),(xx-.007,yp+.23,z)],
                 [.004,.008,.001], beam if (i+grain) % 4 else beam_grain, 5)
    for y in (-.70,.70):
        xpoints = [-run + (2*run)*j/24 for j in range(25)]
        tube("Curved supporting stringer", [(x,y,deck(x)-.093) for x in xpoints], [.107]*25, beam, 9)
        tube("Arched railing", [(x,y,deck(x)+.34) for x in xpoints], [.071]*25, beam, 8)
        tube("Hand-polished railing crest", [(x,y-.009,deck(x)+.397) for x in xpoints],
             [.019]*25, beam_grain, 6)
        for i, x in enumerate((-1.64,-.88,.01,.88,1.64)):
            top = .58 if abs(x)>1.5 else .42
            height = top + .44
            box("Carved rail post", (x,y,deck(x)+(top-.44)*.5), (.17,.19,height), beam,
                RNG.uniform(-.04,.04), .041)
            box("Rail post cap", (x,y,deck(x)+top), (.22,.23,.10), beam_grain, radius=.032)
            for k in range(3 if abs(x)>1 else 2):
                zz = deck(x)+.085+k*.036
                pts = [(x+.102*math.cos(math.tau*j/12),y+.109*math.sin(math.tau*j/12),zz+.027*j/12) for j in range(13)]
                tube("Wrapped cord", pts, [.017]*13, rope, 6)
            if abs(x)>1.5:
                for a in (-1, 1):
                    blob("Abutment rubble", (x+.12*a,y+.09*math.copysign(1,y),.047),
                         (.28,.19,.13), stone, 2, .21)
                grass(x+.27*math.copysign(1,x),y+.11*math.copysign(1,y),.035,.27)
                blob("Footing lichen", (x+.14*math.copysign(1,x),y+.10*math.copysign(1,y),.14), (.17,.10,.04), moss)
                # Diagonally opposite lanterns expose the clear tread in the preview.
                if x*y > 0:
                    amber_lantern(x,y+.20*math.copysign(1,y),deck(x)+.63, .90)
                    tube("Lantern bracket",[(x,y,deck(x)+.59),(x,y+.22*math.copysign(1,y),deck(x)+.86),
                                             (x,y+.20*math.copysign(1,y),deck(x)+.85)],[.033,.032,.02],iron)
    for x in (-1.68,1.68):
        box("Stone footing below entry", (x,0,.03), (.34,1.56,.13), stone, radius=.061)
    return


def point_light(name, at, color, energy, size):
    data = bpy.data.lights.new(name, "AREA")
    data.energy = energy
    data.color = linear(color)
    data.shape = "DISK"
    data.size = size
    obj = bpy.data.objects.new(name, data)
    bpy.context.scene.collection.objects.link(obj)
    obj.location = at
    obj.rotation_euler = (Vector((0, 0, .9)) - obj.location).to_track_quat("-Z", "Y").to_euler()


def new_scene(title):
    scene = bpy.data.scenes.new(title)
    bpy.context.window.scene = scene
    scene.render.engine = "CYCLES"
    scene.cycles.samples = 56
    scene.cycles.use_denoising = False
    scene.cycles.max_bounces = 4
    scene.cycles.diffuse_bounces = 2
    scene.cycles.glossy_bounces = 2
    scene.render.film_transparent = True
    scene.render.resolution_x = 480
    scene.render.resolution_y = 480
    scene.render.resolution_percentage = 100
    scene.render.threads_mode = "FIXED"
    scene.render.threads = 2
    scene.render.image_settings.file_format = "PNG"
    scene.render.image_settings.color_mode = "RGBA"
    scene.render.image_settings.color_depth = "8"
    scene.view_settings.view_transform = "AgX"
    scene.view_settings.look = "AgX - Medium High Contrast"
    scene.view_settings.exposure = .29
    world = bpy.data.worlds.new("Diffuse night sky")
    world.use_nodes = True
    world.node_tree.nodes["Background"].inputs[0].default_value = (*linear("ADB7E1"), 1)
    world.node_tree.nodes["Background"].inputs[1].default_value = .49
    scene.world = world
    return scene


def frame_scene(scene, name):
    # All scenes use identical key-to-fill ratio and orthographic camera. Camera XY is
    # fitted in view-space so the sprite can be anchored to the true 3D ground point.
    camera_data = bpy.data.cameras.new("55° orthographic asset camera")
    camera_data.type = "ORTHO"
    camera = bpy.data.objects.new("Sprite camera", camera_data)
    scene.collection.objects.link(camera)
    scene.camera = camera
    distance = 14
    camera.location = (0, -distance * math.cos(ELEVATION), distance * math.sin(ELEVATION))
    camera.rotation_euler = ((-camera.location).to_track_quat("-Z","Y")).to_euler()
    axis_x, axis_y, _ = [camera.rotation_euler.to_matrix().col[i] for i in range(3)]
    bpy.context.view_layer.update()
    corners = [obj.matrix_world @ Vector(corner) for obj in scene.objects if obj.type == "MESH"
               for corner in obj.bound_box]
    px = [axis_x.dot(p) for p in corners]
    py = [axis_y.dot(p) for p in corners]
    scale = max(max(px) - min(px), max(py) - min(py)) * 1.06
    camera_data.ortho_scale = scale
    camera.location += axis_x*((max(px) + min(px))/2) + axis_y*((max(py)+min(py))/2)
    bpy.context.view_layer.update()
    anchor = world_to_camera_view(scene,camera,Vector((0,0,0)))
    point_light("Soft warm moon key", (-4,-5,8), "FFE0CA", 880, 5)
    point_light("Blue ambient fill", (5,-1,4), "BCCCF6", 440, 6)
    point_light("Violet rim", (-.5,5,6), "E4BAEF", 800, 4)
    scene.render.filepath = f"//{name}.png"
    return {"width":480,"height":480,
            "ground_anchor":[round(anchor.x,5),round(1-anchor.y,5)],
            "orthographic_scale":round(scale,5)}


def main():
    bpy.context.preferences.filepaths.save_version = 0
    old_scenes = list(bpy.data.scenes)
    models = [
        ("forest_tree", "Tree • Elder Whisperleaf", lambda: tree(0)),
        ("forest_tree_alt", "Tree • Twin Whisperleaf", lambda: tree(1)),
        ("forest_rocks", "Rocks • Trail rune and boulders", stone_cluster),
        ("forest_bridge", "Bridge • Lantern crossing", bridge),
    ]
    items = {}
    scenes = []
    for filename, title, build in models:
        scene = new_scene(title)
        scenes.append(scene)
        build()
        flush_leaves()
        items[filename] = frame_scene(scene,filename)
    for scene in old_scenes:
        bpy.data.scenes.remove(scene)
    bpy.context.window.scene = scenes[0]
    bpy.ops.wm.save_as_mainfile(filepath=str(ROOT/"pawhero_forest_props.blend"), compress=True)
    (ROOT/"forest_prop_anchors.json").write_text(json.dumps(items,indent=2)+"\n")
    for scene in scenes:
        bpy.context.window.scene = scene
        bpy.ops.render.render(write_still=True)


if __name__ == "__main__":
    main()
