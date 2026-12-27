"""O povo da Vila do Amanhã: gente do mundo inteiro na mesma rua, daqui a uns cem anos, com roupa de trabalho leve, bolso e remendo bonito.

Ninguém usa uniforme: cada pessoa traz numa barra a listra de um povo de onde veio a família dela. Tem velho, tem perna de metal, tem
aparelho no ouvido, e nada disso é assunto. Os dois robôs são de lata, com cara de tela, nome e folga: ajudam, não mandam nem servem.
Ficam de fora o capacete que esconde o rosto, a arma e o futuro de neon na chuva.
"""
import math

import gerar_lojas as loja
from gente import FACES, LADOS, tom
from itens import Item
from roupeiro import calca, camisa, chapeu_grande, colete, cortar, em_volta, na_mao, nas_costas, saiote

COBRE, VERDETE, CAL, BAMBU, ROSA, SOL, FOLHA, TERRA, NOITE, LUZ = "#C4704E", "#4FA08A", "#F1F0E8", "#D4BA62", "#D97C8E", "#EDB63C", "#6E9E3A", "#96705A", "#1E2F3A", "#A8F0CC"


# ---------------------------------------------------------------- a listra da família: um pedaço de barra de cada canto do mundo

LISTRAS = dict(
    areia=(["aabbaabb", "cbbccbbc"], {"a": "#E8D8A8", "b": "#2F7FA8", "c": "#F2EEE2"}),            # azul de louça, do vale do rio
    ilhas=(["a..aa..a", ".aa..aa."], {"a": "#F2EEE2", ".": "#2E4A86"}),                            # onda no anil
    barro=(["a.b.a.b.", "aabbaabb"], {"a": "#2A1A16", "b": "#F0E2CC", ".": "#9E3E2E"}),            # dente pintado na parede
    altura=(["ab.ba.cb", "b.ab.ac."], {"a": "#F2C23A", "b": "#E07A1F", "c": "#3FA7A3", ".": "#B8243A"}),   # degrau de lã
    neve=(["a.a..a.a", ".a.aa.a."], {"a": "#F6F2EA", ".": "#A12823"}),                             # tricô de inverno
    campo=(["ab..ab..", "b.ab.a.b"], {"a": "#F2C23A", "b": "#F6F2EA", ".": "#2E6A4A"}),            # laço de feltro
    mercado=(["abcabcab", "bcabcabc"], {"a": "#D8336B", "b": "#F2A23A", "c": "#6E2E6E"}),          # pano de feira
    praia=(["a...a...", ".a.a.a.a"], {"a": "#F6E8C8", ".": "#8E5A3E"}),                            # fibra batida
)


def listra(q, qual, y=-2, lados=LADOS):
    w, h = q.medida("frente")
    linhas, cores = LISTRAS[qual]
    em_volta(q, (linhas, cores), h + y if y < 0 else y, lados)
    return q


# ---------------------------------------------------------------- roupa

def tenis(k, cor=CAL, sola="#E8E4D8", luz=LUZ):
    """O tênis de lona, com um fio que acende na sola."""
    for q in k.pernas("tenis", 0, 3, .34):
        q.pintar(cor, "linho").linha(-1, sola).pintar(tom(sola, -.3), "liso", "baixo")
        q.ponto("tras", 1, 1, luz, True), q.ponto("tras", 2, 1, luz, True)
        q.ponto("frente", 1, 0, tom(cor, -.3)), q.ponto("frente", 2, 0, tom(cor, -.3))


