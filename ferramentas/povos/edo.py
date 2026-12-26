"""O povo do Japão antigo: quimono de algodão com a aba esquerda de quem veste por cima, pano índigo, avental e sandália de palha.

É gente de ofício: tintureira, cozinheiro de macarrão, bombeiro, livreiro, arrozeiro. Ficam de fora o samurai, o ninja, a gueixa, a roupa de
santuário, a maquiagem branca e o brasão de família. O olho é igual ao de todo mundo do jogo: o povo aparece na roupa, no cabelo e no ofício.
"""
import gerar_lojas as loja
from gente import FACES, LADOS, tom
from itens import Item
from roupeiro import camisa, chapeu_conico, chapeu_grande, colete, em_volta, faixa as cinta, na_mao, nas_costas, saiote, tunica

INDIGO, ANIL, CHA, FERRUGEM, CAL, PALHA, MUSGO = "#2E4A86", "#4E7CB4", "#8E6E4C", "#B4503A", "#F2EEE2", "#D2B06A", "#6E8A4E"


# ---------------------------------------------------------------- estampas

def listra(cor, passo=3):
    """A listra fina de alto a baixo, a estampa de todo dia."""
    def f(q):
        for lado in LADOS:
            w, h = q.medida(lado)
            for x in range(0, w, passo):
                for y in range(h):
                    if q.cor(lado, x, y)[3]:
                        q.ponto(lado, x, y, cor)
    return f


