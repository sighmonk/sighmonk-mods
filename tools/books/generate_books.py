#!/usr/bin/env python3
"""Generate the eight signature spellbook item models and 32x32 textures.

The books are plain 3D item models: the Curios belt view uses
io.redspace.ironsspellbooks.render.SpellBookCurioRenderer, which renders the
item model with ItemDisplayContext.FIXED. Keeping the geometry inside Iron's
belt envelope (x 6..10, y 0..7, z 3..13) preserves that renderer's transform.

The detail is deliberately chunky (#161): the atlas is 32x32, one texel per
model unit on the book faces, and every protruding element is at least
MIN_DETAIL units thick so it reads as a solid block at item scale instead of a
hairline. Metal, gem and ribbon have a 2x2 blocky plate each rather than a
bevelled 8x8 swatch, and the emblems are 5x5 blocky bitmaps.

UV convention: 1.21.1 has no `texture_size` field (FaceBakery divides every UV
by 16 and the sprite is the whole PNG), so the atlas rectangles below are
converted to the 16-unit model space by UV_SCALE. Emitting pixel coordinates
directly makes the faces sample outside the sprite.

Run from anywhere:
    python tools/books/generate_books.py
    python tools/books/generate_books.py --check
    python tools/books/generate_books.py --preview preview.png
"""

from __future__ import annotations

import argparse
import json
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "sighmonk-spells-gear" / "src" / "main" / "resources" / "assets" / "sighmonk_spells_gear"
MODELS = ASSETS / "models" / "item"
TEXTURES = ASSETS / "textures" / "item"

TEXTURE_SIZE = 32
ICON_SIZE = 16
FACES = ("north", "south", "east", "west", "up", "down")

# Smallest allowed thickness of a protruding element, in model units. Anything
# thinner than half a unit shrinks below one texel at item scale and reads as a
# needle; #161 was exactly that failure.
MIN_DETAIL = 0.5

# Two GUI icons must differ by at least this many texels to stay distinguishable
# as different subclasses in the inventory.
ICON_DELTA = 8

# Model UVs are in a 16-unit space, whatever the texture resolution.
UV_UNITS = 16.0
UV_SCALE = UV_UNITS / TEXTURE_SIZE

# Fixed atlas layout. Each region is sized for the face it serves: the book
# faces get one texel per model unit, so the cover detail stays visible while
# the atlas no longer carries detail the item scale cannot show. Metal, gem and
# ribbon are 2x2 blocky plates shared by every small accessory cube.
REGIONS = {
    "cover_front": (0, 0, 10, 7),
    "cover_back": (10, 0, 10, 7),
    "cover_short": (20, 0, 1, 7),
    "pages_main": (21, 0, 8, 5),
    "spine_top": (0, 8, 2, 10),
    "spine_side": (2, 8, 10, 1),
    "spine_end": (2, 19, 2, 1),
    "cover_long": (2, 9, 1, 10),
    "metal": (4, 9, 2, 2),
    "gem": (7, 9, 2, 2),
    "ribbon": (10, 9, 2, 2),
    "pages_short": (13, 8, 2, 5),
    "pages_long": (16, 8, 2, 8),
}

# Shared blocky plates; a face samples the whole square, so the four texels are
# one highlight, two body texels and one shadow.
DETAIL_REGIONS = ("metal", "gem", "ribbon")

