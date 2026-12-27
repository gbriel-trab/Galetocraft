"""Os oito enfeites dos baús do mapa rasgado, cada um de um povo: o cata-vento de papel (Japão), a matriosca de galetos (Rússia), o barquinho de
papiro (Egito antigo), a marionete (Rajastão), o vaso dos dois galos (Grécia antiga), a flauta dos Andes, a canoa dupla (Samoa) e o jardim no
vidro (Vila do Amanhã).

Uso, de dentro de ferramentas/: python3 gerar_enfeites_do_mapa.py              grava modelos, texturas, estados, itens e saques
                                python3 gerar_enfeites_do_mapa.py --ver FOLHA.png [nome…]   só desenha, para olhar

O cata-vento e a marionete se mexem: a parte parada é o bloco, e a que se mexe é um corpo de ossos, desenhado pelo jogo
(client/rasgado/EnfeiteRenderer). No item vai tudo junto.
"""
import json
import math
import sys
from pathlib import Path

from PIL import Image

from gente import FACES, LADOS, RECURSOS, Boneco, mistura, tom
from moveis import Movel, ver_bloco

PASTA = "enfeite_do_mapa"
DADOS = RECURSOS.parent.parent / "data/galetocraft"
GIROS = (("north", 0), ("east", 90), ("south", 180), ("west", 270))
MADEIRA, ESCURA, CLARA = "#8A5A34", "#54331E", "#BE915C"
VERMELHO, OURO, CREME, PRETO, VERDE, AZUL = "#C23A2E", "#E6B23E", "#F4E8C8", "#2B2226", "#5E8C46", "#2F6E9C"


class Peca:
    """Onde as peças caem: tudo num móvel só (o item), só as paradas (o bloco) ou só as que se mexem (o corpo de ossos)."""

    def __init__(self, nome, quais):
        self.quais = quais
        self.m = Boneco(nome, 64) if quais == "mexe" else Movel(nome, 128)

    def osso(self, nome, pivo, pai=None):
        if self.quais == "mexe":
            self.m.osso(nome, pai, pivo)

    def por(self, osso, origem, tam, nome, cor, material="madeira", inflar=0.0, giro=None, pivo=None):
        """osso=None: esta peça não se mexe."""
        if self.quais == ("parado" if osso else "mexe"):
            return None
        return self.m.caixa(osso if self.quais == "mexe" else "movel", origem, tam, nome, inflar, giro, pivo).pintar(cor, material)


def roda(p, osso, meio, altura, larg, alto, nome, cor, material, inflar=0.0, corte=None):
    """Um disco ou bojo: duas caixas cruzadas, para a quina não aparecer. Devolve as duas."""
    x, z = meio
    corte = corte or max(1, round(larg * 0.16))
    a = p.por(osso, (x - larg / 2, altura, z - larg / 2 + corte), (larg, alto, larg - 2 * corte), nome, cor, material, inflar)
    b = p.por(osso, (x - larg / 2 + corte, altura, z - larg / 2), (larg - 2 * corte, alto, larg), nome + "_b", cor, material, inflar + 0.01)
    return a, b


# ---------------------------------------------------------------- Japão: o cata-vento de papel dobrado, preso num pé de bambu

