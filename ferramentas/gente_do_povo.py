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

CLARA, MORENA, PARDA, CANELA, NEGRA, RETINTA = "#D8A27C", "#BC8258", "#A8683F", "#8F5836", "#6E4329", "#54341F"
PRETO, CAFE, CASTANHO, RUIVO, GRISALHO, BRANCO, PALHA = "#1C1517", "#33211A", "#5E3B22", "#8E431E", "#9A938A", "#E8E3D6", "#D9B364"
COURO, MADEIRA, JUTA = "#7A4A2A", "#9A6238", "#C9AA74"


# ---------------------------------------------------------------- estampas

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
                    q.ponto(lado, x + i, y + j, tom(cor, k))
            q.ponto(lado, x, y, "#FFE48A")
            i, j = r.choice(((1, 1), (-1, 1), (1, -1), (-1, -1)))
            if 0 <= x + i < w and 0 <= y + j < h:
                q.ponto(lado, x + i, y + j, folha)
    return q


def xadrez(q, cor, lados=LADOS, passo=3):
    n = 0
    for lado in lados:
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(h):
                a, b = (x + n) % passo == 0, y % passo == 0
                if a or b:
                    q.ponto(lado, x, y, tom(cor, 0 if a and b else 0.22))
        n += w
    return q


def listras(q, cor, lados=LADOS, passo=2, deitada=False, k=0.0):
    n = 0
    for lado in lados:
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(h):
                if ((y if deitada else x + n) % passo) == 0:
                    q.ponto(lado, x, y, tom(cor, k - 0.10 * y / max(1, h)))
        n += w
    return q


