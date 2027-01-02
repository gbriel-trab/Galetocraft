"""As estátuas dos galetos: cada modelo aprovado, na pose parada, vira uma planta de blocos que o Castorocó sabe levantar.

Uso: python3 ferramentas/gerar_estatuas.py [espécie…]             (escreve em galetocraft/src/main/resources/data/galetocraft/structure/planta/estatua)
     python3 ferramentas/gerar_estatuas.py ver <folha.png> [espécie…]    (só desenha: o modelo e a estátua dele, de dois lados)
     python3 ferramentas/gerar_estatuas.py perto <folha.png> [espécie…]  (o mesmo, maior, e a estátua de três lados)
     python3 ferramentas/gerar_estatuas.py rosto <folha.png> <espécie[:y do alto]>…  (a cabeça de frente com os números de cada bloco, para acertar à mão)

Os modelos são só lidos. É estátua pintada, de bloco inteiro: onde o modelo ocupa quase metade do lugar de um bloco, ali vai um bloco, e a
cor que mais aparece naquele pedaço de pele escolhe o bloco. Parte mais fina que um bloco (canela, haste, antena) vira uma fileira. O que
a conta não resolve (quase sempre o olho e o bico) está em FICHAS, escrito à mão. Por dentro é oca.
"""
import json
import sys
from functools import cache
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

from render_geo import canto, carregar_animacao, cubos_do_modelo, desenhar, faces_do_modelo
from vilas import desenho as D
from vilas.pecas import Peca

RAIZ = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources"
PASTA = RAIZ / "data/galetocraft/structure/planta/estatua"
MODELOS, PELES = RAIZ / "assets/galetocraft/geckolib", RAIZ / "assets/galetocraft/textures/entity"
ESPECIES = ("pirococo cocorrego esporoco cocorak cocorion cocorvolt taturico axococo vagalo morcegalo espinhoco salambrasa quartzalo carangoco "
            "faiscoco libeloco castoroco mariposoco renacoco frankoco cabacoco sirenoco quetzalcoco wukoco garnaparte karakanto alvorante esporacus kintsugema cisnevao corveu alectarion vesperon abissario "
            "tartugalo polvoco baiaco martelion morsgard medusiria abissolume glacibala orcarrasco nidharok").split()

CORES = "white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split()
# a tinta: concreto e barro das dezesseis cores e mais uns poucos de cor lisa
TINTAS = {c + t: c + t for c in CORES for t in ("_concrete", "_terracotta")}
TINTAS.update(terracotta="terracotta", calcite="calcite", smooth_sandstone="sandstone_top", smooth_red_sandstone="red_sandstone_top", smooth_stone="smooth_stone",
              polished_blackstone="polished_blackstone", smooth_quartz="quartz_block_bottom", packed_mud="packed_mud", dripstone_block="dripstone_block",
              prismarine_bricks="prismarine_bricks", dark_prismarine="dark_prismarine", red_wool="red_wool", crimson_planks="crimson_planks", mangrove_planks="mangrove_planks",
              dark_oak_planks="dark_oak_planks", spruce_planks="spruce_planks", warped_planks="warped_planks")
TABUA = 60                                                                      # quanto a tábua, que tem risco, perde para a tinta lisa
FINO = 4                                                                        # pontos por lado de cada bloco
CHEIO = .42                                                                     # quanto do lugar o modelo tem de ocupar
GRUPOS = 10                                                                     # quantas cores uma estátua usa

# Blocos do pé ao alto de tudo.
ALTOS = dict(pirococo=22, cocorrego=20, esporoco=22, cocorak=18, cocorion=24, cocorvolt=20, taturico=14, axococo=16, vagalo=18, morcegalo=20, espinhoco=16, salambrasa=16,
             quartzalo=18, carangoco=16, faiscoco=18, libeloco=20, castoroco=16, mariposoco=20, renacoco=22, frankoco=18, cabacoco=20, sirenoco=20, quetzalcoco=24, wukoco=24,
             garnaparte=14, karakanto=20, alvorante=24, esporacus=18, kintsugema=18, cisnevao=22, corveu=23, alectarion=24, vesperon=18, abissario=19,
             tartugalo=15, polvoco=15, baiaco=14, martelion=16, morsgard=16, medusiria=21, abissolume=16, glacibala=17, orcarrasco=21, nidharok=19)

# As letras das tintas nos desenhos de FICHAS (cada ficha pode ter mais).
LETRAS = dict(w="white_concrete", k="black_concrete", y="yellow_concrete", o="orange_concrete", r="red_wool", s="smooth_sandstone", a="light_blue_concrete", c="cyan_concrete",
              z="blue_concrete", g="lime_concrete", p="purple_concrete", m="crimson_planks", t="yellow_terracotta", b="orange_terracotta", j="ochre_froglight",
              l="light_blue_terracotta")


def chapeu_do_cocorvolt(c):
    """O chapéu largo, reto, com a beira de ouro por cima e azul por baixo, e os dois brincos de raio nas pontas."""
    for q in [q for q in c if q[1] >= 15 and q[2] < 10 or c[q] == "prismarine_bricks"]:                 # e as faíscas soltas, que não são corpo
        del c[q]
    meio = 4
    for x in range(-5, 6):
        for z in range(-5, 6):
            beira = max(abs(x), abs(z))
            if beira <= 2:
                c[x, 15, meio + z] = "blue_terracotta"
            c[x, 16, meio + z] = "yellow_concrete" if beira == 5 else "blue_terracotta"
            if beira <= 3:
                c[x, 17, meio + z] = "yellow_concrete" if beira == 3 and x == z else "blue_terracotta"
            if beira <= 2 and (x or z):
                c[x, 18, meio + z] = "blue_terracotta"
            if beira <= 1:
                c[x, 18 + (beira == 0), meio + z] = "yellow_concrete" if beira == 0 else "blue_terracotta"
    c[0, 18, meio] = "blue_terracotta"
    for x in (-5, 5):
        c[x, 15, meio - 3] = "black_concrete"
        c[x, 14, meio - 3] = c[x, 13, meio - 3] = "yellow_concrete"


def eclipse_do_corveu(c):
    """O eclipse aberto, pintado por fora nas duas pontas do manto, com o fio que escorre dele."""
    for z, y in ((6, 11), (7, 11), (8, 11), (5, 10), (9, 10), (5, 9), (5, 8), (9, 8), (6, 7), (8, 7), (7, 6), (7, 5)):
        for lado in (-1, 1):
            c[max((q for q in c if q[1] == y and q[2] == z), key=lambda q: q[0] * lado)] = "red_concrete"


