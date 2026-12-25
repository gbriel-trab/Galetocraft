"""As plantas do começo da Prancheta de Obra: pequenas, de nenhum povo em especial, que todo mundo já conhece.

Uso: python3 ferramentas/gerar_plantas.py            (escreve em galetocraft/src/main/resources/data/galetocraft/structure/planta)
     python3 ferramentas/gerar_plantas.py ver <pasta> [planta…]      (só desenha, para olhar sem abrir o jogo)

Aqui a camada 0 é a do chão, no lugar do bloco de grama, e a frente olha para o norte (z = 0). Grama na camada 0 quer dizer "aqui tem de
haver chão"; onde ninguém põe nada, o terreno fica como está (é assim que a ponte passa por cima do rio); ar limpa o mato. O jogo lê o
resto sozinho: a ordem de construir, o custo e o nome (planta.base.<nome> em ferramentas/idiomas/obra.json).
"""
import sys
from pathlib import Path

from vilas import desenho as D
from vilas.kit import Cor, Estilo, Telha, Telhado, cama, folha, mistura, porta
from vilas.pecas import GIRO, PASSO, Peca

PASTA = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/data/galetocraft/structure/planta"

PEDRA = mistura("cobblestone*5|stone_bricks*2|mossy_cobblestone")
C = Cor("cobblestone", "spruce_door", "spruce_trapdoor", ("potted_poppy", "potted_dandelion", "potted_oxeye_daisy"))
E = Estilo("base", [C], parede="oak_planks", telha=Telha("spruce*5|dark_oak*2"), cumeeira=Telha("dark_oak"), madeira="spruce", esteio="stripped_spruce_log", base=PEDRA,
           piso="oak_planks", ladrilho="stone_bricks", capa="stone_brick")
POSTE = "stripped_spruce_log[axis=y]"


def lote(larg, alto, fundo):
    """O terreno: chão embaixo de tudo e nada do mato por cima."""
    p = Peca(larg, alto, fundo)
    p.encher((0, 0, 0), (larg - 1, 0, fundo - 1), "grass_block")
    return p


def pronta(p):
    """Ar em cima do lote inteiro, até onde a planta vai."""
    p.limpar((0, 1, 0), tuple(t - 1 for t in p.tam))
    return p.fechar()


def caixa(p, x0, z0, x1, z1, alto, faixa=1):
    """Paredes de tábua com pé de pedra e um poste em cada canto; o piso fica na altura do chão."""
    p.encher((x0, 0, z0), (x1, 0, z1), PEDRA).encher((x0 + 1, 0, z0 + 1), (x1 - 1, 0, z1 - 1), E.piso)
    p.paredes((x0, 1, z0), (x1, alto, z1), E.parede).paredes((x0, 1, z0), (x1, faixa, z1), PEDRA)
    for x in (x0, x1):
        for z in (z0, z1):
            p.encher((x, 1, z), (x, alto, z), POSTE)


def janela(p, x, y, z, lado, larg=1, flor=0):
    """Vidro, uma tábua com flor embaixo e folhas abertas dos lados."""
    dx, dz = PASSO[lado]
    ex, ez = (1, 0) if dz else (0, 1)
    for i in range(larg):
        p.por(x + ex * i, y, z + ez * i, "glass_pane")
        p.por(x + ex * i + dx, y - 1, z + ez * i + dz, folha(C.folha, lado, False, "top")).por(x + ex * i + dx, y, z + ez * i + dz, C.flores[(flor + i) % 3])
    for i in (-1, larg):
        p.por(x + ex * i + dx, y, z + ez * i + dz, folha(C.folha, lado))


def parede_com_tocha(p, x, y, z, lado):
    p.por(x, y, z, "wall_torch[facing=%s]" % lado)


