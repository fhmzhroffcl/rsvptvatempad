#!/usr/bin/env python3
"""Render 800x480 TemPad v5 home, reader, and TVA sim previews."""
from __future__ import annotations

import math
import os
from PIL import Image, ImageDraw, ImageFont

W, H = 800, 480
OUT = "/opt/cursor/artifacts"
DOCS = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "docs", "screenshots")


def rgb(v: int) -> tuple[int, int, int]:
    """Always emit a 3-tuple so PIL never treats 255 as palette red."""
    return (v, v, v)


def font(size: int, bold: bool = False) -> ImageFont.FreeTypeFont | ImageFont.ImageFont:
    candidates = [
        "/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf" if bold else "/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf",
        "/usr/share/fonts/truetype/liberation/LiberationMono-Bold.ttf" if bold else "/usr/share/fonts/truetype/liberation/LiberationMono-Regular.ttf",
    ]
    for path in candidates:
        if os.path.exists(path):
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


def chamfer_rect(draw: ImageDraw.ImageDraw, box, chamfer, outline, width=2):
    x0, y0, x1, y1 = box
    pts = [
        (x0 + chamfer, y0),
        (x1 - chamfer, y0),
        (x1, y0 + chamfer),
        (x1, y1 - chamfer),
        (x1 - chamfer, y1),
        (x0 + chamfer, y1),
        (x0, y1 - chamfer),
        (x0, y0 + chamfer),
    ]
    draw.line(pts + [pts[0]], fill=outline, width=width)


def frame(d: ImageDraw.ImageDraw, fg):
    chamfer_rect(d, (4, 4, W - 5, H - 5), 16, fg, 2)
    chamfer_rect(d, (9, 9, W - 10, H - 10), 12, fg, 1)
    for cx, cy, sx, sy in ((8, 8, 1, 1), (W - 9, 8, -1, 1), (8, H - 9, 1, -1), (W - 9, H - 9, -1, -1)):
        d.polygon([(cx, cy), (cx + 10 * sx, cy), (cx, cy + 10 * sy)], fill=fg)


def spine_y(x, left, span, mid, amp):
    t = (x - left) / span
    wave = math.sin(t * math.pi * 2.15)
    ripple = math.sin(t * math.pi * 5.4 + 0.7) * 0.28
    return mid + (wave + ripple) * amp


def unread_pages(current, total):
    return list(range(current + 1, total + 1))


def visible_unread(current, total, cap=72):
    pages = unread_pages(current, total)
    if len(pages) <= cap:
        return pages
    last = len(pages) - 1
    out = []
    for i in range(cap):
        idx = int((i * last) / max(cap - 1, 1))
        if not out or pages[idx] != out[-1]:
            out.append(pages[idx])
    return out


def page_t(page, total):
    if total <= 1:
        return 0.0
    return (page - 1) / (total - 1)


