"""O povo do Nilo antigo: linho branco, colar largo de contas e pé no chão ou na sandália de junco.

É gente de ofício: padeira, oleiro, escriba, barqueiro. Nada de pano listrado de faraó, coroa, cobra na testa, cetro, máscara nem amuleto.
"""
import math

import gerar_lojas as loja
from gente import FACES, LADOS, tom
from itens import Item
from roupeiro import chapeu_grande, cortar, faixa as cinta, na_mao, saiote, sandalias, tunica

LINHO, CRU, AZUL, TIJOLO, OCRE, VERDE = "#F4EEDC", "#E2D4B4", "#2E8AC0", "#B8442E", "#E0A238", "#3E9A84"


# ---------------------------------------------------------------- peças só daqui

def pregas(q):
    """O linho passado em pregas miúdas, de alto a baixo."""
    for lado in LADOS:
        w, h = q.medida(lado)
        for x in range(0, w, 2):
            for y in range(h):
                c = q.cor(lado, x, y)
                if c[3]:
                    q.ponto(lado, x, y, tom("#%02X%02X%02X" % tuple(c[:3]), -0.1))


def colar_largo(k, *cores):
    """O colar de muitas voltas de conta, que cobre os ombros: uma cor por volta, com uma conta clara de tanto em tanto."""
    n = len(cores)
    q = k.volta("colar", k.tronco[1] - n, n, 0.55)
    for lado in FACES:
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(h):
                if lado in LADOS:
                    fora = y == h - 1 and (x == 0 or x == w - 1) and lado in ("frente", "tras")
                    q.ponto(lado, x, y, None if fora else tom(cores[y], 0.25 if (x + y) % 3 == 0 else -0.08))
                else:
                    q.ponto(lado, x, y, tom(cores[0], -0.1) if lado == "cima" and (x in (0, w - 1) or y in (0, h - 1)) else None)


def vestido(k, cor=LINHO, barra=None, colar=None, preguear=False, ate=2, manga="sem", sash=None):
    """O vestido reto de alça larga, ou de manga fina na festa."""
    tunica(k, cor, barra, "v", ate, 1, manga, material="linho")
    for q in (k.c["corpo"], k.caixas["saia"], k.caixas["saia_barra"]) if preguear else ():
        pregas(q)
    if sash:
        cinta(k, sash, alto=2, pontas=2 if preguear else 1)
    if colar:
        colar_largo(k, *colar)


def saiote_de_linho(k, cor=LINHO, blusa=CRU, barra=None, sash=AZUL, ate=5, preguear=False):
    """Túnica curta sem manga e o saiote por cima, preso na cintura."""
    tunica(k, blusa, None, "v", ate + 1, 0, "curta", material="linho")
    for nome in ("saia", "saia_barra"):
        q = k.caixas[nome].pintar(cor, "linho")
        if preguear:
            pregas(q)
    if barra:
        k.caixas["saia_barra"].linha(-1, barra)
    cinta(k, sash, alto=2)


def jarro_na_cabeca(k, cor="#B8623A", risco=AZUL):
    """O jarro d'água equilibrado numa rodilha de pano."""
    k.caixa("hat", (-3, 32.2, -3), (6, 1, 6), "rodilha", 0.1).pintar(LINHO, "pano")
    k.caixa("hat", (-2, 33, -2), (4, 2, 4), "jarro_pe", 0.1).pintar(cor, "liso")
    k.caixa("hat", (-3, 35, -3), (6, 5, 6), "jarro", 0.1).pintar(cor, "liso").linha(1, risco).linha(2, tom(cor, 0.35))
    k.caixa("hat", (-1.5, 40, -1.5), (3, 2, 3), "jarro_gola", 0.1).pintar(tom(cor, 0.12), "liso").pintar("#2A1A14", "liso", "cima")