# ------------------------------------------------------------------ as oito
def abrigo():
    """A primeira noite: cama, porta, bancada, fornalha e baú."""
    p = lote(9, 9, 9)
    caixa(p, 1, 1, 7, 7, 3)
    t = Telhado(E)
    t.duas_aguas(0, 8, 0, 8, 3, "eeee", "eeee")
    t.oitao(p, (1, 7), range(2, 7), 4, E.parede)
    t.por(p)
    for x in (1, 7):
        p.por(x, 5, 4, "glass_pane")
    for x in range(1, 8):                                                       # a viga que segura o beiral
        for z in (1, 7):
            if p.ver(x, 3, z)[0] != "minecraft:stripped_spruce_log":
                p.por(x, 3, z, "stripped_spruce_log[axis=x]")
    porta(p, 4, 1, 1, "north", C.porta)
    janela(p, 2, 2, 1, "north")
    janela(p, 6, 2, 1, "north", flor=1)
    janela(p, 7, 2, 4, "east", flor=2)
    janela(p, 1, 2, 4, "west", flor=1)
    p.por(4, 0, 0, "stone_bricks").por(4, 3, 0, folha(C.folha, "north", False, "top"))
    cama(p, 2, 1, 5, "south", "red")
    p.por(3, 1, 6, "chest[facing=north]").por(5, 1, 6, "crafting_table").por(6, 1, 6, "furnace[facing=north]")
    parede_com_tocha(p, 4, 3, 6, "north")
    parede_com_tocha(p, 3, 2, 0, "north")
    parede_com_tocha(p, 5, 2, 0, "north")
    return pronta(p)


def deposito():
    """Um galpão de portas largas, com a parede do fundo toda de guardar."""
    p = lote(11, 9, 9)
    caixa(p, 1, 1, 9, 7, 3)
    t = Telhado(E)
    t.duas_aguas(0, 10, 0, 8, 3, "eeee", "eeee")
    t.oitao(p, (1, 9), range(2, 7), 4, E.parede)
    t.por(p)
    for z in (1, 7):
        p.encher((2, 3, z), (8, 3, z), "stripped_spruce_log[axis=x]")
    for x in (1, 9):
        p.por(x, 5, 4, "glass_pane")
        for z in (3, 5):
            p.encher((x, 1, z), (x, 3, z), POSTE)
    p.encher((4, 1, 1), (6, 2, 1), "air").encher((3, 1, 1), (3, 2, 1), POSTE).encher((7, 1, 1), (7, 2, 1), POSTE)
    p.por(4, 3, 1, "spruce_stairs[facing=west,half=top]").por(6, 3, 1, "spruce_stairs[facing=east,half=top]").por(5, 3, 1, "spruce_slab[type=top]")
    for x in range(4, 7):
        p.por(x, 0, 0, "stone_bricks").por(x, 0, 1, "stone_bricks")
    # o fundo: barris embaixo e em cima, e baús com espaço para abrir
    for x in range(2, 9):
        if x in (2, 3, 7, 8):
            p.por(x, 1, 6, "chest[facing=north,type=%s]" % ("right" if x in (2, 7) else "left"))
            p.por(x, 3, 6, "barrel[facing=north]")
        else:
            p.encher((x, 1, 6), (x, 3, 6), "barrel[facing=north]")
    for z in (3, 5):
        p.por(2, 1, z, "barrel[facing=up]").por(8, 1, z, "barrel[facing=up]")
    p.por(8, 2, 5, "barrel[facing=west]")
    parede_com_tocha(p, 2, 2, 4, "east")
    parede_com_tocha(p, 8, 2, 4, "west")
    parede_com_tocha(p, 2, 2, 0, "north")
    parede_com_tocha(p, 8, 2, 0, "north")
    return pronta(p)


