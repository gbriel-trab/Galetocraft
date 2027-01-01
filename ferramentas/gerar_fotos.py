"""As figuras das fotos: todos os galetos em várias poses, tirados dos modelos e dos movimentos aprovados, e a gente que aparece com eles.

O jogo junta uma figura destas com um fundo (ferramentas/gerar_fundos.py) e desenha a foto de novo sempre que alguém abre o álbum.

Saída, em textures/gui/foto: galeto/<espécie>.png (as poses lado a lado), galeto/<espécie>_luz.png (o que nele acende), gente.png,
enfeites.png, frente/<nome>.png (o que cobre a foto inteira) e figuras.json (onde está cada uma e onde é o pé dela). Os modelos só são lidos.
Uso: python3 ferramentas/gerar_fotos.py [galetos] [gente] [enfeites]      (sem nada, tudo)
     python3 ferramentas/gerar_fotos.py --so espécie,espécie                (só as destas; as outras ficam como estão)
     python3 ferramentas/gerar_fotos.py --ver FOLHA.png [espécie ...] [--poses a,b] [--instantes 0.1,0.3,0.5]
"""
import json
import math
import sys
from multiprocessing import Pool
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from pintura3d import RECURSOS, Camera, Cena, alturas, animar_geo, cor, iluminar, mistura, modelo, render_geo

DADOS = RECURSOS.parents[1] / "galetocraft_dados"
SAIDA = RECURSOS / "textures/gui/foto"
VEZES = 4
#: o galeto menor e o maior, de pé, em pontos da foto (ela tem 120 de altura)
PEQUENO, GRANDE = 60, 88
#: de que altura (em blocos) são esses dois. Quem passa disto sai um pouco maior, e as fotos dos outros não mudam quando chega um gigante
BAIXINHO, ALTAO = 1.1, 3.5
#: cada pose: o clipe de baixo, o que soma por cima dele (ou None) e o instante de cada um, em fração da duração
POSES = {
    "parado": ("idle", None, 0.0, 0),
    "olhando": ("idle", "olhar", 0.0, 0.2),
    "cantando": ("idle", "cantar", 0.0, 0.42),
    "exibindo": ("idle", "exibir", 0.0, 0.38),
    "dancando": ("dancar", None, 0.3, 0),
    "correndo": ("corrida", None, 0.25, 0),
    "andando": ("walk", None, 0.25, 0),
    "voando": ("voo", None, 0.1, 0),
    "brigando": ("briga", None, 0.25, 0),
    "ciscando": ("idle", "ciscar", 0.0, 0.62),
    "bocejando": ("idle", "bocejar", 0.0, 0.5),
    "deitado": ("deitado", None, 0.0, 0),
    "dormindo": ("dormir", None, 0.2, 0),
    "trabalhando": ("idle", "trabalho", 0.0, 0.5),
}


def nomes_dos_clipes(id_):
    arq = RECURSOS / f"geckolib/animations/entity/{id_}.animation.json"
    return {nome.split(".", 2)[2]: (arq, nome, float(d.get("animation_length", 4))) for nome, d in json.loads(arq.read_text(encoding="utf-8-sig"))["animations"].items()}


def talento(id_):
    """O trabalho que cada um faz melhor (o primeiro da lista dele)."""
    t = json.loads((DADOS / "talentos.json").read_text(encoding="utf-8"))["talentos"][id_]
    return max(t, key=t.get)


def pose(id_, qual, instante=None):
    """Os ossos da pose: o clipe de baixo mais o que soma, como o jogo faz."""
    clipes = nomes_dos_clipes(id_)
    baixo, cima, t0, t1 = POSES[qual]
    if baixo not in clipes:
        baixo = {"voo": "esvoacar", "corrida": "walk"}[baixo]
    if cima == "trabalho":
        cima = "trabalho_" + talento(id_)
    if instante is not None:
        t0, t1 = (t0, instante) if cima else (instante, 0)

    def ler(nome, t):
        arq, inteiro, dura = clipes[nome]
        return animar_geo.pose(arq, inteiro, t * dura)[0]
    ossos = {k: dict(v) for k, v in ler(baixo, t0).items()}
    if cima and cima in clipes:
        for osso, canais in ler(cima, t1).items():
            meu = ossos.setdefault(osso, {})
            for canal, v in canais.items():
                antes = meu.get(canal, [1.0 if canal == "scale" else 0.0] * 3)
                meu[canal] = [a * b if canal == "scale" else a + b for a, b in zip(antes, v)]
    return ossos


