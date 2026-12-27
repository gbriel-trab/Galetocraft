"""Os fundos das fotos: a terra de cada povo, com as casas de verdade dele, e as terras do mato, de dia, no pôr do sol e de noite.

As construções saem das peças das vilas (ferramentas/vilas/estilos), cada bloco com uma tinta só; o céu, o chão, as árvores e a luz são do
estúdio dos quadros (ferramentas/pintura3d.py). Depois tudo vira pintura, como os quadros das alas.

Saída: textures/gui/foto/fundo/<nome>_<dia|tarde|noite>.png (160×120).
Uso: python3 ferramentas/gerar_fundos.py [nome ...] [--ver FOLHA.png]   (com --ver só monta a folha)
"""
import importlib
import sys
from functools import lru_cache
from multiprocessing import Pool
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gerar_quadros as Q
from gerar_quadros import (AGAVE, CAPIM, FLORZINHA, SAMAMBAIA, Ceu, agua, canteiro, chao, copa, coqueiro, mandacaru, mato, nuvem, pedra, pilar, pilha,
                           planta, refletir, tex_madeira, tronco)
from pintura3d import RECURSOS, Camera, Cena, cor, iluminar, mistura, render_geo, suave

LARG, ALT = 160, 120
VEZES = Q.VEZES
SAIDA = RECURSOS / "textures/gui/foto/fundo"
HORAS = ("dia", "tarde", "noite")


# ---------------------------------------------------------------- a casa de verdade, com uma tinta por bloco

@lru_cache(None)
def media(tex, u0, v0, u1, v1):
    """A tinta média deste pedaço da textura, e quanto dele é furo."""
    from vilas import desenho as D
    if not isinstance(tex, str):
        return np.asarray(tex, np.float32)[:3] / 255, 1.0
    t = D.textura(tex).astype(np.float32)
    h, w = t.shape[:2]
    a = t[int(min(v0, v1) * h):max(int(np.ceil(max(v0, v1) * h)), int(min(v0, v1) * h) + 1), int(min(u0, u1) * w):max(int(np.ceil(max(u0, u1) * w)), int(min(u0, u1) * w) + 1)]
    if not a.size:
        a = t
    peso = a[..., 3:] / 255
    cheio = float(peso.mean())
    return (a[..., :3] * peso).sum((0, 1)) / max(peso.sum(), 1e-6) / 255, cheio


def _blocos(p, solo):
    from vilas.kit import DO_LUGAR
    p.fechar()
    chao_ = ("minecraft:" + solo, {"snowy": "false"} if solo == "grass_block" else {})
    return {k: chao_ if v[0] == "minecraft:" + DO_LUGAR else (v[0], v[1]) for k, v in p.b.items() if v[0] != "minecraft:air"}


def casa(cena, estilo, peca, x, z, giro=0, cor_=0, y=0.0, solo="grass_block", cortar=None, alto=4.6, acende=()):
    """Põe no quadro uma construção do estilo, com o meio dela em (x, z), o chão em {@code y} e esta altura. giro 0 = de frente para a câmera.

    {@code acende}: lista onde entram os lugares das luzes (para a noite).
    """
    from ver_vila import peca_de
    from vilas import desenho as D
    m = importlib.import_module("vilas.estilos." + estilo)
    p, base = peca_de(m, f"{peca}:{cor_}" if cor_ else peca)
    b = _blocos(p, solo)
    X, _, _ = p.tam
    b = {k: v for k, v in b.items() if k[1] > base and not (cortar and cortar(*k))}
    P, S, T, UV, US, UT, TEX, _, TINTA, N, _ = D.Cena(b, folga=1).faces()
    escala = alto / (max(k[1] for k in b) - base)
    M = render_geo.rot(0, giro, 0) * escala
    meio = np.array((X / 2, base + 1, p.tam[2] / 2))
    r = np.random.default_rng(abs(hash((estilo, peca, cor_))) % 2 ** 31)
    for o, e1, e2, uv, us, ut, tex, tinge, n in zip(P, S, T, UV, US, UT, TEX, TINTA, N):
        o, e1, e2, n = M @ (o - meio) + (x, y, z), M @ e1, M @ e2, (M @ n) / escala
        if isinstance(tex, str) and "galetocraft" in tex:  # os desenhos do próprio mod (o barro pintado) aparecem
            for i in range(4):
                for j in range(4):
                    p0 = uv + us * i / 4 + ut * j / 4
                    c, cheio = media(tex, *p0, *(p0 + (us + ut) / 4))
                    if cheio > 0.45:
                        cena.face(o + e1 * i / 4 + e2 * j / 4, e1 / 4, e2 / 4, n, c=c)
            continue
        c, cheio = media(tex, uv[0], uv[1], (uv + us + ut)[0], (uv + us + ut)[1])
        if cheio < 0.45 or (cheio < 0.8 and abs(n[0]) > 0.1 and abs(n[2]) > 0.1):
            continue  # planta de papel: o quadro tem as dele
        if tinge is not None:
            c = c * np.asarray(tinge, np.float32) / 255
        cena.face(o, e1, e2, n, c=c * r.uniform(0.95, 1.05))
    for (bx, by, bz), (nome, props) in b.items():
        if any(q in nome for q in ("lantern", "bulb", "torch", "froglight", "shroomlight", "campfire", "candle")) and "redstone" not in nome:
            acende.append(M @ (np.array((bx + .5, by + .5, bz + .5)) - meio) + (x, y, z))


# ---------------------------------------------------------------- o céu e a luz de cada hora

CEUS = {
    "dia": dict(paradas=[(-3, "#f4ead0"), (2, "#e6efe0"), (6, "#bfe2ea"), (12, "#86c6e2"), (26, "#4c9fd0")],
                nuvens=((9, 3.0, 0.12, 0.50, "#ffffff", "#cfe3ea", 12), (17, 3.4, 0.11, 0.50, "#ffffff", "#b9d9e8", 29))),
    "tarde": dict(paradas=[(-3, "#ffb45e"), (2, "#ffc277"), (6, "#ff9f6e"), (12, "#d9779a"), (26, "#6a5aa8")], disco=(-9, 4.2, 2.4, "#fff0bd", "#ffa24a", 5, False),
                  nuvens=((8, 2.6, 0.12, 0.50, "#ffe3b0", "#e07a6e", 19), (15, 3.2, 0.11, 0.50, "#ffc9a0", "#a0609a", 33))),
    "noite": dict(paradas=[(-3, "#2c4a6e"), (2, "#27406a"), (6, "#1f3360"), (12, "#182650"), (26, "#0f1838")], disco=(11, 15, 2.0, "#fdf3d0", "#5f78b0", 5, True),
                  nuvens=((7, 2.2, 0.12, 0.46, "#5a72a0", "#2a3c68", 19),), estrelas=0.42),
}
LUZES = {
    "dia": dict(sol=(-0.55, 0.75, -0.6), cor_sol=(1.0, 0.92, 0.76), ceu=(0.56, 0.62, 0.68), chao=(0.40, 0.38, 0.30)),
    "tarde": dict(sol=(-0.8, 0.36, -0.4), cor_sol=(1.12, 0.66, 0.36), ceu=(0.54, 0.44, 0.52), chao=(0.40, 0.28, 0.22)),
    "noite": dict(sol=(0.55, 0.75, -0.45), cor_sol=(0.22, 0.30, 0.50), ceu=(0.17, 0.23, 0.40), chao=(0.09, 0.11, 0.18)),
}
NEVOAS = {"dia": "#e6efe6", "tarde": "#ffc48a", "noite": "#2a4068"}
#: as serras de longe, na tinta de cada hora
SOMBRAS = {"dia": (None, 0), "tarde": ("#b5566a", 0.5), "noite": ("#1c2c54", 0.78)}


