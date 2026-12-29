"""A casa de cada Mestre: nove construções soltas no mundo, uma por Mestre, no bioma dele. Na frente fica um terreiro plano, onde a Rinha de treino
abre; atrás, a obra que tem a cara de quem mora ali, com o lugar em que o Mestre espera sentado (mestre.CasasDosMestres).

Uso: python3 ferramentas/gerar_casas_dos_mestres.py                      (escreve as peças, a geração do mundo e galetocraft_dados/casas_dos_mestres.json)
     python3 ferramentas/gerar_casas_dos_mestres.py ver <pasta> [nome…]  (só desenha, para olhar sem abrir o jogo)

A camada 0 de cada peça é a do bloco de grama. A frente olha para o norte (z = 0). Os biomas são os do Mestre (aprendizado.json).
"""
import json
import math
import random
import sys
from pathlib import Path

from gerar_maravilhas import BAU, DADOS, GALHO, MUSGO, gravar, ver
from vilas.kit import acaso, bau, bola, mistura
from vilas.pecas import Peca

RECURSOS = DADOS.parents[1]
L, M, RODA_Z, RAIO = 27, 13, 8, 6.4                                              # largura, o meio dela, e o terreiro da frente


def casa(alto, fundo, chao, beira, fora="grass_block", altura_livre=7):
    """O papel em branco: o terreiro redondo da frente, com a beira de outra pedra, e o ar em cima dele."""
    p = Peca(L, alto, fundo)
    for x in range(L):
        for z in range(0, RODA_Z + 8):
            d = math.hypot(x - M, z - RODA_Z)
            if d <= 7.6:
                p.encher((x, 1, z), (x, altura_livre, z), "air")
                p.por(x, 0, z, chao if d < RAIO else beira if d < 7.4 else fora)
    return p


def linha3(p, a, b, bloco, grosso=0):
    """Uma reta entre dois pontos quaisquer, com os blocos encostados face com face: na diagonal, um a mais fecha o degrau."""
    n = int(max(abs(b[i] - a[i]) for i in range(3)) * 2) + 1
    antes = None
    for k in range(n + 1):
        q = [round(a[i] + (b[i] - a[i]) * k / n) for i in range(3)]
        passos = [q]
        if antes and antes != q:
            meio = list(antes)
            passos = []
            for i in (1, 0, 2):
                if meio[i] != q[i]:
                    meio[i] = q[i]
                    passos.append(list(meio))
        for x, y, z in passos:
            for dx in range(-grosso, grosso + 1):
                for dz in range(-grosso, grosso + 1):
                    if abs(dx) + abs(dz) <= grosso and p.dentro(x + dx, y, z + dz):
                        p.por(x + dx, y, z + dz, bloco)
        antes = q
    return p


def disco(p, cx, y, cz, r, bloco, dentro=-1.0):
    for x in range(int(cx - r - 1), int(cx + r + 2)):
        for z in range(int(cz - r - 1), int(cz + r + 2)):
            if dentro < math.hypot(x - cx, z - cz) <= r and p.dentro(x, y, z):
                p.por(x, y, z, bloco)
    return p


def braseiro():
    """Altar de Cinzas: uma garra de galo de basalto segurando uma chama de vidro acesa, em cima de um degrau de arenito vermelho."""
    p = casa(21, 28, mistura("red_sandstone*4|smooth_red_sandstone*3|orange_terracotta|red_sand*2"), mistura("cut_red_sandstone*3|chiseled_red_sandstone"), "red_sand")
    for x in range(L):                                                          # raios de barro escuro no chão, como sol
        for z in range(16):
            d, a = math.hypot(x - M, z - RODA_Z), math.degrees(math.atan2(x - M, z - RODA_Z)) % 45
            if d < 2.2:
                p.por(x, 0, z, "polished_blackstone_bricks" if d > 1.2 else "magma_block")
            elif d < RAIO and 19 < a < 26:
                p.por(x, 0, z, "red_terracotta")
    cz = 20
    disco(p, M, 0, cz, 7.4, mistura("cut_red_sandstone*3|red_sandstone*2|smooth_red_sandstone"))
    for y, r in ((1, 7.4), (2, 6.3), (3, 5.2)):
        disco(p, M, y, cz, r, mistura("red_sandstone*3|cut_red_sandstone*2|orange_terracotta", y), r - 1.7 if y < 3 else -1)
        disco(p, M, y, cz, r - 1.6, mistura("red_sandstone*3|smooth_red_sandstone*2", y))
    for x in range(M - 2, M + 3):                                               # a escada da frente
        for y, z in ((1, 12), (2, 13), (3, 14)):
            p.por(x, y, z, "red_sandstone_stairs[facing=south]")
            for zz in range(z + 1, 17):
                p.por(x, y, zz, "cut_red_sandstone")
    for a in range(4):
        x = M + (-4, 4, -6, 6)[a]
        z = (13, 13, 17, 17)[a]
        p.encher((x, 0, z), (x, 2, z), "chiseled_red_sandstone").por(x, 3, z, "waxed_copper_block").por(x, 4, z, "campfire[lit=true]")
    # a tigela de pedra-negra e a chama
    disco(p, M, 4, cz, 3.4, "polished_blackstone"), disco(p, M, 5, cz, 3.9, "gilded_blackstone", 2.7), disco(p, M, 5, cz, 2.7, "magma_block")
    r = random.Random(3)
    for y, raio in ((6, 2.5), (7, 2.9), (8, 2.9), (9, 2.6), (10, 2.3), (11, 1.9), (12, 1.5), (13, 1.1), (14, .8), (15, .4)):
        cx, cc = M + .9 * math.sin(y * .75), cz + .6 * math.cos(y * .9)
        for x in range(M - 4, M + 5):
            for z in range(cz - 4, cz + 5):
                d = math.hypot(x - cx, z - cc) + r.uniform(-.25, .25)
                if d <= raio:
                    p.por(x, y, z, "shroomlight" if d < raio - 1.6 else ("yellow_stained_glass" if d < raio - .8 else "orange_stained_glass" if y < 12 else "red_stained_glass"))
    # quatro dedos de basalto que sobem e dobram para dentro, com unha de cobre
    for k in range(4):
        a = math.radians(45 + 90 * k)
        antes = None
        for t in range(15):
            f = t / 14
            raio = 5.6 + 1.9 * math.sin(f * math.pi * .8) - 3.2 * f ** 3
            q = (M + math.sin(a) * raio, 3 + 12 * f, cz + math.cos(a) * raio)
            if antes:
                linha3(p, antes, q, "polished_basalt[axis=y]" if t % 4 else "chiseled_polished_blackstone", 1 if t < 11 else 0)
            antes = q
        linha3(p, antes, (M + math.sin(a) * 2.6, 17, cz + math.cos(a) * 2.6), "waxed_cut_copper")
    bau(p, M, 4, cz + 4, "south", BAU)
    p.por(M - 3, 1, 25, "anvil[facing=east]").por(M + 3, 1, 26, "blast_furnace[facing=south,lit=true]").por(M + 2, 1, 26, "smithing_table")
    p.por(M, 4, 15, "red_sandstone_stairs[facing=south]").encher((M - 1, 4, 16), (M + 1, 4, 16), "polished_blackstone")
    return p, (M, 4, 15)


