"""O que é dos ofícios, esculpido em cubinhos: os dez chapéus (um por trabalho), a pena de quem virou mestre, a estrela do galeto do dia e as
dez obras-primas.

Uso, de dentro de ferramentas/: python3 oficios3d.py                       grava tudo
                                python3 oficios3d.py --ver folha.png [nome…]   só desenha, para olhar

Os chapéus são só desenho no corpo do galeto (client/trabalho/ChapeuDoOficio): a frente deles é o z maior, e a boca fica no chão da escultura.
As obras-primas são blocos (trabalho/obraprima) e itens: o desenho da mochila sai da própria escultura."""
import json
import math
import sys

import numpy as np
from PIL import Image

from itens3d import ASSETS, Massa, folha, grava, icone, modelo

CHAPEUS, OBRAS = {}, {}
OURO, OURO_CLARO, FERRO, MADEIRA, ESCURA, CREME, RUBRO, PALHA = "#F2B632", "#FFE08A", "#8E9AA8", "#9A6238", "#5E3A22", "#F4E8CE", "#CF2F36", "#E2BE6E"


def chapeu(f):
    CHAPEUS[f.__name__] = lambda: f(Massa("oficio/" + f.__name__)) or None
    def faz():
        m = Massa("oficio/" + f.__name__); f(m); return m
    CHAPEUS[f.__name__] = faz; return f


def obra_prima(f):
    nome = f.__name__.removeprefix("o_")
    def faz():
        m = Massa("obra_prima_" + nome); f(m); return m
    OBRAS[nome] = faz; return f


def raio(m, c=(16, 16)): return np.hypot(m.x - c[0], m.z - c[1])
def volta(m, c=(16, 16)): return np.degrees(np.arctan2(m.x - c[0], m.z - c[1]))      # 0 = frente


# ---------------------------------------------------------------- os chapéus
@chapeu
def obra(m):        # chapéu de jornal dobrado, com um lápis atrás da orelha
    alto = 17 - abs(m.x - 16) * .78; grossa = 6.2 - m.y * .2
    m.poe((abs(m.x - 16) < 15) & (m.y < alto) & (abs(m.z - 16) < grossa), "#F1EBDB", .04)
    m.poe((abs(m.x - 16) < 15.5) & (m.y < 4.5 + abs(m.x - 16) * .05) & (abs(m.z - 16) < 7.2), "#FBF7EC", .03)
    letra = (m.y % 2 < 1) & (m.y > 5.5) & (abs(m.x - 16) < 11 - m.y * .6) & (m.sorte.random((32, 1, 1)) > .18)
    m.pinta(letra, "#8D8678", .05); m.pinta((m.y > 10.5) & (m.y < 13) & (abs(m.x - 16) < 2.2), "#4A4640", .04)
    m.pinta((m.y > 1) & (m.y < 3) & (abs(m.x - 9) < 4) , "#B9B1A0", .05); m.pinta((m.y > 1) & (m.y < 3) & (abs(m.x - 23) < 4), "#B9B1A0", .05)
    m.poe(m.tubo([(26, 3, 21), (27.5, 6.5, 6)], 1.1), OURO, .03); m.poe(m.ovo((27.6, 6.7, 5), 1.2), "#E98A9A", .03); m.poe(m.ovo((25.9, 2.9, 21.8), .9), "#3A3230", .03)