class Lugar:
    """Um fundo: quem monta a cena diz o chão, as casas e as serras; a hora escolhe o céu e a luz."""

    def __init__(self, hora):
        self.c, self.hora, self.luzes = Cena(), hora, []
        self.serras, self.nivel, self.cam, self.nevoa, self.ceu = [], None, None, (16, 60, 0.5), {}
        self.r, self.semente, self.escuro = np.random.default_rng(5), 0, False

    def terra(self, tinta, outra, altura=None, xs=(-16, 16), zs=(-4, 26), verde=None, cel=0.5):
        self.altura = altura or (lambda x, z: 0.16 * nuvem(x * 0.5, z * 0.5, 4, 2))

        def pinta(x, z, y):
            n = nuvem(x * 0.8 + 5, z * 0.8, 6, 3)
            t = mistura(np.broadcast_to(cor(tinta), (*x.shape, 3)), cor(outra), suave(0.38, 0.62, n))
            if verde:
                t = mistura(t, cor(verde[0]), suave(verde[1], verde[1] + 0.12, nuvem(x * 0.5 + 9, z * 0.5 + 2, 16, 3)))
            return t * (0.9 + 0.2 * nuvem(x * 3, z * 3, 9, 2))[..., None]
        chao(self.c, xs, zs, self.altura, pinta, cel=cel, graos=4 if cel >= 0.5 else 6)

    def espalhadas(self, longe=1.3, quantas=12):
        """As luzes que contam: as da frente primeiro, e nunca duas coladas (uma parede de lampião não vira um sol)."""
        ficam = []
        for p in sorted(self.luzes, key=lambda p: p[2]):
            if len(ficam) < quantas and all(np.hypot(*(p - q)[:2]) > longe for q in ficam):
                ficam.append(p)
        return ficam

    def y(self, x, z):
        return float(self.altura(*pilha(x, z)))

    def agua(self, nivel, xs=(-40, 40), zs=(-4, 60), funda="#1d7c94", clara="#7cc8c8"):
        self.nivel, self.tinta_agua = nivel, (funda, clara)
        agua(self.c, xs, zs, nivel, 2.0)

    def casa(self, estilo, peca, x, z, giro=0, cor_=0, y=None, **k):
        casa(self.c, estilo, peca, x, z, giro, cor_, self.y(x, z) if y is None else y, acende=self.luzes, **k)

    def matos(self, quantos, tintas=("#a9b84d", "#6d8a3b"), desenho=CAPIM, larg=(0.5, 0.9), xs=(-10, 10), zs=(-2, 12), miolo="#d8b43c", flor="#e0523c"):
        t = mato(desenho, {"a": tintas[0], "b": tintas[1], "f": flor, "m": miolo})
        canteiro(self.c, self.r, quantos, xs, zs, self.altura, (t,), larg, ((0, 0, 2.2),))

    def pinheiro(self, x, z, alt=5.0, tinta="#3f6b4a", neve=None):
        y = self.y(x, z)
        pilar(self.c, (x, y, z), 0.3, alt * 0.3, tex_madeira(4, 12, "#5b4030", 3))
        for k in range(5):
            l = alt * 0.5 * (1 - k / 5.4)
            self.c.caixa((x, y + alt * (0.24 + 0.155 * k), z), (l, alt * 0.12, l), cor(tinta) * (0.8 + 0.07 * k), graos=4, sorte=self.r)
            if neve:
                self.c.caixa((x, y + alt * (0.306 + 0.155 * k), z), (l * 0.94, alt * 0.03, l * 0.94), cor(neve))

    def arvore(self, x, z, alt=3.6, raio=1.9, tinta="#5f9440", casca="#6d4f33", pontos=None, lado=0.34, semente=3):
        y = self.y(x, z)
        tronco(self.c, ((x, y, z), (x + 0.15, y + alt * 0.5, z), (x + 0.3, y + alt, z)), 0.55, 0.3, casca, semente)
        copa(self.c, x + 0.3, y + alt + raio * 0.45, z, (raio, raio * 0.72, raio * 0.9), tinta, semente, lado, pontos=pontos)

    def olhar(self, olho=(0, 1.9, -9.5), alvo=(0, 2.35, 4), abre=30):
        self.cam = (olho, alvo, abre)

    def pintar(self, **jeito):
        h, larg, alt = self.hora, LARG * VEZES, ALT * VEZES
        cam = Camera(*self.cam, larg, alt)
        tom, quanto = SOMBRAS[h]
        serras = [(t, o, e, *("#%02x%02x%02x" % tuple(int(v * 255) for v in mistura(cor(c), cor(tom), quanto)) if tom else c for c in (a, b)), *s) for t, o, e, a, b, *s in self.serras]
        q = {**CEUS[h], **self.ceu.get(h, {})}
        q["nuvens"] = [(*n[:-1], n[-1] + self.semente) for n in q["nuvens"]]  # cada terra com as nuvens dela
        ceu = Ceu(**q, serras=serras)
        fundo = ceu(cam.raios())
        luz = dict(LUZES[h], centro=(0, 3, 9), raio=17, nevoa=(cor(NEVOAS[h]), self.nevoa[0], self.nevoa[1], self.nevoa[2] * (0.75 if h == "noite" else 1)))
        acesas = self.espalhadas() if h != "dia" or self.escuro else []
        if acesas:  # as luzes da vila acendem
            f = 1.0 if h != "tarde" else 0.45
            luz["lampioes"] = [(*p, (1.15 * f, 0.68 * f, 0.28 * f), 1.7) for p in acesas]
        im, g, P = iluminar(self.c, cam, luz, fundo)
        if self.nivel is not None:
            funda, clara = self.tinta_agua
            if h != "dia":
                m = {"tarde": ("#5a4a7c", "#ffb48c"), "noite": ("#14264c", "#4a6a9c")}[h]
                funda, clara = ("#%02x%02x%02x" % tuple(int(v * 255) for v in mistura(cor(a), cor(b), 0.7)) for a, b in zip((funda, clara), m))
            im = refletir(im, g, P, self.c, cam, luz, ceu, self.nivel, funda, clara, forca=0.42)
        if acesas:  # o brilho em volta de cada luz
            Y, X = np.mgrid[0:alt, 0:larg]
            for p in acesas:
                q = cam.M @ (np.asarray(p) - cam.olho)
                if q[2] < 0.5:
                    continue
                px, py = cam.onde(p)
                if 0 <= px < larg and 0 <= py < alt and g["z"][int(py), int(px)] < q[2] - 0.9:
                    continue  # atrás de uma parede
                d = np.hypot(X - px, Y - py) / (cam.foco / q[2])
                im = im + np.asarray((1.0, 0.62, 0.25), np.float32) * ((np.exp(-d * 2.2) * 0.55 + (d < 0.16) * 0.9) * (1 if h != "tarde" else 0.5))[..., None]
        return Q.pintar(im, dict(g, dono=np.zeros_like(g["dono"])), LARG, ALT, **{**dict(tintas=88, vinheta=0.16, contraste=1.06 if h != "noite" else 1.0), **jeito})


