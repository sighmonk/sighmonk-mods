#!/usr/bin/env python3
"""Provisional apocalypse boss assets: Bedrock geometry, GeckoLib animations and placeholder
textures for the four colour bosses of sighmonk-bosses.

Run from the repo root:

    python tools/bosses/gen_bosses.py

Writes into sighmonk-bosses/src/main/resources/assets/sighmonk_bosses/{geo/entity,animations/entity,textures/entity}.
Edit the MODELS table, never the generated JSON/PNG. Validate with the
minecraft-animated-model skill checker:

    python .github/skills/minecraft-animated-model/scripts/check_model.py <geo> <anim> --pairs arm_l:arm_r,leg_l:leg_r
"""
import json
import os
import struct
import sys
import zlib

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
ASSETS = os.path.join(ROOT, "sighmonk-bosses", "src", "main", "resources", "assets", "sighmonk_bosses")
GEO_DIR = os.path.join(ASSETS, "geo", "entity")
ANIM_DIR = os.path.join(ASSETS, "animations", "entity")
TEX_DIR = os.path.join(ASSETS, "textures", "entity")
NAMESPACE = "sighmonk_bosses"

# --------------------------------------------------------------------------- helpers


def cube(origin, size, color=None):
    c = {"origin": [float(v) for v in origin], "size": [float(v) for v in size]}
    if color is not None:
        c["color"] = color
    return c


def mirror_cubes(cubes):
    out = []
    for c in cubes:
        ox, oy, oz = c["origin"]
        w, h, d = c["size"]
        m = {"origin": [-ox - w, oy, oz], "size": [w, h, d]}
        if "color" in c:
            m["color"] = c["color"]
        out.append(m)
    return out


def bone(name, pivot, cubes, parent=None, color=0x777777, rotation=None):
    b = {"name": name, "pivot": [float(v) for v in pivot], "cubes": cubes, "color": color}
    if parent:
        b["parent"] = parent
    if rotation:
        b["rotation"] = [float(v) for v in rotation]
    return b


def limb_pair(base, pivot, cubes, parent, color, rotation=None):
    """Left bone from explicit cubes (x > 0), right bone mirrored across x."""
    right_parent = parent[:-2] + "_r" if parent.endswith("_l") else parent
    left = bone(base + "_l", pivot, cubes, parent, color, rotation)
    right = bone(base + "_r", [-pivot[0], pivot[1], pivot[2]], mirror_cubes(cubes), right_parent, color,
                 [-rotation[0], -rotation[1], -rotation[2]] if rotation else None)
    return [left, right]


def keys(*pairs):
    return {f"{t:.2f}": [round(v, 3) for v in val] for t, val in pairs}


def clip(length, loop, bones):
    return {"length": length, "loop": loop, "bones": bones}


# --------------------------------------------------------------------------- rigs

GREEN = {
    "armor": 0x5c7a3d,
    "armor_dark": 0x3f5629,
    "metal": 0x9aa0a6,
    "metal_dark": 0x6b7075,
    "eye": 0xc8f06a,
    "skin": 0x6f8a4a,
    "haft": 0x6b4a2c,
}

BLUE = {
    "leather": 0x3f5f96,
    "leather_dark": 0x2c436b,
    "hood": 0x24406e,
    "cloth_dark": 0x1d2f4d,
    "skin": 0xb98a63,
    "eye": 0x8fd8ff,
    "wood": 0x6b4a2c,
    "string": 0xd8d8d8,
}

RED = {
    "robe": 0x8e2b2b,
    "robe_dark": 0x641c1c,
    "hood": 0x4f1414,
    "skin": 0xc9a58a,
    "eye": 0xffb347,
    "wood": 0x5a3a22,
    "gem": 0xff6b2b,
}

PURPLE = {
    "robe": 0x5b3b8c,
    "robe_dark": 0x3d2662,
    "hood": 0x2b1a47,
    "cloak": 0x6d4aa3,
    "skin": 0xbfb0d6,
    "eye": 0xd9a6ff,
    "gem": 0xb266ff,
    "paper": 0xe8dfc8,
    "leather": 0x8a6a3a,
}