def cesto_de_ponta_cabeca(k, cor="#C89A4E", risco=TIJOLO, folga=2):
    """O cesto da colheita virado na cabeça: faz sombra, e as alças viram orelhas."""
    o = chapeu_grande(k, folga)
    for i, (l, y, h) in enumerate(((9 + 2 * folga, 28.6, 2), (7 + 2 * folga, 30.6, 2 + folga), (5 + 2 * folga, 32.6 + folga, 1))):
        q = k.caixa(o, (-l / 2, y, -l / 2), (l, h, l), "cesto%d" % i, 0.05).pintar(cor, "palha", k=0.05 * i)
        for lado in LADOS:                                                      # o trançado
            for x in range(q.medida(lado)[0]):
                for yy in range(h):
                    if (x // 2 + yy) % 2:
                        q.ponto(lado, x, yy, tom(cor, -0.24))
        if i == 1:
            q.linha(1, risco, passo=2)
        else:
            q.linha(0, tom(cor, 0.2))
        q.pintar(tom(cor, -0.4), "palha", "baixo")
    for s in (-1, 1):
        x = (9 + 2 * folga) / 2 * s
        k.caixa(o, (x - 0.5 + 0.5 * s, 29, -1.5), (1, 3, 3), "alca%d" % s, 0.05).pintar(tom(cor, -0.15), "palha")
        for lado in ("direita", "esquerda"):
            k.caixas["alca%d" % s].ponto(lado, 1, 1, None)


def chapeu_de_junco(k, cor="#D8B45A", fita=AZUL):
    """O mesmo trançado, agora feito para a cabeça dela: raso, de aba curta e com a fita da vila."""
    q = k.caixa("hat", (-5.5, 30, -5.5), (11, 1, 11), "junco_aba", 0.1).pintar(cor, "palha").linha(0, tom(cor, -0.2), passo=2)
    q.pintar(tom(cor, -0.35), "palha", "baixo")
    q = k.caixa("hat", (-4, 31, -4), (8, 2, 8), "junco_copa", 0.35).pintar(cor, "palha", k=0.06).linha(-1, fita).linha(0, tom(cor, -0.2), passo=2)


def papiro(k, lado=1):
    """O rolo de papiro na mão, amarrado com um fio."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 1, y - 1, z - 5), (2, 2, 9), "papiro").pintar("#E8D49A", "pano")
    for f in ("cima", "direita", "esquerda", "baixo"):
        w, h = q.medida(f)
        for a in range(w):
            for b in range(h):
                if (b if f in ("cima", "baixo") else a) == 4:
                    q.ponto(f, a, b, TIJOLO)


def pena_de_escrever(k):
    """A caninha de escrever atrás da orelha."""
    k.caixa("head", (4, 28, -4), (1, 1, 7), "caninha", -0.2).pintar("#C88A3A", "madeira").ponto("frente", 0, 0, "#1E1512")


def galeto_de_barro(k, lado=1):
    """O brinquedo da vila: um galeto de barro de quatro rodinhas, puxado por um cordão."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - 1, y - 2, z - 4), (2, 3, 4), "galeto_corpo").pintar("#C8703E", "liso").linha(1, LINHO)
    k.caixa(osso, (x - 1, y + 1, z - 5), (2, 2, 2), "galeto_cabeca").pintar("#C8703E", "liso").ponto("direita", 1, 0, "#1E1512").ponto("esquerda", 0, 0, "#1E1512")
    k.caixa(osso, (x - 0.5, y + 3, z - 4.8), (1, 1, 2), "galeto_crista").pintar("#D8382E", "liso")
    k.caixa(osso, (x - 0.5, y + 1, z - 5.8), (1, 1, 1), "galeto_bico").pintar("#F2C23A", "liso")
    k.caixa(osso, (x - 0.5, y, z - 0.6), (1, 3, 2), "galeto_rabo").pintar(AZUL, "liso")


def lotus_no_cabelo(k, cor="#6EB8E8"):
    """A fita clara na testa com uma flor da água do lado."""
    q = k.caixa("hat", (-4, 29, -4), (8, 1, 8), "fita", 0.62).pintar(LINHO, "pano")
    for lado in LADOS:
        w, _ = q.medida(lado)
        for x in range(0, w, 2):
            q.ponto(lado, x, 0, OCRE)
    k.caixa("hat", (3.6, 29, -3), (2, 3, 3), "flor", 0.1).pintar(cor, "pano").linha(0, "#F6F2FF").linha(-1, "#3E8A5A")


# ---------------------------------------------------------------- a gente

GENTE = [
    dict(idade="moca", pele="canela", olho="castanho", cabelo=("tranca", "preto", OCRE), roupa=[(vestido, LINHO, TIJOLO, (AZUL, LINHO, TIJOLO)), ("sandalias", "#B98A4A")], cabeca=(jarro_na_cabeca,)),
    dict(idade="adulto", pele="parda", olho="preto", cabelo=("raspado", "preto"), roupa=[(saiote_de_linho, CRU, LINHO, None, OCRE), ("avental", "#D8B47A", dict(ate=6)), ("sandalias", "#8E5E34")], leva=[("tigela", "#B8623A", "#7A3E26")]),
    dict(idade="adulta", pele="negra", olho="castanho", cabelo=("trancas", "preto", AZUL), roupa=[(vestido, CRU, AZUL, None, False, 2, "curta", OCRE), ("brincos",), ("sandalias", "#B98A4A")], leva=[("bebe", LINHO)]),
    dict(idade="moco", pele="retinta", olho="preto", cabelo=("curto", "preto"), roupa=[(saiote_de_linho, LINHO, LINHO, AZUL, AZUL), ("pulseiras", OCRE), ("sandalias", "#8E5E34")],
        leva=[("cesto_nas_costas", "#C89A4E", ("#E8C24A", "#D8A83A", "#F2D46A"))]),
    dict(idade="velha", pele="morena", olho="castanho", cabelo=("liso", "branco"), roupa=[(vestido, CRU, None, (OCRE, TIJOLO)), ("xale", "#C8B48A", LINHO), ("sandalias", "#8E5E34")], leva=[("cesto_na_mao", "#C89A4E", ("#7A3E5E", "#8E4A6A"))]),
    dict(idade="velho", pele="canela", olho="castanho", cabelo=("raspado", "cinza"), roupa=[(vestido, LINHO, None, None, True, 2, "larga", TIJOLO), (pena_de_escrever,), ("sandalias", "#B98A4A")], leva=[(papiro,)]),
    dict(idade="adulta", pele="parda", olho="preto", cabelo=("comprido", "preto", 17), roupa=[(vestido, LINHO, OCRE, (OCRE, AZUL, TIJOLO, VERDE), True, 1, "larga", AZUL), ("brincos",), ("pulseiras", AZUL), ("sandalias", OCRE)], cabeca=None,
        leva=[(lotus_no_cabelo,)]),
    dict(idade="adulto", largo=1, pele="negra", olho="castanho", cabelo=("curto", "preto"), roupa=[(saiote_de_linho, LINHO, CRU, TIJOLO, TIJOLO), ("sandalias", "#8E5E34")], cabeca=("faixa_na_testa", LINHO),
        leva=[("ferramenta", dict(ferro="#C8783E"))]),
    dict(idade="crianca", pele="retinta", olho="preto", cabelo=("coques", "preto", OCRE), roupa=[(vestido, LINHO, AZUL, (AZUL, OCRE), False, 2, "sem", TIJOLO), ("sandalias", "#B98A4A")], leva=[(galeto_de_barro,)]),
    dict(idade="crianca", pele="morena", olho="castanho", cabelo=("cacheado", "castanho"), roupa=[(saiote_de_linho, LINHO, LINHO, VERDE, VERDE, 3), ("pulseiras", OCRE), ("sandalias", "#8E5E34")]),
]

APRENDIZ = [
    dict(idade="moca", pele="ebano", olho="castanho", cabelo=("trancas", "preto", "#E0A238"), roupa=[(vestido, "#D8C8A4", "#A88A5E"), ("sandalias",)], grande=(cesto_de_ponta_cabeca,),
        festa=[(vestido, "#F4EEDC", VERDE, (OCRE, VERDE, TIJOLO), True, 2, "sem", OCRE), ("sandalias",), ("pulseiras",)], cabeca=(chapeu_de_junco,), pena=("#3E9AD8", "#F2C84A", 1, 31, 5)),
    dict(idade="moco", pele="cobre", olho="preto", cabelo=("curto", "preto"), roupa=[(saiote_de_linho, "#C8B48A", "#D8C8A4", None, "#8E6A42", 4), ("sandalias",)], grande=(cesto_de_ponta_cabeca, "#B98A4E", AZUL),
        festa=[(saiote_de_linho, LINHO, "#3E9A84", OCRE, TIJOLO, 4, True), (colar_largo, OCRE, AZUL, LINHO), ("sandalias",), ("pulseiras",)], cabeca=(chapeu_de_junco, "#E0C27A", TIJOLO), pena=("#E8622E", "#F2C84A", -1, 31, 5)),
]


# ---------------------------------------------------------------- o prato

def prato():
    """Bolo de junça: um cone de massa doce, dourado de mel, com tâmaras em volta."""
    i, massa, mel = Item("bolo_de_junca"), "#B87838", "#F2B02E"
    i.bola(16, 26, 14.2, 4.4, "#C8683A", "barro"), i.bola(16, 25.2, 11.8, 3, "#8E4426", "barro", borda=False, chato=.5)
    i.placa([(16, 3.4), (19.6, 8), (26.4, 23.4), (21, 26.4), (11, 26.4), (5.6, 23.4), (12.4, 8)], massa, "migalha", chanfro=3.2)
    for a, b, c in ((12.8, 7.4, 16.6), (19.4, 7.4, 20.6), (16.2, 5.4, 13.4), (23, 17.6, 22.6)):   # o mel que escorre
        i.cano([(a, b), (a + (a - 16) * .12, (b + c) / 2), (a + (a - 16) * .2, c)], lambda s: 1.15 - .35 * s, mel, "liso", borda="#A8641E")
    i.cano([(14.6, 4.6), (17.4, 4.6)], 1.7, mel, "liso", borda="#A8641E")
    for x, y, g in ((5.6, 26.4, .5), (26.6, 26.2, -.5), (10.6, 28.4, .15), (21.6, 28.4, -.15)):
        i.bola(x, y, 2.9, 1.8, "#6E3420", "liso", giro=g)
    return i


# ---------------------------------------------------------------- a parede da loja (128 por 128; o meio fica livre para quem vende)

CAL, BARRO = "#F0E4C8", "#A8714A"


def flor_da_agua(t, x, y, cor=AZUL):
    """A flor de lótus aberta, a estampa que se repete no friso."""
    t.desenho(x, y, ["..a..", "a.a.a", "aabaa", ".aba.", "..v.."], {"a": cor, "b": LINHO, "v": VERDE})


def parede():
    """De dia: a parede caiada com o friso de flor da água, as vigas do teto e a esteira na janela; dos lados, jarro, pão, linho e tear."""
    L, tm = loja.L, loja.tom
    t = loja.Tela(fundo=CAL)
    loja.reboco(t, CAL, semente=4)
    for x in range(4, L, 15):                                                   # as pontas das vigas e a esteira do forro
        t.ret(x, 0, 8, 8, "#9A6A3E"), t.ret(x, 0, 8, 2, tm("#9A6A3E", .25)), t.ret(x + 7, 0, 1, 8, tm("#9A6A3E", -.35))
    t.ret(0, 8, L, 2, tm(CAL, -.28))
    t.ret(0, 12, L, 2, TIJOLO), t.ret(0, 14, L, 10, "#EAD6A8"), t.ret(0, 24, L, 2, AZUL), t.ret(0, 26, L, 1, OCRE)
    for i, x in enumerate(range(2, L, 9)):
        if i % 2:
            t.desenho(x + 1, 16, ["v...v", "vv.vv", ".vvv.", "..v..", "..v.."], {"v": VERDE})
        else:
            flor_da_agua(t, x + 1, 16)
    loja.tijolo(t, BARRO, tm(BARRO, -.25), 90, 106, 12, 5)                      # o pé da parede, sem cal
    t.ret(0, 88, L, 2, TIJOLO)
    loja.chao(t, "#B98A58", 106)
    # à esquerda: a prateleira de pão e mel, e os jarros
    loja.tabuinha(t, 2, 52, 30), loja.tabuinha(t, 2, 74, 30)
    for x in (4, 13, 22):
        t.oval(x, 45, x + 8, 51, "#D89A4A"), t.ret(x + 2, 47, 1, 1, "#8E5A2A"), t.ret(x + 5, 48, 1, 1, "#8E5A2A")
    for x, cor in ((4, "#B8623A"), (14, "#D8A85A"), (23, "#B8623A")):
        loja.vaso(t, x, 62, 8, 12, cor, AZUL)
    loja.vaso(t, 1, 92, 16, 24, "#B8623A", LINHO), loja.vaso(t, 18, 98, 13, 18, "#C87A4A", AZUL)
    # à direita: o linho dobrado, a esteira pendurada, os rolos de papiro e o cesto
    t.sombra(98, 36, 26, 30, 50), t.ret(97, 34, 27, 2, "#7A4A2A")
    for y in range(36, 62):
        for x in range(98, 123):
            t.ponto(x, y, tm("#D8B25A", (.16 if (x // 2 + y // 2) % 2 else -.1)))
    t.ret(98, 44, 25, 2, TIJOLO), t.ret(98, 52, 25, 2, AZUL)
    for x in range(98, 123, 3):
        t.ret(x, 62, 1, 2, "#D8B25A")
    loja.tabuinha(t, 97, 80, 28)
    for i, (y, cor) in enumerate(((68, LINHO), (72, CRU), (76, LINHO))):
        t.caixa(98, y, 14, 4, cor), t.ret(99, y + 2, 12, 1, tm(cor, -.12))
    for x, y in ((114, 74), (119, 74), (116, 69)):
        t.oval(x, y, x + 5, y + 5, "#E8D49A"), t.ret(x + 2, y + 2, 1, 1, "#8E6A3A")
    t.caixa(97, 98, 28, 18, "#C89A4E")
    for y in range(100, 115, 3):
        for x in range(98, 124, 4):
            t.ret(x + (y % 2) * 2, y, 2, 1, tm("#C89A4E", -.25))
    for x, y in ((100, 95), (106, 93), (112, 95), (117, 94)):
        t.oval(x, y, x + 6, y + 5, "#7A3E5E"), t.ret(x + 2, y, 2, 1, "#5E8A3A")
    t.ret(32, 121, 64, 7, "#D8B25A")
    for x in range(32, 96, 4):
        t.ret(x + 1, 122, 2, 2, TIJOLO), t.ret(x + 3, 125, 2, 2, AZUL)
    return t


def parede_de_noite():
    """De noite: a parede caiada vista da rua, a janela alta com a esteira enrolada e uma lamparina acesa."""
    tm = loja.tom

    def fora(t):
        loja.reboco(t, CAL, semente=8)
        t.ret(0, 10, t.w, 8, "#EAD6A8"), t.ret(0, 8, t.w, 2, TIJOLO), t.ret(0, 18, t.w, 2, AZUL)
        for x in range(3, t.w, 10):
            flor_da_agua(t, x, 11)
        t.ret(0, 0, t.w, 5, BARRO), t.ret(0, 5, t.w, 1, tm(BARRO, -.4))
        loja.tijolo(t, BARRO, tm(BARRO, -.25), 108, 128, 12, 5)
        t.ret(0, 120, t.w, 8, "#D8BC82")

    def folha(t, x, y, w, h, lado):
        t.caixa(x, y, w, h, TIJOLO), t.ret(x + 2, y + 3, w - 4, h - 6, tm(TIJOLO, .12))
        for yy in range(6, h - 8, 12):
            t.ret(x + 3, y + yy, w - 6, 5, OCRE), t.ret(x + 4, y + yy + 1, w - 8, 3, AZUL)

    def dentro(t, x, y, w, h):
        t.ret(x, y, w, 7, "#D8B25A")
        for i in range(0, w, 3):
            t.ret(x + i, y, 1, 7, "#A8803A")
        t.ret(x, y + 7, w, 1, "#7A4A2A"), loja.tabuinha(t, x + 2, y + 34, w - 4)
        for i, cor in ((5, "#B8623A"), (18, "#D8A85A"), (w - 16, "#B8623A")):
            loja.vaso(t, x + i, y + 22, 10, 12, cor, AZUL)
        t.oval(x + 30, y + 29, x + 40, y + 34, "#C87A4A"), t.ret(x + 35, y + 23, 2, 6, "#FFE27A"), t.ret(x + 35, y + 25, 1, 3, "#FFFFFF")

    return loja.janela(TIJOLO, fora, "#8E5A34", semente=4, folha=folha, dentro=dentro)