# 5x5 emblem bitmaps. g = gem, l = gem highlight, d = gem shadow, m = metal.
# Every shape is a solid mass with square corners: no single-pixel diagonals.
EMBLEMS = {
    "diamond": (
        "..l..",
        ".lgg.",
        "lgggd",
        ".dgd.",
        "..d..",
    ),
    "flame": (
        "...l.",
        "..lg.",
        ".lggg",
        ".lggd",
        "..dd.",
    ),
    "cross": (
        "..l..",
        "..g..",
        "lgggd",
        "..g..",
        "..d..",
    ),
    "wing": (
        "l...l",
        "ll.ll",
        "lglgl",
        ".ggg.",
        "..d..",
    ),
    "crosshair": (
        "l.l.l",
        ".ggg.",
        ".gdg.",
        ".ggg.",
        "l.d.l",
    ),
    "leaf": (
        "...l.",
        "..lgg",
        ".lggd",
        "lggd.",
        ".dd..",
    ),
    "star": (
        "..l..",
        "l.g.l",
        ".ggg.",
        "l.g.l",
        "..d..",
    ),
    "eye": (
        ".lll.",
        "lgggl",
        "lgdgl",
        "lgggl",
        ".ddd.",
    ),
}

# Spine bands: z start per band count, one band unit wide, on top of the spine.
SPINE_Z_START = 3.0
BAND_WIDTH = 1.0
BAND_Z = {
    2: (4.5, 9.5),
    3: (4.5, 7.0, 9.5),
    4: (4.2, 6.2, 8.2, 10.2),
}

BOOKS = (
    {
        "id": "fighter_grimoire",
        "palette": {
            "leather": "#5a1f22", "leather_light": "#7d3033", "leather_dark": "#361013",
            "metal": "#7d7d84", "metal_light": "#bcbcc6", "metal_dark": "#46464d",
            "pages": "#d8c9a3", "pages_line": "#b7a579",
            "gem": "#c23446", "gem_light": "#f06a7a", "gem_dark": "#741824",
            "ribbon": "#c9a24a",
        },
        "emblem": "diamond", "bands": 2, "clasp": True, "corners": False,
        "ribbon": False, "spine_caps": True, "badge": False,
    },
    {
        "id": "artillery_grimoire",
        "palette": {
            "leather": "#2c2a2b", "leather_light": "#494547", "leather_dark": "#171516",
            "metal": "#a9773a", "metal_light": "#d8a75e", "metal_dark": "#6a4720",
            "pages": "#d6c29a", "pages_line": "#b39f75",
            "gem": "#d9662a", "gem_light": "#f7a45a", "gem_dark": "#823312",
            "ribbon": "#b8452c",
        },
        "emblem": "flame", "bands": 2, "clasp": False, "corners": False,
        "ribbon": False, "spine_caps": True, "badge": False,
    },
    {
        "id": "juggernaut_grimoire",
        "palette": {
            "leather": "#4a1719", "leather_light": "#6d2528", "leather_dark": "#2a0b0d",
            "metal": "#5c5f66", "metal_light": "#8f939c", "metal_dark": "#34363b",
            "pages": "#cfc0a0", "pages_line": "#a99876",
            "gem": "#8f2230", "gem_light": "#c34a56", "gem_dark": "#4e0f17",
            "ribbon": "#7d2a2a",
        },
        "emblem": "cross", "bands": 3, "clasp": True, "corners": True,
        "ribbon": False, "spine_caps": True, "badge": False,
    },
    {
        "id": "skirmisher_grimoire",
        "palette": {
            "leather": "#a97b4a", "leather_light": "#cf9f66", "leather_dark": "#704e2b",
            "metal": "#b08b3f", "metal_light": "#e3c46c", "metal_dark": "#755c25",
            "pages": "#eadcb9", "pages_line": "#c9b98d",
            "gem": "#d1a83e", "gem_light": "#f4db7d", "gem_dark": "#8a6a1d",
            "ribbon": "#e8d9a8",
        },
        "emblem": "wing", "bands": 2, "clasp": False, "corners": True,
        "ribbon": True, "spine_caps": False, "badge": False,
    },
    {
        "id": "gunner_grimoire",
        "palette": {
            "leather": "#3a3732", "leather_light": "#57534c", "leather_dark": "#211f1c",
            "metal": "#9a7a43", "metal_light": "#d1ab62", "metal_dark": "#5f4a24",
            "pages": "#d9c79f", "pages_line": "#b5a277",
            "gem": "#d97a2e", "gem_light": "#ffb35b", "gem_dark": "#7e3c10",
            "ribbon": "#a33f24",
        },
        "emblem": "crosshair", "bands": 3, "clasp": True, "corners": False,
        "ribbon": False, "spine_caps": True, "badge": False,
    },
    {
        "id": "marksman_grimoire",
        "palette": {
            "leather": "#35502f", "leather_light": "#507848", "leather_dark": "#1e2f1a",
            "metal": "#7e6a3a", "metal_light": "#b09655", "metal_dark": "#4e401f",
            "pages": "#ded1ac", "pages_line": "#b9aa7f",
            "gem": "#6f9e3f", "gem_light": "#a8d66a", "gem_dark": "#3d5f1d",
            "ribbon": "#b7cf7a",
        },
        "emblem": "leaf", "bands": 2, "clasp": False, "corners": False,
        "ribbon": True, "spine_caps": False, "badge": False,
    },
    {
        "id": "spellslinger_grimoire",
        "palette": {
            "leather": "#2d2a52", "leather_light": "#49447a", "leather_dark": "#181631",
            "metal": "#8b8fa3", "metal_light": "#c7cbe0", "metal_dark": "#505468",
            "pages": "#d7cbe6", "pages_line": "#b5a6ca",
            "gem": "#8d4fc4", "gem_light": "#c08ff0", "gem_dark": "#4f2675",
            "ribbon": "#b47ad8",
        },
        "emblem": "star", "bands": 2, "clasp": True, "corners": False,
        "ribbon": False, "spine_caps": True, "badge": True,
    },
    {
        "id": "archmage_grimoire",
        "palette": {
            "leather": "#241d3e", "leather_light": "#3e3564", "leather_dark": "#120e21",
            "metal": "#b08d3f", "metal_light": "#e7c96f", "metal_dark": "#715823",
            "pages": "#d8cde4", "pages_line": "#b3a6c6",
            "gem": "#3fb8b0", "gem_light": "#82e8df", "gem_dark": "#1b6b66",
            "ribbon": "#d8b85a",
        },
        "emblem": "eye", "bands": 4, "clasp": True, "corners": True,
        "ribbon": True, "spine_caps": True, "badge": True,
    },
)