def mare():
    """Pavilhão das Marés: um coreto de prismarinho no meio de um tanque, com uma onda de vidro do tamanho de uma casa quebrando por cima dele."""
    p = casa(19, 29, mistura("sand*3|smooth_sandstone*4|sandstone*2|birch_planks"), mistura("prismarine_bricks*3|prismarine"), "sand")
    for x in range(L):                                                          # ondas desenhadas no chão do terreiro
        for z in range(16):
            if math.hypot(x - M, z - RODA_Z) < RAIO and abs(((z + 1.2 * math.sin(x * .9)) % 4) - 1) < .55:
                p.por(x, 0, z, mistura("light_blue_terracotta*3|cyan_terracotta"))
    cz = 20
    disco(p, M, 0, cz, 8.4, "prismarine_bricks")
    for x in range(L):
        for z in range(11, 29):
            d = math.hypot(x - M, z - cz)
            if d <= 8.4 and p.dentro(x, 1, z):
                p.por(x, 1, z, "prismarine_bricks" if d > 7.2 else "water" if d > 3.6 else "dark_prismarine")
            if 7.2 < d <= 8.4 and (x + z) % 5 == 0 and (abs(x - M) > 2 or z > cz):
                p.por(x, 2, z, "sea_lantern")
    for x, z in ((M - 6, cz + 1), (M + 5, cz - 4), (M + 6, cz + 2), (M - 4, cz - 5)):
        p.por(x, 2, z, "lily_pad")
    for z in range(11, 18):                                                     # a ponte
        for x in range(M - 1, M + 2):
            p.por(x, 1, z, "stripped_birch_wood[axis=x]" if z % 2 else "birch_planks")
    p.encher((M - 1, 0, 11), (M + 1, 0, 11), "prismarine_bricks")
    for x in (M - 2, M + 2):
        for z in (12, 16):
            p.por(x, 2, z, "birch_fence").por(x, 3, z, "lantern")
    disco(p, M, 2, cz, 3.6, "birch_planks")
    disco(p, M, 2, cz, 3.6, "smooth_quartz", 2.7)
    p.encher((M - 1, 2, 17), (M + 1, 2, 17), "birch_stairs[facing=south]")
    for k in range(6):
        a = math.radians(30 + 60 * k)
        x, z = round(M + math.sin(a) * 3.3), round(cz + math.cos(a) * 3.3)
        p.encher((x, 3, z), (x, 6, z), "stripped_birch_log[axis=y]")
    # o telhado: uma concha em leque, de beira arrebitada
    for x in range(M - 6, M + 7):
        for z in range(cz - 6, cz + 7):
            d = math.hypot(x - M, z - cz)
            if d > 5.6:
                continue
            gomo = (math.degrees(math.atan2(x - M, z - cz)) + 11) % 45 < 22
            y = 11 - 4.1 * (d / 5.6) ** .62 + (.8 if d > 5 else 0)
            for yy in range(math.floor(y), math.floor(y) + (1 if d > 4.6 else 2)):
                p.por(x, yy, z, "dark_prismarine" if gomo else "warped_planks")
    p.por(M, 11, cz, "sea_lantern").por(M, 12, cz, "lightning_rod[facing=up]").por(M, 6, cz, "lantern[hanging=true]").encher((M, 7, cz), (M, 8, cz), "iron_chain[axis=y]")
    # a onda: sobe do fundo, dobra por cima e se desfaz em espuma
    curva = [(28, 0), (28, 3), (28, 6), (27.4, 9), (26.2, 11.6), (24.4, 13.8), (22, 15.2), (19.4, 15.8), (17, 15.2), (15.4, 13.8), (14.8, 12.2)]
    for x in range(1, L - 1):
        f = 1 - (abs(x - M) / 13.5) ** 2.2
        n = len(curva) - 1
        for k in range(n * 6 + 1):
            t = k / (n * 6)
            if t > .35 + .65 * f + .06 * math.sin(x * 1.7):
                break
            i = min(int(t * n), n - 1)
            g = t * n - i
            z, y = (curva[i][j] + (curva[i + 1][j] - curva[i][j]) * g for j in (0, 1))
            y *= .45 + .55 * f
            fim = .35 + .65 * f - t
            b = ("white_wool" if acaso(x, k, 1) < .6 else "white_stained_glass") if fim < .09 else "light_blue_stained_glass" if t > .62 else "light_blue_concrete" if t > .42 else "blue_stained_glass" if t > .22 else "blue_concrete"
            for dz, dy in ((0, 0), (0, -1) if t > .5 else (-1, 0)):
                q = (x, round(y) + dy, round(z) + dz)
                if p.dentro(*q) and p.ver(*q) is None:
                    p.por(*q, b)
    bau(p, M - 2, 3, cz + 1, "east", BAU)
    p.por(M + 2, 3, cz + 1, "potted_blue_orchid")
    p.por(M, 3, cz, "birch_stairs[facing=south]")
    return p, (M, 3, cz)


