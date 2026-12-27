"""Os maias do Yucatán de hoje: o hipil branco com flor bordada na gola e na barra, a camisa branca e o chapéu de palma, o mel de abelha sem ferrão e a rede de dormir.

O bordado é daqui: flores de ponto quadrado, uma de cada cor, inventadas para o jogo. É gente de agora: nada de cocar, tanga, corpo pintado, máscara,
caveira, pedra de rei nem pirâmide, e nada do que é dos astecas.
"""
import math

import numpy as np

import gerar_lojas as loja
from gente import FACES, LADOS, tom
from itens import Item
from roupeiro import avental, calca, camisa, chapeu_grande, cortar, em_volta, na_mao, nas_costas, saiote

BRANCO, CRU, VERMELHO, ROSA, AZUL, SOL, VERDE, ROXO, CEU, LARANJA, PALMA, CACAU, MADEIRA, MEL, BARRO = \
    "#F7F3E8", "#E9DEC4", "#C8322E", "#E46A93", "#2F62B0", "#EDB52E", "#3F8E46", "#7C4AA0", "#5FB2D8", "#E8792E", "#E0C685", "#5A3220", "#7A4A2C", "#E0982A", "#B8663C"

FLORES = (VERMELHO, AZUL, ROSA, SOL, ROXO, LARANJA)


# ---------------------------------------------------------------- a roupa

def florir(q, y, cores=FLORES, lados=LADOS, folha=VERDE, desloca=0):
    """A barra bordada: flores de dois por dois com o miolo claro, uma de cada cor, e a rama verde por baixo."""
    n = desloca
    for lado in lados:
        w, h = q.medida(lado)
        for x in range(w):
            i, u = (x + n) // 3, (x + n) % 3
            c = cores[i % len(cores)]
            for v in range(3):
                cor = (folha if u == 2 else tom(folha, -.2) if u == 0 else None) if v == 2 else None if u == 2 else tom(c, .45) if (u + v + i) % 2 == 0 and v == u else c if (u + v) % 2 else tom(c, -.14)
                if cor and 0 <= y + v < h and q.cor(lado, x, y + v)[3]:
                    q.ponto(lado, x, y + v, cor)
        n += w


