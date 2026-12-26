#!/usr/bin/env python3
"""
Os dois quadros da escolha da casa que não estava ali ontem (textures/gui/casa/escolha.png, 256×100): à esquerda a mata de noite, de onde
ela vem com você; à direita a beira de uma vila de noite, com casas de vários povos. O meio da frente fica livre: é lá que o jogo põe a
casa viva.

Uso: python3 ferramentas/gerar_casa.py [--ver FOLHA.png]
"""
import math
import random
import sys
from pathlib import Path

from PIL import Image

import gerar_lojas as loja

L, A = 128, 100
RAIZ = Path(__file__).resolve().parent.parent
SAIDA = RAIZ / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/casa/escolha.png"


def ceu(t, alto, baixo, ate):
    """O céu em faixas largas, do alto até a linha do chão."""
    a, b = loja.rgb(alto), loja.rgb(baixo)
    for y in range(ate):
        k = (y // 6) * 6 / ate
        t.ret(0, y, L, 1, tuple(round(p + (q - p) * k) for p, q in zip(a, b)))


def luar(t, cx, cy, r, cor="#F3EBCB", halo="#5A6C9C"):
    for k in range(5, 0, -1):
        for y in range(cy - r - k * 4, cy + r + k * 4 + 1):
            for x in range(cx - r - k * 4, cx + r + k * 4 + 1):
                if math.hypot(x - cx, y - cy) <= r + k * 4:
                    t.ponto(x, y, halo, 16)
    t.oval(cx - r, cy - r, cx + r, cy + r, cor)
    for x, y, q in ((-3, -2, 2), (2, 3, 1), (3, -3, 1)):
        t.oval(cx + x, cy + y, cx + x + q, cy + y + q, loja.tom(cor, -0.12))


def estrelas(t, r, n, ate):
    for _ in range(n):
        x, y = r.randrange(L), r.randrange(ate)
        t.ponto(x, y, "#FFF6D8", r.choice((110, 160, 230)))


def copa(t, r, x, y, larg, alto, cor):
    """Folhas em cachos, com a borda de cima mais clara."""
    for _ in range(int(larg * alto / 22)):
        cx, cy, q = x + r.randrange(larg), y + r.randrange(alto), r.randint(3, 6)
        t.oval(cx - q, cy - q // 2, cx + q, cy + q // 2, loja.tom(cor, r.uniform(-0.22, 0.1)))
    for _ in range(larg):
        t.ponto(min(L - 1, x + r.randrange(larg)), min(A - 1, y + r.randrange(alto)), loja.tom(cor, 0.35), 150)


def tronco(t, r, x, larg, y0, y1, cor):
    t.ret(x, y0, larg, y1 - y0, cor)
    t.ret(x, y0, 1, y1 - y0, loja.tom(cor, 0.22))
    t.ret(x + larg - 1, y0, 1, y1 - y0, loja.tom(cor, -0.35))
    for y in range(y0, y1, 3):
        t.ponto(x + r.randrange(1, max(2, larg - 1)), y, loja.tom(cor, -0.3))
        t.ponto(x + r.randrange(1, max(2, larg - 1)), min(y + 1, y1 - 1), loja.tom(cor, -0.3))
    for k in (1, 2):  # as raízes
        t.ret(x - k, y1 - 3 + k, larg + 2 * k, 1, loja.tom(cor, -0.12 * k))


def cogumelo(t, x, chao, h, raio, chapeu, pintas=None):
    t.ret(x - 2, chao - h, 4, h, "#B9A993")
    t.ret(x - 2, chao - h, 1, h, "#D8CBB6")
    t.ret(x + 1, chao - h, 1, h, "#85766A")
    y = chao - h
    for j in range(raio):
        w = round(math.sqrt(1 - (1 - (j + 1) / raio) ** 2) * raio)
        t.ret(x - w, y - raio + j, 2 * w, 1, loja.tom(chapeu, 0.25 if j < 2 else 0 if j < raio - 2 else -0.3))
    t.ret(x - raio + 1, y, 2 * raio - 2, 1, "#7A6A60")
    for dx, dy in pintas or ():
        t.ret(x + dx, y + dy, 2, 2, "#EFE2CF")


def vagalumes(t, r, n, y0, y1):
    for _ in range(n):
        x, y = r.randrange(4, L - 4), r.randrange(y0, y1)
        for i, j in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            t.ponto(x + i, y + j, "#D9F27A", 70)
        t.ponto(x, y, "#F6FFC2", 235)


def mata():
    t, r = loja.Tela(L, A), random.Random(7)
    ceu(t, "#0B1326", "#1F3350", 74)
    estrelas(t, r, 16, 40)
    luar(t, 92, 25, 8)
    for x, w in ((6, 3), (19, 2), (33, 3), (52, 2), (70, 3), (84, 2), (104, 3), (120, 2)):  # a mata de longe
        t.ret(x, 14, w, 62, "#172940")
    copa(t, r, 0, 0, L, 9, "#142A35")
    for x, w in ((26, 5), (76, 4), (110, 6)):
        tronco(t, r, x, w, 8, 77, "#24272F")
    copa(t, r, 14, 4, 34, 15, "#17342F")
    copa(t, r, 98, 2, 30, 17, "#17342F")
    t.ret(0, 74, L, A - 74, "#1D3527")  # o chão
    for _ in range(420):
        x, y = r.randrange(L), r.randrange(74, A)
        t.ponto(x, y, loja.tom("#1D3527", r.choice((-0.25, 0.18, 0.32))), 200)
    for y in range(76, A):  # o caminho até ela
        m = 64 + round(math.sin(y / 7) * 3)
        w = 7 + (y - 76) // 2
        for x in range(m - w, m + w):
            t.ponto(x, y, loja.tom("#4A3E33", r.uniform(-0.14, 0.12)), 210)
    tronco(t, r, 4, 11, 0, 86, "#33291F")
    tronco(t, r, 116, 10, 0, 90, "#33291F")
    copa(t, r, 0, 0, 40, 17, "#1D4032")
    copa(t, r, 90, 0, 38, 11, "#1D4032")
    cogumelo(t, 27, 88, 11, 9, "#A8322C", ((-5, -5), (1, -7), (4, -3)))
    cogumelo(t, 104, 83, 8, 7, "#7B5A42")
    cogumelo(t, 17, 94, 4, 4, "#A8322C", ((-1, -3),))
    vagalumes(t, r, 9, 40, 92)
    for x in range(L):  # a noite fecha nos cantos
        for y in range(A):
            q = max(0, math.hypot((x - 64) / 64, (y - 50) / 50) - 0.86)
            if q:
                t.ponto(x, y, "#060A14", min(150, round(q * 330)))
    return t


ACESA = "#FFD36B"


def luz(t, x, y, w, h, moldura):
    """Uma janela acesa, com o clarão em volta."""
    for k in (3, 2, 1):
        for j in range(y - k, y + h + k):
            for i in range(x - k, x + w + k):
                t.ponto(i, j, "#FFB347", 26)
    t.ret(x, y, w, h, ACESA)
    t.ret(x, y, w, 1, "#FFF0B0")
    if w > 3:
        t.ret(x + w // 2, y, 1, h, moldura)


def tenda(t, x, chao):  # a estepe: feltro claro, porta pintada
    t.ret(x, chao - 11, 26, 11, "#8E8FA0")
    t.ret(x, chao - 11, 1, 11, "#A9AABA")
    t.poli([(x - 2, chao - 11), (x + 9, chao - 20), (x + 16, chao - 20), (x + 27, chao - 11)], "#A5A6B8")
    t.ret(x + 9, chao - 21, 8, 2, "#B0532F")
    for i in range(0, 26, 4):
        t.ret(x + i, chao - 9, 2, 1, "#3E5E9A")
    t.ret(x + 9, chao - 9, 8, 9, "#B0532F")
    luz(t, x + 11, chao - 7, 4, 7, "#7A3420")


def sobrado(t, x, chao):  # o Japão antigo: madeira escura, dois telhados de beiral comprido
    for y, w in ((chao - 13, 28), (chao - 27, 22)):
        m = x + 14
        t.ret(m - w // 2 + 3, y, w - 6, 13, "#3A2A26")
        t.poli([(m - w // 2 - 1, y), (m - w // 2 + 5, y - 5), (m + w // 2 - 5, y - 5), (m + w // 2 + 1, y)], "#4C566E")
        t.ret(m - w // 2 - 1, y, w + 2, 1, "#77829C")
        luz(t, m - 6, y + 4, 5, 5, "#3A2A26")
        luz(t, m + 2, y + 4, 5, 5, "#3A2A26")


def redonda(t, x, chao):  # os Kassena: barro pintado, chapéu de palha
    t.ret(x, chao - 13, 18, 13, "#7C4C36")
    t.ret(x, chao - 13, 1, 13, "#99634A")
    for i in range(0, 18, 4):
        t.poli([(x + i, chao - 9), (x + i + 2, chao - 12), (x + i + 4, chao - 9)], "#E6DCC8")
        t.ret(x + i, chao - 4, 2, 2, "#1E1A1C")
    t.ret(x, chao - 8, 18, 1, "#1E1A1C")
    t.poli([(x - 3, chao - 13), (x + 8, chao - 24), (x + 9, chao - 24), (x + 20, chao - 13)], "#8C7442")
    t.linha([(x + 3, chao - 14), (x + 8, chao - 23)], "#B09758")
    luz(t, x + 7, chao - 7, 4, 7, "#1E1A1C")


def pedra(t, x, chao):  # os Andes: pedra encaixada, palha íngreme
    r = random.Random(3)
    t.ret(x, chao - 14, 24, 14, "#5D6072")
    for y in range(chao - 14, chao, 4):
        k = x + r.randrange(3)
        while k < x + 24:
            w = r.randint(4, 7)
            t.ret(k, y, min(w - 1, x + 24 - k), 3, loja.tom("#6E7186", r.uniform(-0.1, 0.12)))
            k += w
    t.poli([(x - 2, chao - 14), (x + 11, chao - 31), (x + 13, chao - 31), (x + 26, chao - 14)], "#8A6F3E")
    for i in range(0, 26, 3):
        t.linha([(x - 1 + i, chao - 15), (x + 7 + i // 3, chao - 24)], "#A78A52")
    luz(t, x + 10, chao - 9, 5, 5, "#3C3340")


def cupula(t, x, chao):  # a Vila do Amanhã: casa impressa em terra, jardim no alto
    t.oval(x, chao - 20, x + 24, chao + 16, "#8D7F8E")
    for k in range(0, 18, 3):
        t.linha([(x + 3, chao - k), (x + 21, chao - k)], "#A093A2")
    t.oval(x + 3, chao - 22, x + 21, chao - 14, "#4C7F55")
    for i in range(5, 20, 4):
        t.ponto(x + i, chao - 21, "#E79AC0")
    t.oval(x + 8, chao - 12, x + 15, chao - 5, "#FFE9A3")
    luz(t, x + 10, chao - 10, 4, 4, "#8D7F8E")


def vila():
    t, r = loja.Tela(L, A), random.Random(12)
    ceu(t, "#101A3A", "#4B4F86", 72)
    estrelas(t, r, 46, 46)
    luar(t, 24, 17, 6)
    t.poli([(0, 60), (22, 44), (44, 57), (70, 41), (98, 56), (127, 46), (127, 80), (0, 80)], "#2A3463")
    t.poli([(0, 68), (30, 58), (66, 65), (104, 57), (127, 63), (127, 84), (0, 84)], "#243A4F")
    sobrado(t, 48, 69)
    tenda(t, 2, 71)
    pedra(t, 79, 70)
    redonda(t, 31, 73)
    cupula(t, 104, 74)
    t.ret(0, 72, L, A - 72, "#2F5A45")  # a beira da vila
    for _ in range(520):
        x, y = r.randrange(L), r.randrange(72, A)
        t.ponto(x, y, loja.tom("#2F5A45", r.choice((-0.22, 0.14, 0.26))), 200)
    for y in range(72, A):
        m = 60 - round((y - 72) * 0.4)
        w = 4 + (y - 72) // 3
        for x in range(m - w, m + w):
            t.ponto(x, y, loja.tom("#8B7660", r.uniform(-0.14, 0.1)), 220)
    for x, y in ((20, 84), (98, 82)):  # dois lampiões no caminho
        t.ret(x, y - 14, 1, 14, "#2C2230")
        luz(t, x - 1, y - 18, 3, 4, "#2C2230")
        t.ret(x - 2, y - 19, 5, 1, "#2C2230")
    for x, y, c in ((8, 92, "#E7B0C8"), (13, 95, "#F0E2A0"), (113, 91, "#C9B8F0"), (119, 95, "#E7B0C8"), (108, 95, "#F0E2A0"), (30, 96, "#C9B8F0")):
        t.ret(x, y, 2, 2, c)
        t.ret(x, y + 2, 1, 2, "#1F4434")
    return t


def folha():
    im = Image.new("RGBA", (2 * L, A))
    im.paste(mata().im, (0, 0))
    im.paste(vila().im, (L, 0))
    return im


if __name__ == "__main__":
    f = folha()
    if len(sys.argv) > 2 and sys.argv[1] == "--ver":
        f.resize((f.width * 4, f.height * 4), Image.NEAREST).save(sys.argv[2])
        print("vista em", sys.argv[2])
    else:
        SAIDA.parent.mkdir(parents=True, exist_ok=True)
        f.convert("RGB").save(SAIDA, optimize=True)
        print("gravado", SAIDA.relative_to(RAIZ), SAIDA.stat().st_size, "bytes")