def verdejar():
    """Jardim das Raízes: uma árvore velha que levantou a saia. Oito raízes fazem os arcos do jardim, e embaixo delas crescem flores e um laguinho."""
    p = casa(22, 29, mistura("moss_block*6|grass_block*2"), mistura("mossy_cobblestone*3|mossy_stone_bricks*2|cobblestone"))
    cz = 19
    disco(p, M, 0, cz, 9.4, mistura("moss_block*4|grass_block*3|podzol"))
    casca = mistura("oak_wood*5|dark_oak_wood*2|mangrove_roots")
    flor = ["azure_bluet", "oxeye_daisy", "pink_tulip", "allium", "lily_of_the_valley", "cornflower", "fern", "short_grass", "poppy"]
    # o caminho de pedra até a árvore, em S
    for z in range(10, 17):
        x = M + round(1.4 * math.sin(z * .8))
        p.encher((x - 1, 0, z), (x + 1, 0, z), mistura("dirt_path*3|mossy_cobblestone"))
    # as raízes: saem do tronco no alto e descem longe
    for k in range(8):
        a = math.radians(22.5 + 45 * k)
        antes = None
        longe = 9.6 if math.cos(a) > -.5 else 8
        for t in range(13):
            f = t / 12
            q = (M + math.sin(a + .25 * f) * (2 + (longe - 2) * f), 8.4 * (1 - f ** 2.1) + .2, cz + math.cos(a + .25 * f) * (2 + (longe - 2) * f))
            q = (min(max(q[0], 0), L - 1), q[1], min(max(q[2], 0), 28))
            if antes:
                linha3(p, antes, q, casca, 1 if t < 6 else 0)
            antes = q
    # o tronco, oco embaixo, e a copa em três bolas
    for y in range(6, 15):
        disco(p, M, y, cz, 3 - .13 * (y - 6), casca)
    for y in range(1, 6):
        disco(p, M, y, cz, 3, "air")
        for k in range(5):
            a = math.radians(72 * k + 36)
            p.por(round(M + math.sin(a) * 2.6), y, round(cz + math.cos(a) * 2.6), "stripped_oak_log[axis=y]")
    folha = mistura("oak_leaves[persistent=true]*5|azalea_leaves[persistent=true]*3|flowering_azalea_leaves[persistent=true]*2")
    for q in ((M, 17, cz, 6.4, 3.2, 6), (M - 6, 14, cz - 2, 4, 2.4, 3.8), (M + 6, 15, cz + 2, 4, 2.6, 3.8), (M + 1, 14, cz + 6, 4, 2.2, 3)):
        for x in range(L):
            for y in range(9, 22):
                for z in range(29):
                    d = ((x - q[0]) / q[3]) ** 2 + ((y - q[1]) / q[4]) ** 2 + ((z - q[2]) / q[5]) ** 2
                    if d + (acaso(x, y, z) - .5) * .35 <= 1 and p.ver(x, y, z) is None:
                        p.por(x, y, z, folha)
    linha3(p, (M, 12, cz), (M - 6, 14, cz - 2), "oak_wood"), linha3(p, (M, 12, cz), (M + 6, 15, cz + 2), "oak_wood"), linha3(p, (M, 11, cz), (M + 1, 14, cz + 6), "oak_wood")
    # o que pende das raízes e da copa
    for x in range(L):
        for z in range(10, 29):
            for y in range(18, 3, -1):
                b, embaixo = p.ver(x, y, z), p.ver(x, y - 1, z)
                if b and b[0] != "minecraft:air" and embaixo is None:
                    s = acaso(x, 9, z)
                    if s < .05 and not b[0].endswith("leaves"):
                        p.por(x, y - 1, z, "lantern[hanging=true]")
                    elif s < .16 and b[0].endswith("leaves"):
                        p.por(x, y - 1, z, "hanging_roots")
                    break
    for x in range(L):                                                          # flores no jardim
        for z in range(11, 29):
            d = math.hypot(x - M, z - cz)
            if 3.4 < d < 9.2 and p.ver(x, 1, z) is None and (p.ver(x, 0, z) or ("",))[0].endswith(("moss_block", "grass_block")) and acaso(x, 4, z) < .5:
                p.por(x, 1, z, flor[int(acaso(z, 5, x) * len(flor))])
    lago = ((M - 6, 22), (M - 5, 22), (M - 6, 23), (M - 5, 23), (M - 7, 22), (M - 6, 21))     # o laguinho, no nível da grama
    for x, z in lago:
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            p.por(x + dx, 1, z + dz, "moss_block" if (x + dx, z + dz) not in lago else "water")
    for x, z in lago:
        p.por(x, 0, z, "clay").por(x, 1, z, "water").por(x, 2, z, "lily_pad" if (x + z) % 4 == 0 else "air")
    disco(p, M, 0, cz, 2.4, "podzol")
    bau(p, M + 1, 1, cz + 1, "north", BAU)
    p.por(M - 1, 1, cz + 1, "composter[level=8]").por(M, 5, cz, "lantern[hanging=true]")
    p.por(M, 1, cz, "mossy_cobblestone_stairs[facing=south]").por(M, 1, cz + 1, "oak_log[axis=y]")
    return p, (M, 1, cz)