# ---------------------------------------------------------------- a terra de cada povo

LUGARES = {}


def lugar(f):
    LUGARES[f.__name__] = f
    return f


@lugar
def estepe(l):
    l.terra("#a8b45a", "#c2bd6a", verde=("#7f9e48", 0.55), zs=(-4, 40), xs=(-22, 22))
    l.casa("estepe", "ger_na_carroca", 5.2, 12, -14, alto=5.6)
    l.casa("estepe", "ger_da_familia", -5.6, 9, 12, alto=3.2)
    l.serras = [(5.2, 1.6, 0.10, "#8ea2b4", "#dfe8ec", 8), (2.6, 1.2, 0.14, "#8aa06a", "#b4bd78", 13)]
    l.matos(70, ("#d2c56a", "#93a24a"))
    l.olhar()


@lugar
def nilo(l):
    l.terra("#d9b679", "#caa062", altura=lambda x, z: 0.12 - 1.2 * suave(12.5, 15, z), zs=(-4, 18), xs=(-22, 22))
    l.agua(-0.35, zs=(12, 70), funda="#2f7f86", clara="#a7d2bc")
    l.casa("nilo", "silos_e_picota", 5.4, 9, -10, solo="sand", alto=6.0)
    l.casa("nilo", "casa_do_jardim", -5.8, 8, 14, solo="sand", alto=3.0)
    for x, z, a, i in ((-2.6, 11.5, 5.6, 6), (-1.0, 11, 4.4, -8), (13, 11, 6, -5)):
        coqueiro(l.c, x, 0, z, a, inclina=i, semente=int(z * 7 + x), comp=2.4)
    vela(l, 1.4, 30)
    l.serras = [(2.4, 0.9, 0.08, "#d2a468", "#e8c78c", 8, True)]
    l.olhar()


def vela(l, x, z, pano="#f6ecd2", casco="#7a5030", alt=5.4, risca=None):
    """Um barco de vela ao longe."""
    l.c.caixa((x, l.nivel + 0.25, z), (4.2, 0.5, 1.2), cor(casco), graos=4)
    l.c.caixa((x - 0.2, l.nivel + alt / 2, z), (0.16, alt, 0.16), cor("#4e3420"))
    for k in range(16):
        w = 3.4 * (1 - k / 16) + 0.15
        l.c.caixa((x + w / 2, l.nivel + 0.9 + k * alt / 18, z), (w, alt / 17, 0.05), cor(risca if risca and k in (6, 7) else pano))


@lugar
def edo(l):
    l.terra("#9a8a62", "#86784f", altura=lambda x, z: 0.12 * nuvem(x * 0.5, z * 0.5, 4, 2), verde=("#7c9a48", 0.42), zs=(-4, 34), xs=(-22, 22))
    l.casa("edo", "torre_de_vigia", 5.0, 12, -12, alto=7.4)
    l.casa("edo", "casa_loja", -5.4, 8.5, 14, alto=4.6)
    l.arvore(1.6, 13, 3.2, 2.2, "#f0b4c8", "#4e362c", "#ffdfe8", semente=5)
    l.arvore(-1.8, 17, 3.4, 2.4, "#e9a3bd", "#4e362c", "#ffd3e0", semente=8)
    l.serras = [(9.0, 0.1, 0.02, "#7f9cc0", "#93adca", 3), (2.6, 1.3, 0.13, "#6f9080", "#8aa88c", 13)]
    l.matos(40, ("#9fb050", "#66843c"))
    l.matos(18, ("#8fae4c", "#5f7f3a"), FLORZINHA, flor="#f0a8c0", miolo="#fff0d0", larg=(0.45, 0.7))
    l.olhar()


@lugar
def amanha(l):
    l.terra("#8fbf5a", "#79ab4c", zs=(-4, 34), xs=(-22, 22))
    l.casa("amanha", "arvore_de_sol", 5.0, 12, -10, alto=7.4)
    l.casa("amanha", "sobrado_bosque", -5.6, 10, 14, alto=6.0)
    l.serras = [(3.0, 1.2, 0.12, "#7fb0a4", "#a4c9ac", 13)]
    l.matos(40, ("#b4d264", "#6f9f42"))
    l.matos(26, ("#9cc45a", "#5f943c"), FLORZINHA, flor="#7a6ad8", miolo="#ffe07a", larg=(0.45, 0.7))
    l.olhar()


@lugar
def kassena(l):
    l.terra("#c08550", "#d09a62", verde=("#a8a04c", 0.56), zs=(-4, 34), xs=(-22, 22))
    l.casa("kassena", "celeiro_pintado", 5.0, 11, -8, solo="coarse_dirt", alto=6.4)
    l.casa("kassena", "casa_em_oito", -5.2, 8.5, 12, solo="coarse_dirt", alto=3.2)
    l.arvore(-0.6, 19, 3.6, 3.0, "#8fa04a", "#8a6a4c", semente=4)
    l.serras = [(1.4, 0.6, 0.10, "#b39a5c", "#c8b070", 13)]
    l.matos(60, ("#e0c870", "#b09a4a"))
    l.olhar()


@lugar
def andes(l):
    l.terra("#93a258", "#a8a765", verde=("#7c9448", 0.5), zs=(-4, 34), xs=(-22, 22))
    l.casa("andes", "casas_da_canaleta", 5.4, 10, -16, alto=4.6)
    l.casa("andes", "ponte_de_corda", -5.4, 12, 16, alto=5.4)
    l.serras = [(11.5, 3.6, 0.075, "#7f93a8", "#f4f8fa", 8), (5.2, 1.8, 0.11, "#7d8f6c", "#a3a878", 13)]
    l.matos(60, ("#d8c878", "#a39a50"))
    l.olhar()