def escama(cor):
    """Escaminhas de peixe, uma fileira no vão da outra."""
    def f(q):
        for lado in LADOS:
            w, h = q.medida(lado)
            for x in range(w):
                for y in range(h):
                    if q.cor(lado, x, y)[3] and ((x + 2 * (y // 2 % 2)) % 4, y % 2) in ((0, 0), (1, 1), (3, 1)):
                        q.ponto(lado, x, y, cor)
    return f


def folhinha(cor):
    """A folha de cânhamo, miudinha: a estampa de criança crescer forte e reta."""
    def f(q):
        for lado in LADOS:
            w, h = q.medida(lado)
            for x in range(w):
                for y in range(h):
                    if q.cor(lado, x, y)[3] and ((x + 2 * (y // 3 % 2)) % 4, y % 3) in ((0, 0), (1, 1), (2, 0)):
                        q.ponto(lado, x, y, cor)
    return f


PETALAS = (["....aa..", "..aabbaa", "aabbccbb", "bbcccccc"], {"a": "#F4C6D4", "b": "#D88AA8", "c": "#A85A86"})


# ---------------------------------------------------------------- roupa e coisas

def quimono(k, cor, barra=None, estampa=None, ate=1, cinto=FERRUGEM, largo=3, manga="larga", borda=None, dentro=CAL):
    """O quimono cruzado; o cinto é largo na mulher e estreito no homem."""
    tunica(k, cor, barra or tom(cor, -.32), "y", ate, 0, manga, borda=borda, material="linho", dentro=dentro)
    if estampa:
        for q in (k.c["corpo"], k.caixas["saia"], k.caixas["saia_barra"], *(k.caixas[n] for n in ("larga-1", "larga1") if n in k.caixas)):
            estampa(q)
        _gola(k, barra or tom(cor, -.32), dentro)
    cinta(k, cinto, largo, 0, de=0)
    if largo > 2:                                                               # o laço do cinto, nas costas
        w, _, d = k.tronco
        k.caixa("body", (-2, k.quadril, d / 2 + .6), (4, largo, 1), "laco").pintar(tom(cinto, .1), "pano").linha(largo // 2, tom(cinto, -.25), "tras")


def _gola(k, barra, dentro):
    """A estampa passou por cima da gola: a beira da aba volta por último."""
    from roupeiro import _beira
    q = k.c["corpo"]
    t, m = _beira(k), k.tronco[0] // 2
    for y, x in enumerate(t):
        q.ponto("frente", x, y, barra)
        if y < 4:
            q.ponto("frente", x - 1, y, dentro)
    for y in range(2):
        for x in range(m - 1, t[y] - 1):
            q.ponto("frente", x, y, k.pele)
    q.desenho("frente", m - 2, 0, ["b", "b", ".b"], {"b": barra}), q.linha(0, barra, "tras")


def casaco_curto(k, cor=INDIGO, barra=CAL, calca_=INDIGO, camisa_=CAL, desenho=None):
    """O casaco curto e aberto de quem trabalha, a blusa clara por baixo e a calça justa."""
    camisa(k, camisa_, "longa", material="linho")
    for x in ("pd", "pe"):
        k.c[x].pintar(calca_, "linho", y1=k.quadril - 2)
    for q in k.mangas("casaco", 0, k.braco[1] - 4, .42):
        q.pintar(cor, "linho").linha(-1, barra), q.pintar(tom(cor, -.5), "liso", "baixo")
    q = colete(k, cor, barra, 4, 1, None, "linho")
    q.linha(-3, barra, passo=2)
    if desenho:
        q.desenho("tras", k.tronco[0] // 2 - len(desenho[0]) // 2, 3, desenho, {"a": barra})
    return q


def lenco_torcido(k, cor=CAL):
    """O lenço de algodão torcido e amarrado na testa."""
    q = k.caixa("hat", (-4, 28.6, -4), (8, 2, 8), "torcido", .62).pintar(cor, "pano")
    for lado in FACES:
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(h):
                if lado in LADOS:
                    if (x + y) % 3 == 0:
                        q.ponto(lado, x, y, tom(cor, -.22))
                elif 0 < x < w - 1 and 0 < y < h - 1:
                    q.ponto(lado, x, y, None)
    k.caixa("hat", (1, 28.4, -5.6), (3, 2, 1), "torcido_no", .1).pintar(tom(cor, -.06), "pano")


def chapeu_de_viagem(k, cor=PALHA, fita=FERRUGEM, folga=2):
    """O chapéu cônico de quem anda na estrada, de um viajante bem maior: a aba passa do ombro."""
    o = chapeu_grande(k, folga)
    alto = 0.8 * (folga - 1)                                                    # torto, o cone precisa de folga em cima para a cabeça não furar
    chapeu_conico(k, cor, None, [(l, y + alto) for l, y in ((22, 27), (18, 28), (14, 29), (10, 30), (6, 31))[2 - folga:]], o)
    k.caixas["cone1"].linha(0, fita, passo=2)


CRISTA = [".a.aa.", "aaaaa.", ".aaaaa", "aaaa..", ".aaa..", "..a..."]                 # um galeto de crista em pé, carimbado nas costas


def sandalias_de_palha(k, meia=None):
    """A sandália de palha trançada; meia: a cor do pano que cobre o pé."""
    for x in ("pd", "pe"):
        k.c[x].pintar(meia or k.pele, "linho" if meia else "pele", y0=k.quadril - 2)
    for q in k.pernas("palha", 0, 1, .28):
        q.pintar(PALHA, "palha").pintar(tom(PALHA, -.3), "palha", "baixo")


def pente(k, cor="#C8803A"):
    """O pente de madeira espetado no coque."""
    k.caixa("hat", (-2, 32.4, 1), (4, 1, 1), "pente", .1).pintar(cor, "madeira").linha(-1, tom(cor, -.35), passo=2)


def coque_alto(k, cor="preto", fita=None):
    """O cabelo preso para cima, em dois gomos."""
    from roupeiro import CABELO
    c = CABELO.get(cor, cor)
    k.caixa("hat", (-2.5, 31.4, -1), (5, 3, 4), "coque_alto", .15).pintar(c, "cabelo", k=.05)
    k.caixa("hat", (-1.5, 33.6, 0), (3, 1, 3), "coque_topo", .1).pintar(c, "cabelo", k=.1)
    if fita:
        k.caixa("hat", (-2.5, 31.2, -1), (5, 1, 4), "coque_fita", .35).pintar(fita, "pano")


def livros_nas_costas(k, pano=MUSGO):
    """A livraria que anda: a pilha de livros amarrada num pano, mais alta que o dono."""
    o, d = nas_costas(k, "livros"), k.tronco[2] / 2
    y = k.quadril + 2
    k.caixa(o, (-4, y, d + .7), (8, 5, 5), "livros_pano", .1).pintar(pano, "pano").linha(0, tom(pano, .2)).linha(2, tom(pano, -.2), passo=2)
    for i, (cor, w) in enumerate(((INDIGO, 7), ("#E4D3A4", 6), (FERRUGEM, 7), ("#E4D3A4", 7), (CHA, 6), (ANIL, 5))):
        q = k.caixa(o, (-w / 2, y + 5.1 + 2 * i, d + 1), (w, 2, 4), "livro%d" % i).pintar(cor, "pano")
        q.linha(1, "#F4ECD4", "direita").linha(1, "#F4ECD4", "esquerda").coluna("tras", 1, tom(cor, .35))
    for x in (-k.tronco[0] / 2 + 1, k.tronco[0] / 2 - 2):
        k.caixa("body", (x, k.quadril + 2, -d - .1), (1, k.tronco[1] - 2, k.tronco[2]), "alca_l%g" % x, .74).pintar(tom(pano, -.25), "pano")


def sombrinha(k, cor="#C8503E", aro=CAL, lado=1):
    """A sombrinha de papel encerado e vareta de bambu, aberta."""
    osso, x, z, y = na_mao(k, lado)
    o = k.osso("sombrinha", osso, (x, y, z), (0, 0, -7 * lado))
    k.caixa(o, (x - .5, y - 2, z - 1.4), (1, 26, 1), "sombrinha_cabo", -.1).pintar("#B98A4E", "madeira")
    for i, (l, h) in enumerate(((18, 20), (14, 21), (8, 22))):
        q = k.caixa(o, (x - l / 2, y + h, z - .9 - l / 2), (l, 1, l), "sombrinha%d" % i, .02).pintar(tom(cor, .07 * i), "pano")
        for face in ("cima", "baixo"):
            w, d = q.medida(face)
            for a in range(w):
                for b in range(d):
                    dx, dz = a - (w - 1) / 2, b - (d - 1) / 2
                    r = (dx * dx + dz * dz) ** .5
                    if min(abs(dx), abs(dz)) < .6 or abs(abs(dx) - abs(dz)) < .6:
                        q.ponto(face, a, b, tom(cor, -.25 if face == "cima" else -.4))
                    if w > 10 and min(a, w - 1 - a) + min(b, d - 1 - b) < 3:
                        q.ponto(face, a, b, None)                               # canto de sombrinha é redondo
                    elif i == 1 and 4.6 < r < 6.4:
                        q.ponto(face, a, b, aro if face == "cima" else tom(aro, -.25))
        for face in LADOS:
            w, _ = q.medida(face)
            for a in (0, 1, w - 1, w - 2) if w > 10 else ():
                q.ponto(face, a, 0, None)


def bola_de_linha(k, lado=1):
    """A bola de linha colorida que a avó faz para a neta."""
    osso, x, z, y = na_mao(k, lado)
    q = k.caixa(osso, (x - 2, y - 2, z - 4), (4, 4, 4), "bola_de_linha", .1).pintar(FERRUGEM, "pano")
    for f in FACES:
        q.desenho(f, 0, 0, ["_cb_", "cbbc", "bccb", "_bc_"], {"b": "#F2C84E", "c": CAL})


def capa_de_palha(k):
    """A capa de palha de quem planta arroz na chuva, desfiada na barra."""
    w, h, d = k.tronco
    for nome, l, a, de, f in (("palha_ombro", w + 6, 4, 1, 1.4), ("palha_capa", w + 4, 9, 5, 1.1)):
        q = k.caixa("body", (-l / 2, k.topo - de - a + 1, -d / 2 - .8), (l, a, d + 2), nome, .1).pintar(PALHA, "palha")
        for i in range(0, a, 3):
            q.linha(i, tom(PALHA, .2 if i else -.2), passo=2)
        for lado in LADOS:
            q.franja(lado, sorte=len(nome) + LADOS.index(lado), maximo=2)
        if nome == "palha_capa":                                                # aberta na frente, para o braço trabalhar
            for x in range(l // 2 - 2, l // 2 + 2):
                for y in range(a):
                    q.ponto("frente", x, y, None)
    k.caixa("body", (-1.5, k.topo - 2, -d / 2 - 2.4), (3, 1, 1), "palha_no").pintar(tom(PALHA, -.3), "palha")


def pano_tingido(k, lado=1):
    """O pano que acabou de sair da tina de anil, ainda pingando."""
    osso, x, z, y = na_mao(k, lado)
    k.caixa(osso, (x - 2.5, y + 1, z - 3), (5, 2, 5), "pano_dobra", .2).pintar(ANIL, "pano").linha(1, INDIGO)
    q = k.caixa(osso, (x - 2.5, y - 7, z - 3), (5, 8, 1), "pano_cai", .1).pintar(ANIL, "pano").franja("frente", sorte=3, maximo=2)
    for i in range(0, 8, 3):
        q.desenho("frente", 0, i, ["a.b.a", ".b.b."], {"a": CAL, "b": INDIGO})
        q.desenho("tras", 0, i, ["a.b.a", ".b.b."], {"a": CAL, "b": INDIGO})


# ---------------------------------------------------------------- a gente

GENTE = [
    dict(idade="moca", pele="clara", olho="castanho", cabelo=("coque", "preto"), roupa=[(quimono, INDIGO, CAL, folhinha("#7E9ED2"), 1, "#E2B458", 3, "dobrada"), ("avental", "#8EB4DC", INDIGO, 4), (sandalias_de_palha,)],
        cabeca=("lenco", CAL, None, "nuca"), leva=[(pano_tingido,)]),
    dict(idade="adulto", pele="parda", olho="preto", cabelo=("curto", "preto"), roupa=[(casaco_curto, INDIGO, CAL, "#39465E"), ("avental", CAL, INDIGO, 5), (sandalias_de_palha,)], cabeca=(lenco_torcido,),
        leva=[("tigela", "#3A2430", "#C8A47A")]),
    dict(idade="adulta", pele="areia", olho="castanho", cabelo=("curto", "preto"), roupa=[(quimono, CHA, "#5E4632", listra("#A88860"), 1, "#E08A3E", 3), (sandalias_de_palha,)], leva=[(coque_alto, "preto", "#E08A3E"), ("bebe", "#C8503E")]),
    dict(idade="moco", pele="morena", olho="castanho", cabelo=("topete", "preto"), roupa=[(casaco_curto, "#27406E", FERRUGEM, "#27406E", CAL, [".aaaa.", "a....a", "a.aa.a", "a....a", ".aaaa."]), ("cinto", "#7A2E26"), (sandalias_de_palha, "#27406E")],
        cabeca=("faixa_na_testa", FERRUGEM), leva=[("ferramenta", dict(tipo="martelo", ferro="#8A5A34"))]),
    dict(idade="velha", pele="parda", olho="castanho", cabelo=("coque", "branco"), roupa=[(quimono, "#8A8E98", "#5A5E6A", listra("#A0A4AE", 4), 1, "#5E6E8E", 2), ("colete", "#7A5A7E", dict(barra="#5A3E5E", comprido=2)), (sandalias_de_palha, CAL)],
        leva=[("cesto_na_mao", "#C89A4E", ("#E88A4A", "#D8703A", "#F2A45A"))]),
    dict(idade="velho", pele="clara", olho="castanho", cabelo=("curto", "cinza"), barba=("cavanhaque", "cinza"), roupa=[(quimono, "#6E5A44", "#3E3228", listra("#8A7458"), 2, "#3E4E6E", 2), (sandalias_de_palha, "#39465E")], leva=[(livros_nas_costas,), ("cajado",)]),
    dict(idade="adulta", pele="morena", olho="castanho", cabelo=("curto", "preto"), roupa=[(quimono, "#7A4A6A", "#4E2C46", None, 1, "#E8C25A", 4, "larga", PETALAS), (sandalias_de_palha, CAL)], leva=[(coque_alto, "preto", "#E8C25A"), (pente,), (sombrinha,)]),
    dict(idade="adulto", largo=1, pele="parda", olho="castanho", cabelo=("curto", "preto"), roupa=[(casaco_curto, "#6E7A5A", "#4E5A3E", "#5A4A3A", "#D8C8A4"), (capa_de_palha,), (sandalias_de_palha,)], cabeca=("chapeu_conico", PALHA),
        leva=[("ferramenta", dict(tipo="enxada"))]),
    dict(idade="crianca", pele="areia", olho="castanho", cabelo=("liso", "preto"), roupa=[(quimono, "#D8687A", "#F2EEE2", folhinha("#F2B8C2"), 3, "#F2C84E", 2), (sandalias_de_palha,)], leva=[(bola_de_linha,)]),
    dict(idade="crianca", pele="morena", olho="preto", cabelo=("curto", "preto"), roupa=[(quimono, "#4E8A7A", CAL, escama("#7AB4A2"), 4, FERRUGEM, 2, "dobrada"), (sandalias_de_palha,)], leva=[("balde", "#B98A4E", "#F2803A")]),
]

APRENDIZ = [
    dict(idade="moca", pele="morena", olho="castanho", cabelo=("rabo", "preto", FERRUGEM), roupa=[(quimono, "#8E7E66", "#5E5240", listra("#A0907A", 4), 1, "#6E5A44", 2, "dobrada"), (sandalias_de_palha,)], grande=(chapeu_de_viagem,),
        festa=[(quimono, "#3E7A9E", CAL, folhinha("#8EC0DA"), 1, "#E8B84A", 4, "larga", PETALAS), (sandalias_de_palha, CAL)], cabeca=("chapeu_conico", "#DCC084", "#E8B84A", ((14, 28), (11, 29), (9, 30), (5, 31))), pena=("#4E9AD8", "#F2C84A", 1, 32, 4)),
    dict(idade="moco", pele="clara", olho="preto", cabelo=("curto", "preto"), roupa=[(casaco_curto, "#7A6E5A", "#5A5040", "#5E5648", "#D8CCB0"), ("faixa", "#4A3A30", 2, 0), (sandalias_de_palha,)], grande=(chapeu_de_viagem, "#C4A05E", INDIGO),
        festa=[(casaco_curto, "#2E6E5E", "#F2C84A", INDIGO, CAL, CRISTA), ("faixa", "#E08A3E", 2), (sandalias_de_palha, "#27406E")], cabeca=("chapeu_conico", "#DCC084", "#27406E", ((14, 28), (11, 29), (9, 30), (5, 31))), pena=("#E8622E", "#F2C84A", -1, 32, 4)),
]


# ---------------------------------------------------------------- o prato

def prato():
    """Soba: a tigela escura de macarrão de trigo-sarraceno no caldo, com cebolinha, e os dois palitos deitados na beira."""
    i, laca, fio = Item("soba"), "#5A2A34", "#B89A7E"
    i.telha(16, 28.2, 10, 3.4, tom(laca, -.25), "liso", boca=.9), i.telha(16, 21.8, 20, 11.4, laca, "liso", boca=1.32, barriga=.16)
    i.cano([(6, 21.4), (11, 23.4), (16, 24), (21, 23.4), (26, 21.4)], .7, "#D8A24A", "liso", borda=False)      # o risco dourado da laca
    i.bola(16, 16.4, 13.4, 5.2, tom(laca, .1), "liso"), i.bola(16, 16.2, 11.6, 4, "#8E5A30", "liso", borda=False, chato=.4)
    for (a, b), (c, d), (e, f) in (((6.6, 16), (12, 12.6), (18, 17.6)), ((8, 18.4), (14, 14.6), (23, 18.4)), ((9, 13.6), (17, 11.2), (25.4, 15.6)), ((7.4, 14.4), (15, 18.2), (24, 13.4)), ((10, 19), (17, 16), (25, 17))):
        i.cano([(a, b), (c, d), (e, f)], .95, fio, "liso", borda="#7E624C")
    for x, y, g in ((13, 13.6, 0), (16.6, 12.6, .4), (15, 16, -.3), (19.4, 14.8, .2)):          # a cebolinha
        i.bola(x, y, 1.5, 1.1, "#7EC24A", "liso", giro=g, borda="#3E7A2A"), i.bola(x, y, .5, .4, "#E6F6B4", "liso", borda=False)
    for dy in (0, 2.4):
        i.cano([(18.4, 11.4 - dy * .4), (30.2, 3.4 + dy)], lambda s: .75 + .25 * s, "#C8803A", "madeira")
    for x0, a in ((7.4, 9.4), (13, 8.2)):
        i.cano([(x0, a), (x0 + 1.2, a - 2.2), (x0 - .4, a - 4.4), (x0 + .8, a - 6.8)], lambda s: .75 - .45 * s, "#F2F5EC", "liso", borda="#A9B3A0", k=.2)
    return i


# ---------------------------------------------------------------- a parede da loja (128 por 128; o meio fica livre para quem vende)

MADEIRA, REBOCO, PAPEL = "#5A3A2A", "#EFE8D8", "#F6EED6"


def tigelinha(t, x, y, cor=CAL):
    """A tigela com fumaça, a estampa do pano da porta."""
    t.desenho(x, y, ["..a..a..", "...a..a.", "..a..a..", "........", "aaaaaaaa", ".aaaaaa.", "..aaaa..", "...aa..."], {"a": cor})


def folhinha_de_cha(t, x, y, cor=CAL):
    t.desenho(x, y, ["......aa", "...aaaaa", "..aaa.aa", ".aaa.aa.", ".aa.aaa.", ".a.aaa..", ".aaa....", "a......."], {"a": cor})


def onda(t, x, y, cor=ANIL):
    t.desenho(x, y, ["..aaaa...", ".a....a..", "a..aa..a.", "a.a..a..a"], {"a": cor})


def pano_da_porta(t, x0, w, alto, cor=INDIGO, n=4):
    """O pano curto da porta, cortado em tiras: tigela, folha de chá, tigela, folha de chá."""
    t.ret(x0 - 3, 0, w + 6, 3, tom(MADEIRA, .25)), t.ret(x0 - 3, 3, w + 6, 1, tom(MADEIRA, -.4))
    passo = w // n
    for i in range(n):
        x = x0 + i * passo
        t.sombra(x + 1, 5, passo - 1, alto, 40), t.ret(x, 4, passo - 1, alto, cor), t.ret(x, 4, passo - 1, 2, tom(cor, .18)), t.ret(x + passo - 2, 4, 1, alto, tom(cor, -.25))
        t.ret(x, 4 + alto, passo - 1, 1, tom(cor, -.4)), (folhinha_de_cha if i % 2 else tigelinha)(t, x + (passo - 9) // 2, 4 + (alto - 7) // 2)


def lanterna(t, x, y, w=15, h=20, acesa=True):
    """A lanterna de papel dobrado, comprida."""
    t.ret(x + w // 2, y - 4, 1, 4, "#2A1A14"), t.ret(x + 3, y - 1, w - 6, 2, "#2A1A14"), t.ret(x + 3, y + h - 1, w - 6, 2, "#2A1A14")
    cor = "#FBE6A8" if acesa else "#E6DCC0"
    for j in range(h - 1):
        r = round((w / 2 - 1) * min(1, .72 + .5 * (1 - abs(2 * j / (h - 2) - 1))))
        t.ret(x + w // 2 - r, y + j, 2 * r + 1, 1, tom(cor, -.12 if j % 3 == 2 else .04)), t.ponto(x + w // 2 - r, y + j, tom(cor, -.35)), t.ponto(x + w // 2 + r, y + j, tom(cor, -.35))


def parede():
    """De dia: esteio escuro e reboco, o pano índigo pendurado em cima, papel nas portas de correr; dos lados, tigela, livro, pano e bule."""
    L, tm = loja.L, loja.tom
    t = loja.Tela(fundo=REBOCO)
    loja.reboco(t, REBOCO, semente=6)
    loja.tabuado(t, "#8E6242", 78, 106, 9, True)
    t.ret(0, 76, L, 3, MADEIRA), t.ret(0, 26, L, 3, MADEIRA)
    for x in (34, 91):                                                          # os esteios
        t.ret(x, 0, 4, 106, MADEIRA), t.ret(x, 0, 1, 106, tm(MADEIRA, .2)), t.ret(x + 3, 0, 1, 106, tm(MADEIRA, -.4))
    for y in range(31, 75, 11):                                                 # a porta de correr, de papel
        for x in range(39, 90, 13):
            t.ret(x, y, 12, 10, PAPEL), t.ret(x, y, 12, 1, tm(PAPEL, -.12)), t.ret(x, y, 1, 10, tm(PAPEL, -.12))
    t.ret(64, 29, 2, 47, tm(MADEIRA, .15))
    loja.chao(t, "#A87848", 106)
    pano_da_porta(t, 40, 48, 18)
    lanterna(t, 9, 6), lanterna(t, 104, 6)
    # à esquerda: as tigelas emborcadas, os bules e o fogareiro
    loja.tabuinha(t, 1, 48, 32), loja.tabuinha(t, 1, 70, 32)
    for x, cor in ((3, "#6E3440"), (13, "#3E5A7A"), (23, "#6E3440")):
        t.oval(x, 38, x + 8, 46, cor), t.ret(x, 43, 9, 5, cor), t.ret(x + 2, 40, 2, 1, tm(cor, .4)), t.ret(x + 3, 36, 3, 2, tm(cor, -.2)), t.ret(x, 47, 9, 1, "#D8A24A")
    for x, cor in ((3, "#7A8A6E"), (18, "#8E5A3E")):
        t.oval(x, 58, x + 10, 69, cor), t.ret(x + 3, 56, 5, 2, tm(cor, -.25)), t.ret(x + 11, 61, 3, 2, cor), t.ret(x + 2, 61, 3, 1, tm(cor, .4)), t.ret(x + 1, 53, 9, 1, "#3A2A20"), t.ret(x, 54, 1, 5, "#3A2A20"), t.ret(x + 10, 54, 1, 5, "#3A2A20")
    t.caixa(2, 88, 28, 22, "#6A6A72"), t.ret(6, 94, 20, 8, "#2A1A18"), t.ret(8, 98, 16, 3, "#F2803A"), t.ret(11, 96, 8, 3, "#FFD25A"), t.oval(5, 78, 27, 90, "#3E3A44"), t.ret(5, 82, 23, 2, tm("#3E3A44", .3))
    # à direita: os livros deitados, os rolos de pano e o vaso de bambu
    loja.tabuinha(t, 96, 48, 31), loja.tabuinha(t, 96, 70, 31)
    for i, (cor, w) in enumerate(((INDIGO, 24), ("#D8C48E", 26), (FERRUGEM, 22), (MUSGO, 25))):
        t.caixa(97, 44 - 4 * i, w, 4, cor), t.ret(98, 46 - 4 * i, w - 2, 1, "#F4ECD4"), t.ret(100, 44 - 4 * i, 1, 4, tm(cor, .4))
    for i, cor in enumerate((ANIL, CAL, INDIGO, "#7A4A6A")):
        x = 97 + 7 * i
        t.caixa(x, 57, 7, 13, cor), t.ret(x + 2, 58, 1, 11, tm(cor, .22)), t.oval(x + 1, 55, x + 5, 59, tm(cor, -.2))
    loja.vaso(t, 100, 94, 20, 20, "#4E6A86", CAL)
    for x, y, k in ((106, 76, 18), (110, 72, 22), (114, 78, 16)):
        t.ret(x, y, 2, k, "#6EA83E"), t.ret(x, y + 6, 2, 1, "#3E6A2A"), t.ret(x - 4, y + 2, 4, 1, "#4E8A34"), t.ret(x + 2, y + 4, 4, 1, "#4E8A34"), t.ret(x - 3, y + 9, 3, 1, "#7EBE4E")
    t.ret(30, 118, 68, 10, "#C8B46A")                                           # a esteira, com a barra de pano
    for y in range(119, 128, 2):
        t.ret(30, y, 68, 1, tm("#C8B46A", -.14))
    t.ret(30, 118, 68, 2, INDIGO)
    return t


def parede_de_noite():
    """De noite: a grade fina de madeira, a janela de papel com luz do lado de dentro e o telhadinho por cima."""
    tm = loja.tom

    def fora(t):
        loja.reboco(t, REBOCO, semente=9)
        for y in range(0, 12, 4):                                               # as telhas do beiral
            t.ret(0, y, t.w, 4, "#4A4E5A")
            for x in range((y // 4 % 2) * 4, t.w, 8):
                t.ret(x, y, 1, 4, "#2E323C"), t.ret(x + 1, y, 6, 1, "#6A6E7A")
        t.ret(0, 12, t.w, 2, "#22242C")
        loja.tabuado(t, "#7A5238", 84, 128, 9, True), t.ret(0, 82, t.w, 3, MADEIRA)
        for i, x in enumerate(range(2, t.w, 11)):
            onda(t, x, 110, tm("#7A5238", .22))

    def folha(t, x, y, w, h, lado):
        t.caixa(x, y, w, h, tm(MADEIRA, .1))
        for xx in range(x + 2, x + w - 2, 3):                                   # a grade
            t.ret(xx, y + 3, 1, h - 6, tm(MADEIRA, .42)), t.ret(xx + 1, y + 3, 1, h - 6, tm(MADEIRA, -.35))
        for yy in (h // 3, 2 * h // 3):
            t.ret(x + 1, y + yy, w - 2, 2, tm(MADEIRA, .3))

    def dentro(t, x, y, w, h):
        t.ret(x, y, w, h, "#F6D88A")
        for j in range(0, h, 12):
            t.ret(x, y + j, w, 1, "#B98A4E")
        for i in range(0, w, 12):
            t.ret(x + i, y, 1, h, "#B98A4E")
        lanterna(t, x + w // 2 - 7, y + 6), t.oval(x + 5, y + h - 14, x + 15, y + h - 4, "#6E3440"), t.ret(x + 5, y + h - 9, 11, 5, "#6E3440"), t.ret(x + w - 18, y + h - 9, 14, 4, INDIGO), t.ret(x + w - 17, y + h - 13, 12, 4, FERRUGEM)

    return loja.janela(INDIGO, fora, MADEIRA, semente=6, folha=folha, dentro=dentro)
