"""Draw one flat illustration per menu item, chosen from the item's name.

The sample data pointed image_url at a Cloud Storage bucket that does not
exist, so every picture on the menu was a broken link. These are generated
locally instead: small, consistent, and served from the application itself.
"""
import math
import pathlib
import random
import re
import sys

W, H = 400, 300

# Warm, food-friendly backdrops. Each item picks one from its own name, so the
# choice is stable across runs.
BACKDROPS = [
    ("#fdf3e3", "#f6e3c9"),
    ("#f4f1e8", "#e6e2d2"),
    ("#fdeee9", "#f8dcd2"),
    ("#eef4ee", "#dce9dd"),
    ("#f7f0f6", "#ebdcea"),
    ("#fef6e8", "#f7e6c4"),
]

PLATE = "#ffffff"
PLATE_SHADE = "#efece4"
BOWL = "#fbfaf7"
BOWL_SHADE = "#e3ded3"
OUTLINE = "#2f2a24"


def esc(text):
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


def slug(name):
    return re.sub(r"[^a-z0-9]+", "-", name.lower()).strip("-")


def rng_for(name):
    return random.Random(sum(ord(c) * (i + 7) for i, c in enumerate(name)))


# --------------------------------------------------------------- primitives

def backdrop(name):
    top, bottom = BACKDROPS[sum(map(ord, name)) % len(BACKDROPS)]
    return f"""
  <defs>
    <linearGradient id="bg" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0%" stop-color="{top}"/>
      <stop offset="100%" stop-color="{bottom}"/>
    </linearGradient>
    <radialGradient id="halo" cx="50%" cy="46%" r="52%">
      <stop offset="0%" stop-color="#ffffff" stop-opacity=".75"/>
      <stop offset="100%" stop-color="#ffffff" stop-opacity="0"/>
    </radialGradient>
  </defs>
  <rect width="{W}" height="{H}" fill="url(#bg)"/>
  <rect width="{W}" height="{H}" fill="url(#halo)"/>"""


def shadow(cx=200, cy=232, rx=118, ry=17):
    return f'\n  <ellipse cx="{cx}" cy="{cy}" rx="{rx}" ry="{ry}" fill="#000" opacity=".07"/>'


def plate(cx=200, cy=196, rx=118, ry=40):
    """A plate seen at a low angle."""
    return f"""
  <ellipse cx="{cx}" cy="{cy + 6}" rx="{rx}" ry="{ry}" fill="{PLATE_SHADE}"/>
  <ellipse cx="{cx}" cy="{cy}" rx="{rx}" ry="{ry}" fill="{PLATE}"/>
  <ellipse cx="{cx}" cy="{cy}" rx="{rx - 26}" ry="{ry - 11}" fill="none"
           stroke="{PLATE_SHADE}" stroke-width="2"/>"""


def bowl(cx=200, cy=158, rx=104, ry=26, depth=86, body="#f3eee4"):
    """A bowl: contents are drawn between the body and the rim."""
    return (
        f'\n  <path d="M{cx - rx} {cy} a{rx} {depth} 0 0 0 {rx * 2} 0 Z" fill="{body}"/>'
        f'\n  <path d="M{cx - rx} {cy} a{rx} {depth} 0 0 0 {rx * 2} 0 Z" fill="#000" opacity=".06"/>'
    )


def bowl_rim(cx=200, cy=158, rx=104, ry=26):
    return (
        f'\n  <ellipse cx="{cx}" cy="{cy}" rx="{rx}" ry="{ry}" fill="none" '
        f'stroke="{BOWL}" stroke-width="9"/>'
        f'\n  <ellipse cx="{cx}" cy="{cy}" rx="{rx}" ry="{ry}" fill="none" '
        f'stroke="{BOWL_SHADE}" stroke-width="2"/>'
    )


def broth(cx=200, cy=158, rx=96, ry=22, fill="#e8b45a"):
    return f'\n  <ellipse cx="{cx}" cy="{cy}" rx="{rx}" ry="{ry}" fill="{fill}"/>'


def steam(x=200, y=92, count=3, spread=30):
    out = []
    for i in range(count):
        sx = x - spread + i * spread
        out.append(
            f'\n  <path d="M{sx} {y + 26} c-9 -11 9 -18 0 -30 c-8 -10 7 -16 2 -24" '
            f'fill="none" stroke="#ffffff" stroke-width="5" stroke-linecap="round" opacity=".7"/>'
        )
    return "".join(out)


