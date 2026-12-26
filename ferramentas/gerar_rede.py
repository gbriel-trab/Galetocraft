"""A rede do terreiro: um pano listrado e comprido, preso pelas duas pontas, que ocupa três blocos entre dois postes.

Uso, de dentro de ferramentas/: python3 gerar_rede.py                 grava modelos, texturas, estado e item
                                python3 gerar_rede.py --ver FOLHA.png  só desenha, para olhar

O bloco "facing=north" tem a cabeceira para o norte. As três partes são cortes do mesmo pano: a curva é uma só.
"""
import json
import math
import sys

import numpy as np
from PIL import Image, ImageDraw

import render_geo
from gente import RECURSOS, tom
from moveis import CANTOS, Movel, faces_do_bloco

PASTA = "rede"
CREME, OCRE, BARRO, MAR, VINHO, CORDA = "#F2E6C9", "#E2A33B", "#C4502F", "#2F7F86", "#7E2A2A", "#CDAE74"
# as listras correm ao comprido, de uma beira à outra
LISTRAS = [VINHO, OCRE, OCRE, CREME, MAR, MAR, CREME, BARRO, BARRO, BARRO, BARRO, CREME, MAR, MAR, CREME, OCRE, OCRE, VINHO]
PARTES = {"pe": (-24, -8), "meio": (-8, 8), "cabeca": (8, 24)}
# onde o pano é cortado em tiras: (de, até, largura do fundo, largura de cada beira, o quanto a beira se levanta)
TIRAS = [(-24, -22, 3, 0, 0), (-22, -20, 3, 1, 66), (-20, -18, 4, 2, 62), (-18, -15, 5, 3, 58), (-15, -12, 6, 4, 54), (-12, -8, 7, 5, 50),
         (-8, -4, 8, 5, 46), (-4, 0, 8, 5, 44)]
TIRAS += [(-b, -a, *r) for a, b, *r in reversed(TIRAS)]


def altura(s):
    """A curva do pano, em pixels do chão: funda no meio e alta nas pontas."""
    return 8.4 + 6.2 * abs(s / 24) ** 2.5


def giro(sobe, abre=0.0):
    """Primeiro a beira se levanta {@code abre} graus em volta do comprimento, depois a tira sobe para a frente (-z) com a curva.

    O bloco gira primeiro em x, depois em y, por fim em z: aqui se acham os três ângulos que dão o mesmo, no jeito do ateliê.
    """
    m = render_geo.rot(sobe, 0, 0) @ render_geo.rot(0, 0, -abre)
    x, y, z = math.atan2(m[2, 1], m[2, 2]), math.asin(max(-1, min(1, -m[2, 0]))), math.atan2(m[1, 0], m[0, 0])
    return -math.degrees(x), -math.degrees(y), math.degrees(z)


def pano(q, de, ate):
    """Pinta uma tira: {@code de} e {@code ate} dizem que pedaço da largura do pano ela é, de 0 a 1."""
    for face in ("cima", "baixo"):
        w, h = q.medida(face)
        for x in range(w):
            u = de + (ate - de) * (x + .5) / w
            cor = LISTRAS[min(len(LISTRAS) - 1, int(u * len(LISTRAS)))]
            for z in range(h):
                q.ponto(face, x, z, tom(cor, (-.05 if (x + z) % 2 else .04) - (.12 if face == "baixo" else 0)))


def fazer(parte):
    ini, fim = PARTES[parte]
    meio = (ini + fim) / 2
    m = Movel(parte, 128)
    for i, (a, b, fundo, beira, abre) in enumerate(TIRAS):
        if a < ini or b > fim:
            continue
        # a cabeceira é o norte, que é -z: o comprimento s vai de +z a -z
        ya, yb = altura(a), altura(b)
        z0, z1 = -(b - meio), -(a - meio)
        comp, sobe = b - a, math.degrees(math.atan2(yb - ya, b - a))
        c, y = (z0 + z1) / 2, (ya + yb) / 2
        d = comp + 1                                                # um pixel a mais fecha a emenda com a tira vizinha
        total = fundo + 2 * beira
        q = m.peca((-fundo / 2, y, c - d / 2), (fundo, 0, d), f"fundo{i}", 0.0, giro(sobe), (0, y, c))
        pano(q, beira / total, (beira + fundo) / total)
        borda(m, i, fundo, beira, abre, y, c, d, sobe, total)
    if parte != "meio":
        ponta(m, -1 if parte == "cabeca" else 1)
    return m


