"""As 40 receitas de voz. O tom de cada uma é o da tabela de entidade/Vozes.java; a matéria é o bicho.

Uma sílaba é (sílaba, segundos, tom, pausa depois, força, o que muda na voz). O tom conta em semitons a partir da nota da espécie:
um número, (de, até) ou {fração do tempo: tom}. Os seis sons de cada uma são funções da semente.
"""
import numpy as np

from ave import TAXA, curva, tempo
from materia import CRISTAL, batida, bolha, bolhas, chiado, eco, estalos, longe, rangido, roda_dentada, sino, trovao
from voz import Frase, Voz

RECEITAS = {}


def sorte(s):
    return np.random.default_rng(s + 77)


def receita(id_, linha, voz, cantos, materia=None, **mais):
    """cantos: {som: [sílabas]}; materia(som, frase, sorte) põe a camada da espécie em cima e devolve o som."""
    def faz(som):
        def pronto(semente):
            f = Frase(voz, cantos[som], semente, folga=mais.get("folga", {}).get(som, 0.0))
            s = materia(som, f, sorte(semente)) if materia else None
            return f.som if s is None else s
        return pronto
    RECEITAS[id_] = {"linha": linha, "voz": voz, **{som: faz(som) for som in ("chamado_1", "chamado_2", "canto", "dor", "queda", "alegria")}, **{k: v for k, v in mais.items() if k != "folga"}}


CACAREJO = {"cede": 2.3, "entra": 0.006, "sai": 0.03, "sobe": 1.2, "cai": -2.5}


def caca(*notas):
    """Sílabas de cacarejo: batem e somem, como a galinha à toa no terreiro."""
    return [(n[0], n[1], n[2], n[3] if len(n) > 3 else 0.0, n[4] if len(n) > 4 else 1.0, {**CACAREJO, **(n[5] if len(n) > 5 else {})}) for n in notas]


def incha(pico, dura, larg=0.35):
    """Uma força que cresce até o pico e some."""
    return lambda x: np.exp(-0.5 * ((np.asarray(x) - pico) / (larg * dura)) ** 2)


# ---------------------------------------------------------------- 1 Pirococó: príncipe de brasa
def _(som, f, r):
    fim = f.marcas[-1][0]; f.cresce({"canto": 0.45, "queda": 0.35}.get(som, 0.12)); d = len(f.som) / TAXA
    if som == "canto":
        f.soma(estalos(d, 34, r, cor=(1500, 3800), forca=lambda x: 0.12 + float(incha(fim + 0.75, 1.0, 0.36)(x))), 0, 0.85)
        t = tempo(d); f.soma(chiado(len(t), [(420, 0.7, 1), (1100, 0.6, 0.35)], r) * incha(fim + 0.55, 1.0, 0.4)(t), 0, 0.10)
    else:
        f.soma(estalos(d, 15, r, cor=(1400, 3400)), 0, 0.42 if som.startswith("chamado") else 0.55)


receita("pirococo", "Fanfarra de príncipe; no fim da nota, a brasa estala.", Voz(1.03, brilho=0.3, sobe=-3, cai=-3, treme=(0.45, 6.0)), {
    "chamado_1": caca(("ko", 0.075, -8, 0.10), ("ko", 0.075, -8, 0.10), ("kó", 0.15, (-4, -7))),
    "chamado_2": caca(("ko", 0.08, -7, 0.09), ("kó", 0.13, (-7, -10))),
    "canto": [("ko", 0.12, 0, 0.035), ("ko", 0.12, 0, 0.035), ("ré", 0.17, (4, 5), 0.02), ("kóo", 0.95, {0: 9, 0.12: 9, 0.6: 8.6, 1: 5})],
    "dor": [("ké", 0.24, {0: 4, 0.2: 7, 1: -2})],
    "queda": [("kóo", 0.95, {0: 3, 0.15: 5, 1: -9})],
    "alegria": [("ko", 0.08, 0, 0.02), ("ko", 0.08, 4, 0.02), ("ké", 0.08, 7, 0.02), ("ré", 0.34, {0: 12, 0.5: 12, 1: 10})]}, _)


# ---------------------------------------------------------------- 2 Cocórrego: flauta de bambu, água por baixo
def _(som, f, r):
    f.cresce(0.25 if som in ("canto", "queda") else 0.1); d = len(f.som) / TAXA
    f.soma(bolhas(d, {"canto": 9, "queda": 11}.get(som, 8), r, de=(260, 480), sobe=(1.5, 2.2)), 0, 0.36)
    if som in ("canto", "alegria"):
        f.soma(bolha(720, 1500, 0.07, r), d - 0.20, 0.45)


receita("cocorrego", "Flauta de bambu, com água correndo por baixo.", Voz(0.73, brilho=1.7, sopro=0.09, veludo=0.42, rouco=0.003, sobe=-4.5, cai=-1, treme=(0.55, 4.6), entra=0.045, sai=0.12), {
    "chamado_1": [("hu", 0.26, {0: -5, 0.5: 0, 1: 0})],
    "chamado_2": [("hu", 0.14, 0, 0.02), ("ho", 0.24, {0: 1, 0.5: 0, 1: -4})],
    "canto": [("ho", 0.32, 0, 0.0), ("o", 0.18, 1, 0.0), ("o", 0.26, 5, 0.02), ("ho", 1.15, {0: 7, 0.55: 7, 0.8: 8, 1: 5})],
    "dor": [("ho", 0.26, {0: 5, 0.25: 7, 1: -3})],
    "queda": [("ho", 1.0, {0: 5, 0.3: 1, 0.6: 0, 1: -9})],
    "alegria": [("hu", 0.12, 0, 0.0), ("u", 0.12, 5, 0.0), ("u", 0.12, 7, 0.0), ("ho", 0.36, {0: 12, 1: 12})]}, _)


# ---------------------------------------------------------------- 3 Esporocó: sopro macio e poeirinha
def _(som, f, r):
    f.cresce(0.3 if som in ("canto", "alegria") else 0.1); d = len(f.som) / TAXA; t = tempo(d)
    for onde, dura, _, forca in f.marcas:
        n = int(min(0.16, dura) * TAXA); f.soma(chiado(n, [(900, 0.8, 1), (2600, 0.6, 0.25)], r) * np.sin(np.linspace(0, np.pi, n) ** 0.7 * np.pi ** 0.3) ** 2, max(0, onde - 0.02), 0.34 * forca)
    if som in ("canto", "alegria", "queda"):
        po = estalos(d, 60, r, cor=(4200, 6800), some=(0.004, 0.012), forca=lambda x: float(incha(d - 0.4, d, 0.2)(x))); f.soma(po, 0, 0.26)


receita("esporoco", "Sopro macio de jardim, que solta uma poeirinha no fim.", Voz(1.13, brilho=0.55, sopro=0.10, veludo=0.22, oco=0.88, sobe=-1.2, cai=-1.2, entra=0.035, sai=0.12, treme=(0.3, 5.0)), {
    "chamado_1": [("hu", 0.13, -3, 0.05), ("hu", 0.18, (0, -2))],
    "chamado_2": [("ho", 0.24, {0: -5, 0.6: 0, 1: -1})],
    "canto": [("hu", 0.16, 0, 0.03), ("hu", 0.16, 4, 0.03), ("ho", 0.22, 7, 0.03), ("hó", 0.95, {0: 9, 0.35: 9, 0.6: 7, 1: 4})],
    "dor": [("ho", 0.24, {0: 3, 0.2: 6, 1: -3})],
    "queda": [("ho", 0.95, {0: 4, 0.4: 0, 1: -10})],
    "alegria": [("hu", 0.11, 4, 0.02), ("hu", 0.11, 7, 0.02), ("hu", 0.11, 9, 0.02), ("ho", 0.34, {0: 12, 1: 9})]}, _)


# ---------------------------------------------------------------- 4 Cocórak: a serra que ronca
PEDRA = [(410, 1), (655, 0.6), (1130, 0.4), (1870, 0.18)]


def _(som, f, r):
    f.cresce(0.12)
    for i, (onde, dura, _, forca) in enumerate(f.marcas):
        k = r.uniform(0.9, 1.12); f.soma(batida([(c * k, p) for c, p in PEDRA], 0.026, r, 0.5), onde, (0.9 if som in ("canto", "alegria") else 0.5) * forca)
    if som in ("canto", "queda"):
        onde = f.marcas[-1][0] + f.marcas[-1][1] - 0.08
        for i in range(3): f.soma(batida([(c * (1.25 - 0.13 * i), p) for c, p in PEDRA], 0.022, r, 0.5), onde + 0.075 * i, 0.55 - 0.14 * i)


receita("cocorak", "Ronco fundo de serra, com pedra batendo em pedra.", Voz(0.63, brilho=0.35, ronco=0.55, rouco=0.007, sobe=-2, cai=-3, treme=(0.2, 4.5)), {
    "chamado_1": caca(("ko", 0.13, -4, 0.12), ("ko", 0.17, (-4, -7))),
    "chamado_2": [("ró", 0.30, {0: -5, 0.4: -2, 1: -6}, 0.0, 1.0, {"cede": 1.2})],
    "canto": [("kó", 0.20, 0, 0.08), ("kó", 0.20, 0, 0.08), ("ra", 0.30, (3, 5), 0.0), ("aó", 0.85, {0: 5, 0.3: 5, 1: -3})],
    "dor": [("ka", 0.26, {0: 2, 0.2: 4, 1: -4})],
    "queda": [("raó", 1.0, {0: 2, 0.2: 3, 1: -8})],
    "alegria": [("kó", 0.13, 0, 0.05), ("kó", 0.13, 0, 0.05), ("ra", 0.34, {0: 4, 0.5: 7, 1: 5})]}, _)


# ---------------------------------------------------------------- 5 Cocórion: a lâmina de vento
def _(som, f, r):
    f.cresce(0.35 if som in ("canto", "alegria") else 0.08); d = len(f.som) / TAXA
    for i, (onde, dura, tons, forca) in enumerate(f.marcas):
        # o ar que a lâmina corta: um sopro que sobe junto
        n = int((min(dura, 0.22) + 0.06) * TAXA); t = np.arange(n) / TAXA; u = t / t[-1]
        a, b = (chiado(n, [(c, 0.28, 1)], r) for c in (1100, 2600)); f.soma((a * (1 - u) + b * u) * np.sin(np.pi * u ** 0.8) ** 2, max(0, onde - 0.05), 0.20 * forca)
    if som in ("canto", "alegria"):
        f.soma(sino(2350, 0.6, ((1, 1, 1), (1.51, 0.6, 0.8), (2.07, 0.35, 0.6)), 0.16), f.marcas[-1][0], 0.20)


receita("cocorion", "Assobio rápido e afiado, como vento cortando capim.", Voz(1.22, brilho=1.7, sopro=0.07, veludo=0.22, rouco=0.002, sobe=-5, cai=-4, entra=0.010, sai=0.06, treme=(0.25, 7.5)), {
    "chamado_1": [("i", 0.13, {0: -6, 0.7: 1, 1: 0})],
    "chamado_2": [("i", 0.09, (-4, 0), 0.05), ("i", 0.12, (0, -5))],
    "canto": [("i", 0.10, (-2, 5), 0.045), ("i", 0.10, (-2, 5), 0.045), ("i", 0.13, (3, 10), 0.03), ("ié", 0.72, {0: 12, 0.12: 12, 0.5: 10, 1: 3})],
    "dor": [("ié", 0.20, {0: 9, 0.2: 10, 1: -1})],
    "queda": [("ió", 0.85, {0: 9, 0.35: 4, 0.45: 5, 1: -9})],
    "alegria": [("i", 0.08, (0, 5), 0.03), ("i", 0.08, (5, 9), 0.03), ("i", 0.28, {0: 9, 0.4: 14, 1: 12})]}, _)


