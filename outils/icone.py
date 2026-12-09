#!/usr/bin/env python3
"""Icône, écran de démarrage et visuels de Pirogues du fleuve, dessinés en SVG puis rendus par Chromium.

    python3 outils/icone.py     # régénère les icônes Android et iOS (déterministe)

L'icône est Bouba, le lamantin mascotte au bob en wax (le même dessin que dans le jeu, voir
ui/components/Mascot.kt), sur l'eau turquoise du fleuve : pas de texte, lisible à 48 px. La variante
de saison (fin d'année) lui met un bob rouge à pois blancs et une guirlande.
"""
import json
import pathlib
import subprocess
import sys
import tempfile

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "androidApp/src/main/res"
IOS = ROOT / "iosApp/iosApp/Assets.xcassets"
VITRINE = ROOT / "vitrine"

INK = "#4A2B1A"
BODY = "#93A9BA"
BODY_DARK = "#5E7487"
BELLY = "#D3DEE5"
MUZZLE = "#B9C8D3"
HAT = "#F28A2E"
HAT_DARK = "#C0611A"
HAT_DOT = "#FFF1D6"
WHISTLE = "#FFC53D"
WHISTLE_DARK = "#B57A00"
CORD = "#D2452C"
ACTION = "#3F8E99"
ACTION_LIGHT = "#9ED6DA"
SAND = "#FBF0DC"


def oval(color: str, x: float, y: float, w: float, h: float, extra: str = "") -> str:
    """Même convention que Mascot.kt : coin haut-gauche, largeur, hauteur."""
    return f'<ellipse cx="{x + w / 2}" cy="{y + h / 2}" rx="{w / 2}" ry="{h / 2}" fill="{color}"{extra}/>'


def bouba(saison: bool = False) -> str:
    """Bouba dans un repère de 100 x 100 (mêmes cotes que Mascot.kt, humeur joyeuse)."""
    hat, hat_dark, dot = ("#C8202B", "#8E1219", "#FFFFFF") if saison else (HAT, HAT_DARK, HAT_DOT)
    whiskers = "".join(f'<circle cx="{x}" cy="43" r=".9" fill="{BODY_DARK}"/>' for x in (40, 46, 54, 60))
    eyes = "".join(
        f'<circle cx="{x}" cy="28" r="6.5" fill="#fff"/><circle cx="{x}" cy="28" r="4" fill="{INK}"/>'
        f'<circle cx="{x - 1.4}" cy="26.6" r="1.3" fill="#fff"/>'
        for x in (37, 63)
    )
    dots = "".join(f'<circle cx="{37 + i * 8.5}" cy="{12 + (2 if i % 2 == 0 else 0)}" r="1.8" fill="{dot}"/>' for i in range(4))
    garland = ""
    if saison:
        garland = '<path d="M30 56Q50 66 70 56" stroke="#1E8050" stroke-width="1.6" fill="none"/>' + "".join(
            f'<circle cx="{32 + i * 6}" cy="{57.6 + 3.2 * (1 - ((i - 3) / 3.5) ** 2)}" r="1.9" fill="{c}"/>'
            for i, c in enumerate(("#FFC53D", "#C8202B", "#FFFFFF", "#2F5BC4", "#FFC53D", "#C8202B", "#FFFFFF"))
        )
    return (
        oval("#301808", 16, 90, 68, 8, ' opacity=".2"')
        + f'<path d="M70 80Q96 70 95 86Q92 96 70 90Z" fill="{BODY_DARK}"/>'
        + oval(BODY_DARK, 16, 42, 68, 52)
        + oval(BODY, 18, 43.5, 64, 48)
        + oval(BELLY, 32, 58, 36, 32)
        + f'<path d="M24 62L12 66M76 62L88 66" stroke="{BODY_DARK}" stroke-width="10" stroke-linecap="round"/>'
        + f'<path d="M36 50Q50 70 64 50" stroke="{CORD}" stroke-width="1.8" fill="none"/>'
        + f'<rect x="45" y="63" width="12" height="8" rx="3" fill="{WHISTLE_DARK}"/>'
        + f'<rect x="46" y="64" width="10" height="6" rx="2.5" fill="{WHISTLE}"/>'
        + f'<circle cx="53" cy="67" r="1.4" fill="{WHISTLE_DARK}"/>'
        + garland
        + oval(BODY_DARK, 20, 14, 60, 44)
        + oval(BODY, 22, 15.5, 56, 40)
        + oval("#E0705B", 22, 36, 10, 6, ' opacity=".4"')
        + oval("#E0705B", 68, 36, 10, 6, ' opacity=".4"')
        + oval(MUZZLE, 33, 33, 34, 20)
        + whiskers
        + f'<circle cx="45" cy="37" r="1.5" fill="{BODY_DARK}"/><circle cx="55" cy="37" r="1.5" fill="{BODY_DARK}"/>'
        + eyes
        + f'<path d="M43 47Q50 52 57 47" stroke="{INK}" stroke-width="2.4" fill="none" stroke-linecap="round"/>'
        + oval(hat_dark, 22, 12, 56, 12)
        + f'<path d="M30 18Q50 -4 70 18Z" fill="{hat}"/>'
        + dots
    )