def green_bones():
    c = GREEN
    bones = [
        bone("body", [0, 24, 0], [
            cube([-9, 20, -6], [18, 16, 12], c["armor_dark"]),
            cube([-10, 30, -7], [20, 6, 14], c["armor"]),
            cube([-7, 36, -5], [14, 3, 10], c["metal_dark"]),
            cube([-8, 17, -5], [16, 4, 10], c["metal_dark"]),
        ], color=c["armor"]),
        bone("head", [0, 38, 0], [
            cube([-5.5, 38, -5.5], [11, 10, 11], c["armor"]),
            cube([-2, 48, -2], [4, 3, 4], c["metal"]),
            cube([-4.2, 43.6, -5.9], [2.6, 1.6, 0.5], c["eye"]),
            cube([1.6, 43.6, -5.9], [2.6, 1.6, 0.5], c["eye"]),
        ], parent="body", color=c["armor_dark"]),
    ]
    bones += limb_pair("arm", [11, 35, 0], [
        cube([9, 25, -3], [5, 11, 5], c["armor"]),
        cube([8.5, 32, -3.8], [6.5, 4.5, 7.5], c["metal_dark"]),
    ], "body", c["armor"])
    bones += limb_pair("forearm", [11.5, 25, 0], [
        cube([9, 15, -3], [4.5, 10, 5], c["armor_dark"]),
        cube([8.8, 12, -3.6], [5, 4, 5.6], c["metal"]),
    ], "arm_l", c["armor_dark"])
    bones += limb_pair("leg", [5, 20, 0], [
        cube([2.5, 8, -3], [5, 12, 6], c["armor_dark"]),
    ], "body", c["armor_dark"])
    bones += limb_pair("shin", [5, 8, 0], [
        cube([3, 0, -3.5], [5, 8, 7], c["metal_dark"]),
        cube([2.5, 0, -6], [6, 3, 3], c["metal"]),
    ], "leg_l", c["metal_dark"])
    bones.append(bone("axe", [-13, 16, 0], [
        cube([-14, 0, -1], [2, 22, 2], c["haft"]),
        cube([-18.5, 15, -2], [9, 7, 4], c["metal"]),
        cube([-19, 20, -2.5], [10, 2, 5], c["metal_dark"]),
    ], parent="forearm_r", color=c["metal"]))
    return bones


def blue_bones():
    c = BLUE
    bones = [
        bone("body", [0, 22, 0], [
            cube([-5.5, 20, -3.5], [11, 14, 7], c["leather"]),
            cube([-6, 27, -4], [12, 6, 8], c["leather_dark"]),
            cube([-5, 17, -4], [10, 4, 8], c["cloth_dark"]),
            cube([-3, 31, 3], [6, 10, 3], c["leather_dark"]),
            cube([-2.5, 39, 3], [5, 2, 3], c["string"]),
        ], color=c["leather"]),
        bone("head", [0, 34, 0], [
            cube([-4.5, 34, -4.5], [9, 9, 9], c["skin"]),
            cube([-3.2, 38.4, -4.8], [2, 1.4, 0.5], c["eye"]),
            cube([1.2, 38.4, -4.8], [2, 1.4, 0.5], c["eye"]),
        ], parent="body", color=c["skin"]),
        bone("hood", [0, 43, 0], [
            cube([-5, 41, -5], [10, 3, 10], c["hood"]),
            cube([-5, 33, 1.5], [10, 8, 3.5], c["hood"]),
            cube([-5.2, 34, -5], [0.8, 7, 7], c["hood"]),
            cube([4.4, 34, -5], [0.8, 7, 7], c["hood"]),
        ], parent="head", color=c["hood"]),
    ]
    bones += limb_pair("arm", [6.5, 32, 0], [
        cube([5, 24, -2], [3, 9, 4], c["leather"]),
    ], "body", c["leather"])
    bones += limb_pair("forearm", [7, 24, 0], [
        cube([5, 15, -2], [3, 9, 4], c["leather_dark"]),
        cube([4.9, 13, -2.4], [3.2, 3, 4.4], c["leather"]),
    ], "arm_l", c["leather_dark"])
    bones += limb_pair("leg", [3, 20, 0], [
        cube([1, 8, -2.5], [4, 12, 5], c["cloth_dark"]),
    ], "body", c["cloth_dark"])
    bones += limb_pair("shin", [3, 8, 0], [
        cube([1.5, 0, -2.5], [4, 8, 5], c["leather_dark"]),
        cube([1, 0, -4.5], [4.5, 2.5, 2.5], c["cloth_dark"]),
    ], "leg_l", c["leather_dark"])
    bones.append(bone("bow", [7, 15, 0], [
        cube([7.2, 5, -4.2], [1.4, 18, 2], c["wood"]),
        cube([7.2, 22, -5.0], [1.4, 3, 1.6], c["wood"]),
        cube([7.2, 3, -5.0], [1.4, 3, 1.6], c["wood"]),
        cube([7.7, 6, -2.2], [0.4, 16, 0.4], c["string"]),
    ], parent="forearm_l", color=c["wood"]))
    return bones