def draw_timeline(d, fg, y0, y1, current_page, page_count, compact, status, pct, eta, meta="", page_word="PAGE", branch_word="BRANCHES"):
    left, right = 24, W - 24
    span = right - left
    small = font(10)
    unread = page_count - current_page
    center = f"{page_word} {current_page} / {page_count} · {unread} {branch_word}   {pct}"
    d.text((left, y0 + 2), status, fill=fg, font=small, anchor="lt")
    d.text((W // 2, y0 + 2), center, fill=fg, font=small, anchor="mt")
    d.text((right, y0 + 2), eta, fill=fg, font=small, anchor="rt")
    footer = 0 if compact else 16
    top = y0 + (16 if compact else 18)
    bot = y1 - (6 if compact else footer + 6)
    mid = (top + bot) / 2
    amp = max(3.0, (bot - top) * 0.16)
    d.line((left, top, right, top), fill=fg, width=1)
    d.line((left, bot, right, bot), fill=fg, width=1)
    pts = []
    for i in range(65):
        x = left + span * i / 64
        pts.append((x, spine_y(x, left, span, mid, amp)))
    d.line(pts, fill=fg, width=1)
    progress = page_t(current_page, page_count)
    cut = left + span * progress
    filled = [p for p in pts if p[0] <= cut]
    if filled:
        d.line(filled, fill=fg, width=3)
    if current_page > 1:
        marks = min(8, current_page - 1)
        for i in range(1, marks + 1):
            page = max(1, int((i / (marks + 1)) * (current_page - 1)))
            x = left + span * page_t(page, page_count)
            y = spine_y(x, left, span, mid, amp)
            d.line((x, y - 2, x, y + 2), fill=fg, width=1)
    for i, page in enumerate(visible_unread(current_page, page_count)):
        t = page_t(page, page_count)
        x = left + span * t
        y = spine_y(x, left, span, mid, amp)
        up = page % 2 == 0
        rail = top if up else bot
        reach = 0.90 if page % 3 == 0 else 0.52
        end_y = y + ((rail - y) * reach)
        sway = 12 if i % 2 == 0 else -11
        end_x = x + sway
        d.line((x, y, x + sway * 0.35, y + (-4 if up else 4), end_x, end_y), fill=fg, width=1)
    if current_page < page_count:
        x = cut
        y = spine_y(x, left, span, mid, amp)
        up = current_page % 2 == 0
        rail = top if up else bot
        end_y = y + ((rail - y) * 0.28)
        d.line((x, y, x + 8, end_y), fill=fg, width=2)
    my = spine_y(cut, left, span, mid, amp)
    d.line((cut, my - 9, cut, my + 9), fill=fg, width=2)
    d.rectangle((cut - 2, my - 2, cut + 2, my + 2), fill=fg)
    if meta and not compact:
        d.text((left, y1 - 2), meta, fill=fg, font=small, anchor="ls")


def dossier(d, box, fg, bg, title, fmt):
    x0, y0, x1, y1 = box
    d.rectangle(box, outline=fg, fill=bg)
    d.rectangle((x0 + 3, y0 + 3, x1 - 3, y1 - 3), outline=fg)
    d.text(((x0 + x1) / 2, y0 + 16), "TVA", fill=fg, font=font(11, True), anchor="mm")
    d.text(((x0 + x1) / 2, y0 + 30), fmt, fill=fg, font=font(9), anchor="mm")
    for y in range(int(y0 + 38), int(y0 + 48)):
        for x in range(int(x0 + 8), int(x1 - 8)):
            if (x + y) % 3 == 0:
                d.point((x, y), fill=fg)
    words = title.upper().split()
    yy = y0 + 62
    line = ""
    for w in words:
        trial = (line + " " + w).strip()
        if len(trial) > 11:
            d.text(((x0 + x1) / 2, yy), line, fill=fg, font=font(10), anchor="mm")
            yy += 13
            line = w
        else:
            line = trial
    if line:
        d.text(((x0 + x1) / 2, yy), line, fill=fg, font=font(10), anchor="mm")
    d.text(((x0 + x1) / 2, y1 - 12), "DOSSIER", fill=fg, font=font(8), anchor="mm")


ICON_DIR = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "docs", "brand", "icons")
ICON_FILES = {
    "play": "play.png",
    "pause": "pause.png",
    "faster": "faster.png",
    "slower": "slower.png",
    "back": "back-word.png",
    "chapter": "chapter.png",
    "bookmark": "bookmark.png",
    "settings": "settings.png",
    "library": "library.png",
}


def icon(d, name, box, fg):
    filename = ICON_FILES.get(name)
    path = os.path.join(ICON_DIR, filename) if filename else ""
    if path and os.path.exists(path):
        glyph = Image.open(path).convert("L")
        bw = max(1, int(box[2] - box[0]))
        bh = max(1, int(box[3] - box[1]))
        side = max(1, min(bw, bh))
        glyph = glyph.resize((side, side), Image.Resampling.NEAREST)
        tinted = Image.new("RGBA", (side, side), (0, 0, 0, 0))
        src = glyph.load()
        out = tinted.load()
        fr, fgc, fb = fg
        for y in range(side):
            for x in range(side):
                if src[x, y] < 160:
                    out[x, y] = (fr, fgc, fb, 255)
        ox = int(box[0] + (bw - side) / 2)
        oy = int(box[1] + (bh - side) / 2)
        d._image.paste(tinted, (ox, oy), tinted)
        return
    x0, y0, x1, y1 = box
    s = min(x1 - x0, y1 - y0)
    l = (x0 + x1) / 2 - s / 2
    t = (y0 + y1) / 2 - s / 2

    def x(u):
        return l + u * s

    def y(v):
        return t + v * s

    if name == "play":
        d.line([(x(0.28), y(0.18)), (x(0.78), y(0.50)), (x(0.28), y(0.82)), (x(0.28), y(0.18))], fill=fg, width=2)
    elif name == "pause":
        d.rectangle((x(0.28), y(0.20), x(0.42), y(0.80)), outline=fg, width=2)
        d.rectangle((x(0.58), y(0.20), x(0.72), y(0.80)), outline=fg, width=2)
    elif name == "faster":
        for shift in (-0.12, 0.12):
            mid = 0.50 + shift
            d.line((x(0.28), y(mid + 0.10), x(0.50), y(mid - 0.12)), fill=fg, width=2)
            d.line((x(0.50), y(mid - 0.12), x(0.72), y(mid + 0.10)), fill=fg, width=2)
    elif name == "slower":
        for shift in (-0.12, 0.12):
            mid = 0.50 + shift
            d.line((x(0.28), y(mid - 0.10), x(0.50), y(mid + 0.12)), fill=fg, width=2)
            d.line((x(0.50), y(mid + 0.12), x(0.72), y(mid - 0.10)), fill=fg, width=2)
    elif name == "back":
        d.line((x(0.22), y(0.22), x(0.22), y(0.78)), fill=fg, width=2)
        d.line([(x(0.72), y(0.22)), (x(0.34), y(0.50)), (x(0.72), y(0.78)), (x(0.72), y(0.22))], fill=fg, width=2)
    elif name == "chapter":
        d.line((x(0.10), y(0.64), x(0.90), y(0.64)), fill=fg, width=2)
        d.line((x(0.26), y(0.50), x(0.26), y(0.78)), fill=fg, width=2)
        d.line((x(0.44), y(0.50), x(0.44), y(0.78)), fill=fg, width=2)
        d.line((x(0.44), y(0.64), x(0.60), y(0.36)), fill=fg, width=2)
        d.line((x(0.60), y(0.36), x(0.86), y(0.36)), fill=fg, width=2)
        d.line((x(0.78), y(0.28), x(0.78), y(0.44)), fill=fg, width=2)
    elif name == "bookmark":
        d.line(
            [(x(0.30), y(0.16)), (x(0.70), y(0.16)), (x(0.70), y(0.84)), (x(0.50), y(0.66)), (x(0.30), y(0.84)), (x(0.30), y(0.16))],
            fill=fg,
            width=2,
        )
    elif name == "settings":
        for row, knob in ((0.28, 0.62), (0.50, 0.38), (0.72, 0.70)):
            d.line((x(0.16), y(row), x(0.84), y(row)), fill=fg, width=2)
            d.rectangle((x(knob - 0.07), y(row - 0.08), x(knob + 0.07), y(row + 0.08)), outline=fg, width=2)
    elif name == "library":
        d.line((x(0.10), y(0.84), x(0.90), y(0.84)), fill=fg, width=2)
        d.rectangle((x(0.16), y(0.36), x(0.34), y(0.84)), outline=fg, width=2)
        d.line((x(0.22), y(0.42), x(0.22), y(0.78)), fill=fg, width=2)
        d.rectangle((x(0.40), y(0.20), x(0.60), y(0.84)), outline=fg, width=2)
        d.line((x(0.46), y(0.28), x(0.46), y(0.78)), fill=fg, width=2)
        d.rectangle((x(0.66), y(0.42), x(0.84), y(0.84)), outline=fg, width=2)
        d.line((x(0.72), y(0.48), x(0.72), y(0.78)), fill=fg, width=2)


def save(img: Image.Image, path: str) -> None:
    os.makedirs(os.path.dirname(path) or ".", exist_ok=True)
    img.save(path, "PNG")
    print(path, os.path.getsize(path))
    name = os.path.basename(path)
    if name.startswith("tempad-") and name.endswith(".png") and "dark" not in name and "bm" not in name:
        os.makedirs(DOCS, exist_ok=True)
        dest = os.path.join(DOCS, name)
        img.save(dest, "PNG")
        print(dest, os.path.getsize(dest))


def render_home(path: str, dark: bool = False, bm: bool = False) -> None:
    bg_v = 0 if dark else 255
    fg_v = 255 if dark else 0
    bg, fg = rgb(bg_v), rgb(fg_v)
    img = Image.new("RGB", (W, H), bg)
    d = ImageDraw.Draw(img)
    frame(d, fg)

    org = "PVM" if bm else "TVA"
    archive = "ARKIB" if bm else "ARCHIVE"
    d.text((22, 24), org, fill=fg, font=font(16, True), anchor="lm")
    d.rectangle((78, 16, W - 118, 28), fill=fg)
    d.text((W - 18, 24), "[EN/BM]", fill=fg, font=font(11, True), anchor="rm")
    d.text((22, 44), f"{'ARKIB TEMPAD' if bm else 'TEMPAD ARCHIVE'}  4 {'FAIL' if bm else 'FILES'}", fill=fg, font=font(10), anchor="lm")
    d.text((W - 18, 44), "/storage/emulated/0/Books", fill=fg, font=font(10), anchor="rm")
    d.line((16, 52, W - 16, 52), fill=fg)

    draw_timeline(
        d, fg, 56, 98, 12, 48, True,
        "GARIS MASA SUCI" if bm else "SACRED TIMELINE", "34%", "FIELD NOTES",
        page_word="MUKA" if bm else "PAGE",
        branch_word="CABANG" if bm else "BRANCHES",
    )
    d.text((W // 2, 112), "KETIK KULIT UNTUK BUKA  ·  FIELD NOTES" if bm else "TAP A COVER TO OPEN  ·  FIELD NOTES", fill=fg, font=font(11), anchor="mm")

    covers = [
        ("TVA FIELD BRIEFING", "SAMPLE", "BAHARU" if bm else "NEW"),
        ("FIELD NOTES", "EPUB", "34%  P12/48"),
        ("SACRED ATLAS", "PDF", "12%  P3/22"),
        ("BRANCH LOG", "TXT", "BAHARU" if bm else "NEW"),
    ]
    slot = 180
    start_x = 36
    for i, (title, fmt, prog) in enumerate(covers):
        x0 = start_x + i * slot
        dossier(d, (x0, 126, x0 + 150, 360), fg, bg, title, fmt)
        d.text((x0 + 75, 376), title[:18], fill=fg, font=font(11), anchor="mm")
        d.text((x0 + 75, 392), f"{fmt}  {prog}", fill=fg, font=font(10), anchor="mm")

    d.line((16, 400, W - 16, 400), fill=fg)
    d.text((W * 0.18, 418), "< SEBELUM" if bm else "< PREV", fill=fg, font=font(13, True), anchor="mm")
    d.text((W * 0.50, 418), "1 / 1", fill=fg, font=font(13, True), anchor="mm")
    d.text((W * 0.82, 418), "SETERUS >" if bm else "NEXT >", fill=fg, font=font(13, True), anchor="mm")

    labels = [
        (org, None, False),
        (archive, "library", True),
        ("MUAT" if bm else "IMPORT", None, False),
        ("SAMBUNG" if bm else "RESUME", None, False),
        ("TETAPAN" if bm else "SET", "settings", False),
    ]
    bar_top, bar_bot = 434, 464
    d.line((14, bar_top, W - 14, bar_top), fill=fg)
    slot_w = (W - 28) / 5
    for i, (lab, ic, active) in enumerate(labels):
        left = 14 + i * slot_w
        right = left + slot_w
        ink = bg if active else fg
        if active:
            d.rectangle((left, bar_top + 1, right, bar_bot), fill=fg)
        elif i:
            d.line((left, bar_top + 6, left, bar_bot - 4), fill=fg)
        fnt = font(13, True)
        if ic:
            icon_box = (0, bar_top + 8, 18, bar_top + 26)
            text_w = d.textlength(lab, font=fnt)
            group = 18 + 6 + text_w
            start = (left + right) / 2 - group / 2
            icon(d, ic, (start, icon_box[1], start + 18, icon_box[3]), ink)
            d.text((start + 18 + 6 + text_w / 2, (bar_top + bar_bot) / 2), lab, fill=ink, font=fnt, anchor="mm")
        else:
            d.text(((left + right) / 2, (bar_top + bar_bot) / 2), lab, fill=ink, font=font(14, True), anchor="mm")

    save(img, path)


def render_reader(path: str, dark: bool = False) -> None:
    bg_v = 0 if dark else 255
    fg_v = 255 if dark else 0
    bg, fg = rgb(bg_v), rgb(fg_v)
    img = Image.new("RGB", (W, H), bg)
    d = ImageDraw.Draw(img)
    frame(d, fg)

    d.text((W // 2, 20), "TIME VARIANCE AUTHORITY", fill=fg, font=font(15, True), anchor="mm")
    d.text((W - 18, 20), "[EN/BM]", fill=fg, font=font(11, True), anchor="rm")
    d.text((W // 2, 38), "FIELD NOTES", fill=fg, font=font(11), anchor="mm")
    mode = "INV" if dark else "LIT"
    d.text((W // 2, 54), f"TEMPAD // RSVP-04  HOLD  260WPM  {mode}  800x480 E-INK", fill=fg, font=font(10), anchor="mm")
    d.line((20, 66, W - 20, 66), fill=fg, width=1)

    for y in range(70, 78):
        for x in range(20, W - 20):
            if (x + y) % 3 == 0:
                d.point((x, y), fill=fg)
    d.line((20, 70, W - 20, 70), fill=fg)
    d.line((20, 78, W - 20, 78), fill=fg)

    d.line((28, 100, W - 28, 100), fill=fg)
    d.line((28, 248, W - 28, 248), fill=fg)
    for y in range(114, 238, 10):
        d.line((22, y, 30, y), fill=fg)
        d.line((W - 30, y, W - 22, y), fill=fg)

    word = "timeline"
    focal = 2
    before, mid, after = word[:focal], word[focal], word[focal + 1 :]
    word_f = font(40)
    word_b = font(40, True)

    def tw(text, fnt):
        return d.textlength(text, font=fnt)

    anchor = int(W * 0.36)
    before_w = tw(before, word_f)
    focal_w = tw(mid, word_b)
    start = anchor - before_w - focal_w / 2
    baseline = 184
    d.text((start, baseline), before, fill=fg, font=word_f, anchor="ls")
    d.text((start + before_w, baseline), mid, fill=fg, font=word_b, anchor="ls")
    d.text((start + before_w + focal_w, baseline), after, fill=fg, font=word_f, anchor="ls")
    d.line((anchor, baseline - 50, anchor, baseline - 36), fill=fg, width=2)
    d.line((anchor, baseline + 10, anchor, baseline + 22), fill=fg, width=2)
    d.text((W // 2, 92), "HOLD", fill=fg, font=font(10), anchor="mm")

    d.text((W // 2, 264), "The Sacred Timeline holds while the branch is pruned.", fill=fg, font=font(10), anchor="mm")

    slots = [
        ("library", "ARCHIVE", 0),
        ("play", "PLAY", 1),
        ("slower", "SLOW", 1),
        (None, "260", 1),
        ("faster", "FAST", 1),
        ("back", "BACK", 1),
        ("chapter", "CHAP", 2),
        ("bookmark", "MARK", 2),
        (None, "ORP·1W", 3),
        (None, "CLR", 3),
        ("settings", "SET", 3),
    ]
    y0, y1 = 286, 338
    d.line((16, y0, W - 16, y0), fill=fg)
    d.line((16, y1, W - 16, y1), fill=fg)
    slot_w = (W - 32) / len(slots)
    for i, (ic, lab, group) in enumerate(slots):
        left = 16 + i * slot_w
        right = left + slot_w
        if i and slots[i - 1][2] != group:
            d.line((left, y0 + 4, left, y1 - 4), fill=fg)
        if ic:
            icon(d, ic, (left + 10, y0 + 4, right - 10, y0 + 30), fg)
            d.text(((left + right) / 2, y1 - 8), lab, fill=fg, font=font(8), anchor="mm")
        else:
            d.text(((left + right) / 2, (y0 + y1) / 2 + 2), lab, fill=fg, font=font(11, True), anchor="mm")

    draw_timeline(
        d, fg, 346, 462, 12, 48, False,
        "STANDBY  //  260 WPM", "34%", "ETA 4:12",
        meta="W 148/430   CHAPTER 03",
    )

    save(img, path)


def render_tva(path: str) -> None:
    bg, fg = rgb(255), rgb(0)
    img = Image.new("RGB", (W, H), bg)
    d = ImageDraw.Draw(img)
    frame(d, fg)
    d.text((22, 22), "TVA  //  TEMPAD SIM", fill=fg, font=font(14, True), anchor="lm")
    d.text((W - 18, 22), "[EN/BM]", fill=fg, font=font(11, True), anchor="rm")
    tabs = ["TEMPAD", "GUIDEBOOK", "ARCHIVE"]
    tab_w = (W - 32) / 3
    for i, tab in enumerate(tabs):
        left = 16 + i * tab_w
        if i == 0:
            d.rectangle((left, 36, left + tab_w, 62), fill=fg)
            d.text((left + tab_w / 2, 49), tab, fill=bg, font=font(12, True), anchor="mm")
        else:
            d.text((left + tab_w / 2, 49), tab, fill=fg, font=font(12, True), anchor="mm")
        if i:
            d.line((left, 40, left, 58), fill=fg)
    d.line((16, 62, W - 16, 62), fill=fg)

    branches = [
        ("EARTH-616", "SACRED", False),
        ("EARTH-838", "ACTIVE", True),
        ("BRANCHED 1949", "ACTIVE", False),
        ("LAMENTIS-1", "ACTIVE", False),
        ("THE VOID", "ACTIVE", False),
        ("EARTH-199999", "ACTIVE", False),
        ("TVA HQ", "SACRED", False),
    ]
    y = 68
    for name, state, selected in branches:
        ink, paper = (bg, fg) if selected else (fg, bg)
        if selected:
            d.rectangle((18, y, 340, y + 26), fill=fg)
        d.text((28, y + 13), name, fill=ink, font=font(11, True), anchor="lm")
        d.text((330, y + 13), state, fill=ink, font=font(9), anchor="rm")
        if not selected:
            d.line((18, y + 26, 340, y + 26), fill=fg)
        y += 26

    d.line((348, 70, 348, 250), fill=fg)
    lines = [
        "UNIVERSE ID     EARTH-838",
        "NEXUS EVENT     INCURSION RISK",
        "VARIANCE        0.84",
        "COORDINATES     38.9N  77.0W",
        "MORSE           . .- .-. - ....",
        "BINARY          11010010",
    ]
    yy = 86
    for line in lines:
        d.text((362, yy), line, fill=fg, font=font(11), anchor="lm")
        yy += 24

    draw_timeline(d, fg, 258, 400, 2, 7, True, "SACRED TIMELINE", "", "EARTH-838")
    d.line((16, 412, W - 16, 412), fill=fg)
    commands = [("PRUNE", True), ("TIME DOOR", False), ("ARCHIVE", False)]
    cw = (W - 32) / 3
    for i, (lab, primary) in enumerate(commands):
        left = 16 + i * cw
        if primary:
            d.rectangle((left, 414, left + cw, H - 16), fill=fg)
            d.text((left + cw / 2, 440), lab, fill=bg, font=font(13, True), anchor="mm")
        else:
            d.text((left + cw / 2, 440), lab, fill=fg, font=font(13, True), anchor="mm")
        if i:
            d.line((left, 418, left, H - 20), fill=fg)
    save(img, path)


ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DIRECTION_PNG = {
    "a": os.path.join(ROOT, "docs", "brand", "directions", "a-branching-thread-1bit-96.png"),
    "b": os.path.join(ROOT, "docs", "brand", "directions", "b-time-loop-1bit-96.png"),
    "c": os.path.join(ROOT, "docs", "brand", "directions", "c-word-stream-1bit-96.png"),
}
LOCKUP_PNG = os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi", "brand_lockup_stacked_black.png")


def paste_crisp(image: Image.Image, src: Image.Image, box, fg):
    """Nearest-neighbor 1-bit paste. Ink pixels become fg; paper stays clear."""
    x0, y0, x1, y1 = box
    side = max(1, min(int(x1 - x0), int(y1 - y0)))
    glyph = src.convert("L").resize((side, side), Image.Resampling.NEAREST)
    tinted = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    sp = glyph.load()
    tp = tinted.load()
    fr, fgc, fb = fg
    for y in range(side):
        for x in range(side):
            if sp[x, y] < 128:
                tp[x, y] = (fr, fgc, fb, 255)
    ox = int(x0 + (x1 - x0 - side) / 2)
    oy = int(y0 + (y1 - y0 - side) / 2)
    image.paste(tinted, (ox, oy), tinted)


def render_splash(path: str, direction: str | None = None) -> None:
    bg, fg = rgb(255), rgb(0)
    img = Image.new("RGB", (W, H), bg)
    d = ImageDraw.Draw(img)
    frame(d, fg)
    if direction:
        paste_crisp(img, Image.open(DIRECTION_PNG[direction]), (300, 70, 500, 270), fg)
    else:
        lock = Image.open(LOCKUP_PNG).convert("RGBA")
        max_w, max_h = 420, 200
        scale = min(max_w / lock.width, max_h / lock.height)
        dw, dh = int(lock.width * scale), int(lock.height * scale)
        lock = lock.resize((dw, dh), Image.Resampling.NEAREST)
        img.paste(lock, ((W - dw) // 2, 78), lock)
    d.text((W // 2, 336), "TEMPAD  //  XTEINK S4  //  800x480", fill=fg, font=font(13), anchor="mm")
    d.text((W // 2, 364), "OFFLINE FIELD TERMINAL", fill=fg, font=font(13), anchor="mm")
    d.text((W // 2, 420), "Built by wartaai.com", fill=fg, font=font(12), anchor="mm")
    save(img, path)


def render_loading(path: str, direction: str = "a") -> None:
    bg, fg = rgb(255), rgb(0)
    img = Image.new("RGB", (W, H), bg)
    d = ImageDraw.Draw(img)
    frame(d, fg)
    d.rectangle((24, 36, W - 24, H - 36), outline=fg, width=2)
    d.rectangle((30, 42, W - 30, H - 42), outline=fg, width=2)
    d.text((W // 2, 72), "LOADING", fill=fg, font=font(16, True), anchor="mm")
    d.rectangle((96, 96, 216, 264), outline=fg, width=2)
    d.text((156, 180), "TVA", fill=fg, font=font(14, True), anchor="mm")
    d.text((240, 140), "FIELD NOTES", fill=fg, font=font(14, True), anchor="lm")
    d.text((240, 164), "EPUB", fill=fg, font=font(12), anchor="lm")
    d.text((240, 196), "EXTRACTING TEXT", fill=fg, font=font(12), anchor="lm")
    paste_crisp(img, Image.open(DIRECTION_PNG[direction]), (240, 214, 352, 326), fg)
    d.rectangle((56, H - 92, W - 56, H - 76), outline=fg, width=2)
    slot = (W - 112) / 16
    for i in range(9):
        d.rectangle((58 + i * slot, H - 89, 54 + (i + 1) * slot, H - 79), fill=fg)
    d.text((W // 2, H - 52), "Built by wartaai.com", fill=fg, font=font(11), anchor="mm")
    save(img, path)


if __name__ == "__main__":
    render_home(os.path.join(OUT, "tempad-home-800x480.png"), dark=False)
    render_home(os.path.join(OUT, "tempad-home-bm-800x480.png"), dark=False, bm=True)
    render_reader(os.path.join(OUT, "tempad-reader-800x480.png"), dark=False)
    render_reader(os.path.join(OUT, "tempad-reader-dark-800x480.png"), dark=True)
    render_tva(os.path.join(OUT, "tempad-tva-sim-800x480.png"))
    render_splash(os.path.join(OUT, "tempad-splash-800x480.png"))
    render_splash(os.path.join(OUT, "tempad-splash-a-800x480.png"), "a")
    render_splash(os.path.join(OUT, "tempad-splash-b-800x480.png"), "b")
    render_splash(os.path.join(OUT, "tempad-splash-c-800x480.png"), "c")
    render_loading(os.path.join(OUT, "tempad-loading-800x480.png"), "a")