@lugar
def fiorde(l):
    l.terra("#7f9a50", "#93a45c", altura=lambda x, z: 0.12 * nuvem(x * 0.5, z * 0.5, 4, 2) - 1.3 * suave(13.5, 17, z), verde=("#6a8a46", 0.5), zs=(-4, 20), xs=(-22, 22))
    l.agua(-0.4, zs=(12, 70), funda="#1f4f66", clara="#8fb8c8")
    l.casa("fiorde", "barco_em_obra", 4.4, 11.5, -16, alto=7.6, cortar=lambda x, y, z: x < 5 and z > 13)   # sem a bétula
    l.casa("fiorde", "casa_comprida", -5.6, 8.5, 16, alto=4.0)
    for x, z, a in ((-1.4, 13, 4.6), (0.2, 15.4, 3.4), (10.4, 13, 6.2), (-11, 14, 6.4)):
        l.pinheiro(x, z, a, "#3a6650")
    l.serras = [(9.4, 3.8, 0.09, "#6f8798", "#f2f7fa", 8), (5.0, 2.4, 0.14, "#4f7068", "#7f9a80", 13)]
    l.matos(46, ("#a9ba62", "#64874a"))
    l.matos(16, ("#94ac58", "#5c8048"), FLORZINHA, flor="#c08ae0", miolo="#f0e0ff", larg=(0.45, 0.7))
    l.olhar()


@lugar
def samoa(l):
    l.terra("#ecdcae", "#f4e8c4", altura=lambda x, z: 0.1 * nuvem(x * 0.6, z * 0.6, 3, 2) - 1.4 * suave(14, 19, z), verde=("#8fae58", 0.34), zs=(-4, 20), xs=(-22, 22))
    l.agua(-0.42, zs=(12, 70), funda="#1d86a8", clara="#7fdccf")
    l.casa("samoa", "alia", 5.2, 15.5, -14, alto=9.4)
    l.casa("samoa", "fale_redondo", -5.6, 9.6, 14, alto=4.7)
    l.serras = [(3.4, 1.6, 0.1, "#3f8a68", "#74b088", 15)]
    l.matos(34, ("#a8c062", "#6f9a4a"))
    l.matos(16, ("#94ac58", "#5c8048"), FLORZINHA, flor="#e0483a", miolo="#f6d060", larg=(0.45, 0.7))
    l.olhar()


@lugar
def vietna(l):
    l.terra("#8fae4c", "#a9bf5a", altura=lambda x, z: 0.1 * nuvem(x * 0.5, z * 0.5, 4, 2) - 1.2 * suave(12.5, 16, z), verde=("#5f9440", 0.5), zs=(-4, 20), xs=(-22, 22))
    l.agua(-0.42, zs=(12, 70), funda="#2f7a72", clara="#a9d8c0")
    l.casa("vietna", "roda_dagua", 5.6, 13.5, -14, alto=8.4)
    l.casa("vietna", "casa_tubo", -5.6, 9.0, 14, alto=5.4)
    l.serras = [(8.4, 5.2, 0.2, "#5f9480", "#93bfae", 9), (4.2, 3.0, 0.3, "#3f7f5c", "#76ac80", 21)]
    l.matos(38, ("#b4c85a", "#6f9a44"))
    l.matos(16, ("#94ac58", "#5c8048"), FLORZINHA, flor="#f08ab0", miolo="#f8e070", larg=(0.45, 0.7))
    l.olhar()


@lugar
def persia(l):
    l.terra("#dcbb84", "#c99a62", altura=lambda x, z: 0.16 * nuvem(x * 0.4, z * 0.4, 4, 5) + 0.5 * suave(18, 40, z), zs=(-4, 70), xs=(-40, 40))
    l.casa("persia", "torre_de_vento", 6.2, 15.5, -12, solo="sand", alto=10.4, cortar=lambda x, y, z: (x <= 2 or x >= 16) and (z <= 2 or z >= 16))      # sem os ciprestes, que aqui são outros
    l.casa("persia", "casa_de_patio", -6.0, 10.0, 14, solo="sand", alto=4.6)
    for x, z, a in ((1.9, 14.5, 4.3), (3.0, 16.5, 5.0), (0.5, 19, 3.9)):            # os ciprestes: uma chama verde em pé
        y = l.y(x, z)
        pilar(l.c, (x, y, z), 0.12, 0.6, tex_madeira(4, 12, "#6d5138", 3))
        for k in range(9):
            g = a * (0.075 + 0.085 * np.sin(np.pi * (k + 1.4) / 10.6))
            l.c.caixa((x, y + 0.4 + (a - 0.4) * (k + 0.5) / 9, z), (g, a / 9 * 1.04, g), cor("#4f7a45") * (0.86 + 0.045 * (k % 3)), graos=4, sorte=l.r)
    l.serras = [(8.0, 4.6, 0.3, "#b98a7e", "#e2bfa6", 12), (3.4, 1.8, 0.2, "#c68f5e", "#e4b987", 27)]
    l.matos(18, ("#9aa35e", "#6f8048"))
    l.matos(16, ("#8fa060", "#5f7a48"), FLORZINHA, flor="#8a5cc0", miolo="#f0862e", larg=(0.45, 0.7))
    l.olhar()


@lugar
def maia(l):
    l.terra("#86ab48", "#a3bd58", altura=lambda x, z: 0.14 * nuvem(x * 0.45, z * 0.45, 4, 9) + 0.4 * suave(18, 40, z), verde=("#578f3e", 0.5), zs=(-4, 70), xs=(-40, 40))
    l.casa("maia", "arco_das_duas_casas", 5.8, 15.5, -14, alto=9.2)
    l.casa("maia", "casa_e_cozinha", -5.8, 9.4, 14, alto=4.9)
    l.serras = [(3.0, 1.3, 0.2, "#4c8a4e", "#86b478", 13)]
    l.matos(34, ("#a8c25a", "#5f9440"))
    l.matos(18, ("#94ac58", "#5c8048"), FLORZINHA, flor="#f0862e", miolo="#f8e070", larg=(0.45, 0.7))
    l.olhar()


@lugar
def fazenda(l):
    l.terra("#c08a55", "#cf9f68", verde=("#8aa24a", 0.44), zs=(-4, 34), xs=(-22, 22))
    l.casa("fazenda", "paiol", 5.0, 12, -12, alto=6.8)
    l.casa("fazenda", "casa_da_varanda", -5.4, 9, 12, alto=3.6)
    l.arvore(-0.6, 16, 3.4, 2.3, "#e6a53c", "#6d4f33", "#ffd86a", semente=4)
    l.serras = [(2.6, 1.0, 0.11, "#8f9c5c", "#adb26c", 13)]
    l.matos(60, ("#c2bf5a", "#859644"))
    l.olhar()