def blob(cx, cy, r, fill, stroke=None, rot=0):
    s = f' stroke="{stroke}" stroke-width="2"' if stroke else ""
    return (f'\n  <ellipse cx="{cx}" cy="{cy}" rx="{r}" ry="{r * 0.78}" fill="{fill}"{s}'
            f' transform="rotate({rot} {cx} {cy})"/>')


def scatter(items, cx, cy, rx, ry, rnd):
    """Lays pieces of food over the surface of a plate or bowl."""
    out = []
    for i, (r, fill, stroke) in enumerate(items):
        angle = rnd.uniform(0, math.tau)
        dist = math.sqrt(rnd.uniform(0, 1))
        x = cx + math.cos(angle) * rx * dist
        y = cy + math.sin(angle) * ry * dist
        out.append(blob(round(x), round(y), r, fill, stroke, rnd.randint(-40, 40)))
    return "".join(out)


def chili(cx, cy, rot=0, fill="#cf3b22"):
    return (f'\n  <g transform="rotate({rot} {cx} {cy})">'
            f'<path d="M{cx - 16} {cy} q8 -11 18 -8 q12 4 14 8 q-10 9 -18 8 q-10 -1 -14 -8 Z" fill="{fill}"/>'
            f'<path d="M{cx + 14} {cy - 2} l8 -6" stroke="#5c8a3a" stroke-width="3" '
            f'stroke-linecap="round" fill="none"/></g>')


def greens(cx, cy, fill="#5f9b4a"):
    return (f'\n  <path d="M{cx} {cy} q-14 -10 -22 -3 q6 12 22 3 Z" fill="{fill}"/>'
            f'\n  <path d="M{cx} {cy} q12 -12 22 -6 q-5 13 -22 6 Z" fill="{fill}" opacity=".85"/>')


# ------------------------------------------------------------- dish recipes

def stir_fry(name, rnd, protein="#b4652f", accent="#e0a33a"):
    """Diced pieces tossed on a plate, with chilli and peanuts."""
    pieces = []
    for _ in range(13):
        pieces.append((rnd.randint(11, 16), protein, "#8d4a1d"))
    for _ in range(6):
        pieces.append((rnd.randint(6, 9), accent, None))
    body = plate() + scatter(pieces, 200, 188, 76, 23, rnd)
    body += chili(150, 176, -16)
    body += chili(252, 196, 14)
    body += greens(206, 170)
    return body


def saucy_cubes(name, rnd, sauce="#c8402a", cube="#f3e4bd"):
    """Soft cubes in a red sauce, served in a bowl."""
    body = bowl() + broth(fill=sauce)
    pieces = [(rnd.randint(11, 15), cube, "#d9c79a") for _ in range(11)]
    body += scatter(pieces, 200, 156, 72, 15, rnd)
    body += f'\n  <ellipse cx="200" cy="156" rx="96" ry="22" fill="{sauce}" opacity=".22"/>'
    body += greens(232, 146, "#3f8f3a")
    body += bowl_rim()
    return body