# ---------------------------------------------------------------- 6 Cocórvolt: zumbe parado e corta
def zumbido(fundo=0.75):
    def pele(som, t, altura, r):
        rede = 0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 60 * t)) * np.abs(np.sin(2 * np.pi * 60 * t)) ** 0.35
        return som * (1 - fundo * rede)
    return pele


def _(som, f, r):
    f.cresce(0.12)
    for onde, dura, _, forca in f.marcas:
        for q, k in ((onde, 1.0), (onde + dura - 0.012, 0.7)):
            f.soma(batida([(1650, 1), (2700, 0.5)], 0.004, r, 1.2), q, 0.55 * k * forca)
    if som == "canto":
        fim = f.marcas[-1][0] + f.marcas[-1][1]
        for i in range(4): f.soma(batida([(1500 + 260 * i, 1)], 0.004, r, 1.2), fim + 0.022 * i, 0.4 - 0.08 * i)


receita("cocorvolt", "Zumbe parado, feito trovoada longe, e corta de repente.", Voz(0.85, brilho=0.4, veludo=0.0, rouco=0.0, sobe=0, cai=0, entra=0.006, sai=0.014, treme=(0.0, 5), pele=zumbido()), {
    "chamado_1": [("o", 0.20, -5, 0.04), ("é", 0.07, 2)],
    "chamado_2": [("é", 0.06, 0, 0.04), ("é", 0.06, 0, 0.04), ("o", 0.17, (-5, -5.5))],
    "canto": [("o", 0.46, (0, 0.5), 0.07, 0.8), ("é", 0.07, 7, 0.045), ("é", 0.07, 7, 0.045), ("éa", 0.62, {0: 12, 0.75: 12, 1: 5})],
    "dor": [("é", 0.09, 7, 0.02), ("a", 0.13, (3, -3))],
    "queda": [("a", 0.26, (5, 3), 0.05), ("a", 0.18, (1, -1), 0.06, 0.8), ("o", 0.34, (-4, -10), 0.0, 0.65)],
    "alegria": [("é", 0.06, 0, 0.03), ("é", 0.06, 5, 0.03), ("é", 0.06, 7, 0.03), ("é", 0.24, 12)]}, _)


# ---------------------------------------------------------------- 7 Taturico: casco que estala
CASCO = [(560, 1), (910, 0.55), (1480, 0.2)]


def _(som, f, r):
    for onde, dura, _, forca in f.marcas:
        f.soma(batida(CASCO, 0.02, r, 0.25), onde, 0.85 * forca)
    if som in ("canto", "alegria", "queda"):
        fim = f.marcas[-1][0] + f.marcas[-1][1] * (0.55 if som == "canto" else 0.4); f.cresce(0.22)
        f.soma(roda_dentada(0.34, {0: 30, 0.34: 17}, CASCO, 0.012, r, forca=lambda x: 1 - x / 0.42, estalo=0.4), fim, 0.42)
    else: f.cresce(0.06)


receita("taturico", "Fala pelo nariz e bate no casco: toc, toc.", Voz(0.98, tamanho=1.14, brilho=0.5, nasal=0.9, sobe=-1.5, cai=-2, sopro=0.07, treme=(0.2, 5)), {
    "chamado_1": caca(("tu", 0.07, -9, 0.07), ("tu", 0.07, -9, 0.07), ("to", 0.10, (-7, -10))),
    "chamado_2": caca(("tu", 0.07, -7, 0.05), ("tu", 0.07, -9, 0.14), ("tu", 0.09, (-7, -10))),
    "canto": [("to", 0.10, -3, 0.035), ("to", 0.10, -3, 0.035), ("tu", 0.10, 0, 0.035), ("to", 0.10, -3, 0.05), ("tó", 0.62, {0: 4, 0.35: 3, 1: -5})],
    "dor": [("tó", 0.22, {0: 2, 0.2: 4, 1: -5})],
    "queda": [("tó", 0.80, {0: 1, 0.2: 2, 1: -10})],
    "alegria": [("tu", 0.08, -3, 0.03), ("tu", 0.08, 0, 0.03), ("tu", 0.08, -3, 0.03), ("tó", 0.26, {0: 4, 1: 5})]}, _)


# ---------------------------------------------------------------- 8 Axococó: bolha de lagoa
def gargarejo(som, t, altura, r):
    return som * (1 - 0.55 * np.clip((t - 0.08) / 0.12, 0, 1) * (0.5 + 0.5 * np.sin(2 * np.pi * 19 * t)))


def _(som, f, r):
    f.cresce(0.2); d = len(f.som) / TAXA
    f.soma(bolhas(d, 13 if som == "canto" else 10, r, de=(520, 900), sobe=(1.5, 2.1)), 0, 0.42)


receita("axococo", "Bolhinhas que sobem e estouram dentro da lagoa.", Voz(1.45, brilho=1.5, sopro=0.02, veludo=0.05, rouco=0.002, sobe=-7, cai=2.5, entra=0.02, sai=0.05, treme=(0.7, 6.5)), {
    "chamado_1": [("bu", 0.10, (-9, -3), 0.05), ("bu", 0.12, (-7, 0))],
    "chamado_2": [("bui", 0.17, {0: -9, 0.6: -4, 1: 1})],
    "canto": [("bu", 0.11, (-7, 0), 0.035), ("bu", 0.11, (-5, 2), 0.035), ("bui", 0.13, (-2, 5), 0.035), ("bóu", 0.80, {0: 3, 0.15: 7, 0.6: 5, 1: 2}, 0.0, 1.0, {"pele": gargarejo, "cai": -1})],
    "dor": [("bu", 0.20, {0: 0, 0.25: 5, 1: -5}, 0.0, 1.0, {"cai": -1})],
    "queda": [("bóu", 0.85, {0: 3, 0.2: 5, 1: -11}, 0.0, 1.0, {"pele": gargarejo, "cai": -2})],
    "alegria": [("bu", 0.08, (-5, 0), 0.025), ("bu", 0.08, (-1, 4), 0.025), ("bu", 0.08, (2, 7), 0.025), ("bi", 0.20, {0: 5, 0.6: 9, 1: 12})]}, _)


# ---------------------------------------------------------------- 9 Vagaló: a luz que pisca
def pisca(vezes=9.0):
    def pele(som, t, altura, r):
        return som * np.clip(0.5 + 1.1 * np.cos(2 * np.pi * vezes * t), 0, 1) ** 1.2
    return pele


def _(som, f, r):
    f.cresce(0.3 if som in ("canto", "alegria") else 0.12); canto = som in ("canto", "alegria")
    for i, (onde, dura, _, forca) in enumerate(f.marcas):
        f.soma(sino(f.hz(i) * 2, 0.45, ((1, 1, 1), (2.76, 0.25, 0.5)), 0.12), onde, (0.34 if canto else 0.24) * forca)


receita("vagalo", "Notinhas que acendem e apagam, feito vaga-lume.", Voz(1.74, brilho=1.45, sopro=0.02, veludo=0.04, rouco=0.001, sobe=-1, cai=-0.5, entra=0.008, sai=0.03, treme=(0.0, 6)), {
    "chamado_1": [("u", 0.06, -7, 0.06), ("u", 0.06, -3)],
    "chamado_2": [("u", 0.05, -3, 0.05), ("u", 0.05, -3, 0.05), ("u", 0.08, -7)],
    "canto": [("u", 0.07, -5, 0.055), ("u", 0.07, -5, 0.055), ("u", 0.07, -1, 0.055), ("u", 0.07, 2, 0.055), ("u", 0.07, -1, 0.055), ("uo", 0.75, {0: 4, 0.7: 4, 1: 2}, 0.0, 1.0, {"pele": pisca()})],
    "dor": [("e", 0.08, 3, 0.03), ("u", 0.12, (0, -8))],
    "queda": [("uo", 0.85, {0: 0, 0.2: 1, 1: -13}, 0.0, 1.0, {"pele": pisca(7.0)})],
    "alegria": [("u", 0.05, -5, 0.035), ("u", 0.05, -1, 0.035), ("u", 0.05, 2, 0.035), ("u", 0.05, 4, 0.035), ("i", 0.16, 7)]}, _)


# ---------------------------------------------------------------- 10 Morcegalo: o eco da gruta
def _(som, f, r):
    for onde, dura, _, forca in f.marcas[:1]:
        f.soma(roda_dentada(0.12, 26, [(420, 1), (760, 0.4)], 0.006, r, estalo=0.8), onde, 0.22)
    vezes = {"canto": 4, "queda": 3, "alegria": 3}.get(som, 2)
    return eco(f.som, 0.135, 0.46, vezes, abafa=2300)


receita("morcegalo", "Pio que desce, e a gruta devolve o eco.", Voz(1.90, brilho=1.15, sopro=0.04, rouco=0.002, sobe=1.5, cai=-3, entra=0.008, sai=0.05, treme=(0.2, 7)), {
    "chamado_1": [("i", 0.10, (-3, -11))],
    "chamado_2": [("i", 0.07, (-3, -9), 0.05), ("i", 0.09, (-5, -12))],
    "canto": [("i", 0.10, (1, -8), 0.06), ("i", 0.10, (1, -8), 0.06), ("i", 0.13, (4, -5), 0.05), ("ió", 0.48, {0: 5, 0.3: 1, 1: -12})],
    "dor": [("ié", 0.17, {0: 3, 0.15: 4, 1: -9})],
    "queda": [("ió", 0.75, {0: 2, 0.3: -3, 1: -17})],
    "alegria": [("i", 0.07, (-5, 0), 0.04), ("i", 0.07, (-1, 4), 0.04), ("i", 0.20, {0: 2, 0.4: 5, 1: 0})]}, _)


# ---------------------------------------------------------------- 11 Espinhocó: resmungo e chocalho de espinho
ESPINHO = [(1900, 1), (2850, 0.45)]


def _(som, f, r):
    f.cresce(0.28 if som in ("canto", "alegria", "queda") else 0.14); fim = f.marcas[-1][0] + f.marcas[-1][1]
    if som == "canto":
        f.soma(roda_dentada(0.18, 46, ESPINHO, 0.006, r, forca=incha(0.09, 0.18, 0.3), solto=0.12), f.marcas[2][0] - 0.02, 0.42)
        f.soma(roda_dentada(0.62, {0: 34, 0.62: 52}, ESPINHO, 0.006, r, forca=incha(0.36, 0.62, 0.28), solto=0.12), fim - 0.42, 0.55)
    else:
        d = 0.22 if som.startswith("chamado") else 0.32
        f.soma(roda_dentada(d, 44, ESPINHO, 0.006, r, forca=incha(d / 2, d, 0.3), solto=0.12), fim - d * 0.45, 0.42)


receita("espinhoco", "Resmunga rouco e chacoalha os espinhos.", Voz(1.25, brilho=0.5, rouco=0.020, ronco=0.28, sopro=0.12, veludo=0.2, sobe=-2, cai=-3, treme=(0.2, 5)), {
    "chamado_1": caca(("ko", 0.09, (-8, -10), 0.06), ("ko", 0.12, (-8, -11))),
    "chamado_2": caca(("ro", 0.17, {0: -11, 0.6: -7, 1: -10}, 0.0, 1.0, {"cede": 0.8})),
    "canto": [("ko", 0.10, -2, 0.03), ("ko", 0.10, 0, 0.06), ("ri", 0.12, 2, 0.05), ("kó", 0.70, {0: 5, 0.4: 4, 1: -3})],
    "dor": [("ké", 0.22, {0: 1, 0.2: 3, 1: -6})],
    "queda": [("kó", 0.85, {0: 0, 0.2: 2, 1: -11})],
    "alegria": [("ko", 0.08, -3, 0.03), ("ko", 0.08, 0, 0.03), ("ré", 0.26, {0: 4, 0.6: 6, 1: 4})]}, _)