@lugar
def praia(l):
    l.terra("#dcc48c", "#d0b47a", altura=lambda x, z: 0.10 * nuvem(x * 0.6, z * 0.6, 4, 2) - 1.2 * suave(13, 16.5, z), zs=(-4, 19), xs=(-22, 22))
    l.agua(-0.35, zs=(12, 70), funda="#1f8f9c", clara="#8fdccf")
    l.casa("praia", "farol", 5.0, 10, -8, solo="sand", alto=7.4)
    l.casa("praia", "casa_do_defumador", -5.4, 8, 14, solo="sand", alto=4.0)
    for x, z, a, i in ((-1.6, 11, 5.4, 10), (0.2, 12, 4.4, -12)):
        coqueiro(l.c, x, 0, z, a, inclina=i, semente=int(z * 7 + x), comp=2.4)
    vela(l, -0.6, 34, risca="#d8452c")
    l.olhar()


@lugar
def rio(l):
    l.terra("#8a6a42", "#9a7a4c", altura=lambda x, z: 0.10 * nuvem(x * 0.6, z * 0.6, 4, 2) - 1.3 * suave(2.5, 5, z), verde=("#6f9440", 0.42), zs=(-4, 7), xs=(-22, 22))
    l.agua(-0.45, zs=(2, 70), funda="#4a5f3c", clara="#b0a872")
    l.casa("rio", "porto", 5.0, 13, -10, y=-0.6, alto=6.4)
    l.casa("rio", "casa_do_acai", -5.6, 10, 12, y=-0.6, alto=4.4)
    for k, x in enumerate(np.arange(-20, 21, 3.1)):
        copa(l.c, x, 3.4 + (k * 7 % 5) * 0.5, 30 + k % 3 * 2, (2.6, 3.0, 1.6), ("#3f7a3c", "#4f8a42", "#35703a")[k % 3], k, 0.6)
    l.matos(30, ("#8fb04a", "#4f7f38"), SAMAMBAIA, larg=(0.7, 1.2), zs=(-2, 2.4))
    l.olhar()


@lugar
def colonia(l):
    l.terra("#86a052", "#98ab5c", verde=("#6f9048", 0.5), zs=(-4, 34), xs=(-22, 22))
    l.casa("colonia", "moinho", 5.0, 12, -12, alto=7.4)
    l.casa("colonia", "casa_de_enxaimel", -5.4, 9, 14, alto=5.0)
    for x, z, a in ((-1.6, 17, 7), (1.2, 21, 8.4), (-4, 22, 8), (12, 20, 8)):
        l.pinheiro(x, z, a, "#3f6f4c")
    l.serras = [(4.2, 1.6, 0.10, "#7f9c98", "#a3b8a4", 8), (2.4, 1.0, 0.13, "#5f8a5c", "#7fa06c", 13)]
    l.matos(50, ("#b0bf5c", "#6f9044"))
    l.olhar()


@lugar
def sertao(l):
    l.terra("#c47c48", "#d6935a", zs=(-4, 34), xs=(-22, 22))
    l.casa("sertao", "caixa_dagua", 5.0, 12, -10, solo="coarse_dirt", alto=7.2)
    l.casa("sertao", "geminadas", -5.6, 9, 12, solo="coarse_dirt", alto=3.4)
    mandacaru(l.c, 0.4, 0, 12, 3.8, ((1.2, 90, 0.5, 1.6), (1.8, -90, 0.5, 1.4)), 3, 0.5, "#d8452c")
    l.serras = [(3.0, 1.2, 0.09, "#b0744c", "#cf9566", 8, True)]
    l.matos(40, ("#c8b45a", "#9a8a40"))
    l.matos(12, ("#8fae78", "#557f55"), AGAVE, larg=(0.7, 1.0))
    l.olhar()


@lugar
def serra(l):
    l.terra("#a39a86", "#8f8774", verde=("#7f9a4a", 0.42), zs=(-4, 34), xs=(-22, 22))
    l.casa("serra", "torre", 5.0, 12, -12, alto=7.4)
    l.casa("serra", "sobradinhos", -5.8, 9, 14, alto=4.4)
    l.arvore(-0.6, 17, 3.2, 2.2, "#b070c0", "#6d4f33", "#e0b0ea", semente=6)
    l.serras = [(6.4, 2.0, 0.09, "#7c92a0", "#a0b0b0", 8), (3.6, 1.4, 0.12, "#6d8a62", "#8fa678", 13)]
    l.matos(40, ("#b4bf5c", "#7a9448"))
    l.olhar()


# ---------------------------------------------------------------- as terras do mato

@lugar
def campo(l):
    l.terra("#94b552", "#a9c05c", verde=("#7da148", 0.5), altura=lambda x, z: 0.9 * nuvem(x * 0.16, z * 0.16, 4, 2) - 0.45, zs=(-4, 40), xs=(-24, 24))
    l.arvore(5.6, 13, 3.0, 2.4, "#6f9f42", semente=4)
    l.arvore(-7.8, 20, 3.0, 2.5, "#7aa848", semente=9)
    l.serras = [(3.0, 1.1, 0.10, "#7f9f88", "#a4bd9c", 8), (1.6, 0.8, 0.14, "#83a458", "#a9bd6c", 13)]
    l.matos(90, ("#bcd062", "#7fa044"))
    l.matos(30, ("#a4c056", "#6a9040"), FLORZINHA, flor="#e8683c", miolo="#ffe07a", larg=(0.45, 0.75))
    l.olhar()


@lugar
def mata(l):
    l.terra("#6b7a3c", "#5a6a34", verde=("#4f7a38", 0.44), altura=lambda x, z: 0.5 * nuvem(x * 0.22, z * 0.22, 4, 2) - 0.25, zs=(-4, 34), xs=(-22, 22))
    for k, (x, z) in enumerate(((-6.2, 8), (6.6, 9), (-2.6, 15), (3.0, 16), (-10, 14), (10.6, 15), (0.2, 23), (-6, 24), (6.4, 25), (-13, 22), (13, 24))):
        l.arvore(x, z, 4.4 + k % 3 * 0.6, 2.5, ("#4f8a3c", "#5c9644", "#457c38")[k % 3], "#5c4530", semente=k + 2, lado=0.4)
    l.matos(50, ("#8fae4c", "#4f7f38"))
    l.matos(26, ("#6fa044", "#3f7034"), SAMAMBAIA, larg=(0.7, 1.2))
    l.nevoa = (12, 40, 0.6)
    l.olhar()


