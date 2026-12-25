"""O povo das vilas: comerciantes e moradores, feitos no ateliê de gente (gente.py).

Cada ofício tem duas pessoas (0 e 1), de gênero, idade e pele diferentes, com a mesma ideia de roupa: dá para saber o que a
pessoa vende antes de falar com ela. A roupa sai do kit abaixo (cabelo, chapéu, avental, saia, estampa) mais os volumes de
cada ofício.

Uso: python ferramentas/gente_do_povo.py [--ver pasta] [ofício ...]
"""
import math
import random
import sys
from pathlib import Path

from gente import Boneco, FACES, LADOS, mistura, rosto, tom
from gente_dos_vizinhos import VIZINHOS
from gente_roupas import *

PRATA = "#7E766C"  # sobrancelha de quem tem o cabelo branco: branca, ela some no branco do olho

# ---------------------------------------------------------------- os ofícios

def bodega(v):
    """Secos e molhados: suspensório, lápis na orelha, a caderneta do fiado e um molho de chaves."""
    b = Boneco(f"bodega_{v}")
    c = b.corpo()
    if v == 0:
        pele, cab = ROSADA, GRISALHO
        rosto(c["cabeca"], pele, olho=OLHO_AZUL, sobrancelha=cab, idade=1, bochecha="#C4583A")
        raiz(c, cab, 0, 4)
        c["cabeca"].pintar(tom(pele, 0.08), "pele", "cima")
        q = b.caixa("hat", (-4, 27, -4), (8, 3, 8), "coroa", inflar=0.4).pintar(cab, "cabelo")
        cortar(q, "frente", 0, 0, 7, 2), cortar(q, "cima", 0, 0, 7, 7), cortar(q, "baixo", 0, 0, 7, 7), cortar(q, "direita", 5, 1, 7, 2), cortar(q, "esquerda", 0, 1, 2, 2)
        bigode(b, cab, 1)
        camisa(b, c, "#F1E9D6", pele, gola="#D8CBB0")
        listras(c["corpo"], "#A9C4D8", passo=2)
        calca(b, c, "#5A4632")
    else:
        pele, cab = NEGRA, PRETO
        rosto(c["cabeca"], pele, sobrancelha=cab, moca=True, bochecha="#A8483A")
        black_power(b, c, cab)
        camisa(b, c, "#F2D58A", pele, gola="#C98A2A")
        calca(b, c, "#4A5A78")
    for x in (-3, 2):  # suspensório
        b.caixa("body", (x, 12, -2), (1, 12, 4), f"susp{x}", inflar=0.3).pintar("#A8322A", "pano").linha(-2, "#E2C27A")
    avental(b, "#3E6E5A", "pano", peito=False, ate=5, bolso="#356050")
    b.caixa("head", (-5.2, 28, -5) if v == 0 else (5.6, 31, -6), (1, 1, 6), "lapis", giro=(10, 0, 0)).pintar("#F2B632", "liso").pintar("#3A2A20", "liso", "frente").pintar("#E88A8A", "liso", "tras")
    o = b.osso("caderneta", "body", (4.6, 12, 0))
    q = b.caixa(o, (4, 7, -2), (1, 5, 4), "caderneta", inflar=0.1).pintar("#8E2A24", "couro")
    q.desenho("esquerda", 1, 1, ["ff", "..", "ff"], {"f": "#F2DDB0"}), q.pintar("#F2E6C8", "liso", ("frente", "baixo"))
    b.balanca(o, "z", 2, 0.05, passo=0), b.balanca(o, "x", 2, 0.07, passo=8)
    o = b.osso("chaves", "body", (-4.6, 12, -1))
    q = b.caixa(o, (-5, 8, -2), (0, 4, 3), "chaves")
    for l in ("direita", "esquerda"):
        q.desenho(l, 0, 0, [".a.", "a.a", "bab", "b.b"], {"a": "#D8B45A", "b": "#B9C2CC"})
    b.balanca(o, "x", 4, 0.09, passo=14)
    return b


def quitutes(v):
    """Quituteira de tabuleiro na cabeça: renda branca, saia de chita e colares."""
    b = Boneco(f"quitutes_{v}")
    c = b.corpo(fino=True)
    pele = (RETINTA, MORENA)[v]
    rosto(c["cabeca"], pele, sobrancelha=PRETO, moca=True, bochecha="#B8483A")
    raiz(c, PRETO, 0, 3)
    turbante(b, *(("#F6F0E2", "#F2B632"), ("#F2B632", "#D8432E"))[v])
    b.caixa("hat", (-3, 35, -3), (6, 2, 6), "rodilha").pintar(("#F2B632", "#D8432E")[v], "pano").linha(0, "#F6F0E2", passo=2)
    # o tabuleiro, com quitute de verdade em cima
    b.caixa("hat", (-7, 37, -7), (14, 1, 14), "tabuleiro").pintar(MADEIRA, "madeira").linha(0, tom(MADEIRA, -0.35))
    for i, (o, t) in enumerate((((-7, 38, -7), (14, 1, 1)), ((-7, 38, 6), (14, 1, 1)), ((-7, 38, -6), (1, 1, 12)), ((6, 38, -6), (1, 1, 12)))):
        b.caixa("hat", o, t, f"beira{i}").pintar(tom(MADEIRA, 0.1), "madeira")
    r = random.Random(3 + v)
    for i, (x, z) in enumerate(((-5, -5), (-2, -5), (1, -5), (4, -5), (-5, -1), (3, -1), (-5, 3), (-2, 3), (1, 3), (4, 3))):
        cor = ("#E0912E", "#F6F0E2", "#EFA9B4", "#F0BE58")[(i + v) % 4]
        q = b.caixa("hat", (x - 0.5, 38, z - 0.5), (2, 2, 2), f"quitute{i}", giro=(0, r.randrange(0, 60), 0)).pintar(cor, "pele")
        q.pintar(tom(cor, 0.25), "pele", "cima")
    q = b.caixa("hat", (-2, 38, -2), (4, 3, 4), "bolo").pintar("#F3C23E", "palha").pintar("#FFF6D0", "liso", "cima")
    # bata de renda, com babado no ombro
    branco = "#F6F0E2"
    camisa(b, c, branco, pele, manga="curta")
    q = b.caixa("body", (-5, 19, -3), (10, 4, 6), "babado").pintar(branco, "linho")
    for lado in LADOS:
        for x in range(q.medida(lado)[0]):
            q.ponto(lado, x, 3, None if x % 2 else tom(branco, -0.1)), q.ponto(lado, x, 1, tom(branco, -0.25) if x % 2 else branco)
    q.desenho("frente", 3, 0, ["pppp", ".pp."], {"p": pele}), q.pintar(pele, "pele", "cima", x0=3, x1=6, y0=1, y1=4)
    colares(b, *(("#D8432E", "#F2B632", "#F6F0E2"), ("#2E7AB8", "#F6F0E2", "#D8432E"))[v])
    cor, flores = (("#C9302E", ("#F6D04A", "#F6F0E2", "#EE8AA0")), ("#2A6FB0", ("#F2F0E0", "#F6D04A", "#EE6A5A")))[v]
    saia(b, c, cor, pele, estampa=lambda q: chita(q, flores, semente=5 + v), barra=branco, cor_pe="#8A5A34")
    b.caixa("body", (-4, 12, -2), (8, 2, 4), "faixa", inflar=0.7).pintar(branco, "pano").linha(-1, tom(branco, -0.25))
    for osso, x in (("right_arm", -7), ("left_arm", 4)):
        b.caixa(osso, (x, 13, -2), (3, 1, 4), f"pulseira{x}", inflar=0.3).pintar("#E8B23C", "metal")
    return b


def racao(v):
    """Da casa de ração: macacão, saco às costas e um pintinho que escolheu o chapéu como poleiro."""
    b = Boneco(f"racao_{v}")
    c = b.corpo()
    if v == 0:
        pele = ROSADA
        rosto(c["cabeca"], pele, olho=OLHO_VERDE, sobrancelha=ACOBREADO, bochecha="#D86A4A")
        curto(b, c, ACOBREADO)
        q = b.caixa("head", (-4, 24, -4), (8, 2, 8), "barbinha", inflar=0.2).pintar(ACOBREADO, "cabelo")
        cortar(q, "cima", 0, 0, 7, 7), cortar(q, "tras", 0, 0, 7, 1), cortar(q, "frente", 1, 0, 6, 0), cortar(q, "direita", 0, 0, 4, 1), cortar(q, "esquerda", 3, 0, 7, 1)
        camisa(b, c, "#E9DFC8", pele)
        xadrez(c["corpo"], "#C8503A")
        jeans = "#3E5E8C"
    else:
        pele = AREIA
        rosto(c["cabeca"], pele, olho=OLHO_PRETO, sobrancelha=PRETO, moca=True, bochecha="#C4583A")
        tranca(b, c, PRETO, "#F2B632", -1)
        camisa(b, c, "#F2C84A", pele)
        bolinhas(c["corpo"], "#FFF3CE")
        jeans = "#2F6A62"
    calca(b, c, jeans)
    # macacão: peitilho com bolso de milho
    q = b.caixa("body", (-3, 12, -3), (6, 8, 1), "peitilho").pintar(jeans, "pano").linha(0, tom(jeans, 0.25), passo=2)
    q = b.caixa("body", (-2, 14, -4), (4, 4, 1), "bolso_milho").pintar(tom(jeans, 0.10), "pano").linha(-1, tom(jeans, -0.3))
    for x in range(4):
        q.ponto("frente", x, 0, "#F6C93A" if x % 2 else "#E09A1E"), q.ponto("cima", x, 0, "#FFE08A")
    q = b.caixa("body", (-4, 12, -2), (8, 6, 4), "cos", inflar=0.35).pintar(jeans, "pano").linha(0, tom(jeans, 0.2), passo=2)
    for x in (-3, 2):
        b.caixa("body", (x, 12, -2), (1, 12, 4), f"alca{x}", inflar=0.45).pintar(jeans, "pano", k=0.08).ponto("frente", 0, 4, "#E8B23C")
    chapeu_de_palha(b, fita=("#3E7A4A", "#B23A2E")[v])
    # o pintinho
    b.caixa("hat", (1, 35, -2), (4, 3, 4), "pinto").pintar("#FFD84A", "pena")
    q = b.caixa("hat", (1, 37, -4), (3, 3, 3), "pinto_c").pintar("#FFE06A", "pena")
    q.ponto("frente", 0, 1, "#1E1410"), q.ponto("frente", 2, 1, "#1E1410"), q.ponto("direita", 2, 1, "#1E1410"), q.ponto("esquerda", 0, 1, "#1E1410")
    b.caixa("hat", (2, 37, -5), (1, 1, 1), "pinto_b").pintar("#F08A24", "liso")
    # saco de milho
    o = b.osso("costas_saco", "body", (0, 20, 3))
    q = b.caixa(o, (-4, 11, 2), (8, 9, 5), "saco").pintar(JUTA, "linho")
    q.linha(3, "#B23A2E").linha(4, tom("#B23A2E", -0.2))
    q.desenho("tras", 2, 5, ["..rr", "rrr.", ".rrr"], {"r": "#7A4A2A"})
    b.caixa(o, (-3, 20, 3), (6, 2, 3), "saco_boca").pintar(JUTA, "linho", k=0.05).linha(-1, "#7A4A2A").pintar("#F2C230", "palha", "cima")
    return b


