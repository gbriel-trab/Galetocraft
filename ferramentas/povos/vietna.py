"""Vietnã de hoje, do porto das lanternas ao delta: chapéu de folha, blusa de dois bolsos, túnica lisa de festa e o café pingando devagar.

A túnica da festa é lisa, de gola em pé, aberta dos lados por cima da calça larga: nada de dragão, coroa ou roupa da corte.
Nada de monge, altar, farda, estrela de cinco pontas nem lenço vermelho de escola, e nada do que é de outro país da região.
"""
import math

import gerar_lojas as loja
import gente_roupas as R
from gente import FACES, LADOS, tom
from itens import Item
from roupeiro import calca, camisa, chapeu_conico, chapeu_grande, cortar, na_mao, nas_costas, saiote

AMARELO, TELHA, JADE, ANIL, VINHO, ROSA, LILAS, TERRA, PRETO, BRANCO, PALHA, CREME, MADEIRA, OURO, FOLHA = \
    "#EDB94A", "#B4523A", "#2F9A84", "#2C5C8E", "#93304A", "#E27A96", "#8A64A8", "#6E4A34", "#2E2B34", "#F5F1E8", "#E2CB92", "#EFE3C8", "#7A4A2E", "#E8B23C", "#4E8E3E"


# ---------------------------------------------------------------- a roupa

