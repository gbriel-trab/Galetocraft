"""Os dez blocos da base: cada um diz para que serve só de olhar, e nasce de um lugar do mundo.

    python3 ferramentas/gerar_postos.py                       grava models/block/trabalho, textures/block/trabalho e models/item
    python3 ferramentas/gerar_postos.py --ver PASTA [bloco…]  só desenha as folhas de conferência

A frente (quem usa) é -z. 'fase' vai de 0 a 3 (a pedra gasta, a arvorezinha cresce, o cocho enche); 'aceso' é o posto trabalhando.
Nenhum desenho leva letra.
"""
import json
import math
import sys
from pathlib import Path

from gente import FACES, LADOS, RECURSOS, tom
from gerar_bancas import ACO, FERRO, LATAO, monte, tabuas
from moveis import Movel, ver_bloco

MADEIRA, CLARA, ESCURA, CASCA = "#A8713F", "#CFA067", "#6E4528", "#5E4229"
PALHA, CORDA, CREME, VERMELHO, OURO = "#DDB65C", "#C7A265", "#F2E7CB", "#B53A2D", "#E0AE3C"
PEDRA, PEDRA_NOVA, TIJOLO = "#8E8B86", "#B9B4AA", "#8A5A48"
COBRE, COURO, BAMBU, AGUA, FOLHA, TERRA = "#CB7440", "#7E4A2A", "#A7B257", "#58A8CC", "#5E9440", "#7A5236"
MILHO = ["#F2C038", "#E8A92A", "#F7D463", "#D9902A"]


# ---------------------------------------------------------------- peças que se repetem