def oficina():
    """Varanda de trabalho: as bancadas de um lado e quatro fornalhas do outro, com o lugar do fole no meio delas."""
    p = lote(13, 9, 9)
    p.encher((1, 0, 1), (11, 0, 7), "stone_bricks").encher((1, 0, 7), (11, 0, 7), PEDRA)
    p.encher((1, 1, 7), (11, 3, 7), E.parede).encher((1, 1, 7), (11, 1, 7), PEDRA).encher((7, 2, 7), (10, 3, 7), PEDRA)
    for x in (1, 6, 11):
        p.encher((x, 1, 7), (x, 3, 7), POSTE).encher((x, 1, 1), (x, 3, 1), POSTE)
    for x in (1, 11):                                                           # os lados só até o meio
        p.encher((x, 1, 4), (x, 3, 6), E.parede).encher((x, 1, 4), (x, 1, 6), PEDRA).encher((x, 1, 4), (x, 3, 4), POSTE)
        p.encher((x, 1, 2), (x, 1, 3), "spruce_fence")
    t = Telhado(E)
    t.duas_aguas(0, 12, 0, 8, 3, "eeee", "eeee")
    t.oitao(p, (1, 11), range(2, 7), 4, E.parede)
    t.por(p)
    p.encher((2, 3, 1), (10, 3, 1), "stripped_spruce_log[axis=x]")
    # as bancadas, com a luz da janela
    for x, b in ((2, "crafting_table"), (3, "crafting_table"), (4, "stonecutter[facing=north]"), (5, "grindstone[face=floor,facing=north]")):
        p.por(x, 1, 6, b)
    p.por(2, 1, 5, "barrel[facing=up]").por(3, 2, 7, "glass_pane").por(4, 2, 7, "glass_pane")
    # as fornalhas, com um ladrilho liso onde vai o fole
    for x in (7, 8, 10):
        p.por(x, 1, 6, "furnace[facing=north]").por(x, 2, 6, "stone_brick_slab")
    p.por(9, 2, 6, "furnace[facing=north]").por(9, 0, 6, "polished_andesite").por(9, 0, 5, "polished_andesite")
    # a chaminé
    p.encher((9, 3, 6), (9, 7, 6), "bricks").por(9, 8, 6, "campfire[lit=true,signal_fire=false]")
    parede_com_tocha(p, 6, 2, 6, "north")
    parede_com_tocha(p, 1, 2, 0, "north")
    parede_com_tocha(p, 11, 2, 0, "north")
    return pronta(p)


def roca():
    """Três canteiros de água no meio, cerca em volta, portão na frente e um ladrilho onde vai a estaca."""
    p = lote(13, 5, 13)
    for x in range(13):
        for z in range(13):
            if x in (0, 12) or z in (0, 12):
                p.por(x, 1, z, "spruce_fence")
    for x in (0, 12):                                                           # os cantos, com luz
        for z in (0, 12):
            p.encher((x, 1, z), (x, 2, z), POSTE).por(x, 3, z, "torch")
    for x0 in (1, 5, 9):
        p.encher((x0, 0, 2), (x0 + 2, 0, 10), "farmland[moisture=7]")
        for z in (4, 8):
            p.por(x0 + 1, 0, z, "water")
        p.encher((x0, 1, 2), (x0, 1, 10), "wheat[age=0]").encher((x0 + 2, 1, 2), (x0 + 2, 1, 10), "wheat[age=0]")
    for x in range(1, 12):
        for z in (1, 11):
            p.por(x, 0, z, "dirt_path")
    p.por(6, 0, 6, "stone_bricks")
    for x in (4, 8):
        p.encher((x, 0, 2), (x, 0, 10), "dirt_path")
    p.por(5, 1, 0, POSTE).por(7, 1, 0, POSTE).por(6, 1, 0, "spruce_fence_gate[facing=north,open=false]").por(6, 0, 0, "dirt_path")
    p.encher((5, 2, 0), (5, 3, 0), "spruce_fence").encher((7, 2, 0), (7, 3, 0), "spruce_fence")
    p.por(5, 4, 0, "spruce_slab").por(6, 4, 0, "spruce_slab").por(7, 4, 0, "spruce_slab").por(6, 3, 0, "spruce_fence")
    p.por(11, 1, 11, "composter").por(10, 1, 11, "barrel[facing=up]").por(1, 1, 11, "hay_block[axis=x]")
    return pronta(p)


def torre():
    """Quatro pernas, escada por dentro e um mirante coberto."""
    p = lote(7, 17, 7)
    for x in (1, 5):
        for z in (1, 5):
            p.por(x, 0, z, "stone_bricks").por(x, 1, z, PEDRA).encher((x, 2, z), (x, 7, z), POSTE)
    p.encher((2, 0, 2), (4, 0, 4), "stone_bricks").por(3, 0, 1, "stone_bricks").por(3, 0, 0, "stone_bricks")
    p.por(3, 0, 5, "stone_bricks").encher((3, 1, 5), (3, 7, 5), POSTE)
    p.encher((3, 1, 4), (3, 8, 4), "ladder[facing=north]")
    for y in (3, 6):                                                            # as travessas
        for x in (2, 3, 4):
            for z in (1, 5):
                if p.ver(x, y, z) is None:
                    p.por(x, y, z, "spruce_fence")
        for z in (2, 3, 4):
            for x in (1, 5):
                p.por(x, y, z, "spruce_fence")
    # o mirante
    for x in range(7):
        for z in range(7):
            if (x, z) != (3, 4):
                p.por(x, 8, z, "spruce_slab[type=top]" if x in (0, 6) or z in (0, 6) else "oak_planks")
            if (x in (0, 6) or z in (0, 6)) and (x, z) not in ((0, 0), (0, 6), (6, 0), (6, 6)):
                p.por(x, 9, z, "spruce_fence")
    for x in (0, 6):
        for z in (0, 6):
            p.encher((x, 8, z), (x, 11, z), POSTE)
    p.encher((3, 8, 5), (3, 8, 5), "oak_planks").por(5, 9, 5, "barrel[facing=up]")
    t = Telhado(E)
    t.quatro_aguas(0, 6, 0, 6, 12, "eee")
    for x in range(7):
        for z in range(7):
            if (x in (0, 6)) != (z in (0, 6)):
                p.por(x, 11, z, folha("spruce_trapdoor", "north" if z == 0 else "south" if z == 6 else "west" if x == 0 else "east", False, "top"))
    t.por(p)
    p.por(3, 13, 3, "spruce_fence").por(3, 12, 3, "lantern[hanging=true]")
    return pronta(p)


