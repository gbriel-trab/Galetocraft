"""Como cada item do mod é esculpido em cubinhos (itens3d.py). Uma função por item; as cores são as mesmas do desenho da mochila."""
import math

import numpy as np

from itens3d import ASSETS, Massa

MADEIRA, PALHA, FERRO, RUBRO, CREME, FOLHA = "#9A6238", "#DDB866", "#8E9AA8", "#CF2F36", "#F4E4C2", "#4C8A38"
TODOS = {}


def receita(jeito="peca", desenha=False):
    """desenha: o desenho da mochila sai da escultura (itens3d.icone), sem desenho à mão."""
    def poe(f):
        TODOS[f.__name__] = (f, jeito, desenha)
        return f
    return poe


# ---------------------------------------------------------------- pedaços que se repetem

def tigela(m, cor, boca=12, alto=10, pe=6, fundo=None, caldo=None, y=0, grao=0.06):
    """Uma tigela no torno, com o que vai dentro até perto da borda."""
    m.poe(m.torno([(y, pe), (y + 1.5, pe), (y + 1.6, pe + 1.5), (y + alto * 0.45, boca * 0.88), (y + alto, boca)]), cor, grao)
    m.tira(m.torno([(y + 2.5, pe - 1), (y + alto * 0.45, boca * 0.88 - 1.6), (y + alto + 1, boca - 1.6)]))
    if caldo:
        m.poe(m.torno([(y + 2.5, pe - 1), (y + alto * 0.45, boca * 0.88 - 1.5), (y + alto - 1.5, boca - 1.4)]), caldo, 0.05)
    return m


def prato(m, cor, borda, r=13, y=0):
    m.poe(m.torno([(y, r * 0.6), (y + 1, r * 0.62), (y + 2, r), (y + 3, r)]), cor, 0.03)
    m.tira(m.torno([(y + 2, r * 0.7), (y + 3.1, r - 1.6)]))
    m.pinta(m.torno([(y + 2, 40), (y + 3, 40)]) & ~m.torno([(y + 2, r - 1.1), (y + 3, r - 1.1)]), borda, 0.03)
    return m


def folha_de(m, c, comp, larg, giro, cor, nervura, sobe=0.0):
    """Uma folha deitada: comprida, com a nervura no meio e a ponta erguida."""
    a = math.radians(giro)
    u = (m.x - c[0]) * math.cos(a) + (m.z - c[2]) * math.sin(a)
    v = -(m.x - c[0]) * math.sin(a) + (m.z - c[2]) * math.cos(a)
    t = u / comp
    alt = c[1] + sobe * abs(t) ** 2 * 4 + abs(v) * 0.12
    dentro = (abs(t) <= 1) & (abs(v) <= larg * (1 - abs(t).clip(0, 1) ** 2.2))
    m.poe(dentro & (m.y >= alt) & (m.y < alt + 1.01), cor, 0.10)
    m.pinta(dentro & (abs(v) < 0.6) & (m.y >= alt) & (m.y < alt + 1.01), nervura, 0.04)
    return m


