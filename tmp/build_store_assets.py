#!/usr/bin/env python3
import json
import math
import os
import shutil
import subprocess

ROOT = os.getcwd()
OUT = os.path.join(ROOT, "appstore-asset")
RAW_UI = os.path.join(ROOT, "public/assets/aistudio")
RAW_BG_LIGHT = "/tmp/store_raw/hero_light.jpg"
RAW_BG_DARK = "/tmp/store_raw/hero_dark.jpg"
FONT_BOLD = os.path.join(ROOT, "app/src/main/res/font/plus_jakarta_sans.ttf")
FONT_REG = os.path.join(ROOT, "app/src/main/res/font/inter.ttf")
FONT_MONO = os.path.join(ROOT, "app/src/main/res/font/jetbrains_mono.ttf")

TMP = "/tmp/store_build"
os.makedirs(TMP, exist_ok=True)


def run(cmd):
    res = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
    if res.returncode != 0:
        raise RuntimeError(f"Command failed: {' '.join(cmd)}\nSTDERR: {res.stderr}")
    return res.stdout.strip()


def arc_points(cx, cy, r, start_deg=-27, end_deg=297, steps=90):
    pts = []
    for i in range(steps + 1):
        a = math.radians(start_deg + (end_deg - start_deg) * i / steps)
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return pts


def poly_cmd(pts):
    return "polyline " + " ".join(f"{x:.2f},{y:.2f}" for x, y in pts)


def make_icon(size, dark, out_path):
    # Background gradient matching Outloop icon spec
    bg_tmp = os.path.join(TMP, f"icon_bg_{size}_{dark}.png")
    if dark:
        grad = "gradient:#42584A-#17201A"
        stroke_color = "#FAF9F5"
    else:
        grad = "gradient:#FFFFFF-#E3E0D2"
        stroke_color = "#29362E"

    cx = cy = size / 2.0
    r = size * (25.5 / 108.0)
    sw = max(2.0, size * (7.0 / 108.0))
    pts = arc_points(cx, cy, r, -27, 297, 120)

    run([
        "convert",
        "-size", f"{size}x{size}",
        grad,
        "-distort", "SRT", "0",  # keep canvas solid
        bg_tmp
    ])
    # Diagonal gradient from top-left to bottom-right
    c1, c2 = ("#42584A", "#17201A") if dark else ("#FFFFFF", "#E3E0D2")
    run([
        "convert",
        "-size", f"{size}x{size}",
        f"gradient:{c1}-{c2}",
        "-rotate", "-25",
        "-gravity", "center",
        "-crop", f"{size}x{size}+0+0", "+repage",
        "-fill", "none",
        "-stroke", stroke_color,
        "-strokewidth", f"{sw:.2f}",
        "-draw", f"stroke-linecap round {poly_cmd(pts)}",
        "-alpha", "off",
        "PNG24:" + out_path,
    ])


def make_adaptive_layers(size=432):
    # Background layer
    bg_out = os.path.join(OUT, "icons", f"adaptive-icon-background-{size}x{size}.png")
    run([
        "convert",
        "-size", f"{size}x{size}",
        "gradient:#FFFFFF-#E3E0D2",
        "-rotate", "-25",
        "-gravity", "center",
        "-crop", f"{size}x{size}+0+0", "+repage",
        "-alpha", "off",
        "PNG24:" + bg_out,
    ])
    # Foreground transparent layer
    fg_out = os.path.join(OUT, "icons", f"adaptive-icon-foreground-{size}x{size}.png")
    cx = cy = size / 2.0
    r = size * (25.5 / 108.0)
    sw = size * (7.0 / 108.0)
    pts = arc_points(cx, cy, r, -27, 297, 120)
    run([
        "convert",
        "-size", f"{size}x{size}",
        "xc:none",
        "-fill", "none",
        "-stroke", "#29362E",
        "-strokewidth", f"{sw:.2f}",
        "-draw", f"stroke-linecap round {poly_cmd(pts)}",
        "PNG32:" + fg_out,
    ])


