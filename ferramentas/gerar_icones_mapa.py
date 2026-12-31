"""As figuras do mapa: os galetos em medalhão, os lugares, as marcas da pessoa e a moldura de peneira do mapinha.

Os galetos saem da arte aprovada (o ícone oficial ou, na falta dele, o retrato) e a arte não muda: aqui ela só é encolhida.
Reduzir um retrato de 128 para 24 pixels na hora do jogo deixa o desenho serrilhado; por isso cada tamanho é feito aqui,
pela média da área, com contorno escuro e um pouco mais de cor. O medalhão creme faz todos aparecerem em qualquer chão.

Saída, em galetocraft/src/main/resources/assets/galetocraft/textures/gui/:
  mapa/galetos_<D>.png     uma folha por diâmetro do medalhão, em pixels da tela: 8 colunas, na ordem do número da espécie.
                           Linhas 0 a 6: a figura (cabem 56 espécies); 7 a 13: a silhueta com "?" de quem nunca foi encontrado;
                           14: anéis e setas; 15 e 16: os sinais ao lado do medalhão (mais acima, mais abaixo e quantos são).
  sprites/mapa/*.png       em pontos da interface: peneira_<lado>, norte, lugar_<tipo>, nota_<0 a 7>, botao_<nome>, rosa, quadro
Uso: python3 ferramentas/gerar_icones_mapa.py [--prova arquivo.png]
"""
import json
import math
import sys
from functools import lru_cache
from pathlib import Path

import numpy as np
from PIL import Image

RAIZ = Path(__file__).resolve().parent.parent
RECURSOS = RAIZ / "galetocraft/src/main/resources"
GUI = RECURSOS / "assets/galetocraft/textures/gui"
FOLHAS, SPRITES = GUI / "mapa", GUI / "sprites/mapa"

# 14 pontos no mapinha e 18 no mapa grande, nas interfaces de tamanho 1 a 4 (e um maior para telas de muitos pixels)
DIAMETROS = (14, 18, 28, 36, 42, 54, 56, 72, 84)
COLUNAS = 8
# as mesmas de client/mapa/Figuras.java: quantas linhas de galetos cabem na folha, e onde ficam as outras
DE_GALETOS = 7
MARCAS, SINAIS, LINHAS = 2 * DE_GALETOS, 2 * DE_GALETOS + 1, 2 * DE_GALETOS + 3
FOLGA, FOLGA_VULTO = 1.07, .98          # a figura passa um tiquinho da beira do medalhão; o vulto fica dentro
ARO = 6               # a grossura da moldura do mapinha, em pontos
ESCURO, FIO = (36, 20, 10), (58, 34, 16)
CREME, CREME_SOMBRA, PALHA = (250, 238, 208), (232, 209, 160), (222, 184, 112)


# ---------------------------------------------------------------- conta com pixels (RGBA em float, 0 a 255)

def disco(n, raio, s=8):
    x = (np.arange(n * s) + .5) / s - n / 2
    return (np.hypot(x[:, None], x[None]) <= raio).astype(float).reshape(n, s, n, s).mean((1, 3))


def polar(n, s=8):
    """Raio e ângulo (0 = para cima, no sentido do relógio) de cada pedacinho, para as formas dos anéis."""
    x = (np.arange(n * s) + .5) / s - n / 2
    return np.hypot(x[:, None], x[None]), np.arctan2(x[None] * np.ones((n * s, 1)), -x[:, None] * np.ones((1, n * s)))


def media(forma, n, s=8):
    return forma.astype(float).reshape(n, s, n, s).mean((1, 3))


def por(base, cor, alfa):
    """Pinta por cima: cor (um RGB ou uma imagem) com este tanto de tinta (0 a 1)."""
    alfa = alfa[..., None]
    antes = base[..., 3:] / 255
    fim = alfa + antes * (1 - alfa)
    base[..., :3] = np.where(fim > 0, (np.asarray(cor, float) * alfa + base[..., :3] * antes * (1 - alfa)) / np.maximum(fim, 1e-6), 0)
    base[..., 3:] = fim * 255
    return base


def engordar(cheio, vezes=1):
    for _ in range(vezes):
        v = cheio.copy()
        v[1:] |= cheio[:-1]
        v[:-1] |= cheio[1:]
        v[:, 1:] |= cheio[:, :-1]
        v[:, :-1] |= cheio[:, 1:]
        cheio = v
    return cheio


# ---------------------------------------------------------------- os galetos

def especies():
    dados = json.loads((RECURSOS / "galetocraft_dados/especies.json").read_text(encoding="utf-8"))["especies"]
    return [e["id"] for e in sorted(dados, key=lambda e: e["numero"])]


@lru_cache(None)
def arte(id_):
    """A arte e o menor círculo que a cobre: assim a figura comprida e a gorducha enchem o medalhão por igual."""
    oficial = GUI / f"icone/{id_}.png"
    a = np.asarray(Image.open(oficial if oficial.exists() else GUI / f"retrato/{id_}.png").convert("RGBA")).astype(float)
    ys, xs = np.nonzero(a[..., 3] > 150)
    pontos = np.stack([xs + .5, ys + .5], -1)
    c = pontos.mean(0)
    for i in range(3000):
        longe = pontos[np.hypot(*(pontos - c).T).argmax()]
        c = c + (longe - c) / (i + 2)
    return a, c, np.hypot(*(pontos - c).T).max()


