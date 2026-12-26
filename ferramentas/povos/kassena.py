"""Os Kassena, hoje, na savana entre Burkina Faso e Gana: algodão tecido em tiras, chapéu de palha e a mão suja de tinta.

É gente de ofício: quem pinta as casas, quem as levanta, a oleira, o tecelão, o flautista. O pano listrado e a bata rodada são de toda a região,
de homem e de mulher. Nada de máscara, marca no rosto, osso, lança, saia de palha nem amuleto na bata.
"""
import math

import gerar_barro as barro
import gerar_lojas as loja
from gente import FACES, LADOS, tom
from itens import Item
from roupeiro import calca, camisa, canga, chapeu_grande, colares, cortar, na_mao, saiote

BRANCO, INDIGO, PRETO, TERRA, OCRE, CABACA, PALHA = "#EFE6D0", "#2C3E78", "#241C22", "#A8452C", "#E0A030", "#C8843A", "#DDB45C"
TIRAS = dict(b=BRANCO, i=INDIGO, p=PRETO, t=TERRA, o=OCRE, c="#5E7CB8", v="#4E7A4A")


# ---------------------------------------------------------------- peças só daqui

def tiras(desenho):
    """O pano da terra: fitas estreitas do tear, costuradas lado a lado, sempre em pé. desenho: uma letra de TIRAS por coluna."""
    def estampa(q):
        n = 0
        for lado in LADOS:
            w, h = q.medida(lado)
            for x in range(w):
                cor = TIRAS[desenho[(x + n) % len(desenho)]]
                for y in range(h):
                    if q.cor(lado, x, y)[3]:
                        q.ponto(lado, x, y, tom(cor, q.r.choice((-.07, 0, 0, .07))))
            n += w
    return estampa


