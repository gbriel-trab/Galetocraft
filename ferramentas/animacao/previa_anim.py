"""Prévia de animação: desenha o modelo do jogo (.geo.json + textura) posado por uma animação (.animation.json)
em vários instantes, e grava uma FOLHA de quadros (PNG) e/ou um GIF. É assim que reviso cada animação antes de
mandar para o jogo: o desenho segue as mesmas contas do GeckoLib (ver bedrock.py).

Uso:
  python ferramentas/animacao/previa_anim.py <id> <animação> [opções]
    --vista lado|frente|3-4|tras|cima   (padrão: 3-4)       --quadros N   (padrão: 12)
    --gif saida.gif                     --folha saida.png   --escala px_por_unidade (padrão: 6)
    --anim arquivo.animation.json        (padrão: o do mod)  --tempo t (um quadro só, em segundos)
Exemplo: python ferramentas/animacao/previa_anim.py manequim ground_walk --vista lado --gif andar.gif
           --geo M/manequim.geo.json --textura M/manequim.png --anim M/manequim.animation.json   (M = ferramentas/animacao/manequim)
"""
import argparse, math, sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont

def _fonte(tam):
    """DejaVu (tem ç, ã, ó...) quando existir; senão a fonte embutida do PIL."""
    for c in ("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", "DejaVuSans.ttf"):
        try: return ImageFont.truetype(c, tam)
        except OSError: pass
    return ImageFont.load_default()

AQUI = Path(__file__).resolve().parent
sys.path.insert(0, str(AQUI))
import bedrock

RAIZ = AQUI.parent.parent
ASSETS = RAIZ / "galetocraft" / "src" / "main" / "resources" / "assets" / "galetocraft"
FUNDO = (30, 33, 39)
VISTAS = {"frente": (0, -6), "lado": (90, -4), "3-4": (35, -12), "tras": (180, -8), "cima": (35, -55),
          "lado_e": (-90, -4)}

def rot(rx, ry, rz):
    """Mesma rotação do Blockbench/GeckoLib, em graus: M = Rz·Ry·Rx."""
    a, b, c = (math.radians(v) for v in (rx, ry, rz))
    Rx = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    Ry = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    Rz = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return Rz @ Ry @ Rx

def _canto(face, de, ate, u, v):
    (x1, y1, z1), (x2, y2, z2) = de, ate
    dx, dy, dz = x2 - x1, y2 - y1, z2 - z1
    return {"north": (x2 - u * dx, y2 - v * dy, z1), "south": (x1 + u * dx, y2 - v * dy, z2),
            "east": (x2, y2 - v * dy, z2 - u * dz), "west": (x1, y2 - v * dy, z1 + u * dz),
            "up": (x1 + u * dx, y2, z1 + v * dz), "down": (x1 + u * dx, y1, z2 - v * dz)}[face]

NORMAL = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}

