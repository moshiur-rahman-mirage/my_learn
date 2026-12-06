#!/usr/bin/env python3
"""Regenerate Android launcher/splash icon resources from assets/ without a full prebuild.
Sources: assets/icon.png, assets/android-icon-foreground.png, assets/splash-icon.png
Run: python scripts/regen-android-icons.py   (any cwd)
"""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"
RES = ROOT / "android" / "app" / "src" / "main" / "res"
BG = (0x07, 0x06, 0x05)  # adaptive icon background (#070605)
DENS = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
SS = 4  # mask supersampling


def load(name):
    return Image.open(ASSETS / name).convert("RGBA")


def resize(img, px):
    return img.resize((px, px), Image.LANCZOS)


def mask(px, shape):
    big = px * SS
    m = Image.new("L", (big, big), 0)
    d = ImageDraw.Draw(m)
    if shape == "circle":
        d.ellipse((0, 0, big - 1, big - 1), fill=255)
    else:
        d.rounded_rectangle((0, 0, big - 1, big - 1), radius=int(big * 0.2), fill=255)
    return m.resize((px, px), Image.LANCZOS)


def masked(icon, px, shape):
    out = resize(icon, px)
    a = out.getchannel("A")
    m = mask(px, shape)
    from PIL import ImageChops
    out.putalpha(ImageChops.multiply(a, m))
    return out


def save(img, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path, optimize=True)
    print(f"{path.relative_to(ROOT)}  {img.size[0]}x{img.size[1]}")


def main():
    if not RES.exists():
        raise SystemExit(f"{RES} not found - run `npx expo prebuild` first")
    icon, fg, splash = load("icon.png"), load("android-icon-foreground.png"), load("splash-icon.png")
    for name, d in DENS.items():
        mip = RES / f"mipmap-{name}"
        legacy = round(48 * d)
        save(masked(icon, legacy, "round_rect"), mip / "ic_launcher.png")
        save(masked(icon, legacy, "circle"), mip / "ic_launcher_round.png")
        fpx = round(108 * d)
        flat = Image.new("RGBA", (fpx, fpx), BG + (255,))
        flat.alpha_composite(resize(fg, fpx))
        save(flat.convert("RGB"), mip / "ic_launcher_foreground.png")
        spx = round(288 * d)
        for folder in (f"drawable-{name}", f"drawable-night-{name}"):
            save(resize(splash, spx), RES / folder / "splashscreen_logo.png")


if __name__ == "__main__":
    main()
