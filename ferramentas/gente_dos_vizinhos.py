"""Doze vizinhos das vilas, além dos seis de gente_do_povo.py: numa vila de até dezoito moradores ninguém é igual a ninguém.

Quem desenha e grava é gente_do_povo.py ({@code python ferramentas/gente_do_povo.py --ver pasta morador}).
"""
import random

from gente import FACES, LADOS, rosto, tom
from gente_roupas import *

PRATA = "#7E766C"


# ---------------------------------------------------------------- os doze

def vovo(b):
    """De boina e colete de lã, com a bengala que tem cabeça de galo."""
    c = b.corpo()
    pele = ROSADA
    rosto(c["cabeca"], pele, olho=OLHO_CINZA, sobrancelha=PRATA, idade=2, bochecha="#E07A6A")
    raiz(c, BRANCO, 0, 4), barba(b, BRANCO, 1), boina(b, "#5E6E4A"), oculos(b, "#4A3A30")
    camisa(b, c, "#F0E8D6", pele, "linho", "longa", "#C8B890")
    for x in ("bd", "be"):
        c[x].pintar(pele, "pele", y0=10)
    la = "#8E3A32"
    q = colete(b, la, "linho", "#E8C88A", aberto=1)
    for lado in LADOS:  # losangos de tricô
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(1, h - 1):
                if q.cor(lado, x, y)[3] and (x + y) % 4 == 0 or (x - y) % 4 == 0 and q.cor(lado, x, y)[3]:
                    q.ponto(lado, x, y, "#C8713A")
    c["corpo"].desenho("frente", 3, 1, ["aa", "aa", "aa", ".a"], {"a": "#2E5A6E"})
    calca(b, c, "#6E5E4A", cor_pe="#4A3226")
    b.caixa("right_arm", (-6.5, 0, -3), (1, 13, 1), "bengala").pintar(MADEIRA, "madeira").linha(-1, "#3A2A20")
    b.caixa("right_arm", (-6.5, 13, -4), (1, 2, 3), "bengala_c").pintar("#E8B23C", "metal").ponto("direita", 2, 0, "#2A1A12").ponto("esquerda", 0, 0, "#2A1A12")
    b.caixa("right_arm", (-6.5, 15, -3.6), (1, 1, 2), "bengala_crista").pintar("#D8432E", "liso")
    b.caixa("right_arm", (-6.5, 13.4, -4.8), (1, 1, 1), "bengala_bico", inflar=-0.2).pintar("#F0912E", "liso")


