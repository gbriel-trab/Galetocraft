"""Os quéchuas da serra de Cusco, hoje: lã tingida em casa, gorro de orelhas, saia rodada de barra bordada e o manto que carrega de tudo.

É gente de ofício: a mestra do tear, o mestre da ponte, quem planta batata, quem talha pedra. Moletom e tênis também são daqui.
Nada de rei, coroa, ouro, máscara, bastão de autoridade nem bandeira.
"""
import math

import gerar_lojas as loja
from gente import FACES, LADOS, tom
from itens import Item
from roupeiro import calca, camisa, chapeu_de_aba, chapeu_grande, cortar, em_volta, na_mao, nas_costas, poncho, saiote

LA, PRETO, VERMELHO, ROSA, LARANJA, AMARELO, VERDE, AZUL, ROXO, MARROM, CORDA = \
    "#F0E6D2", "#2A2226", "#C2262E", "#D0367E", "#E8742A", "#F2BC36", "#2E8A4E", "#2A5EA8", "#6E3A8E", "#6A4530", "#D8B25A"
FIOS = dict(l=LA, p=PRETO, v=VERMELHO, r=ROSA, o=LARANJA, a=AMARELO, g=VERDE, z=AZUL, x=ROXO, m=MARROM, t="#1E9AA0")
# as faixas que saem do tear, viradas para correr em volta da roupa
LOSANGO = ["v.a.v.", ".aga.a", "aglga.", ".aga.a", "v.a.v."]
ZIGUE = ["a..a..", ".a..a.", "..a..a"]


# ---------------------------------------------------------------- peças só daqui

def faixa_de_tear(q, linhas, y=0, fundo=None, lados=LADOS):
    """A faixa tecida, em volta de uma caixa: o desenho de letras de FIOS; ponto é o fundo."""
    paleta = dict(FIOS)
    if fundo:
        paleta["."] = fundo
    return em_volta(q, (linhas, paleta), y, lados)


def saia_rodada(k, cor=PRETO, ate=2, barra=("vvvvvv", "a.a.a.", "gogogo"), fundo=VERMELHO, roda=3):
    """A pollera: saia de lã, tão rodada que abre no giro, com a barra bordada à mão."""
    ate = ate if not k.menor else ate + 1
    saiote(k, cor, ate, fundo, roda if not k.menor else 2, None, "pano")
    q = k.caixas["saia"]
    for lado in LADOS:                                                          # o franzido
        for x in range(1, q.medida(lado)[0], 3):
            q.coluna(lado, x, tom(cor, -.22))
    faixa_de_tear(q, list(barra), -len(barra), fundo)


def casaquinho(k, cor=VERMELHO, punho=AMARELO, botao=LA):
    """O casaco curto de lã, com botão branco em fila e enfeite no punho."""
    camisa(k, cor, "longa", tom(cor, -.3), punho, "pano", decote=False)
    q, (w, h, _) = k.c["corpo"], k.tronco
    m = w // 2
    q.desenho("frente", m - 1, 0, ["pp", "ll"], {"p": k.pele, "l": LA})
    for x in (1, w - 2):
        for y in range(3, h - 2, 2):
            q.ponto("frente", x, y, botao)
    for x in range(1, w - 1):
        q.ponto("frente", x, 2, punho if x % 2 else botao)
    q.linha(h - 1, tom(cor, -.35))


def manto_da_serra(k, cor=ROSA, faixa=LOSANGO, alfinete="#D8D4CC"):
    """A lliclla: dois panos costurados, com a faixa desenhada no meio, por cima dos ombros e presa na frente com um alfinete."""
    w, h, d = k.tronco
    alto = 8 if not k.menor else 5
    q = k.caixa("body", (-w / 2 - 1, k.topo - alto, -d / 2 - 1), (w + 2, alto, d + 2), "manto", .45).pintar(cor, "linho")
    faixa_de_tear(q, faixa[:max(3, alto - 3)], 1 if alto > 6 else 1, tom(cor, -.12))
    q.linha(-1, PRETO), q.linha(-1, tom(LARANJA, 0), passo=2)
    m = (w + 2) // 2
    for y in range(alto):                                                       # abre em bico na frente, abaixo do alfinete
        for x in range(w + 2):
            if y > 2 and abs(x - m + .5) < (y - 2) * .8:
                q.ponto("frente", x, y, None)
    for lado in ("direita", "esquerda"):
        cortar(q, lado, 1, max(4, alto - 4), d, alto)
    cortar(q, "baixo", 0, 0, w + 1, d + 1), cortar(q, "cima", 3, 1, w - 2, d)
    k.caixa("body", (-1, k.topo - 3.4, -d / 2 - 2.2), (2, 2, 1), "alfinete", -.2).pintar(alfinete, "metal")