def bolinhas(q, cor, lados=LADOS):
    for lado in lados:
        w, h = q.medida(lado)
        for y in range(1, h, 2):
            for x in range(1 + (y // 2) % 2 * 2, w, 4):
                q.ponto(lado, x, y, cor)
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
    for i, (o, t) in enumerate((((-6, 28, -4), (12, 7, 10)), ((-5, 34, -3), (10, 2, 8)), ((-5, 25, 0), (10, 4, 6)), ((-5, 28, -5), (10, 5, 2)))):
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
        b.caixa("hat", (-3, alto + 1, 4), (6, 1, 1), "enfeite").pintar(enfeite, "liso")
    return b


def comprido(b, c, cor, ate=20):
    curto(b, c, cor)
    o = b.osso("cabelao", "head", (0, 27, 4))
    q = b.caixa(o, (-4, ate, 3), (8, 28 - ate, 2), "cabelao").pintar(cor, "cabelo")
    q.franja("tras", sorte=4, maximo=2), q.franja("frente", sorte=4, maximo=2)
    b.balanca(o, "x", 2.5, 0.05, passo=10, vento=5)
    return b


def tranca(b, c, cor, fita, lado=1, ate=14):
    curto(b, c, cor)
    o = b.osso("tranca", "head", (3 * lado, 25, 3))
    q = b.caixa(o, (2 * lado - 1, ate, 2), (2, 25 - ate, 2), "tranca").pintar(cor, "cabelo")
    for l in LADOS:
        for y in range(25 - ate):
            q.ponto(l, (y // 2) % 2, y, tom(cor, 0.18 if y % 2 else -0.25))
    q.linha(-3, fita).linha(-4, tom(fita, -0.2))
    b.balanca(o, "x", 3, 0.05, passo=10, vento=5), b.balanca(o, "z", 2, 0.06)
    return b


def bigode(b, cor, pontas=0, y=25):
    q = b.caixa("head", (-2, y, -5), (4, 1, 1), "bigode").pintar(cor, "cabelo")
    if pontas:
        for s in (-1, 1):
            b.caixa("head", (2 if s > 0 else -3, y + (pontas > 1), -5), (1, 1, 1), f"bigode{s}").pintar(cor, "cabelo", k=0.08)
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
    q = b.caixa("hat", (-5, 28, -5), (10, 4, 10), "turbante").pintar(cor, "pano")
    q2 = b.caixa("hat", (-4, 32, -4), (8, 3, 8), "turbante2").pintar(cor, "pano", k=0.05)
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


# ---------------------------------------------------------------- os ofícios

def bodega(v):
    """Secos e molhados: suspensório, lápis na orelha, a caderneta do fiado e um molho de chaves."""
    b = Boneco(f"bodega_{v}")
    c = b.corpo()
    if v == 0:
        pele, cab = PARDA, GRISALHO
        rosto(c["cabeca"], pele, sobrancelha=cab, idade=1, bochecha="#C4583A")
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
    lado = -1 if v == 0 else 1
    b.caixa("head", (4.2 if lado > 0 else -5.2, 28, -5), (1, 1, 6), "lapis", giro=(10, 0, 0)).pintar("#F2B632", "liso").pintar("#3A2A20", "liso", "frente").pintar("#E88A8A", "liso", "tras")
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
    # o tabuleiro, com quitute de verdade em cima
    b.caixa("hat", (-7, 36, -7), (14, 1, 14), "tabuleiro").pintar(MADEIRA, "madeira").linha(0, tom(MADEIRA, -0.35))
    for i, (o, t) in enumerate((((-7, 37, -7), (14, 1, 1)), ((-7, 37, 6), (14, 1, 1)), ((-7, 37, -6), (1, 1, 12)), ((6, 37, -6), (1, 1, 12)))):
        b.caixa("hat", o, t, f"beira{i}").pintar(tom(MADEIRA, 0.1), "madeira")
    r = random.Random(3 + v)
    for i, (x, z) in enumerate(((-5, -5), (-2, -5), (1, -5), (4, -5), (-5, -1), (3, -1), (-5, 3), (-2, 3), (1, 3), (4, 3))):
        cor = ("#E0912E", "#F6F0E2", "#EFA9B4", "#F0BE58")[(i + v) % 4]
        q = b.caixa("hat", (x - 0.5, 37, z - 0.5), (2, 2, 2), f"quitute{i}", giro=(0, r.randrange(0, 60), 0)).pintar(cor, "pele")
        q.pintar(tom(cor, 0.25), "pele", "cima")
    q = b.caixa("hat", (-2, 37, -2), (4, 3, 4), "bolo").pintar("#F3C23E", "palha").pintar("#FFF6D0", "liso", "cima")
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
        pele = MORENA
        rosto(c["cabeca"], pele, sobrancelha=RUIVO, bochecha="#D86A4A")
        curto(b, c, RUIVO)
        q = b.caixa("head", (-4, 24, -4), (8, 2, 8), "barbinha", inflar=0.2).pintar(RUIVO, "cabelo")
        cortar(q, "cima", 0, 0, 7, 7), cortar(q, "tras", 0, 0, 7, 1), cortar(q, "frente", 1, 0, 6, 0), cortar(q, "direita", 0, 0, 4, 1), cortar(q, "esquerda", 3, 0, 7, 1)
        camisa(b, c, "#E9DFC8", pele)
        xadrez(c["corpo"], "#C8503A"), [xadrez(c[x], "#C8503A") for x in ()]
        jeans = "#3E5E8C"
    else:
        pele = CANELA
        rosto(c["cabeca"], pele, sobrancelha=CAFE, moca=True, bochecha="#C4583A")
        tranca(b, c, CAFE, "#F2B632", -1)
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
    q = b.caixa("body", (-4, 12, 2), (8, 9, 5), "costas_").pintar(JUTA, "linho") if False else None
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
    pele = (NEGRA, PARDA)[v]
    if v == 0:
        rosto(c["cabeca"], pele, sobrancelha=PRETO, bravo=1)
        raiz(c, PRETO, 0, 2, 4)
        barba(b, PRETO, 2)
    else:
        rosto(c["cabeca"], pele, sobrancelha=CASTANHO, moca=True, bochecha="#C4583A")
        coque(b, c, CASTANHO, "#E8B23C")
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


POVO = {"bodega": bodega, "quitutes": quitutes, "racao": racao, "ferraria": ferraria}

if __name__ == "__main__":
    a = sys.argv[1:]
    pasta = None
    if "--ver" in a:
        i = a.index("--ver")
        pasta = Path(a[i + 1])
        del a[i:i + 2]
    for nome in a or POVO:
        for v in (0, 1):
            b = POVO[nome](v)
            if pasta:
                b.ver(pasta / f"{nome}_{v}.png")
            else:
                b.salvar("povo")
            print(nome, v, sum(len(o["cubes"]) for o in b.ossos.values()), "caixas")
