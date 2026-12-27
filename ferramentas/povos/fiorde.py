"""Os nórdicos dos séculos 9 e 10, da costa da Noruega, da Dinamarca e da Islândia: gente de roça, de tear, de porto e de barco de carga.

Cor viva, barra tecida, cabelo penteado e pente no cinto. Nos portos morava gente de muito longe, e aqui também mora.
Nada de guerra, elmo, chifre, escudo, machado, runa, martelo, corvo, caveira nem pele de urso.
"""
import math

import numpy as np

import gerar_lojas as loja
from gente import FACES, LADOS, tom
from itens import Item
from roupeiro import camisa, chapeu_grande, cortar, em_volta, na_mao, nas_costas, saiote, tunica

LINHO, LA, VERMELHO, AMARELO, AZUL, VERDE, LARANJA, CINZA, MARROM, PRETO, BRONZE, OSSO = \
    "#EFE4CC", "#E6DCC8", "#B2382E", "#DDA63A", "#35689E", "#4C7C4A", "#C86E32", "#8B8F96", "#6A4A32", "#2E292B", "#CF9640", "#F0E6D0"
FIOS = dict(l=LINHO, v=VERMELHO, a=AMARELO, z=AZUL, g=VERDE, o=LARANJA, c=CINZA, m=MARROM, p=PRETO)
# as fitas do tear de placas, viradas para correr em volta da roupa
TRANCA = ["v.a.", ".v.a", "a.v."]                                                    # duas fitas que passam uma por cima da outra
LOSANGO = [".a..", "a.a.", ".a.."]
ZIGUE = ["a...", ".a.a", "..a."]


def fita(linhas, fundo, **troca):
    """(linhas, cores) para {@code em_volta}: o ponto vira o fundo; troca: que cor cada letra passa a ter."""
    return [x.replace(".", "_") for x in linhas], dict(FIOS, _=fundo, **{k: FIOS.get(v, v) for k, v in troca.items()})


def barra(q, desenho, y, lados=LADOS):
    linhas, cores = desenho
    return em_volta(q, ([x.replace("_", "f") for x in linhas], dict({k: v for k, v in cores.items() if k != "_"}, f=cores["_"])), y, lados)


# ---------------------------------------------------------------- peças só daqui

def tunica_de_la(k, cor, desenho=None, ate=6, gola=None, punho=None, manga="longa"):
    """A túnica de lã até a coxa, com a fita tecida na barra, na gola e no punho."""
    desenho = desenho or fita(LOSANGO, tom(cor, -.35))
    escuro = desenho[1]["_"]
    tunica(k, cor, escuro, "reta", ate if not k.menor else ate - 1, 1, manga, punho or escuro)
    barra(k.caixas["saia_barra"], desenho, -len(desenho[0]))
    q, m = k.c["corpo"], k.tronco[0] // 2
    fio = gola or next(v for c, v in desenho[1].items() if c in "".join(desenho[0]) and c != "_")
    for x in range(k.tronco[0]):                                                     # a gola e o corte de enfiar a cabeça
        q.ponto("frente", x, 1, fio if x % 2 else escuro)
    q.desenho("frente", m - 1, 0, ["ss", "eF", "eF", "eF"], {"s": k.pele, "e": escuro, "F": fio})
    for b in ("bd", "be") if manga == "longa" else ():
        k.c[b].linha(-4, fio, passo=2)


def vestido_de_alcas(k, cor, desenho=None, contas="zavg", broche=BRONZE, linho=LINHO, ate=2):
    """O vestido de lã de duas alças por cima do de linho: um broche em cada alça e, de um ao outro, o fio de contas."""
    w, h, d = k.tronco
    camisa(k, linho, "longa", tom(linho, -.2), tom(linho, -.14), "linho")
    saiote(k, cor, ate if not k.menor else ate + 1, None, 2, None, "pano")
    p = k.caixas["saia_barra"]
    if desenho:
        barra(p, desenho, -len(desenho[0]) - 1)
    p.linha(-1, linho)                                                               # o de linho é mais comprido
    q = k.volta("vestido", 0, h - 2, .32).pintar(cor, "pano")
    if desenho:
        q.linha(0, tom(cor, -.3)), q.linha(0, next(v for c, v in desenho[1].items() if c in "".join(desenho[0]) and c != "_"), passo=2)
    cortar(q, "cima", 0, 0, w - 1, d - 1), cortar(q, "baixo", 0, 0, w - 1, d - 1)
    s = k.volta("alcas", h - 2, 2, .34).pintar(tom(cor, -.08), "pano")
    alca = (1, w - 2) if k.menor else (1, 2, w - 3, w - 2)
    for lado in FACES:
        for x in range(s.medida(lado)[0]):
            if lado in ("direita", "esquerda", "baixo") or x not in alca:
                cortar(s, lado, x, 0, x, 9)
    for i, x in enumerate((-w / 2 + 1, w / 2 - 3) if not k.menor else (-w / 2 + .5, w / 2 - 2.5)):
        k.caixa("body", (x, k.topo - 3.4, -d / 2 - 1.1), (2, 2, 1), "broche%d" % i, -.12).pintar(broche, "metal").ponto("frente", 0, 0, tom(broche, .45)).ponto("frente", 1, 1, tom(broche, -.35))
    c = k.caixa("body", (-2, k.topo - 5.2, -d / 2 - 1), (4, 3, 1), "contas", -.06)
    for lado in FACES:
        cortar(c, lado, 0, 0, 9, 9)
    for i, (x, y) in enumerate(((0, 0), (1, 1), (2, 1), (3, 0), (0, 1), (1, 2), (2, 2), (3, 1))):
        if i < 4 or not k.menor:
            c.ponto("frente", x, y, tom(FIOS[contas[i % len(contas)]], .12 if i % 2 else 0))


