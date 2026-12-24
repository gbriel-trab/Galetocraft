"""Os balcões das vilas: um para cada ofício, com a mercadoria em cima, e o mesmo balcão fechado de noite, com o pano por cima.

    python3 ferramentas/gerar_bancas.py                          grava models/block/banca e textures/block/banca
    python3 ferramentas/gerar_bancas.py --ver PASTA [ofício…]    só desenha a folha de conferência

A frente (quem compra) é -z; quem vende fica atrás. O meio do balcão fica baixo de propósito: é por ali que se vê o rosto de
quem atende. A mercadoria alta mora nos cantos.
"""
import random
import sys
from pathlib import Path

from gente import FACES, LADOS, mistura, rgb, tom
from gente_roupas import bolinhas, chita, cortar, folhagem, garrafa, listras, maco, pote, rolo_de_pano, xadrez, cesto
from moveis import Movel, ver_bloco

M = "movel"
LATAO, FERRO, ACO = "#D9A83E", "#4A4A54", "#A8AEB8"
BRANCO = "#F4EEE0"


# ---------------------------------------------------------------- peças que se repetem

def tabuas(q, cor, passo=4, lados=LADOS, em_pe=False):
    """Riscos de junta de tábua, com um prego em cada ponta."""
    for lado in lados:
        w, h = q.medida(lado)
        for y in range(h):
            for x in range(w):
                if (x if em_pe else y) % passo == passo - 1:
                    q.ponto(lado, x, y, tom(cor, -0.42 - 0.06 * ((x + y) % 2)))
                elif (x if em_pe else y) % passo == 0:
                    q.escurecer(lado, x, y, x, y, 0.10)
        if not em_pe and w > 4:
            for y in range(1, h, passo):
                q.ponto(lado, 1, y, tom(cor, -0.55)), q.ponto(lado, w - 2, y, tom(cor, -0.55))
    return q


def tampo(m, cor, y=13, w=18, d=16, z=-8, borda=None):
    q = m.peca((-w / 2, y, z), (w, 2, d), "tampo").pintar(cor, "madeira")
    for x in range(w):
        for k in range(d):
            if k % 4 == 3:
                q.ponto("cima", x, k, tom(cor, -0.24))
            if (x * 7 + k * 3) % 23 == 0:
                q.ponto("cima", x, k, tom(cor, -0.16))
    for lado in LADOS:
        q.linha(0, borda or tom(cor, 0.22), (lado,)), q.linha(1, tom(borda or cor, -0.22), (lado,))
    return q