def encolher(a, c, raio, n, raio_px, s=6):
    """A figura com o círculo dela no meio de n×n pixels, pela média da área (alfa pré-multiplicado)."""
    lado = a.shape[0]
    p = a.copy()
    p[..., :3] *= p[..., 3:] / 255
    x = ((np.arange(n * s) + .5) / s - n / 2) * raio / raio_px
    ix, iy = np.floor(c[0] + x).astype(int), np.floor(c[1] + x).astype(int)
    vx, vy = (ix >= 0) & (ix < lado), (iy >= 0) & (iy < lado)
    g = np.zeros((n * s, n * s, 4))
    g[np.ix_(vy, vx)] = p[np.ix_(iy[vy], ix[vx])]
    g = g.reshape(n, s, n, s, 4).mean((1, 3))
    g[..., :3] = np.where(g[..., 3:] > 0, g[..., :3] * 255 / np.maximum(g[..., 3:], 1e-6), 0)
    return g


def nitidez(g, forca):
    """Realça o miolo depois de encolher: olho, bico e crista voltam a aparecer."""
    def borrar(x):
        y = np.pad(x, ((1, 1), (1, 1), (0, 0)), "edge")
        return (y[:-2, 1:-1] + y[2:, 1:-1] + y[1:-1, :-2] + y[1:-1, 2:] + 4 * x) / 8
    al = g[..., 3:] / 255
    base = borrar(g[..., :3] * al) / np.maximum(borrar(al), 1e-3)
    r = g.copy()
    r[..., :3] = np.clip(g[..., :3] + (g[..., :3] - base) * forca, 0, 255)
    return r


def figura(id_, n, d, folga):
    """A figura de alfa firme, com contorno, e a máscara do que é ela (sem o contorno)."""
    a, c, raio = arte(id_)
    g = nitidez(encolher(a, c, raio, n, d / 2 * folga), .7)
    m = g[..., :3].mean(-1, keepdims=True)
    g[..., :3] = np.clip((m + (g[..., :3] - m) * 1.2 - 128) * 1.08 + 136, 0, 255)
    cheio = g[..., 3] >= 118
    fim = np.zeros((n, n, 4))
    fim[engordar(cheio, max(1, round(d / 28)))] = [*ESCURO, 255]
    fim[cheio, :3] = g[cheio, :3]
    return fim, cheio


def medalhao(n, d):
    m, u = np.zeros((n, n, 4)), max(1, d / 28)
    por(m, FIO, disco(n, d / 2))
    por(m, PALHA, disco(n, d / 2 - u))
    x = (np.arange(n) + .5 - n / 2) / d * 2
    t = np.clip(.5 + (x[None] + x[:, None]) * .38, 0, 1)[..., None]
    return por(m, np.array(CREME) * (1 - t) + np.array(CREME_SOMBRA) * t, disco(n, d / 2 - 1.9 * u))


INTERROGA = [".###.", "##.##", "...##", "..##.", "..#..", ".....", "..#.."]