def camiseta(k, cor, qual=None, desenho=None):
    camisa(k, cor, "curta", material="linho")
    if qual:
        listra(k.c["corpo"], qual, 5)
    if desenho:
        linhas, cores = desenho
        k.c["corpo"].desenho("frente", k.tronco[0] // 2 - len(linhas[0]) // 2, 2, linhas, cores)


def macacao(k, cor=COBRE, qual="altura", forro=CAL):
    """Uma peça só, de pano grosso: fecho na frente, bolso no peito e nas pernas."""
    camisa(k, cor, "dobrada", material="linho"), calca(k, cor, 1, "linho")
    q, w = k.c["corpo"], k.tronco[0]
    for y in range(1, k.tronco[1]):
        q.ponto("frente", w // 2, y, tom(cor, -.3 if y % 2 else -.12))
    for x in range(w // 2 - 2, w // 2 + 2):
        q.ponto("frente", x, 0, forro)
    for x0 in (1, w - 3):
        for x in range(x0, x0 + 2):
            q.ponto("frente", x, 3, tom(cor, -.32)), q.ponto("frente", x, 4, tom(cor, .14)), q.ponto("frente", x, 5, tom(cor, .08))
    c = k.volta("cos", 0, 2, .3).pintar(cor, "linho")
    listra(c, qual, 0)
    for n, q in enumerate(k.pernas("bolso", k.quadril // 2, 3, .28)):
        q.pintar(tom(cor, .06), "linho")
        for lado in LADOS:                                                      # só o bolso de fora fica
            if lado != ("direita", "esquerda")[n]:
                [q.ponto(lado, x, y, None) for x in range(q.medida(lado)[0]) for y in range(3)]
        for lado in ("cima", "baixo"):
            [q.ponto(lado, x, y, None) for x in range(q.medida(lado)[0]) for y in range(q.medida(lado)[1])]
        q.linha(0, tom(cor, -.3), ("direita", "esquerda")[n])


def jardineira(k, cor=FOLHA, blusa=SOL, qual="campo", saia_=False):
    """Peitilho, alça e bolso de semente, por cima da blusa de manga arregaçada."""
    camisa(k, blusa, "dobrada", material="linho"), calca(k, cor, 1, "linho")
    w, h, _ = k.tronco
    q = k.volta("jardineira", 0, h // 2, .3).pintar(cor, "linho")
    listra(q, qual, 0)
    c = k.c["corpo"]
    for x in range(1, w - 1):
        for y in range(2, h // 2):
            c.ponto("frente", x, y, tom(cor, .05 if y > 2 else .2))
    for x in (1, w - 2):                                                        # as alças
        for y in range(3):
            c.ponto("frente", x, y, tom(cor, -.12))
        for y in range(h // 2):
            c.ponto("tras", x if y > 1 else x, y, tom(cor, -.12))
        c.ponto("frente", x, 2, "#F2D98A")
    for x in range(w // 2 - 1, w // 2 + 1):
        c.ponto("frente", x, 3, tom(cor, -.3)), c.ponto("frente", x, 4, tom(cor, .2))
    if saia_:
        saiote(k, cor, 6, tom(cor, -.2), 1)


def cardiga(k, cor, barra, blusa=CAL, calca_="#5E5A66", qual="neve"):
    """O casaquinho comprido de lã, aberto na frente, de quem já trabalhou muito e agora conta como foi."""
    camisa(k, blusa, "longa", material="linho"), calca(k, calca_, 1, "linho")
    for q in k.mangas("la", 0, k.braco[1] - 3, .34):
        q.pintar(cor, "pano").linha(-1, barra)
    q = colete(k, cor, barra, 4, 2, None, "pano")
    listra(q, qual, -3, ("tras", "direita", "esquerda"))
    for y in (3, 6, 9):
        q.ponto("frente", k.tronco[0] - 2, y, "#F2D98A")


def vestido(k, cor=ROSA, faixas=(CAL, SOL), qual="mercado"):
    """O vestido reto, de faixas largas."""
    camisa(k, cor, "curta", material="linho")
    s = saiote(k, cor, 4, None, 1)
    for n in ("saia", "saia_barra"):
        if n in k.caixas:
            q = k.caixas[n]
            for i, c in enumerate(faixas):
                q.linha(1 + 3 * i, c)
    listra(k.caixas["saia_barra"], qual)
    listra(k.volta("cos", -1, 2, .4).pintar(cor, "linho"), qual, 0)
    return s


def colete_de_sol(k, cor=VERDETE):
    """O colete de quem conserta: o painel nas costas carrega a ferramenta."""
    colete(k, cor, tom(cor, -.3), 0, 1, None, "linho")
    d, y = k.tronco[2] / 2, k.quadril + 3
    q = k.caixa("body", (-3, y, d + .5), (6, 8, 1), "painel", .1).pintar("#8A8E92", "metal")
    for x in range(6):
        for h in range(8):
            q.ponto("tras", x, h, "#5C7CB4" if x % 3 == 2 or h % 3 == 2 else ("#23345E" if (x + h) % 2 else "#2B3E6E"))
    q.ponto("tras", 5, 7, LUZ, True)


def capacete_de_broto(k, cor=CAL, faixa_=VERDETE, folga=2):
    """O capacete de quem voa de cata-vento, com um broto plantado no alto. O rosto fica de fora; com folga 0 é do tamanho certo."""
    o, w = chapeu_grande(k, folga) if folga else "hat", 8 + 2 * folga
    q = k.caixa(o, (-w / 2, 28.8, -w / 2), (w, 3 + (folga > 1), w), "casco", 0.35).pintar(cor, "metal").linha(-1, faixa_).linha(-2, tom(faixa_, 0.3), passo=3)
    cortar(q, "baixo", 0, 0, w - 1, w - 1)
    y = 32 + (folga > 1)
    k.caixa(o, (-w / 2 + 1, y, -w / 2 + 1), (w - 2, 1 + (folga > 1), w - 2), "casco_alto", 0.35).pintar(cor, "metal", k=0.06)
    k.caixa(o, (-w / 2, 28.9, -w / 2 - 2), (w, 1, 2), "aba_do_casco", 0.15).pintar(faixa_, "metal")
    for s in (-1, 1):                                                           # a luzinha de cada lado
        q = k.caixa(o, (w / 2 * s - 0.5, 29.6, -1), (1, 2, 2), "farol%d" % s, 0.35).pintar(faixa_, "metal")
        for x in range(2):
            q.ponto("direita" if s < 0 else "esquerda", x, 0, LUZ, True)
    y += 1 + (folga > 1)
    k.caixa(o, (-1.5, y, -1.5), (3, 1, 3), "terrinha", 0.1).pintar(TERRA, "pena")
    b = k.osso("broto", o, (0, y + 1, 0))
    k.caixa(b, (-0.5, y + 1, -0.5), (1, 3, 1), "talo").pintar(FOLHA, "liso")
    for s in (-1, 1):
        k.caixa(b, (0.4 if s > 0 else -3.4, y + 3 + (s > 0), -1), (3, 1, 2), "folha%d" % s, 0.05, (0, 0, -22 * s)).pintar(tom(FOLHA, 0.12 + 0.08 * s), "pena")
    k.balanca(b, "z", 4, 0.07, passo=14, vento=9)


def oculos_redondos(k, cor="#3A3034"):
    q = k.caixa("hat", (-4, 27, -4.5), (8, 3, 1), "oculos", -.02)
    for f in FACES:
        w, h = q.medida(f)
        [q.ponto(f, x, y, None) for x in range(w) for y in range(h)]
    q.desenho("frente", 0, 0, [".aa..aa.", "a..aa..a", ".aa..aa."], {"a": cor})
    for s in (-1, 1):
        h = k.caixa("hat", (4 * s - .5, 28, -4.4), (1, 1, 5), "haste%d" % s, -.3).pintar(cor, "metal")


def aparelho(k, cor=VERDETE, lado=1):
    """O aparelho de ouvido, da cor que a pessoa escolheu."""
    k.caixa("head", (4 if lado > 0 else -5, 27, 0), (1, 2, 2), "aparelho", -.12).pintar(cor, "metal").ponto(("direita", "esquerda")[lado > 0], 0, 0, LUZ, True)


def perna_de_metal(k, lado=1, cor="#C9CDD2", junta=COBRE):
    """A perna de metal: leve, com joelho de mola e um tênis igual ao outro."""
    q = k.c["pe" if lado > 0 else "pd"]
    q.pintar(cor, "metal", y0=4)
    h = q.medida("frente")[1]
    for f in LADOS:
        for x in range(q.medida(f)[0]):
            q.ponto(f, x, 5, junta), q.ponto(f, x, 6, tom(junta, -.25))
            if x in (0, q.medida(f)[0] - 1):
                for y in range(7, h):
                    q.ponto(f, x, y, tom(cor, -.28))
    q.ponto("frente", 1, 8, LUZ, True)


def bengala_de_luz(k, cor="#8A5A34", lado=-1):
    osso, x, z, _ = na_mao(k, lado)
    k.caixa(osso, (x - .5, 0, z - 1), (1, 13, 1), "bengala").pintar(cor, "madeira").linha(-1, tom(cor, -.4))
    k.caixa(osso, (x - .5, 12.4, z - 2.4), (1, 1, 3), "bengala_cabo", .1).pintar(cor, "madeira", k=.1)
    q = k.caixa(osso, (x - .5, 2, z - 1), (1, 2, 1), "bengala_luz", .22)
    for f in FACES:
        w, h = q.medida(f)
        [q.ponto(f, a, b, LUZ, True) for a in range(w) for b in range(h)]


# ---------------------------------------------------------------- o que se leva

def muda(k, lado=1):
    """A muda que vai para a estufa, no vasinho de cobre."""
    osso, x, z, y = na_mao(k, lado)
    o = k.osso("muda", osso, (x, y, z))
    q = k.caixa(o, (x - 2, y - 2, z - 4), (4, 4, 4), "muda_vaso").pintar(COBRE, "metal").linha(0, tom(COBRE, .25))
    q.pintar(TERRA, "madeira", "cima", 1, 1, 2, 2)
    k.caixa(o, (x - .5, y + 2, z - 2.5), (1, 4, 1), "muda_talo", -.1).pintar("#7EA84A", "liso")
    for i, (dx, dy, dz, w) in enumerate(((-3, 4, -3, 3), (0, 5, -2.6, 3), (-1.4, 6, -3.4, 3))):
        k.caixa(o, (x + dx, y + dy, z + dz), (w, 1, 2), "muda_folha%d" % i, .1).pintar(tom(FOLHA, .06 * i), "liso").pintar(tom(FOLHA, .3), "liso", "cima", 1, 0, 1, 9)
    k.balanca(o, "x", 2, .05, passo=6)


def robozinho(k, lado=1):
    """O robozinho de corda, para a corrida de domingo."""
    osso, x, z, y = na_mao(k, lado)
    o = k.osso("robozinho", osso, (x, y, z))
    q = k.caixa(o, (x - 2, y - 1, z - 4), (4, 4, 3), "rob_corpo").pintar(SOL, "metal")
    q.pintar(NOITE, "liso", "frente", 0, 0, 3, 1).ponto("frente", 1, 0, LUZ, True).ponto("frente", 2, 0, LUZ, True).ponto("frente", 1, 3, ROSA)
    k.caixa(o, (x - .5, y + 3, z - 3), (1, 2, 1), "rob_antena", -.2).pintar(COBRE, "metal")
    for s in (-1, 1):
        k.caixa(o, (x + 2 * s - .5, y - 2, z - 3.4), (1, 2, 2), "rob_pe%d" % s).pintar("#8A8E92", "metal")
    c = k.osso("corda", o, (x, y + 1, z - .5))
    k.caixa(c, (x - 1.5, y, z - .9), (3, 2, 1), "rob_corda", -.2).pintar("#B9BEC4", "metal")
    k.balanca(c, "z", 40, .2)


def mochila_de_crista(k, cor=COBRE, crista="#D8433A"):
    """A mochila em forma de galeto: crista, bico e dois olhos que vão olhando para trás."""
    o, d = nas_costas(k, "mochila"), k.tronco[2] / 2
    y, alto = k.quadril + (1 if k.menor else 3), 6 if k.menor else 7
    q = k.caixa(o, (-3, y, d + .4), (6, alto, 3), "mochila", .1).pintar(cor, "pano").linha(-1, tom(cor, -.3))
    q.desenho("tras", 1, 1, ["o..o"], {"o": "#1E1A1E"})
    k.caixa(o, (-1, y + alto - 4, d + 3.2), (2, 1, 2), "mochila_bico", .05).pintar(SOL, "liso")
    c = k.caixa(o, (-.5, y + alto - .4, d + .6), (1, 3, 4), "mochila_crista", .1).pintar(crista, "pano")
    for f in ("direita", "esquerda"):
        c.ponto(f, 1, 0, None), c.ponto(f, 3 if f == "direita" else 0, 0, None)
    for x in (-k.tronco[0] / 2 + 1, k.tronco[0] / 2 - 2):
        k.caixa("body", (x, k.quadril + 1, -d), (1, k.tronco[1] - 1, k.tronco[2]), "alca_m%g" % x, .5).pintar(tom(cor, -.3), "pano")


def gaveteiro(k, cor="#A8743E"):
    """A biblioteca de sementes que anda: doze gavetinhas, e em cada uma um verão inteiro."""
    o, d = nas_costas(k, "gavetas"), k.tronco[2] / 2
    y = k.quadril + 2
    q = k.caixa(o, (-4, y, d + .6), (8, 11, 4), "gaveteiro", .1).pintar(cor, "madeira")
    for i in range(3):
        for j in range(4):
            for x in range(2):
                q.ponto("tras", 1 + 2 * i + x, 1 + int(2.5 * j), tom(cor, .26))
            q.ponto("tras", 1 + 2 * i + 1, 2 + int(2.5 * j), "#F2D98A"), q.ponto("tras", 1 + 2 * i, 2 + int(2.5 * j), tom(cor, -.35))
    for i, c in enumerate((SOL, FOLHA, ROSA)):                                  # três vidrinhos em cima
        k.caixa(o, (-3.4 + 2.5 * i, y + 11, d + 1.4), (2, 3, 2), "vidro%d" % i, .02).pintar(c, "liso").linha(0, "#E8F2F0").pintar(TERRA, "madeira", "cima")
    for x in (-k.tronco[0] / 2 + 1, k.tronco[0] / 2 - 2):
        k.caixa("body", (x, k.quadril + 1, -d), (1, k.tronco[1] - 1, k.tronco[2]), "alca_g%g" % x, .6).pintar(tom(cor, -.35), "couro")


def bico_da_impressora(k, lado=-1):
    """O bico da máquina de imprimir casa, com o tubo que vai até a mochila de barro."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - 1.5, y - 5, z - 3), (3, 6, 3), "bico").pintar(COBRE, "metal").linha(0, tom(COBRE, .25)).linha(3, tom(COBRE, -.3))
    k.caixa(osso, (x - 1, y - 7, z - 2.5), (2, 2, 2), "bico_ponta").pintar(TERRA, "pedra")
    k.caixa(osso, (x - .5, y + 1, z - 2), (1, 7, 1), "bico_tubo", .15).pintar("#6A6E72", "liso")
    o, d = nas_costas(k, "barro"), k.tronco[2] / 2
    q = k.caixa(o, (-3, k.quadril + 2, d + .4), (6, 8, 4), "tanque", .1).pintar(CAL, "metal").linha(1, VERDETE).linha(-2, VERDETE)
    q.pintar(TERRA, "pedra", "cima", 1, 1, 4, 2)
    for a in (-k.tronco[0] / 2 + 1, k.tronco[0] / 2 - 2):
        k.caixa("body", (a, k.quadril + 1, -d), (1, k.tronco[1] - 1, k.tronco[2]), "alca_b%g" % a, .6).pintar("#5E5A66", "couro")


def bobina(k, lado=1):
    """A bobina de fio de cobre, rolando de casa em casa."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 2, y - 3, z - 4), (4, 5, 4), "bobina").pintar(COBRE, "liso")
    for h in range(5):
        q.linha(h, tom(COBRE, .22 if h % 2 else -.1) if 0 < h < 4 else "#D8C08A")
    q.pintar("#D8C08A", "madeira", "cima").pintar("#D8C08A", "madeira", "baixo").pintar("#5A3A2A", "liso", "cima", 1, 1, 2, 2)


# ---------------------------------------------------------------- os robôs

def _tudo(q, cor, brilha=False):
    for f in FACES:
        w, h = q.medida(f)
        for x in range(w):
            for y in range(h):
                q.ponto(f, x, y, cor, brilha)
    return q


def _cara(q, x0, y0, w, h, luz=LUZ):
    """A tela: fundo escuro, dois pontos e um sorriso."""
    q.pintar(NOITE, "liso", "frente", x0, y0, x0 + w - 1, y0 + h - 1)
    a, b, m = x0 + 1, x0 + w - 2, y0 + h - 2
    for x in (a + 1, b - 1):
        q.ponto("frente", x, y0 + 1, luz, True)
        if h > 5:
            q.ponto("frente", x, y0 + 2, luz, True)
    for x in range(a, b + 1):                                                   # a boca: as pontas um ponto mais altas
        if x in (a, b):
            q.ponto("frente", x, m - 1, luz, True)
        else:
            q.ponto("frente", x, m, luz, True)


def robo_de_cobre(k, cor=COBRE, junta="#6A4A40", cinta_=VERDETE):
    """O alto: cabeça de lanterna, ombro redondo, uma plantinha que mora no ombro dele."""
    for n, q in k.c.items():
        q.pintar(cor, "metal")
    b = k.c["corpo"]
    for y in (0, 11):
        b.linha(y, tom(cor, -.28))
    b.pintar(tom(cor, .16), "metal", "frente", 1, 2, 6, 8)
    for x, y in ((1, 2), (6, 2), (1, 8), (6, 8)):
        b.ponto("frente", x, y, tom(cor, -.4))
    b.pintar(NOITE, "liso", "frente", 2, 3, 5, 5)                               # o mostrador: quanto de sol ele guardou
    for i, c in enumerate(("#F28A5A", SOL, LUZ, LUZ)):
        b.ponto("frente", 2 + i, 4, c, True)
    b.ponto("frente", 3, 7, "#F2D98A"), b.ponto("frente", 4, 7, "#F2D98A")
    for n in ("bd", "be", "pd", "pe"):
        q = k.c[n]
        for y in (4, 5):
            q.linha(y, junta if y == 4 else tom(junta, .2))
        q.linha(-1, tom(cor, -.35)), q.linha(-2, cinta_)
    listra(k.volta("cinta", 0, 2, .3).pintar(cinta_, "metal"), "altura", 0)
    c = k.caixa("head", (-5, 24, -5), (10, 9, 10), "cabeca_de_lata", -.1).pintar(cor, "metal")
    for y in (0, 8):
        c.linha(y, tom(cor, -.25))
    _cara(c, 1, 1, 8, 7)
    for s in (-1, 1):
        k.caixa("head", (5 * s - 1, 27, -1), (2, 3, 3), "parafuso%d" % s, .05).pintar(cinta_, "metal")
        k.caixa("body", (5.4 * s - 2, 21.4, -2.4), (4, 3, 5), "ombro%d" % s, .25).pintar(tom(cor, .08), "metal").linha(-1, tom(cor, -.3))
    o = k.osso("antena", "head", (0, 33, 0))
    k.caixa(o, (-.5, 33, -.5), (1, 3, 1), "antena", -.15).pintar(junta, "metal")
    _tudo(k.caixa(o, (-1, 35.6, -1), (2, 2, 2), "antena_luz", -.1), LUZ, True)
    k.balanca(o, "z", 5, .1, passo=10)
    p = k.osso("plantinha", "body", (5.4, 24.6, 0))
    k.caixa(p, (4.4, 24.6, -1), (2, 2, 2), "plantinha_vaso", .05).pintar("#E8E0CC", "liso")
    for i, (dx, dy, dz) in enumerate(((-1, 2, -1), (0, 3, 0), (-.6, 2.4, .6))):
        k.caixa(p, (4.4 + dx, 24.6 + dy, dz - .5), (3, 1, 2), "plantinha%d" % i, -.05).pintar(tom(FOLHA, .1 * i), "liso")
    k.balanca(p, "z", 3, .07, passo=8)


def robo_redondo(k, cor=CAL, faixa=ROSA, junta="#8A8E92"):
    """O baixinho e largo: barriga de panela, chapéu de painel e avental com bolso."""
    for q in k.c.values():
        q.pintar(cor, "metal")
    w, h, d = k.tronco
    q = k.caixa("body", (-w / 2 - 1, k.quadril, -d / 2 - 1), (w + 2, h - 1, d + 2), "barriga", -.05).pintar(cor, "metal")
    for y in (0, h - 2):
        q.linha(y, tom(cor, -.2))
    listra(q, "mercado", h - 5)
    q.pintar(NOITE, "liso", "frente", w // 2 - 2, 1, w // 2 + 3, 5)              # a janelinha com o coração de luz
    for y, linha in enumerate((".a..a.", "aaaaaa", ".aaaa.", "..aa..")):
        for x, b in enumerate(linha):
            if b == "a":
                q.ponto("frente", w // 2 - 2 + x, 1 + y, "#F28A9A", True)
    for n in ("bd", "be", "pd", "pe"):
        c = k.c[n]
        for y in range(0, 12, 2):
            c.linha(y, junta)
        c.linha(-1, faixa), c.linha(-2, tom(faixa, .2))
    c = k.caixa("head", (-5, 24, -5), (10, 8, 10), "cabeca_de_lata", 0).pintar(cor, "metal").linha(0, faixa).linha(-1, tom(cor, -.2))
    _cara(c, 1, 1, 8, 6, "#8AE0F2")
    o = k.osso("chapeu_de_sol", "head", (0, 32, 0))
    k.caixa(o, (-1, 32, -1), (2, 1, 2), "chapeu_pe").pintar(junta, "metal")
    t = k.caixa(o, (-6, 33, -6), (12, 1, 12), "chapeu_painel", 0).pintar(junta, "metal")
    for x in range(12):
        for z in range(12):
            if 0 < x < 11 and 0 < z < 11:
                t.ponto("cima", x, z, "#5C7CB4" if x % 3 == 2 or z % 3 == 2 else ("#23345E" if (x + z) % 2 else "#2B3E6E"))
    k.balanca(o, "y", 4, .06)
    for s in (-1, 1):
        k.caixa("head", (5 * s - .5, 26, -1), (1, 3, 3), "orelha%d" % s, .1).pintar(faixa, "metal")


# ---------------------------------------------------------------- a gente

SOLZINHO = (["a.aa.a", ".abba.", "abbbba", "abbbba", ".abba.", "a.aa.a"], {"a": "#F6E08A", "b": "#F2A23A"})
ONDINHA = ([".aa..a", "a..aa.", ".bb..b", "b..bb."], {"a": "#F1F0E8", "b": "#2E6E8A"})

GENTE = [
    dict(idade="moca", pele="ebano", olho="castanho", cabelo=("black", "preto"), roupa=[(jardineira, FOLHA, SOL, "barro"), (tenis, CAL)], cabeca=("faixa_na_testa", COBRE), leva=[(muda,), ("brincos", SOL)]),
    dict(idade="adulto", pele="parda", olho="castanho", cabelo=("curto", "preto"), barba=("cavanhaque", "preto"), roupa=[(macacao, COBRE, "altura"), (colete_de_sol, VERDETE), (tenis, "#5E5A66")], leva=[("ferramenta", dict(tipo="martelo", ferro="#B9BEC4"))]),
    dict(idade="adulta", pele="rosada", olho="verde", cabelo=("tranca", "ruivo", VERDETE), roupa=[(vestido, "#4E8A9A", (CAL, SOL), "ilhas"), (tenis, SOL), ("xale", "#F2E6CC")], leva=[(bobina,)]),
    dict(idade="moco", pele="morena", olho="mel", cabelo=("topete", "#3FB8A8"), roupa=[(camiseta, CAL, None, ONDINHA), ("calca", "#4E5E7E", 7, "linho"), (perna_de_metal, 1), (tenis, ROSA)], leva=[(mochila_de_crista, VERDETE)]),
    dict(idade="velha", pele="dourada", olho="castanho", cabelo=("coque", "branco"), roupa=[(cardiga, "#8E5A8A", "#5E3A62", CAL, "#6A5E52", "neve"), (tenis, "#8A5A34")], leva=[(oculos_redondos, "#8A5A34"), (bengala_de_luz,), ("colares", SOL, VERDETE)]),
    dict(idade="velho", pele="negra", olho="castanho", cabelo=("curto", "branco"), barba=("cheia", "branco"), roupa=[(cardiga, "#3E6E5E", "#24463C", "#F2E6CC", "#5A4A3E", "areia"), (tenis, "#5E5A66")], leva=[(oculos_redondos,), (gaveteiro,)]),
    dict(idade="adulta", pele="cobre", olho="preto", cabelo=("curto", "preto"), roupa=[(vestido, "#C8573E", (SOL, CAL), "mercado"), ("avental", CAL, SOL, 5), (tenis, CAL)], cabeca=("lenco", "#E8A83A", None, "alto"), leva=[("tigela", COBRE, "#E8C25A", dict(fumaca=True)), (aparelho, SOL)]),
    dict(idade="adulto", largo=1, pele="clara", olho="azul", cabelo=("cacheado", "loiro"), barba=("cheia", "loiro"), roupa=[(macacao, "#7E8E9E", "campo"), (tenis, COBRE)], leva=[(bico_da_impressora,)]),
    dict(idade="crianca", pele="canela", olho="castanho", cabelo=("coques", "preto", SOL), roupa=[(camiseta, ROSA, "praia"), ("calca", "#5E6E8E", 4, "linho"), (tenis, SOL)], leva=[(mochila_de_crista, SOL)]),
    dict(idade="crianca", pele="areia", olho="preto", cabelo=("liso", "preto"), roupa=[(camiseta, "#4E9A8A", None, (["a..a", ".bb.", ".bb.", "a..a"], {"a": "#F6E08A", "b": "#F2A23A"})), ("calca", TERRA, 4, "linho"), (tenis, CAL)], leva=[(robozinho,), (aparelho, ROSA, -1)]),
    dict(idade="adulto", pele="areia", cabelo=("raspado", "preto"), roupa=[(robo_de_cobre,)]),
    dict(idade="adulta", largo=1, pele="areia", cabelo=("raspado", "preto"), roupa=[(robo_redondo,)], leva=[("balde", VERDETE, "#8ED0F2")]),
]

APRENDIZ = [
    dict(idade="moca", pele="negra", olho="mel", cabelo=("cacheado", "castanho"), roupa=[(camiseta, "#C8B48A", "praia"), ("calca", "#6E6A7A", 4, "linho"), (tenis, "#8E8A84")], grande=(capacete_de_broto, "#E4E0D4", COBRE),
        festa=[(macacao, "#3E8AA8", "mercado", SOL), (colete_de_sol, ROSA), (tenis, SOL)], cabeca=(capacete_de_broto, SOL, ROSA, dict(folga=0)), pena=("#4FC0B0", "#F2E6A0", 1, 30, 5)),
    dict(idade="moco", pele="rosada", olho="verde", cabelo=("cacheado", "ruivo"), roupa=[(camiseta, "#8EA49A", "campo"), ("calca", "#5E5A52", 1, "linho"), (tenis, "#A89A84")], grande=(capacete_de_broto, "#D8D4CC", VERDETE),
        festa=[(jardineira, "#7A4E9A", CAL, "altura"), (colete_de_sol, SOL), (tenis, CAL)], cabeca=(capacete_de_broto, VERDETE, SOL, dict(folga=0)), pena=("#E8622E", "#F2C84A", -1, 30, 5)),
]


# ---------------------------------------------------------------- o prato

def prato():
    """Sorvete de névoa: três bolas de nuvem fria numa casquinha de folha, soltando um fio de neblina que some no ar."""
    i = Item("sorvete_de_nevoa")
    i.placa([(8, 17.4), (24, 17.4), (17, 31), (15, 31)], "#D8A24A", "palha", chanfro=2.2)       # a casquinha
    i.bola(10.8, 14.2, 5.4, 4.8, "#BFE6EE", "liso"), i.bola(21.2, 14.4, 5.4, 4.8, "#D9C8F0", "liso"), i.bola(16, 9.4, 5.8, 5.4, "#EAF6F2", "liso")
    for x, y, r in ((9.2, 12.2, 1.5), (19.8, 12.4, 1.4), (14.2, 7.2, 1.7)):
        i.bola(x, y, r, r * .8, "#FFFFFF", "liso", borda=False)
    i.cano([(20.6, 7.2), (24.6, 4.4), (23.6, 1.8), (27.8, 1)], lambda s: 1 - .65 * s, "#DDF2F0", "liso", borda="#8FB4BE", k=.2)
    i.cano([(8, 10.2), (4.4, 8.6), (5.2, 5.4), (2.4, 4)], lambda s: .9 - .6 * s, "#DDF2F0", "liso", borda="#8FB4BE", k=.2)
    i.bola(18.8, 4.4, 2.2, 1.2, FOLHA, "liso", giro=-.6), i.bola(15.4, 3.6, 1.6, 1.0, tom(FOLHA, .2), "liso", giro=.7)
    for x, y in ((12, 15), (22, 16), (17, 11)):
        i.ponto(x, y, "#F2A8C0"), i.ponto(x + 1, y, "#F6CCD8")
    return i


# ---------------------------------------------------------------- a parede da loja (128 por 128; o meio fica livre para quem vende)

PAREDE, PAINEL = "#ECEEE8", "#2B3E6E"


def folhagem(t, x, y, n, cai=6, semente=1):
    """A folha que cai da prateleira."""
    for i in range(n):
        k = (i * 7 + semente * 5) % cai + 2
        for j in range(k):
            c = tom(FOLHA, .16 - .07 * ((i + j) % 5))
            t.ponto(x + i, y + j, c)
            if (i + j + semente) % 4 == 0:
                t.ponto(x + i + 1, y + j, tom(FOLHA, .3))
        if (i + semente) % 5 == 0:
            t.ponto(x + i, y + k, ROSA), t.ponto(x + i, y + k + 1, tom(ROSA, .25))


def robo_da_loja(t, x, y, cor=COBRE, dorme=False):
    """O ajudante no canto: um caixotinho de rodas com cara de tela."""
    t.caixa(x + 2, y + 13, 16, 13, cor), t.ret(x + 4, y + 16, 12, 1, loja.tom(cor, .25)), t.ret(x + 6, y + 19, 8, 4, NOITE)
    for i, c in enumerate(("#F28A5A", SOL, LUZ)):
        t.ret(x + 7 + 2 * i, y + 20, 1, 2, c)
    t.caixa(x, y, 20, 13, loja.tom(cor, .08)), t.ret(x + 2, y + 2, 16, 9, NOITE)
    if dorme:
        t.ret(x + 4, y + 6, 4, 1, LUZ), t.ret(x + 12, y + 6, 4, 1, LUZ)
    else:
        t.ret(x + 5, y + 4, 2, 3, LUZ), t.ret(x + 13, y + 4, 2, 3, LUZ), t.ret(x + 8, y + 8, 4, 1, LUZ), t.ponto(x + 7, y + 7, LUZ), t.ponto(x + 12, y + 7, LUZ)
    t.ret(x + 9, y - 4, 1, 4, "#6A4A40"), t.ret(x + 8, y - 6, 3, 3, LUZ if not dorme else tom(LUZ, -.4))
    t.oval(x + 1, y + 25, x + 7, y + 31, "#3E3A44"), t.oval(x + 12, y + 25, x + 18, y + 31, "#3E3A44"), t.ret(x + 3, y + 27, 2, 2, "#B9BEC4"), t.ret(x + 14, y + 27, 2, 2, "#B9BEC4")


def broto_no_vidro(t, x, y, cor=FOLHA, flor=None):
    """O broto debaixo da redoma."""
    t.oval(x, y, x + 9, y + 12, "#CFE6E2"), t.ret(x, y + 7, 10, 6, "#CFE6E2"), t.ret(x + 1, y + 3, 1, 6, "#F6FFFC")
    t.ret(x + 1, y + 10, 8, 3, TERRA), t.ret(x, y + 13, 10, 1, "#B9BEC4")
    t.ret(x + 5, y + 5, 1, 5, tom(cor, -.1)), t.ret(x + 3, y + 5, 2, 1, cor), t.ret(x + 6, y + 6, 2, 1, tom(cor, .15)), t.ret(x + 4, y + 3, 2, 2, flor or tom(cor, .25))


def parede():
    """De dia: a parede branca, a janela redonda com a árvore de sol lá fora, planta caindo de tudo e o robô da loja no canto."""
    L, tm = loja.L, loja.tom
    t = loja.Tela(fundo=PAREDE)
    loja.reboco(t, PAREDE, semente=8)
    loja.tabuado(t, BAMBU, 78, 106, 9, True), t.ret(0, 75, L, 3, COBRE), t.ret(0, 75, L, 1, tm(COBRE, .3))
    for i in range(0, L, 12):                                                   # o fio de luz no rodapé do balcão
        t.ret(i + 2, 79, 6, 1, LUZ)
    # a janela redonda: céu, morro e a árvore de sol
    t.oval(32, 4, 95, 67, tm(COBRE, -.35)), t.oval(33, 5, 94, 66, COBRE), t.oval(36, 8, 91, 63, "#9CD4EA"), t.oval(38, 10, 89, 40, "#B4E0F0")
    for x in range(36, 92):
        dx = (x - 63.5) / 27.5
        baixo = int(35.5 + 27.5 * max(0, 1 - dx * dx) ** .5)
        alto = int(52 + 3 * math.sin(x / 6))
        if baixo > alto:
            t.ret(x, alto, 1, baixo - alto, tm(FOLHA, .1 - .06 * (x % 3)))
    for cx, topo, pe, n in ((49, 25, 55, 10), (78, 33, 54, 7)):                 # a copa se abre feito funil
        t.ret(cx, topo + n, 2, pe - topo - n, "#A85A40")
        for i in range(n):
            y = topo + n - int(n * (i / (n - 1)) ** .6)
            for d in (cx - i, cx + 1 + i):
                t.ret(d, y, 1, 3, VERDETE if i % 2 else COBRE), t.ponto(d, y - 1, PAINEL if i > 2 else COBRE)
    for x, y, w in ((52, 16, 13), (68, 23, 10)):
        t.ret(x, y, w, 3, "#F6FBFA"), t.ret(x + 2, y - 2, w - 5, 2, "#F6FBFA")
    t.ret(63, 6, 2, 60, COBRE), t.ret(35, 35, 58, 2, COBRE)
    loja.chao(t, "#D8D4C6", 106)
    folhagem(t, 34, 0, 60, 7, 3)
    # à esquerda: os brotos nas redomas e a gaveta de sementes
    for y in (24, 48, 71):
        loja.tabuinha(t, 1, y, 30)
    broto_no_vidro(t, 3, 10), broto_no_vidro(t, 17, 10, "#8AB84E", ROSA), broto_no_vidro(t, 10, 34, "#5E9A5A", SOL)
    folhagem(t, 22, 49, 9, 9, 2)
    for i in range(3):
        for j in range(2):
            t.caixa(2 + 9 * i, 53 + 9 * j, 8, 8, "#B9874A"), t.ret(5 + 9 * i, 57 + 9 * j, 2, 1, "#F2D98A")
    robo_da_loja(t, 5, 90)
    # à direita: pano dobrado, potes e o painel que carrega a lanterna
    for y in (24, 48, 71):
        loja.tabuinha(t, 97, y, 30)
    for i, c in enumerate((ROSA, SOL, VERDETE, CAL)):
        t.caixa(99, 20 - 4 * i, 13, 4, c), t.ret(100, 21 - 4 * i, 11, 1, tm(c, .25))
    t.caixa(115, 9, 10, 15, PAINEL), t.ret(119, 9, 1, 15, "#5C7CB4"), t.ret(115, 13, 10, 1, "#5C7CB4"), t.ret(115, 18, 10, 1, "#5C7CB4")
    for i, c in enumerate(("#E8A83A", "#8ED0F2", "#C8E08A")):
        t.caixa(98 + 10 * i, 37, 8, 11, c), t.ret(98 + 10 * i, 35, 8, 2, "#8A8E92"), t.ret(100 + 10 * i, 39, 1, 7, tm(c, .4))
    for i, c in enumerate((COBRE, "#8A8E92")):                                  # as engrenagens refeitas
        cx = 104 + 14 * i
        for dx, dy in ((-1, -7), (-1, 5), (-7, -1), (5, -1), (-5, -5), (3, -5), (-5, 3), (3, 3)):
            t.ret(cx + dx, 63 + dy, 3, 3, tm(c, -.12))
        t.ret(cx - 4, 58, 9, 11, c), t.ret(cx - 5, 59, 11, 9, c), t.ret(cx - 4, 58, 9, 1, tm(c, .3)), t.ret(cx - 1, 62, 3, 3, NOITE)
    folhagem(t, 97, 72, 10, 8, 4)
    loja.vaso(t, 102, 102, 18, 16, COBRE, tm(COBRE, .3))                        # o girassol
    t.ret(110, 84, 2, 18, "#6E9E3A"), t.ret(105, 93, 5, 2, "#7EB04A"), t.ret(112, 90, 5, 2, "#7EB04A"), t.oval(104, 74, 118, 88, SOL), t.oval(107, 77, 115, 85, "#7A4A2A")
    t.ret(30, 118, 68, 10, VERDETE)                                             # o tapete de retalho, uma cor de cada família
    for i, c in enumerate(("#2F7FA8", "#9E3E2E", SOL, "#2E4A86", ROSA, "#2E6A4A", "#E07A1F")):
        t.ret(32 + 9 * i + i // 3, 120, 9, 6, c), t.ret(32 + 9 * i + i // 3, 122, 9, 1, tm(c, .35))
    return t


def parede_de_noite():
    """De noite: a parede de terra em camadas, a janela de cobre fechada como uma flor e, do lado de dentro, o robô dormindo com a luz baixa."""
    tm = loja.tom

    def fora(t):
        for y in range(0, 128, 5):                                              # as camadas da máquina de imprimir
            c = tm("#A07A5E", .07 if y // 5 % 2 else -.05)
            t.ret(0, y, t.w, 5, c), t.ret(0, y, t.w, 1, tm(c, .16)), t.ret(0, y + 4, t.w, 1, tm(c, -.22))
        t.ret(0, 0, t.w, 5, COBRE), t.ret(0, 5, t.w, 1, tm(COBRE, -.4))
        folhagem(t, 0, 6, t.w - 1, 12, 2)
        for x in range(6, t.w, 20):
            t.ret(x, 2, 4, 2, LUZ)
        t.ret(0, 112, t.w, 16, tm(FOLHA, -.35)), folhagem(t, 0, 108, t.w - 1, 9, 6)

    def folha(t, x, y, w, h, lado):
        t.caixa(x, y, w, h, VERDETE)
        for i in range(0, h, 7):
            t.ret(x + 1, y + i, w - 2, 1, tm(VERDETE, -.25)), t.ret(x + 1, y + i + 1, w - 2, 1, tm(VERDETE, .15))
        cx, cy = x + w // 2, y + h // 3
        t.oval(cx - 6, cy - 6, cx + 6, cy + 6, COBRE), t.oval(cx - 4, cy - 4, cx + 4, cy + 4, "#F2D98A"), t.ret(cx, cy - 4, 1, 9, COBRE)

    def dentro(t, x, y, w, h):
        t.ret(x, y, w, h, "#F2DCA0"), t.ret(x, y + h - 14, w, 14, BAMBU), t.ret(x, y + h - 15, w, 1, COBRE)
        folhagem(t, x + 2, y, w - 5, 7, 3)
        robo_da_loja(t, x + w // 2 - 10, y + h - 33, COBRE, True)

    return loja.janela(VERDETE, fora, COBRE, semente=9, folha=folha, dentro=dentro)
