"""Model the grinder dial wheel and render its image layers.

Run with Blender 4.5 LTS (see README.md beside this file):

    blender -b --factory-startup -P tools/grinder-wheel/render_wheel.py -- --out <folder>

Each finish gets a fixed body layer: the disc, knurled bezel, hub, lighting and
shadow, cropped to the half of the wheel the dialog shows. The tick marks are a
separate full ring, which the app turns. Everything in the body repeats every
3 degrees (one tick), so it is correct at every setting without turning.

Units: the wheel's outer radius is 1. Screen left is -X and screen up is +Y.
"""

import argparse
import math
import os
import sys

import bpy
import numpy as np
from mathutils import Vector

# ---------------------------------------------------------------- framing ---

BODY_X = (-1.2, 0.05)   # the body image's extent, in wheel radii from the centre
BODY_Y = (-1.2, 1.2)
RING_HALF = 0.93        # the ring image is a square of this half-width

# --------------------------------------------------------------- geometry ---

TICKS = 120             # ticks a turn: one tick turns the wheel 3 degrees
KNURLS = 240            # must be a multiple of TICKS, so the knurl repeats every tick
KNURL_ROWS = 4
KNURL_DEPTH = 0.010
COLUMNS = KNURLS * 12   # mesh columns around the wheel

BEZEL_OUT = (1.0, 0.060)
BEZEL_IN = (0.915, 0.115)
BAND_OUT, BAND_IN, BAND_Z = 0.900, 0.790, 0.104
FACE_OUT, FACE_IN = 0.770, 0.400
HUB_R = 0.365

TICK_OUT = 0.888
TICK_MAJOR_IN, TICK_MINOR_IN = 0.806, 0.848
TICK_MAJOR_HALF, TICK_MINOR_HALF = 0.0055, 0.0036
TICK_DEPTH = 0.006

# Material slots
BEZEL, POLISH, BRUSHED, GROOVE, UNDER, HUBTOP = range(6)


def body_profile():
    """The wheel's cross-section as a closed loop of (radius, height, slot, knurl row).

    The loop runs anticlockwise with radius to the right, so faces point outward.
    """
    p = [(HUB_R, 0.0, UNDER, None), (1.0, 0.0, UNDER, None)]
    rows = KNURL_ROWS * 10
    for i in range(rows + 1):
        s = i / rows
        r = BEZEL_OUT[0] + (BEZEL_IN[0] - BEZEL_OUT[0]) * s
        z = BEZEL_OUT[1] + (BEZEL_IN[1] - BEZEL_OUT[1]) * s
        p.append((r, z, BEZEL if i < rows else POLISH, s))
    p += [
        (0.905, 0.115, POLISH, None),
        (BAND_OUT, 0.110, POLISH, None),
        (BAND_OUT, BAND_Z, BRUSHED, None),
        (BAND_IN, BAND_Z, POLISH, None),
        (0.787, 0.094, GROOVE, None),
        (0.773, 0.094, POLISH, None),
    ]
    rows = 12
    for i in range(rows + 1):  # the face is a shallow dish
        s = i / rows
        r = FACE_OUT + (FACE_IN - FACE_OUT) * s
        z = 0.092 + 0.012 * (1 - s) ** 2
        p.append((r, z, BRUSHED if i < rows else POLISH, None))
    p += [(0.395, 0.080, GROOVE, None), (HUB_R, 0.080, UNDER, None)]
    return p


def hub_profile():
    p = [(1e-5, 0.0, UNDER, None), (HUB_R - 0.0005, 0.0, UNDER, None),
         (HUB_R - 0.0005, 0.135, POLISH, None)]
    rows = 10
    for i in range(rows + 1):  # a slightly domed top
        s = i / rows
        r = 0.335 + (0.060 - 0.335) * s
        z = 0.158 + 0.006 * (1 - (1 - s) ** 2)
        p.append((r, z, HUBTOP if i < rows else POLISH, None))
    p += [(0.045, 0.152, POLISH, None), (1e-5, 0.152, UNDER, None)]
    return p


def knurl(theta, s):
    """Diamond knurl: how far the bezel is cut in at angle theta, row position s (0..1)."""
    u = KNURLS * theta / (2 * math.pi)
    v = KNURL_ROWS * s
    tri = lambda x: 1 - np.abs(2 * (x - np.floor(x)) - 1)
    peak = np.minimum(np.minimum(tri(u + v), tri(u - v)) / 0.7, 1.0)
    edge = np.clip(min(s, 1 - s) / 0.06, 0, 1)
    return -KNURL_DEPTH * edge * (1 - peak)


