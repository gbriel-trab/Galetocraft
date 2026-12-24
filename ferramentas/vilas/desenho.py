"""Desenha blocos do Minecraft numa imagem, sem abrir o jogo: para olhar uma casa enquanto ela é desenhada.

É uma prévia honesta, não uma cópia do jogo: tem a forma e a textura de verdade, a sombra de cada face, o canto escuro, a luz que
entra e a que sai das lanternas. Baú, cama, sino, placa, estandarte e vaso de barro, que o jogo desenha à parte, viram caixas simples.
"""
import io
import json
import math
from functools import cache

import numpy as np
from PIL import Image

from . import jogo

LADOS = {"down": (0, -1, 0), "up": (0, 1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0)}
SOMBRA = {"down": .5, "up": 1., "north": .8, "south": .8, "west": .6, "east": .6}
GRAMA, FOLHA, AGUA = (145, 189, 89), (119, 171, 47), (63, 118, 228)
CORES = dict(white=(233, 236, 236), orange=(240, 118, 19), magenta=(189, 68, 179), light_blue=(58, 175, 217), yellow=(248, 197, 39),
             lime=(112, 185, 25), pink=(237, 141, 172), gray=(62, 68, 71), light_gray=(142, 142, 134), cyan=(21, 137, 145),
             purple=(121, 42, 172), blue=(53, 57, 157), brown=(114, 71, 40), green=(84, 109, 27), red=(160, 39, 34), black=(20, 21, 25))
MADEIRA = dict(oak=(162, 130, 78), spruce=(114, 84, 48), birch=(192, 175, 121), jungle=(160, 115, 80), acacia=(168, 90, 50), dark_oak=(66, 43, 20),
               mangrove=(117, 54, 48), cherry=(226, 178, 172), pale_oak=(227, 217, 216), bamboo=(193, 173, 80), crimson=(101, 48, 70), warped=(43, 104, 99))
BRILHA = {"lantern": 15, "copper_lantern": 15, "waxed_copper_lantern": 15, "soul_lantern": 10, "torch": 14, "wall_torch": 14, "glowstone": 15, "sea_lantern": 15, "shroomlight": 15,
          "jack_o_lantern": 15, "end_rod": 14, "lava": 15, "ochre_froglight": 15, "verdant_froglight": 15, "pearlescent_froglight": 15, "copper_torch": 14,
          "copper_wall_torch": 14, "firefly_bush": 2, "glow_lichen": 7}


# ------------------------------------------------------------------ do JSON do bloco às faces
@cache
def textura(nome):
    dados = jogo.ler("assets", "textures", nome, ".png")
    if dados is None:
        return np.full((16, 16, 4), (255, 0, 255, 255), np.float32)
    i = Image.open(io.BytesIO(dados)).convert("RGBA")
    if i.height > i.width:                                                      # animada: só o primeiro quadro
        i = i.crop((0, 0, i.width, i.width))
    return np.asarray(i, np.float32)


@cache
def modelo(nome):
    """(texturas, elementos) já com o que vem dos modelos pais."""
    d = jogo.aparencia("models", nome)
    if d is None:
        return {}, []
    tex, el = modelo(d["parent"]) if "parent" in d and not d["parent"].endswith(("builtin/generated", "builtin/entity")) else ({}, [])
    return {**tex, **d.get("textures", {})}, d.get("elements", el)


def _textura_de(tex, ref):
    for _ in range(20):
        if isinstance(ref, dict):
            ref = ref.get("sprite", "")
        if not ref.startswith("#"):
            return ref
        ref = tex.get(ref[1:], "missingno")
    return "missingno"


def _girar(p, eixo, graus):
    a = math.radians(graus)
    c, s = math.cos(a), math.sin(a)
    x, y, z = p[..., 0], p[..., 1], p[..., 2]
    if eixo == "x":
        return np.stack((x, y * c - z * s, y * s + z * c), -1)
    if eixo == "y":
        return np.stack((x * c + z * s, y, -x * s + z * c), -1)
    return np.stack((x * c - y * s, x * s + y * c, z), -1)