def bandas(k, cor=CINZA):
    """As tiras de lã enroladas na perna, do tornozelo ao joelho."""
    for q in k.pernas("bandas", 1, 6 if not k.menor else 4, .22):
        q.pintar(cor, "linho")
        for lado in LADOS:
            for x in range(q.medida(lado)[0]):
                for y in range(q.medida(lado)[1]):
                    if (y + x // 2) % 3 == 0:
                        q.ponto(lado, x, y, tom(cor, -.32))
        cortar(q, "baixo", 0, 0, 3, 3)


def gorro_de_gomos(k, cor=VERMELHO, risco=AMARELO, pelo="#8A6A4A", ponta=BRONZE, folga=0):
    """O gorro de quatro gomos, com a beira de pelo e um botão na ponta. folga: emprestado de gente grande."""
    osso, a = ("hat", 0) if not folga else (chapeu_grande(k, folga), folga)
    y, l = 29.5 + .1 * folga, 8 + a
    q = k.caixa(osso, (-l / 2, y + 1, -l / 2), (l, 3, l), "gomos", .42).pintar(cor, "pano")
    alto = k.caixa(osso, (-l / 2 + 1, y + 4.4, -l / 2 + 1), (l - 2, 2, l - 2), "gomos_alto", .2).pintar(cor, "pano")
    fim = k.caixa(osso, (-l / 2 + 2, y + 6.6, -l / 2 + 2), (l - 4, 1, l - 4), "gomos_fim", .1).pintar(tom(cor, .06), "pano")
    for c in (q, alto, fim):
        for lado in LADOS:
            m = c.medida(lado)[0]
            c.coluna(lado, m // 2 - 1 + (m % 2), risco)
    k.caixa(osso, (-.5, y + 7.6, -.5), (1, 1, 1), "gomos_botao", .15).pintar(ponta, "metal")
    p = k.caixa(osso, (-l / 2, y, -l / 2), (l, 2, l), "gomos_pelo", .85).pintar(pelo, "pena")
    for lado in LADOS:
        for x in range(l):
            p.ponto(lado, x, (x * 5) % 2, tom(pelo, .2 if x % 3 else -.22))
    cortar(p, "baixo", 0, 0, l - 1, l - 1), cortar(p, "cima", 1, 1, l - 2, l - 2)
    cortar(q, "baixo", 0, 0, l - 1, l - 1)


def touca_de_linho(k, cor=LINHO, fio=AZUL):
    """A touca justa das mulheres, de pontas amarradas debaixo do queixo."""
    q = k.caixa("hat", (-4, 25, -4), (8, 7, 8), "touca", .5).pintar(cor, "linho")
    cortar(q, "frente", 1, 2, 6, 6), cortar(q, "baixo", 0, 0, 7, 7)
    for lado in ("direita", "esquerda"):                                             # de lado, sobe da nuca para o rosto
        for x in range(8):
            z = 7 - x if lado == "direita" else x
            for y in range(7):
                if lado == "direita" and x > 5 and y > 4 or lado == "esquerda" and x < 2 and y > 4:
                    q.ponto(lado, x, y, None)
    q.linha(0, fio, "frente", passo=2).linha(1, tom(cor, -.12), "frente")
    for s in (-1, 1):
        k.caixa("head", (3.6 * s - .5, 23, -3.6), (1, 3, 1), "touca_fita%d" % s, -.16).pintar(cor, "linho")


def aba_de_couro(k, folha="#7A4E30"):
    """O avental de couro de quem trabalha com fogo, preso no pescoço."""
    w, h, d = k.tronco
    q = k.caixa("body", (-w / 2 + 1, k.quadril, -d / 2 - 1), (w - 2, h - 1, 1), "couro_peito", .12).pintar(folha, "couro").linha(0, tom(folha, -.35))
    q.ponto("frente", 1, 1, BRONZE).ponto("frente", w - 4, 1, BRONZE)
    o = k.osso("avental", "body", (0, k.quadril + 1, -d / 2))
    k.caixa(o, (-w / 2 + .5, 4, -d / 2 - 1.9), (w - 1, k.quadril - 3, 1), "couro_saia", .12).pintar(tom(folha, -.06), "couro").linha(-1, tom(folha, -.4)).linha(4, tom(folha, .18), "frente", passo=2)
    k.balanca(o, "x", 1.5, .05, passo=10)


def rolo_de_vela(k, cor=VERMELHO):
    """Um pedaço da vela, enrolado e às costas: a lã de um ano inteiro de ovelha."""
    o, d = nas_costas(k, "vela"), k.tronco[2] / 2
    q = k.caixa(o, (-8, k.topo - 7, d + .6), (16, 5, 5), "vela", .05).pintar(LINHO, "linho")
    for lado in ("frente", "tras", "cima", "baixo"):
        for x in range(16):
            if x // 2 % 2:
                for y in range(5):
                    q.ponto(lado, x, y, tom(cor, (.08, 0, -.05, -.1, -.2)[y]))
    for lado in ("direita", "esquerda"):                                             # a ponta do rolo
        q.pintar(tom(LINHO, -.1), "linho", lado).desenho(lado, 0, 0, ["ccccc", "c...c", "c.c.c", "c.ccc", "c...."], {"c": tom(LINHO, -.35)})
    for x in (-5, 4):
        k.caixa(o, (x, k.topo - 7.2, d + .4), (1, 5, 5), "vela_corda%g" % x, .22).pintar("#C8A468", "palha")
    r = k.volta("vela_tira", 5, 7, .5)                                               # as duas cordas que passam pelo ombro
    for lado in FACES:
        for x in range(r.medida(lado)[0]):
            if lado in ("direita", "esquerda", "baixo") or x not in (0, k.tronco[0] - 1):
                cortar(r, lado, x, 0, x, 9)
            else:
                r.coluna(lado, x, "#C8A468").coluna(lado, x, "#9A7A48", 2, 2)


def tabua_no_ombro(k, lado=-1):
    """A tábua do casco, no ombro: rachada, não serrada, para não vazar."""
    o = k.osso("costas_tabua", "body", (lado * (k.tronco[0] / 2 + 1), k.topo, 0), (-6, 0, 0))
    x = lado * (k.tronco[0] / 2 + 1.6)
    for i, dy in enumerate((0, 1.2)):
        q = k.caixa(o, (x - 1.5, k.topo + .3 + dy, -8 + 2 * i), (3, 1, 22), "tabua%d" % i, .02).pintar(("#C08A4E", "#A8723C")[i], "madeira")
        for z in (2, 9, 16):
            q.ponto("cima", 1, z, "#5E3E24")


def pente(k, lado=1):
    """O pente de osso, que cada pessoa daqui leva consigo."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 2.5, y - 2, z - 2.2), (5, 5, 1), "pente", -.05).pintar(OSSO, "liso")
    for f in ("frente", "tras"):
        q.desenho(f, 0, 0, [".hhh.", "bbbbb", "hhhhh", "d_d_d", "d_d_d"], {"h": OSSO, "b": "#A8805A", "d": tom(OSSO, -.1)})
        q.ponto(f, 0, 0, None), q.ponto(f, 4, 0, None)


def remo(k, lado=-1):
    """O remo, mais alto que a gente, com a pá para cima."""
    osso, x, z, _ = na_mao(k, lado)
    k.caixa(osso, (x - .5, 0, z - 1), (1, 28, 1), "remo", .05).pintar("#B07A42", "madeira")
    q = k.caixa(osso, (x - 1.5, 27, z - 1), (3, 10, 1), "remo_pa", -.05).pintar("#C08A4E", "madeira").linha(6, VERMELHO).linha(7, LINHO).linha(8, VERMELHO)
    for f in FACES:
        a, b = q.medida(f)
        if f in ("frente", "tras"):
            for i, j in ((0, 0), (2, 0), (0, 9), (2, 9)):
                q.ponto(f, i, j, None)


def arenques(k, lado=1):
    """Dois arenques na vara, ainda quentes da fumaça."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - 3, y, z - 1.4), (6, 1, 1), "vara", -.15).pintar("#7A5232", "madeira")
    for i, dx in enumerate((-2.4, 1)):
        q = k.caixa(osso, (x + dx, y - 6, z - 2), (1, 6, 2), "peixe%d" % i, .12).pintar(("#C8CED2", "#B9C2CA")[i], "liso")
        for f in FACES:
            a, b = q.medida(f)
            for u in range(a):
                if b == 6:
                    q.ponto(f, u, 0, "#8A7448"), q.ponto(f, u, 5, "#8E98A2"), q.ponto(f, u, 2 + u % 2, "#E8C878")
        q.ponto("direita", 0, 4, PRETO), q.ponto("esquerda", 1, 4, PRETO)
        k.caixa(osso, (x + dx - .5, y - .4, z - 1.6), (2, 1, 1), "rabo%d" % i, -.2).pintar("#A89058", "liso")


def barquinho(k, lado=1, vela=VERMELHO):
    """O barquinho de madeira, com vela e tudo."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - 1, y, z - 5), (2, 1, 6), "casco", .1).pintar("#A8703C", "madeira").linha(0, "#C08A4E")
    for i, dz in enumerate((-5.6, .8)):
        k.caixa(osso, (x - .5, y + .6, z + dz), (1, 2, 1), "proa%d" % i, 0).pintar("#8A5630", "madeira")
    k.caixa(osso, (x - .5, y + 1, z - 2.6), (1, 5, 1), "mastro", -.25).pintar("#6E4628", "madeira")
    q = k.caixa(osso, (x - 2, y + 2.2, z - 3), (4, 3, 1), "velinha", -.12).pintar(LINHO, "linho")
    for f in ("frente", "tras"):
        q.coluna(f, 0, vela), q.coluna(f, 2, vela)


def patins(k, lado=1):
    """Os patins de osso, levados pela correia: o rio já endureceu."""
    osso, x, z, y = na_mao(k, lado)
    for i, (dx, dz, desce) in enumerate(((-1.6, -2.6, 0), (.8, -.8, 1))):
        k.caixa(osso, (x + dx, y - 3 - desce, z + dz + 1.4), (1, 4 + desce, 1), "patim_correia%d" % i, -.3).pintar("#6E4A2E", "couro")
        k.caixa(osso, (x + dx, y - 5 - desce, z + dz - 1.4), (1, 1, 6), "patim%d" % i, .12).pintar(OSSO, "liso").linha(0, tom(OSSO, .3))
        k.caixa(osso, (x + dx, y - 4 - desce, z + dz - 1.6), (1, 1, 1), "patim_ponta%d" % i, .1).pintar(OSSO, "liso")


def flauta_de_pa(k):
    """A flauta de uma tábua só, com um furo para cada nota, pendurada no peito."""
    d = k.tronco[2] / 2
    o = k.osso("flauta", "body", (0, k.topo - 2, -d))
    q = k.caixa(o, (-2.5, k.topo - 10, -d - 1.9), (5, 4, 1), "flauta", .02).pintar("#B07A42", "madeira")
    for f in ("frente", "tras"):
        q.desenho(f, 0, 0, ["ppppp", "xyxyx", "xyxyx", "xyxyx"], {"p": PRETO, "x": "#B98448", "y": "#9A6634"})
        for i, x in enumerate((4, 3, 2) if f == "frente" else (0, 1, 2)):            # os furos vão ficando rasos: a tábua afina
            for y in range(3 - (2 - i), 4) if i else range(2, 4):
                q.ponto(f, x, y, None)
    for x in (-2.4, 1.4):
        k.caixa(o, (x, k.topo - 6.4, -d - 1.7), (1, 6, 1), "flauta_fio%g" % x, -.32).pintar("#6E4A2E", "couro")
    k.balanca(o, "z", 1.5, .05, passo=4)


def boneca(k, lado=1):
    """A boneca de pano, com o vestido igual ao da dona."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - 1, y - 4, z - 1.8), (2, 3, 1), "boneca_saia", .15).pintar(AZUL, "pano").linha(-1, AMARELO)
    k.caixa(osso, (x - 1, y - 1.4, z - 1.8), (2, 2, 1), "boneca_rosto", .1).pintar("#D8A078", "liso").linha(0, "#7A3A22").ponto("frente", 0, 1, PRETO).ponto("frente", 1, 1, PRETO)


# ---------------------------------------------------------------- a gente

SAPATO = ("sapatos", "#5A3E2A")
GENTE = [
    # a tecelã de vela
    dict(idade="adulta", pele="areia", olho="castanho", cabelo=("curto", "castanho"), roupa=[(vestido_de_alcas, AZUL, fita(TRANCA, "#24425E", v="l")), SAPATO, (rolo_de_vela, VERMELHO)], cabeca=(touca_de_linho, LINHO, AZUL)),
    # o construtor de barco
    dict(idade="adulto", largo=1, pele="clara", olho="verde", cabelo=("curto", "ruivo"), barba=("curta", "ruivo"), roupa=[("calca", MARROM, 1), (bandas, "#A89878"), SAPATO, (tunica_de_la, VERDE, fita(LOSANGO, "#2E4A2E")), ("cinto", "#5A3A24", BRONZE), (tabua_no_ombro,)],
        cabeca=("gorro", "#7A5A3A", ("#C8A468",))),
    # a ferreira
    dict(idade="moca", pele="morena", olho="mel", cabelo=("tranca", "preto", AMARELO), roupa=[("calca", "#4A4448", 1), SAPATO, (tunica_de_la, "#A8562E", fita(ZIGUE, "#5E2E1C"), 3, None, None, "dobrada"), (aba_de_couro,)], cabeca=("faixa_na_testa", AMARELO, (["v..v"], FIOS)), leva=[("ferramenta", "#8A5A34", "#8E949C", "martelo")]),
    # o fazedor de pentes
    dict(idade="moco", pele="rosada", olho="azul", cabelo=("topete", "loiro"), roupa=[("calca", "#5E5A66", 1), (bandas, CINZA), SAPATO, (tunica_de_la, AMARELO, fita(TRANCA, "#7A4A1E", a="l", v="z")), ("cinto", "#5A3A24", BRONZE)], leva=[(pente,)]),
    # a abelheira
    dict(idade="velha", pele="areia", olho="cinza", cabelo=("coque", "branco"), roupa=[(vestido_de_alcas, "#8A5A34", fita(LOSANGO, "#4E3220"), "aoal"), SAPATO, ("xale", CINZA, "#6E727A")], cabeca=("lenco", "#D8B878"), leva=[("cesto_na_mao", "#B9874A", ("#E8A83A", "#F2C860", "#D88A2A"))]),
    # o contador de sagas
    dict(idade="velho", pele="clara", olho="castanho", cabelo=("curto", "branco"), barba=("comprida", "branco", 4), roupa=[("calca", "#5E5650", 1), SAPATO, (tunica_de_la, "#6E7E94", fita(TRANCA, "#38424E", v="l"), 3), ("manto", CINZA, "#5E626A", 1, BRONZE, 4), (flauta_de_pa,)],
        cabeca=("capuz", CINZA, "#5E626A"), leva=[("cajado", "#7A5232", 23)]),
    # a vidreira de contas, que veio de longe e ficou
    dict(idade="adulta", pele="negra", olho="castanho", cabelo=("trancas", "preto", AMARELO), roupa=[(vestido_de_alcas, VERMELHO, fita(LOSANGO, "#5E1C1A"), "azlgvo"), SAPATO, ("colares", AZUL, AMARELO), ("pulseiras", BRONZE)], cabeca=("faixa_na_testa", AZUL, (["a.l."], FIOS))),
    # o cozinheiro do porto
    dict(idade="adulto", pele="oliva", olho="preto", cabelo=("curto", "preto"), barba=("curta", "preto"), roupa=[("calca", "#4E5A66", 1), (bandas, "#8E8468"), SAPATO, (tunica_de_la, LINHO, fita(ZIGUE, "#8A3A2E", a="l"), 6, VERMELHO, None, "dobrada"), ("avental", "#C8B48E", "#8A6A48", 5)],
        cabeca=("gorro", VERMELHO, (AMARELO,)), leva=[(arenques,)]),
    dict(idade="crianca", pele="clara", olho="verde", cabelo=("trancas", "ruivo", AZUL), roupa=[(vestido_de_alcas, VERDE, fita(ZIGUE, "#2E4A2E"), "va"), SAPATO], leva=[(boneca,)]),
    dict(idade="crianca", pele="morena", olho="castanho", cabelo=("cacheado", "preto"), roupa=[("calca", MARROM, 1), SAPATO, (tunica_de_la, VERMELHO, fita(LOSANGO, "#5E1C1A"), 5), ("cinto", "#5A3A24", BRONZE)], leva=[(barquinho, 1, AZUL)]),
    dict(idade="crianca", pele="parda", olho="mel", cabelo=("curto", "castanho"), roupa=[("calca", "#5E5A66", 1), (bandas, "#A89878"), SAPATO, (tunica_de_la, AZUL, fita(TRANCA, "#24425E", v="l"), 5)], cabeca=(gorro_de_gomos, LARANJA, LINHO), leva=[(patins,)]),
    # a do leme
    dict(idade="moca", pele="dourada", olho="preto", cabelo=("rabo", "preto", VERMELHO), roupa=[("calca", "#4A4E5E", 1), (bandas, "#7E8A94"), SAPATO, (tunica_de_la, "#2E7E86", fita(TRANCA, "#1C4448", v="l")), ("cinto", "#5A3A24", BRONZE), ("manto", "#9A3A34", AMARELO, -1, BRONZE, 8)], leva=[(remo, 1)]),
]

APRENDIZ = [
    dict(idade="moca", pele="clara", olho="castanho", cabelo=("trancas", "castanho", AZUL), roupa=[("calca", "#6A5E54", 1), SAPATO, (tunica_de_la, "#A89878", fita(LOSANGO, "#6E5E48", a="l"), 4)], grande=(gorro_de_gomos, "#7A5A3A", "#A88A5E", "#5A4432"),
        festa=[(vestido_de_alcas, AZUL, fita(TRANCA, "#24425E", v="l"), "avlgaz"), SAPATO], cabeca=(gorro_de_gomos, "#2E7E6A", AMARELO, "#B08A5E"), pena=("#D8433A", "#F4EEDC", 1, 33, 4.9)),
    dict(idade="moco", pele="parda", olho="preto", cabelo=("curto", "preto"), roupa=[("calca", "#5E5650", 1), SAPATO, (tunica_de_la, "#8E8A78", fita(ZIGUE, "#54503E", a="l"))], grande=(gorro_de_gomos, "#5E6A74", "#8E9AA4", "#4A3E36"),
        festa=[("calca", MARROM, 1), (bandas, "#C8B48E"), SAPATO, (tunica_de_la, VERMELHO, fita(TRANCA, "#5E1C1A", v="l")), ("cinto", "#5A3A24", BRONZE), ("manto", AZUL, AMARELO, 1, BRONZE, 6)], cabeca=(gorro_de_gomos, AMARELO, VERMELHO, "#8A6A4A"), pena=("#D8382E", "#F2C23A", -1, 33, 4.9)),
]


# ---------------------------------------------------------------- o prato

def peixe(i, cabeca, rabo, cor, costas, brasa):
    """Um arenque inteiro, da boca ao rabo, com a marca da grelha de fumaça."""
    (x0, y0), (x1, y1) = cabeca, rabo
    n = math.hypot(x1 - x0, y1 - y0)
    dx, dy = (x1 - x0) / n, (y1 - y0) / n
    em = lambda a, b: (x0 + dx * n * a - dy * b, y0 + dy * n * a + dx * b)            # a: da boca (0) ao rabo (1); b: para a barriga
    i.placa([em(.94, 0), em(1.17, 3.6), em(1.09, 0), em(1.17, -3.6)], tom(cor, -.12), "liso", chanfro=.8)
    i.placa([em(.44, 2), em(.6, 4.6), em(.66, 1.4)], tom(cor, -.2), "liso", chanfro=.6)
    i.cano([em(0, .2), em(.5, 0), em(1, 0)], lambda t: np.interp(t, [0, .1, .34, .7, 1], [1.5, 2.7, 3.7, 2.4, 1.1]), cor, "liso")
    i.cano([em(.16, -1.7), em(.45, -2), em(.86, -.6)], .85, costas, "liso", borda=False)
    for a in (.36, .5, .64):
        for b in (-.6, .4, 1.4):
            q = em(a + b * .02, b)
            i.ponto(int(q[0]), int(q[1]), brasa)
    for b in (-1.4, -.4, .6, 1.6):                                                   # a guelra
        q = em(.21 + .012 * abs(b), b)
        i.ponto(int(q[0]), int(q[1]), tom(cor, -.38))
    q = em(.1, -.5)
    i.ponto(int(q[0]), int(q[1]), "#2A2018")


def prato():
    """Arenque defumado: um peixe dourado, outro ainda prateado, e o pão chato de cevada atrás, do furo no meio."""
    i = Item("arenque_defumado")
    i.bola(10.6, 9.4, 9.4, 8.2, "#B98A4E", "migalha")                                # o pão de pendurar no varal
    i.bola(10.6, 8.7, 7.6, 6.2, "#DDB478", "migalha", borda=False)
    i.bola(10.4, 7.6, 2.2, 1.8, "#5E3E22", "liso")
    for x, y in ((5, 6), (6, 11), (14, 3), (16, 7), (9, 3)):
        i.ponto(x, y, "#A8783E")
    peixe(i, (3.4, 21.4), (23.6, 8.6), "#E0A23E", "#9A5E22", "#A8661E")
    peixe(i, (8.6, 29), (27.6, 16.6), "#D4D6CC", "#7E8A92", "#B08A48")
    i.cano([(20.6, 30), (24, 27), (29.4, 25.4)], .7, "#4E7A3A", "liso")              # o raminho de zimbro
    for x, y in ((23, 29.2), (26.4, 28.2), (29, 27.6)):
        i.bola(x, y, 1.5, 1.5, "#4A5CA0", "liso")
    return i


# ---------------------------------------------------------------- a parede da loja (128 por 128; o meio fica livre para quem vende)

TABUA, VIGA = "#7A5636", "#46301F"


def aduelas(t, y0, y1, passo=9, cor=TABUA, semente=5):
    """A parede de tábua em pé, cada uma encaixada na vizinha."""
    import random
    r, x = random.Random(semente), 0
    while x < t.w:
        w = passo + r.choice((-1, 0, 0, 1))
        c = loja.tom(cor, r.uniform(-.14, .1))
        t.ret(x, y0, w, y1 - y0, c), t.ret(x, y0, 1, y1 - y0, loja.tom(c, -.5)), t.ret(x + 1, y0, 1, y1 - y0, loja.tom(c, .16)), t.ret(x + w - 2, y0, 1, y1 - y0, loja.tom(c, -.16))
        for _ in range((y1 - y0) // 16):                                             # o veio
            a, b = x + r.randrange(2, max(3, w - 2)), y0 + r.randrange(0, max(1, y1 - y0 - 12))
            t.ret(a, b, 1, r.randrange(5, 12), loja.tom(c, -.13))
        x += w


def tranca_na_viga(t, x0, x1, y, cores=(VERMELHO, AMARELO), alto=3.2, volta=18, fundo=VIGA):
    """O entalhe: duas fitas que passam uma por cima da outra, de ponta a ponta."""
    for quem in (0, 1):
        for x in range(x0, x1):
            f = 2 * math.pi * (x - x0) / volta
            yy = y + alto * math.sin(f + quem * math.pi)
            perto = abs(math.sin(f)) < .5
            de_cima = (int((x - x0) / (volta / 2) + .5) % 2) == quem
            if perto and not de_cima:
                continue
            k = -.08 if math.cos(f + quem * math.pi) < 0 else .1
            t.ret(x, round(yy) - 2, 1, 5, loja.tom(fundo, -.45)), t.ret(x, round(yy) - 1, 1, 3, loja.tom(cores[quem], k)), t.ponto(x, round(yy) - 1, loja.tom(cores[quem], k + .22))


def vela_pendurada(t, x, y, w, h, cor=VERMELHO):
    """Um pano de vela a secar: listra de lã vermelha e branca, com a trama de couro por cima."""
    for i in range(w):
        c = cor if i // 5 % 2 == 0 else LINHO
        queda = h - (2 if (i // 3) % 2 else 0)
        t.ret(x + i, y, 1, queda, loja.tom(c, (.08, .02, -.04, -.1, -.03)[i % 5]))
        t.ret(x + i, y + queda - 1, 1, 1, loja.tom(c, -.4))
    for k in range(-h, w, 11):                                                       # as tiras em losango
        for j in range(h - 3):
            for a in (k + j, w - 1 - k - j):
                if 0 <= a < w:
                    t.ret(x + a, y + j, 1, 1, loja.tom("#C8A468", -.1))


def peixes_na_vara(t, x, y, n=3, passo=8):
    """Arenque secando, pendurado pelo rabo."""
    t.ret(x - 2, y, n * passo + 2, 2, "#5E4028"), t.ret(x - 2, y, n * passo + 2, 1, "#8A6242")
    for i in range(n):
        a, c = x + i * passo, ("#B9C2CA", "#D0B06A", "#A8B4BE")[i % 3]
        t.poli([(a, y + 2), (a + 4, y + 2), (a + 2, y + 5)], loja.tom(c, -.25))
        t.oval(a - 1, y + 4, a + 5, y + 20, c, loja.tom(c, -.5)), t.ret(a, y + 7, 1, 9, loja.tom(c, .35)), t.ret(a + 3, y + 8, 1, 8, loja.tom(c, -.2))
        t.ponto(a + 1, y + 17, PRETO), t.ret(a + 1, y + 14, 3, 1, loja.tom(c, -.3))


def candeia(t, x, y, h=14):
    """A candeia de pedra-sabão: três correntes, uma tigela e o fogo."""
    for a in (x, x + 7, x + 14):
        t.linha([(x + 7, y), (a, y + h)], "#5E626A", 1)
    t.poli([(x - 1, y + h), (x + 15, y + h), (x + 11, y + h + 6), (x + 3, y + h + 6)], "#7E8488", "#3E4246"), t.ret(x + 1, y + h + 1, 12, 1, "#A8AEB2")
    t.poli([(x + 5, y + h), (x + 7, y + h - 8), (x + 10, y + h)], "#F2A03A"), t.poli([(x + 6, y + h), (x + 7, y + h - 4), (x + 9, y + h)], "#FFE28A")


def pao_de_furo(t, x, y, r=7):
    t.oval(x - r, y - r, x + r, y + r, "#C8985A", "#7A5230"), t.oval(x - r + 2, y - r + 1, x + r - 2, y + r - 3, "#DDB478"), t.oval(x - 2, y - 2, x + 2, y + 2, "#5E3E22")


def barrica(t, x, y, w=26, h=34, cor="#9A6A3C"):
    """O barril de aduela com aro de vara."""
    for i in range(w):
        k = abs(i - w / 2 + .5) / (w / 2)
        d = round(2.4 * k * k)
        t.ret(x + i, y + d, 1, h - 2 * d, loja.tom(cor, .16 - .5 * k * k - (.18 if i % 5 == 0 else 0)))
    for j in (4, 8, h - 10, h - 6):
        t.ret(x - 1, y + j, w + 2, 3, "#5E4028"), t.ret(x - 1, y + j, w + 2, 1, "#8A6242")


def parede():
    """A loja de dia: tábua em pé, a viga entalhada e pintada, a vela a secar, o peixe na vara e a corda de um inverno inteiro."""
    t, tm = loja.Tela(fundo=TABUA), loja.tom
    aduelas(t, 14, 108)
    t.ret(0, 0, loja.L, 14, VIGA), t.ret(0, 0, loja.L, 2, tm(VIGA, .2)), t.ret(0, 13, loja.L, 2, tm(VIGA, -.45))
    tranca_na_viga(t, 0, loja.L, 7)
    for x in (30, 94):                                                               # os esteios
        t.ret(x, 14, 5, 94, tm(VIGA, .06)), t.ret(x, 14, 1, 94, tm(VIGA, .3)), t.ret(x + 4, 14, 1, 94, tm(VIGA, -.4))
        t.ret(x - 2, 14, 9, 4, tm(VIGA, .12)), t.ret(x - 2, 17, 9, 1, tm(VIGA, -.4))
    t.ret(0, 102, loja.L, 6, tm("#7E8488", -.1))                                     # o pé de pedra
    for x in range(0, loja.L, 13):
        t.ret(x, 102, 1, 6, tm("#7E8488", -.5)), t.ret(x + 1, 102, 11, 1, tm("#7E8488", .2))
    loja.chao(t, "#8A6440", 108)
    for y in range(108, 128, 5):                                                     # a tábua do chão
        t.ret(0, y, loja.L, 1, tm("#8A6440", -.42)), t.ret(0, y + 1, loja.L, 1, tm("#8A6440", .1))
        for x in range((y * 7) % 31, loja.L, 37):
            t.ret(x, y, 1, 5, tm("#8A6440", -.42))
    t.sombra(0, 108, loja.L, 5, lambda x, j: 90 - (j - 108) * 17)
    # à esquerda: o peixe, a prateleira de pente e conta, a barrica com o pão de furo
    peixes_na_vara(t, 3, 18, 3)
    t.ret(1, 58, 28, 3, "#5E4028"), t.ret(1, 58, 28, 1, "#9A7048"), t.sombra(1, 61, 28, 3, 60)
    t.ret(3, 48, 9, 4, OSSO), t.ret(3, 48, 9, 1, "#FFFFFF"), t.ret(3, 51, 9, 1, tm(OSSO, -.35))      # o pente
    for x in range(3, 12, 2):
        t.ret(x, 52, 1, 6, tm(OSSO, -.12))
    t.ret(3, 50, 9, 1, "#A8805A")
    t.oval(14, 51, 27, 60, "#7E8488", "#3E4246"), t.ret(14, 50, 14, 5, TABUA), t.ret(14, 54, 14, 1, "#A8AEB2")   # a tigela de pedra com as contas
    for x, y, c in ((15, 51, AZUL), (18, 49, AMARELO), (21, 51, VERMELHO), (24, 50, VERDE), (20, 47, "#4EB0B8"), (23, 47, LARANJA)):
        t.ret(x, y, 3, 3, c), t.ponto(x, y, tm(c, .5)), t.ponto(x + 2, y + 2, tm(c, -.4))
    barrica(t, 2, 80, 26, 38)
    pao_de_furo(t, 10, 74), pao_de_furo(t, 20, 71, 6)
    t.ret(3, 80, 24, 2, "#B98A52")
    # à direita: a vela a secar, a corda no prego e a arca
    vela_pendurada(t, 101, 17, 25, 40)
    t.ret(99, 16, 29, 2, "#5E4028"), t.ret(99, 16, 29, 1, "#8A6242")
    for i, c in enumerate(("#C8A468", "#B08A50", "#D8B87C")):                        # o rolo de corda
        for a in range(0, 360, 6):
            r = 11 - i * 2.4
            t.ret(round(114 + r * math.cos(math.radians(a))), round(76 + r * 1.1 * math.sin(math.radians(a))), 2, 2, tm(c, .12 if a // 12 % 2 else -.18))
    t.ret(112, 60, 4, 6, "#5E4028")
    t.caixa(98, 97, 29, 21, "#8A5A34"), t.ret(98, 97, 29, 3, "#A8703E"), t.ret(98, 104, 29, 1, tm("#8A5A34", -.5))   # a arca
    for x in (102, 120):
        t.ret(x, 97, 3, 21, "#5E626A"), t.ret(x, 97, 1, 21, "#8E949C")
    t.ret(110, 102, 6, 6, BRONZE), t.ret(112, 104, 2, 3, "#3A2418")
    candeia(t, 36, 14, 10), candeia(t, 78, 14, 10)
    # o tapete
    t.ret(30, 120, 68, 8, AZUL), t.ret(30, 120, 68, 1, LINHO), t.ret(30, 127, 68, 1, LINHO)
    for x in range(68):
        f = x % 8
        t.ret(30 + x, 121 + (f if f < 5 else 8 - f), 1, 1, AMARELO), t.ret(30 + x, 122 + (4 - f if f < 5 else f - 4), 1, 1, LINHO)
    return t


def parede_de_noite():
    """De noite: a janela de tampo de madeira, vista da rua, com a viga entalhada por cima e a candeia acesa."""
    tm = loja.tom

    def fora(t):
        aduelas(t, 0, 128, 10, "#6E4C30", 11)
        t.ret(0, 0, t.w, 13, VIGA), t.ret(0, 12, t.w, 2, tm(VIGA, -.45))
        tranca_na_viga(t, 0, t.w, 6, (AZUL, AMARELO))
        for x in range(0, t.w, 15):                                                  # o pé de pedra
            t.ret(x, 112, 14, 16, tm("#7E8488", ((x * 7) % 5 - 2) * .05)), t.ret(x, 112, 14, 1, tm("#7E8488", .25)), t.ret(x + 14, 112, 1, 16, tm("#7E8488", -.5))

    def folha(t, x, y, w, h, lado):
        for i in range(0, w, 6):
            c = tm("#8A5E38", (i // 6 % 3 - 1) * .07)
            t.ret(x + i, y, min(6, w - i), h, c), t.ret(x + i, y, 1, h, tm(c, -.45))
        for j in (y + 6, y + h - 11):                                                # as duas travessas, com a ferragem enrolada
            t.ret(x, j, w, 5, tm(VERMELHO, -.05)), t.ret(x, j, w, 1, tm(VERMELHO, .2)), t.ret(x, j + 4, w, 1, tm(VERMELHO, -.4))
            for i in range(3, w - 1, 7):
                t.ret(x + i, j + 2, 2, 2, "#C8CED4")

    def dentro(t, x, y, w, h):
        t.ret(x, y, w, 4, VIGA)
        candeia(t, x + w // 2 - 7, y + 3, 14)
        peixes_na_vara(t, x + 5, y + 6, 2)
        t.ret(x + w - 22, y + 24, 20, 2, "#5E4028")
        for i, c in enumerate((AZUL, VERMELHO, AMARELO)):
            t.ret(x + w - 20 + i * 6, y + 20, 4, 4, c), t.ponto(x + w - 20 + i * 6, y + 20, tm(c, .5))

    return loja.janela(VERMELHO, fora, VIGA, semente=9, folha=folha, dentro=dentro)