def bata(k, desenho, ate=7, manga="larga", calca_="#E2D6BC", barra=None):
    """O fugu, a bata de festa: tiras costuradas, larga na manga e tão rodada que abre quando a pessoa gira."""
    calca(k, calca_, 1, larga=True)
    pano, cor = tiras(desenho), TIRAS[desenho[0]]
    camisa(k, cor, manga, tom(cor, -.3), None, "linho")
    for q in (k.c["corpo"], *(k.caixas[n] for n in ("larga-1", "larga1", "dobra-1", "dobra1") if n in k.caixas)):
        pano(q)
    for x in ("bd", "be") if manga == "larga" else ():
        k.c[x].pintar(cor, "linho", y1=k.braco[1] // 2)
        for lado in LADOS:
            for xx in range(k.c[x].medida(lado)[0]):
                for y in range(k.braco[1] // 2 + 1):
                    k.c[x].ponto(lado, xx, y, tom(TIRAS[desenho[xx % len(desenho)]], -.03))
    m = k.tronco[0] // 2                                                        # a gola aberta, com o bordado
    k.c["corpo"].desenho("frente", m - 2, 0, ["gppg", "gppg", ".gg.", ".gg."], {"p": k.pele, "g": tom(BRANCO, .1)})
    saiote(k, cor, ate if not k.menor else ate - 2, barra or tom(cor, -.25), 4 if not k.menor else 3, pano, "linho")


def pano_enrolado(k, blusa, desenho, ate=2, manga="curta", gola=None):
    """A blusa lisa e o pano de tiras enrolado na cintura."""
    camisa(k, blusa, manga, gola, None, "linho")
    canga(k, TIRAS[desenho[0]], tiras(desenho), ate)


def conjunto(k, desenho, ate=2):
    """De festa, a blusa e o pano são do mesmo tear."""
    pano_enrolado(k, TIRAS[desenho[0]], desenho, ate)
    for n in ("dobra-1", "dobra1"):
        tiras(desenho)(k.caixas[n])
    tiras(desenho)(k.c["corpo"])
    m = k.tronco[0] // 2
    k.c["corpo"].desenho("frente", m - 2, 0, ["gppg", ".gg."], {"p": k.pele, "g": tom(BRANCO, .1)})


def mao_de_tinta(k, cor=TERRA, lados=("bd", "be")):
    """Quem pinta com a mão volta com ela pintada."""
    for x in lados:
        q, h = k.c[x], k.braco[1]
        q.pintar(cor, "liso", "baixo")
        for lado in LADOS:
            for xx in range(q.medida(lado)[0]):
                for y in (h - 3, h - 2, h - 1):
                    if y == h - 1 or q.r.random() < (.75 if y == h - 2 else .3):
                        q.ponto(lado, xx, y, tom(cor, q.r.choice((-.1, 0, .1))))


def _riscos_de_cuia(q, y, cor="#5A3216"):
    """O desenho queimado na casca: dentes em volta, entre dois fios."""
    n = 0
    for lado in LADOS:
        w, h = q.medida(lado)
        for x in range(w):
            q.ponto(lado, x, y, cor)
            if y + 1 < h and (x + n) % 3 != 2:
                q.ponto(lado, x, y + 1, cor)
            if y + 2 < h and (x + n) % 3 == 0:
                q.ponto(lado, x, y + 2, cor)
        n += w


def bacia_na_cabeca(k, dentro="#8A6A3E"):
    """Meia cabaça das grandes, equilibrada na rodilha e cheia de noz de karité."""
    k.caixa("hat", (-3, 32.2, -3), (6, 1, 6), "rodilha", .1).pintar(OCRE, "pano")
    k.caixa("hat", (-3, 33, -3), (6, 1, 6), "cuia_pe", .1).pintar(tom(CABACA, -.12), "liso")
    q = k.caixa("hat", (-5, 34, -5), (10, 3, 10), "cuia", .1).pintar(CABACA, "liso").pintar(tom(CABACA, -.3), "liso", "cima")
    _riscos_de_cuia(q, 0)
    q = k.caixa("hat", (-4, 36.2, -4), (8, 2, 8), "nozes").pintar(dentro, "pena")
    for lado in (*LADOS, "cima"):
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(h):
                if (x * 5 + y * 3) % 4 == 0:
                    q.ponto(lado, x, y, tom(dentro, .28 if x % 2 else -.24))


def cuia_de_ponta_cabeca(k, folga=2, cor=CABACA):
    """A cuia de peneirar farinha virada na cabeça: serve de chapéu até alguém dar falta dela."""
    o = chapeu_grande(k, folga)
    for i, (l, y, h) in enumerate(((8.6 + 1.7 * folga, 28.2, 3), (6.6 + 1.7 * folga, 31.2, 2), (3.6 + 1.7 * folga, 33.2, 1))):
        l = round(l)
        q = k.caixa(o, (-l / 2, y + .4 * folga, -l / 2), (l, h, l), "emprestada%d" % i, .05).pintar(tom(cor, .05 * i), "liso")
        q.pintar(tom(cor, -.4), "liso", "baixo")
        if i == 0:
            _riscos_de_cuia(q, 0), q.linha(-1, tom(cor, .25))
        elif i == 1:
            q.linha(0, "#5A3216", passo=2)
    k.caixa(o, (-1, 34.2 + .4 * folga, -1), (2, 1, 2), "cabinho").pintar("#5A3216", "madeira")


def chapeu_trancado(k, cor=PALHA, risco=TERRA, aba=13):
    """O chapéu de palha da savana, de aba larga, com as voltas tingidas."""
    q = k.caixa("hat", (-aba / 2, 30, -aba / 2), (aba, 1, aba), "aba", .05).pintar(cor, "palha").linha(0, tom(cor, -.2), passo=2)
    q.pintar(tom(cor, -.35), "palha", "baixo")
    for lado in ("cima", "baixo"):
        for x in range(aba):
            for y in range(aba):
                d = max(abs(x - aba // 2), abs(y - aba // 2))
                if abs(x - aba // 2) + abs(y - aba // 2) > aba + (-1 if aba > 11 else 0):
                    q.ponto(lado, x, y, None)
                elif lado == "cima" and d == aba // 2 - 1:
                    q.ponto(lado, x, y, tom(risco, .1 if (x + y) % 2 else -.12))
    for lado in LADOS:
        q.ponto(lado, 0, 0, None), q.ponto(lado, -1, 0, None)
    q = k.caixa("hat", (-4, 31, -4), (8, 3, 8), "copa", .15).pintar(cor, "palha").linha(-1, risco).linha(0, tom(cor, -.16), passo=2)
    k.caixa("hat", (-2.5, 34, -2.5), (5, 1, 5), "copa_alta", .1).pintar(tom(cor, .08), "palha").linha(0, risco, passo=2)


def gorro_mole(k, desenho="ibipi"):
    """O gorro da bata, do mesmo pano, com a ponta caída para um lado."""
    q = k.caixa("hat", (-4, 29, -4), (8, 4, 8), "gorro", .5).pintar(TIRAS[desenho[0]], "linho")
    tiras(desenho)(q), cortar(q, "baixo", 0, 0, 7, 7), q.linha(-1, tom(BRANCO, -.05))
    o = k.osso("ponta_do_gorro", "hat", (2, 33, 0), (0, 0, -38))
    tiras(desenho)(k.caixa(o, (-1, 32.6, -2.5), (4, 4, 5), "ponta_do_gorro").pintar(TIRAS[desenho[0]], "linho"))
    k.balanca(o, "z", 2, .06, passo=8, vento=5)


def pote_de_tinta(k, cor=TERRA, lado=1):
    """O potinho de tinta, com a cor à mostra na boca."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 2, y - 2, z - 3.8), (4, 3, 4), "pote").pintar("#8E5A3A", "liso").linha(0, "#6E4028").pintar(cor, "liso", "cima", 1, 1, 2, 2)
    q.ponto("frente", 1, 1, cor), q.ponto("frente", 1, 2, cor), q.ponto("frente", 3, 1, cor)


def flauta(k, lado=-1):
    """A flauta de madeira, das que se tocam de três em três."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - .5, y - 5, z - 1), (1, 10, 1), "flauta", .05).pintar("#7A4424", "madeira").linha(0, OCRE).linha(-1, OCRE)
    for yy in (3, 5, 7):
        q.ponto("frente", 0, yy, "#1E120C")


def tambor_de_cabaca(k):
    """Meia cabaça com couro na boca, pendurada no peito por uma tira."""
    w, _, d = k.tronco
    o = k.osso("tambor", "body", (0, k.quadril + 6, -d / 2))
    q = k.caixa(o, (-4, k.quadril - 1, -d / 2 - 6.4), (8, 5, 6), "tambor", .05).pintar(CABACA, "liso").pintar("#EBDDBE", "liso", "cima")
    _riscos_de_cuia(q, 1), q.linha(0, "#8E6A42", passo=2)
    k.caixa(o, (-2.5, k.quadril - 2.4, -d / 2 - 5.2), (5, 2, 4), "tambor_fundo").pintar(tom(CABACA, -.14), "liso")
    for x in (-w / 2 + 1, w / 2 - 2):
        k.caixa("body", (x, k.quadril + 3, -d / 2), (1, k.tronco[1] - 3, d), "tira_do_tambor%g" % x, .45).pintar("#6A4028", "couro")
    k.balanca(o, "x", 1, .06, passo=5)


def tabuleiro(k, lado=1):
    """O oware: duas fileiras de covas e um punhado de sementes."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 1.5, y - 1, z - 6.4), (3, 1, 8), "tabuleiro", .05).pintar("#9A6236", "madeira")
    w, h = q.medida("cima")
    for a in range(w):
        for b in range(h):
            if a != 1 and b % 2:
                q.ponto("cima", a, b, "#4A2A16" if (a + b) % 3 else "#D8CDB0")


def aro_de_correr(k, lado=-1):
    """O aro que se toca com uma varinha: correr atrás dele é a brincadeira."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - .5, y - 6, z - 8), (1, 8, 8), "aro", -.1)
    for face in FACES:
        w, h = q.medida(face)
        for a in range(w):
            for b in range(h):
                r = math.hypot(a - 3.5, b - 3.5)
                dentro = 2.7 < r < 4.4 if w == h == 8 else 2 <= (b if h == 8 else a) <= 5
                q.ponto(face, a, b, tom("#3E3A40", .2 if (a + b) % 3 == 0 else 0) if dentro else None)
    k.caixa(osso, (x - .5, y - 1, z - 3), (1, 1, 5), "varinha", -.25).pintar("#A87A46", "madeira")


def carrinho_de_lata(k, cor="#D8482E", lado=1):
    """O carrinho que a criança mesma faz: lata de óleo cortada, quatro tampinhas e um barbante."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 1.5, y - 1.2, z - 5.6), (3, 2, 6), "carrinho", .05).pintar(cor, "metal").linha(-1, "#E8E4DC")
    q = k.caixa(osso, (x - 1.5, y + .8, z - 3), (3, 2, 3), "cabine", -.1).pintar("#E8E4DC", "metal")
    for l in ("frente", "direita", "esquerda"):
        q.pintar("#8EC8E0", "liso", l, 0, 0, q.medida(l)[0] - 1, 0)
    for zz in (-4.8, -1.4):
        for xx in (-2.2, 1.2):
            k.caixa(osso, (x + xx, y - 2.2, z + zz), (1, 2, 2), "roda%g%g" % (xx, zz), .05).pintar("#2A2628", "couro").ponto("direita", 0, 0, "#8A8690").ponto("esquerda", 1, 1, "#8A8690")


def rolo_do_tear(k, desenho="ibbipbb", lado=1):
    """O rolo que saiu do tear: uma tira só, comprida como uma rua, com a ponta solta."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 2, y - 2, z - 5), (4, 4, 9), "rolo", .05).pintar(BRANCO, "linho")
    for face in ("cima", "baixo", "direita", "esquerda"):
        w, h = q.medida(face)
        for a in range(w):
            for b in range(h):
                q.ponto(face, a, b, tom(TIRAS[desenho[(b if face in ("cima", "baixo") else a) % len(desenho)]], q.r.choice((-.08, 0, .06))))
    for face in ("frente", "tras"):                                             # o caracol da ponta
        q.desenho(face, 0, 0, ["iiii", "ibbi", "ibpi", "iiii"], TIRAS)
    p = k.osso("ponta_do_rolo", osso, (x + 2 * lado, y - 1, z))
    tiras("ibpbi")(k.caixa(p, (x + 1.4 * lado - .5, y - 8, z - 2.5), (1, 7, 5), "ponta_do_rolo", -.1).pintar(BRANCO, "linho"))
    k.balanca(p, "z", 2, .05, passo=6, vento=4)


# ---------------------------------------------------------------- a gente

GENTE = [
    # a mestra da pintura
    dict(idade="adulta", pele="retinta", olho="castanho", cabelo=("curto", "preto"), roupa=[(pano_enrolado, "#D8622E", "ibpbi", 2), (mao_de_tinta, TERRA), ("brincos",), ("sandalias", "#5A3A26")],
        cabeca=("lenco", OCRE, tiras("otoob"), dict(no="alto")), leva=[("ferramenta", "#A87A46", "#F0E8D8", "pincel"), (pote_de_tinta, TERRA)]),
    # quem levanta a parede
    dict(idade="adulto", largo=1, pele="negra", olho="preto", cabelo=("curto", "preto"), roupa=[("camisa", "#EDE4CE", "sem"), ("calca", "#7A5A3E", 5, dict(larga=True)), (mao_de_tinta, "#8E6B50"), ("sandalias", "#4A3020")],
        cabeca=("chapeu_de_aba", PALHA, TERRA, 13, 3, "palha"), leva=[("balde", "#8E6A42", "#7A5638", 1, "#5A4636")]),
    # vai para o karité
    dict(idade="moca", pele="canela", olho="castanho", cabelo=("trancas", "preto", OCRE), roupa=[(pano_enrolado, "#3E8A5A", "tobot", 2), ("brincos",), ("sandalias", "#6A4028")], cabeca=(bacia_na_cabeca,)),
    # o do tambor
    dict(idade="moco", pele="ebano", olho="preto", cabelo=("topete", "preto"), roupa=[("camisa", "#E8B23A", "sem"), ("calca", INDIGO, 5, dict(larga=True)), ("pulseiras", TERRA), ("sandalias", "#4A3020")], leva=[(tambor_de_cabaca,)]),
    # a avó da casa em oito
    dict(idade="velha", pele="negra", olho="castanho", cabelo=("curto", "branco"), roupa=[(pano_enrolado, "#F0E8D6", "ibii", 1, "dobrada"), ("xale", TERRA, OCRE), ("sandalias", "#4A3020")],
        cabeca=("lenco", INDIGO, None, dict(no="nuca")), leva=[("cajado", "#7A4A2A", 21)]),
    # o avô, de bata comprida lisa
    dict(idade="velho", pele="retinta", olho="castanho", cabelo=("curto", "branco"), barba=("cavanhaque", "branco", 2), roupa=[("tunica", "#C8D0DC", INDIGO, "v", 2, 1, "larga"), ("sandalias", "#6A4028")],
        cabeca=(gorro_mole, "ibici"), leva=[("cajado", "#6A4028", 22)]),
    # mãe e bebê, de festa
    dict(idade="adulta", pele="parda", olho="castanho", cabelo=("curto", "preto"), roupa=[(conjunto, "tbptob", 1), ("brincos",), ("pulseiras", OCRE), ("sandalias", "#6A4028")],
        cabeca=("lenco", TERRA, tiras("tbpto"), dict(no="alto")), leva=[("bebe", INDIGO)]),
    # o flautista
    dict(idade="adulto", pele="ambar", olho="castanho", cabelo=("curto", "preto"), barba=("bigode", "preto"), roupa=[(bata, "ibbipbb", 7), ("sandalias", "#4A3020")], cabeca=(gorro_mole, "ibbip"), leva=[(flauta,)]),
    dict(idade="crianca", pele="negra", olho="castanho", cabelo=("coques", "preto", OCRE), roupa=[(pano_enrolado, "#F2C84A", "cbib", 4), ("sandalias", "#6A4028")], leva=[(tabuleiro,)]),
    dict(idade="crianca", pele="canela", olho="preto", cabelo=("raspado", "preto"), roupa=[("camisa", "#D8482E", "curta"), ("calca", "#5E7CB8", 4), ("sandalias", "#4A3020")], leva=[(aro_de_correr,)]),
    # o tecelão
    dict(idade="adulto", pele="canela", olho="castanho", cabelo=("raspado", "preto"), barba=("barba", "preto"), roupa=[("camisa", "#8EA0C8", "sem"), ("calca", "#E2D6BC", 4, dict(larga=True)), ("faixa", INDIGO, 2, 1), ("sandalias", "#6A4028")],
        leva=[(rolo_do_tear,)]),
    dict(idade="crianca", pele="parda", olho="castanho", cabelo=("trancas", "preto", TERRA), roupa=[("tunica", "#E07A3A", OCRE, "v", 3, 1, "curta", dict(estampa=tiras("toobt"))), ("sandalias", "#4A3020")], leva=[(carrinho_de_lata,)]),
]

APRENDIZ = [
    dict(idade="moca", pele="ebano", olho="castanho", cabelo=("trancas", "preto", "#E0A030"), roupa=[(pano_enrolado, "#E2D6BC", "vbvv", 3), ("sandalias",)], grande=(cuia_de_ponta_cabeca,),
        festa=[(conjunto, "tbptob", 3), (colares, OCRE, BRANCO), ("brincos",), ("sandalias",), ("pulseiras",)], cabeca=(chapeu_trancado,), pena=("#F2C23A", "#D8382E", 1, 31.4, 4.6)),
    dict(idade="moco", pele="parda", olho="preto", cabelo=("curto", "preto"), roupa=[("camisa", "#C8B48A", "sem"), ("calca", "#6E5A46", 5, dict(larga=True)), ("sandalias",)], grande=(cuia_de_ponta_cabeca,),
        festa=[(bata, "ibcibpb", 7), ("sandalias",), ("pulseiras", OCRE)], cabeca=(chapeu_trancado, "#E4C478", INDIGO), pena=("#6EB4E8", "#F4EEDC", -1, 31.4, 4.6)),
]


# ---------------------------------------------------------------- o prato

def prato():
    """Tô com quiabo: o bolo branco e liso de milhete dentro da cuia, com o molho verde escorrendo."""
    i, cuia, massa, molho = Item("to_com_quiabo"), CABACA, "#F0E4CC", "#5E9A3A"
    i.bola(16, 23, 14.4, 7.6, cuia, "liso"), i.bola(16, 19.4, 13, 4.6, "#7A4420", "liso", borda=False, chato=.6)
    i.bola(16, 18.6, 11.8, 4.2, molho, "migalha", borda=False, chato=.5)
    i.bola(15.4, 13.2, 9, 8.2, massa, "liso")
    for a in (((9.4, 9.6), (13.6, 6.8), (18.4, 7.6)), ((18.4, 7.6), (21.4, 10.8), (22, 15.6)), ((13, 7.4), (11.6, 11.6), (12.2, 15.2))):   # o molho por cima
        i.cano(list(a), lambda s: 1.9 - .5 * s, molho, "liso", borda="#33601E")
    for x, y in ((9.2, 19.6), (14.8, 21), (21.4, 19.8), (25, 17.4)):                # o quiabo em rodela
        i.bola(x, y, 1.9, 1.5, "#8EC44E", "liso"), i.ponto(round(x), round(y), "#E8F0B0")
    for x in range(5, 28, 3):                                                       # o desenho queimado na cuia
        y = 26 - round(abs(x - 16) * .22)
        i.ponto(x, y, "#5A3216"), i.ponto(x + 1, y, "#5A3216"), i.ponto(x, y + 1, "#5A3216")
    return i


# ---------------------------------------------------------------- a parede da loja (128 por 128; o meio fica livre para quem vende)

LISO = "#9A7454"


def fila(t, desenho, y, x0=0, x1=128, k=1.0):
    """Uma fileira da parede pintada, com os mesmos desenhos do bloco."""
    im = barro.imagem(desenho).convert("RGBA")
    if k != 1:
        im = im.point(lambda v: min(255, round(v * k)))
        im.putalpha(255)
    for x in range(x0, x1, 16):
        t.im.paste(im.crop((0, 0, min(16, x1 - x), 16)), (x, y))


def pano_de_tiras(t, x, y, w, h, desenho):
    tm = loja.tom
    for i in range(w):
        t.ret(x + i, y, 1, h, tm(TIRAS[desenho[i // 2 % len(desenho)]], .05 if i % 2 else -.05))
    t.ret(x, y + h - 1, w, 1, tm(TIRAS[desenho[0]], -.4))


def parede():
    """De dia: a parede de dentro, pintada como a de fora, com as cuias penduradas, os potes, o pano do tear e os chapéus de palha."""
    L, tm = loja.L, loja.tom
    t = loja.Tela(fundo=LISO)
    loja.reboco(t, LISO, semente=6)
    for x in range(2, L, 14):                                                   # as pontas dos paus do teto
        t.oval(x, 0, x + 7, 6, "#6E4A2E", "#3E281A"), t.ret(x + 2, 2, 3, 1, "#9A6E48")
    fila(t, "riscos", 10), fila(t, "rede", 26), fila(t, "preto_ponta", 74), fila(t, "vermelho", 90)
    loja.chao(t, "#A07A56", 106)
    for y in range(107, 128, 3):                                                # chão de barro não tem tábua
        t.ret(0, y, L, 3, tm("#A07A56", ((y * 7) % 5 - 2) * .02))
    t.sombra(0, 106, L, 5, lambda x, j: 90 - (j - 106) * 17)
    # à esquerda: a prateleira de cuias e os potes empilhados
    loja.tabuinha(t, 2, 62, 30, "#7A5232")
    for x in (3, 13, 23):
        t.poli([(x, 55), (x + 8, 55), (x + 6, 61), (x + 2, 61)], CABACA, tm(CABACA, -.5)), t.ret(x + 1, 55, 7, 1, tm(CABACA, .3))
        for i in (2, 4, 6):
            t.ret(x + i, 57, 1, 1, "#5A3216")
    for x, y, r in ((4, 45, 7), (17, 43, 9)):                                   # as cuias penduradas
        t.ret(x + r // 2, y - 5, 1, 5, "#5A3A22"), t.oval(x, y, x + r, y + r, CABACA, tm(CABACA, -.5))
        for i in range(2, r - 1, 2):
            t.ret(x + i, y + r // 2, 1, 1, "#5A3216"), t.ret(x + i, y + r // 2 + 2, 1, 1, "#5A3216")
    loja.vaso(t, 1, 92, 17, 24, TERRA, BRANCO), loja.vaso(t, 17, 99, 14, 17, "#7A4A34", BRANCO), loja.vaso(t, 4, 81, 11, 12, "#8E5238", OCRE)
    # à direita: o pano do tear na vara, o chapéu e o cesto
    t.ret(97, 42, 29, 2, "#6E4A2E"), t.sombra(99, 44, 26, 34, 40)
    pano_de_tiras(t, 98, 44, 13, 32, "ibbip"), pano_de_tiras(t, 112, 44, 13, 27, "tbptob")
    t.caixa(98, 97, 27, 19, "#C89A4E")
    for y in range(99, 115, 3):
        for x in range(99, 124, 4):
            t.ret(x + (y % 2) * 2, y, 2, 1, tm("#C89A4E", -.25))
    t.ret(99, 104, 25, 2, TERRA)
    t.oval(97, 88, 125, 97, PALHA, tm(PALHA, -.5)), t.oval(104, 83, 118, 93, tm(PALHA, .1), tm(PALHA, -.5)), t.ret(105, 90, 13, 2, TERRA)
    # a esteira no chão
    t.ret(30, 120, 68, 8, PALHA)
    for x in range(30, 98, 4):
        t.ret(x + 1, 121, 2, 2, TERRA), t.ret(x + 3, 124, 2, 2, PRETO), t.ret(x + 1, 127, 2, 1, TERRA)
    return t


def parede_de_noite():
    """De noite: a frente pintada vista da rua, a esteira aberta na janela e um lampião aceso entre as cuias."""
    tm = loja.tom

    def fora(t):
        loja.reboco(t, LISO, semente=3)
        t.ret(0, 0, t.w, 4, "#7A5A42"), t.ret(0, 4, t.w, 1, "#4A3424")
        fila(t, "asa", 8), fila(t, "losangos", 24)
        fila(t, "raios", 80), fila(t, "preto_ponta", 96), fila(t, "vermelho", 112)

    def folha(t, x, y, w, h, lado):
        t.caixa(x, y, w, h, PALHA)
        for yy in range(2, h - 2, 3):
            for xx in range(2, w - 2, 4):
                t.ret(x + xx + (yy % 2) * 2, y + yy, 2, 1, tm(PALHA, -.28))
        for yy in (8, h - 12):
            t.ret(x + 1, y + yy, w - 2, 3, TERRA), t.ret(x + 1, y + yy + 1, w - 2, 1, PRETO)

    def dentro(t, x, y, w, h):
        for i in range(0, w, 9):
            t.oval(x + i, y - 1, x + i + 6, y + 4, "#7A5232", "#3E281A")
        loja.tabuinha(t, x + 2, y + 34, w - 4, "#7A5232")
        for i, cor in ((4, TERRA), (17, "#8E5238"), (w - 15, "#7A4A34")):
            loja.vaso(t, x + i, y + 22, 10, 12, cor, BRANCO)
        t.caixa(x + 31, y + 25, 8, 9, "#5A4636"), t.ret(x + 33, y + 27, 4, 5, "#FFD26A"), t.ret(x + 34, y + 28, 2, 3, "#FFFFFF"), t.ret(x + 34, y + 22, 2, 3, "#3E281A")

    return loja.janela(TERRA, fora, "#6E4A2E", semente=6, folha=folha, dentro=dentro)