class Estudio(Cena):
    def posto(self, geo, pele, brilho, ossos, escala, giro):
        M = np.diag([-1.0, 1, 1]) @ render_geo.rot(0, giro, 0)
        dono = len(self.nomes)
        self.nomes.append("quem posa")
        for pts, uv, n in render_geo.faces_do_modelo(geo, ossos):
            p = [M @ (q * escala) for q in pts]
            self.face(p[0], p[1] - p[0], p[2] - p[0], M @ n, (pele, brilho), uv, (1, 1, 1), 0, dono, 0)
        return dono


def escala_de(id_):
    """Unidades do modelo → pontos da foto, e a altura do chão dele: o tamanho de cada espécie de pé."""
    pts = np.array([p for f, _, _ in render_geo.faces_do_modelo(modelo(id_)[0], pose(id_, "parado")) for p in f])
    baixo, cima = pts[:, 1].min(), pts[:, 1].max()
    h = alturas()
    menor, maior = BAIXINHO, ALTAO
    pontos = PEQUENO + (GRANDE - PEQUENO) * math.log(h[id_] / menor) / math.log(maior / menor)
    return pontos / (cima - baixo), baixo


LUZ = dict(sol=(-0.55, 0.75, -0.62), cor_sol=(0.72, 0.68, 0.60), ceu=(0.60, 0.62, 0.66), chao=(0.40, 0.38, 0.36), frente=0.14, brilho=0.0)


def figura(id_, qual, instante=None, giro=35):
    """(cor RGBA, luz RGBA, meio x, pé y) de um galeto numa pose, em pontos da foto. "cara" é ele de perto, da cintura para cima."""
    escala, _ = escala_de(id_)
    if qual == "cara":
        ela = cabeca(modelo(id_)[0], pose(id_, "brigando"), 26)
        if ela and ela[3]:
            return cara_de_cabeca_baixa(id_, escala, *ela[:3])
        perto = escala * 1.75
        cor_, luz, meio, pe = retrato(*modelo(id_), pose(id_, "brigando"), min(perto, 104 / ela[2]) if ela else perto, 26)
        alto, largo = min(pe, 113), 156
        x0 = int(max(0, min(cor_.shape[1] - largo, meio - largo / 2))) if cor_.shape[1] > largo else 0
        return cor_[:int(alto), x0:x0 + largo], luz[:int(alto), x0:x0 + largo], meio - x0, alto
    return retrato(*modelo(id_), pose(id_, qual, instante), escala, giro)


def cabeca(geo, ossos, giro):
    """(meio, alto, altura, fica abaixo do topo do corpo?) da cabeça, a partir do chão, em unidades do modelo; None para quem é só cabeça."""
    M = np.diag([-1.0, 1, 1]) @ render_geo.rot(0, giro, 0)
    molde = geo["minecraft:geometry"][0]
    pais = {b["name"]: b.get("parent") for b in molde["bones"]}

    def na_cabeca(b):
        while b and b != "cabeca":
            b = pais.get(b)
        return bool(b)
    so_ela = {**geo, "minecraft:geometry": [dict(molde, bones=[b if na_cabeca(b["name"]) else {k: v for k, v in b.items() if k != "cubes"} for b in molde["bones"]])]}
    todo, ela = (np.array([M @ p for f, _, _ in render_geo.faces_do_modelo(g, ossos) for p in f]) for g in (geo, so_ela))
    chao, topo = todo[:, 1].min(), todo[:, 1].max()
    if not len(ela):  # o rosto é o corpo inteiro (Polvocó, Baiacó, Medusíria)
        return None
    return (ela[:, 0].min() + ela[:, 0].max()) / 2, ela[:, 1].max() - chao, np.ptp(ela[:, 1]), topo - ela[:, 1].max() > 0.16 * (topo - chao)