class Modelo:
    """Quadradinhos de textura (um por texel visível) de cada osso, no espaço do modelo em repouso."""
    def __init__(self, geo, textura):
        self.ossos, _ = bedrock.carregar_geo(geo)
        tex = np.asarray(Image.open(textura).convert("RGBA"))
        H, W = tex.shape[:2]
        self.quads = {}
        for nome, o in self.ossos.items():
            P, C, N = [], [], []
            for c in o["cubos"]:
                R = rot(*c["rot"]); piv = np.array(c["pivo"], float)
                for face, (u1, v1, u2, v2) in c["uv"].items():
                    nu, nv = round(abs(u2 - u1)), round(abs(v2 - v1))
                    if nu == 0 or nv == 0: continue
                    su, sv = (1 if u2 > u1 else -1), (1 if v2 > v1 else -1)
                    n = R @ np.array(NORMAL[face], float)
                    for a in range(nu):
                        for b in range(nv):
                            px = int(math.floor(u1 + su * (a + .5))); py = int(math.floor(v1 + sv * (b + .5)))
                            if not (0 <= px < W and 0 <= py < H): continue
                            cor = tex[py, px]
                            if cor[3] == 0: continue
                            cantos = [_canto(face, c["de"], c["ate"], fu, fv) for fu, fv in
                                      ((a / nu, b / nv), ((a + 1) / nu, b / nv), ((a + 1) / nu, (b + 1) / nv), (a / nu, (b + 1) / nv))]
                            P.append([(R @ (np.array(p) - piv)) + piv for p in cantos]); C.append(cor[:3]); N.append(n)
            if P: self.quads[nome] = (np.array(P), np.array(C, float), np.array(N))
        self.filhos = {}
        for nome, o in self.ossos.items(): self.filhos.setdefault(o["pai"], []).append(nome)

    def posar(self, pose):
        """pose: {osso: (rot, pos, esc)} (offsets, como sai de Animacao.amostrar). Devolve P, C, N do modelo todo."""
        Ps, Cs, Ns = [], [], []
        def andar(nome, A, t):
            o = self.ossos[nome]; piv = np.array(o["pivo"], float)
            r, p, s = pose.get(nome, ((0, 0, 0), (0, 0, 0), (1, 1, 1)))
            Rl = rot(*(o["rot"][i] + r[i] for i in range(3))) @ np.diag(s)
            # p' = T(p) · T(piv) · R · S · T(-piv)
            tl = np.array(p, float) + piv - Rl @ piv
            A2, t2 = A @ Rl, A @ tl + t
            if nome in self.quads:
                P, C, N = self.quads[nome]
                Ps.append(P @ A2.T + t2); Cs.append(C)
                Nn = N @ A2.T; Ns.append(Nn / np.linalg.norm(Nn, axis=1, keepdims=True))
            for f in self.filhos.get(nome, []): andar(f, A2, t2)
        for raiz in self.filhos.get(None, []): andar(raiz, np.eye(3), np.zeros(3))
        return np.concatenate(Ps), np.concatenate(Cs), np.concatenate(Ns)

def projetar(P, N, yaw, pitch):
    V = rot(pitch, 0, 0) @ rot(0, yaw, 0)
    return P @ V.T, N @ V.T

def desenhar(quadros, yaw, pitch, escala=6, margem=16, rotulos=None, chao=True):
    """quadros: lista de (P, C, N). Todos com o mesmo enquadramento (o boneco não 'pula' entre quadros)."""
    proj = [(projetar(P, N, yaw, pitch), C) for P, C, N in quadros]
    xs = np.concatenate([-pp[:, :, 0].ravel() for (pp, _), _ in proj]); ys = np.concatenate([-pp[:, :, 1].ravel() for (pp, _), _ in proj])
    x0, x1, y0, y1 = xs.min(), xs.max(), ys.min(), ys.max()
    W = int((x1 - x0) * escala) + 2 * margem; H = int((y1 - y0) * escala) + 2 * margem + (14 if rotulos else 0)
    imgs = []
    for k, ((pp, nn), C) in enumerate(proj):
        img = Image.new("RGB", (W, H), FUNDO); d = ImageDraw.Draw(img)
        if chao:   # linha do chão (y = 0 do modelo), para ver se os pés afundam ou flutuam
            V = rot(pitch, 0, 0) @ rot(0, yaw, 0); g = V @ np.array([0, 0, 0.0])
            yc = (-g[1] - y0) * escala + margem
            d.line([(0, yc), (W, yc)], fill=(70, 76, 88))
        vis = nn[:, 2] < -1e-6
        luz = 0.6 * nn[:, 0] ** 2 + 0.8 * nn[:, 2] ** 2 + np.where(nn[:, 1] > 0, 1.0, 0.5) * nn[:, 1] ** 2
        cores = np.clip(C * luz[:, None], 0, 255).astype(int)
        prof = pp[:, :, 2].mean(axis=1)
        ordem = [i for i in np.argsort(-prof) if vis[i]]
        sx = (-pp[:, :, 0] - x0) * escala + margem; sy = (-pp[:, :, 1] - y0) * escala + margem
        for i in ordem:
            cor = tuple(cores[i])
            d.polygon(list(zip(sx[i], sy[i])), fill=cor, outline=cor)
        if rotulos: d.text((6, H - 15), rotulos[k], fill=(215, 215, 215), font=_fonte(11))
        imgs.append(img)
    return imgs