def fond(shape: str) -> str:
    """L'eau turquoise du fleuve en dégradé, avec un halo clair derrière Bouba."""
    return (
        '<defs><radialGradient id="g" cx="50%" cy="42%" r="70%">'
        f'<stop offset="0" stop-color="{ACTION_LIGHT}"/><stop offset="1" stop-color="{ACTION}"/></radialGradient></defs>'
        + shape
    )


def svg(inner: str) -> str:
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">{inner}</svg>'


def pose(scale: float, saison: bool = False, dy: float = 0.0) -> str:
    """Bouba centré, à l'échelle [scale] du canevas."""
    off = 50 * (1 - scale)
    return f'<g transform="translate({off} {off + dy}) scale({scale})">{bouba(saison)}</g>'


def icone(saison: bool = False) -> str:
    return svg(fond('<rect width="100" height="100" rx="22" fill="url(#g)"/>') + pose(0.86, saison, 1.5))


def premier_plan() -> str:
    """Icône adaptative : Bouba dans la zone sûre (66 % du canevas), fond fourni par le système."""
    return svg(pose(0.56, dy=0.8))


def arriere_plan() -> str:
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>'))


def demarrage() -> str:
    """Écran de démarrage du système : Bouba seul, dans le disque central du canevas."""
    return svg(pose(0.5, dy=0.8))


def plein(inner_scale: float = 0.78) -> str:
    """Icône iOS : carré plein (le système arrondit les coins)."""
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>') + pose(inner_scale, dy=1.5))


def rendre(jobs: list[tuple[str, int, pathlib.Path]]) -> None:
    with tempfile.TemporaryDirectory() as tmp:
        plan = []
        for i, (markup, size, out) in enumerate(jobs):
            plan.append({"svg": markup, "taille": size, "sortie": f"{tmp}/{i}.png"})
        spec = pathlib.Path(tmp) / "travaux.json"
        spec.write_text(json.dumps(plan))
        subprocess.run(["node", str(ROOT / "outils/rendre.js"), str(spec)], check=True)
        for i, (_, _, out) in enumerate(jobs):
            out.parent.mkdir(parents=True, exist_ok=True)
            image = Image.open(f"{tmp}/{i}.png").convert("RGBA")
            if out.suffix == ".webp":
                image.save(out, "WEBP", quality=92, method=6)
            elif out.name.startswith("AppIcon"):
                flat = Image.new("RGB", image.size, ACTION)
                flat.paste(image, mask=image.split()[3])
                flat.save(out, "PNG", optimize=True)
            else:
                image.save(out, "PNG", optimize=True)


DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

LOGO = ROOT / "outils/icone-vitrine.webp"


def logo_vitrine() -> None:
    """L'icône du lanceur (Android, iOS, vitrine) : le logo peint choisi pour la vitrine, en pleine icône.

    Sur Android, il remplit tout le premier plan adaptatif (108 dp) : le lanceur n'en montre que le centre.
    """
    logo = Image.open(LOGO).convert("RGB")
    for name, k in DENSITIES.items():
        out = RES / f"mipmap-{name}/ic_launcher_foreground.webp"
        logo.resize((round(108 * k),) * 2, Image.LANCZOS).save(out, "WEBP", quality=92, method=6)
    logo.resize((1024, 1024), Image.LANCZOS).save(IOS / "AppIcon.appiconset/AppIcon-512@2x.png", "PNG", optimize=True)
    for size in (512, 48):
        logo.resize((size, size), Image.LANCZOS).save(VITRINE / f"icone-{size}.png", "PNG", optimize=True)


if __name__ == "__main__":
    jobs = []
    for name, k in DENSITIES.items():
        jobs.append((demarrage(), round(288 * k), RES / f"drawable-{name}/splash_icon.webp"))
    for i, size in enumerate((200, 400, 600), start=1):
        jobs.append((svg(pose(0.9)), size, IOS / f"Splash.imageset/splash-{i}x.png"))
    rendre(jobs)
    logo_vitrine()
    print(f"{len(jobs)} images écrites")