def red_bones():
    c = RED
    bones = [
        bone("body", [0, 22, 0], [
            cube([-9, 2, -9], [18, 10, 18], c["robe_dark"]),
            cube([-7, 10, -7], [14, 12, 14], c["robe"]),
            cube([-6, 20, -4], [12, 14, 8], c["robe"]),
            cube([-8, 32, -5], [16, 4, 10], c["robe_dark"]),
            cube([-2, 0.5, -9.5], [4, 3, 2], c["gem"]),
        ], color=c["robe"]),
        bone("head", [0, 34, 0], [
            cube([-4.5, 34, -4.5], [9, 9, 9], c["skin"]),
            cube([-3.2, 38.4, -4.8], [2, 1.4, 0.5], c["eye"]),
            cube([1.2, 38.4, -4.8], [2, 1.4, 0.5], c["eye"]),
        ], parent="body", color=c["skin"]),
        bone("hood", [0, 43, 0], [
            cube([-5, 41, -5], [10, 3, 10], c["hood"]),
            cube([-5, 33.5, 1.5], [10, 8.5, 3.5], c["hood"]),
            cube([-5.2, 34, -5], [0.8, 7, 7], c["hood"]),
            cube([4.4, 34, -5], [0.8, 7, 7], c["hood"]),
        ], parent="head", color=c["hood"]),
    ]
    bones += limb_pair("arm", [8, 31, 0], [
        cube([6.5, 22, -2], [3, 10, 4], c["robe"]),
    ], "body", c["robe"])
    bones += limb_pair("forearm", [8.2, 22, 0], [
        cube([6.5, 13, -2], [3, 9, 4], c["robe_dark"]),
        cube([6.4, 11, -2.4], [3.2, 3, 4.4], c["skin"]),
    ], "arm_l", c["robe_dark"])
    bones.append(bone("staff", [-9.2, 13, 0], [
        cube([-10.2, 0, -1], [2, 40, 2], c["wood"]),
        cube([-12, 40, -2.5], [6, 6, 5], c["gem"]),
        cube([-13, 41.5, -3.5], [8, 2, 7], c["gem"]),
    ], parent="forearm_r", color=c["gem"]))
    return bones