def cata_vento(p):
    roda(p, None, (0, 1.5), 0, 7, 2, "pe", MADEIRA, "madeira")
    q = p.por(None, (-0.5, 2, 1), (1, 8, 1), "bambu", "#8FAE5A", "madeira", 0.1)
    if q:
        for y in (2, 5):
            q.linha(y, tom("#8FAE5A", -0.3))
    p.osso("roda", (0, 9, 0))
    p.por("roda", (-0.5, 8.5, -0.5), (1, 1, 2), "eixo", MADEIRA, "madeira", -0.1)
    # seis pétalas de papel dobrado, em espiral: a folha de trás inteira, a da frente só com as dobras
    cores = (VERMELHO, OURO, "#2F6FA8")
    for folha, z in ((0, 0.0), (1, -0.7)):
        c = p.por("roda", (-7.5, 1.5, z), (15, 15, 0), f"folha{folha}", CREME, "liso")
        if not c:
            continue
        for x in range(15):
            for y in range(15):
                dx, dy = x - 7, 7 - y
                r = math.hypot(dx, dy)
                volta = (math.degrees(math.atan2(dx, dy)) - 7.5 * r + 360 * 4) % 360 / 60
                i, dentro = int(volta), volta % 1                           # de que pétala é, e onde nela (0 = a beira que corta o vento)
                cor = cores[i % 3]
                if r > 7.4 - 2.8 * dentro ** 2 or (folha and (dentro > 0.4 or r > 6.4)):
                    c.ponto("frente", x, y, None)
                else:
                    c.ponto("frente", x, y, mistura(cor, CREME, 0.72) if folha else tom(cor, 0.04 - 0.26 * dentro))
    p.por("roda", (-1, 8, -1.6), (2, 2, 1), "miolo", OURO, "liso", -0.1)


# ---------------------------------------------------------------- Rússia: a boneca que tem outra dentro, só que são galetos

