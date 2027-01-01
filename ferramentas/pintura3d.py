"""Um estúdio 3D pequeno para pintar quadros: põe os modelos aprovados e um cenário de cubos no mesmo lugar, com luz de verdade.

Só lê os modelos (geckolib/models/entity) e as peles; nunca escreve neles. Depende de numpy e Pillow.

- Mundo em blocos: x para a direita do quadro, y para cima, z para dentro do quadro (longe da câmera).
- Toda face é um paralelogramo (canto, lado 1, lado 2); a câmera em perspectiva resolve cada pixel como um raio, sem deformar a pele.
- Luz: um sol (com sombra projetada), a claridade do céu e do chão, lampiões (luz de ponto) e o brilho próprio das peles (_glowmask).

Quem usa: ferramentas/gerar_quadros.py.
"""
import json
import math
import re
import sys
from functools import lru_cache
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import animar_geo
import render_geo

RAIZ = Path(__file__).resolve().parent.parent
RECURSOS = RAIZ / "galetocraft/src/main/resources/assets/galetocraft"
ENTIDADES = RAIZ / "galetocraft/src/main/java/br/galetocraft/registro/ModEntidades.java"


# ---------------------------------------------------------------- contas de imagem

def borrar(a, r):
    """Desfoque suave (três passadas de caixa), com a borda repetida."""
    r = int(round(r))
    if r < 1:
        return a
    a = a.astype(np.float32)
    for _ in range(3):
        for eixo in (0, 1):
            largura = [(0, 0)] * a.ndim
            largura[eixo] = (r + 1, r)
            c = np.cumsum(np.pad(a, largura, mode="edge"), axis=eixo, dtype=np.float64)
            n = a.shape[eixo]
            alto = [slice(None)] * a.ndim
            baixo = list(alto)
            alto[eixo], baixo[eixo] = slice(2 * r + 1, 2 * r + 1 + n), slice(0, n)
            a = ((c[tuple(alto)] - c[tuple(baixo)]) / (2 * r + 1)).astype(np.float32)
    return a


def mistura(a, b, t):
    t = np.asarray(t, np.float32)
    if t.ndim and t.ndim < np.ndim(a):
        t = t[..., None]
    return a * (1 - t) + b * t


def cor(h):
    """'#rrggbb' em 0 a 1."""
    h = h.lstrip("#")
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], np.float32) / 255