def cara_de_cabeca_baixa(id_, escala, meio, topo, altura):
    """De perto, mas em volta da cabeça dele: quem anda deitado a tem na frente do corpo, e não em cima."""
    e = max(escala * 1.75, 64 / altura)
    cor_, luz, mx, pe = retrato(*modelo(id_), pose(id_, "brigando"), e, 26)
    largo, alto = min(156, cor_.shape[1]), 113
    y0 = int(max(0, min(pe - topo * e - 24, pe - alto)))
    x0 = int(max(0, min(cor_.shape[1] - largo, mx + meio * e - largo / 2)))
    fim = int(min(pe, y0 + alto))
    return cor_[y0:fim, x0:x0 + largo], luz[y0:fim, x0:x0 + largo], mx - x0, fim - y0


def retrato(geo, pele, brilho, ossos, escala, giro):
    """Alguém de corpo inteiro com o contorno escuro, sem fundo."""
    M = np.diag([-1.0, 1, 1]) @ render_geo.rot(0, giro, 0)
    pts = np.array([M @ (p * escala) for f, _, _ in render_geo.faces_do_modelo(geo, ossos) for p in f])
    chao = pts[:, 1].min()
    lado = max(np.abs(pts[:, 0]).max(), 20) * 1.12 + 6
    alto = pts[:, 1].max() - chao
    larg, alt = 2 * int(lado), int(alto * 1.14 + 14)
    longe = 520.0
    c = Estudio()
    c.posto(geo, pele, brilho, ossos, escala, giro)
    meio = chao + alt / 2 - 8
    cam = Camera((0, meio + 60, -longe), (0, meio, 0), 2 * math.degrees(math.atan(alt / 2 / longe)), larg * VEZES, alt * VEZES)
    im, g, _ = iluminar(c, cam, dict(LUZ, centro=(0, chao + alto / 2, 0), raio=max(lado, alto) * 1.1), np.zeros(3, np.float32))
    v = VEZES

    def reduz(a, peso):
        w = peso.reshape(alt, v, larg, v).sum((1, 3))
        return (a * peso[..., None]).reshape(alt, v, larg, v, 3).sum((1, 3)) / np.maximum(w, 1e-6)[..., None], w / (v * v)
    dentro = (g["dono"] > 0).astype(np.float32)
    p, cobre = reduz(im.clip(0, 1.3), dentro)
    b, _ = reduz(g["brilho"], dentro)
    cheio = cobre >= 0.5
    lum = (p @ np.array((0.3, 0.59, 0.11)))[..., None]
    p = ((lum + (p - lum) * 1.12 - 0.42) * 1.08 + 0.42).clip(0, 1)
    volta = np.zeros_like(cheio)
    for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
        volta |= np.roll(cheio, (dy, dx), (0, 1))
    volta &= ~cheio
    p = np.where(volta[..., None], cor("#2a140c"), p)
    a = cheio | volta
    forca = b.max(-1) * cheio
    luz = np.dstack([b / np.maximum(forca, 1e-6)[..., None], forca * (forca > 0.12)])
    ys, xs = np.nonzero(a)
    x0, x1, y0, y1 = xs.min(), xs.max() + 1, ys.min(), ys.max() + 1
    rgba = np.dstack([p, a.astype(np.float32)])

    def fim(q):
        return (q[y0:y1, x0:x1].clip(0, 1) * 255).round().astype(np.uint8)
    return fim(rgba), fim(luz), larg / 2 - x0, cam.onde((0, chao, 0))[1] / v - y0


def _uma(q):
    return q, figura(*q[:3], **q[3])