class Canvas:
    def __init__(self, width: int, height: int):
        self.width = width
        self.height = height
        self.pixels = [[(0, 0, 0, 0)] * width for _ in range(height)]

    def pixel(self, x: int, y: int, color: str) -> None:
        if 0 <= x < self.width and 0 <= y < self.height:
            self.pixels[y][x] = hex_to_rgba(color)

    def rect(self, x: int, y: int, w: int, h: int, color: str) -> None:
        rgba = hex_to_rgba(color)
        for py in range(y, y + h):
            for px in range(x, x + w):
                if 0 <= px < self.width and 0 <= py < self.height:
                    self.pixels[py][px] = rgba

    def border(self, x: int, y: int, w: int, h: int, color: str) -> None:
        self.rect(x, y, w, 1, color)
        self.rect(x, y + h - 1, w, 1, color)
        self.rect(x, y, 1, h, color)
        self.rect(x + w - 1, y, 1, h, color)

    def region(self, name: str) -> tuple[int, int, int, int]:
        return REGIONS[name]


def hex_to_rgba(value: str) -> tuple[int, int, int, int]:
    value = value.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), 255)


def panel(canvas: Canvas, x: int, y: int, w: int, h: int, palette: dict, emblem: str | None) -> None:
    canvas.rect(x, y, w, h, palette["leather"])
    canvas.border(x, y, w, h, palette["leather_dark"])
    if w > 2 and h > 2:
        canvas.rect(x + 1, y + 1, w - 2, 1, palette["leather_light"])
        canvas.rect(x + 1, y + 1, 1, h - 2, palette["leather_light"])
        canvas.rect(x + 2, y + 2, w - 4, 1, palette["leather_dark"])
    if emblem:
        draw_emblem(canvas, x + (w - 7) // 2, y + (h - 5) // 2, palette, emblem)


def draw_emblem(canvas: Canvas, x: int, y: int, palette: dict, emblem: str) -> None:
    colors = {
        "g": palette["gem"],
        "l": palette["gem_light"],
        "d": palette["gem_dark"],
        "m": palette["metal_light"],
    }
    for row_index, row in enumerate(EMBLEMS[emblem]):
        for column_index, symbol in enumerate(row):
            if symbol in colors:
                canvas.pixel(x + column_index, y + row_index, colors[symbol])


def paint_pages(canvas: Canvas, x: int, y: int, w: int, h: int, palette: dict, stripes: bool) -> None:
    canvas.rect(x, y, w, h, palette["pages"])
    canvas.border(x, y, w, h, palette["pages_line"])
    if stripes:
        for offset in range(1, h - 1, 2):
            canvas.rect(x + 1, y + offset, w - 2, 1, palette["pages_line"])


def paint_detail(canvas: Canvas, x: int, y: int, w: int, h: int, colors: tuple[str, str, str]) -> None:
    """Paint a 2x2 blocky plate: highlight, body, body, shadow."""
    light, body, dark = colors
    canvas.pixel(x, y, light)
    canvas.pixel(x + 1, y, body)
    canvas.pixel(x, y + 1, body)
    canvas.pixel(x + 1, y + 1, dark)


def paint_texture(book: dict) -> Canvas:
    palette = book["palette"]
    canvas = Canvas(TEXTURE_SIZE, TEXTURE_SIZE)

    panel(canvas, *REGIONS["cover_front"], palette, book["emblem"])
    panel(canvas, *REGIONS["cover_back"], palette, book["emblem"])

    canvas.rect(*REGIONS["cover_short"], palette["leather"])
    canvas.rect(*REGIONS["cover_long"], palette["leather"])

    x, y, w, h = REGIONS["spine_top"]
    canvas.rect(x, y, w, h, palette["leather"])
    for position in BAND_Z[book["bands"]]:
        row = y + round(position - SPINE_Z_START)
        canvas.rect(x, row, w, 1, palette["metal_light"])
        canvas.rect(x, row + 1, w, 1, palette["metal_dark"])

    x, y, w, h = REGIONS["spine_side"]
    canvas.rect(x, y, w, h, palette["leather"])
    canvas.pixel(x, y, palette["leather_dark"])
    canvas.pixel(x + w - 1, y, palette["leather_dark"])

    canvas.rect(*REGIONS["spine_end"], palette["leather_dark"])

    paint_pages(canvas, *REGIONS["pages_main"], palette, stripes=True)
    paint_pages(canvas, *REGIONS["pages_short"], palette, stripes=False)
    paint_pages(canvas, *REGIONS["pages_long"], palette, stripes=False)

    paint_detail(canvas, *REGIONS["metal"],
                 (palette["metal_light"], palette["metal"], palette["metal_dark"]))
    paint_detail(canvas, *REGIONS["gem"],
                 (palette["gem_light"], palette["gem"], palette["gem_dark"]))
    paint_detail(canvas, *REGIONS["ribbon"],
                 (palette["ribbon"], palette["ribbon"], palette["leather_dark"]))

    return canvas


def face_region(material: str, face: str) -> str:
    if material in ("cover_front", "cover_back"):
        if face in ("west", "east"):
            return "cover_front" if material == "cover_front" else "cover_back"
        if face in ("north", "south"):
            return "cover_short"
        return "cover_long"
    if material == "spine":
        if face in ("west", "east"):
            return "spine_side"
        if face in ("north", "south"):
            return "spine_end"
        return "spine_top"
    if material == "pages":
        if face in ("west", "east"):
            return "pages_main"
        if face in ("north", "south"):
            return "pages_short"
        return "pages_long"
    return material


def uv_rect(region: str) -> list[float]:
    """Pixel rectangle of an atlas region, expressed in 16-unit model UV space."""
    x, y, w, h = REGIONS[region]
    values = (x * UV_SCALE, y * UV_SCALE, (x + w) * UV_SCALE, (y + h) * UV_SCALE)
    return [round(value, 4) for value in values]


def element(name: str, start: list[float], end: list[float], material: str) -> dict:
    faces = {}
    for face in FACES:
        region = face_region(material, face)
        faces[face] = {"uv": uv_rect(region), "texture": "#0"}
    return {
        "name": name,
        "from": start,
        "to": end,
        "faces": faces,
    }


def book_elements(book: dict) -> list[dict]:
    elements = [
        element("back_cover", [9, 0, 3], [10, 7, 13], "cover_back"),
        element("front_cover", [6, 0, 3], [7, 7, 13], "cover_front"),
        element("spine", [7, 6, 3], [9, 7, 13], "spine"),
        element("pages", [7, 1, 4], [9, 6, 12], "pages"),
    ]

    band_positions = BAND_Z[book["bands"]]
    for index, position in enumerate(band_positions):
        elements.append(element(
            f"spine_band_{index}", [7, 7, position], [9, 8, position + BAND_WIDTH], "metal"))

    if book["spine_caps"]:
        elements.append(element("spine_cap_bottom", [7, 7, 3], [9, 8, 4], "metal"))
        elements.append(element("spine_cap_top", [7, 7, 12], [9, 8, 13], "metal"))

    if book["clasp"]:
        elements.append(element("clasp", [5.5, 2.5, 11.0], [6.0, 4.5, 13.0], "metal"))
        elements.append(element("clasp_gem", [5.0, 3.0, 11.5], [5.5, 4.0, 12.5], "gem"))

    if book["badge"]:
        elements.append(element("badge", [5.5, 5.0, 4.0], [6.0, 6.0, 5.0], "metal"))
        elements.append(element("badge_gem", [5.0, 5.25, 4.25], [5.5, 5.75, 4.75], "gem"))

    if book["corners"]:
        elements.append(element("corner_low", [5.5, 0, 3], [6.0, 1.0, 4.0], "metal"))
        elements.append(element("corner_high", [5.5, 6.0, 12.0], [6.0, 7, 13], "metal"))
        elements.append(element("corner_back_low", [10, 0, 3], [10.5, 1.0, 4.0], "metal"))
        elements.append(element("corner_back_high", [10, 6.0, 12.0], [10.5, 7, 13], "metal"))

    if book["ribbon"]:
        elements.append(element("ribbon", [7, -1.0, 12.0], [9, 0, 13.0], "ribbon"))

    return elements


def book_base_model(book: dict) -> dict:
    return {
        "credit": "Generated by tools/books/generate_books.py",
        "elements": book_elements(book),
        "display": {
            "ground": {
                "rotation": [-90, 0, 0],
                "translation": [0, 0, -4],
                "scale": [0.5, 0.5, 0.5],
            },
            "thirdperson_righthand": {
                "rotation": [90, 180, 0],
                "translation": [0, -2, 2],
                "scale": [0.625, 0.625, 0.625],
            },
            "thirdperson_lefthand": {
                "rotation": [90, 180, 0],
                "translation": [0, -2, 2],
                "scale": [0.625, 0.625, 0.625],
            },
            "firstperson_righthand": {
                "rotation": [-137, 10, 90],
                "translation": [-4.25, 2, -3.75],
                "scale": [0.625, 0.625, 0.625],
            },
            "firstperson_lefthand": {
                "rotation": [-137, 10, -90],
                "translation": [4.25, 2, -3.25],
                "scale": [0.625, 0.625, 0.625],
            },
            "head": {
                "rotation": [0, 0, -90],
                "translation": [4, 8.5, 0],
                "scale": [0.625, 0.625, 0.625],
            },
        },
        "gui_light": "front",
    }


def book_item_model(book: dict) -> dict:
    return {
        "parent": "minecraft:item/handheld",
        "loader": "neoforge:separate_transforms",
        "base": {
            "parent": f"sighmonk_spells_gear:item/{book['id']}_model",
            "textures": {
                "0": f"sighmonk_spells_gear:item/{book['id']}",
                "particle": f"sighmonk_spells_gear:item/{book['id']}",
            },
        },
        "perspectives": {
            "gui": {
                "parent": "minecraft:item/generated",
                "textures": {
                    "layer0": f"sighmonk_spells_gear:item/{book['id']}_icon",
                },
            },
        },
    }


def paint_icon(book: dict) -> Canvas:
    palette = book["palette"]
    canvas = Canvas(ICON_SIZE, ICON_SIZE)

    # Cover, spine and page block, centred and readable at 16 px.
    canvas.rect(3, 2, 10, 12, palette["leather_dark"])
    canvas.rect(4, 3, 8, 10, palette["leather"])
    canvas.rect(4, 3, 1, 10, palette["leather_light"])
    canvas.rect(11, 3, 2, 10, palette["pages"])
    canvas.rect(11, 3, 2, 1, palette["pages_line"])
    canvas.rect(11, 7, 2, 1, palette["pages_line"])
    canvas.rect(11, 11, 2, 1, palette["pages_line"])

    # Metal clasp or corner hint.
    if book["clasp"]:
        canvas.rect(10, 6, 3, 3, palette["metal_dark"])
        canvas.rect(10, 6, 3, 1, palette["metal_light"])
        canvas.pixel(11, 7, palette["gem"])
    elif book["corners"]:
        canvas.pixel(4, 3, palette["metal_light"])
        canvas.pixel(11, 11, palette["metal_light"])

    emblem = EMBLEMS[book["emblem"]]
    emblem_x = 4 + (7 - len(emblem[0])) // 2
    emblem_y = 3 + (10 - len(emblem)) // 2
    colors = {
        "g": palette["gem"],
        "l": palette["gem_light"],
        "d": palette["gem_dark"],
        "m": palette["metal_light"],
    }
    for row_index, row in enumerate(emblem):
        for column_index, symbol in enumerate(row):
            if symbol in colors:
                canvas.pixel(emblem_x + column_index, emblem_y + row_index, colors[symbol])

    return canvas



def write_png(path: Path, canvas: Canvas, scale: int = 1) -> None:
    width = canvas.width * scale
    height = canvas.height * scale
    rows = []
    for y in range(canvas.height):
        row = bytearray()
        for x in range(canvas.width):
            pixel = canvas.pixels[y][x]
            for _ in range(scale):
                row.extend(pixel)
        for _ in range(scale):
            rows.append(bytes(row))
    raw = b"".join(b"\x00" + row for row in rows)

    def chunk(tag: bytes, data: bytes) -> bytes:
        return (struct.pack(">I", len(data)) + tag + data
                + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF))

    header = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("wb") as handle:
        handle.write(b"\x89PNG\r\n\x1a\n")
        handle.write(chunk(b"IHDR", header))
        handle.write(chunk(b"IDAT", zlib.compress(raw, 9)))
        handle.write(chunk(b"IEND", b""))