def suave(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


# ---------------------------------------------------------------- as faces

class Cena:
    """Tudo o que está no quadro. {@code dono} é o número de quem é a face: 0 = cenário, 1 em diante = cada galeto."""

    def __init__(self):
        self.faces = []  # (canto, lado1, lado2, normal, pele, uv, cor, brilho, dono, materia)
        self.nomes = [None]

    def face(self, o, e1, e2, n, pele=None, uv=None, c=(1, 1, 1), brilho=0.0, dono=0, materia=0):
        self.faces.append((np.asarray(o, np.float64), np.asarray(e1, np.float64), np.asarray(e2, np.float64),
                           np.asarray(n, np.float64), pele, uv, np.asarray(c, np.float32), brilho, dono, materia))

    def caixa(self, centro, tam, c, giro=(0, 0, 0), brilho=0.0, dono=0, materia=0, graos=0, forca=0.12, sorte=None, lados=None):
        """Um cubo de cor lisa ou com grãos (pixels de tom variado, {@code graos} por bloco). {@code lados}: cor de cada face."""
        M = render_geo.rot(*giro)
        centro, t = np.asarray(centro, float), np.asarray(tam, float) / 2
        for eixo in range(3):
            for s in (-1, 1):
                n = np.zeros(3)
                n[eixo] = s
                a, b = [k for k in range(3) if k != eixo]
                e1, e2 = np.zeros(3), np.zeros(3)
                e1[a], e2[b] = 2 * t[a], 2 * t[b]
                o = n * t[eixo] - e1 / 2 - e2 / 2
                nome = {(0, -1): "esq", (0, 1): "dir", (1, 1): "cima", (1, -1): "baixo", (2, -1): "frente", (2, 1): "tras"}[eixo, s]
                cc = (lados or {}).get(nome, c)
                pele = uv = None
                if graos:
                    r = sorte or np.random.default_rng(7)
                    w, h = max(1, round(2 * t[a] * graos)), max(1, round(2 * t[b] * graos))
                    m = 1 + (r.random((h, w)) - 0.5) * 2 * forca
                    pele = np.dstack([np.clip(np.asarray(cc)[k] * m, 0, 1) for k in range(3)] + [np.ones((h, w))]).astype(np.float32)
                    pele, uv, cc = (pele, None), (0, 0, w, h), (1, 1, 1)
                self.face(M @ o + centro, M @ e1, M @ e2, M @ n, pele, uv, cc, brilho, dono, materia)

    def voxels(self, cheio, cores, canto, lado, dono=0, materia=0, brilho=0.0):
        """Uma escultura de cubinhos: {@code cheio}[x, y, z] e a cor de cada um; só as faces de fora entram."""
        g = np.pad(cheio, 1)
        canto = np.asarray(canto, float)
        for eixo in range(3):
            for s in (-1, 1):
                n = np.zeros(3)
                n[eixo] = s
                fora = g & ~np.roll(g, -s, axis=eixo)
                a, b = [k for k in range(3) if k != eixo]
                e1, e2 = np.zeros(3), np.zeros(3)
                e1[a] = e2[b] = lado
                if eixo == 2 and s == 1:
                    continue  # costas: a câmera nunca vê
                for p in np.argwhere(fora[1:-1, 1:-1, 1:-1]):
                    o = canto + p * lado
                    if s == 1:
                        o = o + n * lado
                    self.face(o, e1, e2, n, None, None, cores[tuple(p)], brilho, dono, materia)

    def galeto(self, id_, x, y, z, giro=35, clipe="idle", t=0.0, tamanho=1.0, tomba=(0, 0), esconder=()):
        """Um galeto do jogo no lugar (x, y, z), na altura que ele tem no mundo vezes {@code tamanho}.

        {@code giro} 0 = de frente; positivo vira para a direita do quadro. {@code tomba} = (para trás, de lado), em graus.
        """
        geo, pele, brilho = modelo(id_)
        faces = render_geo.faces_do_modelo(geo, pose(id_, clipe, t), esconder)
        parado = np.array([p for pts, _, _ in render_geo.faces_do_modelo(geo, pose(id_, "idle", 0)) for p in pts])
        escala = alturas()[id_] / (parado[:, 1].max() - parado[:, 1].min()) * tamanho
        chao = parado[:, 1].min()
        # do modelo (rosto em -z, x invertido) para o quadro: a frente olha para a câmera e x cresce para a direita
        M = np.diag([-1.0, 1, 1]) @ render_geo.rot(tomba[0], 0, tomba[1]) @ render_geo.rot(0, giro, 0)
        dono = len(self.nomes)
        self.nomes.append(id_)
        base = np.array([x, y, z], float)
        for pts, (u1, v1, u2, v2), n in faces:
            p = [M @ ((q - (0, chao, 0)) * escala) + base for q in pts]
            self.face(p[0], p[1] - p[0], p[2] - p[0], M @ n, (pele, brilho), (u1, v1, u2, v2), (1, 1, 1), 0, dono, 0)
        return dono

    # ------------------------------------------------------------ o raio de cada pixel

    def riscar(self, olho, M, foco, larg, alt, meio, so_fundura=False, espelho=None):
        """Para cada pixel, a face mais perto. {@code M}: linhas = direita, cima, para dentro, no mundo."""
        fund = np.full((alt, larg), np.inf, np.float32)
        s = {"z": fund}
        if not so_fundura:
            s.update(cor=np.zeros((alt, larg, 3), np.float32), n=np.zeros((alt, larg, 3), np.float32),
                     brilho=np.zeros((alt, larg, 3), np.float32), dono=np.full((alt, larg), -1, np.int16),
                     materia=np.zeros((alt, larg), np.int8))
        for o, e1, e2, n, pele, uv, c, luz, dono, materia in self.faces:
            if espelho is not None:
                if materia == AGUA:
                    continue
                o, e1, e2, n = (o * (1, -1, 1) + (0, 2 * espelho, 0), e1 * (1, -1, 1), e2 * (1, -1, 1), n * (1, -1, 1))
            O, A, B = M @ (o - olho), M @ e1, M @ e2
            cantos = np.array([O, O + A, O + B, O + A + B])
            if cantos[:, 2].min() < 0.05:
                continue
            px = meio[0] + foco * cantos[:, 0] / cantos[:, 2]
            py = meio[1] - foco * cantos[:, 1] / cantos[:, 2]
            x0, x1 = max(int(px.min()), 0), min(int(math.ceil(px.max())), larg - 1)
            y0, y1 = max(int(py.min()), 0), min(int(math.ceil(py.max())), alt - 1)
            if x1 < x0 or y1 < y0:
                continue
            N = np.cross(A, B)
            on = O @ N
            if abs(on) < 1e-12:
                continue
            dx = ((np.arange(x0, x1 + 1) + 0.5 - meio[0]) / foco)[None, :]
            dy = (-(np.arange(y0, y1 + 1) + 0.5 - meio[1]) / foco)[:, None]
            dn = dx * N[0] + dy * N[1] + N[2]
            dn = np.where(np.abs(dn) < 1e-12, 1e-12, dn)
            z = on / dn
            ka, kb = np.cross(B, N), np.cross(N, A)
            ka, kb = ka / (A @ ka), kb / (B @ kb)
            u = z * (dx * ka[0] + dy * ka[1] + ka[2]) - O @ ka
            v = z * (dx * kb[0] + dy * kb[1] + kb[2]) - O @ kb
            pedaco = fund[y0:y1 + 1, x0:x1 + 1]
            ok = (u >= 0) & (u <= 1) & (v >= 0) & (v <= 1) & (z > 0.05) & (z < pedaco - 1e-4)
            if not ok.any():
                continue
            if pele is not None:
                tex, acesa = pele
                u1, v1, u2, v2 = uv
                th, tw = tex.shape[:2]
                tu = np.clip(np.floor(u1 + u * (u2 - u1)), min(u1, u2), max(u1, u2) - 1).astype(int).clip(0, tw - 1)
                tv = np.clip(np.floor(v1 + v * (v2 - v1)), min(v1, v2), max(v1, v2) - 1).astype(int).clip(0, th - 1)
                ok &= tex[tv, tu, 3] > 0.05
                if not ok.any():
                    continue
            pedaco[ok] = z[ok]
            if so_fundura:
                continue
            if pele is not None:
                s["cor"][y0:y1 + 1, x0:x1 + 1][ok] = tex[tv[ok], tu[ok], :3] * c
                s["brilho"][y0:y1 + 1, x0:x1 + 1][ok] = 0 if acesa is None else acesa[tv[ok], tu[ok]]
            else:
                s["cor"][y0:y1 + 1, x0:x1 + 1][ok] = c
                s["brilho"][y0:y1 + 1, x0:x1 + 1][ok] = c * luz
            nn = n / (np.linalg.norm(n) + 1e-9)
            if on * (N @ (M @ nn)) > 0:
                nn = -nn  # o verso de um plano também recebe luz
            s["n"][y0:y1 + 1, x0:x1 + 1][ok] = nn
            s["dono"][y0:y1 + 1, x0:x1 + 1][ok] = dono
            s["materia"][y0:y1 + 1, x0:x1 + 1][ok] = materia
        return s


AGUA = 1


@lru_cache(None)
def modelo(id_):
    geo = json.loads((RECURSOS / f"geckolib/models/entity/{id_}.geo.json").read_text(encoding="utf-8-sig"))
    pele = np.asarray(Image.open(RECURSOS / f"textures/entity/{id_}.png").convert("RGBA")).astype(np.float32) / 255
    brilho = RECURSOS / f"textures/entity/{id_}_glowmask.png"
    if not brilho.exists():  # nem todo galeto tem pedaço que acende
        return geo, pele, np.zeros((*pele.shape[:2], 3), np.float32)
    acesa = Image.open(brilho).convert("RGBA").resize((pele.shape[1], pele.shape[0]), Image.NEAREST)
    acesa = np.asarray(acesa).astype(np.float32) / 255
    return geo, pele, acesa[..., :3] * acesa[..., 3:]


@lru_cache(None)
def alturas():
    """A altura de cada galeto no jogo, em blocos (a da caixa dele)."""
    achados = re.findall(r'galo\("(\w+)",\s*[\d.]+f,\s*([\d.]+)f', ENTIDADES.read_text(encoding="utf-8"))
    return {n: float(a) for n, a in achados}


@lru_cache(None)
def pose(id_, clipe, t):
    arq = RECURSOS / f"geckolib/animations/entity/{id_}.animation.json"
    if f"animation.{id_}.{clipe}" in json.loads(arq.read_text(encoding="utf-8-sig"))["animations"]:
        return animar_geo.pose(arq, f"animation.{id_}.{clipe}", t)[0]
    raise SystemExit(f"{id_} não tem o clipe {clipe}")


# ---------------------------------------------------------------- a câmera e a luz

class Camera:
    def __init__(self, olho, alvo, abertura, larg, alt, sobe=0.0):
        """{@code abertura}: graus na vertical. {@code sobe}: desloca o horizonte no quadro sem inclinar (fração da altura)."""
        self.olho = np.asarray(olho, float)
        d = np.asarray(alvo, float) - self.olho
        d /= np.linalg.norm(d)
        dir_ = np.cross((0, 1, 0), d)
        dir_ /= np.linalg.norm(dir_)
        self.M = np.array([dir_, np.cross(d, dir_), d])
        self.larg, self.alt = larg, alt
        self.foco = alt / 2 / math.tan(math.radians(abertura) / 2)
        self.meio = (larg / 2, alt * (0.5 + sobe))

    def raios(self):
        x = (np.arange(self.larg) + 0.5 - self.meio[0]) / self.foco
        y = -(np.arange(self.alt) + 0.5 - self.meio[1]) / self.foco
        X, Y = np.meshgrid(x, y)
        return np.dstack([X, Y, np.ones_like(X)]) @ self.M

    def onde(self, p):
        """Onde o ponto do mundo cai no quadro (pixel)."""
        q = self.M @ (np.asarray(p, float) - self.olho)
        return self.meio[0] + self.foco * q[0] / q[2], self.meio[1] - self.foco * q[1] / q[2]


def sombra(cena, sol, centro, raio, lado=1400):
    """O mapa de sombra: o que o sol vê, de muito longe."""
    longe = 400.0
    cam = Camera(np.asarray(centro) + np.asarray(sol) * longe, centro, 10, lado, lado)
    cam.foco = lado / 2 / raio * longe
    return cam, cena.riscar(cam.olho, cam.M, cam.foco, lado, lado, cam.meio, so_fundura=True)["z"]


def iluminar(cena, cam, luz, fundo, espelho=None):
    """Pinta a cena. {@code luz}: sol (direção), cor_sol, ceu, chao, lampioes [(x, y, z, cor, alcance)], centro, raio, nevoa (cor, começo, fim)."""
    g = cena.riscar(cam.olho, cam.M, cam.foco, cam.larg, cam.alt, cam.meio, espelho=espelho)
    vale = np.isfinite(g["z"])
    raios = cam.raios().astype(np.float32)
    z = np.where(vale, g["z"], 0)
    P = cam.olho.astype(np.float32) + raios * z[..., None]
    n = g["n"]
    sol = np.asarray(luz["sol"], float)
    sol /= np.linalg.norm(sol)
    if espelho is not None:
        P = P * (1, -1, 1) + (0, 2 * espelho, 0)
        n = n * (1, -1, 1)
    if "_sombra" not in luz:
        luz["_sombra"] = sombra(cena, sol, luz["centro"], luz["raio"])
    sc, sz = luz["_sombra"]
    q = (P + n * 0.07 - sc.olho) @ sc.M.T
    qx, qy = sc.meio[0] + sc.foco * q[..., 0] / q[..., 2], sc.meio[1] - sc.foco * q[..., 1] / q[..., 2]
    claro = np.zeros(vale.shape, np.float32)
    passo = luz.get("maciez", 1.6)
    voltas = [(a, b) for a in (-1.5, -0.5, 0.5, 1.5) for b in (-1.5, -0.5, 0.5, 1.5)]
    for a, b in voltas:
        ix = (qx + a * passo).astype(int)
        iy = (qy + b * passo).astype(int)
        dentro = (ix >= 0) & (iy >= 0) & (ix < sc.larg) & (iy < sc.alt)
        fundura = sz[iy.clip(0, sc.alt - 1), ix.clip(0, sc.larg - 1)]
        claro += np.where(dentro, q[..., 2] < fundura + 0.045, True)
    claro /= len(voltas)
    direto = np.clip(n @ sol, 0, 1) * claro
    alto = (n[..., 1] * 0.5 + 0.5)
    # canto escuro: onde a vizinhança está mais perto da câmera, chega menos claridade
    zz = np.where(vale, g["z"], np.nanmax(np.where(vale, g["z"], np.nan)) if vale.any() else 1).astype(np.float32)
    oc = np.ones_like(zz)
    for r, f in ((cam.alt / 130, 0.5), (cam.alt / 40, 0.5)):
        oc -= f * np.clip((zz - borrar(zz, r)) / (r * 2.2 * zz / cam.foco + 0.05), 0, 1) * 0.55
    c = g["cor"]
    amb = mistura(np.broadcast_to(np.asarray(luz["chao"], np.float32), c.shape), np.asarray(luz["ceu"], np.float32), alto)
    total = amb * oc[..., None] + direto[..., None] * np.asarray(luz["cor_sol"], np.float32)
    # um rebatedor ao lado da câmera, para o rosto de quem está de chapéu ou de topete não sumir na sombra
    total += (np.clip(-n[..., 2], 0, 1) * luz.get("frente", 0.16) * oc)[..., None] * (g["dono"] > 0)[..., None]
    for (lx, ly, lz, lc, alcance) in luz.get("lampioes", ()):
        L = np.array([lx, ly, lz], np.float32) - P
        dist = np.sqrt((L ** 2).sum(-1)) + 1e-5
        total += ((np.clip((n * L).sum(-1) / dist, 0, 1) * 0.75 + 0.25) / (1 + (dist / alcance) ** 2) * oc)[..., None] * np.asarray(lc, np.float32)
    if "contra" in luz:  # a beirada acesa de quem está contra a luz
        d, cc = luz["contra"]
        d = np.asarray(d, float) / np.linalg.norm(d)
        olhar = -raios / np.linalg.norm(raios, axis=-1, keepdims=True)
        beira = np.clip(1 - np.abs((n * olhar).sum(-1)), 0, 1) ** 2 * np.clip(n @ d + 0.25, 0, 1)
        total += beira[..., None] * np.asarray(cc, np.float32)
    saida = c * total + g["brilho"] * luz.get("brilho", 0.8)
    if "nevoa" in luz:
        nc, n0, n1, nm = luz["nevoa"]
        saida = mistura(saida, np.asarray(nc, np.float32), suave(n0, n1, z) * nm * (g["dono"] <= 0))
    im = np.where(vale[..., None], saida, fundo)
    return im, g, P