def coroa_do_alectarion(c):
    """O aro de ouro com as oito pedras e o rubi no meio, de pé em cima da crista, e a Pena-Lâmina na asa direita."""
    for q in [q for q in c if q[1] > 17]:
        del c[q]
    for x, y in ((0, 3), (2, 2), (3, 0), (2, -2), (0, -3), (-2, -2), (-3, 0), (-2, 2)):
        c[x, 21 + y, 5] = "smooth_quartz"
    for x, y in ((1, 3), (2, 3), (3, 2), (3, 1), (3, -1), (3, -2), (2, -3), (1, -3)):
        c[x, 21 + y, 5] = c[-x, 21 + y, 5] = "yellow_terracotta"
    c[0, 19, 5] = "yellow_terracotta"
    for y in (20, 21, 22):
        c[0, y, 5] = "red_concrete"
    for q in [q for q in c if q[0] == 0 and q[2] > 8 and c[q].startswith("yellow")]:                   # as três penas em foice: creme, filete e ponta escura
        c[q] = "smooth_quartz" if q[2] < 12 else "yellow_concrete" if q[2] < 14 else "blue_terracotta"
    for y in range(4, 11):
        z = min(q[2] for q in c if q[0] == 6 and q[2] < 12) + 2
        c[8, y, z] = "packed_ice" if y < 9 else "yellow_concrete"
        if y == 9:
            c[8, y, z - 1] = c[8, y, z + 1] = "yellow_concrete"
        if (7, y, z) not in c and y > 5:
            c[7, y, z] = "smooth_quartz"


def roupa_do_abissario(c):
    """O tricórnio de galão dourado com a pluma e a capa vermelha nas costas."""
    for q in [q for q in c if q[1] >= 16]:
        del c[q]
    for x in range(-5, 6):                                                                        # a aba: larga, erguida dos lados e com um bico na frente
        for z in range(-1, 9):
            if abs(x) + abs(z - 4) * .7 > 6.3:
                continue
            fora = abs(x) + 1 + abs(z - 4) * .7 > 6.3
            c[x, 16, z] = "yellow_concrete" if fora else "black_concrete"
            if abs(x) >= 4 and fora:
                c[x, 17, z] = "yellow_concrete"
                c[x, 16, z] = "black_concrete"
    c[0, 16, -2] = "yellow_concrete"
    for x in range(-2, 3):                                                                        # a copa
        for z in range(2, 7):
            c[x, 17, z] = "black_concrete"
            if abs(x) <= 1 and 2 < z < 6:
                c[x, 18, z] = "black_concrete"
    c[0, 17, 1] = c[0, 18, 2] = c[-1, 17, 1] = c[1, 17, 1] = "yellow_concrete"                    # o emblema
    for q in ((3, 17, 4), (3, 18, 4), (3, 18, 5), (3, 19, 5), (3, 20, 6), (3, 20, 7), (4, 20, 7), (4, 20, 8), (4, 19, 9), (4, 19, 5), (4, 19, 6)):
        c[q] = "red_wool"                                                                         # a pluma
    for y in range(2, 13):                                                                        # a capa
        costas = max((q[2] for q in c if q[1] == min(y + 1, 11) and abs(q[0]) <= 1 and q[2] < 12), default=9) + 1
        for x in range(-4 + (y > 10), 5 - (y > 10)):
            c[x, y, max(costas, 9) + (y < 5)] = "yellow_concrete" if y == 2 and x % 2 == 0 else "red_wool" if (x + y) % 5 else "red_concrete"


def armadura_do_vesperon(c):
    """Cada parte na cor dela: a crista roxa, a ombreira e as canelas de prata, o cachecol azul, a asa-espada com o fio de gelo e a asa caída."""
    for q in [q for q in c if q[2] >= 15 and abs(q[0]) <= 3 and (q[1] >= 5 or q[2] >= 20)]:                              # a cauda encolhida vira uma placa só: refaz em três foices
        del c[q]
    for (x, y, z), cor in list(c.items()):
        if y >= 16 and z < 14:
            nova = "purple_concrete"
        elif x >= 8 and z >= 13 and y <= 10:                                                           # a lâmina
            nova = "light_blue_concrete" if (y + z) % 3 == 0 else "white_concrete"
        elif x >= 4 and y >= 10:                                                                       # a ombreira, de placa em placa
            nova = "gray_concrete" if (y * 2 + z) % 5 == 0 else "smooth_stone"
        elif x <= -4:                                                                                  # a asa que não obedece
            nova = "magenta_concrete" if cor.startswith("magenta") or (x * 2 - y) % 9 == 0 else "blue_terracotta"
        elif y in (11, 12):
            nova = "blue_concrete"
        elif y == 0:
            nova = "orange_terracotta"
        elif y < 6 and cor in ("light_blue_terracotta", "white_concrete", "terracotta"):
            nova = "smooth_stone"
        else:
            nova = "black_concrete"
        c[x, y, z] = nova
    # cada foice sai das costas, sobe, dobra e aponta para o chão; grossa na base, fina na ponta de gelo
    for x0, curva in ((0, [(13, 11), (16, 16), (19.5, 18.4), (23.2, 17.4), (26, 12.5)]), (1, [(13, 10), (16, 13.6), (19.5, 14.8), (23, 13.2), (25, 9)]), (-1, [(13, 9), (16, 11), (19, 11.2), (21.6, 9), (22.8, 5.6)])):
        n = 60
        for i in range(n + 1):
            u = i / n * (len(curva) - 1); k = min(int(u), len(curva) - 2); f = u - k
            q = [curva[max(0, min(len(curva) - 1, k + d))] for d in (-1, 0, 1, 2)]                       # passa redonda por todos os pontos
            z, y = (.5 * (2 * q[1][m] + (q[2][m] - q[0][m]) * f + (2 * q[0][m] - 5 * q[1][m] + 4 * q[2][m] - q[3][m]) * f * f + (3 * q[1][m] - q[0][m] - 3 * q[2][m] + q[3][m]) * f ** 3) for m in (0, 1))
            for d in range(2 if i < .72 * n else 1):
                c.setdefault((x0, round(y) - d, round(z)), "light_blue_concrete" if i > .74 * n else "blue_concrete" if d == 0 else "black_concrete")


def asas_do_pirococo(c):
    """As penas vermelhas de fogo vivo, com as pontas em laranja e ouro, e o dourado da cauda."""
    for (x, y, z), cor in list(c.items()):
        if cor == "crimson_planks" and (abs(x) >= 3 or z >= 6) and y > 3:
            c[x, y, z] = "red_wool" if (x + 2 * y + z) % 3 else "red_concrete"
    for x, z in {(q[0], q[2]) for q in c if abs(q[0]) >= 4 and q[1] < 12}:
        ponta = min(q[1] for q in c if q[0] == x and q[2] == z)
        if ponta >= 2:
            for dy, cor in enumerate(("yellow_concrete", "orange_concrete")):
                if (x, ponta + dy, z) in c and ponta + dy < 9:
                    c[x, ponta + dy, z] = cor


