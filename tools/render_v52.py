#!/usr/bin/env python3
"""800x480 1-bit previews for TemPad RSVP v5.2 TVA, bookmarks, and chapters."""
from __future__ import annotations

import math
import os
from PIL import Image, ImageDraw, ImageFont

W, H = 800, 480
OUT = "/opt/cursor/artifacts"
DOCS = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "docs", "screenshots")


def rgb(v: int) -> tuple[int, int, int]:
    return (v, v, v)


def font(size: int, bold: bool = False):
    path = (
        "/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf"
        if bold
        else "/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf"
    )
    if os.path.exists(path):
        return ImageFont.truetype(path, size)
    return ImageFont.load_default()


def save(img: Image.Image, name: str) -> None:
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(DOCS, exist_ok=True)
    img.save(os.path.join(OUT, name))
    img.save(os.path.join(DOCS, name))


def grid(d: ImageDraw.ImageDraw, fg) -> None:
    for x in range(18, W - 12, 12):
        for y in range(18, H - 12, 12):
            d.point((x, y), fill=fg)


def chrome(d: ImageDraw.ImageDraw, fg, bg, tab: str) -> None:
    d.rectangle((6, 6, W - 7, H - 7), outline=fg, width=2)
    tabs = [("TEMPAD", "TEMPAD"), ("GUIDEBOOK", "GUIDEBOOK"), ("ARCHIVE", "ARCHIVE")]
    slot = (W - 56) / 3
    for i, (label, key) in enumerate(tabs):
        left = 48 + i * slot
        if key == tab:
            d.rectangle((left, 10, left + slot - 4, 32), fill=fg)
            d.text((left + slot / 2, 21), label, fill=bg, font=font(13, True), anchor="mm")
        else:
            d.text((left + slot / 2, 21), label, fill=fg, font=font(13, True), anchor="mm")
    d.line((10, 36, W - 10, 36), fill=fg)
    d.rectangle((10, 42, 40, H - 52), outline=fg)
    for i, label in enumerate(("MON", "ERN", "ID", "CHR", "LIN")):
        top = 50 + i * 52
        d.rectangle((14, top, 36, top + 36), outline=fg)
        d.text((25, top + 22), label, fill=fg, font=font(9), anchor="mm")
    d.line((10, H - 48, W - 10, H - 48), fill=fg)
    cmds = [("PRUNE", True), ("TIME DOOR", False), ("BACK TO REALITY", False)]
    if tab == "GUIDEBOOK":
        cmds = [("< PREV", True), ("NEXT >", False), ("OPEN IN RSVP", False)]
    cw = (W - 20) / 3
    for i, (lab, primary) in enumerate(cmds):
        left = 10 + i * cw
        if primary:
            d.rectangle((left, H - 46, left + cw, H - 18), fill=fg)
            d.text((left + cw / 2, H - 32), lab, fill=bg, font=font(12, True), anchor="mm")
        else:
            d.text((left + cw / 2, H - 32), lab, fill=fg, font=font(12, True), anchor="mm")
        if i:
            d.line((left, H - 44, left, H - 20), fill=fg)
    d.text((12, H - 10), "12.28.2026   16.16N  088.00W", fill=fg, font=font(10), anchor="lm")
    d.text((W - 14, H - 10), "TVA", fill=fg, font=font(11, True), anchor="rm")


def globe(d: ImageDraw.ImageDraw, cx, cy, r, step, seed, fg) -> None:
    d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=fg, width=2)
    shift = (step % 8) / 8.0
    for i in range(5):
        lat = -0.7 + i * 0.35
        yy = cy + lat * r
        half = math.sqrt(max(0.0, r * r - (yy - cy) * (yy - cy)))
        d.line((cx - half, yy, cx + half, yy), fill=fg)
    for m in range(6):
        phase = (m / 6.0 + shift) * math.pi * 2.0
        pts = []
        for a in range(-16, 17):
            lat = a / 16.0 * math.pi / 2.0
            pts.append((cx + r * math.cos(lat) * math.sin(phase), cy + r * math.sin(lat)))
        d.line(pts, fill=fg)
    for py in range(int(cy - r + 4), int(cy + r - 4), 3):
        for px in range(int(cx - r + 4), int(cx + r - 4), 3):
            dx, dy = px - cx, py - cy
            if dx * dx + dy * dy < (r - 3) * (r - 3):
                n = (px * 13 + py * 7 + seed + step * 17) & 7
                if n in (0, 3):
                    d.point((px, py), fill=fg)


