"""Desenho dos blocos do terreiro: poleiro, nove cadeiras de macarrão, escada do galinheiro, espantalho e galo do telhado.

Tudo o que se vê desses blocos sai daqui: texturas, modelos, blockstates e modelos de item. O dono aprovou
estes desenhos em 23/12/2026. Para mudar uma cor, mexa em CORES, rode o script e abra o jogo de novo.

Como funciona
- As medidas são em pixels do Minecraft: 16 = um bloco. A frente do bloco olha para o norte (z = 0) e o chão é y = 0.
- Cada peça é uma caixa com um desenho por face, sempre com 16 pixels por bloco. Cor é um tom de uma paleta que vai do
  escuro ao claro: luz e sombra andam na paleta, então nunca saem do conjunto.
- Os desenhos à mão são mapas de letras ou números; nada é sorteado. Rodar duas vezes dá o mesmo arquivo.
- Peça maciça vai para <nome>.png; peça recortada (palha, fios) vai para <nome>_recorte.png. Assim, de longe, o vão
  dos fios não abre buraco na madeira.
As medidas que o jogo usa (onde o galeto pousa, altura das travessas, a placa) estão também nas classes Java de cada bloco:
mudou aqui, mude lá.

Uso: python3 ferramentas/arte_blocos.py
"""
import json
import math
from pathlib import Path

from PIL import Image

RAIZ = Path(__file__).resolve().parents[1]
ATIVOS = RAIZ / "galetocraft/src/main/resources/assets/galetocraft"

# ------------------------------------------------------------------ cores: cada paleta vai do escuro ao claro
CORES = {
    "madeira": ("2F2118", "4A3626", "664C35", "836547", "9D7E5B", "B79873", "D0B48D", "E6D2AC"),
    "palha": ("5A4110", "86661B", "B08A28", "D2AE3E", "EACB60", "F9E694"),
    "corda": ("5E3F16", "8F682A", "BE9141", "DFB866", "F4DA98"),
    "barro": ("4F2314", "7A3820", "A3522F", "C57145", "DF976A"),
    "milho": ("A9650F", "DD9A1D", "F8CB3E", "FFE98A"),
    "vermelho": ("551411", "87221A", "B33828", "D2583F", "E88B6D"),
    "creme": ("9A8A6C", "C4B594", "E4D8BB", "F8F0DC"),
}


def rgb(paleta, tom):
    c = CORES[paleta]
    c = c[max(0, min(len(c) - 1, tom))]
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


# ------------------------------------------------------------------ materiais desenhados à mão (repetem para os lados)
# números = tom da paleta. A fibra corre de cima para baixo.
FIBRA = """
4434434544454344
4434434544454344
4534434443454424
4534544443453424
5534543443443425
5534543453443425
5444543453443444
5444543453444544
5445443454444544
5445443454344544
4345424554344543
4345424544344443
4344424544345443
4434424544355443
4434434544455344
4434434544454344
"""
FEIXE = """
3442334243324432
3442334243324432
3452335243325432
3451335243325431
3451345343315431
2451345343215441
2441345344215441
2441344344215341
2341344334225341
2341244334225342
3341244234235342
3341254234235342
3441254234234332
3442253244234332
3442253243234432
3432334243324432
"""
MATERIAIS = {"fibra": FIBRA, "feixe": FEIXE}
MATERIAIS = {n: [[int(c) for c in l] for l in m.split()] for n, m in MATERIAIS.items()}


# ------------------------------------------------------------------ pintura
class Tela:
    """Um desenho pequeno: cada ponto é (paleta, tom) ou vazio."""

    def __init__(self, larg, alt):
        self.larg, self.alt = larg, alt
        self.pontos = {}

    def p(self, x, y, paleta, tom):
        if 0 <= x < self.larg and 0 <= y < self.alt:
            self.pontos[x, y] = (paleta, max(0, min(len(CORES[paleta]) - 1, tom)))
        return self

    def material(self, nome, paleta, dx=0, dy=0, deitado=False, soma=0):
        """Cobre tudo com o material; deitado = a fibra corre para o lado."""
        m = MATERIAIS[nome]
        for y in range(self.alt):
            for x in range(self.larg):
                a, b = (y, x) if deitado else (x, y)
                self.p(x, y, paleta, m[(b + dy) % len(m)][(a + dx) % len(m[0])] + soma)
        return self

    def liso(self, paleta, tom):
        for y in range(self.alt):
            for x in range(self.larg):
                self.p(x, y, paleta, tom)
        return self

    def tom(self, x, y, soma):
        """Clareia (soma positiva) ou escurece um ponto, sem sair da paleta."""
        if (x, y) in self.pontos:
            self.p(x, y, self.pontos[x, y][0], self.pontos[x, y][1] + soma)
        return self

    def linha(self, y, soma):
        for x in range(self.larg):
            self.tom(x, y, soma)
        return self

    def coluna(self, x, soma):
        for y in range(self.alt):
            self.tom(x, y, soma)
        return self

    def mapa(self, x0, y0, desenho, legenda):
        """Desenho à mão: cada letra vira (paleta, tom); '.' deixa como está e '_' apaga."""
        for y, l in enumerate(desenho.strip("\n").split("\n")):
            for x, c in enumerate(l):
                if c == "_":
                    self.pontos.pop((x0 + x, y0 + y), None)
                elif c not in ". ":
                    self.p(x0 + x, y0 + y, *legenda[c])
        return self

    def espelho(self):
        t = Tela(self.larg, self.alt)
        t.pontos = {(self.larg - 1 - x, y): c for (x, y), c in self.pontos.items()}
        return t

    def escuro(self, quanto):
        """O mesmo desenho, com todos os tons mais fundos."""
        t = Tela(self.larg, self.alt)
        for (x, y), (paleta, tom) in self.pontos.items():
            t.p(x, y, paleta, tom - quanto)
        return t

    def recorte(self, x, y, larg, alt):
        t = Tela(larg, alt)
        t.pontos = {(a - x, b - y): c for (a, b), c in self.pontos.items() if x <= a < x + larg and y <= b < y + alt}
        return t

    def imagem(self):
        im = Image.new("RGBA", (self.larg, self.alt), (0, 0, 0, 0))
        for (x, y), c in self.pontos.items():
            im.putpixel((x, y), rgb(*c))
        return im


# ------------------------------------------------------------------ texturas e modelos
class Folha:
    """Uma textura quadrada onde os desenhos das faces vão sendo guardados, um ao lado do outro."""

    def __init__(self, nome, lado, fundo=None):
        self.nome, self.lado = nome, lado
        self.im = Image.new("RGBA", (lado, lado), rgb(*fundo) if fundo else (0, 0, 0, 0))
        self.ja = {}
        self.x = self.y = self.fila = 0

    def lugar(self, tela):
        im = tela.imagem()
        chave = (im.size, im.tobytes())
        if chave not in self.ja:
            if self.x + im.width > self.lado:
                self.x, self.y, self.fila = 0, self.y + self.fila, 0
            assert self.y + im.height <= self.lado, f"{self.nome}: não cabe mais desenho em {self.lado}x{self.lado}"
            self.im.paste(im, (self.x, self.y))
            self.ja[chave] = (self.x, self.y)
            self.x, self.fila = self.x + im.width, max(self.fila, im.height)
        return self.ja[chave]

    def uv(self, tela, larg, alt):
        x, y = self.lugar(tela)
        e = 16 / self.lado
        return [arred(x * e), arred(y * e), arred((x + larg) * e), arred((y + alt) * e)]


def arred(v):
    v = round(float(v), 4)
    return int(v) if v == int(v) else v


def giro(x=0.0, y=0.0, z=0.0):
    """Matriz de rotação em graus, na ordem do Minecraft: primeiro x, depois y, depois z."""
    (sa, ca), (sb, cb), (sc, cc) = ((math.sin(math.radians(v)), math.cos(math.radians(v))) for v in (x, y, z))
    return ((cc * cb, cc * sb * sa - sc * ca, cc * sb * ca + sc * sa),
            (sc * cb, sc * sb * sa + cc * ca, sc * sb * ca - cc * sa),
            (-sb, cb * sa, cb * ca))


def vezes(a, b):
    return tuple(tuple(sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)) for i in range(3))


def aplicar(m, v):
    return tuple(sum(m[i][k] * v[k] for k in range(3)) for i in range(3))


def angulos(m):
    """Os três ângulos (x, y, z) de uma matriz de rotação."""
    y = math.asin(max(-1, min(1, -m[2][0])))
    if abs(m[2][0]) > .99999:  # deitado de lado: x e z viram a mesma coisa
        return math.degrees(math.atan2(-m[1][2], m[1][1])), math.degrees(y), 0
    return math.degrees(math.atan2(m[2][1], m[2][2])), math.degrees(y), math.degrees(math.atan2(m[1][0], m[0][0]))


LADOS = ("north", "south", "west", "east", "up", "down")