def casco_do_tartugalo(c):
    """O casco de musgo com a estrela-guia acesa bem no alto."""
    for q in [q for q in c if c[q] == "lime_concrete"]:
        c[q] = "moss_block"
    topo = {}
    for x, y, z in c:
        if z >= 7 and (y > topo.get((x, z), -1)):
            topo[x, z] = y
    meio = 12
    for x, z in ((0, -3), (0, -2), (0, -1), (0, 0), (0, 1), (0, 2), (0, 3), (-3, 0), (-2, 0), (-1, 0), (1, 0), (2, 0), (3, 0), (-1, -1), (1, -1), (-1, 1), (1, 1)):
        if (x, meio + z) in topo:
            c[x, topo[x, meio + z], meio + z] = "ochre_froglight" if x == z == 0 else "yellow_concrete"


def plumagem_do_nidharok(c):
    """Pena roxa nas costas, pedra-negra no peito e nas pernas, a asa rasgada em vinho e as garras de osso."""
    for (x, y, z), cor in list(c.items()):
        conta = (x * 5 + y * 3 + z * 7) % 11
        if cor == "blue_concrete":
            c[x, y, z] = "purple_concrete" if conta < 4 else "blue_terracotta"
        elif cor == "blue_terracotta":
            c[x, y, z] = "purple_concrete" if conta == 0 else "black_concrete" if conta < 4 else "polished_blackstone"
        elif cor == "magenta_terracotta" and y > 1:
            c[x, y, z] = "crimson_planks"


def pele_do_polvoco(c):
    """Lilás em cima e roxo embaixo, com manchas, e as ventosas rosadas na ponta dos braços."""
    for (x, y, z), cor in list(c.items()):
        if cor == "purple_concrete":
            c[x, y, z] = "amethyst_block" if y >= 9 and (x * 3 + y * 5 + z * 2) % 7 < 2 or y == 10 else "purple_wool" if y >= 5 else "purple_concrete" if (x + y + z) % 5 else "purple_wool"