def rounded_squircle_icon(src_icon, size, out_path):
    radius = int(round(size * 0.224))
    mask = os.path.join(TMP, f"sq_mask_{size}.png")
    run([
        "convert",
        "-size", f"{size}x{size}", "xc:none",
        "-fill", "white",
        "-draw", f"roundrectangle 0,0 {size-1},{size-1} {radius},{radius}",
        mask,
    ])
    run([
        "convert",
        src_icon,
        "-resize", f"{size}x{size}!",
        mask,
        "-alpha", "set", "-compose", "DstIn", "-composite",
        "PNG32:" + out_path,
    ])


def make_framed_phone(src_screen_path, target_screen_w, bezel=16, dark_bezel=False, out_path=None):
    # Input screenshots are 780x1688
    target_screen_h = int(round(target_screen_w * 1688 / 780))
    screen_r = int(round(target_screen_w * (48.0 / 390.0)))
    outer_w = target_screen_w + bezel * 2
    outer_h = target_screen_h + bezel * 2
    outer_r = screen_r + bezel

    scr_resized = os.path.join(TMP, f"scr_{os.path.basename(src_screen_path)}_{target_screen_w}.png")
    scr_mask = os.path.join(TMP, f"scr_mask_{target_screen_w}.png")
    run([
        "convert",
        "-size", f"{target_screen_w}x{target_screen_h}", "xc:none",
        "-fill", "white",
        "-draw", f"roundrectangle 0,0 {target_screen_w-1},{target_screen_h-1} {screen_r},{screen_r}",
        scr_mask,
    ])
    run([
        "convert",
        src_screen_path,
        "-resize", f"{target_screen_w}x{target_screen_h}!",
        scr_mask,
        "-alpha", "set", "-compose", "DstIn", "-composite",
        "PNG32:" + scr_resized,
    ])

    bezel_color = "#1B211C" if not dark_bezel else "#262E28"
    rim_color = "#3A433B" if not dark_bezel else "#48544A"

    framed = os.path.join(TMP, f"framed_{os.path.basename(src_screen_path)}_{target_screen_w}.png")
    run([
        "convert",
        "-size", f"{outer_w}x{outer_h}", "xc:none",
        "-fill", bezel_color,
        "-stroke", rim_color,
        "-strokewidth", "2",
        "-draw", f"roundrectangle 1,1 {outer_w-2},{outer_h-2} {outer_r},{outer_r}",
        scr_resized,
        "-geometry", f"+{bezel}+{bezel}",
        "-compose", "Over", "-composite",
        "PNG32:" + framed,
    ])

    # Add soft drop shadow
    shadowed = out_path or os.path.join(TMP, f"shadowed_{os.path.basename(src_screen_path)}_{target_screen_w}.png")
    run([
        "convert",
        framed,
        "(", "+clone", "-background", "#141915", "-shadow", "45x24+0+22", ")",
        "+swap", "-background", "none", "-layers", "merge", "+repage",
        "PNG32:" + shadowed,
    ])
    return shadowed, outer_w, outer_h


def make_botanical_canvas(w, h, dark, out_path):
    src = RAW_BG_DARK if dark else RAW_BG_LIGHT
    if dark:
        run([
            "convert",
            src,
            "-resize", f"{w}x{h}^",
            "-gravity", "center",
            "-crop", f"{w}x{h}+0+0", "+repage",
            "-modulate", "96,100,100",
            "-alpha", "off",
            "PNG24:" + out_path,
        ])
    else:
        # Clean soft parchment canvas with warm diffused sage + sand aura
        run([
            "convert",
            src,
            "-resize", f"{w}x{h}^",
            "-gravity", "center",
            "-crop", f"{w}x{h}+0+0", "+repage",
            "-fill", "#F3F1E9", "-colorize", "18%",
            "-alpha", "off",
            "PNG24:" + out_path,
        ])


