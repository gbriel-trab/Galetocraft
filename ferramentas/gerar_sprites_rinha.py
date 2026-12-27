"""Sprites em pixel art da Rinha com cara de terreiro (pedido do dono, 21/11: mais originalidade).

Saída: galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/rinha/
  tabua.png           tábuas de madeira com veio, frestas e pregos (nine-slice, borda 6) — cartões e painel
  tabua_vermelha.png  a mesma tábua pintada de vermelho, gasta nas bordas — cartão do adversário
  placa.png / placa_sobre.png / placa_off.png   placas dos botões (nine-slice, borda 3)
  plumagem.png        as penas do pano (ladrilho de 8 × 10 que se repete), só a borda clara e a sombra, por cima da cor
Uso: python -I -X utf8 ferramentas/gerar_sprites_rinha.py
"""
import json
import random
from pathlib import Path
from PIL import Image

SAIDA = Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/rinha"
SAIDA.mkdir(parents=True, exist_ok=True)
rnd = random.Random(11)


def ajuste(c, v):
    return tuple(max(0, min(255, x + v)) for x in c[:3]) + (255,)


def nine_slice(nome, im, borda):
    im.save(SAIDA / f"{nome}.png")
    meta = {"gui": {"scaling": {"type": "nine_slice", "width": im.width, "height": im.height, "border": borda}}}
    (SAIDA / f"{nome}.png.mcmeta").write_text(json.dumps(meta) + "\n", encoding="utf-8")


def tabua(base, fresta, contorno, luz, pintura_gasta=None):
    L = 32
    im = Image.new("RGBA", (L, L))
    # veio: cada tábua (10 px de altura) com listras horizontais suaves que se repetem a cada 20 px
    veio = [rnd.randint(-6, 6) for _ in range(L)]
    for y in range(L):
        faixa = ((y - 6) % 10)
        for x in range(L):
            v = veio[(x // 3 + y * 7) % L] // 2 + (3 if faixa in (1, 2) else 0) + rnd.randint(-2, 2)
            if faixa == 9:
                im.putpixel((x, y), fresta + (255,))
            else:
                im.putpixel((x, y), ajuste(base, v))
    if pintura_gasta:
        # madeira aparecendo onde a tinta gastou (só nas beiradas e em pontos)
        for _ in range(26):
            x, y = rnd.randint(0, L - 1), rnd.randint(0, L - 1)
            if x < 6 or x > L - 7 or y < 6 or y > L - 7 or rnd.random() < 0.25:
                im.putpixel((x, y), ajuste(pintura_gasta, rnd.randint(-8, 8)))
    for i in range(L):
        for (x, y) in ((i, 0), (i, L - 1), (0, i), (L - 1, i)):
            im.putpixel((x, y), contorno + (255,))
        im.putpixel((i, 1), luz + (255,))
        im.putpixel((1, i) if i > 0 else (1, 1), ajuste(base, 10))
        im.putpixel((i, L - 2), ajuste(base, -22))
        im.putpixel((L - 2, i), ajuste(base, -16))
    # pregos de ferro nos cantos
    for (cx, cy) in ((3, 3), (L - 4, 3), (3, L - 4), (L - 4, L - 4)):
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                im.putpixel((cx + dx, cy + dy), (54, 50, 48, 255) if abs(dx) + abs(dy) < 2 else (80, 60, 44, 255))
        im.putpixel((cx - 1, cy - 1), (150, 146, 140, 255))
        im.putpixel((cx, cy), (110, 106, 100, 255))
    return im


nine_slice("tabua", tabua((84, 54, 32), (44, 26, 14), (26, 14, 8), (128, 90, 58)), 6)
nine_slice("tabua_vermelha", tabua((128, 34, 28), (70, 16, 14), (36, 10, 8), (176, 70, 56), pintura_gasta=(96, 62, 38)), 6)


def placa(base, borda, luz, sombra):
    L = 16
    im = Image.new("RGBA", (L, L))
    for y in range(L):
        for x in range(L):
            im.putpixel((x, y), ajuste(base, rnd.randint(-3, 3) + (2 if (y % 5) == 1 else 0)))
    for i in range(L):
        im.putpixel((i, 1), luz + (255,))
        im.putpixel((1, i), luz + (255,))
        im.putpixel((i, L - 2), sombra + (255,))
        im.putpixel((L - 2, i), sombra + (255,))
        for (x, y) in ((i, 0), (i, L - 1), (0, i), (L - 1, i)):
            im.putpixel((x, y), borda + (255,))
    for (x, y) in ((0, 0), (L - 1, 0), (0, L - 1), (L - 1, L - 1)):
        im.putpixel((x, y), (0, 0, 0, 0))
    return im


nine_slice("placa", placa((104, 70, 42), (34, 20, 10), (140, 100, 64), (70, 44, 24)), 3)
nine_slice("placa_sobre", placa((134, 92, 54), (255, 194, 61), (180, 134, 84), (92, 60, 32)), 3)
nine_slice("placa_off", placa((70, 52, 38), (34, 24, 16), (88, 68, 50), (52, 38, 26)), 3)


def plumagem():
    """Duas fileiras desencontradas de penas em "U": a borda de baixo clareia a cor do pano em 22%, e o traço de cima dela
    escurece 14%. O resto é transparente: a cor do pano vem de quem desenha."""
    fundo = (2, 3, 4, 4, 4, 4, 3, 2)
    im = Image.new("RGBA", (8, 10), (0, 0, 0, 0))
    for fileira, desloca in ((0, 0), (5, 4)):
        for k, y in enumerate(fundo):
            im.putpixel(((k + desloca) % 8, fileira + y), (255, 240, 208, round(255 * 0.22)))
            im.putpixel(((k + desloca) % 8, fileira + y - 1), (0, 0, 0, round(255 * 0.14)))
    return im


pano = plumagem()
pano.save(SAIDA / "plumagem.png")
(SAIDA / "plumagem.png.mcmeta").write_text(json.dumps({"gui": {"scaling": {"type": "tile", "width": pano.width, "height": pano.height}}}) + "\n", encoding="utf-8")
print("sprites da Rinha:", sorted(p.name for p in SAIDA.glob("*a*.png") if p.name.startswith(("tabua", "placa", "plumagem"))))