# ---------------------------------------------------------------- 12 Salambrasa: preguiça de borralho
def borralho(som, t, altura, r):
    """Começa rangendo devagar, como quem acorda, e a voz só firma depois."""
    acorda = np.exp(-t / 0.13); return som * (1 - acorda * 0.85 * (np.sin(np.pi * np.cumsum(np.full_like(t, 27 / TAXA))) ** 2 < 0.55))


def _(som, f, r):
    f.cresce(0.5 if som in ("canto", "queda") else 0.18); d = len(f.som) / TAXA; t = tempo(d); fim = f.marcas[-1][0] + f.marcas[-1][1]
    f.soma(estalos(d, 9, r, cor=(1000, 2400), some=(0.003, 0.010)), 0, 0.45)
    f.soma(chiado(len(t), [(3300, 0.45, 1), (5200, 0.4, 0.4)], r) * incha(fim + 0.02, 1.0, 0.16 if som in ("canto", "queda") else 0.06)(t), 0, 0.13)


receita("salambrasa", "Canto preguiçoso de borralho, que termina num chiado morno.", Voz(1.08, brilho=0.8, sopro=0.08, veludo=0.2, rouco=0.006, sobe=-1, cai=-2, entra=0.03, sai=0.16, treme=(0.25, 4.2), pele=borralho), {
    "chamado_1": [("uo", 0.30, {0: -9, 0.6: -6, 1: -8})],
    "chamado_2": [("o", 0.38, {0: -5, 0.3: -4, 1: -10})],
    "canto": [("uo", 0.42, (-7, -2), 0.02), ("a", 0.26, 0, 0.02), ("aó", 1.10, {0: 4, 0.25: 4, 0.6: 0, 1: -7})],
    "dor": [("a", 0.26, {0: 0, 0.25: 4, 1: -5})],
    "queda": [("aó", 1.05, {0: 1, 0.2: 1, 1: -12})],
    "alegria": [("uo", 0.18, (-5, 0), 0.02), ("a", 0.40, {0: 2, 0.4: 7, 1: 4})]}, _)


# ---------------------------------------------------------------- 13 Quartzaló: tine como cristal
def _(som, f, r):
    f.cresce({"canto": 0.6, "alegria": 0.5}.get(som, 0.3))
    for i, (onde, dura, _, forca) in enumerate(f.marcas):
        f.soma(sino(f.hz(i) * 2, 0.95, CRISTAL, 0.22 if som in ("canto", "alegria") else 0.13), onde, 0.52 * forca)
    if som == "canto":
        for k, c in enumerate((2, 2.5, 3)): f.soma(sino(f.hz(3) * c, 0.6, CRISTAL, 0.15), f.marcas[3][0] + 0.34 + 0.09 * k, 0.17)


receita("quartzalo", "Voz limpa, e cada nota tine como cristal.", Voz(1.38, brilho=1.3, sopro=0.02, veludo=0.03, rouco=0.001, sobe=-0.8, cai=-0.6, entra=0.010, sai=0.10, treme=(0.2, 5.2)), {
    "chamado_1": [("i", 0.10, -5, 0.04), ("é", 0.12, 0)],
    "chamado_2": [("é", 0.18, {0: -1, 0.4: 0, 1: -1})],
    "canto": [("i", 0.15, -5, 0.02), ("i", 0.15, -1, 0.02), ("é", 0.15, 2, 0.02), ("éó", 0.85, {0: 7, 0.6: 7, 0.75: 6, 1: 6})],
    "dor": [("é", 0.20, {0: 4, 0.2: 5, 1: -4})],
    "queda": [("éó", 0.90, {0: 2, 0.25: 2, 1: -12})],
    "alegria": [("i", 0.08, -5, 0.025), ("i", 0.08, 0, 0.025), ("i", 0.08, 4, 0.025), ("é", 0.24, 7)]}, _)


# ---------------------------------------------------------------- 14 Carangocó: clac, clac
GARRA = [(1150, 1), (1720, 0.6), (2500, 0.2)]


def _(som, f, r):
    f.cresce(0.24)
    def clac(onde, forca=1.0, k=1.0):
        f.soma(batida([(c * k, p) for c, p in GARRA], 0.011, r, 0.7), onde, 1.15 * forca)
    if som == "canto":
        clac(0.0); clac(f.marcas[1][0] - 0.10); clac(f.marcas[2][0] - 0.19); clac(f.marcas[2][0] - 0.09, 1.0, 1.12)
        fim = f.marcas[-1][0] + f.marcas[-1][1]; clac(fim + 0.03, 0.9); clac(fim + 0.13, 0.9, 1.12)
    elif som == "alegria":
        fim = f.marcas[-1][0] + f.marcas[-1][1]
        for i in range(3): clac(fim - 0.04 + 0.085 * i, 0.8, 1 + 0.07 * i)
    else:
        clac(0.0, 0.6); clac(f.marcas[-1][0] + f.marcas[-1][1] + 0.01, 0.55, 1.12)
    f.soma(bolhas(len(f.som) / TAXA, 5, r, de=(420, 700)), 0, 0.22)


receita("carangoco", "Marca o compasso na garra, clac, clac, e solta a voz.", Voz(0.81, brilho=0.35, sopro=0.05, sobe=-1.5, cai=-2.5, entra=0.012, sai=0.05, treme=(0.25, 5.5)), {
    "chamado_1": caca(("ka", 0.12, (-5, -8))),
    "chamado_2": caca(("ka", 0.08, -5, 0.10), ("ka", 0.12, (-3, -7))),
    "canto": [("ka", 0.16, 0, 0.18), ("ka", 0.16, 0, 0.27), ("ka", 0.14, 3, 0.02), ("ka", 0.62, {0: 7, 0.5: 6.6, 1: 1})],
    "dor": [("ka", 0.20, {0: 4, 0.2: 6, 1: -3})],
    "queda": [("aó", 0.85, {0: 3, 0.15: 4, 1: -9})],
    "alegria": [("ka", 0.10, 0, 0.05), ("ka", 0.10, 3, 0.05), ("ka", 0.26, {0: 7, 1: 8})]}, _, folga={"canto": 0.08, "chamado_1": 0.06, "chamado_2": 0.06, "dor": 0.02, "queda": 0.05})


# ---------------------------------------------------------------- 15 Faíscocó: rojão de festa
def _(som, f, r):
    f.cresce(0.55 if som == "canto" else 0.3)
    def pipoca(onde, forca):
        n = int(0.05 * TAXA); f.soma(chiado(n, [(r.uniform(700, 1900), 0.55, 1)], r) * np.exp(-np.arange(n) / (0.009 * TAXA)) * np.minimum(1, np.arange(n) / 40), onde, forca)
    fim = f.marcas[-1][0] + f.marcas[-1][1]
    if som == "canto":
        u = tempo(0.34); f.soma(np.sin(2 * np.pi * np.cumsum(700 * (2.6 ** (u / 0.34))) / TAXA) * np.sin(np.pi * u / 0.34) ** 2, fim - 0.42, 0.16)
        quando = fim - 0.05
        for i in range(11): pipoca(quando, 0.62 * (1 - i / 14)); quando += r.uniform(0.028, 0.062)
    elif som == "alegria":
        for i in range(5): pipoca(fim - 0.08 + 0.05 * i + r.uniform(0, 0.012), 0.5 - 0.06 * i)
    else:
        pipoca(fim - 0.02, 0.30); pipoca(fim + 0.05, 0.22)


receita("faiscoco", "Escadinha ligeira de notas e um rojãozinho no fim.", Voz(1.51, brilho=0.65, sopro=0.04, sobe=-1, cai=-2, entra=0.007, sai=0.04, treme=(0.4, 7.0)), {
    "chamado_1": caca(("ki", 0.055, -9, 0.035), ("ki", 0.055, -9, 0.035), ("ko", 0.10, (-7, -11))),
    "chamado_2": caca(("ko", 0.06, -10, 0.03), ("ki", 0.06, -7, 0.03), ("ko", 0.08, -10, 0.09), ("ko", 0.08, (-9, -12))),
    "canto": [("ki", 0.065, -5, 0.018), ("ki", 0.065, -3, 0.018), ("ki", 0.065, -1, 0.018), ("ki", 0.065, 2, 0.018), ("kéo", 0.66, {0: 7, 0.15: 7, 0.5: 4, 1: 2})],
    "dor": [("ké", 0.17, {0: 3, 0.2: 5, 1: -5})],
    "queda": [("kéo", 0.80, {0: 4, 0.2: 4, 1: -11})],
    "alegria": [("ki", 0.05, -5, 0.018), ("ki", 0.05, -1, 0.018), ("ki", 0.05, 2, 0.018), ("ki", 0.05, 4, 0.018), ("ké", 0.20, 7)]}, _)


# ---------------------------------------------------------------- 16 Libelocó: zunido de asa
def _(som, f, r):
    f.cresce(0.12); d = len(f.som) / TAXA; t = tempo(d); bate = 37 * (1 + 0.05 * np.sin(2 * np.pi * 1.7 * t)); fase = 2 * np.pi * np.cumsum(bate) / TAXA
    asa = sum(np.exp(-0.5 * ((bate.mean() * n - 640) / 230) ** 2) * np.sin(n * fase + 1.3 * n * n) for n in range(4, 34))
    asa /= np.sqrt(np.mean(asa ** 2)); f.soma(asa * np.sin(np.pi * np.clip(t / d, 0, 1)) ** 0.7, 0, 0.22)


def zune(som, t, altura, r):
    return som * (1 - 0.35 * (0.5 + 0.5 * np.sin(2 * np.pi * 37 * t)))


receita("libeloco", "Fio de voz fino em cima do zunido das asas.", Voz(1.59, brilho=1.6, sopro=0.03, veludo=0.06, rouco=0.001, sobe=-1.5, cai=-1.5, entra=0.03, sai=0.07, treme=(0.5, 6.8), pele=zune), {
    "chamado_1": [("i", 0.20, {0: -7, 0.5: -3, 1: -5})],
    "chamado_2": [("i", 0.12, (-5, -2), 0.02), ("i", 0.14, (-2, -7))],
    "canto": [("i", 0.24, (-5, 0), 0.0), ("i", 0.20, (0, -3), 0.0), ("i", 0.24, (-3, 2), 0.0), ("iu", 0.80, {0: 4, 0.4: 4, 0.7: 2, 1: 0})],
    "dor": [("i", 0.18, {0: 2, 0.25: 5, 1: -6})],
    "queda": [("iu", 0.90, {0: 2, 0.3: -1, 0.4: 0, 0.7: -6, 1: -13})],
    "alegria": [("i", 0.12, (-3, 2), 0.0), ("i", 0.12, (2, 0), 0.0), ("i", 0.28, {0: 2, 0.5: 7, 1: 5})]}, _)


# ---------------------------------------------------------------- 17 Castorocó: dentes e rabo
DENTE = [(1350, 1), (2250, 0.35)]


def rabada(r):
    n = int(0.30 * TAXA); t = np.arange(n) / TAXA
    return 1.1 * np.sin(2 * np.pi * (95 + 70 * np.exp(-t / 0.03)) * t) * np.exp(-t / 0.055) + 0.55 * chiado(n, [(420, 0.9, 1), (1300, 0.7, 0.35)], r) * np.exp(-t / 0.032) * np.minimum(1, t / 0.0015)