@chapeu
def lenha(m):       # gorro xadrez com abas e pompom
    m.poe(m.ovo((16, 2, 16), (10.5, 11, 10.5)) & (m.y > 0), "#C8352E", .05); x = ((m.x // 3) + (m.z // 3)) % 2 == 0; y = (m.y // 3) % 2 == 0
    m.pinta(x & y, "#7E1F22", .05); m.pinta(~x & ~y, "#2E2226", .05)
    m.poe(m.torno([(0, 11.6), (4, 12)]) & (raio(m) > 9), CREME, .13)
    for s in (-1, 1):
        m.poe(m.caixa((16 + 11.3 * s, 0, 16), (3, 9, 9)) & (m.y >= 0), CREME, .13)
    m.poe(m.ovo((16, 14.5, 16), 3.4), "#FFF6E2", .16)

@chapeu
def mina(m):        # capacete com lampião
    m.poe(m.ovo((16, 1.5, 16), (11, 10.5, 11.5)) & (m.y > 0), "#F4B428", .03); m.poe(m.torno([(0, 13), (1.8, 13)]), "#DE9B1C", .03)
    m.poe((abs(m.x - 16) < 1.6) & m.ovo((16, 1.5, 16), (11.8, 11.8, 12.3)) & (m.y > 1), "#FFCB4E", .02)
    m.poe(m.torno([(2, 11.7), (4, 11.5)]) & (raio(m) > 9), "#6B4A2E", .04)
    m.poe(m.caixa((16, 5.5, 27), (8, 7, 3.4)), "#59616C", .04); m.poe(m.ovo((16, 5.5, 28.6), (3.4, 3.4, 2.2)), "#FFF7C2", .01, True); m.pinta(m.aro((16, 5.5, 29), 3.1, .9, (90, 0, 0)), "#C9D2DC", .03)
    m.poe(m.caixa((16, 9.6, 27), (2, 1.6, 2)), "#C9D2DC", .03)

@chapeu
def plantio(m):     # palha de aba desfiada, fita verde e uma espiga de trigo
    r, a = raio(m), volta(m); beira = 14.6 + 1.1 * np.sin(np.radians(a * 11)) + .5 * np.sin(np.radians(a * 23))
    m.poe((m.y < 1.8 + np.maximum(0, r - 11) * .22) & (m.y >= np.maximum(0, r - 11) * .22) & (r < beira) & (r > 6), PALHA, .13); m.pinta((r % 3 < 1) & (m.y < 3), "#C69A48", .08)
    m.poe(m.torno([(1, 9), (7, 8.4), (10, 6.6), (11.5, 3.5)]), PALHA, .1); m.pinta((m.y > 6) & (m.y % 2.5 < 1), "#C69A48", .06)
    m.poe(m.torno([(1.8, 9.7), (5, 9.4)]), "#4E9A3E", .05)
    m.poe(m.tubo([(24.5, 3, 20), (26.5, 11, 18)], .7), "#B98D3A", .04)
    for i in range(5):
        for s in (-1, 1): m.poe(m.ovo((26 + .3 * i + 1.1 * s, 9.5 + 1.9 * i, 18.4 - .3 * i), (1.1, 1.5, 1.1), (0, 0, -24 * s)), "#F0C95A", .06)

@chapeu
def rega(m):        # chapéu de chuva de aba comprida atrás
    r = raio(m); z = m.z - 16; aba = 13.2 - .24 * np.minimum(0, z); cai = np.maximum(0, r - 9.5) * (.16 + .03 * np.maximum(0, -z) / 4)
    m.poe((r < aba) & (m.y < 3.4 - cai) & (m.y > 1.2 - cai) & (r > 6) & (m.y > 0), "#2E86BE", .04)
    m.poe(m.ovo((16, 2.5, 16), (9.8, 9.6, 9.8)) & (m.y > 1), "#3E9FD6", .03); m.poe(m.torno([(2.8, 10.3), (5, 10.1)]) & (raio(m) > 7), "#1F5F92", .04)
    for a in range(0, 360, 60): m.pinta(abs((volta(m) - a + 180) % 360 - 180) < 5, "#2E86BE", .03)
    m.poe(m.ovo((16, 12.3, 16), 1.5), "#1F5F92", .03)
    for c in ((21.4, 8.6, 22.4), (10.4, 6.8, 23), (15, 11, 20.6)): m.pinta(m.ovo(c, (1, 1.5, 1.6)), "#D9F4FF", .01, True)

@chapeu
def fogo(m):        # lenço de bolinhas com nó atrás e os óculos de ferreiro na testa
    m.poe(m.ovo((16, 0, 16), (11, 8.6, 11.2)) & (m.y > 0), "#C7332E", .04); p = ((m.x + m.y * .5) % 5 < 1.6) & ((m.z + m.y) % 5 < 1.6); m.pinta(p & (m.y > 2.5), "#FFF1DC", .03)
    m.poe(m.ovo((16, 2.5, 4.6), (2.4, 2.2, 2)), "#A72724", .04); m.poe(m.tubo([(16, 2.5, 4.5), (11.5, 1, 1.5)], 1.5), "#C7332E", .05); m.poe(m.tubo([(16, 2.5, 4.5), (20.5, .8, .8)], 1.5), "#C7332E", .05)
    m.poe(m.torno([(1.5, 11.8), (4, 11.6)]) & (raio(m) > 9.5), "#5A3B26", .05)
    for s in (-1, 1):
        m.poe(m.ovo((16 + 5 * s, 6, 26.4), (4.6, 4.4, 2.6)), "#D9A14A", .03); m.poe(m.ovo((16 + 5 * s, 6, 28), (3.2, 3, 1.6)), "#3A3450", .02, True); m.pinta(m.ovo((14.6 + 5 * s, 7.4, 28.6), (1.5, 1.2, 2)), "#FFB45A", .01, True)
    m.poe(m.caixa((16, 6, 27), (2.4, 1.6, 1.4)), "#8E6428", .04)

@chapeu
def energia(m):     # capacete de eletricista com para-raios
    m.poe(m.ovo((16, 1.5, 16), (11, 9.5, 11.5)) & (m.y > 0), "#3C6CD6", .03); m.poe(m.torno([(0, 12.6), (1.6, 12.6)]), "#2B4FA6", .03)
    m.poe(m.caixa((16, 1, 27.5), (13, 1.8, 6)), "#2B4FA6", .03); m.poe((abs(m.z - 16) < 1.5) & m.ovo((16, 1.5, 16), (11.8, 10.6, 12)) & (m.y > 2), "#5E8CF0", .02)
    for a, b in (((18, 9, 25.8), (14.4, 5.8, 27.4)), ((14.4, 5.8, 27.4), (17.8, 5.6, 27.6)), ((17.8, 5.6, 27.6), (14.6, 2.4, 28.2))): m.poe(m.tubo([a, b], .95), "#FFE14A", .02, True)
    m.poe(m.tubo([(16, 9, 16), (16, 19, 16)], 1.05), "#C9743C", .05); m.poe(m.ovo((16, 20, 16), 2.3), "#E49456", .04); m.pinta(m.ovo((16, 20, 16), 2.4) & (m.sorte.random((32, 32, 32)) > .8), "#63B79A", .04); m.poe(m.torno([(10, 3), (11.5, 2.4)]), "#8A4A26", .04)

@chapeu
def carga(m):       # a rodilha de pano que segura a carga na cabeça
    m.poe(m.aro((16, 3.4, 16), 8.6, (4, 3.4)), "#E8703A", .05); f = (volta(m) + m.y * 9) % 60
    m.pinta(f < 16, "#FFF0D2", .04); m.pinta((f >= 26) & (f < 36), "#2E8C8A", .04)
    m.poe(m.tubo([(24.5, 3.5, 20), (28, 1.6, 23), (29.5, .8, 26)], 1.7), "#E8703A", .05); m.pinta((m.x > 28.6) & (m.z > 23), "#FFF0D2", .04)

@chapeu
def pesca(m):       # chapéu de pescador com boia, anzol e mosca de pena
    r = raio(m); m.poe((r < 13.4) & (r > 6) & (m.y < 3.6 - np.maximum(0, r - 9.5) * .5) & (m.y > 1.6 - np.maximum(0, r - 9.5) * .5) & (m.y > 0), "#7C8A4A", .05)
    m.poe(m.torno([(1.6, 10), (8.4, 8.6), (9.6, 7.6)]), "#8E9D58", .05); m.poe(m.torno([(2.6, 10.5), (4.8, 10.2)]), "#5A4630", .05); m.pinta((r % 2.6 < .9) & (m.y < 3.2), "#6B783E", .05)
    m.poe(m.ovo((21.5, 5, 24.6), 2), "#FFF7EC", .02); m.pinta(m.ovo((21.5, 5, 24.6), 2.1) & (m.y > 5), "#E0383A", .02); m.poe(m.caixa((21.5, 7.4, 24.6), (.9, 1.2, .9)), "#3A3230", .02)
    m.poe(m.tubo([(11, 7.5, 25), (10.6, 3.6, 26), (12.4, 2.8, 26), (13, 4.4, 25.8)], .6), "#D6DEE6", .03)
    m.poe(m.tubo([(7, 4, 20), (3.8, 8.5, 17), (3.2, 11, 14)], lambda t: 1.5 - t * .9), "#3FA9C9", .06); m.poe(m.ovo((7, 4, 20.4), 1.3), OURO, .04)

@chapeu
def cuidado(m):     # touca macia com um coração na frente
    m.poe(m.ovo((16, 6, 15.6), (12, 7.2, 12)) & (m.y > 2), "#FFF6EC", .04); a = volta(m); m.pinta((m.y > 3.5) & ((a % 30) < 5), "#F0DCCB", .03)
    m.poe(m.torno([(0, 10.8), (4, 11)]) & (raio(m) > 7), "#F08CA2", .04); m.pinta((m.y > 1.6) & (m.y < 2.5) & ((a % 12) < 6), "#FFE3E8", .02)
    for s in (-1, 1): m.poe(m.ovo((16 + 1.9 * s, 8.8, 27), (2.5, 2.4, 1.6)), "#E8384F", .02, True)
    m.poe((abs(m.x - 16) < (m.y - 3.6) * .95) & (m.y > 3.6) & (m.y < 8.6) & (abs(m.z - 27) < 1.5), "#E8384F", .02, True)

@chapeu
def pena(m):        # a pena dourada de quem virou mestre do ofício: sai do lado direito, para trás
    m.poe(m.tubo([(28, 3, 17), (30, 11, 13), (28.4, 20, 7)], .7), "#B97A18", .03)
    for i in range(22):
        t = i / 21; x, y, z = 28 + 2.6 * math.sin(t * 2.4) - .4 * t, 6 + 15 * t, 15.6 - 8.8 * t ** 1.2; g = 2.9 * math.sin(math.pi * min(1, .22 + t * .84)) ** .8
        m.poe(m.caixa((x, y, z), (1.1, 1.3, 2 * g), (30, 0, 0)), OURO_CLARO if i % 3 else OURO, .03, True)
    m.poe(m.ovo((28, 3.4, 17), (1.6, 2, 2)), RUBRO, .03)

@chapeu
def estrela(m):     # a estrela do galeto do dia, presa na frente por um laço
    x, y = m.x - 16, m.y - 10; r, a = np.hypot(x, y), np.degrees(np.arctan2(x, y)) % 72; a = np.minimum(a, 72 - a); ponta = 4 + 5 * np.maximum(0, 1 - a / 33)
    m.poe((r < ponta) & (abs(m.z - 29.4) < 2.1 - r * .18), OURO_CLARO, .02, True); m.pinta((r > ponta - 1) & (r < ponta + 1), OURO, .02, True)
    for s in (-1, 1): m.poe(m.caixa((16 + 2.4 * s, 2.6, 28.8), (2.6, 6, 1.2), (0, 0, 18 * s)), RUBRO, .03)


# ---------------------------------------------------------------- as obras-primas
def pe(m, cor=MADEIRA, r=10, y=0):
    m.poe(m.torno([(y, r), (y + 1.4, r), (y + 1.5, r - 1.2), (y + 2.6, r - 1.2)]), cor, .07); m.pinta((m.y < y + 3) & (raio(m) % 3.1 < .8), ESCURA, .05)
    m.poe(m.caixa((16, y + 1, 16 + r - .4), (6, 1.4, 1)), OURO, .03)                               # a plaquinha com o nome

@obra_prima
def o_obra(m):      # casinha de passarinho, com telhado de telhas, varanda e chaminé
    pe(m); m.poe(m.tubo([(16, 2, 16), (16, 9, 16)], 1.6), ESCURA, .06); m.poe(m.caixa((16, 15, 16), (13, 12, 11)), "#E9C48A", .05); m.pinta((m.y % 3 < 1) & (m.y > 9) & (m.y < 21), "#C99A5C", .05)
    m.poe(m.caixa((16, 9.4, 17), (16, 1.4, 15)), MADEIRA, .06)
    teto = (m.y < 29 - abs(m.x - 16) * 1.05) & (m.y > 25.6 - abs(m.x - 16) * 1.05) & (abs(m.z - 16) < 8) & (m.y > 18); m.poe((m.y < 26 - abs(m.x - 16) * 1.05) & (m.y > 20) & (abs(m.z - 16) < 5.5), "#E9C48A", .05)
    m.poe(teto, "#C4483A", .06); m.pinta(teto & ((m.z + (m.y // 2 % 2) * 2) % 4 < 1), "#8E2E2A", .05)
    m.pinta((np.hypot(m.x - 16, m.y - 16) < 3.2) & (m.z > 20), "#2E1E18", .02); m.pinta((abs(np.hypot(m.x - 16, m.y - 16) - 3.7) < .6) & (m.z > 20), OURO, .03)
    m.poe(m.tubo([(16, 11.6, 21), (16, 11.6, 25.5)], .8), ESCURA, .04); m.poe(m.caixa((21.5, 25, 13), (3, 7, 3)), "#9A8E88", .08); m.poe(m.caixa((21.5, 28.6, 13), (4, 1.2, 4)), "#6E6460", .05)
    for x in (10.6, 21.4): m.poe(m.caixa((x, 12, 22), (1.2, 3, 1.4)), "#4C8A38", .1)

@obra_prima
def o_lenha(m):     # galo talhado numa tora, com a casca ainda no pé
    m.poe(m.torno([(0, 10.4), (6, 9.6), (9, 9)]), "#5E4026", .14); m.pinta((volta(m) % 20 < 4) & (m.y < 8.6), "#3E2A1A", .08); m.pinta(m.pele(m.torno([(7, 9.2), (9.1, 9.2)])), "#D9AE72", .05); m.pinta((m.y > 8) & (raio(m) % 2.6 < .8), "#B98648", .05)
    C = "#C98F50"; m.poe(m.ovo((16, 15.5, 15.5), (6, 6.4, 8)), C, .05); m.poe(m.tubo([(16, 17, 20), (16, 23, 21.5)], lambda t: 4.2 - 1.2 * t), C, .05); m.poe(m.ovo((16, 24.6, 21.6), (3.3, 3.3, 3.5)), C, .05)
    for i, (y, z) in enumerate(((27, 23.4), (28.3, 21.4), (27.4, 19.2))): m.poe(m.ovo((16, y, z), (1, 2, 1.5)), "#A65A2E", .05)
    m.poe(m.ovo((16, 24, 25.6), (1.3, 1.1, 1.9)), "#F0CE8A", .04); m.poe(m.ovo((16, 21.6, 24.8), (1, 1.7, 1)), "#A65A2E", .04)
    for i in range(5): m.poe(m.tubo([(16 + (i - 2) * 1.3, 16, 9.5), (16 + (i - 2) * 2.1, 22 + 2 * (i % 2), 5.5), (16 + (i - 2) * 2.4, 19 + 2 * (i % 2), 2.4)], lambda t: 1.5 - .6 * t), ("#B97A40", "#DBA766")[i % 2], .05)
    for s in (-1, 1):
        m.poe(m.ovo((16 + 5.6 * s, 15.8, 14.6), (1.6, 3.8, 5.8)), "#B97A40", .05); m.pinta((abs(m.x - 16) > 5.4) & (m.y > 11) & (m.y < 20) & ((m.y + m.z) % 3 < 1), "#8A5526", .04); m.poe(m.ovo((16 + 2.9 * s, 25.2, 23), (.8, .8, .8)), "#2A1A12", .01)
        m.poe(m.tubo([(16 + 2.6 * s, 8.6, 16), (16 + 2.4 * s, 11, 16)], 1), "#8A5526", .04)

@obra_prima
def o_mina(m):      # geodo aberto, de cristais que acendem
    pe(m, "#6E6A70", 9.4); m.poe(m.ovo((16, 14, 15), (12, 11.4, 9.4)), "#77727A", .12); m.pingos(m.cheio, ["#5A565E", "#928C96"], .25)
    m.tira(m.ovo((16, 14.6, 24), (9.4, 9, 9.6))); dentro = m.ovo((16, 14.6, 24), (10.8, 10.4, 11)); m.pinta(dentro & (m.y > 3), "#F3E9F8", .05); m.pinta(m.ovo((16, 14.6, 24), (10, 9.6, 10.2)), "#A877E0", .06)
    for i, (a, g, c) in enumerate(((0, 8.5, 1.7), (38, 6.6, 1.4), (-40, 7, 1.5), (80, 5, 1.2), (-82, 5.4, 1.2), (125, 5, 1.2), (-128, 4.6, 1.1), (178, 5.4, 1.4))):
        x, y = math.sin(math.radians(a)), math.cos(math.radians(a)); b = (16 + x * 5.4 * (i > 0), 14 + y * 5 * (i > 0), 15.5); p = (16 + x * 2.4 * (i > 0), 14.4 + y * 2.2 * (i > 0), 15.5 + g)
        m.poe(m.tubo([b, p], lambda t, c=c: c * (1 if t < .68 else max(.3, 1 - (t - .68) * 2.6))), ("#C79BFF", "#9AD8FF", "#E6B6FF")[i % 3], .03, True); m.poe(m.ovo(p, .8), "#FFFFFF", .01, True)

@obra_prima
def o_plantio(m):   # vaso de barro pintado, com girassol e espiga
    m.poe(m.torno([(0, 5.6), (1, 6), (7, 8.6), (9.4, 8.8), (9.5, 9.6), (11.4, 9.6)]), "#C26A3E", .06); m.tira(m.torno([(9.6, 7.8), (12, 7.8)])); m.poe(m.torno([(8.6, 7.9), (10.4, 7.9)]), "#4A3020", .14)
    z = (abs(((volta(m) / 30) % 1) - .5) * 5 + 3.4); m.pinta((abs(m.y - z) < .8) & (raio(m) > 5), "#F7E3B8", .03); m.pinta((m.y > 7.4) & (m.y < 8.4) & (raio(m) > 7), "#2E8C8A", .03)
    m.poe(m.tubo([(15, 9, 16), (14, 17, 16.6), (14.6, 22.5, 17.4)], 1), "#4C8A38", .06); c = (14.8, 23.6, 19)
    for i in range(12):
        a = math.radians(i * 30); m.poe(m.ovo((c[0] + 5.2 * math.sin(a), c[1] + 5.2 * math.cos(a), c[2] - .6 * (i % 2)), (1.4, 2.9, 1), (0, 0, -i * 30)), ("#FFC62E", "#F2A51C")[i % 2], .03)
    m.poe(m.ovo(c, (3.7, 3.7, 1.9)), "#5A3418", .1); m.pingos(m.ovo(c, (3.8, 3.8, 2.1)), ["#8A5628", "#3A2010"], .4)
    for a, x, y in ((40, 11, 15), (-44, 18, 18)): m.poe(m.ovo((x, y, 17), (3.6, 1.1, 1.8), (0, 0, a)), "#5FA544", .07)
    m.poe(m.tubo([(20.5, 9, 14), (22.6, 15, 13)], .9), "#4C8A38", .05); m.poe(m.ovo((23.2, 18.4, 12.8), (2.2, 4.2, 2.2), (0, 0, -12)), "#FFD95A", .03); m.pinta(m.ovo((23.2, 18.4, 12.8), (2.4, 4.4, 2.4), (0, 0, -12)) & ((m.y % 2 < 1) ^ (m.x % 2 < 1)), "#E8B030", .03)
    m.poe(m.ovo((21.8, 16, 12.8), (1, 4, 2), (0, 0, 14)), "#6FB24E", .06); m.poe(m.ovo((25, 15.6, 12.8), (1, 3.6, 2), (0, 0, -34)), "#5FA544", .06)

@obra_prima
def o_rega(m):      # fonte de mesa: três conchas, e a água que cai de uma na outra
    P = "#B9C2C8"; m.poe(m.torno([(0, 12.4), (1.6, 12.8), (4.4, 13.4)]), P, .07); m.tira(m.torno([(1.9, 11.6), (5, 12)])); m.poe(m.torno([(1.9, 11.7), (3.5, 11.9)]), "#3FA7DC", .05, True)
    m.pingos(m.y > 2.8, ["#8AD4F4", "#D6F3FF"], .1); m.poe(m.torno([(1.9, 2.8), (12, 2)]), P, .06)
    for y, r in ((10.6, 8), (18, 5)):
        m.poe(m.torno([(y - 1.6, 1.8), (y, r - .8), (y + 1.6, r)]), P, .06); m.poe(m.torno([(y + .5, r - 1.1), (y + 1.7, r - .9)]), "#5FC0EC", .05, True); m.pinta((m.y > y - 2) & (m.y < y + 2) & (volta(m) % 40 < 6) & (raio(m) > r - 2), "#93A0A8", .05)
        for a in range(0, 360, 60):
            q = math.radians(a + (30 if y > 15 else 0)); b = 12 if y < 15 else 8
            m.poe(m.tubo([(16 + r * math.sin(q), y + 1.4, 16 + r * math.cos(q)), (16 + (r + .9) * math.sin(q), y - 1, 16 + (r + .9) * math.cos(q)), (16 + (r + 1.1) * math.sin(q), y - 6.4, 16 + (r + 1.1) * math.cos(q))], .7), "#A6E2FA", .04, True)
    m.poe(m.torno([(18, 1.5), (23, 1.2)]), P, .05); m.poe(m.ovo((16, 25, 16), (2.2, 2.9, 2.2)), "#5FC0EC", .03, True); m.poe(m.ovo((16, 28, 16), (.9, 1.4, .9)), "#D6F3FF", .02, True)

@obra_prima
def o_fogo(m):      # brasa presa no vidro soprado, numa garra de ferro
    pe(m, "#3A3A42", 9); F = "#4A4C56"; c = (16, 18, 16)
    for i in range(4):
        a = math.radians(45 + 90 * i); s, k = math.sin(a), math.cos(a); m.poe(m.tubo([(16 + 3 * s, 2, 16 + 3 * k), (16 + 9 * s, 7, 16 + 9 * k), (16 + 10.6 * s, 14, 16 + 10.6 * k), (16 + 9 * s, 21, 16 + 9 * k)], lambda t: 1.5 - .6 * t), F, .07)
    for i in range(26):                                                       # o redemoinho de fogo lá dentro
        t = i / 25; a = t * 11; r = 6.6 * math.sin(math.pi * (.12 + .8 * t)); m.poe(m.ovo((16 + r * math.sin(a), 11 + 15 * t, 16 + r * math.cos(a)), 2.5 - 1.1 * t), ("#FF5A1E", "#FF8A24", "#FFC23A", "#FFF0A0")[min(3, int(t * 4))], .03, True)
    m.poe(m.ovo((16, 16, 16), (3.4, 4.6, 3.4)), "#FFE27A", .02, True); m.poe(m.aro((16, 12, 16), 8.6, .8), "#8FB4C8", .03, True); m.poe(m.aro((16, 25, 16), 5.2, .8), "#CFE6F0", .03, True)
    for a in (20, 200): q = math.radians(a); m.poe(m.tubo([(16 + 8.8 * math.sin(q), 14, 16 + 8.8 * math.cos(q)), (16 + 8.6 * math.sin(q), 20, 16 + 8.6 * math.cos(q)), (16 + 5.6 * math.sin(q), 24.6, 16 + 5.6 * math.cos(q))], .6), "#E8F6FC", .02, True)
    m.poe(m.torno([(27, 1.9), (28, 1.2), (29.6, 1.6)]), F, .05)

@obra_prima
def o_energia(m):   # bobina de cobre com a faísca solta em cima
    pe(m, "#4A5566", 10.4); m.poe(m.torno([(2.6, 6), (19, 4.4)]), "#8A4A26", .05); h = (m.y + volta(m) / 360 * 2.4) % 2.4 < 1.5; m.poe(m.torno([(4, 6.9), (18, 5.3)]) & h, "#E08A48", .05); m.pingos((m.y > 4) & (m.y < 18), ["#63B79A"], .06)
    m.poe(m.torno([(19, 5.4), (20, 5.4)]), "#4A5566", .04); m.poe(m.aro((16, 22.4, 16), 6.4, (2.9, 2.4)), "#C9D6E2", .04); m.poe(m.torno([(20, 4.6), (24, 4.6)]), "#AEBCCA", .04)
    for pts in ([(16, 24, 16), (18, 27, 17), (16.4, 28, 17), (19.6, 31.4, 17.6)], [(10, 24, 19), (7.4, 26, 20), (8.2, 27.4, 20), (4.6, 29.6, 21)], [(22, 24, 12), (25.4, 25.6, 11), (24.4, 27, 11), (28, 29, 10)]): m.poe(m.tubo(pts, .75), "#FFF07A", .01, True)
    for a in (0, 120, 240): q = math.radians(a); m.poe(m.tubo([(16 + 8.4 * math.sin(q), 2, 16 + 8.4 * math.cos(q)), (16 + 8.4 * math.sin(q), 8, 16 + 8.4 * math.cos(q))], 1), "#6E7C90", .05); m.poe(m.ovo((16 + 8.4 * math.sin(q), 8.6, 16 + 8.4 * math.cos(q)), 1.5), "#63D2E8", .02, True)

@obra_prima
def o_carga(m):     # a pilha que não devia parar em pé: caixote, barril, panela, trouxa e um ovo em cima
    m.poe(m.caixa((16, 4.6, 16), (15, 9, 14), (0, 8, 0)), "#C08A4E", .07); m.pinta((m.y < 9.4) & ((m.y % 3 < .9) | (abs(m.x - 9) < 1) | (abs(m.x - 23) < 1)), "#7E5228", .05); m.pinta(m.caixa((16, 4.6, 23.4), (6, 4, 2), (0, 8, 0)), RUBRO, .03)
    b = m._de((17.4, 13, 15.6), (0, 0, 7)); m.poe((np.hypot(b[0], b[2]) < 5.8 - abs(b[1]) * .2) & (abs(b[1]) < 4), "#9A6238", .07); m.pinta((np.hypot(b[0], b[2]) > 4) & (abs(abs(b[1]) - 2.3) < .7), "#5A5F66", .04)
    p = m._de((14.6, 19, 16.4), (0, 0, -9)); m.poe((np.hypot(p[0], p[2]) < 4.8) & (abs(p[1]) < 2.2), "#59616C", .05); m.poe((np.hypot(p[0], p[2]) < 5.4) & (abs(p[1] - 2) < .6), "#8E9AA8", .04)
    for s in (-1, 1): m.poe(m.caixa((14.6 + 5.8 * s, 19.6 - .9 * s, 16.4), (2, 1, 2)), "#8E9AA8", .04)
    m.poe(m.ovo((16.6, 23.4, 16), (4.4, 3, 4.2)), "#3E9FB0", .05); m.pinta((m.y > 20.8) & (m.y < 26) & ((m.x + m.z) % 4 < 1.6), "#F7E3B8", .04); m.poe(m.tubo([(16.6, 25.6, 16), (19.6, 27.6, 16.6)], 1), "#3E9FB0", .05); m.poe(m.tubo([(16.6, 25.6, 16), (13.6, 27.4, 15.6)], 1), "#3E9FB0", .05)
    m.poe(m.ovo((16.4, 29, 16), (1.9, 2.6, 1.9)), "#FFF6E4", .03); m.pingos(m.ovo((16.4, 29, 16), (2, 2.7, 2)), ["#E0A860"], .14)

@obra_prima
def o_pesca(m):     # o barco que ninguém sabe como entrou na garrafa
    m.poe(m.caixa((16, 1, 16), (26, 2, 9)), MADEIRA, .07); m.poe(m.caixa((16, 1.4, 20.6), (7, 1.4, 1)), OURO, .03)
    for x in (8, 22): m.poe(m.caixa((x, 4, 16), (2.4, 5, 10)) & ~m.ovo((x, 13, 16), (40, 8.4, 8.4)), ESCURA, .05)
    V, q = "#A9DCD0", np.hypot(m.y - 13, m.z - 16); larga = np.where(m.x < 22, 8, np.maximum(2.6, 8 - (m.x - 22) * 1.25)); casca = (q < larga) & (q > larga - 1.1) & (m.x > 2) & (m.x < 30)
    m.poe(casca & ((m.y < 8.4) | (m.x > 24.4) | (m.x < 3.2)), V, .05, True); m.poe(casca & (abs(m.x - 21.6) < .6), "#D8F6EE", .03, True); m.poe(casca & (m.y > 19) & (abs(m.z - 18.5) < 1) & (m.x > 5) & (m.x < 18), "#FFFFFF", .01, True)
    m.poe(m.tubo([(29, 13, 16), (31.6, 13, 16)], 2.1), "#C99A5C", .08)
    m.poe((q < 6.9) & (m.y < 9.4 + .7 * np.sin(m.x * .9)) & (m.x > 3) & (m.x < 23), "#2F86C0", .06, True); m.pinta((m.y > 8.6) & (m.y < 10.4) & (q < 7) & (np.sin(m.x * .9) > .6), "#DDF4FF", .02)
    m.poe((abs(m.z - 16) < 2.6 - np.maximum(0, abs(m.x - 12) - 3) * .5) & (abs(m.x - 12) < 7) & (m.y > 8.4) & (m.y < 11.4 + np.maximum(0, abs(m.x - 12) - 4) * .45), "#8A4A2A", .06); m.poe(m.tubo([(12, 11, 16), (12, 19, 16)], .6), ESCURA, .03)
    m.poe((m.x > 12.4) & (m.x < 12.4 + (18.6 - m.y) * .72) & (m.y > 12.4) & (abs(m.z - 16) < .7), "#FFF6E2", .03); m.poe((m.x < 11.6) & (m.x > 11.6 - (18 - m.y) * .6) & (m.y > 12.8) & (abs(m.z - 16) < .7), "#E8553E", .03)

@obra_prima
def o_cuidado(m):   # galinha de pano, de retalhos, com botão no lugar do olho
    m.poe(m.ovo((16, 9, 15), (9.4, 8.8, 10.4)) & (m.y > 0), "#F6D9C6", .04); r = (m.x // 5 + (m.y // 5) * 2 + (m.z // 5) * 3) % 5
    for i, c in enumerate(("#F08CA2", "#8CC6D8", "#F4CE6A", "#A8D08C")): m.pinta((r == i) & (m.y < 18), c, .04)
    k = (m.x % 5 < .9) | (m.z % 5 < .9) | (m.y % 5 < .9); m.pinta(k & ((m.x + m.y + m.z) % 3 < 1.5) & (m.y < 17.4), "#FFFFFF", .02)
    m.poe(m.ovo((16, 20, 21), (5.6, 5.8, 5.6)), "#FFF1E0", .03); m.pinta((abs(m.y - 15.8) < .7) & (m.z > 15), "#F08CA2", .03)
    for y, z in ((26, 23.4), (27.2, 21), (26, 18.4)): m.poe(m.ovo((16, y, z), (1.4, 2.2, 1.7)), "#E0485A", .04)
    m.poe(m.ovo((16, 19.6, 27), (1.9, 1.5, 2.2)), "#F2A53A", .03); m.poe(m.ovo((16, 16.9, 26), (1.3, 1.8, 1.2)), "#E0485A", .03)
    for s, c in ((-1, "#3A5A8A"), (1, "#3A2E2A")):
        m.poe(m.ovo((16 + 5 * s, 21, 23), (1.1, 1.7, 1.7)), c, .02); m.pinta(m.caixa((16 + 6 * s, 21, 23), (2.4, .9, .9)), "#FFFFFF", .01); m.poe(m.ovo((16 + 9 * s, 10, 14), (1.8, 4.4, 6.4), (12, 0, 0)), ("#8CC6D8", "#F4CE6A")[s > 0], .04)
        m.poe(m.ovo((16 + 3.6 * s, .8, 24), (2, 1, 2.6)), "#F2A53A", .03)
    for i in range(3): m.poe(m.ovo((16 + (i - 1) * 2.4, 15 + 1.4 * (i % 2), 4.4), (1.5, 4, 2), (-28, 0, 0)), ("#F08CA2", "#FFF1E0", "#8CC6D8")[i], .04)


LUZ = {"fogo": 10, "energia": 7, "mina": 5}


def grava_bloco(m):
    """A escultura como bloco: os mesmos retângulos, com a textura na pasta dos blocos, e as quatro viradas."""
    nome = m.nome; d, im = modelo(m.centra_no_chao(), "peca"); t = "galetocraft:block/obra_prima/" + nome.removeprefix("obra_prima_")
    p = ASSETS / "textures/block/obra_prima" / (nome.removeprefix("obra_prima_") + ".png"); p.parent.mkdir(parents=True, exist_ok=True); Image.fromarray(im).save(p, optimize=True)
    (ASSETS / "models/block" / (nome + ".json")).write_text(json.dumps(dict(ambientocclusion=False, render_type="minecraft:cutout", textures=dict(t=t, particle=t), elements=d["elements"]), separators=(",", ":")) + "\n", encoding="utf-8")
    vira = {"south": 0, "west": 90, "north": 180, "east": 270}
    (ASSETS / "blockstates" / (nome + ".json")).write_text(json.dumps(dict(variants={f"facing={f}": dict(model="galetocraft:block/" + nome, **({"y": g} if g else {})) for f, g in vira.items()}), indent="\t") + "\n", encoding="utf-8")
    return len(d["elements"])


def no_chao(m):
    q = np.argwhere(m.cheio); d = -int(q.min(0)[1])
    for n in ("cheio", "cor", "liso"): setattr(m, n, np.roll(getattr(m, n), d, axis=1))
    m.alto = int(np.ptp(q[:, 1])) + 1; return m


def grava_chapeu(nome, m):
    """O chapéu não é centrado: a boca fica onde foi esculpida, e a pena e a estrela caem no mesmo lugar em cima de qualquer um."""
    m.centra = lambda: no_ponto(m); n = grava(m, "peca"); p = ASSETS / "items/oficio" / (nome + ".json"); p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(dict(model=dict(type="minecraft:model", model="galetocraft:item/em_3d/oficio/" + nome)), indent="\t") + "\n", encoding="utf-8"); return n


def no_ponto(m): m.alto = 32; return m


def main():
    Massa.centra_no_chao = lambda s: no_chao(s); so = None
    if "--ver" in sys.argv:
        i = sys.argv.index("--ver"); nomes = sys.argv[i + 2:]; folha([f() for n, f in [*CHAPEUS.items(), *(("o_" + k, v) for k, v in OBRAS.items())] if not nomes or n in nomes], sys.argv[i + 1], 6); return
    soma = 0
    for n, f in CHAPEUS.items(): q = grava_chapeu(n, f()); soma += q; print(f"{n:10} {q}", end="  ")
    for n, f in OBRAS.items():
        q = grava_bloco(f()); m = f(); icone(m.centra()).save(ASSETS / "textures/item" / (m.nome + ".png"), optimize=True); grava(f(), "peca"); soma += q; print(f"{n:10} {q}", end="  ")
        (ASSETS / "models/item" / (m.nome + ".json")).write_text(json.dumps(dict(parent="minecraft:item/generated", textures=dict(layer0="galetocraft:item/" + m.nome)), indent=2) + "\n", encoding="utf-8")
        g = lambda q: dict(type="minecraft:model", model="galetocraft:item/" + q)
        (ASSETS / "items" / (m.nome + ".json")).write_text(json.dumps(dict(model=dict(type="minecraft:select", property="minecraft:display_context", cases=[dict(when=["gui", "fixed"], model=g(m.nome))], fallback=g("em_3d/" + m.nome))), indent="\t") + "\n", encoding="utf-8")
    print(f"\n{soma} retângulos")


if __name__ == "__main__": main()