def make_phone_marketing_shot(
    w, h, screen_file, eyebrow, title_line1, title_line2, dark_theme, out_path
):
    bg = os.path.join(TMP, f"bg_{w}x{h}_{dark_theme}.png")
    make_botanical_canvas(w, h, dark_theme, bg)

    # Scale typography relative to width 1080
    scale = w / 1080.0
    screen_w = int(round(w * 0.67))
    bezel = max(12, int(round(16 * scale)))
    phone_img, phone_w, phone_h = make_framed_phone(
        os.path.join(RAW_UI, screen_file),
        target_screen_w=screen_w,
        bezel=bezel,
        dark_bezel=dark_theme,
    )

    eyebrow_color = "#8FD0A8" if dark_theme else "#435A4A"
    title_color = "#F5F2EC" if dark_theme else "#1C231D"
    pill_bg = "#21362B" if dark_theme else "#E1F0E7"
    pill_border = "#3A5444" if dark_theme else "#C5D8CB"

    eyebrow_pt = int(round(26 * scale))
    title_pt = int(round(64 * scale))
    eyebrow_y = int(round(h * 0.088))
    title_y1 = int(round(h * 0.145))
    title_y2 = int(round(h * 0.145 + 78 * scale))
    phone_y = int(round(h * 0.255))

    # Draw pill + crisp typography + composite phone centered near bottom
    pill_w = int(round(len(eyebrow) * 16.5 * scale + 56 * scale))
    pill_h = int(round(52 * scale))
    pill_x0 = (w - pill_w) // 2
    pill_y0 = eyebrow_y - int(round(36 * scale))

    # Outloop mark inside top-left or centered pill
    cmd = [
        "convert", bg,
        "-fill", pill_bg,
        "-stroke", pill_border,
        "-strokewidth", f"{max(1, int(round(2 * scale)))}",
        "-draw", f"roundrectangle {pill_x0},{pill_y0} {pill_x0+pill_w},{pill_y0+pill_h} {pill_h//2},{pill_h//2}",
        "-stroke", "none",
        "-gravity", "North",
        "-font", FONT_BOLD,
        "-pointsize", str(eyebrow_pt),
        "-fill", eyebrow_color,
        "-annotate", f"+0+{pill_y0 + int(round(11 * scale))}", eyebrow,
        "-font", FONT_BOLD,
        "-pointsize", str(title_pt),
        "-fill", title_color,
        "-annotate", f"+0+{title_y1}", title_line1,
        "-annotate", f"+0+{title_y2}", title_line2,
        phone_img,
        "-gravity", "North",
        "-geometry", f"+0+{phone_y}",
        "-compose", "Over", "-composite",
        "-alpha", "off",
        "PNG24:" + out_path,
    ]
    run(cmd)


def make_tablet_landscape_shot(
    w, h, screen_left, screen_right, eyebrow, title1, title2, subtitle, dark_theme, out_path
):
    bg = os.path.join(TMP, f"tbg_{w}x{h}_{dark_theme}.png")
    make_botanical_canvas(w, h, dark_theme, bg)

    scale = w / 1920.0
    phone_sw = int(round(w * 0.235))
    bezel = max(12, int(round(14 * scale)))
    p1, _, _ = make_framed_phone(os.path.join(RAW_UI, screen_left), phone_sw, bezel, dark_theme)
    p2, _, _ = make_framed_phone(os.path.join(RAW_UI, screen_right), phone_sw, bezel, dark_theme)

    eyebrow_color = "#8FD0A8" if dark_theme else "#435A4A"
    title_color = "#F5F2EC" if dark_theme else "#1C231D"
    sub_color = "#B7C0B5" if dark_theme else "#4A544C"
    ring_color = "#FAF9F5" if dark_theme else "#29362E"

    lx = int(round(w * 0.065))
    mark_cx = lx + int(round(32 * scale))
    mark_cy = int(round(h * 0.16))
    mark_r = 24 * scale
    mark_sw = 6.5 * scale
    pts = arc_points(mark_cx, mark_cy, mark_r, -27, 297, 90)

    p1_x = int(round(w * 0.455))
    p1_y = int(round(h * 0.095))
    p2_x = int(round(w * 0.715))
    p2_y = int(round(h * 0.155))

    run([
        "convert", bg,
        "-fill", "none",
        "-stroke", ring_color,
        "-strokewidth", f"{mark_sw:.2f}",
        "-draw", f"stroke-linecap round {poly_cmd(pts)}",
        "-stroke", "none",
        "-gravity", "NorthWest",
        "-font", FONT_BOLD,
        "-pointsize", str(int(round(36 * scale))),
        "-fill", title_color,
        "-annotate", f"+{lx + int(round(76 * scale))}+{mark_cy - int(round(22 * scale))}", "outloop",
        "-font", FONT_BOLD,
        "-pointsize", str(int(round(24 * scale))),
        "-fill", eyebrow_color,
        "-annotate", f"+{lx}+{int(round(h * 0.28))}", eyebrow,
        "-font", FONT_BOLD,
        "-pointsize", str(int(round(68 * scale))),
        "-fill", title_color,
        "-annotate", f"+{lx}+{int(round(h * 0.34))}", title1,
        "-annotate", f"+{lx}+{int(round(h * 0.415))}", title2,
        "-font", FONT_REG,
        "-pointsize", str(int(round(28 * scale))),
        "-fill", sub_color,
        "-annotate", f"+{lx}+{int(round(h * 0.54))}", subtitle,
        p1, "-geometry", f"+{p1_x}+{p1_y}", "-compose", "Over", "-composite",
        p2, "-geometry", f"+{p2_x}+{p2_y}", "-compose", "Over", "-composite",
        "-alpha", "off",
        "PNG24:" + out_path,
    ])