def hipil(k, cores=FLORES, por_baixo=None):
    """O hipil: um pano branco reto até o joelho, solto, com o bordado em volta da gola e na barra. Embaixo aparece a renda da anágua."""
    camisa(k, BRANCO, "curta", None, tom(cores[0], .1), "linho", False)
    s, p = saiote(k, BRANCO, 3 if not k.menor else 3, None, 1, None, "linho")
    w, h, d = k.tronco
    b = p.medida("frente")[1]
    florir(p, max(0, b - 4), cores)
    p.linha(-1, tom(cores[1 % len(cores)], .05))
    for x in ("pd", "pe"):                                                          # a renda, um dedo abaixo da barra
        k.c[x].linha(k.quadril - (3 if not k.menor else 3), BRANCO).linha(k.quadril - 2, tom(por_baixo or CRU, .1), passo=2) if not k.menor else None
    q, m = k.c["corpo"], w // 2
    for lado in ("frente", "tras"):                                                 # a gola quadrada, com a flor em volta
        for y in range(4 if not k.menor else 3):
            for x in range(w):
                c = cores[(x // 2 + y // 2 + (2 if lado == "tras" else 0)) % len(cores)]
                beira_ = x in (0, w - 1)
                if lado == "frente" and y < 2 and m - 2 <= x <= m + 1:
                    q.ponto(lado, x, y, k.pele)
                elif not beira_ or y < 2:
                    q.ponto(lado, x, y, VERDE if (x + y * 2) % 5 == 0 else tom(c, .3) if (x + y) % 3 == 0 else c)
    return s, p


def terno(k, cores=FLORES, fita=VERMELHO):
    """O terno, a roupa de festa: três peças brancas uma por cima da outra, cada barra com o seu bordado, e o colar comprido de conta."""
    s, p = hipil(k, cores)
    a = s.medida("frente")[1]
    if a >= 3:
        florir(s, a - 3, cores[::-1], desloca=1)
    w, h, d = k.tronco
    v = k.volta("terno_gola", h - (4 if not k.menor else 3), 4 if not k.menor else 3, .55).pintar(BRANCO, "linho")
    cortar(v, "cima", 1, 1, w - 2, d - 2), cortar(v, "baixo", 0, 0, w - 1, d - 1)
    florir(v, 1 if not k.menor else 0, cores, desloca=2)
    m = w // 2
    cortar(v, "frente", m - 2, 0, m + 1, 0)
    for x, y in ((m - 3, 4), (m - 2, 5), (m - 1, 6), (m, 6), (m + 1, 5), (m + 2, 4)) if not k.menor else ():
        k.c["corpo"].ponto("frente", x, y, SOL if (x + y) % 2 else tom(SOL, -.2))


def guayabera(k, cor=BRANCO, manga="curta", risca=None):
    """A camisa fresca de botão, com as nervuras de alto a baixo e quatro bolsos."""
    camisa(k, cor, manga, tom(cor, .1), None, "linho")
    q, (w, h, _) = k.c["corpo"], k.tronco
    m = w // 2
    for x in (1, w - 2):
        q.coluna("frente", x, risca or tom(cor, -.12), 2), q.coluna("tras", x, tom(cor, -.12), 1)
    for y in range(2, h):
        q.ponto("frente", m, y, tom(cor, -.22) if y % 3 else "#C9B58C")
    if not k.menor:
        for x in (1, w - 3):
            for y in (4, 8):
                q.pintar(tom(cor, .06), "linho", "frente", x, y, x + 1, y + 1), q.pintar(tom(cor, -.2), "liso", "frente", x, y, x + 1, y)


def listrado(k, cor=AZUL):
    """O avental de listra fina, amarrado por cima da calça branca: é a roupa de roça dos avós, e ainda serve."""
    def riscas(q):
        for f in ("frente", "tras"):
            a, b = q.medida(f)
            for x in range(0, a, 2):
                q.coluna(f, x, cor)
    avental(k, BRANCO, tom(cor, -.1), 5 if not k.menor else 4, estampa=riscas)


def sandalia(k, cor="#8A5A34"):
    for x in ("pd", "pe"):
        k.c[x].linha(-1, tom(cor, -.2))
        k.c[x].ponto("frente", 1, k.c[x].medida("frente")[1] - 2, cor), k.c[x].ponto("frente", 2, k.c[x].medida("frente")[1] - 2, cor)


def rebozo(k, cor, risca=None):
    """O xale comprido: passa pelas costas, por cima dos braços, e cai dos dois lados com a franja."""
    w, h, d = k.tronco
    q = k.volta("rebozo", h - 5, 5, .85).pintar(cor, "pano")
    cortar(q, "cima", 0, 0, w - 1, d - 1), cortar(q, "baixo", 0, 0, w - 1, d - 1), cortar(q, "frente", 1, 0, w - 2, 4)
    for x in range(0, w, 2):
        q.coluna("tras", x, risca or tom(cor, -.16))
    for s in (-1, 1):
        o = k.osso("rebozo_ponta%d" % s, "body", ((w / 2 - .5) * s, k.topo - 4, -d / 2 - .8))
        p = k.caixa(o, ((w / 2 - .5) * s - 1, k.topo - 12, -d / 2 - 1.5), (2, 9, 1), "rebozo_ponta%d" % s, .03).pintar(cor, "pano")
        for y in (5, 6):
            p.linha(y, risca or tom(cor, .3))
        p.linha(-1, tom(cor, .35), passo=2)
        k.balanca(o, "x", 2, .06, s, passo=8, vento=5)


def chapeu_de_jipi(k, cor=PALMA, fita=CACAU, folga=0):
    """O chapéu de palma do Yucatán, trançado bem fino: copa alta com um vinco no meio e a aba virada para cima dos lados."""
    osso, a = ("hat", 0) if not folga else (chapeu_grande(k, folga), folga)
    y, l, aba = 29.6, 8 + a, 12 + a
    q = k.caixa(osso, (-aba / 2, y, -aba / 2), (aba, 1, aba), "aba", .04).pintar(cor, "palha").linha(0, tom(cor, -.2), passo=2)
    q.pintar(tom(cor, -.32), "palha", "baixo")
    for lado in ("cima", "baixo"):
        for u in (0, aba - 1):
            for v in (0, aba - 1):
                q.ponto(lado, u, v, None)
    for lado in LADOS:
        for x in (0, aba - 1):
            q.ponto(lado, x, 0, None)
    for s in (-1, 1):                                                                # a beira virada
        k.caixa(osso, (s * (aba / 2 - .5) - .5, y + .6, -aba / 2 + 2), (1, 1, aba - 4), "aba_lado%d" % s, .06).pintar(tom(cor, .1), "palha")
    c = k.caixa(osso, (-l / 2, y + 1, -l / 2), (l, 3, l), "copa", .16).pintar(cor, "palha").linha(-1, fita).linha(-2, tom(fita, .2), passo=3)
    cortar(c, "baixo", 0, 0, l - 1, l - 1)
    for s in (-1, 1):                                                                # os dois lados da copa, com o vinco entre eles
        k.caixa(osso, (-l / 2 + .5 if s < 0 else .6, y + 4.1, -l / 2 + .6), (l // 2 - 1, 1, l - 1), "copa_alto%d" % s, .06).pintar(tom(cor, .08), "palha")


def flor_no_coque(k, *cores):
    """Três flores presas de um lado do coque, e as fitas que descem."""
    for i, c in enumerate(cores or (VERMELHO, SOL, ROSA)):
        q = k.caixa("head", (3.4, 27.4 + 1.9 * (i % 2), -2.6 + 2.2 * i), (2, 2, 2), "flor%d" % i, .06).pintar(c, "pano")
        for f in ("direita", "esquerda", "cima"):
            q.ponto(f, 0, 0, tom(c, .4)), q.ponto(f, 1, 1, tom(c, -.2))


# ---------------------------------------------------------------- o que se leva

def tronco_de_abelha(k):
    """O tronco oco onde mora a abelha sem ferrão, com a tampa de pedra e o furinho no meio. Uma delas veio junto."""
    osso, x, z, y = na_mao(k, 1)
    q = k.caixa(osso, (x - 2, y - 1, z - 7), (4, 4, 10), "tronco_oco", .06).pintar("#8A5E38", "madeira")
    for f in ("direita", "esquerda"):
        for u in range(0, 10, 3):
            q.coluna(f, u, "#6E4628")
        q.ponto(f, 5, 2, "#1E1410")
    for f in ("frente", "tras"):
        q.pintar("#CDC6B4", "pedra", f)
        for u, v in ((0, 0), (3, 0), (0, 3), (3, 3)):
            q.ponto(f, u, v, "#8A5E38")
    a = k.osso("abelhinha", osso, (x, y + 6, z - 4))
    c = k.caixa(a, (x + 1, y + 5, z - 5), (1, 1, 2), "abelhinha", .1).pintar(MEL, "liso")
    for f in ("direita", "esquerda", "cima"):
        c.ponto(f, 0, 0, "#2E2018")
    k.caixa(a, (x, y + 6, z - 4.6), (3, 0, 1), "asinhas").pintar("#EAF4F6", "liso")
    k.balanca(a, "x", 9, .3, .5)


def bastidor(k, lado=1, flor=VERMELHO):
    """O pano preso na roda de madeira, com a flor pela metade: a outra metade é para hoje à tarde."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 3, y - 1.5, z - 3), (6, 6, 1), "bastidor", .02).pintar(BRANCO, "linho")
    for f in ("frente", "tras"):
        q.desenho(f, 0, 0, ["_mmmm_", "m.aa.m", "mabbam", "mabb.m", "m.gg.m", "_mmmm_"], {"m": "#A8743E", "a": flor, "b": SOL, "g": VERDE})
    for f in ("cima", "baixo", "direita", "esquerda"):
        q.pintar("#A8743E", "madeira", f)
        n = q.medida(f)
        q.ponto(f, 0, 0, None), q.ponto(f, n[0] - 1, n[1] - 1, None)


def rede_no_ombro(k, a=CEU, b=SOL, c=ROSA):
    """A rede de dormir enrolada, atravessada nas costas: aqui se nasce, se dorme e se conversa na rede."""
    o, d = nas_costas(k, "rede"), k.tronco[2] / 2
    q = k.caixa(o, (-7, k.topo - 7, d + .6), (14, 4, 4), "rede", .12).pintar(a, "linho")
    for f in LADOS:
        n = q.medida(f)[0]
        for x in range(n):
            q.coluna(f, x, (a, tom(a, .25), b, a, c, tom(c, -.15))[x % 6])
    for f in ("cima", "baixo"):
        for x in range(14):
            for v in range(4):
                q.ponto(f, x, v, (a, tom(a, .25), b, a, c, tom(c, -.15))[x % 6])
    for s in (-1, 1):
        k.caixa(o, (s * 5 - .5, k.topo - 7.4, d + .3), (1, 5, 5), "rede_corda%d" % s, .12).pintar(CRU, "palha")
        k.caixa("body", (s * 2.6 - .5, k.quadril + 6, -d - .2), (1, k.tronco[1] - 6, k.tronco[2] + 1), "rede_alca%d" % s, .3).pintar("#C8B48A", "palha")


def espigas(k, lado=1):
    """Três espigas, uma de cada cor: a amarela, a branca e a roxa."""
    osso, x, z, y = na_mao(k, lado)
    for i, (c, dx, dy) in enumerate(((SOL, -1.6, 0), ("#EFE6CC", 0, 1.4), ("#5E3A6E", 1.6, .4))):
        q = k.caixa(osso, (x + dx - 1, y + dy, z - 3.2 + .2 * i), (2, 6, 2), "espiga%d" % i, -.04).pintar(c, "liso")
        for f in LADOS:
            for v in range(6):
                q.ponto(f, v % 2, v, tom(c, -.16))
        k.caixa(osso, (x + dx - 1, y + dy - 2, z - 3.2 + .2 * i), (2, 3, 2), "palha_da_espiga%d" % i, .16).pintar("#9DB35A", "pena").linha(0, "#C8CF86")


def chocolate(k, lado=1):
    """A cuia de chocolate, com a espuma alta de quem sabe bater."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 2, y - 1, z - 4), (4, 3, 4), "cuia", .06).pintar("#8E5A34", "madeira").linha(-1, "#6A3E22").linha(1, "#B97A48", passo=2)
    for f in ("frente", "tras", "direita", "esquerda"):
        q.ponto(f, 0, 2, None), q.ponto(f, 3, 2, None)
    e = k.caixa(osso, (x - 1.5, y + 1.6, z - 3.5), (3, 1, 3), "espuma", .1).pintar("#B98258", "liso")
    e.ponto("cima", 1, 1, "#E2BE96"), e.ponto("cima", 0, 2, "#D2A47A")


def batedor(k, lado=-1):
    """O batedor de fazer espuma: gira entre as duas mãos."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - .5, y - 5, z - 1.7), (1, 10, 1), "batedor", .02).pintar("#A8743E", "madeira")
    q = k.caixa(osso, (x - 1.5, y - 8, z - 2.7), (3, 3, 3), "batedor_bola", -.05).pintar("#8A5A30", "madeira").linha(1, "#D9B47A", passo=2)
    for f in ("cima", "baixo"):
        for u in (0, 2):
            for v in (0, 2):
                q.ponto(f, u, v, None)


def ocarina(k, lado=1):
    """A ocarina de barro em forma de galeto: sopra-se no rabo, e ela responde."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 1.5, y, z - 4.4), (3, 3, 4), "ocarina", .06).pintar(BARRO, "liso").linha(-1, tom(BARRO, -.2))
    for f in ("direita", "esquerda"):
        q.ponto(f, 1, 1, "#3A2018"), q.ponto(f, 3, 1, "#3A2018") if f == "direita" else q.ponto(f, 2, 0, "#3A2018")
        q.ponto(f, 2, 2, CRU), q.ponto(f, 0, 2, CRU)
    k.caixa(osso, (x - 1, y + 2.4, z - 5.6), (2, 3, 2), "ocarina_cabeca", .04).pintar(tom(BARRO, .08), "liso")
    k.caixa(osso, (x - .5, y + 4.8, z - 5.2), (1, 1, 2), "ocarina_crista", .04).pintar(VERMELHO, "liso")
    k.caixa(osso, (x - .5, y + 3, z - 6.6), (1, 1, 1), "ocarina_bico", .02).pintar(SOL, "liso")
    k.caixa(osso, (x - .5, y + 1.6, z - .8), (1, 1, 3), "ocarina_rabo", .12).pintar(tom(BARRO, -.1), "liso")


def luneta(k, lado=1):
    """A luneta da escola: na turma dela, cada um já achou a sua estrela."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - 1, y - .4, z - 8), (2, 2, 6), "luneta", .06).pintar("#2C5C8E", "liso").linha(0, "#4A82B8")
    q = k.caixa(osso, (x - 1.5, y - .9, z - 11), (3, 3, 3), "luneta_boca", .04).pintar("#D8A83A", "metal")
    q.pintar("#BFE4F0", "liso", "frente", 1, 1, 1, 1)
    k.caixa(osso, (x - .5, y + .1, z - 2.2), (1, 1, 3), "luneta_olho", .16).pintar("#D8A83A", "metal")


def abobora(k, lado=1):
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 2.5, y - 1, z - 5.4), (5, 4, 5), "abobora", .06).pintar("#E08A2C", "liso")
    for f in LADOS:
        q.coluna(f, 1, "#C26E1E"), q.coluna(f, 3, "#C26E1E"), q.linha(0, "#F0A64A", f)
    for u, v in ((0, 0), (4, 0), (0, 4), (4, 4)):
        q.ponto("cima", u, v, None), q.ponto("baixo", u, v, None)
    k.caixa(osso, (x - .5, y + 2.9, z - 3.4), (1, 2, 1), "abobora_cabo", .05).pintar(VERDE, "liso")


def pauzinhos(k, lado=-1):
    """Os paus da kimbomba: com o comprido se levanta o curto do chão, e aí é ver quem manda mais longe."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - .5, y - 1.4, z - 1.7), (1, 11, 1), "kimbomba", .04).pintar("#B9844E", "madeira").linha(-1, VERMELHO).linha(-2, VERMELHO)
    osso, x, z, y = na_mao(k, -lado)
    k.caixa(osso, (x - .5, y - .4, z - 5), (1, 1, 5), "kimbomba_curta", .06).pintar("#D9A868", "madeira").linha(0, "#E8C088")


def mochila(k, cor=AZUL, bolso=SOL):
    o, d = nas_costas(k, "mochila"), k.tronco[2] / 2
    alto = 7 if not k.menor else 5
    q = k.caixa(o, (-3, k.topo - alto - 1, d + .4), (6, alto, 3), "mochila", .08).pintar(cor, "pano").linha(1, tom(cor, -.25))
    k.caixa(o, (-2, k.topo - alto - .6, d + 3), (4, 3, 1), "mochila_bolso", .04).pintar(bolso, "pano").linha(0, tom(bolso, -.2))
    for s in (-1, 1):
        k.caixa("body", (s * 2.5 - .5, k.quadril + 2, -d), (1, k.tronco[1] - 2, k.tronco[2]), "mochila_alca%d" % s, .42).pintar(tom(cor, -.2), "pano")


# ---------------------------------------------------------------- a gente

GENTE = [
    # a bordadeira, que recebe quem chega
    dict(idade="adulta", pele="morena", olho="castanho", cabelo=("coque", "preto"), roupa=[(hipil,), (sandalia,)], leva=[(flor_no_coque, VERMELHO, SOL), (bastidor, 1, ROSA), ("brincos", SOL)]),
    # o abelheiro
    dict(idade="adulto", pele="canela", olho="preto", cabelo=("curto", "preto"), barba=("bigode", "preto"), roupa=[(guayabera,), (calca, CRU, 1, "linho", True), (sandalia,)], cabeca=(chapeu_de_jipi,), leva=[(tronco_de_abelha,)]),
    # a professora do céu
    dict(idade="moca", pele="parda", olho="castanho", cabelo=("rabo", "preto", SOL), oculos="#2E2B34", roupa=[("camisa", CEU, "curta", BRANCO, BRANCO), ("saia", "#2A4678", 3, SOL), (sandalia,)], leva=[(luneta,)]),
    # o trançador de rede
    dict(idade="moco", pele="morena", olho="preto", cabelo=("topete", "preto"), roupa=[("camisa", "#D9583A", "curta", BRANCO, BRANCO), (calca, "#3E5A7E", 1), ("sapatos", "#E9DEC4")], leva=[(rede_no_ombro,)]),
    # a moleira de cacau
    dict(idade="velha", pele="cobre", olho="castanho", cabelo=("coque", "branco"), roupa=[(hipil, (ROXO, ROSA, CEU, VERMELHO)), (rebozo, "#4A3A6E", "#8E6AB0"), (sandalia,)], leva=[(chocolate,), (batedor,)]),
    # o avô da milpa
    dict(idade="velho", pele="parda", olho="preto", cabelo=("curto", "branco"), roupa=[(guayabera, CRU, "longa"), (calca, BRANCO, 2, "linho", True), (listrado,), (sandalia,)], cabeca=(chapeu_de_jipi, "#CDB072", "#6E4A32"), leva=[(espigas,)]),
    # a oleira
    dict(idade="adulta", pele="negra", olho="castanho", cabelo=("tranca", "preto", LARANJA), roupa=[(hipil, (LARANJA, SOL, VERMELHO, CEU)), ("avental", "#A8683E", "#7E4A2A", 5), (sandalia,)], leva=[(ocarina,)]),
    # o cozinheiro do quintal
    dict(idade="adulto", largo=1, pele="ambar", olho="castanho", cabelo=("curto", "preto"), barba=("cavanhaque", "preto"), roupa=[("camisa", "#3F8E6A", "curta", CRU, CRU), (calca, "#5E4A3A", 1), ("avental", BRANCO, VERMELHO, 5, True), (sandalia,)], leva=[(abobora,)]),
    # as crianças: a do hipil curto, o da kimbomba e a da escola
    dict(idade="crianca", pele="morena", olho="castanho", cabelo=("coques", "preto", VERMELHO), roupa=[(hipil, (ROSA, CEU, SOL, VERMELHO)), (sandalia,)], leva=[(espigas,)]),
    dict(idade="crianca", pele="canela", olho="mel", cabelo=("curto", "preto"), roupa=[("camisa", "#7FC4C8", "curta", "#C8322E", "#C8322E"), (calca, "#8A6A4A", 4), (sandalia,)], leva=[(pauzinhos,)]),
    dict(idade="crianca", pele="areia", olho="castanho", cabelo=("rabo", "castanho", BRANCO), roupa=[("camisa", BRANCO, "curta", "#7E2A3A", "#7E2A3A"), ("saia", "#7E2A3A", 4), ("sapatos", "#2E2B34", BRANCO)], leva=[(mochila,)]),
    # a guia do poço azul
    dict(idade="moca", pele="ebano", olho="preto", cabelo=("cacheado", "preto"), roupa=[("camisa", "#1F93A0", "sem", SOL), (calca, CRU, 4), (sandalia,)], cabeca=(chapeu_de_jipi, PALMA, "#1F93A0"), leva=[(mochila, LARANJA, SOL)]),
]

APRENDIZ = [
    dict(idade="moca", pele="canela", olho="castanho", cabelo=("tranca", "preto", VERMELHO), roupa=[("camisa", CRU, "curta", "#C8B48A", "#C8B48A"), ("saia", "#8A7A5E", 3, "#B89A64"), (sandalia,)], grande=(chapeu_de_jipi, "#C9AC72", "#6E4A32"),
        festa=[(terno,), (sandalia,)], cabeca=(chapeu_de_jipi, "#EAD6A0", VERMELHO), pena=("#D8433A", "#F4EEDC", 1, 32, 4.9)),
    dict(idade="moco", pele="morena", olho="preto", cabelo=("curto", "preto"), roupa=[("camisa", "#B8A888", "dobrada", "#8E7E5E"), (calca, "#7A6A54", 2, "linho"), (sandalia,)], grande=(chapeu_de_jipi, "#BFA468", "#4E5A3A"),
        festa=[(guayabera, BRANCO, "longa", "#8FBFDC"), (calca, BRANCO, 1, "linho", True), (sandalia, "#5A3220")], cabeca=(chapeu_de_jipi, "#EAD6A0", AZUL), pena=("#2F62B0", "#F2C23A", -1, 32, 4.9)),
]


# ---------------------------------------------------------------- o prato

def prato():
    """Chocolate quente: uma cuia de chocolate com espuma alta, duas sementes de cacau e a flor que perfuma."""
    i = Item("chocolate_da_mata")
    i.placa([(1.4, 25.4), (8, 21.6), (24, 21.6), (30.6, 25.4), (24, 30.2), (8, 30.2)], "#E9DEC4", "pano", chanfro=1.2)                 # o paninho bordado
    for x, y, c in ((12, 29, VERMELHO), (16, 29, AZUL), (20, 29, ROSA), (23.6, 28.4, SOL)):
        i.bola(x, y, 1.3, 1.1, c, "liso", borda=False)
    i.placa([(4.4, 11.6), (27.6, 11.6), (26.6, 19), (22.4, 25), (18.4, 27.2), (13.6, 27.2), (9.6, 25), (5.4, 19)], "#8E5630", "madeira", chanfro=2)
    for x in range(7, 26, 3):                                                       # a faixa riscada da cuia
        i.linha(x, 17, x + 1, 19, "#D9A868"), i.linha(x + 1, 19, x + 2, 17, "#D9A868")
    i.bola(16, 11.4, 12, 4.2, "#6E3E24", "madeira")
    i.bola(16, 11, 10.2, 3.2, "#3E2014", "liso", borda=False)
    for x, y, r, c in ((11.4, 9.6, 3.6, "#B07A50"), (17, 8, 4.4, "#C08C60"), (21.6, 10, 3.2, "#A87048"), (14.6, 11.2, 3.2, "#BA8458"), (19, 11.6, 2.8, "#C89468")):     # a espuma
        i.bola(x, y, r, r * .72, c, "liso", borda=False)
    for x, y in ((12, 8), (17, 6), (21, 9), (15, 10)):
        i.ponto(x, y, "#E8CBA6"), i.ponto(x + 1, y, "#E8CBA6")
    for x, y, g in ((3.8, 25.2, -30), (7.2, 28.2, 24), (27.4, 26.8, -24)):           # as sementes de cacau, no pano
        i.bola(x, y, 2.5, 1.5, "#8A4628", "liso", giro=g)
    return i


# ---------------------------------------------------------------- a parede da loja (128 por 128; o meio fica livre para quem vende)

def vara_e_barro(t, y0, y1, noite=False):
    """A parede de casa maia: varas em pé, uma do lado da outra, e a luz passando entre elas."""
    tm = loja.tom
    for x in range(0, loja.L, 5):
        c = tm("#B98E5A", ((x * 7) % 5 - 2) * .06)
        t.ret(x, y0, 4, y1 - y0, c), t.ret(x, y0, 1, y1 - y0, tm(c, .22)), t.ret(x + 3, y0, 1, y1 - y0, tm(c, -.28))
        t.ret(x + 4, y0, 1, y1 - y0, "#2A3A5A" if noite else "#F4E4B4")
        for y in range(y0 + (x * 3) % 17, y1, 19):
            t.ret(x, y, 4, 1, tm(c, -.2))
    for y in (y0 + 14, y0 + 52):                                                     # a amarra de cipó
        t.ret(0, y, loja.L, 2, "#8A6238"), t.ret(0, y, loja.L, 1, "#B0844E")
        for x in range(2, loja.L, 10):
            t.ret(x, y - 1, 2, 4, "#6E4A2A")


def beiral_de_palma(t):
    tm = loja.tom
    for j, c in enumerate(("#7E5A34", "#9C7644", "#B8935A")):
        for x in range(loja.L):
            t.ret(x, j * 4, 1, 5 + ((x * 7 + j * 5) % 4), tm(c, ((x * 3 + j) % 5 - 2) * .07))
    t.ret(0, 13, loja.L, 4, "#6A4630"), t.ret(0, 13, loja.L, 1, "#A07448")


def flor(t, x, y, c, e=2):
    """Uma flor de ponto quadrado: quatro pétalas gordas e o miolo."""
    for a, b in ((1, 0), (0, 1), (2, 1), (1, 2)):
        t.ret(x + a * e, y + b * e, e, e, c)
    for a, b in ((0, 0), (2, 0), (0, 2), (2, 2)):
        t.ret(x + a * e, y + b * e, e, e, loja.tom(c, -.22))
    t.ret(x + e, y + e, e, e, SOL if c != SOL else VERMELHO)


def hipil_no_cabide(t, x, y):
    """O vestido pendurado, com a gola e a barra bordadas."""
    tm = loja.tom
    t.ret(x + 12, y - 5, 2, 6, "#6A4630"), t.ret(x + 3, y - 1, 20, 2, "#8A5A34")
    t.poli([(x, y + 2), (x + 26, y + 2), (x + 26, y + 10), (x + 23, y + 11), (x + 25, y + 40), (x + 1, y + 40), (x + 3, y + 11), (x, y + 10)], BRANCO)
    for a in (7, 13, 19):
        t.ret(x + a, y + 14, 1, 16, tm(BRANCO, -.1))
    t.ret(x + 9, y + 2, 8, 4, "#B98E5A")
    for a, c in ((3, VERMELHO), (7, AZUL), (12, ROSA), (17, SOL), (21, VERMELHO)):
        t.ret(x + a, y + (3 if a in (3, 21) else 7), 3, 3, c), t.ret(x + a + 1, y + (4 if a in (3, 21) else 8), 1, 1, tm(c, .5))
    t.ret(x + 1, y + 38, 25, 2, VERDE)
    for i, c in enumerate((VERMELHO, AZUL, ROSA, SOL)):
        flor(t, x + 2 + i * 6, y + 31, c, 2)
    t.ret(x + 2, y + 40, 23, 1, tm(CRU, -.15))
    for a in range(x + 2, x + 24, 2):
        t.ret(a, y + 41, 1, 1, CRU)


def cabaca(t, x, y, cor="#C99A54"):
    tm = loja.tom
    t.oval(x + 2, y, x + 8, y + 7, cor, tm(cor, -.4)), t.oval(x, y + 5, x + 10, y + 16, cor, tm(cor, -.4)), t.ret(x + 3, y + 5, 4, 3, cor)
    t.ret(x + 2, y + 8, 2, 4, tm(cor, .35)), t.ret(x + 4, y - 2, 2, 3, "#6E4A2A")


def chao_de_barro(t):
    tm = loja.tom
    t.ret(0, 100, loja.L, 28, "#C9B48C")
    for y in range(100, 128, 7):
        for x in range(0, loja.L, 14):
            a = 7 if (y // 7) % 2 else 0
            t.ret(x + a, y, 13, 6, tm("#D9C9A4", ((x * 3 + y) % 5 - 2) * .04)), t.ret(x + a, y, 13, 1, "#EADFC2")
    t.ret(0, 98, loja.L, 2, "#8A6A48")


def parede():
    """A loja de dia: a casa de vara, com o sol entrando pelas frestas, o vestido no cabide e a rede armada."""
    t = loja.Tela(fundo="#B98E5A")
    tm = loja.tom
    vara_e_barro(t, 14, 100), chao_de_barro(t), beiral_de_palma(t)
    # à esquerda: o hipil no cabide e o cesto de linha
    hipil_no_cabide(t, 3, 27)
    t.ret(2, 92, 27, 22, "#B98A4C")
    for j in range(0, 22, 4):
        for i in range((j // 4 % 2) * 3, 27, 6):
            t.ret(2 + i, 92 + j, 3, 4, tm("#B98A4C", -.2))
    t.ret(1, 90, 29, 3, "#D9AE6C")
    for i, c in enumerate((VERMELHO, SOL, AZUL, ROSA)):
        t.oval(3 + i * 6, 83, 11 + i * 6, 91, c, tm(c, -.4)), t.ret(5 + i * 6, 85, 4, 1, tm(c, .35)), t.ret(5 + i * 6, 87, 4, 1, tm(c, -.2))
    # à direita: a prateleira do mel e do cacau, as cabaças e o tronco das abelhas
    t.ret(98, 52, 30, 3, "#6A4630"), t.ret(98, 52, 30, 1, "#A07448"), t.sombra(98, 55, 30, 3, 60)
    for i, c in enumerate((MEL, "#F0B84A", "#C87A1E")):
        loja.garrafa(t, 101 + i * 9, 36, 16, c, 6, BRANCO)
    for i in range(3):
        cabaca(t, 99 + i * 10, 60, ("#C99A54", "#B8803E", "#D9AE6C")[i])
    t.ret(98, 82, 30, 3, "#6A4630"), t.ret(98, 82, 30, 1, "#A07448"), t.sombra(98, 85, 30, 3, 60)
    t.ret(106, 93, 22, 12, "#8A5E38"), t.ret(106, 93, 22, 2, "#B08454"), t.ret(106, 103, 22, 2, "#5E3E26")                          # o tronco deitado, com a tampa de pedra
    for x in (111, 118, 125):
        t.ret(x, 95, 1, 8, "#6E4628")
    t.oval(99, 92, 112, 105, "#8A5E38", "#4E3220"), t.oval(101, 94, 110, 103, "#D2CBB8", "#8E8672"), t.ret(105, 98, 2, 2, "#1E1410")
    t.ret(98, 105, 30, 3, "#6A4630")
    t.ret(108, 88, 3, 2, MEL), t.ret(109, 88, 1, 2, "#2E2018"), t.ret(108, 86, 2, 2, "#EAF4F6")                                      # a abelha que não tem ferrão
    return t


def parede_de_noite():
    """De noite: a janela de vara fechada, a flor bordada no pano e o lampião aceso lá dentro."""
    tm = loja.tom

    def fora(t):
        t.ret(0, 0, t.w, 128, "#D8D2C0")
        for y in range(0, 128, 9):                                                   # a parede caiada
            for x in range(0, t.w, 13):
                t.ret(x + (6 if (y // 9) % 2 else 0), y, 12, 8, tm("#D8D2C0", ((x * 5 + y) % 5 - 2) * .025))
        for x in range(loja.L):
            for j, c in enumerate(("#66482A", "#806038")):
                t.ret(x, j * 5, 1, 6 + (x * 7 + j * 3) % 4, tm(c, ((x * 5 + j) % 5 - 2) * .07))
        t.ret(0, 104, t.w, 3, "#A8342C")
        for x in range(0, t.w, 11):
            t.ret(x, 108, 10, 9, tm("#7E7A6E", ((x * 7) % 5 - 2) * .06)), t.ret(x + 4, 118, 10, 10, tm("#7E7A6E", ((x * 3) % 5 - 2) * .06)), t.ret(x, 108, 10, 1, "#A8A494")

    def folha(t, x, y, w, h, lado):
        for i in range(0, w, 4):
            c = tm("#A87C4A", ((i * 7) % 5 - 2) * .05)
            t.ret(x + i, y, min(4, w - i), h, c), t.ret(x + i, y, 1, h, tm(c, .2))
        for b in (y + 5, y + h - 8):
            t.ret(x, b, w, 3, "#6A4630"), t.ret(x, b, w, 1, "#A07448")
        flor(t, x + w // 2 - 6, y + h // 2 - 6, (VERMELHO, AZUL)[lado > 0] if isinstance(lado, int) else VERMELHO, 4)

    def dentro(t, x, y, w, h):
        t.ret(x, y, w, 4, "#6A4630")
        for i in range(w):                                                           # a rede armada de um lado ao outro, com a corda nas pontas
            k = 4 * i * (w - i) / (w * w)
            a, b = y + 26 + round(10 * k), 0 if k < .5 else round(26 * (k - .5))
            if not b:
                t.ret(x + i, a, 1, 2, "#8A6A48")
                continue
            t.ret(x + i, a, 1, b, CEU), t.ret(x + i, a, 1, 1, tm(CEU, .4)), t.ret(x + i, a + b - 1, 1, 1, tm(CEU, -.35))
            for v, c in ((3, SOL), (6, ROSA), (9, SOL)):
                t.ret(x + i, a + v, 1, 1, c) if v < b - 1 else None
        loja.lampiao(t, x + w // 2 - 5, y + 6)
        cabaca(t, x + w - 13, y + h - 18)

    return loja.janela(VERMELHO, fora, "#6A4630", semente=17, folha=folha, dentro=dentro)
