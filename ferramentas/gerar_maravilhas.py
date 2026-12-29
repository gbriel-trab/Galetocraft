"""As maravilhas do mapa: construções soltas, uma de cada vez, longe de qualquer vila, para quem anda dar de cara com elas.

Uso: python3 ferramentas/gerar_maravilhas.py                       (escreve as peças e a geração do mundo em src/main/resources/data/galetocraft)
     python3 ferramentas/gerar_maravilhas.py ver <pasta> [nome…]   (só desenha, para olhar sem abrir o jogo)

A camada `chao` de cada peça é a do bloco de grama; o que fica embaixo dela é buraco. A frente olha para o norte (z = 0).
"""
import json
import math
import random
import sys
from pathlib import Path

from vilas import desenho as D
from vilas.kit import acaso, bau, bola, mistura
from vilas.pecas import GIRO, PASSO, Peca

DADOS = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/data/galetocraft"
BAU = "galetocraft:chests/maravilha"
NINHO = "galetocraft:ninho_do_mato[cheio=true]"
PEDRA = mistura("cobblestone*3|stone_bricks*3|mossy_cobblestone*2|mossy_stone_bricks*2|andesite")
MUSGO = mistura("mossy_cobblestone*3|mossy_stone_bricks*3|stone_bricks*2|cobblestone|moss_block")
PALHA = mistura("hay_block[axis=x]*3|hay_block[axis=z]*3|hay_block[axis=y]")
GALHO = mistura("oak_wood*3|spruce_wood*3|stripped_oak_wood*2|stripped_spruce_wood*2|dark_oak_wood|hay_block[axis=x]*2|hay_block[axis=z]*2")


def ovo(p, cx, y, cz, r, alto, casca, dentro=None, ate=9e9, semente=0):
    """Um ovo em pé: mais gordo embaixo. dentro: o que vai no oco (None = maciço); ate: a casca acaba nesta altura, quebrada."""
    for x in range(int(cx - r - 1), int(cx + r + 2)):
        for z in range(int(cz - r - 1), int(cz + r + 2)):
            for h in range(alto + 1):
                t = (h + .5) / (alto + 1)
                raio = r * math.sin(math.pi * t ** .8) ** .62
                d = math.hypot(x - cx, z - cz)
                if d > raio + .15 or h > ate + (acaso(x, 0, z, semente) * 3 - 1):
                    continue
                t2, t3 = (h - .5) / (alto + 1), (h + 1.5) / (alto + 1)
                fora = d > raio - .95 or any(not 0 < k < 1 or d > r * math.sin(math.pi * k ** .8) ** .62 for k in (t2, t3))
                b = casca if fora else dentro
                if b is not None and p.dentro(x, y + h, z):
                    p.por(x, y + h, z, b)


def labirinto():
    """Um labirinto de cerca viva, com o cata-vento e o baú no meio."""
    n, r = 9, random.Random(24)
    t = 2 * n + 1
    p = Peca(t, 9, t)
    p.encher((0, 0, 0), (t - 1, 0, t - 1), mistura("grass_block*4|podzol|coarse_dirt*2|dirt_path*4"))
    viva = mistura("oak_leaves[persistent=true]*6|flowering_azalea_leaves[persistent=true]|azalea_leaves[persistent=true]*3")
    parede = {(x, z) for x in range(t) for z in range(t) if x % 2 == 0 or z % 2 == 0}
    vistos, pilha = {(4, 0)}, [(4, 0)]
    while pilha:
        a, b = pilha[-1]
        op = [(a + dx, b + dz) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)) if 0 <= a + dx < n and 0 <= b + dz < n and (a + dx, b + dz) not in vistos]
        if not op:
            pilha.pop()
            continue
        c, d = r.choice(op)
        parede.discard((a + c + 1, b + d + 1))
        vistos.add((c, d))
        pilha.append((c, d))
    meio = t // 2
    parede -= {(x, z) for x in range(meio - 2, meio + 3) for z in range(meio - 2, meio + 3)}
    parede.discard((meio, 0))
    for x, z in parede:
        p.encher((x, 1, z), (x, 3, z), viva)
    for x, z in ((0, 0), (0, t - 1), (t - 1, 0), (t - 1, t - 1), (meio - 2, 0), (meio + 2, 0)):
        p.encher((x, 1, z), (x, 3, z), PALHA).por(x, 4, z, "jack_o_lantern[facing=north]")
    p.encher((meio - 2, 0, meio - 2), (meio + 2, 0, meio + 2), "dirt_path")
    p.encher((meio - 1, 1, meio - 1), (meio + 1, 1, meio + 1), PALHA).encher((meio, 2, meio), (meio, 5, meio), "stripped_oak_log[axis=y]")
    p.por(meio, 6, meio, "hay_block[axis=y]").por(meio, 7, meio, "galetocraft:galo_do_telhado")
    bau(p, meio, 2, meio - 1, "north", BAU)
    p.por(meio + 1, 2, meio, "jack_o_lantern[facing=east]").por(meio - 1, 2, meio, "jack_o_lantern[facing=west]").por(meio, 2, meio + 1, NINHO)
    p.limpar((0, 1, 0), (t - 1, 8, t - 1))
    return p