def uv_to_pixels(uv: list[float]) -> tuple[int, int, int, int]:
    """Map a 16-unit model UV back onto the atlas, for verification."""
    return tuple(round(value / UV_SCALE) for value in uv)


def contains(outer: tuple[int, int, int, int], inner: tuple[int, int, int, int]) -> bool:
    """Both rectangles are (x1, y1, x2, y2) pixel bounds."""
    ox1, oy1, ox2, oy2 = outer
    ix1, iy1, ix2, iy2 = inner
    return ox1 <= ix1 and oy1 <= iy1 and ix2 <= ox2 and iy2 <= oy2


def region_bounds(region: tuple[int, int, int, int]) -> tuple[int, int, int, int]:
    x, y, w, h = region
    return (x, y, x + w, y + h)


def png_size(path: Path) -> tuple[int, int]:
    data = path.read_bytes()[:24]
    return struct.unpack(">II", data[16:24])


def validate() -> list[str]:
    problems = []
    ids = set()
    for book in BOOKS:
        book_id = book["id"]
        ids.add(book_id)
        base = book_base_model(book)
        wrapper = book_item_model(book)

        if wrapper["base"]["parent"] != f"sighmonk_spells_gear:item/{book_id}_model":
            problems.append(f"{book_id}: bad base model reference")
        if wrapper["perspectives"]["gui"]["textures"]["layer0"] != \
                f"sighmonk_spells_gear:item/{book_id}_icon":
            problems.append(f"{book_id}: bad GUI icon reference")
        if "texture_size" in base:
            problems.append(
                f"{book_id}: texture_size is not supported on 1.21.1; UVs must use 16 units")

        texture = paint_texture(book)
        for item in base["elements"]:
            start, end = item["from"], item["to"]
            if not all(a < b for a, b in zip(start, end)):
                problems.append(f"{book_id}: element {item['name']} has non-positive size")
                continue
            thin = [
                axis for axis, size in zip("xyz", (b - a for a, b in zip(start, end)))
                if size < MIN_DETAIL - 1e-6
            ]
            if thin:
                problems.append(
                    f"{book_id}: element {item['name']} is thinner than {MIN_DETAIL} units on "
                    f"{'/'.join(thin)}; it would render as a hairline")
            for face, data in item["faces"].items():
                u1, v1, u2, v2 = data["uv"]
                if not (0 <= u1 < u2 <= UV_UNITS and 0 <= v1 < v2 <= UV_UNITS):
                    problems.append(
                        f"{book_id}: {item['name']}.{face} UV outside the 16-unit space "
                        f"{data['uv']}")
                    continue
                if data["texture"] != "#0":
                    problems.append(f"{book_id}: {item['name']}.{face} bad texture key")
                if any(abs(value / UV_SCALE - round(value / UV_SCALE)) > 1e-4
                       for value in data["uv"]):
                    problems.append(
                        f"{book_id}: {item['name']}.{face} UV {data['uv']} is off the "
                        f"{TEXTURE_SIZE}x{TEXTURE_SIZE} texel grid")
                    continue
                rect = uv_to_pixels(data["uv"])
                if not any(contains(region_bounds(region), rect) for region in REGIONS.values()):
                    problems.append(
                        f"{book_id}: {item['name']}.{face} UV {rect} is outside every atlas region")
                    continue
                transparent = [
                    (px, py)
                    for py in range(rect[1], rect[3])
                    for px in range(rect[0], rect[2])
                    if texture.pixels[py][px][3] != 255
                ]
                if transparent:
                    problems.append(
                        f"{book_id}: {item['name']}.{face} UV {rect} samples transparent pixels "
                        f"({len(transparent)} of them)")

    if len(ids) != len(BOOKS):
        problems.append("duplicate book ids")

    regions = list(REGIONS.values())
    for index, first in enumerate(regions):
        x1, y1, w1, h1 = first
        for second in regions[index + 1:]:
            x2, y2, w2, h2 = second
            if x1 < x2 + w2 and x2 < x1 + w1 and y1 < y2 + h2 and y2 < y1 + h1:
                problems.append(f"atlas regions overlap: {first} and {second}")

    for name in DETAIL_REGIONS:
        _, _, width, height = REGIONS[name]
        if (width, height) != (2, 2):
            problems.append(
                f"detail region {name} is {width}x{height}; accessory faces need the 2x2 "
                f"blocky plate")

    icons = {}
    for book in BOOKS:
        icon = paint_icon(book)
        icons[book["id"]] = tuple(tuple(row) for row in icon.pixels)
        palette = book["palette"]
        emblem_colors = {
            hex_to_rgba(palette[key]) for key in ("gem", "gem_light", "gem_dark")
        }
        gem_texels = sum(
            1 for row in icon.pixels for pixel in row if pixel in emblem_colors
        )
        if gem_texels < 10:
            problems.append(
                f"{book['id']}: the {ICON_SIZE}x{ICON_SIZE} icon only shows {gem_texels} emblem "
                f"texels; the subclass emblem would not read")
    seen = {}
    for book_id, icon in icons.items():
        for other_id, other in seen.items():
            delta = sum(
                1
                for row_a, row_b in zip(icon, other)
                for pixel_a, pixel_b in zip(row_a, row_b)
                if pixel_a != pixel_b
            )
            if delta < ICON_DELTA:
                problems.append(
                    f"{book_id} and {other_id} icons differ in only {delta} texels; "
                    f"subclasses must stay distinguishable in the GUI")
        seen[book_id] = icon

    for book in BOOKS:
        for name, expected in ((f"{book['id']}.png", (TEXTURE_SIZE, TEXTURE_SIZE)),
                               (f"{book['id']}_icon.png", (ICON_SIZE, ICON_SIZE))):
            path = TEXTURES / name
            if not path.exists():
                problems.append(f"missing texture {name}")
                continue
            size = png_size(path)
            if size != expected:
                problems.append(f"{name} is {size[0]}x{size[1]}, expected {expected[0]}x{expected[1]}")

    return problems