def _(som, f, r):
    fim = f.marcas[-1][0] + f.marcas[-1][1]; f.cresce(0.32 if som in ("canto", "alegria", "queda") else 0.1)
    if som == "canto":
        f.soma(roda_dentada(0.24, 25, DENTE, 0.007, r, estalo=0.7), f.marcas[1][0] + f.marcas[1][1] + 0.02, 0.62); f.soma(rabada(r), fim - 0.02, 1.0)
    elif som == "alegria": f.soma(rabada(r), fim - 0.03, 0.8); f.soma(rabada(r), fim + 0.13, 0.65)
    elif som == "queda": f.soma(rabada(r), fim - 0.06, 0.6)
    else: f.soma(roda_dentada(0.13, 25, DENTE, 0.007, r, estalo=0.7), max(0, fim - 0.03) if som != "dor" else 0.02, 0.42)


receita("castoroco", "Voz de mestre de obra: bate os dentes e o rabo.", Voz(0.89, tamanho=0.83, brilho=0.55, nasal=0.15, sopro=0.05, sobe=-2, cai=-2.5, treme=(0.3, 5.0)), {
    "chamado_1": caca(("ko", 0.09, -7, 0.07), ("ko", 0.14, (-6, -9))),
    "chamado_2": caca(("ko", 0.09, -9, 0.07), ("ko", 0.09, -7, 0.07), ("kó", 0.12, (-7, -10))),
    "canto": [("ko", 0.14, 0, 0.04), ("ko", 0.14, 0, 0.30), ("ri", 0.14, 4, 0.02), ("kó", 0.68, {0: 7, 0.45: 6.5, 1: 0})],
    "dor": [("kó", 0.22, {0: 3, 0.2: 5, 1: -4})],
    "queda": [("kóo", 0.85, {0: 1, 0.2: 3, 1: -9})],
    "alegria": [("ko", 0.09, 0, 0.03), ("ko", 0.09, 4, 0.03), ("ké", 0.24, {0: 7, 1: 9})]}, _)


# ---------------------------------------------------------------- 18 Mariposocó: asa de veludo
def batendo(som, t, altura, r):
    return som * (1 - 0.6 * np.clip(t / 0.1, 0, 1) * (0.5 - 0.5 * np.cos(2 * np.pi * 12 * t)))


def _(som, f, r):
    f.cresce(0.35 if som in ("canto", "queda") else 0.15); d = len(f.som) / TAXA; t = tempo(d); bate = 13 - 3 * t / d
    asa = chiado(len(t), [(700, 0.8, 1), (1900, 0.6, 0.35)], r) * (0.5 + 0.5 * np.sin(2 * np.pi * np.cumsum(bate) / TAXA)) ** 2
    f.soma(asa * np.sin(np.pi * np.clip(t / d, 0, 1)) ** 0.6, 0, 0.30)


receita("mariposoco", "Canto de veludo, com um bater de asa macio.", Voz(1.19, brilho=1.4, sopro=0.10, veludo=0.36, rouco=0.002, sobe=-1.5, cai=-1, entra=0.06, sai=0.16, treme=(0.45, 4.4), pele=batendo), {
    "chamado_1": [("hu", 0.22, {0: -5, 0.5: -2, 1: -4})],
    "chamado_2": [("hu", 0.16, -2, 0.02), ("hu", 0.20, (-5, -6))],
    "canto": [("hu", 0.28, (0, 2), 0.02), ("hu", 0.28, (5, 3), 0.02), ("hó", 1.05, {0: 7, 0.35: 7, 0.65: 3, 1: 2})],
    "dor": [("ho", 0.24, {0: 2, 0.25: 5, 1: -4})],
    "queda": [("ho", 1.0, {0: 3, 0.4: -1, 1: -11})],
    "alegria": [("hu", 0.14, 2, 0.0), ("hu", 0.14, 7, 0.0), ("hu", 0.34, {0: 10, 0.6: 9, 1: 7})]}, _)


# ---------------------------------------------------------------- 19 Renacocó: coro solene
def _(som, f, r):
    grave = {"canto": 0.42, "alegria": 0.35, "queda": 0.35}.get(som, 0.22)
    # duas vozes: a mesma frase uma quinta abaixo e uma oitava abaixo, um fio atrasadas
    for desce, peso, atraso in ((7, 1.0, 0.018), (12, 0.6, 0.031)):
        outra = Frase(f.voz.outra(base=f.voz.base * 2 ** (-desce / 12) * 1.002), [(n[0], n[1], n[2], *n[3:]) for n in f.notas], int(r.integers(1, 9999)))
        f.soma(outra.som, atraso, grave * peso)
    if som in ("canto", "alegria"):
        f.cresce(0.5); f.soma(sino(f.hz(-1) * 2, 1.3, some=0.42), f.marcas[-1][0], 0.26)
    return longe(f.som, sala=0.55 if som == "canto" else 0.3, molhado=0.30 if som == "canto" else 0.16, fosco=2300, semente=19)


receita("renacoco", "Um coro solene, com um sino por trás.", Voz(0.93, brilho=0.95, sopro=0.05, veludo=0.16, rouco=0.002, sobe=-1.2, cai=-0.6, entra=0.05, sai=0.14, treme=(0.35, 5.0)), {
    "chamado_1": [("ho", 0.28, {0: -5, 0.5: -5, 1: -7})],
    "chamado_2": [("ho", 0.16, -5, 0.02), ("ho", 0.24, 0)],
    "canto": [("ho", 0.30, 0, 0.02), ("ho", 0.30, 5, 0.02), ("oa", 1.25, {0: 7, 0.3: 7, 0.45: 9, 0.7: 7, 1: 7})],
    "dor": [("ho", 0.26, {0: 2, 0.25: 5, 1: -3})],
    "queda": [("oa", 1.05, {0: 5, 0.35: 2, 0.65: -2, 1: -7})],
    "alegria": [("ho", 0.14, 0, 0.01), ("ho", 0.14, 5, 0.01), ("oa", 0.42, 9)]}, _)


# ---------------------------------------------------------------- 20 Frankocó: máquina velha, costurada
def _(som, f, r):
    f.cresce(0.2)
    MOLA, CHAPA = [(240, 1), (520, 0.5), (980, 0.3)], [(310, 1), (760, 0.6), (1420, 0.4), (2130, 0.15)]
    if som == "canto":
        for q in (0.0, 0.29): f.soma(roda_dentada(0.22, {0: 13, 0.22: 27}, MOLA, 0.016, r, estalo=0.5), q, 0.75)
    elif som.startswith("chamado"): f.soma(roda_dentada(0.16, {0: 14, 0.16: 26}, MOLA, 0.014, r, estalo=0.5), 0, 0.55)
    # a costura: um ponto de linha onde uma sílaba encosta na outra
    for onde, *_ in f.marcas[1:]: f.soma(roda_dentada(0.035, 90, [(2100, 1)], 0.003, r, estalo=1), onde - 0.03, 0.35)
    if som in ("canto", "queda", "alegria"): f.soma(batida(CHAPA, 0.045, r, 0.5), f.marcas[-1][0] + f.marcas[-1][1] - 0.02, 0.85 if som == "canto" else 0.6)


A, B = {"tamanho": 0.68, "nasal": 0.0}, {"tamanho": 1.10, "nasal": 0.7}
receita("frankoco", "Pega no tranco e canta aos pedaços, um de cada voz.", Voz(0.56, brilho=0.4, sopro=0.05, rouco=0.005, sobe=-1, cai=0, entra=0.008, sai=0.022, treme=(0.0, 5)), {
    "chamado_1": [("ko", 0.16, -2, 0.02, 1.0, A), ("ké", 0.13, 5, 0.0, 0.9, B)],
    "chamado_2": [("ké", 0.12, 5, 0.02, 0.9, B), ("ko", 0.20, (-2, -5), 0.0, 1.0, A)],
    "canto": [("ko", 0.16, 0, 0.02, 1.0, A), ("ké", 0.14, 7, 0.02, 0.95, B), ("ko", 0.16, 2, 0.02, 1.0, A), ("ké", 0.20, 10, 0.005, 0.95, B), ("ó", 0.22, 7, 0.005, 1.0, A), ("é", 0.16, 7, 0.005, 0.95, B), ("ó", 0.34, (4, -3), 0.0, 1.0, A)],
    "dor": [("ké", 0.10, 7, 0.01, 1.0, B), ("kó", 0.16, (2, -5), 0.0, 1.0, A)],
    "queda": [("ó", 0.24, (4, 2), 0.01, 1.0, A), ("é", 0.18, (1, 0), 0.02, 0.85, B), ("ó", 0.46, (-2, -12), 0.0, 0.85, A)],
    "alegria": [("ko", 0.10, 0, 0.015, 1.0, A), ("ké", 0.10, 5, 0.015, 0.95, B), ("ko", 0.10, 7, 0.015, 1.0, A), ("ké", 0.24, 12, 0.0, 0.95, B)]}, _,
    folga={"canto": 0.56, "chamado_1": 0.17, "chamado_2": 0.17})


# ---------------------------------------------------------------- 21 Cabacocó: a casa que range
PORTA, TABUA = [(430, 5, 1), (980, 6, 0.8), (1650, 7, 0.45)], [(290, 1), (620, 0.6), (1180, 0.22)]


def _(som, f, r):
    f.cresce(0.25); fim = f.marcas[-1][0] + f.marcas[-1][1]
    if som == "canto":
        f.soma(batida(TABUA, 0.035, r, 0.35), 0.0, 1.0); f.soma(batida(TABUA, 0.035, r, 0.35), 0.16, 1.0)
        f.soma(rangido(0.50, {0: 22, 0.35: 70, 0.5: 84}, PORTA, r, forca=lambda t: np.sin(np.pi * np.clip(t / 0.5, 0, 1)) ** 0.8), 0.34, 0.34)
        f.soma(rangido(0.55, {0: 78, 0.55: 18}, PORTA, r, forca=lambda t: 1 - t / 0.55), fim - 0.40, 0.26)
    elif som == "alegria":
        for i in range(3): f.soma(batida([(c * (1 + 0.12 * i), p) for c, p in TABUA], 0.03, r, 0.35), f.marcas[i][0], 0.8)
    elif som == "queda": f.soma(rangido(0.95, {0: 74, 0.95: 12}, PORTA, r, forca=lambda t: 1 - 0.7 * t / 0.95), 0.05, 0.28); f.soma(batida(TABUA, 0.05, r, 0.4), fim, 0.8)
    else:
        d = 0.24; f.soma(rangido(d, {0: 26, d: 62}, PORTA, r, forca=lambda t: np.sin(np.pi * np.clip(t / d, 0, 1))), 0, 0.24)
        if som == "chamado_2": f.soma(batida(TABUA, 0.03, r, 0.35), fim + 0.03, 0.5)


receita("cabacoco", "Toc, toc: a porta range e uma voz oca responde.", Voz(0.68, brilho=0.6, sopro=0.08, veludo=0.18, oco=0.8, rouco=0.004, sobe=-2, cai=-2, entra=0.05, sai=0.14, treme=(0.3, 4.0)), {
    "chamado_1": [("uo", 0.32, {0: -7, 0.5: -4, 1: -7})],
    "chamado_2": [("uo", 0.26, {0: -4, 1: -9})],
    "canto": [("uo", 0.26, (-3, 0), 0.02), ("ó", 0.22, 3, 0.02), ("óu", 0.95, {0: 7, 0.3: 7, 0.65: 3, 1: -2})],
    "dor": [("ó", 0.24, {0: 2, 0.25: 5, 1: -4})],
    "queda": [("óu", 1.0, {0: 3, 0.3: 1, 1: -9})],
    "alegria": [("uo", 0.13, 0, 0.03), ("uo", 0.13, 3, 0.03), ("ó", 0.32, {0: 7, 0.6: 8, 1: 7})]}, _, folga={"canto": 0.62})