def ferraria(v):
    """Ferreiro: avental de couro chamuscado, óculos de forja na testa, luvas e o martelo na cinta."""
    b = Boneco(f"ferraria_{v}")
    c = b.corpo(tronco=(10, 12, 5) if v == 0 else (8, 12, 4), braco=(4, 12, 4))
    pele = (EBANO, PORCELANA)[v]
    if v == 0:
        rosto(c["cabeca"], pele, olho=OLHO_PRETO, sobrancelha=PRETO, bravo=1)
        raiz(c, PRETO, 0, 2, 4)
        barba(b, PRETO, 2)
    else:
        rosto(c["cabeca"], pele, olho=OLHO_AZUL, cilio=CILIO, sobrancelha=tom(LOIRO, -0.35), moca=True, bochecha="#C4583A")
        coque(b, c, LOIRO, "#E8B23C")
        c["cabeca"].ponto("frente", 6, 5, mistura(pele, "#1C1517", 0.6)), c["cabeca"].ponto("frente", 7, 6, mistura(pele, "#1C1517", 0.5))
    # óculos de forja
    q = b.caixa("hat", (-4, 29, -4), (8, 2, 8), "tira", inflar=0.5).pintar(COURO, "couro")
    cortar(q, "cima", 0, 0, 7, 7), cortar(q, "baixo", 0, 0, 7, 7)
    for x in (-4, 1):
        q = b.caixa("hat", (x, 29, -6), (3, 3, 2), f"lente{x}").pintar("#B5653A", "metal").pintar("#2A2430", "liso", "frente", 1, 1, 1, 1)
        q.ponto("frente", 1, 1, "#F2A03A", True), q.linha(0, "#E0A060", "frente")
    tw = 10 if v == 0 else 8
    camisa_cor = ("#8C8478", "#C9BFA8")[v]
    c["corpo"].pintar(camisa_cor, "linho")
    for xx in ("bd", "be"):
        c[xx].pintar(camisa_cor, "linho", y1=3).pintar(pele, "pele", y0=4)
    calca(b, c, "#3A3230", cor_pe="#4A2E1E")
    couro = "#6E4024"
    f = -3.5 if v == 0 else -3
    q = b.caixa("body", (-3, 13, f - 0.5 if v == 0 else -3), (6, 9, 1), "peitilho").pintar(couro, "couro").linha(0, "#C98A4A", passo=2)
    q.desenho("frente", 1, 3, [".kk.", "kkkk", "..k."], {"k": tom(couro, -0.45)})
    for x in (-3, 2):
        b.caixa("body", (x, 13, -tw / 4), (1, 11, 5 if v == 0 else 4), f"alca{x}", inflar=0.4).pintar(tom(couro, -0.2), "couro")
    b.caixa("body", (-tw / 2, 12, -2.5 if v == 0 else -2), (tw, 2, 5 if v == 0 else 4), "cinta", inflar=0.5).pintar(tom(couro, -0.35), "couro").desenho("frente", tw // 2 - 1, 0, ["aa", "aa"], {"a": "#C9D0D8"})
    o = b.osso("avental", "body", (0, 12.5, f))
    q = b.caixa(o, (-tw / 2, 4, f - 0.6), (tw, 9, 1), "avental").pintar(couro, "couro").linha(-1, tom(couro, -0.5))
    q.franja("frente", sorte=2, maximo=1), q.desenho("frente", 1, 4, ["k..", "kk.", ".k."], {"k": tom(couro, -0.5)}), q.ponto("frente", tw - 2, 7, "#F2701E", True), q.ponto("frente", tw - 3, 6, tom(couro, -0.5))
    b.balanca(o, "x", 1.2, 0.06, passo=-20)
    # luvas grossas
    x0 = -tw / 2 - 4
    for osso, x in (("right_arm", x0), ("left_arm", tw / 2)):
        q = b.caixa(osso, (x, 12, -2), (4, 5, 4), f"luva{osso}", inflar=0.45).pintar("#4E3020", "couro").linha(0, "#C98A4A")
    # martelo na cinta
    o = b.osso("martelo", "body", (tw / 2 + 0.6, 13, 0))
    b.caixa(o, (tw / 2 + 0.5, 5, 0), (1, 9, 1), "cabo").pintar(MADEIRA, "madeira")
    b.caixa(o, (tw / 2, 13, -2), (2, 2, 5), "cabeca_m").pintar("#8E9AA8", "metal")
    b.balanca(o, "x", 2.5, 0.07, passo=10)
    return b


def raizes(v):
    """Raizeira: o cesto de erva fresca às costas, maços na cintura e a garrafada na cinta."""
    b = Boneco(f"raizes_{v}")
    c = b.corpo(fino=v == 0)
    verdes = ("#4E8A3E", "#7AA84A", "#2F6E4E")
    if v == 0:
        pele = CANELA
        rosto(c["cabeca"], pele, sobrancelha=GRISALHO, idade=1, moca=True, bochecha="#B8583A")
        raiz(c, GRISALHO, 1, 4)
        lenco_na_cabeca(b, "#3E7E52", lambda q: bolinhas(q, "#E6EDB8"))
        for lado in (-1, 1):
            tranca(b, c, GRISALHO, "#D8582E", lado, 16, -3.6, cabelo=False)
        camisa(b, c, "#F1E6CC", pele)
        saia(b, c, "#7E4668", pele, estampa=lambda q: chita(q, ("#E8C05A", "#F1E6CC", "#D88AA8"), folha="#6EA04A", semente=8), barra="#E2C27A")
        xale(b, "#C98A3A", "#F2D9A0", ponto="#DCA557", braco=3)
    else:
        pele = RETINTA
        rosto(c["cabeca"], pele, sobrancelha=PRETO, bochecha="#9A4030")
        curto(b, c, PRETO)
        chapeu_de_palha(b, fita="#4E8A3E", copa=3)
        folhagem(b, "hat", 2, 32, -5, 2, 2, 2, "#5E9A46", ("#F6D04A", "#F2F0E0"), 5, "ramo_chapeu")
        camisa(b, c, "#EFE3C6", pele, manga="curta", gola="#7AA84A")
        calca(b, c, "#6A5A3E", pele, "sandalia", barra=7)
        colete(b, "#5E7A3E", "pano", "#D9C08A")
        colares(b, "#8E4A2A")
    # o cesto, cheio até a boca
    o = b.osso("costas_cesto", "body", (0, 20, 3))
    cesto(b, o, -5, 12, 2.6, 10, 9, 6, faixa="#8E4A2A")
    folhagem(b, o, -4, 20, 3.6, 3, 4, 3, verdes[0], ("#F2F0E0",), 11 + v, "erva_a")
    folhagem(b, o, -1, 20, 4.6, 3, 6, 3, verdes[1], ("#F6D04A", "#F2A03A"), 21 + v, "erva_b")
    folhagem(b, o, 2, 20, 3.6, 3, 3, 3, verdes[2], ("#C58AD8", "#E8D0F0"), 31 + v, "erva_c")
    alcas(b, "#8E5A34")
    # maços e garrafada
    f = -5 if v == 0 else -3.4
    colo = b.osso("avental", "body", (0, 12.5, -2.8))
    for i, (x, cor, flor) in enumerate(((-4, verdes[1], None), (-1, "#8A9E6E", "#C58AD8"))):
        o = b.osso(f"maco{i}", colo, (x + 1.5, 13, f))
        maco(b, o, x, 6.5, f, cor, flor, 40 + i + v)
        b.balanca(o, "x", 2, 0.06, i, passo=-14)
    o = b.osso("garrafada", colo, (3, 13, f + 1))
    garrafa(b, o, 2.2, 8, f - 0.4, ("#3E7A4E", "#A8642A")[v])
    b.balanca(o, "x", 1.5, 0.07, 1, passo=-12)
    return b


def armarinho(v):
    """Do armarinho: três peças de pano às costas, fita métrica no pescoço e a almofadinha de alfinete no pulso."""
    b = Boneco(f"armarinho_{v}")
    c = b.corpo(fino=True)
    if v == 0:
        pele = PORCELANA
        rosto(c["cabeca"], pele, olho=OLHO_VERDE, cilio=CILIO, sobrancelha=ACOBREADO, idade=1, moca=True, bochecha="#E07A6A", boca="#B83A4A")
        coque(b, c, ACOBREADO, alto=29)
        for s, cor in ((-1, "#D8432E"), (1, "#2E8AB0")):  # agulhas de tricô no coque
            o = b.osso(f"agulha{s}", "hat", (0, 31, 5.5), (0, 0, 52 * s))
            b.caixa(o, (-0.5, 25, 5), (1, 13, 1), f"agulha{s}", inflar=-0.28).pintar("#E6E8EC", "metal")
            b.caixa(o, (-0.5, 37, 5), (1, 1, 1), f"bolinha{s}", inflar=0.2).pintar(cor, "liso")
        oculos(b, "#8E2A3A", "#DCECF2")
        camisa(b, c, "#2E8A8A", pele, "pano", "longa", "#F2E6C8")
        bolinhas(c["corpo"], "#BFE3DA"), [bolinhas(c[x], "#BFE3DA") for x in ("bd", "be")]
        for x in ("bd", "be"):
            c[x].pintar(pele, "pele", y0=10)
        saia(b, c, "#2E8A8A", pele, estampa=lambda q: bolinhas(q, "#BFE3DA"), barra="#F2E6C8", cor_pe="#7A2A34")
        avental(b, "#F6EBD2", ate=5, largo=6, bolso="#E8B4A0", tira="#D8583A")
        f = -4
    else:
        pele = NEGRA
        rosto(c["cabeca"], pele, sobrancelha=PRETO, bochecha="#A8483A")
        curto(b, c, PRETO), bigode(b, PRETO)
        boina(b, "#7A2E5E")
        camisa(b, c, "#F4EBD6", pele, "linho", "longa", "#D8C8A4")
        c["corpo"].desenho("frente", 3, 1, ["aa", "aa", ".a"], {"a": "#E0A030"})
        calca(b, c, "#3A4A6E", cor_pe="#5A2E22")
        q = colete(b, "#C8503A", "pano", "#F2DDB0", aberto=1)
        r = random.Random(12)
        retalhos = ("#C8503A", "#E0A030", "#2E8A8A", "#7A2E5E", "#5E8A3E", "#E8B4A0", "#2A5A8A")
        for lado in LADOS:  # retalho por retalho, com o alinhavo aparecendo
            w, h = q.medida(lado)
            for x0 in range(0, w, 3):
                for y0 in range(0, h, 3):
                    cor = r.choice(retalhos)
                    for x in range(x0, min(w, x0 + 3)):
                        for y in range(y0, min(h, y0 + 3)):
                            if q.cor(lado, x, y)[3]:
                                q.ponto(lado, x, y, "#F6E8C8" if (x == x0 or y == y0) and (x + y) % 2 else tom(cor, r.uniform(-0.08, 0.1)))
        f = -3
    # peças de pano às costas
    o = b.osso("costas_panos", "body", (0, 20, 3))
    pecas = ((-5.4, 16, "#D8432E", lambda q: chita(q, ("#F6D04A", "#F6F0E2"), semente=3)), (-1.5, 19, "#F2B632", lambda q: listras(q, "#D8762A", passo=3)),
             (2.4, 14, "#2E6EB0", lambda q: bolinhas(q, "#EAF2F6")))
    for i, (x, h, cor, est) in enumerate(pecas if v == 0 else pecas[::-1]):
        x = pecas[i][0]
        rolo_de_pano(b, o, x, 11, 2.8, h, cor, est, f"rolo{i}")
    b.caixa(o, (-6, 15, 2.6), (12, 1, 4), "tira_rolos", inflar=0.2).pintar("#7A4A2A", "couro")
    alcas(b, "#7A4A2A")
    # fita métrica
    q = b.caixa("body", (-4, 14, -3), (8, 10, 6), "fita", inflar=0.62)
    for l in FACES:
        w, h = q.medida(l)
        cortar(q, l, 0, 0, w - 1, h - 1)
    for x, ate in ((1, 9), (6, 6)):
        for y in range(ate + 1):
            q.ponto("frente", x, y, "#3A2A20" if y % 3 == 2 else "#FFE04A")
        for z in range(6):
            q.ponto("cima", x, z, "#3A2A20" if z % 3 == 1 else "#FFE04A")
    for x in range(1, 7):
        q.ponto("tras", x, 0, "#3A2A20" if x % 3 == 2 else "#FFE04A")
    # almofadinha de alfinete
    q = b.caixa("left_arm", (4, 13, -2.6), (3, 2, 3), "almofada", inflar=0.35).pintar("#D8323A", "pano").pintar("#4E8A3E", "liso", "baixo")
    for x, y, cor in ((0, 0, "#FFE04A"), (2, 1, "#EAF2F6"), (1, 2, "#7AD0E8")):
        q.ponto("cima", x, y, cor)
    for i, (x, cor) in enumerate(((4.4, "#FFE04A"), (6, "#7AD0E8"))):
        b.caixa("left_arm", (x, 15, -1.8 - i), (1, 1, 1), f"alfinete{i}", inflar=-0.25).pintar(cor, "liso")
    # tesoura de costura na cinta
    o = b.osso("tesoura", "body", (-4.6, 13, 0))
    q = b.caixa(o, (-4.8, 7, -2), (0, 6, 3), "tesoura")
    for l in ("direita", "esquerda"):
        q.desenho(l, 0, 0, ["r.r", "rrr", ".m.", ".m.", ".m.", ".m."], {"r": "#D8583A", "m": "#C9D2DC"})
    b.balanca(o, "x", 3, 0.08, passo=12)
    return b


def olaria(v):
    """Oleira: pote na cabeça, barro até o cotovelo e o avental de quem não economiza argila."""
    b = Boneco(f"olaria_{v}")
    c = b.corpo(fino=v == 0)
    barro = "#B5623A"
    pele = (DOURADA, OLIVA)[v]
    if v == 0:
        rosto(c["cabeca"], pele, olho=OLHO_PRETO, sobrancelha=PRETO, moca=True, bochecha="#C4583A")
        comprido(b, c, PRETO, 19)
        lenco_na_cabeca(b, "#E8D6B0", lambda q: listras(q, "#C8503A", passo=4), no="nenhum")
        b.caixa("hat", (-3, 32.4, -3), (6, 1, 6), "rodilha", inflar=0.3).pintar("#D8583A", "pano").linha(0, "#F2DDB0", passo=2)
        pote(b, "hat", 0, 34, 0, barro)
        camisa(b, c, "#E9B44A", pele, manga="curta", gola="#F6E8C8")
        saia(b, c, "#4E6A8A", pele, estampa=lambda q: listras(q, "#6E8CB0", passo=3), barra="#E8D6B0")
        f = -4
    else:
        rosto(c["cabeca"], pele, olho=OLHO_MEL, sobrancelha=CAFE, idade=1, bochecha="#D06A4A")
        curto(b, c, CAFE), barba(b, CAFE)
        chapeu_de_palha(b, fita=barro, copa=3)
        camisa(b, c, "#7E9AA8", pele)
        calca(b, c, "#6E5A44", pele, "sandalia", barra=8)
        # jacá às costas com a louça da semana
        o = b.osso("costas_jaca", "body", (0, 20, 3))
        cesto(b, o, -6, 11, 2.6, 12, 7, 7, "#A87A40", "jaca")
        pote(b, o, -2, 17.5, 6.4, barro, nome="pote_a")
        pote(b, o, 4.4, 18, 4.2, "#8E4A2E", "#E8B45A", "pote_b", False), pote(b, o, 4, 18, 8.4, "#D88A54", "#7A3A24", "pote_c", False)
        alcas(b, "#7A4A2A")
        f = -3
    # barro nos braços: borda torta e respingo
    r = random.Random(4 + v)
    for x in ("bd", "be"):
        for lado in LADOS:
            w, h = c[x].medida(lado)
            for i in range(w):
                for y in range(6 + r.randint(0, 2), h):
                    c[x].ponto(lado, i, y, tom(barro, r.choice((0.1, 0, -0.08, -0.16))))
                if r.random() < 0.4:
                    c[x].ponto(lado, i, 5, barro)
        c[x].pintar(barro, "pele", "baixo")
    q = avental(b, "#D9C7A2", "linho", ate=4, tira="#8E6A44")
    for alvo in (q, b.caixas["peitilho"]):
        w, h = alvo.medida("frente")
        for _ in range(w * h // 5):  # mão limpa no avental
            x, y = r.randrange(w), r.randrange(h)
            alvo.ponto("frente", x, y, tom(barro, r.uniform(-0.1, 0.15)))
            if r.random() < 0.5 and y + 1 < h:
                alvo.ponto("frente", x, y + 1, tom(barro, -0.1))
    q.desenho("frente", 1, 3, ["a.a.", "aaaa", ".aa."], {"a": tom(barro, 0.05)})
    c["cabeca"].ponto("frente", 6, 5, tom(barro, 0.1)), c["cabeca"].ponto("frente", 7, 4, barro)
    # estecas de madeira na cinta
    for i, x in enumerate((3.6, 4.6)):
        b.caixa("body", (x, 11 + i, -1.5 + i), (1, 5, 1), f"esteca{i}", inflar=-0.1, giro=(0, 0, -8 - 6 * i)).pintar(MADEIRA, "madeira").linha(0, barro)
    return b


def barbearia(v):
    """Da barbearia: jaleco listrado, toalha no ombro, pente e tesoura no bolso e um penteado que é a propaganda da casa."""
    b = Boneco(f"barbearia_{v}")
    c = b.corpo(fino=v == 1)
    if v == 0:
        pele = ROSADA
        rosto(c["cabeca"], pele, olho=OLHO_MEL, sobrancelha=PRETO, bochecha="#D86A4A")
        curto(b, c, PRETO, 1)
        for lado in ("frente", "cima", "tras"):  # brilhantina
            for y in range(b.caixas["cabelo"].medida(lado)[1]):
                if b.caixas["cabelo"].cor(lado, 2, y)[3]:
                    b.caixas["cabelo"].ponto(lado, 2, y, "#56607E")
        b.caixas["topete"].coluna("cima", 1, "#56607E").coluna("frente", 1, "#56607E")
        bigode(b, PRETO, 2)
        camisa(b, c, "#F4F2EA", pele, "linho", "longa", "#C83A3A")
        jaleco = "#F4F2EA"
        for x in ("corpo", "bd", "be"):
            listras(c[x], "#7EB6D8", passo=3)
        for x in ("bd", "be"):
            c[x].pintar(pele, "pele", y0=10).linha(9, "#C83A3A")
        calca(b, c, "#2E3448", cor_pe="#3A2420")
        q = b.caixa("body", (-4, 7, -2), (8, 17, 4), "jaleco", inflar=0.35).pintar(jaleco, "linho")
        listras(q, "#7EB6D8", passo=3), q.linha(-1, "#C83A3A"), q.coluna("frente", 4, "#C83A3A"), cortar(q, "baixo", 0, 0, 7, 3), cortar(q, "cima", 2, 0, 5, 3)
        cortar(q, "frente", 4, 13, 4, 16), q.desenho("frente", 2, 0, ["pppp", ".pp."], {"p": pele})
        # gravata-borboleta
        for s in (-1, 1):
            b.caixa("body", (0 if s > 0 else -2, 21, -3.4), (2, 2, 1), f"gravata{s}", giro=(0, 0, 12 * s)).pintar("#C83A3A", "pano")
        b.caixa("body", (-0.5, 21.5, -3.8), (1, 1, 1), "gravata_no").pintar("#8E2430", "liso")
        bx = -3.4
    else:
        pele = NEGRA
        rosto(c["cabeca"], pele, sobrancelha=PRETO, moca=True, bochecha="#B0483A", boca="#A83848")
        raiz(c, PRETO, 1, 3)
        # corte de prateleira com a ponta dourada
        q = b.caixa("hat", (-4, 31, -4), (8, 6, 8), "alto", inflar=0.35).pintar(PRETO, "cabelo")
        r = random.Random(3)
        for lado in (*LADOS, "cima"):
            w, h = q.medida(lado)
            for x in range(w):
                for y in range(h):
                    if r.random() < (0.72 if lado == "cima" else (0.95, 0.6, 0.2, 0, 0, 0)[y]):
                        q.ponto(lado, x, y, tom("#E0A636", r.uniform(-0.2, 0.2)))
        # pente-garfo espetado no alto
        o = b.osso("garfo", "hat", (3, 34, 2), (0, 0, -20))
        b.caixa(o, (1, 36, 1), (4, 4, 1), "garfo").pintar("#D8432E", "liso").desenho("frente", 1, 1, ["kk", "kk"], {"k": "#6E1E1A"}).desenho("tras", 1, 1, ["kk", "kk"], {"k": "#6E1E1A"})
        b.caixas["cabeca"].ponto("direita", 5, 6, "#F2C85A"), b.caixas["cabeca"].ponto("esquerda", 2, 6, "#F2C85A")
        camisa(b, c, "#F6F2EA", pele, "linho", "dobrada", "#D8D2C4")
        calca(b, c, "#26283A", cor_pe="#8E2A34")
        q = colete(b, "#C83A3A", "pano", "#F2DDB0", aberto=1)
        for lado in LADOS:  # listra de poste de barbeiro
            w, h = q.medida(lado)
            for x in range(w):
                for y in range(h):
                    if q.cor(lado, x, y)[3]:
                        q.ponto(lado, x, y, tom(("#C83A3A", "#F6F2EA", "#2E5EA0", "#F6F2EA")[((x + y) // 2) % 4], -0.012 * y))
        bx = -3
    toalha(b, ("#3E9A9A", "#F2D58A")[v], ("#F2F0E4", "#C8762A")[v])
    # bolso com pente e tesoura
    q = b.caixa("body", (bx, 16, -3.2), (3, 3, 1), "bolso_b").pintar("#E6E2D4", "linho").linha(0, "#C83A3A")
    b.caixa("body", (bx, 19, -3), (1, 2, 1), "pente", inflar=-0.1).pintar("#2A2226", "liso")
    b.caixa("body", (bx + 1.8, 18.8, -3), (1, 2, 1), "tesoura", inflar=-0.1).pintar("#D2DAE4", "metal").ponto("frente", 0, 0, "#D8A03A")
    # borrifador na cinta
    o = b.osso("borrifador", "body", (4.6, 13, 0))
    q = b.caixa(o, (4, 8, -1.5), (3, 4, 3), "vidro").pintar("#7AC6D8", "metal").linha(1, "#CFEFF4")
    b.caixa(o, (5, 12, -0.5), (1, 1, 1), "gargalo").pintar("#D8B45A", "metal")
    b.caixa(o, (4.5, 13, -2), (2, 1, 3), "bico").pintar("#D8432E", "liso")
    b.balanca(o, "x", 2, 0.07, passo=8)
    return b


GRAVURAS = (["k.k", "kkk", ".k."], ["kk.", ".kk", "k.k"], [".k.", "kkk", ".k."], ["kkk", "k.k", "kkk"])


def varal_de_cordel(b, z, y=18):
    """Barbante de ombro a cintura com os folhetos presos, cada um com a sua gravura."""
    r = b.caixa("body", (-4, 12, -2), (8, 12, 4), "barbante", inflar=0.75)
    for f in FACES:
        w, h = r.medida(f)
        cortar(r, f, 0, 0, w - 1, h - 1)
    for i, (x, yy, cor) in enumerate(((-3.8, y + 1, "#F2A0B4"), (-0.6, y - 1, "#F6D04A"), (2, y - 3, "#8EC8E0"))):
        o = b.osso(f"folheto{i}", "body", (x + 1.5, yy + 1, z))
        q = b.caixa(o, (x, yy - 4, z - 0.4), (3, 5, 1), f"folheto{i}", inflar=-0.1).pintar(cor, "linho")
        q.desenho("frente", 0, 1, GRAVURAS[i], {"k": "#1E1618"}), q.ponto("frente", 1, 0, "#7A4A2A")
        b.balanca(o, "x", 2.5, 0.08, i * 1.7, passo=-12, vento=5)
    for x in range(8):
        r.ponto("frente", x, 1 + round(x * 5 / 7), "#E8D6A8")
    return r


def cordel(v):
    """Cordelista: folheto no barbante, viola às costas e um verso pronto."""
    b = Boneco(f"cordel_{v}")
    c = b.corpo(fino=v == 1)
    if v == 0:
        pele = NEGRA
        rosto(c["cabeca"], pele, sobrancelha=GRISALHO, idade=1, bochecha="#A8483A")
        curto(b, c, GRISALHO), bigode(b, GRISALHO, 1)
        chapeu_de_couro(b)
        camisa(b, c, "#F0E2C0", pele, manga="longa", gola="#C8A05A")
        calca(b, c, "#6A5238", cor_pe="#5E3420")
        q = colete(b, "#8E5530", "couro", "#E2C27A")
        for lado in ("tras",):
            q.desenho(lado, 2, 4, [".aa.", "abba", "abba", ".aa."], {"a": "#E2C27A", "b": "#C8503A"})
        viola(b)
    else:
        pele = PORCELANA
        rosto(c["cabeca"], pele, olho=OLHO_VERDE, cilio=CILIO, sobrancelha=ACOBREADO, moca=True, bochecha="#E07A6A")
        comprido(b, c, ACOBREADO, 18)
        r = random.Random(5)
        for x in (b.caixas["cabelao"], b.caixas["cabelo"]):  # cacheado
            for lado in LADOS:
                w, h = x.medida(lado)
                for i in range(w):
                    for j in range(h):
                        if x.cor(lado, i, j)[3] and (i + j // 2) % 3 == 0:
                            x.ponto(lado, i, j, tom(ACOBREADO, r.choice((0.28, 0.16, -0.3))))
        boina(b, "#2E6A5A"), oculos(b, "#2A2226", "#DCECF2")
        camisa(b, c, "#2A2A3E", pele, "pano", "dobrada", "#5A5A7A")
        saia(b, c, "#E0A030", pele, estampa=lambda q: chita(q, ("#C8303A", "#2E6EB0", "#F6F0E2"), semente=9), barra="#2A2A3E", cor_pe="#6E2E24")
        viola(b, "#A8482E", -28)
        # pandeiro na cinta
        o = b.osso("pandeiro", "body", (5.4, 13, 0))
        q = b.caixa(o, (5, 7, -3), (1, 6, 6), "pandeiro", inflar=0.1).pintar("#B5672E", "madeira").pintar("#F2E6CC", "liso", ("esquerda", "direita"), 1, 1, 4, 4)
        for lado in ("esquerda", "direita"):
            for x, y in ((0, 0), (5, 0), (0, 5), (5, 5)):
                q.ponto(lado, x, y, None)
        q.linha(2, "#F2D27A", ("frente", "tras", "cima"))
        b.balanca(o, "x", 3, 0.08, passo=12)
    varal_de_cordel(b, -3 if v == 0 else -3)
    return b


def bateia(b, cor="#8E5A34", z=2.6, fundo="#6A4026", ouro=True):
    """A bateia de madeira, redonda, presa às costas como um escudo."""
    o = b.osso("costas_bateia", "body", (0, 18, z + 1), (0, 0, 10))
    fora = [(0, 3), (1, 1), (2, 1), (3, 0)]
    q = b.caixa(o, (-6, 11, z), (12, 12, 2), "bateia").pintar(cor, "madeira")
    for lado in ("frente", "tras"):
        for x in range(12):
            for y in range(12):
                d = math.hypot(x - 5.5, y - 5.5)
                if d > 6.2:
                    q.ponto(lado, x, y, None)
                elif d < 4.6:
                    q.ponto(lado, x, y, tom(fundo, 0.10 - 0.05 * d + (0.08 if (x + y) % 3 == 0 else 0)))
    for lado, n in (("direita", 12), ("esquerda", 12)):
        for y in (0, 1, 2, 9, 10, 11):
            for x in range(2):
                q.ponto(lado, x, y, None)
    for lado in ("cima", "baixo"):
        for x in (0, 1, 2, 9, 10, 11):
            for y in range(2):
                q.ponto(lado, x, y, None)
    if ouro:
        for x, y in ((4, 6), (6, 7), (7, 5), (5, 8)):
            q.ponto("tras", x, y, "#FFE07A", True)
    return q


def garimpo(v):
    """Do garimpo: bateia às costas, picareta na cinta, lampião aceso e uma pepita que só se mostra a quem é de confiança."""
    b = Boneco(f"garimpo_{v}")
    c = b.corpo()
    if v == 0:
        pele = ROSADA
        rosto(c["cabeca"], pele, olho=OLHO_AZUL, sobrancelha=PRATA, idade=2, bochecha="#D8705A")
        curto(b, c, BRANCO), barba(b, BRANCO, 5), temporas(b)
        b.caixas["barba"].ponto("frente", 4, 1, "#FFD04A", True)  # o dente de ouro
        # chapéu surrado, de aba caída e remendo
        q = b.caixa("hat", (-6, 30, -6), (12, 1, 12), "aba", giro=(4, 0, -4), pivo=(0, 30, 0)).pintar("#7E6A4A", "couro")
        for lado, x, y in (("cima", 0, 3), ("cima", 11, 8), ("cima", 10, 0), ("cima", 3, 11), ("baixo", 0, 3), ("baixo", 11, 8), ("baixo", 10, 0), ("baixo", 3, 11)):
            q.ponto(lado, x, y, None)
        q = b.caixa("hat", (-4, 31, -4), (8, 4, 8), "copa", inflar=0.1).pintar("#7E6A4A", "couro").linha(-1, "#4A3A28").linha(0, tom("#7E6A4A", -0.2))
        q.desenho("frente", 5, 0, ["ss", "ss"], {"s": "#A8503A"}), q.desenho("cima", 2, 2, ["....", ".kk.", ".kk.", "...."], {"k": "#5A4A32"})
        camisa(b, c, "#B0503E", pele)
        calca(b, c, "#4E5E78", cor_pe="#4A3020")
        for x in (-3, 2):
            b.caixa("body", (x, 12, -2), (1, 12, 4), f"susp{x}", inflar=0.3).pintar("#4A3626", "couro")
        cinto(b, "#4A3020")
        c["pe"].desenho("frente", 1, 4, ["ss", "ss"], {"s": "#8E7A4A"})
    else:
        pele = DOURADA
        rosto(c["cabeca"], pele, olho=OLHO_PRETO, sobrancelha=PRETO, moca=True, bochecha="#C4583A")
        tranca(b, c, PRETO, "#E8B23C", 1, 15)
        lenco_na_cabeca(b, "#C8762A", lambda q: bolinhas(q, "#F6E0B0"), no="frente")
        # lupa de avaliar pedra num olho
        q = b.caixa("head", (0.7, 26.6, -5.4), (2, 2, 2), "lupa", inflar=0.25).pintar("#D8A83A", "metal").pintar("#8ED8E8", "liso", "frente")
        q.ponto("frente", 0, 0, "#E8FAFF", True)
        b.caixa("head", (-4, 29, -4), (8, 1, 8), "tira_lupa", inflar=0.62).pintar(COURO, "couro")
        camisa(b, c, "#D8CDB0", pele)
        calca(b, c, "#5E4A38", cor_pe="#6E3A24")
        q = colete(b, "#4E6E5A", "pano", "#C8B07A")
        cinto(b, "#4A3020")
        for i, (x, cor) in enumerate(((-3.6, "#B46AE0"), (-1.4, "#5AD0E8"))):  # bolsinhos com a pedra aparecendo
            q = b.caixa("body", (x, 13.4, -3.4), (2, 3, 1), f"bolso_g{i}").pintar("#3E5A4A", "pano").linha(0, "#C8B07A")
            b.caixa("body", (x + 0.5, 16, -3.3), (1, 1, 1), f"gema{i}").pintar(cor, "liso", brilha=True)
    bateia(b)
    # correia da bateia
    r = b.caixa("body", (-4, 12, -2), (8, 12, 4), "correia", inflar=0.55)
    for f in FACES:
        w, h = r.medida(f)
        cortar(r, f, 0, 0, w - 1, h - 1)
    for y in range(12):
        x = 7 - round(y * 7 / 11)
        for i in (0, 1):
            if x - i >= 0:
                r.ponto("frente", x - i, y, tom("#5E3A24", 0.1 if y % 2 else -0.1))
    # picareta e lampião
    o = b.osso("picareta", "body", (-4.8, 12, 0), (0, 0, 8))
    b.caixa(o, (-5.4, 3, 0), (1, 11, 1), "cabo_p").pintar(MADEIRA, "madeira")
    q = b.caixa(o, (-5.4, 13, -4), (1, 2, 9), "ferro_p", inflar=0.05).pintar("#9AA6B4", "metal")
    for lado in ("direita", "esquerda"):
        q.ponto(lado, 0, 0, None), q.ponto(lado, 8, 0, None)
    b.balanca(o, "x", 1.5, 0.06, passo=8)
    o = b.osso("lampiao", "body", (5, 12.5, 0))
    b.caixa(o, (4.5, 11, -0.5), (1, 2, 1), "gancho", inflar=-0.2).pintar("#3A3438", "metal")
    q = b.caixa(o, (3.6, 6, -1.5), (3, 5, 3), "lampiao").pintar("#4A4450", "metal").pintar("#FFD27A", "liso", LADOS, 0, 1, 2, 3, brilha=True)
    for lado in LADOS:
        q.ponto(lado, 1, 2, "#FFF6D0", True), q.ponto(lado, 1, 3, "#FFA83A", True)
    b.balanca(o, "x", 3, 0.08, passo=14), b.balanca(o, "z", 2, 0.06)
    return b


def botequim(v):
    """Do botequim: pano no ombro, bule de café na cinta e canecas penduradas no avental."""
    b = Boneco(f"botequim_{v}")
    if v == 0:
        c = b.corpo(tronco=(10, 12, 6), braco=(4, 12, 4), perna=(5, 12, 5))
        pele = CLARA
        rosto(c["cabeca"], pele, sobrancelha=PRETO, bochecha="#E0705A", idade=1)
        curto(b, c, PRETO), bigode(b, PRETO, 1)
        # bibico branco de copeiro
        q = b.caixa("hat", (-4, 32, -5), (8, 3, 10), "bibico", giro=(-6, 0, 0)).pintar("#F6F2E6", "linho").linha(-1, "#C83A3A")
        b.caixa("hat", (-3, 35, -4), (6, 1, 8), "bibico2", giro=(-6, 0, 0)).pintar("#F6F2E6", "linho", k=0.05)
        for x in ("corpo", "bd", "be"):
            c[x].pintar("#F2D9A0", "linho")
        for x in ("bd", "be"):
            c[x].pintar(pele, "pele", y0=6).linha(5, "#C89A4A")
        c["corpo"].desenho("frente", 3, 0, ["pppp", ".pp."], {"p": pele})
        for x in ("pd", "pe"):
            c[x].pintar("#3E3A4A", "pano").pintar("#2A1E1A", "couro", y0=10)
        # barriga
        b.caixa("body", (-4, 12, -4), (8, 8, 1), "barriga").pintar("#F2D9A0", "linho")
        o = b.osso("avental", "body", (0, 16, -4.4))
        q = b.caixa(o, (-5, 4, -5), (10, 12, 1), "avental").pintar("#F6F2E6", "linho").linha(0, "#C83A3A").linha(-1, "#C83A3A")
        q.desenho("frente", 2, 3, ["..aaaa..", "..aaaab.", "..aaaa.b", "..aaaab.", "...aa...", ".aaaaaa."], {"a": "#8E4A2E", "b": "#8E4A2E"})
        b.caixa("body", (-5, 14, -3), (10, 1, 6), "amarra", inflar=0.5).pintar("#C83A3A", "pano")
        b.caixa("body", (-2, 13, 3), (4, 2, 1), "laco_av").pintar("#C83A3A", "pano", k=0.1)
        b.balanca(o, "x", 1.2, 0.06, passo=-16)
        lx, xx = 5.4, 5
        t = b.caixa("body", (2, 16, -4), (3, 9, 8), "toalha", inflar=0.25).pintar("#7AB89A", "linho")
        cortar(t, "baixo", 0, 0, 2, 7), cortar(t, "direita", 0, 1, 7, 8), cortar(t, "esquerda", 0, 1, 7, 8)
        xadrez(t, "#F2F0E4", ("frente", "tras", "cima"))
    else:
        c = b.corpo(fino=True)
        pele = CANELA
        rosto(c["cabeca"], pele, sobrancelha=PRETO, moca=True, bochecha="#C4583A", boca="#B03848")
        black_power(b, c, "#2E1A16")
        q = b.caixa("hat", (-6, 30, -5), (12, 2, 11), "faixa_c", inflar=0.45).pintar("#E0453A", "pano").linha(0, "#F2B632", passo=2)
        cortar(q, "cima", 0, 0, 11, 10), cortar(q, "baixo", 0, 0, 11, 10)
        b.caixa("hat", (3, 31, -6.6), (3, 3, 1), "flor").pintar("#F6D04A", "pena").ponto("frente", 1, 1, "#C8502A")
        camisa(b, c, "#F6F0E2", pele, manga="curta", gola="#E0453A")
        listras(c["corpo"], "#E0453A", passo=3, deitada=True)
        calca(b, c, "#2E3A5A", cor_pe="#E8E2D0")
        avental(b, "#2E8A6A", "linho", ate=5, bolso="#F2D27A", tira="#1E6A50")
        lx, xx = 4.4, 4
        toalha(b, "#F2D27A", "#E0453A")
    # bule esmaltado
    o = b.osso("bule", "body", (lx + 1, 14, 0))
    q = b.caixa(o, (lx, 8, -2), (4, 4, 4), "bule").pintar("#2E6EB0", "metal")
    for lado in LADOS:
        for x, y in ((0, 1), (2, 2), (3, 0), (1, 3)):
            q.ponto(lado, x, y, "#DCEAF6")
    b.caixa(o, (lx + 0.5, 12, -1.5), (3, 1, 3), "tampa").pintar("#2E6EB0", "metal", k=0.1)
    b.caixa(o, (lx + 1.5, 13, -0.5), (1, 1, 1), "botao").pintar("#1E1A20", "liso")
    b.caixa(o, (lx + 1.5, 10, -4), (1, 1, 2), "bico", giro=(-30, 0, 0)).pintar("#2E6EB0", "metal", k=0.12)
    q = b.caixa(o, (lx + 2, 8.5, 2), (0, 4, 2), "asa")
    for lado in ("direita", "esquerda"):
        q.desenho(lado, 0, 0, ["kk", ".k", ".k", "kk"] if lado == "direita" else ["kk", "k.", "k.", "kk"], {"k": "#1E1A20"})
    b.balanca(o, "x", 2.5, 0.07, passo=10)
    # canecas na outra ilharga
    for i, cor in enumerate(("#F2EEDF", "#E0453A")):
        o = b.osso(f"caneca{i}", "body", (-xx - 0.5, 12.5, -1 + 2.6 * i))
        q = b.caixa(o, (-xx - 2, 9, -2.2 + 2.6 * i), (2, 3, 2), f"caneca{i}").pintar(cor, "metal").linha(0, "#2A2A3A").pintar("#3A1E14", "liso", "cima")
        b.balanca(o, "x", 4, 0.09, i * 2.1, passo=14)
    return b


def arruda(b, osso, x, y, z, sorte=3, alto=9, nome="arruda"):
    """O ramo na mão: talo e folhinha miúda dos dois lados."""
    r = random.Random(sorte)
    for i, (o, t, lado) in enumerate((((x - 2.5, y, z), (5, alto, 0), "frente"), ((x, y, z - 2.5), (0, alto, 5), "direita"))):
        q = b.caixa(osso, o, t, f"{nome}{i}")
        for f in (lado, "tras" if lado == "frente" else "esquerda"):
            for j in range(alto):
                q.ponto(f, 2, j, "#5E7A3E")
                if 0 < j < alto - 2:
                    for k in (1, 3) if j % 2 else (0, 1, 3, 4):
                        if r.random() < 0.9:
                            q.ponto(f, k, j, tom("#7EA85A", r.choice((0.25, 0.1, -0.1, -0.2))))
            q.ponto(f, 2, 0, "#E8D84A"), q.ponto(f, 1, 1, "#E8D84A"), q.ponto(f, 3, 2, "#E8D84A")


def benzedeira(v):
    """Benzedeira (e rezador): cabelo branco, xale de crochê, colar de sementes e o ramo de arruda na mão."""
    b = Boneco(f"benzedeira_{v}")
    c = b.corpo(fino=v == 0)
    if v == 0:
        pele = PARDA
        rosto(c["cabeca"], pele, sobrancelha=PRATA, idade=2, moca=True, bochecha="#D0705A")
        coque(b, c, BRANCO, "#5AA0B8", alto=28)
        oculos(b, "#A8783A")
        camisa(b, c, "#EAF0F2", pele, gola="#B8D0DC")
        saia(b, c, "#4E86A8", pele, estampa=lambda q: chita(q, ("#F6F0E2", "#F2D27A", "#EFB0B8"), folha="#8EC0A0", semente=14), barra="#F6F0E2")
        xale(b, "#F2EAD8", "#FFFFFF", ponto="#D8C8A8", braco=3)
        mao = -5.5
    else:
        pele = RETINTA
        rosto(c["cabeca"], pele, sobrancelha=PRATA, idade=2, bochecha="#9A4A38")
        curto(b, c, BRANCO), barba(b, BRANCO), temporas(b)
        chapeu_de_palha(b, "#E2C88A", "#F6F0E2", copa=3)
        arruda(b, "hat", 4.6, 27, -1, 8, 6, "orelha")
        camisa(b, c, "#F6F2E6", pele, gola="#D8D0B8")
        calca(b, c, "#EFE8D6", pele, "sandalia", barra=8)
        c["corpo"].coluna("frente", 3, "#C8B88A", 3, 11)
        # cabaça de água na cinta
        o = b.osso("cabaca", "body", (4.8, 13, 0))
        b.caixa(o, (3.6, 6, -2), (4, 4, 4), "cabaca").pintar("#C88A3E", "pele").linha(1, "#8E5A24", passo=2)
        b.caixa(o, (4.6, 10, -1), (2, 2, 2), "cabaca2").pintar("#C88A3E", "pele", k=0.1)
        b.caixa(o, (5.1, 12, -0.5), (1, 1, 1), "cabaca3").pintar("#8E5A34", "madeira")
        b.balanca(o, "x", 3, 0.08, passo=12)
        mao = -6
    colares(b, "#8E2E24", "#5E3A24")
    arruda(b, "right_arm", mao, 11, -3, 4 + v)
    # saquinho de ervas na cinta
    o = b.osso("saquinho", "body", (-4.4 if v == 0 else -4.6, 13, -1))
    q = b.caixa(o, (-6, 8, -2), (2, 4, 3), "saquinho", inflar=0.1).pintar("#D8B87A", "linho").linha(1, "#A8503A")
    b.balanca(o, "x", 2.5, 0.07, passo=10)
    return b


def panela(b, osso, x, y, z, cor="#4A4450", nome="panela", fundo=4, cabo=4):
    """Panela pendurada pelo cabo, com o fundo virado para fora."""
    q = b.caixa(osso, (x, y, z), (2, fundo, fundo), nome).pintar(cor, "metal")
    for lado in ("direita", "esquerda"):
        q.pintar(tom(cor, -0.35), "metal", lado, 1, 1, fundo - 2, fundo - 2)
    b.caixa(osso, (x + 0.5, y + fundo, z + fundo / 2 - 0.5), (1, cabo, 1), f"{nome}_cabo", inflar=-0.1).pintar(tom(cor, -0.2), "metal")
    return q


def mascate(v):
    """Mascate: a loja inteira nas costas. Panela dos dois lados, tapete enrolado, guarda-chuva e um lampião que vai na frente."""
    b = Boneco(f"mascate_{v}")
    c = b.corpo(fino=v == 1)
    if v == 0:
        pele = OLIVA
        rosto(c["cabeca"], pele, olho=OLHO_VERDE, sobrancelha=CAFE, bochecha="#D86A4A")
        curto(b, c, CAFE), bigode(b, CAFE, 2)
        # cartola gasta com pena e etiqueta de preço
        b.caixa("hat", (-6, 31, -6), (12, 1, 12), "aba").pintar("#3E5A4A", "pano").linha(0, "#2A3E34")
        q = b.caixa("hat", (-4, 32, -4), (8, 6, 8), "copa", inflar=0.1, giro=(0, 0, 4), pivo=(0, 32, 0)).pintar("#3E5A4A", "pano").linha(-1, "#E0A030").linha(-2, "#C8862A")
        q.desenho("frente", 1, 1, ["ss", "ss"], {"s": "#C8503A"})
        camisa(b, c, "#F2E2BC", pele, manga="longa", gola="#C8A05A")
        listras(c["corpo"], "#C8503A", passo=3)
        q = colete(b, "#8E2E3A", "pano", "#E8C05A", aberto=1)
        for y in (3, 6, 9):
            q.ponto("frente", 2, y, "#F2D27A")
        calca(b, c, "#5A4A6E", cor_pe="#5E3420")
    else:
        pele = AMBAR
        rosto(c["cabeca"], pele, olho=OLHO_MEL, cilio=CILIO, sobrancelha=PRETO, moca=True, bochecha="#B0483A")
        for lado in (-1, 1):
            tranca(b, c, PRETO, "#E0A030", lado, 15, -3.4, cabelo=lado < 0)
        q = b.caixa("hat", (-6, 31, -6), (12, 1, 12), "aba", giro=(-4, 0, 0), pivo=(0, 31, 0)).pintar("#B5522E", "pano").linha(0, "#7A2E1E")
        b.caixa("hat", (-4, 32, -4), (8, 4, 8), "copa", inflar=0.1).pintar("#B5522E", "pano").linha(-1, "#2E8A8A").linha(-2, "#267272")
        camisa(b, c, "#2E8A8A", pele, "pano", "dobrada", "#F2D9A0")
        q = b.caixa("body", (-4, 11, -2), (8, 9, 4), "poncho", inflar=0.6).pintar("#E8B84A", "pano")
        listras(q, "#C8503A", passo=4, deitada=True), listras(q, "#2E6EA0", passo=5, deitada=True), q.linha(-1, "#F6EBD0", passo=2)
        calca(b, c, "#6E4A34", cor_pe="#3E5A4A")
    # pena de galeto no chapéu
    o = b.osso("pena", "hat", (3.6, 33, 1), (0, 0, -24))
    q = b.caixa(o, (3, 33, 1), (3, 7, 0), "pena").pintar(("#2EA08A", "#F2C23A")[v], "pena")
    for x, y in ((0, 0), (2, 0), (0, 1), (0, 6), (2, 6)):
        q.ponto("frente", x, y, None)
    q.coluna("frente", 1, "#F6E8C8")
    b.balanca(o, "x", 4, 0.09, passo=10, vento=6)
    # cachecol
    b.caixa("body", (-4, 22, -3), (8, 3, 6), "cachecol", inflar=0.3).pintar(("#E0A030", "#F2E2BC")[v], "pano").linha(1, ("#C8503A", "#C8503A")[v], passo=2)
    # a loja: armário de vime e gavetas
    o = b.osso("costas_mala", "body", (0, 22, 3))
    couro = ("#8E5A34", "#7A4632")[v]
    q = b.caixa(o, (-6, 9, 2.6), (12, 18, 8), "mala").pintar(couro, "madeira")
    for lado in LADOS:
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(h):
                if y in (0, 6, 11, 17) or x in (0, w - 1):
                    q.ponto(lado, x, y, tom(couro, -0.4))
    q.desenho("tras", 1, 1, ["rrraabbbdd", "rcraabebdd", "rrraabbbdf", "rcraabebdd", "rrraabbbdd"], {"r": "#C8303A", "c": "#F6D04A", "a": "#2E6EB0", "b": "#F2B632", "e": "#8E4A1E", "d": "#4E8A3E", "f": "#F6F0E2"})
    for y in (8, 9, 13, 14, 15):  # gavetinhas com puxador
        for x in range(1, 11):
            q.ponto("tras", x, y, tom(couro, 0.18 if x % 5 else -0.35))
    for x in (3, 8):
        q.ponto("tras", x, 9, "#F2D27A"), q.ponto("tras", x, 14, "#F2D27A")
    for lado in ("direita", "esquerda"):
        q.desenho(lado, 2, 7, ["kkkk", "k..k", "kkkk"], {"k": tom(couro, -0.35)})
    # em cima: tapete, trouxa e guarda-chuva
    b.caixa(o, (-8, 27, 3), (16, 4, 4), "tapete").pintar("#C8402E", "pano").linha(1, "#F2C84A", ("frente", "tras", "cima"), passo=2)
    q = b.caixas["tapete"]
    for lado in ("direita", "esquerda"):
        q.pintar("#E8B08A", "liso", lado), q.desenho(lado, 0, 0, ["rrrr", "r..r", "r.rr", "r..."], {"r": "#A8302A"})
    for x in (2, 3, 12, 13):
        for lado in ("frente", "tras", "cima"):
            q.coluna(lado, x, "#5E3A24")
    b.caixa(o, (-5, 27, 7), (9, 5, 4), "trouxa").pintar("#E8DCC0", "linho").pintar("#E8DCC0", "linho", "cima", k=0.05)
    xadrez(b.caixas["trouxa"], "#5A9AB8", (*LADOS, "cima"), 4)
    g = b.osso("guarda_chuva", o, (5, 24, 9), (0, 0, -14))
    q = b.caixa(g, (4, 18, 8), (2, 14, 2), "guarda_chuva").pintar("#2E3A6E", "pano").linha(4, "#F2D27A").linha(-1, "#1E2440")
    b.caixa(g, (4.5, 32, 8.5), (1, 4, 1), "cabo_g").pintar("#B5672E", "madeira")
    b.caixa(g, (2.5, 35, 8.5), (2, 1, 1), "cabo_g2").pintar("#B5672E", "madeira")
    # panelas e tigelas penduradas: batem quando ele anda
    for i, (x, y, z, cor, fu) in enumerate(((-8.4, 14, 4, "#4A4450", 5), (-8.2, 8, 6, "#C8762A", 4), (6.4, 15, 3.6, "#C8762A", 4), (6.2, 8, 5, "#8E9AA8", 5))):
        p = b.osso(f"panela{i}", o, (x + 1, y + fu + 4, z + fu / 2))
        panela(b, p, x, y, z, cor, f"panela{i}", fu)
        b.balanca(p, "x", 3, 0.08, i * 1.9, passo=16), b.balanca(p, "z", 2, 0.06, i)
    # vara com o lampião por cima da cabeça
    t = b.osso("vara", o, (-5, 27, 6))
    b.caixa(t, (-5.5, 27, 5), (1, 16, 1), "vara").pintar(MADEIRA, "madeira")
    b.caixa(t, (-5.5, 42, -5), (1, 1, 10), "vara2").pintar(MADEIRA, "madeira")
    l = b.osso("lampiao", t, (-5, 42, -4.5))
    b.caixa(l, (-5.5, 40, -5), (1, 2, 1), "gancho", inflar=-0.2).pintar("#3A3438", "metal")
    q = b.caixa(l, (-6.5, 35, -6), (3, 5, 3), "lampiao").pintar("#C8963A", "metal").pintar("#FFDA8A", "liso", LADOS, 0, 1, 2, 3, brilha=True)
    for lado in LADOS:
        q.ponto(lado, 1, 2, "#FFF8DC", True), q.ponto(lado, 1, 3, "#FFA83A", True)
    b.balanca(l, "x", 5, 0.07, passo=12, vento=4), b.balanca(l, "z", 4, 0.05, 1)
    b.balanca(o, "x", 0.8, 0.05, passo=3)
    alcas(b, "#5E3420")
    return b


def remo(b, giro=-24, z=2.8):
    """O remo atravessado nas costas, com a pá pintada."""
    o = b.osso("costas_remo", "body", (0, 18, z), (0, 0, giro))
    b.caixa(o, (-0.5, 6, z), (1, 24, 1), "remo_cabo").pintar(MADEIRA, "madeira")
    b.caixa(o, (-1.5, 5, z), (3, 1, 1), "remo_punho").pintar(MADEIRA, "madeira", k=-0.1)
    q = b.caixa(o, (-2.5, 29, z), (5, 9, 1), "remo_pa").pintar("#C8864A", "madeira")
    for lado in ("frente", "tras"):
        for x, y in ((0, 0), (4, 0), (0, 8), (4, 8)):
            q.ponto(lado, x, y, None)
        q.desenho(lado, 0, 3, ["rrrrr", "wwwww", "bbbbb"], {"r": "#C8402E", "w": "#F6EBD0", "b": "#2E6EB0"})
    return o


def regatao(v):
    """Regatão: vende de canoa em canoa. Remo às costas, chapéu largo e o cesto que o rio encheu."""
    b = Boneco(f"regatao_{v}")
    c = b.corpo(fino=v == 1)
    if v == 0:
        pele = CANELA
        rosto(c["cabeca"], pele, sobrancelha=PRETO, bochecha="#C4583A", idade=1)
        curto(b, c, PRETO)
        chapeu_de_palha(b, "#E2C27A", "#2E6EB0", 16, 3)
        camisa(b, c, "#F2EEE0", pele)
        for x in ("corpo", "bd", "be"):
            q = c[x]
            for lado in LADOS:
                w, h = q.medida(lado)
                for i in range(w):
                    for j in range(0, h if x == "corpo" else 6, 3):
                        if q.cor(lado, i, j)[:3] != tuple(int(pele[k:k + 2], 16) for k in (1, 3, 5)) and not (x == "corpo" and lado == "frente" and j == 0 and 2 <= i <= 5):
                            q.ponto(lado, i, j, tom("#2E5E9A", -0.01 * j))
        calca(b, c, "#4E6A78", pele, "sandalia", barra=6)
        b.caixa("body", (-4, 12, -2), (8, 2, 4), "faixa", inflar=0.45).pintar("#C8402E", "pano").linha(1, "#E8705A", passo=2)
    else:
        pele = PARDA
        rosto(c["cabeca"], pele, sobrancelha=PRETO, moca=True, bochecha="#C8583A")
        comprido(b, c, PRETO, 16)
        chapeu_de_palha(b, "#E2C27A", "#2E8A6A", 16, 3)
        b.caixa("hat", (3, 32, -5.4), (3, 3, 1), "flor").pintar("#EE6A8A", "pena").ponto("frente", 1, 1, "#FFE48A")
        camisa(b, c, "#F2B632", pele, manga="curta", gola="#C8502A")
        saia(b, c, "#2E8A6A", pele, estampa=lambda q: chita(q, ("#F6F0E2", "#F2B632", "#EE6A8A"), folha="#A8D88A", semente=22), barra="#F2B632", ate=4)
        colares(b, "#7A4A2A", "#F6F0E2")
    remo(b, -24 if v == 0 else 24)
    # correia do remo
    r = b.caixa("body", (-4, 12, -2), (8, 12, 4), "correia", inflar=0.5)
    for f in FACES:
        w, h = r.medida(f)
        cortar(r, f, 0, 0, w - 1, h - 1)
    for y in range(12):
        x = round(y * 7 / 11) if v == 0 else 7 - round(y * 7 / 11)
        r.ponto("frente", x, y, "#7A4A2A")
    # cesto no quadril: peixe num, fruta no outro
    o = b.osso("cesto", "body", (5, 14, 0))
    x0 = 4.8 if v == 0 else 4.4
    cesto(b, o, x0, 6, -3, 5, 5, 6, "#B9874A")
    if v == 0:
        for i, (x, z, cor) in enumerate(((x0 + 0.6, -2.4, "#8EA8B8"), (x0 + 2.4, -1.6, "#D88A5A"))):
            q = b.caixa(o, (x, 8.5, z), (2, 6, 3), f"peixe{i}", giro=(10 - 24 * i, 0, 6)).pintar(cor, "metal")
            for lado in ("direita", "esquerda"):
                q.ponto(lado, 1, 1, "#1E1618"), q.ponto(lado, 0, 0, None), q.ponto(lado, 2, 0, None)
                q.escurecer(lado, 0, 3, 2, 3, -0.2)
    else:
        for i, (x, z, cor) in enumerate(((0.5, -2.4, "#4A2A5E"), (2.6, -2, "#F2C23A"), (0.8, 0.4, "#E0702E"), (2.6, 0.6, "#4A2A5E"))):
            b.caixa(o, (x0 + x, 10, z), (2, 2, 2), f"fruta{i}").pintar(cor, "pele").ponto("cima", 0, 0, tom(cor, 0.4))
    b.balanca(o, "x", 1.5, 0.05, passo=6)
    # apito de chamar freguês da margem
    b.caixa("body", (-1, 17, -3.2), (2, 1, 1), "buzina").pintar("#E8DCC0", "pele")
    return b


def morador(v):
    """Quem mora: pescador, lavadeira, vaqueiro, vovó, criança da pipa, lavrador e os doze de gente_dos_vizinhos.py."""
    b = Boneco(f"morador_{v}")
    if v == 0:  # pescador, a tarrafa no ombro
        c = b.corpo()
        pele = NEGRA
        rosto(c["cabeca"], pele, sobrancelha=PRETO, bochecha="#A8483A")
        curto(b, c, PRETO)
        b.caixa("hat", (-4, 30, -4), (8, 3, 8), "gorro", inflar=0.6).pintar("#2E4E7A", "linho").linha(-1, "#F2B632").linha(-2, "#22385A")
        camisa(b, c, "#8EB4C0", pele, manga="curta", gola="#F2EEE0")
        calca(b, c, "#D8C49A", pele, "sandalia", barra=5)
        cinto(b, "#5E3A24")
        q = b.caixa("body", (1, 14, -3), (4, 11, 6), "tarrafa", inflar=0.45)
        for lado in FACES:
            w, h = q.medida(lado)
            for x in range(w):
                for y in range(h):
                    q.ponto(lado, x, y, "#E8E2CC" if (x + y) % 3 == 0 or (x - y) % 3 == 0 else None)
        q.linha(-1, "#8E9AA8"), q.linha(0, "#E8E2CC"), cortar(q, "baixo", 0, 0, 3, 5)
        for i in range(2):
            o = b.osso(f"peixe{i}", "body", (-4.8, 12, -1 + 2 * i))
            q = b.caixa(o, (-5.4, 6 - i, -1.5 + 2.2 * i), (1, 6, 2), f"peixe{i}").pintar(("#8EA8B8", "#D8A05A")[i], "metal")
            for lado in ("direita", "esquerda"):
                q.ponto(lado, 0, 1, "#1E1618"), q.escurecer(lado, 0, 4, 1, 4, -0.3)
            b.balanca(o, "x", 3, 0.09, i, passo=14)
    elif v == 1:  # lavadeira, a trouxa na cabeça
        c = b.corpo(fino=True)
        pele = AREIA
        rosto(c["cabeca"], pele, olho=OLHO_PRETO, sobrancelha=PRETO, moca=True, bochecha="#C8583A")
        coque(b, c, PRETO, "#F2B632")
        b.caixa("hat", (-3, 32.4, -3), (6, 1, 6), "rodilha", inflar=0.3).pintar("#F2B632", "pano").linha(0, "#C8502A", passo=2)
        q = b.caixa("hat", (-6, 34, -5), (12, 6, 10), "trouxa").pintar("#F2EEE0", "linho")
        for cor, lado, x, y, w, h in (("#5AA0C8", "frente", 1, 3, 4, 3), ("#E0705A", "frente", 7, 2, 4, 4), ("#7AB88A", "tras", 2, 3, 5, 3), ("#F2C84A", "esquerda", 2, 3, 4, 3), ("#B58AC8", "direita", 4, 2, 4, 4),
                                       ("#E0705A", "cima", 6, 5, 5, 4), ("#5AA0C8", "cima", 1, 1, 4, 4)):
            q.pintar(cor, "linho", lado, x, y, x + w - 1, y + h - 1)
        b.caixa("hat", (-5, 40, -4), (10, 1, 8), "trouxa_c").pintar("#F2EEE0", "linho")
        for i, (o, t, cor) in enumerate((((-5, 32, -6), (3, 5, 1), "#5AA0C8"), ((3, 33, -6), (2, 4, 1), "#E0705A"), ((6, 32, -1), (1, 5, 3), "#F2C84A"), ((-7, 33, 0), (1, 4, 3), "#B58AC8"))):
            p = b.osso(f"ponta{i}", "hat", (o[0] + t[0] / 2, o[1] + t[1], o[2] + t[2] / 2))
            b.caixa(p, o, t, f"ponta{i}").pintar(cor, "linho").linha(-1, tom(cor, 0.35))
            b.balanca(p, "x" if t[2] == 1 else "z", 3, 0.07, i, passo=8, vento=5)
        for s in (-1, 1):
            b.caixa("hat", (0 if s > 0 else -4, 41, -1), (4, 2, 2), f"no{s}", giro=(0, 0, 24 * s), pivo=(0, 41, 0)).pintar("#F2EEE0", "linho", k=0.05)
        camisa(b, c, "#E8A8B4", pele, gola="#F6F0E2")
        saia(b, c, "#6A5AA0", pele, estampa=lambda q: bolinhas(q, "#C8BEE8"), barra="#E8A8B4", ate=3)
        avental(b, "#F2EEE0", peito=False, ate=6, tira="#C8BEE8")
        b.caixa("body", (-5.4, 11.5, -1.5), (1, 2, 3), "sabao").pintar("#F2D27A", "pele")
    elif v == 2:  # vaqueiro de gibão, o laço na cinta
        c = b.corpo()
        pele = MORENA
        rosto(c["cabeca"], pele, sobrancelha=CASTANHO, bochecha="#D86A4A")
        curto(b, c, CASTANHO)
        q = b.caixa("head", (-4, 24, -4), (8, 2, 8), "barbinha", inflar=0.2).pintar(CASTANHO, "cabelo")
        cortar(q, "cima", 0, 0, 7, 7), cortar(q, "tras", 0, 0, 7, 1), cortar(q, "frente", 1, 0, 6, 0), cortar(q, "direita", 0, 0, 4, 1), cortar(q, "esquerda", 3, 0, 7, 1)
        chapeu_de_couro(b, "#A8683A")
        couro = "#A8683A"
        c["corpo"].pintar("#F2E6C8", "linho")
        q = colete(b, couro, "couro", "#F2D9A0", aberto=1)
        q.desenho("tras", 1, 2, ["..aa..", ".abba.", "ab..ba", ".abba.", "..aa.."], {"a": "#F2D9A0", "b": "#7A4224"})
        for x in ("bd", "be"):
            c[x].pintar(couro, "couro", y1=9).pintar(pele, "pele", y0=10).linha(9, "#F2D9A0", passo=2).linha(3, "#F2D9A0", passo=2)
        calca(b, c, couro, cor_pe="#6A3A20")
        for x in ("pd", "pe"):
            c[x].coluna("direita" if x == "pd" else "esquerda", 2, "#F2D9A0", 0, 6)
        cinto(b, "#5E3420", "#E8E2D0")
        o = b.osso("laco", "body", (5, 13, 0))
        q = b.caixa(o, (4.6, 6, -3), (1, 6, 6), "laco").pintar("#E2C68A", "palha")
        for lado in ("direita", "esquerda"):
            for x, y in ((0, 0), (5, 0), (0, 5), (5, 5), (2, 2), (3, 2), (2, 3), (3, 3)):
                q.ponto(lado, x, y, None)
        b.balanca(o, "x", 3, 0.08, passo=12)
        for x, osso in ((-4, "right_leg"), (0, "left_leg")):  # espora
            b.caixa(osso, (x + 1, 2, 2.4), (2, 1, 2), f"espora{x}").pintar("#D8DCE4", "metal")
    elif v == 3:  # vovó, com o novelo no bolso
        c = b.corpo(fino=True)
        pele = PORCELANA
        rosto(c["cabeca"], pele, olho=OLHO_AZUL, cilio=CILIO, sobrancelha=PRATA, idade=2, moca=True, bochecha="#E88A7A")
        coque(b, c, "#D8D2C6", "#C8503A", alto=29), oculos(b, "#7A3A4A")
        camisa(b, c, "#8E6AA8", pele, "pano", "longa", "#F6EBD0")
        saia(b, c, "#8E6AA8", pele, estampa=lambda q: chita(q, ("#F6EBD0", "#F2B0C0", "#F2D27A"), folha="#8EC08A", semente=31), barra="#F6EBD0", cor_pe="#5E3A4A")
        chita(c["corpo"], ("#F6EBD0", "#F2B0C0", "#F2D27A"), "#8EC08A", semente=32)
        xale(b, "#E8705A", "#F6D8A8", ponto="#F2947A", braco=3)
        avental(b, "#F6EBD0", peito=False, ate=6, tira="#E8705A")
        o = b.osso("tricot", "avental", (0, 13, -4))
        q = b.caixa(o, (-2, 9, -5.4), (3, 3, 2), "novelo").pintar("#2E8AB0", "palha")
        for i, g in enumerate((26, -18)):
            b.caixa(o, (-1 + i, 10, -4.6), (1, 7, 1), f"agulha{i}", inflar=-0.3, giro=(0, 0, g)).pintar("#E8E2D0", "metal")
        q = b.caixa(o, (1, 5, -5), (3, 7, 0), "trico").pintar("#2E8AB0", "linho")
        q.franja("frente", sorte=3, maximo=1), listras(q, "#F6EBD0", ("frente",), 3, True)
        b.balanca(o, "x", 1.2, 0.06, passo=-10)
    elif v == 4:  # criança da pipa
        pele = DOURADA
        c = crianca(b, pele, PRETO, OLHO_PRETO)
        k = c["cabeca"]
        k.pintar(PRETO, "cabelo", "cima").pintar(PRETO, "cabelo", "tras", y1=6).pintar(PRETO, "cabelo", ("direita", "esquerda"), y1=3).pintar(PRETO, "cabelo", "frente", y1=0)
        t = b.topo
        for s in (-1, 1):  # duas chiquinhas
            o = b.osso(f"chiquinha{s}", "head", (4 * s, t + 6, 1), (0, 0, -14 * s))
            b.caixa(o, (3.6 if s > 0 else -7.6, t + 3, -1), (4, 4, 4), f"chiquinha{s}").pintar(PRETO, "cabelo")
            b.caixa(o, (3.3 if s > 0 else -4.3, t + 5, 0), (1, 2, 2), f"lacinho{s}", inflar=0.15).pintar("#F2B632", "liso")
            b.balanca(o, "z", 4, 0.09, s, passo=12)
        q = b.caixa("hat", (-4, t + 4, -4), (8, 4, 8), "cabelo", inflar=0.4).pintar(PRETO, "cabelo")
        cortar(q, "frente", 1, 2, 6, 3), cortar(q, "baixo", 0, 0, 7, 7), cortar(q, "frente", 2, 1, 4, 1)
        c["corpo"].pintar("#F2C23A", "linho")
        q = b.caixa("body", (-3, 7, -2), (6, 8, 4), "camiseta", inflar=0.3).pintar("#F2C23A", "linho").linha(-1, "#C8762A")
        q.desenho("frente", 1, 2, [".rr.", "rrrr", ".oo.", "o..o"], {"r": "#E0453A", "o": "#C8762A"}), cortar(q, "baixo", 0, 0, 5, 3)
        for osso, x in (("right_arm", -6), ("left_arm", 3)):
            b.caixa(osso, (x, 11, -1.5), (3, 4, 3), f"manga{osso}", inflar=0.35).pintar("#F2C23A", "linho").linha(-1, "#C8762A")
        for x in ("pd", "pe"):
            c[x].pintar("#2E6EB0", "pano", y1=3).linha(3, "#8EC0E8").linha(-1, "#C8402E")
        # a pipa nas costas, com rabiola de verdade
        o = b.osso("costas_pipa", "body", (0, 14, 3), (0, 0, 14))
        q = b.caixa(o, (-6, 10, 3), (12, 13, 0), "pipa")
        for x in range(12):
            for y in range(13):
                d = abs(x - 5.5) / 5.8 + (abs(y - 5) / 5 if y <= 5 else (y - 5) / 7.6)
                if d <= 1.02:
                    q.ponto("frente", x, y, "#8E5A34" if x in (5, 6) and (x + y) % 2 or y == 5 else ("#E0453A" if (x < 6) == (y < 5) else "#F6F0E2"))
        r = o
        for i in range(3):
            r = b.osso(f"rabiola{i}", r, (0, 11 - 3 * i, 3))
            q = b.caixa(r, (-1.5, 8 - 3 * i, 3), (3, 3, 0), f"rabiola{i}")
            q.desenho("frente", 0, 0, [".k.", "aka", ".k."], {"k": "#F6F0E2", "a": ("#F2B632", "#2E8AB0", "#4E9A4E")[i]})
            b.balanca(r, "z", 6, 0.08, i * 0.8, passo=8, vento=8)
    elif v == 5:  # lavrador, a enxada no ombro
        c = b.corpo()
        pele = NOITE
        rosto(c["cabeca"], pele, olho=OLHO_PRETO, sobrancelha=PRETO, bochecha="#9A4030")
        curto(b, c, PRETO)
        chapeu_de_palha(b, "#CDA456", "#5E7A3E", copa=3)
        q = b.caixas["aba"]
        r = random.Random(6)
        for lado in ("cima", "baixo"):
            for x, y in ((0, 2), (13, 9), (5, 13), (12, 0), (0, 11)):
                q.ponto(lado, x, y, None)
        camisa(b, c, "#E8DCC0", pele)
        for x in ("corpo",):
            xadrez(c[x], "#4E7AA0")
        calca(b, c, "#4E5E78", cor_pe="#6A4A30")
        c["pd"].desenho("frente", 0, 3, ["sss", "sls", "sss"], {"s": "#A8783A", "l": "#F2D9A0"}), c["pe"].desenho("frente", 1, 5, ["ss", "ss"], {"s": "#7A3A2E"})
        q = b.caixa("body", (-4, 21, -3), (8, 3, 6), "lenco_p", inflar=0.2).pintar("#C8402E", "pano").linha(1, "#F2D9A0", passo=3)
        q.desenho("frente", 0, 2, ["_...___"], {}), b.caixa("body", (-1, 18, -3.4), (2, 3, 1), "lenco_ponta").pintar("#C8402E", "pano").ponto("frente", 0, 1, "#F2D9A0")
        o = b.osso("costas_enxada", "body", (0, 19, 3), (0, 0, -34))
        b.caixa(o, (-0.5, 4, 2.6), (1, 27, 1), "enxada_cabo").pintar(MADEIRA, "madeira")
        q = b.caixa(o, (-1, 28, 0), (2, 1, 3), "enxada_olho").pintar("#6E7884", "metal")
        q = b.caixa(o, (-3, 24, -0.6), (6, 5, 1), "enxada_ferro", giro=(14, 0, 0)).pintar("#8E9AA8", "metal").linha(-1, "#D8E0E8")
        # pé de milho no bolso
        b.caixa("body", (2, 12, -3.2), (2, 4, 1), "espiga").pintar("#F2C63A", "palha").linha(-1, "#6EA04A").linha(-2, "#6EA04A")
    else:
        VIZINHOS[v - 6](b)
    return b


POVO = {"bodega": bodega, "quitutes": quitutes, "racao": racao, "ferraria": ferraria, "raizes": raizes, "armarinho": armarinho, "olaria": olaria, "barbearia": barbearia, "cordel": cordel, "garimpo": garimpo,
        "botequim": botequim, "benzedeira": benzedeira, "mascate": mascate, "regatao": regatao, "morador": morador}

if __name__ == "__main__":
    a = sys.argv[1:]
    pasta = None
    if "--ver" in a:
        i = a.index("--ver")
        pasta = Path(a[i + 1])
        del a[i:i + 2]
    for nome in a or POVO:
        for v in range(6 + len(VIZINHOS) if nome == "morador" else 2):
            b = POVO[nome](v)
            if pasta:
                b.ver(pasta / f"{nome}_{v}.png")
            else:
                b.salvar("povo")
            print(nome, v, sum(len(o["cubes"]) for o in b.ossos.values()), "caixas")