def cascalho():
    """Pátio de Pedregulho: a pedreira dele. Pedras em pé em volta da roda, um guindaste com um rochedo pendurado e a cabana de pedra seca, sem um prego."""
    pedra = mistura("stone*3|andesite*3|cobblestone*2|tuff*2|gravel")
    p = casa(17, 28, mistura("gravel*4|andesite*2|stone*2|cobblestone"), mistura("polished_andesite*2|stone_bricks*2|cracked_stone_bricks"), "gravel")
    bruta = mistura("andesite*3|stone*2|cobblestone*2|tuff*2|mossy_cobblestone")
    for k, (g, alto, larg) in enumerate(((60, 4, 1), (95, 5, 1), (130, 3, 0), (-60, 5, 1), (-95, 3, 0), (-130, 4, 1))):    # as pedras em pé
        a = math.radians(g)
        x, z = round(M + math.sin(a) * 8.2), round(RODA_Z + math.cos(a) * 8.2)
        for y in range(alto + 1):
            p.por(x, y, z, bruta)
            if larg and y < alto and p.dentro(x + 1, y, z):
                p.por(x + 1, y, z, bruta)
        if k in (1, 3) and p.dentro(x + 1, alto + 1, z):
            p.por(x, alto + 1, z, "stone_slab").por(x + 1, alto + 1, z, "andesite_slab")
    # a cabana: um cone redondo de pedra seca, cada fiada um pouco mais para dentro
    cx, cz = 7, 21
    for y in range(0, 10):
        r = 5.4 * math.sqrt(max(0, 1 - (y / 10.2) ** 1.7))
        disco(p, cx, y, cz, r, bruta if y % 3 else mistura("cobblestone*3|stone*2|andesite"), r - 1.6 if y else -1)
        if y:
            disco(p, cx, y, cz, r - 1.6, "air")
    p.por(cx, 9, cz, "cobblestone_slab").por(cx, 9, cz, "stone")
    p.encher((cx - 1, 1, 15), (cx, 2, 18), "air").encher((cx - 2, 3, 16), (cx + 1, 3, 16), "smooth_stone").encher((cx - 2, 1, 16), (cx - 2, 2, 16), "stone").encher((cx + 1, 1, 16), (cx + 1, 2, 16), "stone")
    p.encher((cx - 1, 0, 14), (cx, 0, 18), "smooth_stone")
    p.por(cx, 1, 24, "furnace[facing=north,lit=true]").por(cx - 1, 1, 24, "stonecutter[facing=north]").por(cx + 3, 1, 21, "red_bed[facing=south,part=foot]").por(cx + 3, 1, 22, "red_bed[facing=south,part=head]")
    bau(p, cx - 3, 1, 21, "east", BAU)
    p.por(cx, 7, cz, "lantern[hanging=true]").por(cx, 8, cz, "stone")
    # a pedreira: degraus cortados na rocha
    for x in range(15, 27):
        for z in range(18, 28):
            h = max(0, min(6, (x - 15) // 3 + (z - 18) // 3 + (acaso(x // 2, 1, z // 2) > .6)))
            for y in range(h + 1):
                p.por(x, y, z, "stone" if y == h and h % 2 else pedra)
    for x, z, y in ((17, 20, 1), (18, 20, 1), (17, 21, 1), (17, 20, 2)):         # blocos já cortados, empilhados
        p.encher((x, y, z), (x, y, z), "chiseled_stone_bricks" if y == 2 else "polished_andesite")
    # o guindaste
    linha3(p, (22, 1, 15), (22, 13, 17), "stripped_spruce_log[axis=y]"), linha3(p, (25, 5, 20), (22, 13, 17), "spruce_log[axis=y]"), linha3(p, (19, 3, 20), (22, 13, 17), "spruce_log[axis=y]")
    linha3(p, (23, 14, 18), (14, 11, 15), "stripped_spruce_log[axis=x]")
    p.encher((14, 8, 15), (14, 10, 15), "iron_chain[axis=y]")
    bola(p, 14, 6, 15, 2.3, 1.9, 2.3, bruta, 4, 0)
    p.por(22, 1, 15, "polished_andesite").por(24, 14, 18, "polished_andesite").por(24, 13, 18, "cobblestone").por(24, 15, 18, "cobblestone")
    for x, z in ((12, 14), (18, 14)):
        p.encher((x, 1, z), (x, 2, z), "cobblestone_wall").por(x, 3, z, "lantern")
    p.por(10, 1, 14, "andesite_stairs[facing=south]").encher((9, 1, 15), (11, 1, 15), "polished_andesite").por(9, 1, 14, "polished_andesite").por(11, 1, 14, "polished_andesite")
    return p, (10, 1, 14)


def ventania():
    """Terreiro dos Ventos: uma torre branca em caracol com um cata-vento de quatro panos, e fios de bandeirinha até os mastros em volta da roda."""
    p = casa(28, 28, mistura("grass_block*4|dirt_path*2|moss_block"), mistura("smooth_quartz*2|calcite*2|diorite"))
    for x in range(L):                                                          # um redemoinho claro no chão
        for z in range(16):
            d, a = math.hypot(x - M, z - RODA_Z), math.atan2(x - M, z - RODA_Z)
            if d < RAIO and math.sin(a * 2 + d * .95) > .55:
                p.por(x, 0, z, mistura("calcite*3|white_concrete_powder|light_blue_concrete_powder"))
    cz = 20
    for y in range(0, 19):                                                      # a torre, mais fina no alto
        r = 3.7 - y * .075
        disco(p, M, y, cz, r, mistura("calcite*4|smooth_quartz*2|white_concrete", 2) if y % 5 else "light_blue_terracotta", r - 1.25 if y else -1)
        if y:
            disco(p, M, y, cz, r - 1.25, "air")
    p.encher((M, 1, 16), (M, 2, 17), "air")
    volta, topo = 8, 16                                                         # a rampa em caracol: meio degrau por passo, uma volta a cada oito blocos
    disco(p, M, topo, cz, 5.4, "birch_planks", 2.2)                             # o mirante lá em cima
    for x in range(L):
        for z in range(28):
            d, g = math.hypot(x - M, z - cz), (math.degrees(math.atan2(x - M, z - cz)) - 205) % 360 / 360 * volta
            if not 3.75 < d <= 5.4 or not p.dentro(x, 0, z):
                continue
            for h in (g, g + volta):
                if h >= topo - 3.2:
                    p.tirar(x, topo, z)
                p.por(x, 1 + int(h), z, "birch_slab[type=%s]" % ("top" if h % 1 >= .5 else "bottom"))
            if g < volta - 3.2 and d > 4.6:
                p.por(x, topo + 1, z, "birch_fence")
    p.encher((M, topo + 1, cz - 3), (M, topo + 2, cz - 2), "air")
    for y, r in ((19, 4.4), (20, 3.6), (21, 2.7), (22, 1.7), (23, .8)):          # o chapéu azul
        disco(p, M, y, cz, r, "light_blue_wool" if y % 2 else "white_wool")
    p.por(M, 24, cz, "galetocraft:galo_do_telhado")
    # o cata-vento na frente da torre
    vx, vy, vz = M, 13, cz - 5
    p.encher((vx, vy, vz), (vx, vy, cz - 3), "stripped_birch_log[axis=z]")
    for k, cor in enumerate(("red_wool", "yellow_wool", "light_blue_wool", "white_wool")):
        for i in range(1, 8):
            for j in range(0, max(1, i - (i > 5) * (i - 5) * 2)):
                a, b = [(i, j), (-j, i), (-i, -j), (j, -i)][k]
                if p.dentro(vx + a, vy + b, vz):
                    p.por(vx + a, vy + b, vz, cor)
    p.por(vx, vy, vz, "waxed_copper_block").por(vx, vy, vz - 1, "birch_button[face=wall,facing=north]")
    # mastros com biruta, todas para o mesmo lado: o vento de hoje
    for i, (x, z) in enumerate(((2, 2), (20, 1), (0, 14), (22, 13))):
        cor = ("red_wool", "orange_wool", "light_blue_wool", "yellow_wool")[i]
        p.encher((x, 0, z), (x, 7, z), "stripped_birch_log[axis=y]").por(x, 8, z, "lantern")
        for k in range(1, 5):
            p.por(x + k, 7 - (k > 2), z, "white_wool" if k % 2 == 0 else cor)
    bau(p, M, 1, cz + 1, "north", BAU)
    p.por(M - 1, 1, cz, "loom[facing=north]").encher((M + 1, 1, cz), (M + 1, 15, cz), "air")
    p.por(M - 1, 1, 15, "quartz_stairs[facing=south]").por(M - 1, 1, 16, "smooth_quartz")
    return p, (M - 1, 1, 15)


def faisca():
    """Posto de Condutância: uma torre de bobina de cobre, com o anel no alto e um raio parado no ar que desce até os para-raios do terreiro."""
    p = casa(27, 28, mistura("waxed_exposed_cut_copper*2|smooth_stone*4|polished_andesite*3"), mistura("waxed_cut_copper*3|waxed_exposed_cut_copper"), "gravel")
    for x in range(L):                                                          # um raio desenhado no chão
        for z in range(16):
            if math.hypot(x - M, z - RODA_Z) < RAIO and abs((x - M) + (2.4 if (z - 2) // 4 % 2 else -2.4) * (((z - 2) % 4) / 4 - .5) * 2) < 1.1:
                p.por(x, 0, z, mistura("yellow_terracotta*2|yellow_concrete"))
    cz = 21
    p.encher((M - 6, 0, 15), (M + 6, 0, 27), mistura("polished_andesite*2|smooth_stone*3"))
    for y in range(1, 6):                                                       # a oficina, com quina de cobre e janela
        p.paredes((M - 5, y, 17), (M + 5, y, 26), "waxed_cut_copper" if y in (1, 5) else mistura("bricks*3|waxed_exposed_copper"))
        p.encher((M - 4, y, 18), (M + 4, y, 25), "air")
    for x in (M - 5, M + 5):
        for z in (17, 26):
            p.encher((x, 1, z), (x, 6, z), "waxed_oxidized_cut_copper").por(x, 7, z, "lightning_rod[facing=up]")
    p.encher((M - 5, 6, 17), (M + 5, 6, 26), "waxed_weathered_cut_copper")
    p.encher((M - 1, 1, 17), (M + 1, 3, 17), "air").encher((M - 1, 4, 17), (M + 1, 4, 17), "waxed_copper_bulb[lit=true]")
    for x in (M - 3, M + 3):
        p.encher((x, 2, 17), (x, 4, 17), "yellow_stained_glass_pane")
    for z in (20, 23):
        for x in (M - 5, M + 5):
            p.encher((x, 2, z), (x, 3, z), "light_blue_stained_glass_pane")
    for y in range(7, 18):                                                      # a bobina: anéis de cobre e de amarelo
        r = 2.6 - (y - 7) * .06
        disco(p, M, y, cz, r, "waxed_copper_block" if y % 2 else "yellow_concrete", r - 1.1)
        p.por(M, y, cz, "waxed_oxidized_copper")
    for y, r, b in ((18, 1.8, "waxed_cut_copper"), (19, 4.6, "waxed_oxidized_cut_copper"), (20, 5.1, "waxed_weathered_copper"), (21, 4.6, "waxed_oxidized_cut_copper")):
        disco(p, M, y, cz, r, b, r - 2.1 if y > 18 else -1)
    disco(p, M, 20, cz, 3, "yellow_stained_glass", 1.2), p.encher((M, 18, cz), (M, 23, cz), "sea_lantern"), p.por(M, 24, cz, "waxed_copper_block").por(M, 25, cz, "lightning_rod[facing=up]")
    for k in range(4):
        a = math.radians(45 + 90 * k)
        p.por(round(M + math.sin(a) * 5), 21, round(cz + math.cos(a) * 5), "waxed_copper_bulb[lit=true]")
    # os quatro postes do terreiro e os raios que chegam neles
    r = random.Random(8)
    for i, (x, z) in enumerate(((4, 4), (22, 4), (3, 14), (23, 14))):
        p.encher((x, 0, z), (x, 1, z), "waxed_cut_copper").encher((x, 2, z), (x, 5, z), "waxed_copper_grate").por(x, 6, z, "waxed_copper_bulb[lit=true]").por(x, 7, z, "lightning_rod[facing=up]")
        if i not in (0, 3):
            continue
        a, b = (M + (-3 if x < M else 4), 20, cz - 4), (x, 8, z)
        antes = a
        for k in range(1, 6):
            f = k / 5
            q = tuple(a[j] + (b[j] - a[j]) * f + (r.uniform(-1.9, 1.9) if k < 5 and j != 1 else 0) for j in range(3))
            linha3(p, antes, q, mistura("ochre_froglight*2|yellow_stained_glass*3"))
            antes = q
    bau(p, M + 4, 1, 25, "north", BAU)
    p.por(M - 4, 1, 25, "crafting_table").por(M - 4, 1, 24, "redstone_block").por(M - 4, 2, 24, "lightning_rod[facing=up]").por(M + 4, 1, 22, "cartography_table").por(M + 4, 1, 21, "barrel[facing=up]")
    p.por(M, 5, 21, "waxed_copper_bulb[lit=true]")
    p.por(M - 3, 1, 15, "waxed_cut_copper_stairs[facing=south]").por(M - 3, 1, 16, "waxed_cut_copper").por(M - 4, 1, 15, "barrel[facing=up]").por(M - 4, 2, 15, "lantern")
    return p, (M - 3, 1, 15)


def terreiro():
    """Dojo de Campo: chão de tábua, telhado de palha até quase o chão, sacos de areia, alvos e a vassoura. Tudo o que um treino precisa e nada mais."""
    p = casa(16, 28, mistura("coarse_dirt*4|packed_mud*3|dirt_path*3|rooted_dirt"), mistura("stripped_oak_wood[axis=x]*2|hay_block[axis=x]"))
    disco(p, M, 0, RODA_Z, 1.6, "stripped_oak_wood[axis=x]"), disco(p, M, 0, RODA_Z, .6, "hay_block[axis=y]")
    x0, x1, z0, z1 = 2, 24, 16, 27
    p.encher((x0 + 1, 0, z0), (x1 - 1, 0, z1 - 1), "cobblestone")
    p.encher((x0 + 1, 1, z0), (x1 - 1, 1, z1 - 1), mistura("oak_planks*4|stripped_oak_wood[axis=x]"))
    p.encher((x0 + 1, 1, z0), (x1 - 1, 1, z0), "oak_slab[type=top]")
    for x in range(5, 23, 4):                                                   # tatame de palha trançada
        for z in (19, 22):
            p.encher((x, 1, z), (x + 1, 1, z + 1), "bamboo_mosaic")
    for x in (4, 9, 17, 22):
        p.encher((x, 0, 17), (x, 5, 17), "stripped_dark_oak_log[axis=y]").encher((x, 0, 25), (x, 5, 25), "stripped_dark_oak_log[axis=y]")
    for z in (21,):
        for x in (4, 22):
            p.encher((x, 2, z), (x, 5, z), "stripped_dark_oak_log[axis=y]")
    for y in (2, 3, 4):                                                         # parede de pano claro no fundo e meia parede dos lados
        p.encher((5, y, 25), (21, y, 25), mistura("white_terracotta*3|smooth_sandstone") if y < 4 else "stripped_dark_oak_wood[axis=x]")
        for x in (9, 17):
            p.por(x, y, 25, "stripped_dark_oak_log[axis=y]")
        if y == 2:
            for x in (4, 22):
                p.encher((x, y, 18), (x, y, 24), "oak_fence").por(x, y, 21, "stripped_dark_oak_log[axis=y]")
    p.encher((4, 5, 17), (22, 5, 17), "stripped_dark_oak_wood[axis=x]").encher((4, 5, 25), (22, 5, 25), "stripped_dark_oak_wood[axis=x]")
    p.encher((4, 5, 17), (4, 5, 25), "stripped_dark_oak_wood[axis=z]").encher((22, 5, 17), (22, 5, 25), "stripped_dark_oak_wood[axis=z]")
    # telhado de palha de quatro águas: cada fiada entra embaixo da de cima
    fiadas = [(1 + 3 * k // 2, 14 + k, 25 - 3 * k // 2, 27 - k) for k in range(7)]
    for k, (ax, az, bx, bz) in enumerate(fiadas):
        cx0, cz0, cx1, cz1 = fiadas[k + 1] if k < 6 else (99, 99, -99, -99)
        for x in range(ax, bx + 1):
            for z in range(az, bz + 1):
                if not (cx0 < x < cx1 and cz0 < z < cz1):
                    p.por(x, 5 + k, z, mistura("hay_block[axis=x]*3|hay_block[axis=z]*2|stripped_oak_wood[axis=x]", k))
                elif k:
                    p.por(x, 5 + k, z, "air")
    p.encher((8, 12, 20), (18, 12, 21), "stripped_dark_oak_log[axis=x]")
    for x in (8, 18):
        p.encher((x, 13, 20), (x, 13, 21), "stripped_dark_oak_log[axis=z]")
    p.por(13, 13, 20, "galetocraft:galo_do_telhado")
    for x in (8, 13, 18):
        p.por(x, 4, 21, "lantern[hanging=true]").encher((x, 5, 21), (x, 7, 21), "iron_chain[axis=y]")
    # os aparelhos do treino
    for x in (6, 20):
        p.encher((x, 3, 23), (x, 3, 23), "brown_wool").por(x, 2, 23, "brown_wool").encher((x, 4, 23), (x, 6, 23), "iron_chain[axis=y]")
    for x in (2, 24):
        p.encher((x, 0, 12), (x, 1, 12), "oak_log[axis=y]").por(x, 2, 12, "target").por(x, 3, 12, "hay_block[axis=y]")
    for x, lado in ((3, "east"), (23, "west")):
        p.por(x, 1, 5, "galetocraft:boneco_terreiro[facing=%s,half=lower]" % lado).por(x, 2, 5, "galetocraft:boneco_terreiro[facing=%s,half=upper]" % lado)
    p.por(18, 2, 24, "barrel[facing=up]").por(19, 2, 24, "barrel[facing=north]").por(8, 2, 24, "decorated_pot[facing=north]").por(21, 2, 24, "potted_bamboo")
    p.por(13, 3, 24, "red_wall_banner[facing=north]")
    bau(p, 11, 2, 24, "north", BAU)
    p.encher((12, 2, 23), (14, 2, 24), "stripped_dark_oak_wood[axis=x]").por(13, 3, 24, "red_wall_banner[facing=north]").encher((12, 1, 15), (14, 1, 15), "oak_stairs[facing=south]")
    p.por(13, 3, 23, "oak_stairs[facing=south]").por(12, 3, 23, "white_candle[candles=3,lit=true]").por(14, 3, 23, "white_candle[candles=2,lit=true]").encher((12, 2, 22), (14, 2, 22), "oak_stairs[facing=south]")
    return p, (13, 3, 23)


def granizo():
    """Oficina de Gelo: um iglu com o túnel virado para a roda e, do lado, a obra dele: um Cisnevão do tamanho de uma casa, talhado num bloco só."""
    import gerar_estatuas
    p = casa(26, 34, mistura("snow_block*5|packed_ice*3"), mistura("blue_ice*2|packed_ice*2"), "snow_block")
    for x in range(L):                                                          # um floco no chão
        for z in range(16):
            d, a = math.hypot(x - M, z - RODA_Z), math.degrees(math.atan2(x - M, z - RODA_Z)) % 60
            f = min(a, 60 - a)
            if d < 5.8 and (d * math.sin(math.radians(f)) < .5 or abs(d - 4) < .6 and f < 17):
                p.por(x, 0, z, "blue_ice")
    cx, cz, R = 7, 21, 6.3
    disco(p, cx, 0, cz, R + .6, "snow_block")
    for x in range(L):
        for y in range(1, 8):
            for z in range(12, 29):
                d = math.sqrt((x - cx) ** 2 + (y * 1.05) ** 2 + (z - cz) ** 2)
                if R - 1.2 < d <= R + .2 and p.dentro(x, y, z):
                    p.por(x, y, z, "light_blue_stained_glass" if (y in (3, 4)) and (x * 3 + z * 5) % 7 == 0 else mistura("snow_block*6|packed_ice"))
                elif d <= R - 1.2:
                    p.por(x, y, z, "air")
    for z in range(13, 17):                                                     # o túnel
        for x in range(cx - 2, cx + 3):
            for y in range(1, 5):
                d = math.hypot(x - cx, (y - .5) * 1.05)
                if p.dentro(x, y, z):
                    p.por(x, y, z, "air") if d <= 1.9 else p.por(x, y, z, mistura("snow_block*3|packed_ice")) if d <= 3.1 else None
    p.encher((cx - 1, 0, 13), (cx + 1, 0, 20), "packed_ice")
    disco(p, cx, 1, cz, 3.4, "light_blue_carpet", 1.4), p.por(cx, 1, cz, "campfire[lit=true]"), disco(p, cx, 0, cz, 1.5, "cobbled_deepslate")
    p.por(cx, 4, cz, "lantern[hanging=true]").por(cx - 3, 1, 23, "light_blue_bed[facing=south,part=foot]").por(cx - 3, 1, 24, "light_blue_bed[facing=south,part=head]")
    bau(p, cx + 3, 1, 23, "west", BAU)
    p.por(cx + 3, 1, 22, "barrel[facing=up]").por(cx + 3, 1, 20, "stonecutter[facing=west]")
    # a estátua: a mesma do Castorocó, com cada cor trocada pelo gelo que tem o tom dela
    gelo = {"white_concrete": "packed_ice", "light_blue_concrete": "light_blue_stained_glass", "cyan_concrete": "blue_ice", "blue_concrete": "blue_ice", "light_blue_terracotta": "blue_ice",
            "black_concrete": "obsidian", "yellow_concrete": "ochre_froglight", "yellow_terracotta": "ochre_froglight"}
    corpo = gerar_estatuas.casca(gerar_estatuas.pronta("cisnevao"))
    baixo, meio = min(y for _, y, _ in corpo), sum((min(z for *_, z in corpo), max(z for *_, z in corpo))) // 2
    for (x, y, z), tinta in corpo.items():
        q = (x + 19, y - baixo + 2, z - meio + 22)
        assert p.dentro(*q), "a estátua sai da peça em %s" % (q,)
        p.por(*q, gelo[tinta])
    disco(p, 19, 0, 22, 5.4, "packed_ice"), disco(p, 19, 1, 22, 4.4, mistura("packed_ice*2|blue_ice"))
    for x in range(12, L):                                                      # o chão da oficina, com lascas
        for z in range(15, 28):
            if p.ver(x, 0, z) is None:
                p.por(x, 0, z, mistura("snow_block*4|packed_ice*2"))
            if p.ver(x, 1, z) is None and acaso(x, 7, z) < .1:
                p.por(x, 1, z, "snow[layers=%d]" % (1 + int(acaso(x, 8, z) * 4)))
    for x in (12, 26):                                                          # o andaime de quem ainda está talhando
        p.encher((x, 1, 17), (x, 6, 17), "scaffolding[distance=0]") if x == 26 else p.encher((x, 1, 26), (x, 2, 26), "spruce_fence").por(x, 3, 26, "lantern")
    p.encher((11, 1, 13), (12, 2, 14), "packed_ice").por(12, 2, 14, "blue_ice")
    for x, z in ((2, 14), (17, 14)):
        p.encher((x, 1, z), (x, 2, z), "spruce_fence").por(x, 3, z, "lantern")
    p.por(14, 1, 14, "spruce_stairs[facing=south]").por(14, 1, 15, "packed_ice").por(15, 1, 14, "packed_ice")
    return p, (14, 1, 14)


GALO = ["......rr...........", ".....rrrr......nn..", ".....nnnn.....nnnn.", "...yynnonn....nnnnn", "....ynnnnn...nnn.nn", "......rnnnn.nnnn..n", "......nnnnnnnnnn...", ".....nnnnnnnnnnn...",
        ".....nnnnnnnnnn....", "......nnnnnnnn.....", ".......nnnnnn......", "........n..n.......", "........n..n.......", ".......nn.nn......."]


def penumbra():
    """Teatro de Sombras: a boca de cena com cortina roxa, uma tela acesa por trás, o galo de sombra do tamanho dela e a lua em cima do telhado."""
    p = casa(26, 28, mistura("dark_oak_planks*3|podzol*2|coarse_dirt*2|rooted_dirt"), mistura("polished_deepslate*2|deepslate_bricks*2"), "podzol")
    for x in range(L):                                                          # a lua minguante no chão, em quartzo
        for z in range(16):
            if math.hypot(x - M, z - RODA_Z) < 4.4 and math.hypot(x - M - 2.2, z - RODA_Z + .8) > 3.7:
                p.por(x, 0, z, mistura("calcite*3|smooth_quartz"))
    p.encher((2, 0, 16), (24, 0, 27), "polished_deepslate")
    p.encher((2, 1, 17), (24, 2, 27), mistura("dark_oak_planks*3|stripped_dark_oak_wood[axis=x]"))      # o palco
    p.encher((3, 2, 16), (23, 2, 16), "dark_oak_slab[type=top]").encher((3, 1, 16), (23, 1, 16), "purple_terracotta")
    for x in range(3, 24, 4):
        p.por(x, 1, 16, "waxed_copper_bulb[lit=true]")
    # a tela: vidro branco com luz atrás e o desenho em preto na frente
    for x in range(4, 23):
        for y in range(3, 19):
            p.por(x, y, 22, "white_stained_glass").por(x, y, 24, "ochre_froglight" if (x + y) % 2 else "white_concrete").por(x, y, 23, "air")
    for j, linha in enumerate(GALO):
        for i, ch in enumerate(linha):
            if ch != ".":
                p.por(4 + i, 17 - j, 21, {"n": "black_concrete", "r": "red_stained_glass", "y": "black_concrete", "o": "ochre_froglight"}[ch])
    for x in range(4, 23):                                                      # o morro e o capim da cena
        h = 3 + (1 if math.sin(x * .7) > .2 else 0)
        for y in range(3, h):
            p.por(x, y, 21, "black_concrete")
        if acaso(x, 2, 2) < .3 and p.ver(x, h, 21) is None:
            p.por(x, h, 21, "dark_oak_fence")
    # a caixa do palco
    pau = "stripped_dark_oak_log[axis=y]"
    for x in (2, 24):
        p.encher((x, 1, 17), (x, 20, 17), pau).encher((x, 3, 18), (x, 19, 26), mistura("dark_oak_planks*4|purple_terracotta")).encher((x, 3, 27), (x, 19, 27), pau)
    p.encher((3, 3, 27), (23, 19, 27), mistura("dark_oak_planks*4|deepslate_bricks"))
    p.encher((12, 3, 27), (13, 4, 27), "air")
    for x in range(3, 24):                                                      # a cortina, em dobras, presa dos lados
        aberto = min(x - 3, 23 - x)
        fundo = 18 + (x % 2)
        ate = 3 if aberto < 2 else 8 if aberto < 3 else 13 if aberto < 5 else 16
        for y in range(ate, 20):
            p.por(x, y, fundo, "purple_wool" if (x // 2) % 2 or y < ate + 1 else "magenta_wool" if y == ate else "purple_wool")
        p.por(x, ate, fundo, "yellow_wool") if aberto >= 2 else None
    p.encher((1, 20, 16), (25, 20, 27), "dark_oak_planks").encher((1, 20, 16), (25, 20, 16), "polished_blackstone")
    for k in range(4):                                                          # o frontão em degraus
        p.encher((3 + 3 * k, 21 + k, 17), (23 - 3 * k, 21 + k, 19), "dark_oak_planks" if k % 2 else "purple_terracotta")
    for dx in range(-4, 5):                                                     # a lua acesa
        for dy in range(-4, 5):
            if math.hypot(dx, dy) <= 3.4 and math.hypot(dx - 1.6, dy - .8) > 2.7 and p.dentro(M + dx, 21 + dy, 15):
                p.por(M + dx, 21 + dy, 15, "ochre_froglight")
    for x in (1, 25):
        p.encher((x, 0, 16), (x, 4, 16), "polished_blackstone_wall").por(x, 5, 16, "soul_lantern")
    for i, (x, z) in enumerate(((3, 11), (5, 13), (21, 13), (23, 11))):          # bancos da plateia, na beira da roda
        p.por(x, 1, z, "dark_oak_stairs[facing=%s]" % ("west" if x < M else "east"))
    bau(p, 20, 3, 25, "north", BAU)
    p.por(6, 3, 25, "barrel[facing=up]").por(7, 3, 25, "bookshelf").por(6, 4, 25, "lantern")
    p.encher((M - 1, 1, 15), (M + 1, 1, 15), "dark_oak_stairs[facing=south]")
    p.por(M, 3, 18, "dark_oak_stairs[facing=south]")
    return p, (M, 3, 18)


CASAS = dict(braseiro=braseiro, mare=mare, verdejar=verdejar, cascalho=cascalho, ventania=ventania, faisca=faisca, terreiro=terreiro, granizo=granizo, penumbra=penumbra)
LADEIRA = dict(cascalho=12, faisca=12, granizo=10, verdejar=10)
# o bioma do Mestre inclui rio; a casa da Maré fica na margem, em chão seco
SEM = {"mare": {"#minecraft:is_river"}, "granizo": {"minecraft:frozen_river"}}


def main():
    if sys.argv[1:2] == ["ver"]:
        pasta = Path(sys.argv[2])
        pasta.mkdir(parents=True, exist_ok=True)
        for nome in sys.argv[3:] or CASAS:
            p, _ = CASAS[nome]()
            p.fechar()
            ver(p, pasta / (nome + ".png"), 0)
            print(nome, "água que vaza:", p.vaza()[:4], "sem apoio:", p.sem_apoio()[:6])
        return
    mestres = {m["slug"]: m for m in json.loads((RECURSOS / "galetocraft_dados/aprendizado.json").read_text(encoding="utf-8"))["mestres"]}
    casas = {}
    for nome, f in CASAS.items():
        p, assento = f()
        p.fechar()
        alvo = DADOS / "structure/casa_de_mestre" / (nome + ".nbt")
        alvo.parent.mkdir(parents=True, exist_ok=True)
        alvo.write_bytes(p.bytes())
        casas[nome] = dict(assento=list(assento), roda=[M, 1, RODA_Z])
        gravar(DADOS / "worldgen/structure" / ("casa_de_mestre_%s.json" % nome), dict(type="galetocraft:solta", biomes="#galetocraft:has_structure/casa_de_mestre_" + nome, step="surface_structures",
               spawn_overrides={}, terrain_adaptation="beard_thin", peca="galetocraft:casa_de_mestre/" + nome, abaixo=0, ladeira=LADEIRA.get(nome, 8), na_agua=False))
        gravar(DADOS / "tags/worldgen/biome/has_structure" / ("casa_de_mestre_%s.json" % nome), dict(values=[b for b in mestres[nome]["biomas"] if b not in SEM.get(nome, ())]))
        print("%-10s %2d x %2d x %2d, %4d blocos" % (nome, *p.tam, sum(v[0] != "minecraft:air" for v in p.b.values())))
    gravar(DADOS / "tags/worldgen/structure/casa_de_mestre.json", dict(values=["galetocraft:casa_de_mestre_" + n for n in CASAS]))
    gravar(DADOS / "worldgen/structure_set/casas_dos_mestres.json", dict(placement=dict(type="minecraft:random_spread", spacing=22, separation=9, salt=24011847,
           exclusion_zone=dict(other_set="galetocraft:cidades", chunk_count=6)), structures=[dict(structure="galetocraft:casa_de_mestre_" + n, weight=1) for n in CASAS]))
    gravar(RECURSOS / "galetocraft_dados/casas_dos_mestres.json", casas)


if __name__ == "__main__":
    main()
