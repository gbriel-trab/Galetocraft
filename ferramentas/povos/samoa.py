"""Samoa de hoje: canga, camiseta, flor atrás da orelha, cesto de folha de coqueiro e a bola de kilikiti no fim da tarde.

As estampas vêm do siapo, o pano de casca pintado: folha de pandano enrolada, triângulo e pegada de passarinho.
Nada de tatuagem, colar de chefe, cetro, pena na cabeça, saia de palha, kava nem dança de guerra, e nada do que é de outras ilhas.
"""
import math

import numpy as np

import gente_roupas as R
import gerar_lojas as loja
from gente import FACES, LADOS, tom
from itens import Item
from roupeiro import camisa, canga, chapeu_grande, cortar, na_mao, saiote

CREME, BARRO, CAFE, TURQUESA, CORAL, SOL, PALMA, MARINHO, ROXO, ROSA, BRANCO, PALHA = \
    "#EAD9B2", "#A85F32", "#4A2E20", "#1F93A0", "#D8483A", "#EDB93A", "#3F8F4E", "#2A4B7C", "#7C4C92", "#E0708E", "#F6F1E6", "#D9BE86"

# as estampas do siapo, repetidas em volta da roupa: a é a cor forte, b a de sombra, c a da flor
FOLHA = ["..aa..", ".aab..", ".ab..c", "b...cc", ".....c", "a....."]
FAIXA = ["...", "...", "aaa", "a..", "aa.", "aaa", "...", "b.b", "...", "..."]             # a barra de triângulos, entre dois riscos
PEGADA = ["......", "a.a.a.", ".aaa..", "..a...", "......", ".....a", "a.a..a", "aa...a", "a....."]   # o pé do passarinho na areia
PANDANO = ["....a.", "...aa.", "..aab.", "..ab..", "......", ".a....", "aa....", "ab...a", "b...aa", "......"]
REDE = ["a.....", ".a...a", "..a.a.", "...a..", "..a.a.", ".a...a"]                                            # a malha da rede de pesca


def estampar(q, tile, a, b=None, c=None, lados=LADOS, y0=0, y1=None, desce=0):
    """Repete o desenho em volta da caixa, só onde há pano. desce: quantas linhas dele já foram gastas mais em cima."""
    cores = {"a": a, "b": b or tom(a, -.3), "c": c or a}
    n = 0
    for lado in lados:
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(y0, h if y1 is None else min(h, y1)):
                cor = cores.get(tile[(y - y0 + desce) % len(tile)][(x + n) % len(tile[0])])
                if cor and q.cor(lado, x, y)[3]:
                    q.ponto(lado, x, y, cor)
        n += w
    return q


def de(tile, *cores):
    """A mesma estampa, para a saia: ela tem dois lances, e o de baixo continua o desenho do de cima."""
    ja = []

    def pinta(q):
        estampar(q, tile, *cores, desce=ja[0] if len(ja) == 1 else 0)
        ja.append(q.medida("frente")[1])
        if len(ja) == 2:
            ja.clear()
    return pinta


# ---------------------------------------------------------------- a roupa

def estampada(k, cor, tile, *cores, manga="curta", gola=None):
    """A camisa de botão da festa e do escritório, estampada de siapo."""
    camisa(k, cor, manga, gola or tom(cor, .2), None, "pano")
    estampar(k.c["corpo"], tile, *cores, y0=1)
    for nome, q in k.caixas.items():
        if nome.startswith("dobra"):
            estampar(q, tile, *cores)
    m = k.tronco[0] // 2
    for y in range(3, k.tronco[1]):
        k.c["corpo"].ponto("frente", m, y, tom(cor, -.35) if y % 3 else BRANCO)


def puletasi(k, cor, tile, *cores):
    """A roupa de duas peças do mesmo pano: a bata até o quadril e a saia comprida, com o desenho grande na barra e no peito."""
    camisa(k, cor, "curta", tom(cor, .25), None, "pano")
    _, p = saiote(k, cor, 2 if not k.menor else 3, None, 0, None, "pano")
    estampar(p, tile, *cores, desce=2 if tile is FAIXA else 0)
    w, h, d = k.tronco
    q = k.volta("bata", -3 if not k.menor else -2, 5 if not k.menor else 4, .68).pintar(cor, "pano").linha(-1, tom(cor, -.3))
    cortar(q, "cima", 1, 1, w - 2, d - 2), cortar(q, "baixo", 0, 0, w - 1, d - 1)
    estampar(k.c["corpo"], tile, *cores, lados=("frente",), y0=3, y1=h - 2, desce=2 if tile is FAIXA else 0)
    for x in (0, w - 1):                                                             # a estampa do peito é uma faixa no meio
        k.c["corpo"].coluna("frente", x, cor)