def purple_bones():
    c = PURPLE
    bones = [
        bone("body", [0, 24, 0], [
            cube([-6, 22, -4], [12, 14, 8], c["robe"]),
            cube([-8, 34, -5], [16, 4, 10], c["robe_dark"]),
            cube([-7, 12, -7], [14, 12, 14], c["robe_dark"]),
        ], color=c["robe"]),
        bone("cloak", [0, 12, 0], [
            cube([-8, 4, 2], [16, 10, 4], c["cloak"]),
            cube([-8, 4, -6], [4, 10, 12], c["cloak"]),
            cube([4, 4, -6], [4, 10, 12], c["cloak"]),
        ], parent="body", color=c["cloak"]),
        bone("head", [0, 36, 0], [
            cube([-4.5, 36, -4.5], [9, 9, 9], c["skin"]),
            cube([-3.2, 40.4, -4.8], [2, 1.4, 0.5], c["eye"]),
            cube([1.2, 40.4, -4.8], [2, 1.4, 0.5], c["eye"]),
        ], parent="body", color=c["skin"]),
        bone("hood", [0, 45, 0], [
            cube([-5, 43, -5], [10, 3, 10], c["hood"]),
            cube([-5, 35.5, 1.5], [10, 8.5, 3.5], c["hood"]),
            cube([-5.2, 36, -5], [0.8, 7, 7], c["hood"]),
            cube([4.4, 36, -5], [0.8, 7, 7], c["hood"]),
        ], parent="head", color=c["hood"]),
        bone("halo", [0, 47, 0], [
            cube([-5, 47, -1], [10, 1, 2], c["gem"]),
            cube([-6, 46.5, -1.5], [2, 2, 3], c["gem"]),
            cube([4, 46.5, -1.5], [2, 2, 3], c["gem"]),
        ], parent="head", color=c["gem"]),
    ]
    bones += limb_pair("arm", [7, 33, 0], [
        cube([5.5, 24, -2], [3, 10, 4], c["robe"]),
    ], "body", c["robe"])
    bones += limb_pair("forearm", [7.2, 24, 0], [
        cube([5.5, 15, -2], [3, 9, 4], c["robe_dark"]),
        cube([5.4, 13, -2.4], [3.2, 3, 4.4], c["skin"]),
    ], "arm_l", c["robe_dark"])
    bones.append(bone("tome", [7.2, 15, 0], [
        cube([8.4, 11.5, -4.5], [5, 1, 7], c["leather"]),
        cube([8.4, 15.5, -4.5], [5, 1, 7], c["leather"]),
        cube([8.9, 12.5, -4], [4, 3, 6], c["paper"]),
    ], parent="forearm_l", color=c["paper"]))
    bones.append(bone("orb", [-7.2, 15, 0], [
        cube([-13, 15.5, -4], [6, 6, 6], c["gem"]),
        cube([-12, 17.5, -3.5], [1.6, 1.6, 1.6], c["eye"]),
    ], parent="forearm_r", color=c["gem"]))
    return bones


# --------------------------------------------------------------------------- clips