# ---------------------------------------------------------------- 22 Sirenocó: canta de verdade
def _(som, f, r):
    d = len(f.som) / TAXA
    if som in ("canto", "alegria", "queda"): f.soma(bolha(900, 1700, 0.06, r), d - 0.12, 0.22)
    return longe(f.som, sala={"canto": 0.6, "queda": 0.45, "alegria": 0.45}.get(som, 0.28), molhado={"canto": 0.36, "queda": 0.30, "alegria": 0.26}.get(som, 0.18), fosco=2700, semente=22)


receita("sirenoco", "Canta de verdade, bonito e longe, como em alto-mar.", Voz(1.31, brilho=1.05, sopro=0.04, veludo=0.10, rouco=0.0015, sobe=-1.5, cai=-1, entra=0.06, sai=0.20, treme=(0.42, 5.7)), {
    "chamado_1": [("u", 0.36, {0: -5, 0.45: 0, 1: -1})],
    "chamado_2": [("ua", 0.40, {0: 0, 0.4: 2, 1: -3})],
    "canto": [("uaua", 1.85, {0: -5, 0.10: -5, 0.20: 2, 0.36: 2, 0.42: 0, 0.50: 0, 0.57: 4, 0.68: 4, 0.75: 2, 1: 2})],
    "dor": [("a", 0.26, {0: 1, 0.25: 4, 1: -4})],
    "queda": [("au", 1.15, {0: 4, 0.3: 2, 0.55: -3, 1: -10})],
    "alegria": [("ua", 0.75, {0: -5, 0.2: 0, 0.4: 4, 0.62: 7, 1: 7})]}, _)


# ---------------------------------------------------------------- 23 Quetzalcocó: o trovão que toca flauta
def _(som, f, r):
    f.cresce({"canto": 0.55, "queda": 0.4}.get(som, 0.2)); d = len(f.som) / TAXA
    # a flauta de barro: a mesma frase uma oitava acima, só com o primeiro harmônico e muito ar
    flauta = Frase(f.voz.outra(base=f.voz.base * 2, brilho=2.0, sopro=0.10, veludo=0.45, ronco=0, entra=0.05, treme=(0.5, 5.0)), f.notas, int(r.integers(1, 9999)))
    f.soma(flauta.som, 0.02, 0.62 if som in ("canto", "alegria") else 0.45)
    f.soma(trovao(d, r, forca=lambda t: np.sin(np.pi * np.clip(t / d, 0, 1)) ** 0.6), 0, {"canto": 0.44, "queda": 0.36, "alegria": 0.28}.get(som, 0.16))
    if som == "canto": return longe(f.som, sala=0.6, molhado=0.22, fosco=1900, semente=23)


receita("quetzalcoco", "Um trovão longe e, por cima, uma flauta de barro.", Voz(0.52, brilho=0.7, sopro=0.06, veludo=0.2, rouco=0.004, ronco=0.28, sobe=-2, cai=-1.5, entra=0.05, sai=0.16, treme=(0.3, 4.6)), {
    "chamado_1": [("ho", 0.34, {0: -3, 0.5: 0, 1: -2})],
    "chamado_2": [("ho", 0.18, 0, 0.02), ("ho", 0.26, (3, 0))],
    "canto": [("ho", 0.32, 0, 0.02), ("hó", 0.28, 7, 0.02), ("óo", 1.25, {0: 12, 0.35: 12, 0.5: 10, 0.75: 7, 1: 7})],
    "dor": [("hó", 0.28, {0: 3, 0.25: 5, 1: -3})],
    "queda": [("óo", 1.15, {0: 7, 0.3: 3, 0.6: 0, 1: -7})],
    "alegria": [("ho", 0.14, 0, 0.02), ("ho", 0.14, 7, 0.02), ("hó", 0.40, {0: 10, 0.4: 12, 1: 12})]}, _, grave=45)


# ---------------------------------------------------------------- 24 Wukocó: moleque ligeiro
def _(som, f, r):
    f.cresce(0.16)
    def bastao(onde, dura, voltas, forca):
        n = int(dura * TAXA); t = np.arange(n) / TAXA; u = t / dura
        a, b = (chiado(n, [(c, 0.35, 1)], r) for c in (420, 1250)); f.soma((a * (1 - u) + b * u) * (0.5 - 0.5 * np.cos(2 * np.pi * voltas * u)) ** 1.5 * (0.5 + 0.5 * u), onde, forca)
    if som == "canto": bastao(max(0, f.marcas[-1][0] - 0.34), 0.42, 3, 0.55); f.soma(batida([(880, 1), (1390, 0.5)], 0.02, r, 0.3), f.marcas[-1][0] + f.marcas[-1][1], 0.7)
    elif som == "alegria": bastao(0.0, 0.5, 4, 0.35)
    elif som == "dor": f.soma(batida([(880, 1), (1390, 0.5)], 0.016, r, 0.3), 0, 0.5)


receita("wukoco", "Moleque: ri, enfeita a nota e gira o bastão.", Voz(0.77, brilho=0.35, nasal=0.5, sopro=0.04, rouco=0.003, sobe=-1.5, cai=-3, entra=0.010, sai=0.05, treme=(0.7, 7.2)), {
    "chamado_1": caca(("ki", 0.06, 2, 0.02), ("kó", 0.15, {0: -3, 0.3: -1, 1: -6}, 0.0, 1.0, {"cede": 1.4})),
    "chamado_2": caca(("hé", 0.08, 0, 0.04), ("hé", 0.08, -2, 0.04), ("hé", 0.11, -5)),
    "canto": [("ki", 0.07, 5, 0.012), ("ki", 0.07, 7, 0.012), ("kó", 0.20, 9, 0.03), ("ki", 0.07, 7, 0.012), ("ré", 0.12, 5, 0.03), ("kéó", 0.78, {0: 12, 0.06: 14, 0.12: 12, 0.18: 14, 0.24: 12, 0.6: 12, 1: 5})],
    "dor": [("ké", 0.20, {0: 7, 0.2: 9, 1: -2})],
    "queda": [("éó", 0.90, {0: 9, 0.15: 10, 0.4: 2, 0.5: 4, 1: -7})],
    "alegria": [("hi", 0.075, 7, 0.028), ("hi", 0.075, 9, 0.028), ("hi", 0.075, 7, 0.028), ("hi", 0.075, 9, 0.028), ("hé", 0.24, {0: 12, 0.5: 14, 1: 12})]}, _)


# ---------------------------------------------------------------- 25 Garnaparte: corneta miúda e caixa de marcha
CAIXA = [(205, 1), (340, 0.6), (610, 0.3)]


def _(som, f, r):
    f.cresce(0.14)
    def rufo(onde, vezes, passo, forca):
        for i in range(vezes): f.soma(batida(CAIXA, 0.030, r, 0.9), onde + passo * i, forca * (0.55 + 0.45 * i / max(1, vezes - 1)))
    if som == "canto":
        rufo(0.0, 7, 0.052, 0.75); f.soma(batida(CAIXA, 0.05, r, 0.6), f.marcas[-1][0], 1.0); rufo(f.marcas[-1][0] + f.marcas[-1][1] - 0.10, 3, 0.065, 0.7)
    elif som == "alegria": rufo(0.0, 5, 0.055, 0.6); f.soma(batida(CAIXA, 0.05, r, 0.6), f.marcas[-1][0], 0.9)
    elif som == "queda":
        for i in range(4): f.soma(batida(CAIXA, 0.045, r, 0.5), 0.30 + 0.17 * i + 0.03 * i * i, 0.7 - 0.13 * i)
    else: f.soma(batida(CAIXA, 0.030, r, 0.8), 0.0, 0.55)


receita("garnaparte", "Corneta miúda e mandona, com uma caixa de marcha atrás.", Voz(1.345, tamanho=1.2, brilho=0.15, nasal=0.45, sopro=0.02, veludo=0.03, rouco=0.002, sobe=-1.2, cai=-1, entra=0.012, sai=0.04, treme=(0.25, 6.5)), {
    "chamado_1": caca(("té", 0.07, 0, 0.05), ("té", 0.07, 0, 0.05), ("té", 0.13, (4, 2), 0.0, 1.0, {"cede": 1.2})),
    "chamado_2": caca(("té", 0.08, 4, 0.05), ("ta", 0.15, (0, -4), 0.0, 1.0, {"cede": 1.2})),
    "canto": [("té", 0.10, 0, 0.03), ("té", 0.07, 0, 0.02), ("té", 0.07, 0, 0.02), ("té", 0.15, 4, 0.02), ("té", 0.13, 0, 0.03), ("téa", 0.72, {0: 7, 0.6: 7, 0.85: 7.3, 1: 6})],
    "dor": [("ké", 0.19, {0: 5, 0.2: 8, 1: 0})],
    "queda": [("té", 0.16, 7, 0.04), ("té", 0.16, 4, 0.04), ("téa", 0.62, {0: 0, 0.3: 0, 1: -9})],
    "alegria": [("té", 0.07, 0, 0.02), ("té", 0.07, 4, 0.02), ("té", 0.07, 7, 0.02), ("té", 0.30, {0: 12, 0.7: 12, 1: 11})]}, _)


# ---------------------------------------------------------------- 26 Karakanto: a corda beliscada que manda no boneco
def corda(altura, some, r, dura=0.9):
    """Uma corda beliscada: começa cheia, perde o brilho e desce um fio de tom enquanto se aquieta."""
    t = tempo(dura); f = altura * (1 + 0.012 * np.exp(-t / 0.03)); fase = 2 * np.pi * np.cumsum(f) / TAXA
    som = sum(n ** -1.05 * np.exp(-t * (1 + 0.55 * n) / some) * np.sin(n * fase + 0.4 * n) for n in range(1, 13) if altura * n < 9000)
    n = int(0.006 * TAXA); som[:n] += 0.5 * chiado(n, [(2200, 0.6, 1)], r) * np.exp(-np.arange(n) / (0.002 * TAXA))
    return som * np.clip(t / 0.002, 0, 1) * np.clip((dura - t) / 0.05, 0, 1) * 0.6


def _(som, f, r):
    f.cresce({"canto": 0.45, "queda": 0.4, "alegria": 0.35}.get(som, 0.15)); base = f.voz.base
    toca = {"canto": ((0.0, 0), (0.17, 1), (0.34, 5), (f.marcas[-1][0], 12), (f.marcas[-1][0] + 0.42, 8), (f.marcas[-1][0] + 0.62, 7)),
            "alegria": ((0.0, 0), (0.09, 5), (0.18, 7), (0.27, 12)), "queda": ((0.05, 8), (0.32, 7), (0.62, 1), (0.98, 0)),
            "dor": ((0.0, 1),), "chamado_1": ((0.0, 0), (0.16, 1)), "chamado_2": ((0.06, 7),)}[som]
    for onde, tom in toca: f.soma(corda(base * 2 ** (tom / 12), 0.30, r), onde, 0.62 if som in ("canto", "alegria", "queda") else 0.40)


