"""As nove plumas dos Mestres (ideia 19): o leque que coroa o estandarte verde do jogador.

A mesma pluma é desenhada em dois tamanhos, sempre na resolução final (nada é reduzido):
  arena: textures/item/plumas/<slug>.png (pintada) e palha_<i>.png (sem cor), 80×80, uma por pluma. O estandarte da Rinha é
         um item de exibição só; items/plumas.json escolhe, por marca, qual das duas aparece em cada lugar.
  livro: textures/gui/plumas/<slug>.png, palha_<i>.png, fio_<i>.png (o contorno dourado da escolhida) e estandarte.png,
         usados na fita "Plumas" do Galetário, e o ícone do Terreiro (12×12).
As plumas não se sobrepõem: cada uma perde o pedaço que a vizinha da frente cobre. Assim o relevo da arena não pisca.

Uso: python3 ferramentas/gerar_plumas.py
"""
import json
import math
from pathlib import Path

from PIL import Image

RAIZ = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/assets/galetocraft"
ORDEM = ["braseiro", "mare", "verdejar", "cascalho", "ventania", "faisca", "granizo", "penumbra", "terreiro"]
ELEMENTO = {"braseiro": "fogo", "mare": "agua", "verdejar": "planta", "cascalho": "terra", "ventania": "ar", "faisca": "eletrico",
            "granizo": "gelo", "penumbra": "escuridao", "terreiro": "terreiro"}
# quantas são, a do meio e quantos graus entre uma e outra (os mesmos números em LequeDePlumas.java e PaginaPlumas.java)
QUANTAS, MEIO, PASSO = len(ORDEM), len(ORDEM) // 2, 19


def hexa(c, a=255):
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (a,)


# contorno, sombra, cor, luz e haste de cada pluma
CORES = {
    "braseiro": ("4E1009", "A62A1B", "DB4A2C", "FF8A45", "FFD27A"),
    "mare": ("14305C", "28599E", "3F86D8", "7FBBFA", "D6ECFF"),
    "verdejar": ("173F16", "357A2E", "52A63F", "8FD466", "E2F5B4"),
    "cascalho": ("3F2613", "7D5328", "AC7840", "DBAC6B", "F4DDB0"),
    "ventania": ("3E6C72", "8DBFC4", "C3E6E7", "F0FFFF", "FFFFFF"),
    "faisca": ("6E4A0C", "C08E1C", "F2C62E", "FFEE8C", "FFFBD8"),
    "granizo": ("1E3F63", "6FA3CC", "A3D2F2", "DDF3FF", "FFFFFF"),
    "penumbra": ("1B1030", "3B2560", "5C3D92", "8E6CC9", "E0CDF7"),
    "terreiro": ("17130F", "2E2822", "443C34", "6B6055", "C9BEAE"),
    "palha": ("8C7443", "C4A970", "DFC994", "F1E2B8", "FAF1D6"),
}
# penas de carijó: faixas claras na pluma do Terreiro
CARIJO = ("D9CFBE", "F4ECDC")
TINTA, CREME = hexa("22150C"), hexa("FFF6E0")

# símbolos pequenos da arena: # = desenho
SIMBOLOS = {
    "fogo": ["...#...",
             "...##..",
             ".#.###.",
             ".#####.",
             "###.###",
             "##...##",
             ".#####."],
    "agua": ["...#...",
             "...#...",
             "..###..",
             ".#####.",
             "#######",
             "#.#####",
             ".#####."],
    "planta": [".....##",
               "..####.",
               ".####.#",
               "####.##",
               "###.##.",
               "#.###..",
               "#......"],
    "terra": ["...#...",
              "..###..",
              "..#.#..",
              ".##..#.",
              ".####.#",
              "#######",
              "#######"],
    "ar": ["...##..",
           ".....#.",
           "######.",
           ".......",
           "#######",
           "......#",
           "....##."],
    "eletrico": ["....##.",
                 "...##..",
                 "..##...",
                 ".######",
                 "...##..",
                 "..##...",
                 ".##...."],
    "gelo": ["...#...",
             "#..#..#",
             ".#.#.#.",
             "..###..",
             ".#.#.#.",
             "#..#..#",
             "...#..."],
    "escuridao": ["..###..",
                  ".##....",
                  "##...#.",
                  "##.....",
                  "##.....",
                  ".##...#",
                  "..####."],
    "terreiro": [".#.#.#.",
                 ".#####.",
                 "..####.",
                 "..#.###",
                 "..#####",
                 "..####.",
                 "...##.."],
}
# ícone do Terreiro, no mesmo tamanho dos ícones dos elementos (12×12): a crista e o bico de um galeto carijó
TERREIRO = (["...r..r.....",
             "..rrrrrr.r..",
             "..rrrrrrrr..",
             "...wwwwwr...",
             "..wwwwwww...",
             "..wwkwwwwyy.",
             "..wwwwwwwyyy",
             "..wwwwwwrr..",
             "..gwgwgwrr..",
             ".gwgwgwgr...",
             ".wgwgwgwg...",
             ".gwgwgwgw..."], {"r": "D8362A", "w": "F4ECDC", "g": "5A5048", "k": "22150C", "y": "F2B83C"})