def borda(m, i, fundo, beira, abre, y, c, d, sobe, total):
    if not beira:
        return
    for lado in (-1, 1):                                            # x cresce para a esquerda de quem está atrás
        x0 = fundo / 2 * lado
        g = giro(sobe, abre * lado)
        q = m.peca((x0 if lado > 0 else x0 - beira, y, c - d / 2), (beira, 0, d), f"beira{i}{lado}", 0.0, g, (x0, y, c))
        pano(q, *((0, beira / total) if lado < 0 else (1 - beira / total, 1)))
        # a barra: um cordão que segura a beira, e a franja pendurada nele
        sx, sy = math.cos(math.radians(abre)) * beira, math.sin(math.radians(abre)) * beira
        bx, by = x0 + sx * lado, y + sy
        h = min(4, beira + 1)
        f = m.peca((bx, by - h, c - d / 2), (0, h, d), f"franja{i}{lado}", 0.0, giro(sobe), (bx, by, c))
        for face in ("direita", "esquerda"):
            for z in range(d):
                n = h if (z + i) % 2 else h - 1
                for k in range(n):
                    f.ponto(face, z, k, VINHO if k == 0 else OCRE if k == n - 1 else tom(CREME, -.04 * k))


def ponta(m, s):
    """Os fios que juntam o pano, o nó, a corda até o apoio e a laçada em volta de um poste (dentro de um tronco, ela some)."""
    y = altura(24) - .5
    n = m.peca((-1, altura(23) - 1, 8 * s - (2 if s > 0 else 0)), (2, 2, 2), "no", .4).pintar(CORDA, "palha")
    for lado in ("frente", "tras", "direita", "esquerda", "cima", "baixo"):
        w, h = n.medida(lado)
        n.linha(0, tom(CORDA, -.22), lado)
    m.peca((-.5, y - .5, 8 if s > 0 else -14), (1, 1, 6), "corda", .1).pintar(CORDA, "palha")
    for nome, o, t in (("a", (-3, y - 1, 13 if s > 0 else -14), (6, 2, 1)), ("b", (-3, y - 1, 18 if s > 0 else -19), (6, 2, 1)),
                       ("c", (-3, y - 1, 14 if s > 0 else -18), (1, 2, 4)), ("d", (2, y - 1, 14 if s > 0 else -18), (1, 2, 4))):
        q = m.peca(o, t, "laco" + nome, .02).pintar(CORDA, "palha")
        for lado in ("frente", "tras", "direita", "esquerda"):
            q.linha(1, tom(CORDA, -.2), lado)


# ---------------------------------------------------------------- o item: a rede inteira, pequena, num modelo só

K = 0.34


def item():
    elementos, partes = [], list(PARTES)
    for i, parte in enumerate(partes):
        for e in fazer(parte).bloco("x")["elements"]:
            leva = lambda p: [round((p[0] - 8) * K + 8, 4), round((p[1] - 11) * K + 8, 4), round((p[2] - 8 + 16 * (1 - i)) * K + 8, 4)]
            e["from"], e["to"] = leva(e["from"]), leva(e["to"])
            if "rotation" in e:
                e["rotation"]["origin"] = leva(e["rotation"]["origin"])
            for f in e["faces"].values():
                f["texture"] = f"#{parte}"
            elementos.append(e)
    return {"gui_light": "front", "textures": {p: f"galetocraft:block/{PASTA}/{p}" for p in partes} | {"particle": f"galetocraft:block/{PASTA}/meio"},
            "elements": elementos, "display": {
                "gui": {"rotation": [38, 128, 0], "scale": [1.12] * 3}, "ground": {"translation": [0, 2, 0], "scale": [.6] * 3},
                "fixed": {"rotation": [0, 90, 0], "scale": [1] * 3}, "thirdperson_righthand": {"rotation": [70, 45, 0], "translation": [0, 2.5, 1], "scale": [.6] * 3},
                "firstperson_righthand": {"rotation": [10, 60, 0], "translation": [0, 3, 0], "scale": [.7] * 3},
                "firstperson_lefthand": {"rotation": [10, 60, 0], "translation": [0, 3, 0], "scale": [.7] * 3}}}


