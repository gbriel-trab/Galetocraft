"""Ateliê de gente: monta e pinta as pessoas do mod (Mestres, povo das vilas) com corpo, roupa e adereços em volume.

Cada pessoa é um {@link Boneco}: ossos, caixas e a folha de textura nascem juntos, e o lugar de cada caixa na folha é
achado sozinho. O modelo sai no formato Bedrock (.geo.json), que abre no Blockbench e que o jogo lê em
client/gente/CorpoDeGente. A escala é a do Minecraft: 1 pixel de textura = 1 unidade do modelo, sem exceção.

Medidas: x cresce para a ESQUERDA da pessoa (o braço direito fica em x negativo), y para cima com o chão em 0, e o rosto
olha para -z. Um jogador tem 32 de altura. As faces têm nome de gente: frente, tras, direita, esquerda (da pessoa), cima, baixo.
Em todas, (0, 0) é o canto de cima à esquerda de quem olha a face de fora.

Uso: ver ferramentas/gente_mestres.py. Conferir sem abrir o jogo: {@link Boneco#ver}.
"""
import json
import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import render_geo

RAIZ = Path(__file__).resolve().parent.parent
RECURSOS = RAIZ / "galetocraft/src/main/resources/assets/galetocraft"
LADOS = ("direita", "frente", "esquerda", "tras")
FACES = (*LADOS, "cima", "baixo")


# ---------------------------------------------------------------- cor

def rgb(c):
    if isinstance(c, str):
        c = c.lstrip("#")
        return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))
    return tuple(c[:3])


def tom(cor, k):
    """Clareia (k > 0) puxando para a luz quente ou escurece (k < 0) puxando para a sombra fria e mais viva, nunca para o cinza."""
    r, g, b = rgb(cor)
    if k >= 0:
        alvo, f = (255, 244, 214), k
        return tuple(round(c + (a - c) * f) for c, a in zip((r, g, b), alvo))
    f = -k
    m = max(r, g, b, 1)
    fria = (r * 0.42 + 6, g * 0.34 + 2, b * 0.52 + 14)
    viva = tuple(v * (0.55 + 0.45 * v / m) for v in fria)
    return tuple(round(max(0, min(255, c + (a - c) * f))) for c, a in zip((r, g, b), viva))


def mistura(a, b, k):
    a, b = rgb(a), rgb(b)
    return tuple(round(x + (y - x) * k) for x, y in zip(a, b))


# ---------------------------------------------------------------- materiais: quanto cada pixel clareia ou escurece

