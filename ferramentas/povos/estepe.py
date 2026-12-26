"""O povo da estepe (Mongólia): deel cruzado e abotoado do lado direito, faixa larga na cintura e bota de ponta virada.

Nada de armadura, estandarte de crina, faixa azul de cerimônia nem caçador com águia: é gente de feltro, chá e rabeca.
"""
import math

import gerar_lojas as loja
from gente import LADOS, rgb, tom
from gente_roupas import chita
from itens import Item
from roupeiro import botas, chapeu_grande, cortar, faixa as cinta, la, na_mao, nas_costas, tunica

OURO, LARANJA = "#F2C23A", "#E8862E"
VOLUTA = (["a..a"], {"a": OURO})


# ---------------------------------------------------------------- peças só daqui

def chapeu_de_festa(k, cor, aba="#2A2430", laco="#F2C23A"):
    """A aba virada para cima, a copa de gomos que sobe em bico com um nó de cordão na ponta, e as duas fitas atrás."""
    k.caixa("hat", (-5, 29.6, -5), (10, 2, 10), "aba", 0.15).pintar(aba, "pano")
    for i, (l, y, h) in enumerate(((8, 31, 2), (6, 33, 1), (4, 34, 1), (2, 35, 2))):
        q = k.caixa("hat", (-l / 2, y, -l / 2), (l, h, l), "copa%d" % i, 0.12).pintar(cor, "pano", k=0.05 * i)
        if l > 2:
            for lado in LADOS:  # a costura dos gomos
                q.coluna(lado, l // 2 - 1, laco, k=-0.12)
    k.caixa("hat", (-1, 37, -1), (2, 1, 2), "no_da_copa", 0.2).pintar(laco, "pano")
    o = k.osso("fitas", "hat", (0, 31, 5))
    for i in (-1, 1):
        k.caixa(o, (i * 1.5 - 1, 21, 5.2), (2, 9, 1), "fita%d" % i, -0.1).pintar(cor, "pano", k=0.05 * i).franja("tras", sorte=i, maximo=2)
    k.balanca(o, "x", 3, 0.06, passo=14, vento=6)


def rabeca(k, cor="#9A5A2E", giro=28):
    """A rabeca de duas cordas às costas: caixa quadrada, braço comprido e uma cabeça de galo entalhada na ponta."""
    o, z = nas_costas(k, "rabeca"), k.tronco[2] / 2 + 0.6
    k.ossos[o]["rotation"] = [0, 0, giro]
    q = k.caixa(o, (-3.5, 9, z), (7, 8, 2), "rabeca_caixa").pintar(cor, "madeira")
    for lado in ("direita", "esquerda", "cima", "baixo"):
        q.pintar(tom(cor, -0.35), "madeira", lado)
    q.desenho("tras", 0, 0, [".......", ".a...a.", "..a.a..", "..a.a..", "..a.a..", ".a.a.a.", "..sss..", "......."], {"a": tom(cor, -0.5), "s": "#F2E2BC"})
    q = k.caixa(o, (-0.5, 17, z), (1, 12, 1), "rabeca_braco", 0.1).pintar("#4A2A1A", "madeira")
    for y in (26, 24.4):
        k.caixa(o, (-2, y, z), (4, 1, 1), "cravelha%g" % y, -0.15).pintar(cor, "madeira")
    q = k.caixa(o, (-1, 28.6, z - 0.4), (2, 3, 2), "galo").pintar(cor, "madeira", k=0.1)
    q.ponto("direita", 0, 1, "#2A1610"), q.ponto("esquerda", 1, 1, "#2A1610"), q.ponto("tras", 0, 1, "#2A1610"), q.ponto("tras", 1, 1, "#2A1610")
    k.caixa(o, (-0.5, 31.4, z - 0.2), (1, 2, 2), "crista").pintar("#D8382E", "liso")
    k.caixa(o, (-0.5, 29.4, z + 1.4), (1, 1, 1), "bico").pintar("#F2A83A", "liso")
    a = k.caixa(o, (-4.6, 10, z + 0.4), (1, 17, 1), "arco", -0.2).pintar("#D8B26A", "madeira")
    a.linha(0, "#4A2A1A").linha(-1, "#4A2A1A")
    r = k.volta("correia", 0, 12, 0.72)  # a correia no peito
    for f in ("frente", "tras", "direita", "esquerda", "cima", "baixo"):
        w, h = r.medida(f)
        for x in range(w):
            for y in range(h):
                r.ponto(f, x, y, None)
    for y in range(12):
        for i in (0, 1):
            r.ponto("frente", min(7, round(y * 7 / 11) + i), y, tom("#6E3E22", 0.1 if y % 2 else -0.15))


def galo_de_encaixe(k, lado=1):
    """O brinquedo da vila: um galo de madeira de encaixar, uma cor em cada peça."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - 1, y - 2, z - 4), (2, 3, 4), "galo_corpo").pintar("#E8B04A", "madeira").linha(1, "#A8703A")
    k.caixa(osso, (x - 1, y + 1, z - 5), (2, 2, 2), "galo_cabeca").pintar("#D8682E", "madeira").ponto("direita", 1, 0, "#1E1512").ponto("esquerda", 0, 0, "#1E1512")
    k.caixa(osso, (x - 0.5, y + 3, z - 4.8), (1, 1, 2), "galo_crista").pintar("#D8382E", "liso")
    k.caixa(osso, (x - 0.5, y + 1, z - 5.8), (1, 1, 1), "galo_bico").pintar("#F2C23A", "liso")
    k.caixa(osso, (x - 0.5, y, z - 0.6), (1, 3, 2), "galo_rabo").pintar("#3E8AA8", "madeira")


def gorro_do_avo(k, cor="#6E4E3A", pelo="#EFE6D2", folga=2):
    """O gorro de orelhas de gente muito maior: a aba de pelo cai na testa e as orelhas batem no ombro."""
    o, w = chapeu_grande(k, folga), 8 + 2 * folga
    q = k.caixa(o, (-w / 2, 29.4, -w / 2), (w, 3 + folga, w), "gorrao", 0.2).pintar(cor, "linho").linha(0, tom(cor, 0.2), passo=2)
    cortar(q, "baixo", 0, 0, w - 1, w - 1)
    la(k.caixa(o, (-w / 2, 29.8 - 0.8 * folga, -w / 2 - 1.4), (w, 2 + folga, 2), "testeira", 0.2), pelo)
    la(k.caixa(o, (-w / 2, 26, w / 2 - 0.6), (w, 6, 2), "nuca", 0.2), pelo)
    for s in (-1, 1):
        orelha = k.osso("orelhao%d" % s, o, (w / 2 * s, 30, 0), (0, 0, 4 * s))
        la(k.caixa(orelha, (w / 2 * s - 1, 25 - 2 * folga, -3), (2, 5 + 2 * folga, 6), "orelhao%d" % s, 0.1), pelo)
        k.balanca(orelha, "z", 3, 0.06, s, passo=10, vento=5)


def deel(k, cor, barra=OURO, faixa=LARANJA, ate=3, bordado=True, bota="#5E3A26", botao=OURO, seda=False):
    """O casaco comprido da estepe, com a faixa e a bota. seda: o tecido de festa, de bolinhas da mesma cor."""
    tunica(k, cor, barra, "lado", ate, botao=botao, borda=(["aaaa", "abab"], {"a": barra, "b": tom(cor, -0.1)}) if bordado else None)
    for q in (k.c["corpo"], k.c["bd"], k.c["be"], k.caixas["saia"], k.caixas["saia_barra"]) if seda else ():
        _brocado(q, cor)
    botas(k, bota, 6, barra=tom(bota, 0.3), bico=True)
    cinta(k, faixa)


def _brocado(q, cor):
    """Bolinhas do mesmo tom, só onde o pano é liso: a barra e os botões ficam."""
    for lado in LADOS:
        w, h = q.medida(lado)
        for y in range(1, h, 3):
            for x in range(1 + y % 2 * 2, w, 4):
                c = q.cor(lado, x, y)
                if c[3] and sum(abs(a - b) for a, b in zip(c, rgb(cor))) < 90:
                    q.ponto(lado, x, y, tom(cor, 0.3))


# ---------------------------------------------------------------- a gente

GENTE = [
    dict(idade="moca", pele="areia", olho="preto", cabelo=("trancas", "preto", "#E8382E"), roupa=[(deel, "#2E8A62"), ("brincos",)], cabeca=("chapeu_chato", "#C8382E", OURO, VOLUTA),
        leva=[("tigela", "#A8683A", "#F4EAD2")]),
    dict(idade="adulto", pele="dourada", olho="preto", cabelo=("curto", "preto"), barba=("bigode", "preto"), roupa=[(deel, "#7E5636", "#D8A85A", "#E87A2E")],
        cabeca=("chapeu_de_aba", "#4E4650", "#2A2430")),
    dict(idade="adulta", pele="dourada", olho="castanho", cabelo=("coque", "preto"), roupa=[(deel, "#2C5E50", "#E8C46A", "#D8622E")], cabeca=("lenco", "#C8443A", dict(no="nuca")),
        leva=[("bebe", "#F2B84A")]),
    dict(idade="moco", pele="areia", olho="preto", cabelo=("curto", "preto"), roupa=[(deel, "#2E6EB0", OURO, "#F2A03A", dict(seda=True))], cabeca=(chapeu_de_festa, "#C8382E"), leva=[(rabeca,)]),
    dict(idade="velha", pele="clara", olho="castanho", cabelo=("coque", "branco"), roupa=[(deel, "#34447A", "#D8B45A", "#B8522E"), ("colete", "#7A2E42", dict(barra="#D8B45A", comprido=3))],
        cabeca=("lenco", "#C8583E", dict(estampa=lambda q: chita(q, ("#F6EBD0", "#F2C23A"), "#2E6A5A", semente=8, cada=11)))),
    dict(idade="velho", pele="morena", olho="preto", cabelo=("raspado", "cinza"), barba=("cavanhaque", "branco", 3), roupa=[(deel, "#6E5C4E", "#B89A6A", "#A8502E", dict(bordado=False)), ("gola_de_pelo",),
        ("punhos", "#EFE6D2", dict(pelo=True))], cabeca=("gorro_de_orelhas", "#5E4636", dict(desce=False)), leva=[("cajado",)]),
    dict(idade="adulta", pele="rosada", olho="castanho", cabelo=("tranca", "preto", "#F2C23A"), roupa=[(deel, "#8E2E4A", "#8EC8DC", OURO, dict(botao="#F6EBD0", seda=True)), ("brincos",)], leva=[("balde",)]),
    dict(idade="adulto", largo=1, pele="morena", olho="castanho", cabelo=("raspado", "preto"), barba=("barba", "preto"), roupa=[("camisa", "#EADFC6", "dobrada"), ("calca", "#4A4E66"),
        ("botas", "#5E3A26", dict(cano=6, bico=True)), ("colete", "#3A5A78", dict(barra=OURO, botao="#F6EBD0")), ("faixa", LARANJA), ("avental", "#8E5A34")],
        cabeca=("gorro", "#A83A2E", (OURO,)), leva=[("ferramenta", dict(ferro="#8A5A32"))]),
    dict(idade="crianca", pele="areia", olho="preto", cabelo=("coques", "preto", "#E8382E"), roupa=[(deel, "#E05A82", "#F6E4A8", "#3E8AC0")], leva=[(galo_de_encaixe,)]),
    dict(idade="crianca", pele="clara", olho="preto", cabelo=("curto", "preto"), roupa=[(deel, "#E8842E", "#2E5E8E", "#2E7A6A", dict(botao="#F6EBD0"))], cabeca=("gorro_de_orelhas", "#2E6A9A")),
]

APRENDIZ = [
    dict(idade="moca", pele="dourada", olho="castanho", cabelo=("tranca", "preto", "#F2C23A"), roupa=[(deel, "#8A7A62", "#5E4E3E", "#7E5636", dict(bordado=False))], grande=(gorro_do_avo, "#6E4E3A"),
        festa=[(deel, "#1F7F8E", OURO, LARANJA, dict(seda=True)), ("brincos",)], cabeca=(chapeu_de_festa, "#2E5EA8", "#2A2430", OURO), pena=("#F2C23A", "#E8622E", 1, 31, 5)),
    dict(idade="moco", pele="parda", olho="preto", cabelo=("curto", "preto"), roupa=[(deel, "#5E6E52", "#3E4A36", "#8A6A3E", dict(bordado=False))], grande=(gorro_do_avo, "#4E5A6E", "#D8C8A8"),
        festa=[(deel, "#6A3A8E", "#F2D98A", OURO, dict(seda=True)), ("punhos", "#EFE6D2", dict(pelo=True))], cabeca=("gorro_de_orelhas", "#3A7A5E", dict(desce=False, riscas=(OURO,))), pena=("#E8622E", "#F2C23A", -1, 31, 5)),
]


# ---------------------------------------------------------------- o prato

def prato():
    """Buuz: a trouxinha de massa cozida no vapor, franzida em cima e com a boca aberta."""
    i, x, y, massa = Item("buuz"), 16, 20, "#F4E9D4"
    i.bola(x, 26.4, 14.6, 4.2, "#B4703C", "madeira"), i.bola(x, 25.6, 12, 2.8, "#87502C", "madeira", borda=False, chato=.5)
    i.bola(x, y, 11.4, 7.5, massa, "liso", contraste=.75), i.telha(x, y - 6.6, 13.5, 7, massa, "liso", boca=.62, contraste=.75, borda=False)
    for a in (-1, -.62, -.22, .22, .62, 1):  # as pregas
        i.cano([(x + a * 3.6, y - 10), (x + a * 6.4, y - 5.6), (x + a * 9.4, y - 1.2), (x + a * 9.8, y + 2.2 * (1.4 - abs(a)))], .55, "#BC9468", "liso", borda=False)
    i.bola(x, y - 10.2, 4.4, 1.9, massa, "liso", contraste=.7), i.bola(x, y - 10.4, 2.6, .9, "#9A5A34", "liso", borda="#6E3E22")
    for x0, f in ((12.8, -1), (19.4, 1)):  # o vapor
        i.cano([(x0, 6.6), (x0 + f * 1.3, 4.6), (x0 - f * .6, 2.6), (x0 + f * .6, .8)], lambda s: .8 - .5 * s, "#F2F5EC", "liso", borda="#A9B3A0", k=.2)
    return i


# ---------------------------------------------------------------- a parede da loja (128 por 128; o meio fica livre para quem vende)

TINTA, VERDE, AZUL, FELTRO, CREME, FAIXA = "#D8682E", "#2E7A5A", "#2E6EA8", "#E6D8BA", "#F6ECD4", "#A8382E"


def voluta(t, x, y, cor, vira=False):
    """O chifre enrolado para os dois lados, a estampa de feltro de lá."""
    linhas = ["..aa...aa..", ".a..a.a..a.", ".a.aa.aa.a.", ".a...a...a.", "..aa.a.aa..", "....aaa...."]
    t.desenho(x, y, linhas[::-1] if vira else linhas, {"a": cor})


def parede():
    """De dia, dentro do ger: os raios do teto, a faixa que os segura e a treliça; dos lados, as coisas da casa."""
    L, tom = loja.L, loja.tom
    t = loja.Tela(fundo=FELTRO)
    loja.reboco(t, FELTRO, semente=5)
    for k in range(-18, 19):  # os raios, que sobem para a coroa e têm a ponta pintada
        x0, x1 = 64 + k * 8, 64 + k * 3
        t.linha([(x0 + 2, 42), (x1 + 2, -8)], tom(FELTRO, -.3), 2), t.linha([(x0, 42), (x1, -8)], TINTA, 3), t.linha([(x0 - 1, 42), (x1 - 1, -8)], tom(TINTA, .28), 1)
        t.linha([(x0, 42), (x0 - round((x0 - x1) * .14), 35)], VERDE, 3), t.ret(x0 - 1, 34, 3, 1, OURO)
    t.sombra(0, 0, L, 42, lambda x, y: max(0, 90 - int(math.hypot(x - 64, (y - 6) * 1.6) * 1.9)), (255, 244, 206))
    for sinal, k in ((1, -.12), (-1, .06)):  # as ripas cruzadas, com a sombra no feltro
        for c in range(-L, 2 * L, 12):
            for y in range(44, 104):
                x = c + sinal * (y - 44)
                t.ponto(x, y + 1, tom(FELTRO, -.34)), t.ponto(x + 1, y + 1, tom(FELTRO, -.34)), t.ponto(x, y, tom(TINTA, k)), t.ponto(x + 1, y, tom(TINTA, k - .16))
    t.sombra(37, 47, 54, 55, 70, loja.rgb(FELTRO))  # mais clara atrás de quem vende
    t.ret(0, 41, L, 6, FAIXA), t.ret(0, 41, L, 1, tom(FAIXA, .35)), t.ret(0, 46, L, 1, tom(FAIXA, -.5))
    for x in range(0, L, 6):
        t.desenho(x, 42, ["a.....", ".a...a", "..a.a.", "...a.."], {"a": OURO}), t.ponto(x + 3, 42, CREME)
    t.ret(0, 102, L, 4, tom(TINTA, -.3)), t.ret(0, 102, L, 1, tom(TINTA, .2))
    loja.chao(t, "#A8703E", 106)
    # à esquerda: o feltro bordado, as colchas dobradas e o baú pintado
    t.sombra(4, 51, 30, 26, 60), t.caixa(3, 49, 30, 24, AZUL), t.ret(5, 51, 26, 20, CREME), t.ret(6, 52, 24, 18, AZUL)
    voluta(t, 12, 54, CREME), voluta(t, 12, 62, CREME, True), t.ret(17, 60, 1, 2, OURO)
    for x in range(4, 32, 3):
        t.ret(x, 73, 1, 2, CREME)
    for i, (cor, w) in enumerate((("#C8382E", 30), ("#2E8A7A", 28), ("#E8A23A", 29))):
        x = 3 + (30 - w) // 2
        t.caixa(x, 79 + i * 4, w, 5, cor), t.ret(x + 2, 81 + i * 4, w - 5, 1, tom(cor, .25))
    t.caixa(0, 91, 36, 24, TINTA), t.ret(3, 94, 30, 18, tom(TINTA, -.12))
    for x, y in ((4, 95), (28, 95), (4, 107), (28, 107)):
        t.desenho(x, y, ["aaa", "a.a", "aa."], {"a": OURO})
    voluta(t, 12, 96, OURO), voluta(t, 12, 104, VERDE, True), t.ret(16, 102, 4, 4, OURO), t.ret(17, 103, 2, 2, "#6A3A1A")
    # à direita: a rabeca, as tigelas, o tacho e a batedeira de leite
    t.sombra(98, 52, 12, 34, 50), t.ret(102, 50, 2, 16, "#6A3A22"), t.ret(102, 50, 1, 16, "#9A5E36")
    t.desenho(98, 47, ["..rr...", ".ooo...", "yoko...", ".oooo..", "..oo..."], {"r": "#D8382E", "o": "#E8B04A", "y": OURO, "k": "#1E1512"})
    t.ret(99, 55, 8, 1, "#4A2A1A"), t.ret(99, 58, 8, 1, "#4A2A1A"), t.poli([(98, 66), (107, 66), (109, 80), (96, 80)], "#B0683A", "#5A2E1A")
    t.ret(99, 68, 1, 10, tom("#B0683A", .3)), t.ret(102, 68, 1, 10, CREME), t.ret(104, 68, 1, 10, CREME), t.ret(100, 77, 6, 1, "#5A2E1A")
    loja.tabuinha(t, 111, 62, 17, "#8A5230")
    for x, cor, risco in ((112, "#F6F0E0", AZUL), (120, "#5A8AB8", CREME)):
        t.poli([(x, 56), (x + 6, 56), (x + 5, 61), (x + 1, 61)], cor, tom(cor, -.5)), t.ret(x + 1, 58, 5, 1, risco)
    t.caixa(114, 88, 13, 28, "#A8703A")
    for y in (92, 100, 109):
        t.ret(114, y, 13, 2, OURO), t.ret(114, y + 1, 13, 1, tom(OURO, -.35))
    t.ret(119, 77, 3, 12, "#6A3A22"), t.ret(116, 76, 9, 2, "#8A5230"), t.ret(116, 90, 1, 24, tom("#A8703A", .3))
    t.caixa(93, 98, 19, 18, "#C8502E"), t.ret(95, 101, 15, 12, tom("#C8502E", -.15)), voluta(t, 97, 104, OURO), loja.vaso(t, 96, 85, 13, 13, "#C87A3A", OURO)
    t.ret(30, 121, 68, 7, FAIXA), t.ret(30, 121, 68, 1, OURO)
    for x in range(32, 96, 8):
        t.desenho(x, 123, ["a...a..", ".a.a.a.", "..a...a"], {"a": CREME})
    return t


def parede_de_noite():
    """De noite, o mesmo ger visto de fora: a porta aberta e pintada, com a luz do fogão."""
    tom = loja.tom

    def feltro(t):
        loja.reboco(t, "#EFE6D0", semente=9)
        for y in (22, 104):  # as cordas que amarram o feltro
            t.ret(0, y, t.w, 4, "#6E4428"), t.ret(0, y, t.w, 1, "#9A6A42")
            for x in range(0, t.w, 4):
                t.linha([(x, y + 3), (x + 2, y)], "#4A2A1A")
        t.ret(0, 116, t.w, 12, "#6E8A4A"), t.ret(0, 116, t.w, 1, "#8AA85A")
        for x in range(1, t.w, 3):
            t.linha([(x, 116), (x + x % 2, 112 + x * 7 % 4)], "#6E8A4A")

    def folha(t, x, y, w, h, lado):
        t.caixa(x, y, w, h, TINTA), t.ret(x + 2, y + 3, w - 4, h - 6, VERDE), t.ret(x + 3, y + 4, w - 6, h - 8, TINTA)
        for yy, vira in ((8, False), (32, False), (38, True), (63, True)):
            voluta(t, x + 4, y + yy, OURO, vira)
        t.ret(x + 5, y + 21, 9, 1, OURO), t.ret(x + 5, y + 54, 9, 1, OURO), t.ret(x + (w - 3 if lado < 0 else 1), y + h // 2 - 3, 2, 6, OURO)

    def dentro(t, x, y, w, h):
        for k in range(-3, 4):
            t.linha([(x + w // 2 + k * 11, y + 20), (x + w // 2 + k * 5, y)], "#B8683A", 2)
        t.ret(x, y + 20, w, 3, tom(FAIXA, .1))
        for s in (1, -1):
            for c in range(-w, 2 * w, 11):
                for j in range(23, h):
                    if 0 <= c + s * (j - 23) < w:
                        t.ponto(x + c + s * (j - 23), y + j, "#C87A42", 200)

    return loja.janela(TINTA, feltro, "#A84A22", semente=6, folha=folha, dentro=dentro)
