"""A balança do largo: o estrado em que o galeto sobe, a coluna com o quadrinho do último recorde e o mostrador, de crista em cima.

    python3 ferramentas/gerar_balanca.py                 grava tudo
    python3 ferramentas/gerar_balanca.py --ver FOLHA.png só desenha a folha de conferência

O modelo mora no bloco do estrado e cobre também os dois da coluna. O tampo do estrado e o ponteiro se mexem: quem os desenha é
client/balanca/BalancaRenderer.java, com a textura entity/balanca.png, que também sai daqui. Se mudar de lugar o meio do mostrador, o
quadrinho ou o tampo, mude lá também (BalancaTest confere).
"""
import json
import math
import sys

import numpy as np
from PIL import Image

import render_geo
from gente import RECURSOS, tom
from gerar_bancas import FERRO, LATAO
from gerar_postos import CLARA, CREME, ESCURA, MADEIRA, VERMELHO
from moveis import Movel, faces_do_bloco

ESMALTE, OURO = "#A3322B", "#E3B04B"
TINTA = "#3A2418"
# o meio do mostrador e do quadrinho, contados do meio do bloco do estrado; o alto do tampo, vazio
MOSTRADOR, QUADRINHO, TAMPO = (16, 22.5), (16, 10.5), 6


def filete(q, lados, fora=1):
    """Um fio dourado a um passo da beira, como em máquina antiga de armazém."""
    for lado in lados:
        w, h = q.medida(lado)
        for x in range(fora, w - fora):
            for y in range(fora, h - fora):
                if x in (fora, w - 1 - fora) or y in (fora, h - 1 - fora):
                    q.ponto(lado, x, y, tom(OURO, 0.08 if (x + y) % 2 else -0.08))


def roda(q, lado, raio, cor, cx, cy):
    w, h = q.medida(lado)
    for x in range(w):
        for y in range(h):
            if math.hypot(x + 0.5 - cx, y + 0.5 - cy) <= raio:
                q.ponto(lado, x, y, tom(cor, 0.05 if (x + y) % 2 else 0))


def balanca(inteira=False):
    """inteira: com o tampo e o ponteiro parados no lugar, para o desenho do item."""
    m = Movel("item" if inteira else "balanca")
    # o pé, de madeira com cantoneiras de ferro
    q = m.peca((-8, 0, -7), (16, 2, 14), "pe").pintar(MADEIRA, "madeira")
    for lado in ("frente", "tras", "esquerda", "direita"):
        w, _ = q.medida(lado)
        for y in range(2):
            for x in (0, 1, w - 2, w - 1):
                q.ponto(lado, x, y, tom(FERRO, 0.12 if x in (1, w - 2) else -0.1))
    m.peca((-6, 2, -5), (12, 1, 10), "caixa").pintar(FERRO, "metal")
    # o braço que leva o peso até a coluna
    m.peca((7, 0, -2), (4, 2, 4), "braco", -0.05).pintar(FERRO, "metal")
    q = m.peca((10, 0, -4), (12, 2, 8), "sapata").pintar(ESMALTE, "metal")
    filete(q, ("cima",))
    q = m.peca((13, 2, -2), (6, 14, 4), "coluna").pintar(ESMALTE, "metal")
    filete(q, ("tras", "esquerda", "direita"))
    # o quadrinho do último recorde: fundo creme, quem desenha nele é o jogo
    q = m.peca((9, 6, -3), (14, 9, 1), "quadrinho").pintar(CREME, "liso")
    for lado in ("frente", "tras"):
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(h):
                if x in (0, w - 1) or y in (0, h - 1):
                    q.ponto(lado, x, y, tom(ESCURA, 0.1 if (x + y) % 2 else -0.05))
    # o mostrador: aro de latão em três caixas, a de fora mais funda, e a cara redonda por cima
    cx, cy = MOSTRADOR
    for i, (l, a) in enumerate(((13, 7), (11, 11), (7, 13))):
        m.peca((cx - l / 2, cy - a / 2, -2), (l, a, 4), f"aro{i}", -0.03 * i).pintar(LATAO, "metal")
    q = m.peca((cx - 6.5, cy - 6.5, -2.15), (13, 13, 0), "cara")
    roda(q, "frente", 6.4, tom(LATAO, 0.22), 6.5, 6.5), roda(q, "frente", 5.5, tom(CREME, 0.12), 6.5, 6.5)
    for i in range(10): # um risco por quilo; o do zero, em cima, é vermelho, e o dos cinco, embaixo, mais escuro
        a = math.tau * i / 10
        q.ponto("frente", int(6.5 + math.sin(a) * 4.7), int(6.5 - math.cos(a) * 4.7), VERMELHO if i == 0 else TINTA if i == 5 else "#8C6A4E")
    # a crista
    for i, (x, h) in enumerate(((-3, 2), (-1, 3), (1, 2))):
        m.peca((cx + x, cy + 6, -1), (2, h, 2), f"crista{i}", -0.02 * i).pintar(VERMELHO, "liso")
    if inteira:
        q = m.peca((-7, TAMPO - 1, -7), (14, 1, 14), "tampo").pintar(tom(OURO, -0.05), "metal")
        for x in range(14):
            for y in range(14):
                q.ponto("cima", x, y, _do_tampo(x, y))
        m.peca((-2, TAMPO - 3, -2), (4, 2, 4), "mola").pintar(LATAO, "metal")
        m.peca((cx - 0.5, cy, -3.2), (1, 5, 1), "ponteiro").pintar(VERMELHO, "liso"), m.peca((cx - 1, cy - 1, -3.3), (2, 2, 1), "eixo").pintar(ESCURA, "liso")
    return m