def ninho():
    """O ninho gigante em cima de um toco: três ovos do tamanho de uma casa, um deles já aberto."""
    p = Peca(21, 22, 21)
    c = 10
    for y in range(0, 9):
        r = 4.4 - .12 * y + (1.6 if y < 2 else 0)
        for x in range(21):
            for z in range(21):
                d, a = math.hypot(x - c, z - c), math.atan2(z - c, x - c)
                if d <= r + .5 * math.sin(a * 5):
                    p.por(x, y, z, "dark_oak_wood" if d > r - 1.3 else "stripped_dark_oak_wood")
    for x in range(21):
        for z in range(21):
            d = math.hypot(x - c, z - c) + (acaso(x, 3, z) - .5) * .9
            if d > 9.6:
                continue
            baixo = 7 + (d > 5) + (d > 7.2)
            alto = 8 + max(0, (d - 5.4)) * 1.3 - max(0, d - 8.2) * 2.2
            for y in range(baixo, int(alto) + 1):
                p.por(x, y, z, GALHO if d > 5 else PALHA)
    for x, y, z, eixo in ((0, 10, 8, "x"), (19, 11, 13, "x"), (7, 11, 0, "z"), (13, 10, 19, "z"), (2, 11, 15, "z"), (17, 11, 4, "x")):     # galhos que espetam para fora
        for k in range(2):
            p.por(x + (k if eixo == "x" else 0), y, z + (k if eixo == "z" else 0), "spruce_wood[axis=%s]" % eixo)
    casca = mistura("white_terracotta*7|calcite*2|orange_terracotta")
    azul = mistura("light_blue_terracotta|diorite*6|calcite*3")
    ovo(p, 7, 9, 8, 2.6, 6, casca, semente=1)
    ovo(p, 13, 9, 9, 2.6, 6, azul, semente=2)
    ovo(p, 10, 9, 13.5, 2.9, 7, casca, dentro="air", ate=4, semente=3)
    bau(p, 10, 10, 13, "north", BAU)
    p.por(10, 9, 13, "hay_block[axis=y]")
    for q in ((10, 9, 7), (9, 9, 10), (13, 9, 12)):
        if p.ver(*q) is None or p.ver(*q)[0] == "minecraft:air":
            p.por(*q, NINHO)
    for y in range(1, 11):                                                      # a escada, com um corte na beira do ninho
        z = 5
        while z > 0 and p.ver(10, y, z) is not None:
            z -= 1
        p.encher((10, y, 4), (10, y, 5), "dark_oak_wood")
        for k in range(0, 4):
            p.por(10, y, k, "air")
        p.por(10, y, 3, "ladder[facing=north]")
    for x in (9, 11):
        p.encher((x, 7, 3), (x, 10, 3), "spruce_wood[axis=y]").por(x, 11, 3, "lantern")
    p.encher((10, 11, 2), (10, 13, 5), "air")
    return p


