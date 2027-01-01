"""Draws docs/downloads.svg (the workflow keeps it on the stats branch): every release's APK downloads added up, in Sentinel's own fonts, as paths so it looks the same everywhere."""
import json, sys
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont

FONTS = 'app/src/main/res/font/'
BIG, SMALL = TTFont(FONTS + 'archivo_black.ttf'), TTFont(FONTS + 'chakra_petch_medium.ttf')

def text(font, s, x, y, size, spacing=0.0, anchor='start'):
    """The string as one path, its baseline at y; returns the path and its width."""
    glyphs, cmap, k = font.getGlyphSet(), font.getBestCmap(), size / font['head'].unitsPerEm
    names = [cmap[ord(c)] for c in s]
    width = sum(glyphs[n].width * k + spacing for n in names) - spacing
    x -= {'start': 0, 'middle': width / 2, 'end': width}[anchor]
    pen = SVGPathPen(glyphs)
    for n in names:
        glyphs[n].draw(TransformPen(pen, (k, 0, 0, -k, x, y)))
        x += glyphs[n].width * k + spacing
    return pen.getCommands(), width

releases = json.load(sys.stdin)
total = sum(a['download_count'] for r in releases for a in r['assets'] if a['name'].endswith('.apk'))
stable = next((r['tag_name'] for r in releases if not r['prerelease'] and not r['draft']), '')

W, H = 640, 248
label, _ = text(SMALL, 'TOTAL DOWNLOADS', 40, 62, 15, 4.5)
number, _ = text(BIG, f'{total:,}', 36, 158, 92, -1)
foot, _ = text(SMALL, f'{stable.upper()} · {len(releases)} RELEASES', 40, 222, 14, 3)
hatch = ''.join(f'M{40 + i * 7} 198l4 -8' for i in range(80))

svg = f'''<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}" role="img" aria-label="{total:,} total downloads">
<rect x="1" y="1" width="{W - 2}" height="{H - 2}" rx="26" fill="#0a0a0b" stroke="#2a2a2e" stroke-width="2"/>
<path d="{label}" fill="#8a8a8a"/><path d="{number}" fill="#fbfaf2"/>
<path d="{hatch}" stroke="#fbfaf2" stroke-width="2" clip-path="url(#line)"/>
<clipPath id="line"><rect x="40" y="188" width="{W - 80}" height="12"/></clipPath>
<path d="{foot}" fill="#8a8a8a"/>
</svg>
'''
open('docs/downloads.svg', 'w').write(svg)
print(total)