receita("karakanto", "Voz grossa de vilão de teatro, e a corda beliscada que puxa os bonecos.", Voz(0.60, brilho=0.6, nasal=0.55, ronco=0.25, rouco=0.005, sobe=-2.5, cai=-2.5, entra=0.03, sai=0.10, treme=(0.9, 4.2)), {
    "chamado_1": [("ró", 0.30, {0: -4, 0.4: -2, 1: -7}, 0.0, 1.0, {"cede": 1.3})],
    "chamado_2": caca(("ka", 0.09, 1, 0.07), ("ró", 0.19, (0, -5), 0.0, 1.0, {"cede": 1.1})),
    "canto": [("ió", 0.42, {0: 0, 0.5: 1, 1: 1}, 0.03), ("o", 0.18, 5, 0.02), ("óa", 1.05, {0: 8, 0.2: 7, 0.55: 7, 0.75: 8, 1: 1})],
    "dor": [("ka", 0.24, {0: 5, 0.2: 7, 1: -2})],
    "queda": [("aó", 1.05, {0: 8, 0.25: 5, 0.6: 1, 1: -8})],
    "alegria": [("ka", 0.09, 0, 0.03), ("ka", 0.09, 1, 0.03), ("ka", 0.09, 0, 0.03), ("ió", 0.40, {0: 7, 0.6: 8, 1: 7})]}, _)


# ---------------------------------------------------------------- 27 Alvorante: a lâmina que o sol acende e a sombra apaga
ACO = ((1, 1, 1), (1.98, 0.55, 0.8), (3.01, 0.35, 0.6), (4.23, 0.2, 0.45))


def _(som, f, r):
    f.cresce({"canto": 0.6, "queda": 0.45, "alegria": 0.45}.get(som, 0.18)); base = f.voz.base
    if som == "canto":
        # a alvorada: um sino de aço sobe com a nota; o eclipse: a mesma voz, uma oitava abaixo, entra quando ela desce
        f.soma(sino(base * 4, 1.0, ACO, 0.38), f.marcas[1][0], 0.16); f.soma(sino(base * 6, 1.1, ACO, 0.42), f.marcas[-1][0], 0.17)
        sombra = Frase(f.voz.outra(base=f.voz.base / 2, brilho=1.1, sopro=0.12), f.notas[-1:], int(r.integers(1, 9999))).som
        t = np.arange(len(sombra)) / len(sombra); f.soma(sombra * np.clip((t - 0.38) / 0.3, 0, 1), f.marcas[-1][0], 0.75)
        return longe(f.som, sala=0.45, molhado=0.2, fosco=2500, semente=27)
    if som == "alegria": f.soma(sino(base * 6, 0.7, ACO, 0.30), f.marcas[-1][0], 0.20)
    elif som == "queda": f.soma(sino(base * 3, 0.9, ACO, 0.35), f.marcas[-1][0] + 0.45, 0.13)
    elif som == "dor": f.soma(sino(base * 5, 0.35, ACO, 0.10), 0, 0.16)
    else: f.soma(sino(base * 4, 0.4, ACO, 0.13), f.marcas[-1][0], 0.09)


receita("alvorante", "Clara como a alvorada, com aço tinindo; no fim da nota cai a sombra.", Voz(0.75, brilho=0.85, sopro=0.05, veludo=0.12, rouco=0.002, sobe=-2, cai=-1.5, entra=0.04, sai=0.14, treme=(0.4, 5.2)), {
    "chamado_1": [("o", 0.16, 0, 0.02), ("a", 0.24, {0: 4, 0.5: 5, 1: 4})],
    "chamado_2": [("a", 0.32, {0: 5, 0.4: 4, 1: -2})],
    "canto": [("o", 0.24, 0, 0.02), ("ó", 0.24, 7, 0.02), ("a", 0.24, 9, 0.02), ("aó", 1.10, {0: 12, 0.42: 12, 0.62: 8, 1: 3})],
    "dor": [("a", 0.24, {0: 7, 0.25: 9, 1: 0})],
    "queda": [("a", 0.26, 7, 0.02), ("aó", 0.95, {0: 4, 0.4: 1, 1: -9})],
    "alegria": [("o", 0.11, 4, 0.02), ("ó", 0.11, 7, 0.02), ("a", 0.11, 9, 0.02), ("a", 0.42, {0: 14, 0.3: 16, 1: 16})]}, _)


# ---------------------------------------------------------------- 28 Esporacus: rouco, com o elo partido chocalhando
ELO = [(1480, 1), (2350, 0.7), (3420, 0.35)]


def _(som, f, r):
    f.cresce({"canto": 0.35, "alegria": 0.25, "queda": 0.3}.get(som, 0.1)); fim = f.marcas[-1][0] + f.marcas[-1][1]
    def corrente(onde, vezes, passo, forca):
        for i in range(vezes): k = r.uniform(0.86, 1.14); f.soma(batida([(c * k, p) for c, p in ELO], 0.020, r, 0.35), onde + passo * i + float(r.uniform(-0.012, 0.012)) + 0.012, forca * float(r.uniform(0.6, 1.0)))
    if som == "canto":
        corrente(0.0, 4, 0.07, 0.42); corrente(f.marcas[-1][0], 2, 0.05, 0.6); d = len(f.som) / TAXA
        f.soma(estalos(d, 22, r, cor=(1300, 3000), forca=lambda x: float(incha(fim - 0.25, 1.0, 0.35)(x))), 0, 0.5); corrente(fim - 0.05, 3, 0.09, 0.32)
    elif som == "alegria": corrente(0.0, 5, 0.075, 0.42)
    elif som == "queda": corrente(fim - 0.30, 5, 0.085, 0.45)
    else: corrente(0.0, 2 if som.startswith("chamado") else 3, 0.055, 0.30)


receita("esporacus", "Grito rouco de quem se soltou, com o elo da corrente chocalhando.", Voz(1.005, tamanho=0.92, brilho=0.25, sopro=0.14, veludo=0.16, rouco=0.011, ronco=0.22, sobe=-3.5, cai=-3.5, entra=0.010, sai=0.06, treme=(0.5, 5.0)), {
    "chamado_1": caca(("ko", 0.09, -3, 0.07), ("ra", 0.18, (0, -5), 0.0, 1.0, {"cede": 1.4})),
    "chamado_2": caca(("ka", 0.08, 0, 0.06), ("ka", 0.08, -2, 0.06), ("ko", 0.13, (-3, -7))),
    "canto": [("ka", 0.14, 0, 0.04), ("ka", 0.14, 3, 0.04), ("ra", 0.20, 5, 0.03), ("rao", 0.90, {0: 10, 0.15: 12, 0.5: 11, 1: 2})],
    "dor": [("ka", 0.22, {0: 5, 0.15: 8, 1: -3})],
    "queda": [("rao", 0.92, {0: 7, 0.2: 5, 0.55: 0, 1: -10})],
    "alegria": [("ka", 0.09, 0, 0.03), ("ka", 0.09, 5, 0.03), ("ka", 0.09, 7, 0.03), ("ra", 0.34, {0: 10, 0.4: 12, 1: 10})]}, _)


# ---------------------------------------------------------------- 29 Kintsugema: a xícara que tine
LOUCA = ((1, 1, 1), (1.72, 0.55, 0.75), (2.61, 0.3, 0.5), (3.9, 0.12, 0.3))


def _(som, f, r):
    f.cresce({"canto": 0.55, "alegria": 0.4, "queda": 0.45}.get(som, 0.22)); base = f.voz.base; fim = f.marcas[-1][0] + f.marcas[-1][1]
    for i, (onde, dura, _, forca) in enumerate(f.marcas):
        f.soma(sino(f.hz(i, True), 0.5, LOUCA, 0.16 if som.startswith("chamado") else 0.24), onde, 0.30 * forca)
    if som in ("canto", "alegria"):
        # a emenda de ouro: três toques que sobem, cada um mais claro
        for i, tom in enumerate((7, 12, 19)): f.soma(sino(base * 2 ** (tom / 12), 0.6, LOUCA, 0.26), fim - 0.16 + 0.09 * i, 0.20)
    elif som == "queda":
        for i in range(4): f.soma(batida([(1900 * r.uniform(0.85, 1.2), 1), (3100 * r.uniform(0.9, 1.1), 0.6)], 0.018, r, 0.3), fim - 0.12 + 0.07 * i + 0.02 * i * i, 0.42 - 0.07 * i)


receita("kintsugema", "Louça fina: canta baixinho e tine; no fim, a emenda de ouro.", Voz(1.55, tamanho=1.05, brilho=1.9, sopro=0.05, veludo=0.08, rouco=0.001, sobe=-0.8, cai=-0.8, entra=0.03, sai=0.12, treme=(0.25, 4.8)), {
    "chamado_1": [("u", 0.16, -5, 0.05), ("u", 0.22, (0, -1))],
    "chamado_2": [("u", 0.28, {0: 0, 0.5: -3, 1: -5})],
    "canto": [("u", 0.22, 0, 0.04), ("u", 0.22, 4, 0.04), ("u", 0.22, 2, 0.04), ("ui", 0.85, {0: 7, 0.5: 7, 0.7: 9, 1: 9})],
    "dor": [("u", 0.20, {0: 4, 0.2: 6, 1: -1})],
    "queda": [("u", 0.20, 4, 0.04), ("uo", 0.75, {0: 2, 0.4: -2, 1: -9})],
    "alegria": [("u", 0.10, 0, 0.03), ("u", 0.10, 4, 0.03), ("u", 0.10, 7, 0.03), ("ui", 0.32, {0: 9, 0.5: 12, 1: 12})]}, _)


# ---------------------------------------------------------------- 30 Cisnevão: a trompa do lago gelado
def gelo_canta(dura, de, ate, r):
    """O lago congelado que estala longe: o agudo chega antes do grave, e o estalo vira um "piu" que despenca."""
    t = tempo(dura); f = ate + (de - ate) * np.exp(-t / (dura * 0.10))
    s = np.sin(2 * np.pi * np.cumsum(f) / TAXA) * np.exp(-t / (dura * 0.30)) + 0.35 * np.sin(4 * np.pi * np.cumsum(f) / TAXA + 0.6) * np.exp(-t / (dura * 0.16))
    return s * np.clip(t / 0.002, 0, 1) * np.clip((dura - t) / 0.03, 0, 1) * 0.6


GEADA = ((1, 1, 1), (2.32, 0.5, 0.7), (4.25, 0.22, 0.4))


def _(som, f, r):
    f.cresce({"canto": 0.7, "queda": 0.55, "alegria": 0.45}.get(som, 0.22)); base = f.voz.base; fim = f.marcas[-1][0] + f.marcas[-1][1]
    if som == "canto":
        f.soma(gelo_canta(0.55, 5200, 420, r), f.marcas[-1][0] + 0.02, 0.20); f.soma(gelo_canta(0.70, 4300, 300, r), fim - 0.10, 0.26)
        for i, tom in enumerate((24, 19, 26)): f.soma(sino(base * 2 ** (tom / 12), 0.5, GEADA, 0.16), fim - 0.35 + 0.13 * i, 0.09)
        return longe(f.som, sala=0.6, molhado=0.26, fosco=3000, semente=30)
    if som == "queda": f.soma(gelo_canta(0.70, 3600, 240, r), fim - 0.35, 0.32)
    elif som == "alegria":
        for i, tom in enumerate((12, 19, 24)): f.soma(sino(base * 2 ** (tom / 12), 0.45, GEADA, 0.16), f.marcas[-1][0] + 0.08 * i, 0.14)
    elif som == "dor": f.soma(gelo_canta(0.24, 5000, 900, r), 0, 0.28)
    else: f.soma(gelo_canta(0.30, 3800, 700, r), f.marcas[-1][0], 0.08)
    return longe(f.som, sala=0.22, molhado=0.12, fosco=3000, semente=30)