def cabeca():
    """Uma cabeça de galo de pedra, do tamanho de uma casa, com o resto do corpo debaixo da terra. Entra-se pelo bico."""
    p = Peca(15, 17, 19)
    cx, cz = 7, 11
    for x in range(15):
        for y in range(0, 14):
            for z in range(4, 19):
                f = ((x - cx) / 5.6) ** 2 + ((y - 4.6) / 6.6) ** 2 + ((z - cz) / 6) ** 2
                g = ((x - cx) / 4.2) ** 2 + ((y - 3.6) / 4.6) ** 2 + ((z - cz) / 4.6) ** 2
                if f <= 1:
                    p.por(x, y, z, MUSGO if g > 1 or y == 0 else "air")
    for i, h in enumerate((2, 4, 5, 4, 3, 2)):                                  # a crista
        for x in (6, 7, 8) if i in (1, 2, 3) else (7,):
            p.encher((x, 10, 5 + i * 2), (x, 10 + h - (x != 7) * 2, 6 + i * 2), mistura("red_terracotta*4|terracotta|red_nether_bricks", 4))
    for z in range(0, 6):                                                       # o bico aberto: a parte de cima e a de baixo
        w = 1 + z // 2
        p.encher((cx - w, 5, z), (cx + w, 5 + z // 3, z), mistura("yellow_terracotta*4|orange_terracotta|cut_sandstone"))
        if z > 0:
            p.encher((cx - w + 1, 0, z), (cx + w - 1, 0, z), "yellow_terracotta")
    p.encher((6, 1, 0), (8, 3, 8), "air")
    p.encher((6, 1, 2), (6, 1, 2), "air").encher((5, 1, 4), (5, 3, 6), "yellow_terracotta").encher((9, 1, 4), (9, 3, 6), "yellow_terracotta")
    p.encher((6, 4, 1), (8, 4, 8), "air")
    for lado, x in ((-1, 1), (1, 13)):                                          # os olhos, e a barbela embaixo
        for dy in range(-1, 2):
            for dz in range(-1, 2):
                xx = x
                while p.ver(xx, 7 + dy, 8 + dz) is None:
                    xx -= lado
                p.por(xx, 7 + dy, 8 + dz, "black_concrete" if dy == dz == 0 else "white_concrete" if (dy, dz) == (1, -1) else "smooth_quartz")
        p.encher((cx + lado * 3, 0, 3), (cx + lado * 3, 3, 4), "red_terracotta")
    p.encher((4, 0, 8), (10, 0, 14), mistura("mossy_stone_bricks*2|stone_bricks*2|moss_block"))
    bau(p, 7, 1, 14, "north", BAU)
    p.por(5, 1, 13, NINHO).por(9, 1, 13, NINHO).por(4, 1, 11, "lantern").por(10, 1, 11, "lantern")
    for x, y, z in ((1, 6, 12), (13, 5, 13), (2, 9, 12), (12, 9, 13)):
        if p.dentro(x, y, z) and p.ver(x, y, z) is None:
            p.por(x, y, z, "vine[%s=true]" % ("east" if x < 7 else "west"))
    return p


def balao():
    """O balão-galo: a cabeça de um galo de lã flutuando, preso ao cesto por correntes."""
    p = Peca(17, 28, 19)
    cx, cy, cz = 8, 18, 10
    cores = ("red_wool", "white_wool", "yellow_wool", "white_wool")
    for x in range(17):
        for y in range(9, 26):
            for z in range(19):
                dy = (y - cy) / (7.2 if y > cy else 8.6)
                r = math.sqrt(((x - cx) / 7.2) ** 2 + dy ** 2 + ((z - cz) / 7.2) ** 2)
                if .86 < r <= 1:
                    a = (math.atan2(z - cz, x - cx) / (2 * math.pi) + .5 + 1 / 32) % 1
                    p.por(x, y, z, cores[int(a * 16) % 4])
    for i, h in enumerate((1, 2, 1, 2, 1)):                                     # crista
        p.encher((cx - 1, 25, 4 + i * 2), (cx + 1, 25, 5 + i * 2), "red_wool").encher((cx, 26, 4 + i * 2), (cx, 25 + h, 5 + i * 2), "red_wool")
    for k, w in ((3, 2), (2, 2), (1, 1), (0, 0)):                               # bico
        p.encher((cx - w, 17 - (w > 0), k), (cx + w, 17 + (w > 1), k), "orange_wool")
    for x in (cx - 1, cx + 1):
        p.encher((x, 13, 3), (x, 15, 3), "red_wool")
    for lado in (-1, 1):                                                        # olhos
        for x, y in ((3, 20), (4, 20), (3, 21), (4, 21)):
            z = 0
            while p.ver(cx + lado * x, y, z) is None:
                z += 1
            p.por(cx + lado * x, y, z, "black_wool" if (x, y) != (3, 21) else "white_wool")
    cesto = "stripped_spruce_wood[axis=x]"
    p.encher((cx - 2, 1, cz - 2), (cx + 2, 1, cz + 2), "spruce_planks").paredes((cx - 2, 2, cz - 2), (cx + 2, 2, cz + 2), "bamboo_mosaic")
    p.paredes((cx - 2, 3, cz - 2), (cx + 2, 3, cz + 2), "spruce_fence").encher((cx, 2, cz - 2), (cx, 3, cz - 2), "air")
    p.por(cx, 1, cz - 3, "spruce_stairs[facing=south]")
    for x in (cx - 2, cx + 2):
        for z in (cz - 2, cz + 2):
            p.encher((x, 2, z), (x, 3, z), cesto.replace("x]", "y]"))
            p.encher((x, 4, z), (x, 11, z), "iron_chain[axis=y]")
    p.encher((cx - 1, 9, cz - 1), (cx + 1, 9, cz + 1), "air").por(cx, 9, cz, "shroomlight").por(cx, 8, cz, "iron_chain[axis=y]").por(cx, 7, cz, "lantern[hanging=true]")
    bau(p, cx + 1, 2, cz + 1, "north", BAU)
    p.por(cx - 1, 2, cz + 1, "barrel[facing=up]").por(cx - 1, 2, cz - 1, NINHO)
    return p


def moinho():
    """O moinho velho: torre de pedra e tábua, quatro pás de pano e o depósito lá em cima."""
    p = Peca(19, 23, 17)
    cx, cz = 9, 10
    for y in range(0, 14):
        r = 4.6 - y * .1
        for x in range(19):
            for z in range(17):
                d = math.hypot(x - cx, z - cz)
                if d <= r:
                    parede = d > r - 1.15
                    p.por(x, y, z, (PEDRA if y < 4 else mistura("white_terracotta*5|calcite*3|diorite")) if parede else "spruce_planks" if y in (0, 6, 12) else "air")
    for k in range(6):                                                          # o telhado em cone
        for x in range(19):
            for z in range(17):
                if math.hypot(x - cx, z - cz) <= 5.2 - k:
                    p.por(x, 14 + k, z, "dark_oak_planks" if k else mistura("dark_oak_planks|spruce_planks"))
    p.por(cx, 19, cz, "galetocraft:galo_do_telhado")
    p.encher((cx, 1, 0), (cx, 2, 6), "air").por(cx, 1, 6, "spruce_door[facing=south,half=lower]").por(cx, 2, 6, "spruce_door[facing=south,half=upper]")
    p.encher((cx, 1, 5), (cx, 2, 5), "air")
    p.encher((cx, 11, 3), (cx, 11, 6), "stripped_spruce_log[axis=z]")           # o eixo e as pás em xis
    for dx, dy in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
        for k in range(1, 8):
            p.por(cx + dx * k, 11 + dy * k, 3, "spruce_planks")
            if k > 1:
                for a in (1, 2):
                    if a < k + 1:
                        p.por(cx + dx * k - (dx * a if dx * dy > 0 else 0), 11 + dy * k - (0 if dx * dy > 0 else dy * a), 3, "white_wool" if (k + a) % 5 else "red_wool")
    for y in range(1, 13):
        p.por(cx, y, cz + 3, "ladder[facing=north]")
    for y in (8, 9):
        for x in (cx - 4, cx + 4):
            if p.ver(x, y, cz) is not None:
                p.por(x, y, cz, "glass")
    p.encher((cx - 2, 1, cz + 1), (cx - 2, 2, cz + 1), "hay_block[axis=y]").por(cx + 2, 1, cz + 1, "barrel[facing=up]").por(cx + 2, 1, cz, "composter[level=5]")
    p.por(cx - 2, 7, cz, "hay_block[axis=x]").por(cx - 2, 7, cz + 1, "hay_block[axis=x]").por(cx + 2, 7, cz, "barrel[facing=up]")
    bau(p, cx - 1, 13, cz - 1, "south", BAU)
    p.por(cx + 1, 13, cz - 1, NINHO).por(cx, 5, cz, "lantern[hanging=true]").por(cx, 11, cz, "lantern[hanging=true]")
    for x, z in ((2, 5), (3, 3), (16, 6), (15, 12), (3, 13)):
        p.por(x, 1, z, "hay_block[axis=%s]" % ("x" if x % 2 else "z"))
    return p


def mirante():
    """Uma torre de vigia alta, de toras, com o sino e a vista."""
    p = Peca(11, 24, 11)
    for x in (2, 8):
        for z in (2, 8):
            p.por(x, 0, z, PEDRA).por(x, 1, z, PEDRA).encher((x, 2, z), (x, 20, z), "stripped_spruce_log[axis=y]")
    for y in (6, 12):
        for k in range(3, 8):
            for a, b in ((k, 2), (k, 8)):
                p.por(a, y, b, "spruce_log[axis=x]").por(b, y, a, "spruce_log[axis=z]")
    for y in (5, 11):                                                           # as mãos-francesas embaixo de cada travessa
        for a, lado in ((3, "west"), (7, "east")):
            for z in (2, 8):
                p.por(a, y, z, "spruce_stairs[facing=%s,half=top]" % lado).por(z, y, a, "spruce_stairs[facing=%s,half=top]" % dict(west="north", east="south")[lado])
    p.encher((1, 16, 1), (9, 16, 9), "spruce_planks").paredes((1, 17, 1), (9, 17, 9), "spruce_fence")
    for x in (2, 8):
        for z in (2, 8):
            p.por(x, 16, z, "stripped_spruce_log[axis=y]").por(x, 17, z, "stripped_spruce_log[axis=y]")
    for k in range(5):
        p.encher((k, 20 + k // 1 - (k > 2), k), (10 - k, 20 + k - (k > 2), 10 - k), mistura("red_wool*3|white_wool", 2) if k % 2 == 0 else "red_wool")
    p.por(5, 23, 5, "galetocraft:galo_do_telhado")
    p.encher((5, 1, 7), (5, 16, 7), "ladder[facing=north]").encher((5, 1, 8), (5, 15, 8), "spruce_log[axis=y]").por(5, 16, 8, "spruce_planks")
    p.encher((5, 17, 7), (5, 18, 7), "air")
    p.por(5, 19, 5, "bell[attachment=ceiling,facing=north]")
    bau(p, 3, 17, 3, "south", BAU)
    p.por(7, 17, 3, NINHO).por(3, 17, 7, "barrel[facing=up]").por(7, 17, 7, "lantern")
    p.por(4, 1, 3, "hay_block[axis=x]").por(3, 1, 3, "hay_block[axis=z]").por(3, 2, 3, "lantern")
    return p


def acampamento():
    """Um acampamento de treinadores que foram dar uma volta: barracas, fogueira acesa e boneco de treino."""
    p = Peca(19, 7, 17)
    def barraca(x, z, giro, cor):
        q = Peca(7, 6, 6)
        for k in range(4):
            for zz in range(6):
                b = cor if zz % 2 else "white_wool"
                q.por(k, 1 + k, zz, b).por(6 - k, 1 + k, zz, b)
        q.encher((2, 1, 2), (4, 1, 4), "hay_block[axis=z]").por(3, 2, 5, "air").encher((2, 1, 5), (4, 2, 5), cor).por(3, 3, 5, cor)
        q.por(2, 1, 1, "lantern").encher((2, 1, 2), (4, 1, 2), "air").por(3, 1, 3, "%s_bed[facing=south,part=foot]" % cor[:-5]).por(3, 1, 4, "%s_bed[facing=south,part=head]" % cor[:-5])
        q.por(2, 1, 3, "barrel[facing=up]").por(4, 1, 3, "air").por(2, 1, 4, "air").por(4, 1, 4, NINHO)
        p.colar(q, x, 0, z, giro)
    barraca(1, 11, 0, "orange_wool")
    barraca(11, 11, 0, "light_blue_wool")
    barraca(0, 2, 1, "lime_wool")
    p.por(9, 1, 6, "campfire[facing=north,lit=true]")
    for x, z in ((8, 5), (9, 5), (10, 5), (8, 6), (10, 6), (8, 7), (9, 7), (10, 7), (9, 6)):
        p.por(x, 0, z, "coarse_dirt" if (x + z) % 2 else "gravel")
    for a, b, eixo in (((8, 1, 3), (10, 1, 3), "x"), ((12, 1, 5), (12, 1, 7), "z"), ((7, 1, 9), (9, 1, 9), "x")):
        p.encher(a, b, "stripped_oak_log[axis=%s]" % eixo)
    bau(p, 13, 1, 9, "north", BAU)
    p.por(14, 1, 9, "crafting_table").por(16, 1, 4, "galetocraft:boneco_terreiro[facing=west,half=lower]").por(16, 2, 4, "galetocraft:boneco_terreiro[facing=west,half=upper]")
    p.por(15, 1, 2, "hay_block[axis=x]").por(17, 1, 6, "hay_block[axis=z]")
    for x, z in ((14, 1), (18, 8)):
        p.encher((x, 1, z), (x, 2, z), "oak_fence").por(x, 3, z, "lantern")
    return p


def navio():
    """Um barco grande encalhado, longe da água, com um galo de madeira na proa. Ninguém sabe como veio parar aqui."""
    p = Peca(11, 22, 29)
    cx = 5
    tabua = mistura("spruce_planks*6|stripped_spruce_wood[axis=z]")
    casco = lambda x, y, z: "dark_oak_planks" if y in (0, 3, 6) else tabua(x, y, z)
    def meia(z, y):
        """Meia largura do casco nesta altura; negativo: não há casco."""
        t = z / 26
        w = 4.7 * math.sin(math.pi * min(1, .16 + t * .74)) ** .55
        return w * (min(1, (y + 1.2) / 4) ** .6) - (max(0, 5 - z) * .32 if y < 3 else 0)
    for z in range(3, 27):
        alto = 5 + (2 if z > 20 else 0) + (2 if z < 7 else 1 if z < 9 else 0)
        for y in range(0, alto + 1):
            w = meia(z, y)
            for x in range(11):
                d = abs(x - cx)
                if d <= w + .3:
                    fora = d > w - .75 or y == 0 or z in (3, 26) and y <= alto
                    if fora and not (y > 1 and y < 5 and z in (13, 14) and x > cx):
                        p.por(x, y, z, casco)
                    elif y == 4 or y == 0 or y == alto - 1 and z > 20 or y == alto - 1 and z < 7:
                        p.por(x, y, z, "spruce_planks")
                    else:
                        p.por(x, y, z, "air")
    for z in range(9, 21, 2):                                                   # a amurada
        for x in range(11):
            if p.ver(x, 5, z) and p.ver(x, 5, z)[0] != "minecraft:air" and p.ver(x, 6, z) is None:
                p.por(x, 6, z, "spruce_fence")
    p.encher((cx, 1, 14), (cx, 18, 14), "stripped_spruce_log[axis=y]")
    p.encher((1, 15, 14), (9, 15, 14), "stripped_spruce_log[axis=x]").encher((2, 8, 14), (8, 8, 14), "stripped_spruce_log[axis=x]")
    for y in range(9, 15):                                                      # a vela rasgada
        for x in range(2, 9):
            if acaso(x, y, 3) > (.08 if y > 11 else .3) and x != cx or y > 12:
                p.por(x, y, 13, "red_wool" if (x // 2) % 2 else "white_wool")
    p.paredes((3, 17, 12), (7, 17, 16), "spruce_fence").encher((3, 16, 12), (7, 16, 16), "spruce_planks").por(cx, 16, 13, "ladder[facing=north]")
    for y in range(5, 17):
        if y not in (15, 8):
            p.por(cx, y, 15, "ladder[facing=south]")
    for y in (8, 15, 16):
        p.por(cx, y, 15, "ladder[facing=south]")
    p.por(cx, 19, 14, "red_wool").por(cx, 19, 15, "red_wool").por(cx, 18, 15, "red_wool")
    for x, y, z, b in ((5, 6, 2, "yellow_terracotta"), (5, 7, 2, "stripped_oak_wood"), (5, 8, 2, "stripped_oak_wood"), (5, 8, 1, "stripped_oak_wood"), (5, 9, 1, "stripped_oak_wood"), (5, 9, 2, "stripped_oak_wood"),
                       (5, 8, 0, "orange_terracotta"), (5, 10, 1, "red_terracotta"), (5, 10, 2, "red_terracotta"), (4, 9, 1, "black_terracotta"), (6, 9, 1, "black_terracotta"), (5, 7, 1, "red_terracotta"),
                       (4, 7, 2, "stripped_oak_wood"), (6, 7, 2, "stripped_oak_wood")):          # a figura da proa
        p.por(x, y, z, b)
    p.encher((4, 1, 21), (6, 3, 21), "air")
    bau(p, cx, 1, 23, "north", BAU)
    bau(p, cx, 7, 24, "north", BAU)
    p.por(3, 1, 18, "barrel[facing=up]").por(3, 1, 17, "barrel[facing=north]").por(7, 1, 18, "barrel[facing=up]").por(7, 1, 10, NINHO).por(4, 1, 9, NINHO)
    p.por(cx, 3, 18, "lantern[hanging=true]").por(cx, 3, 10, "lantern[hanging=true]").por(3, 7, 23, "lantern").por(7, 7, 23, "lantern")
    p.encher((7, 1, 13), (10, 3, 14), "air")                                    # o rombo do casco: por aqui se entra
    for y in range(1, 5):
        p.por(7, y, 20, "ladder[facing=north]") if p.ver(7, y, 21) and p.ver(7, y, 21)[0] != "minecraft:air" else None
    p.encher((4, 1, 21), (6, 3, 21), "air")
    return p


def arvore():
    """Uma casa na árvore: tronco grosso, copa larga e uma varanda em volta."""
    p = Peca(21, 25, 21)
    c = 10
    for y in range(0, 17):
        r = 2.3 + (1.3 if y == 0 else .6 if y == 1 else 0)
        for x in range(21):
            for z in range(21):
                if math.hypot(x - c, z - c) <= r:
                    p.por(x, y, z, "oak_wood[axis=y]")
    for x in range(21):                                                         # a varanda
        for z in range(21):
            d = math.hypot(x - c, z - c)
            if 2.3 < d <= 7.4:
                p.por(x, 9, z, mistura("oak_planks*3|spruce_planks"))
            if 6.6 < d <= 7.4:
                p.por(x, 10, z, "oak_fence")
    for dx, dz in PASSO.values():                                               # as escoras
        for k in range(3, 7):
            p.por(c + dx * k, 5 + k // 2 + (k > 4), c + dz * k, "oak_log[axis=y]")
    p.paredes((c - 2, 10, c + 1), (c + 2, 12, c + 6), "stripped_oak_wood").encher((c - 1, 10, c + 2), (c + 1, 12, c + 5), "air")     # a casinha
    for k in range(3):
        p.encher((c - 3 + k, 13 + k, c), (c + 3 - k, 13 + k, c + 7), "red_wool" if k % 2 == 0 else "orange_wool")
    p.encher((c + 2, 10, c + 4), (c + 2, 11, c + 4), "air").por(c - 2, 11, c + 3, "glass").por(c, 11, c + 6, "glass")
    p.encher((c - 1, 10, c + 1), (c + 1, 12, c + 1), "oak_wood[axis=y]")
    bau(p, c, 10, c + 5, "north", BAU)
    p.por(c - 1, 10, c + 5, NINHO).por(c + 1, 10, c + 5, "barrel[facing=up]").por(c, 12, c + 3, "lantern[hanging=true]")
    p.encher((c, 1, c - 3), (c, 9, c - 3), "ladder[facing=north]").encher((c, 1, c - 2), (c, 9, c - 2), "oak_wood[axis=y]").encher((c, 10, c - 3), (c, 11, c - 3), "air")
    folha = mistura("oak_leaves[persistent=true]*5|azalea_leaves[persistent=true]*2|flowering_azalea_leaves[persistent=true]")
    for x, y, z, r in ((10, 20, 10, 6.5), (4, 17, 8, 4), (16, 18, 8, 4.4), (9, 18, 3, 4), (6, 19, 15, 4), (15, 19, 15, 4)):
        bola(p, x, y, z, r, r * .62, r, folha, x)
    for x, z in ((4, 7), (16, 7), (7, 4), (13, 4)):
        y = 16
        while y > 10 and p.ver(x, y, z) is None:
            y -= 1
        y = 13
        while y < 24 and p.ver(x, y, z) is None:
            y += 1
        if y < 24:
            p.por(x, y - 1, z, "lantern[hanging=true]")
    return p


def esfinge():
    """A esfinge-galo: corpo de leão deitado, cabeça de galo com pano listrado, e uma porta entre as patas."""
    p = Peca(13, 17, 25)
    cx = 6
    areia = mistura("sandstone*4|cut_sandstone*3|smooth_sandstone*4|chiseled_sandstone")
    p.encher((1, 0, 1), (11, 0, 24), "smooth_sandstone")
    for z in range(8, 24):                                                      # o corpo
        for y in range(1, 8):
            w = 4.4 - max(0, y - 4) * .8 - max(0, z - 20) * .5
            p.encher((round(cx - w), y, z), (round(cx + w), y, z), areia) if w > 0 else None
    for x in (2, 9):                                                            # as patas
        p.encher((x, 1, 1), (x + 1, 2, 9), areia).encher((x, 1, 0), (x + 1, 1, 0), "smooth_sandstone")
    p.encher((10, 1, 21), (11, 2, 23), areia).encher((11, 1, 15), (11, 1, 22), areia)
    p.encher((cx - 3, 5, 7), (cx + 3, 13, 12), areia)                           # a cabeça, o pano dos lados e atrás
    for y in range(5, 14):
        b = "blue_terracotta" if y % 2 else "yellow_terracotta"
        p.encher((cx - 4, y, 8), (cx - 4, y, 12), b).encher((cx + 4, y, 8), (cx + 4, y, 12), b).encher((cx - 3, y, 13), (cx + 3, y, 13), b)
        if y > 9:
            p.encher((cx - 3, y, 7), (cx - 3, y, 7), b).encher((cx + 3, y, 7), (cx + 3, y, 7), b)
    p.encher((cx - 3, 13, 7), (cx + 3, 13, 12), "yellow_terracotta")
    for i, h in enumerate((2, 3, 3, 2)):
        p.encher((cx, 14, 7 + i * 2), (cx, 13 + h, 7 + i * 2), "red_terracotta").por(cx, 14, 8 + i * 2 if i < 3 else 13, "red_terracotta")
    p.encher((cx - 1, 9, 5), (cx + 1, 10, 6), "orange_terracotta").encher((cx, 9, 4), (cx, 9, 4), "orange_terracotta").encher((cx, 7, 6), (cx, 8, 6), "red_terracotta")
    for x in (cx - 2, cx + 2):
        p.por(x, 11, 7, "black_terracotta").por(x, 12, 7, "white_terracotta")
    p.encher((cx - 2, 1, 10), (cx + 2, 4, 20), "air").encher((cx - 2, 0, 10), (cx + 2, 0, 20), "cut_sandstone")      # a câmara
    p.encher((cx, 1, 1), (cx, 3, 9), "air").encher((cx - 1, 1, 7), (cx - 1, 3, 8), "chiseled_sandstone").encher((cx + 1, 1, 7), (cx + 1, 3, 8), "chiseled_sandstone").encher((cx - 1, 4, 7), (cx + 1, 4, 8), "chiseled_sandstone")
    for z in (12, 16):
        for x in (cx - 2, cx + 2):
            p.encher((x, 1, z), (x, 4, z), "sandstone_wall").por(x, 3, z, "chiseled_sandstone")
        p.por(cx, 4, z, "lantern[hanging=true]")
    bau(p, cx, 1, 20, "north", BAU)
    p.por(cx - 2, 1, 20, NINHO).por(cx + 2, 1, 20, "decorated_pot").por(cx + 2, 1, 14, "decorated_pot").por(cx - 2, 1, 18, "decorated_pot")
    for x in (3, 10):
        p.por(x, 3, 3, "lantern")
    return p


def ovo_de_gelo():
    """Um ovo de gelo do tamanho de uma torre, rachado, com uma luz lá dentro."""
    p = Peca(15, 19, 15)
    c = 7
    gelo = mistura("packed_ice*6|blue_ice*3|snow_block*3")
    ovo(p, c, 0, c, 6.4, 16, gelo, dentro="air", semente=4)
    for x in range(15):
        for z in range(15):
            if math.hypot(x - c, z - c) <= 4.8:
                p.por(x, 0, z, mistura("snow_block*3|packed_ice"))
    for y, w in ((1, 1), (2, 1), (3, 1), (4, 0), (5, 1), (6, 0)):               # a rachadura por onde se entra
        o = (0, 0, 1, 1, 0, 0)[y - 1]
        p.encher((c - w + o, y, 0), (c + w + o, y, 3), "air")
    p.encher((c - 1, 1, 0), (c + 1, 2, 4), "air")
    p.encher((c - 1, 1, c), (c + 1, 1, c + 1), "blue_ice").por(c, 1, c, "sea_lantern").por(c, 2, c, "amethyst_cluster[facing=up]")
    bau(p, c, 1, c + 3, "north", BAU)
    p.por(c - 2, 1, c + 2, NINHO).por(c + 2, 1, c + 2, "powder_snow_cauldron[level=3]")
    for x, z in ((4, 4), (10, 4), (3, 8), (11, 8)):
        p.por(x, 1, z, "blue_ice")
    for x, y, z in ((c, 11, c), (c - 2, 9, c + 1), (c + 2, 10, c)):
        k = y
        while p.ver(x, k, z) and p.ver(x, k, z)[0] == "minecraft:air":
            k += 1
        p.por(x, k - 1, z, "soul_lantern[hanging=true]")
    return p


def carroca():
    """A carroça de um mascate, tombada numa valeta. A carga ficou."""
    p = Peca(13, 6, 11)
    for x in range(3, 9):                                                       # o estrado, inclinado
        y = 1 + (x > 5)
        p.encher((x, y, 4), (x, y, 7), "spruce_planks")
        p.por(x, y + 1, 7, "spruce_trapdoor[facing=south,open=true,half=bottom]")
    for x, z in ((3, 3), (8, 3), (8, 8)):                                       # as rodas
        y = 1 + (x > 5)
        p.por(x, y, z, "stripped_oak_wood").por(x, y + 1, z, "oak_trapdoor[facing=%s,open=true]" % ("north" if z == 3 else "south"))
    p.encher((9, 2, 5), (11, 2, 5), "spruce_fence").por(11, 1, 5, "spruce_fence")
    p.por(3, 1, 9, "stripped_oak_wood[axis=y]").por(2, 1, 9, "oak_slab").por(4, 1, 9, "oak_slab").por(3, 1, 10, "oak_slab")
    bau(p, 5, 2, 5, "north", BAU)
    p.por(7, 3, 5, "barrel[facing=up]").por(7, 3, 6, "hay_block[axis=x]").por(6, 3, 6, "barrel[facing=west]").por(4, 2, 6, "hay_block[axis=z]")
    for x, y, z, b in ((1, 1, 5, "barrel[facing=west]"), (1, 1, 6, "pumpkin"), (0, 1, 3, "melon"), (2, 1, 2, "pumpkin"), (5, 1, 1, "barrel[facing=north]"), (6, 1, 1, "hay_block[axis=z]"), (10, 1, 8, NINHO),
                       (11, 1, 2, "lantern")):
        p.por(x, y, z, b)
    for x in range(3, 8):                                                       # o toldo caído no chão
        if p.ver(x, 1, 2) is None:
            p.por(x, 1, 2, "red_carpet" if x % 2 else "white_carpet")
    return p


def pegada():
    """Duas pegadas de galo do tamanho de um terreiro. Alguém muito grande passou por aqui. A camada 2 é a do chão."""
    p = Peca(27, 6, 31)
    def pe(cx, cz):
        dentro = set()
        for a, comp, larg in ((-.62, 9, 1.35), (0, 11, 1.5), (.62, 9, 1.35), (math.pi, 5, 1.3)):
            for k in range(0, comp * 4):
                q = k / 4
                x, z = cx + math.sin(a) * q, cz - math.cos(a) * q
                w = larg * (1 if q < comp - 2.5 else max(.35, (comp - q) / 2.5))
                for dx in range(-2, 3):
                    for dz in range(-2, 3):
                        if math.hypot(dx, dz) <= w + .2:
                            dentro.add((round(x) + dx, round(z) + dz))
        dentro |= {(cx + dx, cz + dz) for dx in range(-3, 4) for dz in range(-3, 4) if math.hypot(dx, dz) <= 2.8}
        for x, z in dentro:
            if p.dentro(x, 0, z):
                p.por(x, 0, z, mistura("coarse_dirt*3|packed_mud*2|mud")).por(x, 1, z, "water" if math.hypot(x - cx, z - cz) <= 5 else "short_grass" if acaso(x, 5, z) < .25 else "air")
                if p.ver(x, 1, z)[0] == "minecraft:short_grass":
                    p.por(x, 0, z, "grass_block")
                p.encher((x, 2, z), (x, 5, z), "air")
        for x, z in dentro:                                                     # a beira levantada
            for dx, dz in PASSO.values():
                q = (x + dx, z + dz)
                if q not in dentro and p.dentro(q[0], 0, q[1]):
                    p.encher((q[0], 0, q[1]), (q[0], 1, q[1]), "dirt").por(q[0], 2, q[1], "grass_block")
                    if acaso(q[0], 7, q[1]) < .35:
                        p.por(q[0], 3, q[1], "grass_block")
        return dentro
    pe(8, 23)
    pe(18, 13)
    bau(p, 18, 1, 16, "north", BAU)
    p.por(18, 0, 16, "coarse_dirt")
    for x, z in ((8, 26), (8, 13), (13, 6)):
        p.por(x, 1, z, NINHO).por(x, 0, z, "coarse_dirt")
    return p


def terreiro():
    """O meio de uma terra: roda de pedra com escada, archotes e ninhos em volta do pedestal. A estátua da espécie entra por cima (terra.TerraEstrutura)."""
    L, m = 39, 19
    p = Peca(L, 9, L)
    for x in range(L):
        for z in range(L):
            d = math.hypot(x - m, z - m)
            if d > 18.6 + (acaso(x, 1, z) - .5) * 1.6:
                continue
            p.encher((x, 1, z), (x, 8, z), "air")
            raio = math.degrees(math.atan2(x - m, z - m)) % 45
            p.por(x, 0, z, "red_terracotta" if 14.2 < d < 15.4 else "yellow_terracotta" if d > 12 and (raio < 4.5 or raio > 40.5) else PEDRA if d < 17 or acaso(x, 2, z) < .55 else "grass_block")
            if d <= 12.4:
                p.por(x, 1, z, PEDRA)
            if d <= 11.4:
                p.por(x, 2, z, "polished_andesite" if d > 10.4 else PEDRA)
    for x in range(m - 3, m + 4):                                                # a escada, virada para o norte
        p.por(x, 1, 6, "stone_brick_stairs[facing=south]").por(x, 1, 7, "stone_bricks").por(x, 2, 7, "stone_brick_stairs[facing=south]").por(x, 2, 8, "stone_bricks")
    for k in range(8):                                                          # oito colunas com fogo em cima
        a = math.radians(22.5 + 45 * k)
        x, z = round(m + math.sin(a) * 16), round(m + math.cos(a) * 16)
        alto = 4 if k % 2 else 3
        p.por(x, 1, z, "chiseled_stone_bricks").encher((x, 2, z), (x, alto - 1, z), "stone_brick_wall").por(x, alto, z, "campfire[lit=true]" if k % 2 else "lantern")
    for k in range(4):
        a = math.radians(45 * (2 * k + 1) + 8)
        x, z = round(m + math.sin(a) * 14), round(m + math.cos(a) * 14)
        p.por(x, 1, z, NINHO)
    return p


# nome: (desenho, camadas abaixo do chão, biomas, peso)
CAMPO = ("plains", "sunflower_plains", "meadow", "flower_forest", "savanna", "savanna_plateau")
MATA = ("forest", "birch_forest", "old_growth_birch_forest", "dark_forest", "flower_forest", "windswept_forest", "cherry_grove")
FRIO = ("taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga", "snowy_taiga")
NEVE = ("snowy_plains", "ice_spikes", "snowy_slopes", "snowy_taiga", "grove", "frozen_river", "snowy_beach")
SELVA = ("jungle", "sparse_jungle", "bamboo_jungle")
SECO = ("desert", "badlands", "wooded_badlands", "eroded_badlands")
ALTO = ("windswept_hills", "windswept_gravelly_hills", "windswept_savanna", "stony_peaks", "meadow", "cherry_grove")
BREJO = ("swamp", "mangrove_swamp")
PRAIA = ("beach", "stony_shore", "snowy_beach")
TODAS = dict(
    labirinto=(labirinto, 0, ("plains", "sunflower_plains", "meadow", "flower_forest"), 2),
    ninho=(ninho, 0, CAMPO + MATA + FRIO + ALTO + SELVA, 3),
    cabeca=(cabeca, 0, SELVA + BREJO + ("dark_forest", "pale_garden", "old_growth_birch_forest", "forest") + FRIO, 3),
    balao=(balao, 0, CAMPO + ("desert", "snowy_plains", "cherry_grove", "badlands", "beach"), 3),
    moinho=(moinho, 0, ("plains", "sunflower_plains", "meadow", "savanna", "flower_forest"), 2),
    mirante=(mirante, 0, FRIO + ALTO + ("savanna_plateau", "wooded_badlands", "forest"), 2),
    acampamento=(acampamento, 0, CAMPO + MATA + FRIO + ("desert", "wooded_badlands", "beach", "stony_shore"), 3),
    navio=(navio, 0, PRAIA + ("desert", "badlands", "snowy_plains", "river", "eroded_badlands"), 3),
    arvore=(arvore, 0, MATA + SELVA + BREJO, 3),
    esfinge=(esfinge, 0, ("desert",), 4),
    ovo_de_gelo=(ovo_de_gelo, 0, NEVE + ("jagged_peaks", "frozen_peaks"), 5),
    carroca=(carroca, 0, CAMPO + MATA + FRIO + SECO + SELVA + ("pale_garden", "stony_shore") + BREJO, 2),
    pegada=(pegada, 2, CAMPO + ("forest", "taiga", "savanna_plateau", "swamp", "snowy_plains", "sparse_jungle"), 2),
)


def ver(p, saida, chao, larg=560, alto=440):
    b = {k: v[:2] for k, v in p.b.items() if v[0] != "minecraft:air"}
    cena = D.Cena(b, chao=chao, folga=4)
    X, Y, Z = p.tam
    k = min(larg / (X + Z) / .85, alto / ((X + Z) * .4 + Y * .8)) * .9
    meio = (X / 2, Y * .4, Z / 2)
    fotos = [cena.pintar(D.aerea(meio, g, 28, k, larg, alto), larg, alto) for g in (35, -35, 215)]
    fotos.append(cena.pintar(D.olho((X * .75, chao + 2.7, -9), (X / 2, Y * .42, Z / 2), larg, alto), larg, alto))
    corte = D.Cena({q: v for q, v in b.items() if q[0] <= X // 2}, chao=chao, folga=2)
    fotos.append(corte.pintar(D.aerea(meio, 60, 15, k, larg, alto), larg, alto))
    fotos.append(cena.pintar(D.aerea(meio, 20, 75, k, larg, alto), larg, alto))
    D.folha(fotos, 3).save(saida)


def gravar(caminho, d):
    caminho.parent.mkdir(parents=True, exist_ok=True)
    caminho.write_text(json.dumps(d, indent="\t", ensure_ascii=False) + "\n")


def main():
    if sys.argv[1:2] == ["ver"]:
        pasta = Path(sys.argv[2])
        pasta.mkdir(parents=True, exist_ok=True)
        for nome in sys.argv[3:] or TODAS:
            f, chao = (terreiro, 0) if nome == "terreiro" else TODAS[nome][:2]
            ver(f().fechar(), pasta / (nome + ".png"), chao)
        return
    for nome, (f, chao, biomas, peso) in TODAS.items():
        p = f().fechar()
        alvo = DADOS / "structure/maravilha" / (nome + ".nbt")
        alvo.parent.mkdir(parents=True, exist_ok=True)
        alvo.write_bytes(p.bytes())
        gravar(DADOS / "worldgen/structure" / ("maravilha_%s.json" % nome), dict(type="galetocraft:solta", biomes="#galetocraft:has_structure/maravilha_" + nome, step="surface_structures",
               spawn_overrides={}, terrain_adaptation="beard_thin" if chao == 0 else "none", peca="galetocraft:maravilha/" + nome, abaixo=chao,
               ladeira=3 if chao else 8, na_agua=nome == "navio"))
        gravar(DADOS / "tags/worldgen/biome/has_structure" / ("maravilha_%s.json" % nome), dict(values=["minecraft:" + b for b in dict.fromkeys(biomas)]))
        print("%-12s %2d x %2d x %2d, %4d blocos" % (nome, *p.tam, sum(v[0] != "minecraft:air" for v in p.b.values())))
    gravar(DADOS / "tags/worldgen/structure/maravilha.json", dict(values=["galetocraft:maravilha_" + n for n in TODAS]))
    gravar(DADOS / "worldgen/structure_set/maravilhas.json", dict(placement=dict(type="minecraft:random_spread", spacing=16, separation=7, salt=24011813,
           exclusion_zone=dict(other_set="galetocraft:cidades", chunk_count=6)),
           structures=[dict(structure="galetocraft:maravilha_" + n, weight=v[3]) for n, v in TODAS.items()]))
    # as terras: o terreiro é um só; quem manda em cada uma sai da semente do mundo (terra.Terras)
    alvo = DADOS / "structure/terra/terreiro.nbt"
    alvo.parent.mkdir(parents=True, exist_ok=True)
    alvo.write_bytes(terreiro().fechar().bytes())
    gravar(DADOS / "worldgen/structure/terra.json", dict(type="galetocraft:terra", biomes="#minecraft:is_overworld", step="surface_structures", spawn_overrides={}, terrain_adaptation="beard_thin"))
    gravar(DADOS / "worldgen/structure_set/terras.json", dict(placement=dict(type="minecraft:random_spread", spacing=24, separation=10, salt=24011832,
           exclusion_zone=dict(other_set="galetocraft:cidades", chunk_count=7)), structures=[dict(structure="galetocraft:terra", weight=1)]))
    gravar(DADOS / "tags/worldgen/structure/solta.json", dict(values=["#galetocraft:maravilha", "galetocraft:terra", "#galetocraft:casa_de_mestre"]))


if __name__ == "__main__":
    main()
