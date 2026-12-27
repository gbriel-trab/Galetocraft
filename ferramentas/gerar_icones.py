"""Gera os ícones dos galetos para o jogo a partir das artes oficiais do dono.

Entrada: modelos/referencias_jogo/icones/<id>.png (arte oficial, fundo transparente).
Saída:   galetocraft/src/main/resources/assets/galetocraft/textures/gui/icone/<id>.png (128×128)
         + <id>.png.mcmeta com blur (suaviza ao reduzir na tela).
Uso: python -I -X utf8 ferramentas/gerar_icones.py
"""
import json
from pathlib import Path
from PIL import Image

RAIZ = Path(__file__).resolve().parent.parent
ENTRADA = RAIZ / "modelos/referencias_jogo/icones"
SAIDA = RAIZ / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/icone"
LADO = 128

SAIDA.mkdir(parents=True, exist_ok=True)
for arte in sorted(ENTRADA.glob("*.png")):
    im = Image.open(arte).convert("RGBA")
    im = im.crop(im.getchannel("A").getbbox())
    # quadrado centrado, com a arte encostando na maior dimensão
    q = max(im.size)
    fundo = Image.new("RGBA", (q, q), (0, 0, 0, 0))
    fundo.paste(im, ((q - im.width) // 2, (q - im.height) // 2))
    # reduz com alfa pré-multiplicado para não escurecer as bordas
    icone = fundo.convert("RGBa").resize((LADO, LADO), Image.LANCZOS).convert("RGBA")
    icone.save(SAIDA / arte.name, optimize=True)
    (SAIDA / (arte.name + ".mcmeta")).write_text(json.dumps({"texture": {"blur": True}}) + "\n", encoding="utf-8")
    print(arte.stem, im.size, "->", LADO)
