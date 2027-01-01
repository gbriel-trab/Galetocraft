"""Ateliê de móveis: blocos esculpidos no mesmo jeito e com os mesmos materiais do ateliê de gente (gente.py).

Um {@link Movel} é um Boneco sem ossos: a frente é -z, x cresce para a esquerda de quem está atrás do balcão, o chão é 0 e o
bloco vai de -8 a 8. Cada peça pode girar à vontade. Sai em models/block/<pasta>/<nome>.json e textures/block/<pasta>/<nome>.png,
de frente para o norte.
"""
import json

import numpy as np
from PIL import Image

import render_geo
from gente import FACES, RECURSOS, Boneco, rgb

LADO = {"frente": "north", "tras": "south", "direita": "east", "esquerda": "west", "cima": "up", "baixo": "down"}
# os cantos de cada face na ordem em que o jogo põe (u1, v1), (u1, v2), (u2, v2): 0 = menor, 1 = maior (x, y, z)
CANTOS = {"down": ((0, 0, 1), (0, 0, 0), (1, 0, 0)), "up": ((0, 1, 0), (0, 1, 1), (1, 1, 1)), "north": ((1, 1, 0), (1, 0, 0), (0, 0, 0)),
          "south": ((0, 1, 1), (0, 0, 1), (1, 0, 1)), "west": ((0, 1, 0), (0, 0, 0), (0, 0, 1)), "east": ((1, 1, 1), (1, 0, 1), (1, 0, 0))}


class Movel(Boneco):
    def __init__(self, nome, folha=128, fechado=False):
        super().__init__(nome, folha)
        self.fechado = fechado
        self.pinturas = []
        self.tingidas = []  # as peças pintadas em branco que o jogo tinge da cor de cada bloco
        self.osso("movel")

    def peca(self, origem, tam, nome=None, inflar=0.0, giro=None, pivo=None):
        return self.caixa("movel", origem, tam, nome, inflar, giro, pivo)

    def tingir(self, *args, **kw):
        """Uma peça pintada em tons de branco: quem lhe dá a cor é o jogo, bloco por bloco."""
        q = self.peca(*args, **kw)
        self.tingidas.append(self.ossos["movel"]["cubes"][-1])
        return q

    def pintura(self, lado, de, ate, linhas, cores):
        """Um desenho fino colado num lado: quantos pontos tiver, ele se ajusta ao retângulo. {@code de, ate}: no espaço do bloco (0 a 16)."""
        w, h = len(linhas[0]), len(linhas)
        u, v = self._lugar(w, h)
        for y, l in enumerate(linhas):
            for x, c in enumerate(l):
                if c in cores:
                    self.px[u + x, v + y] = (*rgb(cores[c]), 255)
        self.pinturas.append({"from": list(de), "to": list(ate), "faces": {lado: {"uv": [t * 16 / self.lado for t in (u, v, u + w, v + h)], "texture": "#movel"}}})
        return self

    def _aceso(self, c):
        return any(self.luz[x, y][3] for f in FACES for x0, y0, w, h in [c.face(f)] for x in range(x0, x0 + w) for y in range(y0, y0 + h))

    def bloco(self, textura):
        """O modelo no formato de bloco do Minecraft."""
        self._finas()
        k = 16 / self.lado
        num = lambda v: round(v, 4) + 0.0
        elementos = []
        for cubo, c in zip(self.ossos["movel"]["cubes"], self.caixas.values()):
            tinta = {"tintindex": 0} if cubo in self.tingidas else {}
            (x, y, z), (w, h, d), i = cubo["origin"], cubo["size"], cubo.get("inflate", 0)
            de, ate = (8 - x - w - i, y - i, 8 + z - i), (8 - x + i, y + h + i, 8 + z + d + i)
            faces, folha = {}, render_geo.uv_caixa(c.u, c.v, c.tam, False)
            for lado, nome in LADO.items():
                fx, fy, fw, fh = c.face(lado)
                if not fw or not fh or not any(self.px[a, b][3] for a in range(fx, fx + fw) for b in range(fy, fy + fh)):
                    continue
                # onde ficam (0,0), (1,0) e (0,1) do recorte da folha, em cantos do bloco
                p0, pu, pv = (np.array(render_geo.canto(nome, (0, 0, 0), (1, 1, 1), a, b), float) for a, b in ((0, 0), (1, 0), (0, 1)))
                uv = [(float(np.dot(np.array(q) - p0, pu - p0)), float(np.dot(np.array(q) - p0, pv - p0))) for q in CANTOS[nome]]
                assert uv[1] == (uv[0][0], uv[2][1]), (lado, uv)
                u1, v1, u2, v2 = folha[nome]
                faces[nome] = {"uv": [num(v * k) for a, b in (uv[0], uv[2]) for v in (u1 + a * (u2 - u1), v1 + b * (v2 - v1))], "texture": "#movel", **tinta}
            if not faces:
                continue
            e = {"from": [num(v) for v in de], "to": [num(v) for v in ate], "faces": faces}
            assert all(-16 <= v <= 32 for v in e["from"] + e["to"]), f"{self.nome}: peça fora do bloco {e['from']} {e['to']}"
            if "rotation" in cubo:
                (a, b, g), (px, py, pz) = cubo["rotation"], cubo["pivot"]
                e["rotation"] = {"origin": [num(8 - px), num(py), num(8 + pz)], "x": num(-a), "y": num(-b), "z": num(g)}
            if self._aceso(c):
                e.update(light_emission=13, shade=False)
            elementos.append(e)
        elementos += self.pinturas
        return {"parent": "minecraft:block/block", "ambientocclusion": False, "gui_light": "front", "display": {
            "gui": {"rotation": [22, 208, 0], "translation": [0, -2.6, 0], "scale": [0.5, 0.5, 0.5]}, "ground": {"translation": [0, 2, 0], "scale": [0.3, 0.3, 0.3]},
            "firstperson_righthand": {"rotation": [0, 200, 0], "translation": [0, 1, 0], "scale": [0.36, 0.36, 0.36]}, "firstperson_lefthand": {"rotation": [0, 160, 0], "translation": [0, 1, 0], "scale": [0.36, 0.36, 0.36]}},
            "textures": {"particle": "#movel", "movel": textura}, "elements": elementos}

    def salvar_bloco(self, pasta, sufixo=""):
        m, t = RECURSOS / "models/block" / pasta, RECURSOS / "textures/block" / pasta
        m.mkdir(parents=True, exist_ok=True), t.mkdir(parents=True, exist_ok=True)
        modelo = self.bloco(f"galetocraft:block/{pasta}/{self.nome}{sufixo}")
        (m / f"{self.nome}{sufixo}.json").write_text(json.dumps(modelo, separators=(",", ":")) + "\n", encoding="utf-8")
        self.img.save(t / f"{self.nome}{sufixo}.png", optimize=True)
        return self