class Modelo:
    """Lista de caixas. Num bloco de dois andares, cada caixa vai para a metade em que está o meio dela."""

    def __init__(self, macico, recorte, particula):
        self.folhas = {"macico": macico, "recorte": recorte}
        self.particula = particula
        self.caixas = []

    def caixa(self, de, ate, faces, gira=None, eixo=None, **mais):
        """de/ate: cantos da caixa. faces: {lado: Tela}. gira: ângulos (x, y, z) em volta de eixo (padrão: o meio)."""
        meio = tuple((a + b) / 2 for a, b in zip(de, ate))
        m = giro(*gira) if gira else giro()
        eixo = eixo or meio
        centro = tuple(e + d for e, d in zip(eixo, aplicar(m, tuple(c - e for c, e in zip(meio, eixo)))))
        self.solta(centro, tuple(b - a for a, b in zip(de, ate)), faces, m, **mais)

    def solta(self, centro, tam, faces, m=None, recorte=False, **mais):
        """Caixa pelo centro, tamanho e matriz de rotação. mais: shade=False (sem a sombra do jogo, como as plantas), light_emission=0 a 15."""
        self.caixas.append((centro, tam, faces, m, "recorte" if recorte else "macico", mais))

    def placa(self, centro, larg, alt, tela, m=None, deitada=False, **mais):
        """Desenho recortado sem grossura, visto dos dois lados: em pé (como quem olha de frente) ou deitado (como quem olha de cima)."""
        if deitada:
            self.solta(centro, (larg, 0, alt), {"up": tela, "down": (tela, "v")}, m, True, **mais)
        else:
            self.solta(centro, (larg, alt, 0), {"north": tela, "south": (tela, "h")}, m, True, **mais)

    def palha(self, centro, larg, alt, tela, m=None, deitada=False):
        """Placa de palha: clara dos dois lados, como as plantas do jogo."""
        self.placa(centro, larg, alt, tela, m, deitada, shade=False)

    def json(self, andar=None, encolhe=1.0):
        """O modelo do bloco. andar 0 ou 1: só as caixas daquela metade, contadas a partir do chão dela. encolhe: a peça toda menor, em volta do pé."""
        elementos, usadas = [], set()
        for centro, tam, faces, m, folha, mais in self.caixas:
            if andar is not None and (centro[1] >= 16) != (andar == 1):
                continue
            c = (8 + (centro[0] - 8) * encolhe, (centro[1] - 16 * (andar or 0)) * encolhe, 8 + (centro[2] - 8) * encolhe)
            de, ate = [a - t * encolhe / 2 for a, t in zip(c, tam)], [a + t * encolhe / 2 for a, t in zip(c, tam)]
            assert min(de) >= -16 and max(ate) <= 32, f"peça fora do limite do Minecraft: {de} {ate}"
            e = {"from": [arred(v) for v in de], "to": [arred(v) for v in ate], **mais}
            if m is not None:
                x, y, z = (arred(v) for v in angulos(m))
                if x or y or z:
                    e["rotation"] = {"origin": [arred(v) for v in c], "x": x, "y": y, "z": z}
            e["faces"] = {}
            for lado in LADOS:
                if lado in faces:
                    larg, alt = {"n": (tam[0], tam[1]), "s": (tam[0], tam[1]), "w": (tam[2], tam[1]), "e": (tam[2], tam[1]),
                                 "u": (tam[0], tam[2]), "d": (tam[0], tam[2])}[lado[0]]
                    tela, vira = faces[lado] if isinstance(faces[lado], tuple) else (faces[lado], "")
                    x1, y1, x2, y2 = self.folhas[folha].uv(tela, larg, alt)
                    uv = [x2, y1, x1, y2] if vira == "h" else [x1, y2, x2, y1] if vira == "v" else [x1, y1, x2, y2]
                    e["faces"][lado] = {"uv": uv, "texture": "#" + folha}
            usadas.add(folha)
            elementos.append(e)
        texturas = {"particle": self.particula}
        texturas.update({f: f"galetocraft:block/{self.folhas[f].nome}" for f in ("macico", "recorte") if f in usadas})
        return {"textures": texturas, "elements": elementos}


def gravar(im, caminho):
    caminho.parent.mkdir(parents=True, exist_ok=True)
    im.save(caminho)


def gravar_json(dados, caminho):
    caminho.parent.mkdir(parents=True, exist_ok=True)
    caminho.write_text(json.dumps(dados, ensure_ascii=False, indent="\t") + "\n", encoding="utf-8")


VIRADO = {"north": 0, "east": 90, "south": 180, "west": 270}


def gravar_folhas(m):
    for f in m.folhas.values():
        gravar(f.im, ATIVOS / f"textures/block/{f.nome}.png")


def variantes(nome, modelos):
    """O blockstate: cada modelo virado para os quatro lados. modelos: {"half=lower": nome do modelo, ...}."""
    v = {}
    for caso, modelo in modelos.items():
        for lado, y in VIRADO.items():
            v[f"facing={lado}" + (f",{caso}" if caso else "")] = {"model": f"galetocraft:block/{modelo}", **({"y": y} if y else {})}
    gravar_json({"variants": v}, ATIVOS / f"blockstates/{nome}.json")


def somar_modelo(modelo, outro, prefixo):
    """Põe as caixas de outro no modelo, com as texturas dele sob o prefixo."""
    for e in outro["elements"]:
        for face in e["faces"].values():
            face["texture"] = face["texture"].replace("#", f"#{prefixo}_")
    modelo["elements"] += outro["elements"]
    modelo["textures"].update({f"{prefixo}_{k}": v for k, v in outro["textures"].items() if k != "particle"})


def item_inteiro(nome, m, gui, mao=(0, 200, 0), tam=0.30, junto=()):
    """O móvel de dois andares inteiro na mão e no inventário: as mesmas caixas, na metade do tamanho, num modelo só.

    gui: (ângulos, deslocamento, escala) no inventário. junto: {prefixo: outro Modelo} que entra no mesmo desenho.
    """
    modelo = m.json(encolhe=0.5)
    for prefixo, outro in dict(junto).items():
        somar_modelo(modelo, outro.json(encolhe=0.5), prefixo)
    angulo, lugar, escala = gui
    cena = lambda r, t, e: {"rotation": list(r), "translation": list(t), "scale": [e] * 3}
    modelo = {"parent": "minecraft:block/block", "gui_light": "front", "display": {
        "gui": cena(angulo, lugar, escala), "fixed": cena((0, 180, 0), (0, 0, 0), 1.0), "ground": cena((0, 0, 0), (0, 3, 0), 0.6), "head": cena((0, 180, 0), (0, 12, 0), 1.0),
        "firstperson_righthand": cena(mao, (0, 3, 0), tam * 1.7), "firstperson_lefthand": cena(mao, (0, 3, 0), tam * 1.7),
        "thirdperson_righthand": cena((70, 0, 0), (0, 2.5, 1), tam * 1.8), "thirdperson_lefthand": cena((70, 0, 0), (0, 2.5, 1), tam * 1.8)}, **modelo}
    gravar_json(modelo, ATIVOS / f"models/item/{nome}.json")
    gravar_json({"model": {"type": "minecraft:model", "model": f"galetocraft:item/{nome}"}}, ATIVOS / f"items/{nome}.json")
    (ATIVOS / f"textures/item/{nome}.png").unlink(missing_ok=True)


def gravar_alto(nome, m):
    """Bloco de dois andares: um modelo por metade. O item é o móvel inteiro (item_inteiro)."""
    gravar_json(m.json(0), ATIVOS / f"models/block/{nome}_lower.json")
    gravar_json(m.json(1), ATIVOS / f"models/block/{nome}_upper.json")
    variantes(nome, {f"half={h}": f"{nome}_{h}" for h in ("lower", "upper")})
    gravar_folhas(m)


# ------------------------------------------------------------------ peças de madeira
def tora(larg, alt, dx=0, dy=0, soma=0):
    """Lado de um pau em pé: a fibra corre para baixo, a quina esquerda pega sol e a direita fica na sombra."""
    t = Tela(larg, alt).material("fibra", "madeira", dx, dy, soma=soma)
    return t.coluna(0, 1).coluna(larg - 1, -1)


def vara_lado(comp, alt, dx=0, dy=0, soma=0):
    """Lado de uma vara deitada: sol em cima, sombra embaixo."""
    t = Tela(comp, alt).material("fibra", "madeira", dx, dy, deitado=True, soma=soma)
    return t.linha(0, 1).linha(alt - 1, -1)