def folha(saida, ids, poses, instantes):
    fila = [(i, p, t, {}) for i in ids for p in poses for t in instantes]
    with Pool(4) as pool:
        feitas = [f for _, f in pool.map(_uma, fila, chunksize=2)]
    cols = len(poses) * len(instantes)
    L, A = 132, 112
    im = Image.new("RGB", (cols * L, len(ids) * A), "#9ab7a0")
    for k, (rgba, luz, mx, py) in enumerate(feitas):
        f = Image.fromarray(rgba, "RGBA")
        im.paste(f, (int(k % cols * L + L / 2 - mx), int(k // cols * A + A - 6 - py)), f)
    im.save(saida)


# ---------------------------------------------------------------- as folhas

def arrumar(figuras, largo=512):
    """Põe as figuras em prateleiras: {nome: (x, y)} e o tamanho da folha."""
    x = y = alto = 0
    onde = {}
    for nome, (w, h) in sorted(figuras.items(), key=lambda q: -q[1][1]):
        if x + w > largo:
            x, y, alto = 0, y + alto + 1, 0
        onde[nome] = (x, y)
        x, alto = x + w + 1, max(alto, h)
    return onde, (largo, y + alto)


def poucas_tintas(rgba, tintas):
    """Folha de poucas cores com o vazio transparente."""
    cheio = rgba[..., 3] > 0
    linha = Image.fromarray(rgba[cheio][:, :3][None])
    q = linha.quantize(tintas, method=Image.Quantize.MEDIANCUT, kmeans=2, dither=Image.Dither.NONE)
    p = np.zeros(cheio.shape, np.uint8)
    p[cheio] = np.asarray(q)[0] + 1
    im = Image.fromarray(p, "P")
    im.putpalette([0, 0, 0] + q.getpalette()[:tintas * 3])
    return im


def gravar(im, nome, **k):
    arq = SAIDA / (nome + ".png")
    arq.parent.mkdir(parents=True, exist_ok=True)
    im.save(arq, optimize=True, **k)


def folha_de(figuras, nome, tintas, luz=None):
    """Grava a folha destas figuras {nome: (cor, luz, meio, pé)} e devolve onde está cada uma."""
    onde, (w, h) = arrumar({n: f[0].shape[1::-1] for n, f in figuras.items()})
    a, b = np.zeros((h, w, 4), np.uint8), np.zeros((h, w, 4), np.uint8)
    lugar = {}
    for n, (c, l, meio, pe) in figuras.items():
        x, y = onde[n]
        a[y:y + c.shape[0], x:x + c.shape[1]] = c
        b[y:y + c.shape[0], x:x + c.shape[1]] = l
        lugar[n] = [x, y, c.shape[1], c.shape[0], round(meio), round(pe)]
    gravar(poucas_tintas(a, tintas), nome, transparency=0)
    if luz:
        gravar(Image.fromarray(b).quantize(32, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE), nome + "_luz")
    return lugar


def galetos(ids=None):
    ids, fila = ids or list(alturas()), []
    for i in ids:
        fila += [(i, p, None, {}) for p in (*POSES, "cara")]
    prontas = {i: {} for i in ids}
    with Pool(4) as pool:
        for q, f in pool.imap_unordered(_uma, fila, chunksize=3):
            prontas[q[0]][q[1]] = f
    return {i: folha_de({p: prontas[i][p] for p in (*POSES, "cara")}, "galeto/" + i, 95, True) for i in ids}


#: a gente que aparece ao lado: a mão estendida para o galeto e a cabeça um pouco baixa, olhando para ele
JUNTO = {"right_arm": {"rotation": [-30, 0, 4]}, "left_arm": {"rotation": [-10, 0, -8]}, "head": {"rotation": [7, -10, 3]}}


TODOS = {}


def _pessoa(nome):
    k = TODOS[nome]
    pele = np.asarray(k.img.convert("RGBA")).astype(np.float32) / 255
    return nome, retrato(k.geo(), pele, np.zeros((*pele.shape[:2], 3), np.float32), JUNTO, 2.45, 28)


def gente():
    import gente_do_povo
    import roupeiro
    from gerar_copa import gente_toda
    TODOS.update(gente_toda())  # antes de dividir o trabalho: cada processo já nasce com a lista
    for povo in sorted({n.rsplit("_", 1)[0] for n in TODOS} - {"morador"}):
        TODOS.update((p.nome, p) for p in roupeiro.aprendizes(povo))
    TODOS.update((f"{oficio}_{v}", gente_do_povo.POVO[oficio](v)) for oficio in gente_do_povo.POVO if oficio != "morador" for v in range(2))
    with Pool(4) as pool:
        return folha_de(dict(pool.map(_pessoa, TODOS, chunksize=4)), "gente", 250)


# ---------------------------------------------------------------- os enfeites: desenhos pequenos e o que cobre a foto inteira

LETRAS = {".": None, "k": "#2a140c", "w": "#fff6e2", "s": "#e2cfa8", "o": "#ffc23d", "O": "#c98a1e", "y": "#ffe99a", "b": "#bfe6f2", "B": "#6fb4d8"}
ENFEITES = {
    "nota": ("..kkk....", "..kwwkk..", "..kwkwwk.", "..kwk.kwk", "..kwk.kwk", "..kwk..k.", ".kkwk....", "kwwwk....", "kwwsk....", "kwssk....", ".kkk....."),
    "notas": ("...kkkkkkkk", "...kwwwwwwk", "...kwkkkkwk", "...kwk..kwk", "...kwk..kwk", ".kkwk.kkwk.", "kwwwkkwwwk.", "kwwskkwwsk.", "kwsskkwssk.", ".kkk..kkk.."),
    "z": ("kkkkkkk", "kwwwwwk", "kkkkwwk", ".kkwwk.", "kkwwkk.", "kwwkkkk", "kwwwwwk", "kkkkkkk"),
    "Z": ("kkkkkkkkkk", "kwwwwwwwwk", "kwwwwwwwwk", "kkkkkwwwkk", "...kwwwkk.", "..kwwwkk..", ".kwwwkk...", "kwwwkkkkkk", "kwwwwwwwwk", "kssssssssk", "kkkkkkkkkk"),
    "brilho": ("..o..", ".oyo.", "oywyo", ".oyo.", "..o.."),
    "faisca": (".o.", "oyo", ".o."),
    "lasca": (".kk", "kok", "kk."),
    "lascas": ("kkk..", "kooO.", "kkOOk", "..kk."),
    "gota": ("..k..", ".kbk.", ".kbk.", "kbwbk", "kbbBk", "kBBBk", ".kkk."),
}


def letras(linhas):
    a = np.zeros((len(linhas), max(map(len, linhas)), 4), np.uint8)
    for y, l in enumerate(linhas):
        for x, q in enumerate(l):
            if LETRAS[q]:
                a[y, x] = (*(int(v * 255 + 0.5) for v in cor(LETRAS[q])), 255)
    return a


def chuva(r):
    a = np.zeros((120, 160, 4), np.uint8)
    for _ in range(120):
        x, y, n = r.integers(-20, 165), r.integers(-10, 116), r.integers(5, 12)
        for k in range(n):
            px, py = x + k // 3, y + n - k
            if 0 <= px < 160 and 0 <= py < 120:
                a[py, px] = (214, 236, 248, 90 + 90 * (k < n / 2))
    for _ in range(34):  # os pingos que espirram no chão
        x, y = r.integers(2, 157), r.integers(96, 118)
        for dx, dy in ((-2, 0), (-1, 1), (0, 1), (1, 1), (2, 0)):
            a[y + dy, x + dx] = (226, 243, 252, 190)
    return a


def neve(r):
    a = np.zeros((120, 160, 4), np.uint8)
    for _ in range(170):
        x, y, t = r.integers(0, 159), r.integers(0, 119), r.random()
        a[y, x] = (255, 255, 255, 235 if t > 0.4 else 150)
        if t > 0.72:
            a[y, x + 1] = a[y + 1, x] = a[y + 1, x + 1] = (255, 255, 255, 235)
    return a


def lua_cheia():
    """A lua grande atrás de quem canta, com a claridade em volta. Fica por cima da lua pequena dos fundos de noite."""
    Y, X = np.mgrid[0:120, 0:160]
    d = np.hypot(X - 120, Y - 21)
    a = np.zeros((120, 160, 4), np.float32)
    a[..., :3] = cor("#cfe0ff") * 255
    a[..., 3] = 150 * np.exp(-np.maximum(d - 27, 0) / 15) * (d > 27)
    disco = d <= 27
    tom = np.broadcast_to(cor("#fdf4d2"), (120, 160, 3)).copy()
    for cx, cy, r_, k in ((110, 15, 7, 0.90), (129, 28, 9, 0.92), (125, 9, 4, 0.90), (113, 34, 5, 0.91), (136, 15, 3, 0.9)):
        tom[np.hypot(X - cx, Y - cy) < r_] *= k
    tom[(d > 24.5) & disco] *= 0.94
    a[disco, :3], a[disco, 3] = tom[disco] * 255, 255
    return a.round().astype(np.uint8)


def poleiro():
    """O pau do poleiro na frente, com os dois esteios: quem dorme fica em cima dele."""
    a = np.zeros((120, 160, 4), np.uint8)
    r = np.random.default_rng(8)

    def tabua(x0, x1, y0, y1, deitada):
        for y in range(y0, y1):
            for x in range(x0, x1):
                t = (y - y0) / (y1 - y0 - 1) if deitada else (x - x0) / (x1 - x0 - 1)
                c = cor("#8a5a30") * (1.28 - 0.62 * t) * r.uniform(0.94, 1.05)
                if (x if deitada else y) % 23 == 7:
                    c = c * 0.82
                borda = y in (y0, y1 - 1) if deitada else x in (x0, x1 - 1)
                a[y, x] = (*((cor("#2a140c") if borda else c).clip(0, 1) * 255).astype(int), 255)
    tabua(18, 29, 94, 120, False)
    tabua(131, 142, 94, 120, False)
    tabua(0, 160, 90, 101, True)
    return a


def enfeites():
    figuras = {n: letras(l) for n, l in ENFEITES.items()}
    onde, (w, h) = arrumar({n: f.shape[1::-1] for n, f in figuras.items()}, 64)
    a = np.zeros((h, w, 4), np.uint8)
    for n, f in figuras.items():
        a[onde[n][1]:onde[n][1] + f.shape[0], onde[n][0]:onde[n][0] + f.shape[1]] = f
    gravar(Image.fromarray(a), "enfeites")
    r = np.random.default_rng(3)
    for nome, f in (("chuva", chuva(r)), ("neve", neve(r)), ("lua", lua_cheia()), ("poleiro", poleiro())):
        gravar(Image.fromarray(f), "frente/" + nome)
    return {n: [*onde[n], *f.shape[1::-1], f.shape[1] // 2, f.shape[0]] for n, f in figuras.items()}


def main():
    a = sys.argv[1:]

    def tira(nome, padrao=None):
        if nome not in a:
            return padrao
        i = a.index(nome)
        v = a[i + 1]
        del a[i:i + 2]
        return v
    ver, poses, so = tira("--ver"), tira("--poses"), tira("--so")
    instantes = [float(t) for t in tira("--instantes", "").split(",") if t] or [None]
    if ver:
        return folha(ver, a or list(alturas()), poses.split(",") if poses else [*POSES, "cara"], instantes)
    arq = SAIDA / "figuras.json"
    indice = json.loads(arq.read_text(encoding="utf-8")) if arq.exists() else {}
    for f in (galetos, gente, enfeites):
        if so and f is galetos:
            novos = galetos(so.split(","))
            indice["galetos"] = {i: novos.get(i) or indice["galetos"][i] for i in alturas()}
        elif not so and (not a or f.__name__ in a):
            indice[f.__name__] = f()
    arq.write_text("{\n" + ",\n".join(f'"{k}": ' + "{\n" + ",\n".join(f'  "{n}": {json.dumps(v)}' for n, v in d.items()) + "\n}" for k, d in indice.items()) + "\n}\n",
                   encoding="utf-8")
    print({k: len(v) for k, v in indice.items()})


if __name__ == "__main__":
    main()