def interroga(n, d):
    z = max(1, d // 14)
    q = np.array([[c == "#" for c in linha] for linha in INTERROGA]).repeat(z, 0).repeat(z, 1)
    m = np.zeros((n, n), bool)
    y, x = (n - q.shape[0]) // 2, (n - q.shape[1]) // 2
    m[y:y + q.shape[0], x:x + q.shape[1]] = q
    return m


def espora(raio, ang, quantas, de, ate, larga):
    """Pontas para fora do anel: largas em "de", finas em "ate"."""
    passo = 2 * math.pi / quantas
    a = np.abs((ang + passo / 2) % passo - passo / 2) * raio
    t = (raio - de) / (ate - de)
    return (t >= 0) & (t <= 1) & (a <= larga * (1 - t))


def aneis(n, d):
    """A linha das marcas: rival, rival vencido, Encantado, Lenda, destaque, escolhido, eu e ponta de fora do mapa. E, à parte, chefe."""
    p = d / 14                       # um ponto do mapinha
    raio, ang = polar(n)
    r = d / 2
    feitos = []

    def anel(cor, brilho, grosso=1.5, pontas=None, falha=None):
        m = np.zeros((n, n, 4))
        fita = (raio <= r + grosso * p) & (raio >= r - 1.5 * p)
        fora = (raio <= r + (grosso + .5) * p) & (raio >= r - 1.5 * p)
        if pontas is not None:
            quantas, ate, larga = pontas
            fita |= espora(raio, ang, quantas, r + grosso * p * .6, r + ate * p, larga * p)
            fora |= espora(raio, ang, quantas, r + grosso * p * .6, r + (ate + .9) * p, (larga + .75) * p)
        if falha is not None:
            corte = (np.abs((ang + falha / 2) % falha - falha / 2) * raio) < .55 * p
            fita &= ~corte
        por(m, FIO, media(fora, n))
        por(m, cor, media(fita, n))
        luz = fita & (np.cos(ang + math.pi / 4) > .25) & (raio > r + (grosso - .7) * p) & (raio <= r + grosso * p)
        por(m, brilho, media(luz, n))
        return m

    feitos.append(anel((214, 48, 40), (255, 138, 112), pontas=(8, 2.6, .9)))                         # rival: anel com esporas
    feitos.append(anel((226, 188, 104), (255, 232, 168), falha=math.pi / 5))                         # vencido: palha, em gomos
    m = anel((255, 194, 61), (255, 240, 168))                                                        # Encantado: ouro e duas estrelas
    x = (np.arange(n * 8) + .5) / 8 - n / 2
    for sx, sy, t in ((.72, -.72, 2.5), (-.76, .66, 1.8)):
        dx, dy = np.abs(x[None] - sx * (r + .7 * p)), np.abs(x[:, None] - sy * (r + .7 * p))
        por(m, FIO, media((np.sqrt(dx) + np.sqrt(dy)) <= math.sqrt((t + .9) * p), n))
        por(m, (255, 252, 226), media((np.sqrt(dx) + np.sqrt(dy)) <= math.sqrt(t * p), n))
    feitos.append(m)
    feitos.append(anel((255, 176, 46), (255, 244, 190), grosso=1.0, pontas=(12, 2.5, 1.25)))          # Lenda: um sol
    m = np.zeros((n, n, 4))                                                                          # destaque: anel fino, cresce no jogo
    por(m, FIO, media((raio <= r + 2 * p) & (raio >= r - .2 * p), n) * .8)
    por(m, (255, 246, 196), media((raio <= r + 1.5 * p) & (raio >= r + .3 * p), n))
    feitos.append(m)
    feitos.append(anel((255, 250, 232), (255, 255, 255), grosso=1.1))                                # debaixo do mouse

    def poligono(pontos, dentro=0.0):
        """Pontos em volta do meio, no sentido do relógio; "dentro" encolhe a forma por igual."""
        x = (np.arange(n * 8) + .5) / 8 - n / 2
        X, Y = np.meshgrid(x, x)
        soma = np.zeros_like(X, bool)
        for lado in pontos:          # cada pedaço convexo
            m = np.ones_like(X, bool)
            for (ax, ay), (bx, by) in zip(lado, lado[1:] + lado[:1]):
                ax, ay, bx, by = ax * p, ay * p, bx * p, by * p
                m &= ((bx - ax) * (Y - ay) - (by - ay) * (X - ax)) / math.hypot(bx - ax, by - ay) >= dentro * p
            soma |= m
        return soma

    # eu: a seta, com o rabo recortado (duas metades convexas que se encostam no meio)
    def seta(k):
        t, a, b, c = -5.4 - 1.5 * k, 3.7 + 1.05 * k, 4.2 + .85 * k, 2.1 + .75 * k
        return [[(0, t), (a, b), (0, c)], [(0, t), (0, c), (-a, b)]]
    m = np.zeros((n, n, 4))
    por(m, FIO, media(poligono(seta(1.15)), n))
    por(m, (255, 248, 226), media(poligono(seta(.72)), n))
    por(m, (206, 42, 36), media(poligono(seta(0)), n))
    por(m, (246, 104, 78), media(poligono([seta(-.12)[1]]), n))
    feitos.append(m)
    m = np.zeros((n, n, 4))                                                                          # ponta: aponta para fora da borda
    ponta = lambda k: [[(0, -3.2 - 1.5 * k), (3.0 + 1.2 * k, 1.6 + .7 * k), (-3.0 - 1.2 * k, 1.6 + .7 * k)]]
    por(m, FIO, media(poligono(ponta(.75)), n))
    por(m, (255, 202, 74), media(poligono(ponta(0)), n))
    feitos.append(m)
    # chefe: anel vermelho e uma coroa de ouro em cima (a fileira das marcas está cheia: este vai para a última casa da folha)
    m = anel((198, 38, 34), (255, 138, 112), grosso=1.3)
    fio = np.zeros_like(raio, bool)
    ouro = np.zeros_like(raio, bool)
    for graus, alto in ((0, 2.9), (-31, 2.5), (31, 2.5)):              # zero é para cima
        a = np.abs((ang - math.radians(graus) + math.pi) % (2 * math.pi) - math.pi) * raio
        t = (raio - r) / (alto * p)
        ouro |= (t >= -.2) & (t <= 1) & (a <= 2.1 * p * (1 - t))
        fio |= (t >= -.4) & (t <= 1.3) & (a <= 2.1 * p * (1 - t) + .8 * p)
    faixa = np.abs((ang + math.pi) % (2 * math.pi) - math.pi) <= math.radians(45)
    ouro |= faixa & (raio <= r + 1.1 * p) & (raio >= r - .9 * p)
    fio |= faixa & (raio <= r + 1.5 * p) & (raio >= r - 1.4 * p)
    por(m, FIO, media(fio, n))
    por(m, (255, 194, 61), media(ouro, n))
    por(m, (255, 240, 168), media(ouro & (raio > r + .3 * p) & (np.cos(ang + .5) > .9), n))
    feitos.append(m)
    return feitos


def folha(d, ids):
    n = 2 * math.ceil(d * 10 / 14) + 2
    assert len(ids) <= COLUNAS * DE_GALETOS, "não cabem mais galetos na folha: aumente DE_GALETOS aqui e VULTOS em Figuras.java"
    im = np.zeros((LINHAS * n, COLUNAS * n, 4))
    base, pergunta = medalhao(n, d), interroga(n, d)
    for i, id_ in enumerate(ids):
        fig, _ = figura(id_, n, d, FOLGA)
        x, y = i % COLUNAS * n, i // COLUNAS * n
        im[y:y + n, x:x + n] = por(base.copy(), fig[..., :3], fig[..., 3] / 255)
        vulto, cheio = figura(id_, n, d, FOLGA_VULTO)
        vulto[cheio, :3] = (92, 62, 38)
        vulto = por(base.copy(), vulto[..., :3], vulto[..., 3] / 255)
        por(vulto, ESCURO, engordar(pergunta, max(1, d // 28)).astype(float))
        por(vulto, (255, 214, 92), pergunta.astype(float))
        y += DE_GALETOS * n
        im[y:y + n, x:x + n] = vulto
    for i, m in enumerate(aneis(n, d)):
        linha, coluna = (MARCAS, i) if i < COLUNAS else (LINHAS - 1, COLUNAS - 1)
        im[linha * n:(linha + 1) * n, coluna * n:(coluna + 1) * n] = m
    vezes = d // 14 if d % 14 == 0 else d // 18
    for i, s in enumerate(sinais()):
        s = s.resize((s.width * vezes, s.height * vezes), 0)
        x, y = i % COLUNAS * n + (n - s.width) // 2, (SINAIS + i // COLUNAS) * n + (n - s.height) // 2
        im[y:y + s.height, x:x + s.width] = np.asarray(s)
    return Image.fromarray(np.clip(np.round(im), 0, 255).astype(np.uint8), "RGBA")


# ---------------------------------------------------------------- em pontos: moldura, lugares e notas

CORES = {"k": "24140A", "r": "D23A2E", "R": "96241C", "q": "F0745A", "o": "FFC23D", "O": "C98A1E", "y": "FFE58A", "w": "FFF8E6",
         "c": "F0DFB6", "s": "D2B47C", "t": "E8C468", "T": "B98A3A", "m": "7A4A22", "M": "583214", "n": "A86C34", "N": "CF9450",
         "g": "4F8F3A", "G": "34662A", "l": "84C94C", "b": "4F8FD6", "B": "2F5C9E", "z": "A9D6F2", "a": "B4B6BE", "A": "7C7F8A",
         "d": "55565F", "x": "F4F6FC", "f": "EE5A2A", "F": "FF9A2E", "p": "C46A3E", "e": "8A5A2C"}

LUGARES = {
    # a largada de uma pista: o arco quadriculado, com a medalha do número
    "corrida": ["y.wkwkwkw.y",
                "n.kwkwkwk.n",
                "nNNNNNNNNNn",
                "rrrr.o.rrrr",
                "mrr.oco.rrm",
                "r..ockco..r",
                "m...oco...m",
                "r....o....r",
                "m.........m",
                "r.........r",
                "m.........m"],
    # o X do mapa rasgado, num papel de beira roída
    "xis": [".sccccccs..",
            "ccwwwwwwcs.",
            "cwrwwwrwwcs",
            "cwrrwrrwwc.",
            "cwwrrrwwwcs",
            "cwwwrwwwwc.",
            "cwwrrrwwwcs",
            "cwrrwrrwwc.",
            "cwrwwwrwwcs",
            "sccwwcwwcs.",
            ".s.ccscc..."],
    # uma maravilha do mapa: a estrela de quem achou
    "maravilha": [".....o.....",
                  "....oyo....",
                  "....oyo....",
                  "ooooywyoooo",
                  ".oyywwwyyo.",
                  "..oywwwyo..",
                  "..oyywyyo..",
                  ".oyyyoyyyo.",
                  ".oyyo.oyyo.",
                  "oyoo...ooyo",
                  "oo.......oo"],
    # a casa de um Mestre: telhado de duas águas, a porta acesa e a pluma em cima
    "casa_de_mestre": [".....ff....",
                       "....fFf....",
                       "...rrFrr...",
                       "..rrqrrrr..",
                       ".rrqrrrrrr.",
                       "rRRRRRRRRRr",
                       ".nNNNNNNNn.",
                       ".nNoyyoNNn.",
                       ".nNoyyoNNn.",
                       ".nNoyyoNNn.",
                       ".mmmmmmmmm."],
    # a terra de uma espécie: a bandeira com a crista
    "terra": ["n.rrrrrrrr.",
              "nrrrrrrrrr.",
              "nrrowowrrr.",
              "nrroooorr..",
              "nrrwkwwoor.",
              "nrrwwwwrrr.",
              "nrrrwwrrrr.",
              "n.rrrrrrrr.",
              "n..........",
              "n..........",
              "N.........."],
    # um ovo no ninho de choco
    "ninho": ["....www....",
              "...wwwws...",
              "...wwowwc..",
              "..wowwwwc..",
              "..wwwwowc..",
              "t.cwowwcs.t",
              "TtTcwwcsTtT",
              "ntTtTTtTtTn",
              "NNNNNNNNNNn",
              "mMmmmMmmmMm",
              "nNnnnnnNnnn"],
    # a pena dourada: aonde o compadre mandou ir
    "caminho": [".......ooo.",
                ".....ooyyoo",
                "....ooyyooO",
                "...ooyyoooO",
                "..OoyyooooO",
                "..ooyoooOO.",
                ".OoyyoooO..",
                ".ooyoOOO...",
                ".oyOO......",
                ".MO........",
                "M.........."],
    # a fogueira do Mestre
    "mestre": ["....f......",
               "....ff..f..",
               "...fFf.ff..",
               "..ffFFffF..",
               ".ffFyFFFFf.",
               ".fFFyyFyFf.",
               ".fFyywyyFf.",
               "..fFywwFf..",
               ".NnfFFFfnN.",
               "nMMnnnnMMNn",
               ".mm.MmM.mm."],
    # a cadeira de fio, com o Mestre sentado nela hoje
    "cadeira": ["..RrrrrrR..",
                ".RwrwrwrwR.",
                ".rwrwrwrwr.",
                ".rwrwrwrwr.",
                ".rwrwrwrwr.",
                "ArwrwrwrwrA",
                "ARrrrrrrrRA",
                "aAwrwrwrwAa",
                "AAAAAAAAAAA",
                ".A.A...A.A.",
                ".A.......A."],
    # o chapéu de palha de quem está de passagem
    "galista": ["....ttt.....",
                "...tyytyt...",
                "..tyyttttT..",
                "..tytttttTg.",
                "..rrrrrrRgl.",
                ".TRRRRRRRgT.",
                "tyyytttttttT",
                ".TttttttTTT.",
                "...TTTTT...."],
    # a ruína: um portal de pedra com um pedaço caído e a luz de quem mora lá dentro
    "ruina": ["..aaaaa..a.",
              ".aAAAAAa.Aa",
              "aAAdddAAaAA",
              "aAdkkkdAAdA",
              "aAkkykkAAA.",
              "aAkyyykAAd.",
              "aAkywykAA..",
              "aAkyyykAAa.",
              "aAkyyykAAAa",
              "nnnnnnnnnnn"],
    # quem manda ali: a coroa e a cara de poucos amigos
    "chefe": ["o....o....o",
              "oo..oyo..oo",
              "oyo.oyo.oyo",
              "oyyoyyyoyyO",
              "ooroorooroO",
              "OOOOOOOOOOO",
              ".rrrrrrrrR.",
              ".rkkrrrkkR.",
              ".rrwkrkwrR.",
              "..rrryorR..",
              "...RroOR...",
              "....RRR...."],
    # um chefão: só a coroa, do metal do grau dele
    **{f"chefao_{n}": [linha.translate(str.maketrans("oyw", cores)) for linha in (
        "o....w....o",
        "oo..oyo..oo",
        "oyo.oyo.oyo",
        "oyyoyyyoyyo",
        "oyyyyyyyyyo",
        "oywyywyywyo",
        "oyyyyyyyyyo",
        ".ooooooooo.",
        ".oyyyyyyyo.",
        ".ooooooooo.")] for n, cores in (("bronze", "MpN"), ("prata", "dax"), ("ouro", "Oow"))},
    # o galo que não dorme: o topete, os parafusos e os olhos bem abertos
    "insone": ["....rrRr....",
               "...rrrRRR...",
               "..gllllllG..",
               ".gllllllllG.",
               ".gwwwggwwwG.",
               "agwkwggwkwGa",
               "AgwwwooowwGA",
               ".gGggoOoggG.",
               ".gGGgrrrgGG.",
               "..GGGrrRGG..",
               "...ddddddd.."],
    # o velho do Fim, de costas: o cabelo branco e o manto de retalhos
    "velho": ["....www....",
              "...wwwca...",
              "...wwcca...",
              "...wccca...",
              "..kkkkkkk..",
              ".fffcccBBk.",
              ".ffrccbBBk.",
              ".kkkkkkkkk.",
              "yycGGGrrryk",
              "ycyGlGrwrrk",
              "yycGGGrrryk"],
    # a Copa dos Espantalhos que ficou no meio
    "copa": ["..yooooOO..",
             "yoyooooOOoO",
             "y.yooooOO.O",
             "yoyooooOOoO",
             "...ooooO...",
             "....ooO....",
             ".....O.....",
             ".....O.....",
             "....ooO....",
             "...rrrrR...",
             "..mmmmmmM.."],
    # quem ficou de revanche
    "rival": [".r..r..r..",
              ".rr.rr.rr.",
              ".rrrrrrrr.",
              "..nnnnnnn.",
              ".kknnnnnnn",
              "oonkknNnnn",
              "OonwknNNnn",
              ".RRnnnNNnn",
              ".RRnnnnnnn",
              "..Rnnnnnnn",
              "...mnnnnm."],
    "poleiro": [".....N.....",
                "....NnN....",
                "...NnnnN...",
                "..NnnnnnN..",
                ".NnnnnnnnN.",
                "NnmmmmmmmnN",
                "..c.....c..",
                ".nNNNNNNNn.",
                "..c.....c..",
                "nNNNNNNNNNn",
                "..s.....s.."],
    "vila": ["...rr.......",
             "..rqrr......",
             ".rqrrrr.ff..",
             "rqrrrrrRFff.",
             ".cccccRfFfff",
             ".cbccsfFffffp",
             ".cbcmcswwwc.",
             ".cccmcswmbc.",
             ".cccmcswmwc."],
    "comerciante": ["RrwwrrwwrrwR",
                    "rrwwrrwwrrwr",
                    "rrwwrrwwrrwr",
                    ".rcs.rcs.rc.",
                    ".n........n.",
                    ".n.oo.ll..n.",
                    ".nOooglFr.n.",
                    "NNNNNNNNNNNN",
                    "nmmnmmnmmnmn",
                    "nmmnmmnmmnmn"],
    # o baú de costas de quem anda de vila em vila
    "mascate": [".lGgGlGgGl.",
                "lgGgGgGgGgl",
                ".GGgGgGgGG.",
                "..M.....M..",
                ".NNNNNNNNN.",
                ".nmmmmmmmn.",
                ".nmmmommmn.",
                ".nNNoyoNNn.",
                ".nmmmOmmmn.",
                ".nmmmmmmmn.",
                ".MMMMMMMMM."],
    # a trouxa caída, com as coisas de quem tombou
    "queda": ["..q....q...",
              "..rq..qr...",
              "...rrrr....",
              "....RR.....",
              "...rqqrr...",
              "..rqrrwrr..",
              ".rqwrrrrrR.",
              ".rrrrwrrrR.",
              "rrwrrrrwrRR",
              "rrrrwrrrrRR",
              ".RRRRRRRRR."],
    # o papel do quadro de pedidos, com a tachinha
    "pedido": ["....rr.....",
               "...rqrR....",
               ".wwwrRwwwc.",
               ".wwwwwwwwc.",
               ".wwwfwwwwc.",
               ".wwfFfwwwc.",
               ".wwfyFwwwc.",
               ".wwwwwwwwc.",
               ".wmmmmmwwc.",
               ".wwwwwwwsc.",
               ".ccccccss.."],
}

NOTAS = [
    # a pena fincada no chão
    ["......rrr",
     ".....rqrr",
     "....rqqrR",
     "...rqqrR.",
     "...rqrrR.",
     "..rqrRR..",
     "..rrR....",
     "..w......",
     ".w.......",
     "gGg......"],
    # casa
    ["....r....",
     "...rqr...",
     "..rqrrr..",
     ".rqrrrrr.",
     "rrrrrrrrr",
     ".ccccccc.",
     ".cbbcmmc.",
     ".cbbcmmc.",
     ".ccccmmc."],
    # estrela
    ["....o....",
     "....o....",
     "...oyo...",
     "oooyyoooo",
     ".ooyyyoO.",
     "..oyyoO..",
     "..ooooO..",
     ".oooOooO.",
     ".oO...OO."],
    # coração
    [".rr...rr.",
     "rqqr.rrrr",
     "rqwqrrrrR",
     "rqqrrrrrR",
     "rrrrrrrrR",
     ".rrrrrrR.",
     "..rrrrR..",
     "...rrR...",
     "....R...."],
    # árvore
    ["...lll...",
     "..lllgg..",
     ".lllggggG",
     ".llggggGG",
     ".lgggGgGG",
     "..ggGGGG.",
     "...GmMG..",
     "....mM...",
     "...nmMM.."],
    # gruta
    ["....aa...",
     "...aaaA..",
     "..aaaaAA.",
     ".aaaAAAA.",
     ".aakkkAAd",
     "aaakkkkAd",
     "aAkkkkkAd",
     "AAkkkkkdd",
     "AAkkkkkdd"],
    # baú
    [".NNNNNNN.",
     "NnnnnnnnN",
     "nmmmmmmmn",
     "MMMMoMMMM",
     "nnnoyonnn",
     "nmmmOmmmn",
     "nmmmmmmmn",
     "nmmmmmmmn",
     "MMMMMMMMM"],
    # cuidado
    ["....o....",
     "....oo...",
     "...ykko..",
     "...ykko..",
     "..yokkoo.",
     "..yokkoo.",
     ".yoooooO.",
     ".yookkooO",
     "yoookkooO",
     "OOOOOOOOO"],
]

# o galo do telhado, igual ao bloco: ferro, crista vermelha e rabo de cobre
NORTE = ["..r.r......",
         "..rrr...pp.",
         ".aaaa..pAAp",
         "oaakaa.A..A",
         "ooaaaAApA.A",
         ".raaaaaAp..",
         ".raawwAA...",
         "...aaAA....",
         "....o......",
         "..AAAAAA..."]

NUMEROS = {"0": ("###", "#.#", "#.#", "#.#", "###"), "2": ("##.", "..#", ".#.", "#..", "###"), "3": ("##.", "..#", ".#.", "..#", "##."),
           "4": ("#.#", "#.#", "###", "..#", "..#"), "5": ("###", "#..", "##.", "..#", "##."), "6": (".##", "#..", "###", "#.#", "###"),
           "7": ("###", "..#", "..#", ".#.", ".#."), "8": ("###", "#.#", "###", "#.#", "###"), "9": ("###", "#.#", "###", "..#", "##."),
           "x": ("...", "#.#", ".#.", "#.#", "..."), "+": ("...", ".#.", "###", ".#.", "...")}


BOTOES = {
    "centro": ["....k....", "....k....", "..kkkkk..", "..k...k..", "kkk.r.kkk", "..k...k..", "..kkkkk..", "....k....", "....k...."],
    "opcoes": ["...kkk...", ".k.kOk.k.", "..kOoOk..", "kkOokoOkk", "kOokkkoOk", "kkOokoOkk", "..kOoOk..", ".k.kOk.k.", "...kkk..."],
    "mais": [".......", "...k...", "...k...", ".kkkkk.", "...k...", "...k...", "......."],
    "menos": [".......", ".......", ".......", ".kkkkk.", ".......", ".......", "......."],
}


def rgba(hexa):
    return tuple(bytes.fromhex(hexa)) + (255,)


def letras(linhas):
    larga = max(map(len, linhas))
    im = Image.new("RGBA", (larga, len(linhas)))
    for y, linha in enumerate(linhas):
        for x, c in enumerate(linha):
            if c != ".":
                im.putpixel((x, y), rgba(CORES[c]))
    return im


def contornar(im, *cores):
    """Um fio de cada cor em volta, de dentro para fora: marrom e creme, para ler em chão claro e em chão escuro."""
    a = np.pad(np.asarray(im), ((len(cores),) * 2, (len(cores),) * 2, (0, 0))).copy()
    for cor in cores:
        cheio = a[..., 3] > 0
        a[engordar(cheio) & ~cheio] = cor
    return Image.fromarray(a, "RGBA")


def lugar(im):
    return contornar(im, rgba("24140A"), rgba("FFF0D8"))


def caipiras():
    """As espécies que atravessam o mundo na revoada (src/main/java/.../evento/Revoada.java): as comuns."""
    dados = json.loads((RECURSOS / "galetocraft_dados/especies.json").read_text(encoding="utf-8"))["especies"]
    return [e["id"] for e in dados if e["raridade"] == "Comum"]


def fileira(id_, quantos=4, passo=8, n=14):
    """A revoada: quatro iguais, um atrás do outro, numa fila torta. Quem vai na frente (à direita) fica por cima."""
    fig, _ = figura(id_, n, 12, FOLGA)
    um = Image.fromarray(np.clip(np.round(fig), 0, 255).astype(np.uint8), "RGBA")
    im = Image.new("RGBA", (n + passo * (quantos - 1), n + 2))
    for i in range(quantos):
        im.alpha_composite(um, (i * passo, (1, 0, 2, 0)[i % 4]))
    im = im.crop(im.getbbox())
    return contornar(im, rgba("FFF0D8"))


def encantados():
    """Os Encantados, que só aparecem no evento deles (src/main/java/.../evento/encantado)."""
    dados = json.loads((RECURSOS / "galetocraft_dados/encantados.json").read_text(encoding="utf-8"))["eventos"]
    return [e["especie"] for e in dados]


def estrela(n, raio, pontas=8):
    """Uma estrela dourada de {pontas} pontas, clara no meio."""
    y, x = np.mgrid[0:n, 0:n] + .5 - n / 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    beira = raio * (.80 + .20 * np.cos(a * pontas) ** 3)
    im = np.zeros((n, n, 4), np.uint8)
    im[r <= beira] = rgba("F0B428")
    im[r <= beira * .84] = rgba("FFE27A")
    im[r <= beira * .66] = rgba("FFF6CC")
    return Image.fromarray(im, "RGBA")


def evento(id_, n=30):
    """O evento de um Encantado: a cara dele por cima de uma estrela dourada."""
    im = estrela(n, n / 2 - 1)
    if id_:
        fig, _ = figura(id_, n, 21, FOLGA)
        im.alpha_composite(Image.fromarray(np.clip(np.round(fig), 0, 255).astype(np.uint8), "RGBA"))
    return contornar(im.crop(im.getbbox()), rgba("5A2E0A"))


def peneira(lado):
    """O aro de madeira da peneira, com a palha trançada por dentro e oito amarrilhos."""
    c = (lado - 1) / 2
    im = np.zeros((lado, lado, 4), np.uint8)
    for y in range(lado):
        for x in range(lado):
            dx, dy = x - c, y - c
            fundo = lado / 2 - math.hypot(dx, dy)                     # quanto já entrou no aro
            if fundo < 0 or fundo > ARO + .6:
                continue
            ang = math.atan2(dx, -dy)
            luz = -(dx + dy) / math.hypot(dx, dy) / math.sqrt(2)      # claro em cima, à esquerda
            arco = ang * lado / 2
            no = abs((ang + math.pi / 4) % (math.pi / 4) - math.pi / 8) * lado / 2
            if fundo < .95 or fundo > ARO - .25:
                cor, luz = ESCURO if fundo < .95 else FIO, 0
            elif no < 3 and fundo < 4.4:                              # o amarrilho: três voltas de palha
                cor = (112, 74, 30) if no > 2.1 else (250, 222, 148) if int(no + .5) != 1 else (206, 160, 80)
            elif fundo > 3.4:                                         # a trança: duas carreiras desencontradas
                carreira = int(fundo > 4.55)
                cor = [(240, 208, 130), (168, 120, 56)][(math.floor(arco / 2) + carreira) % 2]
            else:
                veio = .06 * math.sin(arco * .55 + fundo * 2.1)
                cor = tuple(v * ({1: 1.18, 2: 1.0, 3: .8}[min(3, int(fundo + .55))] + veio) for v in (150, 94, 44))
            im[y, x] = (*(min(255, max(0, int(v * (1 + .22 * luz)))) for v in cor), 255)
    return Image.fromarray(im, "RGBA")


def papel(lado=128):
    """O pergaminho dos lugares nunca vistos. As bordas se encontram: ele se repete sem emenda."""
    sorte = np.random.default_rng(7)
    ang = 2 * np.pi * np.arange(lado) / lado
    manchas = np.zeros((lado, lado))
    for kx in range(-4, 5):                                          # ondas inteiras: o fim de um lado é o começo do outro
        for ky in range(-4, 5):
            peso = sorte.normal() / (1 + math.hypot(kx, ky)) if kx or ky else 0
            manchas += peso * np.cos(kx * ang[None, :] + ky * ang[:, None] + sorte.uniform(0, 2 * np.pi))
    luz = .035 * np.clip(manchas / manchas.std(), -1.6, 1.6)
    luz = np.round(luz / .018) * .018                                # em degraus, como o resto do desenho em pixels
    for _ in range(170):                                             # os fiapos do papel
        x, y, comprido, deitado = *sorte.integers(0, lado, 2), sorte.integers(3, 9), sorte.random() < .7
        claro = .05 if sorte.random() < .5 else -.05
        for i in range(comprido):
            dobra = i * 2 // comprido if sorte.random() < .5 else 0
            luz[(y + (dobra if deitado else i)) % lado, (x + (i if deitado else dobra)) % lado] += claro
    cor = np.array([0xE4, 0xCF, 0x9E]) * (1 + luz)[..., None]
    return Image.fromarray(np.clip(cor, 0, 255).astype(np.uint8), "RGB")


def rosa(n=31):
    """A rosa dos ventos do mapa grande: quatro pontas, metade clara e metade escura, com o norte vermelho."""
    m = n // 2
    im = Image.new("RGBA", (n, n))
    for y in range(-m, m + 1):
        for x in range(-m, m + 1):
            a, b = sorted((abs(x), abs(y)))
            if 14.5 > math.hypot(x, y) > 11 and b <= 14:                 # o aro fino, só entre as pontas
                if 12.4 > math.hypot(x, y) > 11.4 and a > 2:
                    im.putpixel((x + m, y + m), rgba("9A6B35"))
            if a * (m - 3) > (m - b) * 3:                                # fora da ponta: ela tem 3 de meia largura no pé
                continue
            frente = abs(y) >= abs(x)
            claro = (x < 0) == (y < 0) if x and y else (x if frente else y) < 0
            norte = frente and y < 0
            im.putpixel((x + m, y + m), rgba(("F0745A" if x < 0 else "D23A2E") if norte else "FFF0D8" if claro else "9A6B35"))
    return contornar(im, rgba("54351C"))


def quadro(n=40, borda=12):
    """A beira do mapa grande, em nove pedaços: papel gasto e quatro cantoneiras douradas."""
    sorte = np.random.default_rng(3)
    im = Image.new("RGBA", (n, n))
    lado = [int(v) for v in sorte.integers(1, 4, n)]
    lado[borda:n - borda] = [lado[borda + i % 4] for i in range(n - 2 * borda)]   # o miolo se repete sem emenda
    for i in range(n):
        for k, (x, y) in enumerate(((i, 0), (0, i), (i, n - 1), (n - 1, i))):
            dx, dy = ((0, 1), (1, 0), (0, -1), (-1, 0))[k]
            for f in range(lado[(i + 7 * k) % n if borda <= i < n - borda else i] + 2):
                cor = ("1A0E07FF", "6B4A22FF", "A8834AFF", "A8834A90", "A8834A50")[f]
                antes = im.getpixel((x + f * dx, y + f * dy))
                novo = tuple(bytes.fromhex(cor))
                if novo[3] > antes[3] or f == 0:
                    im.putpixel((x + f * dx, y + f * dy), novo)
    canto = letras(["kkkkkkkkk.", "kyyyyyyok.", "kyoooooOk.", "kyokkkkk..", "kyokyok...", "kyokook...", "kyokkk....", "kookk.....", "kOOk......", "kkk......."])
    for k in range(4):
        im.alpha_composite(canto.rotate(-90 * k), ((0, 0), (n - 10, 0), (n - 10, n - 10), (0, n - 10))[k])
    return im


def plaquinha(texto):
    """Quantos estão juntos ali: placa escura com o número em creme."""
    im = Image.new("RGBA", (4 * len(texto) + 1, 7), rgba("3A2210"))
    for i, c in enumerate(texto):
        for y, linha in enumerate(NUMEROS[c]):
            for x, ponto in enumerate(linha):
                if ponto == "#":
                    im.putpixel((1 + 4 * i + x, 1 + y), rgba("FFF0D8" if c != "x" else "FFC23D"))
    return contornar(im, rgba("D2B47C"))


def sinais():
    """Ao lado do medalhão: está mais acima, está mais abaixo e quantos estão juntos (de 2 a 9, e 9+)."""
    setas = [lugar(letras(d)) for d in (["..o..", ".ooo.", "ooooo"], ["ooooo", ".ooo.", "..o.."])]
    return setas + [plaquinha(f"x{n}" if n < 10 else "9+") for n in range(2, 11)]


def sprites():
    prontos = {f"peneira_{l}": peneira(l) for l in (64, 80, 96)}
    prontos["norte"] = contornar(letras(NORTE), rgba("24140A"))
    prontos |= {f"lugar_{n}": lugar(letras(d)) for n, d in LUGARES.items()}
    # o reduto já tem o seu desenho na lista de redutos
    prontos["lugar_reduto"] = contornar(Image.open(GUI / "sprites/lacos/reduto.png").convert("RGBA"), rgba("FFF0D8"))
    prontos |= {f"lugar_revoada_{e}": fileira(e) for e in caipiras()}
    prontos["lugar_encantado"] = evento(None, 18)
    prontos |= {f"lugar_encantado_{e}": evento(e) for e in encantados()}
    prontos |= {f"nota_{i}": lugar(letras(d)) for i, d in enumerate(NOTAS)}
    prontos |= {f"botao_{n}": letras(d) for n, d in BOTOES.items()}
    prontos["rosa"] = rosa()
    prontos["quadro"] = quadro()
    return prontos


def prova(caminho, folhas, soltos):
    """Tudo numa imagem só, sobre os chãos do jogo, para olhar."""
    chaos = [(97, 140, 58), (222, 206, 150), (238, 242, 246), (150, 80, 40), (40, 62, 34), (70, 110, 190)]
    im = Image.new("RGBA", (1720, 1500), (90, 120, 80, 255))
    y = 4
    for d in (28, 42, 56):
        f = folhas[d]
        n, z = f.width // COLUNAS, 2 if d < 56 else 1
        for k in range(LINHAS):
            for i in range(COLUNAS):
                x = (i + (k % DE_GALETOS if k < MARCAS else 0) * COLUNAS) * n * z
                yy = y + (k // DE_GALETOS if k < MARCAS else k - MARCAS + 2) * n * z
                if x + n * z > im.width:
                    continue
                quadro = Image.new("RGBA", (n * z, n * z), (*chaos[i % 6], 255))
                quadro.alpha_composite(f.crop((i * n, k * n, (i + 1) * n, (k + 1) * n)).resize((n * z, n * z), 0))
                im.paste(quadro, (x, yy))
        y += 5 * n * z + 6
    x, alto = 4, 0
    for i, (nome, s) in enumerate(soltos.items()):
        z = 4 if s.width < 40 else 3
        if x + s.width * z > im.width:
            x, y, alto = 4, y + alto + 6, 0
        quadro = Image.new("RGBA", (s.width * z + 8, s.height * z + 8), (*chaos[i % 6], 255))
        quadro.alpha_composite(s.resize((s.width * z, s.height * z), 0), (4, 4))
        im.paste(quadro, (x, y))
        x, alto = x + quadro.width + 4, max(alto, quadro.height)
    im.convert("RGB").save(caminho)


def main():
    ids = especies()
    FOLHAS.mkdir(parents=True, exist_ok=True)
    SPRITES.mkdir(parents=True, exist_ok=True)
    folhas = {d: folha(d, ids) for d in DIAMETROS}
    for d, im in folhas.items():
        im.save(FOLHAS / f"galetos_{d}.png", optimize=True)
        (FOLHAS / f"galetos_{d}.png.mcmeta").write_text('{"texture": {"blur": true}}\n', encoding="utf-8")
    papel().save(FOLHAS / "papel.png", optimize=True)
    soltos = sprites()
    for nome, im in soltos.items():
        im.save(SPRITES / f"{nome}.png", optimize=True)
    (SPRITES / "quadro.png.mcmeta").write_text(
        '{"gui": {"scaling": {"type": "nine_slice", "width": 40, "height": 40, "border": 12}}}\n', encoding="utf-8")
    if "--prova" in sys.argv:
        prova(sys.argv[sys.argv.index("--prova") + 1], folhas, soltos)
    print(f"{len(ids)} galetos em {len(folhas)} tamanhos, {len(soltos)} desenhos do mapa")


if __name__ == "__main__":
    main()
