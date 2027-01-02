"""Os desenhos do estandarte do terreiro: o que o jogador escolhe para o pano da arena da Rinha e do Galetário.

Cada desenho é um carimbo de uma cor só (creme, e o losango dourado de sempre), com contorno escuro, para ler em qualquer pano:
  textures/item/estandarte/<desenho>.png e galeto_<espécie>.png, 32×32: usados pela arena (peça de exibição) e pela página do livro;
  models/item/estandarte/*.json e items/estandarte.json: qual deles aparece, escolhido pela marca de texto do item.
A silhueta de cada espécie sai do modelo aprovado (só lê o modelo). Espécie nova: diga em GALETOS de que lado ela se lê melhor e onde
fica o olho. Desenho novo: uma função aqui, com o nome em DESENHOS, e o mesmo nome em rinha/Estandarte.DESENHOS e nos textos (ou em PRENDAS e desafio/Fita, se é a
escada do galinheiro que dá).

Troféu (desenho que só tem quem venceu um chefe, um concurso...): uma função num arquivo de ferramentas/estandartes/, na lista TROFEUS dele,
e os textos estandarte.desenho.<id> e estandarte.como.<id>. A ordem na página é a dos arquivos em ORDEM_DOS_TROFEUS; o jogo lê a lista de
galetocraft_dados/trofeus.json, que sai daqui.

Uso: python3 ferramentas/gerar_estandarte.py [pasta da folha de conferência]
"""
import importlib
import json
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gerar_retratos

RAIZ = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/assets/galetocraft"
DADOS = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/galetocraft_dados/trofeus.json"
# os arquivos de troféus na ordem da página; os que não estão aqui vêm depois, pelo nome
ORDEM_DOS_TROFEUS = ["donos", "lenda", "casa", "ruinas", "mutirao", "fim", "copa", "trio", "canto", "corrida", "mapa", "povos"]
LADO, K = 32, 8  # o desenho nasce K vezes maior e é reduzido sem meio-tom
CREME, OURO, TINTA = (255, 241, 207), (255, 200, 66), (52, 29, 12)

# giro do modelo e o olho, ou os dois olhos de quem se lê de frente (no desenho de 30 pontos): cada galeto do lado em que se lê melhor
GALETOS = {
    "axococo": (90, 24, 11), "cabacoco": (60, 24, 14), "carangoco": (75, 22, 8), "castoroco": (90, 24, 8), "cocorak": (90, 22, 8),
    "cocorion": (60, 11, 6), "cocorrego": (60, 12, 7), "cocorvolt": (90, 19, 8), "espinhoco": (75, 24, 10), "esporoco": (60, 22, 8),
    "faiscoco": (90, 24, 9), "frankoco": (75, 20, 7), "libeloco": (60, 21, 7), "mariposoco": (60, 18, 8), "morcegalo": (75, 16, 9),
    "pirococo": (75, 20, 4), "quartzalo": (90, 26, 6), "quetzalcoco": (90, 25, 6), "renacoco": (75, 13, 6), "salambrasa": (60, 23, 11),
    "sirenoco": (90, 25, 7), "taturico": (75, 25, 10), "vagalo": (75, 21, 10), "wukoco": (60, 10, 6),
    "garnaparte": (60, 24, 11), "karakanto": (90, 19, 9), "alvorante": (90, 18, 8), "esporacus": (90, 20, 9), "kintsugema": (90, 21, 7),
    "cisnevao": (90, 18, 8), "corveu": (90, 18, 8), "alectarion": (90, 18, 8), "vesperon": (120, 24, 5), "abissario": (52, 24, 5),
    "tartugalo": (75, 25, 7), "polvoco": (0, 7, 11, 15, 11), "baiaco": (60, 23, 11, 27, 11), "martelion": (0, 5, 11, 23, 11), "morsgard": (60, 24, 6),
    "medusiria": (30, 17, 6), "abissolume": (90, 21, 6), "glacibala": (75, 26, 9), "orcarrasco": (90, 17, 7), "nidharok": (75, 24, 9),
    "cinerim": (90, 16, 10), "marulino": (90, 10, 10), "oleana": (90, 16, 10),
    "dunico": (90, 19, 10), "ventisco": (90, 12, 10), "trovim": (90, 16, 10), "cisneve": (90, 17, 10), "corvino": (90, 18, 10)}