def sliced_meat(name, rnd, sauce="#bf3420", slice_fill="#e8b7a2"):
    """Thin slices floating in chilli oil."""
    body = bowl() + broth(fill=sauce)
    for i in range(7):
        x = 148 + (i % 4) * 34 + rnd.randint(-6, 6)
        y = 146 + (i // 4) * 18 + rnd.randint(-4, 4)
        body += (f'\n  <path d="M{x} {y} q16 -12 34 -4 q-6 14 -24 12 q-12 -2 -10 -8 Z" '
                 f'fill="{slice_fill}" stroke="#c98d78" stroke-width="1.5" '
                 f'transform="rotate({rnd.randint(-25, 25)} {x} {y})"/>')
    body += chili(160, 166, -10)
    body += chili(244, 152, 20)
    body += bowl_rim()
    return body


def glazed(name, rnd, glaze="#e07a2f", piece="#f0a24b"):
    """Battered chunks with a glossy glaze."""
    pieces = [(rnd.randint(13, 18), piece, glaze) for _ in range(11)]
    body = plate() + scatter(pieces, 200, 188, 72, 22, rnd)
    body += f'\n  <ellipse cx="200" cy="192" rx="80" ry="24" fill="{glaze}" opacity=".18"/>'
    body += greens(248, 176)
    return body


def fried_rice(name, rnd):
    body = plate()
    body += '\n  <path d="M120 194 q80 -62 160 0 q-80 28 -160 0 Z" fill="#e9cf8f"/>'
    body += '\n  <path d="M132 188 q68 -48 136 0 q-68 22 -136 0 Z" fill="#f7e8bd"/>'
    grains = []
    for _ in range(40):
        grains.append((rnd.randint(4, 6), rnd.choice(["#fdf6e0", "#edd79b", "#dcbe74"]), None))
    body += scatter(grains, 200, 180, 64, 15, rnd)
    for _ in range(6):
        x, y = rnd.randint(156, 248), rnd.randint(166, 192)
        body += (f'\n  <path d="M{x} {y} q10 -10 18 -2 q-4 11 -14 9 q-7 -2 -4 -7 Z" '
                 f'fill="#f58a6d" stroke="#df6e52" stroke-width="1.5"/>')
    body += greens(166, 174)
    body += blob(236, 176, 5, "#5f9b4a")
    return body


def noodle_soup(name, rnd, broth_fill="#d9682f"):
    body = bowl() + broth(fill=broth_fill)
    for i in range(7):
        y = 148 + i * 4
        body += (f'\n  <path d="M132 {y} q34 -16 68 0 q34 16 68 0" fill="none" '
                 f'stroke="#f6e2ad" stroke-width="5" stroke-linecap="round" opacity=".95"/>')
    body += chili(158, 168, -12)
    body += greens(240, 152)
    body += bowl_rim()
    body += steam(200, 70)
    return body


def clear_soup(name, rnd, broth_fill="#d8a447"):
    body = bowl(depth=78) + broth(fill=broth_fill)
    for _ in range(9):
        x, y = rnd.randint(150, 250), rnd.randint(146, 168)
        body += (f'\n  <path d="M{x} {y} q9 -6 16 -1 q-5 8 -12 6 q-6 -1 -4 -5 Z" '
                 f'fill="#f3e6c6" opacity=".9"/>')
    body += greens(226, 150)
    body += bowl_rim()
    body += steam(200, 74)
    return body


def rolls(name, rnd):
    body = plate()
    for i in range(4):
        x = 146 + i * 36
        y = 178 + (i % 2) * 14
        body += (f'\n  <g transform="rotate({-18 + i * 11} {x} {y})">'
                 f'<rect x="{x - 13}" y="{y - 30}" width="26" height="58" rx="13" '
                 f'fill="#e8a94d" stroke="#c9842f" stroke-width="2"/>'
                 f'<path d="M{x - 7} {y - 20} l14 0" stroke="#c9842f" stroke-width="2" '
                 f'stroke-linecap="round"/></g>')
    body += greens(262, 196)
    return body


def drink(name, rnd, liquid="#6b3a21"):
    body = shadow(200, 248, 72, 12)
    body += ('\n  <path d="M152 92 L166 232 q34 10 68 0 L248 92 Z" fill="#ffffff" opacity=".55"/>'
             f'\n  <path d="M157 112 L169 228 q31 9 62 0 L243 112 Z" fill="{liquid}"/>')
    for _ in range(8):
        x, y = rnd.randint(170, 232), rnd.randint(130, 214)
        body += f'\n  <circle cx="{x}" cy="{y}" r="{rnd.randint(3, 6)}" fill="#ffffff" opacity=".3"/>'
    body += ('\n  <path d="M152 92 L248 92" stroke="#ffffff" stroke-width="8" stroke-linecap="round"/>'
             '\n  <rect x="206" y="52" width="11" height="78" rx="5" fill="#d8443a" '
             'transform="rotate(12 211 90)"/>'
             '\n  <ellipse cx="200" cy="92" rx="48" ry="11" fill="#ffffff" opacity=".75"/>')
    return body


def pudding(name, rnd, body_fill="#f6c343"):
    body = plate(cy=206, rx=104, ry=33)
    body += (f'\n  <path d="M150 198 q8 -74 50 -74 q42 0 50 74 Z" fill="{body_fill}"/>'
             f'\n  <path d="M150 198 q8 -74 50 -74 q14 0 24 16 q-32 10 -40 58 Z" '
             f'fill="#ffffff" opacity=".28"/>')
    body += '\n  <circle cx="200" cy="120" r="10" fill="#d8443a"/>'
    body += '\n  <path d="M200 112 q6 -12 14 -14" stroke="#5f9b4a" stroke-width="3" fill="none" stroke-linecap="round"/>'
    body += greens(252, 196)
    return body


def platter(name, rnd, count=4, lead=None):
    """A shared tray. `lead` is the colour of the main dish, taken from the
    dish the set meal is named after, so two combos never look alike."""
    body = shadow(200, 240, 136, 18)
    body += ('\n  <rect x="58" y="120" width="284" height="118" rx="24" fill="#ffffff"/>'
             '\n  <rect x="58" y="120" width="284" height="118" rx="24" fill="none" '
             f'stroke="{PLATE_SHADE}" stroke-width="3"/>')

    palette = [("#c8402a", "#f3e4bd"), ("#b4652f", "#e0a33a"),
               ("#d9682f", "#f6e2ad"), ("#e07a2f", "#f0a24b"),
               ("#5f9b4a", "#dcecd2"), ("#d8a447", "#f3e6c6")]
    # Rotate the palette by the name, so the sides differ between set meals.
    shift = sum(map(ord, name)) % len(palette)
    palette = palette[shift:] + palette[:shift]
    if lead:
        palette = [lead] + [p for p in palette if p != lead]

    if count <= 3:
        # One large main dish with two smaller sides beside it.
        base, top = palette[0]
        body += f'\n  <ellipse cx="200" cy="186" rx="52" ry="33" fill="{PLATE_SHADE}"/>'
        body += f'\n  <ellipse cx="200" cy="180" rx="52" ry="33" fill="#fdfcf9"/>'
        body += f'\n  <ellipse cx="200" cy="180" rx="40" ry="24" fill="{base}"/>'
        body += scatter([(rnd.randint(7, 11), top, None) for _ in range(8)],
                        200, 180, 24, 13, rnd)
        for i, cx in enumerate((110, 290)):
            sb, st = palette[(i + 1) % len(palette)]
            body += f'\n  <ellipse cx="{cx}" cy="{190}" rx="34" ry="22" fill="{PLATE_SHADE}"/>'
            body += f'\n  <ellipse cx="{cx}" cy="{185}" rx="34" ry="22" fill="#fdfcf9"/>'
            body += f'\n  <ellipse cx="{cx}" cy="{185}" rx="25" ry="15" fill="{sb}"/>'
            body += scatter([(rnd.randint(5, 8), st, None) for _ in range(5)],
                            cx, 185, 14, 8, rnd)
        return body

    columns = 2 if count == 4 else min(count, 3)
    rows = (count + columns - 1) // columns
    for i in range(count):
        col, row = i % columns, i // columns
        cx = 58 + 284 / (columns + 1) * (col + 1)
        cy = (158 if rows > 1 else 180) + row * 48
        base, top = palette[i % len(palette)]
        body += f'\n  <ellipse cx="{round(cx)}" cy="{cy + 5}" rx="38" ry="24" fill="{PLATE_SHADE}"/>'
        body += f'\n  <ellipse cx="{round(cx)}" cy="{cy}" rx="38" ry="24" fill="#fdfcf9"/>'
        body += f'\n  <ellipse cx="{round(cx)}" cy="{cy}" rx="28" ry="16" fill="{base}"/>'
        body += scatter([(rnd.randint(5, 8), top, None) for _ in range(6)],
                        round(cx), cy, 16, 8, rnd)
    return body


def two_plates(name, rnd):
    body = shadow(130, 228, 76, 13) + shadow(272, 228, 76, 13)
    for cx, base, top in ((130, "#c8402a", "#f3e4bd"), (272, "#b4652f", "#e0a33a")):
        body += f'\n  <ellipse cx="{cx}" cy="{196}" rx="76" ry="27" fill="{PLATE_SHADE}"/>'
        body += f'\n  <ellipse cx="{cx}" cy="{192}" rx="76" ry="27" fill="{PLATE}"/>'
        body += f'\n  <ellipse cx="{cx}" cy="{190}" rx="52" ry="17" fill="{base}"/>'
        pieces = [(rnd.randint(7, 11), top, None) for _ in range(7)]
        body += scatter(pieces, cx, 190, 32, 10, rnd)
    body += ('\n  <path d="M201 104 a13 13 0 0 1 24 0 q0 15 -24 30 q-24 -15 -24 -30 '
             'a13 13 0 0 1 24 0 Z" fill="#e06a62" opacity=".75"/>')
    return body


def noodle_set(name, rnd):
    body = bowl(cx=172, rx=86, ry=22, depth=74) + broth(cx=172, rx=79, ry=19, fill="#d9682f")
    for i in range(6):
        y = 150 + i * 4
        body += (f'\n  <path d="M108 {y} q32 -14 64 0 q32 14 64 0" fill="none" '
                 f'stroke="#f6e2ad" stroke-width="4.5" stroke-linecap="round"/>')
    body += greens(206, 146)
    body += bowl_rim(cx=172, rx=86, ry=22)
    body += f'\n  <ellipse cx="312" cy="206" rx="52" ry="19" fill="{PLATE_SHADE}"/>'
    body += f'\n  <ellipse cx="312" cy="202" rx="52" ry="19" fill="{PLATE}"/>'
    pieces = [(rnd.randint(7, 10), "#e8a94d", "#c9842f") for _ in range(5)]
    body += scatter(pieces, 312, 200, 26, 9, rnd)
    body += steam(172, 68, count=2, spread=26)
    return body


# ------------------------------------------------------- name -> illustration

def draw(name):
    """Picks an illustration from the words in the name.

    Matching is on whole words: a substring test would read "slices" and
    "rice" as "ice" and serve both of them as dessert.
    """
    rnd = rng_for(name)
    words = set(re.findall(r"[a-z]+", name.lower()))
    low = name.lower()

    def has(*candidates):
        return any(word in words for word in candidates)

    # Set meals are matched first, because their names also name a dish.
    if has("feast", "platter"):
        return "platter", platter(name, rnd, count=6 if has("feast") else 4)
    if has("couple", "couples"):
        return "two_plates", two_plates(name, rnd)
    if has("noodle", "noodles") and has("set", "lunch"):
        return "noodle_set", noodle_set(name, rnd)
    if has("combo", "set", "dinner", "meal"):
        leads = {"kung": ("#b4652f", "#e0a33a"), "pao": ("#b4652f", "#e0a33a"),
                 "tofu": ("#c8402a", "#f3e4bd"), "boiled": ("#bf3420", "#e8b7a2"),
                 "sour": ("#e07a2f", "#f0a24b"), "noodle": ("#d9682f", "#f6e2ad")}
        lead = next((v for k, v in leads.items() if k in words), None)
        return "platter", platter(name, rnd, count=3, lead=lead)

    if has("cola", "tea", "juice", "coffee", "soda", "water", "beer"):
        return "drink", drink(name, rnd)
    if has("pudding", "cake", "dessert", "ice", "tart", "mousse"):
        return "pudding", pudding(name, rnd)
    if has("noodle", "noodles", "ramen"):
        return "noodle_soup", noodle_soup(name, rnd)
    if has("soup", "broth"):
        return "clear_soup", clear_soup(name, rnd)
    if has("roll", "rolls", "dumpling", "dumplings", "bun", "buns", "wonton"):
        return "rolls", rolls(name, rnd)
    if has("rice"):
        return "fried_rice", fried_rice(name, rnd)
    if has("tofu"):
        return "saucy_cubes", saucy_cubes(name, rnd)
    if has("boiled", "slice", "slices", "sliced"):
        return "sliced_meat", sliced_meat(name, rnd)
    if "sweet and sour" in low:
        return "glazed", glazed(name, rnd)
    if has("salad", "vegetable", "vegetables", "greens", "broccoli"):
        return "greens_bowl", saucy_cubes(name, rnd, sauce="#5f9b4a", cube="#dcecd2")
    return "stir_fry", stir_fry(name, rnd)


def svg_for(name):
    style, body = draw(name)
    flat = any(k in name.lower() for k in ("cola", "feast", "platter", "couple"))
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" '
            f'width="{W}" height="{H}" role="img" aria-label="{esc(name)}">'
            f'\n  <!-- {esc(name)} / {style} -->'
            f'{backdrop(name)}'
            f'{"" if flat else shadow()}'
            f'\n  <g transform="translate(200 178) scale(1.16) translate(-200 -178)">'
            f'{body}\n  </g>\n</svg>\n'), style


ITEMS = [
    "Kung Pao Chicken", "Mapo Tofu", "Sichuan Boiled Pork Slices",
    "Sweet and Sour Pork", "Shrimp Fried Rice", "Spicy Noodle Soup",
    "Spring Rolls", "Cola", "Mango Pudding", "Hot and Sour Soup",
    "Kung Pao Combo", "Mapo Tofu Combo", "Boiled Pork Combo",
    "Noodle Lunch Set", "Family Feast for Four", "Couple's Dinner",
    "Sweet and Sour Combo", "Snack Platter",
]


def main(out_dir):
    out = pathlib.Path(out_dir)
    out.mkdir(parents=True, exist_ok=True)
    for name in ITEMS:
        markup, style = svg_for(name)
        path = out / (slug(name) + ".svg")
        path.write_text(markup, encoding="utf-8")
        print(f"{name:<30} {style}")


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "menu")