def professora(b):
    """De black power e óculos, com os livros da turma amarrados na cinta."""
    c = b.corpo(fino=True)
    pele = NEGRA
    rosto(c["cabeca"], pele, sobrancelha=PRETO, moca=True, bochecha="#A8483A", boca="#A03A42")
    black_power(b, c, PRETO)
    q = b.caixa("hat", (-6, 30, -5), (12, 2, 11), "faixa", inflar=0.25).pintar("#F2B632", "pano").linha(1, "#D8583A", passo=2)
    cortar(q, "cima", 0, 0, 11, 10), cortar(q, "baixo", 0, 0, 11, 10)
    oculos(b, "#E8B23C")
    camisa(b, c, "#F6F0E2", pele, manga="curta", gola="#D8583A")
    c["corpo"].desenho("frente", 3, 2, [".a", "aa", ".a"], {"a": "#D8583A"})
    saia(b, c, "#2E6E9A", pele, estampa=lambda q: xadrez(q, "#5E9AC0", passo=4), barra="#F2C84A", cor_pe="#7A2A34")
    cinto(b, "#7A2A34")
    o = b.osso("livros", "left_arm", (5.5, 13, 0))
    for i, (cor, d) in enumerate((("#C83A3A", 6), ("#3E8A5A", 5), ("#E09A2E", 6))):
        q = b.caixa(o, (4 + (i == 1) * 0.3, 5 + 2 * i, -d / 2), (3, 2, d), f"livro{i}").pintar("#F2E6C8", "linho")
        for lado in ("cima", "baixo", "esquerda"):
            q.pintar(cor, "couro", lado)
        q.linha(0, cor).linha(-1, cor) if i != 1 else q.linha(0, cor)
        q.ponto("esquerda", d // 2, 0, "#F6E0A0")
    q = b.caixa(o, (4, 5, -1), (3, 7, 2), "cinta_livros", inflar=0.35).pintar("#7A4A2A", "couro")
    b.balanca(o, "x", 4, 0.08, passo=10)


def carteiro(b):
    """De quepe e bolsa a tiracolo, com as cartas de todo mundo."""
    c = b.corpo()
    pele = PORCELANA
    rosto(c["cabeca"], pele, olho=OLHO_AZUL, sobrancelha=tom(LOIRO, -0.35), bochecha="#D8583A")
    curto(b, c, LOIRO)
    verde = "#3E7A6A"
    q = b.caixa("hat", (-4, 30, -4), (8, 3, 8), "quepe", inflar=0.7).pintar(verde, "pano").linha(-1, "#F2C84A").linha(-2, tom(verde, -0.35))
    b.caixa("hat", (-5, 33, -5), (10, 1, 10), "quepe_topo", inflar=0.2).pintar(verde, "pano", k=0.08)
    b.caixa("hat", (-4, 30, -7.4), (8, 1, 3), "pala", giro=(10, 0, 0), pivo=(0, 30, -4.4)).pintar("#2A2A34", "couro")
    q.desenho("frente", 3, 0, ["ff", "ff"], {"f": "#F2C84A"}), q.ponto("frente", 3, 0, "#FFF0B0")
    camisa(b, c, "#E8DCB4", pele, manga="curta", gola=verde)
    c["corpo"].desenho("frente", 3, 1, ["aa", "aa", "aa", ".a"], {"a": "#C8402E"})
    c["corpo"].desenho("frente", 5, 4, ["bb", "bb"], {"b": "#D0C090"})
    calca(b, c, verde, cor_pe="#3A2A24"), cinto(b, "#3A2A24")
    for x in ("pd", "pe"):
        c[x].coluna("direita" if x == "pd" else "esquerda", 2, "#F2C84A", 0, 6)
    # a bolsa: a tira cruza o peito e as costas, e as cartas aparecem na boca dela
    tira = "#7A4426"
    t = b.caixa("body", (-4, 12, -2), (8, 12, 4), "tiracolo", inflar=0.55)
    for y in range(12):
        x = round(y * 6 / 11)
        for i in (0, 1):
            t.ponto("frente", x + i, y, tom(tira, 0.1 if y % 2 else -0.12)), t.ponto("tras", 7 - x - i, y, tom(tira, 0.1 if y % 2 else -0.12))
    o = b.osso("bolsa", "body", (3.5, 13, -4))
    lona = "#D8B878"
    q = b.caixa(o, (0, 7, -6), (7, 6, 3), "bolsa").pintar(lona, "linho").linha(-1, tom(lona, -0.35))
    q.pintar(tira, "couro", "frente", 0, 0, 6, 2).desenho("frente", 3, 2, ["a", "a"], {"a": "#F2C84A"})
    for i, (x, z, a, cor, selo) in enumerate(((0.6, -5.6, 3, "#F6F0E2", "#D8432E"), (2.8, -4.6, 4, "#F2D9A0", "#2E7AB8"), (3.6, -3.7, 3, "#F6F0E2", "#3E8A5A"))):
        q = b.caixa(o, (x, 12, z), (3, a, 0), f"carta{i}", giro=(0, 0, 9 - 9 * i)).pintar(cor, "liso").ponto("frente", 2, 0, selo)
        q.desenho("frente", 0, 1, ["l.", "ll"], {"l": tom(cor, -0.22)})
    b.balanca(o, "x", 2, 0.07, passo=-8)


def jardineira(b):
    """De macacão, galocha amarela, chapéu florido e regador de cobre."""
    c = b.corpo(fino=True)
    pele = PORCELANA
    rosto(c["cabeca"], pele, olho=OLHO_VERDE, cilio=CILIO, sobrancelha=ACOBREADO, moca=True, bochecha="#E8705A")
    for x, y in ((0, 5), (3, 5), (5, 6), (7, 5)):  # sarda
        c["cabeca"].ponto("frente", x, y, tom(pele, -0.18))
    tranca(b, c, ACOBREADO, "#3E8E4A", 1, 15)
    chapeu_de_palha(b, "#E8C878", "#3E8E4A", aba=14, copa=3)
    r = random.Random(4)
    for i, (x, z) in enumerate(((-5.4, -5.6), (-2.6, -5.9), (0.4, -5.7), (3.4, -5.4), (4.4, -1.6), (4.6, 1.8), (-5.8, -2.2), (-6, 1.4))):
        cor = ("#E8505A", "#F6F0E2", "#F2B632", "#C86AB8")[i % 4]
        q = b.caixa("hat", (x, 31, z), (2, 2, 2), f"flor{i}", giro=(0, r.randrange(-20, 20), 0)).pintar(cor, "pena")
        for lado in FACES:
            q.ponto(lado, 0, 1, "#FFE48A") if i % 2 else q.ponto(lado, 1, 0, tom(cor, 0.4))
    camisa(b, c, "#F2EAD6", pele)
    listras(c["corpo"], "#8EC0C8", passo=3)
    brim = "#4E7A8E"
    calca(b, c, brim, cor_pe="#F0B02E")
    q = b.caixa("body", (-3, 12, -3), (6, 8, 1), "peitilho").pintar(brim, "pano").linha(0, tom(brim, 0.25), passo=2)
    q.desenho("frente", 1, 2, ["bbbb", "bbbb", "bbbb"], {"b": tom(brim, 0.14)}), q.desenho("frente", 2, 1, ["g.", "gg"], {"g": "#4E9A4E"}), q.ponto("frente", 2, 0, "#E8505A")
    b.caixa("body", (-4, 12, -2), (8, 5, 4), "cos", inflar=0.35).pintar(brim, "pano").linha(0, tom(brim, 0.2), passo=2)
    for x in (-3, 2):
        b.caixa("body", (x, 12, -2), (1, 12, 4), f"alca{x}", inflar=0.45).pintar(brim, "pano", k=0.08).ponto("frente", 0, 4, "#E8B23C")
    for osso, x in (("right_arm", -7), ("left_arm", 4)):
        b.caixa(osso, (x, 12, -2), (3, 3, 4), f"luva{x}", inflar=0.3).pintar("#C8713A", "couro").linha(0, "#F2DDB0")
    o = b.osso("regador", "right_arm", (-5.5, 12.5, 0))
    cobre = "#C8743E"
    b.caixa(o, (-7.5, 5, -2), (4, 5, 4), "regador").pintar(cobre, "metal").linha(1, tom(cobre, 0.3)).pintar("#2E5A7A", "liso", "cima", 1, 1, 2, 2)
    b.caixa(o, (-6, 6, -6), (1, 1, 5), "regador_bico", giro=(-32, 0, 0), pivo=(-5.5, 6.5, -2)).pintar(cobre, "metal")
    b.caixa(o, (-6.5, 9.2, -6.6), (2, 2, 1), "regador_crivo", giro=(-32, 0, 0)).pintar(tom(cobre, 0.15), "metal").desenho("frente", 0, 0, ["k.", ".k"], {"k": "#4A2416"})
    q = b.caixa(o, (-5.5, 10, -2), (0, 3, 4), "regador_alca")
    for l in ("direita", "esquerda"):
        q.desenho(l, 0, 0, ["cccc", "c..c", "c..c"], {"c": tom(cobre, -0.12)})
    b.balanca(o, "x", 3, 0.07, passo=8)


def menino(b):
    """De boné para trás, com a camisa 7 e a bola na rede."""
    pele = RETINTA
    c = crianca(b, pele, PRETO)
    t = b.topo
    raiz(c, PRETO, 1, 3)
    azul, creme = "#2E7A9A", "#F6F0E2"
    q = b.caixa("hat", (-4, t + 5, -4), (8, 3, 8), "bone", inflar=0.5).pintar(azul, "pano").linha(-1, tom(azul, -0.3))
    cortar(q, "baixo", 0, 0, 7, 7)
    q.desenho("frente", 2, 1, [".cc.", "c..c"], {"c": pele}), q.coluna("cima", 3, tom(azul, 0.18)), q.coluna("cima", 4, tom(azul, 0.18))
    b.caixa("hat", (-3, t + 5, 4), (6, 1, 3), "bone_aba", giro=(-10, 0, 0), pivo=(0, t + 5, 4)).pintar(tom(azul, -0.2), "pano")
    verm = "#D8432E"
    c["corpo"].pintar(verm, "linho")
    q = b.caixa("body", (-3, 7, -2), (6, 8, 4), "camiseta", inflar=0.3).pintar(verm, "linho")
    listras(q, creme, passo=3), cortar(q, "baixo", 0, 0, 5, 3)
    q.pintar(creme, "linho", "tras", 1, 2, 4, 6), q.desenho("tras", 1, 2, ["7777", "...7", "..7.", "..7.", "..7."], {"7": "#2A2430"})
    for osso, x in (("right_arm", -6), ("left_arm", 3)):
        b.caixa(osso, (x, 11, -1.5), (3, 4, 3), f"manga{osso}", inflar=0.35).pintar(verm, "linho").linha(-1, creme)
    for x in ("pd", "pe"):
        c[x].pintar("#26304A", "pano", y1=3).linha(3, creme).linha(-1, "#2A2430").linha(-2, "#F2B632")
    c["pe"].desenho("frente", 0, 4, ["cc"], {"c": "#F2D9B0"})  # o curativo do joelho
    # a bola, na rede
    o = b.osso("costas_bola", "body", (0, 14, 2))
    couro = "#C27A3E"
    for i, (og, tm) in enumerate((((-2, 6, 2.6), (4, 4, 4)), ((-2.5, 6.5, 3.1), (5, 3, 3)), ((-1.5, 5.5, 3.1), (3, 5, 3)), ((-1.5, 6.5, 2.1), (3, 3, 5)))):
        q = b.caixa(o, og, tm, f"bola{i}").pintar(couro, "pele")
        for lado, costura in (("frente", ["...", "sss", "..."]), ("tras", ["...", "sss", "..."]), ("direita", [".s.", ".s.", ".s."]), ("esquerda", [".s.", ".s.", ".s."]),
                              ("cima", ["...", "sss", "..."]), ("baixo", ["...", "sss", "..."])):
            if i and q.medida(lado) == (3, 3):  # os gomos de couro
                q.desenho(lado, 0, 0, costura, {"s": tom(couro, -0.45)})
    q = b.caixa(o, (-1, 11, 3.4), (2, 4, 0), "rede").desenho("frente", 0, 0, ["rr", "rr", "r.", ".r"], {"r": "#E2C68A"})
    q = b.caixa("body", (-3, 7, -2), (6, 8, 4), "cordao", inflar=0.45)
    for y in range(8):
        x = min(5, round(y * 5 / 7))
        q.ponto("frente", x, y, "#E2C68A"), q.ponto("tras", 5 - x, y, "#E2C68A")
    b.balanca(o, "x", 4, 0.08, passo=12)


def rendeira(b):
    """De vestido de renda, com a almofada de bilro no colo."""
    c = b.corpo(fino=True)
    pele = AREIA
    rosto(c["cabeca"], pele, olho=OLHO_PRETO, sobrancelha=GRISALHO, idade=1, moca=True, bochecha="#C8583A")
    coque(b, c, GRISALHO, alto=29)
    for i, (x, cor) in enumerate(((2.2, "#D8432E"), (3.4, "#F2B632"))):
        b.caixa("hat", (x, 29.4 - i, 3.4), (2, 2, 2), f"flor{i}").pintar(cor, "pena").ponto("tras", 0, 0, "#FFE48A")
    creme, azul = "#F6EEDC", "#5E9AA8"
    camisa(b, c, azul, pele, "pano", "dobrada", creme)

    def renda(q, y0=0, y1=99):
        for lado in LADOS:
            w, h = q.medida(lado)
            for x in range(w):
                for y in range(max(0, y0), min(h, y1 + 1)):
                    q.ponto(lado, x, y, tom(creme, -0.2) if (x + y) % 2 and y % 3 != 2 else creme)
        return q

    gola = b.caixa("body", (-4, 19, -2), (8, 5, 4), "gola", inflar=0.45)
    renda(gola)
    for lado in LADOS:
        for x in range(gola.medida(lado)[0]):
            if x % 2:
                gola.ponto(lado, x, 4, None)
    gola.pintar(creme, "linho", "cima"), cortar(gola, "cima", 2, 0, 5, 3), gola.desenho("frente", 2, 0, ["pppp", ".pp."], {"p": pele})
    s, p = saia(b, c, azul, pele, barra=creme, cor_pe="#6A4A30")
    renda(p, 2, 4), renda(s, 5, 5)
    colares(b, "#D8432E")
    # a almofada, com o papelão, a renda começada e os bilros
    o = b.osso("avental", "body", (0, 13, -4))
    q = b.caixa(o, (-4, 9, -7.2), (8, 4, 4), "almofada").pintar("#B8443A", "pano")
    chita(q, ("#F2B632", "#F6EEDC"), semente=6, cada=12)
    q.pintar("#7A2A2A", "pano", ("direita", "esquerda"))
    q = b.caixa(o, (-2, 9, -7.2), (4, 4, 4), "papelao", inflar=0.2).pintar("#E8C88A", "palha")
    cortar(q, "direita", 0, 0, 3, 3), cortar(q, "esquerda", 0, 0, 3, 3), cortar(q, "tras", 0, 0, 3, 3), cortar(q, "baixo", 0, 0, 3, 3)
    q.pintar(creme, "linho", "cima", 1, 0, 2, 2), q.ponto("cima", 0, 3, "#D8432E"), q.ponto("cima", 3, 3, "#2E7AB8")
    for i in range(4):
        t = b.osso(f"bilro{i}", o, (-1.5 + i, 10, -7.6))
        r = b.caixa(t, (-2 + i, 5 + i % 2, -7.8), (1, 5 - i % 2, 0), f"bilro{i}")
        for y in range(5 - i % 2):
            r.ponto("frente", 0, y, creme if y < 3 - i % 2 else ("#9A6238" if y < 4 - i % 2 else "#D8A05A"))
        b.balanca(t, "z", 5, 0.09, i * 1.4, passo=8)
    b.balanca(o, "x", 1, 0.05, passo=-8)


def sanfoneiro(b):
    """De chapéu de feltro e sanfona no peito."""
    c = b.corpo()
    pele = PARDA
    rosto(c["cabeca"], pele, sobrancelha=PRETO, bochecha="#C8583A")
    curto(b, c, PRETO), bigode(b, PRETO, 2)
    feltro = "#4A3428"
    q = b.caixa("hat", (-6, 30, -6), (12, 1, 12), "aba").pintar(feltro, "pano").linha(0, tom(feltro, 0.2)).pintar(tom(feltro, -0.4), "pano", "baixo")
    q = b.caixa("hat", (-4, 31, -4), (8, 4, 8), "copa", inflar=0.15).pintar(feltro, "pano").linha(-1, "#F2B632").linha(-2, tom("#F2B632", -0.2))
    q.pintar(tom(feltro, -0.35), "pano", "cima", 3, 1, 4, 6)
    p = b.osso("pluma", "hat", (4.6, 32, 0), (-18, 0, 0))
    b.caixa(p, (4.6, 32, -1), (0, 6, 2), "pluma").pintar("#D8432E", "pena").ponto("direita", 0, 0, None).ponto("esquerda", 1, 0, None)
    camisa(b, c, "#F2E2C0", pele)
    listras(c["corpo"], "#D8A05A", passo=4)
    calca(b, c, "#3E3A52", cor_pe="#5E3420"), cinto(b, "#5E3420")
    q = b.caixa("body", (-4, 21, -3), (8, 3, 6), "lenco_p", inflar=0.2).pintar("#D8432E", "pano").linha(1, "#F2D9A0", passo=3)
    q.desenho("frente", 0, 2, ["_...___"], {})
    o = b.osso("sanfona", "body", (0, 17, -3), (-4, 0, 0))
    laca = "#B8242E"
    for x in (-6, 3):
        q = b.caixa(o, (x, 12, -7), (3, 9, 4), f"caixa{x}").pintar(laca, "metal").linha(0, "#E8C05A").linha(-1, "#E8C05A")
        q.pintar("#F6F0E2", "liso", "frente", 0, 1, 2, 7) if x < 0 else q.pintar(tom(laca, -0.15), "metal", "frente", 0, 1, 2, 7)
        for y in range(1, 8):
            if x < 0:
                q.ponto("frente", 0 if y % 3 else 2, y, "#1E1A22" if y % 3 else "#D8D0C0")
            else:
                [q.ponto("frente", i, y, "#F6E8C8") for i in range(3) if (i + y) % 2 == 0]
    q = b.caixa(o, (-3, 13, -6.5), (6, 7, 3), "fole").pintar("#2E2630", "pano")
    for lado in ("frente", "cima", "baixo"):
        for x in range(0, 6, 2):
            q.coluna(lado, x, "#D8B25A", k=0.05)
    for x in (-3, 2):
        b.caixa("body", (x, 14, -2), (1, 10, 4), f"alca_s{x}", inflar=0.5).pintar("#2A2026", "couro")
    b.balanca(o, "z", 2.5, 0.09), b.balanca(o, "y", 3, 0.07, 1)


def vaqueira(b):
    """De chapéu e perneira de couro, com o berrante às costas."""
    c = b.corpo(fino=True)
    pele = MORENA
    rosto(c["cabeca"], pele, sobrancelha=PRETO, moca=True, bochecha="#D8583A")
    curto(b, c, PRETO)
    for lado in (-1, 1):
        tranca(b, c, PRETO, "#2E9A9A", lado, 16, -3.4, cabelo=False)
    chapeu_de_couro(b, "#6E4226", "#F2D9A0")
    camisa(b, c, "#D8E0D0", pele)
    xadrez(c["corpo"], "#3E8A8A")
    colete(b, "#8E5430", "couro", "#F2D9A0", aberto=2).desenho("tras", 1, 2, ["a....a", ".a..a.", "..aa..", ".a..a.", "a....a"], {"a": "#F2D9A0"})
    calca(b, c, "#46607E", cor_pe="#5E3420"), cinto(b, "#4A2A1A", "#E8E2D0")
    for osso, x in (("right_leg", -4), ("left_leg", 0)):  # a perneira, com a franja de fora
        q = b.caixa(osso, (x, 4, -2), (4, 8, 4), f"perneira{x}", inflar=0.25).pintar("#8E5430", "couro")
        cortar(q, "tras", 0, 0, 3, 7), cortar(q, "cima", 0, 0, 3, 3), cortar(q, "baixo", 0, 0, 3, 3)
        q.coluna("direita" if x < 0 else "esquerda", 2, "#F2D9A0"), q.linha(0, tom("#8E5430", 0.25))
    q = b.caixa("body", (-4, 21, -3), (8, 3, 6), "lenco_p", inflar=0.2).pintar("#D8432E", "pano").linha(1, "#F2D9A0", passo=3)
    q.desenho("frente", 0, 2, ["_...___"], {})
    # o berrante
    o = b.osso("costas_berrante", "body", (0, 18, 3), (0, 0, 24))
    chifre = "#D8C49A"
    b.caixa(o, (-6, 15, 2.6), (5, 3, 3), "berrante_boca").pintar(chifre, "madeira").pintar("#3A2A20", "liso", "direita").linha(0, "#7A5A3A", passo=2)
    b.caixa(o, (-1, 15.4, 2.8), (4, 2, 2), "berrante_meio", giro=(0, 0, 10), pivo=(-1, 16, 3.8)).pintar(tom(chifre, -0.15), "madeira")
    b.caixa(o, (2.6, 16.4, 3.2), (4, 1, 1), "berrante_ponta", giro=(0, 0, 26), pivo=(2.6, 16.6, 3.6)).pintar("#5E4230", "madeira")
    for i in range(3):
        b.caixa(o, (-4 + i * 1.4, 11 + i % 2, 5.7), (1, 4 - i % 2, 0), f"fita{i}").pintar(("#D8432E", "#F2B632", "#2E9A9A")[i], "pano")


def menina(b):
    """De laço grande e avental, com a cestinha de ovos."""
    pele = ROSADA
    c = crianca(b, pele, MEL, OLHO_VERDE)
    t = b.topo
    raiz(c, MEL, 1, 5)
    q = b.caixa("hat", (-4, t + 4, -4), (8, 4, 8), "cabelo", inflar=0.45).pintar(MEL, "cabelo")
    cortar(q, "frente", 1, 2, 6, 3), cortar(q, "baixo", 0, 0, 7, 7), cortar(q, "direita", 6, 3, 7, 3), cortar(q, "esquerda", 0, 3, 1, 3)
    o = b.osso("cabelao", "head", (0, t + 5, 4))
    b.caixa(o, (-4, t - 3, 3), (8, 8, 2), "cabelao").pintar(MEL, "cabelo").franja("tras", sorte=6, maximo=2)
    b.balanca(o, "x", 3, 0.06, passo=12, vento=6)
    verm = "#D8432E"
    for s in (-1, 1):
        b.caixa("hat", (0.5 if s > 0 else -4.5, t + 7.6, -1), (4, 3, 2), f"laco{s}", giro=(0, 0, 16 * s), pivo=(0, t + 8, 0)).pintar(verm, "pano").linha(0, tom(verm, 0.25))
    b.caixa("hat", (-1, t + 8, -1), (2, 2, 2), "laco_no", inflar=0.1).pintar(tom(verm, -0.2), "pano")
    rosa = "#F0B8A8"
    c["corpo"].pintar(rosa, "linho"), c["corpo"].desenho("frente", 2, 0, ["pp"], {"p": pele})
    for osso, x in (("right_arm", -6), ("left_arm", 3)):
        b.caixa(osso, (x, 12, -1.5), (3, 3, 3), f"manga{osso}", inflar=0.45).pintar(rosa, "linho").linha(-1, "#F6F0E2")
    b.osso("saia", "body", (0, 10, 0))
    s = b.caixa("saia", (-4, 7, -2), (8, 3, 4), "saia", inflar=0.3).pintar(rosa, "linho")
    b.osso("saia_barra", "saia", (0, 7, 0))
    p = b.caixa("saia_barra", (-5, 3, -3), (10, 4, 6), "saia_barra").pintar(rosa, "linho").linha(-1, "#F6F0E2").linha(-2, verm, passo=2)
    bolinhas(s, "#D8705A"), bolinhas(p, "#D8705A"), p.pintar(tom(rosa, -0.6), "liso", "baixo")
    b.balanca("saia_barra", "z", 1.6, 0.05)
    f = b.osso("avental", "body", (0, 10.5, -2.6))
    b.caixa(f, (-3, 4, -3.6), (6, 7, 1), "avental").pintar("#F6F0E2", "linho").linha(-1, "#8EC0C8").desenho("frente", 2, 3, ["bb", "bb"], {"b": "#8EC0C8"})
    b.balanca(f, "x", 1.5, 0.06, passo=-16)
    b.caixa("body", (-3, 10, -2), (6, 1, 4), "amarra", inflar=0.45).pintar("#8EC0C8", "pano")
    for x in ("pd", "pe"):
        c[x].linha(-1, "#7A2A34").linha(-2, "#7A2A34").linha(-3, "#F6F0E2")
    g = b.osso("cestinha", "right_arm", (-4.5, 8, 0))
    cesto(b, g, -7, 2, -3, 5, 3, 6, nome="cestinha", faixa="#8E4A2A")
    for i, (x, z, cor) in enumerate(((-6.6, -2.4, "#F2E2C8"), (-4.6, -1, "#8EC0C8"), (-6.4, 0.6, "#E8B06A"))):
        q = b.caixa(g, (x, 4, z), (2, 3, 2), f"ovo{i}", giro=(8 * i - 8, 0, 12 - 12 * i)).pintar(cor, "pele").ponto("frente", 0, 1, tom(cor, -0.3)).ponto("direita", 1, 2, tom(cor, -0.3))
    q = b.caixa(g, (-4.5, 5, -3), (0, 4, 6), "cestinha_alca")
    for l in ("direita", "esquerda"):
        q.desenho(l, 0, 0, [".cccc.", "c....c", "c....c", "c....c"], {"c": "#8E5A34"})
    b.balanca(g, "x", 4, 0.08, passo=9)


def lata_dagua(b):
    """Com a lata d'água na cabeça e a calça arregaçada."""
    c = b.corpo()
    pele = COBRE
    rosto(c["cabeca"], pele, olho=OLHO_MEL, sobrancelha=PRETO, bochecha="#B8503A")
    curto(b, c, PRETO)
    b.caixa("hat", (-3, 32.4, -3), (6, 1, 6), "rodilha", inflar=0.4).pintar("#D8583A", "pano").linha(0, "#F2DDB0", passo=2)
    lata = "#A8B4BC"
    q = b.caixa("hat", (-4, 34, -4), (8, 8, 8), "lata").pintar(lata, "metal").linha(0, tom(lata, 0.3)).linha(1, tom(lata, -0.3)).linha(-1, tom(lata, -0.35))
    q.pintar("#3E8AB8", "liso", "cima", 1, 1, 6, 6), q.ponto("cima", 2, 2, "#BFE4F2"), q.ponto("cima", 3, 2, "#BFE4F2"), q.ponto("cima", 5, 5, "#7AC0DE")
    for lado in LADOS:  # o rótulo gasto e a ferrugem
        q.pintar("#E0A030" if lado in ("frente", "tras") else "#C8502E", "liso", lado, 1, 3, 6, 5)
        q.desenho(lado, 1, 3, ["r....r", "......", "..r..."], {"r": tom(lata, -0.1)})
    q.desenho("frente", 3, 3, ["gg", "gg", "gg"], {"g": "#C8402E"}), q.ponto("frente", 0, 6, "#A85A34"), q.ponto("esquerda", 6, 6, "#A85A34"), q.ponto("tras", 2, 7, "#A85A34")
    b.caixa("hat", (-4, 42, -0.5), (8, 1, 1), "lata_pau").pintar(MADEIRA, "madeira")
    # camiseta sem manga
    c["corpo"].pintar("#F0E8D8", "linho")
    listras(c["corpo"], "#5E9A7A", deitada=True, passo=4), c["corpo"].desenho("frente", 1, 0, ["pppppp", ".pppp."], {"p": pele}), c["corpo"].desenho("tras", 2, 0, ["pppp"], {"p": pele})
    for x in ("bd", "be"):
        c[x].pintar(pele, "pele")
    toalha(b, "#F2D58A", "#C8762A", 1)
    calca(b, c, "#7A6A8E", pele, "sandalia", "#5E3A24", 6)
    for osso, x in (("right_leg", -4), ("left_leg", 0)):
        b.caixa(osso, (x, 5, -2), (4, 2, 4), f"dobra{x}", inflar=0.3).pintar("#9484A8", "pano").linha(-1, tom("#7A6A8E", -0.2))
    cinto(b, "#8E6A44", "#8E6A44")  # de corda
    # a caneca na cintura
    o = b.osso("caneca", "body", (-4.6, 13, 0))
    b.caixa(o, (-7, 9, -1.5), (3, 3, 3), "caneca").pintar("#E8F0F2", "metal").linha(0, "#3E7AA8").pintar("#8EA0A8", "liso", "cima", 1, 1, 1, 1)
    b.balanca(o, "x", 4, 0.08, passo=12)


def varredeira(b):
    """De lenço e chita, com a vassoura de palha às costas."""
    c = b.corpo(fino=True)
    pele = RETINTA
    rosto(c["cabeca"], pele, sobrancelha=BRANCO, idade=1, moca=True, bochecha="#9A4030")
    raiz(c, BRANCO, 1, 4)
    lenco_na_cabeca(b, "#F2B632", lambda q: bolinhas(q, "#D8432E"), no="frente")
    for s in (-1, 1):  # brinco de argola
        b.caixa("head", (4 if s > 0 else -5, 25, -1), (1, 2, 1), f"brinco{s}", inflar=-0.2).pintar("#F2C84A", "metal")
    verde = "#2E8A6E"
    camisa(b, c, verde, pele, "pano", "curta", "#F6EBD0")
    chita(c["corpo"], ("#F2B632", "#F6EBD0", "#EE8AA0"), "#1E5E4A", semente=14)
    saia(b, c, verde, pele, estampa=lambda q: chita(q, ("#F2B632", "#F6EBD0", "#EE8AA0"), "#1E5E4A", semente=15), barra="#F6EBD0", cor_pe="#C8502E")
    avental(b, "#F6EBD0", ate=5, bolso="#EE8AA0", tira="#C8502E", largo=6)
    o = b.osso("costas_vassoura", "body", (0, 18, 3), (0, 0, 32))
    b.caixa(o, (-0.5, 1, 2.6), (1, 25, 1), "vassoura_cabo").pintar(MADEIRA, "madeira")
    b.caixa(o, (-1.5, 26, 2.1), (3, 1, 2), "vassoura_no").pintar("#C8402E", "pano")
    q = b.caixa(o, (-3, 27, 1.6), (6, 7, 3), "vassoura").pintar("#D8B05A", "palha").linha(1, "#C8402E")
    for lado in LADOS:
        q.franja(lado, sorte=9, maximo=2, onde="cima")
    cortar(q, "cima", 0, 0, 5, 2)


def panama(b):
    """De terno de linho, chapéu-panamá, cravo na lapela e guarda-chuva no braço."""
    c = b.corpo()
    pele = NEGRA
    rosto(c["cabeca"], pele, sobrancelha=PRATA, idade=1, bochecha="#A04838")
    raiz(c, GRISALHO, 0, 4), bigode(b, GRISALHO, -1)
    linho = "#F2EAD4"
    b.caixa("hat", (-6, 30, -6), (12, 1, 12), "aba").pintar(linho, "palha").linha(0, tom(linho, -0.2), passo=2).pintar(tom(linho, -0.3), "palha", "baixo")
    q = b.caixa("hat", (-4, 31, -4), (8, 4, 8), "copa", inflar=0.15).pintar(linho, "palha").linha(-1, "#2A2430").linha(-2, "#2A2430")
    q.pintar(tom(linho, -0.18), "palha", "cima", 3, 1, 4, 6)
    terno = "#E6D8B8"
    camisa(b, c, terno, pele, "linho", "longa", "#F6F0E2")
    for x in ("bd", "be"):
        c[x].pintar(pele, "pele", y0=10).linha(9, "#F6F0E2")
    c["corpo"].desenho("frente", 1, 0, [".bbbb.", ".bbbb.", "..bb.."], {"b": "#F6F0E2"}), c["corpo"].desenho("frente", 3, 0, ["aa", "aa", "aa", "aa", "aa"], {"a": "#C8302E"})
    q = b.caixa("body", (-4, 9, -2), (8, 15, 4), "paleto", inflar=0.38).pintar(terno, "linho").linha(-1, tom(terno, -0.25))
    cortar(q, "baixo", 0, 0, 7, 3), cortar(q, "cima", 2, 0, 5, 3)
    for y, (x0, x1) in enumerate(((2, 5), (2, 5), (3, 4), (3, 4), (3, 4))):
        cortar(q, "frente", x0, y, x1, y)
    for y in range(6):  # lapela
        q.ponto("frente", 1 + (y > 1), y, tom(terno, -0.16)), q.ponto("frente", 6 - (y > 1), y, tom(terno, -0.16))
    q.coluna("frente", 4, tom(terno, -0.28), 5), q.ponto("frente", 3, 7, "#8E6A3A"), q.ponto("frente", 3, 9, "#8E6A3A")
    b.caixa("body", (2, 20, -3.4), (2, 2, 1), "cravo").pintar("#D8302E", "pena").ponto("frente", 1, 1, "#3E8E4A").ponto("frente", 0, 0, "#F2705A")
    calca(b, c, terno, pele, "alpargata", "#6E3E24")
    for x in ("pd", "pe"):
        c[x].pintar(terno, "linho").pintar("#6E3E24", "couro", y0=10).pintar("#F6F0E2", "couro", "frente", 1, 10, 2, 10).linha(-1, "#2A1A12")
    # o guarda-chuva, pendurado no antebraço
    o = b.osso("guarda_chuva", "left_arm", (6, 15, -2.4))
    preto = "#2E2A3A"
    b.caixa(o, (5.5, 14, -3.4), (1, 1, 3), "gc_cabo").pintar("#9A6238", "madeira"), b.caixa(o, (5.5, 12, -3.4), (1, 2, 1), "gc_cabo2").pintar("#9A6238", "madeira")
    q = b.caixa(o, (5, 4, -3.9), (2, 8, 2), "gc_pano").pintar(preto, "pano").linha(3, "#C8302E")
    for lado in LADOS:
        q.coluna(lado, 0, tom(preto, 0.18))
    b.caixa(o, (5.5, 2, -3.4), (1, 2, 1), "gc_ponta", inflar=-0.2).pintar("#C9D2DC", "metal")
    b.balanca(o, "x", 3, 0.06, passo=8)


#: Na ordem dos corpos 6 a 17: criança, gente nova e gente velha se alternam, para a mesma rua ter de tudo.
VIZINHOS = (vovo, professora, carteiro, menina, sanfoneiro, jardineira, panama, vaqueira, menino, rendeira, lata_dagua, varredeira)