def mapa(linhas, cores):
    im = Image.new("RGBA", (len(linhas[0]), len(linhas)), (0, 0, 0, 0))
    for y, l in enumerate(linhas):
        for x, ch in enumerate(l):
            if ch in cores:
                im.putpixel((x, y), hexa(cores[ch]))
    return im


class Leque:
    """Nove plumas abertas a partir de um nó, da esquerda para a direita, na ordem dos Mestres."""

    def __init__(self, larg, alt, no, comp, meia, passo, simbolo_em, fendas, raio_no=0):
        self.larg, self.alt, self.no, self.comp, self.meia, self.passo = larg, alt, no, comp, meia, passo
        self.simbolo_em, self.fendas, self.raio_no = simbolo_em, fendas, raio_no
        self.dono = {}
        # as do meio ficam na frente: quem vem depois na lista cobre
        for i in sorted(range(QUANTAS), key=lambda k: (-abs(k - MEIO), k)):
            for y in range(alt):
                for x in range(larg):
                    if self.dentro(i, x, y) and not self.no_no(x, y):
                        self.dono[x, y] = i

    def no_no(self, x, y):
        """Pixel coberto pelo nó dourado (só na arena; no livro ele faz parte do estandarte)."""
        return math.hypot(x + 0.5 - self.no[0], y + 0.5 - self.no[1]) <= self.raio_no and y <= self.no[1]

    def pintar_no(self):
        """O nó: meia-lua dourada de onde saem as plumas."""
        im = Image.new("RGBA", (self.larg, self.alt), (0, 0, 0, 0))
        for y in range(self.alt):
            for x in range(self.larg):
                if self.no_no(x, y):
                    d = math.hypot(x + 0.5 - self.no[0], y + 0.5 - self.no[1]) / self.raio_no
                    im.putpixel((x, y), hexa("5C3A0C" if d > 0.87 else "FFE79A" if d > 0.7 and x < self.no[0] + 1 else "D99A2C" if d > 0.45 else "A92B22"))
        return im

    def angulo(self, i):
        return math.radians((i - MEIO) * self.passo)

    def local(self, i, x, y):
        """Posição do pixel na pluma i: s ao longo da haste, u para o lado (negativo = lado da luz)."""
        a = self.angulo(i)
        dx, dy = x + 0.5 - self.no[0], self.no[1] - (y + 0.5)
        return dx * math.sin(a) + dy * math.cos(a), dx * math.cos(a) - dy * math.sin(a)

    def largura(self, s):
        """Meia largura da pluma na altura s: haste fina, corpo em gota e ponta redonda."""
        t = s / self.comp
        if t < 0 or t > 1:
            return -1
        haste = 0.075 * self.meia + 0.45
        if t < 0.2:
            return haste
        if t < 0.72:
            k = (t - 0.2) / 0.52
            k = k * k * (3 - 2 * k)
            return haste + (self.meia - haste) * k ** 0.72
        return self.meia * math.sqrt(max(0, 1 - ((t - 0.72) / 0.28) ** 2))

    def dentro(self, i, x, y):
        s, u = self.local(i, x, y)
        w = self.largura(s)
        if w < 0 or abs(u) > w:
            return False
        # fendas: as barbas que se soltam na beira, uma de cada lado
        for lado, em, fundo in self.fendas:
            if u * lado > w * fundo and abs((s - abs(u) * 0.75) - em * self.comp) < 0.55 + 0.02 * self.meia:
                return False
        return True

    def pintar(self, i, cor, simbolo=None):
        im = Image.new("RGBA", (self.larg, self.alt), (0, 0, 0, 0))
        contorno, sombra, base, luz, haste = (hexa(c) for c in CORES[cor])
        meu = {p for p, d in self.dono.items() if d == i}
        for x, y in meu:
            s, u = self.local(i, x, y)
            borda = any((x + dx, y + dy) not in meu for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            v = s - abs(u) * 0.75
            t = s / self.comp
            if t < 0.2:
                c = contorno if borda and self.meia > 9 and abs(u) > 0.9 else haste
            elif borda:
                c = contorno
            elif abs(u) < 0.62 and t < 0.93:
                c = haste
            else:
                risca = (v / max(3.0, self.meia * 0.34)) % 1 < 0.34
                lado = luz if u < 0 else base
                if cor == "terreiro":
                    faixa = int(v / max(3.0, self.meia * 0.42)) % 2 == 0
                    lado = hexa(CARIJO[1 if u < 0 else 0]) if faixa else (base if u < 0 else sombra)
                    risca = False
                if risca:
                    lado = base if u < 0 else sombra
                if u > self.largura(s) * 0.72:
                    lado = sombra if cor != "terreiro" or not risca else lado
                c = lado
            im.putpixel((x, y), c)
        if simbolo is not None:
            self.simbolo(im, i, simbolo)
        return im

    def centro(self, i):
        a, r = self.angulo(i), self.simbolo_em * self.comp
        return self.no[0] + math.sin(a) * r, self.no[1] - math.cos(a) * r

    def simbolo(self, im, i, sim):
        """O símbolo fica sempre em pé, numa conta de creme com contorno."""
        cx, cy = self.centro(i)
        x0, y0 = round(cx - sim.width / 2), round(cy - sim.height / 2)
        cx, cy = x0 + sim.width / 2, y0 + sim.height / 2
        r = sim.width / 2 + (1.6 if sim.width > 8 else 0)
        if sim.width > 8:
            for y in range(int(cy - r - 2), int(cy + r + 3)):
                for x in range(int(cx - r - 2), int(cx + r + 3)):
                    d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
                    if d <= r + 1.1 and self.dono.get((x, y)) == i:
                        im.putpixel((x, y), (hexa(CORES[ORDEM[i]][0]) if ORDEM[i] in ("ventania", "granizo") else CREME) if d <= r else TINTA)
            im.alpha_composite(sim, (x0, y0))
            return
        cheio = {(x, y) for x in range(sim.width) for y in range(sim.height) if sim.getpixel((x, y))[3]}
        for x, y in cheio:
            for dx in (-1, 0, 1):
                for dy in (-1, 0, 1):
                    if (x + dx, y + dy) not in cheio and (x0 + x + dx, y0 + y + dy) in self.dono:
                        im.putpixel((x0 + x + dx, y0 + y + dy), TINTA)
        im.alpha_composite(sim, (x0, y0))

    def fio(self, i, cor):
        """Contorno por fora da pluma i (a escolhida ou a que o mouse aponta)."""
        im = Image.new("RGBA", (self.larg, self.alt), (0, 0, 0, 0))
        meu = {p for p, d in self.dono.items() if d == i}
        for x, y in meu:
            for dx in (-1, 0, 1):
                for dy in (-1, 0, 1):
                    q = (x + dx, y + dy)
                    if q not in meu and 0 <= q[0] < self.larg and 0 <= q[1] < self.alt:
                        im.putpixel(q, cor)
        return im


def estandarte():
    """O pano do livro: travessa de madeira com ponteiras douradas, pano verde de escamas, barra dourada e o losango."""
    larg, alt, topo = 168, 172, 86
    im = Image.new("RGBA", (larg, alt), (0, 0, 0, 0))
    c = larg // 2
    madeira = [hexa(x) for x in ("2E1A0D", "6B4226", "8A5A34", "A8744A", "5A3620", "2E1A0D")]
    ouro = [hexa(x) for x in ("7A4E12", "C98A22", "F2BE4A", "FFE79A")]
    verde = [hexa(x) for x in ("173A20", "24542F", "2F6B3A", "3F8550", "57A268")]
    # pano: retângulo com três pontas embaixo
    x0, x1, y0, y1 = c - 47, c + 47, topo + 5, topo + 66
    def fim(x):
        k = abs(((x - x0) / (x1 - x0) * 3) % 1 - 0.5) * 2
        return y1 + 17 - 15 * k ** 1.2
    for x in range(x0, x1 + 1):
        for y in range(y0, int(fim(x)) + 1):
            d = min(x - x0, x1 - x, fim(x) - y)
            # escamas de pena: fileiras de meias-luas
            ly = (y - y0) // 7
            ex, ey = (x - c + (ly % 2) * 6) % 12 - 5.5, (y - y0) % 7
            arco = ex * ex / 30.0 + ey * ey / 40.0
            v = verde[2]
            if 0.86 < arco < 1.22:
                v = verde[1]
            elif arco < 0.36 and ey > 1:
                v = verde[3]
            sombra = (x - x0) % 31 < 2 or y < y0 + 3
            if sombra:
                v = verde[1]
            if d < 1:
                v = verde[0]
            elif d < 3.2:
                v = ouro[1] if d > 2.2 or d < 1.6 else ouro[3]
            im.putpixel((x, y), v)
    # losango dourado com a crista vermelha no miolo
    ly = topo + 38
    for y in range(ly - 21, ly + 22):
        for x in range(c - 21, c + 22):
            q = abs(x - c) + abs(y - ly)
            if q <= 20:
                v = hexa("5C3A0C") if q > 18.5 else ouro[3] if q > 16 and x + y < c + ly else ouro[1] if q > 16 else ouro[0] if q > 14.5 else \
                    hexa("7E1D18") if q > 13 else hexa("A92B22")
                im.putpixel((x, y), v)
    galo = mapa(TERREIRO[0], {**TERREIRO[1], "r": "FFC23D"})
    galo = galo.resize((24, 24), 0).resize((12, 12), 0)
    im.alpha_composite(galo, (c - 6, ly - 6))
    # travessa
    for x in range(c - 60, c + 61):
        for k, cor in enumerate(madeira):
            im.putpixel((x, topo + k), cor)
        if (x * 7 + 3) % 23 < 2:
            im.putpixel((x, topo + 2), madeira[1])
    for lado in (-1, 1):
        for y in range(-5, 6):
            for x in range(-5, 6):
                d = math.hypot(x, y)
                if d <= 5.2:
                    v = ouro[0] if d > 4.2 else ouro[3] if x + y < -3 else ouro[2] if x + y < 1 else ouro[1]
                    im.putpixel((c + lado * 64 + x, topo + 2 + y), v)
        for k in range(6):  # cordão que prende o pano
            for w in range(4):
                im.putpixel((c + lado * (40 - w), topo + k), ouro[2] if (k + w) % 3 else ouro[0])
    # o nó do leque: meia-lua dourada de onde saem as plumas
    for y in range(topo - 11, topo + 3):
        for x in range(c - 15, c + 16):
            d = math.hypot((x - c) / 15.0, (y - topo - 2) / 13.0)
            if d <= 1:
                v = hexa("5C3A0C") if d > 0.92 else ouro[3] if d > 0.8 and x < c + 4 else ouro[1] if d > 0.62 else ouro[0] if d > 0.52 else hexa("A92B22")
                im.putpixel((x, y), v)
    return im


def gravar(im, caminho):
    caminho.parent.mkdir(parents=True, exist_ok=True)
    im.save(caminho)


def gravar_json(dados, caminho):
    caminho.parent.mkdir(parents=True, exist_ok=True)
    caminho.write_text(json.dumps(dados, ensure_ascii=False, indent="\t") + "\n", encoding="utf-8")


def main():
    # ---- arena
    arena = Leque(80, 80, (40, 62), 40.5, 5.7, PASSO, 0.76, (), 7.6)
    itens = RAIZ / "textures/item/plumas"
    gravar(arena.pintar_no(), itens / "no.png")
    gravar_json({"parent": "minecraft:item/generated", "textures": {"layer0": "galetocraft:item/plumas/no"}}, RAIZ / "models/item/plumas/no.json")
    modelos = [{"type": "minecraft:model", "model": "galetocraft:item/plumas/no"}]
    for i, slug in enumerate(ORDEM):
        sim = mapa(SIMBOLOS[ELEMENTO[slug]], {"#": "FFF6E0"})
        gravar(arena.pintar(i, slug, sim), itens / f"{slug}.png")
        gravar(arena.pintar(i, "palha"), itens / f"palha_{i}.png")
        for nome in (slug, f"palha_{i}"):
            gravar_json({"parent": "minecraft:item/generated", "textures": {"layer0": f"galetocraft:item/plumas/{nome}"}},
                        RAIZ / f"models/item/plumas/{nome}.json")
        modelos.append({"type": "minecraft:condition", "property": "minecraft:custom_model_data", "index": i,
                        "on_true": {"type": "minecraft:model", "model": f"galetocraft:item/plumas/{slug}"},
                        "on_false": {"type": "minecraft:model", "model": f"galetocraft:item/plumas/palha_{i}"}})
    gravar_json({"model": {"type": "minecraft:composite", "models": modelos}}, RAIZ / "items/plumas.json")

    # ---- livro
    livro = Leque(168, 92, (84, 91), 86, 11.6, PASSO, 0.77, ((-1, 0.36, 0.45), (1, 0.52, 0.55)))
    gui = RAIZ / "textures/gui/plumas"
    icones = RAIZ / "textures/gui/sprites/galetario"
    gravar(mapa(*TERREIRO), icones / "terreiro.png")
    for i, slug in enumerate(ORDEM):
        sim = Image.open(icones / f"{ELEMENTO[slug]}.png").convert("RGBA")
        gravar(livro.pintar(i, slug, sim), gui / f"{slug}.png")
        gravar(livro.pintar(i, "palha"), gui / f"palha_{i}.png")
        gravar(livro.fio(i, hexa("FFC23D")), gui / f"fio_{i}.png")
    gravar(estandarte(), gui / "estandarte.png")
    print("plumas: arena e livro prontos")


if __name__ == "__main__":
    main()