def _pano(x, y, w, h, r):
    dobra = 0.05 * math.sin((x + 0.5) / max(w, 1) * math.pi * max(1, w // 4) * 2 + r.fase) if w > 4 else 0
    return dobra + r.uniform(-0.03, 0.03)


def _linho(x, y, w, h, r):
    return (0.03 if (x + y) % 2 else -0.03) + r.uniform(-0.02, 0.02)


def _couro(x, y, w, h, r):
    gasto = 0.10 if x in (0, w - 1) or y in (0, h - 1) else 0
    return gasto * 0.6 + r.uniform(-0.07, 0.05)


def _metal(x, y, w, h, r):
    v = (y + 0.5) / max(h, 1)
    brilho = 0.34 * math.exp(-((v - 0.2) / 0.13) ** 2) + 0.12 * math.exp(-((v - 0.78) / 0.12) ** 2)
    return brilho - 0.16 * v + r.uniform(-0.03, 0.03)


def _pedra(x, y, w, h, r):
    return r.choice((-0.16, -0.08, 0, 0, 0.06, 0.12)) + r.uniform(-0.03, 0.03)


def _madeira(x, y, w, h, r):
    veio = (-0.10, 0.02, 0.06, -0.03, 0.0)[(x * 3 + r.fase_i) % 5]
    return veio + r.uniform(-0.04, 0.04)


def _palha(x, y, w, h, r):
    return (0.07 if (x // 2 + y) % 2 else -0.05) + r.uniform(-0.04, 0.04)


def _cabelo(x, y, w, h, r):
    return (0.08, -0.05, 0.02, -0.09)[(x + r.fase_i) % 4] + r.uniform(-0.03, 0.03)


def _pena(x, y, w, h, r):
    meio = abs(x - (w - 1) / 2)
    return (0.10 if meio < 0.6 else 0) + (0.05 if (y + int(meio)) % 3 == 0 else -0.03) + r.uniform(-0.02, 0.02)


def _pele(x, y, w, h, r):
    return r.uniform(-0.018, 0.018)


def _liso(x, y, w, h, r):
    return 0.0


MATERIAIS = {"pano": (_pano, .11, .05), "linho": (_linho, .10, .04), "couro": (_couro, .12, .0), "metal": (_metal, .0, .05), "pedra": (_pedra, .10, .08),
             "madeira": (_madeira, .06, .06), "palha": (_palha, .08, .04), "cabelo": (_cabelo, .16, .06), "pena": (_pena, .12, .05), "pele": (_pele, .07, .04),
             "liso": (_liso, .0, .0)}


# ---------------------------------------------------------------- caixa

class Caixa:
    """Uma caixa do corpo e o pedaço dela na folha."""

    def __init__(self, boneco, u, v, tam, sorte):
        self.b, self.u, self.v, self.tam = boneco, u, v, tuple(tam)
        self.r = random.Random(sorte)
        self.r.fase, self.r.fase_i = self.r.uniform(0, 6.28), self.r.randrange(20)

    def face(self, lado):
        """(x, y, largura, altura) da face na folha."""
        w, h, d = self.tam
        u, v = self.u, self.v
        return {"cima": (u + d, v, w, d), "baixo": (u + d + w, v, w, d), "direita": (u, v + d, d, h), "frente": (u + d, v + d, w, h),
                "esquerda": (u + d + w, v + d, d, h), "tras": (u + 2 * d + w, v + d, w, h)}[lado]

    def medida(self, lado):
        return self.face(lado)[2:]

    @staticmethod
    def _lados(onde):
        return {"tudo": FACES, "lados": LADOS, "volta": LADOS}.get(onde, (onde,) if isinstance(onde, str) else onde)

    def ponto(self, lado, x, y, cor, brilha=False):
        """Um pixel. {@code cor} None apaga (vira buraco). Fora da face, não faz nada. {@code brilha}: aceso no escuro."""
        fx, fy, w, h = self.face(lado)
        if x < 0:
            x += w
        if y < 0:
            y += h
        if 0 <= x < w and 0 <= y < h:
            self.b.px[fx + x, fy + y] = (*rgb(cor), 255) if cor is not None else (0, 0, 0, 0)
            self.b.luz[fx + x, fy + y] = (*rgb(cor), 255) if brilha and cor is not None else (0, 0, 0, 0)
        return self

    def cor(self, lado, x, y):
        fx, fy, w, h = self.face(lado)
        return self.b.px[fx + x % w, fy + y % h]

    def pintar(self, cor, material="pano", onde="tudo", x0=0, y0=0, x1=99, y1=99, k=0.0, brilha=False):
        """Preenche um pedaço (limites incluídos) com a cor, o jeito do material, luz de cima e as quinas mais escuras.

        Com {@code onde} = "tudo", a faixa y0..y1 vale para os quatro lados; o tampo e o fundo só entram se ela encosta neles.
        """
        grao, volume, borda = MATERIAIS[material]
        alto = self.tam[1]
        for lado in self._lados(onde):
            w, h = self.medida(lado)
            deitada = lado in ("cima", "baixo")
            if deitada and onde == "tudo" and (lado == "cima" and y0 > 0 or lado == "baixo" and y1 < alto - 1):
                continue
            ya, yb, xa, xb = (0, h - 1, 0, w - 1) if deitada and onde == "tudo" else (max(0, y0), min(h - 1, y1), max(0, x0), min(w - 1, x1))
            fundo = {"cima": 0.07, "baixo": -0.30, "tras": -0.04, "direita": -0.03, "esquerda": -0.03}.get(lado, 0.0)
            for y in range(ya, yb + 1):
                for x in range(xa, xb + 1):
                    t = fundo + k + grao(x, y, w, h, self.r)
                    if not deitada:
                        t += volume * (0.5 - y / max(1, h - 1))
                        if w > 2 and x in (0, w - 1):
                            t -= borda
                    self.ponto(lado, x, y, tom(cor, max(-0.95, min(0.9, t))), brilha)
        return self

    def linha(self, y, cor, onde="volta", k=0.0, brilha=False, passo=1, fase=0):
        """Uma linha em volta da caixa (y negativo conta de baixo). {@code passo} 2 = pontilhada, como uma costura."""
        conta = 0
        for lado in self._lados(onde):
            w, h = self.medida(lado)
            for x in range(w):
                if (conta + fase) % passo == 0:
                    self.ponto(lado, x, y, tom(cor, k + self.r.uniform(-0.02, 0.02)), brilha)
                conta += 1
        return self

    def coluna(self, lado, x, cor, y0=0, y1=99, k=0.0, brilha=False):
        for y in range(y0, min(y1, self.medida(lado)[1] - 1) + 1):
            self.ponto(lado, x, y, tom(cor, k + self.r.uniform(-0.02, 0.02)), brilha)
        return self

    def desenho(self, lado, x, y, linhas, paleta, brilha=""):
        """Carimba um desenho de letras: ponto = não mexe, '_' = apaga, letra = cor da paleta. {@code brilha}: letras acesas."""
        for j, l in enumerate(linhas):
            for i, c in enumerate(l):
                if c == "_":
                    self.ponto(lado, x + i, y + j, None)
                elif c != ".":
                    self.ponto(lado, x + i, y + j, paleta[c], c in brilha)
        return self

    def escurecer(self, lado, x0, y0, x1, y1, k):
        """Sombra (k < 0) ou luz (k > 0) por cima do que já está pintado: dobra da roupa, sombra do chapéu, gola."""
        w, h = self.medida(lado)
        for y in range(max(0, y0), min(h - 1, y1) + 1):
            for x in range(max(0, x0), min(w - 1, x1) + 1):
                c = self.cor(lado, x, y)
                if c[3]:
                    fx, fy, _, _ = self.face(lado)
                    self.b.px[fx + x, fy + y] = (*tom(c, k), 255)
        return self

    def franja(self, lado, cor=None, sorte=0, minimo=0, maximo=2, onde="baixo"):
        """Barra desfiada: apaga de {@code minimo} a {@code maximo} pixels do fim de cada coluna."""
        r = random.Random(sorte)
        w, h = self.medida(lado)
        for x in range(w):
            for y in range(r.randint(minimo, maximo)):
                self.ponto(lado, x, (h - 1 - y) if onde == "baixo" else y, None)
        return self


# ---------------------------------------------------------------- pessoa

class Boneco:
    """Uma pessoa inteira: {@code osso}, {@code caixa} e depois {@code salvar}."""

    def __init__(self, nome, folha=128):
        self.nome, self.lado = nome, folha
        self.img, self.lum = (Image.new("RGBA", (folha, folha), (0, 0, 0, 0)) for _ in range(2))
        self.px, self.luz = self.img.load(), self.lum.load()
        self.ossos, self.caixas, self.balancos = {}, {}, {}
        self.livres = np.ones((folha, folha), bool)

    def osso(self, nome, pai=None, pivo=(0, 0, 0), giro=(0, 0, 0)):
        o = {"name": nome, "pivot": list(pivo), "cubes": []}
        if pai:
            o["parent"] = pai
        if any(giro):
            o["rotation"] = list(giro)
        self.ossos[nome] = o
        return nome

    def _lugar(self, w, h):
        """O primeiro buraco livre da folha, de cima para baixo."""
        cheio = np.pad(np.cumsum(np.cumsum(~self.livres, 0), 1), ((1, 0), (1, 0)))
        L = self.lado
        if w > L or h > L:
            raise ValueError(f"{self.nome}: caixa maior que a folha")
        soma = cheio[h:, w:] - cheio[:-h, w:] - cheio[h:, :-w] + cheio[:-h, :-w]
        livres = np.argwhere(soma == 0)
        if not len(livres):
            raise ValueError(f"{self.nome}: a folha de {L} encheu (faltou lugar para {w}x{h})")
        v, u = livres[0]
        self.livres[v:v + h, u:u + w] = False
        return int(u), int(v)

    def caixa(self, osso, origem, tam, nome=None, inflar=0.0, giro=None, pivo=None, igual=None, espelho=False):
        """Uma caixa de tamanho inteiro no osso. {@code origem}: o canto menor (direita da pessoa, baixo, frente).

        {@code igual}: outra {@link Caixa} do mesmo tamanho cuja pintura esta repete (com {@code espelho}, virada).
        """
        w, h, d = tam
        assert all(float(t).is_integer() for t in tam), "caixa de tamanho quebrado"
        c = igual or Caixa(self, *self._lugar(2 * (w + d), h + d), tam, f"{self.nome}.{nome or len(self.caixas)}")
        cubo = {"origin": list(origem), "size": list(tam), "uv": [c.u, c.v]}
        if inflar:
            cubo["inflate"] = inflar
        if giro:
            cubo["rotation"], cubo["pivot"] = list(giro), list(pivo or [o + t / 2 for o, t in zip(origem, tam)])
        if espelho:
            cubo["mirror"] = True
        self.ossos[osso]["cubes"].append(cubo)
        self.caixas[nome or f"_{len(self.caixas)}"] = c
        return c

    def balanca(self, osso, eixo="x", quanto=3.0, ritmo=0.06, fase=0.0, passo=0.0, vento=0.0):
        """O osso se mexe sozinho: vai e volta {@code quanto} graus; {@code passo}: quanto o andar levanta; {@code vento}: rajadas."""
        self.balancos.setdefault(osso, []).append({"eixo": eixo, "quanto": quanto, "ritmo": ritmo, "fase": fase, "passo": passo, "vento": vento})

    # ---- o corpo ----

    def corpo(self, fino=False, tronco=(8, 12, 4), braco=None, perna=(4, 12, 4), cabeca=(8, 8, 8), ombro=22):
        """Os seis ossos que o jogo anima (os nomes não mudam) e as caixas de pele. Devolve as caixas: cabeca, corpo, bd, be, pd, pe.

        Quem é largo ou fino muda as medidas aqui; o eixo do ombro acompanha o tronco.
        """
        tw, th, td = tronco
        bw, bh, bd = braco or ((3 if fino else 4), 12, 4)
        pw, ph, pd = perna
        cw, ch, cd = cabeca
        topo = ph + th
        self.osso("head", pivo=(0, topo, 0)), self.osso("hat", "head", (0, topo, 0)), self.osso("body", pivo=(0, topo, 0))
        eixo = tw / 2 + 1
        self.osso("right_arm", pivo=(-eixo, topo - 2, 0)), self.osso("left_arm", pivo=(eixo, topo - 2, 0))
        self.osso("right_leg", pivo=(-pw / 2 + 0.1, ph, 0)), self.osso("left_leg", pivo=(pw / 2 - 0.1, ph, 0))
        self.topo = topo
        return {"cabeca": self.caixa("head", (-cw / 2, topo, -cd / 2), cabeca, "cabeca"), "corpo": self.caixa("body", (-tw / 2, ph, -td / 2), tronco, "corpo"),
                "bd": self.caixa("right_arm", (-tw / 2 - bw, topo - bh, -bd / 2), (bw, bh, bd), "bd"), "be": self.caixa("left_arm", (tw / 2, topo - bh, -bd / 2), (bw, bh, bd), "be"),
                "pd": self.caixa("right_leg", (-pw, 0, -pd / 2), perna, "pd"), "pe": self.caixa("left_leg", (0, 0, -pd / 2), perna, "pe")}

    # ---- saída ----

    def geo(self):
        self._finas()
        ossos = []
        for o in self.ossos.values():
            o = dict(o)
            if not o["cubes"]:
                del o["cubes"]
            ossos.append(o)
        g = {"description": {"identifier": f"geometry.{self.nome}", "texture_width": self.lado, "texture_height": self.lado, "visible_bounds_width": 4,
                             "visible_bounds_height": 4, "visible_bounds_offset": [0, 1.5, 0]}, "bones": ossos}
        tudo = {"format_version": "1.12.0", "minecraft:geometry": [g], **({"balanca": self.balancos} if self.balancos else {})}
        # até onde ela vai, com crista, chapéu e galhos, em blocos: as telas e o balão de fala usam para caber
        g["description"]["visible_bounds_height"] = round(max(p[1] for pontos, _, _ in render_geo.faces_do_modelo(tudo) for p in pontos) / 16, 2)
        return tudo

    def _finas(self):
        """Caixa sem grossura (pena, pipa, pano): as duas faces ficam no mesmo lugar, então a de trás é o espelho da de frente."""
        for c in self.caixas.values():
            for (de, para), grossura in ((("frente", "tras"), c.tam[2]), (("direita", "esquerda"), c.tam[0])):
                if grossura:
                    continue
                (x0, y0, w, h), (x1, y1, _, _) = c.face(de), c.face(para)
                for folha in (self.img, self.lum):
                    folha.paste(folha.crop((x0, y0, x0 + w, y0 + h)).transpose(Image.FLIP_LEFT_RIGHT), (x1, y1))

    def salvar(self, pasta="mestre"):
        """gente/<pasta>/<nome>.geo.json e textures/entity/<pasta>/<nome>.png (mais _brilho.png quando algo fica aceso no escuro)."""
        g, t = RECURSOS / "gente" / pasta, RECURSOS / "textures/entity" / pasta
        g.mkdir(parents=True, exist_ok=True), t.mkdir(parents=True, exist_ok=True)
        (g / f"{self.nome}.geo.json").write_text(json.dumps(self.geo(), separators=(",", ":")) + "\n", encoding="utf-8")
        self.img.save(t / f"{self.nome}.png", optimize=True)
        brilho = t / f"{self.nome}_brilho.png"
        if self.lum.getbbox():
            self.lum.save(brilho, optimize=True)
        elif brilho.exists():
            brilho.unlink()
        return self

    def vista(self, yaw=0, pitch=0, escala=8, pose=None, fundo=(150, 176, 140), so=None):
        """Uma foto do boneco. {@code pose}: {osso: {"rotation": [x, y, z]}} em graus, como no jogo. {@code so}: só estes ossos (e os de baixo)."""
        geo = self.geo()
        if so:
            fica = set(so)
            for o in geo["minecraft:geometry"][0]["bones"]:
                if o.get("parent") in fica:
                    fica.add(o["name"])
                if o["name"] not in fica:
                    o.pop("cubes", None)
        faces = render_geo.faces_do_modelo(geo, pose or {})
        return render_geo.desenhar(faces, np.asarray(self.img).astype(np.float32), yaw, pitch, escala, fundo)

    def ver(self, saida, escala=7, pose=None):
        """Folha de conferência: frente, 3/4 dos dois lados, lado, costas e o rosto de perto."""
        braco = {"right_arm": {"rotation": [0, 0, 6]}, "left_arm": {"rotation": [0, 0, -6]}}
        ims = [self.vista(y, p, escala, {**braco, **(pose or {})}) for y, p in ((0, 0), (32, -14), (-32, -14), (90, 0), (180, 0))]
        ims.append(self.vista(18, -6, escala * 2, so=("head", "hat")))
        W, H = sum(i.width for i in ims), max(i.height for i in ims)
        f = Image.new("RGB", (W, H), (150, 176, 140))
        x = 0
        for i in ims:
            f.paste(i, (x, H - i.height)), None
            x += i.width
        f.save(saida)
        return f


# ---------------------------------------------------------------- rosto

def rosto(c, pele, olho="#3A2416", sobrancelha="#2A1A12", boca=None, idade=0, bochecha=None, bravo=0, olhar=4, moca=False, cilio=None):
    """Rosto de duas cores por olho (branco e íris), como nos galistas aprovados. {@code c}: a caixa da cabeça (8 de largura).

    {@code bravo}: 1 junta as sobrancelhas; -1 levanta. {@code idade}: 1 ou 2 marca as rugas. {@code olhar}: a altura dos olhos.
    {@code moca}: boca pequena, cílio marcado e nada de sombra debaixo dos olhos. {@code cilio}: a cor dele; sem ela, é a do olho,
    que serve para os escuros (em olho claro o cílio ficaria azul ou verde, como pintura).
    """
    c.pintar(pele, "pele")
    f = lambda x, y, k: c.ponto("frente", x, y, k)
    y = olhar
    branco = tom("#F0E9DC", -0.05)
    for fora, dentro in ((1, 2), (6, 5)):
        f(fora, y, branco), f(dentro, y, olho)
        f(fora, y - 1, tom(sobrancelha, 0.05 if bravo < 1 else -0.05)), f(dentro, y - 1, mistura(sobrancelha, pele, 0.10 if bravo > 0 else 0.45))
        if moca:
            f(fora, y - 1, tom(cilio or olho, -0.55)), f(dentro, y - 1, tom(cilio or olho, -0.45)), f(fora, y - 2, mistura(sobrancelha, pele, 0.35)), f(dentro, y - 2, mistura(sobrancelha, pele, 0.55))
        else:
            f(fora, y + 1, tom(pele, -0.10)), f(dentro, y + 1, tom(pele, -0.06))
        if bravo > 0:
            f(dentro, y, mistura(olho, sobrancelha, 0.35))
    f(3, y, tom(pele, 0.10)), f(4, y, tom(pele, 0.06))
    f(3, y + 1, tom(pele, 0.02 if moca else -0.12)), f(4, y + 1, tom(pele, -0.12 if moca else -0.20))
    boca = boca or mistura(tom(pele, -0.45), "#8A3A34", 0.4)
    f(3, y + 2, boca), f(4, y + 2, boca)
    if not moca:
        f(2, y + 2, mistura(boca, pele, 0.45)), f(5, y + 2, mistura(boca, pele, 0.45))
    if bochecha:
        f(1, y + 1, mistura(pele, bochecha, 0.6)), f(6, y + 1, mistura(pele, bochecha, 0.6))
    for x in range(8):
        c.ponto("frente", x, 7, tom(pele, -0.16 if x in (0, 7) else -0.07))
    if idade:
        f(0, y, tom(pele, -0.18)), f(7, y, tom(pele, -0.18)), f(2, y + 1, tom(pele, -0.20)), f(5, y + 1, tom(pele, -0.20))
        if idade > 1:
            f(3, 1, tom(pele, -0.12)), f(4, 2, tom(pele, -0.12)), f(1, y + 2, tom(pele, -0.16)), f(6, y + 2, tom(pele, -0.16))
    for lado, x in (("direita", 5), ("esquerda", 2)):  # orelha
        c.ponto(lado, x, 4, tom(pele, 0.08)), c.ponto(lado, x, 5, tom(pele, -0.18)), c.ponto(lado, x - 1 if lado == "esquerda" else x + 1, 4, tom(pele, -0.15))
    return c