class Carimbo:
    """Uma folha K vezes maior: cor 255 pinta, cor 0 corta."""

    def __init__(self):
        self.im = Image.new("L", (LADO * K, LADO * K), 0)
        self.d = ImageDraw.Draw(self.im)

    def forma(self, pontos, cor=255):
        self.d.polygon([(x * K, y * K) for x, y in pontos], fill=cor)

    def bola(self, x, y, rx, ry=None, cor=255):
        ry = rx if ry is None else ry
        self.d.ellipse([(x - rx) * K, (y - ry) * K, (x + rx) * K, (y + ry) * K], fill=cor)

    def risco(self, pontos, largura, cor=255):
        self.d.line([(x * K, y * K) for x, y in pontos], fill=cor, width=round(largura * K), joint="curve")
        for x, y in pontos:
            self.bola(x, y, largura / 2, cor=cor)

    def ponto(self, x, y, w=1, h=1, cor=0):
        """Pontos inteiros do desenho final."""
        self.d.rectangle([x * K, y * K, (x + w) * K - 1, (y + h) * K - 1], fill=cor)

    def mascara(self):
        a = np.asarray(self.im).astype(float).reshape(LADO, K, LADO, K).mean((1, 3))
        return a >= 127


def losango():
    """O emblema de sempre, do tamanho que ele sempre teve no pano."""
    c = Carimbo()
    c.forma([(16, 6.5), (25.5, 16), (16, 25.5), (6.5, 16)])
    return c


def mandacaru():
    c = Carimbo()
    c.ponto(13, 3, 7, 27, 255)
    c.ponto(14, 2, 5, 1, 255)
    c.ponto(4, 19, 10, 5, 255)
    c.ponto(4, 10, 5, 12, 255)
    c.ponto(5, 9, 3, 1, 255)
    c.ponto(19, 15, 9, 5, 255)
    c.ponto(23, 6, 5, 12, 255)
    c.ponto(24, 5, 3, 1, 255)
    for x, y in ((4, 23), (27, 19)):
        c.ponto(x, y)
    for x, de, ate in ((16, 5, 28), (6, 12, 20), (25, 8, 16)):  # as quinas do cacto
        for y in range(de, ate, 4):
            c.ponto(x, y, 1, 2)
    return c


def sol():
    c = Carimbo()
    for i in range(8):
        a, meia = i * math.pi / 4, 0.36
        longe = 15.4 if i % 2 == 0 else 15
        c.forma([(16 + math.cos(a - meia) * 9, 16 + math.sin(a - meia) * 9), (16 + math.cos(a) * longe, 16 + math.sin(a) * longe),
                 (16 + math.cos(a + meia) * 9, 16 + math.sin(a + meia) * 9)])
    c.bola(16, 16, 9.4, cor=0)
    c.bola(16, 16, 7.6)
    return c


def lua():
    c = Carimbo()
    c.bola(15, 16, 12.6)
    c.bola(20.5, 13.2, 10.2, cor=0)
    estrela_em(c, 23.5, 11, 5, 2)
    return c


def estrela_em(c, x, y, r, dentro, cor=255):
    c.forma([(x + math.sin(i * math.pi / 5) * (r if i % 2 == 0 else dentro), y - math.cos(i * math.pi / 5) * (r if i % 2 == 0 else dentro)) for i in range(10)], cor)


def estrela():
    c = Carimbo()
    estrela_em(c, 16, 17.2, 15, 6.6)
    return c


def pena():
    c = Carimbo()
    lado, outro = [], []
    for i in range(41):  # ao longo da haste, da ponta ao cabo
        t = i / 40
        x, y = 25.5 - 17 * t, 3 + 22 * t + 1.5 * math.sin(t * math.pi)
        w = 6.4 * math.sin(math.pi * min(1, t * 0.92 + 0.06)) ** 0.7
        lado.append((x - 0.72 * w, y - 0.66 * w))
        outro.append((x + 0.72 * w, y + 0.66 * w))
    c.forma(lado + outro[::-1])
    c.risco([(10, 23.6), (4, 29)], 2.2)
    c.risco([(22, 8.6), (16, 16.2), (9, 24)], 1.0, 0)
    for t, dx in ((0.34, -1), (0.62, -1), (0.45, 1), (0.72, 1)):  # as fendas das barbas
        x, y = 25.5 - 17 * t, 3 + 22 * t + 1.3
        c.risco([(x + dx * 2.6, y + dx * 1.2), (x + dx * 7, y + dx * 3.2 - 2.4)], 1.0, 0)
    return c