def boss_clips(*, body="body", arms=("arm_l", "arm_r"), forearms=("forearm_l", "forearm_r"),
               legs=("leg_l", "leg_r"), shins=("shin_l", "shin_r"),
               extras=(), floaty=False, swing_arm="arm_r", swing_forearm="forearm_r"):
    arm_l, arm_r = arms
    fore_l, fore_r = forearms
    bob = 1.2 if floaty else 0.5
    idle_len = 2.4

    idle = clip(idle_len, True, {
        body: {
            "position": keys((0, [0, 0, 0]), (0.6, [0, bob, 0]), (1.2, [0, 0, 0]),
                             (1.8, [0, bob, 0]), (2.4, [0, 0, 0])),
            "rotation": keys((0, [0, 0, 0]), (1.2, [0, 2, 0]), (2.4, [0, 0, 0])),
        },
        "head": {"rotation": keys((0, [0, 0, 0]), (0.8, [2, 6, 0]), (1.6, [0, -6, 0]), (2.4, [0, 0, 0]))},
        arm_l: {"rotation": keys((0, [-5, 0, 0]), (1.2, [3, 0, 0]), (2.4, [-5, 0, 0]))},
        arm_r: {"rotation": keys((0, [3, 0, 0]), (1.2, [-5, 0, 0]), (2.4, [3, 0, 0]))},
        fore_l: {"rotation": keys((0, [0, 0, 0]), (1.2, [-4, 0, 0]), (2.4, [0, 0, 0]))},
        fore_r: {"rotation": keys((0, [-4, 0, 0]), (1.2, [0, 0, 0]), (2.4, [-4, 0, 0]))},
    })
    for name in extras:
        idle["bones"][name] = {"rotation": keys((0, [0, 0, 0]), (1.2, [4, 0, 0]), (2.4, [0, 0, 0]))}

    walk = clip(1.0, True, {
        body: {
            "position": keys((0, [0, 0, 0]), (0.25, [0, bob, 0]), (0.5, [0, 0, 0]),
                             (0.75, [0, bob, 0]), (1.0, [0, 0, 0])),
            "rotation": keys((0, [1, 0, 0]), (0.5, [-1, 0, 0]), (1.0, [1, 0, 0])),
        },
        "head": {"rotation": keys((0, [0, 0, 0]), (0.5, [0, 4, 0]), (1.0, [0, 0, 0]))},
        arm_l: {"rotation": keys((0, [-24, 0, 0]), (0.5, [24, 0, 0]), (1.0, [-24, 0, 0]))},
        arm_r: {"rotation": keys((0, [24, 0, 0]), (0.5, [-24, 0, 0]), (1.0, [24, 0, 0]))},
        fore_l: {"rotation": keys((0, [-10, 0, 0]), (0.5, [6, 0, 0]), (1.0, [-10, 0, 0]))},
        fore_r: {"rotation": keys((0, [6, 0, 0]), (0.5, [-10, 0, 0]), (1.0, [6, 0, 0]))},
    })
    if legs:
        leg_l, leg_r = legs
        walk["bones"][leg_l] = {"rotation": keys((0, [26, 0, 0]), (0.5, [-26, 0, 0]), (1.0, [26, 0, 0]))}
        walk["bones"][leg_r] = {"rotation": keys((0, [-26, 0, 0]), (0.5, [26, 0, 0]), (1.0, [-26, 0, 0]))}
    if legs and shins:
        shin_l, shin_r = shins
        walk["bones"][shin_l] = {"rotation": keys((0, [8, 0, 0]), (0.5, [22, 0, 0]), (1.0, [8, 0, 0]))}
        walk["bones"][shin_r] = {"rotation": keys((0, [22, 0, 0]), (0.5, [8, 0, 0]), (1.0, [22, 0, 0]))}
    for name in extras:
        walk["bones"][name] = {"rotation": keys((0, [-6, 0, 0]), (0.5, [6, 0, 0]), (1.0, [-6, 0, 0]))}

    attack = clip(1.0, False, {
        body: {
            "rotation": keys((0, [0, 0, 0]), (0.3, [-4, -12, 0]), (0.6, [6, 14, 0]), (1.0, [0, 0, 0])),
            "position": keys((0, [0, 0, 0]), (0.6, [0, -1, 1.5]), (1.0, [0, 0, 0])),
        },
        "head": {"rotation": keys((0, [0, 0, 0]), (0.3, [-6, -8, 0]), (0.6, [8, 8, 0]), (1.0, [0, 0, 0]))},
        swing_arm: {"rotation": keys((0, [0, 0, 0]), (0.3, [-105, 0, 0]), (0.6, [32, 0, 0]),
                                     (0.8, [-6, 0, 0]), (1.0, [0, 0, 0]))},
        swing_forearm: {"rotation": keys((0, [0, 0, 0]), (0.3, [-30, 0, 0]), (0.6, [12, 0, 0]), (1.0, [0, 0, 0]))},
    })
    for name in extras:
        attack["bones"][name] = {"rotation": keys((0, [0, 0, 0]), (0.3, [-35, 0, 0]), (0.6, [18, 0, 0]), (1.0, [0, 0, 0]))}
    return {"idle": idle, "walk": walk, "attack": attack}