def revolve(name, profile, materials):
    """Spin a closed profile around Z into a mesh object."""
    m, n = len(profile), COLUMNS
    theta = np.arange(n) * (2 * math.pi / n)
    r = np.array([q[0] for q in profile])
    z = np.array([q[1] for q in profile])
    rr = np.repeat(r[:, None], n, axis=1)
    zz = np.repeat(z[:, None], n, axis=1)
    for i, (_, _, _, s) in enumerate(profile):
        if s is None:
            continue
        dr, dz = BEZEL_IN[0] - BEZEL_OUT[0], BEZEL_IN[1] - BEZEL_OUT[1]
        length = math.hypot(dr, dz)
        h = knurl(theta, s)
        rr[i] += dz / length * h
        zz[i] += -dr / length * h
    verts = np.stack([rr * np.cos(theta), rr * np.sin(theta), zz], axis=-1).reshape(-1, 3)
    i0 = np.arange(m)[:, None] * n
    i1 = ((np.arange(m) + 1) % m)[:, None] * n
    j0 = np.arange(n)[None, :]
    j1 = (j0 + 1) % n
    faces = np.stack([i0 + j0, i0 + j1, i1 + j1, i1 + j0], axis=-1).reshape(-1, 4)
    slots = np.repeat(np.array([q[2] for q in profile]), n)
    return make_object(name, verts, faces, slots, materials)


def make_object(name, verts, faces, slots, materials):
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(verts.tolist(), [], faces.tolist())
    for material in materials:
        mesh.materials.append(material)
    mesh.polygons.foreach_set("material_index", slots.astype(np.int32))
    mesh.polygons.foreach_set("use_smooth", np.ones(len(faces), dtype=bool))
    mesh.update()
    mesh.set_sharp_from_angle(angle=math.radians(24))
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.scene.collection.objects.link(obj)
    return obj


def tick_band(metal, paint):
    """The tick band with its 120 engraved marks, as a height field."""
    per_tick = 40
    n = TICKS * per_tick
    rows = 64
    theta = np.arange(n) * (2 * math.pi / n)
    r = np.linspace(BAND_IN, BAND_OUT, rows)
    rr, tt = np.meshgrid(r, theta, indexing="ij")
    pitch = 2 * math.pi / TICKS
    k = np.round(tt / pitch)
    major = (k % 5) == 0
    half = np.where(major, TICK_MAJOR_HALF, TICK_MINOR_HALF)
    inner = np.where(major, TICK_MAJOR_IN, TICK_MINOR_IN) + half
    outer = TICK_OUT - half
    across = (tt - k * pitch) * rr
    along = np.maximum(np.maximum(inner - rr, rr - outer), 0)
    dist = np.hypot(across, along)
    wall, lip = 0.0015, 0.003
    depth = np.where(
        dist < half, TICK_DEPTH,
        np.where(dist < half + wall,
                 0.0012 + (TICK_DEPTH - 0.0012) * (half + wall - dist) / wall,
                 0.0012 * np.clip((half + wall + lip - dist) / lip, 0, 1)))
    zz = BAND_Z - depth
    verts = np.stack([rr * np.cos(tt), rr * np.sin(tt), zz], axis=-1).reshape(-1, 3)
    i0 = np.arange(rows - 1)[:, None] * n
    j0 = np.arange(n)[None, :]
    j1 = (j0 + 1) % n
    faces = np.stack([i0 + j0, i0 + n + j0, i0 + n + j1, i0 + j1], axis=-1).reshape(-1, 4)
    deep = (depth[:-1] + depth[1:] + np.roll(depth, -1, axis=1)[:-1] + np.roll(depth, -1, axis=1)[1:]) / 4
    slots = (deep > 0.45 * TICK_DEPTH).astype(np.int32).reshape(-1)
    return make_object("TickBand", verts, faces, slots, [metal, paint])


# -------------------------------------------------------------- materials ---

def principled(name, **inputs):
    material = bpy.data.materials.new(name)
    material.use_nodes = True
    shader = material.node_tree.nodes["Principled BSDF"]
    for key, value in inputs.items():
        shader.inputs[key].default_value = value
    return material


def metal(name, color, roughness):
    return principled(name, **{"Base Color": (*color, 1), "Metallic": 1.0, "Roughness": roughness})