def ponte():
    """Doze blocos de comprido: só as duas cabeceiras tocam o chão, e o rio passa por baixo."""
    p = Peca(5, 5, 12)
    guarda = "spruce_fence"
    for z in range(12):
        ponta = min(z, 11 - z)
        sobe, desce = ("south", "north") if z < 6 else ("north", "south")
        for x in range(5):
            beira = x in (0, 4)
            if ponta < 2:
                p.por(x, 0, z, PEDRA)
            if ponta == 0:
                p.por(x, 1, z, PEDRA if beira else "spruce_stairs[facing=%s]" % sobe)
            elif ponta < 3:
                p.por(x, 1, z, PEDRA if beira else "oak_planks")
            elif ponta == 3:
                p.por(x, 1, z, "stone_brick_stairs[facing=%s,half=top]" % desce)
                p.por(x, 2, z, PEDRA if beira else "spruce_stairs[facing=%s]" % sobe)
            else:
                p.por(x, 2, z, PEDRA if beira else "oak_planks")
            if beira:
                piso = 2 if ponta < 3 else 3
                p.por(x, piso, z, POSTE if ponta in (0, 3) else guarda)
                if ponta == 0:
                    p.por(x, 3, z, "lantern")
            else:
                for y in range(1, 5):
                    if p.ver(x, y, z) is None and y > (1 if ponta < 3 else 2):
                        p.por(x, y, z, "air")
        for x in (0, 4):
            p.limpar((x, 3 if ponta < 3 else 4, z), (x, 4, z))
    return p.fechar()


def muro():
    """Nove de comprido, com portão no meio; as pontas encostam no próximo pedaço."""
    p = lote(9, 8, 5)
    p.encher((0, 0, 1), (8, 0, 3), PEDRA)
    for x in range(9):
        if x not in (3, 4, 5):
            p.encher((x, 1, 2), (x, 4, 2), PEDRA)
            p.por(x, 5, 2, "stone_brick_slab" if x % 2 else "stone_bricks")
            if x % 2 == 0:
                p.por(x, 6, 2, "stone_brick_slab")
    for x in (0, 8):                                                            # contraforte
        for z, lado in ((1, "south"), (3, "north")):
            p.encher((x, 1, z), (x, 2, z), PEDRA).por(x, 3, z, "stone_brick_stairs[facing=%s]" % lado)
    for x in (2, 6):                                                            # os pilares do portão
        for z in (1, 2, 3):
            p.encher((x, 1, z), (x, 4, z), "stone_bricks")
    for x in (3, 4, 5):
        p.por(x, 0, 1, "stone_bricks").por(x, 0, 2, "stone_bricks").por(x, 0, 3, "stone_bricks").por(x, 0, 0, "gravel").por(x, 0, 4, "gravel")
        p.por(x, 1, 2, "spruce_fence_gate[facing=north,open=false]")
        for z in (1, 2, 3):
            p.por(x, 4, z, "stripped_spruce_log[axis=x]")
    for x, lado in ((3, "west"), (5, "east")):
        for z in (1, 2, 3):
            p.por(x, 3, z, "spruce_stairs[facing=%s,half=top]" % lado)
    for z in (0, 4):
        p.por(2, 3, z, "wall_torch[facing=%s]" % ("north" if z == 0 else "south")).por(6, 3, z, "wall_torch[facing=%s]" % ("north" if z == 0 else "south"))
    t = Telhado(E)
    t.duas_aguas(1, 7, 0, 4, 5, "be", "be")
    p.encher((2, 5, 1), (6, 5, 3), "oak_planks")
    t.oitao(p, (2, 6), (1, 2, 3), 5, E.parede)
    t.por(p)
    return pronta(p)