def gorro_da_serra(k, cor=VERMELHO, faixa=ZIGUE, fio=AMARELO, pompom=LARANJA):
    """O chullo: gorro de tricô com o desenho em volta, as duas orelhas compridas, as trancinhas e a borla na ponta."""
    q = k.caixa("hat", (-4, 29.3, -4), (8, 4, 8), "gorro", .5).pintar(cor, "linho")
    cortar(q, "baixo", 0, 0, 7, 7)
    faixa_de_tear(q, faixa, 0, tom(cor, -.1)), q.linha(-1, fio, passo=2)
    k.caixa("hat", (-3, 33.5, -3), (6, 2, 6), "gorro_alto", .2).pintar(cor, "linho").linha(0, fio, passo=2)
    k.caixa("hat", (-1.5, 35.3, -1.5), (3, 2, 3), "gorro_ponta", .05).pintar(tom(cor, .06), "linho")
    if pompom:
        o = k.osso("borla", "hat", (0, 37, 0), (0, 0, 24))
        k.caixa(o, (-1, 36.6, -1), (2, 3, 2), "borla", .1).pintar(pompom, "pena")
        k.balanca(o, "z", 6, .07, passo=10, vento=5)
    for s in (-1, 1):
        o = k.osso("orelha%d" % s, "hat", (4.6 * s, 29, 0))
        q = k.caixa(o, (4.5 * s - .5, 24.4, -2.5), (1, 5, 5), "orelha%d" % s, .12).pintar(cor, "linho").linha(1, fio, passo=2)
        for lado in ("direita", "esquerda"):                                    # a orelha afina para baixo
            for x, y in ((0, 3), (0, 4), (4, 3), (4, 4), (1, 4), (3, 4)):
                q.ponto(lado, x, y, None)
        for lado in ("frente", "tras"):
            q.ponto(lado, 0, 3, None), q.ponto(lado, 0, 4, None)
        cortar(q, "baixo", 0, 0, 0, 4)
        k.caixa(o, (4.5 * s - .5, 20.6, -.5), (1, 4, 1), "trancinha%d" % s, -.15).pintar(fio, "cabelo").linha(-1, pompom or cor).linha(1, tom(fio, -.3))
        k.balanca(o, "z", 2, .06, s, passo=6, vento=4)


def chapeu_de_feltro(k, cor=MARROM, fita=PRETO, flor=None, folga=0):
    """O chapéu de feltro de todo dia, de copa redonda. flor: a cantuta espetada na fita. folga: emprestado de gente grande."""
    osso, a = ("hat", 0) if not folga else (chapeu_grande(k, folga), 1.6 * folga)
    y = 29.6 + .1 * folga
    lado_ = round(12 + a)
    q = k.caixa(osso, (-lado_ / 2, y, -lado_ / 2), (lado_, 1, lado_), "aba", .05).pintar(cor, "pano").linha(0, tom(cor, -.2)).pintar(tom(cor, -.35), "pano", "baixo")
    for face in ("cima", "baixo"):
        for i, j in ((0, 0), (0, 1), (1, 0), (0, -1), (0, -2), (1, -1), (-1, 0), (-1, 1), (-2, 0), (-1, -1), (-1, -2), (-2, -1)):
            q.ponto(face, i, j, None)
    for face in LADOS:
        for i in (0, 1, -1, -2):
            q.ponto(face, i, 0, None)
    c = round(8 + a)
    q = k.caixa(osso, (-c / 2, y + 1, -c / 2), (c, 3, c), "copa", .1).pintar(cor, "pano").linha(-1, fita)
    k.caixa(osso, (-c / 2 + 1, y + 4, -c / 2 + 1), (c - 2, 1, c - 2), "copa_alta", .15).pintar(tom(cor, .08), "pano")
    if flor:
        for i, (dx, dy) in enumerate(((0, 0), (1.6, .8), (.8, -1))):
            k.caixa(osso, (c / 2 - .2, y + 1.4 + dy, -2 + dx), (1, 2, 1), "flor%d" % i, .1).pintar(flor, "pena").linha(-1, AMARELO)


def montera(k, cor=VERMELHO, franja=AMARELO):
    """A montera das tecelãs: um prato de lã vermelha, com a franja em volta e a tira que passa debaixo do queixo."""
    q = k.caixa("hat", (-6.5, 31.6, -6.5), (13, 1, 13), "prato", .05).pintar(cor, "linho").pintar(tom(cor, -.35), "linho", "baixo").linha(0, franja, passo=2)
    for face in ("cima", "baixo"):
        for x in range(13):
            for y in range(13):
                r = math.hypot(x - 6, y - 6)
                if r > 6.7:
                    q.ponto(face, x, y, None)
                elif face == "cima" and (4.6 < r < 5.7 or r < 1.2):
                    q.ponto(face, x, y, tom(franja if (x + y) % 2 else VERDE, 0))
    for face in LADOS:
        for i in (0, 1, 2, -1, -2, -3):
            q.ponto(face, i, 0, None)
    k.caixa("hat", (-3, 30.4, -3), (6, 1, 6), "rodilha", .3).pintar(PRETO, "linho")
    for s in (-1, 1):
        k.caixa("hat", (4.1 * s - .5, 23.6, -1), (1, 8, 1), "tira%d" % s, -.1).pintar(LA, "linho").linha(3, VERMELHO, passo=1)
    k.caixa("hat", (-4, 23.4, -1), (8, 1, 1), "tira_queixo", -.1).pintar(LA, "linho")