def milho():
    c = Carimbo()
    c.bola(16, 13.5, 7, 12)
    for y in range(3, 25, 3):  # os grãos, em fileiras desencontradas
        c.ponto(8, y, 16, 1)
        for x in range(10 + (y // 3 % 2) * 2, 24, 4):
            c.ponto(x, y + 1, 1, 2)
    for s in (-1, 1):  # a palha aberta dos dois lados
        palha = [(16, 30), (16 + s * 6, 28.6), (16 + s * 11.6, 22), (16 + s * 13.4, 9.5), (16 + s * 8.6, 15), (16 + s * 5, 21), (16, 25)]
        c.forma([(x - s * 1.6, y - 1.2) for x, y in palha], 0)
        c.forma(palha)
    c.ponto(16, 25, 1, 5)
    return c


def ovo():
    c = Carimbo()
    c.forma([(16 + math.sin(a) * (10.2 - 1.2 * math.cos(a)), 17 - math.cos(a) * (14 if math.cos(a) > 0 else 12)) for a in [i * math.pi / 60 for i in range(120)]])
    zig = [(4, 16), (8, 19.5), (12, 15), (16, 19.5), (20, 15), (24, 19.5), (28, 16)]  # a casca já trincou
    c.risco(zig, 1.3, 0)
    return c


def crista():
    """A cabeça do galo, com a crista separada por um corte."""
    c = Carimbo()
    for x, y, r in ((7, 9.6, 3), (12, 6, 3.6), (18, 4.8, 3.6), (23.4, 7.6, 2.8)):  # os gomos
        c.bola(x, y, r)
    c.forma([(5, 9), (25.6, 7), (22, 12.6), (8.6, 13.6)])
    c.bola(15, 18.6, 7.4, 6.4)
    c.forma([(7.6, 18), (21, 18), (24, 31), (2, 31), (5.6, 25)])
    c.risco([(5, 14.6), (15, 11.6), (25, 12.2)], 1.7, 0)
    c.forma([(22.4, 15), (30, 18.4), (22.4, 20.4)])  # o bico
    c.bola(24, 24.6, 2.2, 3.4)  # a barbela
    c.ponto(17, 16, 2, 2)
    return c


def chapeu():
    """Chapéu de couro de vaqueiro: a aba virada para cima, em meia-lua, com a estrela, e a copa atrás."""
    c = Carimbo()
    c.bola(16, 10.4, 8, 7.6)
    c.bola(16, 21.2, 15.4, 12, 0)
    c.bola(16, 21.6, 14.8, 11)
    c.bola(16, 33, 17.6, 9.6, cor=0)
    c.forma([(0.6, 23), (3.4, 18), (6, 22), (3, 28)])
    c.forma([(31.4, 23), (28.6, 18), (26, 22), (29, 28)])
    estrela_em(c, 16, 17.2, 5.4, 2.4, 0)
    return c


def pegada():
    c = Carimbo()
    for (x, y), d in (((5.5, 8), (-1.6, -3)), ((16, 5), (0, -3)), ((26.5, 8), (1.6, -3))):
        c.risco([(16, 21), (x, y)], 4)
        c.forma([(x - 1.8, y), (x + d[0], y + d[1]), (x + 1.8, y)])
    c.risco([(16, 20), (16, 27)], 3.8)
    c.forma([(14.2, 27), (16, 31), (17.8, 27)])
    c.bola(16, 20.5, 4)
    return c


def escada():
    """A escada do galinheiro: dois paus tortos e cinco travessas, a de cima mais curta."""
    c = Carimbo()
    c.risco([(9, 30.6), (12, 1.6)], 3)
    c.risco([(23, 30.6), (20, 1.6)], 3)
    for i, y in enumerate((5.5, 11, 16.5, 22, 27.5)):
        meia = 6 + i * 0.95
        c.forma([(16 - meia - 2, y - 1.3), (16 + meia + 2, y - 1.3), (16 + meia + 2, y + 1.3), (16 - meia - 2, y + 1.3)])
    return c


def ferradura():
    c = Carimbo()
    c.bola(16, 13.5, 13, 12.5)
    c.bola(16, 14, 7, 7, 0)
    c.forma([(3, 13), (10, 13), (11, 26), (13, 26), (13, 31), (5.4, 31)])
    c.forma([(29, 13), (22, 13), (21, 26), (19, 26), (19, 31), (26.6, 31)])
    c.forma([(9.2, 14), (22.8, 14), (20.4, 27), (11.6, 27)], 0)
    for x, y in ((16, 4), (9, 6), (23, 6), (6, 12), (26, 12), (7, 18.6), (25, 18.6), (8.6, 25), (23.4, 25)):  # os cravos
        c.ponto(round(x - 0.5), round(y - 0.5), 1, 2)
    return c


def viola():
    """Viola caipira de pé, com a cintura, a boca, o cavalete e as cravelhas dos dois lados."""
    c = Carimbo()
    c.bola(16, 24, 8.4, 7.4)
    c.bola(16, 15.4, 6, 5)
    c.ponto(14, 3, 4, 14, 255)
    c.ponto(13, 1, 6, 6, 255)
    for y in (2, 5):
        c.ponto(11, y, 2, 1, 255)
        c.ponto(19, y, 2, 1, 255)
    c.bola(16, 18.6, 2.5, cor=0)
    c.ponto(12, 26, 8, 1)
    for y in range(8, 15, 3):  # os trastes
        c.ponto(14, y, 4, 1)
    return c


def catavento():
    """Cata-vento de quintal: quatro pás dobradas em volta do prego, no alto do cabo."""
    c = Carimbo()
    c.ponto(15, 14, 2, 18, 255)
    c.bola(16, 12.4, 3.6, cor=0)
    for i in range(4):
        a = i * math.pi / 2
        def gira(x, y, a=a):
            return 16 + x * math.cos(a) - y * math.sin(a), 12.4 + x * math.sin(a) + y * math.cos(a)
        pa = [(0, 0), (0, -12), (8.6, -8.6)]
        c.forma([gira(x * 1.12, y * 1.12 + (0.6 if (x, y) == (0, 0) else 0)) for x, y in pa], 0)
        c.forma([gira(x + 0.5, y) for x, y in pa])
        c.risco([gira(1, -1.6), gira(4.6, -9.2)], 0.9, 0)  # a dobra do papel
    c.bola(16, 12.4, 1.7, cor=0)
    return c


def galinheiro():
    """A casinha no alto da escada: telhado de duas águas, porta redonda e a rampa."""
    c = Carimbo()
    c.forma([(16, 1), (31, 13.4), (28.4, 16.4), (16, 6.4), (3.6, 16.4), (1, 13.4)])
    c.forma([(16, 8.6), (26, 16.6), (26, 28), (6, 28), (6, 16.6)])
    c.bola(16, 18.6, 4, cor=0)
    c.ponto(12, 19, 8, 9)
    c.ponto(4, 28, 24, 1, 0)
    c.ponto(3, 29, 26, 2, 255)
    for x in (8, 23):
        c.ponto(x, 20, 1, 3)
    return c


def coroa():
    c = Carimbo()
    c.forma([(4, 25), (2.6, 9.6), (9.6, 16), (16, 5), (22.4, 16), (29.4, 9.6), (28, 25)])
    for x, y, r in ((2.9, 8, 2.3), (16, 3.6, 2.7), (29.1, 8, 2.3)):
        c.bola(x, y, r)
    c.ponto(4, 24, 24, 1)
    c.ponto(4, 25, 24, 5, 255)
    for x in (8, 15, 22):  # as pedras da faixa
        c.ponto(x, 26, 2, 2)
    c.forma([(16, 13.6), (18.6, 17.6), (16, 21.6), (13.4, 17.6)], 0)
    return c


DESENHOS = {"losango": losango, "mandacaru": mandacaru, "sol": sol, "lua": lua, "estrela": estrela, "pena": pena, "milho": milho, "ovo": ovo,
            "crista": crista, "chapeu": chapeu, "pegada": pegada}
# os que a escada do galinheiro dá, um por fita (desafio/Fita.prenda)
PRENDAS = {"escada": escada, "ferradura": ferradura, "viola": viola, "catavento": catavento, "galinheiro": galinheiro, "coroa": coroa}


def tapar_furos(a):
    """Furinho de um ou dois pontos no meio da silhueta parece sujeira: some."""
    a = a.copy()
    visto = np.zeros_like(a)
    for y in range(a.shape[0]):
        for x in range(a.shape[1]):
            if a[y, x] or visto[y, x]:
                continue
            fila, mancha = [(y, x)], []
            visto[y, x] = True
            while fila:
                cy, cx = fila.pop()
                mancha.append((cy, cx))
                for ny, nx in ((cy + 1, cx), (cy - 1, cx), (cy, cx + 1), (cy, cx - 1)):
                    if 0 <= ny < a.shape[0] and 0 <= nx < a.shape[1] and not a[ny, nx] and not visto[ny, nx]:
                        visto[ny, nx] = True
                        fila.append((ny, nx))
            if len(mancha) < 5 and all(0 < y1 < a.shape[0] - 1 and 0 < x1 < a.shape[1] - 1 for y1, x1 in mancha):
                for p in mancha:
                    a[p] = True
    return a


def galeto(especie):
    giro, *olhos = GALETOS[especie]
    gerar_retratos.GIRO, gerar_retratos.INCLINACAO = giro, -4
    foto = gerar_retratos.foto(especie).getchannel("A")
    f = (LADO - 2) / max(foto.size)
    foto = foto.resize((max(1, round(foto.width * f)), max(1, round(foto.height * f))), Image.BOX)
    a = tapar_furos(np.asarray(foto) > 120)
    for ox, oy in zip(olhos[::2], olhos[1::2]):
        a[oy:oy + 2, ox:ox + 2] = False
    m = np.zeros((LADO, LADO), bool)
    x, y = (LADO - a.shape[1]) // 2, (LADO - a.shape[0]) // 2
    m[y:y + a.shape[0], x:x + a.shape[1]] = a
    return m


def pintar(m, cor):
    """A máscara na cor, com contorno escuro em volta e nos cortes."""
    m = np.pad(m, 1)
    perto = np.zeros_like(m)
    for dy in (-1, 0, 1):
        for dx in (-1, 0, 1):
            perto |= np.roll(m, (dy, dx), (0, 1))
    im = np.zeros(m.shape + (4,), np.uint8)
    im[perto] = TINTA + (255,)
    im[m] = cor + (255,)
    return Image.fromarray(im[1:-1, 1:-1], "RGBA")


def gravar_json(dados, caminho):
    caminho.parent.mkdir(parents=True, exist_ok=True)
    caminho.write_text(json.dumps(dados, ensure_ascii=False, indent="\t") + "\n", encoding="utf-8")


def trofeus():
    """Os desenhos de ferramentas/estandartes/, na ordem da página."""
    nomes = [p.stem for p in (Path(__file__).resolve().parent / "estandartes").glob("*.py") if not p.stem.startswith("_")]
    nomes.sort(key=lambda n: (ORDEM_DOS_TROFEUS.index(n) if n in ORDEM_DOS_TROFEUS else len(ORDEM_DOS_TROFEUS), n))
    todos = {}
    for n in nomes:
        for id_, f in importlib.import_module(f"estandartes.{n}").TROFEUS.items():
            assert id_ not in todos and id_ not in DESENHOS and id_ not in PRENDAS, f"dois desenhos com o nome {id_}"
            todos[id_] = f
    return todos


def main():
    dados = trofeus()
    folha = {n: pintar(f().mascara(), OURO if n == "losango" else CREME) for n, f in (DESENHOS | PRENDAS | dados).items()}
    gravar_json({"_leia": "Escrito por ferramentas/gerar_estandarte.py: não mexa à mão.", "trofeus": list(dados)}, DADOS)
    especies = sorted(p.name.removesuffix(".geo.json") for p in (RAIZ / "geckolib/models/entity").glob("*.geo.json"))
    assert set(especies) == set(GALETOS), "GALETOS não tem as mesmas espécies do jogo"
    folha.update({f"galeto_{e}": pintar(galeto(e), CREME) for e in especies})
    casos = []
    for nome, im in folha.items():
        arquivo = RAIZ / f"textures/item/estandarte/{nome}.png"
        arquivo.parent.mkdir(parents=True, exist_ok=True)
        im.save(arquivo, optimize=True)
        gravar_json({"parent": "minecraft:item/generated", "textures": {"layer0": f"galetocraft:item/estandarte/{nome}"}}, RAIZ / f"models/item/estandarte/{nome}.json")
        casos.append({"when": nome, "model": {"type": "minecraft:model", "model": f"galetocraft:item/estandarte/{nome}"}})
    gravar_json({"model": {"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": 0, "cases": casos,
                           "fallback": casos[0]["model"]}}, RAIZ / "items/estandarte.json")
    print(len(folha), "desenhos do estandarte")
    if len(sys.argv) > 1:
        conferir(folha, Path(sys.argv[1]))


def conferir(folha, pasta):
    o = Image.new("RGB", (12 * 104, math.ceil(len(folha) / 12) * 104), (76, 112, 32))
    for n, im in enumerate(folha.values()):
        im = im.resize((96, 96), 0)
        o.paste(im, (n % 12 * 104 + 4, n // 12 * 104 + 4), im)
    o.save(pasta / "desenhos.png")


if __name__ == "__main__":
    sys.modules["gerar_estandarte"] = sys.modules["__main__"]  # os arquivos de estandartes/ importam daqui
    main()