@lugar
def florada(l):
    l.terra("#8fb158", "#a2bd66", altura=lambda x, z: 0.5 * nuvem(x * 0.2, z * 0.2, 4, 2) - 0.25, zs=(-4, 34), xs=(-22, 22))
    for k, (x, z) in enumerate(((-6.4, 9), (6.0, 10), (-1.8, 18), (10.6, 18), (-11, 19), (3.6, 24))):
        l.arvore(x, z, 3.4 + k % 3 * 0.4, 2.5, ("#f0b0c8", "#f5c2d4", "#e89cba")[k % 3], "#4e362c", "#ffe2ec", semente=k + 3)
    l.serras = [(3.2, 1.2, 0.11, "#8fae98", "#b4c8a8", 8)]
    l.matos(50, ("#b4cc62", "#7aa044"))
    for f, m in (("#f0a0bc", "#fff0d0"), ("#fff4f8", "#ffd86a"), ("#c088d8", "#ffe07a")):
        l.matos(18, ("#9cbf58", "#6a9440"), FLORZINHA, flor=f, miolo=m, larg=(0.45, 0.75))
    l.olhar()


@lugar
def neve(l):
    l.terra("#e4edf2", "#d2e0ea", altura=lambda x, z: 0.6 * nuvem(x * 0.2, z * 0.2, 4, 2) - 0.3, zs=(-4, 34), xs=(-22, 22))
    for x, z, a in ((-6.0, 8, 6.4), (6.4, 9, 7), (-2.4, 16, 7), (3.4, 18, 7.8), (-10.4, 15, 7), (11, 17, 8), (0.6, 25, 8), (-7, 26, 8.4)):
        l.pinheiro(x, z, a, "#4a7560", neve="#f2f8fb")
    l.serras = [(7.6, 2.6, 0.09, "#8aa4bc", "#f4f9fc", 8), (3.2, 1.2, 0.12, "#a8c0d0", "#e4eef4", 13)]
    l.olhar()


@lugar
def deserto(l):
    l.terra("#e0b878", "#d6a864", altura=lambda x, z: 1.4 * nuvem(x * 0.12, z * 0.14, 4, 2) - 0.7, zs=(-4, 44), xs=(-26, 26))
    mandacaru(l.c, 5.4, l.y(5.4, 9), 9, 3.8, ((1.2, 90, 0.5, 1.6), (1.8, -90, 0.5, 1.4)), 3, 0.5, "#d8452c")
    mandacaru(l.c, -7.0, l.y(-7, 13), 13, 3.0, ((1.0, -90, 0.5, 1.2),), 5, 0.5)
    pedra(l.c, -4.4, l.y(-4.4, 8), 8, (0.9, 0.6, 0.7), "#b88654", 3)
    l.serras = [(4.6, 1.4, 0.07, "#c08456", "#dca672", 8, True), (2.0, 0.9, 0.10, "#d8a868", "#ecc88c", 13)]
    l.matos(14, ("#c8b060", "#9a8a44"))
    l.olhar()


@lugar
def savana(l):
    l.terra("#c2a452", "#b39448", verde=("#a0a048", 0.56), altura=lambda x, z: 0.5 * nuvem(x * 0.18, z * 0.18, 4, 2) - 0.25, zs=(-4, 40), xs=(-24, 24))
    for x, z, k in ((6.2, 11, 2), (-8.0, 17, 5), (1.4, 28, 8)):  # a acácia: tronco torto e copa chata
        y = l.y(x, z)
        tronco(l.c, ((x, y, z), (x - 0.5, y + 1.6, z), (x + 0.5, y + 3.2, z)), 0.5, 0.3, "#7a6450", k)
        tronco(l.c, ((x - 0.4, y + 1.6, z), (x - 1.7, y + 3.0, z)), 0.34, 0.24, "#7a6450", k + 1)
        copa(l.c, x + 0.5, y + 3.6, z, (2.6, 0.6, 2.2), "#8aa044", k, 0.34)
        copa(l.c, x - 1.8, y + 3.2, z, (1.6, 0.5, 1.5), "#98aa4a", k + 2, 0.34)
    l.serras = [(2.2, 0.8, 0.09, "#b09a5c", "#c8b270", 8, True)]
    l.matos(110, ("#e4cc70", "#b39a48"), larg=(0.6, 1.1))
    l.olhar()


@lugar
def pedreira(l):
    """As terras de barro vermelho, de paredões em faixa."""
    l.terra("#c0683c", "#b05a34", altura=lambda x, z: 0.5 * nuvem(x * 0.2, z * 0.2, 4, 2) - 0.25, zs=(-4, 34), xs=(-24, 24))
    faixas = ("#c0683c", "#d88a50", "#e8c08a", "#b0502e", "#d07a44", "#f0d8b0", "#a84a30")
    r = np.random.default_rng(4)
    for x, z, lx, lz, a in ((-8.4, 13, 5, 4, 6.5), (8.6, 12, 5.4, 4, 7.6), (-12, 20, 7, 5, 9), (12.4, 20, 7, 5, 8.4), (1.8, 26, 5, 4, 5.4), (-3.4, 24, 4, 4, 3.8)):
        for k in range(int(a / 0.5)):
            m = 1 - 0.35 * k * 0.5 / a
            l.c.caixa((x + r.uniform(-.1, .1), 0.25 + 0.5 * k, z), (lx * m, 0.5, lz * m), cor(faixas[(k + int(x)) % 7]) * r.uniform(0.94, 1.05), graos=5, sorte=r)
    l.serras = [(4.4, 1.4, 0.08, "#b86a44", "#d8926a", 8, True)]
    l.matos(16, ("#c8a858", "#96803e"))
    l.matos(8, ("#8fae78", "#557f55"), AGAVE, larg=(0.7, 1.0))
    l.olhar()


@lugar
def beira_mar(l):
    l.terra("#dcc48c", "#d0b47a", altura=lambda x, z: 0.12 * nuvem(x * 0.6, z * 0.6, 4, 2) - 1.3 * suave(6, 9.5, z), zs=(-4, 12), xs=(-24, 24))
    l.agua(-0.35, zs=(5, 90), funda="#1f8f9c", clara="#8fdccf")
    for x, z, a, i in ((-5.0, 5.4, 4.0, 10), (4.9, 6, 4.6, -10), (6.6, 6.4, 3.4, 8)):
        coqueiro(l.c, x, 0, z, a, inclina=i, semente=int(z * 7 + x), comp=2.4)
    for x, z, t in ((-3.6, 12, 1.0), (4.0, 17, 1.4)):
        pedra(l.c, x, -0.5, z, (t * 1.5, t * 0.9, t), "#8c8478", int(z), musgo="#7f9a58")
    l.serras = [(1.8, 0.9, 0.05, "#6fa49c", "#94bdac", 8)]
    l.olhar()