# O acerto à mão. Lugares contados do meio: x para a esquerda de quem o olha de frente, y do chão, z da frente para trás.
#   troca   {tinta que a conta escolheu: a que fica melhor}, ou [(função de x, y, z que diz onde, {…}), …]
#   poe     {(x, y, z): tinta, ou None para tirar}, antes do rosto
#   pes     quantas camadas, do chão para cima, ficam sem nada no meio, para os dois pés não virarem um só
#   rosto   (y da primeira linha, linhas): pinta o bloco mais da frente, linha por linha, com o meio da linha no x = 0; letra maiúscula põe
#           mais um bloco na frente (o bico), - tira o da frente e . deixa como está; onde não há corpo, põe um ao lado do vizinho de dentro
#   vidro   daqui para fora (em x), a asa tem borda pintada e miolo desta tinta
#   mao     função que mexe direto nos blocos, antes do rosto
FICHAS = {
    "pirococo": dict(troca={"magenta_concrete": "crimson_planks", "blue_concrete": "purple_concrete", "light_blue_terracotta": "white_concrete"}, mao=asas_do_pirococo, pes=2, rosto=(21, [
        "..ror..", "..ror..", "..ppp..", ".ypppy.", ".ykwky.", ".ssYss.", ".srrrs.", "..srs..", "wppsppw", ".wpjpw.", "..wjw..", "..sss..", "..sss..", "..sss..", "..sss..", "...s..."])),
    "cocorrego": dict(troca=[(lambda x, y, z: y >= 17, {"light_blue_concrete": "blue_concrete"})], poe={(1, 15, 0): None, (-1, 15, 0): None}, rosto=(15, [".wkykw.", "..aya.."])),
    "esporoco": dict(troca=[(lambda x, y, z: x >= 6, {"pink_terracotta": "red_concrete", "orange_terracotta": "red_concrete"})], pes=2, rosto=(15, [".kssk..", ".gyyg..", ".srrs..", ".srrs..", ".ssss..", ".ssss..", "..ss...", "..ss..."])),
    "cocorak": dict(troca={"blue_concrete": "purple_concrete"}, rosto=(12, [".pysyp.", "..sYs..", ".srrrs.", "..srs.."])),
    "cocorion": dict(troca={"light_blue_terracotta": "white_concrete", "lime_terracotta": "green_concrete"}, rosto=(19, [
        ".r...r.", "..r.r..", ".kgrgk.", "..wYw..", ".......", "..r.r..", "...r...", "..r.r.."])),
    "cocorvolt": dict(mao=chapeu_do_cocorvolt, rosto=(14, [".akdka.", ".lyYyl.", ".lrrrl.", ".llrll.", ".ydddy.", ".dydyd.", ".nnynn.", ".ydydy.",
                                                                ".ydydy.", "..dyd..", "...d..."], dict(d="blue_terracotta", n="brown_terracotta"))),
    "taturico": dict(rosto=(9, [".tt...tt.", ".wk...kw.", ".wkyyykw.", "...srs...", "..sssss..", "..sssss..", "..sssss.."])),
    "axococo": dict(rosto=(10, [".kw.wk.", "lkzszkl", ".pyyyp.", "..sps.."], dict(p="pink_concrete"))),
    "vagalo": dict(troca=[(lambda x, y, z: y >= 8, {"smooth_red_sandstone": "red_wool"}), (lambda x, y, z: abs(x) <= 1 and y in (4, 5), {"lime_concrete": "ochre_froglight"}),
                          (lambda x, y, z: True, {"smooth_red_sandstone": "yellow_terracotta"})], poe={(4, 17, 3): "ochre_froglight", (3, 17, 3): None, (-4, 17, 3): "ochre_froglight"},
                   rosto=(15, ["..rrr..", "..rrr..", ".krrrk.", ".kkrkk.", ".wkykw.", ".ssyss.", "..srs..", "..srs..", "..sss.."])),
    "morcegalo": dict(pes=2, rosto=(13, [".ykrky.", ".ky.yk."])),
    "espinhoco": dict(rosto=(10, [".wkbkw.", ".syyys.", ".srrrs.", "..rrr..", ".sssss.", ".sssss.", "..sss..", "...s..."], dict(b="red_terracotta"))),
    "salambrasa": dict(troca={"pink_terracotta": "mangrove_planks", "red_wool": "red_concrete"}, poe={(3, 10, 4): "yellow_concrete", (3, 9, 2): "yellow_concrete", (3, 7, 3): "orange_concrete", (-4, 8, 5): "orange_concrete"},
                       rosto=(9, [".jkYkj.", "..ryr..", "..rrr.."])),
    "quartzalo": dict(poe={(0, 13, 0): None, (-2, 12, 0): None}, rosto=(13, [".wkbkw.", ".syyys.", ".srrrs.", "..srs.."])),
    "carangoco": dict(troca={"red_wool": "red_concrete"}, poe={(0, 9, 0): None}, rosto=(11, [".wkrkw.", ".syyys.", ".srrrs.", ".ssrss."])),
    "faiscoco": dict(troca={"red_wool": "red_concrete"}, poe={(0, 6, 1): "ochre_froglight", (0, 5, 1): "ochre_froglight"}, rosto=(13, [".rrrrr.", ".kykyk.", ".syyys.", ".srrrs.", "..srs.."])),
    "libeloco": dict(rosto=(15, [".zkrkz.", ".wkykw.", ".wwrww.", "..wrw.."]), vidro=(4, "light_blue_stained_glass")),
    "castoroco": dict(troca=[(lambda x, y, z: y >= 13, {"orange_concrete": "red_wool"}), (lambda x, y, z: True, {"orange_concrete": "orange_terracotta"})],
                      rosto=(13, ["..rrr..", ".wkbkw.", ".syyys.", "..yyy..", "..www..", "...r..."])),
    "mariposoco": dict(poe={(1, 12, 0): None}, rosto=(14, [".mmmmm.", ".wpmpw.", ".mmymm.", "..rrr..", "..srs.."])),
    "renacoco": dict(troca={"pink_concrete": "crimson_planks"}, pes=1, rosto=(18, ["..kwk..", "..aoa..", "...r...", "...r...", ".......", "..www..", ".wzwzw.", "..zzz..", "...z..."])),
    "frankoco": dict(rosto=(16, ["..y....", "...y...", ".gkgkg.", ".gwywg.", "..ryr.."], dict(g="lime_terracotta"))),
    "cabacoco": dict(troca={"pink_concrete": "magenta_terracotta", "magenta_concrete": "purple_stained_glass"}, poe={(0, 14, 4): "ochre_froglight", (0, 13, 4): "ochre_froglight"},
                     rosto=(11, [".srrrs.", ".sssss.", ".kwykw.", ".ssyss.", ".srrrs.", "..sss.."])),
    "sirenoco": dict(troca={"blue_terracotta": "blue_concrete"}, rosto=(16, ["..tat..", "..kwk..", "..wyw..", "..wzw..", "..www..", "..www..", ".......", "..a.a..", "...a..."])),
    "quetzalcoco": dict(troca=[(lambda x, y, z: abs(x) >= 8 and z >= 14, {"yellow_terracotta": "lime_terracotta"})], rosto=(22, [
        ".rrrrr.", ".rrrrr.", ".rtttr.", ".ttttt.", ".kgsgk.", ".ssyss.", "..srs..", ".......", "..ttt..", "..tgt..", "...t..."])),
    "wukoco": dict(rosto=(20, ["..yyy..", "..ksk..", ".ysOsy.", "..yry.."])),
    "garnaparte": dict(rosto=(9, [".ckskc.", "..yYy..", ".ttrtt.", ".ttrtt.", "..ttt..", "...t..."])),
    "karakanto": dict(rosto=(13, [".ttstt.", ".tkykt.", ".......", "..srs..", ".sssss.", ".ssrss.", ".ssrss.", "..srs..", "...s..."])),
    "alvorante": dict(troca=[(lambda x, y, z: y >= 16, {"magenta_terracotta": "white_terracotta", "pink_concrete": "red_wool"}),
                             (lambda x, y, z: y in (0, 3), {"magenta_terracotta": "light_blue_terracotta", "blue_terracotta": "light_blue_terracotta"}),
                             (lambda x, y, z: y < 7, {"magenta_terracotta": "white_concrete", "blue_terracotta": "light_blue_terracotta"}),
                             (lambda x, y, z: y < 16, {"magenta_terracotta": "light_blue_terracotta"})],
                      rosto=(19, [".wkwkw.", ".wapaw.", ".wwrww.", "..wrw..", ".......", "..lrl..", "...r...", "wwwwwww", ".wwwww.", "..www..", "...w..."], dict(p="white_terracotta"))),
    "esporacus": dict(rosto=(13, [".ttttt.", ".ttbtt.", ".tkykt.", ".tsYst.", "..srs..", ".vsssv.", "..vsv..", "..svs..", "..vsv..", ".v...v."], dict(v="green_concrete"))),
    "kintsugema": dict(troca={"white_terracotta": "smooth_quartz"}, rosto=(16, ["..zzw..", "..zzw..", "..zww..", "..www..", "..kyk..", "..wYw..", ".......", ".......", ".....y.", "......y", "......y"])),
    "cisnevao": dict(troca=[(lambda x, y, z: 5 < y < 13, {"smooth_red_sandstone": "white_concrete"}), (lambda x, y, z: y > 14, {"blue_concrete": "light_blue_concrete"}),
                            (lambda x, y, z: y < 11, {"light_blue_terracotta": "light_blue_concrete"})],
                     rosto=(18, ["...y...", ".yyyyy.", ".wkYkw.", "..zaz..", "..zaz..", "...z...", "...y...", "..yzy..", ".yzazy.", ".yzazy.", "..yzy..", "...y..."])),
    "corveu": dict(troca=[(lambda x, y, z: y == 0, {"white_concrete": "blue_terracotta", "light_blue_terracotta": "blue_terracotta"}), (lambda x, y, z: True, {"pink_terracotta": "red_wool"})],
                   mao=eclipse_do_corveu, rosto=(18, ["..krk..", ".krkrk.", "..kWk..", "..rrr..", "..rrr..", ".krrrk.", "..krk.."])),
    "alectarion": dict(troca=[(lambda x, y, z: y < 7, {"yellow_terracotta": "blue_terracotta", "smooth_red_sandstone": "yellow_concrete"})], mao=coroa_do_alectarion,
                       rosto=(16, ["..rrr..", ".wwrww.", ".wwYww.", "..wrw..", "kwwrwwk", "wkwwwkw", "wwkwkww", "wwwkwww", "yyyYyyy", "ddydydd", ".dydyd.", "..ddd.."],
                              dict(w="smooth_quartz", d="blue_terracotta"))),
    "abissario": dict(mao=roupa_do_abissario, rosto=(15, ["kkkkkkk", "gyyoyyg", "ggoOogg", "cgrRrgc", "acgrgca", "cagggac", ".c.k.c."], dict(g="gray_concrete", c="prismarine_bricks", a="warped_planks"))),
    "tartugalo": dict(mao=casco_do_tartugalo, rosto=(10, ["kw...wk", "kb...bk", "s.yYy.s", "..rrr..", "..r.r.."])),
    "polvoco": dict(mao=pele_do_polvoco, rosto=(10, ["kk...kk", "vvk.kvv", ".vkokv.", "uuoOouu", "uueueuu", "usuuusu", "uusssuu"], dict(v="verdant_froglight", e="pink_terracotta", u="purple_wool"))),
    "baiaco": dict(rosto=(9, ["kk.....kk", ".wkk.kkw.", ".wwk.kww.", "...oOo...", "...rrr...", "...r.r..."])),
    "martelion": dict(troca={"white_terracotta": "smooth_sandstone"}, rosto=(10, ["bkkkbbbbbbbkkkb", "bbyykbbYbbkyybb", "......rrr......", "......r.r......"])),
    "morsgard": dict(troca=[(lambda x, y, z: y >= 13, {"prismarine_bricks": "packed_ice", "light_blue_concrete": "blue_ice"}), (lambda x, y, z: True, {"white_terracotta": "smooth_sandstone"})],
                     rosto=(12, [".ssslsss.", ".skalaks.", ".sssYsss.", ".ssdsdss.", ".ssesess.", ".csdsdsc.", ".scesecs.", ".csdsdsc.", ".ssysyss."], dict(d="red_terracotta", e="orange_terracotta"))),
    "medusiria": dict(troca=[(lambda x, y, z: y >= 14 or abs(x) <= 3 and y <= 10, {"blue_concrete": "purple_wool"})],
                      rosto=(16, ["yukwwwkuy", "yupwYwpuy", ".yywewyy.", "...eee..."], dict(u="purple_wool", e="pink_concrete"))),
    "abissolume": dict(troca={"prismarine_bricks": "sea_lantern"}, rosto=(10, ["qdd..dq", "dwkwkwd", "dkkkkkd", "dwrrrwd", "ddwdwdd"], dict(q="sea_lantern", d="blue_terracotta", r="red_concrete"))),
    "glacibala": dict(troca={"prismarine_bricks": "packed_ice"}, rosto=(8, [".kykwkyk.", ".wwyYyww."])),
    "orcarrasco": dict(troca=[(lambda x, y, z: y >= 16 or y <= 4, {"orange_concrete": "red_wool"})],
                       rosto=(16, ["..kkk..", ".kysyk.", ".kkSkk.", "..rwr..", "..owo..", "..ywy.."])),
    "nidharok": dict(mao=plumagem_do_nidharok, poe={(4, 7, 9): "shroomlight", (3, 7, 8): "shroomlight", (3, 6, 8): "shroomlight", (2, 6, 8): "shroomlight", (3, 5, 9): "shroomlight"},
                     rosto=(12, ["h.vvv.h", "hvvvvvh", "hhvvvhh", ".hhhhh.", ".ednde.", ".ddNdd.", "..rdr..", "..rdr.."],
                            dict(h="white_terracotta", v="red_concrete", d="black_concrete", e="pearlescent_froglight", n="gray_concrete"))),
    "vesperon": dict(mao=armadura_do_vesperon, rosto=(15, ["..www..", ".wwkww.", ".kakak.", "..kSk..", ".zrrrz.", ".zzrzz.", "..wzw..", "..wkw..", "...w..."], dict(s="smooth_stone"))),
}