def base(tab: str):
    bg, fg = rgb(255), rgb(0)
    img = Image.new("RGB", (W, H), bg)
    d = ImageDraw.Draw(img)
    grid(d, fg)
    chrome(d, fg, bg, tab)
    return img, d, fg, bg


def render_search() -> None:
    img, d, fg, bg = base("TEMPAD")
    d.text((W // 2, 190), "SEARCHING..", fill=fg, font=font(18, True), anchor="mm")
    d.rectangle((176, 220, 624, 236), outline=fg, width=2)
    d.rectangle((178, 222, 400, 234), fill=fg)
    save(img, "tempad-tva-search-800x480.png")


def render_download() -> None:
    img, d, fg, bg = base("GUIDEBOOK")
    d.text((W // 2, 190), "DOWNLOADING", fill=fg, font=font(18, True), anchor="mm")
    d.rectangle((176, 220, 624, 236), outline=fg, width=2)
    d.rectangle((178, 222, 520, 234), fill=fg)
    save(img, "tempad-tva-download-800x480.png")


def render_monitor() -> None:
    img, d, fg, bg = base("TEMPAD")
    d.text((52, 52), "SELECT PROGRAM", fill=fg, font=font(16, True))
    for i, line in enumerate((
        "1  EARTH MONITOR",
        "2  CONFIRM IDENTITY",
        "3  CHRONOMONITOR",
        "4  EARTH LINEUP",
        "5  GUIDEBOOK",
    )):
        d.text((52, 74 + i * 16), line, fill=fg, font=font(11))
    d.rectangle((48, 164, 410, H - 78), outline=fg)
    lines = [
        "EARTH-616",
        "SACRED TIMELINE",
        "STATUS  SACRED",
        "MCU, named in Multiverse of Madness",
        "Main MCU reality. Doomsday collision.",
        "COORDINATES  16.16N  088.00W",
        "VARIANCE ENERGY  24 VE",
    ]
    for i, line in enumerate(lines):
        d.text((56, 176 + i * 18), line, fill=fg, font=font(11, i == 0))
    d.rectangle((432, 48, W - 12, H - 78), outline=fg)
    globe(d, 608, 220, 78, 2, 616, fg)
    d.text((608, 330), "EARTH-616", fill=fg, font=font(13, True), anchor="mm")
    save(img, "tempad-tva-sim-800x480.png")
    save(img, "tempad-tva-monitor-800x480.png")


def render_alert() -> None:
    img, d, fg, bg = base("TEMPAD")
    d.text((52, 52), "SELECT PROGRAM", fill=fg, font=font(16, True))
    globe(d, 608, 220, 78, 2, 616, fg)
    d.rectangle((224, 182, 624, 228), fill=fg)
    d.text((424, 205), "INCURSION ALERT", fill=bg, font=font(14, True), anchor="mm")
    save(img, "tempad-tva-alert-800x480.png")


def render_lineup() -> None:
    img, d, fg, bg = base("TEMPAD")
    d.text((52, 52), "EARTH LINEUP", fill=fg, font=font(16, True))
    earths = [
        ("EARTH-616", "SACRED", 616),
        ("EARTH-838", "PRUNED", 838),
        ("EARTH-828", "INCURSION", 828),
        ("EARTH-10005", "PRUNED", 10005),
        ("EARTH-1127", "PRUNED", 1127),
    ]
    slot = (W - 64) / 5
    for i, (des, status, seed) in enumerate(earths):
        cx = 52 + slot * i + slot / 2
        globe(d, cx, 170, 34, 2 + i, seed, fg)
        if i == 0:
            d.rectangle((cx - slot / 2 + 4, 220, cx + slot / 2 - 4, 258), fill=fg)
            d.text((cx, 232), des, fill=bg, font=font(10, True), anchor="mm")
            d.text((cx, 248), status, fill=bg, font=font(10), anchor="mm")
        else:
            d.text((cx, 232), des, fill=fg, font=font(10, True), anchor="mm")
            d.text((cx, 248), status, fill=fg, font=font(10), anchor="mm")
    d.text((52, 290), "SACRED TIMELINE  //  Main MCU reality.", fill=fg, font=font(12))
    save(img, "tempad-tva-lineup-800x480.png")


def render_identity() -> None:
    img, d, fg, bg = base("TEMPAD")
    d.rectangle((56, 52, W - 20, H - 86), outline=fg)
    d.text((72, 70), "CONFIRM IDENTITY", fill=fg, font=font(16, True))
    d.text((72, 94), "VARIANT DETECTED", fill=fg, font=font(16, True))
    globe(d, 150, 210, 54, 1, 838, fg)
    d.text((230, 160), "EARTH-838", fill=fg, font=font(13, True))
    d.text((230, 182), "ILLUMINATI EARTH", fill=fg, font=font(13))
    d.text((230, 204), "PRUNED", fill=fg, font=font(13))
    d.text((230, 226), "Multiverse of Madness", fill=fg, font=font(12))
    d.text((230, 248), "FILE  TVA-838", fill=fg, font=font(12))
    save(img, "tempad-tva-identity-800x480.png")


def render_chrono() -> None:
    img, d, fg, bg = base("TEMPAD")
    d.rectangle((48, 44, W - 12, 66), fill=fg)
    d.text((W // 2, 55), "LINE IMMINENT    REDLINE IMMINENT", fill=bg, font=font(13, True), anchor="mm")
    d.text((60, 96), "1.95", fill=fg, font=font(22, True))
    d.text((60, 118), "UNITS", fill=fg, font=font(11))
    d.rectangle((56, 140, W - 24, H - 110), outline=fg)
    pts = []
    x = 70
    y = H - 160
    step = 0
    while x < W - 40:
        pts.append((x, y))
        y -= 8 + (step % 3)
        x += 18
        step += 1
    d.line(pts, fill=fg, width=2)
    d.text((56, H - 100), "TIMELINE MAG: 03.55.8671.1122", fill=fg, font=font(11))
    d.text((56, H - 84), "TIMELINE SEGMENT: 617.432", fill=fg, font=font(11))
    save(img, "tempad-tva-chrono-800x480.png")


def render_incursion() -> None:
    img, d, fg, bg = base("TEMPAD")
    d.rectangle((48, 44, W - 12, 68), fill=fg)
    d.text((W // 2, 56), "WARNING: COLLISION DETECTED", fill=bg, font=font(14, True), anchor="mm")
    globe(d, 250, 220, 70, 1, 10005, fg)
    globe(d, 550, 220, 70, 4, 1127, fg)
    for i in range(-2, 3):
        d.line((320, 220 + i * 10, 480, 220 - i * 8), fill=fg)
    d.text((250, 316), "EARTH-10005", fill=fg, font=font(14, True), anchor="mm")
    d.text((550, 316), "EARTH-1127", fill=fg, font=font(14, True), anchor="mm")
    save(img, "tempad-tva-incursion-800x480.png")


def _densify(points: list[tuple[float, float]]) -> list[tuple[float, float]]:
    out = [points[0]]
    for i in range(len(points) - 1):
        ax, ay = points[i]
        bx, by = points[i + 1]
        cx = (ax + bx) / 2 + (6 if i % 2 == 0 else -5)
        cy = (ay + by) / 2
        for step in range(1, 8):
            t = step / 7
            u = 1 - t
            out.append((u * u * ax + 2 * u * t * cx + t * t * bx, u * u * ay + 2 * u * t * cy + t * t * by))
    return out


def _stroke(d: ImageDraw.ImageDraw, points: list[tuple[float, float]], fg, width: int) -> None:
    d.line(points, fill=fg, width=width)
    if width >= 2:
        for i, (x, y) in enumerate(points):
            if i % 2:
                continue
            reach = max(1, width // 2)
            for delta in range(-reach, reach + 1, 2):
                if (int(x) + int(y) + delta) & 1 == 0:
                    d.point((x + delta, y), fill=fg)
                    d.point((x, y + delta), fill=fg)


def _cut(points: list[tuple[float, float]], fraction: float = 0.62) -> list[tuple[float, float]]:
    count = max(3, min(len(points), int(len(points) * fraction)))
    return points[:count]


TIMELINE_BRANCHES = [
    ("199999", 2, [(376, 368), (370, 290), (384, 210), (372, 130), (376, 64)], False, 0.28, "rm"),
    ("96283", 3, [(392, 340), (320, 318), (250, 270), (210, 190), (188, 110), (176, 64)], False, 0.55, "rm"),
    ("120703", 2, [(250, 270), (190, 240), (140, 170), (118, 100), (108, 64)], False, 0.42, "rm"),
    ("688", 2, [(390, 308), (330, 286), (286, 220), (262, 140), (248, 64)], False, 0.62, "rm"),
    ("121698", 2, [(286, 220), (230, 190), (200, 120), (188, 64)], False, 0.48, "rm"),
    ("82111", 2, [(394, 268), (348, 240), (322, 170), (308, 110), (300, 64)], False, 0.58, "rm"),
    ("21818", 2, [(322, 170), (290, 140), (274, 100), (266, 64)], False, 0.40, "rm"),
    ("89521", 2, [(348, 240), (310, 200), (292, 130), (284, 64)], False, 0.50, "rm"),
    ("TRN414", 2, [(396, 196), (480, 170), (548, 120), (590, 80), (640, 64)], False, 0.72, "lm"),
    ("838", 2, [(392, 328), (470, 312), (560, 296), (640, 284)], True, 0.92, "lm"),
    ("10005", 2, [(394, 292), (490, 274), (590, 256), (680, 242)], True, 0.92, "lm"),
    ("1127", 2, [(396, 248), (510, 228), (620, 210), (710, 196)], True, 0.92, "lm"),
    ("1438", 2, [(394, 210), (520, 188), (630, 168), (730, 150)], True, 0.92, "lm"),
    ("828", 3, [(392, 168), (456, 142), (500, 112), (468, 92), (430, 84)], False, 0.55, "lm"),
    ("616", 5, [(392, 368), (386, 300), (398, 220), (388, 150), (392, 64)], False, 0.38, "lm"),
]

TIMELINE_TWIGS = [
    [(392, 356), (330, 346), (280, 336), (240, 328)],
    [(210, 190), (168, 176), (132, 168)],
    [(262, 140), (228, 122), (204, 104)],
    [(308, 110), (336, 96), (354, 80)],
    [(392, 340), (456, 332), (510, 340)],
    [(528, 288), (584, 300), (636, 292)],
    [(572, 208), (630, 220), (684, 210)],
    [(580, 168), (650, 180), (710, 168)],
    [(548, 120), (620, 108), (690, 92)],
    [(460, 308), (520, 324), (576, 316)],
    [(176, 110), (140, 96), (104, 84)],
    [(610, 88), (670, 78), (730, 68)],
    [(108, 100), (80, 112), (62, 130)],
    [(248, 140), (220, 156), (188, 168)],
]


def render_timeline(selected: str | None = None, name: str = "tempad-tva-timeline-800x480.png") -> None:
    img, d, fg, bg = base("TEMPAD")
    d.text((52, 48), "TIME DOOR  //  SACRED TIMELINE", fill=fg, font=font(13, True))
    for twig in TIMELINE_TWIGS:
        _stroke(d, _densify(twig), fg, 1)
    for label, width, controls, pruned, frac, anchor in TIMELINE_BRANCHES:
        points = _densify(controls)
        if pruned:
            points = _cut(points)
        thick = width + (2 if selected == label else 0)
        _stroke(d, points, fg, thick)
        if pruned:
            x, y = points[-1]
            d.line((x - 5, y - 5, x + 5, y + 5), fill=fg, width=2)
            d.line((x - 5, y + 5, x + 5, y - 5), fill=fg, width=2)
        at_pt = points[min(len(points) - 1, int((len(points) - 1) * (0.72 if pruned else frac)))]
        dx = -22 if label == "199999" else (-10 if anchor == "rm" else 10)
        at = (at_pt[0] + dx, at_pt[1] + (-10 if pruned else 0))
        text_font = font(11 if selected == label else 9, selected == label)
        if selected == label:
            tw = d.textlength(label, font=text_font)
            left = at[0] - tw if anchor == "rm" else at[0] - 2
            d.rectangle((left, at[1] - 10, left + tw + 4, at[1] + 3), fill=fg)
            d.text(at, label, fill=bg, font=text_font, anchor=anchor)
        else:
            d.text(at, label, fill=fg, font=text_font, anchor=anchor)
    for cx, cy in ((392, 80), (430, 84)):
        d.ellipse((cx - 8, cy - 8, cx + 8, cy + 8), outline=fg, width=2)
        d.line((cx, cy - 22, cx, cy + 16), fill=fg)
    for i in (-1, 0, 1):
        d.line((400, 80 + i * 4, 422, 84 - i * 4), fill=fg)
    d.text((52, 360), "2012 ENDGAME", fill=fg, font=font(10))
    d.text((52, 230), "2022 MULTIVERSE", fill=fg, font=font(10))
    d.text((520, 58), "2026 DOOMSDAY", fill=fg, font=font(10))
    d.rectangle((48, 372, W - 12, 426), outline=fg, width=2)
    if selected == "828":
        d.text((56, 390), "EARTH-828  FIRST STEPS EARTH  INCURSION", fill=fg, font=font(12, True))
        d.text((56, 408), "One of the last two universes. Doomsday collision with Earth-616.", fill=fg, font=font(11))
    else:
        d.text((56, 390), "EARTH-616  SACRED TIMELINE  SACRED", fill=fg, font=font(12, True))
        d.text((56, 408), "Main MCU reality. Doomsday ends as Earth-616 and Earth-828 collide.", fill=fg, font=font(11))
    save(img, name)


def render_archive() -> None:
    img, d, fg, bg = base("ARCHIVE")
    d.text((52, 52), "PRUNED EARTHS", fill=fg, font=font(16, True))
    d.text((52, 84), "EARTH-96283   RAIMI SPIDER-MAN", fill=fg, font=font(13))
    d.text((52, 240), "CATALOG PRUNED", fill=fg, font=font(11))
    for i, line in enumerate((
        "EARTH-838  ILLUMINATI EARTH",
        "EARTH-10005  X-MEN EARTH",
        "EARTH-1127  DOOMSDAY SPIDER-MAN",
        "EARTH-1438  STARK SOLUTIONS",
    )):
        d.text((52, 262 + i * 16), line, fill=fg, font=font(11))
    save(img, "tempad-tva-archive-800x480.png")


def render_guide() -> None:
    img, d, fg, bg = base("GUIDEBOOK")
    d.text((52, 50), "TVA GUIDEBOOK", fill=fg, font=font(14, True))
    d.text((52, 72), "02  SOURCE NOTE  QUOTED LINE", fill=fg, font=font(13, True))
    body = (
        "SOURCE NOTE. Short quotation, Loki 2.01, as transcribed by the MCU Wiki. "
        "Ouroboros to Loki: there is one handbook on every desk of the TVA."
    )
    y = 100
    line = ""
    for word in body.split():
        trial = (line + " " + word).strip()
        if len(trial) > 52:
            d.text((52, y), line, fill=fg, font=font(12))
            y += 16
            line = word
        else:
            line = trial
    if line:
        d.text((52, y), line, fill=fg, font=font(12))
    d.text((52, H - 88), "2 / 9", fill=fg, font=font(11))
    save(img, "tempad-tva-guidebook-800x480.png")


def render_bookmarks(
    name: str = "tempad-bookmarks-800x480.png",
    title: str = "BOOKMARKS",
    empty: bool = False,
    labels: list[str] | None = None,
    rows: list[tuple[str, str, str]] | None = None,
    empty_label: str = "NO BOOKMARKS",
) -> None:
    bg, fg = rgb(255), rgb(0)
    img = Image.new("RGB", (W, H), bg)
    d = ImageDraw.Draw(img)
    d.rectangle((8, 8, W - 9, H - 9), outline=fg, width=2)
    d.text((20, 28), title, fill=fg, font=font(18, True))
    d.text((20, 48), "TVA FIELD BRIEFING", fill=fg, font=font(12))
    d.line((16, 62, W - 16, 62), fill=fg)
    if empty:
        d.text((20, 94), empty_label, fill=fg, font=font(13))
    else:
        shown = rows or [
            ("OPENING", "STANDBY   8%   W12   2026-12-28 09:14", "TEMPAD RSVP is a portable reader"),
            ("BRANCH", "SACRED TIMELINE   41%   W48   2026-12-28 09:22", "A branch is a deviation"),
            ("FIELD", "FIELD USE   77%   W90   2026-12-28 09:31", "Open a TXT, EPUB, or PDF"),
        ]
        for i, (label, meta, snip) in enumerate(shown):
            y = 74 + i * 52
            if i == 0:
                d.rectangle((16, y, W - 16, y + 48), fill=fg)
                ink = bg
            else:
                ink = fg
            d.text((24, y + 8), label, fill=ink, font=font(13, True))
            d.text((24, y + 24), meta, fill=ink, font=font(11))
            d.text((24, y + 38), snip, fill=ink, font=font(11))
    bar = labels or ["JUMP", "RENAME", "DELETE", "CLOSE"]
    slot = (W - 24) / 4
    for i, lab in enumerate(bar):
        left = 12 + i * slot
        if i == 0:
            d.rectangle((left, H - 42, left + slot, H - 14), fill=fg)
            d.text((left + slot / 2, H - 28), lab, fill=bg, font=font(13, True), anchor="mm")
        else:
            d.text((left + slot / 2, H - 28), lab, fill=fg, font=font(13, True), anchor="mm")
    save(img, name)


def render_chapters() -> None:
    bg, fg = rgb(255), rgb(0)
    img = Image.new("RGB", (W, H), bg)
    d = ImageDraw.Draw(img)
    d.rectangle((8, 8, W - 9, H - 9), outline=fg, width=2)
    d.text((20, 28), "CONTENTS", fill=fg, font=font(18, True))
    d.text((20, 48), "TVA FIELD BRIEFING", fill=fg, font=font(12))
    d.line((16, 62, W - 16, 62), fill=fg)
    rows = ["01  STANDBY", "02  SACRED TIMELINE", "03  FIELD USE"]
    for i, title in enumerate(rows):
        y = 74 + i * 28
        current = i == 1
        if current:
            d.rectangle((16, y, W - 16, y + 26), fill=fg)
            d.text((24, y + 6), "> " + title, fill=bg, font=font(13, True))
        else:
            d.text((24, y + 6), "  " + title, fill=fg, font=font(13))
    labels = ["PREV CHAP", "NEXT CHAP", "JUMP", "CLOSE"]
    slot = (W - 24) / 4
    for i, lab in enumerate(labels):
        left = 12 + i * slot
        if i == 2:
            d.rectangle((left, H - 42, left + slot, H - 14), fill=fg)
            d.text((left + slot / 2, H - 28), lab, fill=bg, font=font(12, True), anchor="mm")
        else:
            d.text((left + slot / 2, H - 28), lab, fill=fg, font=font(12, True), anchor="mm")
    save(img, "tempad-chapters-800x480.png")


if __name__ == "__main__":
    render_search()
    render_download()
    render_monitor()
    render_alert()
    render_lineup()
    render_identity()
    render_chrono()
    render_incursion()
    render_timeline()
    render_timeline(selected="828", name="tempad-tva-timeline-selected-800x480.png")
    render_archive()
    render_guide()
    render_bookmarks()
    render_bookmarks(name="tempad-bookmarks-empty-800x480.png", empty=True)
    render_bookmarks(
        name="tempad-bookmarks-bm-800x480.png",
        title="PENANDA",
        labels=["LOMPAT", "NAMA SEMULA", "PADAM", "TUTUP"],
        rows=[
            ("PEMBUKAAN", "SEDIA   8%   W12   2026-12-28 09:14", "TEMPAD RSVP ialah pembaca mudah alih"),
            ("CABANG", "GARIS MASA SUCI   41%   W48   2026-12-28 09:22", "Cabang ialah sisihan"),
            ("MEDAN", "GUNA MEDAN   77%   W90   2026-12-28 09:31", "Buka TXT, EPUB, atau PDF"),
        ],
    )
    render_chapters()
    print("wrote v5.2 screenshots")