def brushed(name, color, roughness, anisotropy, grain):
    """Metal brushed in circles around the wheel's axis, as a lathe leaves it."""
    material = metal(name, color, roughness)
    tree = material.node_tree
    nodes, links = tree.nodes, tree.links
    shader = nodes["Principled BSDF"]
    shader.inputs["Anisotropic"].default_value = anisotropy
    shader.inputs["Anisotropic Rotation"].default_value = 0.25  # stretch highlights along the radius
    tangent = nodes.new("ShaderNodeTangent")
    tangent.direction_type = "RADIAL"
    tangent.axis = "Z"
    links.new(tangent.outputs["Tangent"], shader.inputs["Tangent"])

    coords = nodes.new("ShaderNodeTexCoord")
    flat = nodes.new("ShaderNodeVectorMath")
    flat.operation = "MULTIPLY"
    flat.inputs[1].default_value = (1, 1, 0)
    links.new(coords.outputs["Object"], flat.inputs[0])
    radius = nodes.new("ShaderNodeVectorMath")
    radius.operation = "LENGTH"
    links.new(flat.outputs["Vector"], radius.inputs[0])

    def rings(scale, detail):
        noise = nodes.new("ShaderNodeTexNoise")
        noise.noise_dimensions = "1D"
        noise.inputs["Scale"].default_value = scale
        noise.inputs["Detail"].default_value = detail
        links.new(radius.outputs["Value"], noise.inputs["W"])
        return noise

    fine, broad = rings(260, 3), rings(38, 1)
    mix = nodes.new("ShaderNodeMath")
    mix.operation = "ADD"
    links.new(fine.outputs["Fac"], mix.inputs[0])
    half = nodes.new("ShaderNodeMath")
    half.operation = "MULTIPLY"
    half.inputs[1].default_value = 0.6
    links.new(broad.outputs["Fac"], half.inputs[0])
    links.new(half.outputs["Value"], mix.inputs[1])

    bump = nodes.new("ShaderNodeBump")
    bump.inputs["Strength"].default_value = grain
    bump.inputs["Distance"].default_value = 0.002
    links.new(mix.outputs["Value"], bump.inputs["Height"])
    links.new(bump.outputs["Normal"], shader.inputs["Normal"])

    rough = nodes.new("ShaderNodeMapRange")
    rough.inputs["From Min"].default_value = 0.3
    rough.inputs["From Max"].default_value = 1.3
    rough.inputs["To Min"].default_value = roughness * 0.8
    rough.inputs["To Max"].default_value = roughness * 1.25
    links.new(mix.outputs["Value"], rough.inputs["Value"])
    links.new(rough.outputs["Result"], shader.inputs["Roughness"])
    return material


def glass(name, color, roughness, milk):
    """Glass that lets most light through and scatters the rest (`milk`), as ground glass does."""
    return principled(name, **{"Base Color": (*color, 1), "Transmission Weight": 1 - milk,
                               "Roughness": roughness, "IOR": 1.5})


ALUMINIUM = (0.80, 0.80, 0.82)
BLACK = (0.030, 0.030, 0.034)


def finish_materials(finish):
    """Body materials in slot order, then hub materials in slot order."""
    if finish == "metal":
        face = brushed("Brushed", ALUMINIUM, 0.36, 0.9, 0.5)
        bezel = metal("Bezel", ALUMINIUM, 0.24)
        polish = metal("Polish", (0.86, 0.86, 0.88), 0.07)
        groove = metal("Groove", (0.30, 0.30, 0.31), 0.45)
        hub = brushed("HubTop", ALUMINIUM, 0.30, 0.9, 0.4)
    elif finish == "matte":
        face = brushed("Anodised", BLACK, 0.46, 0.35, 0.08)
        bezel = metal("Bezel", BLACK, 0.40)
        polish = metal("Polish", (0.86, 0.86, 0.88), 0.07)  # chamfers cut back to bright metal
        groove = metal("Groove", (0.004, 0.004, 0.004), 0.6)
        hub = brushed("HubTop", BLACK, 0.42, 0.35, 0.08)
    elif finish == "glass":
        tint = (0.90, 0.95, 0.955)
        face = glass("Frosted", tint, 0.5, 0.035)
        bezel = glass("FrostedBezel", tint, 0.22, 0.035)
        polish = glass("PolishedEdge", tint, 0.03, 0.05)
        groove = glass("Groove", tint, 0.2, 0.1)
        hub = brushed("HubTop", ALUMINIUM, 0.26, 0.85, 0.18)
    else:
        raise ValueError(finish)
    under = bezel
    body = [bezel, polish, face, groove, under, face]
    hub_polish = metal("HubPolish", (0.86, 0.86, 0.88), 0.07)
    hub_under = metal("HubUnder", ALUMINIUM, 0.3)
    return body, [hub_under, hub_polish, hub, hub_polish, hub_under, hub]