def folha(imgs, colunas=6, titulo=None):
    w, h = imgs[0].size; linhas = math.ceil(len(imgs) / colunas); topo = 22 if titulo else 0
    F = Image.new("RGB", (w * min(colunas, len(imgs)), h * linhas + topo), (22, 24, 29))
    for i, im in enumerate(imgs): F.paste(im, ((i % colunas) * w, topo + (i // colunas) * h))
    if titulo: ImageDraw.Draw(F).text((8, 3), titulo, fill=(235, 235, 235), font=_fonte(14))
    return F

def compor(M, base, acao, t):
    """Pose com uma ação ADITIVA por cima de um laço, como o GeckoLib 5.4.5 faz (AnimationProcessor, additive):
    rotação = laço + ação - repouso do osso (sim, ele subtrai o repouso: o gerador compensa), posição somada,
    escala multiplicada. Ossos que a ação não toca ficam com o laço."""
    pb = base.amostrar(t) if base else {}
    pa = acao.amostrar(t)
    saida = dict(pb)
    for n, (r, p, s) in pa.items():
        if n not in M.ossos: continue
        rb, pbs, sb = pb.get(n, ((0, 0, 0), (0, 0, 0), (1, 1, 1)))
        rr = M.ossos[n]["rot"]
        saida[n] = (tuple(rb[i] + r[i] - rr[i] for i in range(3)), tuple(pbs[i] + p[i] for i in range(3)),
                    tuple(sb[i] * s[i] for i in range(3)))
    return saida

def renderizar(id_, nome, vista="3-4", quadros=12, escala=6, anim=None, tempos=None, geo=None, textura=None, base=None):
    geo = geo or ASSETS / f"geckolib/models/entity/{id_}.geo.json"
    textura = textura or ASSETS / f"textures/entity/{id_}.png"
    anim = anim or ASSETS / f"geckolib/animations/entity/{id_}.animation.json"
    M = Modelo(geo, textura)
    A = bedrock.carregar_animacoes(anim)[nome]
    if tempos is None:
        fim = A.duracao
        tempos = [fim * k / quadros for k in range(quadros)] if A.loop else [fim * k / (quadros - 1) for k in range(quadros)]
    if base:   # ação aditiva sobre um laço (ex.: physical por cima de ground_idle)
        B = bedrock.carregar_animacoes(anim)[base]
        poses = [M.posar(compor(M, B, A, t)) for t in tempos]
    else:
        poses = [M.posar(A.amostrar(t)) for t in tempos]
    yaw, pitch = VISTAS[vista]
    return desenhar(poses, yaw, pitch, escala=escala, rotulos=[f"{nome} t={t:.2f}s" for t in tempos]), A

if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("id"); ap.add_argument("animacao")
    ap.add_argument("--vista", default="3-4", choices=list(VISTAS)); ap.add_argument("--quadros", type=int, default=12)
    ap.add_argument("--gif"); ap.add_argument("--folha"); ap.add_argument("--escala", type=float, default=6)
    ap.add_argument("--anim"); ap.add_argument("--tempo", type=float); ap.add_argument("--colunas", type=int, default=6)
    ap.add_argument("--base", help="laço por baixo de uma ação aditiva (ex.: ground_idle)")
    ap.add_argument("--geo", help="modelo fora do mod (padrão: assets/.../<id>.geo.json)")
    ap.add_argument("--textura", help="textura fora do mod (padrão: assets/.../<id>.png)")
    a = ap.parse_args()
    tempos = [a.tempo] if a.tempo is not None else None
    if a.gif and tempos is None:   # GIF a 20 quadros por segundo (o tick do Minecraft)
        A0 = bedrock.carregar_animacoes(a.anim or ASSETS / f"geckolib/animations/entity/{a.id}.animation.json")[a.animacao]
        n = max(2, round(A0.duracao * 20)); tempos = [A0.duracao * k / n for k in range(n + (0 if A0.loop else 1))]
    imgs, A = renderizar(a.id, a.animacao, a.vista, a.quadros, a.escala, a.anim, tempos, geo=a.geo, textura=a.textura, base=a.base)
    if a.gif:
        imgs[0].save(a.gif, save_all=True, append_images=imgs[1:], duration=50, loop=0)
        print("gif ->", a.gif, len(imgs), "quadros")
    if a.folha or not a.gif:
        saida = a.folha or f"{a.id}_{a.animacao}.png"
        passo = max(1, len(imgs) // 12) if a.gif else 1
        folha(imgs[::passo], a.colunas, f"{a.id} · {a.animacao} · {A.duracao:.2f}s · {'laço' if A.loop else 'uma vez'} · vista {a.vista}").save(saida)
        print("folha ->", saida)