def _do_tampo(x, y):
    """Tábuas com friso, numa moldura de ferro."""
    fora = min(x, y, 13 - x, 13 - y)
    if fora < 2:
        return tom(FERRO, -0.18 if fora else 0.2)
    return tom(MADEIRA, -0.35) if x % 3 == 2 else CLARA if (x // 3) % 2 else MADEIRA


def movel():
    """A textura do que se mexe, 64 x 32: o tampo (14 x 1 x 14), a mola (4 x 2 x 4) embaixo dele, o ponteiro (1 x 5 x 1) e o eixo (2 x 2 x 1)."""
    im = Image.new("RGBA", (64, 32))
    r = np.random.default_rng(7)

    def ret(x0, y0, w, h, cor, k=0.05):
        for x in range(w):
            for y in range(h):
                im.putpixel((x0 + x, y0 + y), _rgba(tom(cor(x, y) if callable(cor) else cor, float(r.uniform(-k, k)))))

    # cada caixa no desenho de sempre do Minecraft: em cima as faces de cima e de baixo, na linha seguinte os quatro lados
    ret(0, 0, 56, 14, FERRO), ret(14, 0, 14, 14, _do_tampo), ret(0, 14, 56, 1, OURO)
    ret(0, 16, 16, 6, LATAO), ret(18, 16, 4, 6, VERMELHO, 0.02), ret(24, 16, 6, 3, ESCURA, 0.02)
    return im


def _rgba(cor):
    c = cor.lstrip("#") if isinstance(cor, str) else None
    return (int(c[0:2], 16), int(c[2:4], 16), int(c[4:6], 16), 255) if c else (*(int(v) for v in cor[:3]), 255)


def _escrever(onde, dado):
    onde.parent.mkdir(parents=True, exist_ok=True)
    onde.write_text(json.dumps(dado, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")


def _na_mao(modelo):
    """Ela tem dois blocos de lado e de altura: no inventário e na mão encolhe, com o meio dela no meio da casa."""
    meio = np.array([-8.0, 8.0, 0.0])

    def jeito(giro, escala, sobe=(0, 0, 0)):
        anda = -escala * (render_geo.rot(giro[0], 0, 0) @ render_geo.rot(0, giro[1], 0) @ render_geo.rot(0, 0, giro[2]) @ meio) + sobe
        return {"rotation": list(giro), "translation": [round(float(v), 2) for v in anda], "scale": [escala] * 3}

    modelo["display"] = {"gui": jeito((18, 208, 0), 0.42), "ground": jeito((0, 0, 0), 0.25, (0, 3, 0)), "fixed": jeito((0, 0, 0), 0.4),
        "firstperson_righthand": jeito((0, 200, 0), 0.3, (0, 2, 0)), "thirdperson_righthand": jeito((75, 45, 0), 0.25, (0, 2.5, 0))}
    return modelo


def gravar():
    balanca().salvar_bloco("balanca")
    inteira = balanca(True).salvar_bloco("balanca")
    _escrever(RECURSOS / "models/block/balanca/item.json", _na_mao(inteira.bloco("galetocraft:block/balanca/item")))
    v = {}
    for lado, y in {"north": 0, "east": 90, "south": 180, "west": 270}.items():
        for parte in range(3):
            v[f"facing={lado},parte={parte}"] = {"model": "galetocraft:block/balanca/" + ("vazio" if parte else "balanca"), **({"y": y} if y and not parte else {})}
    _escrever(RECURSOS / "blockstates/balanca.json", {"variants": v})
    _escrever(RECURSOS / "models/block/balanca/vazio.json", {"textures": {"particle": "minecraft:block/dark_oak_planks"}})
    _escrever(RECURSOS / "items/balanca.json", {"model": {"type": "minecraft:model", "model": "galetocraft:block/balanca/item"}})
    movel().save(RECURSOS / "textures/entity/balanca.png")
    print("balança gravada")


def ver(saida):
    m, fundo = balanca(True), (150, 176, 140)
    faces, tex = faces_do_bloco(m.bloco("x"), m.lado), np.asarray(m.img).astype(np.float32)
    ims = [render_geo.desenhar(faces, tex, y, p, 14, fundo) for y, p in ((0, 0), (28, -24), (-32, -20), (180, -16), (90, -4))]
    alt = max(i.height for i in ims)
    folha, x = Image.new("RGB", (sum(i.width for i in ims) + 40, alt + 240), fundo), 0
    for i in ims:
        folha.paste(i, (x, alt - i.height))
        x += i.width + 8
    t = movel().resize((64 * 7, 32 * 7), Image.NEAREST)
    folha.paste(t, (0, alt + 8), t)
    folha.save(saida)
    print(saida, folha.size)


if __name__ == "__main__":
    ver(sys.argv[2]) if sys.argv[1:2] == ["--ver"] else gravar()
