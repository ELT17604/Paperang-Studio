#!/usr/bin/env python3
"""Map the shared EFDS Graphite colors to the separately packaged clients."""

import argparse
from pathlib import Path
import re
from xml.etree import ElementTree

ROOT = Path(__file__).resolve().parents[1]


def read_colors(directory):
    resource = ROOT / "Android" / "res" / directory / "efds_colors.xml"
    return {
        color.attrib["name"].removeprefix("efds_"): color.text.strip()
        for color in ElementTree.parse(resource).getroot()
    }


def replace_once(text, pattern, replacement):
    result, count = re.subn(pattern, replacement, text, flags=re.MULTILINE)
    if count != 1:
        raise ValueError(f"Expected one color mapping for {pattern}, found {count}")
    return result


def css_roles(text, declarations, colors):
    for name, role in declarations.items():
        text = replace_once(text, rf"^(\s*--{name}: )#[A-Fa-f0-9]{{6}};",
                            lambda match: match[1] + colors[role] + ";")
    return text


def css_theme(text, declarations, light, dark, separator):
    before, after = text.split(separator, 1)
    return css_roles(before, declarations, light) + separator + css_roles(after, declarations, dark)


def luminance(value):
    def linear(channel):
        numeric = int(channel, 16) / 255
        return numeric / 12.92 if numeric <= 0.04045 else ((numeric + 0.055) / 1.055) ** 2.4

    red, green, blue = (linear(value[i:i + 2]) for i in (1, 3, 5))
    return 0.2126 * red + 0.7152 * green + 0.0722 * blue


def validate_contrast(themes):
    for name, colors in themes.items():
        for ink, fill, minimum in [
            ("on_surface", "canvas", 4.5), ("muted", "surface", 4.5),
            ("muted", "container", 4.5), ("primary", "surface", 4.5),
            ("on_primary", "primary", 4.5), ("on_primary_container", "primary_container", 4.5),
            ("on_error", "error", 4.5), ("on_error_container", "error_container", 4.5),
            ("outline", "surface", 3), ("paper_ink", "paper", 4.5),
        ]:
            darker, lighter = sorted((luminance(colors[ink]), luminance(colors[fill])))
            ratio = (lighter + 0.05) / (darker + 0.05)
            if ratio < minimum:
                raise ValueError(f"{name} {ink}/{fill}: {ratio:.2f} < {minimum}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="report drift without writing")
    args = parser.parse_args()
    light, dark = read_colors("values"), read_colors("values-night")
    validate_contrast({"light": light, "dark": dark})

    def load(path):
        return (ROOT / path).read_text(encoding="utf-8")

    outputs = {}
    web = "Web/style.css"
    outputs[web] = css_theme(load(web), {
        "bg": "canvas", "surface": "surface", "inset": "container", "elevated": "surface",
        "fg": "on_surface", "muted": "muted", "line": "divider", "outline": "outline",
        "accent": "primary", "on-accent": "on_primary", "tint": "primary_container",
        "on-tint": "on_primary_container", "stage": "stage", "success": "success",
        "error": "on_error_container", "error-surface": "error_container",
        "paper": "paper", "paper-ink": "paper_ink",
    }, light, dark, ':root[data-mode="dark"] {')

    relay = "Server/web/style.css"
    outputs[relay] = css_theme(load(relay), {
        "bg": "canvas", "surface": "surface", "ink": "on_surface", "muted": "muted",
        "line": "divider", "outline": "outline", "primary": "primary", "on-primary": "on_primary",
        "primary-container": "primary_container", "on-primary-container": "on_primary_container",
        "container": "container", "success": "success", "warning": "warning",
        "danger": "on_error_container", "error-surface": "error_container",
    }, light, dark, "@media (prefers-color-scheme: dark)")

    mac = "Sources/PaperangLab/StudioDesign.swift"
    text = load(mac)
    for name, role in (("canvas", "canvas"), ("surface", "surface"), ("container", "container"),
                       ("outline", "divider"), ("accent", "primary"), ("onAccent", "on_primary"),
                       ("muted", "muted"), ("error", "error"),
                       ("warning", "warning"), ("success", "success")):
        text = replace_once(text, rf"^(    static let {name} = )paired\(.+\)$",
                            lambda match: match[1] + f"paired(0x{light[role][1:]}, 0x{dark[role][1:]})")
    outputs[mac] = text

    windows = "Windows/src/Paperang.WinClient/App.xaml"
    text = load(windows)
    for theme, colors in (("Light", light), ("Dark", dark)):
        key = f'<ResourceDictionary x:Key="{theme}">'
        before, body = text.split(key, 1)
        theme_body, after = body.split("</ResourceDictionary>", 1)
        for name, role in (("Canvas", "canvas"), ("Surface", "surface"),
                           ("Container", "container"), ("Outline", "divider")):
            theme_body = replace_once(theme_body, rf'^(\s+<SolidColorBrush x:Key="Studio{name}Brush" Color=")#[A-Fa-f0-9]{{6}}',
                                      lambda match: match[1] + colors[role])
        text = before + key + theme_body + "</ResourceDictionary>" + after
    outputs[windows] = text

    winlite = "Windows/src/Paperang.WinLite/StudioDesign.cs"
    text = load(winlite)
    for name, role in (("Canvas", "canvas"), ("Surface", "surface"), ("Container", "container"),
                       ("Text", "on_surface"), ("Muted", "muted"), ("Selection", "primary_container"),
                       ("SelectionText", "on_primary_container")):
        text = replace_once(text, rf"^(\s*internal static Color {name} => Role\()0x[A-Fa-f0-9]{{6}}",
                            lambda match: match[1] + "0x" + light[role][1:])
    outputs[winlite] = text

    changed = [path for path, content in outputs.items() if content != load(path)]
    if args.check and changed:
        raise SystemExit("Graphite mappings are stale: " + ", ".join(changed))
    for path in changed:
        (ROOT / path).write_text(outputs[path], encoding="utf-8")
    print("PASS shared Graphite mappings and contrast for both themes")


if __name__ == "__main__":
    main()
