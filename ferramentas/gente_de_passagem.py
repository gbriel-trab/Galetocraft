"""O que a gente de passagem leva: a carga do mascate, a canoa do regatão e as barracas da feira no sino.

São objetos do mesmo ateliê das pessoas (gente.py), desenhados junto de quem os traz: não existem como bloco, então nada
fica para trás quando a pessoa segue viagem. O jogo os lê em client/vila/Peca. Medidas em pixels (16 = um bloco), com o chão
em 0 e a frente em -z, como em gente.py.

Uso: python ferramentas/gente_de_passagem.py [--ver pasta] [nome ...]
"""
import json
import math
import random
import sys
from pathlib import Path

from gente import Boneco, FACES, LADOS, RECURSOS, mistura, tom
from gente_do_povo import COURO, JUTA, MADEIRA, PALHA, bolinhas, chita, listras, xadrez

COBRE, FERRO, ALUMINIO, LATAO = "#C46A36", "#46434C", "#B4BEC6", "#D9A63C"
AZUL, BRANCO, VERMELHO, VERDE, CREME, ANIL, ROSA, AMARELO = "#2C62B0", "#F1ECDF", "#C23A2C", "#2F8A54", "#F0E2BE", "#24407E", "#E0608A", "#F0BC3E"
CORDA, BARRO, TABUA = "#CDB583", "#B5623A", "#B98450"
FLORES = (VERMELHO, ROSA, AMARELO, BRANCO)


# ---------------------------------------------------------------- panelas e companhia

def disco(b, osso, x, y, z, d, grosso, cor, dentro=None, deitado=False, material="metal"):
    """Um disco de diâmetro par, feito de caixas que não se cobrem. (x, y, z): o centro.

    De pé, a face redonda olha para os lados (x); deitado, para cima. {@code dentro}: a cor do fundo, com a beira mais clara
    e um risco de luz.
    """
    r = d / 2
    altura = [2 * round(math.sqrt(max(0.0, r * r - (i + 0.5 - r) ** 2)) + 0.12) for i in range(d)]
    i = 0
    while i < d:
        n = i
        while n < d and altura[n] == altura[i]:
            n += 1
        larg, comp, a = n - i, altura[i], i - r
        if deitado:
            c = b.caixa(osso, (x + a, y - grosso / 2, z - comp / 2), (larg, grosso, comp))
        else:
            c = b.caixa(osso, (x - grosso / 2, y - comp / 2, z + a), (grosso, comp, larg))
        c.pintar(cor, material)
        if dentro:
            for lado in ("cima",) if deitado else ("esquerda", "direita"):
                w, h = c.medida(lado)
                for u in range(w):
                    for v in range(h):
                        px, py = a + (u if lado != "direita" else w - 1 - u) + 0.5, v + 0.5 - h / 2
                        longe = math.hypot(px, py)
                        c.ponto(lado, u, v, tom(cor, 0.14) if longe > r - 1.15 else tom(dentro, 0.16 if abs(px + py + r * 0.55) < 0.8 and longe < r - 1.6 else 0.05 * py / r))
        i = n


def frigideira(b, osso, x, y, z, cor=FERRO, d=8, cabo=6):
    """Pendurada pelo cabo em (x, y, z), com a boca para os lados."""
    b.caixa(osso, (x - 0.5, y - cabo, z - 1), (1, cabo, 2)).pintar(MADEIRA if cor == FERRO else cor, "madeira" if cor == FERRO else "metal")
    disco(b, osso, x, y - cabo - d / 2, z, d, 2, cor, tom(cor, -0.35))


def cacarola(b, osso, x, y, z, cor=AZUL, tampa=True, tam=(7, 5, 7)):
    """Apoiada em (x, y, z) pelo meio da base."""
    w, h, d = tam
    c = b.caixa(osso, (x - w / 2, y, z - d / 2), tam).pintar(cor, "metal")
    c.linha(0, tom(cor, -0.35)), c.pintar(tom(cor, -0.5), "liso", "cima")
    for s in (-1, 1):
        b.caixa(osso, (x + s * (w / 2 + 0.5) - 0.5, y + h - 2, z - 1.5), (1, 1, 3)).pintar(tom(cor, -0.2), "metal")
    if tampa:
        b.caixa(osso, (x - w / 2 + 0.5, y + h, z - d / 2 + 0.5), (w - 1, 1, d - 1)).pintar(cor, "metal", k=0.10)
        b.caixa(osso, (x - 0.5, y + h + 1, z - 0.5), (1, 1, 1)).pintar(FERRO, "metal")
    return c


def chaleira(b, osso, x, y, z, cor=COBRE, bico=-1):
    c = b.caixa(osso, (x - 3, y, z - 3), (6, 5, 6)).pintar(cor, "metal")
    b.caixa(osso, (x - 2, y + 5, z - 2), (4, 1, 4)).pintar(cor, "metal", k=0.12)
    b.caixa(osso, (x - 0.5, y + 6, z - 0.5), (1, 1, 1)).pintar(FERRO, "metal")
    b.caixa(osso, (x - 0.5, y + 1, z + bico * 5 - 1), (1, 5, 2), giro=(bico * -38, 0, 0)).pintar(cor, "metal", k=0.05)
    for s in (-1, 1):
        b.caixa(osso, (x - 0.5, y + 5, z + s * 2.5 - 0.5), (1, 3, 1)).pintar(FERRO, "metal")
    b.caixa(osso, (x - 0.5, y + 8, z - 3), (1, 1, 6)).pintar(MADEIRA, "madeira")
    return c


