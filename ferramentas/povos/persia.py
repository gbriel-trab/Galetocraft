"""Pérsia, no Irã de hoje e de sempre: gorro de feltro, colete, sapato de pano, saias uma por cima da outra e o pão assado na pedrinha.

Metade das mulheres anda de lenço e metade sem, e ninguém comenta. O lenço daqui é claro e solto, com o cabelo aparecendo na frente.
Nada de punhal, sabre, véu de rosto, dançarina, xeique, gênio, coroa, soldado antigo, letra na roupa nem símbolo de fé ou de governo.
"""
import math

import gerar_lojas as loja
import gente_roupas as R
from gente import FACES, LADOS, tom
from itens import Item
from roupeiro import calca, camisa, chapeu_grande, colete, cortar, em_volta, na_mao, nas_costas, saiote

TURQUESA, ROMA, ACAFRAO, COBALTO, AREIA, CREME, PRETO, FELTRO, MARROM, ROSA, VERDE, ROXO, COBRE, LA, BRANCO = \
    "#2FA3B4", "#A8243C", "#E8A422", "#2A4C94", "#D9B98A", "#F1E7D2", "#2B2730", "#B79A72", "#6E4A32", "#E58FA0", "#4E8A56", "#7C4F9C", "#C87A48", "#EADFC8", "#F5F1E8"

GALINHA = ["..a..", "b.aa.", ".aaaa", "..aa.", "..c.."]                                # a do tapete


# ---------------------------------------------------------------- na cabeça

def gorro_de_feltro(k, cor=FELTRO, faixa=None, folga=0, osso=None):
    """O gorro de feltro, redondo em cima, feito de uma peça só."""
    o = osso or (chapeu_grande(k, folga) if folga else "hat")
    q = k.caixa(o, (-4, 29.2, -4), (8, 3, 8), "feltro", .55 if not folga else .9).pintar(cor, "pena")
    cortar(q, "baixo", 0, 0, 7, 7), q.linha(-1, faixa or tom(cor, -.22))
    k.caixa(o, (-3, 32.4 if not folga else 32.9, -3), (6, 1, 6), "feltro_topo", .3).pintar(tom(cor, .06), "pena")


def gorro_de_duas_abas(k, cor=FELTRO, folga=0, faixa=None):
    """O chapéu dos pastores do sul: feltro redondo com uma aba levantada de cada lado, feito orelha."""
    o = chapeu_grande(k, folga) if folga else "hat"
    gorro_de_feltro(k, cor, faixa, folga, o)
    for s in (-1, 1):
        q = k.caixa(o, (4.9 * s - .5, 29.6, -3), (1, 5, 6), "aba%d" % s, .12).pintar(tom(cor, .08), "pena").linha(-1, tom(cor, -.2))
        for f in ("direita", "esquerda"):
            for u in (0, 5):
                q.ponto(f, u, 0, None)
            q.ponto(f, 0, 1, tom(cor, -.12)), q.ponto(f, 5, 1, tom(cor, -.12))
        for u in (0, 5):
            q.ponto("cima", 0, u, None)
        for f, u in (("frente", 0), ("tras", 0)):
            q.ponto(f, u, 0, None)


def lenco_solto(k, cor=BRANCO, beira=None, flor=None, ate=8):
    """O lenço claro, posto para trás: o cabelo aparece na frente, e uma ponta cai no peito, a outra nas costas."""
    beira = beira or tom(cor, -.2)
    q = k.caixa("hat", (-4, 24, -2.6), (8, 8, 7), "lenco_solto", .74).pintar(cor, "pano")
    cortar(q, "frente", 1, 1, 6, 7), cortar(q, "baixo", 0, 0, 7, 6)
    q.desenho("frente", 0, 0, ["bbbbbbbb", *["b......b"] * 7], {"b": tom(cor, .06)})
    q.coluna("direita", -1, tom(cor, -.12)), q.coluna("esquerda", 0, tom(cor, -.12))
    if flor:
        for f, onde in (("direita", ((1, 1), (3, 4), (1, 6), (4, 0))), ("esquerda", ((5, 2), (2, 5), (4, 6), (2, 0))), ("tras", ((1, 1), (5, 2), (3, 4), (6, 5), (1, 6))), ("cima", ((1, 1), (5, 2), (2, 4), (6, 5)))):
            for u, v in onde:
                q.ponto(f, u, v, flor), q.ponto(f, u, v + 1, VERDE) if f != "cima" and v < 7 else None
    w, _, d = k.tronco
    if k.menor:
        ate = 5
    v = k.volta("lenco_ombro", k.tronco[1] - 2, 2, .82).pintar(cor, "pano").linha(-1, beira)
    cortar(v, "baixo", 0, 0, w - 1, d - 1), cortar(v, "cima", 1, 1, w - 2, d - 2)
    o = k.osso("lenco_ponta", "body", (-w / 2 + 2, k.topo - 2, -d / 2 - 1))              # a ponta da frente
    p = k.caixa(o, (-w / 2 + .6, k.topo - 1.6 - ate, -d / 2 - 1.6), (3, ate, 1), "lenco_ponta", .02).pintar(cor, "pano").linha(-1, beira)
    if flor:
        p.ponto("frente", 1, 1, flor), p.ponto("frente", 0, ate - 3, flor), p.ponto("frente", 2, 3, VERDE)
    k.balanca(o, "x", 2, .06, passo=8, vento=6)


