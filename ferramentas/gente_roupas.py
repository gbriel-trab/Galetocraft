"""O guarda-roupa do ateliê de gente: estampa, cabelo, barba, chapéu, roupa e as coisas que se carrega.

Tudo aqui entra num {@link gente.Boneco} já com {@code corpo()}, com o corpo de medida comum (tronco 8 x 12 x 4). Quem usa:
gente_do_povo.py.
"""
import math
import random

from gente import FACES, LADOS, mistura, rosto, tom

CLARA, MORENA, PARDA, CANELA, NEGRA, RETINTA = "#D8A27C", "#BC8258", "#A8683F", "#8F5836", "#704529", "#5E3B25"
PORCELANA, ROSADA, AREIA, DOURADA, OLIVA, COBRE, AMBAR, EBANO, NOITE = "#F1CDB4", "#E7B596", "#E6BC94", "#D9AE78", "#BE9468", "#A9693F", "#8A5A34", "#4A2E20", "#38231A"
PRETO, CAFE, CASTANHO, RUIVO, GRISALHO, BRANCO, PALHA = "#1C1517", "#33211A", "#5E3B22", "#8E431E", "#9A938A", "#E8E3D6", "#D9B364"
LOIRO, MEL, ACOBREADO = "#D8B25A", "#A8793A", "#A8482A"
OLHO_PRETO, OLHO_MEL, OLHO_VERDE, OLHO_AZUL, OLHO_CINZA, CILIO = "#1E1512", "#8A5A22", "#4C7A4A", "#3E6E9E", "#6A7680", "#3A2416"
COURO, MADEIRA, JUTA = "#7A4A2A", "#9A6238", "#C9AA74"


# ---------------------------------------------------------------- estampas

def _tinge(q, lado, x, y, cor):
    """Pinta só onde já há pano: a estampa não aparece no que foi recortado."""
    if q.cor(lado, x, y)[3]:
        q.ponto(lado, x, y, cor)


def chita(q, cores, folha="#3E8E4A", lados=LADOS, semente=1, cada=16):
    """Flor graúda espalhada, como na chita."""
    r = random.Random(semente)
    for lado in lados:
        w, h = q.medida(lado)
        postas = []
        for _ in range(60):
            if len(postas) >= max(1, round(w * h / cada)):
                break
            x, y = r.randrange(0, max(1, w)), r.randrange(0, max(1, h))
            if any(abs(x - a) < 3 and abs(y - b) < 3 for a, b in postas):
                continue
            postas.append((x, y))
            cor = r.choice(cores)
            for (i, j), k in {(0, -1): 0.1, (-1, 0): 0.05, (1, 0): -0.1, (0, 1): -0.18}.items():
                if 0 <= x + i < w and 0 <= y + j < h:
                    _tinge(q, lado, x + i, y + j, tom(cor, k))
            _tinge(q, lado, x, y, "#FFE48A")
            i, j = r.choice(((1, 1), (-1, 1), (1, -1), (-1, -1)))
            if 0 <= x + i < w and 0 <= y + j < h:
                _tinge(q, lado, x + i, y + j, folha)
    return q


def xadrez(q, cor, lados=LADOS, passo=3):
    n = 0
    for lado in lados:
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(h):
                a, b = (x + n) % passo == 0, y % passo == 0
                if a or b:
                    _tinge(q, lado, x, y, tom(cor, 0 if a and b else 0.22))
        n += w
    return q


def listras(q, cor, lados=LADOS, passo=2, deitada=False, k=0.0):
    n = 0
    for lado in lados:
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(h):
                if ((y if deitada else x + n) % passo) == 0:
                    _tinge(q, lado, x, y, tom(cor, k - 0.10 * y / max(1, h)))
        n += w
    return q