# ------------------------------------------------------------------ do modelo aos pontos
@cache
def modelo(id_):
    """Os cubos da pose parada e a pele."""
    geo = json.loads((MODELOS / "models/entity" / (id_ + ".geo.json")).read_text("utf-8-sig"))
    anim = carregar_animacao(MODELOS / "animations/entity" / (id_ + ".animation.json"), "animation.%s.idle" % id_)
    pele = np.asarray(Image.open(PELES / (id_ + ".png")).convert("RGBA"), float)
    g = geo["minecraft:geometry"][0]["description"]
    folha = (pele.shape[1] / g.get("texture_width", pele.shape[1]), pele.shape[0] / g.get("texture_height", pele.shape[0]))
    cubos = [(osso, A, b, np.array(de, float), np.array(ate, float), rets) for osso, (A, b), de, ate, rets in cubos_do_modelo(geo, anim) if rets]
    cantos = np.array([A @ np.array(p) + b for _, A, b, de, ate, _ in cubos for p in _vertices(de, ate)])
    return cubos, pele, folha, cantos.min(0), cantos.max(0), (geo, anim)


def _vertices(de, ate):
    return [(x, y, z) for x in (de[0], ate[0]) for y in (de[1], ate[1]) for z in (de[2], ate[2])]


def _ler(pele, folha, u, v):
    x = np.clip((u * folha[0]).astype(int), 0, pele.shape[1] - 1)
    y = np.clip((v * folha[1]).astype(int), 0, pele.shape[0] - 1)
    return pele[y, x]