# ---------------------------------------------------------------- os arquivos do jogo

GIROS = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def escrever(arq, d):
    arq.parent.mkdir(parents=True, exist_ok=True)
    arq.write_text(json.dumps(d, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def gravar():
    for parte in PARTES:
        fazer(parte).salvar_bloco(PASTA)
    escrever(RECURSOS / "blockstates/rede.json", {"variants": {f"facing={l},parte={parte}": {"model": f"galetocraft:block/{PASTA}/{parte}"} | ({"y": y} if y else {})
                                                               for l, y in GIROS for parte in PARTES}})
    arq = RECURSOS / "models/item/rede.json"
    arq.write_text(json.dumps(item(), separators=(",", ":")) + "\n", encoding="utf-8")
    escrever(RECURSOS / "items/rede.json", {"model": {"type": "minecraft:model", "model": "galetocraft:item/rede"}})
    escrever(RECURSOS.parent.parent / "data/galetocraft/loot_table/blocks/rede.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": "galetocraft:rede", "conditions": [
            {"condition": "minecraft:block_state_property", "block": "galetocraft:rede", "properties": {"parte": "meio"}}]}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


# ---------------------------------------------------------------- olhar

def ver(saida, escala=9, vistas=((0, 0), (90, 0), (52, -26), (60, -58), (128, -24))):
    """As três partes juntas, com um poste em cada ponta."""
    faces, folhas, y0 = [], [], 0
    for i, parte in enumerate(PARTES):
        m = fazer(parte)
        folhas.append(np.asarray(m.img).astype(np.float32))
        for pts, uv, n in faces_do_bloco(m.bloco("x"), m.lado):
            faces.append(([p + np.array([0, 0, 16 * (1 - i)], float) for p in pts], [uv[0], uv[1] + y0, uv[2], uv[3] + y0], n))
        y0 += m.lado
    poste = Image.new("RGBA", (128, 32), "#8A5F3A")
    d = ImageDraw.Draw(poste)
    for x in range(0, 128, 3):
        d.line([(x, 0), (x, 32)], "#77502F")
    folhas.append(np.asarray(poste).astype(np.float32))
    for z in (32, -32):
        a, b = np.array([-2, 0, z - 2], float), np.array([2, 24, z + 2], float)
        for nome in CANTOS:
            q = [np.where(np.array(c) > 0, b, a) for c in CANTOS[nome]]
            faces.append(([q[0], q[0] + (q[2] - q[1]), q[1]], [0, y0, 4, y0 + (24 if nome not in ("up", "down") else 4)], np.array(render_geo.NORMAL[nome], float)))
    tex = np.concatenate(folhas)
    ims = [render_geo.desenhar(faces, tex, y, p, escala, (150, 176, 140)) for y, p in vistas]
    larg = max(sum(i.width for i in ims[:2]), sum(i.width for i in ims[2:4]), ims[4].width)
    f = Image.new("RGB", (larg, max(i.height for i in ims[:2]) + max(i.height for i in ims[2:4]) + ims[4].height), (150, 176, 140))
    x = 0
    for i in ims[:2]:
        f.paste(i, (x, 0))
        x += i.width
    y, x = max(i.height for i in ims[:2]), 0
    for i in ims[2:4]:
        f.paste(i, (x, y))
        x += i.width
    f.paste(ims[4], (0, y + max(i.height for i in ims[2:4])))
    f.save(saida)


if __name__ == "__main__":
    if sys.argv[1:2] == ["--ver"]:
        ver(sys.argv[2])
        print({p: len(fazer(p).caixas) for p in PARTES})
    else:
        gravar()