def bolinhas(q, cor, lados=LADOS):
    for lado in lados:
        w, h = q.medida(lado)
        for y in range(1, h, 2):
            for x in range(1 + (y // 2) % 2 * 2, w, 4):
                _tinge(q, lado, x, y, cor)
    return q


# ---------------------------------------------------------------- cabelo e rosto

def cortar(q, lado, x0, y0, x1, y1):
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            q.ponto(lado, x, y, None)
    return q


def raiz(c, cor, frente=1, lados=4, tras=6):
    """O cabelo pintado na própria cabeça: é o que se vê por baixo do volume."""
    k = c["cabeca"]
    k.pintar(cor, "cabelo", "cima").pintar(cor, "cabelo", "tras", y1=tras)
    if frente:
        k.pintar(cor, "cabelo", "frente", y1=frente - 1)
    for lado, orelha in (("direita", 5), ("esquerda", 2)):
        k.pintar(cor, "cabelo", lado, y1=lados - 1)
        costa = (0, 3) if lado == "direita" else (4, 7)  # atrás da orelha o cabelo desce
        k.pintar(cor, "cabelo", lado, x0=costa[0], x1=costa[1], y1=tras - 1)
    return k


def curto(b, c, cor, topete=0):
    raiz(c, cor)
    q = b.caixa("hat", (-4, 28, -4), (8, 4, 8), "cabelo", inflar=0.45).pintar(cor, "cabelo")
    cortar(q, "frente", 1, 2, 6, 3), cortar(q, "frente", 3, 1, 5, 1)
    for lado, x in (("direita", 5), ("esquerda", 1)):
        cortar(q, lado, x, 3, x + 1, 3)
    for lado in ("baixo",):
        cortar(q, lado, 0, 0, 7, 7)
    if topete:
        b.caixa("hat", (-3, 31, -5), (6, 2, 3), "topete", giro=(-12, 0, 0)).pintar(cor, "cabelo", k=0.06)
    return q


def black_power(b, c, cor):
    raiz(c, cor, 2)
    r = random.Random(7)
    for i, (o, t) in enumerate((((-6, 29, -3), (12, 7, 9)), ((-5, 35, -3), (10, 2, 8)), ((-5, 25, 0), (10, 4, 6)), ((-5, 30, -5), (10, 5, 2)))):
        q = b.caixa("hat", o, t, f"black{i}").pintar(cor, "cabelo")
        for lado in FACES:
            w, h = q.medida(lado)
            for _ in range(w * h // 5):
                q.ponto(lado, r.randrange(w), r.randrange(h), tom(cor, r.choice((0.16, 0.10, -0.3))))
    return b


def coque(b, c, cor, enfeite=None, alto=28):
    curto(b, c, cor)
    b.caixa("hat", (-2, alto, 4), (4, 4, 3), "coque").pintar(cor, "cabelo", k=0.04)
    if enfeite:
        # uma fita em volta do coque: um palito atravessado parecia dois olhos na nuca
        b.caixa("hat", (-2, alto, 4), (4, 4, 1), "enfeite", inflar=0.5).pintar(enfeite, "pano")
    return b


def comprido(b, c, cor, ate=20):
    curto(b, c, cor)
    o = b.osso("cabelao", "head", (0, 27, 4))
    q = b.caixa(o, (-4, ate, 3), (8, 28 - ate, 2), "cabelao").pintar(cor, "cabelo")
    q.franja("tras", sorte=4, maximo=2), q.franja("frente", sorte=4, maximo=2)
    b.balanca(o, "x", 2.5, 0.05, passo=10, vento=5)
    return b


def tranca(b, c, cor, fita, lado=1, ate=14, z=2, cabelo=True):
    if cabelo:
        curto(b, c, cor)
    o = b.osso(f"tranca{lado}", "head", (3 * lado, 25, z + 1))
    q = b.caixa(o, (2 * lado - 1 if cabelo else 3.6 * lado - 1, ate, z), (2, 25 - ate, 2), o).pintar(cor, "cabelo")
    for l in LADOS:
        for y in range(25 - ate):
            q.ponto(l, (y // 2) % 2, y, tom(cor, 0.18 if y % 2 else -0.25))
    q.linha(-3, fita).linha(-4, tom(fita, -0.2))
    b.balanca(o, "x", 3, 0.05, passo=10, vento=5), b.balanca(o, "z", 2, 0.06)
    return b


def bigode(b, cor, pontas=0, y=25):
    """{@code pontas}: 1 reta, 2 virada para cima, -1 caída."""
    q = b.caixa("head", (-2, y, -5), (4, 1, 1), "bigode").pintar(cor, "cabelo")
    if pontas:
        for s in (-1, 1):
            b.caixa("head", (2 if s > 0 else -3, y + (pontas > 1) - (pontas < 0), -5), (1, 1, 1), f"bigode{s}").pintar(cor, "cabelo", k=0.08)
    return q


def barba(b, cor, comprida=0, boca="#7A3A30"):
    q = b.caixa("head", (-4, 23, -4), (8, 4, 8), "barba", inflar=0.28).pintar(cor, "cabelo")
    cortar(q, "cima", 0, 0, 7, 7), cortar(q, "tras", 0, 0, 7, 3), cortar(q, "frente", 1, 0, 6, 0)
    q.ponto("frente", 3, 1, boca), q.ponto("frente", 4, 1, boca)
    for lado, x0, x1 in (("direita", 0, 4), ("esquerda", 3, 7)):
        cortar(q, lado, x0, 0, x1, 3)
    if comprida:
        o = b.osso("barba_ponta", "head", (0, 23, -4))
        b.caixa(o, (-2, 23 - comprida, -5), (4, comprida, 2), "barba_ponta").pintar(cor, "cabelo")
        b.balanca(o, "x", 2, 0.05, passo=5)
    return q


def temporas(b):
    """Tira o cabelo e a barba de cima das têmporas: com pelo branco, o olho sumia no meio."""
    cortar(b.caixas["cabelo"], "frente", 0, 2, 7, 3), cortar(b.caixas["barba"], "frente", 0, 0, 7, 0)


def oculos(b, cor="#2A2226", lente=None):
    q = b.caixa("head", (-4, 26, -5), (8, 3, 1), "oculos", inflar=-0.3)
    for f in FACES:
        w, h = q.medida(f)
        cortar(q, f, 0, 0, w - 1, h - 1)
    q.desenho("frente", 0, 0, [".aa..aa.", "a..aa..a", ".aa..aa."], {"a": cor})
    if lente:
        for x in (1, 2, 5, 6):
            q.ponto("frente", x, 1, lente)
    return q


# ---------------------------------------------------------------- chapéu

def chapeu_de_palha(b, cor=PALHA, fita="#B23A2E", aba=14, copa=4, y=30):
    q = b.caixa("hat", (-aba / 2, y, -aba / 2), (aba, 1, aba), "aba").pintar(cor, "palha")
    q.linha(0, tom(cor, -0.25), passo=2), q.pintar(tom(cor, -0.35), "palha", "baixo")
    q = b.caixa("hat", (-4, y + 1, -4), (8, copa, 8), "copa", inflar=0.15).pintar(cor, "palha")
    q.linha(-1, fita), q.linha(-2, tom(fita, -0.2))
    return q


def chapeu_de_couro(b, cor=COURO, enfeite="#E2C27A"):
    """De vaqueiro: copa baixa e a aba da frente virada para cima."""
    q = b.caixa("hat", (-6, 30, -5), (12, 1, 11), "aba").pintar(cor, "couro").linha(0, enfeite, passo=2)
    q = b.caixa("hat", (-4, 31, -4), (8, 3, 8), "copa", inflar=0.2).pintar(cor, "couro").linha(-1, tom(cor, -0.35))
    q = b.caixa("hat", (-6, 30, -6), (12, 4, 1), "testeira", giro=(-10, 0, 0), pivo=(0, 30, -5)).pintar(cor, "couro", k=0.05).linha(0, enfeite, passo=2)
    q.desenho("frente", 4, 1, [".aa.", "aaaa", ".aa."], {"a": enfeite})
    return q


def lenco_na_cabeca(b, cor, estampa=None, no="tras"):
    q = b.caixa("hat", (-4, 27, -4), (8, 5, 8), "lenco", inflar=0.5).pintar(cor, "pano")
    cortar(q, "baixo", 0, 0, 7, 7), cortar(q, "frente", 0, 2, 7, 4)
    cortar(q, "direita", 6, 3, 7, 4), cortar(q, "esquerda", 0, 3, 1, 4)
    if estampa:
        estampa(q)
    q.linha(1, tom(cor, -0.3), "frente")
    if no == "tras":
        for s in (-1, 1):
            o = b.osso(f"no{s}", "hat", (0, 28, 4.6), (16, 0, 20 * -s))
            r = b.caixa(o, (0 if s > 0 else -2, 24, 4), (2, 4, 1), f"no{s}").pintar(cor, "pano", k=-0.06).linha(-1, tom(cor, -0.3))
            b.balanca(o, "x", 3, 0.06, s, passo=12, vento=5)
    else:
        for s in (-1, 1):
            b.caixa("hat", (0 if s > 0 else -3, 31.5, -3), (3, 2, 2), f"no{s}", giro=(0, 0, 24 * s), pivo=(0, 32, -2)).pintar(cor, "pano", k=0.06)
    return q


def turbante(b, cor, cor2, estampa=None):
    q = b.caixa("hat", (-5, 29, -5), (10, 4, 10), "turbante").pintar(cor, "pano")
    b.caixa("hat", (-4, 33, -4), (8, 2, 8), "turbante2").pintar(cor, "pano", k=0.05)
    for lado in LADOS:  # as voltas do pano
        for x in range(10):
            q.ponto(lado, x, (x // 3) % 4, tom(cor2, -0.05)), q.ponto(lado, x, (x // 3 + 1) % 4, tom(cor, -0.16))
    for s in (-1, 1):
        b.caixa("hat", (0 if s > 0 else -4, 33, -5), (4, 3, 2), f"laco{s}", giro=(0, 0, 22 * s), pivo=(0, 34, -4)).pintar(cor2, "pano").linha(0, tom(cor2, 0.25))
    b.caixa("hat", (-1, 33, -6), (2, 2, 2), "laco_no").pintar(tom(cor2, -0.15), "pano")
    return q


def boina(b, cor):
    b.caixa("hat", (-5, 31, -5), (10, 2, 10), "boina", giro=(0, 0, 5), pivo=(0, 31, 0)).pintar(cor, "pano").linha(-1, tom(cor, -0.3))
    b.caixa("hat", (-4, 30, -7), (8, 1, 3), "pala").pintar(tom(cor, -0.2), "pano")
    return b


# ---------------------------------------------------------------- roupa

def camisa(b, c, cor, pele, material="linho", manga="dobrada", gola=None):
    c["corpo"].pintar(cor, material)
    ate = {"curta": 4, "dobrada": 6, "longa": 9}[manga]
    for xx, osso, x in (("bd", "right_arm", -8), ("be", "left_arm", 4)):
        c[xx].pintar(cor, material, y1=ate).pintar(pele, "pele", y0=ate + 1)
        if manga == "dobrada":
            b.caixa(osso, (x, 16, -2), (4, 2, 4), f"dobra_{xx}", inflar=0.35).pintar(tom(cor, 0.08), material).linha(-1, tom(cor, -0.25))
        elif manga == "curta":
            b.caixa(osso, (x, 19, -2), (4, 5, 4), f"manga_{xx}", inflar=0.35).pintar(cor, material).linha(-1, gola or tom(cor, -0.25))
        else:
            c[xx].linha(ate, gola or tom(cor, -0.3))
    k = c["corpo"]
    k.desenho("frente", 2, 0, ["pppp", ".pp."], {"p": pele})
    for x, y in ((1, 0), (2, 1), (5, 1), (6, 0)):
        k.ponto("frente", x, y, gola or tom(cor, 0.15))
    return k


def calca(b, c, cor, pele=None, pe="bota", cor_pe=COURO, barra=8):
    """{@code pe}: bota (cano alto com volume), sandalia (pé de fora) ou alpargata."""
    for xx, osso, x in (("pd", "right_leg", -4), ("pe", "left_leg", 0)):
        q = c[xx].pintar(cor, "pano")
        if pe == "bota":
            r = b.caixa(osso, (x, 0, -2), (4, 5, 4), f"bota_{xx}", inflar=0.3).pintar(cor_pe, "couro").linha(0, tom(cor_pe, 0.2)).linha(-1, tom(cor_pe, -0.5))
            b.caixa(osso, (x, 0, -3), (4, 2, 1), f"bico_{xx}", inflar=0.2).pintar(cor_pe, "couro", k=0.05).linha(-1, tom(cor_pe, -0.5))
        else:
            q.pintar(pele, "pele", y0=barra + 1).linha(barra, tom(cor, 0.12)).linha(-1, cor_pe)
            if pe == "sandalia":
                q.coluna("frente", 1, cor_pe, 10, 10), q.coluna("frente", 2, cor_pe, 10, 10), q.linha(10, cor_pe, ("direita", "esquerda", "tras"), passo=2)
            else:
                q.pintar(cor_pe, "pano", y0=10).linha(-1, JUTA)
    return c


def cinto(b, cor, fivela="#D8B45A", y=12):
    q = b.caixa("body", (-4, y, -2), (8, 2, 4), "cinto", inflar=0.5).pintar(cor, "couro")
    q.desenho("frente", 3, 0, ["aa", "aa"], {"a": fivela})
    return q


def avental(b, cor, material="linho", peito=True, ate=6, bolso=None, tira=None, largo=8, estampa=None):
    """O pano da frente mexe quando a pessoa anda."""
    tira = tira or tom(cor, -0.25)
    if peito:
        q = b.caixa("body", (-3, 13, -3), (6, 8, 1), "peitilho").pintar(cor, material).linha(0, tira)
        for x in (-3, 2):
            b.caixa("body", (x, 13, -2), (1, 11, 4), f"alca{x}", inflar=0.35).pintar(tira, "pano")
        if estampa:
            estampa(q)
    f = b.caixa("body", (-4, 12, -2), (8, 1, 4), "amarra", inflar=0.6).pintar(tira, "pano")
    b.caixa("body", (-2, 11, 2), (4, 2, 1), "laco_av").pintar(tira, "pano", k=0.1)
    o = b.osso("avental", "body", (0, 12.5, -2.8))
    q = b.caixa(o, (-largo / 2, ate, -4), (largo, 13 - ate, 1), "avental").pintar(cor, material)
    if estampa:
        estampa(q)
    q.linha(-1, tom(cor, -0.22))
    if bolso:
        r = b.caixa(o, (-2, ate + 2, -5), (4, 3, 1), "bolso").pintar(bolso, material).linha(0, tira)
    b.balanca(o, "x", 1.5, 0.06, passo=-20)
    return q


def saia(b, c, cor, pele, estampa=None, barra=None, material="pano", cor_pe=COURO, ate=2):
    """Saia rodada em dois lances (os ossos saia e saia_barra dobram quando ela senta), com o pé de sandália."""
    for xx in ("pd", "pe"):
        c[xx].pintar(tom(cor, -0.3), "pano", y1=7).pintar(pele, "pele", y0=8).linha(-1, cor_pe)
        c[xx].coluna("frente", 1, cor_pe, 10, 10), c[xx].coluna("frente", 2, cor_pe, 10, 10)
    b.osso("saia", "body", (0, 13, 0))
    s = b.caixa("saia", (-5, 7, -3), (10, 6, 6), "saia").pintar(cor, material)
    b.osso("saia_barra", "saia", (0, 7, 0))
    p = b.caixa("saia_barra", (-6, ate, -4), (12, 7 - ate, 8), "saia_barra").pintar(tom(cor, -0.06), material)
    p.pintar(cor, "liso", "cima"), p.pintar(tom(cor, -0.6), "liso", "baixo")
    if estampa:
        estampa(s), estampa(p)
    if barra:
        p.linha(-1, barra), p.linha(-2, tom(barra, -0.15), passo=2)
    b.balanca("saia_barra", "z", 1.4, 0.04), b.balanca("saia_barra", "x", 1.0, 0.05, 0.7)
    return s, p


def colete(b, cor, material="couro", costura=None, aberto=2):
    q = b.caixa("body", (-4, 12, -2), (8, 12, 4), "colete", inflar=0.42).pintar(cor, material)
    cortar(q, "frente", 4 - aberto, 0, 3 + aberto, 11), cortar(q, "cima", 3, 0, 4, 3), cortar(q, "baixo", 0, 0, 7, 3)
    for x in (3 - aberto, 4 + aberto):
        q.coluna("frente", x, costura or tom(cor, -0.3))
    for lado in ("direita", "esquerda"):  # a cava
        cortar(q, lado, 1, 0, 2, 4)
    q.linha(-1, costura or tom(cor, -0.3), passo=2)
    return q


def colares(b, *cores):
    q = b.caixa("body", (-4, 19, -3), (8, 5, 6), "colares", inflar=0.15)
    for f in FACES:
        w, h = q.medida(f)
        cortar(q, f, 0, 0, w - 1, h - 1)
    for i, cor in enumerate(cores):
        for x, y in ((1, 0), (2, 1), (3, 2), (4, 2), (5, 1), (6, 0)):
            q.ponto("frente", x, y + i, tom(cor, 0.15 if (x + i) % 2 else -0.12))
    return q


def xale(b, cor, franja=None, ponto=None, braco=4):
    """Cobre os ombros e o alto dos braços, fecha em bico na frente e nas costas e termina em franja."""
    for osso, x in (("right_arm", -4 - braco), ("left_arm", 4)):
        m = b.caixa(osso, (x, 18, -2), (braco, 6, 4), f"xale_{osso}", inflar=0.55).pintar(cor, "linho")
        cortar(m, "baixo", 0, 0, braco - 1, 3), cortar(m, "esquerda" if x < 0 else "direita", 0, 0, 3, 5)
        for lado in LADOS:
            for i in range(m.medida(lado)[0]):
                if m.cor(lado, i, 3)[3]:
                    if ponto:
                        m.ponto(lado, i, 1, ponto if i % 2 else cor), m.ponto(lado, i, 3, cor if i % 2 else ponto)
                    m.ponto(lado, i, 4, franja or tom(cor, 0.25)), m.ponto(lado, i, 5, (franja or tom(cor, 0.25)) if i % 2 else None)
    q = b.caixa("body", (-5, 15, -3), (10, 9, 6), "xale", inflar=0.35).pintar(cor, "linho")
    cortar(q, "baixo", 0, 0, 9, 5)
    for lado in ("frente", "tras"):
        for x in range(10):
            fim = 3 + min(x, 9 - x) + (min(x, 9 - x) > 2)
            cortar(q, lado, x, min(8, fim) + 1, x, 8)
            q.ponto(lado, x, min(8, fim), franja or tom(cor, 0.25))
    for lado in ("direita", "esquerda"):
        cortar(q, lado, 0, 4, 5, 8)
        q.linha(3, franja or tom(cor, 0.25), lado)
    cortar(q, "frente", 4, 0, 5, 1), cortar(q, "cima", 3, 1, 6, 5)
    if ponto:  # crochê
        for lado in LADOS:
            w, h = q.medida(lado)
            for y in range(1, h, 2):
                for x in range(y // 2 % 2, w, 2):
                    if q.cor(lado, x, y)[3]:
                        q.ponto(lado, x, y, ponto)
    return q


# ---------------------------------------------------------------- o que se carrega

def folhagem(b, osso, x, y, z, w, h, d, cor, flores=(), sorte=1, nome="mato", caida=False):
    """Um tufo: miolo fechado e panos cruzados de folha solta, com flor na ponta. {@code caida}: pendurado de cabeça para baixo."""
    r = random.Random(sorte)
    q = b.caixa(osso, (x, y, z), (w, h, d), nome).pintar(cor, "cabelo")
    for lado in FACES:
        a, c = q.medida(lado)
        for _ in range(a * c // 3):
            q.ponto(lado, r.randrange(a), r.randrange(c), tom(cor, r.choice((0.22, 0.12, -0.25, -0.4))))
    alto = h + 2
    base = y - 2 if caida else y
    panos = [((x - 1, base, z + d / 2), (w + 2, alto, 0), "frente"), ((x + w / 2, base, z - 1), (0, alto, d + 2), "direita")]
    if d > 4:
        panos += [((x - 1, base, z + 0.5), (w + 2, alto, 0), "frente"), ((x - 1, base, z + d - 0.5), (w + 2, alto, 0), "frente")]
    for i, (o, t, lado) in enumerate(panos):
        p = b.caixa(osso, o, t, f"{nome}{i}")
        a, c = p.medida(lado)
        for f in (lado, "tras" if lado == "frente" else "esquerda"):
            for k in range(a):
                cheio = r.randint(max(1, c - 4), c) if k % 2 == i % 2 else r.randint(max(1, c // 2), max(2, c - 2))
                for j in range(cheio):
                    linha = j if caida else c - 1 - j
                    p.ponto(f, k, linha, tom(cor, r.choice((0.18, 0.05, -0.1, -0.22)) + 0.12 * j / c))
                if flores and r.random() < 0.55:
                    p.ponto(f, k, cheio - 1 if caida else c - cheio, r.choice(flores))
    return q


def maco(b, osso, x, y, z, cor, flor=None, sorte=1, fio="#D9C08A", h=6):
    """Maço de erva pendurado pelo talo."""
    r = random.Random(sorte)
    q = b.caixa(osso, (x, y, z), (3, h, 1), f"maco{x}{z}")
    for lado in ("frente", "tras", "direita", "esquerda"):
        w, a = q.medida(lado)
        for i in range(w):
            for j in range(a):
                if j < 2 and w == 3 and i != 1 or j >= a - r.randint(0, 2):
                    continue
                q.ponto(lado, i, j, tom(cor, r.choice((0.15, 0, -0.12, -0.25))) if j != 1 else fio)
        if flor:
            q.ponto(lado, r.randrange(w), a - 2, flor), q.ponto(lado, r.randrange(w), a - 3, flor)
    return q


def cesto(b, osso, x, y, z, w, h, d, cor="#B9874A", nome="cesto", faixa=None):
    q = b.caixa(osso, (x, y, z), (w, h, d), nome).pintar(cor, "palha")
    for lado in LADOS:
        a, c = q.medida(lado)
        for i in range(a):
            for j in range(c):
                if (i + j) % 4 == 0:
                    q.ponto(lado, i, j, tom(cor, -0.25))
    if faixa:
        q.linha(h // 2, faixa)
    b.caixa(osso, (x, y + h - 1, z), (w, 1, d), f"{nome}_boca", inflar=0.45).pintar(tom(cor, 0.12), "palha").linha(0, tom(cor, -0.2), passo=2)
    return q


def alcas(b, cor, z=-2, d=4, xs=(-3, 2), nome="alca_c"):
    """As duas tiras de quem carrega alguma coisa às costas."""
    for x in xs:
        b.caixa("body", (x, 13, z), (1, 11, d), f"{nome}{x}", inflar=0.5).pintar(cor, "couro")


def garrafa(b, osso, x, y, z, cor="#3E7A4E", nome="garrafa", rolha="#B98A5A"):
    q = b.caixa(osso, (x, y, z), (2, 4, 2), nome).pintar(cor, "metal")
    q.linha(2, "#F2E6C8", ("frente", "tras", "direita", "esquerda"))
    b.caixa(osso, (x + 0.5, y + 4, z + 0.5), (1, 1, 1), f"{nome}_rolha").pintar(rolha, "madeira")
    return q


def pote(b, osso, x, y, z, cor="#B8603A", risco="#F2DDB0", nome="pote", grande=True):
    """Pote de barro: pé, bojo, gargalo e boca. {@code x, z}: o meio."""
    if grande:
        b.caixa(osso, (x - 3, y, z - 3), (6, 1, 6), f"{nome}_pe").pintar(tom(cor, -0.15), "pedra")
        q = b.caixa(osso, (x - 4, y + 1, z - 4), (8, 5, 8), nome).pintar(cor, "pele")
        for lado in LADOS:
            for i in range(8):
                q.ponto(lado, i, 2 if i % 2 else 1, risco), q.ponto(lado, i, 3, tom(cor, -0.35))
        b.caixa(osso, (x - 2, y + 6, z - 2), (4, 1, 4), f"{nome}_colo").pintar(tom(cor, -0.1), "pele")
        b.caixa(osso, (x - 3, y + 7, z - 3), (6, 1, 6), f"{nome}_boca").pintar(tom(cor, 0.1), "pele").pintar("#3A1E14", "liso", "cima", 1, 1, 4, 4)
    else:
        q = b.caixa(osso, (x - 2, y, z - 2), (4, 4, 4), nome).pintar(cor, "pele").linha(1, risco, passo=2)
        b.caixa(osso, (x - 1, y + 4, z - 1), (2, 1, 2), f"{nome}_colo").pintar(tom(cor, -0.1), "pele")
        b.caixa(osso, (x - 1.5, y + 5, z - 1.5), (3, 1, 3), f"{nome}_boca").pintar(tom(cor, 0.12), "pele").pintar("#3A1E14", "liso", "cima", 1, 1, 1, 1)
    return q


def rolo_de_pano(b, osso, x, y, z, h, cor, estampa=None, nome="rolo"):
    """Peça de tecido enrolada, em pé, com a ponta solta."""
    q = b.caixa(osso, (x, y, z), (3, h, 3), nome).pintar(cor, "pano")
    if estampa:
        estampa(q)
    for lado in ("cima", "baixo"):
        q.pintar(tom(cor, 0.12), "liso", lado), q.desenho(lado, 0, 0, ["aaa", "a.a", "aab"], {"a": tom(cor, -0.12), "b": tom(cor, -0.4)}), q.ponto(lado, 1, 1, "#C9A06A")
    q.coluna("frente", 2, tom(cor, -0.35)), q.coluna("tras", 0, tom(cor, -0.3))
    return q


def viola(b, cor="#B5672E", giro=28, z=2.6, nome="viola"):
    """A viola atravessada nas costas, com roseta, cordas e fita no braço."""
    o = b.osso(f"costas_{nome}", "body", (0, 17, z + 1), (0, 0, giro))
    p = b.caixa(o, (-4, 9, z), (8, 6, 2), f"{nome}_bojo").pintar(cor, "madeira").linha(0, tom(cor, -0.4), ("tras",)).linha(-1, tom(cor, -0.4), ("tras",))
    q = b.caixa(o, (-3, 15, z), (6, 4, 2), f"{nome}_cima").pintar(cor, "madeira", k=0.04)
    for l in ("direita", "esquerda"):
        p.pintar(tom(cor, -0.45), "madeira", l), q.pintar(tom(cor, -0.45), "madeira", l)
    p.desenho("tras", 2, 0, [".kk.", "kaak", "kaak", ".kk.", "....", "cccc"], {"k": "#E8C98A", "a": "#2A1610", "c": "#3A2016"})
    b.caixa(o, (-1, 19, z), (2, 9, 1), f"{nome}_braco").pintar("#4A2A1A", "madeira").linha(1, "#D9C08A", ("tras",)).linha(4, "#D9C08A", ("tras",)).linha(7, "#D9C08A", ("tras",))
    b.caixa(o, (-1.5, 28, z), (3, 3, 1), f"{nome}_mao").pintar(tom(cor, -0.2), "madeira").desenho("tras", 0, 0, ["d.d", "...", "d.d"], {"d": "#E8D8B0"})
    for i, f in enumerate(("#D8432E", "#F2B632", "#2E8A6A")):
        t = b.osso(f"{nome}_fita{i}", o, (-1 + i, 28, z + 1))
        b.caixa(t, (-1.5 + i, 22, z + 1), (1, 6, 0), f"{nome}_fita{i}").pintar(f, "pano")
        b.balanca(t, "z", 5, 0.07, i * 1.3, passo=8, vento=6)
    # a correia
    r = b.caixa("body", (-4, 12, -2), (8, 12, 4), f"{nome}_correia", inflar=0.5)
    for f in FACES:
        w, h = r.medida(f)
        cortar(r, f, 0, 0, w - 1, h - 1)
    for y in range(12):
        x = round(y * 7 / 11)
        for i in (0, 1):
            if x + i < 8:
                r.ponto("frente", x + i, y, tom("#8E4A2A", 0.1 if y % 2 else -0.15))
    return o


def toalha(b, cor="#F4F0E4", listra="#4A8EC0", lado=1):
    """Pano no ombro, caído na frente e atrás."""
    x = 1 if lado > 0 else -4
    q = b.caixa("body", (x, 17, -3), (3, 8, 6), "toalha", inflar=0.25).pintar(cor, "linho")
    cortar(q, "baixo", 0, 0, 2, 5), cortar(q, "direita", 0, 1, 5, 7), cortar(q, "esquerda", 0, 1, 5, 7)
    q.linha(-2, listra, ("frente", "tras")), q.linha(-4, listra, ("frente", "tras"))
    return q


# ---------------------------------------------------------------- criança

def crianca(b, pele, cab, olho=CILIO):
    """Corpo de criança: cabeça grande, tronco e perna curtos. Devolve as caixas."""
    c = b.corpo(tronco=(6, 8, 4), braco=(3, 8, 3), perna=(3, 7, 3))
    for x in ("corpo", "bd", "be", "pd", "pe"):
        c[x].pintar(pele, "pele")
    rosto(c["cabeca"], pele, olho=olho, cilio=CILIO, sobrancelha=cab, moca=True, bochecha="#D86A5A")
    return c