class Grade:
    """O modelo repartido em blocos de k pixels, com o canto dela empurrado de d."""

    def __init__(self, id_, k, d):
        cubos, pele, folha, menor, maior, _ = modelo(id_)
        self.id, self.k, self.d = id_, k, np.array(d, float)
        self.menor = np.floor((menor - self.d) / k).astype(int) - 1
        self.tam = np.ceil((maior - self.d) / k).astype(int) + 1 - self.menor
        eixo = [((np.arange(t * FINO) + .5) / FINO + m) * k + e for t, m, e in zip(self.tam, self.menor, self.d)]
        self.pontos = np.zeros([t * FINO for t in self.tam], bool)
        for _, A, b, de, ate, rets in cubos:
            pano = (ate - de < 1e-6).any()
            folga = np.where(ate - de < 1e-6, .45 * k, 0)                       # pena de grossura nenhuma ganha corpo
            d2, a2 = de - folga, ate + folga
            q = np.array([A @ np.array(p) + b for p in _vertices(d2, a2)])
            i0, i1 = ([int(np.searchsorted(e, v)) for e, v in zip(eixo, l)] for l in (q.min(0), q.max(0)))
            if any(a >= z for a, z in zip(i0, i1)):
                continue
            g = np.stack(np.meshgrid(*[e[a:z] for e, a, z in zip(eixo, i0, i1)], indexing="ij"), -1)
            p = (g - b) @ np.linalg.inv(A).T
            dentro = ((p >= d2) & (p <= a2)).all(-1)
            if pano:                                                            # e só onde há tinta
                face, r = next(iter(rets.items()))
                o, e1, e2 = (np.array(canto(face, de, ate, u, v), float) for u, v in ((0, 0), (1, 0), (0, 1)))
                e1, e2 = e1 - o, e2 - o
                u, v = ((p - o) @ e1) / (e1 @ e1), ((p - o) @ e2) / (e2 @ e2)
                dentro &= (u >= 0) & (u < 1) & (v >= 0) & (v < 1) & (_ler(pele, folha, r[0] + u * (r[2] - r[0]), r[1] + v * (r[3] - r[1]))[..., 3] > 60)
            self.pontos[i0[0]:i1[0], i0[1]:i1[1], i0[2]:i1[2]] |= dentro
        t = self.tam
        self.quanto = self.pontos.reshape(t[0], FINO, t[1], FINO, t[2], FINO).mean((1, 3, 5))

    def erro(self):
        return float(np.minimum(self.quanto, 1 - self.quanto).sum())

    def bloco(self, p):
        """Em que bloco cai este ponto do modelo."""
        return np.floor((np.asarray(p) - self.d) / self.k).astype(int) - self.menor

    def tapado(self, p):
        i = np.floor(((p - self.d) / self.k - self.menor) * FINO).astype(int)
        ok = ((i >= 0) & (i < np.array(self.pontos.shape))).all(-1)
        r = np.zeros(len(p), bool)
        r[ok] = self.pontos[tuple(i[ok].T)]
        return r

    def fileiras(self):
        """Os blocos por onde passa o meio de cada parte comprida e mais fina que um bloco."""
        r = set()
        for _, A, b, de, ate, _ in modelo(self.id)[0]:
            s = np.sort(ate - de)
            if s[0] < 1e-6 or s[1] > self.k * 1.05 or s[2] < self.k * .8 or s[1] < self.k * .3:
                continue
            e = int(np.argmax(ate - de))
            meio = np.repeat(((de + ate) / 2)[None], 40, 0)
            meio[:, e] = np.linspace(de[e] + .3 * self.k * (s[2] > self.k), ate[e] - .3 * self.k * (s[2] > self.k), 40)
            r |= {tuple(int(v) for v in q) for q in self.bloco(meio @ A.T + b)}
        return r

    def pintas(self):
        """Cada pedacinho de pele que se vê: em que bloco cai, a cor e quanto conta."""
        cubos, pele, folha, *_ = modelo(self.id)
        onde, cor, peso = [], [], []
        for osso, A, b, de, ate, rets in cubos:
            w = 2.2 if osso.startswith("barbela") or osso.startswith("bico") else 1.6 if osso.startswith("crista") else 3 if osso == "cabeca" and np.prod(np.maximum(ate - de, .2)) < 30 else 1
            for face, r in rets.items():
                nu, nv = max(1, int(round(abs(r[2] - r[0])))), max(1, int(round(abs(r[3] - r[1]))))
                u, v = [q.ravel() for q in np.meshgrid((np.arange(nu) + .5) / nu, (np.arange(nv) + .5) / nv, indexing="ij")]
                o, e1, e2 = (np.array(canto(face, de, ate, i, j), float) for i, j in ((0, 0), (1, 0), (0, 1)))
                n = np.cross(e1 - o, e2 - o)
                n = n / (np.linalg.norm(n) + 1e-9)
                if n @ ((de + ate) / 2 - o) > 0:
                    n = -n
                q, m = (o + u[:, None] * (e1 - o) + v[:, None] * (e2 - o)) @ A.T + b, A @ n * .3 * self.k
                c = _ler(pele, folha, r[0] + u * (r[2] - r[0]), r[1] + v * (r[3] - r[1]))
                ok = (c[:, 3] > 60) & ~self.tapado(q + m)
                onde.append(self.bloco((q - m)[ok]))
                cor.append(c[ok, :3])
                peso.append(np.full(ok.sum(), w, float))
        return np.concatenate(onde), np.concatenate(cor), np.concatenate(peso)


# ------------------------------------------------------------------ as cores
def lab(c):
    c = np.asarray(c, float)[..., :3] / 255
    c = np.where(c > .04045, ((c + .055) / 1.055) ** 2.4, c / 12.92) @ np.array([[.4124, .2126, .0193], [.3576, .7152, .1192], [.1805, .0722, .9505]]) / np.array([.9505, 1, 1.089])
    f = np.where(c > .008856, np.cbrt(c), 7.787 * c + 16 / 116)
    return np.stack([116 * f[..., 1] - 16, 500 * (f[..., 0] - f[..., 1]), 200 * (f[..., 1] - f[..., 2])], -1)


@cache
def tintas():
    nomes = list(TINTAS)
    return nomes, lab(np.array([D.textura("block/" + t)[..., :3].reshape(-1, 3).mean(0) for t in TINTAS.values()])), np.array([TABUA * n.endswith("_planks") for n in nomes])


def grupos(cores, n, voltas=30):
    """As n cores que mais se destacam numa pele."""
    c = lab(cores)
    c = c[np.random.default_rng(7).permutation(len(c))[:6000]]
    meio = [c[np.argmin(((c - c.mean(0)) ** 2).sum(-1))]]
    while len(meio) < n:                                                        # começa pelas mais diferentes entre si
        d = np.min([((c - m) ** 2).sum(-1) for m in meio], 0)
        meio.append(c[np.argsort(d)[int(len(d) * .985)]])
    meio = np.array(meio)
    for _ in range(voltas):
        qual = np.argmin(((c[:, None] - meio[None]) ** 2).sum(-1), 1)
        meio = np.array([c[qual == i].mean(0) if (qual == i).any() else meio[i] for i in range(n)])
    return meio