def blusa_de_bolso(k, cor, calca_cor=PRETO, manga="longa", ate=1):
    """Áo bà ba: a blusa solta de botão e dois bolsos embaixo, com a calça larga."""
    camisa(k, cor, manga, tom(cor, -.2), None, "pano")
    calca(k, calca_cor, ate, "pano", True)
    w, h, d = k.tronco
    n = 3 if not k.menor else 2
    q = k.volta("blusa_barra", -n, n + 3, .5).pintar(cor, "pano").linha(-1, tom(cor, -.28))
    cortar(q, "cima", 0, 0, w - 1, d - 1), cortar(q, "baixo", 0, 0, w - 1, d - 1)
    m = w // 2
    for y in range(2, h):
        k.c["corpo"].ponto("frente", m, y, tom(cor, -.32) if y % 3 else BRANCO)
    for y in range(q.medida("frente")[1]):
        q.ponto("frente", m, y, tom(cor, -.32))
    q.ponto("frente", m, 1, BRANCO)
    for x in (1, w - 3):                                                             # os dois bolsos
        q.pintar(tom(cor, .1), "pano", "frente", x, 2, x + 1, 3), q.pintar(tom(cor, -.3), "liso", "frente", x, 2, x + 1, 2)
    for lado in ("direita", "esquerda"):                                             # a abertura dos lados
        for y in range(3, q.medida(lado)[1]):
            q.ponto(lado, d // 2, y, None)


def tunica_de_festa(k, cor, calca_cor=BRANCO, ramo=None, folha=None):
    """Áo dài: gola em pé, manga comprida, e o pano que desce na frente e atrás, aberto dos lados até a cintura."""
    calca(k, calca_cor, 0, "pano", True)
    pernas = {x: [[k.c[x].cor(f, u, v) for v in range(k.c[x].medida(f)[1])] for f in LADOS for u in range(k.c[x].medida(f)[0])] for x in ("pd", "pe")}
    camisa(k, cor, "longa", None, tom(cor, -.2), "pano", False)
    w, h, d = k.tronco
    k.caixa("body", (-w / 2 + 1, k.topo - 1, -d / 2 - .4), (w - 2, 1, d + 1), "gola", .18).pintar(tom(cor, .12), "pano")
    s, p = saiote(k, cor, 3 if not k.menor else 2, None, 0, None, "pano")
    for x, faces in pernas.items():                                                  # por baixo é a calça, não a perna de uma saia
        i = 0
        for f in LADOS:
            for u in range(k.c[x].medida(f)[0]):
                for v, c in enumerate(faces[i]):
                    k.c[x].ponto(f, u, v, c)
                i += 1
    for q in (s, p):
        for lado in ("direita", "esquerda"):
            a, b = q.medida(lado)
            cortar(q, lado, 0, 1 if q is s else 0, a - 1, b - 1)
        for lado in ("cima", "baixo"):
            a, b = q.medida(lado)
            cortar(q, lado, 0, 0, a - 1, b - 1)
    p.linha(-1, tom(cor, -.22))
    beira = [(w // 2, 1), (w // 2 - 1, 2), (1, 3), (0, 4)] if w > 6 else [(w // 2, 1), (1, 2), (0, 3)]
    for x, y in beira:                                                               # a beira que fecha do lado, com os botõezinhos
        k.c["corpo"].ponto("frente", x, y, tom(cor, -.35))
    if ramo:                                                                         # um ramo só, subindo de um lado da barra
        verde = folha or FOLHA
        a, b = p.medida("frente")
        for i, (x, y) in enumerate(((a - 3, b - 2), (a - 3, b - 3), (a - 4, b - 4), (a - 4, b - 5), (a - 5, b - 6))):
            if 0 <= y:
                p.ponto("frente", x, y, verde)
        for x, y in ((a - 2, b - 4), (a - 5, b - 3), (a - 3, b - 6), (a - 6, b - 5)):
            if 0 <= y:
                p.ponto("frente", x, y, ramo), p.ponto("frente", x, y - 1, tom(ramo, .25)) if y else None
        k.c["corpo"].ponto("frente", w - 2, 4, ramo), k.c["corpo"].ponto("frente", w - 2, 5, verde)


def xadrez_no_pescoco(k, cor=PRETO, claro=BRANCO):
    """Khăn rằn: o lenço xadrez do delta, com as duas pontas para a frente."""
    w, _, d = k.tronco
    q = k.volta("xadrez", k.tronco[1] - 2, 2, .8)
    quadro = lambda x, y: cor if (x // 1 + y) % 2 else claro
    for f in FACES:
        a, b = q.medida(f)
        for x in range(a):
            for y in range(b):
                q.ponto(f, x, y, quadro(x, y))
    cortar(q, "baixo", 0, 0, w - 1, d - 1), cortar(q, "cima", 1, 1, w - 2, d - 2)
    for s in (-1, 1):
        o = k.osso("xadrez_ponta%d" % s, "body", (2.5 * s, k.topo - 1.5, -d / 2 - 1))
        alto = 6 if not k.menor else 4
        p = k.caixa(o, (2.5 * s - 1, k.topo - 1.5 - alto, -d / 2 - 1.5), (2, alto, 1), "xadrez_ponta%d" % s, .02)
        for f in FACES:
            a, b = p.medida(f)
            for x in range(a):
                for y in range(b):
                    p.ponto(f, x, y, quadro(x, y))
        k.balanca(o, "x", 2.2, .06, s, passo=8, vento=5)


CONE, CONE_MENOR = ((16, 27), (13, 28), (10, 29), (7, 30), (4, 31)), ((14, 27), (11, 28), (8, 29), (5, 30))


def chapeu_de_folha(k, cor=PALHA, fita=None, voltas=None, folga=0):
    """Nón lá: o cone de folha de palmeira, com a fita no queixo."""
    if folga:
        o = chapeu_grande(k, folga)
        chapeu_conico(k, cor, None, voltas or CONE, o)
    else:
        chapeu_conico(k, cor, fita, voltas or (CONE if not k.menor else CONE_MENOR))
    for nome, q in k.caixas.items():                                                 # as varetas do cone, por cima da folha
        if nome.startswith("cone") and nome != "cone_ponta":
            a, _ = q.medida("cima")
            for i in range(0, a, 3):
                for u, v in ((i, 0), (i, a - 1), (0, i), (a - 1, i)):
                    q.ponto("cima", u, v, tom(cor, -.16))


def capacete(k, cor=JADE, faixa=CREME):
    """O capacete da motoneta: metade da cidade anda de moto, e de capacete."""
    q = k.caixa("hat", (-4, 29, -4), (8, 4, 8), "capacete", .75).pintar(cor, "liso").linha(-1, tom(cor, -.3))
    cortar(q, "baixo", 0, 0, 7, 7)
    q.coluna("frente", 3, faixa), q.coluna("frente", 4, faixa), q.coluna("tras", 3, faixa), q.coluna("tras", 4, faixa)
    for v in range(8):
        q.ponto("cima", 3, v, faixa), q.ponto("cima", 4, v, faixa)
    for u, v in ((0, 0), (7, 0), (0, 7), (7, 7)):
        q.ponto("cima", u, v, tom(cor, -.25))
    k.caixa("hat", (-4, 28.8, -6), (8, 1, 2), "capacete_aba", .1).pintar(tom(cor, -.35), "liso")
    for s in (-1, 1):
        k.caixa("head", (4 * s - .5, 23.4, -.6), (1, 5, 1), "capacete_fita%d" % s, -.12).pintar("#2A2A30", "couro")


# ---------------------------------------------------------------- o que se leva

SEDA = {"vermelha": "#D9402F", "amarela": "#F0B83A", "jade": "#3FAE92", "rosa": "#E9839E", "lilas": "#9A72BE", "azul": "#4A86C4"}


def lanterna(k, cor="vermelha", lado=1, jeito="balao"):
    """A lanterna de seda do porto, pendurada numa vareta. jeito: balao, alho (a comprida) ou carpa (a das crianças)."""
    osso, x, z, y = na_mao(k, lado)
    c = SEDA[cor]
    k.caixa(osso, (x - .5, y - .4, z - 6.6), (1, 1, 8), "lanterna_vara", -.12).pintar("#9A6A3C", "madeira")
    o = k.osso("lanterna_mao", osso, (x, y, z - 6))
    k.caixa(o, (x - .5, y - 1.6, z - 6.5), (1, 2, 1), "lanterna_fio", -.36).pintar("#5A3A2A", "couro")
    if jeito == "carpa":                                                             # de papel: corpo, rabo e barbatana
        q = k.caixa(o, (x - 1.5, y - 5.4, z - 9), (3, 4, 6), "carpa", .05).pintar(c, "pano")
        for f, frente in (("direita", 1), ("esquerda", 0)):
            for u in range(6):
                for v in range(4):
                    if (u + v) % 2 and 0 < v < 3:
                        q.ponto(f, u, v, tom(c, .28))
            olho = 0 if f == "direita" else 5
            q.ponto(f, olho, 1, BRANCO), q.ponto(f, abs(olho - 1), 1, PRETO)
        q.linha(0, OURO), q.linha(-1, tom(c, -.25))
        k.caixa(o, (x - .5, y - 6.4, z - 3), (1, 6, 2), "carpa_rabo", .02).pintar(OURO, "pano").linha(2, tom(OURO, -.25)).linha(3, tom(OURO, -.25))
        k.caixa(o, (x - .5, y - 1.6, z - 7.4), (1, 1, 3), "carpa_costas", .02).pintar(OURO, "pano")
        fundo, meio = y - 6.4, z - 6.5
    else:
        larg, alto = (5, 4) if jeito == "balao" else (4, 6)
        q = k.caixa(o, (x - larg / 2, y - 2.4 - alto, z - 6 - larg / 2), (larg, alto, larg), "lanterna", .1).pintar(c, "pano")
        for f in LADOS:
            for u in range(0, larg, 2):
                q.coluna(f, u, tom(c, -.16))
            q.linha(0, tom(c, .22), f), q.linha(-1, tom(c, -.22), f)
        k.caixa(o, (x - larg / 2 + 1, y - 2.6, z - 5 - larg / 2), (larg - 2, 1, larg - 2), "lanterna_topo", .12).pintar(OURO, "liso")
        k.caixa(o, (x - larg / 2 + 1, y - 3.2 - alto, z - 5 - larg / 2), (larg - 2, 1, larg - 2), "lanterna_base", .12).pintar(OURO, "liso")
        fundo, meio = y - 3.2 - alto, z - 6.5
    f = k.caixa(o, (x - .5, fundo - 3, meio), (1, 3, 1), "lanterna_franja", .06).pintar(tom(OURO, -.05), "pano").linha(0, tom(c, -.2))
    f.franja("frente", sorte=1, maximo=1)
    k.balanca(o, "x", 4, .06, passo=12), k.balanca(o, "z", 3, .05, 1.2)


def vara_de_cestos(k, cargas=(("#D8C07A", "#CDB068", "#E2CE92"), ("#5E9A3E", "#7FB04A", "#4E8636")), lado=-1):
    """Quang gánh: a vara de bambu no ombro e um cesto em cada ponta, pendurado por quatro fios."""
    x = lado * (k.tronco[0] / 2 + 1.4)
    o = k.osso("costas_vara", "body", (x, k.topo, 0))
    k.caixa(o, (x - .5, k.topo + .1, -12), (1, 1, 24), "vara", .06).pintar("#C8A85A", "madeira")
    for i, z in enumerate((-13.5, 7.5)):
        p = k.osso("costas_cesto%d" % i, o, (x, k.topo + .5, z + 3))
        for a, b in ((0, 0), (5, 0), (0, 5), (5, 5)):
            k.caixa(p, (x - 3 + a, k.topo - 8, z + b), (1, 8, 1), "cesto_fio%d_%d%d" % (i, a, b), -.36).pintar("#B08A4E", "palha")
        k.caixa(p, (x - 1, k.topo - .4, z + 2), (2, 1, 2), "cesto_no%d" % i, .02).pintar("#B08A4E", "palha")
        R.cesto(k, p, x - 3, k.topo - 10, z, 6, 3, 6, "#C09A58", "cesto_v%d" % i)
        for j, c in enumerate(cargas[i]):
            k.caixa(p, (x - 2.4 + 1.4 * (j % 2) * 2, k.topo - 7.6, z + .6 + 1.3 * j), (2, 2, 2), "no_cesto_v%d_%d" % (i, j)).pintar(c, "palha")
        k.balanca(p, "x", 3, .06, i, passo=8)


def remo(k, lado=-1):
    """O remo da barca do rio, de pá comprida."""
    osso, x, z, _ = na_mao(k, lado)
    k.caixa(osso, (x - .5, 6, z - 1.7), (1, 20, 1), "remo", .02).pintar("#A8743E", "madeira")
    q = k.caixa(osso, (x - 1.5, 0, z - 1.7), (3, 7, 1), "remo_pa", -.06).pintar("#8E5E32", "madeira").linha(0, "#A8743E").linha(4, OURO)
    for f in ("frente", "tras"):
        q.ponto(f, 0, 6, None), q.ponto(f, 2, 6, None)
    for u in (0, 2):
        q.ponto("baixo", u, 0, None)
    k.caixa(osso, (x - 1.5, 25.6, z - 1.7), (3, 1, 1), "remo_punho", .02).pintar("#8E5E32", "madeira")


def cafe_de_filtro(k, lado=1):
    """O copo com leite condensado no fundo e o filtro de lata em cima, pingando. Ninguém tem pressa."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - 2, y - .8, z - 4.6), (4, 1, 4), "pires", .1).pintar(BRANCO, "liso").linha(-1, ANIL)
    k.caixa(osso, (x - 1, y + .3, z - 3.6), (2, 4, 2), "copo", .1).pintar("#4A2A1C", "liso").linha(-1, "#F2E4C4").linha(-2, "#A8764A")
    k.caixa(osso, (x - 1.5, y + 4.3, z - 4.1), (3, 1, 3), "filtro_aba", .05).pintar("#B9C2CA", "metal")
    k.caixa(osso, (x - 1, y + 5.3, z - 3.6), (2, 2, 2), "filtro", .06).pintar("#C9D2DA", "metal").linha(-1, "#97A2AC")
    k.caixa(osso, (x - .5, y + 7.3, z - 3.1), (1, 1, 1), "filtro_pega", -.1).pintar("#97A2AC", "metal")


def bichinho_de_massa(k, lado=1):
    """Tò he: um galinho de massa de arroz colorida, na ponta do palito."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - .5, y - 1, z - 2.5), (1, 6, 1), "palito", -.28).pintar("#D9B47A", "madeira")
    q = k.caixa(osso, (x - 1, y + 4.4, z - 4), (2, 2, 4), "massa_corpo", .1).pintar("#E8622E", "liso")
    for f in ("direita", "esquerda"):
        q.ponto(f, 1, 1, OURO), q.ponto(f, 2, 1, OURO), q.ponto(f, 2, 0, JADE)
    c = k.caixa(osso, (x - 1, y + 6.2, z - 5), (2, 2, 2), "massa_cabeca", .02).pintar(OURO, "liso")
    c.ponto("direita", 0, 0, PRETO), c.ponto("esquerda", 1, 0, PRETO)
    k.caixa(osso, (x - .5, y + 6.4, z - 6), (1, 1, 1), "massa_bico", -.08).pintar("#E88A2E", "liso")
    k.caixa(osso, (x - .5, y + 8.2, z - 4.8), (1, 1, 2), "massa_crista", .04).pintar("#D9342E", "liso")
    k.caixa(osso, (x - .5, y + 5.6, z - .4), (1, 3, 1), "massa_cauda0", .12).pintar(JADE, "liso")
    k.caixa(osso, (x - .5, y + 5.2, z + .7), (1, 2, 1), "massa_cauda1", .1).pintar(LILAS, "liso")


def gravura(k, lado=1):
    """A folha recém-impressa: uma carpa e um lótus, no papel que brilha de concha moída."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 3, y - 6, z - 1.9), (6, 9, 1), "gravura", -.05).pintar("#F2DDA0", "linho")
    for f in ("frente", "tras"):
        q.desenho(f, 0, 0, ["......", "..rr..", ".rpr..", "..vv..", "......", ".tttt.", "tottkk", ".tttt.", "......"],
                  {"r": ROSA, "p": "#F6C4D0", "v": FOLHA, "t": "#D9542E", "o": PRETO, "k": "#8E2E1E"})


def matriz(k, lado=-1):
    """O bloco de madeira entalhado que faz a gravura."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 1, y - 2.4, z - 3.4), (2, 4, 3), "matriz", .1).pintar(MADEIRA, "madeira")
    for f in ("direita", "esquerda"):
        q.desenho(f, 0, 0, [".a.", "aa.", ".aa", ".a."], {"a": "#C99A5C"})


def peneira(k, lado=1):
    """A peneira redonda de bambu, ainda com a ponta da última tira."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 4, y - 5, z - 2), (8, 8, 1), "peneira", .02).pintar("#D9BE86", "palha")
    for f in ("frente", "tras"):
        for u in range(8):
            for v in range(8):
                r = math.hypot(u - 3.5, v - 3.5)
                if r > 4.1:
                    q.ponto(f, u, v, None)
                elif r > 3.1:
                    q.ponto(f, u, v, "#9A6A3C")
                else:
                    q.ponto(f, u, v, tom("#D9BE86", .1 if (u // 1 + v) % 2 else -.16))
    for f in ("cima", "baixo"):
        for u in (0, 1, 6, 7):
            q.ponto(f, u, 0, None)
    for f in ("direita", "esquerda"):
        for v in (0, 1, 6, 7):
            q.ponto(f, 0, v, None)


def libelula(k, lado=1):
    """A libélula de bambu que se equilibra pelo bico na ponta do dedo."""
    osso, x, z, y = na_mao(k, lado)
    o = k.osso("libelula", osso, (x, y + 1, z - 2.4))
    k.caixa(o, (x - .5, y + .6, z - 3), (1, 1, 6), "libelula_corpo", -.1).pintar(JADE, "liso").linha(0, tom(JADE, .2), passo=2)
    k.caixa(o, (x - .5, y + .5, z - 3.9), (1, 1, 1), "libelula_cabeca", .2).pintar("#D9402F", "liso")
    for i, (dz, c) in enumerate(((-2.4, OURO), (-.8, "#F2D06A"))):
        q = k.caixa(o, (x - 4.5, y + 1.3, z + dz), (9, 1, 1), "libelula_asa%d" % i, -.22).pintar(c, "liso")
        for f in ("cima", "frente", "tras", "baixo"):
            q.ponto(f, 0, 0, "#D9402F"), q.ponto(f, 8, 0, "#D9402F"), q.ponto(f, 4, 0, JADE)
    k.balanca(o, "z", 9, .09), k.balanca(o, "y", 14, .05, .8)


def pipa(k, cor="#4A86C4", outra=OURO):
    """A pipa de flauta: grande, redonda nas pontas, nas costas de quem espera o vento."""
    o = nas_costas(k, "pipa")
    d = k.tronco[2] / 2
    larg = 14 if k.menor else 18
    q = k.caixa(o, (-larg / 2, k.topo - 5, d + 1.2), (larg, 6, 1), "pipa", -.08).pintar(cor, "pano")
    for f in ("frente", "tras"):
        for u in range(larg):
            t = abs(u - (larg - 1) / 2) / (larg / 2)
            for v in range(6):
                if (v - 5 * (1 - .5 * t)) > .4 or v < 2.2 * t * t:
                    q.ponto(f, u, v, None)
        m = larg // 2
        for u in range(2, larg - 2):
            q.ponto(f, u, 2, outra) if u % 3 else None
        for v in range(6):
            q.ponto(f, m, v, MADEIRA), q.ponto(f, m - 1, v, MADEIRA)
    for f in ("cima", "baixo", "direita", "esquerda"):
        a, b = q.medida(f)
        for u in range(a):
            for v in range(b):
                if f in ("direita", "esquerda") or f == "baixo" and abs(u - a // 2) > 2 or f == "cima" and abs(u - a // 2) > 5:
                    q.ponto(f, u, v, None)
    for i, s in enumerate((-1, 1)):                                                  # as duas fitas do rabo
        r = k.osso("pipa_fita%d" % i, o, (s, k.topo - 5, d + 1.7))
        k.caixa(r, (s - .5, k.topo - 13, d + 1.2), (1, 8, 1), "pipa_fita%d" % i, -.12).pintar(outra if s > 0 else "#D9402F", "pano")
        k.balanca(r, "z", 5, .07, i, vento=4)
    k.caixa(o, (-3, k.topo + .6, d + 1), (6, 1, 1), "pipa_flauta", .1).pintar("#C8A85A", "madeira").linha(0, "#8E6A32", passo=2)


def marmitas(k, lado=1):
    """A entrega: a marmita de três andares, com a alça de arame."""
    osso, x, z, y = na_mao(k, lado)
    o = k.osso("marmitas", osso, (x, y, z + 2))
    for i, c in enumerate(("#C9D2DA", "#B9C4CE", "#C9D2DA")):
        k.caixa(o, (x - 2, y - 8 + 2 * i, z), (4, 2, 4), "marmita%d" % i, .05 + .06 * (i % 2)).pintar(c, "metal").linha(-1, "#8E9AA6")
    k.caixa(o, (x - 2, y - 2, z), (4, 1, 4), "marmita_tampa", .12).pintar(TELHA, "liso")
    a = k.caixa(o, (x - 2, y - 1, z + 2), (4, 2, 0), "marmita_alca")
    a.desenho("frente", 0, 0, [".aa.", "a..a"], {"a": "#6A7480"})
    k.balanca(o, "x", 4, .07, passo=12)


def lotus_na_mao(k, lado=1):
    """Três lótus fechados, colhidos de manhã no lago."""
    osso, x, z, y = na_mao(k, lado)
    for i, (dx, dz, alto) in enumerate(((-1, -1.6, 6), (.4, -2.4, 8), (1, -1, 5))):
        k.caixa(osso, (x + dx - .5, y - 3, z + dz - .5), (1, alto + 3, 1), "lotus_cabo%d" % i, -.3).pintar(FOLHA, "liso")
        k.caixa(osso, (x + dx - 1, y + alto - .2, z + dz - 1), (2, 2, 2), "lotus%d" % i, .02).pintar(ROSA, "pano").linha(-1, "#F7D3DC")
        k.caixa(osso, (x + dx - .5, y + alto + 1.8, z + dz - .5), (1, 1, 1), "lotus_ponta%d" % i, .06).pintar(tom(ROSA, -.12), "pano")


# ---------------------------------------------------------------- a gente

GENTE = [
    # a dona da casa-tubo, que recebe quem chega
    dict(idade="adulta", pele="clara", olho="castanho", cabelo=("coque", "preto"), roupa=[(tunica_de_festa, JADE, BRANCO, "#F6E3A0", "#1E6E5E")], leva=[(lanterna, "amarela")]),
    # o plantador de arroz
    dict(idade="adulto", largo=1, pele="morena", olho="preto", cabelo=("curto", "preto"), roupa=[(blusa_de_bolso, "#7A5A40", PRETO, "dobrada", 3)], cabeca=(chapeu_de_folha, PALHA, "#7A5A40"), leva=[(vara_de_cestos,)]),
    # a barqueira
    dict(idade="moca", pele="oliva", olho="castanho", cabelo=("tranca", "preto", ROSA), roupa=[(blusa_de_bolso, LILAS, PRETO), (xadrez_no_pescoco,), ("sandalias", "#5A3A2A")], cabeca=(chapeu_de_folha, "#E8D4A0", LILAS), leva=[(remo,)]),
    # o moço do café
    dict(idade="moco", pele="dourada", olho="castanho", cabelo=("topete", "preto"), roupa=[("camisa", BRANCO, "dobrada", "#D8D2C2", ANIL), ("calca", ANIL, 0), ("avental", TERRA, OURO, 6, True)], leva=[(cafe_de_filtro,)]),
    # a lanterneira
    dict(idade="velha", pele="areia", olho="castanho", cabelo=("coque", "cinza"), oculos="#C89A4A", roupa=[(blusa_de_bolso, VINHO, PRETO), ("sandalias", "#3A2C28")], leva=[(lanterna, "azul", 1, "alho"), ("ferramenta", MADEIRA, "#C8A85A", "pincel")]),
    # o gravador
    dict(idade="velho", pele="canela", olho="preto", cabelo=("curto", "branco"), barba=("cavanhaque", "branco"), roupa=[(blusa_de_bolso, "#8E8272", "#5A5048"), ("sandalias", "#3A2C28")], leva=[(gravura,), (matriz,)]),
    # a trançadora de bambu
    dict(idade="adulta", pele="parda", olho="preto", cabelo=("rabo", "preto", AMARELO), roupa=[(blusa_de_bolso, "#3E7A6A", PRETO, "dobrada"), ("sandalias", "#6E4A2E")], leva=[(peneira,)]),
    # o modelador de massa de arroz
    dict(idade="adulto", pele="porcelana", olho="castanho", cabelo=("liso", "preto"), barba=("bigode", "preto"), roupa=[("camisa", AMARELO, "curta", "#C8902E", "#C8902E"), ("calca", "#5A5A66", 0), ("avental", BRANCO, TELHA, 6)], leva=[(bichinho_de_massa,)]),
    # as crianças: a da carpa acesa, a da libélula e a da pipa de flauta
    dict(idade="crianca", pele="clara", olho="castanho", cabelo=("coques", "preto", OURO), roupa=[(tunica_de_festa, ROSA, BRANCO)], leva=[(lanterna, "vermelha", 1, "carpa")]),
    dict(idade="crianca", pele="morena", olho="preto", cabelo=("curto", "preto"), roupa=[("camisa", BRANCO, "curta", ANIL, ANIL), ("calca", ANIL, 4), ("sandalias", "#D9402F")], leva=[(libelula,)]),
    dict(idade="crianca", pele="cobre", olho="castanho", cabelo=("rabo", "preto", TELHA), roupa=[("camisa", "#E8823A", "curta", BRANCO, BRANCO), ("calca", "#4A5A3E", 3), ("sandalias", "#4A86C4")], leva=[(pipa,)]),
    # a moça da entrega, de capacete
    dict(idade="moca", pele="canela", olho="castanho", cabelo=("rabo", "preto", BRANCO), roupa=[("camisa", TELHA, "longa", CREME, CREME), ("calca", "#3E5A86", 0)], cabeca=(capacete, JADE, CREME), leva=[(marmitas,)]),
]

APRENDIZ = [
    dict(idade="moca", pele="dourada", olho="castanho", cabelo=("tranca", "preto", JADE), roupa=[(blusa_de_bolso, "#8E8468", "#4A443C"), ("sandalias", "#5A3A2A")], lenco="#F0B83A", grande=(chapeu_de_folha, "#CDB478", None, None),
        festa=[(tunica_de_festa, "#D9542E", BRANCO, "#F8DC8A", "#8E2E1E")], cabeca=(chapeu_de_folha, "#EBD8A4", "#D9542E", CONE_MENOR), pena=("#2F9A84", "#F2C84A", 1, 32, 4)),
    dict(idade="moco", pele="morena", olho="preto", cabelo=("curto", "preto"), roupa=[(blusa_de_bolso, "#5E6A5E", "#3E3A38", "dobrada", 2), ("sandalias", "#5A3A2A")], lenco="#F0B83A", grande=(chapeu_de_folha, "#C6AA6C", None, None),
        festa=[(tunica_de_festa, ANIL, BRANCO, "#F2C84A", "#1C3E66")], cabeca=(chapeu_de_folha, "#EBD8A4", ANIL, CONE_MENOR), pena=("#D8433A", "#F2C84A", -1, 32, 4)),
]


# ---------------------------------------------------------------- o prato

def prato():
    """Phở: a tigela branca de risco azul, o caldo claro, o macarrão de arroz, a carne fina, as folhas, o limão e a pimenta."""
    i, louca, fio = Item("pho"), "#E9EDF0", "#F0E8D6"
    i.telha(16, 28.4, 10, 3.2, tom(louca, -.2), "liso", boca=.9), i.telha(16, 22, 21, 11.2, louca, "liso", boca=1.3, barriga=.16)
    i.cano([(5.8, 21.6), (11, 24), (16, 24.6), (21, 24), (26.2, 21.6)], .75, "#3E6EA8", "liso", borda=False)     # o risco azul da louça
    i.bola(16, 16.6, 14, 5.4, "#EFF1F2", "liso"), i.bola(16, 16.4, 12.2, 4.2, "#C98A3E", "liso", borda=False, chato=.4)
    for a in (((6.4, 17), (11, 13.8), (16.6, 17.8)), ((7.4, 19), (13, 15.8), (20, 19.6)), ((9, 14.6), (14, 12.8), (19, 15.6)), ((6.8, 15.4), (12, 18.4), (18, 14.6))):
        i.cano(list(a), 1, fio, "liso", borda="#B49A72")
    for x, y, g in ((20.6, 14.2, -.25), (23.6, 16.6, .2)):                                                       # a carne cortada fininha
        i.bola(x, y, 3.6, 2, "#A8574A", "liso", giro=g * 57, borda="#6E2E28"), i.linha(int(x - 2), int(y), int(x + 1), int(y - 1), "#D9A08E")
    for x, y, g in ((10.4, 12.4, -30), (14.2, 10.8, 10), (12.4, 14.6, 40)):                                      # o manjericão
        i.bola(x, y, 3, 1.5, "#4E9A3E", "liso", giro=g, borda="#2A5E26"), i.linha(int(x - 1), int(y), int(x + 1), int(y), "#9AD07A")
    for x, y in ((18, 18.6), (15, 19.4), (22, 19)):                                                               # a cebolinha
        i.bola(x, y, 1.2, .9, "#8ED05A", "liso", borda="#3E7A2A")
    i.placa([(22.4, 11.4), (28.4, 8.4), (29, 12.4), (25.4, 14.4)], "#8CC63E", "liso", chanfro=.8), i.linha(24, 11, 27, 10, "#DDF0A0"), i.linha(24, 12, 27, 12, "#DDF0A0")   # o gomo de limão
    i.cano([(16.6, 12.4), (19, 10.6), (21.4, 10.8)], lambda s: 1.1 - .5 * s, "#D8342A", "liso", borda="#7E1A16")   # a pimenta
    for x0, a in ((9.4, 8), (17.4, 7.2)):                                                                        # a fumaça
        i.cano([(x0, a), (x0 + 1.2, a - 2), (x0 - .4, a - 4), (x0 + .8, a - 6.2)], lambda s: .75 - .45 * s, "#F2F5EC", "liso", borda="#A9B3A0", k=.2)
    return i


# ---------------------------------------------------------------- a parede da loja (128 por 128; o meio fica livre para quem vende)

def lanterna_na_parede(t, x, y, cor, w=11, h=11, acesa=False):
    """A lanterna de seda, com os gomos e a franja."""
    tm = loja.tom
    if acesa:
        t.sombra(x - 9, y - 9, w + 18, h + 18, lambda i, j: int(max(0, 88 - 9 * math.hypot(i - w / 2 - 9, j - h / 2 - 9))), (255, 214, 130))
    m = x + w // 2
    t.ret(m, y - 5, 1, 4, "#5A3A2A"), t.ret(m - 2, y - 2, 5, 2, "#E8B23C")
    for j in range(h):
        k = abs(j - (h - 1) / 2) / (h / 2)
        r = max(2, round(w / 2 * math.sqrt(max(0, 1 - k ** 2.4)) + .2))
        for i in range(-r, r + 1):
            luz = .38 if acesa else .12
            t.ponto(m + i, y + j, tm(cor, luz - .34 * (abs(i) / (r + .01)) ** 2 - (.12 if i % 3 == 2 else 0)))
    t.ret(m - 2, y + h, 5, 2, "#E8B23C"), t.ret(m, y + h + 2, 1, 6, "#E8B23C"), t.ret(m - 1, y + h + 3, 1, 4, "#C08A2A"), t.ret(m + 1, y + h + 3, 1, 4, "#C08A2A")


def rio_do_porto(t, x0, x1, y0, y1, noite=False):
    """O que se vê pela porta aberta: a outra margem do porto, amarela, o rio e uma barca."""
    tm = loja.tom
    k = -.5 if noite else 0
    ceu, longe = ("#1A2748", "#3A5078") if noite else ("#8FD0E8", "#E6F2E4")
    agua = "#24466A" if noite else "#5AA8B4"
    meio = y0 + (y1 - y0) * 5 // 9
    for y in range(y0, meio):
        a = (y - y0) / max(1, meio - y0)
        t.ret(x0, y, x1 - x0, 1, tuple(round(p + (q - p) * a) for p, q in zip(loja.rgb(ceu), loja.rgb(longe))))
    x = x0
    for i, (w, h, c) in enumerate(((11, 17, "#EDB94A"), (9, 21, "#E0A43C"), (12, 15, "#F0C766"), (10, 19, "#E4AE48"), (13, 16, "#EDB94A"))):
        if x >= x1:
            break
        w = min(w, x1 - x)
        topo = meio - h
        t.ret(x, topo, w, h, tm(c, k)), t.ret(x, topo, 1, h, tm(c, k - .25))
        t.ret(x - (i > 0), topo - 3, w + 1, 3, tm("#A8503A", k)), t.ret(x - (i > 0), topo - 3, w + 1, 1, tm("#C87A5A", k))
        for a in range(x + 2, x + w - 3, 5):
            t.ret(a, topo + 4, 3, 4, "#FFD98A" if noite else "#4E7E7A"), t.ret(a, topo + 11, 3, h - 11, "#F2B85A" if noite else "#5A3A2A")
        x += w
    for y in range(meio, y1):
        t.ret(x0, y, x1 - x0, 1, tm(agua, .12 - .3 * (y - meio) / (y1 - meio)))
    for i in range((x1 - x0) * (y1 - meio) // 34):
        a, b = x0 + (i * 17) % max(1, x1 - x0 - 4), meio + 2 + (i * 7) % max(1, y1 - meio - 3)
        t.ret(a, b, 3, 1, "#F2C46A" if noite and i % 2 else tm(agua, .3))
    bx, by = (x0 + x1) // 2 - 9, meio + (y1 - meio) // 2                             # a barca, de proa levantada
    t.poli([(bx, by), (bx + 3, by + 4), (bx + 16, by + 4), (bx + 20, by - 1), (bx + 15, by + 1), (bx + 4, by + 1)], tm("#7A4A2E", k * .7), tm("#3E2418", k * .5))
    t.ret(bx + 7, by - 4, 7, 4, tm("#C8A45A", k * .6)), t.ret(bx + 7, by - 5, 7, 1, tm("#8E6A32", k * .6))


def estante(t, x, y, w, k=0):
    tm = loja.tom
    t.ret(x, y, w, 3, tm("#5E3826", k)), t.ret(x, y, w, 1, tm("#8E5A3A", k)), t.sombra(x, y + 3, w, 3, 60)


def parede():
    """A loja da casa-tubo: madeira escura, parede amarela, as lanternas no alto e a porta de trás aberta para o rio."""
    tm = loja.tom
    t = loja.Tela()
    loja.reboco(t, AMARELO, 0, 100, semente=7, forca=.05)
    for x0, y0, w in ((4, 70, 9), (112, 34, 12), (24, 88, 7)):                       # o amarelo velho, gasto da chuva
        for i in range(w):
            t.ret(x0 + i, y0 + (i * 5) % 4, 1, 3 + (i * 3) % 5, tm(AMARELO, .16))
    # a porta de trás, com o porto do outro lado
    t.ret(36, 22, 56, 82, "#4A2A1E"), rio_do_porto(t, 40, 88, 26, 104)
    for x in (36, 88):
        t.ret(x, 22, 4, 82, "#5E3826"), t.ret(x, 22, 1, 82, "#8E5A3A")
    t.ret(34, 19, 60, 5, "#5E3826"), t.ret(34, 19, 60, 1, "#8E5A3A"), t.ret(34, 23, 60, 1, "#3A2016")
    for x in range(40, 88, 6):                                                       # a grade de cima
        t.ret(x, 24, 1, 6, "#5E3826")
    t.ret(40, 30, 48, 2, "#5E3826")
    # a viga e as lanternas
    t.ret(0, 0, loja.L, 6, "#4A2A1E"), t.ret(0, 5, loja.L, 1, "#2E1810")
    for x in range(3, loja.L, 14):
        t.ret(x, 0, 5, 10, "#5E3826"), t.ret(x, 0, 1, 10, "#8E5A3A"), t.ret(x, 9, 5, 1, "#2E1810")
    for x, y, c, w, h in ((8, 14, SEDA["vermelha"], 13, 12), (25, 11, SEDA["azul"], 9, 14), (94, 12, SEDA["rosa"], 11, 11), (111, 15, SEDA["jade"], 13, 12)):
        lanterna_na_parede(t, x, y, c, w, h)
    # à esquerda: os rolos de seda e as tigelas
    estante(t, 0, 62, 33), estante(t, 0, 84, 33)
    for i, c in enumerate(("#D9402F", "#F0B83A", "#3FAE92", "#E9839E", "#9A72BE")):
        t.ret(2 + i * 6, 50, 5, 12, c), t.ret(2 + i * 6, 50, 1, 12, tm(c, .25)), t.ret(6 + i * 6, 50, 1, 12, tm(c, -.3)), t.oval(2 + i * 6, 48, 6 + i * 6, 51, tm(c, .3), tm(c, -.3))
    for i in range(3):
        for j in range(2 if i != 1 else 3):
            a, b = 2 + i * 10, 79 - j * 4
            t.ret(a, b, 9, 5, "#EFF1F2"), t.ret(a, b + 2, 9, 1, "#3E6EA8"), t.ret(a, b + 4, 1, 1, tm(AMARELO, -.2)), t.ret(a + 8, b + 4, 1, 1, tm(AMARELO, -.2)), t.ret(a, b, 9, 1, "#FFFFFF")
    # à direita: as gravuras e os chapéus empilhados
    for x, y, c in ((96, 38, "#D9542E"), (112, 38, "#2F9A84")):
        t.ret(x, y, 13, 18, "#3A2016"), t.ret(x + 1, y + 1, 11, 16, "#F2DDA0")
        t.oval(x + 3, y + 9, x + 9, y + 13, c, tm(c, -.4)), t.ponto(x + 4, y + 10, "#2E2B34")
        t.poli([(x + 9, y + 11), (x + 11, y + 9), (x + 11, y + 13)], tm(c, -.2)), t.ret(x + 5, y + 3, 3, 3, ROSA), t.ret(x + 6, y + 6, 1, 2, FOLHA)
    estante(t, 95, 84, 33)
    for i in range(4):                                                               # os chapéus de folha, um dentro do outro
        b = 82 - i * 4
        t.poli([(97, b), (111, b - 11), (125, b)], tm("#E2CB92", -.04 * (i % 2)), "#9A7A42")
        t.linha([(104, b - 1), (111, b - 10)], "#C8AC6C"), t.linha([(118, b - 1), (111, b - 10)], "#C8AC6C")
    # o chão de tijolo, os cestos e o vaso de lótus
    for y in range(104, 128, 8):
        for x in range(-6, loja.L, 12):
            c = tm("#B06A4A", ((x * 5 + y * 3) % 7 - 3) * .03)
            a = x + (6 if (y // 8) % 2 else 0)
            t.ret(a, y, 12, 8, c), t.ret(a, y, 12, 1, tm(c, .16)), t.ret(a, y + 7, 12, 1, tm(c, -.34)), t.ret(a + 11, y, 1, 8, tm(c, -.34))
    t.sombra(0, 104, loja.L, 4, 60)
    for x, cor, graos in ((2, "#C09A58", "#F3EAD2"), (17, "#B08A4A", "#C8492F")):
        t.oval(x, 98, x + 14, 106, graos, "#6E4A24"), t.poli([(x, 102), (x + 14, 102), (x + 12, 116), (x + 2, 116)], cor, "#6E4A24")
        for i in range(x + 2, x + 13, 3):
            t.linha([(i, 104), (i, 114)], tm(cor, -.2))
    t.poli([(100, 98), (122, 98), (119, 118), (103, 118)], "#3E6EA8", "#223E66"), t.ret(100, 96, 23, 3, "#5A8AC4"), t.ret(102, 106, 19, 2, "#E9EDF0")
    for x, y, h in ((105, 88, 9), (112, 84, 13), (118, 89, 8)):
        t.ret(x, y, 1, h, FOLHA), t.oval(x - 3, y - 6, x + 3, y, ROSA, tm(ROSA, -.35)), t.ret(x, y - 5, 1, 4, "#F7D3DC")
    t.oval(101, 91, 110, 95, FOLHA, tm(FOLHA, -.4))
    return t


def parede_de_noite():
    """De noite, da rua: a parede amarela, a veneziana verde e a lanterna acesa em cada canto."""
    tm = loja.tom

    def fora(t):
        loja.reboco(t, AMARELO, semente=11, forca=.05)
        for x in range(0, loja.L, 8):                                                # a beira do telhado, de telha capa e canal
            t.ret(x, 0, 8, 9, tm("#9A4632", ((x * 3) % 5 - 2) * .05)), t.ret(x + 1, 0, 2, 9, tm("#C06A4E", .05)), t.ret(x + 7, 0, 1, 9, "#5E2A1E")
            t.oval(x, 6, x + 7, 12, "#A8503A", "#5E2A1E")
        t.ret(0, 112, loja.L, 16, "#7E7A76")
        for x in range(0, loja.L, 14):
            t.ret(x, 112, 13, 7, tm("#8E8A84", ((x * 3) % 5 - 2) * .05)), t.ret(x - 7, 120, 13, 8, tm("#86827C", ((x * 7) % 5 - 2) * .05))

    def folha(t, x, y, w, h, lado):
        c = "#3E7E72"
        t.caixa(x, y, w, h, c)
        for j in range(y + 3, y + h - 3, 3):
            if abs(j - (y + h // 2)) > 2:
                t.ret(x + 3, j, w - 6, 2, tm(c, -.3)), t.ret(x + 3, j, w - 6, 1, tm(c, .14))
        t.ret(x + 2, y + h // 2 - 1, w - 4, 3, c)

    def dentro(t, x, y, w, h):
        t.ret(x, y, w, 4, "#5E3826")
        lanterna_na_parede(t, x + 6, y + 10, SEDA["vermelha"], 11, 11, True)
        lanterna_na_parede(t, x + w // 2 - 4, y + 8, SEDA["amarela"], 9, 13, True)
        lanterna_na_parede(t, x + w - 18, y + 10, SEDA["jade"], 11, 11, True)
        estante(t, x, y + h - 13, w)
        for i in range(5):
            t.ret(x + 4 + i * (w - 12) // 4, y + h - 19, 9, 6, "#EFF1F2"), t.ret(x + 4 + i * (w - 12) // 4, y + h - 17, 9, 1, "#3E6EA8")

    t = loja.janela(JADE, fora, "#5E3826", semente=17, folha=folha, dentro=dentro)
    lanterna_na_parede(t, 4, 18, SEDA["rosa"], 13, 12, True), lanterna_na_parede(t, 110, 18, SEDA["azul"], 13, 12, True)
    return t