# ------------------------------------------------------------------ scene ---

def reset_scene(samples):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene = bpy.context.scene
    scene.render.engine = "CYCLES"
    scene.cycles.device = "CPU"
    scene.cycles.samples = samples
    scene.cycles.use_adaptive_sampling = True
    scene.cycles.adaptive_threshold = 0.01
    scene.cycles.use_denoising = True
    scene.cycles.max_bounces = 24
    scene.cycles.glossy_bounces = 8
    scene.cycles.transmission_bounces = 16
    scene.cycles.transparent_max_bounces = 16
    scene.render.image_settings.file_format = "PNG"
    scene.render.image_settings.color_mode = "RGBA"
    scene.render.image_settings.color_depth = "8"
    scene.display_settings.display_device = "sRGB"
    scene.world = bpy.data.worlds.new("World")
    return scene


def set_view(scene, transform, look="None", exposure=0.0):
    scene.view_settings.view_transform = transform
    scene.view_settings.look = look
    scene.view_settings.exposure = exposure


def camera(scene, x_range, y_range, radius_px):
    data = bpy.data.cameras.new("Camera")
    data.type = "ORTHO"
    width, height = x_range[1] - x_range[0], y_range[1] - y_range[0]
    data.ortho_scale = max(width, height)
    data.clip_start, data.clip_end = 0.1, 50
    obj = bpy.data.objects.new("Camera", data)
    obj.location = ((x_range[0] + x_range[1]) / 2, (y_range[0] + y_range[1]) / 2, 10)
    scene.collection.objects.link(obj)
    scene.camera = obj
    scene.render.resolution_x = round(width * radius_px)
    scene.render.resolution_y = round(height * radius_px)
    scene.render.resolution_percentage = 100


def softbox(name, location, size, radiance, color=(1, 1, 1), target=(0, 0, 0.1)):
    """A rectangular light aimed at the wheel; its long side lies level."""
    data = bpy.data.lights.new(name, "AREA")
    data.shape = "RECTANGLE"
    data.size, data.size_y = size
    data.energy = radiance * math.pi * size[0] * size[1]
    data.color = color
    obj = bpy.data.objects.new(name, data)
    obj.location = location
    obj.rotation_euler = (Vector(target) - Vector(location)).to_track_quat("-Z", "Y").to_euler()
    bpy.context.scene.collection.objects.link(obj)
    return obj


def studio_world(scene, stops):
    """A dim studio. `stops` gives its brightness from the horizon (0) up to straight overhead (1)."""
    scene.world.use_nodes = True
    tree = scene.world.node_tree
    nodes, links = tree.nodes, tree.links
    background = nodes["Background"]
    coords = nodes.new("ShaderNodeTexCoord")
    split = nodes.new("ShaderNodeSeparateXYZ")
    links.new(coords.outputs["Generated"], split.inputs[0])
    ramp = nodes.new("ShaderNodeValToRGB")
    ramp.color_ramp.interpolation = "EASE"
    elements = ramp.color_ramp.elements
    while len(elements) < len(stops):
        elements.new(0.5)
    for element, (position, value) in zip(elements, stops):
        element.position = position
        element.color = (value, value, value, 1)
    links.new(split.outputs["Z"], ramp.inputs["Fac"])
    links.new(ramp.outputs["Color"], background.inputs["Color"])
    background.inputs["Strength"].default_value = 1.0


def studio_lights():
    # Key: upper left. On a face brushed in circles it draws a bright wedge towards itself.
    softbox("Key", (-2.3, 2.7, 5.4), (1.5, 3.2), 22.0)
    # Fill: lower left, cooler and weaker, for a second, softer wedge.
    softbox("Fill", (-3.2, -2.1, 4.6), (1.1, 2.8), 9.0, (0.92, 0.96, 1.0))
    # Rim: low on the left, so the knurl and chamfers catch an edge of light.
    softbox("Rim", (-6.5, 1.0, 1.6), (6.0, 1.2), 2.0)
    # Ceiling: the even tone the flat faces reflect.
    softbox("Ceiling", (0.0, 0.5, 9.0), (9.0, 9.0), 0.24)