def _cantos(lado, a, b):
    (x0, y0, z0), (x1, y1, z1) = a, b
    return {"down": ((x0, y0, z1), (x0, y0, z0), (x1, y0, z0), (x1, y0, z1)), "up": ((x0, y1, z0), (x0, y1, z1), (x1, y1, z1), (x1, y1, z0)),
            "north": ((x1, y1, z0), (x1, y0, z0), (x0, y0, z0), (x0, y1, z0)), "south": ((x0, y1, z1), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1)),
            "west": ((x0, y1, z0), (x0, y0, z0), (x0, y0, z1), (x0, y1, z1)), "east": ((x1, y1, z1), (x1, y0, z1), (x1, y0, z0), (x1, y1, z0))}[lado]


def _uv_padrao(lado, a, b):
    (x0, y0, z0), (x1, y1, z1) = a, b
    return {"down": (x0, 16 - z1, x1, 16 - z0), "up": (x0, z0, x1, z1), "north": (16 - x1, 16 - y1, 16 - x0, 16 - y0), "south": (x0, 16 - y1, x1, 16 - y0),
            "west": (z0, 16 - y1, z1, 16 - y0), "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0)}[lado]


def _lado_de(n):
    i = int(np.argmax(np.abs(n)))
    return (("west", "east"), ("down", "up"), ("north", "south"))[i][int(n[i] > 0)]


def _faces(nome, gx=0, gy=0, preso=False):
    """As faces de um modelo girado: (canto, lado S, lado T, uv, uvS, uvT, textura, lado que some encostado, lado para onde olha, tinge)."""
    tex, elementos = modelo(nome)
    saida = []
    for e in elementos:
        a, b = np.array(e["from"], float), np.array(e["to"], float)
        for lado, f in e.get("faces", {}).items():
            p = np.array(_cantos(lado, a, b), float)
            r = e.get("rotation")
            if r:
                o = np.array(r.get("origin", (8, 8, 8)), float)
                giros = [(r["axis"], r["angle"])] if "axis" in r else [(k, r[k]) for k in "xyz" if r.get(k)]
                q = p - o
                for eixo, graus in giros:
                    q = _girar(q, eixo, graus)
                    if r.get("rescale"):
                        k = 1 / max(abs(math.cos(math.radians(graus))), abs(math.sin(math.radians(graus))))
                        q = q * np.array([1 if eixo == n else k for n in "xyz"])
                p = q + o
            u0, v0, u1, v1 = f.get("uv") or _uv_padrao(lado, a, b)
            giro = f.get("rotation", 0) // 90
            uv = np.array([(u0 if (i + giro) % 4 in (0, 1) else u1, v0 if (i + giro) % 4 in (0, 3) else v1) for i in range(4)], float)
            p, corta = p - 8, f.get("cullface")
            if gx:
                p = _girar(p, "x", -gx)
            if gy:
                p = _girar(p, "y", -gy)
            if corta:
                c = np.array(LADOS[corta], float)
                c = _girar(_girar(c, "x", -gx), "y", -gy)
                corta = _lado_de(c)
            p = p + 8
            n = np.cross(p[1] - p[0], p[3] - p[0])
            tam = np.linalg.norm(n)
            if tam < 1e-9:
                continue
            n = n / tam
            olha = _lado_de(n)
            if preso and (gx or gy):
                x, y, z = p[:, 0], p[:, 1], p[:, 2]
                uv = np.stack({"down": (x, 16 - z), "up": (x, z), "north": (16 - x, 16 - y), "south": (x, 16 - y), "west": (z, 16 - y), "east": (16 - z, 16 - y)}[olha], -1)
            uv = uv / 16
            p = p / 16
            saida.append((p[0], p[3] - p[0], p[1] - p[0], uv[0], uv[3] - uv[0], uv[1] - uv[0], _textura_de(tex, f["texture"]), corta, olha if e.get("shade", True) else "up", f.get("tintindex", -1), n))
    return saida


def _caixa(a, b, cor, topo=None):
    """Uma caixa de cor lisa, para o que o jogo desenha fora dos modelos."""
    a, b = np.array(a, float), np.array(b, float)
    r = []
    for lado in LADOS:
        p = np.array(_cantos(lado, a, b), float) / 16
        n = np.array(LADOS[lado], float)
        r.append((p[0], p[3] - p[0], p[1] - p[0], np.zeros(2), np.zeros(2), np.zeros(2), topo if topo and lado == "up" else cor, None, lado, -1, n))
    return r


def _virar_faces(faces, gy):
    c = np.array((.5, .5, .5))
    r = []
    for p, s, t, uv, us, ut, tex, corta, olha, tinge, n in faces:
        n2 = _girar(n, "y", -gy)
        r.append((_girar(p - c, "y", -gy) + c, _girar(s, "y", -gy), _girar(t, "y", -gy), uv, us, ut, tex, corta and _lado_de(_girar(np.array(LADOS[corta], float), "y", -gy)), _lado_de(n2), tinge, n2))
    return r


GIRO = {"north": 0, "east": 90, "south": 180, "west": 270}


def _a_parte(nome, props):
    """Baú, cama, sino, placa, estandarte, vaso e água: caixas de cor."""
    gy = GIRO.get(props.get("facing", "north"), 0)
    if nome in ("chest", "trapped_chest", "ender_chest"):
        return _virar_faces(_caixa((1, 0, 1), (15, 10, 15), (143, 95, 35), None) + _caixa((1, 10, 1), (15, 14, 15), (165, 112, 43), (150, 101, 38)) + _caixa((7, 7, 0), (9, 11, 1), (200, 200, 205)), gy)
    if nome.endswith("_bed"):
        cor = CORES[nome[:-4]]
        pe = _caixa((0, 3, 0), (16, 9, 16), (150, 112, 62), cor)
        return _virar_faces(pe + (_caixa((1, 9, 1), (15, 10, 7), (240, 240, 240)) if props.get("part") == "head" else []), gy)
    if nome == "bell":
        return _caixa((5, 6, 5), (11, 13, 11), (232, 186, 60)) + _caixa((4, 4, 4), (12, 6, 12), (214, 164, 44))
    if nome.endswith("_wall_banner"):
        return _virar_faces(_caixa((1, -14, 14), (15, 13, 15), CORES[nome[:-12]]) + _caixa((1, 13, 14), (15, 15, 16), (120, 90, 55)), gy)
    if nome.endswith("_banner"):
        faces = _caixa((1, 0, 7), (15, 28, 8), CORES[nome[:-7]]) + _caixa((7, 0, 8), (9, 30, 10), (120, 90, 55))
        return _virar_faces(faces, int(props.get("rotation", 0)) * 22.5 + 180)
    if nome.endswith("_wall_hanging_sign"):
        cor = MADEIRA[nome[:-18]]
        return _virar_faces(_caixa((1, 0, 7), (15, 10, 9), cor) + _caixa((0, 14, 6), (16, 16, 10), cor), gy)
    if nome.endswith("_hanging_sign"):
        cor = MADEIRA[nome[:-13]]
        return _virar_faces(_caixa((1, 0, 7), (15, 10, 9), cor) + _caixa((3, 10, 7.5), (4, 16, 8.5), (70, 74, 85)) + _caixa((12, 10, 7.5), (13, 16, 8.5), (70, 74, 85)), int(props.get("rotation", 0)) * 22.5)
    if nome.endswith("_wall_sign"):
        return _virar_faces(_caixa((0, 4.5, 14), (16, 12.5, 16), MADEIRA[nome[:-10]]), gy)
    if nome.endswith("_sign"):
        cor = MADEIRA[nome[:-5]]
        return _virar_faces(_caixa((0, 9, 7.3), (16, 17, 8.7), cor) + _caixa((7.3, 0, 7.3), (8.7, 9, 8.7), cor), int(props.get("rotation", 0)) * 22.5)
    if nome == "decorated_pot":
        return _caixa((1, 0, 1), (15, 16, 15), (143, 82, 62), (120, 66, 50)) + _caixa((5, 16, 5), (11, 17, 11), (128, 72, 54)) + _caixa((4, 17, 4), (12, 20, 12), (143, 82, 62), (60, 34, 28))
    if nome in ("water", "bubble_column"):
        alto = 14.2 if props.get("level", "0") == "0" else max(2, 14 - 1.8 * int(props["level"]) % 8)
        return [f[:6] + ("minecraft:block/water_still",) + f[7:9] + (99,) + f[10:] for f in _com_uv(_caixa((0, 0, 0), (16, alto, 16), (63, 118, 228)))]
    return None


def _com_uv(faces):
    return [(p, s, t, np.zeros(2), np.array((1., 0)), np.array((0, 1.)), tex, corta, olha, tinge, n) for p, s, t, _, _, _, tex, corta, olha, tinge, n in faces]


def _escolha(op, sorte):
    if isinstance(op, dict):
        return op
    total = sum(o.get("weight", 1) for o in op)
    k = sorte % total
    for o in op:
        k -= o.get("weight", 1)
        if k < 0:
            return o


def _serve(quando, props):
    if "OR" in quando:
        return any(_serve(q, props) for q in quando["OR"])
    if "AND" in quando:
        return all(_serve(q, props) for q in quando["AND"])
    return all((props.get(k, "") in str(v).lower().split("|")) != str(v).startswith("!") for k, v in quando.items())


@cache
def malha(nome, props, sorte):
    """As faces de um bloco; props = tupla de pares."""
    ns, curto = nome.split(":")
    p = dict(props)
    extra = _a_parte(curto, p) if ns == "minecraft" else None
    if extra is not None and curto != "bell":
        return extra
    d = jogo.aparencia("blockstates", nome)
    if d is None:
        return []
    usar = []
    if "variants" in d:
        for chave, op in d["variants"].items():
            if all(p.get(par.split("=")[0]) in (None, par.split("=")[1]) for par in filter(None, chave.split(","))):
                usar.append(_escolha(op, sorte))
                break
    for parte in d.get("multipart", []):
        if "when" not in parte or _serve(parte["when"], p):
            usar.append(_escolha(parte["apply"], sorte))
    faces = [f for v in usar for f in _faces(v["model"], v.get("x", 0), v.get("y", 0), v.get("uvlock", False))]
    if extra:
        faces += extra
    if p.get("waterlogged") == "true":
        faces = faces + _a_parte("water", {})
    return faces


@cache
def inteiro(nome, props):
    """Cubo inteiro e sem furo: tapa a face do vizinho e a luz."""
    faces = malha(nome, props, 0)
    cheias = set()
    for p, s, t, uv, us, ut, tex, corta, olha, tinge, n in faces:
        if corta and isinstance(tex, str) and abs(np.linalg.norm(s) - 1) < 1e-6 and abs(np.linalg.norm(t) - 1) < 1e-6 and textura(tex)[..., 3].min() > 250:
            cheias.add(corta)
    return len(cheias) == 6


def tinta(nome, i):
    if i < 0:
        return None
    if i == 99:
        return AGUA
    if any(n in nome for n in ("cherry_leaves", "pale_oak_leaves", "azalea")):
        return None
    if "birch_leaves" in nome:
        return 128, 167, 85
    if "spruce_leaves" in nome:
        return 97, 153, 97
    if "leaves" in nome or "vine" in nome:
        return FOLHA
    if "leaf_litter" in nome:
        return 160, 121, 74
    if "lily_pad" in nome:
        return 32, 128, 48
    if "stem" in nome:
        return 224, 199, 28
    return GRAMA


# ------------------------------------------------------------------ a cena
class Cena:
    """Um monte de blocos: {(x, y, z): (nome, {props})}."""

    def __init__(self, blocos, chao=None, folga=6, solo="grass_block"):
        blocos = {k: v for k, v in blocos.items() if v[0] not in ("minecraft:air", "minecraft:cave_air", "minecraft:structure_void")}
        xs, ys, zs = zip(*blocos)
        self.a = np.array((min(xs) - folga, min(ys) - 1, min(zs) - folga))
        self.b = np.array((max(xs) + folga, max(ys) + 2, max(zs) + folga))
        if chao is not None:                                                    # o chão do lugar em volta, na altura dita
            for x in range(self.a[0], self.b[0] + 1):
                for z in range(self.a[2], self.b[2] + 1):
                    blocos.setdefault((x, chao, z), ("minecraft:" + solo, {"snowy": "false"} if solo == "grass_block" else {}))
            self.a[1] = min(self.a[1], chao - 1)
        self.blocos = blocos
        t = tuple(self.b - self.a + 3)
        self.cheio = np.zeros(t, bool)
        self.tapa = np.zeros(t, bool)                                            # tapa a luz (escada e laje também)
        fonte = np.zeros(t, np.float32)
        for (x, y, z), (nome, props) in blocos.items():
            q = (x - self.a[0] + 1, y - self.a[1] + 1, z - self.a[2] + 1)
            par = tuple(sorted(props.items()))
            curto = nome.split(":")[1]
            if inteiro(nome, par):
                self.cheio[q] = self.tapa[q] = True
            elif curto.endswith(("_stairs", "_slab")) or curto in ("dirt_path", "farmland"):
                self.tapa[q] = True
            f = BRILHA.get(curto, 0)
            if props.get("lit") == "true":
                f = {"campfire": 15, "soul_campfire": 10, "furnace": 13, "smoker": 13, "blast_furnace": 13, "redstone_lamp": 15}.get(curto, 15 if "copper_bulb" in curto else 3 * int(props.get("candles", 1)) if "candle" in curto else f)
            if curto == "cave_vines" and props.get("berries") == "true":
                f = 14
            fonte[q] = f
        self.fonte = fonte
        ceu = np.zeros(t, np.float32)
        aberto = np.ones((t[0], t[2]), bool)
        for y in range(t[1] - 1, -1, -1):
            aberto &= ~self.tapa[:, y, :]
            ceu[:, y, :][aberto] = 15
        self.ceu = self._espalhar(ceu)
        self.luz = self._espalhar(fonte)

    def _espalhar(self, l):
        for _ in range(14):
            m = l.copy()
            for eixo in range(3):
                for d in (1, -1):
                    v = np.roll(l, d, eixo) - 1
                    borda = [slice(None)] * 3
                    borda[eixo] = 0 if d == 1 else -1
                    v[tuple(borda)] = 0
                    m = np.maximum(m, v)
            m[self.tapa & (self.fonte == 0)] = 0
            if np.array_equal(m, l):
                break
            l = m
        # escada e laje mostram a luz de quem está ao lado
        m = l.copy()
        for eixo in range(3):
            for d in (1, -1):
                m = np.maximum(m, np.roll(l, d, eixo))
        l[self.tapa & ~self.cheio] = m[self.tapa & ~self.cheio]
        return l

    def faces(self, corte=None):
        """Junta as faces à vista em listas grandes. corte(x, y, z) diz quem fica de fora."""
        P, S, T, UV, US, UT, TEX, OLHA, TINTA, N, Q = ([] for _ in range(11))
        a = self.a
        for (x, y, z), (nome, props) in self.blocos.items():
            if corte and corte(x, y, z):
                continue
            q = (x - a[0] + 1, y - a[1] + 1, z - a[2] + 1)
            sorte = (x * 3129871 ^ z * 116129781 ^ y) & 0x7fffffff
            sorte = (sorte * sorte * 42317861 + sorte * 11 >> 16) & 0xffff
            par = tuple(sorted(props.items()))
            meio = inteiro(nome, par)
            for p, s, t, uv, us, ut, tex, corta, olha, tinge, n in malha(nome, par, sorte):
                if corta:
                    d = LADOS[corta]
                    v = (q[0] + d[0], q[1] + d[1], q[2] + d[2])
                    viz = (x + d[0], y + d[1], z + d[2])
                    if self.cheio[v] and not (corte and corte(*viz)):
                        continue
                    if not meio and self.blocos.get(viz, ("",))[0] == nome and ("glass" in nome or "water" in nome):
                        continue
                P.append((p[0] + x, p[1] + y, p[2] + z)); S.append(s); T.append(t); UV.append(uv); US.append(us); UT.append(ut)
                TEX.append(tex); OLHA.append(olha); TINTA.append(tinta(nome, tinge)); N.append(n)
                d = LADOS[_lado_de(n)]
                beira = sum(v * (c - .5) for v, c in zip(d, p)) > .499              # encosta na borda ou passa dela: a luz é a do vizinho
                Q.append((q[0], q[1], q[2], corta is not None or beira))
        return tuple(np.array(v, np.float64) for v in (P, S, T, UV, US, UT)) + (TEX, OLHA, TINTA, np.array(N), np.array(Q))

    def pintar(self, camera, larg, alt, hora="dia", corte=None):
        """camera: função de pontos (n, 3) para (X, Y, W, D) e o lugar do olho (ou a direção, se for plana)."""
        P, S, T, UV, US, UT, TEX, OLHA, TINTA, N, Q = self.faces(corte)
        projetar, olho, plana = camera
        # de costas não se vê
        ver = (P + (S + T) / 2 - olho if not plana else np.broadcast_to(olho, P.shape))
        frente = np.einsum("ij,ij->i", ver, N) < 0
        # luz e canto escuro em cada canto da face
        dirs = np.array([LADOS[o] for o in map(_lado_de, N)])
        base = Q[:, :3] + dirs * Q[:, 3:4]
        su, tu = S / np.maximum(np.linalg.norm(S, axis=1, keepdims=True), 1e-9), T / np.maximum(np.linalg.norm(T, axis=1, keepdims=True), 1e-9)
        su, tu = np.rint(su).astype(int), np.rint(tu).astype(int)
        dia = {"dia": 1., "tarde": .78, "noite": .2}[hora]
        brilhos = []
        for cs, ct in ((-1, -1), (1, -1), (1, 1), (-1, 1)):                      # (s, t): origem, +s, +s+t, +t
            soma = np.zeros((len(P), 3))
            ao = np.zeros(len(P))
            for i, (ds, dt) in enumerate(((0, 0), (cs, 0), (0, ct), (cs, ct))):
                c = base + su * ds + tu * dt
                c = np.clip(c, 0, np.array(self.cheio.shape) - 1).astype(int)
                k = (c[:, 0], c[:, 1], c[:, 2])
                fechado = self.cheio[k]
                ceu = np.where(fechado, self.ceu[tuple(np.clip(base, 0, np.array(self.cheio.shape) - 1).astype(int).T)], self.ceu[k])
                luz = np.where(fechado, self.luz[tuple(np.clip(base, 0, np.array(self.cheio.shape) - 1).astype(int).T)], self.luz[k])
                ao += np.where(fechado, .2, 1.) / 4
                f = lambda l: (l / 15) / (4 - 3 * (l / 15))
                cor_ceu = {"dia": (1., 1., 1.), "tarde": (1.05, .86, .7), "noite": (.45, .55, .95)}[hora]
                cl = np.stack([f(ceu) * dia * v for v in cor_ceu], -1) + np.stack([f(luz) * v for v in (1.1, .92, .68)], -1)
                soma += np.maximum(cl, .045) / 4
            brilhos.append(np.minimum(soma, 1.12) * ao[:, None])
        brilhos = np.stack(brilhos, 1)
        ceu = {"dia": (150, 195, 245), "tarde": (240, 170, 120), "noite": (14, 18, 40)}[hora]
        img = np.empty((alt, larg, 3), np.float32)
        img[:] = ceu
        prof = np.full((alt, larg), np.inf, np.float32)
        A, B, C = projetar(P, 1), projetar(S, 0), projetar(T, 0)
        depois = []
        for i in np.nonzero(frente)[0]:
            agua = TEX[i] == "minecraft:block/water_still" or (isinstance(TEX[i], str) and "glass" in TEX[i])
            if agua:
                depois.append(i)
                continue
            self._face(img, prof, A[i], B[i], C[i], UV[i], US[i], UT[i], TEX[i], SOMBRA[OLHA[i]], TINTA[i], brilhos[i], 1.)
        for i in depois:
            self._face(img, prof, A[i], B[i], C[i], UV[i], US[i], UT[i], TEX[i], SOMBRA[OLHA[i]], TINTA[i], brilhos[i], .68)
        return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))

    @staticmethod
    def _face(img, prof, a, b, c, uv, us, ut, tex, sombra, tinge, brilho, forca):
        w = np.array((a[2], a[2] + b[2], a[2] + c[2], a[2] + b[2] + c[2]))
        if w.min() <= .05:
            return
        px = np.array((a[0], a[0] + b[0], a[0] + c[0], a[0] + b[0] + c[0])) / w
        py = np.array((a[1], a[1] + b[1], a[1] + c[1], a[1] + b[1] + c[1])) / w
        alt, larg = prof.shape
        x0, x1 = max(0, int(math.floor(px.min()))), min(larg, int(math.ceil(px.max())) + 1)
        y0, y1 = max(0, int(math.floor(py.min()))), min(alt, int(math.ceil(py.max())) + 1)
        if x0 >= x1 or y0 >= y1:
            return
        H = np.array(((a[0], b[0], c[0]), (a[1], b[1], c[1]), (a[2], b[2], c[2])))
        det = np.linalg.det(H)
        if abs(det) < 1e-12:
            return
        I = np.linalg.inv(H)
        X, Y = np.arange(x0, x1) + .5, (np.arange(y0, y1) + .5)[:, None]
        k = I[0, 0] * X + I[0, 1] * Y + I[0, 2]
        with np.errstate(divide="ignore", invalid="ignore"):
            s = (I[1, 0] * X + I[1, 1] * Y + I[1, 2]) / k
            t = (I[2, 0] * X + I[2, 1] * Y + I[2, 2]) / k
        d = a[3] + s * b[3] + t * c[3]
        z = prof[y0:y1, x0:x1]
        e = 1e-6
        m = (k > 0) & (s >= -e) & (s <= 1 + e) & (t >= -e) & (t <= 1 + e) & (d < z)
        if not m.any():
            return
        s, t = np.clip(s[m], 0, 1), np.clip(t[m], 0, 1)
        if isinstance(tex, tuple):
            cor = np.broadcast_to(np.array(tex, np.float32), (len(s), 3))
        else:
            im = textura(tex)
            h, l = im.shape[:2]
            u = np.clip(((uv[0] + s * us[0] + t * ut[0]) * l).astype(int), 0, l - 1)
            v = np.clip(((uv[1] + s * us[1] + t * ut[1]) * h).astype(int), 0, h - 1)
            q = im[v, u]
            opaco = q[:, 3] > (25 if forca == 1. else -1)
            if not opaco.all():
                onde = np.nonzero(m)
                m = np.zeros_like(m)
                m[onde[0][opaco], onde[1][opaco]] = True
                q, s, t = q[opaco], s[opaco], t[opaco]
                if not len(q):
                    return
            cor = q[:, :3]
        if tinge:
            cor = cor * (np.array(tinge, np.float32) / 255)
        br = ((1 - s) * (1 - t))[:, None] * brilho[0] + (s * (1 - t))[:, None] * brilho[1] + (s * t)[:, None] * brilho[2] + ((1 - s) * t)[:, None] * brilho[3]
        cor = cor * br * sombra
        alvo = img[y0:y1, x0:x1]
        if forca == 1.:
            alvo[m] = cor
            z[m] = d[m]
        else:
            alvo[m] = alvo[m] * (1 - forca) + cor * forca
            z[m] = d[m]