def caneca(b, osso, x, y, z, cor=BRANCO, beira=ANIL):
    c = b.caixa(osso, (x - 1.5, y, z - 1.5), (3, 4, 3)).pintar(cor, "metal")
    c.linha(0, beira), c.pintar(tom(cor, -0.45), "liso", "cima")
    b.caixa(osso, (x + 1.5, y + 1, z - 0.5), (1, 2, 1)).pintar(beira, "metal")
    return c


def concha(b, osso, x, y, z, cor=ALUMINIO, furada=False):
    """Pendurada pelo cabo."""
    b.caixa(osso, (x - 0.5, y - 9, z - 0.5), (1, 9, 1)).pintar(cor, "metal")
    q = b.caixa(osso, (x - (0.5 if furada else 1.5), y - 13 if furada else y - 11, z - 2), (1, 4, 4) if furada else (3, 2, 4)).pintar(cor, "metal", k=0.05)
    if furada:
        for lado in ("direita", "esquerda"):
            for i, j in ((0, 0), (2, 1), (1, 2), (3, 3)):
                q.ponto(lado, i, j, tom(cor, -0.75))


def corda(b, osso, x, y, z, comp):
    b.caixa(osso, (x - 0.5, y - comp, z - 0.5), (1, comp, 1)).pintar(CORDA, "palha")


def amarra(b, osso, x, y, z, alto, fundo):
    """Uma volta de corda por cima de uma carga: sobe pela frente, passa por cima e desce por trás."""
    b.caixa(osso, (x, y, z), (1, alto, 1)).pintar(CORDA, "palha"), b.caixa(osso, (x, y, z + fundo - 1), (1, alto, 1)).pintar(CORDA, "palha")
    b.caixa(osso, (x, y + alto, z), (1, 1, fundo)).pintar(CORDA, "palha")


def pano_enrolado(b, osso, x, y, z, comp, cor, estampa=None, eixo="x"):
    tam = (comp, 3, 3) if eixo == "x" else (3, 3, comp) if eixo == "z" else (3, comp, 3)
    c = b.caixa(osso, (x - tam[0] / 2, y, z - tam[2] / 2), tam).pintar(cor, "pano")
    if estampa:
        estampa(c)
    for lado in {"x": ("direita", "esquerda"), "z": ("frente", "tras"), "y": ("cima",)}[eixo]:  # as voltas do rolo
        c.pintar(tom(cor, 0.25), "liso", lado), c.ponto(lado, 1, 1, tom(cor, -0.45))
    return c


def cesto(b, osso, x, y, z, tam=(8, 4, 8), cor=PALHA):
    w, h, d = tam
    c = b.caixa(osso, (x - w / 2, y, z - d / 2), tam).pintar(cor, "palha")
    c.linha(0, tom(cor, 0.2)), c.linha(-1, tom(cor, -0.35)), c.pintar(tom(cor, -0.6), "liso", "cima")
    return c