def render(scene, path):
    scene.render.filepath = path
    bpy.ops.render.render(write_still=True)


# ----------------------------------------------------------------- images ---

def load(path):
    image = bpy.data.images.load(path)
    image.colorspace_settings.name = "Non-Color"
    width, height = image.size
    pixels = np.empty(width * height * 4, dtype=np.float32)
    image.pixels.foreach_get(pixels)
    bpy.data.images.remove(image)
    return pixels.reshape(height, width, 4)[::-1].copy()


def save(path, pixels):
    height, width, _ = pixels.shape
    image = bpy.data.images.new("out", width, height, alpha=True)
    image.colorspace_settings.name = "Non-Color"
    image.alpha_mode = "STRAIGHT"
    image.pixels.foreach_set(np.clip(pixels[::-1], 0, 1).astype(np.float32).ravel())
    image.filepath_raw = path
    image.file_format = "WEBP" if path.endswith(".webp") else "PNG"
    image.save(quality=92)
    bpy.data.images.remove(image)


def blur(a, sigma):
    radius = int(sigma * 3) + 1
    x = np.arange(-radius, radius + 1)
    kernel = np.exp(-x * x / (2 * sigma * sigma))
    kernel /= kernel.sum()
    for axis in (0, 1):
        padded = np.pad(a, [(radius, radius) if i == axis else (0, 0) for i in (0, 1)], mode="edge")
        a = sum(w * np.take(padded, np.arange(a.shape[axis]) + i, axis=axis) for i, w in enumerate(kernel))
    return a


def over(top, bottom):
    """Straight-alpha 'top over bottom'."""
    ta, ba = top[..., 3:], bottom[..., 3:]
    alpha = ta + ba * (1 - ta)
    rgb = (top[..., :3] * ta + bottom[..., :3] * ba * (1 - ta)) / np.maximum(alpha, 1e-6)
    return np.concatenate([rgb, alpha], axis=-1)


def shadow(shape, radius_px, strength):
    """The wheel's shadow on the dialog: a tight contact shadow and a soft one falling down the screen."""
    height, width = shape
    y, x = np.mgrid[0:height, 0:width].astype(np.float32)
    cx = -BODY_X[0] * radius_px
    cy = BODY_Y[1] * radius_px

    def disc(dx, dy, grow):
        d = np.hypot(x + 0.5 - cx - dx, y + 0.5 - cy - dy)
        return np.clip((1 + grow) * radius_px - d + 0.5, 0, 1)

    contact = blur(disc(0, 0.010 * radius_px, 0.0), 0.014 * radius_px) * 0.34
    soft = blur(disc(-0.006 * radius_px, 0.040 * radius_px, 0.0), 0.050 * radius_px) * 0.26
    alpha = (contact + soft * (1 - contact)) * strength
    out = np.zeros((height, width, 4), dtype=np.float32)
    out[..., 3] = alpha
    return out


# ----------------------------------------------------------------- passes ---

def build_wheel(finish):
    body, hub = finish_materials(finish)
    revolve("Body", body_profile(), body)
    revolve("Hub", hub_profile(), hub)


def backdrop(value):
    """A flat, self-lit sheet under the wheel, to measure what the glass lets through."""
    mesh = bpy.data.meshes.new("Backdrop")
    s = 8.0
    mesh.from_pydata([(-s, -s, -0.002), (s, -s, -0.002), (s, s, -0.002), (-s, s, -0.002)], [], [(0, 1, 2, 3)])
    material = bpy.data.materials.new("Backdrop")
    material.use_nodes = True
    nodes, links = material.node_tree.nodes, material.node_tree.links
    nodes.remove(nodes["Principled BSDF"])
    emission = nodes.new("ShaderNodeEmission")
    emission.inputs["Color"].default_value = (value, value, value, 1)
    links.new(emission.outputs["Emission"], nodes["Material Output"].inputs["Surface"])
    mesh.materials.append(material)
    obj = bpy.data.objects.new("Backdrop", mesh)
    bpy.context.scene.collection.objects.link(obj)