@lugar
def brejo(l):
    l.terra("#66703a", "#565f32", altura=lambda x, z: 0.5 * nuvem(x * 0.3, z * 0.3, 4, 2) - 0.2 - 0.9 * suave(4.5, 7, z) + 0.8 * suave(16, 20, z), verde=("#6f8a40", 0.46), zs=(-4, 34), xs=(-22, 22))
    l.agua(-0.3, zs=(4, 40), funda="#3c5038", clara="#a8b070")
    for k, (x, z) in enumerate(((-6.4, 7.5), (6.2, 8.5), (-10.6, 15), (10.4, 16), (-3.4, 20), (3.4, 21), (-8, 25), (8, 26))):
        y = -0.6
        for a in (0, 120, 240):  # as raízes para fora d'água
            tronco(l.c, ((x + np.cos(np.radians(a)) * 0.9, y, z + np.sin(np.radians(a)) * 0.9), (x, y + 1.5, z)), 0.24, 0.3, "#5c4a34", k + a)
        l.c.caixa((x, 2.8, z), (0.5, 3.6, 0.5), cor("#5c4a34"), graos=4, sorte=l.r)
        copa(l.c, x, 5.2, z, (2.5, 1.5, 2.2), ("#5a7a3a", "#668842", "#4e6e36")[k % 3], k + 2, 0.4)
        for i in range(5):  # as barbas penduradas
            l.c.caixa((x + l.r.uniform(-1.9, 1.9), 3.5, z - 1.4), (0.1, l.r.uniform(1, 2.2), 0.1), cor("#7f9450"))
    folha_d_agua(l, 14, (-7, 7), (5.5, 13))
    l.matos(40, ("#a0ae4c", "#5f7a38"), larg=(0.6, 1.2), zs=(-2, 4.5))
    l.nevoa = (10, 36, 0.62)
    l.olhar()


def folha_d_agua(l, quantas, xs, zs):
    for _ in range(quantas):
        x, z = l.r.uniform(*xs), l.r.uniform(*zs)
        t = l.r.uniform(0.4, 0.8)
        l.c.caixa((x, l.nivel + 0.04, z), (t, 0.06, t), cor("#6f9a48") * l.r.uniform(0.85, 1.1), giro=(0, l.r.uniform(0, 90), 0))


@lugar
def selva(l):
    l.terra("#5a7a38", "#4c6c30", verde=("#3f7a34", 0.44), altura=lambda x, z: 0.6 * nuvem(x * 0.24, z * 0.24, 4, 2) - 0.3, zs=(-4, 32), xs=(-22, 22))
    for k, (x, z, a) in enumerate(((-6.6, 8, 8), (7.0, 9, 9), (-2.6, 17, 9), (3.8, 18, 8), (-11, 15, 9), (12, 16, 9), (0.4, 26, 9))):
        tronco(l.c, ((x, -0.3, z), (x + 0.2, a * 0.5, z), (x, a, z)), 0.95, 0.7, "#6b5236", k)
        copa(l.c, x, a, z, (3.2, 1.6, 2.8), ("#3f8a3a", "#4c9640", "#357c34")[k % 3], k + 2, 0.45)
        for _ in range(3):
            l.c.caixa((x + l.r.uniform(-0.6, 0.6), a * 0.55, z - 0.6), (0.1, a * 0.7, 0.08), cor("#5fa044"))
    l.matos(60, ("#7fc050", "#3a8038"), SAMAMBAIA, larg=(0.9, 1.6))
    l.matos(18, ("#5fae44", "#2f7434"), FLORZINHA, flor="#ec5a3c", miolo="#ffd86a", larg=(0.6, 0.9))
    l.nevoa = (10, 34, 0.6)
    l.olhar()


@lugar
def montanha(l):
    l.terra("#8c9a68", "#9a9a80", verde=("#7f9450", 0.5), altura=lambda x, z: 0.9 * nuvem(x * 0.22, z * 0.22, 4, 2) - 0.45, zs=(-4, 34), xs=(-24, 24))
    for x, z, t in ((-6.2, 8, 1.8), (6.8, 9, 2.2), (-3.0, 14, 1.0), (3.8, 16, 1.4), (-10, 14, 2.8), (11, 15, 3.0)):
        pedra(l.c, x, l.y(x, z), z, (t, t * 0.8, t * 0.9), "#8e8e8a", int(z + x), musgo="#8aa05a")
    l.serras = [(9.6, 4.6, 0.13, "#7689a0", "#f4f9fc", 21), (4.6, 2.2, 0.15, "#6d7f7c", "#a4b19c", 13)]
    l.matos(40, ("#c2c46c", "#8a9a50"))
    l.olhar()


CAVERNA = dict(sol=(0.3, 0.6, -0.8), cor_sol=(0.52, 0.54, 0.62), ceu=(0.34, 0.35, 0.42), chao=(0.22, 0.20, 0.19))


@lugar
def gruta(l):
    """Dentro da terra: não tem hora. Pingo de pedra em cima e embaixo, musgo e frutinha acesa."""
    l.terra("#6f6256", "#5f554c", verde=("#667a40", 0.55), altura=lambda x, z: 0.5 * nuvem(x * 0.4, z * 0.4, 4, 2) - 0.2, zs=(-4, 24), xs=(-18, 18))
    r = l.r
    for _ in range(46):  # as pontas de cima e as de baixo
        x, z = r.uniform(-14, 14), r.uniform(5, 20)
        a, em_cima = r.uniform(0.8, 3.0), r.random() < 0.62
        if abs(x) < 2.6 and not em_cima:
            continue
        for k in range(4):
            y = 8.6 - a * (k + 0.5) / 4 if em_cima else a * (k + 0.5) / 4 - 0.1
            t = 0.75 * (1 - k / 4.6)
            l.c.caixa((x, y, z), (t, a / 4, t), cor("#8a7462") * r.uniform(0.85, 1.1), graos=5, sorte=r)
    for x in np.arange(-17, 18, 1.5):  # o paredão do fundo e o teto
        for y in np.arange(0.5, 10, 1.5):
            f = 21 + 2.4 * nuvem(np.array([x * 0.3]), np.array([y * 0.4]), 5, 2)[0]
            l.c.caixa((x, y, f), (1.5, 1.5, 1.5), mistura(cor("#5c5048"), cor("#75655a"), r.random()), graos=5, sorte=r)
        for z in np.arange(4, 21, 1.5):
            l.c.caixa((x, 9.0 + r.uniform(0, 0.5), z), (1.5, 0.9, 1.5), mistura(cor("#5c5048"), cor("#6f6056"), r.random()), graos=5, sorte=r)
    for x, z, a in ((-6.4, 9, 3.4), (6.0, 10, 4.2), (-3.4, 15, 3.0), (9.4, 14, 3.6), (3.2, 18, 2.6)):  # o cipó de frutinha acesa
        l.c.caixa((x, 8.6 - a / 2, z), (0.12, a, 0.12), cor("#5f8a3c"))
        for k in range(3):
            p = (x + r.uniform(-.15, .15), 8.4 - a * (0.45 + 0.25 * k), z - 0.1)
            l.c.caixa(p, (0.26, 0.26, 0.26), cor("#ffb347"), brilho=1)
            l.luzes.append(np.array(p))
    l.fechado = dict(cor_nevoa="#2c2830", luz=CAVERNA)
    l.nevoa = (8, 30, 0.7)
    l.olhar((0, 1.9, -9.5), (0, 2.7, 4), 32)