# ------------------------------------------------------------------ a estátua
@cache
def corpo(id_, alto):
    """{(x, y, z): tinta}: x para a esquerda do galeto contado do meio, y do chão, z da frente para trás."""
    menor, maior = modelo(id_)[3:5]
    k = (maior[1] - max(0, menor[1])) / alto
    chao = max(0, menor[1])                                                     # quem voa ou anda de nuvem também encosta no pedestal
    g = min((Grade(id_, k, (.5 * k, chao, dz * k)) for dz in np.arange(0, 1, .25)), key=Grade.erro)      # crista e bico numa fileira só, no meio
    vox = {tuple(int(a) for a in q) for q in np.argwhere(g.quanto >= CHEIO)} | g.fileiras()
    onde, cor, peso = g.pintas()
    meios = grupos(cor, GRUPOS)
    nomes, claros, custo = tintas()
    tinta = [nomes[int(np.argmin(((claros - m) ** 2 @ (.45, 1, 1)) + custo))] for m in meios]      # errar a cor é pior que errar o claro e o escuro
    qual = np.argmin(((lab(cor)[:, None] - meios[None]) ** 2).sum(-1), 1)
    votos = {}
    for q, t, w in zip(onde, qual, peso):
        votos.setdefault(tuple(int(a) for a in q), np.zeros(GRUPOS))[t] += w
    meio = -g.menor[0] - 1                                                      # o bloco do meio, onde cai o x = 0 do modelo
    frente, chao = min(q[2] for q in vox), min(q[1] for q in vox)
    r = {}
    for q in vox:
        v = votos.get(q)
        if v is None:                                                           # ninguém pintou bem ali: a cor de quem está mais perto
            v = sum(votos[o] for o in sorted(votos, key=lambda o: sum((a - b) ** 2 for a, b in zip(o, q)))[:3])
        r[int(q[0] - meio), int(q[1] - chao), int(q[2] - frente)] = tinta[int(np.argmax(v))]
    return r