def lenco_amarrado(k, cor=ROMA, beira=ACAFRAO):
    """A faixa de seda enrolada por cima do lenço, com o nó atrás."""
    q = k.caixa("hat", (-4, 29.4, -4), (8, 2, 8), "faixa_de_seda", .84).pintar(cor, "pano").linha(0, beira, passo=2)
    cortar(q, "cima", 0, 0, 7, 7), cortar(q, "baixo", 0, 0, 7, 7)
    for s in (-1, 1):
        o = k.osso("faixa_no%d" % s, "hat", (s, 30, 5), (0, 0, 14 * s))
        k.caixa(o, (s - 1, 23, 4.9), (2, 7, 1), "faixa_no%d" % s, -.05).pintar(cor, "pano", k=.06 * s).linha(-1, beira)
        k.balanca(o, "x", 3, .06, s, passo=10, vento=7)


# ---------------------------------------------------------------- a roupa

SAPATO = ("sapatos", "#EFE8DA")                                                      # giveh, de linha branca trançada


def roupa_de_dia(k, cor, colete_cor=None, calca_cor=PRETO, faixa_cor=None, manga="longa", beira=None, botao=None):
    """Camisa sem gola, calça larga, colete e a faixa de pano na cintura."""
    camisa(k, cor, manga, tom(cor, -.2), None, "linho")
    calca(k, calca_cor, 2, "pano", True)
    if colete_cor:
        colete(k, colete_cor, beira, 1, 1, None, "pena" if colete_cor == FELTRO else "pano", botao)
    if faixa_cor:
        q = k.volta("faixa_p", -1, 3, .72).pintar(faixa_cor, "pano")
        for lado in LADOS:
            a, b = q.medida(lado)
            for x in range(a):
                q.ponto(lado, x, (x // 3 + (lado in ("direita", "tras"))) % b, tom(faixa_cor, -.22))


def saias_do_acampamento(k, tunica_cor, casaco, *cores, fio=ACAFRAO):
    """Túnica até o joelho aberta dos lados, casaquinho de fio dourado e três saias franzidas, uma aparecendo por baixo da outra."""
    camisa(k, tunica_cor, "larga", tom(tunica_cor, .2), fio, "pano")
    s, p = saiote(k, cores[0], 1 if not k.menor else 2, None, 3)
    a, b = p.medida("frente")
    for i, c in enumerate(cores[1:]):
        for dy in range(2 if b > 5 else 1):
            y = -1 - i * (2 if b > 5 else 1) - dy
            p.linha(y, c).linha(y, tom(c, -.14), passo=2)
    for q in (s, p):                                                                 # o franzido
        for f in LADOS:
            a, _ = q.medida(f)
            for x in range(1, a, 3):
                for y in range(q.medida(f)[1] - (0 if q is s else 1)):
                    r, g, bl, al = q.cor(f, x, y)
                    q.ponto(f, x, y, tuple(int(v * .86) for v in (r, g, bl)))
    w, h, d = k.tronco
    n = 6 if not k.menor else 4
    for i, z in enumerate((-1, 1)):                                                  # a túnica, na frente e atrás
        o = k.osso("tunica_p%d" % i, "body", (0, k.quadril + 1, z * (d / 2 + .8)))
        t = k.caixa(o, (-w / 2 + .5, k.quadril + 1 - n, z * (d / 2 + 1.5) - .5), (w - 1, n, 1), "tunica_p%d" % i, .04).pintar(tunica_cor, "pano").linha(-1, fio).linha(-2, tom(tunica_cor, -.2), passo=2)
        t.coluna("frente", 0, fio), t.coluna("frente", -1, fio), t.coluna("tras", 0, fio), t.coluna("tras", -1, fio)
        k.balanca(o, "x", 2, .05, i, passo=-14 if z < 0 else 14, vento=3)
    colete(k, casaco, fio, 1, 1, None, "pano")


def saia_listrada(k, blusa, saia_cor, *faixas, casaco=PRETO, moedas=False):
    """A roupa da chuva, do norte: colete escuro e a saia rodada com muitas fitas coloridas na barra."""
    camisa(k, blusa, "longa", tom(blusa, .2), None, "pano")
    _, p = saiote(k, saia_cor, 1 if not k.menor else 2, None, 3)
    a, b = p.medida("frente")
    for i, c in enumerate(faixas[:b - 1]):
        p.linha(-1 - i, c)
    colete(k, casaco, tom(casaco, .3), 0, 1, None, "pano")
    if moedas:
        for x in range(1, k.tronco[0] - 1):
            if x not in (k.tronco[0] // 2 - 1, k.tronco[0] // 2):
                k.caixas["colete"].ponto("frente", x, 3 + (x % 2), "#E8C45A")


def vestido_florido(k, cor, flor, folha=VERDE, saia_cor=PRETO, barra=None):
    """A roupa da aldeia vermelha: camisa de rosas e saia plissada que passa do joelho."""
    camisa(k, cor, "longa", tom(cor, .2), None, "pano")
    s, p = saiote(k, saia_cor, 3, barra, 2)
    for q in (s, p):
        for f in LADOS:
            for x in range(0, q.medida(f)[0], 2):
                q.coluna(f, x, tom(saia_cor, .16))
    if barra:
        p.linha(-1, barra)
    c = k.c["corpo"]
    for f, pts in (("frente", ((1, 4), (6, 3), (4, 7), (1, 9), (6, 8))), ("tras", ((1, 2), (5, 4), (2, 7), (6, 8)))):
        for x, y in pts:
            if x < k.tronco[0] and y < k.tronco[1] - 1:
                c.ponto(f, x, y, flor), c.ponto(f, x - 1, y, tom(flor, .24)), c.ponto(f, x, y + 1, folha)
    for x in ("bd", "be"):
        for f in LADOS:
            k.c[x].ponto(f, 1, 3, flor), k.c[x].ponto(f, 2, 7, flor), k.c[x].ponto(f, 1, 4, folha)


def casaco_comprido(k, cor, barra=None, calca_cor=PRETO, ate=5):
    """O casaco leve, aberto na frente, por cima da calça."""
    calca(k, calca_cor, 1, "pano")
    camisa(k, cor, "dobrada", BRANCO, None, "linho")
    s, p = saiote(k, cor, ate, barra or tom(cor, -.22), 0, None, "linho")
    m = k.tronco[0] // 2
    c = k.c["corpo"]
    for y in range(k.tronco[1]):
        c.ponto("frente", m - 1, y, BRANCO), c.ponto("frente", m, y, tom(BRANCO, -.06))
    for q in (s, p):
        a, b = q.medida("frente")
        for y in range(b):
            for x in range(a // 2 - 1, a - a // 2 + 1):
                q.ponto("frente", x, y, None)


# ---------------------------------------------------------------- o que se leva

def borrifador(k, lado=1):
    """O borrifador de água de rosas, de cobre e pescoço comprido."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - 1.5, y - 1, z - 3.8), (3, 3, 3), "borrifador", .2).pintar(COBRE, "metal").linha(1, TURQUESA, passo=2)
    k.caixa(osso, (x - 1, y - 2, z - 3.3), (2, 1, 2), "borrifador_pe", .1).pintar(tom(COBRE, -.2), "metal")
    k.caixa(osso, (x - .5, y + 2.3, z - 2.8), (1, 5, 1), "borrifador_colo", -.1).pintar(tom(COBRE, .12), "metal")
    k.caixa(osso, (x - 1, y + 7, z - 3.3), (2, 1, 2), "borrifador_boca", -.1).pintar(COBRE, "metal")


def picareta(k, lado=-1):
    """A picareta de cabo curto, de quem cava deitado."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - .5, y - 6, z - .8), (1, 9, 1), "picareta_cabo").pintar("#8A5A34", "madeira")
    q = k.caixa(osso, (x - .5, y - 7.6, z - 4.3), (1, 2, 8), "picareta", .02).pintar("#8E9AA6", "metal")
    for f in ("direita", "esquerda"):
        for u in (0, 1, 6, 7):
            q.ponto(f, u, 0 if u in (0, 7) else 1, None) if u in (0, 7) else None


def lamparina_de_mina(k, lado=1):
    """A lamparina de óleo: são duas em linha que dizem se o túnel vai reto."""
    osso, x, z, y = na_mao(k, lado)
    o = k.osso("lamparina", osso, (x, y, z - 1))
    a = k.caixa(o, (x - 1.5, y - 3, z - 1), (3, 3, 0), "lamparina_alca")
    a.desenho("frente", 0, 0, [".a.", "a.a", "a.a"], {"a": "#6A5038"})
    k.caixa(o, (x - 1.5, y - 5, z - 2.5), (3, 2, 3), "lamparina", .1).pintar("#B5683E", "pedra")
    k.caixa(o, (x - .5, y - 4.2, z - 4.2), (1, 1, 2), "lamparina_bico", .06).pintar("#B5683E", "pedra")
    q = k.caixa(o, (x - .5, y - 3.3, z - 4.2), (1, 2, 1), "lamparina_fogo", .02)
    for f in FACES:
        w, h = q.medida(f)
        q.pintar("#FFB83A", "liso", f, 0, 0, w - 1, h - 1, brilha=True)
    q.linha(0, "#FFF0A8", brilha=True)
    k.balanca(o, "x", 4, .06, passo=10)


def sangak(k, lado=1):
    """Dois pães compridos, recém-saídos das pedrinhas, dobrados no braço."""
    osso, x, z, y = na_mao(k, lado)
    for i, (dx, alto) in enumerate(((-.5, 13), (.7, 12))):
        q = k.caixa(osso, (x + dx * lado - .5, y - 7.5 + i, z - 5.4), (1, alto, 6), "sangak%d" % i, -.04 + .03 * i).pintar("#D9A45A" if i else "#E2B26A", "linho")
        for f in ("direita", "esquerda"):
            for u in range(6):
                for v in range(alto):
                    if (u * 2 + v * 3) % 7 == 0:
                        q.ponto(f, u, v, "#A86A30")
                    elif (u * 5 + v * 2) % 9 == 0:
                        q.ponto(f, u, v, "#F6E8C4")
            q.ponto(f, 0, 0, None), q.ponto(f, 5, 0, None), q.ponto(f, 0 if f == "direita" else 5, alto - 1, None)
        for f in ("cima",):
            q.ponto(f, 0, 0, None), q.ponto(f, 0, 5, None)


def tapete_enrolado(k, cor=COBALTO):
    """O tapete de galinhas, enrolado nas costas, com a ponta mostrando uma."""
    o = nas_costas(k, "tapete")
    d = k.tronco[2] / 2
    larg = 12 if k.menor else 15
    q = k.caixa(o, (-larg / 2, k.topo - 6, d + .7), (larg, 4, 4), "tapete", .06, (0, 0, 9)).pintar(cor, "linho")
    for f in ("cima", "tras", "baixo", "frente"):
        q.coluna(f, 0, CREME), q.coluna(f, 1, ROMA), q.coluna(f, -1, CREME), q.coluna(f, -2, ROMA)
        for u in range(3, larg - 3, 3):
            q.ponto(f, u, (u // 3) % 3, ACAFRAO if u % 2 else CREME), q.ponto(f, u + 1, (u // 3) % 3 + 1, ACAFRAO if u % 2 else CREME)
    for f in ("direita", "esquerda"):                                                # o rolo visto de ponta
        q.desenho(f, 0, 0, ["rccr", "crrc", "cr.c", "rccr"], {"r": ROMA, "c": CREME, ".": cor})
    p = k.caixa(o, (-3.5, k.topo - 12.6, d + 4.2), (7, 7, 1), "tapete_ponta", -.05, (0, 0, 9)).pintar(cor, "linho")
    p.desenho("tras", 1, 1, GALINHA, {"a": CREME, "b": ACAFRAO, "c": ACAFRAO}), p.linha(-1, ROMA, "tras"), p.franja("tras", sorte=3, maximo=1)


def fuso(k, lado=1):
    """O fuso com a lã tingida de romã."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - .5, y - 6, z - 2.6), (1, 10, 1), "fuso", -.18).pintar("#8A5A34", "madeira")
    k.caixa(osso, (x - 1, y - 3.6, z - 3.1), (2, 3, 2), "fuso_la", .3).pintar(ROMA, "linho").linha(1, tom(ROMA, .22), passo=2)
    k.caixa(osso, (x - 1.5, y - 5, z - 3.6), (3, 1, 3), "fuso_roda", -.05).pintar("#6E4428", "madeira")


def tar(k, lado=-1):
    """O tar: o corpo em dois bojos de amoreira, com pele clara, e o braço comprido."""
    o = nas_costas(k, "tar") if lado == 0 else None
    osso, x, z, y = na_mao(k, lado or 1)
    o = o or osso
    k.caixa(o, (x - 2.5, y - 6, z - 3.4), (5, 4, 3), "tar_bojo", .1).pintar("#8E4A24", "madeira").desenho("frente", 0, 0, [".ccc.", "ccccc", "ccscc", ".ccc."], {"c": CREME, "s": "#5A3A22"})
    k.caixa(o, (x - 2, y - 2, z - 3.4), (4, 3, 3), "tar_bojo2", 0).pintar("#8E4A24", "madeira").desenho("frente", 0, 0, [".cc.", "cccc", "cccc"], {"c": CREME})
    q = k.caixa(o, (x - .5, y + 1, z - 2.6), (1, 12, 1), "tar_braco", .06).pintar("#3E2618", "madeira")
    for v in range(1, 12, 2):
        q.ponto("frente", 0, v, "#D9C08A")
    k.caixa(o, (x - 1, y + 13, z - 2.8), (2, 3, 1), "tar_mao", .12).pintar("#8E4A24", "madeira")
    for s in (-1, 1):
        k.caixa(o, (x + 1.6 * s - .5, y + 14, z - 2.6), (1, 1, 1), "tar_cravelha%d" % s, -.12).pintar(CREME, "liso")


def copinho_de_cha(k, lado=1):
    """O chá no copinho de cintura fina, no pires, com o torrão de açúcar do lado."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - 2, y - .6, z - 4.6), (4, 1, 4), "pires", .05).pintar(BRANCO, "liso").linha(-1, TURQUESA)
    k.caixa(osso, (x - 1, y + .4, z - 3.6), (2, 1, 2), "cha_base", .05).pintar("#B5541E", "liso")
    k.caixa(osso, (x - 1, y + 1.4, z - 3.6), (2, 1, 2), "cha_cintura", -.25).pintar("#C8641E", "liso")
    k.caixa(osso, (x - 1, y + 2.4, z - 3.6), (2, 2, 2), "cha_boca", .12).pintar("#D9782A", "liso").linha(0, "#E9F0EE")
    k.caixa(osso, (x + .9, y + .3, z - 4.4), (1, 1, 1), "cha_acucar", -.12).pintar("#FFFFFF", "liso")


def livro_de_poesia(k, lado=-1):
    """O livro de capa lisa, de folhear em voz alta."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - .5, y - 3.6, z - 4.4), (1, 6, 4), "livro_miolo", -.06).pintar("#F4EAD0", "liso")
    for s in (-1, 1):
        q = k.caixa(osso, (x - .5 + .62 * s, y - 3.8, z - 4.6), (1, 6, 4), "livro_capa%d" % s, -.2).pintar(TURQUESA, "couro")
        for f in ("direita", "esquerda"):
            q.desenho(f, 0, 0, ["aaaa", "a..a", "a.ra", "ar.a", "a..a", "aaaa"], {"a": ACAFRAO, "r": ROSA})


def broto_de_trigo(k, lado=1):
    """O pratinho de trigo brotado do ano-novo, amarrado com fita."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - 2.5, y - 1, z - 5.6), (5, 1, 5), "broto_prato", .1).pintar(TURQUESA, "liso").linha(-1, BRANCO)
    q = k.caixa(osso, (x - 2, y + .2, z - 5.1), (4, 4, 4), "broto", .05).pintar("#7CB342", "pena")
    for f in LADOS:
        for u in range(4):
            q.ponto(f, u, 0, None if (u + (f in ("frente", "tras"))) % 2 else "#A6D45A")
        q.linha(2, ROMA, f), q.linha(-1, "#4E8A2E", f)
    k.caixa(osso, (x - 1, y + 1.2, z - 5.9), (2, 1, 1), "broto_laco", .08).pintar(tom(ROMA, .14), "pano")


def roma_na_mao(k, lado=1):
    """Uma romã aberta."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 1.5, y - .6, z - 3.8), (3, 3, 3), "roma", .12).pintar(ROMA, "liso")
    q.desenho("frente", 0, 0, ["rdd", "ddr", "rdd"], {"r": "#F2C8B8", "d": "#E0304E"})
    k.caixa(osso, (x - .5, y + 2.5, z - 2.8), (1, 1, 1), "roma_coroa", .1).pintar("#7E1A2C", "liso")


def melancia(k, lado=1):
    """A fatia de melancia guardada para a noite mais comprida do ano."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 3.5, y - .6, z - 3), (7, 4, 1), "melancia", .08).pintar("#E8445A", "liso")
    fatia = ["rrrrrrr", "rsrrsrr", "wrrsrrw", "gwwwwwg"]
    for f in ("frente", "tras"):
        q.desenho(f, 0, 0, fatia, {"r": "#E8445A", "s": "#3A2226", "w": "#F0F4D8", "g": "#3E8A3E"})
        q.ponto(f, 0, 3, None), q.ponto(f, 6, 3, None)
    q.pintar("#3E8A3E", "liso", "baixo")
    for f in ("direita", "esquerda"):
        q.ponto(f, 0, 2, "#3E8A3E"), q.ponto(f, 0, 3, None)
    for u in (0, 6):
        q.ponto("baixo", u, 0, None)


def cesto_de_acafrao(k, lado=1):
    """O cesto da colheita: a flor é roxa, e o açafrão são só os três fiozinhos do meio."""
    osso, x, z, y = na_mao(k, lado)
    o = k.osso("cesto_da_mao", osso, (x, y, z + 2))
    R.cesto(k, o, x - 3, y - 6, z - 1, 6, 4, 6, "#C49A5E", "cesto_a")
    for i, (a, b) in enumerate(((-2.6, -.4), (.2, -.6), (-1.2, 2), (1, 2.4), (-2.8, 3))):
        k.caixa(o, (x + a, y - 2.9 + .4 * (i % 2), z + b), (2, 2, 2), "acafrao%d" % i, .04).pintar("#9A6CC4" if i % 2 else "#7C4F9C", "pano").pintar("#E8501E", "liso", "cima", 0, 0, 0, 0)
    a = k.caixa(o, (x - 3, y - 2, z + 2), (6, 3, 0), "alca_do_cesto")
    a.desenho("frente", 0, 0, [".aaaa.", "a....a", "a....a"], {"a": "#8E6A3A"})
    k.balanca(o, "x", 3, .07, passo=10)


# ---------------------------------------------------------------- a gente

GENTE = [
    # a mercadora de especiarias, que recebe quem chega
    dict(idade="adulta", pele="oliva", olho="mel", cabelo=("comprido", "preto", 17), roupa=[(casaco_comprido, TURQUESA, ACAFRAO, "#3A3444"), ("colares", ACAFRAO, ROMA), SAPATO], leva=[(borrifador,)]),
    # o cavador de qanat, de branco para aparecer no escuro
    dict(idade="adulto", largo=1, pele="morena", olho="preto", cabelo=("curto", "preto"), barba=("bigode", "preto"), roupa=[(roupa_de_dia, "#EDE6D6", None, "#E2D8C2", "#C8A878", "dobrada"), ("sapatos", "#7A5A3E")], cabeca=(gorro_de_feltro, "#EFE8DA"), leva=[(picareta,), (lamparina_de_mina,)]),
    # a pastora das tendas pretas
    dict(idade="moca", pele="clara", olho="castanho", cabelo=("trancas", "castanho", ROMA), roupa=[(saias_do_acampamento, ROMA, COBALTO, TURQUESA, ACAFRAO, ROSA)], cabeca=(lenco_solto, "#F6EFE0", ACAFRAO), leva=[(lenco_amarrado, ROXO, ACAFRAO), (fuso,)]),
    # o padeiro do pão de pedrinha
    dict(idade="moco", pele="dourada", olho="castanho", cabelo=("topete", "preto"), roupa=[("camisa", "#8FB8C8", "dobrada", "#6E98A8"), ("calca", "#5A5048", 0), ("avental", BRANCO, "#C8BCA0", 4, True), ("sapatos", "#6E4A32")], leva=[(sangak,)]),
    # a tecelã do tapete de galinhas, da aldeia vermelha
    dict(idade="velha", pele="areia", olho="castanho", cabelo=("curto", "cinza"), roupa=[(vestido_florido, "#F0E6E0", ROMA, VERDE, "#33303E", ROMA), SAPATO], cabeca=(lenco_solto, BRANCO, ROSA, ROMA, 9), leva=[(tapete_enrolado,)]),
    # o velho da pousada, de chá e livro
    dict(idade="velho", pele="canela", olho="castanho", cabelo=("curto", "branco"), barba=("cheia", "branco"), roupa=[(roupa_de_dia, CREME, FELTRO, "#4A4038", "#8E5A3E", "longa", "#7A5E3E"), SAPATO], cabeca=(gorro_de_feltro, "#8E6E4E"), leva=[(copinho_de_cha,), (livro_de_poesia,)]),
    # a plantadora de arroz do norte da chuva
    dict(idade="adulta", pele="porcelana", olho="verde", cabelo=("tranca", "castanho", VERDE), roupa=[(saia_listrada, "#F2D8DC", ROMA, PRETO, ACAFRAO, VERDE, BRANCO, COBALTO, ACAFRAO), ("botas", "#6E5038", 3)], leva=[("cesto_na_mao", "#C49A5E", ("#8FBF5A", "#6FA04A", "#A8CF70"))]),
    # o tocador de tar
    dict(idade="adulto", pele="parda", olho="preto", cabelo=("comprido", "preto", 21), barba=("cavanhaque", "preto"), roupa=[(roupa_de_dia, "#F2EEE4", "#3E5A4A", "#3A3632", ROMA, "longa", ACAFRAO, ACAFRAO), SAPATO], leva=[(tar, 1)]),
    # as crianças: a do trigo brotado, a da melancia e a da romã
    dict(idade="crianca", pele="clara", olho="mel", cabelo=("tranca", "castanho", ROMA), roupa=[(saias_do_acampamento, VERDE, ROMA, ACAFRAO, ROSA, TURQUESA)], leva=[(broto_de_trigo,)]),
    dict(idade="crianca", pele="cobre", olho="preto", cabelo=("curto", "preto"), roupa=[(roupa_de_dia, ACAFRAO, MARROM, "#4A5A78", None), ("sapatos", "#8E5A3E")], cabeca=(gorro_de_feltro, "#C8A878"), leva=[(melancia,)]),
    dict(idade="crianca", pele="negra", olho="castanho", cabelo=("coques", "preto", ACAFRAO), roupa=[(saia_listrada, TURQUESA, "#8E3A6E", ACAFRAO, ROSA, BRANCO, dict(casaco=ROMA)), SAPATO], leva=[(roma_na_mao,)]),
    # a colhedora de açafrão
    dict(idade="moca", pele="morena", olho="castanho", cabelo=("liso", "preto"), roupa=[("calca", "#4A3E5A", 1), ("tunica", ROXO, "#E8C45A", "reta", 5, 0), SAPATO], cabeca=(lenco_solto, "#F3D9A4", ACAFRAO), leva=[(cesto_de_acafrao,)]),
]

APRENDIZ = [
    dict(idade="moca", pele="dourada", olho="castanho", cabelo=("rabo", "preto", ACAFRAO), roupa=[(roupa_de_dia, "#C8B48E", "#7A6248", "#5A5048", None), ("sapatos", "#8A6A4A")], grande=(gorro_de_duas_abas, "#9A7E5A"),
        festa=[(saias_do_acampamento, TURQUESA, ROMA, COBALTO, ACAFRAO, BRANCO)], cabeca=(gorro_de_duas_abas, "#D9C09A"), pena=("#2FA3B4", "#F2C84A", 1, 32, 5.4)),
    dict(idade="moco", pele="morena", olho="mel", cabelo=("curto", "preto"), roupa=[(roupa_de_dia, "#B8A888", None, "#5E5446", "#7A6248", "dobrada"), ("sapatos", "#8A6A4A")], grande=(gorro_de_duas_abas, "#86694A"),
        festa=[(roupa_de_dia, BRANCO, COBALTO, "#3A3444", ACAFRAO, "longa", ACAFRAO, ACAFRAO), SAPATO], cabeca=(gorro_de_duas_abas, "#D9C09A"), pena=("#A8243C", "#F2C84A", -1, 32, 5.4)),
]


# ---------------------------------------------------------------- o prato

def prato():
    """Sangak: o pão comprido de covinhas e gergelim, com queijo branco, ervas e nozes na tábua."""
    i = Item("sangak")
    pao, claro, tosta = "#DDA654", "#F0C880", "#A8682C"
    i.placa([(2, 25), (24, 30.4), (30.4, 25.4), (9, 20)], "#8A5530", "madeira", chanfro=1.2)                       # a tábua
    i.placa([(3.4, 21.4), (6, 14.6), (14, 8), (23, 3), (28, 2.6), (30, 5.6), (27.6, 11.4), (20.4, 18), (11.4, 24.4), (5.4, 25.2)], pao, "liso", chanfro=1.4)
    for x, y in ((8, 21), (11, 17), (15.4, 18.4), (15, 13), (19.6, 14), (19.4, 9), (24, 10.4), (24, 6), (27.4, 6.4), (7.4, 17)):    # as covinhas das pedras
        i.bola(x, y, 1.7, 1.2, tosta, "liso", giro=-36, borda=False, chato=.5), i.linha(int(x - 1), int(y + 1), int(x + 1), int(y), claro)
    for x, y in ((10, 20), (12, 20), (13, 15), (17, 16), (17, 11), (21, 11), (22, 8), (26, 8), (26, 4), (9, 15), (18, 19), (6, 20), (21, 16)):   # o gergelim
        i.linha(x, y, x, y, "#FFF3CF")
    i.placa([(17, 22.4), (22, 20.6), (25.6, 22.8), (25.6, 26), (20.6, 27.8), (17, 25.6)], "#EFF1F2", "liso", chanfro=.9)        # o queijo
    for x, y, g in ((26.6, 21, -40), (28.6, 22.6, 10), (26.4, 18.6, 30)):                                         # as ervas
        i.bola(x, y, 2.6, 1.3, "#4E9A3E", "liso", giro=g, borda="#2A5E26"), i.linha(int(x - 1), int(y), int(x + 1), int(y), "#9AD07A")
    for x, y in ((12.4, 27), (15.4, 28.2)):                                                                       # as nozes
        i.bola(x, y, 1.9, 1.5, "#B5803E", "liso", borda="#5E3C1A"), i.linha(int(x - 1), int(y), int(x + 1), int(y), "#E2B878")
    return i


# ---------------------------------------------------------------- a parede da loja (128 por 128; o meio fica livre para quem vende)

def galinha_de_tapete(t, x, y, cor, bico, k=1, vira=False):
    """A galinha quadradinha do tapete."""
    des = ["...c....", "..aa...a", "baaa..aa", ".aaaaaaa", ".aaaaaa.", "..aaaa..", "...bb..."]
    for j, l in enumerate(des):
        for i, ch in enumerate(l[::-1] if vira else l):
            if ch != ".":
                t.ret(x + i * k, y + j * k, k, k, {"a": cor, "b": bico, "c": "#D9402F"}[ch])


def tapete_na_parede(t, x, y, w, h, cor=COBALTO, noite=0):
    tm = loja.tom
    t.sombra(x, y, w + 2, h + 2, 60), t.ret(x, y, w, h, tm(ROMA, noite)), t.ret(x + 2, y + 2, w - 4, h - 4, tm(CREME, noite)), t.ret(x + 3, y + 3, w - 6, h - 6, tm(cor, noite))
    for i in range(x + 1, x + w - 1, 3):
        t.ret(i, y, 1, 1, tm(ACAFRAO, noite)), t.ret(i, y + h - 1, 1, 1, tm(ACAFRAO, noite))
    for i in range(x, x + w, 2):                                                     # a franja
        t.ret(i, y + h, 1, 2, tm(CREME, noite - .05)), t.ret(i, y - 2, 1, 2, tm(CREME, noite - .05))


def vitral(t, x, y, w, h, noite=False):
    """A janela de correr com os vidros coloridos."""
    tm = loja.tom
    t.ret(x - 2, y - 2, w + 4, h + 4, "#5E3826"), t.ret(x - 2, y - 2, w + 4, 1, "#8E5A3A")
    cores = (COBALTO, "#D9402F", ACAFRAO, "#3E9A6A", "#E98F9E", TURQUESA)
    for j in range(0, h, 5):
        for i in range(0, w, 5):
            a, b = i // 5, j // 5
            c = cores[(a * 2 + b * 3) % 6]
            t.ret(x + i, y + j, min(4, w - i), min(4, h - j), tm(c, .3 if noite else .08)), t.ponto(x + i + 1, y + j + 1, tm(c, .6 if noite else .4))


def nicho(t, x, y, w, h, fundo):
    """O nicho em arco na parede de barro."""
    tm = loja.tom
    m = w / 2
    for j in range(h):
        for i in range(w):
            sobe = m * 1.1
            if j >= sobe or abs(i + .5 - m) <= m * math.sqrt(max(0, 1 - ((sobe - j) / sobe) ** 1.6)):
                t.ponto(x + i, y + j, tm(fundo, -.3 + .16 * j / h))


def parede():
    """A loja de barro: nichos em arco com louça azul, o vitral, o tapete de galinhas e os montes de tempero."""
    tm = loja.tom
    t = loja.Tela()
    loja.reboco(t, "#DDBE90", 0, 100, semente=5, forca=.06)
    for i in range(60):                                                              # a palha do reboco
        x, y = (i * 37) % 124, 8 + (i * 23) % 88
        t.ret(x, y, 3, 1, tm("#DDBE90", .14 if i % 2 else -.1))
    t.ret(0, 0, loja.L, 6, "#7A4A2E"), t.ret(0, 5, loja.L, 1, "#4A2A1A")                                         # as varas do teto
    for x in range(2, loja.L, 9):
        t.oval(x, 1, x + 6, 8, "#9A6A3E", "#5A3A20"), t.ponto(x + 3, 4, "#C89A5E")
    for x in range(0, loja.L):                                                       # a barra de azulejo
        for y in range(88, 96):
            a, b = x % 8, y - 88
            c = TURQUESA if abs(a - 3.5) + abs(b - 3.5) < 3.4 else (COBALTO if abs(a - 3.5) + abs(b - 3.5) < 4.6 else "#EFF1F2")
            t.ponto(x, y, tm(c, .1 if b == 0 else 0))
    t.ret(0, 87, loja.L, 1, "#A8845A"), t.ret(0, 96, loja.L, 1, "#8A6A44")
    # atrás de quem vende, o vitral de correr
    vitral(t, 44, 20, 39, 39)
    for i in range(6):                                                               # a luz colorida no barro
        t.sombra(42 + i * 7, 66 + i % 2, 6, 14, 34, (loja.rgb((COBALTO, "#D9402F", ACAFRAO, "#3E9A6A", "#E98F9E", TURQUESA)[i])))
    # à esquerda, o tapete
    tapete_na_parede(t, 4, 16, 30, 58)
    for j in range(5):
        for i in range(2):
            galinha_de_tapete(t, 8 + i * 12, 21 + j * 10, (CREME, ACAFRAO, "#E98F9E", TURQUESA, "#E8C48A")[(i + j * 2) % 5], ACAFRAO if (i + j * 2) % 5 != 1 else CREME, 1, (i + j) % 2 == 0)
    # à direita, os nichos com a louça
    for x, y in ((94, 18), (111, 18), (94, 48), (111, 48)):
        nicho(t, x, y, 14, 24, "#DDBE90"), t.ret(x - 1, y + 24, 16, 2, "#EFE0C0"), t.ret(x - 1, y + 25, 16, 1, "#A8845A")
    t.oval(97, 30, 105, 41, TURQUESA, "#1A6A78"), t.ret(99, 25, 5, 6, TURQUESA), t.ret(98, 24, 7, 2, tm(TURQUESA, .3)), t.ret(98, 35, 7, 1, "#EFF1F2")
    t.oval(113, 33, 123, 42, "#EFF1F2", COBALTO), t.ret(115, 37, 7, 1, COBALTO), t.ret(116, 35, 5, 1, COBALTO), t.oval(114, 32, 122, 35, COBALTO, "#1C3468")
    t.oval(97, 62, 105, 71, COBRE, "#7A4020"), t.ret(100, 52, 2, 11, COBRE), t.ret(99, 51, 4, 2, tm(COBRE, .2)), t.ponto(99, 65, "#F4C89A")
    for i, c in enumerate((ROMA, ROMA, "#C8304A")):
        a, b = ((113, 66), (119, 66), (116, 61))[i]
        t.oval(a, b, a + 5, b + 5, c, "#6A1424"), t.ret(a + 2, b - 1, 2, 1, "#6A1424"), t.ponto(a + 1, b + 1, "#F0A0A8")
    # o chão de tijolo e os sacos de tempero
    for y in range(97, 128, 6):
        for x in range(-6, loja.L, 12):
            c = tm("#C08A5E", ((x * 5 + y * 3) % 7 - 3) * .025)
            a = x + (6 if (y // 6) % 2 else 0)
            t.ret(a, y, 12, 6, c), t.ret(a, y, 12, 1, tm(c, .14)), t.ret(a, y + 5, 12, 1, tm(c, -.3)), t.ret(a + 11, y, 1, 6, tm(c, -.3))
    for x, c, s in ((1, "#D9541E", "#EADFC8"), (17, "#E8B422", "#DCCDB0"), (33, "#8A4A2E", "#EADFC8"), (80, "#A8A03E", "#DCCDB0"), (96, "#C8304A", "#EADFC8"), (112, "#6E3E22", "#DCCDB0")):
        t.poli([(x, 124), (x - 1, 108), (x + 15, 108), (x + 14, 124)], s, "#8A7250"), t.poli([(x + 1, 108), (x + 7, 99), (x + 13, 108)], c, tm(c, -.35)), t.ret(x - 1, 107, 16, 3, tm(s, .12)), t.ret(x - 1, 110, 16, 1, "#A89470")
        t.ponto(x + 6, 102, tm(c, .3)), t.ponto(x + 9, 105, tm(c, .3)), t.ponto(x + 4, 106, tm(c, .22))
    return t


def parede_de_noite():
    """De noite, da rua: o barro, a porta de duas aldravas e a luz colorida do vitral."""
    tm = loja.tom

    def fora(t):
        loja.reboco(t, "#CFAE80", semente=13, forca=.06)
        for i in range(44):
            x, y = (i * 41) % 124, 14 + (i * 29) % 92
            t.ret(x, y, 3, 1, tm("#CFAE80", .12 if i % 2 else -.1))
        for x in range(0, loja.L, 6):                                                # a renda de tijolo do alto
            t.ret(x, 0, 6, 3, "#B07A50"), t.ret(x, 3, 3, 3, "#8A5A3A"), t.ret(x + 3, 3, 3, 3, "#C89468"), t.ret(x, 6, 6, 2, "#A06E46")
        t.ret(0, 112, loja.L, 16, "#A8784E")
        for x in range(0, loja.L, 10):
            t.ret(x, 112, 9, 7, tm("#B88A60", ((x * 3) % 5 - 2) * .05)), t.ret(x - 5, 120, 9, 8, tm("#AE8058", ((x * 7) % 5 - 2) * .05))

    def folha(t, x, y, w, h, lado):
        t.caixa(x, y, w, h, "#2E7E8E")
        for j in range(y + 5, y + h - 4, 9):                                         # os cravos da porta
            for i in range(x + 4, x + w - 3, 6):
                t.ret(i, j, 2, 2, "#C8A45A"), t.ponto(i, j, "#F0D898")

    def dentro(t, x, y, w, h):
        vitral(t, x + 5, y + 6, w - 11, h - 26, True)
        t.ret(x, y + h - 13, w, 3, "#7A4A2E"), t.ret(x, y + h - 13, w, 1, "#A86E46")
        for i, c in enumerate(("#D9541E", "#E8B422", "#A8A03E", "#C8304A")):
            a = x + 5 + i * (w - 16) // 3
            t.poli([(a, y + h - 13), (a + 4, y + h - 19), (a + 8, y + h - 13)], c)

    t = loja.janela(TURQUESA, fora, "#7A4A2E", semente=19, folha=folha, dentro=dentro)
    for x in (3, 112):                                                               # uma lanterna de cobre de cada lado
        t.sombra(x - 6, 26, 25, 34, lambda i, j: int(max(0, 84 - 7 * math.hypot(i - 12, j - 17))), (255, 206, 120))
        t.ret(x + 5, 28, 2, 5, "#5A4A3A"), t.ret(x + 2, 33, 8, 2, "#8A5A30"), t.ret(x + 3, 35, 6, 9, "#FFD884"), t.ret(x + 2, 44, 8, 2, "#8A5A30"), t.ret(x + 5, 35, 1, 9, "#C87A48"), t.ret(x + 4, 38, 3, 3, "#FFF4C8")
    return t