def faces_do_bloco(modelo, lado):
    """O arquivo do bloco de volta em faces, para conferir a exportação com o mesmo desenhista (e não o Movel que a gerou)."""
    faces = []
    for e in modelo["elements"]:
        de, ate = np.array(e["from"], float) - (8, 0, 8), np.array(e["to"], float) - (8, 0, 8)
        r = e.get("rotation")
        for nome, f in e["faces"].items():
            q = [np.where(np.array(c) > 0, ate, de) for c in CANTOS[nome]]
            pts = [q[0], q[0] + (q[2] - q[1]), q[1]]
            n = np.array(render_geo.NORMAL[nome], float)
            if r:
                R, o = render_geo.rot(r["x"], r["y"], r["z"]), np.array(r["origin"], float) - (8, 0, 8)
                pts, n = [R @ (p - o) + o for p in pts], R @ n
            faces.append((pts, [v * lado / 16 for v in f["uv"]], n))
    return faces


def ver_bloco(movel, saida, escala=9, vistas=((0, 0), (32, -22), (-32, -22), (180, -20))):
    faces = faces_do_bloco(movel.bloco("x"), movel.lado)
    tex = np.asarray(movel.img).astype(np.float32)
    ims = [render_geo.desenhar(faces, tex, y, p, escala, (150, 176, 140)) for y, p in vistas]
    f = Image.new("RGB", (sum(i.width for i in ims), max(i.height for i in ims)), (150, 176, 140))
    x = 0
    for i in ims:
        f.paste(i, (x, f.height - i.height))
        x += i.width
    f.save(saida)
    return f