def make_feature_graphic(out_path):
    w, h = 1024, 500
    bg = os.path.join(TMP, "fg_bg.png")
    make_botanical_canvas(w, h, False, bg)

    p_home, _, _ = make_framed_phone(os.path.join(RAW_UI, "Home__light__2e68e809.png"), 210, 10, False)
    p_ins, _, _ = make_framed_phone(os.path.join(RAW_UI, "Insights__light__48cac576.png"), 195, 10, False)

    pts = arc_points(84, 102, 22, -27, 297, 90)
    run([
        "convert", bg,
        "-fill", "none",
        "-stroke", "#29362E",
        "-strokewidth", "6",
        "-draw", f"stroke-linecap round {poly_cmd(pts)}",
        "-stroke", "none",
        "-gravity", "NorthWest",
        "-font", FONT_BOLD, "-pointsize", "30", "-fill", "#29362E",
        "-annotate", "+120+84", "outloop",
        "-font", FONT_BOLD, "-pointsize", "46", "-fill", "#1C231D",
        "-annotate", "+60+168", "Keep your apps.",
        "-annotate", "+60+224", "Reclaim your attention.",
        "-font", FONT_REG, "-pointsize", "20", "-fill", "#4A544C",
        "-annotate", "+60+304", "Gently pause Shorts, Reels, and Watch feeds",
        "-annotate", "+60+332", "on-device — without deleting what you love.",
        # Pill badge
        "-fill", "#29362E", "-draw", "roundrectangle 60,390 282,436 23,23",
        "-font", FONT_BOLD, "-pointsize", "17", "-fill", "#FAF9F5",
        "-annotate", "+86+404", "100% On-Device Guard",
        p_ins, "-geometry", "+762+72", "-compose", "Over", "-composite",
        p_home, "-geometry", "+568+32", "-compose", "Over", "-composite",
        "-alpha", "off",
        "PNG24:" + out_path,
    ])


def make_tv_and_wide_banner(w, h, out_path):
    bg = os.path.join(TMP, f"tv_bg_{w}x{h}.png")
    make_botanical_canvas(w, h, True, bg)
    scale = w / 1280.0
    p_home, _, _ = make_framed_phone(
        os.path.join(RAW_UI, "Home__dark__cea803f4.png"),
        int(round(275 * scale)),
        max(10, int(round(12 * scale))),
        True,
    )
    p_ins, _, _ = make_framed_phone(
        os.path.join(RAW_UI, "Insights__dark__054fef37.png"),
        int(round(248 * scale)),
        max(10, int(round(12 * scale))),
        True,
    )
    cx = int(round(104 * scale))
    cy = int(round(170 * scale))
    pts = arc_points(cx, cy, 28 * scale, -27, 297, 90)
    run([
        "convert", bg,
        "-fill", "none",
        "-stroke", "#FAF9F5",
        "-strokewidth", f"{7.5 * scale:.2f}",
        "-draw", f"stroke-linecap round {poly_cmd(pts)}",
        "-stroke", "none",
        "-gravity", "NorthWest",
        "-font", FONT_BOLD, "-pointsize", str(int(round(38 * scale))), "-fill", "#FAF9F5",
        "-annotate", f"+{int(round(150 * scale))}+{int(round(145 * scale))}", "outloop",
        "-font", FONT_BOLD, "-pointsize", str(int(round(56 * scale))), "-fill", "#F5F2EC",
        "-annotate", f"+{int(round(76 * scale))}+{int(round(245 * scale))}", "Pause endless loops.",
        "-annotate", f"+{int(round(76 * scale))}+{int(round(315 * scale))}", "Stay intentional.",
        "-font", FONT_REG, "-pointsize", str(int(round(24 * scale))), "-fill", "#B7C0B5",
        "-annotate", f"+{int(round(76 * scale))}+{int(round(415 * scale))}", "On-device pause reminders for YouTube Shorts,",
        "-annotate", f"+{int(round(76 * scale))}+{int(round(450 * scale))}", "Instagram Reels, Facebook & Reddit Watch.",
        p_ins, "-geometry", f"+{int(round(945 * scale))}+{int(round(112 * scale))}", "-compose", "Over", "-composite",
        p_home, "-geometry", f"+{int(round(695 * scale))}+{int(round(58 * scale))}", "-compose", "Over", "-composite",
        "-alpha", "off",
        "PNG24:" + out_path,
    ])