MODELS = {
    "green_boss": {
        "bones": green_bones(),
        "clips": boss_clips(extras=("axe",)),
        "pairs": "arm_l:arm_r,forearm_l:forearm_r,leg_l:leg_r,shin_l:shin_r",
        "bounds": (3.0, 3.3, [0, 1.6, 0]),
    },
    "blue_boss": {
        "bones": blue_bones(),
        "clips": boss_clips(extras=("bow", "hood")),
        "pairs": "arm_l:arm_r,forearm_l:forearm_r,leg_l:leg_r,shin_l:shin_r",
        "bounds": (2.2, 3.0, [0, 1.5, 0]),
    },
    "red_boss": {
        "bones": red_bones(),
        "clips": boss_clips(legs=None, shins=None, extras=("staff", "hood"), floaty=True),
        "pairs": "arm_l:arm_r,forearm_l:forearm_r",
        "bounds": (2.6, 3.2, [0, 1.6, 0]),
    },
    "purple_boss": {
        "bones": purple_bones(),
        "clips": boss_clips(legs=None, shins=None, extras=("cloak", "tome", "orb", "halo"), floaty=True),
        "pairs": "arm_l:arm_r,forearm_l:forearm_r",
        "bounds": (2.8, 3.4, [0, 1.7, 0]),
    },
}

# --------------------------------------------------------------------------- texture atlas


def shade(color, factor):
    r = min(255, max(0, int(((color >> 16) & 0xFF) * factor)))
    g = min(255, max(0, int(((color >> 8) & 0xFF) * factor)))
    b = min(255, max(0, int((color & 0xFF) * factor)))
    return (r, g, b)


def box_size(c):
    w, h, d = (int(round(v)) for v in c["size"])
    return 2 * (w + d), h + d


def pack_shelf(rects, atlas):
    order = sorted(range(len(rects)), key=lambda i: (-rects[i][1], -rects[i][0]))
    spots = [None] * len(rects)
    x = y = shelf = 0
    for i in order:
        w, h = rects[i]
        if w > atlas:
            return None
        if x + w > atlas:
            x = 0
            y += shelf
            shelf = 0
        if y + h > atlas:
            return None
        spots[i] = (x, y)
        x += w
        shelf = max(shelf, h)
    return spots


def pixels_rect(pix, W, x, y, w, h, rgb):
    for yy in range(y, min(y + h, W)):
        for xx in range(x, min(x + w, W)):
            i = (yy * W + xx) * 4
            pix[i] = rgb[0]
            pix[i + 1] = rgb[1]
            pix[i + 2] = rgb[2]
            pix[i + 3] = 255


def paint_cube(pix, W, x, y, c, color):
    w, h, d = (int(round(v)) for v in c["size"])
    rw, rh = 2 * (w + d), h + d
    base = shade(color, 0.92)
    pixels_rect(pix, W, x, y, rw, rh, base)
    pixels_rect(pix, W, x + d, y, w, d, shade(color, 1.18))             # top
    pixels_rect(pix, W, x + d + w, y, w, d, shade(color, 0.62))         # bottom
    pixels_rect(pix, W, x, y + d, d, h, shade(color, 0.72))             # one side
    pixels_rect(pix, W, x + d + w, y + d, d, h, shade(color, 0.78))     # other side
    pixels_rect(pix, W, x + d, y + d, w, h, shade(color, 1.0))          # front / back
    # 1 px darker seam keeps the boxes readable in game
    edge = shade(color, 0.55)
    for xx in range(x, min(x + rw, W)):
        for yy in (y, y + rh - 1):
            i = (yy * W + xx) * 4
            pix[i:i + 4] = bytes((edge[0], edge[1], edge[2], 255))
    for yy in range(y, min(y + rh, W)):
        for xx in (x, x + rw - 1):
            i = (yy * W + xx) * 4
            pix[i:i + 4] = bytes((edge[0], edge[1], edge[2], 255))
    # deterministic noise so the placeholder does not read as flat colour blocks
    for yy in range(y + 1, min(y + rh - 1, W)):
        for xx in range(x + 1, min(x + rw - 1, W)):
            n = ((xx * 73 + yy * 131) % 7) - 3
            i = (yy * W + xx) * 4
            pix[i] = min(255, max(0, pix[i] + n))
            pix[i + 1] = min(255, max(0, pix[i + 1] + n))
            pix[i + 2] = min(255, max(0, pix[i + 2] + n))