def carga(k, cor=ROSA, dentro="#9A5A3A", faixa=ZIGUE):
    """O manto amarrado no peito, com a colheita dentro: aqui se carrega assim batata, lenha, lã e criança."""
    d = k.tronco[2] / 2
    o = nas_costas(k, "carga")
    y = k.quadril + 3
    q = k.caixa(o, (-4.5, y, d + .5), (9, 7, 5), "carga", .1).pintar(cor, "linho")
    faixa_de_tear(q, faixa, 1, tom(cor, -.12)), q.linha(-1, tom(cor, -.3)), q.linha(5, FIOS["a"], passo=2)
    for i, (x, z) in enumerate(((-3.4, 1.2), (-.8, 2.4), (1.6, 1), (.2, .8), (2.2, 3))):
        k.caixa(o, (x, y + 6.4, d + z), (2, 2, 2), "batata%d" % i, .15).pintar((dentro, "#6A3A6E", "#D8A860", "#8E3A3A", dentro)[i], "liso")
    r = k.volta("carga_tira", 6, 3, .55).pintar(cor, "linho").linha(1, FIOS["a"], passo=2)
    cortar(r, "cima", 0, 0, 9, 9), cortar(r, "baixo", 0, 0, 9, 9)
    k.caixa("body", (-1, 18.4, -d - 1.2), (2, 2, 1), "carga_no").pintar(tom(cor, .1), "linho")


def rolo_de_corda(k):
    """A corda de capim, enrolada e atravessada no ombro: cada família traz um tanto para a ponte."""
    w, _, d = k.tronco
    for i, (x, y, l, h) in enumerate(((-w / 2 - .5, k.topo - 4, 4, 4), (-w / 2 + 2.2, k.topo - 7, 4, 4), (-.6, k.topo - 10, 4, 4), (w / 2 - 2.8, k.quadril - .4, 4, 4))):
        q = k.caixa("body", (x, y, -d / 2 - 1.6), (l, h, d + 3), "corda%d" % i, .02).pintar(CORDA, "palha")
        for lado in FACES:
            a, b = q.medida(lado)
            for xx in range(a):
                for yy in range(b):
                    if (xx + yy) % 3 == 0:
                        q.ponto(lado, xx, yy, tom(CORDA, -.3))


def fuso(k, cor=ROSA, lado=1):
    """O fuso: a lã desce torcendo enquanto se anda, se conversa e se cuida da vida."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - .5, y - 7, z - .8), (1, 8, 1), "fio", -.35).pintar(cor, "linho")
    k.caixa(osso, (x - .5, y - 11, z - .8), (1, 6, 1), "haste", -.2).pintar("#8A5A34", "madeira")
    k.caixa(osso, (x - 1.5, y - 8.4, z - 1.8), (3, 2, 3), "novelo", .1).pintar(cor, "pena")
    k.caixa(osso, (x - 1.5, y - 10, z - 1.8), (3, 1, 3), "roda_do_fuso", -.05).pintar("#6E4428", "madeira")


def charango(k):
    """O charango: pequeno, de dez cordas, segurado alto no peito."""
    d = k.tronco[2] / 2
    o = k.osso("charango", "body", (-1, k.quadril + 5, -d), (0, 0, 58))
    y = k.quadril + 3
    q = k.caixa(o, (-4, y, -d - 2.4), (5, 6, 2), "caixa", .05).pintar("#C07A3A", "madeira").pintar("#8E4E22", "madeira", "volta")
    q.pintar("#C98A46", "madeira", "frente").desenho("frente", 0, 1, ["x...x", ".ppp.", ".ppp.", "x...x"], {"p": "#2A1610", "x": "#7A4420"})
    k.caixa(o, (-3.5, y + 5.8, -d - 2.2), (4, 2, 2), "cintura", -.1).pintar("#B87236", "madeira")
    k.caixa(o, (-2, y + 7.6, -d - 2), (1, 7, 1), "braco", .1).pintar("#4A2A18", "madeira").linha(1, "#E8E0CC", passo=2).linha(3, "#E8E0CC", passo=2)
    k.caixa(o, (-2.5, y + 14.4, -d - 2), (2, 2, 1), "cravelha", .1).pintar("#6E3E20", "madeira").ponto("frente", 0, 0, LA).ponto("frente", 1, 1, LA)
    k.caixa(o, (-1.8, y + .4, -d - 2.7), (1, 13, 1), "cordas", -.4).pintar("#F4F0E4", "liso")
    k.balanca(o, "z", 1.5, .06, passo=3)


def arado_de_pe(k, lado=-1):
    """A chaquitaclla: a pá comprida que se empurra com o pé para virar a terra da ladeira."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - .5, y - 9, z - 1), (1, 22, 1), "cabo", .05).pintar("#8A5A34", "madeira")
    k.caixa(osso, (x - .5, y - 12, z - 1), (1, 4, 1), "ferro", .25).pintar("#8E949C", "metal").linha(-1, "#C8CED4")
    k.caixa(osso, (x - 1.5, y - 7, z - 2), (3, 1, 2), "estribo", -.05).pintar("#6A4226", "madeira")
    k.caixa(osso, (x - .5, y + 11, z - 3), (1, 1, 3), "punho", .05).pintar("#6A4226", "madeira")
    k.caixa(osso, (x - .5, y - 5, z - 1), (1, 1, 1), "amarra1", .3).pintar(CORDA, "palha"), k.caixa(osso, (x - .5, y - 8, z - 1), (1, 1, 1), "amarra2", .3).pintar(CORDA, "palha")