def tora(m, origem, tam, nome, giro=None, pivo=None, inflar=0.0):
    """Tora de casca com o miolo claro nas duas pontas do lado mais comprido."""
    q = m.peca(origem, tam, nome, inflar, giro, pivo).pintar(CASCA, "madeira")
    w, h, d = tam
    pontas = ("direita", "esquerda") if w >= h and w >= d else ("cima", "baixo") if h >= d else ("frente", "tras")
    for lado in pontas:
        a, b = q.medida(lado)
        q.pintar(CLARA, "liso", lado)
        for i in range(a):
            for j in range(b):
                borda = min(i, j, a - 1 - i, b - 1 - j)
                q.ponto(lado, i, j, tom(CASCA, 0.08) if borda == 0 else tom(CLARA, -0.18 if borda % 2 == 0 else 0.06))
    for lado in [f for f in FACES if f not in pontas]:                       # sempre na mesma ordem: o sorteio do veio sai igual toda vez
        a, b = q.medida(lado)
        for _ in range(a * b // 9):
            q.ponto(lado, q.r.randrange(a), q.r.randrange(b), tom(CASCA, q.r.choice((-0.35, -0.25, 0.16))))
    return q


def pau(m, origem, tam, nome, cor=MADEIRA, giro=None, pivo=None):
    return m.peca(origem, tam, nome, 0.0, giro, pivo).pintar(cor, "madeira")


def pedra(m, origem, tam, nome, cor=PEDRA, giro=None, pivo=None, nova=()):
    """Pedra bruta, com lascas claras nas faces recém-cortadas ({@code nova})."""
    q = m.peca(origem, tam, nome, 0.0, giro, pivo).pintar(cor, "pedra")
    for lado in FACES:
        w, h = q.medida(lado)
        for _ in range(w * h // 14):
            x, y = q.r.randrange(w), q.r.randrange(h)
            q.ponto(lado, x, y, tom(cor, -0.34)), q.ponto(lado, x + 1, y, tom(cor, 0.2))
    for lado in nova:
        q.pintar(PEDRA_NOVA, "pedra", lado, k=0.08)
        w, h = q.medida(lado)
        for i in range(0, w + h, 5):
            for j in range(3):
                q.ponto(lado, i - j, j + i // 3, tom(PEDRA_NOVA, -0.28))
    return q


def cesto(m, x, y, z, w, h, d, dentro, nome="cesto", cor="#B9874A", cheio=True):
    """Cesto trançado com a boca aberta e o que tem dentro aparecendo."""
    q = m.peca((x, y, z), (w, h, d), nome).pintar(cor, "palha")
    for lado in LADOS:
        a, c = q.medida(lado)
        for i in range(a):
            for j in range(c):
                if (i + 2 * (j % 2)) % 4 == 0:
                    q.ponto(lado, i, j, tom(cor, -0.3))
    b = m.peca((x, y + h - 1, z), (w, 1, d), f"{nome}_boca", 0.4).pintar(tom(cor, 0.16), "palha")
    for i in range(1, w - 1):
        for j in range(1, d - 1):
            b.ponto("cima", i, j, tom(b.r.choice(dentro), b.r.uniform(-0.14, 0.12)))
    if cheio:
        monte(m.peca((x + 1, y + h, z + 1), (w - 2, 1, d - 2), f"{nome}_monte", 0.3), dentro, lados=FACES[:5])
    return q


def agua(q, lados=FACES, claro=0.0):
    for lado in lados if isinstance(lados, (list, tuple)) else (lados,):
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(h):
                q.ponto(lado, x, y, tom(AGUA, claro + (0.32 if (x * 2 + y * 3) % 7 == 0 else 0.1 if (x + y) % 3 == 0 else -0.06)))
    return q


# ---------------------------------------------------------------- pedreira: cavalete de tora, a pedra, as cunhas e o cesto de lascas

def pedreira(m, fase):
    for z in (-6.5, 3.5):
        tora(m, (-8, 0, z), (16, 3, 3), f"tora{z}")
    for x in (-7, 4.5):
        tora(m, (x, 2.6, -7), (3, 2, 14), f"travessa{x}")
    for x, z in ((-6.5, -5), (5, -5), (-6.5, 5), (5, 5)):              # a corda que amarra cada cruzamento
        m.peca((x - 0.3, 1.6, z - 1.6), (2, 3, 3), f"no{x}{z}", 0.35).pintar(CORDA, "palha").linha(1, tom(CORDA, -0.3))
    if fase == 0:
        pedra(m, (-6, 4.6, -5), (12, 7, 10), "bloco")
        pedra(m, (-5, 11.4, -4), (10, 2, 8), "cume", giro=(0, 5, 0), pivo=(0, 11, 0))
        pedra(m, (-7, 5.4, -3), (2, 4, 6), "lado_d"), pedra(m, (5.4, 6, -2.5), (2, 4, 6), "lado_e")
        pedra(m, (-3, 6, -6), (6, 4, 2), "barriga")
    elif fase == 1:
        pedra(m, (-6, 4.6, -5), (12, 6, 10), "bloco", nova=("cima",))
        pedra(m, (0, 10.4, -3), (6, 2, 7), "cume", nova=("direita", "frente"))
        pedra(m, (-7, 5.4, -3), (2, 4, 6), "lado_d"), pedra(m, (5.4, 6, -2.5), (2, 4, 6), "lado_e")
        pedra(m, (-1, 6, -6), (4, 3, 2), "barriga")
    elif fase == 2:
        pedra(m, (-6, 4.6, -4), (6, 3, 9), "baixo", nova=("cima", "frente"))
        pedra(m, (0, 4.6, -5), (6, 6, 10), "bloco", nova=("direita", "cima"))
        pedra(m, (5.4, 6, -2.5), (2, 3, 6), "lado_e")
        pedra(m, (-5, 7.5, 0), (3, 1, 3), "lasca0", PEDRA_NOVA, giro=(0, 24, 8), pivo=(-3, 7.5, 1))
    else:
        pedra(m, (-5, 4.6, -4), (10, 2, 8), "baixo", nova=("cima", "frente"))
        pedra(m, (1, 6.5, -1), (4, 2, 4), "resto", nova=("cima", "direita", "frente"))
        pedra(m, (-4, 6.5, -2), (3, 1, 3), "lasca0", PEDRA_NOVA, giro=(0, 30, 6), pivo=(-3, 6.5, -1))
        pedra(m, (-2, 6.5, 2), (2, 1, 2), "lasca1", PEDRA_NOVA, giro=(0, -20, 0), pivo=(-1, 6.5, 3))
    # as cunhas na rachadura, o maço por cima e a corda que segura a pedra
    alto = {0: 13, 1: 10.4, 2: 10.4, 3: 8.2}[fase]
    for i, (x, z, g) in enumerate(((-2.4, -1.5, -10), (-2, 1.2, 8))) if fase < 2 else enumerate(((2, -2, 9),)):
        m.peca((x, alto - 0.6, z), (1, 3, 2), f"cunha{i}", giro=(0, 0, g), pivo=(x, alto, z)).pintar(CLARA, "madeira").linha(0, tom(CLARA, 0.3))
        for c in range(1 + (fase < 2)):
            m.caixas[f"cunha{i}"].ponto("frente", 0, c, tom(CLARA, -0.4))
    if fase < 2:
        m.peca((-6.4, 4.5, -0.5), (13, 1, 1), "laco", 0.1).pintar(CORDA, "palha")
        for x in (-6.8, 5.8):
            m.peca((x, 4.6, -0.5), (1, 6 if fase else 7, 1), f"corda{x}", 0.15).pintar(CORDA, "palha").linha(1, tom(CORDA, -0.3)).linha(3, tom(CORDA, -0.3)).linha(5, tom(CORDA, -0.3))
    cesto(m, 3, 0, -10, 5, 3, 4, [PEDRA, PEDRA_NOVA, "#75726E"], cheio=fase > 0)
    for i, (x, z, w) in enumerate(((-6, -9, 2), (-2.6, -8.4, 1), (0.2, -9.4, 2))[: fase + 1] if fase else ()):
        pedra(m, (x, 0, z), (w, 1, w), f"caco{i}", PEDRA_NOVA, giro=(0, 25 * i, 0), pivo=(x, 0, z))


# ---------------------------------------------------------------- toco: o cepo do lenhador, o machado fincado e a mudinha que cresce

def toco(m, fase):
    q = m.peca((-6, 0, -6), (12, 7, 12), "toco").pintar(CASCA, "madeira")
    for lado in LADOS:
        for x in range(12):
            for y in range(7):
                if (x * 5 + y * 2) % 11 in (0, 1):
                    q.ponto(lado, x, y, tom(CASCA, -0.34))
                elif (x * 3 + y) % 13 == 0:
                    q.ponto(lado, x, y, tom(CASCA, 0.2))
        q.linha(6, "#5C7B36", (lado,), passo=3, fase=1)
    for x in range(12):
        for z in range(12):
            r = ((x - 5.2) ** 2 + (z - 6.1) ** 2) ** 0.5
            q.ponto("cima", x, z, tom(CASCA, 0.1) if min(x, z, 11 - x, 11 - z) == 0 else tom(CLARA, -0.2 if int(r * 1.15) % 2 else 0.08))
    for k in range(4):
        q.ponto("cima", 6 + k, 5 - k, tom(CLARA, -0.45))
    for i, (x, z, w, d, g) in enumerate(((-8, -3, 3, 4, 12), (5, -5, 3, 4, -10), (-4, 5, 4, 3, 0), (-1, -8, 4, 3, 0), (5, 2, 3, 3, 8))):
        m.peca((x, 0, z), (w, 2, d), f"raiz{i}", giro=(0, g, 0), pivo=(x + w / 2, 0, z + d / 2)).pintar(tom(CASCA, -0.06), "madeira").linha(0, tom(CASCA, 0.12))
    # o machado
    m.peca((-3.5, 6.4, -2.4), (4, 3, 1), "lamina", 0.05, (0, 0, -24), (-1, 7, -2)).pintar(ACO, "metal")
    for y in range(3):
        m.caixas["lamina"].ponto("frente", 3, y, tom(ACO, 0.4)), m.caixas["lamina"].ponto("tras", 0, y, tom(ACO, 0.4))
    m.peca((-3.2, 6.6, -2.4), (1, 9, 1), "cabo", 0.0, (0, 0, -24), (-1, 7, -2)).pintar(CLARA, "madeira").linha(0, VERMELHO).linha(1, tom(VERMELHO, -0.2))
    # a muda, num cantinho que o toco guardou
    terra = m.peca((1.5, 6.5, 1.5), (4, 1, 4), "terra", 0.05).pintar(TERRA, "pedra")
    terra.linha(0, tom(TERRA, 0.14))
    if fase == 0:
        m.peca((3, 7.5, 3), (1, 1, 1), "semente").pintar("#B07A3C", "liso")
    if fase >= 1:
        m.peca((3, 7.4, 3), (1, (0, 2, 4, 5)[fase], 1), "haste").pintar(CASCA if fase > 1 else FOLHA, "madeira")
    if fase == 1:
        for i, g in enumerate((38, -38)):
            m.peca((3.5 if i else 1.5, 9.2, 2.5), (2, 1, 2), f"folha{i}", -0.1, (0, 0, g), (3.5, 9.4, 3.5)).pintar(tom(FOLHA, 0.2), "liso")
    elif fase == 2:
        moita(m, 1.5, 10.4, 1.5, 4, 3, 4, "copa")
    elif fase == 3:
        moita(m, 0.4, 11, 0.4, 6, 4, 6, "copa"), moita(m, 1.5, 15, 1.5, 4, 2, 4, "ponta")
        m.peca((-0.2, 12.4, 2.6), (1, 1, 1), "fruto0", 0.15).pintar(VERMELHO, "liso"), m.peca((4, 11.6, -0.2), (1, 1, 1), "fruto1", 0.15).pintar(VERMELHO, "liso")
    for i, (x, z, g) in enumerate(((-7.4, -7, 20), (3.2, -7.6, -35), (6.4, -6.6, 60))):
        m.peca((x, 0, z), (2, 1, 1), f"lasca{i}", -0.15, (0, g, 0), (x, 0, z)).pintar(CLARA, "madeira")


def moita(m, x, y, z, w, h, d, nome, cor=FOLHA):
    q = m.peca((x, y, z), (w, h, d), nome).pintar(cor, "cabelo")
    for lado in FACES:
        a, b = q.medida(lado)
        for _ in range(a * b // 2):
            q.ponto(lado, q.r.randrange(a), q.r.randrange(b), tom(cor, q.r.choice((0.28, 0.16, -0.22, -0.4))))
    return q


# ---------------------------------------------------------------- estaca: o espantalho sem corpo que marca a roça

def estaca(m, _):
    monte(m.peca((-5, 0, -4), (10, 1, 8), "canteiro"), [TERRA, tom(TERRA, -0.14), tom(TERRA, 0.12)], lados=FACES)
    monte(m.peca((-3, 1, -2.5), (6, 1, 5), "monte"), [TERRA, tom(TERRA, 0.12)], lados=FACES)
    pau(m, (-1, 0, -1), (2, 15, 2), "estaca", MADEIRA)
    pau(m, (-5, 10.6, -0.5), (10, 1, 1), "braco", CLARA, giro=(0, 0, 3), pivo=(0, 11, 0))
    m.peca((-1.5, 10, -1.5), (3, 2, 3), "no", 0.1).pintar(CORDA, "palha").linha(0, tom(CORDA, -0.3), passo=2)
    # o chapéu de palha
    aba = m.peca((-5, 14.6, -5), (10, 1, 10), "aba", 0.0, (6, 0, -5), (0, 15, 0)).pintar(PALHA, "palha")
    for x in range(10):
        for z in range(10):
            if (abs(x - 4.5) + abs(z - 4.5)) % 3 < 1:
                aba.ponto("cima", x, z, tom(PALHA, -0.22))
    m.peca((-2.5, 15.4, -2.5), (5, 3, 5), "copa", 0.0, (6, 0, -5), (0, 15, 0)).pintar(PALHA, "palha").linha(2, VERMELHO).linha(1, tom(VERMELHO, 0.12), passo=2)
    m.peca((-1.5, 18.3, -1.5), (3, 1, 3), "bico", 0.0, (6, 0, -5), (0, 15, 0)).pintar(tom(PALHA, 0.1), "palha")
    # o pano ao vento, em xadrez
    for i, (y, g, dz) in enumerate(((7, 10, 0), (4, 24, 0.55))):
        p = m.peca((-5, y - 0.4, 0), (4, 4 if i == 0 else 3, 0), f"pano{i}", 0.0, (g, 0, 0), (-3, y + 3.6, dz))
        for lado in ("frente", "tras"):
            w, h = p.medida(lado)
            for x in range(w):
                for z in range(h):
                    p.ponto(lado, x, z, tom(VERMELHO if (x + z) % 2 else CREME, -0.05 * z))
    # a enxada encostada e o cesto de sementes
    pau(m, (3.2, 0.4, -2.6), (1, 13, 1), "cabo", CLARA, giro=(-9, 0, 9), pivo=(3.7, 0.4, -2))
    m.peca((1.7, 0.6, -5), (4, 1, 3), "enxada", 0.05, (-9, 0, 9), (3.7, 0.4, -2)).pintar(FERRO, "metal").linha(0, tom(ACO, 0.2))
    cesto(m, -7, 0, -7, 5, 3, 5, ["#E7C46A", "#B07A3C", "#D9D2A0", "#8A5A34"])
    for i, (x, z) in enumerate(((1.6, 2.4), (-3.4, 2.6))):
        for g in (45, -45):
            b = m.peca((x - 1.5, 1.6, z), (3, 3, 0), f"broto{i}{g}", 0.0, (0, g, 0), (x, 1.6, z))
            for lado in ("frente", "tras"):
                b.desenho(lado, 0, 0, ["f.f", "ff.", ".f."], {"f": FOLHA})


# ---------------------------------------------------------------- bica: o bambu que enche, tomba e bate na pedra

def bambu(m, origem, tam, nome, giro=None, pivo=None, cor=BAMBU):
    """Gomo de bambu: liso, com um nó a cada seis pontos e a boca oca nas pontas."""
    q = m.peca(origem, tam, nome, 0.0, giro, pivo).pintar(cor, "liso")
    w, h, d = tam
    eixo = max((h, "y"), (d, "z"), (w, "x"))[1]
    for lado in FACES:
        a, b = q.medida(lado)
        for i in range(a):
            for j in range(b):
                ao_longo = {"y": j if lado in LADOS else None, "z": j if lado in ("cima", "baixo") else i if lado in ("direita", "esquerda") else None,
                            "x": i if lado not in ("direita", "esquerda") else None}[eixo]
                luz = {"cima": 0.2, "baixo": -0.3, "direita": -0.08, "esquerda": 0.02, "frente": 0.04, "tras": -0.1}[lado]
                if ao_longo is None:
                    q.ponto(lado, i, j, tom(cor, 0.34) if (i + j) % 2 == 0 or a > 2 and (i in (0, a - 1) or j in (0, b - 1)) else "#4C5426")
                else:
                    q.ponto(lado, i, j, tom(cor, luz + (-0.3 if ao_longo % 6 == 3 else 0.16 if ao_longo % 6 == 4 else 0.05 * ((i + j) % 2))))
    return q


def bica(m, aceso):
    # o leito de seixos e a pia de pedra
    leito = m.peca((-6, 0, -7), (12, 1, 14), "leito").pintar("#6F7B5A", "pedra")
    for _ in range(26):
        leito.ponto("cima", leito.r.randrange(12), leito.r.randrange(14), tom(leito.r.choice((PEDRA, "#5E8A44", "#A29C90")), leito.r.uniform(-0.2, 0.2)))
    for i, (x, z, w, h, d) in enumerate(((-5, -7, 10, 4, 1), (-5, -1, 10, 4, 1), (-5, -6, 1, 4, 5), (4, -6, 1, 4, 5))):
        pedra(m, (x, 1, z), (w, h, d), f"pia{i}", "#8B8E8A").pintar(tom("#8B8E8A", 0.16), "pedra", "cima")
    m.peca((-4, 1, -6), (8, 1, 5), "fundo").pintar("#5E6462", "pedra")
    agua(m.peca((-4, 3, -6), (8, 1, 5), "agua", -0.05), ("cima",))
    pedra(m, (-1.5, 1, 1.6), (3, 3, 3), "batente", "#77736C", giro=(0, 14, 0), pivo=(0, 1, 3))    # onde o bambu bate: toc!
    for i, (x, z) in enumerate(((-5.6, 3.5), (3.6, 4.4), (4.4, 0.6))):
        pedra(m, (x, 0.6, z), (2, 2, 2), f"seixo{i}", ("#8D857A", "#6D726C", "#9A948A")[i], giro=(0, 30 * i + 12, 0), pivo=(x + 1, 0, z + 1))
        m.caixas[f"seixo{i}"].pintar("#6E9A48", "cabelo", "cima")
    # os dois mourões e o eixo
    for x in (-3.4, 2.4):
        pau(m, (x, 0.6, -0.2), (1, 9, 2), f"mourao{x}", ESCURA).linha(0, CORDA).linha(1, tom(CORDA, -0.3))
    pau(m, (-3.9, 7.4, 0.3), (8, 1, 1), "eixo", MADEIRA)
    # o bambu que tomba: cheio, a boca desce sobre a pia; vazio, volta e bate na pedra de trás
    g = 24 if aceso else -17
    bambu(m, (-1.5, 6.6, -7), (3, 2, 13), "calha", (g, 0, 0), (0, 7.9, 0.8), "#C9C25E")
    # a fonte: vem do alto, por trás
    bambu(m, (-1, 1, 5), (2, 11, 2), "cano", cor="#7E9A46")
    bambu(m, (-1, 11.6, -3), (2, 2, 11), "biqueira", (5, 0, 0), (0, 12, 5), cor="#8CA84C")
    if aceso:
        fio = agua(m.peca((-0.5, 8, -3.2), (1, 4, 1), "fio"), claro=0.14)
        fio.pintar("#D8F2FA", "liso", ("frente", "tras", "direita", "esquerda"), 0, 0, 0, 0)
        agua(m.peca((-0.5, 3.6, -5.6), (1, 1, 1), "queda", 0.3), claro=0.14)
        for i, (x, z) in enumerate(((-2, -5.4), (1.4, -4.6), (0.4, -5.8))):
            m.peca((x, 3.9, z), (1, 1, 1), f"pingo{i}", -0.2).pintar("#E6F8FC", "liso")
    m.peca((-1.5, 10.4, 4.5), (3, 2, 3), "amarra", 0.1).pintar(CORDA, "palha").linha(1, tom(CORDA, -0.3))
    for i, gg in enumerate((35, -40)):                                      # samambaia no canto
        f = m.peca((-7.4, 1, 5), (4, 5, 0), f"samambaia{i}", 0.0, (0, gg, 0), (-5.4, 1, 5))
        for lado in ("frente", "tras"):
            f.desenho(lado, 0, 0, ["f..f", "ff.f", ".fff", "fff.", ".ff."], {"f": "#5E9A44"})


# ---------------------------------------------------------------- fole: couro e madeira soprando a brasa

def fole(m, aceso):
    q = m.peca((-7, 0, -7), (14, 3, 14), "base").pintar(TIJOLO, "pedra")
    for lado in FACES:
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(h):
                if y % 3 == 2 or (x + (3 if (y // 3) % 2 else 0)) % 6 == 5:
                    q.ponto(lado, x, y, tom(TIJOLO, -0.42))
    # a forja: quatro muretas e a brasa no meio
    for i, (x, z, w, d) in enumerate(((-5, -7, 10, 2), (-5, -1.4, 3, 1), (2, -1.4, 3, 1), (-5, -5, 2, 4), (3, -5, 2, 4))):
        p = m.peca((x, 3, z), (w, 4, d), f"mureta{i}").pintar(tom(TIJOLO, -0.08), "pedra")
        p.linha(1, tom(TIJOLO, -0.45)), p.linha(3, tom(TIJOLO, -0.4)), p.pintar(tom(TIJOLO, 0.12), "pedra", "cima")
    b = m.peca((-3, 3, -5), (6, 3, 4), "brasa")
    for lado in FACES:
        w, h = b.medida(lado)
        for x in range(w):
            for y in range(h):
                s = b.r.random()
                if aceso:
                    b.ponto(lado, x, y, "#FFE27A" if s < 0.2 else "#FF9A32" if s < 0.55 else "#E2501E" if s < 0.85 else "#7A2A1C", s < 0.85)
                else:
                    b.ponto(lado, x, y, "#2E2A2A" if s < 0.5 else "#403A38" if s < 0.9 else "#7E3A28")
    if aceso:
        for i, (x, g, h) in enumerate(((-2.5, 20, 5), (-1.5, -35, 6), (-2, 80, 4))):
            f = m.peca((x, 5.6, -3), (5, h, 0), f"chama{i}", 0.0, (0, g, 0), (0, 6, -3))
            for lado in ("frente", "tras"):
                w, a = f.medida(lado)
                for xx in range(w):
                    topo = a - (2, a, a - 1, a, 1)[xx]
                    for y in range(max(0, topo), a):
                        f.ponto(lado, xx, y, "#FFF0A0" if y > a - 3 and 0 < xx < 4 else "#FFB03A" if y > topo else "#F2641E", True)
    # o fole: tábua de baixo, sanfona de couro, tábua de cima, bico de ferro
    pau(m, (-5, 3.6, 0.4), (10, 1, 9), "tabua_baixo", MADEIRA)
    abre = 5 if aceso else 14                                              # trabalhando, está sendo espremido
    for i in range(3):
        w = 9 if i % 2 == 0 else 8
        c = m.peca((-w / 2, 4.6 + i * (0.8 if aceso else 1.25), 1), (w, 1 if aceso else 2, 8), f"couro{i}", 0.0, (-abre * (i + 0.6) / 3.4, 0, 0), (0, 4.6, 0.6)).pintar(COURO, "couro")
        c.linha(0, tom(COURO, 0.2)), c.linha(-1, tom(COURO, -0.36))
    t = pau(m, (-5, 7 if aceso else 8.2, 0.4), (10, 1, 9), "tabua_cima", CLARA, (-abre, 0, 0), (0, 5.6, 0.6))
    t.linha(0, tom(CLARA, 0.14))
    for x, z in ((1, 1), (8, 1), (1, 7), (8, 7), (4, 4), (5, 4)):
        t.ponto("cima", x, z, LATAO)
    m.peca((-1, 4.2, -2.4), (2, 2, 4), "bico", 0.1).pintar("#D2552C" if aceso else FERRO, "metal", k=0.05)
    m.peca((-1.5, 4, 0), (3, 3, 1), "gola", 0.15).pintar(LATAO, "metal")
    pau(m, (-0.5, 7.4 if aceso else 8.6, 8.6), (1, 1, 4), "cabo", MADEIRA, (-abre, 0, 0), (0, 5.6, 0.6))
    m.peca((-1, 7.2 if aceso else 8.4, 12), (2, 2, 1), "punho", 0.1, (-abre, 0, 0), (0, 5.6, 0.6)).pintar(VERMELHO, "pano")
    for x in (-6.6, 5.6):                                                  # a tenaz e o atiçador encostados
        m.peca((x, 2.8, 0), (1, 8, 1), f"ferro{x}", -0.15, (0, 0, -6 if x < 0 else 6), (x, 3, 0)).pintar(FERRO, "metal").linha(0, ACO)


# ---------------------------------------------------------------- dínamo: a roda que o galeto gira e as duas pontas que faíscam

def dinamo(m, aceso):
    tabuas(m.peca((-7, 0, -5), (14, 2, 10), "base").pintar(ESCURA, "madeira"), ESCURA, lados=LADOS)
    for x in (-6, 5):
        m.peca((x, 1.8, -5.2), (1, 1, 10), f"cinta{x}", 0.15).pintar(COBRE, "metal")
    # os dois mancais e o eixo
    for z in (-2.6, 1.6):
        pau(m, (-1, 2, z), (2, 7, 1), f"mancal{z}", MADEIRA).linha(0, COBRE)
    m.peca((-1, 8, -4), (2, 2, 7), "eixo", -0.2).pintar(COBRE, "metal")
    # a roda: oito tábuas em volta e quatro raios
    for i in range(8):
        r = pau(m, (-2.5, 13, -1), (5, 1, 2), f"aro{i}", MADEIRA if i % 2 else CLARA, (0, 0, 45 * i), (0, 9, 0))
        r.ponto("frente", 2, 0, COBRE), r.ponto("tras", 2, 0, COBRE)
    for i in range(4):
        pau(m, (-0.5, 5, -0.5), (1, 8, 1), f"raio{i}", ESCURA, (0, 0, 45 * i + 22), (0, 9, 0))
    m.peca((-1.5, 7.5, -1.5), (3, 3, 3), "cubo", -0.1).pintar(COBRE, "metal").linha(1, tom(COBRE, 0.3))
    pau(m, (-0.5, 8.5, -5.6), (1, 1, 2), "pino", ESCURA)
    pau(m, (-0.5, 5.4, -5.4), (1, 4, 1), "manivela", MADEIRA, (0, 0, 28), (0, 9, -5))
    m.peca((-1, 4.2, -6.6), (2, 1, 2), "pega", 0.0, (0, 0, 28), (0, 9, -5)).pintar(VERMELHO, "pano")
    # as duas bobinas, com o fio enrolado, e as pontas
    for s in (-1, 1):
        x = 5 * s
        b = m.peca((x - 1.5, 2, 1.5), (3, 7, 3), f"bobina{s}").pintar(COBRE, "metal")
        for y in range(7):
            b.linha(y, tom(COBRE, 0.24 if y % 2 else -0.3))
        m.peca((x - 2, 8.6, 1), (4, 1, 4), f"tampa{s}").pintar("#E6D7B6", "liso").linha(0, tom("#E6D7B6", -0.2))
        m.peca((x - 0.5, 9.6, 2.5), (1, 4, 1), f"haste{s}").pintar(COBRE, "metal")
        ponta = m.peca((x - 1, 13.4, 2), (2, 2, 2), f"ponta{s}", 0.1).pintar("#FFF3B0" if aceso else LATAO, "liso" if aceso else "metal", brilha=aceso)
        if aceso:
            for lado in FACES:
                ponta.ponto(lado, 0, 0, "#9FE8FF", True)
        m.peca((x - 0.5 - s * 2, 2, 0), (1, 1, 3), f"fio{s}").pintar(VERMELHO if s < 0 else "#2F6E8E", "pano")
    if aceso:                                                              # o raio que salta de uma ponta à outra
        for i, (z, g) in enumerate(((3, 0), (3, 90))):
            f = m.peca((-4, 12, z), (8, 5, 0), f"raio_{i}", 0.0, (g, 0, 0), (0, 14.4, 3))
            for lado in ("frente", "tras"):
                f.desenho(lado, 0, 0, ["....a...", "a..aba.a" if i == 0 else ".a..a...", "ba.b..ab", ".bab..b.", "..a.a..."], {"a": "#BFF1FF", "b": "#FFFBE0"}, brilha="ab")


# ---------------------------------------------------------------- pesqueiro: a ponta de um trapiche com vara, balde e rede de mão

def pesqueiro(m, _):
    for i, z in enumerate((-7, -3.4, 0.2, 3.8)):
        t = pau(m, (-7, 3, z), (14, 1, 3), f"tabua{i}", (CLARA, MADEIRA, tom(CLARA, -0.08), tom(MADEIRA, 0.1))[i], (0, (1, -1, 0.6, -0.5)[i], 0), (0, 3, z + 1.5))
        for x in (1, 12):
            t.ponto("cima", x, 1, tom(FERRO, 0.1))
    for x in (-5.5, 3.5):
        pau(m, (x, 2, -7), (2, 1, 14), f"viga{x}", ESCURA)
    for x in (-7, 5):
        for z in (-7, 5):
            tora(m, (x, 0, z), (2, 5 if z < 0 else 7, 2), f"estaca{x}{z}")
            m.peca((x, 1, z), (2, 1, 2), f"limo{x}{z}", 0.15).pintar("#4F7A4A", "cabelo")
    m.peca((-7, 4.8, 5), (2, 1, 2), "corda0", 0.25).pintar(CORDA, "palha"), m.peca((5, 4.8, 5), (2, 1, 2), "corda1", 0.25).pintar(CORDA, "palha")
    m.peca((-5, 4.9, 5.6), (10, 1, 1), "guarda", -0.2, (0, 0, 0), None).pintar(CORDA, "palha").linha(0, tom(CORDA, -0.2), passo=2)
    # a vara no apoio, com a linha e a boia
    pau(m, (-2.6, 4, 1.6), (1, 4, 1), "apoio0", ESCURA, (0, 0, 14), (-2, 4, 2)), pau(m, (-1.6, 4, 1.6), (1, 4, 1), "apoio1", ESCURA, (0, 0, -14), (-1, 4, 2))
    pau(m, (-2, 6.4, -5), (1, 1, 11), "vara", "#B98A44", (20, 0, 0), (-1.5, 6.9, 2))
    bambu(m, (-2, 6.4, -14), (1, 1, 9), "ponta", (20, 0, 0), (-1.5, 6.9, 2), "#C9A65A")
    m.peca((-2.2, 5.6, 2.2), (2, 2, 2), "carretel", -0.2, (20, 0, 0), (-1.5, 6.9, 2)).pintar(VERMELHO, "metal").linha(1, LATAO)
    l = m.peca((-1.5, 2, -12.8), (0, 10, 1), "linha")
    for lado in ("direita", "esquerda"):
        for y in range(10):
            l.ponto(lado, 0, y, "#F4F4EC")
    m.peca((-2, 1, -13.3), (1, 2, 1), "boia", 0.25).pintar(CREME, "liso").pintar(VERMELHO, "liso", y0=0, y1=0)
    # o balde com peixe
    for i, (x, z, w, d) in enumerate(((2, -5, 5, 1), (2, -1, 5, 1), (2, -4, 1, 3), (6, -4, 1, 3))):
        p = m.peca((x, 4, z), (w, 4, d), f"balde{i}").pintar(MADEIRA, "madeira")
        p.linha(1, FERRO), p.pintar(tom(MADEIRA, 0.2), "madeira", "cima")
    agua(m.peca((3, 6, -4), (3, 1, 3), "agua"), ("cima",))
    m.peca((4, 6.4, -3.2), (1, 3, 2), "peixe", -0.05, (0, 0, 18), (4.5, 6, -2.5)).pintar("#D98A4A", "pena").linha(2, tom("#D98A4A", 0.3))
    r = m.peca((3, 9, -2.6), (3, 2, 0), "rabo", 0.0, (0, 40, 18), (4.5, 6, -2.5))
    for lado in ("frente", "tras"):
        r.desenho(lado, 0, 0, ["r.r", ".r."], {"r": "#B5562C"})
    # a rede de mão encostada
    pau(m, (4.6, 4, 2.4), (1, 9, 1), "cabo_rede", CLARA, (-16, 0, -10), (5, 4, 3))
    aro = m.peca((2.6, 12, 2.9), (5, 5, 0), "aro", 0.0, (-16, 0, -10), (5, 4, 3))
    for lado in ("frente", "tras"):
        aro.desenho(lado, 0, 0, [".aaa.", "abnba", "anbna", "abnba", ".aaa."], {"a": "#8A5A34", "b": CREME, "n": "#B9C7C0"})
    saco = m.peca((3.1, 12.4, 2.9), (4, 4, 2), "saco", 0.0, (-16, 0, -10), (5, 4, 3))
    for lado in FACES:
        w, h = saco.medida(lado)
        for x in range(w):
            for y in range(h):
                saco.ponto(lado, x, y, CREME if (x + y) % 2 == 0 and lado != "frente" else None)


# ---------------------------------------------------------------- prancheta: a mesa inclinada de quem desenha a casa

def prancheta(m, _):
    for x in (-7.4, 2.8):
        pau(m, (x, 0, -4.8), (1, 9, 1), f"perna_f{x}", ESCURA, (6, 0, 0), (x, 0, -4.3)), pau(m, (x, 0, 4), (1, 13, 1), f"perna_t{x}", ESCURA, (-6, 0, 0), (x, 0, 4.5))
        pau(m, (x, 3, -4.4), (1, 1, 9), f"pe{x}", MADEIRA)
    pau(m, (-7, 3, -0.5), (10, 1, 1), "travessa", MADEIRA), pau(m, (-7, 9, 3.4), (10, 1, 1), "travessa_alta", MADEIRA)
    g, p = (24, 0, 0), (0, 10.4, 0)                                         # o tampo sobe para trás, virado para quem desenha
    t = m.peca((-8, 9.4, -6), (12, 1, 12), "tampo", 0.0, g, p).pintar(MADEIRA, "madeira")
    for x in range(12):
        for z in range(12):
            if z % 4 == 3:
                t.ponto("cima", x, z, tom(MADEIRA, -0.26))
    t.linha(0, tom(MADEIRA, 0.18))
    pau(m, (-8, 10, -6.6), (12, 1, 1), "beirada", ESCURA, g, p)             # o que não deixa o lápis cair
    # a folha com a casa: fachada, telhado, porta e janela, com as linhas de medida
    f = m.peca((-7, 10.5, -5), (10, 0, 10), "papel", 0.0, g, p)
    for x in range(10):
        for z in range(10):
            f.ponto("cima", x, z, tom("#F6EEDA", -0.05 if (x + z) % 5 == 0 else 0))
    f.desenho("cima", 0, 0, [
        "..........",
        "....vv....",
        "...vttv...",
        "..vttttv..",
        ".vttttttv.",
        "..aaaaaa..",
        "..ajaapa..",
        "..ajaapa..",
        "..aaaapa..",
        ".mm.mm.mm."], {"v": "#A8382B", "t": "#D97A52", "a": "#3E6E96", "j": "#F2C95A", "p": "#7A4A2A", "m": "#8FA7B4"})
    for x in (0, 9):
        f.ponto("cima", x, 0, VERMELHO)
    # o esquadro em cima do canto da folha
    e = m.peca((-7.4, 10.6, 0.6), (4, 0, 4), "esquadro", 0.0, (24, 0, 0), p)
    e.desenho("cima", 0, 0, ["oooo", "o_o.", "oo..", "o..."], {"o": "#E2A93A"})
    # as plantas enroladas no cesto do lado, e o pote de lápis
    cesto(m, 4.2, 3.4, -2.4, 4, 6, 4, ["#6E4A2C"], "porta_rolos", cheio=False)
    for i, (x, z, h, c, gz) in enumerate(((4.7, -1.9, 9, CREME, 3), (6.4, -1.8, 10, "#CFE0E8", -6), (5.4, 0, 11, "#F0DDB0", -2))):
        r = m.peca((x, 4.4, z), (1, h, 1), f"rolo{i}", 0.3, (0, 0, gz), (x, 4.4, z)).pintar(c, "linho")
        r.linha(2, (VERMELHO, "#2F6E8E", OURO)[i]), r.ponto("cima", 0, 0, tom(c, -0.4))
    m.peca((1.2, 12.4, 4), (2, 3, 2), "pote", 0.1).pintar("#3E7E8C", "metal").linha(0, tom("#3E7E8C", 0.3))
    for i, (x, z, c, gg) in enumerate(((1.2, 4.2, "#E2A93A", -8), (2.2, 4.8, VERMELHO, 9), (1.8, 3.8, "#5E9440", 2))):
        l = m.peca((x, 14, z), (1, 4, 1), f"lapis{i}", -0.22, (0, 0, gg), (x, 14, z)).pintar(c, "liso")
        l.linha(0, "#2E2A2A").linha(1, "#E8C89A")


# ---------------------------------------------------------------- cocho: a tora escavada, cheia de milho

def cocho(m, fase):
    for x in (-6, 4):
        pau(m, (x, 0, -5), (2, 2, 10), f"pe{x}", ESCURA)
    m.peca((-8, 1.6, -3), (16, 2, 6), "fundo").pintar(CASCA, "madeira").pintar(tom(CLARA, -0.24), "madeira", "cima")
    for i, (z, g) in enumerate(((-5, 12), (3, -12))):
        q = m.peca((-8, 2.4, z), (16, 6, 2), f"parede{i}", 0.0, (g, 0, 0), (0, 2.4, z + 1)).pintar(CASCA, "madeira")
        dentro = "tras" if i == 0 else "frente"
        q.pintar(tom(CLARA, -0.12), "madeira", dentro), q.pintar(CLARA, "madeira", "cima")
        for lado in {"frente", "tras"} - {dentro}:
            for x in range(16):
                for y in range(6):
                    if (x * 7 + y * 3) % 10 in (0, 1):
                        q.ponto(lado, x, y, tom(CASCA, -0.32))
                    elif (x * 3 + y * 5) % 17 == 0:
                        q.ponto(lado, x, y, tom(CASCA, 0.22))
    for x in (-8, 6):
        q = m.peca((x, 2.6, -3.4), (2, 5, 7), f"testa{x}").pintar(CLARA, "madeira")
        for lado in ("direita", "esquerda"):
            for i in range(7):
                for j in range(5):
                    if (abs(i - 3) + abs(j - 1)) % 2 == 1:
                        q.ponto(lado, i, j, tom(CLARA, -0.2))
    for x in (-5, 4):                                                       # cintas de ferro
        for i, (z, g) in enumerate(((-5, 12), (3, -12))):
            m.peca((x, 2.4, z), (1, 6, 2), f"cinta{x}{i}", 0.18, (g, 0, 0), (0, 2.4, z + 1)).pintar(FERRO, "metal")
    if fase:
        y = (0, 3.7, 5.2, 6.6)[fase]
        monte(m.peca((-6, y - 1, -3.4 - 0.2 * fase), (12, 1, 7), "grao", 0.1 * fase), MILHO, lados=("cima",)).pintar(MILHO[1], "liso", LADOS)
    if fase >= 2:
        monte(m.peca((-4, (0, 0, 5.2, 6.6)[fase], -2), (8, 1, 4), "monte", 0.2), MILHO, lados=FACES[:5])
    if fase == 3:
        monte(m.peca((-2, 7.6, -1), (4, 1, 2), "cume", 0.2), MILHO, lados=FACES[:5])
        for i, (x, z, g) in enumerate(((2.4, -1.6, 32), (-5, 0.4, -40))):  # duas espigas por cima
            e = m.peca((x, 7.2, z), (2, 2, 4), f"espiga{i}", -0.15, (14, g, 0), (x + 1, 8, z + 2)).pintar(MILHO[0], "liso")
            for lado in FACES:
                w, h = e.medida(lado)
                for a in range(w):
                    for b in range(h):
                        e.ponto(lado, a, b, tom(MILHO[(a + b) % 3], -0.1 if (a + b) % 2 else 0.08))
            m.peca((x, 7.2, z + 3.6), (2, 2, 2), f"palha{i}", 0.05, (14, g, 0), (x + 1, 8, z + 2)).pintar("#9DB45A", "cabelo")
    if fase == 0:
        for x, z in ((-3, -1), (1, 1), (4, 0)):
            m.peca((x, 3.5, z), (1, 1, 1), f"sobra{x}", -0.25).pintar(MILHO[1], "liso")


# ---------------------------------------------------------------- tudo

# ---------------------------------------------------------------- marco: a pedra do recanto, com uma pena no vaso para cada estrela
BRANCO = "#F4F1EA"


def pluma(m, x, z, deita, curva, pedacos, nome):
    """Uma pena da cauda do galo: pedaços que afinam e vão virando para fora. A cor é a da região."""
    px, py, g = x, 10.6, deita
    for i, (w, alto) in enumerate(pedacos):
        p, giro = (px, py, z), (0, 0, g)
        if i == 0:
            m.peca((px - 0.5, py, z - 0.5), (1, alto, 1), f"{nome}_cabo", -0.25, giro, p).pintar(CREME, "liso")
        else:
            q = m.tingir((px - w / 2, py - 0.3, z - 0.5), (w, alto, 1), f"{nome}_{i}", 0.06 * (i % 2) - 0.12 * (i == len(pedacos) - 1), giro, p).pintar(BRANCO, "liso")
            for lado in ("frente", "tras"):
                for y in range(alto):
                    for c in range(w):                                     # o fio do meio claro e as barbas riscadas para os lados
                        q.ponto(lado, c, y, "#FFFFFF" if w % 2 and c == w // 2 else tom(BRANCO, -0.16 if (y + abs(2 * c - w + 1) // 2) % 2 else -0.04))
            if i == len(pedacos) - 1:
                q.linha(0, tom(BRANCO, -0.34))
        r = math.radians(g)
        px, py, g = px + math.sin(r) * (alto - 0.3), py + math.cos(r) * (alto - 0.3), g + curva


def marco(m, fase):
    MUSGO = "#6F9A48"
    pedra(m, (-5, 0, -5), (10, 2, 10), "base", "#7F7C78")
    pedra(m, (-4, 2, -4), (8, 5, 8), "coluna", PEDRA)
    c = pedra(m, (-5, 7, -5), (10, 1, 10), "mesa", "#9C9891")
    for x in range(0, 10, 3):                                              # o musgo que escorre da mesa
        c.ponto("cima", x, 0, MUSGO), c.ponto("cima", 9 - x, 9, MUSGO)
    for i, (x, z, w, d) in enumerate(((-5.3, -5.3, 3, 2), (3.2, 2.6, 2, 3), (-5.2, 3.4, 2, 2))):
        m.peca((x, 1.4, z), (w, 1, d), f"musgo{i}", 0.1).pintar(MUSGO, "palha")
    # o vaso, com a faixa da cor da região
    m.peca((-3, 8, -3), (6, 1, 6), "pe_do_vaso").pintar("#B5643C", "liso")
    m.tingir((-3.5, 9, -3.5), (7, 1, 7), "faixa").pintar(BRANCO, "liso").linha(0, tom(BRANCO, -0.1), passo=2)
    m.peca((-3, 10, -3), (6, 1, 6), "boca", 0.3).pintar("#C9784A", "liso").pintar(TERRA, "pedra", "cima", 1, 1, 4, 4)
    # as três estrelas na pedra, na frente e atrás: acesas as que já se tem
    for i, x in enumerate((-2.6, 0, 2.6)):
        tem = i < fase
        for s, z in ((1, -4.5), (-1, 3.5)):
            e = m.peca((x * s - 1, 3.5, z), (2, 2, 1), f"estrela{i}{s}", -0.1 if tem else -0.2, (0, 0, 45), (x * s, 4.5, z)).pintar("#FFC23D" if tem else "#4E4A47", "liso", brilha=tem)
            if tem:
                e.ponto("frente" if s > 0 else "tras", 0, 0, "#FFF0B0", True)
    # a muda, que já estava ali, e as penas
    for i, g in enumerate((20, 110, 200, 290)):
        m.peca((0.6, 11.2, -1), (4, 0, 2), f"folha{i}", 0.0, (0, g, 24), (0, 11.2, 0)).pintar("#6FAE4A", "liso").ponto("cima", 3, 0, "#8FCB5E").ponto("cima", 3, 1, "#5E9440")
    for i, (x, z, deita, curva, pedacos) in enumerate((
            (0.1, 0.8, -3, 13, ((1, 2), (3, 6), (3, 5), (2, 4))),
            (1.0, -0.1, 12, 18, ((1, 2), (3, 5), (3, 4), (2, 4))),
            (-1.0, -0.3, -12, -18, ((1, 2), (3, 5), (3, 4), (2, 4))))[:fase]):
        pluma(m, x, z, deita, curva, pedacos, f"pena{i}")


BLOCOS = {"pedreira": (pedreira, "_0 _1 _2 _3".split()), "toco": (toco, "_0 _1 _2 _3".split()), "estaca": (estaca, [""]), "bica": (bica, ["", "_aceso"]),
          "fole": (fole, ["", "_aceso"]), "dinamo": (dinamo, ["", "_aceso"]), "pesqueiro": (pesqueiro, [""]), "prancheta": (prancheta, [""]),
          "cocho": (cocho, "_0 _1 _2 _3".split()), "marco": (marco, "_0 _1 _2 _3".split())}
# na mão e no inventário: o estado que melhor diz o que ele é, e quanto encolher para caber no quadradinho
NO_ITEM = {"pedreira": ("_0", 0.54), "toco": ("_3", 0.52), "estaca": ("", 0.5), "bica": ("", 0.56), "fole": ("_aceso", 0.54), "dinamo": ("", 0.55),
           "pesqueiro": ("", 0.44), "prancheta": ("", 0.55), "cocho": ("_3", 0.56), "marco": ("_3", 0.46)}


def fazer(nome, sufixo):
    m = Movel(nome, 128)
    BLOCOS[nome][0](m, sufixo.endswith("aceso") if "_" in sufixo and not sufixo[-1].isdigit() else int(sufixo[1:]) if sufixo else 0)
    return m


def main():
    pasta = None
    args = sys.argv[1:]
    if args[:1] == ["--ver"]:
        pasta, args = Path(args[1]), args[2:]
        pasta.mkdir(parents=True, exist_ok=True)
    for nome in args or BLOCOS:
        for sufixo in BLOCOS[nome][1]:
            m = fazer(nome, sufixo)
            if pasta:
                ver_bloco(m, pasta / f"{nome}{sufixo}.png")
            else:
                m.salvar_bloco("trabalho", sufixo)
            print(f"{nome}{sufixo}: {len(m.caixas)} peças, folha {m.lado}")
        if not pasta:
            suf, tam = NO_ITEM[nome]
            arq = RECURSOS / "models/item" / f"{nome}.json"
            arq.write_text(json.dumps({"parent": f"galetocraft:block/trabalho/{nome}{suf}", "display": {
                "gui": {"rotation": [24, 212, 0], "translation": [0, -2.2, 0], "scale": [tam, tam, tam]}}}, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