def boneca(p, meio, alto, cor, saia, semente):
    """Um galeto de madeira pintada, redondo, de avental florido."""
    x, z = meio
    larg = max(3, round(alto * 0.62))
    corpo = max(2, round(alto * 0.5))
    a, b = roda(p, None, meio, 0, larg, corpo, f"corpo{semente}", cor, "liso")
    cab = max(2, larg - 2)
    topo = max(2, round(alto * 0.36))
    c, d = roda(p, None, meio, corpo, cab, topo, f"cabeca{semente}", cor, "liso") if cab >= 4 else (p.por(None, (x - cab / 2, corpo, z - cab / 2), (cab, topo, cab), f"cabeca{semente}", cor, "liso"), None)
    for q in (a, b):                                                        # o avental e a barra
        w, h = q.medida("frente")
        for yy in range(h):
            for xx in range(w):
                if abs(xx - (w - 1) / 2) < w * 0.36 and yy > 0:
                    q.ponto("frente", xx, yy, saia)
        q.linha(-1, tom(cor, -0.28))
        if h > 2 and w > 3:
            m = w // 2
            for dx, dy, k in ((0, 0, OURO), (-1, 0, VERMELHO), (1, 0, VERMELHO), (0, -1, VERMELHO), (0, 1, VERMELHO)):
                if 0 <= h // 2 + dy < h:
                    q.ponto("frente", m + dx - (w % 2 == 0), h // 2 + dy, k)
        for lado in ("direita", "esquerda"):                                # a asa, pintada
            w2, h2 = q.medida(lado)
            for i in range(min(3, h2)):
                for xx in range(1, max(2, w2 - 1 - i)):
                    q.ponto(lado, xx, min(h2 - 1, i + h2 // 4), tom(cor, 0.24 if i % 2 == 0 else -0.2))
    for q in (c, d):                                                        # o rosto claro, com dois olhos
        if not q:
            continue
        w, h = q.medida("frente")
        for yy in range(h):
            for xx in range(w):
                if w <= 2 or 0 < xx < w - 1 or 0 < yy < h - 1:
                    q.ponto("frente", xx, yy, CREME)
    olho = d or c
    w, h = olho.medida("frente")
    olho.ponto("frente", 0, h // 3, PRETO), olho.ponto("frente", w - 1, h // 3, PRETO)
    p.por(None, (x - 0.5, corpo + topo * 0.32, z - cab / 2 - 1), (1, 1, 1), f"bico{semente}", OURO, "liso", 0.1 if alto > 8 else -0.12)
    crista = max(1, round(alto * 0.17))
    p.por(None, (x - 0.5, corpo + topo, z - crista), (1, crista, 2 * crista), f"crista{semente}", VERMELHO, "liso", 0.1 if alto > 8 else -0.15)


BONECAS = ((13, "#C23A2E", "#F0C24C"), (9, "#2F6E9C", "#F4E8C8"), (7, "#5E8C46", "#F2C9C0"), (5, "#D98A2E", "#F4E8C8"))
FILA = ((-3.6, 2.4), (2.6, 1.4), (5.0, -3.4), (0.4, -4.6))


def matriosca(quantas):
    def f(p):
        for i in range(quantas):
            alto, cor, saia = BONECAS[i]
            boneca(p, (0, 0) if quantas == 1 else FILA[i], alto, cor, saia, i)
    return f


# ---------------------------------------------------------------- Egito antigo: o barco de feixes de papiro

def barco(p):
    feixe, corda, folha = "#CBB064", "#6E4F2C", "#93A650"

    def amarrado(q, cada=3, fase=1):
        for lado in ("frente", "tras", "cima", "baixo"):
            for x in range(fase, q.medida(lado)[0], cada):
                q.coluna(lado, x, corda)

    for j, z in enumerate((-2.5, -0.5, 1.5)):                               # três feixes compridos, amarrados lado a lado
        amarrado(p.por(None, (-4, 0.2 if j == 1 else 0.5, z), (8, 2, 1 + (j == 1)), f"feixe{j}", tom(feixe, (0.04, -0.05, 0.1)[j]), "palha", 0.35))
    for lado in (-1, 1):                                                    # as pontas sobem em arco e acabam numa flor de papiro
        x, y = 3.6 * lado, 1.6
        for i, (graus, comp, larg, inflar) in enumerate(((20, 3, 4, 0.1), (47, 3, 3, 0.0), (72, 3, 2, -0.1), (84, 2, 1, 0.1))):
            origem = (x - 0.6 if lado > 0 else x - comp - 0.4, y - (1 if larg > 1 else 0.5), -larg / 2)
            q = p.por(None, origem, (comp + 1, 2 if larg > 1 else 1, larg), f"ponta{lado}_{i}", tom(feixe, 0.05 * (i % 2)) if i < 2 else mistura(feixe, folha, (i - 1) * 0.5), "palha", inflar,
                      (0, 0, graus * lado), (x, y, 0))
            if i < 2:
                amarrado(q, 9, 1)
            x, y = x + lado * comp * math.cos(math.radians(graus)), y + comp * math.sin(math.radians(graus))
        q = p.por(None, (x - 1, y - 0.2, -1), (2, 1, 2), f"calice{lado}", folha, "palha", 0.1, (0, 0, 6 * lado), (x, y, 0))
        q = p.por(None, (x - 1.5, y + 0.8, -1.5), (3, 1, 3), f"flor{lado}", "#E3A6BE", "palha", 0.15, (0, 0, 6 * lado), (x, y, 0))
        q.linha(0, "#F6DCA0")
    p.por(None, (-3, 2.6, -2), (6, 1, 4), "esteira", "#E6D498", "palha", -0.1)
    c = p.por(None, (-2, 3.4, -1.5), (3, 3, 3), "cabana", "#D8B76A", "palha", 0.1)      # a cabaninha de esteira trançada
    for lado in LADOS:
        for x in range(3):
            for y in range(3):
                if (x + y) % 2:
                    c.ponto(lado, x, y, tom("#D8B76A", -0.18))
    c.ponto("frente", 1, 1, ESCURA), c.ponto("frente", 1, 2, ESCURA)
    p.por(None, (-2.5, 6.4, -2), (4, 1, 4), "teto", "#A97B3C", "palha", 0.0)
    p.por(None, (-1.5, 7.2, -2), (2, 1, 4), "cumeeira", "#A97B3C", "palha", -0.2)
    p.por(None, (3.2, 1.4, 2.2), (1, 7, 1), "remo", MADEIRA, "madeira", -0.28, (0, 0, -30), (3.7, 4, 2.7))
    p.por(None, (2.7, 0.2, 2.2), (2, 3, 1), "pa", CLARA, "madeira", -0.28, (0, 0, -30), (3.7, 4, 2.7))


# ---------------------------------------------------------------- Rajastão: a marionete de pano e madeira, pendurada no palquinho

def marionete(p):
    q = p.por(None, (-7, 0, -4), (14, 1, 9), "palco", MADEIRA, "madeira")
    for x in (-7, 6):
        p.por(None, (x, 1, 3), (1, 13, 1), f"esteio{x}", ESCURA, "madeira")
    p.por(None, (-8, 14, -3), (16, 1, 1), "vara", ESCURA, "madeira", -0.1)
    for x in (-7, 6):
        p.por(None, (x, 14, -3), (1, 1, 7), f"braco{x}", ESCURA, "madeira", -0.12)
    f = p.por(None, (-6, 1, 3.5), (12, 13, 0), "cortina", "#A8283A", "pano")    # o pano do fundo, com barra e espelhinhos
    if f:
        for lado in ("frente", "tras"):
            for x in range(12):
                for y in range(13):
                    if x % 3 == 0:
                        f.ponto(lado, x, y, tom("#A8283A", -0.2))
                    if y in (0, 11):
                        f.ponto(lado, x, y, OURO if (x + y) % 2 else "#E8792E")
                    elif y == 12:
                        f.ponto(lado, x, y, "#2E7F78")
                    elif (x % 6, y % 4) == (4, 3):
                        f.ponto(lado, x, y, "#DDF0F2")
    pele, saia = "#9A6238", "#E0762A"
    p.osso("boneco", (0, 14, -2.5))
    for i, (larg, y) in enumerate(((9, 1.6), (7, 3.6), (5, 5.6))):          # a saia rodada: a marionete do Rajastão não tem pernas
        a, b = roda(p, "boneco", (0, -2.5), y, larg, 2, f"saia{i}", (saia, "#C23A6E", saia)[i], "pano")
        for q in (a, b):
            if q:
                q.linha(-1, OURO)
                for lado in LADOS:
                    w, _ = q.medida(lado)
                    for x in range(1, w, 3):
                        q.ponto(lado, x, 0, "#DDF0F2" if i == 0 else tom(saia, 0.3))
    t = p.por("boneco", (-1.5, 7.4, -3.5), (3, 3, 2), "tronco", "#2E7F78", "pano")
    if t:
        t.linha(0, OURO), t.ponto("frente", 1, 1, OURO)
    c = p.por("boneco", (-1.5, 10.2, -4), (3, 3, 3), "cabeca", pele, "liso")
    if c:
        c.ponto("frente", 0, 1, PRETO), c.ponto("frente", 2, 1, PRETO), c.ponto("frente", 1, 2, VERMELHO), c.ponto("frente", 1, 0, VERMELHO)
    v = p.por("boneco", (-2, 11.8, -4.2), (4, 2, 4), "veu", "#D8315E", "pano", 0.0)
    if v:
        v.linha(1, OURO)
    p.por("boneco", (-2, 7.6, -1.6), (4, 5, 1), "veu_atras", "#D8315E", "pano", 0.0)
    for lado, v in (("d", -1), ("e", 1)):                                   # cada braço tem o seu fio, que sobe por trás da vara
        p.osso(f"braco_{lado}", (1.4 * v, 9.2, -2.6), "boneco"), p.osso(f"fio_{lado}", (4.6 * v, 9.2, -2.6), f"braco_{lado}")
        p.por(f"braco_{lado}", (1.3 if v > 0 else -4.3, 8.7, -3.1), (3, 1, 1), f"manga_{lado}", "#2E7F78", "pano", 0.15)
        p.por(f"braco_{lado}", (4.2 if v > 0 else -5.2, 8.7, -3.1), (1, 1, 1), f"mao_{lado}", pele, "liso", 0.05)
        p.por(f"fio_{lado}", (4.6 * v - 0.5, 9.0, -3.1), (1, 6, 1), f"fio_{lado}", CREME, "liso", -0.41)
    p.por("boneco", (-0.5, 13, -3.0), (1, 2, 1), "fio", CREME, "liso", -0.41)


# ---------------------------------------------------------------- Grécia antiga: o vaso de barro com dois galos frente a frente

GALO = """
.....r.r...
.....rrrr..
.....kkkk..
k....kkbkoo
kk...kkkk..
kkk..kkkrr.
k.kk.kkkkr.
k..kkkkkkk.
kk.kkbbkkk.
.kkkkkbbkk.
..kkkkkkkk.
...kkkkkk..
.....k.k...
.....k.k...
....rr.rr..
""".strip().split("\n")                                                     # olha para a direita


def vaso(cheio):
    barro, tinta = "#D07A45", "#2A1C1A"

    def f(p):
        roda(p, None, (0, 0), 0, 6, 1, "pe", tinta, "liso")
        roda(p, None, (0, 0), 1, 9, 2, "fundo", tinta, "liso")
        for q in roda(p, None, (0, 0), 3, 12, 8, "bojo", barro, "liso", corte=1):
            q.linha(-1, tinta)
            for lado in ("direita", "esquerda"):                            # dos lados, folhas compridas
                w, _ = q.medida(lado)
                for x in range(w):
                    for y in range(1, 7):
                        if (x + y // 2) % 4 == 0 and y < 6:
                            q.ponto(lado, x, y, tinta)
        # os dois galos, frente a frente, pretos no barro: na frente e atrás. Traço fino: aqui o desenho é a graça do vaso
        cena = [l + ".." + l[::-1] for l in GALO]
        for lado, z in (("north", 1.97), ("south", 14.03)):
            p.m.pintura(lado, (3, 4.1, z), (13, 10.35, z), cena, {"k": tinta, "r": "#8E2230", "o": CREME, "b": barro})
        for q in roda(p, None, (0, 0), 11, 9, 1, "ombro", barro, "liso"):
            for lado in LADOS:                                              # a barra de cima, em dentes
                for x in range(0, q.medida(lado)[0], 2):
                    q.ponto(lado, x, 0, tinta)
        roda(p, None, (0, 0), 12, 5, 2, "gargalo", tinta, "liso")
        for q in roda(p, None, (0, 0), 14, 7, 1, "boca", barro, "liso"):
            w, h = q.medida("cima")
            for x in range(w):
                for y in range(h):
                    if abs(x - (w - 1) / 2) < 2 and abs(y - (h - 1) / 2) < 2:
                        q.ponto("cima", x, y, tom(tinta, -0.3))
        for x in (-6, 5):                                                   # as duas alças
            p.por(None, (x, 9, -0.5), (1, 4, 1), f"alca{x}", tinta, "liso", 0.1)
            p.por(None, (-5 if x < 0 else 2, 12, -0.5), (3, 1, 1), f"braco{x}", tinta, "liso", 0.08)
        if cheio:
            for i, (x, z, g) in enumerate(((-1, 0, 14), (1, 0.6, -16), (0, -0.8, 2), (-1.4, 1, 26), (1.5, -0.6, -28))):
                p.por(None, (x - 0.5, 13, z - 0.5), (1, 6, 1), f"talo{i}", "#C9A44A", "palha", -0.3, (g * 0.4, 0, g), (x, 13, z))
                e = p.por(None, (x - 1, 18, z - 1), (2, 4, 2), f"espiga{i}", "#E3BC58", "palha", -0.4, (g * 0.4, 0, g), (x, 13, z))
                for lado in LADOS:
                    for y in (0, 2):
                        e.ponto(lado, (y // 2) % 2, y, "#B98A30")
    return f


# ---------------------------------------------------------------- Andes: os canudos de taquara, em escada, no pé de madeira

def flauta(p):
    p.por(None, (-6, 0, -2), (12, 1, 5), "pe", ESCURA, "madeira")
    p.por(None, (-5, 1, 1), (10, 2, 1), "encosto", MADEIRA, "madeira")
    cana = "#D9B96E"
    for i in range(7):
        alto = 13 - i
        for j, z in enumerate((-1.4, 0.4)):
            q = p.por(None, (-6 + i * 1.7, 1 + (j * 0.0), z), (2, alto - j * 2, 2), f"canudo{i}_{j}", tom(cana, (-0.05, 0.08)[(i + j) % 2] - 0.12 * j), "liso", -0.18)
            if q:
                q.ponto("cima", 0, 0, tom(cana, -0.5)), q.ponto("cima", 1, 1, tom(cana, -0.6)), q.ponto("cima", 1, 0, tom(cana, -0.5)), q.ponto("cima", 0, 1, tom(cana, -0.6))
                q.linha(0, tom(cana, 0.25))
                q.linha(max(3, (alto - j * 2) // 2 + 1), tom(cana, -0.25))
    faixa = p.por(None, (-6.4, 5, -1.9), (13, 3, 4), "faixa", "#B3263E", "pano", -0.12)     # a faixa tecida que amarra os canudos
    if faixa:
        for lado in LADOS:
            w, _ = faixa.medida(lado)
            for x in range(w):
                faixa.ponto(lado, x, 0, OURO if x % 2 else "#2B2226"), faixa.ponto(lado, x, 2, OURO if x % 2 else "#2B2226")
                faixa.ponto(lado, x, 1, ("#B3263E", "#F0E0C0", "#2E7F78", "#F0E0C0")[x % 4])
    for i, cor in enumerate(("#B3263E", OURO, "#2E7F78")):                  # a borla
        p.por(None, (-7.3, 1.2 + i * 1.3, -1 + 0.2 * i), (1, 2, 1), f"borla{i}", cor, "pano", -0.05)


# ---------------------------------------------------------------- Samoa: dois cascos, um estrado e a vela de esteira

def canoa(p):
    casco, vela = "#7B4A2A", "#E2CB90"
    for i, (z, comp) in enumerate(((-6, 16), (3, 13))):                     # um casco é mais comprido que o outro
        x = -comp / 2
        q = p.por(None, (x + 1, 0, z), (comp - 2, 3, 3), f"casco{i}", casco, "madeira")
        for lado in ("frente", "tras"):
            w, _ = q.medida(lado)
            for a in range(w):
                q.ponto(lado, a, 0, "#F0E0C0" if a % 3 else casco)
        p.por(None, (x, 1, z), (1, 3, 3), f"proa{i}", tom(casco, 0.1), "madeira", -0.35)
        p.por(None, (x + comp - 1, 1, z), (1, 3, 3), f"popa{i}", tom(casco, 0.1), "madeira", -0.35)
    for x in (-4, 3):
        p.por(None, (x, 3, -6), (1, 1, 12), f"travessa{x}", ESCURA, "madeira")
    t = p.por(None, (-4, 3.6, -4), (8, 1, 8), "estrado", "#C99A5E", "madeira")
    for x in range(0, 8, 2):
        for z in range(8):
            t.ponto("cima", x, z, tom("#C99A5E", -0.18))
    p.por(None, (-0.5, 4.5, 0.4), (1, 9, 1), "mastro", ESCURA, "madeira", -0.1)
    v = p.por(None, (-6.5, 4.5, 0), (13, 12, 0), "vela", vela, "palha")      # a vela em garra: a ponta embaixo e os dois chifres em cima
    for y in range(12):
        meia = 0.6 + 6.2 * ((11 - y) / 11) ** 0.8                           # meia largura nesta altura
        for x in range(13):
            d = abs(x - 6)
            if d > meia or y < 4.6 - 0.75 * d:
                v.ponto("frente", x, y, None)
            elif d > meia - 1:
                v.ponto("frente", x, y, "#8E5A30")
            elif (x + 2 * y) % 5 == 0:
                v.ponto("frente", x, y, tom(vela, -0.14))
    p.por(None, (1, 4.6, 1.4), (3, 2, 2), "cabana", "#B98A4A", "palha", -0.1)


# ---------------------------------------------------------------- Vila do Amanhã: um jardim inteiro debaixo de uma cúpula

def jardim(aceso):
    def f(p):
        base, luz = "#E9EEEA", "#58D6C4"
        for q in roda(p, None, (0, 0), 0, 12, 2, "base", base, "liso"):
            q.linha(0, tom(base, 0.05))
            for lado in LADOS:
                w, _ = q.medida(lado)
                for x in range(1, w, 3):
                    q.ponto(lado, x, 1, "#C9FFF2" if aceso else tom(luz, -0.35), aceso)
        roda(p, None, (0, 0), 2, 10, 1, "terra", "#5A4030", "pano")
        roda(p, None, (0, 0), 3, 9, 1, "musgo", "#6FA04A", "cabelo")
        q = p.por(None, (-3.6, 3.96, -3.4), (3, 0, 3), "lago", "#58B8D0", "liso", 0.0)
        if q:
            q.ponto("cima", 1, 1, "#D6F6FF"), q.ponto("cima", 0, 2, tom("#58B8D0", -0.15))
        roda(p, None, (1.8, 1.4), 4, 5, 1, "monte", "#7FB355", "cabelo")
        p.por(None, (1.4, 5, 1.0), (1, 4, 1), "tronco", "#7A5230", "madeira", 0.05)
        for i, (x, y, z, l, a) in enumerate(((-0.6, 8, -0.8, 5, 2), (0.4, 9.6, 0.2, 3, 2), (2.4, 7.4, 1.4, 3, 1))):
            p.por(None, (x, y, z), (l, a, l - (i == 0)), f"copa{i}", ("#5E9A4C", "#74B25A", "#5E9A4C")[i], "cabelo", 0.1)
        for i, (x, z, cor) in enumerate(((-2.6, 1.8, "#F0B0C8"), (-0.8, -3.6, "#F6D35A"), (3.4, -2.6, "#F0B0C8"))):
            p.por(None, (x, 4, z), (1, 1, 1), f"flor{i}", cor, "liso", -0.22)
        p.por(None, (-3.4, 4, 2.4), (2, 1, 2), "pedra", "#9AA0A0", "pedra", -0.15)
        if aceso:                                                           # os vaga-lumes
            for i, (x, y, z) in enumerate(((-3, 8, -2), (2.6, 11, -1.6), (-2, 11, 2), (3.4, 6.4, -3))):
                p.por(None, (x, y, z), (1, 1, 1), f"luz{i}", "#FFF2A0", "liso", -0.32).pintar("#FFF2A0", "liso", brilha=True)
        # o vidro: só o contorno e os reflexos; o resto é vazio
        for nome, x, y, l, a in (("cupula", -5.5, 3, 11, 8), ("cupula2", -4.5, 11, 9, 2), ("cupula3", -2.5, 13, 5, 1)):
            q = p.por(None, (x, y, x), (l, a, l), nome, "#DDF6F6", "liso", 0.0)
            for lado in FACES:
                w, h = q.medida(lado)
                for yy in range(h):
                    for xx in range(w):
                        risco = lado in LADOS and nome == "cupula" and (xx, yy) in ((2, 3), (3, 2), (4, 1), (7, 6), (8, 5))
                        beira = (xx in (0, w - 1) or yy in (0, h - 1)) if lado in ("cima", "baixo") else yy == 0 or nome == "cupula" and xx in (0, w - 1)
                        if lado == "baixo" or not (risco or beira):
                            q.ponto(lado, xx, yy, None)
                        elif risco:
                            q.ponto(lado, xx, yy, "#FFFFFF")
                        else:
                            q.ponto(lado, xx, yy, "#BFE6E6" if lado in LADOS else "#D8F4F4")
        roda(p, None, (0, 0), 14, 3, 1, "botao", OURO, "metal", -0.1)
    return f


BLOCOS = {
    "cata_vento": ("", cata_vento), "matriosca": ("", matriosca(1)), "matriosca_2": ("", matriosca(2)), "matriosca_3": ("", matriosca(3)), "matriosca_4": ("", matriosca(4)),
    "barco_de_papiro": ("", barco), "marionete": ("", marionete), "vaso_dos_galos": ("", vaso(False)), "vaso_dos_galos_cheio": ("", vaso(True)), "flauta_dos_andes": ("", flauta),
    "canoa_dupla": ("", canoa), "jardim_no_vidro": ("", jardim(False)), "jardim_no_vidro_aceso": ("", jardim(True)),
}
MEXEM = ("cata_vento", "marionete")


def fazer(nome, quais="tudo"):
    p = Peca(nome, quais)
    BLOCOS[nome][1](p)
    return p.m


def escrever(arquivo, dado):
    arquivo.parent.mkdir(parents=True, exist_ok=True)
    arquivo.write_text(json.dumps(dado, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


# no inventário: tamanho e quanto desce
NO_ITEM = {"cata_vento": (0.62, -0.6), "matriosca": (0.72, -0.4), "barco_de_papiro": (0.62, 0.0), "marionete": (0.58, -0.6), "vaso_dos_galos": (0.62, -0.4),
           "flauta_dos_andes": (0.64, -0.6), "canoa_dupla": (0.6, -0.8), "jardim_no_vidro": (0.62, -0.6)}


def gravar():
    def modelo(nome, y=0):
        return {"model": f"galetocraft:block/{PASTA}/{nome}"} | ({"y": y} if y else {})

    for nome in BLOCOS:
        fazer(nome, "parado" if nome in MEXEM else "tudo").salvar_bloco(PASTA)
    for nome in MEXEM:                                                      # o que se mexe é um corpo de ossos; no item vai tudo
        fazer(nome, "mexe").salvar("enfeite")
        fazer(nome).salvar_bloco(PASTA, "_inteiro")
    e = RECURSOS / "blockstates"
    for nome in ("cata_vento", "marionete", "barco_de_papiro", "canoa_dupla"):
        escrever(e / f"{nome}.json", {"variants": {f"facing={l}": modelo(nome, y) for l, y in GIROS}})
    escrever(e / "flauta_dos_andes.json", {"variants": {f"facing={l}": modelo("flauta_dos_andes", y) for l, y in GIROS}})
    escrever(e / "matriosca.json", {"variants": {f"facing={l},quantas={n}": modelo("matriosca" + ("" if n == 1 else f"_{n}"), y) for l, y in GIROS for n in range(1, 5)}})
    for nome, estado, outro in (("vaso_dos_galos", "cheio", "_cheio"), ("jardim_no_vidro", "aceso", "_aceso")):
        escrever(e / f"{nome}.json", {"variants": {f"facing={l},{estado}={a}": modelo(nome + s, y) for l, y in GIROS for a, s in (("false", ""), ("true", outro))}})
    for nome, (tam, desce) in NO_ITEM.items():
        escrever(RECURSOS / "models/item" / f"{nome}.json", {"parent": f"galetocraft:block/{PASTA}/{nome}" + ("_inteiro" if nome in MEXEM else ""), "display": {
            "gui": {"rotation": [22, 212, 0], "translation": [0, desce, 0], "scale": [tam] * 3}}})
        escrever(RECURSOS / "items" / f"{nome}.json", {"model": {"type": "minecraft:model", "model": f"galetocraft:item/{nome}"}})
        escrever(DADOS / "loot_table/blocks" / f"{nome}.json", {"type": "minecraft:block", "pools": [
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"galetocraft:{nome}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


if __name__ == "__main__":
    args = sys.argv[1:]
    if args[:1] == ["--ver"]:
        ims = []
        for nome in args[2:] or BLOCOS:
            m = fazer(nome)
            f = Path(args[1]).with_name(f"_{nome}.png")
            ims.append(ver_bloco(m, f, 8, ((0, -8), (32, -24), (-32, -24))))
            f.unlink()
            print(f"{nome}: {len(m.caixas)} peças, folha {m.lado}")
        l = max(i.width for i in ims)
        colunas = 1 if len(ims) < 3 else 2
        linhas = [ims[i:i + colunas] for i in range(0, len(ims), colunas)]
        folha = Image.new("RGB", (l * colunas, sum(max(i.height for i in q) + 6 for q in linhas)), (150, 176, 140))
        y = 0
        for q in linhas:
            for x, i in enumerate(q):
                folha.paste(i, (x * l, y))
            y += max(i.height for i in q) + 6
        folha.save(args[1])
    else:
        gravar()