def topo_cortado(larg, alt):
    """Ponta serrada: casca em volta, miolo claro e um anel."""
    t = Tela(larg, alt).liso("madeira", 6)
    for y in range(alt):
        for x in range(larg):
            d = min(x, y, larg - 1 - x, alt - 1 - y)
            if d == 0:
                t.p(x, y, "madeira", 4 if x + y < larg - 1 else 3)
    t.p(larg // 2, alt // 2, "madeira", 4)
    return t


def garras(cima, frente, x):
    """Marca de um pé: três riscos que começam em cima da vara e dobram a quina da frente (x contado do lado oeste)."""
    for k in range(3):
        a, b = x + 2 * k, frente.larg - 1 - x - 2 * k
        cima.tom(a, 0, -2)
        frente.tom(b, 0, -2)
        if k == 1:
            cima.tom(a, 1, -1)
            frente.tom(b, 1, -1)


def no(t, x, y):
    """Nó da madeira: miolo escuro e um anel."""
    return t.mapa(x, y, ".aa.\nabca\nabba\n.dd.", {"a": ("madeira", 3), "b": ("madeira", 2), "c": ("madeira", 1), "d": ("madeira", 5)})


def racha(t, x, y, alt):
    """Rachadura do sol: risco escuro com a beirada clara."""
    for k in range(alt):
        t.tom(x, y + k, -2 if 0 < k < alt - 1 else -1).tom(x + 1, y + k, 1)
    return t


# ------------------------------------------------------------------ corda, palha e milho
def corda(larg, alt, dx=0, deitada=True):
    """Voltas de corda de palha: fio no sol, fio na sombra, e a torção em diagonal."""
    t = Tela(larg, alt)
    for y in range(alt):
        for x in range(larg):
            a, b = (x, y) if deitada else (y, x)
            t.p(x, y, "corda", (4, 4, 3)[(a + dx + b) % 3] if b % 2 == 0 else (2, 1, 2)[(a + dx + b) % 3])
    return t


PALHA = {"o": ("palha", 1), "q": ("palha", 2), "p": ("palha", 3), "P": ("palha", 4), "l": ("palha", 5)}
TUFO = """
..l.......l.
..P..l..l.P.
l.P..P..P.p.
P.p.lP.lp.p.
p.pPPp.PpPp.
pPpPPpPpPqpP
qppPpqPppqpp
oqpqqpqpqqpq
"""
# palha espalhada no chão, vista de cima
CAMA_DE_PALHA = """
.....l....p.....
..p..P...P...l..
...P..p.l..PP...
l...Pp.PqpP..p..
.PP..qPpqP.pP...
...ppPqpPpqp..l.
.l..qpPooPqpPP..
..PPpqooooqPp...
...pPqoooopqPPl.
.lPPpqpooqPp....
P..pqPpqpPqpP...
..p.PpqPpqp..Pl.
.P.P..pPqP.p....
l..p.P..pP..P...
....P...P.p..l..
...l...l........
"""


def tufo():
    return Tela(12, 8).mapa(0, 0, TUFO, PALHA)


def palha_no_pe(m, lados, meio=(8, 8), dist=4):
    """Palha espalhada no chão e um tufo deitado para fora em cada direção de `lados` (graus: 0 = frente, 90 = leste)."""
    x, z = meio
    m.palha((x, .3, z), 16, 16, Tela(16, 16).mapa(0, 0, CAMA_DE_PALHA, PALHA), deitada=True)
    for k, lado in enumerate(lados):
        r = giro(0, -lado)
        d = aplicar(r, (0, 0, -dist))
        t = tufo() if k % 2 else tufo().espelho()
        m.palha((x + d[0], 3.7, z + d[2]), 12, 8, t, vezes(r, giro(-24)))

# ------------------------------------------------------------------ balaio ao pé do poleiro (vazio e cheio)
CORES.update({
    "vime": ("3E2710", "66431A", "8F6426", "B88736", "DDB155", "F3D588"),
    "folha": ("1F3A1A", "33602A", "4F8A38", "7DB552"),
    "chita": ("6E1713", "9C2620", "C73A2C", "E2604A"),
})
BALAIO_X, BALAIO_Z = 12.5, 3.5  # o meio dele: na frente, do lado oposto ao milho, embaixo da vara do meio
CHITA = """
rrrcrsrc
rcrrrcrr
srrcrrrc
rcrsrcrr
"""
PENA_DO_BALAIO = """
..Yz.
.YYz.
.YzX.
YYzX.
YYzXX
YXzX.
.YzXX
.XzX.
..zX.
..z..
..z..
"""
FOLHAS_DO_BALAIO = """
.gG...
gGGg..
.gGgG.
..kGGg
..kgg.
..k...
..k...
"""


def trancado(larg, alt, dx=0, soma=0):
    """Vime trançado: tiras deitadas que passam por cima e por baixo das em pé, e a quina da direita na sombra."""
    t = Tela(larg, alt)
    for y in range(alt):
        for x in range(larg):
            por_cima = ((x + dx) // 2 + y) % 2
            t.p(x, y, "vime", (3 + (x + dx) % 2 if por_cima else 2 - (x + dx) % 2) + soma)
    return t.coluna(larg - 1, -1)


def chita(larg, alt, dx=0, dy=0, soma=0):
    """Pano vermelho de florzinha creme."""
    d = CHITA.split()
    letra = {"r": ("chita", 2), "s": ("chita", 1), "c": ("creme", 3)}
    t = Tela(larg, alt)
    for y in range(alt):
        for x in range(larg):
            t.p(x, y, *letra[d[(y + dy) % len(d)][(x + dx) % len(d[0])]])
    return t.escuro(-soma) if soma else t


def redondo(m, raio, y0, y1, faces, tampa=None):
    """Peça quase redonda em volta do meio do balaio: duas caixas em cruz, com as quinas cortadas. faces(larg, alt, k) desenha um lado."""
    for k, (a, b) in enumerate(((raio, raio - 1), (raio - 1, raio))):
        m.caixa((BALAIO_X - a, y0, BALAIO_Z - b), (BALAIO_X + a, y1, BALAIO_Z + b),
                {l: faces(int(2 * (a if n < 2 else b)), math.ceil(y1 - y0), 3 * k + n) for n, l in enumerate(("north", "south", "west", "east"))})
    if tampa:  # uma placa só: duas faces na mesma altura piscariam
        for x in (0, 2 * raio - 1):
            for y in (0, 2 * raio - 1):
                tampa.pontos.pop((x, y))
        m.placa((BALAIO_X, y1, BALAIO_Z), tampa.larg, tampa.alt, tampa, deitada=True)


def balaio(m, cheio):
    """O balaio onde os moradores deixam os presentes: vazio se vê o fundo; cheio, uma trouxa de chita com pena e folha para fora."""
    redondo(m, 2.5, 0, 2, lambda l, a, k: trancado(l, a, k, -1))
    redondo(m, 3.5, 2, 5, trancado)
    redondo(m, 3.5, 5, 6, lambda l, a, k: corda(l, 1, k))
    aro = Tela(7, 7)
    for y in range(7):
        for x in range(7):
            if (x in (0, 6)) != (y in (0, 6)) or (x in (1, 5) and y in (1, 5)):
                aro.p(x, y, "corda", 4 if (x + y) % 3 else 3)
    m.placa((BALAIO_X, 6, BALAIO_Z), 7, 7, aro, deitada=True)
    if not cheio:
        dentro_ = trancado(5, 5, 1, -2)
        for dx, dz, g in ((0, -2.5, 0), (0, 2.5, 0), (-2.5, 0, 90), (2.5, 0, 90)):
            m.placa((BALAIO_X + dx, 3.5, BALAIO_Z + dz), 5, 5, dentro_, giro(0, g))
        fundo = Tela(5, 5).liso("vime", 0).mapa(0, 0, "..q..\n.p..q\n...p.\nq.p..\n..q.p", PALHA)
        m.placa((BALAIO_X, 1.2, BALAIO_Z), 5, 5, fundo, deitada=True)
        return
    redondo(m, 3, 6, 8, lambda l, a, k: chita(l, a, k, 1), chita(6, 6, 2, 1))
    redondo(m, 2, 8, 9.5, lambda l, a, k: chita(l, a, k + 3, 5), chita(4, 4, 0, 0, 1))
    pena = Tela(5, 11).mapa(0, 0, PENA_DO_BALAIO, {"Y": ("creme", 3), "X": ("creme", 2), "z": ("creme", 0)})
    folhas = Tela(6, 7).mapa(0, 0, FOLHAS_DO_BALAIO, {"G": ("folha", 3), "g": ("folha", 2), "k": ("folha", 1)})
    m.palha((BALAIO_X - 1.6, 11.6, BALAIO_Z - 2.2), 5, 11, pena, giro(-14, 20, 14))
    m.palha((BALAIO_X + 2.2, 9.8, BALAIO_Z - 2), 6, 7, folhas, giro(-20, -24, -14))


# ------------------------------------------------------------------ poleiro
def gravar_poleiro(m):
    """Como gravar_alto, mas a metade de baixo tem dois modelos: com o balaio vazio e com ele cheio. O balaio tem texturas só dele."""
    gravar_alto("poleiro", m)
    folhas = Folha("balaio", 64, ("vime", 2)), Folha("balaio_recorte", 32)
    for nome, cheio in (("poleiro_lower", False), ("poleiro_lower_cheio", True)):
        b = Modelo(*folhas, m.particula)
        balaio(b, cheio)
        junto = m.json(0)
        somar_modelo(junto, b.json(0), "balaio")
        gravar_json(junto, ATIVOS / f"models/block/{nome}.json")
        if not cheio:
            item_inteiro("poleiro", m, ((16, 205, 0), (0, 0.2, 0), 0.86), junto={"balaio": b})
    gravar_folhas(b)
    variantes("poleiro", {"half=lower,cheio=false": "poleiro_lower", "half=lower,cheio=true": "poleiro_lower_cheio", "half=upper": "poleiro_upper"})


def poleiro():
    m = Modelo(Folha("poleiro", 64, ("madeira", 4)), Folha("poleiro_recorte", 32), "galetocraft:block/poleiro_vara")
    # mourão: um pau só, partido na divisa dos dois blocos
    for y0, y1 in ((0, 16), (16, 25)):
        f = {l: tora(4, y1 - y0, dx, 32 - y1) for l, dx in (("north", 0), ("west", 4), ("south", 8), ("east", 12))}
        if y0:
            no(f["south"], 0, 1)
            racha(f["west"], 1, 0, 5)
        else:
            racha(f["south"], 1, 3, 5)
            racha(f["east"], 2, 0, 6)
            no(f["north"], 0, 5)
        m.caixa((6, y0, 6), (10, y1, 10), f)
    # forquilha: o mourão se abre em dois e abraça a vara de cima
    for lado in (-1, 1):
        f = {l: tora(3, 8, dx + 2 * lado) for l, dx in (("north", 1), ("west", 6), ("south", 9), ("east", 13))}
        f["up"] = topo_cortado(3, 3)
        m.caixa((6.5, 23, 6.5), (9.5, 31, 9.5), f, gira=(30 * lado, 0, 0), eixo=(8, 23, 8))

    def vara(x0, x1, topo, z, g, dx, pes, ponta=None):
        """Vara de g pixels de grossura, com marca de garra onde o galeto pisa."""
        c = math.ceil(x1 - x0)
        f = {"north": vara_lado(c, g, dx), "south": vara_lado(c, g, dx + 5), "up": vara_lado(c, g, dx + 9, soma=1),
             "down": vara_lado(c, g, dx + 2, soma=-1), "west": topo_cortado(g, g), "east": topo_cortado(g, g)}
        for x in pes:
            garras(f["up"], f["north"], x)
        if ponta:  # tinta gasta nas duas pontas e um anel claro
            for l in ("north", "south", "up", "down"):
                for y in range(g):
                    sol = {"up": 1, "down": -1}.get(l, 1 - y if y < g - 1 else -1)
                    for x, (pal, t) in enumerate(((ponta, 2), (ponta, 2), (ponta, 1 + y % 2), ("creme", 2))):
                        f[l].p(x, y, pal, t + sol).p(c - 1 - x, y, pal, t + sol)
            for l in ("west", "east"):
                f[l].liso(ponta, 2).linha(0, 1).linha(g - 1, -1).mapa(1, 1, "ab\nba", {"a": ("madeira", 5), "b": ("madeira", 4)})
        m.caixa((x0, topo - g, z - g / 2), (x1, topo, z + g / 2), f)

    vara(-9.5, 11.5, 6, 11.5, 3, 0, (1, 8))
    vara(4.5, 25.5, 14, 4.5, 3, 6, (8, 15))
    vara(-2, 18, 32, 8, 4, 11, (4, 11), "vermelho")
    # amarração: a corda dá voltas na vara e no mourão
    for topo, z in ((6, 11.5), (14, 4.5)):
        c = {l: corda(4, 4, k, False) for k, l in enumerate(("north", "south", "up", "down"))}
        m.caixa((6, topo - 3.35, z - 1.85), (10, topo + .35, z + 1.85), c)
        a = {l: corda(5, 4, k) for k, l in enumerate(("north", "south", "west", "east"))}
        a["up"] = a["down"] = Tela(5, 5).liso("corda", 2)
        m.caixa((5.65, topo - 3, 5.65), (10.35, topo, 10.35), a)
    a = {l: corda(5, 5, k) for k, l in enumerate(("north", "south", "west", "east"))}
    a["up"] = a["down"] = Tela(5, 5).liso("corda", 2)
    m.caixa((5.6, 20.5, 5.6), (10.4, 24.7, 10.4), a)
    palha_no_pe(m, (32, 112, 188, 258))
    # alguidar de barro com milho
    f = {l: Tela(5, 2).liso("barro", 2).linha(0, 1).linha(1, -1) for l in ("north", "south", "west", "east")}
    f["up"] = Tela(5, 5).liso("barro", 3).mapa(0, 0, """
.....
.mnm.
.nmM.
.mMn.
.....""", {"m": ("milho", 2), "n": ("milho", 1), "M": ("milho", 3)})
    m.caixa((.5, .4, 1), (5.5, 2.4, 6), f)
    gravar_poleiro(m)
    gravar(Tela(16, 16).material("fibra", "madeira", deitado=True).imagem(), ATIVOS / "textures/block/poleiro_vara.png")


# ------------------------------------------------------------------ cadeiras de macarrão
def soma(a, b, k=1.0):
    return tuple(x + y * k for x, y in zip(a, b))


def norma(v):
    n = math.sqrt(sum(x * x for x in v))
    return tuple(x / n for x in v)


def cruz(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def tubo(m, pontos, cor, frente=(0, 0, -1), g=1.0, fechado=False):
    """Ferro redondo dobrado: um pedaço reto entre cada dois pontos. `frente` é para onde olha a face da frente do tubo.

    Em cada dobra os dois pedaços passam do ponto só até as quinas de fora se encontrarem. Dobra mais fechada que um canto
    de parede deixaria uma ponta comprida: ali os dois param antes e uma tampinha fecha o bico reto.
    """
    pal, base = cor
    if fechado:
        pontos = list(pontos) + [pontos[0]]
    n = len(pontos) - 1
    rumos = [norma(soma(b, a, -1)) for a, b in zip(pontos, pontos[1:])]
    # tangente da metade da dobra em cada ponto: 0 na ponta solta, 1 no canto de parede
    dobras = [math.tan(math.acos(max(-1, min(1, sum(p * q for p, q in zip(rumos[i - 1], rumos[i % n]))))) / 2) if fechado or 0 < i < n else 0 for i in range(n + 1)]

    def eixos(y):
        x = norma(cruz(y, frente))
        return x, y, cruz(x, y)

    def luz(eixo):
        return 1 if eixo[1] > .5 else -1 if eixo[1] < -.5 else 0

    for i, y in enumerate(rumos):
        x, y, z = eixos(y)
        a, b = (soma(p, y, lado * g / 2 * (min(t, 1 / t) if t else 0)) for p, t, lado in ((pontos[i], dobras[i], -1), (pontos[i + 1], dobras[i + 1], 1)))
        comp = math.dist(a, b)
        alt = math.ceil(comp)
        faces = {}
        for lado, eixo in (("east", x), ("west", soma((0, 0, 0), x, -1)), ("south", z), ("north", soma((0, 0, 0), z, -1))):
            faces[lado] = t = Tela(math.ceil(g), alt).liso(pal, base + luz(eixo))
            # brilho da tinta nos pedaços compridos, longe dos bicos
            if alt > 5 and max(dobras[i:i + 2]) <= 1 and (luz(eixo) > 0 or abs(y[1]) > .7 and lado in ("north", "south")):
                k = alt // 2 if luz(eixo) else alt // 4 if y[1] > 0 else alt - 1 - alt // 4
                t.linha(k, 1).linha(k - 1, 1)
        # a ponta escondida dentro do vizinho não se desenha
        for lado, eixo, t in (("up", y, dobras[i + 1]), ("down", soma((0, 0, 0), y, -1), dobras[i])):
            if not 0 < t <= 1:
                faces[lado] = Tela(math.ceil(g), math.ceil(g)).liso(pal, base + luz(eixo))
        grossura = g + (.02 if i % 2 else 0)  # vizinhos com um fio de diferença: as faces não brigam na dobra
        m.solta(tuple((p + q) / 2 for p, q in zip(a, b)), (grossura, comp, grossura), faces, tuple(zip(x, y, z)))
        if dobras[i] > 1:
            x, y, z = eixos(norma(soma(rumos[i - 1], rumos[i], -1)))
            s, c = math.sin(math.atan(dobras[i])), math.cos(math.atan(dobras[i]))
            t = Tela(math.ceil(g), math.ceil(g)).liso(pal, base + luz(y))
            m.solta(soma(pontos[i], y, (g * c - .2) / 2), (g * (s * s - c * c) / s, g * c + .2, g - .02), {"up": t, "north": t, "south": t}, tuple(zip(x, y, z)))


INCLINA = 12  # graus que o encosto deita para trás


def no_encosto(u, v, w=0.0):
    """Ponto do encosto: u para o lado (0 = meio), v para cima a partir do assento, w para trás."""
    s, c = math.sin(math.radians(INCLINA)), math.cos(math.radians(INCLINA))
    return (8 + u, 6.9 + v * c - w * s, 12.7 + v * s + w * c)


def dentro(pontos, x, y):
    """O ponto está dentro do contorno?"""
    r = False
    for (x1, y1), (x2, y2) in zip(pontos, pontos[1:] + pontos[:1]):
        if (y1 > y) != (y2 > y) and x < (x2 - x1) * (y - y1) / (y2 - y1) + x1:
            r = not r
    return r


def ate_a_linha(a, b, x, y):
    """Distância do ponto ao risco que vai de a até b."""
    dx, dy = b[0] - a[0], b[1] - a[1]
    k = max(0, min(1, ((x - a[0]) * dx + (y - a[1]) * dy) / (dx * dx + dy * dy)))
    return math.hypot(x - a[0] - k * dx, y - a[1] - k * dy)


ASSENTO = [(-6, 12.7), (-6, 4.6), (-4.6, 2.8), (4.6, 2.8), (6, 4.6), (6, 12.7)]


def espelhado(lado):
    """Contorno simétrico a partir da metade esquerda, de baixo para cima (um ponto no meio não se repete)."""
    return lado + [(-u, v) for u, v in reversed(lado) if u]


def cadeira(slug, contorno, trama, ferro, enfeite=None):
    """trama(x, y, altura): cor do fio no ponto (x, y) do desenho, contado do alto, ou None no vão."""
    m = Modelo(Folha(f"cadeira_{slug}", 32, ferro), Folha(f"cadeira_{slug}_recorte", 32), f"galetocraft:block/cadeira_{slug}")
    # assento e encosto: o ferro em volta
    tubo(m, [(8 + u, 6.7, z) for u, z in ASSENTO], ferro, (0, 1, 0), fechado=True)
    tubo(m, [no_encosto(u, v) for u, v in contorno], ferro, (0, 0, -1))
    # braço, pé da frente, trenó e pé de trás: um ferro só de cada lado
    largura = max(u for u, v in contorno if v < 6)
    for l in (-1, 1):
        x = 8 + 6.9 * l
        tubo(m, [no_encosto(largura * l, 4.9), (x, 11.6, 11.6), (x, 11.6, 5), (x, 10.6, 3.4), (x, 9, 2.8), (x, 1.6, 3), (x, .5, 4.2),
                 (x, .5, 13.2), (x, 1.6, 14.2), (8 + 5.9 * l, 6.4, 12.6)], ferro, (l, 0, 0))
    # fios: uma camada na frente do ferro e outra atrás, como o fio que dá a volta
    for w, escuro in ((-.3, 0), (.3, -1)):
        m.placa(no_encosto(0, 7, w), 12, 14, fios(contorno, trama, 14, escuro), giro(INCLINA))
        m.placa((8, 6.7 - w, 7.5), 12, 11, fios([(u, 13 - z) for u, z in ASSENTO], trama, 11, escuro), deitada=True)
    if enfeite:
        enfeite(m)
    nome = f"cadeira_{slug}"
    gravar_json({"parent": "minecraft:block/block", "display": NA_MAO, **m.json()}, ATIVOS / f"models/block/{nome}.json")
    variantes(nome, {"": nome})
    gravar_folhas(m)
    gravar_json({"model": {"type": "minecraft:model", "model": f"galetocraft:block/{nome}"}}, ATIVOS / f"items/{nome}.json")


# na mão, a frente da cadeira fica virada para quem segura; no inventário, de três quartos
NA_MAO = {"gui": {"rotation": [22, 205, 0], "translation": [0, -0.9, 0], "scale": [.70, .70, .70]}, "firstperson_righthand": {"rotation": [0, 200, 0], "translation": [1, 1.5, 0], "scale": [.3, .3, .3]}, "firstperson_lefthand": {"rotation": [0, 160, 0], "translation": [1, 1.5, 0], "scale": [.3, .3, .3]},
          "thirdperson_righthand": {"rotation": [75, 225, 0], "translation": [0, 2.5, 0], "scale": [.375, .375, .375]}}


def fios(contorno, trama, alt, escuro):
    """O trançado, só onde o ponto inteiro fica por dentro do ferro (nenhum canto dele aparece do outro lado do tubo)."""
    def cabe(x, y):
        beirada = min(ate_a_linha(a, b, x, y) for a, b in zip(contorno, contorno[1:] + contorno[:1]))
        return beirada < .45 or dentro(contorno, x, y)
    t = Tela(12, alt)
    for y in range(alt):
        for x in range(12):
            u, v = x - 5.5, alt - .5 - y
            c = trama(x, y, alt)
            if c and dentro(contorno, u, v) and all(cabe(u + i, v + j) for i in (-.5, .5) for j in (-.5, .5)):
                t.p(x, y, c[0], c[1] + escuro)
    return t


# cores do fio: as mesmas famílias das plumas dos Mestres
CORES.update({
    "braseiro": ("5E1109", "9A2114", "D6402A", "F2692F", "FFA03C", "FFD257"),
    "mare": ("17356B", "28599E", "3F86D8", "7FBBFA", "C9E4FF"),
    "verdejar": ("173F16", "2C6A27", "4C9C3B", "83CB5B", "C6EC93"),
    "cascalho": ("4A2D16", "7D5328", "AC7840", "D6A565", "F0D3A0"),
    "ventania": ("4F8F9B", "6FB2BD", "9FD3DA", "DDF4F5", "FFFFFF"),
    "faisca": ("7A530C", "C08E1C", "F2C62E", "FFE36A", "FFF6B4"),
    "granizo": ("1E3F63", "4F86B4", "8CC4EC", "CBEBFF", "FFFFFF"),
    "penumbra": ("150C26", "2C1B49", "4A3078", "8E6CC9", "FFE9A8"),
    "terreiro": ("17130F", "2E2822", "4A4139", "CFC4B2", "F4ECDC"),
    "ferro_vinho": ("2A0B08", "4A140E", "74231A", "A23A2A"),
    "ferro_prata": ("59646A", "87949A", "B7C3C8", "E4ECEE"),
    "ferro_escuro": ("15110F", "2A2421", "443B36", "655A52"),
    "ferro_branco": ("8C8B86", "BDBBB4", "E3E0D8", "FBF9F3"),
    "ferro_verde": ("0D2A12", "1A4A20", "2F6B33", "4F9250"),
    "ferro_gelo": ("2C4C66", "4E7FA3", "86B8DA", "CFEAFA"),
    "ferro_noite": ("120B1E", "241738", "3E2A5E", "6A4F96"),
    "ferro_barro": ("2E1A0F", "4F301B", "74492A", "9C6A41"),
})


def meio(x):
    """Distância até o meio do desenho, em pontos inteiros (0, 1, 2...)."""
    return int(abs(x - 5.5))


def trama_braseiro(x, y, alt):
    """Fios de pé, com a cor da labareda: miolo amarelo embaixo, vermelho na ponta."""
    if meio(x) % 2:
        return None
    calor = (alt - y) / 14 + meio(x) / 9
    return "braseiro", 5 if calor < .34 else 4 if calor < .56 else 3 if calor < .8 else 2


def trama_mare(x, y, alt):
    """Ondas deitadas, com a espuma branca só no alto de cada uma."""
    sobe = (0, 0, 1, 1, 1, 0)[x % 6]
    onda = y + sobe
    if onda % 3 == 2:
        return None
    return "mare", 4 if onda % 3 == 0 and sobe else 2 - onda // 3 % 2


def trama_verdejar(x, y, alt):
    """Espinha de folha: os fios sobem do meio para as beiradas."""
    f = (y + meio(x)) % 4
    return None if f == 3 else ("verdejar", (4, 3, 2)[f])


def trama_cascalho(x, y, alt):
    """Cesto fechado: quadrados de dois fios, um deitado e outro em pé."""
    if x % 4 == 1 and y % 4 == 1 or x % 4 == 3 and y % 4 == 3:
        return None
    deitado = (x // 2 + y // 2) % 2
    return "cascalho", (3 if y % 2 == 0 else 2) if deitado else (2 if x % 2 == 0 else 1)


def trama_ventania(x, y, alt):
    """Redemoinho."""
    dx, dy = x - 5.5, y - (alt - 7.5 if alt == 14 else 5)
    f = (math.hypot(dx, dy) + math.atan2(dy, dx) / math.tau * 3) % 3
    return None if f < 1 else ("ventania", 4 if f < 2 else 1)


def trama_faisca(x, y, alt):
    """Zigue-zague de raio, de um lado ao outro."""
    f = (y + abs((x + 3) % 6 - 3)) % 4
    return None if f == 3 else ("faisca", (4, 2, 1)[f])


def trama_terreiro(x, y, alt):
    """Pena carijó: barras claras e escuras em V."""
    f = (y + meio(x) // 2) % 4
    return None if f % 2 else ("terreiro", 4 if f == 0 else 1)


CRISTAL = """
.....##.....
.....##.....
...#.##.#...
....####....
.#...##...#.
.##..##..##.
...######...
....####....
...######...
.##..##..##.
.#...##...#.
....####....
...#.##.#...
.....##.....
""".strip().split("\n")


def trama_granizo(x, y, alt):
    """Um cristal de neve branco, de seis pontas, sobre fios de pé azuis."""
    if CRISTAL[y + (14 - alt) // 2][x] == "#":
        return "granizo", 4
    return ("granizo", 1 if y % 4 else 2) if meio(x) % 2 == 0 else None


ESTRELAS = {(1, 2), (9, 4), (3, 6), (7, 8), (10, 10), (1, 10), (5, 11), (5, 4)}


def trama_penumbra(x, y, alt):
    """Céu da noite: fios deitados, mais claros perto do chão, e uma estrela aqui e outra ali."""
    if (x, y) in ESTRELAS:
        return "penumbra", 4
    return None if y % 3 == 2 else ("penumbra", 1 + (y > alt * .45) + (y > alt * .8 and y % 3 == 0))


def nevada(m):
    """Neve no alto do encosto e pingentes de gelo na beira do assento."""
    for u, v, larg, alt, g in ((0, 12.6, 2.6, 1.3, 1.9), (-2.2, 11.5, 2.4, 1.2, 1.7), (2.2, 11.5, 2.4, 1.2, 1.7), (-4.3, 10.2, 2.1, 1.0, 1.5), (4.3, 10.2, 2.1, 1.0, 1.5)):
        t = Tela(3, 2).liso("granizo", 4).linha(1, -1)
        f = {l: t for l in ("north", "south", "west", "east")}
        f["up"] = f["down"] = Tela(3, 2).liso("granizo", 4)
        m.solta(no_encosto(u, v + .3), (larg, alt, g), f, giro(INCLINA))
    for u, alt in ((-3.6, 2.2), (-1.9, 3.1), (-.2, 1.8), (1.5, 2.7), (3.3, 2.0)):
        for larg, de, ate in ((.9, 0, alt * .6), (.5, alt * .6, alt)):
            t = Tela(1, 3).liso("granizo", 3).tom(0, 2, 1)
            m.solta((8 + u, 6.3 - (de + ate) / 2, 2.8), (larg, ate - de, larg), {l: t for l in ("north", "south", "west", "east", "down")})


def estrela(m):
    """A estrela entre as duas pontas da lua, num fio de ferro."""
    tubo(m, [no_encosto(0, 7, 0), no_encosto(0, 9.6, 0)], ("ferro_noite", 2), g=.5)
    t = Tela(3, 3).liso("ouro", 3).tom(0, 0, 1)
    f = {l: t for l in ("north", "south", "up", "down", "west", "east")}
    for g in (0, 45):
        m.solta(no_encosto(0, 11.1, 0), (2.3, 2.3, .9 + g / 450), f, vezes(giro(INCLINA), giro(z=g)), light_emission=7)


def nervura(m):
    """O talo da folha, no meio do encosto."""
    tubo(m, [no_encosto(0, 0, -.5), no_encosto(0, 13, -.5)], ("ferro_verde", 1), g=.9)


def crista(m):
    """Crista de galo no alto do encosto."""
    for u, pe, larg, alt, g in ((-3.7, 9.9, 1.3, 1.5, 1.1), (-2.2, 10.5, 1.8, 2.6, 1.3), (0, 10.9, 2.4, 3.6, 1.5), (2.2, 10.5, 1.8, 2.6, 1.3), (3.7, 9.9, 1.3, 1.5, 1.1)):
        t = Tela(3, 4).liso("vermelho", 2).linha(0, 1).linha(3, -1)
        f = {l: t for l in ("north", "south", "west", "east")}
        f["up"] = Tela(3, 2).liso("vermelho", 3)
        m.solta(no_encosto(u, pe + alt / 2), (larg, alt, g), f, giro(INCLINA))


def cadeiras():
    cadeira("braseiro", [(-4.6, 0), (-6.2, 3.4), (-6.3, 6.4), (-5.2, 9.8), (-3.5, 8.2), (-2.6, 10.2), (0, 13.4), (2.6, 10.2), (3.5, 8.2), (5.2, 9.8), (6.3, 6.4), (6.2, 3.4), (4.6, 0)],
            trama_braseiro, ("ferro_vinho", 1))
    ondas = [(u - 2.1 * math.cos(math.radians(g)), v + 2.1 * math.sin(math.radians(g))) for u, v, volta in ((-4.1, 8.6, (0, 50, 100, 145)), (0, 10.6, (12, 62))) for g in volta]
    cadeira("mare", espelhado([(-5, 0), (-6.2, 3)] + ondas), trama_mare, ("ferro_branco", 2))
    cadeira("verdejar", espelhado([(-3.6, 0), (-5.6, 2.6), (-6.3, 5.4), (-5.6, 8.2), (-3.4, 10.8), (0, 13.6)]), trama_verdejar, ("ferro_verde", 1), nervura)
    cadeira("cascalho", espelhado([(-6, 0), (-6, 9.4), (-3.6, 11.8)]), trama_cascalho, ("ferro_barro", 1))
    roda = [(-5.8 * math.sin(math.radians(g)), 7.2 - 5.8 * math.cos(math.radians(g))) for g in range(24, 337, 24)]
    cadeira("ventania", [(-2.4, 0)] + roda + [(2.4, 0)], trama_ventania, ("ferro_prata", 2))
    cadeira("faisca", espelhado([(-6, 0), (-6, 12.2), (-4, 8.8), (-2, 12.8), (0, 9.2)]), trama_faisca, ("ferro_escuro", 1))
    cadeira("granizo", espelhado([(-4.2, 0), (-6.3, 3.4), (-6.3, 9.2), (0, 12.9)]), trama_granizo, ("ferro_gelo", 2), nevada)
    cadeira("penumbra", espelhado([(-4.4, 0), (-6.2, 3.2), (-6.6, 6.8), (-6.1, 10.2), (-4.5, 13.2), (-4.5, 10.8), (-3.2, 8.4), (0, 7)]), trama_penumbra, ("ferro_noite", 2), estrela)
    cadeira("terreiro", espelhado([(-6, 0), (-6, 6.4), (-5.2, 8.8), (-3.4, 10.4), (-1, 11)]), trama_terreiro, ("ferro_escuro", 0), crista)


# ------------------------------------------------------------------ escada do galinheiro
CORES.update({
    "cal": ("8E8067", "B9AC90", "D9CFB6", "EFE7D3", "FBF6E8"),
    "barra": ("1F4A52", "2F6B73", "478D92", "74B3B0"),
    "telha": ("5B2416", "8A3B22", "B85732", "D9794A", "EFA172"),
    "ouro": ("8A5A0C", "C98A17", "F2BC32", "FFE070", "FFF8C8"),
    "breu": ("120C09", "1E1510", "2E2118"),
})
# telha de barro vista de cima: fileiras de capa e bica, com a emenda de cada fileira num lugar; a cumeeira fica no alto
TELHADO = """
dcadcadcad
dcadcadcad
dcacbadcac
dcadcadcad
cbadcacbad
dcadcadcad
dcacbadcac
dcadcadcad
cbadcacbad
"""
NINHO = """
.l..p...
pPqPpqPl
qPpqPqpP
oqpoqpoq
"""


def altura_da_travessa(n):
    """Altura do meio da travessa n (1 a 10), em pixels."""
    return 2 * n - .5


def escada():
    m = Modelo(Folha("escada_galinheiro", 64, ("madeira", 4)), Folha("escada_galinheiro_recorte", 32), "galetocraft:block/poleiro_vara")
    # mourão atrás
    for y0, y1 in ((0, 16), (16, 20)):
        f = {l: tora(4, y1 - y0, dx, 32 - y1) for l, dx in (("north", 3), ("west", 7), ("south", 11), ("east", 1))}
        if not y0:
            no(f["south"], 0, 6)
            racha(f["west"], 1, 1, 6)
        m.caixa((6, y0, 10), (10, y1, 14), f)
    # tábua inclinada: do chão, na frente, até a porta
    pe, alto = (8, 0, 1.6), (8, 20.6, 8.6)
    comp = math.dist(pe, alto)
    inclina = -math.degrees(math.atan2(alto[2] - pe[2], alto[1] - pe[1]))
    r = giro(-inclina)
    for a, b in ((0, 16.6), (16.6, comp)):
        c = tuple(p + (q - p) * ((a + b) / 2) / comp for p, q in zip(pe, alto))
        n = math.ceil(b - a)
        frente = Tela(8, n).material("fibra", "madeira", 6, int(a), soma=-2).coluna(0, 1)
        f = {"north": frente, "south": Tela(8, n).material("fibra", "madeira", 9, int(a), soma=-1), "west": tora(1, n), "east": tora(1, n, soma=-1)}
        if a:
            f["up"] = Tela(8, 1).liso("madeira", 5)
        m.solta(c, (8, b - a, 1), f, r)
    # dez travessas
    for k in range(1, 11):
        y = altura_da_travessa(k)
        z = pe[2] + (alto[2] - pe[2]) * y / alto[1]
        lado = Tela(12, 1).liso("madeira", 6).p(3 + k * 5 % 7, 0, "madeira", 5).p(11, 0, "madeira", 5)
        f = {"north": lado, "south": Tela(12, 1).liso("madeira", 3), "up": Tela(12, 2).liso("madeira", 7).linha(1, -1), "down": Tela(12, 2).liso("madeira", 2),
             "west": Tela(2, 1).liso("madeira", 5), "east": Tela(2, 1).liso("madeira", 5)}
        m.solta((8, y, z - .7), (12, 1, 1.4), f, r)
    # assoalho e mão-francesa
    f = {l: vara_lado(11 if l in ("north", "south") else 9, 1, 2, soma=1) for l in ("north", "south", "west", "east")}
    f["up"] = Tela(11, 9).material("fibra", "madeira", 3, soma=1)
    f["down"] = Tela(11, 9).material("fibra", "madeira", 3, soma=-1)
    m.caixa((2.5, 20, 6.9), (13.5, 21, 15.7), f)
    for l in (-1, 1):
        f = {q: tora(2, 7, 4) for q in ("north", "south", "west", "east")}
        m.solta((8 + 3.4 * l, 17.6, 12), (1.6, 7, 1.6), f, giro(0, 0, -42 * l))
    casinha(m)
    m.palha((8, .3, 9), 16, 14, Tela(16, 16).mapa(0, 0, CAMA_DE_PALHA, PALHA).recorte(0, 1, 16, 14), deitada=True)
    gravar_alto("escada_galinheiro", m)
    item_inteiro("escada_galinheiro", m, ((16, 208, 0), (0, -0.6, 0), 0.88))


def parede(larg, alt, sombra=0):
    """Parede caiada: a cal descasca em cima e a barra de tinta protege o pé."""
    t = Tela(larg, alt).liso("cal", 3 + sombra)
    t.linha(0, -1)
    for x in range(larg):
        t.p(x, alt - 1, "barra", 1 + sombra).p(x, alt - 2, "barra", 2 + sombra)
    return t


def casinha(m):
    """Casinha caiada com telha de barro, porta aberta e o ninho com o ovo dourado."""
    x0, x1, z0, z1, y0, y1 = 3, 13, 8.6, 15.2, 21, 27
    lado = parede(7, 6).p(5, 2, "cal", 1).p(4, 2, "cal", 2)
    m.caixa((x0, y0, z0), (x1, y1, z1), {"west": lado, "east": lado.espelho(), "south": parede(10, 6).p(2, 2, "cal", 1).p(3, 2, "cal", 2).p(7, 1, "cal", 2)})
    # frente com o vão da porta, e o escuro lá dentro
    frente = parede(10, 6).mapa(2, 1, "wwwwww\nw____w\nw____w\nw____w\nw____w", {"w": ("cal", 2)})
    m.solta((8, 24, z0), (10, 6, 0), {"north": frente}, recorte=True)
    m.caixa((6, y0, 12.6), (10, 25, 13), {"north": Tela(4, 4).liso("breu", 0).linha(3, 1)})
    m.caixa((5, y0, z0), (6, 25, 12.6), {"east": Tela(4, 4).liso("breu", 1)})
    m.caixa((10, y0, z0), (11, 25, 12.6), {"west": Tela(4, 4).liso("breu", 1)})
    m.caixa((6, 25, z0), (10, 26, 12.6), {"down": Tela(4, 4).liso("breu", 0)})
    # oitão: o triângulo debaixo da telha (os degraus ficam escondidos na grossura dela), com o respiro
    oitao = Tela(10, 5).mapa(0, 0, "..........\n....ww....\n..WWWWWW..\n.WWWzzWWW.\nWWWWWWWWWW", {"W": ("cal", 3), "w": ("cal", 2), "z": ("breu", 1)})
    m.placa((8, 29.5, z0 + .02), 10, 5, oitao)
    m.placa((8, 29.5, z1 - .02), 10, 5, oitao)
    # duas águas de telha
    for l in (-1, 1):
        agua = Tela(10, 9).mapa(0, 0, TELHADO, {k: ("telha", v) for k, v in zip("abcd", (1, 2, 3, 4))})
        borda = Tela(10, 1).mapa(0, 0, "dcadcadcad", {k: ("telha", v) for k, v in zip("acd", (0, 2, 3))})
        r = vezes(giro(0, -90 * l), giro(52))
        # caixa em pé (10 de largura, 9 de caída, 1 de grossura) deitada para o lado
        c = (8 + 3.55 * l, 28.95, 11.05)
        m.solta(c, (9.7, 9, 1), {"north": agua, "south": Tela(10, 9).mapa(0, 0, "\n".join(["3343343343"] * 9), LETRAS), "down": borda, "up": borda, "west": Tela(1, 9).liso("telha", 2), "east": Tela(1, 9).liso("telha", 2)}, r)
    # cumeeira
    m.caixa((7, 31, 6), (9, 32, 16), {"up": Tela(2, 10).liso("telha", 3).coluna(1, -1), "west": Tela(10, 1).liso("telha", 2), "east": Tela(10, 1).liso("telha", 2), "north": Tela(2, 1).liso("telha", 1),
                                        "south": Tela(2, 1).liso("telha", 1)})
    # ninho e ovo, na soleira
    ninho = Tela(8, 4).mapa(0, 0, NINHO, PALHA)
    m.palha((8, 21.9, 7.2), 8, 2, ninho.recorte(0, 1, 8, 2), giro(-24))
    m.palha((8, 22.6, 11.4), 4, 3, ninho.recorte(2, 0, 4, 3), giro(10))
    m.caixa((5.6, 21, 7.4), (10.4, 21.7, 12.4), {"up": Tela(5, 5).mapa(0, 0, "pPqpP\nPqpPq\nqPpqP\npqPpq\nPpqPp", PALHA), "north": Tela(5, 1).liso("palha", 2), "west": Tela(5, 1).liso("palha", 1),
                                              "east": Tela(5, 1).liso("palha", 1)})
    tons = {k: ("ouro", v) for v, k in enumerate("abcde")}
    corpo, ponta = Tela(3, 3).mapa(0, 0, "dec\nddc\nccb", tons), Tela(2, 1).mapa(0, 0, "ed", tons)
    m.caixa((6.6, 21.6, 7.7), (9.4, 24.1, 10.5), {**{l: corpo for l in ("north", "south", "west", "east")}, "up": Tela(3, 3).mapa(0, 0, "ded\nddc\ndcc", tons)}, light_emission=7)
    m.caixa((7.05, 24.1, 8.15), (8.95, 25.1, 10.05), {**{l: ponta for l in ("north", "south", "west", "east")}, "up": Tela(2, 2).mapa(0, 0, "ee\ned", tons)}, light_emission=7)


# ------------------------------------------------------------------ espantalho
CORES.update({
    "camisa": ("1D3640", "2B515E", "3D7180", "5B95A1", "88BCC1"),
    "remendo_a": ("8A5F18", "B9852B", "DDAE49"),
    "remendo_b": ("74301F", "9F4730", "C66B4C"),
    "estopa": ("7A5F3A", "A3834F", "C6A56A", "DFC48B", "F2E0B2"),
    "botao": ("1B1512", "3A2C24", "6A5648", "F4ECDC"),
    "bochecha": ("B4583C", "CF7C58", "E29B76"),
    "chapeu": ("6B4A14", "9C7024", "C99A3A", "E6C060", "F8E39A"),
    "fita": ("5A1512", "8F2A20", "BE4431"),
    "pena": ("3D0E12", "8C1F1F", "CF3B2C", "F0A03A", "FFE39A"),
    "papel": ("8F7D57", "D8C79C", "F0E3BE", "FFF9E2"),
})
ROSTO = """
33333333
32233323
3Bb23Bb3
3bb23bb3
r222222r
rp2222pr
33pBpB33
23333332
"""
CAMISA = """
44322344
43332334
33332333
33333333
33323333
33323333
33323332
33323332
33323332
33323332
22222222
"""


def tecido(larg, alt, dx=0):
    """Pano desbotado: dobra clara, dobra escura."""
    t = Tela(larg, alt)
    for y in range(alt):
        for x in range(larg):
            t.p(x, y, "camisa", (3, 3, 2, 3, 3, 3, 2, 2)[(x + dx + y // 5) % 8])
    return t.linha(0, 1).linha(alt - 1, -1)


def remendo(t, x, y, larg, alt, pal):
    """Retalho com ponto grosso em volta."""
    for j in range(alt):
        for i in range(larg):
            t.p(x + i, y + j, pal, 2 if j == 0 else 1 if (i + j) % 3 else 0)
    for i in range(-1, larg + 1, 2):
        t.p(x + i, y - 1, "creme", 2).p(x + i, y + alt, "creme", 1)
    return t


# tábua clara e calma, para o nome do dono aparecer bem; os dois furos são da corda
PLACA = """
77677777675
71666566614
76665666564
76566666664
76666556654
54444444443
"""
MAO = """
..l..p...
pPPp..lPl
qPqPPPp..
PqPqPPPPl
qPqPPpq..
pqPp..PPl
..p.l....
"""
FRANJA = """
qPqpPqPqpP
pPqPpPqPpq
PqpPqPpqPp
P.pP.PpqP.
l.P..P.lP.
..l..l..l.
"""


def espantalho():
    m = Modelo(Folha("espantalho", 64, ("camisa", 2)), Folha("espantalho_recorte", 64), "galetocraft:block/espantalho_palha")
    # estaca
    f = {l: tora(3, 12, dx) for l, dx in (("north", 2), ("west", 5), ("south", 9), ("east", 12))}
    racha(f["north"], 1, 5, 4)
    m.caixa((6.6, 0, 6.6), (9.4, 12, 9.4), f)
    # corpo
    letra = {str(k): ("camisa", k) for k in range(5)}
    frente = Tela(8, 11).mapa(0, 0, CAMISA, letra)
    remendo(frente, 0, 7, 2, 3, "remendo_b")
    costas = Tela(8, 11).mapa(0, 0, CAMISA, letra)
    remendo(costas, 2, 4, 4, 4, "remendo_a")
    lado = tecido(5, 11, 1)
    f = {"north": frente, "south": costas, "west": remendo(tecido(5, 11, 3), 1, 6, 3, 3, "remendo_a"), "east": lado, "up": tecido(8, 5), "down": Tela(8, 5).liso("camisa", 0)}
    m.caixa((4, 10, 5.5), (12, 20.7, 10.5), f)
    # corda na cintura
    c = {l: corda(9, 1, k) for k, l in enumerate(("north", "south"))}
    c.update({l: corda(6, 1, k) for k, l in enumerate(("west", "east"))})
    c["up"] = Tela(9, 6).liso("corda", 3)
    m.caixa((3.7, 11.6, 5.2), (12.3, 12.6, 10.8), c)
    # palha saindo da barra da camisa
    fr = Tela(10, 6).mapa(0, 0, FRANJA, PALHA)
    for ang, d in ((0, 2.6), (180, 2.6), (90, 3.9), (270, 3.9)):
        g = giro(0, -ang)
        larg = 8 if ang % 180 == 0 else 5
        o = aplicar(g, (0, 0, -d))
        m.palha((8 + o[0], 8, 8 + o[2]), larg, 5, fr.recorte(1, 0, larg, 5).escuro(ang % 180 // 90), vezes(g, giro(-10)))
    # braços: vara, mangas, palha nas pontas
    f = {l: vara_lado(27, 1, 3) for l in ("north", "south", "up", "down")}
    f["west"] = f["east"] = Tela(1, 1).liso("madeira", 6)
    m.caixa((-5.5, 18, 7.4), (21.5, 19.2, 8.6), f)
    mao = Tela(9, 7).mapa(0, 0, MAO, PALHA)
    for l in (-1, 1):
        g = giro(0, 0, -7 * l)
        ombro = (8 + 4 * l, 18.6, 8)
        c = soma(ombro, aplicar(g, (2.9 * l, 0, 0)))
        manga = tecido(6, 4, 2)
        punho = 0 if l > 0 else 5  # visto de frente, o leste fica à esquerda
        for y in range(4):
            manga.p(punho, y, "camisa", 1 if y else 2)
        f = {"north": manga, "south": manga.espelho(), "up": tecido(6, 4, 2).coluna(5 if l > 0 else 0, -1), "down": Tela(6, 4).liso("camisa", 1), "west": Tela(4, 4).liso("camisa", 1), "east": Tela(4, 4).liso("camisa", 1)}
        if l > 0:
            remendo(f["north"], 2, 1, 2, 2, "remendo_b")
        else:
            remendo(f["south"], 2, 1, 2, 2, "remendo_a")
        m.solta(c, (6.2, 4.2, 4.2), f, g)
        ponta = soma(ombro, aplicar(g, (8.6 * l, 0, 0)))
        m.palha(ponta, 9, 7, mao if l < 0 else mao.espelho(), g)  # de frente, o leste fica à esquerda
        m.palha(ponta, 9, 7, mao if l > 0 else mao.espelho(), g, deitada=True)
    cabeca(m)
    # placa no peito, pendurada no pescoço
    tabua = Tela(11, 6).mapa(0, 0, PLACA, LETRAS)
    f = {"north": tabua, "south": Tela(11, 6).liso("madeira", 3), "up": Tela(11, 1).liso("madeira", 7), "down": Tela(11, 1).liso("madeira", 2), "west": Tela(1, 6).liso("madeira", 4), "east": Tela(1, 6).liso("madeira", 4)}
    m.caixa((2.5, 12.2, 3.9), (13.5, 18.2, 4.7), f)
    for l in (-1, 1):
        tubo(m, [(8 + 3.9 * l, 17.6, 4.4), (8 + 2.6 * l, 21, 5.6)], ("corda", 3), g=.7)
    palha_no_pe(m, (20, 110, 200, 290), dist=3.4)
    gravar_alto("espantalho", m)
    item_inteiro("espantalho", m, ((8, 196, 0), (0, -1.2, 0), 0.84))
    bilhete(m)
    gravar_json(m.json(1), ATIVOS / "models/block/espantalho_upper_bilhete.json")
    gravar_folhas(m)
    variantes("espantalho", {"bilhete=false,half=lower": "espantalho_lower", "bilhete=true,half=lower": "espantalho_lower", "bilhete=false,half=upper": "espantalho_upper",
                             "bilhete=true,half=upper": "espantalho_upper_bilhete"})
    gravar(Tela(16, 16).material("feixe", "palha").imagem(), ATIVOS / "textures/block/espantalho_palha.png")


INCLINA_CABECA = giro(0, 0, -5)
INCLINA_CHAPEU = vezes(INCLINA_CABECA, giro(3, 0, -4))


def na_cabeca(x, y, z):
    """Ponto contado do pescoço, com a cabeça de lado."""
    return soma((8, 21, 8), aplicar(INCLINA_CABECA, (x, y, z)))


def no_chapeu(x, y, z):
    """Ponto contado do meio da aba."""
    return soma(na_cabeca(0, 7.4, 0), aplicar(INCLINA_CHAPEU, (x, y, z)))


CARTAO = """
.322
3322
3aa2
3322
aa22
"""


def bilhete(m):
    """Papel dobrado ao meio, enfiado na fita do chapéu: a metade clara pega sol e a outra faz sombra. Sem a sombra do jogo, para chamar de longe."""
    t = Tela(4, 5).mapa(0, 0, CARTAO, {**{str(k): ("papel", k) for k in range(4)}, "a": ("papel", 0)})
    g = vezes(INCLINA_CHAPEU, giro(0, 0, 10))
    for l in (-1, 1):  # visto de frente, o leste fica à esquerda
        f = {"north": t.recorte(2 if l < 0 else 0, 0, 2, 5), "south": Tela(2, 5).liso("papel", 1), "up": Tela(2, 1).liso("papel", 3), "down": Tela(2, 1).liso("papel", 0),
             "west": Tela(1, 5).liso("papel", 1), "east": Tela(1, 5).liso("papel", 2)}
        m.solta(soma(no_chapeu(-1.6, 3.6, -4.6), aplicar(g, (.97 * l, 0, 0))), (2, 5, .4), f, vezes(g, giro(0, -16 * l)), shade=False)


def cabeca(m):
    """Saco de estopa com rosto costurado e chapéu de palha."""
    g, gc, onde = INCLINA_CABECA, INCLINA_CHAPEU, na_cabeca
    pano = {str(k): ("estopa", k) for k in range(5)}
    pano.update({"b": ("botao", 0), "B": ("botao", 2), "p": ("botao", 1), "r": ("bochecha", 1)})
    liso = """
33323333
33333233
23333333
33332333
33333332
32333333
33333233
23322332
"""
    rosto = Tela(8, 8).mapa(0, 0, ROSTO, pano)
    nuca = Tela(8, 8).mapa(0, 0, liso, pano)
    f = {"north": rosto, "south": nuca, "west": nuca.recorte(0, 0, 7, 8), "east": nuca.recorte(1, 0, 7, 8), "up": nuca.recorte(0, 0, 8, 7), "down": Tela(8, 7).liso("estopa", 1)}
    m.solta(onde(0, 4, 0), (8, 8, 7), f, g)
    # boca do saco amarrada no pescoço
    gola = {l: Tela(6, 2).liso("estopa", 2).mapa(0, 0, "323232\n212121", pano) for l in ("north", "south", "west", "east")}
    m.solta(onde(0, -.6, 0), (6, 1.6, 5.4), gola, g)
    # cabelo de palha
    mecha = Tela(9, 7).mapa(0, 0, MAO, PALHA)
    for l in (-1, 1):
        t = mecha.recorte(2, 1, 6, 5)
        m.palha(onde(5.2 * l, 4.6, .5), 5, 5, t.espelho() if l > 0 else t, vezes(g, giro(0, 0, 60 * l)))
    # chapéu: aba (três tábuas, para os cantos ficarem redondos), copa e fita
    aba = Tela(14, 14)
    for y in range(14):
        for x in range(14):
            d = int(max(abs(x - 6.5), abs(y - 6.5)))
            aba.p(x, y, "chapeu", (4 if x + y < 13 else 2) if d == 6 or (x in (1, 12) and y in (1, 12)) else 3 if d % 2 else 2)
    for z, larg, fundo in ((0, 14, 10), (-6, 10, 2), (6, 10, 2)):
        pedaco = aba.recorte((14 - larg) // 2, int(7 + z - fundo / 2), larg, fundo)
        f = {"up": pedaco, "down": pedaco.escuro(2)}
        f.update({l: Tela(larg, 1).liso("chapeu", 3).p(larg // 3, 0, "chapeu", 2).p(larg - 2, 0, "chapeu", 2) for l in ("north", "south")})
        f.update({l: Tela(fundo, 1).liso("chapeu", 2) for l in ("west", "east")})
        m.solta(no_chapeu(0, .1, z), (larg, .8, fundo), f, gc)
    copa = Tela(8, 4)
    for y in range(4):
        for x in range(8):
            copa.p(x, y, "chapeu", 4 if y == 0 else 3 if (x + y) % 2 else 2)
    for x in range(8):
        copa.p(x, 3, "fita", 1).p(x, 2, "fita", 2)
    f = {l: copa for l in ("north", "south", "west", "east")}
    topo = Tela(8, 8).liso("chapeu", 3)
    for y in range(8):
        for x in range(8):
            topo.p(x, y, "chapeu", 4 if max(abs(x - 3.5), abs(y - 3.5)) > 3 else 3 if int(max(abs(x - 3.5), abs(y - 3.5))) % 2 else 2)
    f["up"] = topo
    m.solta(no_chapeu(0, 1.9, 0), (8, 3.6, 8), f, gc)
    m.solta(no_chapeu(0, 4.1, 0), (6, 1, 6), {**{l: Tela(6, 1).liso("chapeu", 3).p(5, 0, "chapeu", 2) for l in ("north", "south", "west", "east")}, "up": topo.recorte(1, 1, 6, 6)}, gc)
    # pena de galo enfiada na fita
    pena = Tela(4, 9).mapa(0, 0, """
..ll
.lee
.edd
eddc
ddcc
dcc.
ccb.
.b..
.b..
""", {k: ("pena", v) for k, v in zip("abcdel", (0, 0, 1, 2, 3, 4))})
    m.placa(no_chapeu(4.9, 5, -1), 4, 9, pena.espelho(), vezes(gc, vezes(giro(0, 40), vezes(giro(14), giro(0, 0, -16)))))


# ------------------------------------------------------------------ galo do telhado
CORES.update({
    "ferro": ("1D1B1E", "302D31", "454247", "5E5A5E", "7E797A", "A59E99", "CDC5BA"),
    "cobre": ("6B2F1B", "95462A", "BD6540", "DB8A5F", "F0B48A"),
})
CHAPA = {**{str(k): ("ferro", k) for k in range(7)}, "r": ("vermelho", 2), "v": ("vermelho", 3), "d": ("vermelho", 1), "e": ("milho", 2), "g": ("milho", 1), "G": ("milho", 0),
         "a": ("cobre", 1), "b": ("cobre", 2), "c": ("cobre", 3), "C": ("cobre", 4)}
# o galo de perfil, com o bico para a frente do bloco (o lado para onde ele aponta). Uma letra = um pixel da chapa.
GALO_DE_CHAPA = """
...v.v.v............
...rvrvr....2333....
...rrrrr...345cc32..
...23442..345bbbc32.
.g245542..35b332bb32
ee250442.23b32232b32
.g244442.24b322.23b2
..rr4442.244b2...232
..rv24442244432..22.
..dr24456655432.....
...d244566555242....
....24425552442.....
....2344222442......
.....23444432.......
.......2332.........
........g.g.........
.......gg.gg........
"""


def chapa(m, desenho, x, y, z, grossa=1.0, legenda=CHAPA):
    """Desenho recortado em chapa de ferro, de pé no plano do rumo: a coluna 0 fica em z e a fileira de baixo em y.

    Cada retângulo de pixels vira uma caixa fina: assim a chapa tem grossura e some a emenda entre os dois lados.
    """
    linhas = desenho.strip("\n").split("\n")
    larg, alt = len(linhas[0]), len(linhas)
    assert all(len(l) == larg for l in linhas), [len(l) for l in linhas]
    t = Tela(larg, alt).mapa(0, 0, desenho, legenda)
    cheio, livres = set(t.pontos), set(t.pontos)
    while livres:
        c, l = min(livres, key=lambda p: (p[1], p[0]))
        w = h = 1
        while (c + w, l) in livres:
            w += 1
        while all((c + k, l + h) in livres for k in range(w)):
            h += 1
        livres -= {(c + i, l + j) for i in range(w) for j in range(h)}
        f = {"west": t.recorte(c, l, w, h), "east": (t.recorte(c, l, w, h), "h")}
        # a beirada: o mesmo metal, um tom mais fundo, só onde a chapa acaba
        for lado, fora, borda in (("up", [(c + i, l - 1) for i in range(w)], [(c + i, l) for i in range(w)]), ("down", [(c + i, l + h) for i in range(w)], [(c + i, l + h - 1) for i in range(w)]),
                                  ("north", [(c - 1, l + j) for j in range(h)], [(c, l + j) for j in range(h)]), ("south", [(c + w, l + j) for j in range(h)], [(c + w - 1, l + j) for j in range(h)])):
            if any(p not in cheio for p in fora):
                deitado = lado in ("up", "down")
                b = Tela(1, len(borda))
                for k, p in enumerate(borda):
                    pal, tom = t.pontos[p]
                    b.p(0, k, pal, tom + (1 if lado == "up" else -1))
                f[lado] = b
        m.caixa((x - grossa / 2, y + alt - l - h, z + c), (x + grossa / 2, y + alt - l, z + c + w), f)


def ferro(larg, alt, base=3, em_pe=True):
    """Barra de ferro batido: a quina clara de um lado, a sombra do outro."""
    t = Tela(larg, alt).liso("ferro", base)
    if em_pe:
        t.coluna(0, 1).coluna(larg - 1, -1)
    else:
        t.linha(0, 1).linha(alt - 1, -1)
    return t


def barra(m, de, ate, base=3, cor="ferro"):
    """Peça lisa de metal, clara em cima e escura embaixo."""
    lx, ly, lz = (math.ceil(b - a) for a, b in zip(de, ate))
    f = {"north": (lx, ly, 0), "south": (lx, ly, -1), "west": (lz, ly, 0), "east": (lz, ly, -1), "up": (lx, lz, 2), "down": (lx, lz, -2)}
    m.caixa(de, ate, {l: Tela(w, h).liso(cor, base + s) for l, (w, h, s) in f.items()})


def pe_do_galo(m, apoio):
    """A parte parada: a sapata presa no telhado, a haste e a rosa dos ventos.

    apoio: cheio = em cima do bloco; baixo = em cima da laje de meio bloco, tudo 8 pixels mais fundo; degrau = na quina da
    escada, com uma sapata no degrau de cima e a haste descendo até outra no de baixo.
    """
    chao = -8 if apoio == "baixo" else 0
    for y in (0, -8) if apoio == "degrau" else (chao,):
        barra(m, (5, y, 5), (11, y + 1, 11), 2)
        barra(m, (6, y + 1, 6), (10, y + 2, 10), 3)
        for x in (5.4, 9.6):  # os quatro cravos
            for z in (5.4, 9.6):
                barra(m, (x, y + 1, z), (x + 1, y + 1.4, z + 1), 4)
    for a, b in ((-6, 0), (2, 13)) if apoio == "degrau" else ((chao + 2, chao + 13),):
        m.caixa((7, a, 7), (9, b, 9), {l: ferro(2, b - a) for l in ("north", "south", "west", "east")})
    # rosa dos ventos: quatro braços; o do norte tem a ponta vermelha, como agulha de bússola
    y = chao + 8
    barra(m, (6.5, y - .5, 6.5), (9.5, y + 1.5, 9.5), 2, "cobre")
    for x0, z0, x1, z1 in ((7.5, 2, 8.5, 6.5), (7.5, 9.5, 8.5, 14), (2, 7.5, 6.5, 8.5), (9.5, 7.5, 14, 8.5)):
        barra(m, (x0, y, z0), (x1, y + 1, z1), 3)
    # as pontas: uma lança curta para cada lado
    for x, z in ((0, -1), (0, 1), (-1, 0), (1, 0)):
        cor, tom = ("vermelho", 2) if z < 0 else ("ferro", 4)
        for longe, meia in ((6, 1.5), (7, 1), (8, .5)):
            cx, cz = 8 + x * longe, 8 + z * longe
            barra(m, tuple(c - (.5 if d else h) for c, d, h in ((cx, x, meia), (y + .5, 0, meia), (cz, z, meia))),
                  tuple(c + (.5 if d else h) for c, d, h in ((cx, x, meia), (y + .5, 0, meia), (cz, z, meia))), tom, cor)


SETA_PONTA = """
....23.
..2344.
2345554
..2344.
....23.
"""
SETA_RABO = """
..35.35.35
.35.35.35.
4444444444
.24.24.24.
..24.24.24
"""


def galo_que_gira(m):
    """A parte que gira: a bola de cobre, a seta e o galo em cima dela."""
    barra(m, (6.5, 12, 6.5), (9.5, 15, 9.5), 2, "cobre")
    barra(m, (7.5, 13, 3.5), (8.5, 14, 6.5), 3)
    barra(m, (7.5, 13, 9.5), (8.5, 14, 11.5), 3)
    chapa(m, SETA_PONTA, 8, 11, -3.5)
    chapa(m, SETA_RABO, 8, 11, 11.5)
    chapa(m, GALO_DE_CHAPA, 8, 15, -1.5)


def galo_do_telhado():
    nome = "galo_do_telhado"
    macico, recorte = Folha(nome, 64, ("ferro", 3)), Folha(nome + "_recorte", 16)
    modelos = {}
    for apoio in ("cheio", "baixo", "degrau"):
        modelos[f"{nome}_{apoio}"] = m = Modelo(macico, recorte, f"galetocraft:block/{nome}")
        pe_do_galo(m, apoio)
    modelos[f"{nome}_gira"] = m = Modelo(macico, recorte, f"galetocraft:block/{nome}")
    galo_que_gira(m)
    for n, m in modelos.items():
        gravar_json(m.json(), ATIVOS / f"models/block/{n}.json")
    gravar_json({"textures": {"particle": f"galetocraft:block/{nome}"}, "elements": []}, ATIVOS / f"models/block/{nome}_vazio.json")
    # a rosa dos ventos não vira com quem põe: o norte dela é o norte do mundo
    gravar_json({"variants": {**{f"half=lower,apoio={a}": {"model": f"galetocraft:block/{nome}_{a}"} for a in ("cheio", "baixo", "degrau")},
                              "half=upper": {"model": f"galetocraft:block/{nome}_vazio"}}}, ATIVOS / f"blockstates/{nome}.json")
    # na mão, no chão e no inventário, o cata-vento inteiro
    m = Modelo(macico, recorte, f"galetocraft:block/{nome}")
    pe_do_galo(m, "cheio")
    galo_que_gira(m)
    gravar_json({"parent": "minecraft:block/block", "gui_light": "front", "display": GALO_NA_MAO, **m.json()}, ATIVOS / f"models/item/{nome}.json")
    gravar(macico.im, ATIVOS / f"textures/block/{nome}.png")
    gravar_json({"model": {"type": "minecraft:model", "model": f"galetocraft:item/{nome}"}}, ATIVOS / f"items/{nome}.json")


GALO_NA_MAO = {"gui": {"rotation": [8, 78, 0], "translation": [0, -5.2, 0], "scale": [.44, .44, .44]}, "fixed": {"rotation": [0, 90, 0], "translation": [0, -6, 0], "scale": [.5, .5, .5]},
               "firstperson_righthand": {"rotation": [0, 65, 0], "translation": [0, 0, 0], "scale": [.28, .28, .28]}, "firstperson_lefthand": {"rotation": [0, 65, 0], "translation": [0, 0, 0], "scale": [.28, .28, .28]},
               "thirdperson_righthand": {"rotation": [75, 0, 0], "translation": [0, 1, 0], "scale": [.34, .34, .34]}, "ground": {"translation": [0, 1, 0], "scale": [.3, .3, .3]}}


# ------------------------------------------------------------------ letras dos desenhos à mão
LETRAS = {str(k): ("madeira", k) for k in range(8)}
LETRAS.update({"o": ("palha", 1), "q": ("palha", 2), "p": ("palha", 3), "P": ("palha", 4), "l": ("palha", 5),
               "n": ("corda", 1), "N": ("corda", 3), "v": ("vermelho", 3), "r": ("vermelho", 2), "d": ("vermelho", 1), "c": ("creme", 2), "b": ("creme", 1), "x": ("creme", 0),
               "T": ("telha", 3), "t": ("telha", 2), "u": ("telha", 1), "U": ("telha", 0), "W": ("cal", 3), "w": ("cal", 2), "y": ("cal", 1), "k": ("barra", 1), "K": ("barra", 2),
               "z": ("breu", 0), "E": ("ouro", 4), "e": ("ouro", 3), "g": ("ouro", 2), "G": ("ouro", 1),
               "S": ("estopa", 3), "s": ("estopa", 2), "i": ("estopa", 1), "B": ("botao", 0), "m": ("botao", 1), "h": ("bochecha", 1),
               "C": ("camisa", 3), "a": ("camisa", 2), "A": ("camisa", 1), "J": ("chapeu", 4), "j": ("chapeu", 3), "H": ("chapeu", 2), "I": ("chapeu", 1), "f": ("fita", 2), "F": ("fita", 0),
               "Y": ("pena", 3), "X": ("pena", 2), "V": ("pena", 1)})


def main():
    poleiro()
    cadeiras()
    escada()
    espantalho()
    galo_do_telhado()
    print("blocos do terreiro desenhados")


if __name__ == "__main__":
    main()