def make_social_og_card(out_path):
    w, h = 1200, 630
    bg = os.path.join(TMP, "og_bg.png")
    make_botanical_canvas(w, h, False, bg)
    p_home, _, _ = make_framed_phone(os.path.join(RAW_UI, "Home__light__2e68e809.png"), 255, 12, False)
    p_wel, _, _ = make_framed_phone(os.path.join(RAW_UI, "1_Welcome_ecc093e5.png"), 235, 12, False)
    pts = arc_points(94, 130, 26, -27, 297, 90)
    run([
        "convert", bg,
        "-fill", "none", "-stroke", "#29362E", "-strokewidth", "7",
        "-draw", f"stroke-linecap round {poly_cmd(pts)}",
        "-stroke", "none",
        "-gravity", "NorthWest",
        "-font", FONT_BOLD, "-pointsize", "34", "-fill", "#29362E",
        "-annotate", "+136+108", "outloop",
        "-font", FONT_BOLD, "-pointsize", "56", "-fill", "#1C231D",
        "-annotate", "+68+205", "Keep your apps.",
        "-annotate", "+68+275", "Reclaim your",
        "-annotate", "+68+345", "attention.",
        "-font", FONT_REG, "-pointsize", "22", "-fill", "#4A544C",
        "-annotate", "+68+438", "Pause Shorts, Reels & Watch feeds on-device.",
        "-fill", "#E1F0E7", "-stroke", "#C5D8CB", "-strokewidth", "1",
        "-draw", "roundrectangle 68,496 318,546 25,25",
        "-stroke", "none",
        "-font", FONT_BOLD, "-pointsize", "18", "-fill", "#1F6B4C",
        "-annotate", "+94+511", "Private · Zero cloud sync",
        p_wel, "-geometry", "+885+75", "-compose", "Over", "-composite",
        p_home, "-geometry", "+655+36", "-compose", "Over", "-composite",
        "-alpha", "off",
        "PNG24:" + out_path,
    ])


def make_icon_showcase(light_1024, dark_1024, out_path):
    w, h = 1200, 800
    bg = os.path.join(TMP, "icon_show_bg.png")
    make_botanical_canvas(w, h, False, bg)

    sq_light = os.path.join(TMP, "sq_light_280.png")
    sq_dark = os.path.join(TMP, "sq_dark_280.png")
    rounded_squircle_icon(light_1024, 280, sq_light)
    rounded_squircle_icon(dark_1024, 280, sq_dark)

    # Clear glass variant icon
    sq_glass = os.path.join(TMP, "sq_glass_280.png")
    pts = arc_points(140, 140, 280 * 25.5 / 108.0, -27, 297, 100)
    glass_raw = os.path.join(TMP, "glass_raw_280.png")
    run([
        "convert", "-size", "280x280", "gradient:#9DB29E-#CBB58D",
        "-rotate", "-30", "-gravity", "center", "-crop", "280x280+0+0", "+repage",
        "-fill", "none", "-stroke", "#FAF9F5", "-strokewidth", f"{280 * 7 / 108:.2f}",
        "-draw", f"stroke-linecap round {poly_cmd(pts)}",
        glass_raw,
    ])
    rounded_squircle_icon(glass_raw, 280, sq_glass)

    run([
        "convert", bg,
        "-gravity", "NorthWest",
        "-font", FONT_BOLD, "-pointsize", "48", "-fill", "#1C231D",
        "-annotate", "+72+64", "Outloop App Icon Suite",
        "-font", FONT_REG, "-pointsize", "22", "-fill", "#4A544C",
        "-annotate", "+72+128", "One open loop across Light, Dark, and Tinted adaptive appearances.",
        # Cards
        "-fill", "#EAE7DC", "-stroke", "#D7D4C9", "-strokewidth", "2",
        "-draw", "roundrectangle 72,196 412,670 36,36",
        "-fill", "#18201B", "-stroke", "#2A352E",
        "-draw", "roundrectangle 430,196 770,670 36,36",
        "-fill", "#7D9581", "-stroke", "#9CB09D",
        "-draw", "roundrectangle 788,196 1128,670 36,36",
        sq_light, "-geometry", "+102+260", "-compose", "Over", "-composite",
        sq_dark, "-geometry", "+460+260", "-compose", "Over", "-composite",
        sq_glass, "-geometry", "+818+260", "-compose", "Over", "-composite",
        "-stroke", "none",
        "-font", FONT_BOLD, "-pointsize", "24", "-fill", "#1C231D",
        "-annotate", "+212+590", "Light",
        "-fill", "#FAF9F5",
        "-annotate", "+572+590", "Dark",
        "-fill", "#FAF9F5",
        "-annotate", "+896+590", "Clear Glass",
        "-alpha", "off",
        "PNG24:" + out_path,
    ])


