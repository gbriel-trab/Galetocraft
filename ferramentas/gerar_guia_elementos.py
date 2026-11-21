"""Gera a textura do guia de vantagens elementais (arte do dono) para a aba Começo do Galetário.

Entrada: modelos/referencias_jogo/guia_vantagens_elementais.png (arte completa, 2160×2700).
Saída:   galetocraft/src/main/resources/assets/galetocraft/textures/gui/guia_elementos.png
         (só o quadro escuro com o círculo de elementos, cantos chanfrados transparentes) + .mcmeta com blur.
Uso: python -I -X utf8 ferramentas/gerar_guia_elementos.py
"""
import json
from pathlib import Path
from PIL import Image, ImageDraw

RAIZ = Path(__file__).resolve().parent.parent
ARTE = RAIZ / "modelos/referencias_jogo/guia_vantagens_elementais.png"
SAIDA = RAIZ / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/guia_elementos.png"
QUADRO = (60, 392, 2101, 2277)  # o quadro escuro na arte original
LARGURA = 1024

im = Image.open(ARTE).convert("RGBA").crop(QUADRO)
# cantos chanfrados: o creme de fora do quadro vira transparente (preenchimento a partir dos 4 cantos)
for canto in ((0, 0), (im.width - 1, 0), (0, im.height - 1), (im.width - 1, im.height - 1)):
    ImageDraw.floodfill(im, canto, (0, 0, 0, 0), thresh=40)
altura = round(im.height * LARGURA / im.width)
guia = im.convert("RGBa").resize((LARGURA, altura), Image.LANCZOS).convert("RGBA")
SAIDA.parent.mkdir(parents=True, exist_ok=True)
guia.save(SAIDA, optimize=True)
SAIDA.with_name(SAIDA.name + ".mcmeta").write_text(json.dumps({"texture": {"blur": True}}) + "\n", encoding="utf-8")
print("guia", im.size, "->", guia.size)