def ramo_de_cantuta(k, lado=1):
    """Um ramo da flor vermelha comprida, para levar a alguém."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - .5, y - 1, z - 1.4), (1, 6, 1), "ramo", -.15).pintar("#4E7A34", "pena")
    for i, (dx, dy, dz) in enumerate(((-1.4, 4, -2), (.6, 5, -1), (-.4, 3.4, -.4), (.8, 2.8, -2.4), (-1.6, 2, -.8))):
        k.caixa(osso, (x + dx, y + dy, z + dz), (1, 3, 1), "flor%d" % i, .1).pintar(VERMELHO if i % 2 == 0 else ROSA, "pena").linha(-1, AMARELO).linha(0, "#4E7A34" if i % 2 else tom(VERMELHO, -.2))


def piao(k, lado=1):
    """O pião de madeira e a fieira na outra mão."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 1.5, y - 1, z - 3.4), (3, 2, 3), "piao", .1).pintar(LARANJA, "madeira").linha(0, AMARELO)
    k.caixa(osso, (x - .5, y - 3, z - 2.4), (1, 2, 1), "ponta").pintar("#8E949C", "metal"), k.caixa(osso, (x - .5, y + 1, z - 2.4), (1, 1, 1), "pino").pintar("#6A4226", "madeira")
    osso, x, z, y = na_mao(k, -lado)
    k.caixa(osso, (x - .5, y - 5, z - .8), (1, 6, 1), "fieira", -.25).pintar(LA, "linho").linha(2, VERMELHO, passo=2)


def pipa(k):
    """A pipa de agosto, quando o vento da serra carrega até recado: pendurada nas costas, com o rabo de pano."""
    d = k.tronco[2] / 2
    o = k.osso("costas_pipa", "body", (0, k.topo - 2, d + 1), (8, 0, 0))
    q = k.caixa(o, (-5, k.topo - 9, d + .8), (10, 11, 1), "pipa", -.2)
    for face in FACES:
        w, h = q.medida(face)
        for a in range(w):
            for b in range(h):
                if face in ("frente", "tras"):
                    x, y = (a - 4.5) / 5.2, (b - 4) / (4.6 if b < 4 else 7)
                    if abs(x) + abs(y) <= 1.02:
                        q.ponto(face, a, b, tom((AMARELO if (a < 5) == (b < 4) else VERMELHO), .06 if (a + b) % 2 else 0) if abs(a - 4.5) > .6 and b != 4 else "#8A5A34")
                        continue
                q.ponto(face, a, b, None)
    r = k.osso("rabo_da_pipa", o, (0, k.topo - 9, d + 1.2))
    for i in range(3):
        k.caixa(r, (-1 + (i % 2) * .6, k.topo - 11.4 - 2.4 * i, d + .9), (2, 1, 1), "laco%d" % i, .1).pintar((VERDE, LARANJA, ROSA)[i], "pano")
    k.caixa(r, (-.5, k.topo - 17, d + 1), (1, 8, 1), "fio_do_rabo", -.38).pintar(LA, "linho")
    k.balanca(r, "z", 5, .06, passo=12, vento=8)