# ------------------------------------------------------------------ câmeras
def _base(giro, desce):
    g, d = math.radians(giro), math.radians(desce)
    para = np.array((math.sin(g) * math.cos(d), -math.sin(d), math.cos(g) * math.cos(d)))    # para onde olha
    lado = np.array((-math.cos(g), 0, math.sin(g)))
    cima = np.cross(lado, para)
    return lado, cima, para


def aerea(meio, giro, desce, escala, larg, alt):
    """Sem perspectiva (como uma maquete). giro 0 olha para o sul, 90 para o leste; escala = pixels por bloco."""
    lado, cima, para = _base(giro, desce)

    def projetar(p, ponto):
        q = p - np.array(meio) if ponto else p
        return np.stack((q @ lado * escala + (larg / 2 if ponto else 0), -(q @ cima) * escala + (alt / 2 if ponto else 0), np.full(len(p), 1. if ponto else 0.), q @ para), -1)
    return projetar, para, True


def olho(de, para, larg, alt, abre=70):
    """Com perspectiva, como quem está lá: de e para são pontos do mundo."""
    d = np.array(para, float) - np.array(de, float)
    giro, desce = math.degrees(math.atan2(d[0], d[2])), -math.degrees(math.atan2(d[1], math.hypot(d[0], d[2])))
    lado, cima, frente = _base(giro, desce)
    f = alt / 2 / math.tan(math.radians(abre) / 2)
    o = np.array(de, float)

    def projetar(p, ponto):
        q = p - o if ponto else p
        w = q @ frente
        return np.stack((q @ lado * f + w * larg / 2, -(q @ cima) * f + w * alt / 2, w, w), -1)
    return projetar, o, False


def de_nbt(d):
    """Os blocos de um .nbt lido; o encaixe vira o que fica no lugar dele."""
    r = {}
    pal = d["palette"]
    for b in d["blocks"]:
        p = pal[b["state"]]
        nome, props = p["Name"], p.get("Properties", {})
        if nome == "minecraft:jigsaw":
            fica = b["nbt"]["final_state"]
            nome, _, resto = fica.partition("[")
            props = dict(par.split("=") for par in resto.rstrip("]").split(",")) if resto else {}
            nome = jogo.ident(nome)
        r[tuple(b["pos"])] = (nome, props)
    return r


def folha(fotos, colunas=2, fundo=(24, 24, 28)):
    larg, alt = max(f.width for f in fotos), max(f.height for f in fotos)
    linhas = -(-len(fotos) // colunas)
    r = Image.new("RGB", (larg * colunas + 4 * (colunas - 1), alt * linhas + 4 * (linhas - 1)), fundo)
    for i, f in enumerate(fotos):
        r.paste(f, (i % colunas * (larg + 4), i // colunas * (alt + 4)))
    return r
