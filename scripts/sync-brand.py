"""Refresh standalone product assets from the repository artwork."""
import argparse
from pathlib import Path

root = Path(__file__).resolve().parents[1]
check = argparse.ArgumentParser(description=__doc__)
check.add_argument("--check", action="store_true")
verify = check.parse_args().check
assets = root / "assets"
icon = (assets / "logo.svg").read_text().strip()
art = icon.split(">", 1)[1].removesuffix("</svg>")
lockup = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 4800 1024" role="img" aria-label="Paperang Studio">
  <rect width="4800" height="1024" rx="216" fill="#102C36"/>
  <g transform="translate(64 64) scale(.875)">{art}</g>
  <text x="1090" y="662" font-family="Arial, sans-serif" font-size="432" fill="#F6F3E9">Paperang <tspan font-weight="700">Studio</tspan></text>
</svg>
'''
outputs = {
    "assets/paperang-studio.svg": lockup.encode(),
    "Web/logo.svg": (assets / "logo.svg").read_bytes(),
    "Web/forma.svg": (assets / "forma.svg").read_bytes(),
    "Android/res/drawable/paperang_icon.png": (assets / "AppIcon.png").read_bytes(),
}
for name, content in outputs.items():
    path = root / name
    if verify:
        if not path.exists() or path.read_bytes() != content:
            raise SystemExit(f"Outdated asset: {name}")
    else:
        path.write_bytes(content)