def telheiro():
    """Coberto e aberto dos quatro lados, para o poleiro não pegar chuva: ele vem junto, no meio."""
    p = lote(9, 9, 9)
    p.encher((1, 0, 1), (7, 0, 7), "oak_planks").encher((2, 0, 2), (6, 0, 6), mistura("coarse_dirt*3|gravel"))
    p.por(4, 0, 4, "stone_bricks").por(4, 0, 0, "gravel")
    for x in (1, 7):
        for z in (1, 7):
            p.por(x, 0, z, "stone_bricks").por(x, 1, z, PEDRA).encher((x, 2, z), (x, 4, z), POSTE)
            for lado in GIRO:                                                   # a mão-francesa, só para dentro do telheiro
                dx, dz = PASSO[lado]
                if 1 <= x + dx <= 7 and 1 <= z + dz <= 7:
                    p.por(x + dx, 4, z + dz, "spruce_stairs[facing=%s,half=top]" % {"east": "west", "west": "east", "north": "south", "south": "north"}[lado])
    for i in range(3, 6):
        for a, b in ((1, i), (7, i), (i, 1), (i, 7)):
            p.por(a, 4, b, "spruce_slab[type=top]")
    for z in range(2, 7):                                                       # cerca baixa dos lados; a frente e o fundo são de passagem
        p.por(1, 1, z, "spruce_fence").por(7, 1, z, "spruce_fence")
    t = Telhado(E)
    t.quatro_aguas(0, 8, 0, 8, 4, "beee")
    t.por(p)
    p.por(4, 7, 4, "stripped_spruce_log[axis=y]").por(4, 6, 4, "lantern[hanging=true]")
    p.por(4, 1, 4, "galetocraft:poleiro[facing=north,half=lower]").por(4, 2, 4, "galetocraft:poleiro[facing=north,half=upper]")
    p.por(6, 1, 6, "hay_block[axis=z]").por(2, 1, 6, "barrel[facing=up]")
    return pronta(p)


TODAS = dict(abrigo=abrigo, deposito=deposito, oficina=oficina, roca=roca, torre=torre, ponte=ponte, muro=muro, telheiro=telheiro)


def ver(p, saida, larg=560, alto=420):
    b = {k: v[:2] for k, v in p.b.items() if v[0] != "minecraft:air"}
    cena = D.Cena(b, chao=0, folga=4)
    X, Y, Z = p.tam
    k = min(larg / (X + Z) / .85, alto / ((X + Z) * .4 + Y * .8)) * .9
    meio = (X / 2, Y * .4, Z / 2)
    fotos = [cena.pintar(D.aerea(meio, g, 28, k, larg, alto), larg, alto) for g in (35, -35, 215)]
    fotos.append(cena.pintar(D.olho((X * .8, 2.7, -7), (X / 2, Y * .42, Z / 2), larg, alto), larg, alto))
    dentro = D.Cena({q: v for q, v in b.items() if q[1] <= 2}, chao=0, folga=2)
    fotos.append(dentro.pintar(D.aerea((X / 2, 1, Z / 2), 20, 55, k * 1.1, larg, alto), larg, alto))
    fotos.append(cena.pintar(D.olho((X / 2, 1.7, 1.6 if Z > 6 else -4), (X / 2, 1.6, Z), larg, alto), larg, alto))
    D.folha(fotos, 3).save(saida)


def main():
    if sys.argv[1:2] == ["ver"]:
        pasta = Path(sys.argv[2])
        for nome in sys.argv[3:] or TODAS:
            ver(TODAS[nome](), pasta / (nome + ".png"))
        return
    PASTA.mkdir(parents=True, exist_ok=True)
    for nome, f in TODAS.items():
        p = f()
        (PASTA / (nome + ".nbt")).write_bytes(p.bytes())
        print("%-9s %2d x %2d x %2d, %3d blocos" % (nome, *p.tam, sum(v[0] not in ("minecraft:air", "minecraft:grass_block") for v in p.b.values())))


if __name__ == "__main__":
    main()
