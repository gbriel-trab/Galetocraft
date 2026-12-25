"""O povo da estepe (Mongólia): deel cruzado e abotoado do lado direito, faixa larga na cintura e bota de ponta virada.

Nada de armadura, estandarte de crina, faixa azul de cerimônia nem caçador com águia: é gente de feltro, chá e rabeca.
"""
from gente import LADOS, rgb, tom
from gente_roupas import chita
from roupeiro import botas, faixa as cinta, na_mao, nas_costas, tunica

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