def espiga(m, casca, grao, queimado=None):
    """Uma espiga na diagonal da mão, com a palha aberta embaixo."""
    a, b = (9, 9, 16), (25, 25, 16)
    corpo = m.tubo([a, b], lambda t: 5.6 * min(1, 0.72 + t * 1.2) * (1 - max(0, t - 0.55) ** 1.5 * 2.3))
    m.poe(corpo, grao, 0.05)
    u = ((m.x - 9) + (m.y - 9)) / math.sqrt(2)
    v = ((m.x - 9) - (m.y - 9)) / math.sqrt(2)
    fila = (((u // 1.7) + ((v + 20) // 1.9) + ((m.z) // 1.9)) % 2 == 0)
    m.pinta(corpo & fila, "#FFDF6E" if not queimado else "#F0B84A", 0.05)
    if queimado:
        m.pingos(corpo, [queimado, "#7A4418"], 0.16)
    for d, z in ((-3.2, 0), (3.2, 0), (0, 3.4), (0, -3.4)):
        m.poe(m.tubo([(7, 7, 16), (10 + d, 10 - d, 16 + z * 1.2), (15.5 + d * 1.7, 15.5 - d * 1.7, 16 + z * 1.8)], lambda t: 3.0 * (1 - t * 0.72)) & ~m.tubo([a, b], 4.6), casca, 0.09)
    m.poe(m.tubo([(4, 4, 16), (8, 8, 16)], 1.6), casca, 0.09)
    return m


def fumegar(m, pontos):
    for x, y, z in pontos:
        m.poe(m.tubo([(x, y, z), (x + 1.4, y + 2.5, z), (x - 0.6, y + 5, z), (x + 0.8, y + 7.5, z)], lambda t: 0.95 - 0.35 * t), "#F4F6F2", 0.02, True)
    return m


# ---------------------------------------------------------------- comida e bebida

@receita()
def broa_de_fuba():
    m = Massa("broa_de_fuba")
    m.poe(m.ovo((16, 4, 16), (12.5, 9, 10.5)) & (m.y > 1), "#D98A2B", 0.08)
    m.pinta(m.ovo((16, 7, 16), (12, 7, 10)) & (m.y > 6), "#EBA63A", 0.07)
    for d in (-6, 0, 6):
        corte = m.caixa((16 + d, 11, 16), (1.7, 9, 15), (0, 18, 0))
        m.pinta(corte & (m.y > 7), "#FBE29A", 0.05)
    return m.pingos(m.pele(m.y > 7), ["#5E7A2E", "#8AA53C"], 0.05)


@receita()
def caldo_de_cana():
    m = Massa("caldo_de_cana")
    m.poe(m.torno([(0, 6.4), (18, 8)]), "#CFE6E2", 0.03)
    m.pinta(m.torno([(2, 9), (14, 9)]), "#B7CF52", 0.05)
    m.tira(m.torno([(14, 6.3), (19, 6.8)]))
    m.poe(m.torno([(12, 6.2), (14.5, 6.3)]), "#DDE98F", 0.04)
    m.pingos(m.pele(m.torno([(13, 7), (15, 7)])), ["#FBFFE2"], 0.4)
    m.poe(m.caixa((13, 14.6, 18), (3.4, 3.4, 3.4), (12, 24, 8)), "#EAF8F6", 0.03, True)
    m.poe(m.tubo([(18, 5, 15), (25, 27, 13)], 1.7), "#7FB23C", 0.06)
    for y in (17, 22.5):
        m.pinta(m.caixa((16 + y * 0.32, y, 14), (7, 1, 7)) & (m.y > 14.6), "#4B6E22")
    return m


def caneca(m, cor, faixa, liquido):
    m.poe(m.aro((24, 7.5, 16), 4.4, 1.5, (90, 0, 0)), cor, 0.04)
    m.poe(m.torno([(0, 6.6), (1, 7.4), (13, 8.6)]), cor, 0.04)
    m.tira(m.torno([(2, 6), (14, 7.1)]))
    m.poe(m.torno([(2, 6.4), (11.2, 7.3)]), liquido, 0.04)
    m.pinta(m.torno([(faixa[0], 20), (faixa[0] + 1.6, 20)]) & ~m.torno([(0, 7), (14, 7.3)]) & (m.x < 25), faixa[1], 0.04)
    return m


@receita()
def cha_de_boldo():
    m = caneca(Massa("cha_de_boldo"), "#E9DCC0", (4, "#5C8A3E"), "#7E9A34")
    folha_de(m, (18, 12, 15), 8, 3.4, -28, "#6E9E44", "#B9D88A", 0.5)
    return fumegar(m, [(12, 13, 17)])


@receita()
def cafe_coado():
    m = caneca(Massa("cafe_coado"), "#F2E8D2", (5, "#3E6EA8"), "#4A2814")
    m.pingos(m.pele(m.torno([(10, 7), (12, 7)])), ["#8A5A30", "#C08A50"], 0.14)
    return fumegar(m, [(12.5, 12, 17), (18, 12, 14)])


@receita()
def angu_reforcado():
    m = tigela(Massa("angu_reforcado"), "#A9572F", 12.5, 10, 7)
    m.pinta(m.torno([(5, 20), (6.6, 20)]) & ((m.x + m.z) % 4 < 2), "#E8C79A", 0.05)
    m.poe(m.ovo((16, 8, 16), (10.8, 6.6, 10.8)) & (m.y > 6), "#F5BE3A", 0.05)
    m.poe(m.ovo((17, 13.4, 16.5), (6.2, 2.6, 5.6)), "#C8402E", 0.10)
    return m.pingos(m.pele(m.y > 9), ["#6FA83A", "#5C9432", "#F6E0B0"], 0.09)


@receita()
def rapadura():
    m = Massa("rapadura")
    m.poe(m.caixa((16, 5, 16), (24, 9, 16)), "#8A4A1E", 0.10)
    m.pinta(m.pele(m.caixa((16, 9, 16), (24, 3, 16))), "#A8602A", 0.10)
    m.poe(m.caixa((16, 5, 16), (13, 10.4, 17.4)), "#8CA24A", 0.09)
    m.pinta(m.caixa((16, 5, 16), (1, 12, 20)) | m.caixa((12, 5, 16), (1, 12, 20)) | m.caixa((20, 5, 16), (1, 12, 20)), "#A9BC62", 0.05)
    m.poe(m.caixa((16, 5.2, 16), (2, 11.4, 18.6)), "#D9B878", 0.08)
    for d in (-1, 1):
        m.poe(m.aro((16 + 3 * d, 12, 16), 2.4, 0.9, (90, 0, 20 * d)), "#D9B878", 0.08)
    return m


@receita()
def quirera():
    m = Massa("quirera")
    m.poe(m.torno([(0, 9), (3, 10.6), (9, 10.2), (14, 8.4), (16, 9.6), (18, 10.2)]), "#D0AC74", 0.10)
    m.tira(m.torno([(13, 7.4), (19, 9)]))
    m.pinta(m.torno([(16, 20), (18.1, 20)]), "#E6CB98", 0.08)
    m.poe(m.ovo((16, 15, 16), (8.4, 5.6, 8.4)), "#F2C044", 0.14)
    m.pingos(m.pele(m.y > 15), ["#FFE07A", "#D8962A"], 0.35)
    m.pinta(m.ovo((16, 7, 26), (3.6, 3.2, 3)) & (m.z > 24), "#B23A2C", 0.05)
    m.pinta(m.caixa((19, 9, 26), (2, 2, 4)) & (m.z > 24), "#B23A2C", 0.05)
    for x, z in ((6, 25), (25, 26), (27, 20)):
        m.poe(m.ovo((x, 0.8, z), (1.4, 1.2, 1.4)), "#F2C044", 0.1)
    return m


@receita()
def milho():
    return espiga(Massa("milho"), "#7CA83A", "#F2C230")


@receita()
def milho_assado():
    return espiga(Massa("milho_assado"), "#C2A050", "#DB9A2C", "#5A2E10")


@receita()
def pimenta_malagueta():
    m = Massa("pimenta_malagueta")
    for pts, r in (([(18, 24, 18), (23, 19, 20), (24, 12, 20), (21, 4, 19)], 3.4), ([(16, 24, 14), (15, 17, 13), (12, 10, 13), (6, 5, 14)], 3.8)):
        m.poe(m.tubo(pts, lambda t, r=r: r * (1.04 - t ** 2.1) + 0.3), "#DE2A2E", 0.05)
        m.pinta(m.tubo([(p[0] - 1.6, p[1] + 1, p[2] + r * 0.8) for p in pts[:3]], 0.9), "#FF8E7A", 0.03, True)
    m.poe(m.ovo((17, 25, 16), (5, 2.2, 4.4)), "#5E9E3A", 0.08)
    m.poe(m.tubo([(17, 25, 16), (17.5, 29, 16), (21, 31, 16)], 1.1), "#7DB04A", 0.06)
    return m


@receita()
def racao_de_treino():
    m = Massa("racao_de_treino")
    m.poe(m.torno([(0, 8.6), (1, 9.4), (16, 9.4), (17, 8.6)]), "#C43A34", 0.05)
    m.pinta(m.torno([(1.6, 20), (2.6, 20)]) | m.torno([(14.4, 20), (15.4, 20)]), "#8E2220", 0.04)
    m.poe(m.torno([(17, 9.8), (19.4, 9.8), (20.4, 8.8)]), "#E4B84C", 0.05)
    m.poe(m.torno([(20, 2.2), (22, 2.2)]), "#C8962E", 0.05)
    m.pinta(m.caixa((16, 8.4, 25), (12, 9, 5)) & (m.z > 21), "#F4E4C2", 0.04, True)
    galo = ["....rr..", "r...rrr.", "rr..rry.", "rrrrrr..", ".rrrrr..", ".rrrr...", "..y.y..."]
    for i, lin in enumerate(galo):
        for j, c in enumerate(lin):
            if c != ".":
                m.pinta(m.caixa((12.5 + j, 11.5 - i, 25), (1, 1, 6)) & (m.z > 22), {"r": "#B23A2C", "y": "#D8962A"}[c], 0.0, True)
    return m


@receita(desenha=True)
def tapioca():
    """Dobrada ao meio, em pé: a goma branca pintadinha da chapa, com queijo e coco transbordando em cima."""
    m = Massa("tapioca")
    alto = 17 - .022 * (m.x - 16) ** 2
    r = np.hypot((m.x - 16) / 15, (m.y - 17) / 16.4)
    for z, s in ((12.6, -1), (19.4, 1)):
        folha = (r < 1) & (m.y < alto) & (abs(m.z - z - s * (m.y - 8) * .14) < 1.5)
        m.poe(folha, "#FBF7EC", .05)
        m.pingos(folha & (m.y > 3), ["#E6CB98", "#D9B276"], .10)
        m.pinta(folha & (m.y > alto - 1.4), "#E9D6A8", .04)
    m.poe((r < .92) & (abs(m.z - 16) < 3) & (m.y < alto), "#F2A938", .1)
    for i, x in enumerate(range(4, 30, 4)):
        m.poe(m.ovo((x, 17.4 - .022 * (x - 16) ** 2 + (i % 2) * 1.3, 15 + (i % 3)), (3.2, 2.9, 3.2)), ("#FFC23A", "#FFFDF6", "#E9912C")[i % 3], .06)
    m.pingos(m.pele(m.y > alto + 1), ["#FFFFFF", "#FFF3D0"], .16)
    return m


@receita()
def coxinha_de_jaca():
    m = Massa("coxinha_de_jaca")
    m.poe(m.torno([(1, 7), (4, 9.6), (9, 9.6), (14, 6.4), (18, 3.4), (22, 1.6), (24, 0.8)]), "#D07E2A", 0.15)
    m.pingos(m.torno([(1, 30), (24, 30)]), ["#EBA850", "#A85E1C"], 0.22)
    base = m.torno([(0, 8.6), (6, 10.6)]) & ~m.torno([(0, 7.6), (6.1, 9.6)])
    m.poe(m.torno([(0, 8.6), (1, 8.8)]) | base & ((abs((m.x - 16) + (m.z - 16)) % 4 < 3) | (m.y < 4)), "#F6F0E0", 0.04)
    return m


@receita()
def abara():
    m = Massa("abara")
    m.poe(m.torno([(0, 6), (2, 8.6), (9, 9.2), (14, 7.6), (17, 3.6), (18.5, 2.6)]), "#5E9E3A", 0.10)
    m.pinta((abs(m.x - 16) < 0.7) | (abs(m.z - 16) < 0.7), "#86BE54", 0.05)
    m.poe(m.ovo((16, 8, 24), (3, 6, 1.8)), "#C87A34", 0.12)
    for a in range(5):
        r = math.radians(72 * a + 15)
        m.poe(m.tubo([(16, 17, 16), (16 + 4 * math.cos(r), 22, 16 + 4 * math.sin(r)), (16 + 8.5 * math.cos(r), 24.5, 16 + 8.5 * math.sin(r))], lambda t: 1.9 * (1 - t * 0.6)), "#76B446", 0.09)
    m.poe(m.torno([(16, 4.2), (18, 4.2)]), "#E0C080", 0.08)
    return m


@receita()
def pao_de_queijo():
    m = Massa("pao_de_queijo")
    for x, y, z, r in ((9.5, 5.6, 14, 6), (22, 5.4, 13, 5.8), (15.5, 5.8, 22, 6.2), (16, 13, 16.5, 6)):
        m.poe(m.ovo((x, y, z), (r, r * 0.88, r)), "#EDB852", 0.07)
    m.pinta(m.pele(m.y > 5), "#F7CE74", 0.06)
    return m.pingos(m.pele(m.y > 3), ["#C8842A", "#FBE6A8"], 0.10)


@receita()
def cocada():
    m = Massa("cocada")
    for x, z, r, c, claro in ((9.6, 12, 6.8, "#F8F0E0", "#FFFFFF"), (22, 13, 6.6, "#A8703A", "#CE9A5E"), (16, 21.5, 7, "#EE86AE", "#FBC0D6")):
        q = m.ovo((x, 3.4, z), (r, r * 0.82, r)) & (m.y > 0)
        m.poe(q, c, 0.11)
        m.pingos(q, [claro], 0.28)
    return m


@receita()
def cuscuz():
    m = prato(Massa("cuscuz"), "#F2F4F4", "#6EA0CE", 13.5)
    m.poe(m.torno([(1, 9.4), (4, 9.6), (13, 7), (16, 5.6), (17.5, 3.6)]), "#F2B62E", 0.14)
    m.pingos(m.torno([(1, 30), (18, 30)]) & ~m.torno([(0, 9.6), (3, 9.6), (3.1, 0), (18, 0)]), ["#FFDA66", "#D8922A"], 0.25)
    m.poe(m.caixa((16, 18.4, 16), (5, 2.6, 5), (0, 20, 0)), "#FFF0A8", 0.03, True)
    for x, z, h in ((20, 21, 7), (11, 22, 9)):
        m.poe(m.tubo([(x, 16, z - 3.4), (x, h, z + 1)], 1.0), "#FFE994", 0.03, True)
    return m


@receita()
def buuz():
    m = Massa("buuz")
    m.poe(m.torno([(0, 9), (1, 12.8), (2, 12.8)]), "#A05E30", 0.08)
    m.poe(m.torno([(2, 8), (4, 10), (8, 10), (12, 7), (15, 3.4), (16.5, 3.8), (18, 2.6)]), "#F2E6D0", 0.04)
    ang = np.arctan2(m.z - 16, m.x - 16)
    m.pinta((m.y > 6) & (m.y < 17) & ((ang * 14 / math.pi + m.y * 0.25) % 2 < 0.75), "#CDB892", 0.04)
    m.tira(m.torno([(16, 1.4), (19, 1.4)]))
    return m


@receita()
def soba():
    m = tigela(Massa("soba"), "#4E2A24", 13, 11, 6.5, caldo="#7A4A22")
    m.pinta(m.torno([(9.8, 20), (11.2, 20)]) & ~m.torno([(9, 11.6), (12, 11.6)]), "#8E4A3A", 0.05)
    for i in range(9):
        a = i * 0.7
        m.poe(m.tubo([(16 + 8 * math.cos(a), 9.6, 16 + 8 * math.sin(a)), (16 + 4 * math.cos(a + 0.9), 10.7, 16 + 4 * math.sin(a + 0.9)), (16 + 6 * math.cos(a + 2), 9.8, 16 + 6 * math.sin(a + 2))], 0.9), "#C8A070", 0.07)
    m.pingos(m.pele(m.torno([(9, 11), (12, 11)])), ["#6FAE3C", "#A6D25A"], 0.13)
    for z in (12, 14.6):
        m.poe(m.tubo([(5, 12.4, z), (31, 14.6, z - 5)], 0.75), "#C24A34", 0.05)
    return m


@receita()
def pho():
    m = tigela(Massa("pho"), "#F2F6F8", 13, 11, 6.5, caldo="#D8A45A", grao=0.02)
    m.pinta(m.torno([(8.4, 20), (9.8, 20)]) & ~m.torno([(8, 11), (10, 11)]), "#3E6EB8", 0.03)
    for i in range(7):
        a = i * 0.9
        m.poe(m.tubo([(16 + 7 * math.cos(a), 9.4, 16 + 7 * math.sin(a)), (16 + 2 * math.cos(a + 1), 10.2, 16 + 2 * math.sin(a + 1))], 0.9), "#FBF4E2", 0.03)
    for x, z, g in ((11, 13, 20), (15, 10.6, -15), (20, 12, 40)):
        m.poe(m.ovo((x, 11, z), (3.6, 1.1, 2.4), (8, g, 6)), "#B05848", 0.10)
    for x, z in ((20, 20), (22.5, 17), (17, 21.5)):
        m.poe(m.ovo((x, 11.4, z), (2.3, 1.2, 1.7), (10, x * 9, 0)), "#5CA63E", 0.12)
    m.poe(m.ovo((11, 11.2, 20.4), (3.4, 1.2, 3.4)), "#C6E27A", 0.06)
    m.pinta(m.ovo((11, 12, 20.4), (2.2, 1.6, 2.2)), "#F2FAD0", 0.03)
    return m


@receita()
def chocolate_da_mata():
    m = tigela(Massa("chocolate_da_mata"), "#7A3E20", 11, 11, 6)
    m.pinta(m.torno([(6, 20), (7.6, 20)]) & ((m.x * 1.0 + m.z) % 3 < 1.5), "#D88A3A", 0.05)
    m.poe(m.ovo((16, 9.6, 16), (9.4, 3.4, 9.4)), "#8E5230", 0.06)
    for x, y, z, r in ((13, 13, 17, 3.4), (18.5, 13, 14.6, 3.2), (17.5, 13.4, 19.4, 2.6), (15.6, 15, 16, 2.8)):
        m.poe(m.ovo((x, y, z), r), "#D8AE88", 0.05)
    for i in range(12):
        a = math.radians(30 * i)
        m.poe(m.ovo((16 + 9.4 * math.cos(a), 1.4, 16 + 9.4 * math.sin(a)), 1.7), ("#F2F0E6", "#C03A34", "#3E7EB0")[i % 3], 0.03)
    return m


@receita()
def batata_de_tres_cores():
    m = tigela(Massa("batata_de_tres_cores"), "#8A4630", 12.4, 8, 7)
    m.pinta(m.torno([(4, 20), (5.4, 20)]) & ((m.x * 1.0 - m.z) % 4 < 2), "#E2B48A", 0.05)
    for x, y, z, c, g in ((10.4, 9.6, 15, "#6A3A8C", 20), (21, 9.6, 14, "#C8404A", -30), (15.6, 9.8, 21.4, "#EDBE4C", 0), (16, 14, 15.6, "#8E56B0", 60)):
        q = m.ovo((x, y, z), (5.4, 4.2, 4.2), (0, g, 12))
        m.poe(q, c, 0.08)
        m.pingos(q, ["#3A2030"], 0.03)
    m.poe(m.tubo([(16, 17, 16), (15, 21, 16)], 0.8), "#4C8A38", 0.05)
    for g in (0, 120, 240):
        folha_de(m, (15 + 3 * math.cos(math.radians(g)), 20, 16 + 3 * math.sin(math.radians(g))), 3.6, 1.9, g, "#6FAE3C", "#A6D25A", 0.2)
    return m


@receita()
def peixe_na_folha():
    m = Massa("peixe_na_folha")
    folha_de(m, (16, 1, 16), 15.5, 9.5, 18, "#4C9A3C", "#9CCB5C", 0.9)
    corpo = m.ovo((15, 4.6, 16), (10, 2.8, 5), (0, -18, 0))
    m.poe(corpo, "#D8693A", 0.08)
    m.poe(m.caixa((26, 4.4, 19.4), (4, 1.8, 7), (0, -18, 0)) & ~m.caixa((29.6, 4.4, 20.6), (4, 3, 3), (0, 27, 0)), "#C0552C", 0.08)
    for d in (-4, -1, 2, 5):
        m.pinta(m.caixa((15 + d, 6, 16 + d * 0.32), (1, 6, 7), (0, 6, 0)) & (m.y > 5), "#F6B27A", 0.05)
    m.pinta(m.ovo((7.4, 6.4, 13.4), 1.1), "#2A1410", 0.0, True)
    for x, z, r in ((9, 22.6, 2.4), (13.6, 24, 2.0), (22, 9, 2.2)):
        m.poe(m.ovo((x, 3, z), (r, r * 0.8, r)), "#B8B2B0", 0.09)
    m.poe(m.ovo((19, 7, 17), (2.6, 0.9, 2.6)), "#F2E05A", 0.05)
    return m


@receita()
def arenque_defumado():
    m = Massa("arenque_defumado")
    m.poe(m.caixa((16, 1, 16), (28, 2, 20)), "#A87A48", 0.09)
    m.pinta((m.z % 5 < 0.9) & (m.y < 2), "#8A5E32", 0.05)
    m.poe(m.torno([(2, 7.6), (4, 7.6)], (10, 12.5)), "#D9B070", 0.10)
    m.tira(m.torno([(1.9, 1.6), (5, 1.6)], (10, 12.5)))
    for z, c in ((14.5, "#C6924A"), (21, "#A8B6C0")):
        m.poe(m.ovo((18, 4.4, z), (9, 2.2, 2.6), (0, -6, 0)), c, 0.07)
        m.pinta(m.ovo((18, 5.8, z), (8.6, 1.4, 1.2), (0, -6, 0)), "#5A6A78" if z > 20 else "#8A5A24", 0.06)
        m.poe(m.caixa((28, 4.2, z + 1), (3, 1.6, 5)) & ~m.caixa((29.6, 4, z + 1), (2, 3, 1.6)), c, 0.07)
        m.pinta(m.ovo((10.8, 5.6, z - 0.4), 0.9), "#1A1A22", 0, True)
    for x, z in ((6, 22), (8.6, 23.6), (6.6, 25)):
        m.poe(m.ovo((x, 3, z), 1.5), "#3A4684", 0.05)
    return m


@receita()
def to_com_quiabo():
    m = tigela(Massa("to_com_quiabo"), "#9A6034", 13, 8, 7.5, caldo="#4C8E34")
    m.pinta(m.torno([(6.6, 20), (8.2, 20)]) & ~m.torno([(5, 11.4), (9, 11.4)]), "#C08850", 0.06)
    m.poe(m.ovo((16, 8, 16), (7.6, 7.4, 7.6)) & (m.y > 5), "#EFE6D2", 0.05)
    for a in (0.4, 1.9, 3.3, 4.6, 5.6):
        x, z = 16 + 8.8 * math.cos(a), 16 + 8.8 * math.sin(a)
        m.poe(m.ovo((x, 7.4, z), (1.9, 1.2, 1.9)), "#8CC24A", 0.06)
        m.pinta(m.ovo((x, 8.4, z), (0.9, 1, 0.9)), "#E8F2B8", 0.0, True)
    m.poe(m.tubo([(13, 13, 21), (16, 15.4, 17), (20, 14.4, 12)], 1.7), "#5EA03A", 0.10)
    return m


@receita()
def sangak():
    m = Massa("sangak")
    m.poe(m.ovo((16, 3, 14), (14.6, 2.0, 8.4), (0, 12, 0)), "#D9A050", 0.10)
    m.pingos(m.pele(m.y > 2), ["#A8662A", "#F2CC84", "#F8E8BE"], 0.24)
    for i in range(5):
        for j in range(3):
            m.pinta(m.ovo((6.5 + 5 * i, 5, 10 + 4 * j - i), (1.3, 1.6, 1.0)), "#B8742E", 0.05)
    m.poe(m.caixa((9, 3.4, 25), (6.4, 5, 5), (0, 20, 0)), "#FBF8EE", 0.04)
    for x, z, g in ((20, 25, 10), (23, 23.4, 60), (18, 26.6, -40)):
        folha_de(m, (x, 2.4, z), 4.6, 2.1, g, "#4E9A3C", "#9CCB5C", 0.3)
    return m


@receita()
def bolo_de_junca():
    m = Massa("bolo_de_junca")
    m.poe(m.torno([(0, 9.6), (2, 9.6), (16, 3.4), (18.4, 1.4)]), "#C88A44", 0.13)
    m.pingos(m.torno([(0, 30), (19, 30)]), ["#E6B66E", "#9E6228"], 0.18)
    m.poe(m.torno([(13.5, 5.2), (17, 4), (19.4, 2)]), "#F6A92C", 0.05)
    for a, h in ((0.2, 5), (1.3, 9), (2.4, 4), (3.5, 8), (4.5, 5.5), (5.5, 10)):
        r = lambda y: 9.7 - (y - 2) * 0.44
        m.poe(m.tubo([(16 + r(15) * math.cos(a), 15, 16 + r(15) * math.sin(a)), (16 + r(h) * math.cos(a), h, 16 + r(h) * math.sin(a))], 1.15), "#F6A92C", 0.05)
    for i in range(8):
        a = math.radians(45 * i + 10)
        m.poe(m.ovo((16 + 10.6 * math.cos(a), 1.7, 16 + 10.6 * math.sin(a)), (2.6, 1.8, 2.0), (0, -45 * i, 0)), "#6E3420", 0.08)
    return m


@receita()
def sorvete_de_nevoa():
    m = Massa("sorvete_de_nevoa")
    m.poe(m.torno([(0, 0.8), (13, 6)]), "#DDA050", 0.06)
    m.pinta(m.torno([(0, 30), (12, 30)]) & (((m.x + m.y) % 4 < 1) | ((m.x - m.y) % 4 < 1) | ((m.z + m.y) % 4 < 1)), "#A86A28", 0.04)
    for x, y, z, c in ((12, 17, 15.4, "#8FDCE0"), (20, 17, 15.4, "#A68CDC"), (16, 17, 19.6, "#F2FAFC"), (16, 23, 16.6, "#BFF0F0")):
        q = m.ovo((x, y, z), 5)
        m.poe(q, c, 0.05)
        m.pingos(q, ["#FFFFFF"], 0.10)
    m.poe(m.tubo([(15, 27, 17), (17, 30, 17), (20, 30, 16)], lambda t: 1.6 - t), "#DDF8F8", 0.02)
    m.poe(m.caixa((22, 25, 12), (2, 9, 2), (0, 0, -24)), "#7A4A2A", 0.06)
    return m


@receita()
def graos():
    m = Massa("graos")
    m.poe(m.torno([(0, 9), (2, 9.6), (9, 4), (11, 1)]), "#D8921E", 0.08)
    for y, r, q in ((3, 8.2, 6), (7.4, 4.4, 3), (11.6, 0, 1)):
        for i in range(q):
            a = i / q * math.tau + y
            m.poe(m.ovo((16 + r * math.cos(a), y, 16 + r * math.sin(a)), (3.6, 3.2, 3.6)), "#F0AC2C", 0.05)
            m.pinta(m.ovo((16 + r * math.cos(a) + 0.4, y + 2.4, 16 + r * math.sin(a) + 1), (1.7, 1.4, 1.7)), "#FFE08A", 0.03, True)
    return m


# ---------------------------------------------------------------- enfeites e ferramentas

@receita()
def guizo():
    m = Massa("guizo")
    m.poe(m.ovo((16, 10, 16), 9.6), "#E2A93A", 0.05)
    m.pinta(m.torno([(9, 30), (10.8, 30)]), "#B87A1E", 0.04)
    m.poe(m.torno([(10.6, 10.2), (12, 10.2)]), "#F6CF6A", 0.04)
    m.tira(m.caixa((16, 2, 16), (1.8, 9, 30)) & (m.y < 7) | m.caixa((16, 2, 16), (30, 9, 1.8)) & (m.y < 7))
    for x, z in ((16, 7.6), (16, 24.4), (7.6, 16), (24.4, 16)):
        m.pinta(m.ovo((x, 6.6, z), 1.9), "#5A3410", 0.0)
    m.poe(m.aro((16, 23, 16), 4, 1.5, (90, 0, 0)), RUBRO, 0.06)
    return m


@receita()
def chapeu_de_palha():
    m = Massa("chapeu_de_palha")
    m.poe(m.torno([(0, 14.6), (1.6, 15)]) & (((m.x - 16) ** 2 + (m.z - 16) ** 2) ** 0.5 > 6.5), PALHA, 0.12)
    m.poe(m.torno([(1, 8.6), (8, 7.8), (11, 6.4), (12, 4)]), PALHA, 0.12)
    aneis = ((((m.x - 16) ** 2 + (m.z - 16) ** 2) ** 0.5) % 3 < 1)
    m.pinta(aneis & (m.y < 2), "#B88E40", 0.06)
    m.pinta((m.y > 7) & (m.y % 3 < 1), "#C49A4A", 0.06)
    m.poe(m.torno([(2, 9.2), (5, 9)]), RUBRO, 0.05)
    m.tira(m.torno([(-1, 6.6), (8, 6)]))
    folha_de(m, (24, 6, 20), 6, 2.2, 55, "#3E9A6A", "#A6E0B8", 0.9)
    return m


@receita()
def botina():
    m = Massa("botina")
    m.poe(m.caixa((17, 1, 16), (24, 2, 10)), "#4A2A18", 0.06)
    m.poe(m.ovo((9.5, 4, 16), (6, 5, 5)) & (m.y > 2), "#8A5230", 0.07)
    m.poe(m.caixa((18, 5.4, 16), (17, 7, 9.6)), "#8A5230", 0.07)
    m.poe(m.caixa((22, 13, 16), (12, 15, 10)), "#8A5230", 0.07)
    m.poe(m.caixa((22, 20, 16), (13, 2.4, 11)), "#B07644", 0.06)
    m.tira(m.caixa((22, 19, 16), (9, 9, 7)))
    m.pinta(m.caixa((22, 16, 16), (3, 30, 30)) & (m.y > 9) & (m.y < 19) & (abs(m.z - 16) > 4), "#3A2416", 0.05)
    m.pinta((m.y > 2) & (m.y < 3.1) & (m.x % 2 < 1), "#E8C79A", 0.03)
    m.poe(m.caixa((29, 19, 16), (2, 5, 2.4)), "#6E3E22", 0.05)
    return m


def _argola(m, cor, claro, alto=8, fora=11.4, dentro=8.8):
    m.poe(m.torno([(0, fora - .8), (.8, fora), (alto - .8, fora), (alto, fora - .8)]), cor, .03)
    m.tira(m.torno([(-1, dentro), (alto + 1, dentro)]))
    return m.pinta(m.torno([(0, 30), (1.1, 30)]) | m.torno([(alto - 1.1, 30), (alto, 30)]), claro, .02)


@receita(desenha=True)
def anilha_de_cobre():
    """Um cordão de cobre torcido, com uma folhinha verde de cobre velho pendurada."""
    m = Massa("anilha_de_cobre")
    a, d = np.degrees(np.arctan2(m.z - 16, m.x - 16)), np.hypot(m.x - 16, m.z - 16)
    m.poe(np.hypot(d - 10.4, m.y - 6) < 2.9, "#C4683C", .05)
    m.pinta(((a + (m.y - 6) * 9) % 30 < 11), "#8E4322", .04)
    m.pinta(((a + (m.y - 6) * 9 + 14) % 30 < 7) & (m.y > 6), "#F0A070", .02)
    folha = (np.hypot((m.x - 16) / 5.2, (m.y - 5) / 6.4) < 1) & (abs(m.z - 27.6) < 1.5) & (m.y > -1)
    m.poe(folha, "#4FA88C", .06)
    m.pinta(folha & ((abs(m.x - 16) < .8) | (abs(abs(m.x - 16) - (m.y - 2) * .6) < .6) & (m.y > 2)), "#A6E4CC", .02)
    return m


@receita(desenha=True)
def anilha_de_ferro():
    """Uma argola grossa de ferro com rebites e um escudo de estrela na frente."""
    m = Massa("anilha_de_ferro")
    _argola(m, "#8F98A4", "#C6CED8", 9)
    for g in range(0, 360, 45):
        if g != 90:
            m.poe(m.ovo((16 + 11.6 * _c(g), 4.5, 16 + 11.6 * _s(g)), 1.5), "#E4E9EF", .02)
    escudo = (abs(m.x - 16) < 5.6 - ((4.4 - m.y) * 1.1).clip(0, 9)) & (m.y < 12.4) & (abs(m.z - 27.4) < 1.6)
    m.poe(escudo, "#3E6FA8", .05)
    m.pinta(escudo & ((abs(m.x - 16) > 4.4 - ((4.4 - m.y) * 1.1).clip(0, 9)) | (m.y > 11.2)), "#DCE3EA", .02)
    m.pinta(escudo & ((abs(m.x - 16) + abs(m.y - 7)) < 2.9), "#FFFFFF", .0)
    return m


@receita(desenha=True)
def anilha_de_ouro():
    """Uma coroazinha de ouro para o pé, com um rubi na frente."""
    m = Massa("anilha_de_ouro")
    _argola(m, "#E2A326", "#FFE07A", 7)
    for g in range(0, 360, 45):
        x, z = 16 + 10.6 * _c(g), 16 + 10.6 * _s(g)
        alto = 14.5 if g == 90 else 12
        m.poe(m.tubo([(x, 6, z), (x, alto, z)], lambda q: 2.5 * (1 - q * .7)), "#E2A326", .03)
        m.poe(m.ovo((x, alto + .6, z), 1.3), "#FFF0A8", .02, True)
    m.poe(m.ovo((16, 5, 27.6), (4.2, 4.2, 1.8)), "#FFE07A", .02)
    m.poe(m.ovo((16, 5, 28.8), (2.9, 2.9, 1.8)), "#D8283E", .05)
    m.pinta(m.ovo((15, 6.2, 30), (1.1, 1.1, 1.8)), "#FFB4BE", .0, True)
    return m


@receita()
def maquina_emprestada():
    m = Massa("maquina_emprestada")
    m.poe(m.caixa((16, 8, 15), (24, 16, 9)), "#6A4024", 0.07)
    m.pinta(m.torno([(0, 40), (2, 40)]) | m.torno([(12, 40), (16.1, 40)]), "#2E2A30", 0.04)
    m.poe(m.caixa((16, 17, 15), (10, 3, 6)), "#3A343C", 0.04)
    m.poe(m.caixa((24, 16.6, 15), (3, 2, 3)), RUBRO, 0.03)
    lente = lambda r, z0, z1: (((m.x - 16) ** 2 + (m.y - 7.4) ** 2) ** 0.5 <= r) & (m.z > z0) & (m.z < z1)
    m.poe(lente(6.2, 18, 22), "#C8963A", 0.05)
    m.poe(lente(5, 18, 25), "#2A2830", 0.04)
    m.pinta(lente(3.7, 24, 26), "#3E74B8", 0.05, True)
    m.pinta(m.caixa((14.5, 9, 25), (1.6, 1.6, 3)), "#DDF0FF", 0, True)
    m.poe(m.caixa((8, 13.6, 20), (4, 3, 2)), "#F4F0D8", 0.02, True)
    m.poe(m.aro((16, 17, 15), 11.4, 0.95, (90, 0, 0)) & (m.y > 16), "#8A5230", 0.06)
    return m


@receita("cabo")
def vassoura():
    m = Massa("vassoura")
    m.poe(m.tubo([(12, 12, 16), (30.6, 30.6, 16)], 1.15), MADEIRA, 0.09)
    u, v = ((m.x + m.y) / 2 - 16), (m.x - m.y) / 2
    lado = (v ** 2 + ((m.z - 16) * 0.95) ** 2) ** 0.5
    abre = 3.0 + (-4 - u).clip(0, 12) * 0.52
    m.poe((u < -3) & (u > -13.4) & (lado < abre), PALHA, 0.13)
    m.pinta((u < -3.4) & (((v * 1.5) % 2 < 0.8) ^ ((m.z % 3) < 1)), "#B88A3A", 0.07)
    m.poe((u < -2.4) & (u > -5) & (lado < 3.8), RUBRO, 0.05)
    m.pinta((u < -8) & (u > -9) & (lado < 12), "#8E3A2C", 0.05)
    return m


@receita("cabinho")
def apito_de_taquara():
    m = Massa("apito_de_taquara")
    m.poe(m.tubo([(5, 5, 16), (27, 27, 16)], 3.3), "#D6BE62", 0.06)
    u = (m.x + m.y) / 2
    for k in (8, 17, 24):
        m.poe(m.tubo([(k - 0.5, k - 0.5, 16), (k + 0.5, k + 0.5, 16)], 3.8) & (abs(u - k) < 0.8), "#8E9A3E", 0.05)
    m.tira(m.caixa((21, 21, 19.4), (3.4, 2.2, 4), (0, 0, 45)))
    m.pinta(m.caixa((21, 21, 17.6), (4.4, 3.2, 1), (0, 0, 45)), "#4A3414", 0.0)
    m.poe(m.tubo([(26, 26, 16), (28, 28, 16)], 1.9), "#F0DC94", 0.04)
    m.poe(m.aro((12, 12, 16), 4, 0.8, (0, 0, -45)), RUBRO, 0.05)
    m.poe(m.tubo([(9, 15, 16), (6, 13, 17), (5, 9, 17)], 0.9), RUBRO, 0.05)
    m.poe(m.ovo((5, 7.4, 17), 1.7), "#F2C230", 0.04)
    return m


@receita("cabinho", desenha=True)
def matraca():
    """Duas tábuas presas por um cordão vermelho na frente e atrás de uma maior, de cabo: balançou, elas batem."""
    m = Massa("matraca")
    m.poe(m.tubo([(3, 3, 16), (11, 11, 16)], 1.8), "#6E4224", .07)
    m.pinta(m.tubo([(4, 4, 16), (6.4, 6.4, 16)], 2.4), RUBRO, .05)
    q = lambda c, l: m.caixa(c, l, (0, 0, 45))
    m.poe(q((19, 19, 16), (20, 14, 2.6)), "#A86A34", .08)
    m.pinta(q((19, 19, 16), (20, 14, 3)) & ~q((19, 19, 16), (17, 11, 9)), "#6E3E1E", .05)
    for z, g in ((12, -1), (20, 1)):
        m.poe(q((20, 20, z), (13, 8.4, 2)), "#E8B468", .08)
        m.pinta(q((20, 20, z + g), (13, 1.2, 3)), "#C98E42", .05)
        for a in (-2.6, 2.6):
            c = (14.6 - a * .707, 14.6 + a * .707)
            m.poe(m.tubo([(c[0], c[1], 16), (c[0] + 1.6, c[1] + 1.6, z + g * 1.4)], .95), RUBRO, .04)
    return m


@receita()
def porteira_de_corrida():
    m = Massa("porteira_de_corrida")
    for x in (4, 28):
        m.poe(m.caixa((x, 11, 16), (4, 22, 4)), RUBRO, 0.05)
        m.pinta(m.caixa((x, 11, 16), (5, 22, 5)) & ((m.y + m.x * 0.5) % 6 < 3), "#F4E4C2", 0.04)
        m.poe(m.caixa((x, 1, 16), (7, 2, 8)), "#6E4224", 0.07)
        m.poe(m.ovo((x, 28.6, 16), 2.2), "#F2C230", 0.04)
    m.poe(m.caixa((16, 24, 16), (28, 7, 3)), "#F6F0E0", 0.03)
    m.pinta(m.caixa((16, 24, 16), (28, 7, 4)) & (((m.x // 3) + (m.y // 3)) % 2 == 0), "#2A2430", 0.04)
    m.poe(m.ovo((16, 21, 17), (5, 5, 2.4)), "#F0B428", 0.04)
    m.pinta(m.caixa((16, 21, 20), (1.6, 6, 3)) | m.caixa((15, 23, 20), (1.6, 1.6, 3)) | m.caixa((16, 18.4, 20), (4, 1.2, 3)), "#6A3A10", 0.0)
    return m


# ---------------------------------------------------------------- de pano, de papel e de casca: o próprio desenho, com corpo

@receita()
def lenco_no_pescoco():
    m = Massa("lenco_no_pescoco")
    return m.desenho("lenco_no_pescoco", lambda d, x, y: 0.9 + min(d, 5) * 0.22 + (1.2 if y > 19 else 0), 16, lambda x, y: 2.2 - ((x - 16) / 6.5) ** 2 * 1.1)


@receita()
def laco_do_ninho():
    m = Massa("laco_do_ninho")
    return m.desenho("laco_do_ninho", lambda d, x, y: 0.8 + min(d, 6) * 0.75, 16, lambda x, y: -abs(x - 16) * 0.12)


@receita()
def cordel():
    m = Massa("cordel")
    return m.desenho("cordel", lambda d, x, y: 1.6)


@receita()
def pedaco_de_mapa():
    m = Massa("pedaco_de_mapa")
    return m.desenho("pedaco_de_mapa", lambda d, x, y: 0.6, 16, lambda x, y: 1.5 * math.sin(x / 32 * math.tau) + 0.8 * math.sin(y / 32 * math.tau))


def _ovo(qual):
    m = Massa("ovo/" + qual)
    return m.desenho("ovo/" + qual, lambda d, x, y: 0.9 + min(d, 8) ** 0.72 * 1.75)


for _f in sorted((ASSETS / "textures/item/ovo").glob("*.png")):
    TODOS["ovo/" + _f.stem] = (lambda q=_f.stem: _ovo(q), "peca", False)


# ---------------------------------------------------------------- os úteis e os prêmios da 0.21: o desenho da mochila sai da própria escultura

def _c(g):
    return math.cos(math.radians(g))


def _s(g):
    return math.sin(math.radians(g))


@receita(desenha=True)
def milho_dourado():
    m = espiga(Massa("milho_dourado"), "#6FAE3C", "#FFC62A")
    for x, y in ((28, 14), (12, 28), (29, 29)):
        m.poe(m.tubo([(x - 2.4, y, 20), (x + 2.4, y, 20)], .6) | m.tubo([(x, y - 2.4, 20), (x, y + 2.4, 20)], .6), "#FFF6C0", .0, True)
    return m


@receita(desenha=True)
def banho_de_folhas():
    m = Massa("banho_de_folhas")
    m.poe(m.torno([(0, 10), (10, 13.4)]), "#A56A38", .07)
    m.pinta((np.degrees(np.arctan2(m.z - 16, m.x - 16)) % 20 < 3) & ~m.torno([(0, 9), (11, 12)]), "#7A4A24", .05)
    for y in (2, 7.4):
        m.pinta(m.torno([(y, 20), (y + 1.6, 20)]), "#8E98A8", .04)
    m.tira(m.torno([(5, 9.6), (11, 11.6)]))
    m.poe(m.torno([(4, 10.6), (8, 11.2)]), "#7CC6D8", .05)
    m.pinta(m.pele(m.torno([(7, 11), (8.6, 11)])) & (np.hypot(m.x - 14, m.z - 18) % 4 < 1), "#C4ECF2", .02)
    for x, z, g in ((12, 15, 20), (20, 19, -40), (18, 11, 80)):
        folha_de(m, (x, 8.4, z), 5, 2.2, g, "#5CA63E", "#B8E08A", .3)
    return fumegar(m, [(9, 12, 14), (22, 12, 15)])


@receita(desenha=True)
def bolsa_quente():
    m = Massa("bolsa_quente")
    m.poe(m.ovo((16, 11, 16), (11, 11.6, 5)), "#D8432E", .06)
    m.pinta((abs(m.x % 4 - 2) < .6) & (m.z > 15), "#B2301E", .04)
    m.poe(m.torno([(21, 3.4), (25, 3)]), "#C23A26", .05)
    m.poe(m.torno([(25, 4.2), (28, 4.2)]), "#F2E6CE", .04)
    m.poe(m.ovo((16, 10.4, 20.6), (5, 6, 2.6)), "#FBF3DE", .03)
    m.pingos(m.ovo((16, 10.4, 21.4), (5, 6, 2.6)), ["#D9A05A"], .12)
    return fumegar(m, [(9, 21, 17), (23, 21, 17)])


@receita(desenha=True)
def rede_de_descanso():
    m = Massa("rede_de_descanso")
    for x in (2.6, 29.4):
        m.poe(m.tubo([(x, 0, 16), (x, 28, 16)], 1.7), "#8A5630", .08)
        m.poe(m.torno([(27, 2.4), (29, 2.4)], (x, 16)), "#E9B544", .04)
    fundo = 6 + ((m.x - 16) / 11.5) ** 2 * 14
    rede = (abs(m.x - 16) < 11.4) & (abs(m.z - 16) < 7) & (m.y > fundo + abs(m.z - 16) ** 2 * .07) & (m.y < fundo + 1.8 + abs(m.z - 16) ** 2 * .07)
    m.poe(rede, "#2FA79B", .05)
    m.pinta(rede & ((m.x % 6) < 1.6), "#F6E8C6", .04)
    m.pinta(rede & ((m.x % 6) > 4.6), "#E4573D", .04)
    for s, x in ((-1, 3), (1, 29)):
        for z in (11, 16, 21):
            m.poe(m.tubo([(x, 24, 16), (16 + s * 11, 19.6, z)], .6), "#F1E3C2", .04)
    m.poe(m.ovo((16, 10.6, 16), (4.4, 3.4, 3.4)), "#FFF6E4", .04)
    m.poe(m.ovo((20.6, 13.4, 16), 2.2), "#FFF6E4", .03)
    m.poe(m.ovo((20.6, 15.8, 16), (1.6, 1, .8)), "#D8322C", .03)
    return m.poe(m.ovo((22.8, 13, 16), (1.2, .8, .8)), "#F2A93A", .02)


@receita(desenha=True)
def caneleira():
    m = Massa("caneleira")
    for x, z in ((9.4, 18), (22.6, 14)):
        m.poe(m.torno([(2, 6.6), (14, 6.6)], (x, z)) & ~m.torno([(1, 3.4), (15, 3.4)], (x, z)), "#5B6672", .07)
        m.pinta(m.torno([(2, 20), (3.4, 20)], (x, z)) | m.torno([(12.6, 20), (14, 20)], (x, z)), "#2F3740", .04)
        m.poe(m.caixa((x, 8, z + 6.6), (6, 7, 2)), "#D8432E", .05)
        m.pinta(m.caixa((x, 9.6, z + 7.4), (4, 1.2, 2)) | m.caixa((x, 6.6, z + 7.4), (4, 1.2, 2)), "#FFF3D8", .02)
    return m


@receita(desenha=True)
def cofrinho():
    m = Massa("cofrinho")
    m.poe(m.ovo((15, 13, 16), (11, 9.6, 8.4)), "#D9713A", .07)
    m.poe(m.ovo((24.6, 18.6, 16), (5, 5.6, 5)), "#D9713A", .07)
    for x in (22, 25, 28):
        m.poe(m.ovo((x, 25 - abs(x - 25) * .5, 16), (1.9, 2.4, 1.4)), "#C2302A", .05)
    m.poe(m.ovo((30, 18.4, 16), (2, 1.4, 1.6)), "#F2B63C", .04)
    m.pinta(m.ovo((26.6, 20, 21), (1.3, 1.5, 2)), "#2B211C", .02)
    m.poe(m.tubo([(5, 15, 16), (2, 22, 16)], lambda t: 3.4 - t * 1.6), "#C25E2C", .06)
    m.pinta(m.ovo((14, 13, 24), (5, 3.6, 2.6)) & ((m.x + m.y) % 3 < 1.4), "#F8E6C2", .04)
    m.tira(m.caixa((14, 23, 16), (7, 4, 1.8)))
    m.poe(m.ovo((14, 23.6, 16), (3.6, 3.6, .9)), "#F6C63A", .03)
    return m.poe(m.torno([(1, 6), (4.6, 5)], (15, 16)), "#B2501F", .06)


@receita(desenha=True)
def corneta():
    m = Massa("corneta")
    m.poe(m.tubo([(2, 21, 16), (18, 21, 16)], 1.7), "#E9B544", .04)
    m.poe(m.tubo([(16, 21, 16), (30, 21, 16)], lambda t: 1.6 + 6.4 * t ** 2.2), "#F2C860", .04)
    m.tira(m.tubo([(24, 21, 16), (32, 21, 16)], lambda t: .8 + 5.6 * t))
    m.pinta((m.x > 28), "#FFE9A6", .03)
    m.poe(m.tubo([(5, 21, 16), (6, 14, 16), (18, 14, 16), (19, 21, 16)], 1.3), "#D9A441", .04)
    m.poe(m.ovo((2, 21, 16), (1.4, 2.6, 2.6)), "#F8E6B4", .03)
    pano = (m.x > 7) & (m.x < 18) & (m.y < 13) & (m.y > 2 + abs(m.x - 12.5) * .5) & (abs(m.z - 16) < 1)
    m.poe(pano, "#4A3FA0", .05)
    m.pinta(pano & ((np.hypot(m.x - 12.5, m.y - 8.4) < 2.8)), "#FFE28A", .02)
    m.pinta(pano & ((np.hypot(m.x - 13.6, m.y - 9.2) < 2.2)), "#4A3FA0", .04)
    return m


@receita(desenha=True)
def purpurina():
    m = Massa("purpurina")
    m.poe(m.torno([(0, 8.4), (17, 8.4)]), "#EAF3F4", .02)
    q = m.torno([(0, 20), (14, 20)])
    for i, c in enumerate(("#E4453A", "#F3B53A", "#59AE4C", "#3D9AD6", "#A65AD0")):
        m.pinta(q & (m.y > i * 2.9) & (m.y < i * 2.9 + 3), c, .10)
    m.pingos(q, ["#FFFFFF", "#FFF0A0"], .13)
    m.poe(m.torno([(17, 9), (22, 9)]), "#C2305C", .05)
    m.tira(m.torno([(21.4, 6), (23, 6)]))
    for i, (x, y, z) in enumerate(((10, 25, 17), (16, 27, 14), (21, 25, 18), (13, 30, 16), (24, 29, 15), (19, 31, 17))):
        m.poe(m.ovo((x, y, z), 1.2), ("#E4453A", "#F3B53A", "#59AE4C", "#3D9AD6", "#A65AD0", "#FFF0A0")[i], .0, True)
    return m


@receita(desenha=True)
def sela():
    m = Massa("sela")
    alto = 12 + ((m.x - 16) / 12) ** 2 * 7
    m.poe((abs(m.x - 16) < 12) & (abs(m.z - 16) < 7.4) & (m.y < alto) & (m.y > alto - 4 - abs(m.z - 16) * .3), "#A2482A", .07)
    m.pinta((abs(m.x - 16) < 9) & (abs(m.z - 16) < 5) & (m.y > alto - 1.4), "#C8643A", .05)
    m.poe(m.tubo([(5, 18, 11), (4, 22, 16), (5, 18, 21)], 1.7), "#E9B544", .04)
    aba = (abs(m.x - 16) < 6) & (m.y < 12) & (m.y > 4) & (abs(m.z - 24) < 1.3)
    m.poe(aba, "#7E341C", .06)
    m.pinta(aba & (abs(m.x - 16) < 4) & (abs(m.y - 8) < 2.4), "#E9B544", .04)
    m.poe(m.aro((16, 2.4, 24), 2.6, .9, (90, 0, 0)), "#C9CFD6", .03)
    m.poe(m.tubo([(26, 15, 20), (30, 18, 20), (31, 22, 20)], lambda t: 1.8 * (1 - t * .6)), "#2FA79B", .05)
    return m


@receita(desenha=True)
def paraquedas():
    m = Massa("paraquedas")
    d = np.hypot(m.x - 16, m.z - 16)
    copa = m.ovo((16, 17, 16), (14.4, 13, 14.4)) & (m.y > 17) & ~m.ovo((16, 16, 16), (13, 12, 13))
    m.poe(copa, "#FFF6E4", .05)
    a = np.degrees(np.arctan2(m.z - 16, m.x - 16)) % 60
    m.pinta(copa & (a < 30), "#3D9AD6", .06)
    m.pinta(copa & (m.y < 18.6), "#F3B53A", .04)
    for g in (45, 135, 225, 315, 0, 180):
        m.poe(m.tubo([(16 + 13.4 * _c(g), 17, 16 + 13.4 * _s(g)), (16, 5, 16)], .55), "#E6CB98", .03)
    m.poe(m.caixa((16, 3, 16), (6.6, 5.6, 5)), "#9A6238", .08)
    return m.pinta(m.caixa((16, 3, 16), (7, 1.6, 6)), "#D8432E", .04)


@receita()
def paraquedas_aberto():
    """O mesmo do ícone, armado em cima de quem cai: a copa bojuda de gomos, as penas na beira e os cordões que descem até os ombros."""
    m = Massa("paraquedas_aberto")
    d = np.hypot(m.x - 16, m.z - 16)
    a = np.degrees(np.arctan2(m.z - 16, m.x - 16)) % 60
    gomo = 1 - .5 * np.abs(np.sin(np.radians(3 * a)))
    copa = m.ovo((16, 18, 16), (15.4, 12.4, 15.4)) & (m.y > 18) & ~m.ovo((16, 17, 16), (14, 11, 14))
    m.poe(copa, "#FFF6E4", .05)
    m.pinta(copa & (a < 30), "#3D9AD6", .06)
    m.poe((d > 13.6 - gomo) & (d < 15.6) & (m.y > 15.4 + gomo * 1.6) & (m.y <= 19), "#F3B53A", .05)
    m.poe(m.ovo((16, 30.6, 16), (2.4, 1.6, 2.4)), "#D8432E", .04)
    for g in range(0, 360, 45):
        m.poe(m.tubo([(16 + 14.2 * _c(g), 17, 16 + 14.2 * _s(g)), (16 + (4.6 if _c(g) > 0 else -4.6), 0, 16)], .5), "#E6CB98", .03)
    return m


@receita(desenha=True)
def ima():
    m = Massa("ima")
    arco = (np.hypot(m.x - 16, m.y - 15) < 12) & (np.hypot(m.x - 16, m.y - 15) > 5.6) & (m.y < 15) & (abs(m.z - 16) < 3.2)
    pernas = (abs(abs(m.x - 16) - 8.8) < 3.2) & (m.y >= 15) & (m.y < 27) & (abs(m.z - 16) < 3.2)
    m.poe(arco | pernas, "#D42C2A", .05)
    m.pinta(pernas & (m.y > 21.6), "#D8DDE2", .04)
    for x, y in ((9, 18), (12, 8), (20, 8), (23, 18)):
        m.pinta(m.ovo((x, y, 19), (1, 1.2, 1)), "#5B1512", .02)
    for x, y in ((7, 30), (25, 30), (16, 25), (16, 30)):
        m.poe(m.caixa((x, y, 16), (1, 3, 1)), "#FFE28A", .0, True)
    return m


def _espiga_de_treino(nome, h, w, palha):
    m = Massa(nome)
    m.poe(m.torno([(0, w * .8), (h * .25, w), (h * .7, w * .86), (h, w * .25)]), "#F6C63A", .05)
    u = (m.y // 1.9 + ((np.degrees(np.arctan2(m.z - 16, m.x - 16)) + 180) // 30)) % 2
    m.pinta(m.torno([(h * .3, w + .1), (h, w)]) & (u == 0), "#FFE694", .03)
    for g in range(15, 375, 60):
        m.poe(m.tubo([(16, 0, 16), (16 + (w + .4) * _c(g), h * .22, 16 + (w + .4) * _s(g)), (16 + (w + 2) * _c(g), h * .5, 16 + (w + 2) * _s(g))], lambda t: w * .46 * (1 - t * .72)), palha, .07)
    # a fita com o laço, da cor do tamanho dela
    m.poe(m.torno([(h * .1, w * 1.12), (h * .2, w * 1.16)]), "#FFF3D8", .03)
    return m


@receita(desenha=True)
def espiga_pequena():
    return _espiga_de_treino("espiga_pequena", 19, 4.4, "#7CC36A")


@receita(desenha=True)
def espiga_media():
    return _espiga_de_treino("espiga_media", 25, 6, "#3D9AD6")


@receita(desenha=True)
def espiga_grande():
    m = _espiga_de_treino("espiga_grande", 30, 7.4, "#A65AD0")
    for x, y, z in ((7, 24, 20), (25, 27, 19), (24, 13, 25)):
        m.poe(m.tubo([(x - 1.6, y, z), (x + 1.6, y, z)], .5) | m.tubo([(x, y - 1.6, z), (x, y + 1.6, z)], .5), "#FFF6C0", .0, True)
    return m


def _bussola(i):
    """A pluma vermelha aponta; são dezesseis rumos, um modelo para cada."""
    m = Massa("bussola/%02d" % i)
    g = i * 22.5
    m.poe(m.torno([(0, 13), (6, 13.8)]), "#D9A441", .05)
    m.tira(m.torno([(4, 11.4), (7, 11.4)]))
    m.poe(m.torno([(3, 11.6), (4.4, 11.6)]), "#F8EFD8", .03)
    for q in range(0, 360, 45):
        m.pinta(m.ovo((16 + 9.8 * _c(q), 4, 16 + 9.8 * _s(q)), (1.1, 1.2, 1.1)), "#7A4A24", .02)
    # u anda para a ponta da pluma, v para o lado dela; no rumo 0 a ponta fica para o fundo (norte do modelo)
    u = (m.x - 16) * _s(g) - (m.z - 16) * _c(g)
    v = (m.x - 16) * _c(g) + (m.z - 16) * _s(g)
    t = (u + 1) / 11.4
    larg = 3.5 * np.sin(np.pi * (t.clip(0, 1) * .8 + .2)) ** .8
    pena = (t > 0) & (t < 1) & (abs(v) < larg) & (m.y >= 5) & (m.y < 7.4 + 2.2 * t)
    m.poe(pena, "#E4453A", .06)
    m.pinta(pena & (abs(v) < larg * .5), "#FF7A4A", .05)
    m.poe((t > -.05) & (t < 1.02) & (abs(v) < .7) & (m.y >= 5) & (m.y < 8.6 + 2.2 * t), "#FFF0D8", .02)
    m.poe((u < 0) & (u > -9) & (abs(v) < 1.7 + u * .14) & (m.y >= 5) & (m.y < 7), "#3D9AD6", .04)
    return m.poe(m.ovo((16, 7, 16), 2), "#8C5A1C", .03)


for _i in range(16):
    TODOS["bussola/%02d" % _i] = (lambda i=_i: _bussola(i), "peca", True)

# ---------------------------------------------------------------- os trinta itens de combate que se acham pelo mundo


def _deitado(m, perfil, c=(16, 16)):
    """Torno com o eixo na direção de quem olha (z)."""
    h, q = zip(*perfil)
    return (np.hypot(m.x - c[0], m.y - c[1]) <= np.interp(m.z, h, q)) & (m.z >= h[0]) & (m.z <= h[-1])


def _ang(m, c=(16, 16)):
    return np.degrees(np.arctan2(m.y - c[1], m.x - c[0])) % 360


@receita(desenha=True)
def cantil():
    m = Massa("cantil")
    m.poe(m.ovo((16, 12, 16), (10, 11, 6)), "#9A5F34", .08)
    m.pinta(m.ovo((16, 12, 21), (6, 7, 3)), "#C58A4E", .06)
    m.pinta((abs(m.x - 16) < 1.1) & (m.z > 18), "#6E3F20", .04)
    m.pinta((abs(m.y - 12) < 1.1) & (m.z > 18), "#6E3F20", .04)
    m.poe(m.torno([(21, 3), (26, 2.4)]), "#8A5230", .05)
    m.poe(m.torno([(26, 3), (29, 3)]), "#D9A441", .04)
    return m.poe(m.tubo([(7, 14, 16), (4, 24, 16), (10, 31, 16), (22, 31, 16), (28, 24, 16), (25, 14, 16)], .9), "#5C3219", .06)


@receita(desenha=True)
def taiko():
    m = Massa("taiko")
    m.poe(_deitado(m, [(5, 10), (10, 12.4), (22, 12.4), (27, 10)], (16, 15)), "#B02A24", .06)
    m.poe(_deitado(m, [(26, 10.6), (28, 10.4)], (16, 15)), "#F6E8C6", .03)
    m.pinta(_deitado(m, [(24.5, 40), (26.4, 40)], (16, 15)) & ~_deitado(m, [(24, 9), (27, 9)], (16, 15)), "#E9B544", .04)
    p = np.hypot(m.x - 16, m.y - 15)
    m.pinta((m.z > 27) & (abs(p - 7.6) < 1), "#C23A2E", .03)
    m.pinta((m.z > 27) & (p < 3.6), "#2B211C", .03)
    for g in range(0, 360, 30):
        m.poe(m.ovo((16 + 11.4 * _c(g), 15 + 11.4 * _s(g), 24), 1.2), "#F2C860", .03)
    for x in (7, 25):
        m.poe(m.caixa((x, 2.6, 16), (4, 6, 18)), "#6B3E20", .07)
    return m


@receita(desenha=True)
def espelho_de_obsidiana():
    m = Massa("espelho_de_obsidiana")
    m.poe(_deitado(m, [(13, 12.6), (18, 12.6)], (16, 19)), "#C9A24A", .06)
    m.pinta((abs(_ang(m, (16, 19)) % 30 - 15) < 5) & (m.z > 17), "#2E9C8C", .05)
    m.tira(_deitado(m, [(17, 9.6), (19, 9.6)], (16, 19)))
    m.pinta(_deitado(m, [(15, 9.6), (17, 9.6)], (16, 19)), "#1B1826", .06)
    m.pinta(m.caixa((13, 22, 16.6), (3, 9, 2), (0, 0, -38)), "#6B5E96", .03, True)
    m.pinta(m.caixa((17.6, 19, 16.6), (1.4, 8, 2), (0, 0, -38)), "#4B4170", .03, True)
    m.poe(m.caixa((16, 4, 15.5), (5, 9, 4)), "#C9A24A", .06)
    return m.pinta(m.caixa((16, 4, 18), (2, 5, 2)), "#C2402E", .04)


@receita(desenha=True)
def chifre_de_banquete():
    m = Massa("chifre_de_banquete")
    pts = [(27, 27, 16), (25, 17, 16), (19, 9, 16), (11, 5.4, 16), (3, 6, 16)]
    raio = lambda t: 5.2 * max(0, 1 - t) ** .8 + .7
    m.poe(m.tubo(pts, raio), "#D9C08C", .08)
    m.pinta(m.tubo(pts, lambda t: raio(t) + .4) & (m.x < 15), "#8E6A3E", .08)
    m.pinta(m.tubo(pts, lambda t: raio(t) + .4) & (m.x < 9), "#4A3422", .07)
    m.tira(m.caixa((27, 30, 16), (20, 8, 20), (0, 0, 10)))
    m.poe(m.torno([(23.4, 5.8), (26, 6)], (26.6, 16)), "#E9B544", .04)
    m.tira(m.torno([(24.4, 4.2), (27, 4.4)], (26.6, 16)))
    m.poe(m.torno([(22.4, 4), (24.6, 4.2)], (26.6, 16)), "#8E3A2A", .05)
    m.poe(m.torno([(13, 5.6), (15.4, 5.6)], (23, 16)), "#E9B544", .04)
    m.poe(m.ovo((3, 6, 16), (1.8, 2, 2)), "#E9B544", .03)
    return m.poe(m.tubo([(6, 7, 18), (12, 15, 19), (20, 16, 20)], .8), "#B23A2C", .05)


@receita(desenha=True)
def antolhos():
    m = Massa("antolhos")
    for x, g in ((6, 24), (26, -24)):
        m.poe(m.caixa((x, 14, 18), (3, 14, 14), (0, g, 0)), "#7A4624", .08)
        m.pinta(m.caixa((x, 14, 18), (4, 10, 10), (0, g, 0)), "#9C6236", .06)
        m.poe(m.ovo((x + (-1.6 if x < 16 else 1.6), 14, 19), 2.6), "#E0AC46", .03)
    m.poe(m.aro((16, 21, 14), 11, (1, 1.6)), "#4E2A16", .06)
    m.poe(m.aro((16, 7, 14), 11, (1, 1.4)), "#4E2A16", .06)
    return m.poe(m.caixa((16, 21, 25), (4, 5, 2)), "#E0AC46", .04)


@receita(desenha=True)
def poncho():
    m = Massa("poncho")
    meia = 5 + (30 - m.y) * .36
    corpo = (m.y > 3) & (m.y < 28) & (abs(m.x - 16) < meia) & (abs(m.z - 16) < 2.4 + (28 - m.y) * .10)
    m.poe(corpo, "#C0392E", .06)
    faixas = [(6, 8, "#F2B63C"), (8, 9.4, "#2E8F86"), (11, 14, "#F4E8CC"), (16, 17.6, "#2E8F86"), (17.6, 19, "#F2B63C"), (22, 23.4, "#7A2E86")]
    for u, v, c in faixas:
        m.pinta(corpo & (m.y > u) & (m.y < v), c, .05)
    m.pinta(corpo & (m.y > 11) & (m.y < 14) & (abs(m.y - 11 - abs((m.x % 6) - 3)) < .8), "#7A2E86", .04)
    m.tira(m.ovo((16, 29, 17), (4, 4, 6)))
    for x in range(4, 30, 3):
        m.poe(m.tubo([(x, 3.4, 18), (x, .6, 18)], .8) & (abs(m.x - 16) < 15), "#F4E8CC", .05)
    return m


@receita(desenha=True)
def ampulheta():
    m = Massa("ampulheta")
    for y in (0, 27):
        m.poe(m.torno([(y, 9.6), (y + 3, 9.6)]), "#8C5A30", .08)
    vid = m.torno([(3, 7), (8, 7.4), (14, 2), (16, 2), (22, 7.4), (27, 7)])
    m.poe(vid, "#D8EEF2", .03)
    m.pinta(m.torno([(3, 20), (9.5, 20)]) & vid, "#F0B63A", .10)
    m.pinta(m.torno([(17, 20), (20.6, 20)]) & vid, "#F0B63A", .10)
    m.pinta(m.torno([(9, 2), (17, 2)]), "#F0B63A", .06)
    for a in (45, 135, 225, 315):
        m.poe(m.tubo([(16 + 8.4 * _c(a), 2, 16 + 8.4 * _s(a)), (16 + 8.4 * _c(a), 28, 16 + 8.4 * _s(a))], 1), "#D9A441", .05)
    return m


@receita(desenha=True)
def sombrinha():
    m = Massa("sombrinha")
    d = np.hypot(m.x - 16, m.z - 16)
    copa = (d <= 14.6) & (m.y <= 27 - d * .55) & (m.y >= 24.6 - d * .55)
    m.poe(m.tubo([(16, 1, 16), (16, 29, 16)], 1), "#B98548", .05)
    m.poe(copa, "#E4573D", .05)
    a = np.degrees(np.arctan2(m.z - 16, m.x - 16)) % 45
    m.pinta(copa & (abs(a - 22) < 3.4) & (d > 3), "#F7D9A0", .04)
    m.pinta(copa & (d > 12.4), "#F6E9C8", .04)
    m.pinta(copa & (abs(d - 8) < 1.1), "#F2B63C", .04)
    return m.poe(m.ovo((16, 28.6, 16), 2), "#F2B63C", .04)


@receita(desenha=True)
def luneta():
    m = Massa("luneta")
    a, b = np.array((4, 6, 20)), np.array((28, 26, 12))
    p = lambda t: tuple(a + (b - a) * t)
    m.poe(m.tubo([p(0), p(.34)], 2.9), "#7A3E22", .07)
    m.poe(m.tubo([p(.3), p(.66)], 3.8), "#8E4A28", .07)
    m.poe(m.tubo([p(.62), p(.95)], 4.8), "#A4592E", .07)
    for t, q in ((.02, 3.6), (.33, 4.4), (.64, 5.3), (.97, 5.6)):
        m.poe(m.tubo([p(t), p(t + .04)], q) & ~m.tubo([p(-.3), p(1.3)], q - 2.2) | m.tubo([p(t), p(t + .02)], q - .3), "#E9B544", .04)
    return m


@receita(desenha=True)
def oculos_de_aviador():
    m = Massa("oculos_de_aviador")
    m.poe(m.aro((16, 15, 13), 12.4, (1.1, 3)), "#5E3A20", .07)
    for x in (9.4, 22.6):
        m.poe(_deitado(m, [(18, 7), (25, 6.4)], (x, 15)), "#C98F3E", .05)
        m.tira(_deitado(m, [(23, 4.8), (26, 4.8)], (x, 15)))
        m.pinta(_deitado(m, [(21, 4.8), (23, 4.8)], (x, 15)), "#4FB3D9", .03, True)
        m.pinta(m.caixa((x - 1, 16.6, 22.6), (1.6, 6, 2), (0, 0, -40)), "#D6F2FA", .02, True)
    return m.poe(m.caixa((16, 15, 22), (4, 2.4, 2.4)), "#8A5A2A", .04)


@receita(desenha=True)
def domino():
    m = Massa("domino")
    for (x, y, z), pontos in (((8.5, 12, 12), ((0, 5.4), (-2.6, -2.6), (2.6, -8), (0, -5.3))), ((22.5, 12, 19), ((-2.6, 8), (2.6, 8), (-2.6, 2.8), (2.6, 2.8), (-2.6, -2.8), (2.6, -8)))):
        m.poe(m.caixa((x, y, z), (12, 23, 5)), "#F7EFD9", .02)
        m.pinta(m.caixa((x, y, z), (12, 23, 5)) & (m.z < z - .4), "#8E5A30", .05)
        f = (m.z > z + 1.4) & (abs(m.x - x) < 6) & (abs(m.y - y) < 11)
        m.pinta(f & (abs(m.y - y) < .6) & (abs(m.x - x) < 5), "#B0935E", .0)
        for a, b in pontos:
            m.pinta(f & (abs(m.x - x - a) < 1.6) & (abs(m.y - y - b) < 1.6), "#C2302A" if (a, b) == (0, 5.4) else "#2B211C", .0)
    return m


@receita(desenha=True)
def bumerangue():
    m = Massa("bumerangue")
    m.poe(m.tubo([(5, 5, 16), (12, 21, 16), (17, 26, 16), (23, 22, 16), (29, 8, 16)], 3.3) & (abs(m.z - 16) < 1.5), "#A9602C", .08)
    m.pinta(((m.y < 9) & (m.y > 6)) | ((m.y > 13) & (m.y < 14.4)), "#F6EAD0", .03)
    m.pinta((m.y > 9) & (m.y < 11), "#2B211C", .03)
    for x, y in ((14.5, 23.4), (17, 25.6), (20, 24)):
        m.pinta(m.ovo((x, y, 17.4), (1, 1, 1)), "#FFF3D8", .02)
    return m.pinta((m.y > 16) & (m.y < 18), "#D8432E", .04)


@receita(desenha=True)
def mascara_de_baile():
    m = Massa("mascara_de_baile")
    e = lambda x: ((m.x - x) / 6.4) ** 2 + ((m.y - 15) / 5.6) ** 2 <= 1
    corpo = (e(10) | e(22) | ((abs(m.x - 16) < 6) & (abs(m.y - 15.6) < 4))) & (abs(m.z - 18 + (m.x - 16) ** 2 * .022) < 1.8)
    m.poe(corpo, "#F4EFE4", .03)
    m.pinta(corpo & (m.x > 16), "#7A2E86", .05)
    m.pinta(corpo & ~(((m.x - 10) / 5.4) ** 2 + ((m.y - 15) / 4.6) ** 2 <= 1) & ~(((m.x - 22) / 5.4) ** 2 + ((m.y - 15) / 4.6) ** 2 <= 1), "#E9B544", .04)
    for x in (10.4, 21.6):
        m.tira(((m.x - x) / 3.2) ** 2 + ((m.y - 15) / 2) ** 2 <= 1)
    for i, c in enumerate(("#2FA79B", "#E9B544", "#C2305C")):
        m.poe(m.tubo([(20 + i * 2, 19, 17), (23 + i * 2.6, 26 - i, 16), (22 + i * 3.4, 31 - i * 2.4, 15)], lambda t: 1.9 * (1 - t * .6)), c, .06)
    return m.poe(m.tubo([(4, 14, 14), (3, 6, 13), (6, 1, 13)], .9), "#C2305C", .05)


@receita(desenha=True)
def caixinha_de_musica():
    m = Massa("caixinha_de_musica")
    m.poe(m.caixa((16, 6, 17), (22, 12, 15)), "#8E4A2E", .07)
    m.tira(m.caixa((16, 11, 17), (18, 6, 11)))
    m.pinta(m.caixa((16, 7.6, 17), (18, 1.4, 11)), "#C2305C", .05)
    m.pinta(m.caixa((16, 6, 24.4), (14, 6, 1.6)), "#E9B544", .04)
    m.pinta(m.caixa((16, 6, 24.6), (11, 3.6, 1.6)), "#6E3420", .05)
    m.poe(m.caixa((16, 18, 8), (22, 14, 2.6), (14, 0, 0)), "#A65A36", .07)
    m.pinta(m.caixa((16, 18, 9.4), (17, 10, 1.6), (14, 0, 0)), "#F3D7DE", .03)
    m.poe(m.tubo([(16, 8, 17), (16, 13, 17)], .8), "#E9B544", .02)
    m.poe(m.ovo((16, 15.6, 17), (4, 3, 2.6)), "#FFF6E4", .03)
    m.poe(m.tubo([(19, 16, 17), (20.4, 19, 17)], 1.6), "#FFF6E4", .03)
    m.poe(m.ovo((20.4, 21, 17), (1, 1.4, .9)), "#D8322C", .03)
    m.poe(m.ovo((22.4, 19, 17), (1.2, .8, .8)), "#F2A93A", .02)
    return m.poe(m.tubo([(27, 6, 17), (30, 6, 17), (30, 10, 17)], 1), "#E9B544", .03)


@receita(desenha=True)
def bombinhas():
    m = Massa("bombinhas")
    m.poe(m.tubo([(16, 31, 16), (16, 4, 16)], .8), "#E9D9B0", .04)
    for i in range(5):
        for s in (-1, 1):
            y = 25 - i * 5
            a, b = (16 + s * 2, y, 16 + (i % 2) * 2), (16 + s * 9, y - 4.6, 18 + (i % 2) * 2)
            m.poe(m.tubo([a, b], 2.3), "#D42C2A", .05)
            m.pinta(m.ovo(b, 2.8), "#F2BE4A", .04)
            m.pinta(m.ovo(a, 2.2), "#F2BE4A", .04)
    m.poe(m.tubo([(16, 28, 16), (18, 31, 16)], 1.1), "#FFB43A", .03, True)
    return m.poe(m.ovo((18.6, 31, 16), 1.6), "#FFF0A0", .02, True)


@receita(desenha=True)
def gongo():
    m = Massa("gongo")
    for x in (3, 29):
        m.poe(m.caixa((x, 15, 16), (3, 30, 3)), "#8E2A22", .07)
        m.poe(m.caixa((x, 1.4, 16), (4.4, 2.6, 13)), "#6E1E18", .06)
    m.poe(m.caixa((16, 29, 16), (31, 3, 3.6)), "#A8342A", .06)
    for x in (10, 22):
        m.poe(m.tubo([(x, 28, 16), (x, 23, 16)], .7), "#F0E2BC", .04)
    m.poe(_deitado(m, [(14.4, 10.4), (17.6, 10.4)], (16, 15)), "#D79A35", .06)
    p = np.hypot(m.x - 16, m.y - 15)
    m.pinta((m.z > 16.6) & (abs(p - 7.4) < .9), "#8C5A1C", .04)
    m.pinta((m.z > 16.6) & (p > 9.2), "#F0C25A", .04)
    return m.poe(m.ovo((16, 15, 17.6), (3.8, 3.8, 2.6)), "#F6D27A", .04)


@receita(desenha=True)
def catavento():
    m = Massa("catavento")
    m.poe(m.tubo([(16, 0, 15), (16, 20, 15)], 1), "#F1E3C2", .05)
    p, a = np.hypot(m.x - 16, m.y - 20), _ang(m, (16, 20))
    for i, c in enumerate(("#E4453A", "#F3B53A", "#3D9AD6", "#59AE4C")):
        q = (a - i * 90) % 360
        pa = (q < 90) & (p < 11.5 * (1 - q / 125)) & (p > .5)
        m.poe(pa & (abs(m.z - 18.4) < 1.1 + p * .06), c, .05)
        m.pinta(pa & (q > 52), "#FFF4DA" if i % 2 else "#FBE0B0", .04)
    return m.poe(m.ovo((16, 20, 20), 2.2), "#5C3A20", .04)


@receita(desenha=True)
def ancora():
    m = Massa("ancora")
    m.poe(m.tubo([(16, 4, 16), (16, 24, 16)], 1.9), "#5E7488", .06)
    m.poe(m.tubo([(4, 12, 16), (7, 6, 16), (16, 3, 16), (25, 6, 16), (28, 12, 16)], 1.9), "#5E7488", .06)
    for s, x in ((1, 4), (-1, 28)):
        m.poe(m.tubo([(x - s * 1.6, 9.4, 16), (x, 14.6, 16), (x + s * 5, 10.8, 16)], 1.5), "#7E95A8", .05)
    m.poe(m.tubo([(8, 21, 16), (24, 21, 16)], 1.7), "#9A6238", .06)
    m.poe(m.aro((16, 27, 16), 3.2, 1.2, (90, 0, 0)), "#7E95A8", .05)
    return m.poe(m.tubo([(18, 28, 17), (23, 25, 19), (19, 17, 19), (12, 14, 18.4), (12, 7, 19)], 1.2), "#E6CB98", .07)


@receita(desenha=True)
def cuia():
    m = Massa("cuia")
    m.poe(m.torno([(1, 6), (3, 9), (9, 10.4), (15, 8.6), (19, 7), (22, 8.4)]), "#7E4422", .08)
    m.pinta(m.torno([(19, 20), (22, 20)]), "#DADFE4", .04)
    m.tira(m.torno([(19, 5.6), (23, 7)]))
    m.poe(m.torno([(17, 5.8), (20.6, 6.4)]), "#8FB23C", .13)
    m.pinta(m.torno([(7, 20), (9, 20)]) & ((m.x + m.z) % 4 < 2), "#E8C27A", .04)
    m.poe(m.tubo([(18, 16, 16), (24, 30, 14)], 1.1), "#D8DDE2", .04)
    m.poe(m.tubo([(24, 30, 14), (27, 31, 13)], 1.2), "#E8B84A", .03)
    for a in (0, 120, 240):
        m.poe(m.tubo([(16 + 6 * _c(a), 3, 16 + 6 * _s(a)), (16 + 8.5 * _c(a), .5, 16 + 8.5 * _s(a))], 1.1), "#C9CFD6", .04)
    return fumegar(m, [(12, 21, 17)])


@receita(desenha=True)
def trevo():
    m = Massa("trevo")
    m.poe(m.tubo([(16, 16, 16), (18, 8, 16), (23, 1, 16)], 1.1), "#3F8A35", .06)
    for g in (45, 135, 225, 315):
        cx, cy = 16 + 7 * _c(g), 19 + 7 * _s(g)
        for s in (-1, 1):
            m.poe(m.ovo((cx + 2.6 * _c(g + 90 * s) + 1.2 * _c(g), cy + 2.6 * _s(g + 90 * s) + 1.2 * _s(g), 16), (4.2, 4.2, 1.7)), "#58B04A", .07)
        m.poe(m.tubo([(16, 19, 16), (cx, cy, 16)], lambda t: 1.2 + 2.6 * t), "#58B04A", .07)
        m.pinta(m.tubo([(16 + 3 * _c(g), 19 + 3 * _s(g), 17.4), (16 + 10 * _c(g), 19 + 10 * _s(g), 17.4)], .8), "#B8E59A", .03)
    return m


@receita(desenha=True)
def pedra_de_amolar():
    m = Massa("pedra_de_amolar")
    for x in (5, 27):
        m.poe(m.tubo([(x, 0, 8), (x, 15, 16)], 1.5), "#8A5630", .07)
        m.poe(m.tubo([(x, 0, 24), (x, 15, 16)], 1.5), "#8A5630", .07)
    p = np.hypot(m.y - 16, m.z - 16)
    m.poe((p < 11.6) & (abs(m.x - 16) < 4.6), "#A7ADB4", .08)
    m.pinta((p > 10.6) & (abs(m.x - 16) < 4.6), "#C9CED3", .09)
    m.poe((p < 2) & (m.x > 2) & (m.x < 30), "#5B4330", .05)
    m.poe(m.tubo([(30, 16, 16), (30, 10, 19)], 1.2), "#C98F3E", .04)
    m.pingos(m.pele(m.y > 22), ["#FFD76A", "#FF9A3C"], .13)
    return m


@receita(desenha=True)
def moeda_de_duas_caras():
    m = Massa("moeda_de_duas_caras")
    for x, y, z, g, luz, som in ((12, 18, 12, -16, "#D9DEE6", "#8E98A8"), (20, 13, 18, 18, "#F4C64A", "#B57A1C")):
        u = m._de((x, y, z), (0, g, 0))
        p = np.hypot(u[0], u[1])
        m.poe((p <= 11) & (abs(u[2]) <= 1.6), luz, .04)
        m.pinta((abs(p - 9.4) < .8) & (abs(u[2]) <= 1.7), som, .03)
        cara = ((u[0] / 4.4) ** 2 + ((u[1] - 1) / 5) ** 2 <= 1) | ((abs(u[0]) < 3) & (u[1] < -2) & (u[1] > -6.4)) | ((abs(u[1] - .4) < 1.2) & (u[0] > 3) & (u[0] < 6))
        m.pinta(cara & (abs(u[2]) <= 1.7), som, .03)
        m.pinta((np.hypot(u[0] - 1.4, u[1] - 2) < 1) & (abs(u[2]) <= 1.7), luz, .02)
    return m


@receita(desenha=True)
def pipa():
    m = Massa("pipa")
    u, v = m.x - 17, m.y - 19
    los = (abs(u) / 11 + abs(v) / 12) <= 1
    p = los & (abs(m.z - 16) < .9)
    m.poe(p, "#F3B53A", .04)
    m.pinta(p & (u * v > 0), "#D8432E", .04)
    m.pinta(p & ((abs(u) / 11 + abs(v) / 12) <= .42), "#FFF3D8", .03)
    m.pinta(p & (np.hypot(u, v) < 2.6), "#2F7FB8", .03)
    m.poe(m.tubo([(17, 7.4, 17), (17, 31, 17)], .7), "#8A5630", .04)
    m.poe(m.tubo([(6, 19, 17), (28, 19, 17)], .7), "#8A5630", .04)
    pts = [(17, 7, 16), (13, 4.6, 16), (10, 6, 16), (6, 3, 16), (2, 4, 16)]
    m.poe(m.tubo(pts, .7), "#F1E3C2", .03)
    for (x, y, z), c in zip(pts[1:4], ("#D8432E", "#2F7FB8", "#59AE4C")):
        m.poe(m.caixa((x, y, z), (4, 2.6, 2), (0, 0, 30)), c, .04)
    return m


@receita(desenha=True)
def sais_de_cheiro():
    m = Massa("sais_de_cheiro")
    m.poe(m.torno([(0, 7), (2, 8.4), (14, 8.4), (18, 3.4), (21, 3)]), "#BFE3EA", .03)
    m.pinta(m.torno([(2, 20), (10, 20)]) & ~m.torno([(0, 6), (12, 6)]), "#F6F2EA", .09)
    m.poe(m.caixa((16, 8, 24.4), (9, 7, 1.4)), "#FFF6DE", .03)
    m.pinta(m.tubo([(13.4, 6, 25), (18.6, 10, 25)], 1.3), "#C2305C", .03)
    m.poe(m.torno([(20, 3.8), (22, 3.8)]), "#C2305C", .05)
    m.poe(m.ovo((16, 25.6, 16), (4, 4, 4)), "#D8F2F6", .03)
    m.pinta(m.ovo((14.6, 27, 18), (1.6, 1.6, 2)), "#FFFFFF", .01, True)
    return m


@receita(desenha=True)
def sopa_de_pedra():
    m = tigela(Massa("sopa_de_pedra"), "#6A3A22", 13, 11, 7, caldo="#D9973A")
    m.pinta(m.torno([(8, 20), (9.6, 20)]) & ~m.torno([(7, 11), (10, 11)]), "#F0C77E", .05)
    m.poe(m.ovo((15, 11.6, 15), (6, 5, 5), (0, 20, 0)), "#9AA0A6", .10)
    m.pinta(m.ovo((13, 15, 16), (3, 2, 3)), "#C3C8CC", .06)
    for x, z in ((23, 18), (9, 21), (20, 22)):
        m.poe(m.ovo((x, 10.4, z), (2.2, 1.4, 2.2)), "#E8662E", .06)
    m.pingos(m.pele(m.y > 8), ["#5E9E3A", "#8AC25A"], .09)
    return fumegar(m, [(21, 15, 13), (8, 13, 14)])


@receita(desenha=True)
def disco_riscado():
    m = Massa("disco_riscado")
    u = m._de((16, 16, 16), (0, 0, 0))
    p = np.hypot(u[0], u[1])
    m.poe((p < 14.4) & (abs(u[2]) < 1.2), "#23232C", .05)
    m.pinta((p % 2.4 < .7) & (p > 5), "#3B3B48", .03)
    m.pinta((p < 5) & (abs(u[2]) < 1.3), "#D8432E", .04)
    m.pinta((p < 5) & (p > 4), "#F2B63C", .03)
    m.pinta((abs(_ang(m) - 58) < 9) & (p > 5.4), "#5C5C70", .03)
    m.tira(p < 1)
    for x0, y0, x1, y1 in ((8, 24, 11, 20), (11, 20, 8.6, 17), (8.6, 17, 11.4, 13)):
        m.pinta(m.tubo([(x0, y0, 17), (x1, y1, 17)], .8), "#F6F0DC", .02)
    return m


@receita(desenha=True)
def limao_em_conserva():
    m = Massa("limao_em_conserva")
    m.poe(m.torno([(0, 9), (1, 10), (18, 10), (21, 8)]), "#D4ECE4", .03)
    for x, y, z in ((11, 6, 21), (21, 6, 20), (16, 13, 22), (9, 14, 19), (23, 14, 18)):
        m.pinta(m.ovo((x, y, z), (4.4, 3.8, 6)), "#F2D03A", .06)
        m.pinta(m.ovo((x + 1, y + 1, z + 3), (1.6, 1.4, 3)), "#FFF0A0", .03)
    m.pinta(m.tubo([(17, 2, 25), (14, 9, 25.6), (18, 17, 25)], .8), "#5E9E3A", .04)
    m.poe(m.torno([(21, 8.8), (25, 8.8)]), "#2F7FB8", .05)
    m.pinta(m.torno([(21, 20), (25, 20)]) & (np.degrees(np.arctan2(m.z - 16, m.x - 16)) % 30 < 15), "#F6EBD0", .03)
    m.poe(m.torno([(25, 7.6), (26, 7)]), "#3E93CE", .04)
    return m


@receita(desenha=True)
def quebra_queixo():
    m = Massa("quebra_queixo")
    m.poe(m.caixa((16, 5, 16), (24, 10, 15)), "#C97A2E", .10)
    m.pingos(m.y > 0, ["#FBF1DC", "#F2D9A6", "#8E4A1A"], .26)
    m.poe(m.caixa((16, 9.6, 16), (24, 1.6, 15)), "#E39A44", .10)
    m.pingos(m.pele(m.y > 8), ["#FFF6E4"], .24)
    m.poe(m.caixa((13, 13, 16), (13, 6, 11), (0, 16, 0)), "#D48634", .10)
    m.pingos(m.y > 10, ["#FBF1DC", "#8E4A1A"], .20)
    for x in (22, 25):
        m.poe(m.tubo([(x, 9, 23), (x + .6, 4, 24.4), (x + .2, 1.6, 24.6)], lambda t: 1.3 - .4 * t), "#E9A648", .03, True)
    return m


@receita(desenha=True)
def tinta_de_lula():
    m = Massa("tinta_de_lula")
    m.poe(m.torno([(0, 9), (2, 10.4), (11, 10.4), (15, 5), (18, 5)]), "#3A4C78", .04)
    m.pinta(m.torno([(0, 20), (10, 20)]), "#1A1C2E", .06)
    m.poe(m.torno([(18, 6), (20.4, 6)]), "#C9A24A", .05)
    m.tira(m.torno([(17, 3.4), (21, 3.4)]))
    m.poe(m.torno([(15, 3.6), (19, 3.6)]), "#12121E", .04)
    m.pinta(m.caixa((16, 7, 26), (9, 7, 2.4)) & (m.z > 24.4), "#F6E8C6", .03)
    lula = ((m.x - 16) ** 2 / 5 + (m.y - 8.6) ** 2 / 4 <= 1) | ((abs(m.y - 5.4) < 1.6) & (abs(m.x - 16) < 2.4) & ((m.x % 2) < 1.1))
    m.pinta(lula & (m.z > 24.6), "#7A2E86", .03)
    return m.poe(m.tubo([(18, 17, 17), (26, 31, 13)], lambda t: .8 + 1.6 * math.sin(math.pi * min(1, max(0, t * 1.25 - .25)))), "#F2F4F6", .05)


@receita(desenha=True)
def gengibre():
    m = Massa("gengibre")
    for x, y, z, rr in ((11, 5, 15, (8, 4.6, 5)), (21, 6, 14, (6, 5, 5)), (15, 11, 15, (5, 4, 4.4)), (24, 11, 16, (3.4, 4.4, 3.4)), (6, 8.6, 18, (3.4, 4, 3.4)), (17, 5, 21, (5, 4, 4))):
        m.poe(m.ovo((x, y, z), rr), "#E2AE5C", .07)
    m.pinta((m.x * 1.1 + m.y * .6) % 5 < 1, "#C0863A", .06)
    m.pingos(m.pele(m.y > 2), ["#FFFFFF", "#FFF6DE", "#FDEBC0"], .55)
    m.pingos(m.y > 0, ["#FFFFFF"], .10)
    return m


def _bau(nome, metal, claro, pedras):
    m = Massa(nome)
    m.poe(m.caixa((16, 7, 16), (26, 13, 17)), "#8A5228", .08)
    m.pinta((m.y % 4 < .8), "#6A3C1C", .05)
    p = np.hypot(m.y - 13, m.z - 16)
    m.poe((abs(m.x - 16) < 13) & (p < 8.6) & (m.y > 13), "#A4642F", .08)
    for x in (5, 27):
        m.pinta(abs(m.x - x) < 1.6, metal, .04)
    m.pinta(abs(m.y - 13.4) < 1, metal, .04)
    m.poe(m.caixa((16, 12.6, 25), (6, 7, 2.4)), claro, .04)
    m.pinta(m.ovo((16, 13, 26), (1.2, 1.6, 1.4)), "#4E2A16", .02)
    for x, h in ((9, 27), (12.6, 25), (16, 29), (19.4, 25), (23, 27)):
        m.poe(m.tubo([(x, 21, 16), (x, h, 16)], lambda t: 1.9 * (1 - t * .55)), claro, .03)
    m.poe(m.caixa((16, 21.6, 16), (17, 2.4, 5)), metal, .04)
    for x, c in zip((10, 16, 22), pedras):
        m.pinta(m.ovo((x, 21.6, 19), (1.2, 1.2, 1.6)), c, .02)
    return m


@receita(desenha=True)
def bau_de_bronze():
    return _bau("bau_de_bronze", "#B4703C", "#DE9A5C", ("#59AE4C",) * 3)


@receita()
def bau_de_bronze_aberto():
    return _bau_aberto("bau_de_bronze_aberto", "#B4703C", "#DE9A5C", ("#59AE4C",) * 3)


@receita(desenha=True)
def bau_de_prata():
    return _bau("bau_de_prata", "#A9B4C2", "#E3EAF2", ("#3D9AD6",) * 3)


@receita()
def bau_de_prata_aberto():
    return _bau_aberto("bau_de_prata_aberto", "#A9B4C2", "#E3EAF2", ("#3D9AD6",) * 3)


@receita(desenha=True)
def bau_de_ouro():
    return _bau("bau_de_ouro", "#E9B544", "#FFD452", ("#E4453A", "#A65AD0", "#E4453A"))


@receita()
def bau_de_ouro_aberto():
    return _bau_aberto("bau_de_ouro_aberto", "#E9B544", "#FFD452", ("#E4453A", "#A65AD0", "#E4453A"))


def _bau_aberto(nome, metal, claro, pedras):
    """O mesmo baú com a tampa para trás e a luz saindo de dentro: é o da tela de escolher o prêmio."""
    m = Massa(nome)
    m.poe(m.caixa((16, 7, 21), (26, 13, 17)), "#8A5228", .08)
    m.pinta((m.y % 4 < .8), "#6A3C1C", .05)
    for x in (5, 27):
        m.pinta(abs(m.x - x) < 1.6, metal, .04)
    m.pinta(abs(m.y - 12.6) < 1.2, metal, .04)
    m.tira(m.caixa((16, 12, 21), (21, 6, 12.4)))
    m.poe(m.ovo((16, 8.6, 21), (10.4, 3.4, 6.2)), "#FFE27A", .1, True)
    for i, (x, z) in enumerate(((9.5, 22), (13, 18.5), (16.4, 22.6), (20, 19), (23, 22.4))):
        m.poe(m.ovo((x, 11.4, z), 1.5), pedras[i % len(pedras)], .03, True)
    m.poe(m.caixa((16, 10.6, 30), (6, 5, 2)), claro, .04)
    g = math.radians(68)
    y, z = m.y - 13.4, m.z - 12.4
    b, f = y * math.cos(g) - z * -math.sin(g), z * math.cos(g) - y * math.sin(g)
    b, f = y * math.cos(g) - z * math.sin(g), y * math.sin(g) + z * math.cos(g)
    casca = np.hypot(b, f - 8.5)
    tampa = (abs(m.x - 16) < 13) & (casca < 8.6) & (b > 0)
    m.poe(tampa, "#A4642F", .08)
    for x in (5, 27):
        m.pinta(tampa & (abs(m.x - x) < 1.6), metal, .04)
    m.pinta(tampa & (b < 1.5), metal, .04)
    m.tira((abs(m.x - 16) < 10.6) & (casca < 6.4) & (b > -1) & (b < 6.4))
    m.pinta((abs(m.x - 16) < 10.8) & (casca < 7.2) & (b > 0), "#6A3C1C", .06)
    return m


def cores_das_penas(especie):
    """Borda, meio e miolo da Pluma Viva: três das cores das penas da espécie, da mais escura à mais clara."""
    import json
    f = json.loads((ASSETS.parents[1] / "galetocraft_dados/animacoes.json").read_text(encoding="utf-8"))["especies"][especie]["penas"]
    rgb = [tuple(int(c.lstrip("#")[i:i + 2], 16) for i in (0, 2, 4)) if isinstance(c, str) else (c >> 16 & 255, c >> 8 & 255, c & 255) for c in f]
    luz = lambda c: .3 * c[0] + .59 * c[1] + .11 * c[2]
    rgb = sorted(dict.fromkeys(rgb), key=luz)
    a, b, c = rgb[0], rgb[len(rgb) // 2], rgb[-1]
    sobe = lambda c, q: tuple(round(v + (255 - v) * q) for v in c)
    if luz(c) - luz(b) < 30:
        c = sobe(b, .45)
    if luz(b) - luz(a) < 22:
        b = sobe(a, .22)
    return ["#%02X%02X%02X" % q for q in (a, b, c)]


def _pluma_viva(especie):
    m = Massa("pluma_viva/" + especie)
    borda, meio, miolo = cores_das_penas(especie)
    d = np.array((22, 30)) / math.hypot(22, 30)
    t = ((m.x - 5) * d[0] + (m.y - 1) * d[1]) / math.hypot(22, 30)
    v = (m.x - 5) * -d[1] + (m.y - 1) * d[0] + 2.4 * np.sin(np.pi * t.clip(0, 1))
    larg = 7.4 * np.sin(np.pi * ((t - .2) / .8).clip(0, 1)) ** .7
    corpo = (t > .2) & (t < 1) & (abs(v) < larg) & (abs(m.z - 16 + abs(v) * .12) < 1.3)
    m.poe(corpo, borda, .05)
    m.pinta(corpo & (abs(v) < larg * .72), meio, .05)
    m.pinta(corpo & (abs(v) < larg * .42), miolo, .04)
    m.tira(corpo & ((t * 37 - abs(v) * .5) % 6 < 1) & (abs(v) > larg * .5))
    m.poe((t > 0) & (t < .97) & (abs(v) < .9) & (abs(m.z - 16.4) < 1.4), "#FFF6D2", .0, True)
    for x, y in ((5, 19), (27, 13), (10, 28), (20, 5)):
        m.poe(m.ovo((x, y, 18), 1.2), "#FFE28A", .0, True)
    return m


def _dos_eventos():
    import json
    return sorted(e["especie"] for e in json.loads((ASSETS.parents[1] / "galetocraft_dados/encantados.json").read_text(encoding="utf-8"))["eventos"])


for _e in _dos_eventos():
    TODOS["pluma_viva/" + _e] = (lambda e=_e: _pluma_viva(e), "peca", True)