def main():
    # 1. Icons
    light_512 = os.path.join(OUT, "icons", "play-store-icon-512x512.png")
    dark_512 = os.path.join(OUT, "icons", "play-store-icon-dark-512x512.png")
    light_1024 = os.path.join(OUT, "icons", "app-store-icon-1024x1024.png")
    dark_1024 = os.path.join(OUT, "icons", "app-store-icon-dark-1024x1024.png")
    make_icon(512, False, light_512)
    make_icon(512, True, dark_512)
    make_icon(1024, False, light_1024)
    make_icon(1024, True, dark_1024)
    make_adaptive_layers(432)
    make_icon_showcase(light_1024, dark_1024, os.path.join(OUT, "icons", "icon-variants-showcase-1200x800.png"))

    # 2. Banners
    fg_path = os.path.join(OUT, "banners", "google-play-feature-graphic-1024x500.png")
    make_feature_graphic(fg_path)
    run(["convert", fg_path, "-resize", "180x120^", "-gravity", "center", "-crop", "180x120+0+0", "+repage",
         "PNG24:" + os.path.join(OUT, "banners", "google-play-promo-graphic-180x120.png")])
    make_tv_and_wide_banner(1280, 720, os.path.join(OUT, "banners", "android-tv-banner-1280x720.png"))
    make_tv_and_wide_banner(1920, 1080, os.path.join(OUT, "banners", "hero-wide-banner-1920x1080.png"))
    make_social_og_card(os.path.join(OUT, "banners", "social-preview-og-1200x630.png"))

    # 3. Phone Screenshots (1080x1920 + 1290x2796)
    phone_specs = [
        ("01-welcome", "1_Welcome_ecc093e5.png", "OUTLOOP", "Keep your apps.", "Reclaim your attention.", False),
        ("02-today-guard", "Home__light__2e68e809.png", "DAILY GUARD", "Pause short-form feeds", "before they pull you in", False),
        ("03-gentle-pause", "4_How_it_steps_in_e44e99f4.png", "INTENTIONAL PAUSE", "Choose how Outloop", "steps in for you", False),
        ("04-insights", "Insights__light__48cac576.png", "CALM INSIGHTS", "See every quiet minute", "you take back", False),
        ("05-dark-mode", "Home__dark__cea803f4.png", "LIGHT & DARK", "Calm focus designed", "for day or night", True),
        ("06-privacy", "2_Privacy_and_consent_a1b2f16e.png", "ON-DEVICE PRIVACY", "Zero messages read.", "Everything stays local.", False),
    ]
    for slug, src_file, eb, t1, t2, dark in phone_specs:
        make_phone_marketing_shot(
            1080, 1920, src_file, eb, t1, t2, dark,
            os.path.join(OUT, "screenshots-phone", f"phone-{slug}-1080x1920.png"),
        )
        make_phone_marketing_shot(
            1290, 2796, src_file, eb, t1, t2, dark,
            os.path.join(OUT, "screenshots-phone-tall", f"phone-{slug}-1290x2796.png"),
        )

    # 4. 7-inch Tablet Screenshots
    make_tablet_landscape_shot(
        1920, 1200, "Home__light__2e68e809.png", "Insights__light__48cac576.png",
        "DAILY GUARD & INSIGHTS", "Pause endless loops.", "Keep what matters.",
        "Tracks daily pauses on-device across YouTube, Instagram & Facebook.",
        False, os.path.join(OUT, "screenshots-tablet-7in", "tablet7-01-overview-1920x1200.png"),
    )
    make_tablet_landscape_shot(
        1920, 1200, "4_How_it_steps_in_e44e99f4.png", "2_Privacy_and_consent_a1b2f16e.png",
        "PRIVATE BY DESIGN", "Gentle friction,", "total transparency.",
        "Only checks feed labels locally. Never reads messages or passwords.",
        False, os.path.join(OUT, "screenshots-tablet-7in", "tablet7-02-pause-privacy-1920x1200.png"),
    )
    make_phone_marketing_shot(
        1200, 1920, "Home__light__2e68e809.png", "DAILY GUARD", "Pause short-form feeds", "before they pull you in", False,
        os.path.join(OUT, "screenshots-tablet-7in", "tablet7-03-home-1200x1920.png"),
    )
    make_phone_marketing_shot(
        1200, 1920, "Insights__light__48cac576.png", "CALM INSIGHTS", "See every quiet minute", "you take back", False,
        os.path.join(OUT, "screenshots-tablet-7in", "tablet7-04-insights-1200x1920.png"),
    )

    # 5. 10-inch Tablet Screenshots
    make_tablet_landscape_shot(
        2560, 1600, "Home__light__2e68e809.png", "Insights__light__48cac576.png",
        "DAILY GUARD & INSIGHTS", "Pause endless loops.", "Keep what matters.",
        "Tracks daily pauses on-device across YouTube, Instagram & Facebook.",
        False, os.path.join(OUT, "screenshots-tablet-10in", "tablet10-01-overview-2560x1600.png"),
    )
    make_tablet_landscape_shot(
        2560, 1600, "Home__dark__cea803f4.png", "Insights__dark__054fef37.png",
        "DARK MODE", "Designed for calm focus,", "day or night.",
        "Adaptive botanical theme with instant 5, 15, or 60-minute breaks.",
        True, os.path.join(OUT, "screenshots-tablet-10in", "tablet10-02-dark-edition-2560x1600.png"),
    )
    make_phone_marketing_shot(
        1600, 2560, "Home__light__2e68e809.png", "DAILY GUARD", "Pause short-form feeds", "before they pull you in", False,
        os.path.join(OUT, "screenshots-tablet-10in", "tablet10-03-home-1600x2560.png"),
    )
    make_phone_marketing_shot(
        1600, 2560, "Insights__light__48cac576.png", "CALM INSIGHTS", "See every quiet minute", "you take back", False,
        os.path.join(OUT, "screenshots-tablet-10in", "tablet10-04-insights-1600x2560.png"),
    )

    # 6. Raw UI Screenshots
    raw_map = [
        ("01-welcome.png", "1_Welcome_ecc093e5.png"),
        ("02-privacy-disclosure.png", "2_Privacy_and_consent_a1b2f16e.png"),
        ("03-choose-apps.png", "3_Choose_apps_05aeb32a.png"),
        ("04-how-it-steps-in.png", "4_How_it_steps_in_e44e99f4.png"),
        ("05-ready.png", "6_Ready_38aa9c5e.png"),
        ("06-home-light.png", "Home__light__2e68e809.png"),
        ("07-home-dark.png", "Home__dark__cea803f4.png"),
        ("08-insights-light.png", "Insights__light__48cac576.png"),
        ("09-insights-dark.png", "Insights__dark__054fef37.png"),
        ("10-settings-light.png", "Settings__light__e824c73d.png"),
        ("11-settings-dark.png", "Settings__dark__28fb5a9b.png"),
    ]
    for dst_name, src_name in raw_map:
        shutil.copyfile(os.path.join(RAW_UI, src_name), os.path.join(OUT, "screenshots-raw", dst_name))

    print("All app store assets generated successfully.")


if __name__ == "__main__":
    main()