def stale_outputs() -> list[str]:
    expected = []
    for book in BOOKS:
        expected.append((MODELS / f"{book['id']}_model.json", book_base_model(book)))
        expected.append((MODELS / f"{book['id']}.json", book_item_model(book)))

    stale = []
    for path, model in expected:
        if not path.exists():
            stale.append(f"missing {path.name}")
            continue
        if path.read_text(encoding="utf-8") != json.dumps(model, indent=2) + "\n":
            stale.append(f"{path.name} does not match the generator")
    return stale


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="validate without writing")
    parser.add_argument("--preview", type=Path, help="write an upscaled contact sheet")
    args = parser.parse_args()

    if not args.check:
        MODELS.mkdir(parents=True, exist_ok=True)
        TEXTURES.mkdir(parents=True, exist_ok=True)
        for book in BOOKS:
            base_path = MODELS / f"{book['id']}_model.json"
            item_path = MODELS / f"{book['id']}.json"
            base_path.write_text(json.dumps(book_base_model(book), indent=2) + "\n", encoding="utf-8")
            item_path.write_text(json.dumps(book_item_model(book), indent=2) + "\n", encoding="utf-8")
            write_png(TEXTURES / f"{book['id']}.png", paint_texture(book))
            write_png(TEXTURES / f"{book['id']}_icon.png", paint_icon(book))
            print(f"wrote {item_path.relative_to(ROOT)}, base model and textures")


    if args.preview:
        sheet = Canvas(TEXTURE_SIZE * 4, TEXTURE_SIZE * 2)
        for index, book in enumerate(BOOKS):
            texture = paint_texture(book)
            offset_x = (index % 4) * TEXTURE_SIZE
            offset_y = (index // 4) * TEXTURE_SIZE
            for y in range(TEXTURE_SIZE):
                for x in range(TEXTURE_SIZE):
                    sheet.pixels[offset_y + y][offset_x + x] = texture.pixels[y][x]
        write_png(args.preview, sheet, scale=4)
        print(f"wrote preview {args.preview}")

    problems = validate()
    if args.check:
        problems.extend(f"stale output: {stale}" for stale in stale_outputs())
    if problems:
        for problem in problems:
            print(f"FAIL: {problem}")
        raise SystemExit(1)
    print(f"OK: {len(BOOKS)} books, {len(REGIONS)} atlas regions")


if __name__ == "__main__":
    main()