@lugar
def brasa(l):
    """A terra de baixo, de fogo: basalto, fungo vermelho e rio de lava. Não tem hora."""
    l.terra("#8a5250", "#744448", verde=("#a04a42", 0.55), altura=lambda x, z: 0.6 * nuvem(x * 0.3, z * 0.3, 4, 2) - 0.3 - 1.2 * suave(9, 12, z), zs=(-4, 16), xs=(-20, 20))
    l.c.caixa((0, -0.75, 30), (80, 0.5, 40), cor("#ff8a2c"), brilho=1)
    r = l.r
    for _ in range(26):
        l.c.caixa((r.uniform(-20, 20), -0.47, r.uniform(12, 40)), (r.uniform(1, 4), 0.1, r.uniform(0.6, 2)), cor("#ffcf5c" if r.random() < 0.5 else "#d8481c"), brilho=1)
    for x, z, a in ((-7.4, 8, 5), (-5.8, 9.4, 3.4), (7.4, 8.4, 6), (9.2, 10, 4), (-11, 14, 8), (12, 16, 8), (-3, 22, 3), (4.4, 26, 5)):
        pilar(l.c, (x, -1, z), 1.3, a + 1, tex_madeira(8, 8 * int(a + 1), "#4a4650", int(z)), giro=(0, 20, 0), topo="#5a5662")
    for x, z, a in ((-4.2, 6.6, 2.6), (4.8, 7.4, 3.2)):  # o cogumelão vermelho
        l.c.caixa((x, a / 2, z), (0.4, a, 0.4), cor("#7a2a48"), graos=4, sorte=r)
        copa(l.c, x, a + 0.3, z, (1.6, 0.8, 1.5), "#a8262a", int(z), 0.34, pontos="#ffb84a")
    l.fechado = dict(cor_nevoa="#84403a", luz=dict(sol=(0.3, 0.6, -0.7), cor_sol=(0.72, 0.46, 0.34), ceu=(0.56, 0.42, 0.40), chao=(0.66, 0.38, 0.24)))
    l.nevoa = (12, 44, 0.75)
    l.olhar()


@lugar
def fim(l):
    """O Fim: ilha clara no escuro, árvore de coral roxo e estrela. Não tem hora."""
    l.terra("#e2dfae", "#d6d29c", altura=lambda x, z: 0.5 * nuvem(x * 0.24, z * 0.24, 4, 2) - 0.25 - 4 * suave(16, 19, z), zs=(-4, 19), xs=(-20, 20))
    r = l.r
    for x, z, ramos in ((-5.8, 8, ((0, 2.6), (-1.0, 1.6), (0.9, 2.0))), (6.4, 9, ((0, 3.4), (1.1, 2.0), (-0.9, 1.5))), (-10, 13, ((0, 3.6), (0.9, 1.8)))):
        for dx, a in ramos:
            y = l.y(x, z)
            if dx:
                l.c.caixa((x + dx / 2, y + 1.1, z), (abs(dx) + 0.4, 0.4, 0.4), cor("#7f5a86"), graos=4, sorte=r)
                l.c.caixa((x + dx, y + 1.1 + a / 2, z), (0.4, a, 0.4), cor("#8a6490"), graos=4, sorte=r)
                l.c.caixa((x + dx, y + 1.3 + a, z), (0.7, 0.6, 0.7), cor("#d0b0d8"), graos=4, sorte=r)
            else:
                l.c.caixa((x, y + a / 2, z), (0.5, a, 0.5), cor("#7f5a86"), graos=4, sorte=r)
                l.c.caixa((x, y + 0.2 + a, z), (0.8, 0.6, 0.8), cor("#c8a4d2"), graos=4, sorte=r)
    for x, y, z, t in ((-9, 3.5, 34, 5), (10, 6, 40, 7), (2, 1.0, 46, 6)):  # as ilhas soltas
        pedra(l.c, x, y, z, (t, t * 0.35, t * 0.8), "#cfcb98", int(z), lado=0.6)
    l.fechado = dict(cor_nevoa="#221a34", luz=dict(sol=(-0.4, 0.8, -0.6), cor_sol=(0.62, 0.60, 0.58), ceu=(0.40, 0.38, 0.46), chao=(0.30, 0.28, 0.26)),
                     ceu=dict(paradas=[(-3, "#2a2040"), (6, "#1c1530"), (26, "#0e0a1c")], disco=None, nuvens=((9, 2.6, 0.12, 0.48, "#4a3a68", "#2a2044", 12),), estrelas=0.42))
    l.nevoa = (20, 60, 0.5)
    l.olhar()


SEM_HORA = ("gruta", "brasa", "fim")


def fazer(q):
    nome, hora = q
    l = Lugar(hora)
    l.semente = 7 * list(LUGARES).index(nome)
    LUGARES[nome](l)
    fechado = getattr(l, "fechado", None)
    if fechado:  # sem céu: a luz e a névoa são as do lugar
        l.escuro = True
        LUZES[hora], NEVOAS[hora] = fechado["luz"], fechado["cor_nevoa"]
        CEUS[hora] = fechado.get("ceu") or dict(paradas=[(-3, fechado["cor_nevoa"]), (26, fechado["cor_nevoa"])], nuvens=())
    return q, np.asarray(l.pintar())


def tarefas(nomes):
    return [(n, h) for n in nomes for h in (("dia",) if n in SEM_HORA else HORAS)]


def main():
    args = sys.argv[1:]
    ver = args[args.index("--ver") + 1] if "--ver" in args else None
    nomes = [a for a in args if a in LUGARES] or list(LUGARES)
    horas = [a for a in args if a in HORAS]
    fila = [t for t in tarefas(nomes) if not horas or t[1] in horas]
    feitas = {}
    with Pool(4) as p:
        for (nome, hora), im in p.imap_unordered(fazer, fila):
            feitas[nome, hora] = Image.fromarray(im)
            if not ver:
                SAIDA.mkdir(parents=True, exist_ok=True)
                feitas[nome, hora].quantize(96, dither=Image.Dither.NONE).save(SAIDA / f"{nome}_{hora}.png", optimize=True)
    if ver:
        cols = min(len(fila), 3 if not horas else 4)
        linhas = -(-len(fila) // cols)
        folha = Image.new("RGB", (cols * (LARG * 3 + 8), linhas * (ALT * 3 + 8)), "#181818")
        for i, t in enumerate(fila):
            folha.paste(feitas[t].resize((LARG * 3, ALT * 3), Image.NEAREST), (i % cols * (LARG * 3 + 8) + 4, i // cols * (ALT * 3 + 8) + 4))
        folha.save(ver)
    print(len(fila), "fundos")


if __name__ == "__main__":
    main()