def pano_da_frente(m, cor, y0=3, h=10, w=16, z=-8.1, estampa=None, barra=None, desenho=None, paleta=None, dx=0, dy=0, bicos=True):
    """O pano pendurado na frente do balcão, com a barra em bicos e o desenho do ofício."""
    q = m.peca((-w / 2, y0, z), (w, h, 1), "pano").pintar(cor, "pano")
    if estampa:
        estampa(q)
    if barra:
        q.linha(-2, barra), q.linha(-3, tom(barra, -0.18)), q.linha(0, barra)
    if desenho:
        larg = max(len(l) for l in desenho)
        q.desenho("frente", (w - larg) // 2 + dx, (h - len(desenho)) // 2 + dy, desenho, paleta)
    if bicos:
        for lado in ("frente", "tras"):
            for x in range(w):
                if x % 4 == 3:
                    q.ponto(lado, x, h - 1, None)
        for x in range(w):
            q.ponto("baixo", x, 0, None)
    return q


def monte(q, cores, r=None, lados=("cima",)):
    """Grão solto: cada pixel de um tom."""
    r = r or q.r
    for lado in lados:
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(h):
                q.ponto(lado, x, y, tom(r.choice(cores), r.uniform(-0.14, 0.14)))
    return q


def saco(m, x, y, z, graos, w=6, h=6, d=6, pano="#C9A36A", listra=None, nome="saco", giro=None, cheio=1):
    """Saco de estopa aberto, com a boca enrolada e o grão aparecendo."""
    q = m.peca((x, y, z), (w, h, d), nome, giro=giro, pivo=(x + w / 2, y, z + d / 2)).pintar(pano, "palha")
    for lado in LADOS:
        q.escurecer(lado, 0, h - 1, 9, h - 1, -0.2)
        if listra:
            q.coluna(lado, 1, listra), q.coluna(lado, w - 2, listra)
    b = m.peca((x, y + h - 1, z), (w, 2, d), f"{nome}_boca", 0.5, giro, (x + w / 2, y, z + d / 2)).pintar(tom(pano, 0.10), "palha").linha(1, tom(pano, -0.22))
    monte(b.pintar(graos[0], "liso", "cima", 1, 1, w - 2, d - 2), [pano, tom(pano, 0.15)])
    for i in range(1, w - 1):
        for j in range(1, d - 1):
            b.ponto("cima", i, j, tom(q.r.choice(graos), q.r.uniform(-0.12, 0.12)))
    for c in range(cheio):
        monte(m.peca((x + 1 + c, y + h + 1 + c, z + 1 + c), (w - 2 - 2 * c, 1, d - 2 - 2 * c), f"{nome}_monte{c}", 0.2, giro, (x + w / 2, y, z + d / 2)), graos, lados=FACES[:5])
    return q


def vidro(m, x, y, z, dentro, w=4, h=5, d=4, tampa="#B23A2E", nome="vidro", cheio=None):
    """Pote de vidro: o que tem dentro aparece, com o brilho do vidro na quina."""
    q = m.peca((x, y, z), (w, h, d), nome)
    ate = cheio or h - 1
    for lado in LADOS:
        a, b = q.medida(lado)
        for i in range(a):
            for j in range(b):
                q.ponto(lado, i, j, tom(q.r.choice(dentro), q.r.uniform(-0.10, 0.10)) if j >= b - ate else "#CFE6E6")
        q.coluna(lado, 0, "#E8F6F4", 0, b - 2), q.ponto(lado, 1, 1, "#FFFFFF"), q.coluna(lado, a - 1, tom(dentro[0], -0.3), b - ate, b - 1)
    q.pintar("#CFE6E6", "liso", "cima"), q.pintar(tom(dentro[0], -0.4), "liso", "baixo")
    if tampa:
        m.peca((x, y + h, z), (w, 1, d), f"{nome}_tampa", 0.2).pintar(tampa, "metal")
    return q


def balanca(m, x, y, z, cor=LATAO, base="#A8382E", nome="balanca"):
    """Balança de dois pratos, um mais baixo que o outro."""
    m.peca((x - 1.5, y, z - 1.5), (3, 1, 3), f"{nome}_pe").pintar(base, "metal")
    m.peca((x - 0.5, y + 1, z - 0.5), (1, 7, 1), f"{nome}_haste").pintar(cor, "metal")
    m.peca((x - 4.5, y + 7.4, z - 0.5), (9, 1, 1), f"{nome}_braco", giro=(0, 0, 9), pivo=(x, y + 8, z)).pintar(cor, "metal", k=0.05)
    m.peca((x - 0.5, y + 8, z - 0.5), (1, 1, 1), f"{nome}_no", 0.3).pintar(tom(cor, 0.2), "metal")
    for s, dy in ((-1, 2.4), (1, 3.8)):
        px = x + s * 4
        f = m.peca((px - 1.5, y + dy, z), (3, 4, 0), f"{nome}_fio{s}")
        for lado in ("frente", "tras"):
            for i, j in ((1, 0), (1, 1), (0, 2), (2, 2), (0, 3), (2, 3)):
                f.ponto(lado, i, j, "#6A4A20")
        m.peca((px - 1.5, y + dy - 1, z - 1.5), (3, 1, 3), f"{nome}_prato{s}", 0.15).pintar(cor, "metal").linha(0, tom(cor, 0.35))


def lampiao(m, x, y, z, nome="lampiao", cor="#3A3A44"):
    """Lampião de querosene aceso: {@code x, z} é o meio."""
    m.peca((x - 2, y, z - 2), (4, 1, 4), f"{nome}_base").pintar(cor, "metal")
    q = m.peca((x - 1.5, y + 1, z - 1.5), (3, 4, 3), f"{nome}_luz")
    for lado in FACES:
        w, h = q.medida(lado)
        for i in range(w):
            for j in range(h):
                q.ponto(lado, i, j, "#FFF6D0" if (i, j) in ((1, 1), (1, 2)) else "#FFC85A" if j < 3 else "#F29A32", True)
    m.peca((x - 2, y + 5, z - 2), (4, 1, 4), f"{nome}_chapeu").pintar(cor, "metal").linha(0, tom(cor, 0.25))
    m.peca((x - 1, y + 6, z - 1), (2, 1, 2), f"{nome}_bico").pintar(cor, "metal")
    a = m.peca((x - 2, y + 6, z), (4, 3, 0), f"{nome}_alca")
    for lado in ("frente", "tras"):
        a.desenho(lado, 0, 0, [".aa.", "a..a", "a..a"], {"a": tom(cor, 0.15)})


def redoma(m, x, y, z, w=6, h=4, nome="redoma"):
    """Tampa de vidro por cima do bolo: só as quinas e o brilho, para se ver o bolo dentro."""
    q = m.peca((x - w / 2, y, z - w / 2), (w, h, w), nome)
    for lado in FACES:
        a, b = q.medida(lado)
        for i in range(a):
            for j in range(b):
                quina = i in (0, a - 1) or j == 0 or lado == "cima" and j == b - 1
                if lado != "baixo" and (quina or (i, j) in ((1, 2), (2, 1))):
                    q.ponto(lado, i, j, "#F2FCFA" if (i, j) in ((1, 2), (2, 1)) else "#BFDCDC")
    m.peca((x - 0.5, y + h, z - 0.5), (1, 1, 1), f"{nome}_pega", 0.2).pintar("#D8EEEC", "liso")


def bacia(m, x, y, z, w, cor, beira, agua, h=2, nome="bacia"):
    """Bacia de verdade: fundo, quatro paredes e a água lá dentro. {@code x, z}: o canto."""
    m.peca((x, y, z), (w, 1, w), f"{nome}_fundo", -0.02).pintar(cor, "liso").pintar(agua, "liso", "cima")
    for i, (a, b, c, d) in enumerate(((x - 1, z - 1, w + 2, 1), (x - 1, z + w, w + 2, 1), (x - 1, z, 1, w), (x + w, z, 1, w))):
        q = m.peca((a, y + 0.4, b), (c, h, d), f"{nome}_b{i}").pintar(cor, "liso").linha(0, beira)
        q.pintar(beira, "liso", "cima")
    return m.caixas[f"{nome}_fundo"]


def lona(m, cor, cor2=None, y=15, w=17, d=15, alto=5, estampa=None, z=-7.5):
    """De noite: um pano jogado por cima da mercadoria, amarrado com corda, e a plaquinha da lua na frente."""
    def pinta(q):
        q.pintar(cor, "pano")
        if cor2:
            n = 0
            for lado in LADOS:
                a, b = q.medida(lado)
                for i in range(a):
                    if (i + n) % 6 < 3:
                        q.coluna(lado, i, cor2, k=0.0)
                n += a
            a, b = q.medida("cima")
            for i in range(a):
                if i % 6 < 3:
                    q.coluna("cima", i, cor2, k=0.05)
        if estampa:
            estampa(q)
        for lado in LADOS:
            a, b = q.medida(lado)
            for i in range(a):  # a prega do pano
                q.escurecer(lado, i, 0, i, b - 1, (0.0, -0.12, -0.05, 0.08)[i % 4])
        return q
    s = pinta(m.peca((-w / 2, y - 3, z), (w, 4, d), "lona_saia", 0.3))
    for lado in LADOS:
        a, b = s.medida(lado)
        for i in range(a):
            if i % 4 == 3:
                s.ponto(lado, i, b - 1, None)
    a, b = s.medida("baixo")
    cortar(s, "baixo", 0, 0, a - 1, b - 1)
    pinta(m.peca((-w / 2 + 1, y + 1, z + 1), (w - 2, alto - 3, d - 2), "lona_meio"))
    pinta(m.peca((-w / 2 + 3, y + alto - 2, z + 3), (w - 7, 2, d - 6), "lona_topo", 0, (0, 5, 0)))
    c = m.peca((-w / 2 + 1, y + 1, z + 1), (w - 2, 1, d - 2), "corda", 0.25).pintar("#D8B87A", "palha").linha(0, "#B08A4A", passo=2)
    a, b = c.medida("cima")
    cortar(c, "cima", 0, 0, a - 1, b - 1), cortar(c, "baixo", 0, 0, a - 1, b - 1)
    p = m.peca((-2.5, y - 1.6, z - 1), (5, 5, 1), "plaquinha", giro=(0, 0, 4)).pintar("#8E5A30", "madeira")
    p.desenho("frente", 0, 0, [".aaa.", "abb..", "ab...", "abb.b", ".aaa."], {"a": "#5A3A20", "b": "#FFE9A8"})
    return m


# ---------------------------------------------------------------- os ofícios

def bodega(m):
    """O balcão das gavetas de vidro: feijão, milho e arroz à mostra, a balança e os potes de bala."""
    mad = "#7E4C2A"
    q = tabuas(m.peca((-8, 0, -7), (16, 13, 13), "corpo").pintar(mad, "madeira"), mad, 4, ("direita", "esquerda", "tras"))
    q.pintar(tom(mad, -0.10), "madeira", "frente").linha(-1, tom(mad, -0.5), ("frente",)).linha(-2, tom(mad, -0.35), ("frente",))
    graos = (["#7A2E22", "#94402C", "#5E2018"], ["#F2B632", "#E09A22", "#FFD060"], ["#F4EEDC", "#E4DCC4", "#FFFFFF"])
    for i, g in enumerate(graos):
        v = m.peca((3 - 5 * i, 4, -8), (4, 7, 1), f"gaveta{i}").pintar("#2F6A4C", "madeira")
        for x in range(1, 3):
            for y in range(1, 5):
                v.ponto("frente", x, y, v.r.choice(g))
        v.ponto("frente", 1, 1, "#FFFFFF"), v.ponto("frente", 1, 6, LATAO), v.ponto("frente", 2, 6, tom(LATAO, -0.2))
    tampo(m, "#C98E52", borda="#E2B06E")
    if m.fechado:
        return lona(m, "#2F6A4C", "#3E8460")
    balanca(m, 3.6, 15, 0.5)
    vidro(m, -7.6, 15, -4.5, ["#E8483A", "#F2C23A", "#4AA0D8", "#6CC05A", "#F48AB0"], nome="balas")
    vidro(m, -7.6, 15, 0.8, ["#D89A50", "#B87434", "#E8B468"], h=6, tampa="#2F6A4C", nome="biscoitos")
    q = m.peca((-2.5, 15, -5.5), (4, 2, 4), "queijo").pintar("#F2D27A", "pele").linha(0, "#E2B24A")
    q.desenho("cima", 0, 0, ["a..a", "....", "...b", "a.bb"], {"a": "#E2B24A", "b": "#FFF0B8"})
    m.peca((-2.8, 15, 1.5), (4, 1, 5), "caderno", giro=(0, 14, 0)).pintar("#8E2A22", "couro").pintar(BRANCO, "linho", "cima", 0, 0, 2, 4)
    garrafa(m, M, 6, 15, 4.6, "#3E7A4E", "g1"), garrafa(m, M, 3.4, 15, 5, "#B8742E", "g2")


def quitutes(m):
    """O tabuleiro da baiana: toalha de renda até o chão, cocada em pilha, abará na folha e o bolo na redoma."""
    q = m.peca((-7, 0, -6), (14, 13, 12), "corpo").pintar("#C8402E", "pano")
    chita(q, ("#F7C9D4", "#F2B632", "#FFFFFF"), semente=5, cada=14)
    q.linha(-1, "#F2B632")
    r = m.peca((-8, 6, -7.5), (16, 8, 15), "renda", 0.05).pintar(BRANCO, "linho")
    for lado in LADOS:
        w, h = r.medida(lado)
        for x in range(w):
            k = x % 4
            r.ponto(lado, x, h - 1, None if k in (0, 3) else tom(BRANCO, -0.05))
            if k in (1, 2):
                r.ponto(lado, x, h - 3, None if (x // 4) % 2 else "#F2B632")
            if k == 0:
                r.ponto(lado, x, h - 4, None)
            r.ponto(lado, x, h - 5, tom(BRANCO, -0.14))
    r.pintar("#000000", "liso", "baixo")
    cortar(r, "baixo", 0, 0, 15, 14)
    # o tabuleiro
    t = m.peca((-8.5, 14, -6.5), (17, 1, 13), "tabuleiro").pintar("#8E5A30", "madeira")
    b = m.peca((-8.5, 15, -6.5), (17, 1, 13), "beira").pintar("#A86E3C", "madeira")
    for lado in ("cima", "baixo"):
        cortar(b, lado, 1, 1, 15, 11)
    for lado in LADOS:
        b.linha(0, "#C08850", (lado,))
    if m.fechado:
        return lona(m, "#C8402E", y=16, alto=4, w=16, d=12, z=-6, estampa=lambda q: chita(q, ("#F7C9D4", "#F2B632", "#FFFFFF"), lados=FACES[:5], semente=8, cada=14))
    # cocadas brancas e queimadas
    for i, (x, y, z) in enumerate(((4.2, 15, -5), (4.2, 15, -1.6), (1, 15, -5), (4.6, 17, -4.4), (1.2, 15, -1.6), (2.6, 17, -2))):
        cor = BRANCO if i % 2 == 0 else "#B8783A"
        q = m.peca((x, y, z), (3, 2, 3), f"cocada{i}").pintar(cor, "pedra")
        q.ponto("cima", 1, 1, tom(cor, -0.25))
    # abará na folha de bananeira
    for i, (x, y, z, g) in enumerate(((-3.6, 15, -4.8, 12), (-7.2, 15, -4.6, -10), (-5.4, 17, -4.4, 4))):
        q = m.peca((x, y, z), (3, 2, 4), f"abara{i}", giro=(0, g, 0)).pintar("#4E9A46", "pano")
        q.linha(1, "#3A7A38"), q.coluna("cima", 1, "#E8D49A")
    # bolo de fubá com goiabada debaixo da redoma
    m.peca((-7.2, 15, 1), (5, 1, 5), "prato", 0.3).pintar("#EAF2F2", "liso").linha(0, "#4A8EC0")
    q = m.peca((-6.7, 16, 1.5), (4, 2, 4), "bolo").pintar("#F2C24A", "pedra").linha(1, "#B8382E")
    q.pintar("#B86A28", "pedra", "cima")
    redoma(m, -4.7, 16, 3.5, 5, 4)
    # tapiocas dobradas e um coco verde com canudo
    for i in range(3):
        q = m.peca((-1.2 + i * 1.3, 15, 2 + i * 0.6), (1, 3, 4), f"tapioca{i}", giro=(0, 0, 14)).pintar("#FBF7EC", "linho").linha(0, "#E8DCC0")
    q = m.peca((4, 15, 2), (4, 4, 4), "coco").pintar("#5CA84A", "pele")
    q.desenho("cima", 1, 1, ["bb", "bb"], {"b": "#F4F4E8"}), q.linha(-1, "#3E7E38")
    c = m.peca((6, 18, 4), (0, 4, 1), "canudo", giro=(0, 0, -12)).pintar("#E8483A", "liso")
    c.ponto("direita", 0, 1, "#FFFFFF"), c.ponto("esquerda", 0, 1, "#FFFFFF")


def racao(m):
    """Os sacos abertos de milho, quirera e girassol em cima do caixote, com a concha e um pintinho tomando conta."""
    mad = "#B0763E"
    q = tabuas(m.peca((-8, 0, -7), (16, 12, 13), "corpo").pintar(mad, "madeira"), mad, 4)
    for x in (0, 15):
        q.coluna("frente", x, tom(mad, -0.35)), q.coluna("tras", x, tom(mad, -0.35))
    pano_da_frente(m, "#3E6AA0", 2, 9, 14, -7.8, barra="#F2C23A", desenho=[
        "...rr...", "..aar...", ".laaa...", "..aaaa.c", "..aaaacc", "..aaaaa.", "...oo..."],
        paleta={"r": "#E0402E", "a": "#FFF4D8", "l": "#F2A032", "c": "#FFF4D8", "o": "#F2A032"}, dy=0)
    tampo(m, "#C98E52", y=12, borda="#E2B06E")
    if m.fechado:
        return lona(m, "#3E6AA0", "#F4EEE0", 14)
    saco(m, 1.6, 14, -6.4, ["#F2B632", "#E09A22", "#FFD060"], 6, 6, 6, listra="#3E6AA0", nome="milho", cheio=2)
    saco(m, -7.8, 14, -6, ["#E07A2E", "#F29A42", "#C8642A"], 6, 4, 6, listra="#B8382E", nome="quirera", cheio=1)
    saco(m, -7.4, 14, 1, ["#3A342E", "#E8E0D0", "#5A5048"], 5, 6, 5, nome="girassol", cheio=1)
    # a concha enfiada no milho
    q = m.peca((3.4, 21, -5), (3, 2, 3), "concha", giro=(-24, 18, 0), pivo=(5, 21, -3)).pintar(ACO, "metal")
    q.pintar("#F2B632", "pedra", "cima", 0, 0, 2, 2)
    m.peca((4.4, 22, -2), (1, 1, 4), "cabo", giro=(-24, 18, 0), pivo=(5, 21, -3)).pintar("#7A4A28", "madeira")
    # o pintinho na beira do saco baixo
    c = "#F9D24A"
    m.peca((-6.2, 19.6, -4.6), (3, 3, 3), "pinto").pintar(c, "pele").desenho("frente", 0, 0, ["o.o", ".b."], {"o": "#2A1A12", "b": "#F2842E"})
    m.peca((-7, 19.9, -3.8), (1, 2, 2), "asa1").pintar(tom(c, -0.12), "pena"), m.peca((-3.4, 19.9, -3.8), (1, 2, 2), "asa2").pintar(tom(c, -0.12), "pena")
    m.peca((-5.2, 21.2, -5.3), (1, 1, 1), "bico", -0.1).pintar("#F2842E", "liso")
    m.peca((-5.2, 22.5, -3.6), (1, 1, 1), "topete", -0.2).pintar(c, "liso")
    # caneca de medida e um saco fechado encostado no chão
    q = m.peca((-1.4, 14, 2.4), (3, 3, 3), "caneca").pintar("#E8EEF2", "metal").linha(0, "#3E6AA0")
    q.pintar("#F2B632", "pedra", "cima")
    m.peca((-1.6, 14, -4.6), (3, 1, 4), "papel", giro=(0, 9, 0)).pintar(BRANCO, "linho").linha(0, "#D8CDB0")
    q = m.peca((3, 14, 1.4), (4, 4, 5), "pacote").pintar("#C9A36A", "palha")
    q.linha(1, "#8A5A2A"), q.coluna("frente", 2, "#8A5A2A"), q.coluna("cima", 2, "#8A5A2A"), q.coluna("tras", 1, "#8A5A2A")


def ferraria(m):
    """A forja de tijolo com a brasa na boca, a bigorna em cima com a espora em ponto de martelo, e os guizos pendurados."""
    pedra = "#6E6A70"
    q = m.peca((-8, 0, -7), (16, 12, 14), "forja").pintar(pedra, "pedra")
    for lado in LADOS:
        w, h = q.medida(lado)
        for y in range(h):
            for x in range(w):
                if y % 3 == 2 or (x + (y // 3) % 2 * 3) % 6 == 5:
                    q.ponto(lado, x, y, tom(pedra, -0.42))
    # a boca da forja, com a brasa acesa lá dentro
    for y, (a, b) in enumerate(((5, 10), (4, 11), (3, 12), (3, 12), (3, 12), (3, 12), (3, 12))):
        for x in range(a, b + 1):
            q.ponto("frente", x, y + 4, "#1E1210")
    r = random.Random(7)
    brasa = ("#5A2A20", "#3A2420", "#8E3A1E", "#4A4448") if m.fechado else ("#FFE27A", "#FF9A2E", "#F2611E", "#C8341A")
    for x in range(4, 12):
        for y in range(8, 11):
            if r.random() < 0.55 + 0.2 * (y - 8):
                q.ponto("frente", x, y, r.choice(brasa[:3] if y == 9 else brasa[1:]), False)
    b = m.peca((-4, 1, -7.3), (8, 3, 1), "brasa")
    for lado in FACES:
        w, h = b.medida(lado)
        for x in range(w):
            for y in range(h):
                if lado != "frente" or r.random() < 0.72 - 0.25 * (y == 0):
                    b.ponto(lado, x, y, r.choice(brasa), not m.fechado)
    for lado in ("tras", "direita", "esquerda", "cima", "baixo"):
        w, h = b.medida(lado)
        cortar(b, lado, 0, 0, w - 1, h - 1)
    t = m.peca((-9, 12, -8), (18, 2, 16), "tampo").pintar("#8A8690", "pedra")
    t.linha(0, "#A8A4AE"), t.linha(1, "#5A565E")
    if m.fechado:
        return lona(m, "#6A4630", y=14, w=18, d=15, z=-7.5)
    # bigorna
    m.peca((-3.5, 14, -3.5), (6, 1, 5), "big_pe").pintar(FERRO, "metal")
    m.peca((-2.5, 15, -2.5), (4, 2, 3), "big_meio").pintar(tom(FERRO, -0.2), "metal")
    q = m.peca((-4.5, 17, -3.5), (8, 3, 5), "big_mesa").pintar("#5C5C68", "metal").pintar("#7E7E8C", "metal", "cima")
    q.linha(0, "#8E8E9C")
    m.peca((3.5, 17.5, -2.5), (3, 2, 3), "big_bico").pintar("#5C5C68", "metal", k=0.05)
    m.peca((6.5, 18, -1.5), (1, 1, 1), "big_ponta").pintar("#7E7E8C", "metal")
    # a espora em brasa em cima
    e = m.peca((-3, 20.02, -3), (5, 0, 4), "espora")
    e.desenho("cima", 0, 0, [".hhh.", "h...h", "h...h", "a...a"], {"h": "#FFB03A", "a": "#F2611E"}, "ha")
    # martelo deitado
    m.peca((-7.8, 14, -6), (1, 1, 7), "cabo", giro=(0, -16, 0)).pintar("#8E5A30", "madeira")
    m.peca((-9, 14, -7), (4, 2, 2), "marreta", giro=(0, -16, 0), pivo=(-7.3, 14, -2.5)).pintar("#6A6A76", "metal")
    # a trave com guizos e esporas prontas, do lado
    m.peca((6.5, 14, 4.5), (1, 14, 1), "mastro").pintar("#6A4024", "madeira")
    m.peca((-0.5, 27, 4.5), (8, 1, 1), "trave").pintar("#7E4C2A", "madeira")
    for i, (x, cor) in enumerate(((4.6, LATAO), (2.4, "#C9CED6"), (0.2, "#C8743A"))):
        m.peca((x + 0.5, 25.5, 5), (1, 2, 0), f"fio{i}").pintar("#5A3A20", "liso")
        g = m.peca((x, 23, 4), (2, 3, 2), f"guizo{i}").pintar(cor, "metal")
        for lado in LADOS:
            g.ponto(lado, 0, 2, tom(cor, -0.7)), g.ponto(lado, 1, 2, tom(cor, -0.7))
    # balde de água da têmpera
    q = m.peca((-7.5, 14, 2), (5, 4, 5), "balde").pintar("#8E5A30", "madeira").linha(1, FERRO).linha(-1, FERRO)
    q.pintar("#3E86B8", "liso", "cima", 1, 1, 3, 3), q.ponto("cima", 1, 1, "#9AD0EC")


def raizes(m):
    """O armário de gavetinhas de erva, com os maços secando na trave, os frascos e o pilão."""
    mad = "#6E8E4E"
    q = m.peca((-8, 0, -7), (16, 13, 13), "corpo").pintar(mad, "madeira")
    tabuas(q, mad, 5, ("direita", "esquerda", "tras"), True)
    q.pintar("#8E6238", "madeira", "frente")
    folhas = ("#8E4A6E", "#E2B24A", "#4E8A3E", "#C8642A", "#6A9A4A", "#7A5AA0", "#D88AA8", "#3E7A5A")
    for i in range(8):
        x, y = 1 + (i % 4) * 4 - (i % 4) // 3 * 0, 1 + (i // 4) * 6
        q.pintar("#B98350", "madeira", "frente", x - 1, y - 1, x + 2, y + 4)
        for k in range(-1, 3):
            q.ponto("frente", x + k, y + 4, tom("#8E6238", -0.35))
        q.coluna("frente", x + 2, tom("#8E6238", -0.35), y - 1, y + 4)
        for a, b in ((0, 0), (1, 0), (0, 1), (1, 1)):
            q.ponto("frente", x + a - (a and 0), y + b, tom(folhas[i], 0.12 - 0.2 * b + 0.06 * a))
        q.ponto("frente", x, y + 3, LATAO), q.ponto("frente", x + 1, y + 3, tom(LATAO, -0.25))
    tampo(m, "#C98E52", borda="#E2B06E")
    # a trave das ervas: cheia nas pontas, aberta no meio
    for x in (-8, 7):
        m.peca((x, 15, 5), (1, 15, 1), f"mastro{x}").pintar("#7A5230", "madeira")
    m.peca((-9, 29, 5), (18, 1, 1), "trave").pintar("#8E6238", "madeira")
    for i, (x, c, fl, h) in enumerate(((-7, "#5E8E46", "#B98AD8", 7), (-4.4, "#7E9A4E", None, 5), (4.2, "#4E7E3E", "#F2C23A", 8), (1.4, "#8AA04E", "#F48AB0", 5))):
        maco(m, M, x, 29 - h, 4.6, c, fl, i + 3, h=h)
    if m.fechado:
        return lona(m, "#5E7E3E", "#6E904A", d=12)
    # frascos de garrafada, um de cada cor
    for i, (x, z, c) in enumerate(((5.4, -5.6, "#C8402E"), (2.8, -6, "#E0A02E"), (5.2, -2.6, "#4E8AC0"))):
        m.peca((x, 15, z), (2, 3, 2), f"frasco{i}").pintar(c, "metal", k=0.08).linha(1, BRANCO)
        m.peca((x + 0.5, 18, z + 0.5), (1, 1, 1), f"gargalo{i}").pintar(tom(c, 0.25), "liso")
        m.peca((x + 0.5, 19, z + 0.5), (1, 1, 1), f"rolha{i}", 0.15).pintar("#B98A5A", "madeira")
    # pilão com a mão enfiada
    q = m.peca((-2, 15, -3), (4, 4, 4), "pilao").pintar("#8E5A30", "madeira").linha(0, "#B07A44").linha(2, tom("#8E5A30", -0.3))
    q.pintar("#4E7A3E", "pedra", "cima", 1, 1, 2, 2)
    m.peca((-0.6, 17, -1.6), (1, 6, 1), "mao", giro=(14, 0, -18)).pintar("#C08850", "madeira")
    # cesto de folha fresca e raiz de gengibre
    cesto(m, M, -7.6, 15, -5.6, 5, 2, 5, "#C08A4A", "cesto")
    folhagem(m, M, -6.8, 16.6, -4.8, 3, 1, 3, "#4E9A46", ("#FFFFFF", "#F2C23A"), 4, "cheiro")
    q = m.peca((-7.4, 15, 0.6), (4, 2, 2), "gengibre", giro=(0, 24, 0)).pintar("#D8B27A", "pele")
    m.peca((-6.4, 16.2, 0.4), (2, 2, 1), "gengibre2", giro=(0, 24, 20)).pintar("#D8B27A", "pele", k=0.06)


def armarinho(m):
    """Os nichos de carretel na frente, a máquina de costura preta e os rolos de pano em pé."""
    mad = "#2E7E86"
    q = m.peca((-8, 0, -7), (16, 13, 13), "corpo").pintar(mad, "madeira")
    tabuas(q, mad, 4, ("direita", "esquerda", "tras"), True)
    linhas = ("#E8483A", "#F2C23A", "#4AA0D8", "#6CC05A", "#F48AB0", "#8E5AB0", "#F2842E", "#F4EEE0")
    q.pintar("#E8DCC0", "madeira", "frente")
    for i in range(8):
        x, y = (i % 4) * 4, 1 + (i // 4) * 6
        q.pintar("#1E3A3E", "liso", "frente", x + (0 if x else 1), y, x + 2, y + 4)
        c = linhas[(i * 3) % 8]
        a = x + (0 if x else 1)
        larg = x + 2 - a + 1
        for k in range(larg):
            q.ponto("frente", a + k, y + 1, "#C98E52"), q.ponto("frente", a + k, y + 4, "#A86E3C")
            q.ponto("frente", a + k, y + 2, tom(c, 0.12 - 0.12 * k)), q.ponto("frente", a + k, y + 3, tom(c, -0.12 - 0.12 * k))
    tampo(m, "#D8A868", borda="#F0CC90")
    if m.fechado:
        return lona(m, "#2E7E86", estampa=lambda q: bolinhas(q, "#F4EEE0", FACES[:5]))
    # máquina de costura
    preto = "#26262E"
    m.peca((-0.5, 15, -4), (8, 1, 4), "maq_base").pintar("#7E4C2A", "madeira").linha(0, LATAO, passo=3)
    q = m.peca((4.5, 16, -3.5), (3, 5, 3), "maq_coluna").pintar(preto, "metal")
    q.desenho("frente", 0, 1, [".d.", "ddd", ".d."], {"d": LATAO})
    q = m.peca((-0.5, 19, -3.5), (5, 2, 3), "maq_braco").pintar(preto, "metal")
    q.desenho("frente", 0, 0, ["d.d.d", ".d.d."], {"d": LATAO})
    m.peca((-0.5, 18, -3), (2, 1, 2), "maq_cabeca").pintar(preto, "metal"), m.peca((0, 16, -2.5), (1, 2, 1), "maq_agulha", -0.2).pintar(ACO, "metal")
    r = m.peca((7.6, 16.5, -4.5), (1, 5, 5), "maq_roda").pintar(ACO, "metal")
    for lado in ("direita", "esquerda"):
        r.desenho(lado, 0, 0, ["_...._"[:5], ".x.x.", "..x..", ".x.x.", "_..._"], {"x": tom(ACO, -0.5)})
        for x, y in ((0, 0), (4, 0), (0, 4), (4, 4)):
            r.ponto(lado, x, y, None)
    for i in (("cima", 0, 0), ("cima", 0, 4), ("baixo", 0, 0), ("baixo", 0, 4), ("frente", 0, 0), ("frente", 0, 4), ("tras", 0, 0), ("tras", 0, 4)):
        r.ponto(*i, None)
    m.peca((2.5, 21, -2.5), (1, 2, 1), "maq_linha", 0.2).pintar("#E8483A", "pano")
    p = m.peca((-2.5, 16.05, -5.5), (6, 0, 4), "pano_solto").pintar("#F48AB0", "pano", "cima")
    bolinhas(p, "#FFFFFF", ("cima",))
    # rolos de pano em pé, no caixote
    m.peca((-8, 15, -1), (8, 3, 7), "caixote").pintar("#A86E3C", "madeira").linha(0, "#C98E52").linha(2, tom("#A86E3C", -0.3))
    for i, (x, z, h, c, e) in enumerate(((-7.6, -0.4, 10, "#D8432E", lambda q: chita(q, ("#F7C9D4", "#F2B632"), semente=3, cada=12)), (-4, 0, 12, "#F2B632", None),
                                         (-7.2, 2.8, 13, "#3E7AB8", lambda q: xadrez(q, "#F4EEE0")), (-3.6, 2.9, 9, "#F4EEE0", lambda q: listras(q, "#2E8A6A")))):
        rolo_de_pano(m, M, x, 15.5, z, h, c, e, f"rolo{i}")
    vidro(m, 4, 15, 1.6, ["#E8483A", "#F4EEE0", "#4AA0D8", "#F2C23A", "#3A3A44"], 3, 4, 3, "#2E7E86", "botoes")
    # a fita métrica escorrendo pela beira
    f = m.peca((-6.4, 9, -8.25), (2, 6, 0), "fita").pintar("#F2C23A", "liso")
    g = m.peca((-6.4, 15.04, -8.25), (2, 0, 6), "fita_cima").pintar("#F2C23A", "liso")
    for k in range(6):
        for q_, l in ((f, "frente"), (f, "tras")):
            q_.ponto(l, k % 2, k, "#3A2A1A")
        g.ponto("cima", k % 2, k, "#3A2A1A")


def olaria(m):
    """O forno de tijolo na frente, o torno com o barro ainda mole e a louça secando em cima."""
    tij = "#B8603A"
    q = m.peca((-8, 0, -7), (16, 13, 14), "forno").pintar(tij, "pedra")
    for lado in LADOS:
        w, h = q.medida(lado)
        for y in range(h):
            for x in range(w):
                if y % 3 == 0 or (x + (y // 3) % 2 * 2) % 5 == 4:
                    q.ponto(lado, x, y, tom("#E2B892", -0.12))
    # dois nichos com louça dentro
    for x0 in (1, 9):
        for x in range(6):
            for y in range(8):
                if not (y == 0 and x in (0, 5)):
                    q.ponto("frente", x0 + x, 3 + y, tom("#3A1E14", 0.06 if y > 6 else 0))
    for i, (x, c, r) in enumerate(((2, "#D07A46", "#F2DDB0"), (-6, "#8E4A2E", "#E2A070"))):
        p = m.peca((x, 2, -7.6), (4, 4, 1), f"jarro{i}").pintar(c, "pele").linha(1, r, ("frente",), passo=2).linha(2, r, ("frente",), passo=2, fase=1)
        m.peca((x + 1, 6, -7.6), (2, 1, 1), f"jarro_boca{i}").pintar(tom(c, 0.12), "pele")
    tampo(m, "#A8764A", borda="#C8925E")
    if m.fechado:
        return lona(m, "#C98A5E", "#B8704A")
    # torno e o barro subindo
    m.peca((-3, 15, -5.5), (6, 1, 6), "torno").pintar("#8A8690", "pedra").linha(0, "#A8A4AE")
    barro = "#9A5A40"
    m.peca((-2, 16, -4.5), (4, 1, 4), "massa0").pintar(barro, "pele", k=0.02), m.peca((-1.5, 17, -4), (3, 2, 3), "massa1", 0.2).pintar(barro, "pele", k=0.08).linha(1, tom(barro, -0.2))
    q = m.peca((-1.5, 19, -4), (3, 1, 3), "massa2", 0.4).pintar(barro, "pele", k=0.14)
    q.ponto("cima", 1, 1, "#4A2418")
    pote(m, M, 4.2, 15, 2.8, "#C8683E", nome="moringa")
    # pilha de pratos e tigelas
    for i in range(4):
        w = 5 if i % 2 == 0 else 4
        m.peca((-5.4 - w / 2 + 0.2, 15 + i, -4.6 + (5 - w) / 2), (w, 1, w), f"prato{i}", -0.05).pintar(("#D07A46", "#F2DDB0", "#B8502E", "#F2DDB0")[i], "pele")
    q = m.peca((-7.2, 19, -4.4), (4, 2, 4), "tigela").pintar("#C8683E", "pele").linha(0, "#F2DDB0", passo=2)
    q.pintar("#6A2E1A", "pele", "cima", 1, 1, 2, 2)
    pote(m, M, -5.4, 15, 3.6, "#8E4A2E", "#F2DDB0", "pote_p", False)
    # galinho de barro pintado
    g = m.peca((4.6, 15, -5.4), (2, 3, 3), "galinho").pintar("#F4EEE0", "pele")
    g.desenho("esquerda", 0, 0, ["...", ".b.", "..."], {"b": "#3E7AB8"}), g.desenho("direita", 0, 0, ["...", ".b.", "..."], {"b": "#3E7AB8"})
    m.peca((4.6, 17.5, -6), (2, 2, 2), "galinho_c", -0.15).pintar("#F4EEE0", "pele").ponto("direita", 0, 0, "#2A1A12")
    m.peca((5.1, 19.2, -5.8), (1, 1, 2), "galinho_cr", -0.1).pintar("#E0402E", "pele"), m.peca((5.1, 17.6, -6.8), (1, 1, 1), "galinho_b", -0.15).pintar("#F2A032", "liso")
    m.peca((5.1, 17, -2.8), (1, 3, 1), "galinho_r", 0.1).pintar("#3E7AB8", "pena")


def barbearia(m):
    """Azulejo azul na frente, o poste listrado, o espelho e os vidros de brilhantina."""
    q = m.peca((-8, 0, -7), (16, 13, 13), "corpo").pintar("#F2F0E8", "liso")
    az, cl = "#2E5EA8", "#7AA8DC"
    ladrilho = ["b..b", ".cc.", ".cc.", "b..b"]
    for lado in LADOS:
        w, h = q.medida(lado)
        for y in range(h):
            for x in range(w):
                p = ladrilho[y % 4][x % 4]
                junta = (x // 4 + y // 4) % 2
                if y < 12 and p == "b":
                    q.ponto(lado, x, y, az)
                elif y < 12 and p == "c":
                    q.ponto(lado, x, y, cl if junta else "#F2C23A")
                q.escurecer(lado, x, y, x, y, -0.05 * (y / h))
        q.linha(12, tom(az, -0.3), (lado,))
    tampo(m, "#EDE6D8", borda="#C8402E")
    # poste da barbearia, do chão até em cima
    p = m.peca((-9.6, 3, -8.6), (3, 20, 3), "poste").pintar("#F4F2EC", "liso")
    n = 0
    for lado in LADOS:
        w, h = p.medida(lado)
        for x in range(w):
            for y in range(h):
                k = (x + n + y) % 6
                if k in (0, 1):
                    p.ponto(lado, x, y, "#D8382E")
                elif k in (3, 4):
                    p.ponto(lado, x, y, "#2E5EA8")
        n += w
    for i, y in enumerate((1, 23)):
        m.peca((-9.6, y, -8.6), (3, 2, 3), f"poste_c{i}", 0.4).pintar(LATAO, "metal")
    m.peca((-9.1, 25, -8.1), (2, 1, 2), "poste_b").pintar(LATAO, "metal", k=0.15)
    if m.fechado:
        return lona(m, "#F4F0E4", "#D8432E", alto=4)
    # espelho de moldura, virado para o freguês
    e = m.peca((3, 15, 2.4), (5, 11, 1), "espelho", giro=(-6, 14, 0), pivo=(5.5, 15, 3)).pintar("#8E5A30", "madeira")
    for x in range(1, 4):
        for y in range(1, 10):
            e.ponto("frente", x, y, tom("#A8D0DC", 0.45 if (x + y) in (4, 5, 11) else 0.05 - y * 0.02))
    e.ponto("frente", 0, 0, LATAO), e.ponto("frente", 4, 0, LATAO)
    # vidros de brilhantina e perfume
    for i, (x, z, c, h) in enumerate(((5.6, -6.2, "#3EA08A", 3), (3.2, -6, "#D88A2E", 4), (5.4, -3.4, "#8E5AB0", 2))):
        m.peca((x, 15, z), (2, h, 2), f"vidro{i}").pintar(c, "metal", k=0.1).linha(min(1, h - 1), BRANCO)
        m.peca((x + 0.5, 15 + h, z + 0.5), (1, 1, 1), f"tampinha{i}", 0.2).pintar(LATAO, "metal")
    # cuia de espuma com o pincel
    q = m.peca((-1.6, 15, -5.4), (4, 2, 4), "cuia").pintar("#4A6EA8", "metal").linha(0, "#F4F2EC")
    q.pintar("#FFFFFF", "pano", "cima"), m.peca((-0.8, 16.6, -4.6), (2, 1, 2), "espuma", 0.2).pintar("#FFFFFF", "pano")
    m.peca((1.2, 17, -4), (1, 4, 1), "pincel", giro=(0, 0, -26)).pintar("#5A3A20", "madeira").linha(-1, "#E8D8B0")
    # toalhas dobradas e o pente
    for i, c in enumerate(("#F4F0E4", "#D8432E", "#F4F0E4", "#4A8EC0")):
        m.peca((-6.6, 15 + i, 0.4), (5, 1, 4), f"toalha{i}", -0.05).pintar(c, "linho")
    k = m.peca((-5.4, 15.04, -4.8), (2, 0, 4), "pente", giro=(0, 20, 0)).pintar("#2A2226", "liso", "cima")
    for y in range(1, 4, 2):
        k.ponto("cima", 1, y, None)


def _folheto(m, x, y, z, cor, desenho, nome, giro=None):
    """Folheto pendurado no cordão pelo meio, com a gravura da capa."""
    q = m.peca((x, y, z), (4, 6, 0), nome, giro=giro, pivo=(x + 2, y + 6, z)).pintar(cor, "linho", "frente")
    q.desenho("frente", 0, 1, desenho, {"x": "#3A2420"})
    for i in range(4):
        q.ponto("frente", i, 5, tom(cor, -0.18))
    q.ponto("frente", 1, 0, "#8E5A30"), q.ponto("frente", 2, 0, "#C08850")
    return q


GRAVURAS = {"galo": [".x..", "xx.x", ".xxx", ".xx."], "sol": ["x..x", ".xx.", ".xx.", "x..x"], "cacto": [".x..", ".x.x", "xxxx", ".x.."],
            "lua": [".xx.", "x...", "x...", ".xx."], "peixe": ["....", "xx.x", "xxxx", "xx.x"], "flor": [".x..", "x.x.", ".x..", ".xx."]}


def cordel(m):
    """O varal de folhetos na frente do balcão, as pilhas prontas, a viola encostada e a matriz de madeira."""
    mad = "#9A6238"
    q = tabuas(m.peca((-7, 0, -5), (14, 13, 11), "corpo").pintar(mad, "madeira"), mad, 4)
    tampo(m, "#C98E52", borda="#E2B06E")
    for x in (-8.4, 7.4):
        m.peca((x, 0, -8), (1, 13, 1), f"mourao{x}").pintar("#6A4024", "madeira")
    for i, y in enumerate((11.2, 5.6)):
        c = m.peca((-8, y, -7.6), (16, 1, 0), f"cordao{i}")
        for lado in ("frente", "tras"):
            for x in range(16):
                c.ponto(lado, x, 0, tom("#E8D8B0", -0.1 * (x % 2)))
    cores = ("#F2A0A0", "#F2DC7A", "#9ACCEC", "#B4DC9A", "#F2B87A", "#E8D8B0")
    for i, g in enumerate(() if m.fechado else GRAVURAS.values()):
        linha, k = divmod(i, 3)
        _folheto(m, 3 - 5 * k + linha * 0.4, (5.9, 0.3)[linha], -7.8, cores[(i * 5) % 6], g, f"folheto{i}", (0, 0, (3, -4, 2)[(i + linha) % 3]))
    if m.fechado:
        return lona(m, "#E8B83A", estampa=lambda q: bolinhas(q, "#8E3A22", FACES[:5]))
    # pilhas prontas para a venda
    for i, (x, z, n, c) in enumerate(((4, -5.6, 4, "#F2D24A"), (0.6, -5.8, 2, "#8AC0E8"), (3.8, -0.6, 3, "#F48A8A"))):
        for k in range(n):
            q = m.peca((x, 15 + k, z), (3, 1, 4), f"pilha{i}_{k}", -0.04, (0, (k * 7 + i * 5) % 11 - 5, 0)).pintar(tom(BRANCO, -0.08), "linho")
            q.pintar(c if k == n - 1 else tom(BRANCO, -0.1), "linho", "cima")
            if k == n - 1:
                q.desenho("cima", 0, 1, [("x.x", ".x."), (".x.", "x.x"), ("xx.", ".xx")][i], {"x": "#3A2420"})
    # a matriz de xilogravura com o rolo de tinta
    q = m.peca((-5.6, 15, -5.6), (5, 1, 5), "matriz", giro=(0, 8, 0)).pintar("#B0763E", "madeira")
    q.desenho("cima", 0, 0, ["..x.x", ".xxxx", "xxxx.", ".xxx.", ".x.x."], {"x": "#1E1614"})
    q = m.peca((-6.6, 15, 0.6), (4, 2, 2), "rolo", giro=(0, -18, 0)).pintar("#2A2226", "metal")
    m.peca((-3, 15.4, 1), (3, 1, 1), "rolo_cabo", giro=(0, -18, 0), pivo=(-4.6, 15, 1.6)).pintar("#C8402E", "madeira")
    m.peca((-0.4, 15, 1.6), (2, 2, 2), "tinteiro").pintar("#26262E", "metal")
    p = m.peca((-0.2, 17, 2.6), (2, 6, 0), "pena", giro=(0, 0, -16)).pintar("#F4F0E4", "pena")
    for lado in ("frente", "tras"):
        p.ponto(lado, 0, 5, None), p.ponto(lado, 0, 0, None)
    # a viola encostada de lado
    v = "#C0702E"
    g = dict(giro=(-8, 0, 12), pivo=(-9, 0, -2))
    c = m.peca((-10.6, 0.4, -4), (2, 6, 7), "viola", **g).pintar(v, "madeira")
    c.pintar(tom(v, -0.4), "madeira", ("frente", "tras", "cima", "baixo")).desenho("direita", 2, 1, [".k.", "kak", ".k."], {"k": "#E8C98A", "a": "#2A1610"})
    m.peca((-10.6, 6.4, -3), (2, 4, 5), "viola2", **g).pintar(tom(v, -0.4), "madeira").pintar(v, "madeira", ("direita", "esquerda"))
    m.peca((-10.1, 10, -1), (1, 9, 1), "viola_b", **g).pintar("#4A2A1A", "madeira"), m.peca((-10.1, 19, -1.5), (1, 3, 2), "viola_m", **g).pintar("#7A4A28", "madeira")


def garimpo(m):
    """O caixote reforçado do garimpo: bateia com ouro, gemas em monte, a balancinha e o lampião aceso."""
    mad = "#6A4A34"
    q = tabuas(m.peca((-8, 0, -7), (16, 13, 14), "corpo").pintar(mad, "madeira"), mad, 4)
    for lado in LADOS:
        w, h = q.medida(lado)
        for x in (0, w - 1):
            q.coluna(lado, x, FERRO, k=0.05)
        for x in (0, w - 1):
            for y in (1, 6, 11):
                q.ponto(lado, x, y, "#8A8A96")
        for y in range(h):  # a escora em diagonal
            x = 2 + round(y * (w - 5) / (h - 1))
            if lado in ("direita", "esquerda"):
                q.ponto(lado, x, y, tom("#8E6A48", 0.05)), q.ponto(lado, x + 1, y, tom("#8E6A48", -0.15))
    pano_da_frente(m, "#3A5A4E", 3, 8, 10, -7.8, desenho=["..ccc..", ".cwccc.", "cwccddd", ".cccdd.", "..cdd..", "...d..."], paleta={"c": "#5AE0D8", "w": "#E8FFFC", "d": "#2E9AA8"}, dy=-1)
    tampo(m, "#8E6A48", borda="#AE8A62")
    if m.fechado:
        return lona(m, "#4E5E48", "#5A6C52")
    # bateia
    for i, (r, y) in enumerate(((3, 15), (4, 16), (5, 17))):
        q = m.peca((-2.4 - r / 2 * 1.4, y, -3.4 - r / 2 * 1.4), (round(r * 1.4), 1, round(r * 1.4)), f"bateia{i}").pintar("#7A7A86", "metal", k=0.04 * i)
    w = q.tam[0]
    q.pintar("#3E86B8", "liso", "cima", 1, 1, w - 2, w - 2)
    for i, (x, y) in enumerate(((2, 2), (3, 4), (4, 3), (2, 4), (5, 5), (1, 3))):
        if x < w - 1 and y < w - 1:
            q.ponto("cima", x, y, "#FFD84A" if i % 2 else "#F2B632")
    # gemas em monte
    for i, (x, y, z, c, g, t) in enumerate(((4.6, 15, -6, "#B06AE0", (0, 20, 0), (2, 3, 2)), (6.2, 15, -4.4, "#5AE0D8", (0, 45, 0), (2, 2, 2)), (3.4, 15, -4, "#4AD07A", (0, 10, 0), (2, 2, 2)),
                                            (5.2, 17.4, -4.8, "#F2606A", (24, 35, 0), (1, 2, 1)), (3.2, 15, -6.6, "#F2B632", (0, 40, 0), (1, 1, 1)))):
        q = m.peca((x, y, z), t, f"gema{i}", giro=g).pintar(c, "metal", k=0.1)
        q.ponto("frente", 0, 0, tom(c, 0.75)), q.ponto("cima", 0, 0, tom(c, 0.6))
    balanca(m, 3.2, 15, 2.6, base="#3A3A44")
    lampiao(m, -6, 15, 3.4)
    # picareta encostada
    g = dict(giro=(0, 0, 6), pivo=(-10.4, 0, -4))
    m.peca((-10.9, 0, -5), (1, 14, 1), "cabo", **g).pintar("#9A6A3E", "madeira")
    p = m.peca((-10.9, 13.4, -8.5), (1, 2, 8), "picareta", 0.05, **g).pintar(ACO, "metal")
    for lado in ("direita", "esquerda"):
        p.ponto(lado, 0, 0, None), p.ponto(lado, 7, 0, None)
    # corda enrolada
    for i in range(2):
        m.peca((-7.4 + i * 0.5, 15 + i, -7 + i * 0.5), (4 - i, 1, 4 - i), f"corda{i}", 0.1).pintar("#D8B87A", "palha").pintar("#5A3A20", "liso", "cima", 1, 1, 2 - i, 2 - i)


def botequim(m):
    """O coador de pano pingando no bule azul, o bolo na redoma e a xícara desenhada na lousa."""
    q = m.peca((-8, 0, -7), (16, 13, 13), "corpo").pintar("#A8342C", "madeira")
    tabuas(q, "#A8342C", 4, ("direita", "esquerda", "tras"), True)
    q.linha(-1, tom("#A8342C", -0.45)), q.linha(-2, tom("#A8342C", -0.3))
    l = m.peca((-6, 2, -7.9), (12, 10, 1), "lousa").pintar("#8E5A30", "madeira")
    for x in range(1, 11):
        for y in range(1, 9):
            l.ponto("frente", x, y, tom("#2E3A36", 0.05 * ((x * 5 + y * 3) % 3 - 1)))
    l.desenho("frente", 2, 1, ["..g..g..", "...g..g.", "wwwwww..", "wccccwww", "wccccw.w", "wwwwwww.", ".wwww..."], {"w": "#F4F0E4", "g": "#A8B4AE", "c": "#B8743A"})
    t = tampo(m, "#EAD8B4", borda="#F4F0E4")
    for lado in LADOS:
        w, _ = t.medida(lado)
        for x in range(w):
            t.ponto(lado, x, x % 2, "#C8342C")
    if m.fechado:
        return lona(m, "#F4F0E4", estampa=lambda q: xadrez(q, "#C8342C", FACES[:5]), alto=4)
    # o suporte do coador, o pano e o bule
    for x in (1.6, 6.4):
        m.peca((x, 15, -3), (1, 11, 1), f"haste{x}").pintar("#7E4C2A", "madeira")
    m.peca((1.6, 26, -3.5), (6, 1, 2), "travessa").pintar("#8E5A30", "madeira")
    q = m.peca((3, 23, -4), (3, 3, 3), "coador", 0.25).pintar("#D8B88A", "linho").linha(0, "#F4E8D0").pintar("#3A1E12", "liso", "cima", 0, 0, 2, 2)
    m.peca((3.5, 21.2, -3.5), (2, 2, 2), "coador2").pintar("#8E5A34", "linho"), m.peca((4, 20, -3), (1, 1, 1), "gota", -0.3).pintar("#3A1E12", "liso")
    az = "#2E62B0"
    b = m.peca((2.5, 15, -4.5), (4, 4, 4), "bule").pintar(az, "metal")
    for lado in LADOS:
        b.ponto(lado, 1, 2, "#F4F2EC"), b.ponto(lado, 3, 1, "#F4F2EC"), b.ponto(lado, 2, 3, "#F4F2EC")
    b.linha(0, "#F4F2EC"), b.pintar("#3A1E12", "liso", "cima", 1, 1, 2, 2)
    m.peca((1.5, 17, -3), (1, 2, 1), "bico", giro=(0, 0, 20)).pintar(az, "metal"), m.peca((6.5, 16, -3), (1, 2, 1), "asa").pintar(az, "metal")
    # xícaras na bandeja
    m.peca((-2.6, 15, -6.4), (4, 1, 6), "bandeja", -0.2).pintar(ACO, "metal")
    for i, z in enumerate((-6, -3)):
        q = m.peca((-1.8, 15.8, z), (2, 2, 2), f"xicara{i}").pintar("#F4F2EC", "liso").linha(1, az)
        q.pintar("#4A2414", "liso", "cima"), m.peca((-2.6, 16.3, z + 0.5), (1, 1, 1), f"xicara_a{i}", -0.15).pintar("#F4F2EC", "liso")
    # bolo na redoma
    m.peca((-7.6, 15, -5.6), (5, 1, 5), "prato", 0.2).pintar("#F4F2EC", "liso").linha(0, az)
    m.peca((-7.1, 16, -5.1), (4, 2, 4), "bolo").pintar("#8E5230", "pedra").linha(0, "#F4E8D0").pintar("#F4E8D0", "pano", "cima")
    redoma(m, -5.1, 16, -3.1, 5, 4)
    # a lata de café e o açucareiro
    q = m.peca((-7, 15, 1.4), (4, 5, 4), "lata").pintar("#D8A02E", "metal").linha(0, "#8E2A22").linha(-1, "#8E2A22")
    q.desenho("frente", 1, 1, ["cc", "cc", ".c"], {"c": "#4A2414"})
    vidro(m, -2, 15, 2, ["#FFFFFF", "#F0F0EC"], 3, 3, 3, "#C8342C", "acucar")


def benzedeira(m):
    """A mesinha de toalha branca: a bacia de água, a vela acesa e o galho de arruda na jarra."""
    for i, (x, z) in enumerate(((-6, -6), (4, -6), (-6, 4), (4, 4))):
        m.peca((x, 0, z), (2, 12, 2), f"pe{i}").pintar("#8E5A30", "madeira")
    m.peca((-6, 3, -5.5), (12, 1, 11), "travessa").pintar("#7A4A28", "madeira")
    cesto(m, M, -4.6, 4, -3.6, 5, 3, 5, "#C08A4A", "cesto")
    folhagem(m, M, -3.8, 6.4, -2.8, 3, 1, 3, "#5EA04E", ("#FFFFFF", "#F2C23A", "#F48AB0"), 9, "colhida")
    q = m.peca((-7, 7, -7), (14, 7, 14), "toalha", 0.1).pintar(BRANCO, "linho")
    for lado in LADOS:
        w, h = q.medida(lado)
        for x in range(w):
            k = x % 4
            q.ponto(lado, x, h - 1, None if k in (0, 3) else "#D8E4F0")
            if k == 3 and x < w - 1:
                q.ponto(lado, x, h - 3, None)
            q.ponto(lado, x, h - 4, "#6AA0D0" if x % 2 else BRANCO)
        q.desenho(lado, w // 2 - 2, 0, ["..f..", ".fyf.", "..f.."], {"f": "#6AA0D0", "y": "#F2C23A"})
    cortar(q, "baixo", 0, 0, 13, 13)
    if m.fechado:
        return lona(m, "#DCE8F2", "#F4F0E4", y=14, w=15, d=15, alto=4)
    b = bacia(m, -5.6, 14, -5.4, 5, "#F4F2EC", "#2E62B0", "#8AC8E8")
    b.ponto("cima", 1, 1, "#E8483A"), b.ponto("cima", 2, 1, "#F2A0A0"), b.ponto("cima", 3, 3, "#F4F2EC"), b.ponto("cima", 1, 3, "#F2C23A")
    m.peca((3.4, 14, -5.4), (3, 1, 3), "pires").pintar("#C8683E", "pele")
    m.peca((4.4, 15, -4.4), (1, 4, 1), "vela", 0.15).pintar("#FBF4E0", "liso")
    c = m.peca((4.4, 19.2, -4.4), (1, 2, 1), "chama", -0.1)
    for lado in FACES:
        w, h = c.medida(lado)
        for y in range(h):
            c.ponto(lado, 0, y, "#FFE48A" if y else "#FFB03A", True)
    q = m.peca((2.6, 14, 1.4), (4, 5, 4), "jarra").pintar("#4A8EC0", "metal").linha(1, "#F4F2EC").linha(3, "#F4F2EC", passo=2)
    folhagem(m, M, 2.8, 19, 1.6, 4, 3, 4, "#6E9E5A", ("#F2D24A",), 12, "arruda")
    # o rosário de sementes e o pano dobrado
    r = m.peca((-1, 14.15, -5.4), (4, 0, 5), "contas")
    r.desenho("cima", 0, 0, [".cb.", "c..c", "b..b", ".cc.", "..d."], {"c": "#8E3A22", "b": "#C86A3A", "d": LATAO})
    m.peca((-5.4, 14, 2.4), (5, 1, 4), "pano").pintar("#F4F0E4", "linho").linha(0, "#6AA0D0"), m.peca((-5.4, 15, 2.4), (5, 1, 4), "pano2", -0.08).pintar("#DCE8F2", "linho")


def mascate(m):
    """A mala aberta no cavalete: espelho, fitas, lamparina e miudeza de todo canto."""
    mad = "#7A4028"
    for i, (x, g) in enumerate(((-6, 18), (5, 18), (-6, -18), (5, -18))):
        m.peca((x, -0.4, -0.5), (1, 13, 1), f"pe{i}", giro=(g, 0, 0), pivo=(0, 6, 0)).pintar("#9A6A3E", "madeira")
    m.peca((-6, 2.4, -3), (12, 1, 1), "trava1").pintar("#7E5230", "madeira"), m.peca((-6, 2.4, 2), (12, 1, 1), "trava2").pintar("#7E5230", "madeira")
    q = m.peca((-8, 11, -6), (16, 5, 11), "mala").pintar(mad, "couro")
    for lado in LADOS:
        w, h = q.medida(lado)
        q.linha(0, tom(mad, 0.25), (lado,)), q.linha(4, tom(mad, -0.35), (lado,))
        for x in (0, w - 1):
            q.coluna(lado, x, LATAO if x in (0, w - 1) else mad)
    q.desenho("frente", 6, 1, ["llll", "l..l", "llll"], {"l": LATAO})
    for x in (3, 12):
        q.coluna("frente", x, "#C08850")
    q.pintar("#8E2E4E", "pano", "cima")
    if m.fechado:
        t = m.peca((-8, 16, -6), (16, 3, 11), "tampa").pintar(mad, "couro").linha(0, tom(mad, 0.25)).linha(-1, tom(mad, -0.4))
        for lado in LADOS:
            w, _ = t.medida(lado)
            t.coluna(lado, 0, LATAO), t.coluna(lado, w - 1, LATAO)
        for x in (3, 12):
            t.coluna("frente", x, "#C08850"), t.coluna("cima", x, "#C08850"), t.coluna("tras", 15 - x, "#C08850")
        m.peca((-1.5, 19, -1), (3, 1, 1), "alca").pintar("#C08850", "couro")
        p = m.peca((-2.5, 12.4, -7), (5, 5, 1), "plaquinha", giro=(0, 0, 4)).pintar("#8E5A30", "madeira")
        return p.desenho("frente", 0, 0, [".aaa.", "abb..", "ab...", "abb.b", ".aaa."], {"a": "#5A3A20", "b": "#FFE9A8"})
    # a tampa levantada, forrada, com o que se pendura
    t = m.peca((-8, 15.5, 5), (16, 10, 2), "tampa", giro=(-14, 0, 0), pivo=(0, 15.5, 5)).pintar(mad, "couro").pintar("#A83A5E", "pano", "frente", 1, 1, 14, 8)
    for x in (0, 15):
        t.coluna("frente", x, LATAO)
    t.linha(0, tom(mad, 0.25), ("frente",))
    g = dict(giro=(-14, 0, 0), pivo=(0, 15.5, 5))
    e = m.peca((2, 17, 4.2), (4, 6, 1), "espelho", **g).pintar(LATAO, "metal")
    for x in range(1, 3):
        for y in range(1, 5):
            e.ponto("frente", x, y, tom("#A8D0DC", 0.4 if x + y in (3, 5) else 0))
    for i, c in enumerate(("#F2C23A", "#4AA0D8", "#6CC05A", "#F4F0E4")):
        f = m.peca((-7 + i * 2, 16 + i % 2, 4.6), (1, 8 - i % 2, 0), f"fita{i}", **g).pintar(c, "pano")
        for lado in ("frente", "tras"):
            f.ponto(lado, 0, 0, LATAO)
    # dentro da mala
    vidro(m, 4, 16, -5, ["#C8402E", "#E07A2E"], 3, 4, 3, LATAO, "tempero"), vidro(m, 4.2, 16, -1.4, ["#F2C23A", "#E0A02E"], 3, 3, 3, LATAO, "curcuma")
    rolo_de_pano(m, M, -7.2, 15.5, 1, 8, "#2E8A8A", lambda q: bolinhas(q, "#F4EEE0"), "rolo")
    m.peca((-1.8, 16, -5), (4, 2, 3), "caixinha", giro=(0, 12, 0)).pintar("#3E5A9A", "madeira").linha(0, LATAO, passo=2)
    m.peca((-2.6, 16, -1.2), (3, 1, 3), "bussola").pintar(LATAO, "metal").desenho("cima", 0, 0, ["www", "wrw", "www"], {"w": "#F4F0E4", "r": "#D8382E"})
    q = m.peca((1.2, 16, -0.6), (2, 4, 2), "sineta").pintar(LATAO, "metal").linha(0, "#7A4028")
    lampiao(m, -5.4, 16, -3, "lamparina")


def regatao(m):
    """A proa da canoa virada em balcão, com os cestos de peixe e fruta e o remo encostado."""
    c = "#2E7E9A"
    def faixas(q, y, lados=LADOS):
        for k, cor in ((y, "#F2C23A"), (y + 1, "#F4EEE0"), (y + 2, "#D8432E")):
            q.linha(k, cor, lados)
        return q
    # o casco e a proa em quina, com o olho pintado que enxerga o rio
    faixas(tabuas(m.peca((-6, 0, -3), (12, 11, 10), "casco").pintar(c, "madeira"), c, 4), 1)
    p = faixas(tabuas(m.peca((-4.25, 0, -7.25), (8, 11, 8), "proa", 0.24, (0, 45, 0), (0, 0, -3)).pintar(c, "madeira"), c, 4), 1)
    for lado, x in (("frente", 2), ("direita", 3)):
        p.desenho(lado, x, 5, [".kk.", "kwwk", "kwbk", ".kk."][:4], {"k": "#1E1614", "w": "#F4F2EC", "b": "#1E1614"})
    faixas(m.peca((-1, 0, -10), (2, 14, 3), "roda_de_proa").pintar(tom(c, -0.2), "madeira"), 4)
    m.peca((-1.5, 14, -10.4), (3, 2, 3), "castelo").pintar("#F2C23A", "madeira").linha(1, "#D8432E")
    q = m.peca((-7, 11, -5), (14, 2, 12), "tabua").pintar("#B07A44", "madeira").linha(0, "#C98E52")
    for k in range(3, 12, 4):
        for x in range(14):
            q.ponto("cima", x, k, tom("#B07A44", -0.3))
    g = dict(giro=(0, 0, 7), pivo=(-9.6, 0, 3))
    m.peca((-9.8, 7, 2.5), (1, 17, 1), "remo", **g).pintar("#C98E52", "madeira")
    m.peca((-10.8, 0.2, 2.5), (3, 7, 1), "pa", **g).pintar("#C98E52", "madeira").linha(2, "#D8432E").linha(3, "#F4EEE0")
    if m.fechado:
        return lona(m, "#3E6E8E", "#F4EEE0", y=13, w=15, d=12, z=-5.2, alto=4)
    # cesto de peixe no gelo de folha
    cesto(m, M, 0.4, 13, -4.6, 6, 3, 6, "#C08A4A", "peixes")
    for i, (x, z, g, cor) in enumerate(((1, -4, 14, "#8AB0C8"), (2.2, -2.4, -10, "#D87A5E"), (1.4, -1, 6, "#9AC0B0"))):
        q = m.peca((x, 15.6, z), (4, 1, 2), f"peixe{i}", giro=(0, g, 6)).pintar(cor, "metal")
        q.ponto("cima", 0, 0, "#1E1614"), q.linha(0, tom(cor, 0.35), ("frente",))
        r = m.peca((x + 4, 15.6, z), (1, 1, 2), f"rabo{i}", giro=(0, g, 6), pivo=(x + 2, 16.1, z + 1)).pintar(tom(cor, -0.2), "metal")
    # frutas do mato
    cesto(m, M, -6.6, 13, -4.4, 6, 2, 5, "#A8763E", "frutas", "#C8402E")
    for i, (x, y, z, cor, t) in enumerate(((-6, 14.6, -4.4, "#B8763E", (3, 2, 2)), (-3.4, 14.6, -4, "#E8A02E", (2, 2, 2)), (-5.4, 14.6, -2.2, "#4A2A5E", (2, 1, 2)), (-3.2, 14.6, -1.8, "#D8432E", (2, 2, 2)), (-4.6, 16.2, -3.4, "#F2C23A", (2, 1, 2)))):
        m.peca((x, y, z), t, f"fruta{i}", 0.05, (0, i * 17 % 30, 0)).pintar(cor, "pele").ponto("cima", 0, 0, tom(cor, 0.4))
    # açaí na cuia
    q = m.peca((-5.6, 13, 2), (4, 2, 4), "cuia").pintar("#5A3420", "pele").linha(0, "#D8B87A", passo=2)
    monte(q.pintar("#3A1E4E", "pedra", "cima", 1, 1, 2, 2), ["#3A1E4E", "#5A2E72"], lados=())
    q.ponto("cima", 1, 1, "#5A2E72"), q.ponto("cima", 2, 2, "#2A1438")
    # rede de pesca dobrada na beira e o remo
    r = m.peca((1.6, 13, 2), (5, 2, 4), "rede").pintar("#D8CDB0", "linho")
    for lado in FACES:
        w, h = r.medida(lado)
        for x in range(w):
            for y in range(h):
                if (x + y) % 3 == 0:
                    r.ponto(lado, x, y, "#8E7E5E")
    for i, x in enumerate((1.4, 4.6)):
        m.peca((x, 14.6, 1.6), (1, 1, 1), f"boia{i}", 0.25).pintar("#D8432E", "liso")


OFICIOS = {f.__name__: f for f in (bodega, quitutes, racao, ferraria, raizes, armarinho, olaria, barbearia, cordel, garimpo, botequim, benzedeira, mascate, regatao)}


def fazer(nome, fechada=False):
    m = Movel(nome, fechado=fechada)
    OFICIOS[nome](m)
    return m


if __name__ == "__main__":
    args = sys.argv[1:]
    if args[:1] == ["--ver"]:
        from PIL import Image
        pasta = Path(args[1])
        pasta.mkdir(parents=True, exist_ok=True)
        f, y = Image.new("RGB", (1240, 420 * len(args[2:] or OFICIOS)), (60, 40, 28)), 0
        for n in args[2:] or OFICIOS:
            a = ver_bloco(fazer(n), pasta / f"{n}.png")
            b = ver_bloco(fazer(n, True), pasta / f"{n}_fechada.png", vistas=((32, -22),))
            f.paste(a, (0, y)), f.paste(b, (1000, y))
            y += max(a.height, b.height) + 6
        f = f.crop((0, 0, 1240, y))
        f.save(pasta / "_folha.png")
        print(pasta / "_folha.png", f.size)
    else:
        for n in OFICIOS:
            fazer(n).salvar_bloco("banca"), fazer(n, True).salvar_bloco("banca", "_fechada")
        print(len(OFICIOS), "balcões, abertos e fechados")