def pronta(id_, alto=None):
    f = FICHAS.get(id_, {})
    c = ligado(corpo(id_, alto or ALTOS[id_]))
    trocas = f.get("troca", {})
    for onde, qual in [(lambda x, y, z: True, trocas)] if isinstance(trocas, dict) else trocas:
        c = {q: qual.get(t, t) if onde(*q) else t for q, t in c.items()}
    for q in [q for q in c if q[0] == 0 and q[1] < f.get("pes", 0)]:
        del c[q]
    for q, t in f.get("poe", {}).items():
        c.pop(q, None) if t is None else c.__setitem__(q, t)
    if "mao" in f:
        f["mao"](c)
    if "rosto" in f:
        alto_, linhas, *mais = f["rosto"]
        for i, linha in enumerate(linhas):
            assert len(linha) % 2, "%s: linha %d do rosto sem meio" % (id_, i)
            fundo = {}
            for j in sorted(range(len(linha)), key=lambda j: abs(j - len(linha) // 2)):                   # do meio para fora
                fundo[j] = _retocar(c, linha[j], {**LETRAS, **(mais[0] if mais else {})}, len(linha) // 2 - j, alto_ - i, fundo.get(j + 1 if j < len(linha) // 2 else j - 1))
    if "vidro" in f:
        daqui, tinta = f["vidro"]
        asa = {(q[0], q[1]) for q in c if abs(q[0]) >= daqui}
        for q in list(c):
            if (q[0], q[1]) in asa and all((q[0] + a, q[1] + b) in asa or abs(q[0] + a) < daqui for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                c[q] = tinta
    return ligado(c)


def _retocar(c, letra, tinta, x, y, vizinho):
    """Muda o bloco mais da frente nesta coluna e devolve o z dele; onde não há nenhum, põe um na altura do vizinho."""
    z = next((z for z in range(-2, 40) if (x, y, z) in c), None)
    if letra == ".":
        return z if z is not None else vizinho
    if letra == "-":
        c.pop((x, y, z), None)
        return z
    if z is None or vizinho is not None and z > vizinho + 5:                    # o que aparece ali já é outra coisa, lá atrás
        z = vizinho
    assert z is not None, "letra %s no vazio em %d, %d" % (letra, x, y)
    c[x, y, z - letra.isupper()] = tinta[letra.lower()]
    return z


VIZINHOS = ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))


def casca(c):
    return {q: t for q, t in c.items() if not all((q[0] + a, q[1] + b, q[2] + d) in c for a, b, d in VIZINHOS)}


def ligado(c, pouco=3):
    """Emenda ao corpo o que ficou solto por perto e tira o resto."""
    c = dict(c)
    while fora := soltos(c):
        de, fila, achou = {q: None for q in c if q not in fora}, [q for q in c if q not in fora], None
        while fila and not achou:
            nova = []
            for q in fila:
                for a, b, d in VIZINHOS:
                    o = (q[0] + a, q[1] + b, q[2] + d)
                    if o in de or o[1] < 0:
                        continue
                    de[o] = q
                    if o in fora:
                        achou = o
                        break
                    nova.append(o)
                if achou:
                    break
            fila = nova
        ponte, q = [], de[achou]
        while de[q] is not None:
            ponte.append(q)
            q = de[q]
        if len(ponte) <= pouco:
            c.update((q, c[achou]) for q in ponte)
        else:                                                                   # longe demais: fora o pedaço inteiro
            fila = [achou]
            while fila:
                q = fila.pop()
                if c.pop(q, None) is not None:
                    fila += [o for o in ((q[0] + a, q[1] + b, q[2] + d) for a, b, d in VIZINHOS) if o in fora and o in c]
    return c


def soltos(c):
    """Os pedaços que não se ligam por nenhum lado ao que está no chão."""
    falta, fila = set(c), [q for q in c if q[1] == 0]
    falta -= set(fila)
    while fila:
        q = fila.pop()
        for a, b, d in VIZINHOS:
            o = (q[0] + a, q[1] + b, q[2] + d)
            if o in falta:
                falta.discard(o)
                fila.append(o)
    return falta


def pedestal(id_, c):
    """Um degrau de tijolo de pedra em volta de uma laje lisa, com uma tira da cor de cada elemento. Só debaixo dos pés: asa e rabo passam por fora."""
    pes = [q for q in c if q[1] <= 2]
    x0, x1, z0, z1 = min(q[0] for q in pes) - 1, max(q[0] for q in pes) + 1, min(q[2] for q in pes) - 1, max(q[2] for q in pes) + 1
    lado = max(-x0, x1)                                                         # a cabeça no meio, os dois lados iguais
    x0, x1 = -lado, lado
    r, cores = {}, [CORES_DOS_ELEMENTOS[e] for e in elementos(id_)]
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 1, z1 + 2):
            r[x, -2, z] = "grass_block"                                         # aqui tem de haver chão; ninguém o vê
            fora = [n for n, v in (("west", x < x0), ("east", x > x1), ("north", z < z0), ("south", z > z1)) if v]
            if len(fora) == 2:
                r[x, -1, z], r[x, 0, z] = "chiseled_stone_bricks", "lantern"
            elif fora:
                r[x, -1, z] = "stone_brick_stairs[facing=%s,half=bottom]" % dict(west="east", east="west", north="south", south="north")[fora[0]]
            else:
                tira = x in (x0, x1) or z in (z0, z1)
                r[x, -1, z] = cores[(x + z) % len(cores)] if tira else "smooth_stone"
    return r


CORES_DOS_ELEMENTOS = {"Fogo": "orange_concrete", "Água": "light_blue_concrete", "Planta": "green_concrete", "Terra": "brown_terracotta", "Ar": "white_concrete", "Elétrico": "yellow_concrete",
                       "Gelo": "cyan_concrete", "Escuridão": "purple_concrete"}


@cache
def elementos(id_):
    return next(e["elementos"] for e in json.loads((RAIZ / "galetocraft_dados/especies.json").read_text("utf-8"))["especies"] if e["id"] == id_)


def peca(id_, alto=None):
    c = casca(pronta(id_, alto))
    c = {**pedestal(id_, c), **c}
    xs, ys, zs = ([q[i] for q in c] for i in range(3))
    p = Peca(max(xs) - min(xs) + 1, max(ys) + 3, max(zs) - min(zs) + 1)
    for (x, y, z), t in sorted(c.items()):
        p.por(x - min(xs), y + 2, z - min(zs), t)
    return p.limpar((0, 1, 0), tuple(v - 1 for v in p.tam)).fechar()            # nem mato nem folha em volta dela


# ------------------------------------------------------------------ para olhar
CEU = (150, 195, 245)


def molde(id_, giro, desce=18, lado=420):
    """O modelo aprovado, sem mexer em nada."""
    pele = np.asarray(Image.open(PELES / (id_ + ".png")).convert("RGBA"))
    i = desenhar(faces_do_modelo(*modelo(id_)[5]), pele, giro, desce, 8, fundo=CEU).convert("RGB")
    i.thumbnail((lado, lado))
    f = Image.new("RGB", (lado, lado), CEU)
    f.paste(i, ((lado - i.size[0]) // 2, (lado - i.size[1]) // 2))
    return f


def fotos(p, giros, lado=420, desce=18):
    b = {k: v[:2] for k, v in p.b.items() if v[0] != "minecraft:air"}
    cena = D.Cena(b, chao=0, folga=2)
    X, Y, Z = p.tam
    k = min(lado / (X + Z) / .8, lado / ((X + Z) * .34 + Y * .9)) * .95
    return [cena.pintar(D.aerea((X / 2, Y * .45, Z / 2), g, desce, k, lado, lado), lado, lado) for g in giros]


def rosto(id_, lado=26, topo=None):
    """O modelo e a estátua de frente, na mesma medida, com o número de cada x e de cada y."""
    menor, maior = modelo(id_)[3:5]
    chao = max(0, menor[1])
    k = (maior[1] - chao) / ALTOS[id_]
    c = pronta(id_)
    x0, x1, y1 = min(q[0] for q in c), max(q[0] for q in c), min(topo or 99, max(q[1] for q in c))
    y0 = max(0, y1 - 13)
    larg, alt = (x1 - x0 + 1) * lado, (y1 - y0 + 1) * lado
    pele = np.asarray(Image.open(PELES / (id_ + ".png")).convert("RGBA"))
    m = desenhar(faces_do_modelo(*modelo(id_)[5]), pele, 0, 0, lado / k, fundo=CEU, margem=0, ss=1).convert("RGB")
    f = Image.new("RGB", (larg * 2 + 90, alt + 24), (24, 24, 28))
    # na imagem do modelo, a beira esquerda é o maior x e a de cima o maior y
    f.paste(m, (int(30 + (x1 + .5) * lado - maior[0] / k * lado), int(20 + (y1 + 1) * lado - (maior[1] - chao) / k * lado)))
    f.paste((24, 24, 28), (larg + 30, 0, *f.size))
    d = ImageDraw.Draw(f)
    d.text((2, 4), id_, (255, 255, 255))
    nomes, *_ = tintas()
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            z = next((z for z in range(40) if (x, y, z) in c), None)
            a, b = larg + 60 + (x1 - x) * lado, 20 + (y1 - y) * lado
            if z is not None:
                nome = c[x, y, z]
                cor = tuple(int(v) for v in D.textura("block/" + TINTAS.get(nome, nome + "_side" * nome.endswith("froglight")))[..., :3].reshape(-1, 3).mean(0))
                d.rectangle((a, b, a + lado - 1, b + lado - 1), cor, (90, 90, 90))
                d.text((a + 3, b + 3), str(z), (255, 255, 255) if sum(cor) < 380 else (0, 0, 0))
        d.text((larg + 36, 26 + (y1 - y) * lado), str(y), (255, 255, 160))
        d.line((30, 20 + (y1 - y) * lado, 30 + larg, 20 + (y1 - y) * lado), (120, 150, 190))
    for x in range(x0, x1 + 1):
        d.text((larg + 66 + (x1 - x) * lado, 4), str(x), (255, 255, 160))
        d.line((30 + (x1 - x) * lado, 20, 30 + (x1 - x) * lado, 20 + alt), (120, 150, 190))
    return f


def main():
    que = sys.argv[1:2]
    if que == ["rosto"]:
        l = [rosto(i.split(":")[0], topo=int(i.split(":")[1]) if ":" in i else None) for i in sys.argv[3:]]
        cols = 2
        w, h = max(i.size[0] for i in l), max(i.size[1] for i in l)
        f = Image.new("RGB", (w * cols, h * -(-len(l) // cols)), (24, 24, 28))
        for n, i in enumerate(l):
            f.paste(i, (n % cols * w, n // cols * h))
        f.save(sys.argv[2])
        return
    if que in (["ver"], ["perto"]):                                             # perto: maior, com o modelo de frente e a estátua de três lados
        l = []
        perto = que == ["perto"]
        for i in sys.argv[3:] or ESPECIES:
            c = pronta(i)
            p = peca(i)
            print("%-12s alto %2d: %4d blocos, soltos %d, lote %s, %s" % (i, max(q[1] for q in c) + 1, len(casca(c)), len(soltos(c)), p.tam, sorted(set(c.values()))), flush=True)
            l += [molde(i, -20, 10, 640), *fotos(p, (20, -35, 180), 640, 10)] if perto else [molde(i, -35), *fotos(p, (35, 0))]
        D.folha(l, 4 if perto else 6).save(sys.argv[2])
        return

    PASTA.mkdir(parents=True, exist_ok=True)
    for i in sys.argv[1:] or ESPECIES:
        p = peca(i)
        assert not p.sem_apoio(), "%s: %s cai" % (i, p.sem_apoio()[:3])
        (PASTA / (i + ".nbt")).write_bytes(p.bytes())
        print("%-12s %s, %d blocos" % (i, "×".join(map(str, p.tam)), sum(v[0] != "minecraft:air" for v in p.b.values())), flush=True)


if __name__ == "__main__":
    main()