def agasalho(k, cor=AZUL, faixa=LA, capuz=True):
    """O agasalho de zíper, de quem estuda na cidade e volta no fim de semana."""
    camisa(k, cor, "longa", tom(cor, -.25), tom(cor, -.3), "pano", decote=False)
    q, (w, h, _) = k.c["corpo"], k.tronco
    for y in range(h):
        q.ponto("frente", w // 2 - 1, y, "#C8CED4" if y % 2 else tom(cor, -.35))
    for lado in LADOS:
        for x in range(q.medida(lado)[0]):
            q.ponto(lado, x, 4, faixa), q.ponto(lado, x, 5, faixa)
    for x in ("bd", "be"):
        for lado in LADOS:
            for xx in range(k.c[x].medida(lado)[0]):
                k.c[x].ponto(lado, xx, 4, faixa), k.c[x].ponto(lado, xx, 5, faixa)
    if capuz:
        k.caixa("body", (-4, k.topo - 3, k.tronco[2] / 2), (8, 4, 2), "capuz", .1).pintar(tom(cor, -.12), "pano")


def poncho_de_festa(k, cor=VERMELHO, faixa=LOSANGO, riscas=(), alto=12):
    """O poncho vermelho, com a faixa de losangos."""
    q = poncho(k, cor, riscas, alto, True)
    if faixa:
        faixa_de_tear(q, faixa, 3 if not k.menor else 1, tom(cor, -.14))
    return q


# ---------------------------------------------------------------- a gente

SANDALIA = ("sandalias", "#3A2C28")
GENTE = [
    # a mestra do tear
    dict(idade="adulta", pele="morena", olho="castanho", cabelo=("trancas", "preto", PRETO), roupa=[(casaquinho, VERMELHO, AMARELO), (saia_rodada, PRETO, 3), (manto_da_serra, ROSA), SANDALIA], cabeca=(montera,), leva=[(fuso, LARANJA)]),
    # o mestre da ponte
    dict(idade="adulto", largo=1, pele="parda", olho="preto", cabelo=("curto", "preto"), roupa=[("camisa", LA, "longa"), ("calca", PRETO, 5), ("colete", VERMELHO, AMARELO), ("faixa", LARANJA, 2, 1), SANDALIA, (rolo_de_corda,)],
        cabeca=(gorro_da_serra, VERMELHO, ZIGUE, AMARELO, LARANJA)),
    # planta batata
    dict(idade="moca", pele="canela", olho="castanho", cabelo=("trancas", "preto", VERMELHO), roupa=[(casaquinho, AZUL, AMARELO), (saia_rodada, "#8E2A5A", 4, ("aaaaaa", "g.g.g.", "vovovo"), PRETO), SANDALIA], cabeca=(chapeu_de_feltro, MARROM, PRETO, VERMELHO),
        leva=[(carga, LARANJA), (arado_de_pe,)]),
    # talha pedra
    dict(idade="moco", pele="morena", olho="preto", cabelo=("topete", "preto"), roupa=[("camisa", "#D8CDB8", "dobrada"), ("calca", "#4A4038", 1), ("avental", "#8A6242", "#5E4028", 6), ("sapatos", "#3A2C28")],
        cabeca=(gorro_da_serra, "#3E6A8E", ["l.l.l.", ".lll.l", "l.l.l."], LA, None), leva=[("ferramenta", "#8A5A34", "#8E949C", "martelo")]),
    # a avó
    dict(idade="velha", pele="canela", olho="castanho", cabelo=("trancas", "branco", PRETO), roupa=[(casaquinho, ROXO, LA), (saia_rodada, "#3A2A3E", 2, ("rrrrrr", "l.l.l."), ROXO, 2), (manto_da_serra, "#8E3A5E", ZIGUE), SANDALIA],
        cabeca=(chapeu_de_feltro, "#4A3A34", VERMELHO, ROSA), leva=[("cajado", "#7A4A2A", 21)]),
    # o avô
    dict(idade="velho", pele="parda", olho="castanho", cabelo=("curto", "branco"), barba=("bigode", "branco"), roupa=[("camisa", LA, "longa"), ("calca", PRETO, 5), (poncho_de_festa, "#7A5238", None, (LA, "#3A2A22", LA)), SANDALIA],
        cabeca=(chapeu_de_feltro, "#3E3430", "#8A6242"), leva=[("cajado", "#6A4028", 22)]),
    # mãe e bebê
    dict(idade="adulta", pele="cobre", olho="preto", cabelo=("trancas", "preto", AMARELO), roupa=[(casaquinho, VERDE, ROSA), (saia_rodada, VERMELHO, 3, ("aaaaaa", "z.z.z.", "ogogog"), PRETO), SANDALIA], cabeca=(chapeu_de_feltro, LA, VERMELHO), leva=[("bebe", ROSA, None, "preto", VERMELHO)]),
    # o do charango
    dict(idade="adulto", pele="dourada", olho="castanho", cabelo=("curto", "preto"), barba=("cavanhaque", "preto"), roupa=[("camisa", LA, "longa"), ("calca", "#3A3E5E", 1), ("colete", PRETO, LARANJA), ("faixa", ROSA, 2, 1), ("sapatos", "#4A3228")],
        cabeca=(gorro_da_serra, AMARELO, ["v.v.v.", ".vgv.v", "v.v.v."], VERMELHO, ROSA), leva=[(charango,)]),
    dict(idade="crianca", pele="morena", olho="castanho", cabelo=("trancas", "preto", ROSA), roupa=[(casaquinho, ROSA, AMARELO), (saia_rodada, AZUL, 3, ("aaaaaa", "v.v.v."), VERMELHO), SANDALIA], cabeca=(gorro_da_serra, ROSA, ZIGUE, AMARELO, VERDE), leva=[(ramo_de_cantuta,)]),
    dict(idade="crianca", pele="canela", olho="preto", cabelo=("curto", "preto"), roupa=[("camisa", LA, "longa"), ("calca", PRETO, 3), (poncho_de_festa, VERMELHO, ZIGUE), SANDALIA], cabeca=(gorro_da_serra, VERDE, ["a.a.a.", ".aoa.a", "a.a.a."], LARANJA, VERMELHO), leva=[(piao,)]),
    # a que estuda agronomia e volta no fim de semana
    dict(idade="moca", pele="oliva", olho="mel", cabelo=("rabo", "castanho"), roupa=[(agasalho, "#1E8A8E", LARANJA), ("calca", "#3A4A6E", 1), ("botas", "#6A4A34"), (carga, "#C8327E", "#7A8E3A", LOSANGO[:3])]),
    dict(idade="crianca", pele="parda", olho="castanho", cabelo=("curto", "preto"), roupa=[(agasalho, LARANJA, LA, False), ("calca", "#4A5A3E", 2), ("sapatos", "#E8E4DC")], cabeca=(gorro_da_serra, AZUL, ZIGUE, LA, AMARELO), leva=[(pipa,)]),
]

APRENDIZ = [
    dict(idade="moca", pele="canela", olho="castanho", cabelo=("trancas", "preto", VERMELHO), roupa=[("camisa", LA, "longa"), (saia_rodada, "#4A5A7E", 4, ("llllll",), PRETO, 2), SANDALIA], grande=(chapeu_de_feltro, MARROM, PRETO, None),
        festa=[(casaquinho, VERMELHO, AMARELO), (saia_rodada, PRETO, 4), (manto_da_serra, LARANJA, LOSANGO), SANDALIA], cabeca=(montera,), pena=("#3EB4C8", "#F4EEDC", 1, 32.6, 4.4)),
    dict(idade="moco", pele="morena", olho="preto", cabelo=("curto", "preto"), roupa=[("camisa", "#D8CDB8", "longa"), ("calca", "#4A4038", 4), SANDALIA], grande=(chapeu_de_feltro, "#4A3A34", VERMELHO, None),
        festa=[("camisa", LA, "longa"), ("calca", PRETO, 5), (poncho_de_festa, VERMELHO, LOSANGO), SANDALIA], cabeca=(gorro_da_serra, LARANJA, ZIGUE, AMARELO, VERMELHO), pena=("#F2C23A", "#D8382E", -1, 32.4, 4.8)),
]


# ---------------------------------------------------------------- o prato

def prato():
    """Batata de três cores: a amarela, a roxa e a rosada, cozidas na casca e abertas, com um molho de ervas por cima."""
    i, barro = Item("batata_de_tres_cores"), "#9E4E30"
    i.bola(16, 23.4, 14.4, 7.2, barro, "liso"), i.bola(16, 20, 13, 4.8, "#5E2A1A", "liso", borda=False, chato=.6)
    for x in range(4, 29, 4):                                                       # a pintura da cuia
        y = 26 - round(abs(x - 16) * .2)
        i.ponto(x, y, LA), i.ponto(x + 1, y + 1, LA), i.ponto(x + 2, y, LA)
    for cx, cy, casca, miolo, anel in ((8.6, 16.4, "#5A2E6E", "#8E56AE", "#EADCF0"), (23.4, 16.2, "#A83448", "#F0C8C0", "#D8788A"), (16, 13, "#B8843A", "#F8DC7A", "#FFF0B0")):
        i.bola(cx, cy, 6.4, 5.4, casca, "liso")                                     # a batata com a casca, aberta para quem olha
        i.bola(cx, cy - .6, 4.9, 3.9, miolo, "migalha", borda=False)
        i.bola(cx, cy - .6, 2.5, 1.7, anel, "liso", borda=False)
    for x, y in ((14, 8), (17, 7), (19, 9), (11, 12), (21, 12), (16, 11)):          # o molho de erva
        i.bola(x, y + 1.6, 1.7, 1.3, "#5E9A3A", "migalha", borda=False)
    i.cano([(16, 9), (17, 5.4), (20, 3.4)], .7, "#3E7A34", "liso", borda=False)
    for x, y in ((18, 3), (21, 2.6), (20.4, 5.6)):
        i.bola(x, y, 1.6, 1.1, "#6EB04A", "liso")
    return i


# ---------------------------------------------------------------- a parede da loja (128 por 128; o meio fica livre para quem vende)

ADOBE, ROCHA = "#A9754C", "#8C8A84"


def pedra_encaixada(t, y0, y1, semente=3):
    """A parede de pedra sem massa: cada uma cortada para a vizinha, sem duas iguais."""
    import random
    r, tm, y, fila = random.Random(semente), loja.tom, y0, 0
    t.ret(0, y0, t.w, y1 - y0, tm(ROCHA, -.55))
    while y < y1:
        h = min(r.choice((9, 11, 13)), y1 - y)
        x = -r.randrange(3, 12)
        while x < t.w:
            w = r.choice((11, 14, 17, 21))
            cor = tm(ROCHA, r.uniform(-.13, .13))
            t.ret(x, y, w - 1, h - 1, cor), t.ret(x + 1, y, w - 3, 1, tm(cor, .22)), t.ret(x, y + 1, 1, h - 3, tm(cor, .12))
            t.ret(x + 1, y + h - 2, w - 2, 1, tm(cor, -.2)), t.ret(x + w - 2, y + 1, 1, h - 2, tm(cor, -.16))
            for a, b in ((0, 0), (w - 2, 0), (0, h - 2), (w - 2, h - 2)):          # quina gasta
                t.ret(x + a, y + b, 1, 1, tm(ROCHA, -.55))
            if h > 9 and w > 13 and r.random() < .45:                               # o recorte que trava a pedra de cima
                t.ret(x + w - 6, y, 4, 2, tm(ROCHA, -.55)), t.ret(x + w - 5, y - 1, 3, 2, tm(cor, .06))
            x += w
        y, fila = y + h, fila + 1


def nicho(t, x, y, w, h):
    """O nicho em trapézio, que serve de armário desde sempre."""
    tm = loja.tom
    t.poli([(x + 3, y - 3), (x + w - 3, y - 3), (x + w + 3, y + h + 2), (x - 3, y + h + 2)], tm(ROCHA, .14), tm(ROCHA, -.5))
    t.poli([(x + 4, y), (x + w - 4, y), (x + w, y + h), (x, y + h)], "#4A3426", "#2E2018")
    t.ret(x + 5, y + 1, w - 9, 3, "#33231A")


def manta_na_parede(t, x, y, w, h, cor, k=0):
    """Um manto inteiro na vara, com as listras em pé e a faixa de losangos no meio."""
    tm = loja.tom
    listras = ((LARANJA, 3), (cor, 2), (AMARELO, 1), (cor, 3), (PRETO, 1), (VERDE if k else ROSA, 2), (cor, 2), (LA, 1))
    i = 0
    while i < w:
        for c, n in listras:
            for _ in range(n):
                if i < w:
                    t.ret(x + i, y, 1, h, tm(c, .05 if i % 2 else -.05))
                    i += 1
    m = x + w // 2 - 4
    t.ret(m, y, 9, h, tm(cor, -.35))
    for yy in range(h):
        d = abs(yy % 8 - 4)
        for xx in range(9):
            if abs(xx - 4) + d in (4, 3):
                t.ret(m + xx, y + yy, 1, 1, AMARELO if abs(xx - 4) + d == 4 else LA)
            elif abs(xx - 4) + d == 0:
                t.ret(m + xx, y + yy, 1, 1, LARANJA)
    t.ret(x, y + h - 1, w, 1, tm(cor, -.5))
    for xx in range(0, w, 2):
        t.ret(x + xx, y + h, 1, 2, tm(cor, -.1))


def meadas(t, x, y, cores):
    """Lã tingida, em meadas, secando no gancho."""
    tm = loja.tom
    for i, c in enumerate(cores):
        a = x + 7 * i
        t.ret(a + 2, y - 2, 1, 3, "#4A3426"), t.oval(a, y, a + 5, y + 13, c, tm(c, -.45)), t.ret(a + 2, y + 2, 1, 10, tm(c, -.3)), t.ret(a + 1, y + 2, 1, 8, tm(c, .25))


def espigas(t, x, y, cores):
    tm = loja.tom
    for i, c in enumerate(cores):
        a = x + 5 * i
        t.ret(a + 1, y, 2, 4, "#D8C88A"), t.caixa(a, y + 3, 4, 10 - i % 2, c)
        for yy in range(y + 4, y + 11, 2):
            t.ret(a + 1, yy, 1, 1, tm(c, .35)), t.ret(a + 2, yy + 1, 1, 1, tm(c, -.25))


def parede():
    """De dia: pedra encaixada embaixo, adobe em cima, o nicho em trapézio, o milho de cores no teto, os mantos e a lã secando."""
    L, tm = loja.L, loja.tom
    t = loja.Tela(fundo=ADOBE)
    loja.reboco(t, ADOBE, semente=5)
    for i in range(150):                                                            # palha no barro
        x, y = (i * 37) % L, (i * 53) % 66 + 6
        t.ret(x, y, 2 + i % 2, 1, tm(ADOBE, .22 if i % 3 else -.2))
    t.ret(0, 0, L, 5, tm(CORDA, -.25))                                              # o ichu e os caibros
    for x in range(0, L, 3):
        t.ret(x, 0, 1, 5, tm(CORDA, -.45 if x % 2 else -.05))
    for x in range(4, L, 20):
        t.caixa(x, 0, 6, 9, "#6A4530")
    pedra_encaixada(t, 72, 108)
    loja.chao(t, "#84807A", 108)
    for y in range(109, 128, 7):
        for x in range(-(y % 3) * 6, L, 19):
            t.ret(x, y, 18, 6, tm("#84807A", ((x * 7 + y * 3) % 5 - 2) * .04)), t.ret(x, y + 5, 18, 1, tm("#84807A", -.35)), t.ret(x + 18, y, 1, 6, tm("#84807A", -.35))
    t.sombra(0, 108, L, 5, lambda x, j: 90 - (j - 108) * 17)
    # à esquerda: o milho, o nicho com o jarro, o saco de batata
    espigas(t, 3, 11, ("#F2C24A", "#6E2E4E", "#E8E0C8", "#B8342E", "#F2C24A"))
    nicho(t, 5, 34, 20, 30)
    loja.vaso(t, 9, 45, 12, 19, "#A84E30", LA)
    t.oval(1, 88, 27, 121, "#B89A6A", "#5E4A2E"), t.ret(3, 98, 23, 20, "#B89A6A"), t.ret(3, 104, 23, 1, tm("#B89A6A", -.25))
    for x, y, c in ((4, 88, "#D8A24E"), (11, 85, "#7A3E8E"), (18, 88, "#C2455A"), (8, 91, "#C2455A"), (15, 91, "#D8A24E")):
        t.oval(x, y, x + 8, y + 6, c, tm(c, -.5)), t.ret(x + 2, y + 2, 2, 1, tm(c, .35))
    # à direita: os mantos, a lã e o cesto de novelos
    t.ret(97, 13, 30, 2, "#6A4530"), t.sombra(99, 15, 27, 44, 40)
    manta_na_parede(t, 98, 15, 28, 42, VERMELHO)
    t.ret(97, 64, 30, 2, "#6A4530"), meadas(t, 98, 66, (ROSA, AMARELO, VERDE, "#1E9AA0"))
    t.caixa(97, 98, 29, 20, "#B07E42")
    for y in range(100, 117, 3):
        for x in range(98, 125, 4):
            t.ret(x + (y % 2) * 2, y, 2, 1, tm("#B07E42", -.3))
    for x, y, c in ((97, 90, LARANJA), (107, 87, ROXO), (117, 90, LA), (102, 93, "#2A8AA8"), (112, 93, VERMELHO)):
        t.oval(x, y, x + 9, y + 9, c, tm(c, -.5)), t.linha([(x + 2, y + 3), (x + 7, y + 6)], tm(c, -.25), 1), t.linha([(x + 2, y + 6), (x + 6, y + 2)], tm(c, .25), 1)
    # o tapete
    t.ret(30, 121, 68, 7, VERMELHO)
    t.ret(30, 122, 68, 1, LARANJA)
    for x in range(68):                                                             # o ziguezague
        t.ret(30 + x, 124 + abs(x % 6 - 3), 1, 1, AMARELO), t.ret(30 + x, 125 + abs(x % 6 - 3), 1, 1, tm(VERMELHO, -.35))
    return t


def parede_de_noite():
    """De noite: a janela de batente de pedra vista da rua, com o manto fechando a metade e o lampião aceso no nicho."""
    tm = loja.tom

    def fora(t):
        loja.reboco(t, ADOBE, semente=7)
        for i in range(120):
            x, y = (i * 41) % t.w, (i * 59) % 74 + 12
            t.ret(x, y, 2 + i % 2, 1, tm(ADOBE, .2 if i % 3 else -.2))
        for x in range(0, t.w, 2):                                                  # a beira da palha
            t.ret(x, 0, 2, 7 + (x * 7) % 5, tm(CORDA, (-.3, -.12, 0, -.2)[x // 2 % 4]))
        pedra_encaixada(t, 84, 128, 8)

    def folha(t, x, y, w, h, lado):
        manta_na_parede(t, x, y, w, h - 2, ROSA if lado < 0 else LARANJA, 1)

    def dentro(t, x, y, w, h):
        for i in range(0, w, 12):
            t.caixa(x + i, y, 5, 5, "#6A4530")
        nicho(t, x + 6, y + 14, 14, 20), loja.vaso(t, x + 8, y + 22, 10, 12, "#A84E30", LA)
        nicho(t, x + w - 20, y + 14, 14, 20), t.caixa(x + w - 17, y + 24, 8, 10, "#4A3A30"), t.ret(x + w - 15, y + 26, 4, 6, "#FFD26A"), t.ret(x + w - 14, y + 27, 2, 4, "#FFFFFF")
        meadas(t, x + w // 2 - 10, y + 8, (AMARELO, VERMELHO, "#1E9AA0"))

    return loja.janela(VERMELHO, fora, "#8C8A84", semente=9, folha=folha, dentro=dentro)