def time(k, cor, faixa, manga="curta"):
    """A camiseta do time de kilikiti: a cor da vila e uma faixa no peito."""
    camisa(k, cor, manga, faixa, faixa, "pano")
    q = k.c["corpo"]
    for lado in LADOS:
        for y in (4, 5) if not k.menor else (3,):
            q.linha(y, faixa, lado)


def flor_na_orelha(k, cor=BRANCO, miolo=SOL, lado=1):
    """A flor de pua atrás da orelha: caiu do galho, já tem dono."""
    x = 4.25 if lado > 0 else -5.25
    q = k.caixa("head", (x, 27.2, -3), (1, 4, 4), "flor", .1).pintar(cor, "pano")
    for f in ("direita", "esquerda"):
        q.desenho(f, 0, 0, ["_pp_", "ppsp", "psmp", "_pp_"], {"p": cor, "s": tom(miolo, .15), "m": miolo})
    for f in ("frente", "tras"):
        q.ponto(f, 0, 0, None), q.ponto(f, 0, 3, None)
    for f in ("cima", "baixo"):
        q.ponto(f, 0, 0, None), q.ponto(f, 0, 3, None)


def ula(k, *cores):
    """O colar de flor e folha de quem recebe visita."""
    m, (w, h, _) = k.tronco[0] // 2, k.tronco
    q = k.volta("ula", h - 6, 6, .8)
    for f in FACES:
        a, b = q.medida(f)
        cortar(q, f, 0, 0, a - 1, b - 1)
    desce = ((-4, 0), (-3, 0), (-3, 1), (-2, 1), (-2, 2), (-2, 3), (-1, 3), (-1, 4), (0, 4), (0, 3), (1, 3), (1, 2), (1, 1), (2, 1), (2, 0), (3, 0))
    for f in ("frente", "tras"):
        for i, (x, y) in enumerate(desce):
            if 0 <= m + x < q.medida(f)[0]:
                q.ponto(f, m + x, y, tom(cores[i // 2 % len(cores)], .12 if i % 2 else -.12))


def chapeu_de_pandano(k, cor=PALHA, fita=CORAL, folga=0):
    """O chapéu de folha de pandano trançada, de aba larga. folga: emprestado de gente grande."""
    osso, a = ("hat", 0) if not folga else (chapeu_grande(k, folga), folga)
    y, l, aba = 29.7, 8 + a, 13 + a
    q = k.caixa(osso, (-aba / 2, y, -aba / 2), (aba, 1, aba), "aba").pintar(cor, "palha").linha(0, tom(cor, -.22), passo=2)
    q.pintar(tom(cor, -.34), "palha", "baixo")
    for lado in ("cima", "baixo"):
        for x, z in ((0, 0), (1, 0), (0, 1)):                                        # o canto da aba é redondo
            for u in (x, aba - 1 - x):
                for v in (z, aba - 1 - z):
                    q.ponto(lado, u, v, None)
    for lado in LADOS:
        for x in (0, 1, aba - 2, aba - 1):
            q.ponto(lado, x, 0, None)
    c = k.caixa(osso, (-l / 2, y + 1, -l / 2), (l, 3, l), "copa", .16).pintar(cor, "palha").linha(-1, fita).linha(-2, tom(fita, -.18), passo=2)
    k.caixa(osso, (-l / 2 + 1, y + 4.2, -l / 2 + 1), (l - 2, 1, l - 2), "copa_alto", .1).pintar(tom(cor, .06), "palha")
    cortar(c, "baixo", 0, 0, l - 1, l - 1)


# ---------------------------------------------------------------- o que se leva

def leque(k, lado=1, borda=CORAL):
    """O leque trançado: serve para o calor, para a mosca e para apontar o caminho."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - .5, y - 1.4, z - 1.7), (1, 4, 1), "leque_cabo", -.08).pintar("#8A5A34", "madeira")
    q = k.caixa(osso, (x - 3, y + 2.4, z - 1.7), (6, 6, 1), "leque_folha", -.04).pintar(PALHA, "palha")
    for f in ("frente", "tras"):
        q.desenho(f, 0, 0, ["__bb__", "_bpqb_", "bpqpqb", "bqpqpb", "_bqpb_", "__bb__"], {"b": borda, "p": PALHA, "q": tom(PALHA, -.2)})
    for f in ("cima", "baixo"):
        for i in (0, 1, 4, 5):
            q.ponto(f, i, 0, None)
    for f in ("direita", "esquerda"):
        for i in (0, 1, 4, 5):
            q.ponto(f, 0, i, None)


def vara_de_cestos(k, lado=-1):
    """A vara no ombro com um cesto em cada ponta: taro para lá, coco para cá, e o caminho da roça inteiro para conversar."""
    x = lado * (k.tronco[0] / 2 + 1.4)
    o = k.osso("costas_vara", "body", (x, k.topo, 0))
    k.caixa(o, (x - .5, k.topo + .1, -12), (1, 1, 24), "vara", .06).pintar("#9A6A3C", "madeira")
    for i, z in enumerate((-13.5, 8.5)):
        p = k.osso("costas_cesto%d" % i, o, (x, k.topo + .5, z + 2.5))
        k.caixa(p, (x - .5, k.topo - 5, z + 2), (1, 6, 1), "cesto_corda%d" % i, -.3).pintar("#C8A468", "palha")
        R.cesto(k, p, x - 2.5, k.topo - 9, z, 5, 4, 5, "#A8A050", "cesto_v%d" % i)
        for j, c in enumerate((("#7A5A4A", "#8E6A5E", "#6E4E44"), ("#6FA23E", "#8A5A34", "#7FB04A"))[i]):
            k.caixa(p, (x - 2.2 + 1.5 * (j % 2), k.topo - 5.6, z + .5 + 1.4 * j), (2, 2, 2), "no_cesto_v%d_%d" % (i, j)).pintar(c, "palha")
        k.balanca(p, "x", 3, .06, i, passo=8)


def buzio(k, lado=1):
    """O búzio grande: um sopro avisa a vila de que a canoa voltou."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 1.5, y - .6, z - 3.6), (3, 3, 4), "buzio", .1).pintar(CREME, "liso")
    q.desenho("frente", 0, 0, ["crr", "rRr", "rrc"], {"c": CREME, "r": "#EFA08A", "R": "#C8584A"})
    for lado_ in ("direita", "esquerda", "cima"):
        for i in range(q.medida(lado_)[0]):
            q.ponto(lado_, i, i % 3, "#C08A56")
    k.caixa(osso, (x - 1, y + 2.2, z - 2.2), (2, 2, 2), "buzio_volta", .06).pintar(tom(CREME, -.08), "liso").linha(-1, "#C08A56", passo=2)
    k.caixa(osso, (x - .5, y + 4, z - 1.7), (1, 1, 1), "buzio_ponta").pintar(tom(CREME, .1), "liso")


def bastao(k, faixa=CORAL, lado=-1):
    """O bastão de kilikiti, de três lados, quase do tamanho de quem joga."""
    osso, x, z, y = na_mao(k, lado)
    n = 13 if not k.menor else 10
    k.caixa(osso, (x - .5, y - 1.6, z - 1.7), (1, 5, 1), "bastao_cabo", .04).pintar(faixa, "pano").linha(1, BRANCO).linha(3, BRANCO)
    q = k.caixa(osso, (x - 1, y + 3.2, z - 2.2), (2, n, 2), "bastao", .12).pintar("#C99A5C", "madeira").linha(0, "#A8763E")
    for i in (2, 3, 6):
        q.linha(i, faixa if i != 6 else TURQUESA)


def tambor_de_mao(k):
    """O pātē: um tronquinho cavado e uma vareta. Um toque para o jogo, outro para o jantar."""
    osso, x, z, y = na_mao(k, 1)
    q = k.caixa(osso, (x - 1.5, y - 1, z - 5), (3, 3, 8), "pate", .08).pintar("#8E5A32", "madeira")
    for i in range(1, 7):
        q.ponto("cima", 1, i, "#2A1A12")
    for f in ("frente", "tras"):
        q.pintar("#C99A5C", "madeira", f).ponto(f, 1, 1, "#8E5A32")
    osso, x, z, y = na_mao(k, -1)
    k.caixa(osso, (x - .5, y - .4, z - 5), (1, 1, 6), "vareta", -.1).pintar("#D9B47A", "madeira")


def coco_verde(k, lado=1, canudo=CORAL):
    """O coco verde aberto na hora, com canudo."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 2, y - .8, z - 4.4), (4, 4, 4), "coco", .06).pintar("#6FA23E", "liso").linha(0, "#8CBB55").linha(-1, "#4E7E2E")
    q.pintar("#F2EBD6", "liso", "cima", 1, 1, 2, 2)
    for f in LADOS:
        for u in (0, 3):
            q.ponto(f, u, 0, None), q.ponto(f, u, 3, None)
    for u, v in ((0, 0), (3, 0), (0, 3), (3, 3)):
        q.ponto("cima", u, v, None), q.ponto("baixo", u, v, None)
    k.caixa(osso, (x, y + 2.6, z - 2.6), (1, 4, 1), "canudo", -.28).pintar(canudo, "liso").linha(1, BRANCO)


def livro(k, capa=CORAL, lado=1):
    """O caderno da escola, debaixo do braço."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 2, y - .6, z - 1.7), (4, 5, 1), "livro", .06).pintar(capa, "couro")
    q.desenho("frente", 0, 1, [".cc.", "...."], {"c": BRANCO}), q.pintar(BRANCO, "liso", "cima"), q.pintar(BRANCO, "liso", "esquerda")


def pano_de_siapo(k, lado=1):
    """O siapo recém-pintado, ainda na mão de quem fez."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 3, y - 6, z - 1.9), (6, 9, 1), "siapo", -.05).pintar(CREME, "linho")
    for f in ("frente", "tras"):
        q.desenho(f, 0, 0, ["mmmmmm", "mbcccm", "mbbccm", "mbbbcm", "mmmmmm", "mcccbm", "mccbbm", "mcbbbm", "mmmmmm"], {"m": CAFE, "b": BARRO, "c": CREME})


def oleo(k, lado=1):
    """O vidrinho de óleo de coco com flor de pua dentro."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - 1, y - .6, z - 2.8), (2, 4, 2), "vidro", .1).pintar("#E8B84A", "liso").linha(0, "#F6DC8C").ponto("frente", 1, 2, BRANCO)
    k.caixa(osso, (x - .5, y + 3.4, z - 2.3), (1, 1, 1), "rolha", .08).pintar("#8A5A34", "madeira")


def embrulho(k, lado=1):
    """Folha de taro com leite de coco dentro, saída agora da pedra quente."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 2, y - .6, z - 4.2), (4, 3, 4), "embrulho", .1).pintar("#4E7E36", "liso").linha(-1, "#36602A")
    for f in ("cima", "frente", "tras"):
        a, b = q.medida(f)
        for i in range(b):
            q.ponto(f, (i + 1) % a, i, "#7FA84E")
        q.coluna(f, a // 2, "#D9BE86")


def enxo(k, lado=-1):
    """O enxó de tirar lasca do casco."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - .5, y - 1.4, z - 1.7), (1, 8, 1), "enxo_cabo", .04).pintar("#9A6A3C", "madeira").linha(6, "#C8A468").linha(5, "#C8A468")
    k.caixa(osso, (x - .5, y + 5.4, z - 4.6), (1, 1, 3), "enxo_braco", .06).pintar("#8A5630", "madeira")
    k.caixa(osso, (x - 1, y + 4.2, z - 5.4), (2, 2, 1), "enxo_folha", .04).pintar("#9AA6B0", "metal").linha(-1, "#D6DEE4")


# ---------------------------------------------------------------- a gente

GENTE = [
    # a professora, que recebe quem chega
    dict(idade="adulta", pele="morena", olho="castanho", cabelo=("coque", "preto"), roupa=[(puletasi, CORAL, FOLHA, SOL, "#9E2C26", BRANCO)], leva=[(flor_na_orelha,), (leque, 1, TURQUESA)]),
    # o roceiro de taro
    dict(idade="adulto", largo=1, pele="parda", olho="preto", cabelo=("curto", "preto"), barba=("bigode", "preto"), roupa=[("camisa", PALMA, "sem", "#2E6A3A"), (canga, "#6E4A32", de(FAIXA, CREME, "#C99A5C"), 3)], cabeca=(chapeu_de_pandano, PALHA, "#7A4A2E"), leva=[(vara_de_cestos,)]),
    # a navegadora das estrelas
    dict(idade="moca", pele="canela", olho="castanho", cabelo=("rabo", "preto", CORAL), roupa=[("camisa", MARINHO, "curta", BRANCO, BRANCO), (canga, TURQUESA, de(PEGADA, CREME, SOL), 3)], leva=[(flor_na_orelha, SOL, CORAL, -1), (buzio,)]),
    # o batedor de kilikiti
    dict(idade="moco", pele="ambar", olho="mel", cabelo=("topete", "preto"), roupa=[(time, SOL, MARINHO), (canga, MARINHO, None, 4, SOL)], leva=[(bastao, CORAL)]),
    # a pintora de siapo
    dict(idade="velha", pele="cobre", olho="castanho", cabelo=("coque", "cinza"), roupa=[(puletasi, CREME, FAIXA, BARRO, CAFE)], leva=[(flor_na_orelha, CORAL, SOL), (pano_de_siapo,), ("ferramenta", "#9A6A3C", BARRO, "pincel")]),
    # o entalhador de tambor
    dict(idade="velho", pele="negra", olho="castanho", cabelo=("curto", "branco"), barba=("cavanhaque", "branco"), oculos="#D8B25A", roupa=[("camisa", BRANCO, "curta", "#D8D2C2", "#D8D2C2"), (canga, MARINHO, None, 3, "#1A2E4E")], leva=[(tambor_de_mao,)]),
    # a erveira do óleo de coco
    dict(idade="adulta", pele="ebano", olho="preto", cabelo=("black", "preto"), roupa=[("camisa", SOL, "curta", BRANCO, "#B8862A"), (canga, PALMA, de(FOLHA, "#8CC45A", "#2E6A3A", BRANCO), 2), (ula, BRANCO, CORAL, PALMA)], leva=[(flor_na_orelha, ROSA, SOL, -1), (oleo,)]),
    # o cozinheiro do forno de pedra
    dict(idade="adulto", pele="dourada", olho="preto", cabelo=("cacheado", "preto"), roupa=[("camisa", BRANCO, "sem", TURQUESA), (canga, CORAL, de(PANDANO, CREME, "#8E2A24"), 4)], leva=[(embrulho,)]),
    # as crianças: a da escola, a do coco e a do tambor
    dict(idade="crianca", pele="canela", olho="castanho", cabelo=("coques", "preto", BRANCO), roupa=[("camisa", BRANCO, "curta", "#C9D6E4", "#C9D6E4"), (canga, "#2F6FB0", None, 3, "#1E4C80")], leva=[(livro, CORAL)]),
    dict(idade="crianca", pele="parda", olho="mel", cabelo=("cacheado", "castanho"), roupa=[(time, CORAL, BRANCO), (canga, SOL, de(PEGADA, BARRO, BARRO), 3)], leva=[(flor_na_orelha, BRANCO, SOL, -1), (coco_verde, 1, TURQUESA)]),
    dict(idade="crianca", pele="areia", olho="verde", cabelo=("curto", "mel"), roupa=[("camisa", TURQUESA, "curta", SOL, SOL), ("calca", MARINHO, 4)], leva=[(bastao, SOL)]),
    # a mestra de canoa
    dict(idade="moca", pele="oliva", olho="castanho", cabelo=("coque", "castanho"), roupa=[("camisa", "#5E8E9A", "sem", BRANCO), (canga, CAFE, de(REDE, "#C8A06A"), 4)], leva=[(flor_na_orelha, CORAL, SOL, -1), (enxo,)]),
]

APRENDIZ = [
    dict(idade="moca", pele="morena", olho="castanho", cabelo=("rabo", "preto", TURQUESA), roupa=[("camisa", CREME, "curta", "#C8B48A", "#C8B48A"), (canga, "#7A6248", de(PEGADA, CREME, CREME), 3)], grande=(chapeu_de_pandano, "#C9AC72", "#6E4A32"),
        festa=[(puletasi, TURQUESA, FOLHA, SOL, "#146672", BRANCO)], cabeca=(chapeu_de_pandano, "#E6CE98", CORAL), pena=("#D8433A", "#F4EEDC", 1, 32, 4.9)),
    dict(idade="moco", pele="canela", olho="preto", cabelo=("cacheado", "preto"), roupa=[("camisa", "#8E9A7A", "sem", "#6E7A5E"), (canga, "#5E5248", de(FAIXA, "#A8906A", "#8A7656"), 4)], grande=(chapeu_de_pandano, "#BFA468", "#4E5A3A"),
        festa=[(estampada, CORAL, FOLHA, SOL, "#8E2A24", BRANCO), (canga, MARINHO, None, 3, SOL)], cabeca=(chapeu_de_pandano, "#E6CE98", TURQUESA), pena=("#E8862E", "#F2C23A", -1, 32, 4.9)),
]


# ---------------------------------------------------------------- o prato

def pargo(i, boca, rabo, cor, costas, corte):
    """Um peixe de recife, alto e de nadadeira espetada, inteiro."""
    (x0, y0), (x1, y1) = boca, rabo
    n = math.hypot(x1 - x0, y1 - y0)
    dx, dy = (x1 - x0) / n, (y1 - y0) / n
    em = lambda a, b: (x0 + dx * n * a - dy * b, y0 + dy * n * a + dx * b)            # a: da boca (0) ao rabo (1); b: para a barriga
    i.placa([em(.92, -.6), em(1.2, -5), em(1.14, 0), em(1.26, 4.6), em(.92, .8)], costas, "liso", chanfro=.8)
    i.placa([em(.2, -3.4), em(.36, -7.4), em(.5, -6), em(.62, -6.8), em(.72, -4.8), em(.86, -4), em(.88, -1.6)], costas, "liso", chanfro=.7)
    i.placa([em(.5, 3), em(.62, 6.6), em(.74, 2.4)], costas, "liso", chanfro=.6)
    i.cano([em(0, .4), em(.4, 0), em(1, 0)], lambda t: np.interp(t, [0, .1, .3, .5, .8, 1], [1.3, 3.2, 5, 4.9, 2.6, 1.3]), cor, "liso")
    i.cano([em(.22, 2.6), em(.45, 3), em(.8, 1.2)], .9, tom(cor, .3), "liso", borda=False)
    for a in (.44, .58, .72):                                                        # os cortes onde o leite de coco entra
        for b in (-2, -1, 0, 1):
            q = em(a - .02 * b, b)
            i.ponto(int(q[0]), int(q[1]), corte)
    for b in (-2.4, -1.4, -.4, .6, 1.6):                                             # a guelra
        q = em(.27 + .02 * abs(b + .4), b)
        i.ponto(int(q[0]), int(q[1]), tom(cor, -.38))
    x, y = (int(v) for v in em(.14, -1.3))                                           # o olho
    i.ponto(x, y, "#FBF6EA"), i.ponto(x + 1, y, "#FBF6EA"), i.ponto(x, y + 1, "#FBF6EA"), i.ponto(x + 1, y + 1, "#1E1612")


def prato():
    """Peixe na folha: um peixe de recife inteiro, assado na pedra quente dentro da folha, com taro e leite de coco."""
    i = Item("peixe_na_folha")
    i.placa([(.8, 20.6), (5.6, 9), (17, 2.4), (30.6, 2.8), (31, 12), (22.6, 26.4), (10.6, 30.6), (2.6, 29)], "#3E8A42", "liso", chanfro=1.5)
    for (a, b), (c, d) in (((8, 26), (4, 19)), ((13, 27), (20, 27)), ((22, 14), (29, 13)), ((9, 13), (8, 8)), ((26, 8), (25, 4))):
        i.linha(a, b, c, d, "#2E6E34")
    i.cano([(3.4, 28), (15, 19), (29.6, 4)], .7, "#8CC45A", "liso", borda=False)
    i.bola(10.4, 23.8, 6.6, 3, "#EFF1F2", "liso", giro=-32, borda=False)            # o leite de coco, empoçado na folha
    for x, y, r in ((21.6, 23, 4.4), (26, 17.4, 3.8)):                               # as rodelas de taro
        i.bola(x, y, r, r * .78, "#7A5546", "liso")
        i.bola(x, y - .5, r * .78, r * .58, "#D6C6CE", "migalha", borda=False)
        for a, b in ((-1, 0), (1, -1), (0, 1)):
            i.ponto(int(x + a), int(y - .5 + b), "#9A7A96")
    pargo(i, (3.4, 20.4), (21.6, 8.2), "#E8734A", "#C04A34", "#8E2E22")
    return i


# ---------------------------------------------------------------- a parede da loja (128 por 128; o meio fica livre para quem vende)

def lagoa(t, noite=False):
    """O que se vê de dentro de uma casa sem parede: o céu, a ilha, o recife, a lagoa e a praia."""
    tm = loja.tom
    m = lambda a, b, k: "#%02x%02x%02x" % tuple(round(int(a[i:i + 2], 16) * (1 - k) + int(b[i:i + 2], 16) * k) for i in (1, 3, 5))
    ceu, longe = ("#16233F", "#33507A") if noite else ("#6FC4E8", "#DDF3EE")
    for y in range(0, 56):
        t.ret(0, y, loja.L, 1, m(ceu, longe, y / 55))
    if noite:
        for i in range(34):
            t.ponto((i * 37) % 127, 14 + (i * 23) % 34, "#E8ECF4" if i % 3 else "#8EA4C8")
        t.oval(56, 20, 68, 32, "#F6EFD2")
    else:
        for x, y, w in ((36, 24, 22), (72, 31, 18), (6, 34, 14)):
            t.ret(x, y, w, 3, "#FFFFFF"), t.ret(x + 3, y - 2, w - 8, 2, "#FFFFFF"), t.ret(x + 1, y + 3, w - 2, 1, "#CDE8EE")
    t.poli([(66, 56), (76, 46), (84, 43), (94, 48), (104, 45), (118, 53), (126, 56)], tm("#3E7E5A", -.45 if noite else 0)), t.poli([(80, 56), (90, 50), (100, 56)], tm("#2E6A4A", -.45 if noite else 0))
    fundo, raso = ("#14345A", "#1E5E7A") if noite else ("#1F7FAE", "#6FD6CC")
    for y in range(56, 92):
        t.ret(0, y, loja.L, 1, m(fundo, raso, max(0, (y - 62) / 30)))
    for x in range(0, loja.L, 3):                                                    # a espuma do recife e o brilho da água
        t.ret(x, 61 + (x * 7) % 3, 2, 1, "#DCE8F0" if noite else "#FFFFFF")
        t.ret((x * 11) % 126, 66 + (x * 5) % 24, 3, 1, tm(raso, .3))
    if noite:
        for y in range(57, 92, 2):
            t.ret(60 - (y * 3) % 4, y, 6 + (y * 5) % 5, 1, "#E8DFB0")
    for x in range(loja.L):
        t.ret(x, 92 - round(1.6 * math.sin(x / 9)), 1, 12, tm("#EFDDAE", -.5 if noite else (x % 5 - 2) * .015))


def beiral(t, y=13):
    """A beira do telhado, vista de dentro: a palha em camadas e a vara amarrada."""
    tm = loja.tom
    for j, c in enumerate(("#8A6238", "#A87C48", "#C09458")):
        for x in range(loja.L):
            a = j * 4
            t.ret(x, a, 1, 5 + ((x * 7 + j * 3) % 4), tm(c, ((x * 5 + j) % 5 - 2) * .07))
    t.ret(0, y - 2, loja.L, 4, "#6A4630"), t.ret(0, y - 2, loja.L, 1, "#A07448")
    for x in range(5, loja.L, 15):
        t.ret(x, y - 3, 4, 6, "#B8483A"), t.ret(x + 1, y - 3, 1, 6, "#E08A6A"), t.ret(x + 3, y - 3, 1, 6, "#7E2A22")


def poste(t, x, y0=15, y1=100, w=6):
    tm = loja.tom
    t.ret(x, y0, w, y1 - y0, "#9A6E46"), t.ret(x, y0, 1, y1 - y0, "#C89A68"), t.ret(x + w - 1, y0, 1, y1 - y0, "#5E3E28")
    for y in range(y0 + 9, y1, 13):
        t.ret(x + 1, y, w - 3, 1, tm("#9A6E46", -.18))
    for i in range(5):                                                               # a amarra de corda de coco
        t.ret(x - 1, y0 + i * 2, w + 2, 1, "#B8483A"), t.ret(x - 1, y0 + 1 + i * 2, w + 2, 1, "#7E2A22")


def esteira_enrolada(t, x, y, w):
    tm = loja.tom
    for j in range(7):
        t.ret(x, y + j, w, 1, tm("#D9BE86", (.12, .2, .06, 0, -.08, -.2, -.42)[j]))
    for i in range(x + 2, x + w, 4):
        t.ret(i, y + 1, 1, 5, tm("#D9BE86", -.2))
    for a in (x + 4, x + w - 6):
        t.ret(a, y - 1, 2, 9, "#8A5A34")


def siapo_pendurado(t, x, y, w, h):
    """O pano de casca: quadros com risco escuro, um desenho em cada um."""
    t.ret(x, y, w, h, CAFE)
    lado = (w - 3) // 2
    desenhos = (["a...", "aa..", "aaa.", "aaaa"], ["..aa", ".aa.", "aa..", "a..."], ["a.a.", ".a.a", "a.a.", ".a.a"], ["...a", "..aa", ".aaa", "aaaa"])
    for j in range((h - 1) // (lado + 1)):
        for i in range(2):
            a, b = x + 1 + i * (lado + 1), y + 1 + j * (lado + 1)
            t.ret(a, b, lado, lado, CREME)
            d = desenhos[(i + j * 2 + j // 2) % 4]
            e = lado // 4
            for v, l in enumerate(d):
                for u, ch in enumerate(l):
                    if ch == "a":
                        t.ret(a + (lado - 4 * e) // 2 + u * e, b + (lado - 4 * e) // 2 + v * e, e, e, BARRO if (i + j) % 2 else "#7A4326")
    t.ret(x, y - 2, w, 2, "#6A4630")


def cesto_de_folha(t, x, y, w, h, cor="#A8A050"):
    tm = loja.tom
    for i in range(w):
        k = abs(i - w / 2 + .5) / (w / 2)
        t.ret(x + i, y, 1, h - round(3 * k ** 4), tm(cor, .1 - .35 * k * k))
    for j in range(1, h - 1, 3):
        for i in range((j // 3 % 2) * 2, w, 4):
            t.ret(x + i, y + j, 2, 2, tm(cor, -.25))
    t.ret(x - 1, y - 1, w + 2, 2, tm(cor, .25)), t.ret(x - 1, y + 1, w + 2, 1, tm(cor, -.4))


def coco(t, x, y, cor="#7A4E30"):
    t.oval(x, y, x + 8, y + 8, cor, loja.tom(cor, -.5)), t.ret(x + 2, y + 1, 3, 1, loja.tom(cor, .35))
    for a, b, h in ((2, 3, 3), (4, 2, 5), (6, 4, 2)):                                # os fios da casca (três furos juntos viram uma cara)
        t.ret(x + a, y + b, 1, h, loja.tom(cor, -.28))


def chao_de_esteira(t):
    tm = loja.tom
    for x in range(0, loja.L, 11):                                                   # a beira da plataforma, de pedra preta
        c = tm("#4A4E58", ((x * 3) % 5 - 2) * .06)
        t.ret(x, 100, 10, 8, c), t.ret(x, 100, 10, 1, tm(c, .3)), t.ret(x + 10, 100, 1, 8, tm(c, -.5)), t.ret(x, 107, 10, 1, tm(c, -.4))
    t.ret(0, 108, loja.L, 20, "#CDB074")
    for y in range(108, 128, 4):
        for x in range(0, loja.L, 8):
            a = 4 if (y // 4) % 2 else 0
            t.ret(x + a, y, 4, 4, tm("#CDB074", .1)), t.ret(x + a, y + 3, 4, 1, tm("#CDB074", -.16)), t.ret(x + (4 - a), y, 1, 4, tm("#CDB074", -.16))


def parede():
    """A loja de dia: uma casa sem parede. No fundo, a lagoa inteira."""
    t = loja.Tela(fundo="#DDF3EE")
    lagoa(t), chao_de_esteira(t)
    for x in (32, 90):
        poste(t, x)
    for x, w in ((0, 31), (39, 50), (97, 31)):
        esteira_enrolada(t, x, 15, w)
    beiral(t)
    # à esquerda: o siapo e os cestos da roça
    siapo_pendurado(t, 3, 27, 25, 37)
    cesto_de_folha(t, 2, 92, 26, 22), t.oval(4, 83, 13, 95, "#7A5A4A", "#3E2A22"), t.oval(12, 81, 21, 94, "#8E6A5E", "#3E2A22"), t.oval(18, 85, 27, 95, "#7A5A4A", "#3E2A22")
    t.ret(2, 91, 26, 3, "#C4BC68")
    # à direita: a prateleira de coco e óleo, os panos e o tambor
    t.ret(98, 58, 30, 3, "#6A4630"), t.ret(98, 58, 30, 1, "#A07448"), t.sombra(98, 61, 30, 3, 60)
    for i, c in enumerate(("#E8B84A", "#EFC867", "#D8A23A")):
        loja.garrafa(t, 101 + i * 9, 42, 16, c, 6, BRANCO)
    t.ret(98, 82, 30, 3, "#6A4630"), t.ret(98, 82, 30, 1, "#A07448"), t.sombra(98, 85, 30, 3, 60)
    for i, c in enumerate((TURQUESA, CORAL, SOL)):                                    # as cangas dobradas
        t.caixa(100, 78 - i * 5, 25, 5, c), t.ret(104 + i * 5, 79 - i * 5, 3, 3, BRANCO)
    t.ret(100, 96, 27, 13, "#8E5A32"), t.ret(100, 96, 27, 2, "#B87C4A"), t.ret(100, 107, 27, 2, "#5E3A20"), t.ret(104, 99, 19, 4, "#2A1A12"), t.oval(97, 96, 103, 109, "#C99A5C", "#5E3A20"), t.oval(99, 99, 101, 106, "#A8763E")
    coco(t, 103, 110), coco(t, 113, 112, "#6FA23E")
    return t


def parede_de_noite():
    """De noite: as esteiras descidas, a luz acesa lá dentro e a lua na lagoa."""
    tm = loja.tom

    def fora(t):
        for y in range(0, 128, 6):
            for x in range(0, t.w, 12):
                a = 6 if (y // 6) % 2 else 0
                t.ret(x + a, y, 6, 6, tm("#B89A5E", .06)), t.ret(x + a, y + 5, 6, 1, tm("#B89A5E", -.22)), t.ret(x + 6 - a, y, 6, 6, tm("#B89A5E", -.1)), t.ret(x + 6 - a, y, 1, 6, tm("#B89A5E", -.3))
        for x in range(loja.L):
            for j, c in enumerate(("#6E4C2C", "#86633A")):
                t.ret(x, j * 5, 1, 6 + (x * 7 + j * 3) % 4, tm(c, ((x * 5 + j) % 5 - 2) * .07))
        for x in range(0, t.w, 15):
            t.ret(x, 114, 14, 14, tm("#3E424C", ((x * 7) % 5 - 2) * .05)), t.ret(x, 114, 14, 1, tm("#3E424C", .3)), t.ret(x + 14, 114, 1, 14, tm("#3E424C", -.5))

    def folha(t, x, y, w, h, lado):
        for j in range(0, h, 4):                                                     # a esteira de tiras, presa na vara
            for i in range(0, w, 4):
                t.ret(x + i, y + j, min(4, w - i), min(4, h - j), tm("#D9BE86", (.06, -.1)[(i // 4 + j // 4) % 2]))
            t.ret(x, y + j, w, 1, tm("#D9BE86", -.3))
        t.ret(x, y, w, 2, "#6A4630"), t.ret(x, y + h - 2, w, 2, "#6A4630")
        for a in (x + 2, x + w - 4):
            t.ret(a, y, 2, h, CORAL if a == x + 2 else TURQUESA)

    def dentro(t, x, y, w, h):
        t.ret(x, y, w, 4, "#6A4630")
        esteira_enrolada(t, x + 3, y + 3, w - 6)
        loja.lampiao(t, x + w // 2 - 5, y + 11)
        siapo_pendurado(t, x + 4, y + 13, 15, 22)
        coco(t, x + w - 13, y + h - 11)

    return loja.janela(CORAL, fora, "#6A4630", semente=13, folha=folha, dentro=dentro)