receita("cisnevao", "Trompa de cisne num lago congelado: o gelo responde longe.", Voz(0.70, brilho=0.75, nasal=0.22, sopro=0.05, veludo=0.12, rouco=0.002, sobe=-2.2, cai=-1.2, entra=0.045, sai=0.16, treme=(0.28, 4.4)), {
    "chamado_1": [("ho", 0.22, {0: -2, 0.4: 0, 1: -1}, 0.05), ("ho", 0.26, (-1, -4))],
    "chamado_2": [("hu", 0.36, {0: -5, 0.5: 0, 1: -2})],
    "canto": [("ho", 0.26, 0, 0.05), ("hó", 0.30, 5, 0.04), ("hóo", 1.20, {0: 12, 0.42: 12, 0.6: 9, 0.8: 7, 1: 7})],
    "dor": [("hó", 0.26, {0: 5, 0.2: 8, 1: -2})],
    "queda": [("óo", 1.10, {0: 9, 0.3: 5, 0.6: 0, 1: -8})],
    "alegria": [("ho", 0.13, 0, 0.03), ("ho", 0.13, 5, 0.03), ("hó", 0.40, {0: 9, 0.4: 12, 1: 12})]}, _)


# ---------------------------------------------------------------- 31 Corvéu: o corvo e a sombra dele
def _(som, f, r):
    # a ilusão canta junto: a mesma frase, meio tom abaixo de uma oitava, atrasada e abafada
    atraso = {"canto": 0.16, "queda": 0.20, "alegria": 0.10}.get(som, 0.08)
    f.cresce({"canto": 0.55, "queda": 0.5, "alegria": 0.4}.get(som, 0.2)); d = len(f.som) / TAXA
    sombra = Frase(f.voz.outra(base=f.voz.base / 2, brilho=1.3, sopro=0.20, rouco=0.004, ronco=0.1), f.notas, int(r.integers(1, 9999))).som
    f.soma(sombra, atraso, 0.55 if som in ("canto", "queda", "alegria") else 0.34)
    if som in ("canto", "queda"):
        t = tempo(d); f.soma(chiado(len(t), [(700, 0.5, 1), (1900, 0.5, 0.4)], r) * np.sin(np.pi * np.clip(t / d, 0, 1)) ** 2 * (0.6 + 0.4 * np.sin(2 * np.pi * 3.1 * t)), 0, 0.10)
    if som == "canto":
        for i in range(5): n = int(0.075 * TAXA); f.soma(chiado(n, [(520, 0.6, 1), (1500, 0.6, 0.4)], r) * np.sin(np.linspace(0, np.pi, n)) ** 2, d - 0.62 + 0.105 * i, 0.34 - 0.05 * i)   # as asas indo embora
    return longe(f.som, sala=0.45 if som in ("canto", "queda") else 0.2, molhado={"canto": 0.24, "queda": 0.24}.get(som, 0.10), fosco=1800, semente=31)


receita("corveu", "Grasnado rouco, e a sombra dele canta atrasada, mais grave.", Voz(0.83, tamanho=0.90, brilho=0.4, nasal=0.35, sopro=0.10, veludo=0.12, rouco=0.012, ronco=0.18, sobe=-3, cai=-3.5, entra=0.012, sai=0.09, treme=(0.45, 4.8)), {
    "chamado_1": caca(("ra", 0.15, (-1, -5), 0.0, 1.0, {"cede": 1.3})),
    "chamado_2": caca(("ka", 0.08, -3, 0.06), ("ra", 0.17, (0, -4), 0.0, 1.0, {"cede": 1.3})),
    "canto": [("ra", 0.24, 0, 0.05), ("ra", 0.20, 3, 0.04), ("ra", 0.22, 7, 0.03), ("rao", 1.00, {0: 8, 0.25: 8, 0.45: 7, 0.7: 3, 1: 0})],
    "dor": [("ra", 0.22, {0: 5, 0.2: 7, 1: -4})],
    "queda": [("rao", 1.00, {0: 7, 0.3: 3, 0.6: 0, 1: -9})],
    "alegria": [("ka", 0.09, 0, 0.03), ("ka", 0.09, 3, 0.03), ("ka", 0.09, 7, 0.03), ("ra", 0.34, {0: 10, 0.5: 12, 1: 12})]}, _)


# ---------------------------------------------------------------- 32 Alectarion: o corno do general de pedra
LAJE = [(118, 1), (196, 0.75), (355, 0.45), (690, 0.25), (1240, 0.12)]


def _(som, f, r):
    f.cresce({"canto": 0.70, "queda": 0.6, "alegria": 0.4}.get(som, 0.22)); fim = f.marcas[-1][0] + f.marcas[-1][1]
    def pedra(onde, forca, k=1.0): f.soma(batida([(c * k, p) for c, p in LAJE], 0.055, r, 0.45), onde, forca)
    # o corno: a mesma frase uma oitava acima, só bocal e ar
    f.soma(Frase(f.voz.outra(base=f.voz.base * 2, brilho=1.2, nasal=0.4, ronco=0, veludo=0.12, sopro=0.05), f.notas, int(r.integers(1, 9999))).som, 0.0, 0.34)
    if som == "canto":
        pedra(0.0, 0.9); pedra(f.marcas[1][0], 0.9); pedra(f.marcas[-1][0], 1.1, 0.85)
        for i in range(8): pedra(fim - 0.14 + 0.072 * i, 0.42 + 0.03 * i, 1.75 - 0.09 * i)         # as oito voltas da coroa travando, uma por uma
        return longe(f.som, sala=0.35, molhado=0.20, fosco=1900, semente=32)
    if som == "alegria":
        for i in range(3): pedra(f.marcas[i][0], 0.7, 1.2 - 0.1 * i)
    elif som == "queda": pedra(fim - 0.18, 1.0, 0.8); pedra(fim + 0.10, 0.55, 1.0); pedra(fim + 0.24, 0.35, 1.2)
    elif som == "dor": pedra(0.0, 0.9)
    else: pedra(f.marcas[-1][0] + f.marcas[-1][1] - 0.02, 0.45)
    return longe(f.som, sala=0.2, molhado=0.10, fosco=1900, semente=32)


receita("alectarion", "Corno de guerra dentro da pedra; no fim, as oito voltas travam.", Voz(0.507, brilho=0.32, nasal=0.18, ronco=0.34, rouco=0.005, sopro=0.04, sobe=-1.8, cai=-1.5, entra=0.04, sai=0.14, treme=(0.22, 4.0)), {
    "chamado_1": [("ró", 0.34, {0: -5, 0.4: -3, 1: -7}, 0.0, 1.0, {"cede": 1.0})],
    "chamado_2": [("ró", 0.18, -3, 0.06), ("ró", 0.26, (0, -5), 0.0, 1.0, {"cede": 1.0})],
    "canto": [("ró", 0.30, 0, 0.09), ("ró", 0.30, 0, 0.09), ("ra", 0.26, 7, 0.03), ("aó", 1.10, {0: 12, 0.55: 12, 0.7: 10, 0.85: 7, 1: 7})],
    "dor": [("ra", 0.28, {0: 3, 0.2: 5, 1: -4})],
    "queda": [("raó", 1.15, {0: 7, 0.3: 3, 0.6: 0, 1: -9})],
    "alegria": [("ró", 0.15, 0, 0.05), ("ró", 0.15, 5, 0.05), ("ra", 0.42, {0: 7, 0.4: 12, 1: 12})]}, _, grave=45)


# ================================================================ as primeiras formas
# Cada uma canta a música de quem vai ser, mais fina e apressada, e a nota comprida falha no meio: ainda está aprendendo.
def falha(nota, fim, onde=0.42, salto=5):
    """A nota comprida de quem está mudando de voz: segura, escapa para cima por um instante e volta."""
    return {0: nota, onde: nota, onde + 0.03: nota + salto, onde + 0.13: nota + salto, onde + 0.17: nota - 1, 0.8: nota - 1, 1: fim}


# ---------------------------------------------------------------- 33 Cinerim, que vira Pirococó
def _(som, f, r):
    f.cresce({"canto": 0.4, "alegria": 0.3, "queda": 0.3}.get(som, 0.12)); fim = f.marcas[-1][0] + f.marcas[-1][1]
    if som in ("canto", "alegria"):   # o fósforo: risca, pega e chia
        t = tempo(0.34); risca = chiado(len(t), [(3000, 0.5, 1), (5200, 0.5, 0.6)], r) * (np.exp(-((t - 0.05) / 0.03) ** 2) + 0.55 * np.exp(-((t - 0.16) / 0.09) ** 2)); f.soma(risca, fim - 0.06, 0.32)
    f.soma(estalos(len(f.som) / TAXA, 14, r, cor=(2200, 4600)), 0, 0.30)


receita("cinerim", "O canto do Pirococó, apressado, que falha no meio; no fim, um fósforo risca.", Voz(1.69, tamanho=1.16, brilho=0.55, sopro=0.05, rouco=0.004, sobe=-3, cai=-3, treme=(0.5, 7.0), sai=0.05), {
    "chamado_1": caca(("ki", 0.055, -4, 0.07), ("ki", 0.055, -4, 0.07), ("ké", 0.10, (0, -3))),
    "chamado_2": caca(("ki", 0.06, -2, 0.06), ("ko", 0.10, (-2, -6))),
    "canto": [("ki", 0.08, 0, 0.03), ("ki", 0.08, 0, 0.03), ("ré", 0.11, (4, 5), 0.02), ("kéo", 0.62, falha(9, 4))],
    "dor": [("ki", 0.17, {0: 4, 0.2: 8, 1: -1})],
    "queda": [("kéo", 0.70, {0: 5, 0.2: 6, 1: -7})],
    "alegria": [("ki", 0.06, 0, 0.02), ("ki", 0.06, 4, 0.02), ("ki", 0.06, 7, 0.02), ("ré", 0.24, {0: 12, 0.5: 13, 1: 11})]}, _)


# ---------------------------------------------------------------- 34 Marulino, que vira Cocórrego
def _(som, f, r):
    f.cresce({"canto": 0.5, "alegria": 0.35, "queda": 0.4}.get(som, 0.15)); d = len(f.som) / TAXA
    gotas = {"canto": ((-0.50, 1.0), (-0.36, 1.25), (-0.18, 1.5)), "alegria": ((-0.34, 1.2), (-0.22, 1.5)), "queda": ((-0.30, 1.1), (-0.16, 0.8))}.get(som, ((-0.14, 1.2),))
    for quando, k in gotas: f.soma(bolha(700 * k, 1500 * k, 0.06, r), d + quando, 0.34)


receita("marulino", "Assobio de bambu fininho, com três gotas pingando no fim.", Voz(1.623, brilho=2.1, sopro=0.07, veludo=0.34, rouco=0.002, sobe=-4, cai=-1, treme=(0.6, 5.6), entra=0.03, sai=0.08), {
    "chamado_1": [("hu", 0.18, {0: -4, 0.5: 0, 1: 0})],
    "chamado_2": [("hu", 0.10, 0, 0.02), ("hu", 0.16, {0: 1, 0.5: 0, 1: -4})],
    "canto": [("hu", 0.18, 0, 0.0), ("u", 0.11, 1, 0.0), ("u", 0.16, 5, 0.02), ("hu", 0.70, falha(7, 5, salto=4))],
    "dor": [("hu", 0.18, {0: 5, 0.25: 8, 1: -2})],
    "queda": [("ho", 0.72, {0: 5, 0.3: 2, 0.6: 0, 1: -8})],
    "alegria": [("hu", 0.09, 0, 0.0), ("u", 0.09, 5, 0.0), ("u", 0.09, 7, 0.0), ("hu", 0.26, {0: 12, 1: 12})]}, _)


# ---------------------------------------------------------------- 35 Oleana, que vira Esporocó
def _(som, f, r):
    f.cresce({"canto": 0.35, "alegria": 0.3, "queda": 0.35}.get(som, 0.12)); d = len(f.som) / TAXA; t = tempo(d)
    # folhinhas que se mexem junto com ela
    f.soma(chiado(len(t), [(3600, 0.5, 1), (6000, 0.4, 0.5)], r) * (0.5 + 0.5 * np.sin(2 * np.pi * 7.5 * t + 1)) ** 2 * np.sin(np.pi * np.clip(t / d, 0, 1)), 0, 0.075 if som in ("canto", "alegria", "queda") else 0.05)