def frutas(b, osso, x, y, z, cores, n=3, passo=3, tam=(3, 3, 3), sorte=0):
    """Um montinho em cima de um cesto ou de uma tábua."""
    postas = 0
    for i in range(n):
        for j in range(n):
            k = (i * 7 + j * 5 + sorte) % 4
            if n > 2 and (i, j) in ((0, 0), (n - 1, n - 1)) and k == 1:
                continue
            c = cores[(i + j * 2 + sorte) % len(cores)]
            q = b.caixa(osso, (x + (i - (n - 1) / 2) * passo - tam[0] / 2, y + (0, 0.5, 0.25, 0)[k], z + (j - (n - 1) / 2) * passo - tam[2] / 2), tam,
                        giro=(0, (k - 1.5) * 14, 0)).pintar(c, "liso")
            q.ponto("cima", tam[0] // 2, tam[2] // 2, tom(c, -0.5)), q.escurecer("frente", 0, tam[1] - 1, 9, 9, -0.2)
            postas += 1
    return postas


def mala(b, osso, x, y, z, w=14, h=9, d=9):
    """O baú de couro do mascate, fechado, apoiado em (x, y, z) pelo meio da base."""
    c = b.caixa(osso, (x - w / 2, y, z - d / 2), (w, h, d)).pintar(COURO, "couro")
    c.linha(2, tom(COURO, -0.55)), c.linha(3, tom(COURO, 0.18))
    for lado in ("frente", "tras", "cima"):
        for i in (2, w - 4):  # as correias
            for k in (0, 1):
                c.coluna(lado, i + k, "#4A2A1C", k=0.06 * k)
        if lado != "cima":
            for i in (2, w - 4):
                c.pintar(LATAO, "metal", lado, x0=i, x1=i + 1, y0=4, y1=5)
    for lado in LADOS:  # cantoneiras
        W, H = c.medida(lado)
        for i in (0, W - 1):
            for j in (0, 1, H - 2, H - 1):
                c.ponto(lado, i, j, tom(LATAO, 0.1 if j % 2 else -0.15))
    b.caixa(osso, (x - 2, y + h, z - 0.5), (4, 1, 1)).pintar("#4A2A1C", "couro")
    return c


# ---------------------------------------------------------------- o mascate

def carga():
    """Por cima do Cabacocó parado ou andando: a manta, os varais de panelas, a mala e os panos."""
    b = Boneco("carga", 128)
    fixo = b.osso("fixo")
    # a manta de montar, jogada por cima da cumeeira
    m = b.caixa(fixo, (-2, 38, -7), (4, 1, 12), "manta").pintar(VERMELHO, "pano")
    listras(m, CREME, ("cima",), 4, True)
    for s in (-1, 1):
        q = b.caixa(fixo, (-0.5 if s > 0 else -11.5, 37.6, -7), (12, 1, 12), f"aba{s}", giro=(0, 0, 49 * s), pivo=(s * 1.5, 38.4, 0)).pintar(VERMELHO, "pano")
        for lado in ("cima",):
            W, H = q.medida(lado)
            for i in range(W):
                fora = i if s > 0 else W - 1 - i  # 0 na cumeeira
                for j in range(H):
                    if j % 4 == 0:
                        q.ponto(lado, i, j, CREME)
                    if fora in (7, 9):
                        q.ponto(lado, i, j, AZUL if j % 2 else AMARELO)
                    if fora == W - 1:
                        q.ponto(lado, i, j, CREME if j % 2 else None)
    # os caibros que saem do telhado e seguram os varais
    for z in (-9, 9):
        b.caixa(fixo, (-19, 30, z - 1), (38, 2, 2), f"caibro{z}").pintar(TABUA, "madeira")
    for s in (-1, 1):
        v = b.caixa(fixo, (s * 18 - 1, 32, -14), (2, 2, 29), f"varal{s}").pintar(MADEIRA, "madeira")
        for z in (0, 1, 27, 28):
            v.ponto("cima", 0, z, CORDA), v.ponto("cima", 1, z, CORDA)
        for z in (-9, 9):  # amarração
            b.caixa(fixo, (s * 18 - 1.5, 31, z - 1.5), (3, 2, 3)).pintar(CORDA, "palha")

    def pendura(nome, s, z, fase, quanto=4, passo=7):
        o = b.osso(nome, None, (s * 18, 32, z))
        b.balanca(o, "z", quanto * 0.6, 0.09, fase, passo * 0.5)
        b.balanca(o, "x", quanto * 0.5, 0.07, fase * 1.7 + 1, passo)
        return o

    # lado direito, de frente para trás: lampião, frigideira de ferro, chaleira de cobre, frigideira esmaltada, concha
    # lado esquerdo: caneca, tacho de cobre, escumadeira, caçarola azul, frigideira pequena
    for s in (-1, 1):
        o = pendura(f"p{s}a", s, -12, 0.4 * s)
        corda(b, o, s * 18, 32, -12, 3)
        q = b.caixa(o, (s * 18 - 2, 23, -14), (4, 5, 4)).pintar(LATAO, "metal")
        for lado in LADOS:
            q.pintar("#FFD877", "liso", lado, x0=1, x1=2, y0=1, y1=3, brilha=True)
        b.caixa(o, (s * 18 - 1, 28, -13), (2, 1, 2)).pintar(LATAO, "metal", k=0.1)
    o = pendura("p1", -1, -6, 1.0)
    frigideira(b, o, -18.5, 32, -6, FERRO, 10, 5)
    o = pendura("p2", -1, 1, 2.1)
    corda(b, o, -18, 32, 1, 3), chaleira(b, o, -18, 20, 1, COBRE)
    o = pendura("p3", -1, 7, 3.3)
    frigideira(b, o, -18.5, 32, 7, VERMELHO, 8, 5)
    o = pendura("p4", -1, 12.5, 4.0)
    concha(b, o, -18, 32, 12.5)
    o = pendura("p5", 1, -6, 1.6)
    frigideira(b, o, 18.5, 32, -6, COBRE, 10, 5)
    o = pendura("p6", 1, -0.5, 2.8)
    concha(b, o, 18, 32, -0.5, ALUMINIO, True)
    o = pendura("p7", 1, 5, 3.9)
    corda(b, o, 18, 32, 5, 5), cacarola(b, o, 18, 20.5, 5, AZUL)
    o = pendura("p8", 1, 12, 5.0)
    frigideira(b, o, 18.5, 32, 12, FERRO, 6, 5)
    # nos caibros, na frente e atrás, as canecas esmaltadas e as conchas, que aparecem de longe
    cores = iter(((BRANCO, ANIL), (VERMELHO, BRANCO), (VERDE, BRANCO), (AZUL, BRANCO), (AMARELO, VERMELHO), (BRANCO, VERMELHO), (ROSA, BRANCO), (ANIL, BRANCO)))
    for i, (x, z) in enumerate(((-14, -9), (-10, -9), (10, -9), (14, -9), (-14, 9), (-10, 9), (10, 9), (14, 9))):
        o = b.osso(f"c{i}", None, (x, 30, z))
        b.balanca(o, "x", 5, 0.12, i * 1.3, 8), b.balanca(o, "z", 3, 0.09, i * 2.1, 5)
        corda(b, o, x, 30, z, 2), caneca(b, o, x, 24, z, *next(cores))
    # atrás de quem monta, do lado oposto ao da chaminé: a mala, no colo de dois calços, com os panos por cima
    for z in (5, 12):
        b.caixa(fixo, (-1, 36, z - 1), (15, 2, 2)).pintar(TABUA, "madeira")
    b.caixa(fixo, (12, 27, 4), (2, 9, 2)).pintar(TABUA, "madeira"), b.caixa(fixo, (12, 27, 11), (2, 9, 2)).pintar(TABUA, "madeira")
    o = b.osso("mala", None, (6.5, 38, 8.5))
    mala(b, o, 6.5, 38, 8.5)
    o = b.osso("panos", None, (6.5, 47, 8.5))
    pano_enrolado(b, o, 6.5, 48, 5.8, 15, ROSA, lambda c: chita(c, (VERMELHO, AMARELO, BRANCO), semente=4))
    pano_enrolado(b, o, 6.5, 48, 9.2, 13, ANIL, lambda c: bolinhas(c, BRANCO))
    pano_enrolado(b, o, 6.0, 51, 7.5, 14, AMARELO, lambda c: listras(c, VERDE, passo=3))
    for x in (2, 10):
        amarra(b, o, x, 47, 3.3, 7, 9)
    # um guarda-chuva enfiado na corda
    g = b.osso("guarda_chuva", "panos", (13, 47, 11))
    b.caixa(g, (13, 44, 11), (2, 13, 2), giro=(14, 0, -10)).pintar("#3A3050", "pano")
    b.caixa(g, (13.5, 57, 11.5), (1, 3, 1), giro=(14, 0, -10), pivo=(14, 50.5, 12)).pintar(MADEIRA, "madeira")
    return b


def panelas():
    """O mascate parado: a toalha no chão, a mala aberta e a mercadoria à mostra. Cada osso solto brota na ordem do nome."""
    b = Boneco("panelas", 128)
    o = b.osso("a_toalha")
    t = b.caixa(o, (-18, 0, -11), (36, 1, 21)).pintar(CREME, "linho")
    chita(t, FLORES, lados=("cima",), semente=9, cada=22)
    W, H = t.medida("cima")
    for x in range(W):
        for y in range(H):
            if x in (1, W - 2) or y in (1, H - 2):
                t.ponto("cima", x, y, VERMELHO)
            if (x in (0, W - 1) or y in (0, H - 1)) and (x + y) % 2:
                t.ponto("cima", x, y, None)
    # a mala aberta: a tampa para trás, com o espelho e as fitas, e dentro um pouco de tudo
    o = b.osso("b_mala", None, (-9, 1, 6))
    c = b.caixa(o, (-16, 1, 1), (14, 6, 9)).pintar(COURO, "couro")
    c.linha(0, tom(COURO, -0.55)), c.pintar("#2A1812", "liso", "cima")
    for i in (2, 10):
        c.coluna("frente", i, "#4A2A1C"), c.coluna("frente", i + 1, "#5A3524")
    for lado in LADOS:
        W, H = c.medida(lado)
        for i in (0, W - 1):
            for j in (0, H - 1):
                c.ponto(lado, i, j, LATAO)
    t = b.caixa(o, (-16, 7, 9), (14, 9, 3), giro=(-14, 0, 0), pivo=(-9, 7, 10)).pintar(COURO, "couro")
    t.pintar("#8E2F3A", "pano", "frente", x0=1, x1=12, y0=1, y1=7)
    t.pintar("#BFE3EA", "metal", "frente", x0=2, x1=5, y0=2, y1=6), t.linha(0, LATAO, ("frente",))
    for i, cor in enumerate((ROSA, AMARELO, AZUL, VERDE, VERMELHO)):  # fitas presas na tampa
        t.coluna("frente", 7 + i, cor, 2, 3 + (i * 3) % 4 + 1)
    for i, (x, z, cor) in enumerate(((-14, 3, ROSA), (-11, 6, AZUL), (-8, 3, AMARELO), (-5, 6, VERDE), (-14, 7, CREME), (-5, 3, VERMELHO))):
        b.caixa(o, (x - 1.5, 5, z - 1), (3, 3 + i % 2, 3), giro=(0, 12 * (i % 3) - 12, 0)).pintar(cor, "pano")
    o = b.osso("c_tacho", None, (9, 1, 1))
    disco(b, o, 9, 2.5, 1, 10, 3, COBRE)
    disco(b, o, 9, 5.5, 1, 12, 3, COBRE, tom(COBRE, -0.45), deitado=True)
    for x in (2.5, 14.5):
        b.caixa(o, (x, 6, -0.5), (1, 1, 3)).pintar(LATAO, "metal")
    b.caixa(o, (10, 4, 1), (1, 11, 1), giro=(10, 0, -28)).pintar(ALUMINIO, "metal")
    o = b.osso("d_chaleira", None, (13, 1, -7))
    chaleira(b, o, 13, 1, -7, VERMELHO)
    o = b.osso("e_pratos", None, (3, 1, -7))
    for i in range(3):
        disco(b, o, 3 + (0, 0.5, -0.3)[i], 1.6 + i * 1.1, -7 + (0, -0.3, 0.4)[i], 8, 1, BRANCO, "#E4EDF2", deitado=True)
    for i, (x, cores) in enumerate(((-15, (BRANCO, ANIL)), (-10.5, (VERDE, BRANCO)), (-6, (AMARELO, VERMELHO)))):
        o = b.osso(f"f_caneca{i}", None, (x, 1, -7))
        caneca(b, o, x, 1, -7 + (i % 2) * 1.5, *cores)
    o = b.osso("g_rolos", None, (13, 0, 14))
    cesto(b, o, 14, 0, 14, (9, 6, 8))
    for i, (x, z, cor, e) in enumerate(((12, 13, ROSA, lambda c: chita(c, (VERMELHO, AMARELO, BRANCO), semente=3)), (16, 13, ANIL, lambda c: bolinhas(c, BRANCO)), (14, 16, AMARELO, lambda c: listras(c, VERDE, passo=3)))):
        pano_enrolado(b, o, x, 3, z, 11 + i, cor, e, "y")
    return b


# ---------------------------------------------------------------- o regatão

CASCO, TURQUESA = "#6E4427", "#2AA39A"


def canoa():
    """A canoa do regatão: carranca de galeto na proa, tolda de palha e a mercadoria. A linha d'água fica em y = 0."""
    b = Boneco("canoa", 256)
    c = b.osso("casco")
    fundo = b.caixa(c, (-6, -3, -20), (12, 4, 42)).pintar(CASCO, "madeira")
    for z in range(0, 42, 6):
        for x in range(12):
            fundo.ponto("cima", x, z, tom(CASCO, -0.45))
    for s in (-1, 1):
        q = b.caixa(c, (6 if s > 0 else -8, -3, -20), (2, 10, 42), giro=(0, 0, -9 * s), pivo=(s * 7, -3, 0))
        pintar_casco(q)
    # a proa e a popa, cada vez mais finas e mais altas
    for i, (o, t) in enumerate((((-6, -3, -27), (12, 10, 7)), ((-4, -2, -33), (8, 11, 6)), ((-2, 0, -38), (4, 12, 5)), ((-6, -3, 22), (12, 10, 5)), ((-4, -1, 27), (8, 9, 4)))):
        q = pintar_casco(b.caixa(c, o, t))
        q.pintar(TABUA, "madeira", "cima")
    # a carranca: cabeça de galeto entalhada, para espantar o azar do rio
    k = b.osso("carranca", None, (0, 12, -36))
    m = "#8A4B2A"
    b.caixa(k, (-2, 11, -40), (4, 5, 5)).pintar(m, "madeira")
    h = b.caixa(k, (-3, 15, -43), (6, 6, 8)).pintar(m, "madeira", k=0.05)
    for lado, x in (("direita", 1), ("esquerda", 4)):
        h.pintar(BRANCO, "liso", lado, x0=x, x1=x + 2, y0=1, y1=3), h.ponto(lado, x + 1, 2, "#1A1416"), h.pintar(m, "madeira", lado, x0=x, x1=x + 2, y0=0, y1=0, k=-0.5)
    for x in (0, 1, 4, 5):
        h.ponto("frente", x, 2, BRANCO), h.ponto("frente", x, 1, tom(m, -0.5))
    h.ponto("frente", 1, 2, "#1A1416"), h.ponto("frente", 4, 2, "#1A1416")
    b.caixa(k, (-1.5, 15, -47), (3, 3, 4)).pintar(AMARELO, "madeira").linha(2, tom(AMARELO, -0.5))
    b.caixa(k, (-1, 12, -45), (2, 3, 2)).pintar(VERMELHO, "madeira")
    for i, (z, a) in enumerate(((-43, 4), (-40, 6), (-37, 5))):
        b.caixa(k, (-1, 20.5, z), (2, a, 3), giro=(-10 - 8 * i, 0, 0)).pintar(VERMELHO, "madeira", k=0.05 * i)
    for s in (-1, 1):  # a gola de penas entalhadas
        b.caixa(k, (s * 3 - 0.5, 10, -39), (1, 8, 5), giro=(14, 0, 0)).pintar(TURQUESA, "pena")
    # a tolda de palha
    t = b.osso("tolda")
    for i, graus in enumerate((-78, -47, -16, 16, 47, 78)):
        a = math.radians(graus)
        q = b.caixa(t, (9.5 * math.sin(a) - 3, 7.5 + 9.5 * math.cos(a), -17), (6, 1, 22), giro=(0, 0, graus), pivo=(9.5 * math.sin(a), 8 + 9.5 * math.cos(a), 0)).pintar(PALHA, "palha", k=0.06 if i in (2, 3) else 0)
        for lado in ("cima", "baixo"):
            W, H = q.medida(lado)
            for y in range(3, H, 5):
                for x in range(W):
                    q.ponto(lado, x, y, tom(PALHA, -0.32 if lado == "cima" else -0.5))
            for x in range(W):
                if (x * 5 + i) % 3 == 0:
                    q.ponto(lado, x, 0, None), q.ponto(lado, x, H - 1, None)
    for z in (-16, 3):
        for s in (-1, 1):
            b.caixa(t, (s * 8.5 - 0.5, 4, z), (1, 8, 1)).pintar(MADEIRA, "madeira")
    # a mercadoria debaixo da tolda e atrás dela
    m = b.osso("carga")
    cesto(b, m, -3, 1, -14, (7, 5, 7)), frutas(b, m, -3, 5, -14, ("#7A3B8E", "#5B2A74"), 3, 2, (2, 2, 2), 1)
    cesto(b, m, 3, 1, -7, (7, 5, 7)), frutas(b, m, 3, 5, -7, ("#E8862C", "#F2A83A"), 2, 3, (3, 3, 3), 2)
    jarro(b, m, -3, 1, -6, BARRO), jarro(b, m, 3.5, 1, -14, tom(BARRO, -0.2), 5)
    pano_enrolado(b, m, 0, 1, 2, 11, VERMELHO, lambda c: listras(c, CREME, passo=3))
    saco(b, m, 3, 1, 7, JUTA, "#3A2118"), cesto(b, m, -3, 1, 7, (6, 4, 6)), frutas(b, m, -3, 4, 7, (VERMELHO, "#D8542C"), 2, 2.4, (3, 3, 3), 3)
    for i, (dx, dy, g) in enumerate(((0, 0, 0), (1, -2, 12), (-1, -2, -12), (0, -4, 4))):  # o cacho de bananas pendurado na tolda
        o = "bananas"
        if not i:
            b.osso(o, None, (0, 17, 5.5)), b.balanca(o, "z", 5, 0.05, 1, 4), b.balanca(o, "x", 3, 0.04, 0, 5)
            corda(b, o, 0, 17, 5.5, 3)
        b.caixa(o, (dx - 2, 10 + dy, 4), (4, 4, 3), giro=(0, g, g)).pintar("#EFC232" if i % 3 else "#B9C23C", "liso").linha(-1, "#7A5A20")
    b.caixa(m, (-7, 7, 13), (14, 1, 5)).pintar(TABUA, "madeira")
    for s in (-1, 1):
        b.caixa(m, (s * 5 - 1, 1, 14.5), (2, 6, 2)).pintar(CASCO, "madeira")
    # o lampião da popa
    b.caixa(c, (3, 5, 26), (1, 22, 1), giro=(8, 0, 0), pivo=(3.5, 5, 26.5)).pintar(MADEIRA, "madeira")
    o = b.osso("lampiao", None, (3.5, 26, 27.5))
    b.balanca(o, "x", 6, 0.05, 0, 6), b.balanca(o, "z", 5, 0.04, 1.4, 3)
    b.caixa(o, (3, 26, 25), (1, 1, 6)).pintar(FERRO, "metal")
    q = b.caixa(o, (1.5, 20, 24), (4, 5, 4)).pintar(FERRO, "metal")
    for lado in LADOS:
        q.pintar("#FFD877", "liso", lado, x0=1, x1=2, y0=1, y1=3, brilha=True)
    b.caixa(o, (3, 25, 25.5), (1, 1, 1)).pintar(FERRO, "metal")
    # o remo, na mão direita de quem vai na popa
    r = b.osso("remo", None, (-9, 12, 12))
    b.caixa(r, (-9.5, -4, 11.5), (1, 24, 1)).pintar(MADEIRA, "madeira")
    b.caixa(r, (-11, 19, 11.5), (4, 1, 1)).pintar(MADEIRA, "madeira", k=0.1)
    q = b.caixa(r, (-11.5, -13, 11.5), (5, 10, 1)).pintar(TURQUESA, "madeira")
    q.linha(3, BRANCO, ("frente", "tras")), q.linha(4, VERMELHO, ("frente", "tras"))
    for x in (0, 4):
        for y in (0, 9):
            for lado in ("frente", "tras"):
                q.ponto(lado, x, y, None)
    return b


def pintar_casco(q):
    """Tábua escura embaixo, a faixa turquesa com os bicos vermelhos e a beira clara."""
    q.pintar(CASCO, "madeira")
    H = q.tam[1]
    for lado in LADOS:
        w, h = q.medida(lado)
        q.pintar(TURQUESA, "madeira", lado, y0=1, y1=4), q.pintar(BRANCO, "madeira", lado, y0=5, y1=5), q.pintar(TABUA, "madeira", lado, y0=0, y1=0, k=0.1)
        for x in range(w):
            q.ponto(lado, x, 3 if x % 4 in (1, 2) else 4, VERMELHO)
            if x % 4 in (1, 2):
                q.ponto(lado, x, 4, VERMELHO)
    return q.pintar(TABUA, "madeira", "cima", k=0.1)


def jarro(b, osso, x, y, z, cor, w=6):
    c = b.caixa(osso, (x - w / 2, y, z - w / 2), (w, w - 1, w)).pintar(cor, "pedra")
    c.linha(1, tom(cor, 0.25), passo=2), c.linha(2, CREME, passo=3)
    b.caixa(osso, (x - w / 2 + 1, y + w - 1, z - w / 2 + 1), (w - 2, 2, w - 2)).pintar(cor, "pedra", k=0.06).pintar(tom(cor, -0.6), "liso", "cima")
    return c


def saco(b, osso, x, y, z, cor, dentro, w=6, h=6):
    """Saco aberto, com a boca enrolada e o que tem dentro à mostra."""
    c = b.caixa(osso, (x - w / 2, y, z - w / 2), (w, h, w)).pintar(cor, "linho")
    b.caixa(osso, (x - w / 2, y + h - 2, z - w / 2), (w, 2, w), inflar=0.4).pintar(cor, "linho", k=0.12).pintar(tom(cor, -0.3), "linho", "cima")
    q = b.caixa(osso, (x - w / 2 + 1, y + h - 1, z - w / 2 + 1), (w - 2, 2, w - 2)).pintar(dentro, "pedra", "cima").pintar(dentro, "pedra", LADOS)
    return c, q


# ---------------------------------------------------------------- a feira no sino

# o pano do toldo de cada ofício, o mesmo da loja dele (ferramentas/gerar_lojas.py): as duas cores das listras, a barra, a
# estampa por cima e o que ele traz no caixote e no saco
TOLDOS = {
    "bodega": ("#2F7250", "#F2EAD6", "#E8B23A", None, ("#C23A2C", "#E8862C"), "#E6D9B4"),
    "quitutes": ("#C8321E", "#F2EAD6", "#F2C24A", "chita", ("#F0BC3E", "#8FB04A"), "#EFE3C0"),
    "racao": ("#2E5E9A", "#F2C24A", "#F6EEDC", None, ("#EFC232", "#F2D46A"), "#E8B23A"),
    "ferraria": ("#5A3A2A", "#7E5640", "#F2802A", None, ("#6E6A7A", "#9A96A8"), "#2E2A30"),
    "raizes": ("#5E9A46", "#4A8238", "#F2E27A", None, ("#6E9A3E", "#A85C8A"), "#7A9A4E"),
    "armarinho": ("#2E8A8A", "#2E8A8A", "#E0506A", "bolinhas", ("#E0608A", "#F0BC3E"), "#F1ECDF"),
    "olaria": ("#C8643A", "#E0A070", "#F6EEDC", None, ("#B5623A", "#D88A5A"), "#A8583A"),
    "barbearia": ("#C8402E", "#F6F4EC", "#2E5E9A", None, ("#F1ECDF", "#8ABAD8"), "#DCEAEE"),
    "cordel": ("#F2B632", "#F2B632", "#C8402E", "bolinhas", ("#F0E2BE", "#D9966A"), "#E8D8B0"),
    "garimpo": ("#3E5A44", "#34503C", "#D9A63C", None, ("#7AC0C8", "#B07AC8"), "#8A7A5A"),
    "botequim": ("#F6EEDC", "#F6EEDC", "#C8321E", "xadrez", ("#E8862C", "#8FB04A"), "#3A2118"),
    "benzedeira": ("#F6F4EE", "#A8CCE0", "#FFFFFF", None, ("#6E9A3E", "#F6F4EE"), "#8FB07A"),
}


def pano_do_toldo(c, oficio, lado, fase=0):
    """As listras do ofício, no sentido da água que escorre, e a estampa por cima."""
    a, b, barra, estampa, _, _ = TOLDOS[oficio]
    W, H = c.medida(lado)
    sombra = -0.24 if lado == "baixo" else 0.0
    for x in range(W):
        for y in range(H):
            cor = a if (x // 4) % 2 == 0 else b
            if estampa == "xadrez":
                n = ((x // 3) % 2) + (((y + fase) // 3) % 2)
                cor = (a, mistura(a, barra, 0.5), barra)[n]
            c.ponto(lado, x, y, tom(cor, sombra + 0.05 * math.sin(math.pi * 2 * (x + 1) / 8) - (0.05 if (x * 7 + (y + fase) * 3) % 11 == 0 else 0)))
    if estampa == "bolinhas":
        for y in range(H):
            for x in range(W):
                if (y + fase) % 5 == 2 and (x + ((y + fase) // 5 % 2) * 3) % 6 == 2:
                    c.ponto(lado, x, y, tom("#F4EEE0" if oficio == "armarinho" else "#8A4A1E", sombra))
    if estampa == "chita":
        for y in range(H):
            for x in range(W):
                if (y + fase) % 7 == 3 and (x + ((y + fase) // 7 % 2) * 4) % 8 == 2:
                    for dx, dy, cor in ((0, 0, "#FFE27A"), (1, 0, b), (-1, 0, b), (0, 1, b), (0, -1, b)):
                        if 0 <= x + dx < W and 0 <= y + dy < H:
                            c.ponto(lado, x + dx, y + dy, tom(cor, sombra))


def saia_do_toldo(c, oficio, lado, recorte):
    """A barra que cai do toldo, com o bico recortado."""
    a, b, barra, _, _, _ = TOLDOS[oficio]
    W, H = c.medida(lado)
    for x in range(W):
        fim = H - 1 - (0 if recorte and x % 4 in (1, 2) else 1)
        for y in range(H):
            cor = a if (x // 4) % 2 == 0 else b
            c.ponto(lado, x, y, None if y > fim else barra if y >= fim - 1 else tom(cor, 0.1 if y == 0 else -0.06 * y))


def barraca(oficio="bodega"):
    """A barraca de feira: varas de bambu, toldo de pano, lampião, caixote e saco. O balcão do ofício (block/banca) fica no meio
    dela, com o centro em (0, 0, 0), e quem vende fica atrás, em z = 16. Os ossos {@code t_...} são ela mesma enrolada, nas costas
    de quem chega: não aparecem com ela armada."""
    b = Boneco("barraca", 256)
    a, claro, barra, _, frutos, no_saco = TOLDOS[oficio]
    bambu, no = "#C9A85C", "#9A7A38"

    def vara(osso, origem, tam, **k):
        c = b.caixa(osso, origem, tam, **k).pintar(bambu, "madeira")
        maior = max(range(3), key=lambda i: tam[i])
        for lado in FACES:
            W, H = c.medida(lado)
            for i in range(5, H if maior == 1 else W, 9):
                for j in range(W if maior == 1 else H):
                    if maior == 1 and lado in LADOS:
                        c.ponto(lado, j, i, no)
                    elif maior == 0 and lado not in ("direita", "esquerda"):
                        c.ponto(lado, i, j, no)
        return c

    folhas, y, z = [], 40.6, -19.0  # o pano: três folhas que fazem uma barriga leve, da frente (baixa) para trás (alta)
    for graus, comp in ((3, 14), (9, 15), (17, 17)):
        folhas.append((graus, comp, y, z))
        y, z = y + comp * math.sin(math.radians(graus)), z + comp * math.cos(math.radians(graus))
    alto = round(y - 1)  # onde o pano encosta na travessa de trás

    o = b.osso("a_varas")
    for s in (-1, 1):
        vara(o, (s * 15 - 1, 0, -13), (2, 41, 2))
        vara(o, (s * 15 - 1, 0, 23), (2, alto, 2))
    o = b.osso("b_travessas", None, (0, 40, 0))
    vara(o, (-18, 39.6, -12.6), (36, 1, 1)), vara(o, (-18, alto - 1.4, 23.6), (36, 1, 1))
    for s in (-1, 1):
        for h, f in ((38.6, -13.5), (alto - 2.4, 22.5)):  # as amarras de corda
            b.caixa(o, (s * 15 - 1.5, h, f), (3, 2, 3)).pintar(CORDA, "linho")

    fim = 0
    for i, (graus, comp, y, z) in enumerate(folhas):
        o = b.osso(f"c_toldo{i}", None, (0, y, z))
        q = b.caixa(o, (-19, y, z), (38, 1, comp), giro=(graus, 0, 0), pivo=(0, y, z)).pintar(a, "liso")
        pano_do_toldo(q, oficio, "cima", fim), pano_do_toldo(q, oficio, "baixo", fim)
        for lado in LADOS:
            q.pintar(barra, "pano", lado)
        for s in (-1, 1):
            p = b.caixa(o, (s * 19 - 0.5, y - 4, z), (1, 4, comp), giro=(graus, 0, 0), pivo=(0, y, z))
            saia_do_toldo(p, oficio, "direita", True), saia_do_toldo(p, oficio, "esquerda", True)
        fim += comp
    o = b.osso("d_saia", None, (0, 41, -19))
    b.balanca(o, "x", 3, 0.045, 0, 0, 9)
    p = b.caixa(o, (-19, 34.9, -19.6), (38, 6, 1))
    saia_do_toldo(p, oficio, "frente", True), saia_do_toldo(p, oficio, "tras", True)

    # o lampião e a réstia pendurados na travessa da frente
    o = b.osso("e_lampiao", None, (11.5, 39.6, -12))
    b.balanca(o, "z", 5, 0.05, 0.4, 0, 4), b.balanca(o, "x", 4, 0.043, 1.7, 0, 3)
    b.caixa(o, (11, 34.6, -12.5), (1, 5, 1)).pintar(FERRO, "metal")
    b.caixa(o, (9.5, 33.6, -14), (4, 1, 4)).pintar(LATAO, "metal")
    q = b.caixa(o, (10, 29.6, -13.5), (3, 4, 3)).pintar("#FFD877", "liso", brilha=True)
    for lado in LADOS:
        q.coluna(lado, 0, FERRO), q.ponto(lado, 1, 3, "#FFF4C8", brilha=True)
    b.caixa(o, (9.5, 28.6, -14), (4, 1, 4)).pintar(LATAO, "metal")
    o = b.osso("f_restia", None, (-11.5, 39.6, -12))
    b.balanca(o, "z", 4, 0.047, 2.1, 0, 5), b.balanca(o, "x", 3, 0.052, 0.9, 0, 4)
    b.caixa(o, (-12, 25.6, -12.5), (1, 14, 1)).pintar(CORDA, "linho")
    for i in range(5):
        cor = (VERMELHO, "#D8542C", AMARELO, VERDE, VERMELHO)[i]
        b.caixa(o, (-13 + (i % 2), 25 + i * 2, -13.5 + (i * 2 % 3) * 0.5), (2, 2, 2), giro=(0, 25 * i, 0)).pintar(cor, "liso")

    # o caixote de um lado do balcão e o saco do outro
    o = b.osso("g_caixote", None, (-13, 0, 1))
    c = b.caixa(o, (-17, 0, -4), (8, 7, 10)).pintar(TABUA, "madeira")
    for lado in LADOS:
        c.linha(3, tom(TABUA, -0.5), (lado,)), c.linha(4, tom(TABUA, 0.12), (lado,))
    c.pintar("#3A2118", "liso", "cima", x0=1, x1=6, y0=1, y1=8)
    r = random.Random(3)
    for i in range(6):
        x, z = -15.6 + (i % 2) * 3.2, -2.4 + (i // 2) * 3.0
        b.caixa(o, (x - 1, 5.6, z - 1), (3, 3, 3), giro=(0, r.randint(-25, 25), 0)).pintar(frutos[(i + i // 2) % 2], "liso")
    o = b.osso("h_saco", None, (13, 0, 3))
    saco(b, o, 13, 0, 1, JUTA, no_saco, 7, 9)
    saco(b, o, 13.5, 0, 8.5, tom(JUTA, -0.12), frutos[0], 6, 6)

    # enrolada, nas costas de quem anda
    o = b.osso("t_trouxa", None, (0, 20, 2))
    q = b.caixa(o, (-9, 20, 2.4), (18, 6, 6)).pintar(a, "pano")
    for lado in ("frente", "tras", "cima", "baixo"):
        pano_do_toldo(q, oficio, lado)
    for lado in ("direita", "esquerda"):  # a ponta do rolo, em caracol
        q.desenho(lado, 0, 0, ("aaaaaa", "abbbba", "abaaba", "abaaba", "abbaba", "aaaaaa"), {"a": a, "b": claro if claro != a else barra})
    for x in (-6, 4):
        b.caixa(o, (x, 19.7, 2.1), (2, 6, 6), inflar=0.35).pintar(CORDA, "linho")
    for i, (x, g) in enumerate(((6, 9), (7.4, 11), (6.8, 7), (8.2, 9))):  # as varas de um lado só, saindo por trás do ombro
        vara(o, (x - 0.5, 4, 3 + i % 3), (1, 32, 1), giro=(0, 0, g))
    c = b.caixa(o, (-5, 9, 2.2), (10, 9, 6)).pintar(PALHA, "palha")
    c.linha(0, tom(PALHA, -0.4)), c.linha(4, a), c.linha(5, barra)
    c.pintar("#3A2118", "liso", "cima", x0=1, x1=8, y0=1, y1=4)
    for i in range(4):
        b.caixa(o, (-4 + i * 2, 16.5 + i % 2, 3 + (i * 3) % 4), (2, 2, 2)).pintar(frutos[i % 2], "liso")
    return b


def salvar_barracas():
    """Um modelo só e uma folha de textura por ofício."""
    t = RECURSOS / "textures/entity/passagem"
    for oficio in TOLDOS:
        b = barraca(oficio)
        geo = json.dumps(b.geo(), separators=(",", ":")) + "\n"
        b.img.save(t / f"barraca_{oficio}.png", optimize=True)
        b.lum.save(t / "barraca_brilho.png", optimize=True)
        (RECURSOS / "gente/passagem/barraca.geo.json").write_text(geo, encoding="utf-8")


PECAS = {f.__name__: f for f in (carga, panelas, canoa)}


def main(args):
    ver = None
    if "--ver" in args:
        i = args.index("--ver")
        ver = Path(args[i + 1])
        ver.mkdir(parents=True, exist_ok=True)
        del args[i:i + 2]
    for nome in args or (*PECAS, "barraca"):
        if nome == "barraca":
            salvar_barracas()
            print(nome, "ok")
            continue
        b = PECAS[nome]().salvar("passagem")
        if ver:
            b.ver(ver / f"{nome}.png")
        print(nome, "ok")


if __name__ == "__main__":
    main(sys.argv[1:])