def render_body(finish, out, radius_px, samples, work):
    def scene_for(sheet=None):
        scene = reset_scene(samples)
        scene.render.film_transparent = True
        set_view(scene, "AgX", LOOK[finish], EXPOSURE[finish])
        camera(scene, BODY_X, BODY_Y, radius_px)
        studio_world(scene, BODY_WORLD)
        studio_lights()
        build_wheel(finish)
        if sheet is not None:
            backdrop(sheet)
        return scene

    if finish == "glass":
        # Render over a black and a white sheet. The difference is what the glass lets
        # through, which becomes the layer's transparency, so the dialog shows through it.
        render(scene_for(0.0), os.path.join(work, "glass_black.png"))
        render(scene_for(1.0), os.path.join(work, "glass_white.png"))
        black = load(os.path.join(work, "glass_black.png"))
        white = load(os.path.join(work, "glass_white.png"))
        sheet = white[4, 4, :3].mean()
        through = np.clip((white[..., :3] - black[..., :3]).mean(axis=-1) / sheet, 0, 1)
        alpha = 1 - through ** GLASS_GAMMA
        body = np.concatenate([black[..., :3] / np.maximum(alpha[..., None], 1e-3), alpha[..., None]], axis=-1)
        strength = 0.55
    else:
        render(scene_for(), os.path.join(work, f"{finish}.png"))
        body = load(os.path.join(work, f"{finish}.png"))
        strength = 1.0
    body = over(body, shadow(body.shape[:2], radius_px, strength))
    save(os.path.join(out, f"wheel_{finish}_body.{EXT}"), body)


def render_ring(out, radius_px, samples, work):
    """The tick marks alone, lit evenly from all round so they can be turned."""
    scene = reset_scene(samples)
    scene.render.film_transparent = True
    set_view(scene, "Standard")
    camera(scene, (-RING_HALF, RING_HALF), (-RING_HALF, RING_HALF), radius_px)
    studio_world(scene, RING_WORLD)
    tick_band(metal("Band", ALUMINIUM, 0.2),
              principled("Paint", **{"Base Color": (0.01, 0.01, 0.01, 1), "Roughness": 0.6}))
    path = os.path.join(work, "ring.png")
    render(scene, path)
    image = load(path)
    lum = image[..., :3].mean(axis=-1)
    inside = image[..., 3] > 0.999
    ratio = lum / np.median(lum[inside])
    cover = np.clip(image[..., 3], 0, 1)
    dark = np.clip(1 - ratio, 0, 1) * cover
    dark = np.where(dark < 0.06, 0, dark) ** 0.7
    lip = np.clip((ratio - 1.08) * 0.55, 0, 0.42) * cover

    def layer(ink, ink_alpha, lip_alpha):
        a_ink, a_lip = dark * ink_alpha, lip * lip_alpha
        marks = np.zeros(image.shape, dtype=np.float32)
        marks[..., :3] = ink
        marks[..., 3] = a_ink
        shine = np.ones(image.shape, dtype=np.float32)
        shine[..., 3] = a_lip
        return over(marks, shine)

    save(os.path.join(out, f"wheel_ring_dark.{EXT}"), layer((0.045, 0.045, 0.05), 0.94, 1.0))
    save(os.path.join(out, f"wheel_ring_light.{EXT}"), layer((0.93, 0.93, 0.92), 0.96, 0.0))


LOOK = {"metal": "AgX - Medium High Contrast", "matte": "AgX - Medium High Contrast", "glass": "None"}
EXPOSURE = {"metal": 0.05, "matte": 0.7, "glass": -0.4}
# Under 1 lets more of the dialog show through the glass than the render alone gives:
# a lit dialog under real glass bounces light back up, which the flat sheet does not.
GLASS_GAMMA = 0.5
EXT = "png"
# A low glow on the walls for the bezel to catch, and a soft ceiling.
BODY_WORLD = [(0.0, 0.05), (0.35, 0.55), (0.72, 0.18), (1.0, 0.30)]
# The same from every side: flat metal sees a mid tone, the marks' lips a brighter band.
RING_WORLD = [(0.0, 0.08), (0.45, 0.3), (0.72, 1.5), (0.93, 0.6), (1.0, 0.55)]


def main():
    argv = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
    parser = argparse.ArgumentParser()
    parser.add_argument("--out", required=True)
    parser.add_argument("--only", default="metal,matte,glass,ring")
    parser.add_argument("--radius-px", type=int, default=400)
    parser.add_argument("--samples", type=int, default=256)
    parser.add_argument("--ext", default="png", choices=["png", "webp"])
    args = parser.parse_args(argv)
    global EXT
    EXT = args.ext
    out = os.path.abspath(args.out)
    work = os.path.join(out, "work")
    os.makedirs(work, exist_ok=True)
    for item in args.only.split(","):
        if item == "ring":
            render_ring(out, args.radius_px, args.samples, work)
        else:
            render_body(item, out, args.radius_px, args.samples, work)


main()