receita("oleana", "Assobio de folha entre os dedos, com a rama se mexendo.", Voz(1.48, brilho=0.85, nasal=0.42, sopro=0.08, veludo=0.24, oco=0.4, rouco=0.003, sobe=-1.5, cai=-1.5, entra=0.03, sai=0.08, treme=(0.4, 6.0)), {
    "chamado_1": [("hu", 0.10, -3, 0.04), ("hu", 0.14, (0, -2))],
    "chamado_2": [("hi", 0.18, {0: -5, 0.6: 0, 1: -1})],
    "canto": [("hu", 0.11, 0, 0.03), ("hu", 0.11, 4, 0.03), ("hi", 0.14, 7, 0.03), ("hiu", 0.66, falha(9, 4))],
    "dor": [("hi", 0.18, {0: 3, 0.2: 7, 1: -2})],
    "queda": [("hiu", 0.72, {0: 4, 0.4: 1, 1: -8})],
    "alegria": [("hu", 0.08, 4, 0.02), ("hu", 0.08, 7, 0.02), ("hi", 0.08, 9, 0.02), ("hi", 0.25, {0: 12, 1: 9})]}, _)


# ---------------------------------------------------------------- 36 Dunico, que vira Cocórak
def _(som, f, r):
    f.cresce({"canto": 0.45, "alegria": 0.25, "queda": 0.4}.get(som, 0.15)); fim = f.marcas[-1][0] + f.marcas[-1][1]
    def pedrinha(onde, forca, k): f.soma(batida([(c * k, p) for c, p in PEDRA], 0.014, r, 0.4), onde, forca)
    if som in ("canto", "queda"):
        onde = fim - 0.12
        for i in range(6): pedrinha(onde, 0.55 - 0.06 * i, r.uniform(1.9, 2.8)); onde += 0.10 * 0.86 ** i          # rola ladeira abaixo
    else:
        for onde, dura, _, forca in f.marcas: pedrinha(onde, 0.45 * forca, r.uniform(1.9, 2.5))


receita("dunico", "Voz de barriga cheia, com pedrinhas rolando ladeira abaixo.", Voz(1.415, tamanho=1.02, brilho=0.45, ronco=0.30, rouco=0.005, sobe=-2, cai=-3, treme=(0.3, 5.0), sai=0.05), {
    "chamado_1": caca(("ko", 0.08, -3, 0.09), ("ko", 0.11, (-3, -6))),
    "chamado_2": [("ro", 0.20, {0: -4, 0.4: -1, 1: -5}, 0.0, 1.0, {"cede": 1.2})],
    "canto": [("ko", 0.12, 0, 0.05), ("ko", 0.12, 0, 0.05), ("ra", 0.18, (3, 5), 0.0), ("ao", 0.60, falha(5, -2, salto=7))],
    "dor": [("ka", 0.18, {0: 2, 0.2: 5, 1: -3})],
    "queda": [("rao", 0.74, {0: 3, 0.2: 4, 1: -7})],
    "alegria": [("ko", 0.09, 0, 0.04), ("ko", 0.09, 0, 0.04), ("ra", 0.25, {0: 4, 0.5: 8, 1: 6})]}, _)


# ---------------------------------------------------------------- 37 Ventisco, que vira Cocórion
CATAVENTO = [(1250, 1), (2100, 0.5)]


def _(som, f, r):
    f.cresce({"canto": 0.4, "alegria": 0.3, "queda": 0.4}.get(som, 0.12)); d = len(f.som) / TAXA
    if som in ("canto", "alegria", "queda"):   # um cata-vento de papel gira atrás dele: dispara e vai parando
        f.soma(roda_dentada(d, {0: 12, 0.35 * d: 34, d: 8} if som != "queda" else {0: 30, d: 4}, CATAVENTO, 0.008, r, forca=lambda t: np.sin(np.pi * np.clip(t / d, 0, 1)) ** 0.7), 0, 0.16)
    for onde, dura, _, forca in f.marcas:
        n = int((min(dura, 0.18) + 0.04) * TAXA); f.soma(chiado(n, [(1900, 0.4, 1)], r) * np.sin(np.linspace(0, np.pi, n)) ** 2, max(0, onde - 0.03), 0.12 * forca)


receita("ventisco", "Assobio que passa correndo, com um cata-vento girando atrás.", Voz(1.656, brilho=2.0, sopro=0.07, veludo=0.20, rouco=0.002, sobe=-5, cai=-4, entra=0.010, sai=0.05, treme=(0.3, 8.0)), {
    "chamado_1": [("i", 0.09, {0: -5, 0.7: 1, 1: 0})],
    "chamado_2": [("i", 0.07, (-4, 0), 0.04), ("i", 0.09, (0, -5))],
    "canto": [("i", 0.07, (-2, 5), 0.03), ("i", 0.07, (-2, 5), 0.03), ("i", 0.09, (3, 9), 0.02), ("iu", 0.54, falha(10, 2, salto=4))],
    "dor": [("i", 0.15, {0: 7, 0.2: 9, 1: 0})],
    "queda": [("iu", 0.66, {0: 8, 0.35: 3, 0.45: 5, 1: -8})],
    "alegria": [("i", 0.06, (0, 5), 0.02), ("i", 0.06, (4, 8), 0.02), ("i", 0.22, {0: 8, 0.4: 12, 1: 10})]}, _)


# ---------------------------------------------------------------- 38 Trovim, que vira Cocórvolt
def _(som, f, r):
    f.cresce({"canto": 0.25, "alegria": 0.2, "queda": 0.3}.get(som, 0.08))
    for onde, dura, _, forca in f.marcas:      # cada soluço solta um choquinho
        for i in range(3): f.soma(estalos(0.05, 160, r, cor=(3800, 7000), some=(0.0008, 0.002)), max(0, onde - 0.012 + 0.018 * i), 0.55 * forca * (1 - 0.25 * i))
    if som in ("canto", "queda"): d = len(f.som) / TAXA; f.soma(estalos(0.22, 70, r, cor=(3400, 6500), some=(0.0008, 0.002)), d - 0.24, 0.5)


receita("trovim", "Soluça, e cada soluço é um choquinho.", Voz(1.812, tamanho=1.12, brilho=0.7, veludo=0.0, sopro=0.02, rouco=0.001, sobe=-6, cai=0.5, entra=0.004, sai=0.012, treme=(0.0, 5), pele=zumbido(0.45)), {
    "chamado_1": [("i", 0.05, -3, 0.10), ("i", 0.05, 2)],
    "chamado_2": [("i", 0.05, 0, 0.03), ("o", 0.11, (-4, -5))],
    "canto": [("o", 0.20, (0, 1), 0.06, 0.8), ("i", 0.05, 7, 0.05), ("i", 0.05, 7, 0.05), ("i", 0.05, 12, 0.07), ("éa", 0.36, {0: 9, 0.3: 9, 0.33: 14, 0.5: 14, 0.55: 9, 1: 5})],
    "dor": [("i", 0.06, 8, 0.02), ("a", 0.10, (4, -2))],
    "queda": [("a", 0.17, (5, 3), 0.05), ("a", 0.12, (1, -1), 0.06, 0.8), ("o", 0.24, (-3, -9), 0.0, 0.65)],
    "alegria": [("i", 0.045, 0, 0.025), ("i", 0.045, 5, 0.025), ("i", 0.045, 7, 0.025), ("i", 0.17, 12)]}, _)


# ---------------------------------------------------------------- 39 Cisneve, que vira Cisnevão
def _(som, f, r):
    f.cresce({"canto": 0.5, "alegria": 0.4, "queda": 0.45}.get(som, 0.2)); base = f.voz.base; fim = f.marcas[-1][0] + f.marcas[-1][1]
    if som in ("canto", "alegria"):
        for i, tom in enumerate((12, 16, 19)): f.soma(sino(base * 2 ** (tom / 12), 0.4, GEADA, 0.12), fim - 0.22 + 0.075 * i, 0.12)
    elif som == "queda": f.soma(gelo_canta(0.36, 4800, 700, r), fim - 0.18, 0.18)
    elif som == "dor": f.soma(gelo_canta(0.14, 6000, 1600, r), 0, 0.18)
    else: f.soma(sino(base * 2 ** (12 / 12), 0.25, GEADA, 0.07), f.marcas[-1][0], 0.08)


receita("cisneve", "Treme de friozinho, e a geada tine no fim.", Voz(1.776, tamanho=1.10, brilho=1.2, nasal=0.15, sopro=0.08, veludo=0.14, rouco=0.002, sobe=-2, cai=-1.2, entra=0.03, sai=0.09, treme=(0.75, 10.5)), {
    "chamado_1": [("hu", 0.13, {0: -2, 0.4: 0, 1: -1}, 0.04), ("hu", 0.16, (-1, -4))],
    "chamado_2": [("hu", 0.24, {0: -4, 0.5: 0, 1: -2})],
    "canto": [("hu", 0.15, 0, 0.04), ("hu", 0.17, 5, 0.03), ("huo", 0.76, falha(9, 4, salto=3))],
    "dor": [("hu", 0.18, {0: 4, 0.2: 7, 1: -2})],
    "queda": [("uo", 0.76, {0: 6, 0.3: 3, 0.6: 0, 1: -7})],
    "alegria": [("hu", 0.09, 0, 0.02), ("hu", 0.09, 4, 0.02), ("hu", 0.28, {0: 7, 0.4: 9, 1: 9})]}, _)


# ---------------------------------------------------------------- 40 Corvino, que vira Corvéu
def _(som, f, r):
    f.cresce({"canto": 0.6, "alegria": 0.45, "queda": 0.5}.get(som, 0.24))
    # a sombra dele ainda não sabe cantar junto: repete depois, baixinho, e mais grave do que ele
    ultima = Frase(f.voz.outra(base=f.voz.base * 2 ** (-7 / 12), brilho=1.5, sopro=0.22, rouco=0.004), f.notas[-1:], int(r.integers(1, 9999))).som
    f.soma(ultima, f.marcas[-1][0] + min(0.34, f.marcas[-1][1] * 0.75 + 0.06), 0.42 if som in ("canto", "alegria", "queda") else 0.28)
    return longe(f.som, sala=0.22, molhado=0.10, fosco=2200, semente=40)


receita("corvino", "Grasna fininho, e a sombra repete baixinho depois.", Voz(1.849, tamanho=1.10, brilho=0.6, nasal=0.35, sopro=0.08, veludo=0.08, rouco=0.009, sobe=-3, cai=-3.5, entra=0.010, sai=0.06, treme=(0.5, 6.0)), {
    "chamado_1": caca(("ra", 0.10, (-1, -5), 0.0, 1.0, {"cede": 1.3})),
    "chamado_2": caca(("ka", 0.055, -3, 0.05), ("ra", 0.11, (0, -4), 0.0, 1.0, {"cede": 1.3})),
    "canto": [("ra", 0.14, 0, 0.04), ("ra", 0.12, 3, 0.03), ("ra", 0.13, 7, 0.03), ("rao", 0.56, falha(8, 0, salto=4))],
    "dor": [("ra", 0.16, {0: 4, 0.2: 7, 1: -3})],
    "queda": [("rao", 0.70, {0: 6, 0.3: 3, 0.6: 0, 1: -8})],
    "alegria": [("ka", 0.065, 0, 0.025), ("ka", 0.065, 3, 0.025), ("ka", 0.065, 7, 0.025), ("ra", 0.24, {0: 9, 0.5: 12, 1: 11})]}, _)