def build_texture(bones):
    flat = []
    for b in bones:
        for c in b["cubes"]:
            flat.append((c, c.get("color", b["color"])))
    rects = [box_size(c) for c, _ in flat]
    atlas = 128
    spots = pack_shelf(rects, atlas)
    while spots is None:
        atlas *= 2
        spots = pack_shelf(rects, atlas)
    pix = bytearray(atlas * atlas * 4)
    for (c, color), (x, y) in zip(flat, spots):
        paint_cube(pix, atlas, x, y, c, color)
        c["uv"] = [x, y]
    return atlas, pix


def write_png(path, W, H, pix):
    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    raw = b"".join(b"\x00" + bytes(pix[y * W * 4:(y + 1) * W * 4]) for y in range(H))
    png = (b"\x89PNG\r\n\x1a\n"
           + chunk(b"IHDR", struct.pack(">IIBBBBB", W, H, 8, 6, 0, 0, 0))
           + chunk(b"IDAT", zlib.compress(raw, 9))
           + chunk(b"IEND", b""))
    with open(path, "wb") as f:
        f.write(png)


# --------------------------------------------------------------------------- output


def geo_bone(b):
    out = {"name": b["name"], "pivot": [round(v, 3) for v in b["pivot"]]}
    if "parent" in b:
        out["parent"] = b["parent"]
    if "rotation" in b:
        out["rotation"] = [float(v) for v in b["rotation"]]
    out["cubes"] = [{
        "origin": [round(v, 3) for v in c["origin"]],
        "size": [round(v, 3) for v in c["size"]],
        "uv": c["uv"],
    } for c in b["cubes"]]
    return out


def build_geo(model):
    width, height, offset = model["bounds"]
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": model["identifier"],
                "texture_width": model["atlas"],
                "texture_height": model["atlas"],
                "visible_bounds_width": width,
                "visible_bounds_height": height,
                "visible_bounds_offset": offset,
            },
            "bones": [geo_bone(b) for b in model["bones"]],
        }],
    }


def build_anim(model):
    out = {}
    for name, c in model["clips"].items():
        out[f"animation.{NAMESPACE}.{model['name']}.{name}"] = {
            "loop": c["loop"],
            "animation_length": c["length"],
            "bones": c["bones"],
        }
    return {"format_version": "1.8.0", "animations": out}


def main():
    os.makedirs(GEO_DIR, exist_ok=True)
    os.makedirs(ANIM_DIR, exist_ok=True)
    os.makedirs(TEX_DIR, exist_ok=True)

    for name, model in MODELS.items():
        model["name"] = name
        model["identifier"] = f"geometry.{name}"
        atlas, pix = build_texture(model["bones"])
        model["atlas"] = atlas

        geo_path = os.path.join(GEO_DIR, f"{name}.geo.json")
        anim_path = os.path.join(ANIM_DIR, f"{name}.animation.json")
        tex_path = os.path.join(TEX_DIR, f"{name}.png")
        with open(geo_path, "w", encoding="utf-8") as f:
            json.dump(build_geo(model), f, indent=1)
            f.write("\n")
        with open(anim_path, "w", encoding="utf-8") as f:
            json.dump(build_anim(model), f, indent=1)
            f.write("\n")
        write_png(tex_path, atlas, atlas, pix)

        cubes = sum(len(b["cubes"]) for b in model["bones"])
        print(f"{name}: {len(model['bones'])} bones, {cubes} cubes, {atlas}x{atlas} atlas")
        print(f"  {os.path.relpath(geo_path, ROOT)}")
        print(f"  {os.path.relpath(anim_path, ROOT)}")
        print(f"  {os.path.relpath(tex_path, ROOT)}")
        print(f"  pairs: {model['pairs']}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
