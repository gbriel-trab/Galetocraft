"""Os itens do mod em 3D de verdade: na mão, no chão e na estante cada um é uma escultura de cubinhos; na mochila continua o desenho dele.

Uso: python ferramentas/itens3d.py                       grava tudo
     python ferramentas/itens3d.py --ver folha.png [nome ...]   só a folha de conferência

A massa é um bloco de 32 x 32 x 32 cubinhos de meio pixel: x para a direita, y para cima, z para quem olha. As receitas estão em
itens3d_receitas.py. Cada face que se vê vira um retângulo com o pedaço de textura dele; o que fica por dentro não é gravado.
"""
import json
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

RAIZ = Path(__file__).resolve().parent.parent
ASSETS = RAIZ / "galetocraft/src/main/resources/assets/galetocraft"
N = 32


def rgb(h):
    h = h.lstrip("#")
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float)


class Massa:
    """Põe, pinta e tira cubinhos. Todo ponto é contado do canto de baixo, da esquerda e do fundo (0 a 32)."""

    def __init__(s, nome):
        s.nome = nome
        s.x, s.y, s.z = np.mgrid[0:N, 0:N, 0:N] + 0.5
        s.cheio = np.zeros((N, N, N), bool)
        s.cor = np.zeros((N, N, N, 3))
        s.liso = np.zeros((N, N, N), bool)
        s.sorte = np.random.default_rng(sum(map(ord, nome)))
        s.ruido = s.sorte.random((N, N, N))

    # ------------------------------------------------ formas: devolvem quais cubinhos
    def _de(s, c, rot):
        p = [s.x - c[0], s.y - c[1], s.z - c[2]]
        for e, (i, j) in ((2, (0, 1)), (1, (2, 0)), (0, (1, 2))):
            a = math.radians(-rot[e])
            p[i], p[j] = p[i] * math.cos(a) - p[j] * math.sin(a), p[i] * math.sin(a) + p[j] * math.cos(a)
        return p

    def caixa(s, c, l, rot=(0, 0, 0)):
        u = s._de(c, rot)
        return (abs(u[0]) <= l[0] / 2) & (abs(u[1]) <= l[1] / 2) & (abs(u[2]) <= l[2] / 2)

    def ovo(s, c, r, rot=(0, 0, 0)):
        r = r if hasattr(r, "__len__") else (r, r, r)
        u = s._de(c, rot)
        return (u[0] / r[0]) ** 2 + (u[1] / r[1]) ** 2 + (u[2] / r[2]) ** 2 <= 1

    def torno(s, perfil, c=(16, 16), dentro=False):
        """Barro no torno: {perfil} são pares (altura, raio), de baixo para cima."""
        h, r = zip(*perfil)
        raio = np.interp(s.y, h, r)
        return (np.hypot(s.x - c[0], s.z - c[1]) <= raio) & (s.y >= h[0]) & (s.y <= h[-1])

    def tubo(s, pts, r):
        """Um cordão pelos pontos; {r} é um número ou uma conta de 0 a 1."""
        f = r if callable(r) else (lambda t: r)
        d = [math.dist(a, b) for a, b in zip(pts, pts[1:])]
        soma, ja, m = sum(d) or 1, 0.0, np.zeros((N, N, N), bool)
        for a, b, q in zip(pts, pts[1:], d):
            v = [b[i] - a[i] for i in range(3)]
            k = sum(t * t for t in v) or 1
            t = np.clip(((s.x - a[0]) * v[0] + (s.y - a[1]) * v[1] + (s.z - a[2]) * v[2]) / k, 0, 1)
            longe = np.sqrt((s.x - a[0] - t * v[0]) ** 2 + (s.y - a[1] - t * v[1]) ** 2 + (s.z - a[2] - t * v[2]) ** 2)
            m |= longe <= np.vectorize(f, otypes=[float])((ja + t * q) / soma) if callable(r) else longe <= r
            ja += q
        return m

    def aro(s, c, R, r, rot=(0, 0, 0)):
        """Uma argola deitada; {r} pode ser (para os lados, para cima)."""
        a, b = r if hasattr(r, "__len__") else (r, r)
        u = s._de(c, rot)
        return ((np.hypot(u[0], u[2]) - R) / a) ** 2 + (u[1] / b) ** 2 <= 1

    # ------------------------------------------------ mãos
    def poe(s, m, cor, grao=0.07, liso=False):
        s.cheio |= m
        s.pinta(m, cor, grao, liso)
        return s

    def pinta(s, m, cor, grao=0.07, liso=False):
        m = m & s.cheio
        s.cor[m] = rgb(cor) * (1 + (s.ruido[m][:, None] - 0.5) * 2 * grao)
        s.liso[m] = liso
        return s

    def tira(s, m):
        s.cheio &= ~m
        return s

    def pingos(s, m, cores, chance, grao=0.05):
        """Salpica: cada cubinho da {m} que já existe tem esta chance de ganhar uma das cores."""
        q = s.sorte.random((N, N, N))
        onde = np.argwhere(m & s.cheio & (q < chance))
        for i, (a, b, c) in enumerate(onde):
            s.cor[a, b, c] = rgb(cores[i % len(cores)]) * (1 + (s.ruido[a, b, c] - 0.5) * grao)
        return s

    def pele(s, m, fundo=1.0):
        """Só a casca de cima da {m}."""
        cima = np.zeros_like(s.cheio)
        cima[:, :-1] = s.cheio[:, 1:]
        return m & s.cheio & ~cima

    def desenho(s, caminho, espessura, z=16, curva=None):
        """O próprio desenho do item, com corpo. {espessura(fundo, x, y)} é meia grossura; {curva(x, y)} empurra para a frente ou para trás."""
        im = Image.open(ASSETS / "textures/item" / (caminho + ".png")).convert("RGBA")
        a = np.asarray(im.crop((0, 0, N, N)), float)[::-1].transpose(1, 0, 2)
        tem = a[..., 3] > 127
        dist = np.where(tem, 99, 0)
        for _ in range(N):
            v = np.pad(dist, 1)
            dist = np.where(tem, np.minimum.reduce([v[:-2, 1:-1], v[2:, 1:-1], v[1:-1, :-2], v[1:-1, 2:]]) + 1, 0)
        gx, gy = np.mgrid[0:N, 0:N] + 0.5
        meia = np.vectorize(espessura, otypes=[float])(dist, gx, gy)
        para = np.vectorize(curva, otypes=[float])(gx, gy) if curva else np.zeros((N, N))
        m = tem[:, :, None] & (abs(s.z - z - para[:, :, None]) <= meia[:, :, None])
        s.cheio |= m
        s.cor[m] = np.repeat(a[:, :, None, :3], N, axis=2)[m]
        s.liso |= m
        return s

    # ------------------------------------------------ acabamento
    def centra(s):
        q = np.argwhere(s.cheio)
        lo, hi = q.min(0), q.max(0) + 1
        for e in range(3):
            d = (N - (hi[e] - lo[e])) // 2 - lo[e]
            for nome in ("cheio", "cor", "liso"):
                setattr(s, nome, np.roll(getattr(s, nome), d, axis=e))
        s.alto = int(hi[1] - lo[1])
        return s

    def tons(s):
        """Luz de pintura: topo claro, pé e cantos escuros, em degraus, como num desenho de pixel."""
        c, t = np.pad(s.cheio, 1), np.ones((N, N, N))
        cima, baixo = c[1:-1, 2:, 1:-1], c[1:-1, :-2, 1:-1]
        t += np.where(~cima, 0.09, 0) - np.where(cima & ~baixo, 0.10, 0)
        perto = sum(c[1 + a:N + 1 + a, 1 + b:N + 1 + b, 1 + d:N + 1 + d].astype(int) for a in (-1, 0, 1) for b in (-1, 0, 1) for d in (-1, 0, 1))
        t += np.where(~cima & (perto > 19), -0.10, 0) + np.where(perto < 13, 0.05, 0)
        ys = np.argwhere(s.cheio)[:, 1]
        t += (s.y - ys.mean()) / max(1, np.ptp(ys)) * 0.14
        k = np.round(t / 0.05) * 0.05
        k = np.where(s.liso, 1 + (k - 1) * 0.35, k)
        frio = np.array([0.94, 0.97, 1.05])  # a sombra puxa para o azul
        cor = s.cor * k[..., None]
        cor = np.where((k < 0.95)[..., None], cor * frio, cor)
        return np.clip(np.round(cor / 6) * 6, 0, 255).astype(np.uint8)


# ---------------------------------------------------------------- do cubinho ao modelo
LADOS = (("east", 0, 1), ("west", 0, -1), ("up", 1, 1), ("down", 1, -1), ("south", 2, 1), ("north", 2, -1))


def faces(massa, cor):
    """Os retângulos que cobrem tudo o que se vê, com as cores de cada um."""
    c = np.pad(massa.cheio, 1)
    for lado, eixo, s in LADOS:
        viz = np.roll(c, -s, axis=eixo)[1:-1, 1:-1, 1:-1]
        for k in range(N):
            cheio = np.take(massa.cheio, k, axis=eixo)
            falta = cheio & ~np.take(viz, k, axis=eixo)
            pinta = np.take(cor, k, axis=eixo)
            while falta.any():
                a, b = np.argwhere(falta)[0]
                a1 = a
                while a1 < N and cheio[a1, b]:
                    a1 += 1
                melhor, lim = (0, 0, 0), N
                for u in range(a, a1):
                    w = b
                    while w < lim and cheio[u, w]:
                        w += 1
                    lim = min(lim, w)
                    ganha = int(falta[a:u + 1, b:lim].sum())
                    if ganha > melhor[0]:
                        melhor = (ganha, u + 1, lim)
                _, u1, v1 = melhor
                # apara as sobras: linhas e colunas da ponta que não mostram nada
                f = falta[a:u1, b:v1]
                u1, v1 = a + int(np.flatnonzero(f.any(1)).max()) + 1, b + int(np.flatnonzero(f.any(0)).max()) + 1
                yield lado, eixo, s, k, (a, b, u1, v1), pinta[a:u1, b:v1]
                falta[a:u1, b:v1] = False


def como_se_ve(lado, p):
    """O pedaço de cor virado como o Minecraft o lê: linha de cima primeiro, coluna da esquerda primeiro, olhando a face de frente."""
    if lado == "east":  # eixos (y, z): z cresce para a esquerda
        return p[::-1, ::-1]
    if lado == "west":
        return p[::-1, :]
    if lado == "up":  # eixos (x, z)
        return p.transpose(1, 0, 2)
    if lado == "down":
        return p.transpose(1, 0, 2)[::-1]
    if lado == "south":  # eixos (x, y)
        return p.transpose(1, 0, 2)[::-1]
    return p.transpose(1, 0, 2)[::-1, ::-1]


def empacota(peds):
    """Arruma os pedaços em prateleiras, na menor textura quadrada que couber."""
    ordem = sorted(range(len(peds)), key=lambda i: (-peds[i].shape[0], -peds[i].shape[1]))
    for lado in (32, 64, 128, 256):
        folha, onde, usados = np.zeros((lado, lado, 4), np.uint8), {}, {}
        x = y = alto = 0
        for i in ordem:
            p = peds[i]
            chave = (p.shape, p.tobytes())
            if chave in usados:
                onde[i] = usados[chave]
                continue
            h, w = p.shape[:2]
            if x + w > lado:
                x, y, alto = 0, y + alto, 0
            if y + h > lado:
                break
            folha[y:y + h, x:x + w, :3], folha[y:y + h, x:x + w, 3] = p, 255
            onde[i] = usados[chave] = (x, y)
            x, alto = x + w, max(alto, h)
        else:
            return folha, onde, lado
    raise ValueError("não coube")


def cabo(perto, longe):
    """Ferramenta comprida, segurada pela ponta de baixo, como a espada do Minecraft."""
    return dict(
        thirdperson_righthand=dict(rotation=[0, -90, 55], translation=[0, 4, 0.5], scale=[longe] * 3),
        thirdperson_lefthand=dict(rotation=[0, 90, -55], translation=[0, 4, 0.5], scale=[longe] * 3),
        firstperson_righthand=dict(rotation=[0, -90, 25], translation=[0.6, 3.6, 0.6], scale=[perto] * 3),
        firstperson_lefthand=dict(rotation=[0, 90, -25], translation=[0.6, 3.6, 0.6], scale=[perto] * 3),
        ground=dict(rotation=[0, 0, 0], translation=[0, 2, 0], scale=[0.55] * 3),
        on_shelf=dict(rotation=[0, 180, 0], translation=[0, 0, 0], scale=[1] * 3))


NA_MAO = {
    "peca": lambda h: dict(  # prato, copo, bicho de pelúcia: de pé na palma
        thirdperson_righthand=dict(rotation=[70, 0, 0], translation=[0, round(1.2 + h / 14, 2), 0.5], scale=[0.5] * 3),
        firstperson_righthand=dict(rotation=[8, -28, 0], translation=[-0.9, round(2.6 + h / 14, 2), 0], scale=[0.44] * 3),
        ground=dict(rotation=[0, 0, 0], translation=[0, round(h / 8, 2), 0], scale=[0.55] * 3),
        on_shelf=dict(rotation=[0, 180, 0], translation=[0, round(h / 4 - 8, 2), 0], scale=[1] * 3)),
    "cabo": lambda h: cabo(0.68, 0.85),
    "cabinho": lambda h: cabo(0.5, 0.62),
}


def modelo(massa, jeito):
    peds, partes = [], []
    for lado, eixo, s, k, (a, b, u, v), p in faces(massa, massa.tons()):
        peds.append(np.ascontiguousarray(como_se_ve(lado, p)))
        outros = [e for e in range(3) if e != eixo]
        de, ate = [0.0] * 3, [0.0] * 3
        de[eixo] = ate[eixo] = (k + (s > 0)) / 2
        de[outros[0]], ate[outros[0]], de[outros[1]], ate[outros[1]] = a / 2, u / 2, b / 2, v / 2
        partes.append((lado, de, ate))
    folha, onde, tam = empacota(peds)
    q = 16 / tam
    n = lambda v: int(v) if float(v).is_integer() else round(v, 4)
    elementos = [{"from": [n(t) for t in de], "to": [n(t) for t in ate], "faces": {lado: {"uv": [n(onde[i][0] * q), n(onde[i][1] * q),
                 n((onde[i][0] + peds[i].shape[1]) * q), n((onde[i][1] + peds[i].shape[0]) * q)], "texture": "#t"}}} for i, (lado, de, ate) in enumerate(partes)]
    return dict(gui_light="side", textures=dict(t="galetocraft:item/em_3d/" + massa.nome, particle="galetocraft:item/em_3d/" + massa.nome),
                display=NA_MAO[jeito](massa.alto), elements=elementos), folha


def grava(massa, jeito, chato=None):
    """Grava textura e modelo e devolve quantos retângulos ele tem."""
    m, folha = modelo(massa.centra(), jeito)
    for p in (ASSETS / "textures/item/em_3d", ASSETS / "models/item/em_3d"):
        (p / massa.nome).parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(folha).save(ASSETS / "textures/item/em_3d" / (massa.nome + ".png"), optimize=True)
    (ASSETS / "models/item/em_3d" / (massa.nome + ".json")).write_text(json.dumps(m, separators=(",", ":")) + "\n", encoding="utf-8")
    return len(m["elements"])


def item(nome, chato):
    """Na mochila e no quadro, o desenho; no resto, a escultura."""
    m = lambda q: dict(type="minecraft:model", model="galetocraft:item/" + q)
    if nome.endswith("_aberto"):  # só aparece no mundo ou numa tela: não tem desenho de mochila
        return m("em_3d/" + nome)
    return dict(type="minecraft:select", property="minecraft:display_context", cases=[dict(when=["gui", "fixed"], model=m(chato))], fallback=m("em_3d/" + nome))


def icone(massa, lado=32, giro=28, alto=24):
    """O desenho da mochila tirado da escultura: fotografada grande, encolhida para 32 pontos, com o contorno escuro dos outros desenhos."""
    k = 12
    cor, a, b = massa.tons(), math.radians(giro), math.radians(alto)
    ca, sa, cb, sb = math.cos(a), math.sin(a), math.cos(b), math.sin(b)
    c, luz, fs = np.pad(massa.cheio, 1), dict(up=1.12, south=0.96, east=0.74), []
    for nome, eixo in (("up", 1), ("south", 2), ("east", 0)):
        livre = ~np.roll(c, -1, axis=eixo)[1:-1, 1:-1, 1:-1]
        i, j = [t for t in range(3) if t != eixo]
        for q in np.argwhere(massa.cheio & livre):
            pts, fundo = [], 0
            for u, v in ((0, 0), (1, 0), (1, 1), (0, 1)):
                p = q.astype(float)
                p[eixo] += 1
                p[i] += u
                p[j] += v
                x, y, z = p - 16
                x, z = x * ca - z * sa, x * sa + z * ca
                pts.append((x, z * sb - y * cb))
                fundo += z * cb + y * sb
            fs.append((fundo, pts, tuple(min(255, int(t * luz[nome])) for t in cor[tuple(q)])))
    xs, ys = [p[0] for f in fs for p in f[1]], [p[1] for f in fs for p in f[1]]
    L = lado * k
    e = (lado - 3) * k / max(max(xs) - min(xs), max(ys) - min(ys))
    mx, my = (max(xs) + min(xs)) / 2, (max(ys) + min(ys)) / 2
    im = Image.new("RGBA", (L, L))
    d = ImageDraw.Draw(im)
    for _, pts, q in sorted(fs, key=lambda f: f[0]):
        d.polygon([(L / 2 + (x - mx) * e, L / 2 + (y - my) * e) for x, y in pts], fill=q + (255,), outline=q + (255,))
    p = np.asarray(im).astype(float).reshape(lado, k, lado, k, 4).transpose(0, 2, 1, 3, 4).reshape(lado, lado, k * k, 4)
    cheio = p[..., 3].sum(2) / 255
    dentro = cheio > k * k * 0.42
    media = (p[..., :3] * p[..., 3:]).sum(2) / np.maximum(p[..., 3:].sum(2), 1)
    cinza = media.mean(2, keepdims=True)
    media = (cinza + (media - cinza) * 1.18 - 118) * 1.12 + 122 # cores um pouco mais vivas: o encolhido fica apagado
    sai = np.zeros((lado, lado, 4), np.uint8)
    q = np.pad(dentro, 1)
    beira = ~dentro & (q[:-2, 1:-1] | q[2:, 1:-1] | q[1:-1, :-2] | q[1:-1, 2:])
    soma = sum(np.pad(np.where(dentro[..., None], media, 0), ((1, 1), (1, 1), (0, 0)))[f] for f in (np.s_[:-2, 1:-1], np.s_[2:, 1:-1], np.s_[1:-1, :-2], np.s_[1:-1, 2:]))
    viz = sum(q[f].astype(int) for f in (np.s_[:-2, 1:-1], np.s_[2:, 1:-1], np.s_[1:-1, :-2], np.s_[1:-1, 2:]))
    sai[dentro] = np.concatenate([media[dentro].clip(0, 255), np.full((dentro.sum(), 1), 255)], 1)
    sai[beira] = np.concatenate([(soma[beira] / viz[beira][:, None] * 0.3 + (14, 8, 6)).clip(0, 255), np.full((beira.sum(), 1), 255)], 1)
    return Image.fromarray(sai)


def grava_icone(massa):
    p = ASSETS / "textures/item" / (massa.nome + ".png")
    p.parent.mkdir(parents=True, exist_ok=True)
    de_cima = dict(giro=0, alto=62) if massa.nome.startswith("bussola/") else {} # a pluma dela aponta: para cima no desenho é para a frente
    icone(massa.centra(), **de_cima).save(p, optimize=True)
    p = ASSETS / "models/item" / (massa.nome + ".json")
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(dict(parent="minecraft:item/generated", textures=dict(layer0="galetocraft:item/" + massa.nome)), indent=2) + "\n", encoding="utf-8")


# ---------------------------------------------------------------- folha de conferência
def retrato(massa, lado=220, giro=28, alto=24):
    """Uma foto sem perspectiva, com a mesma luz de lado que o jogo usa."""
    cor = massa.tons()
    a, b = math.radians(giro), math.radians(alto)
    im = Image.new("RGB", (lado, lado), (108, 122, 104))
    d = ImageDraw.Draw(im)
    e = lado / 44
    def tela(p):
        x, y, z = p[0] - 16, p[1] - 16, p[2] - 16
        x, z = x * math.cos(a) - z * math.sin(a), x * math.sin(a) + z * math.cos(a)
        return lado / 2 + x * e, lado / 2 - (y * math.cos(b) - z * math.sin(b)) * e, z * math.cos(b) + y * math.sin(b)
    luz, fs = dict(up=1.0, south=0.86, west=0.7, east=0.7, north=0.8, down=0.5), []
    c = np.pad(massa.cheio, 1)
    for lado_, eixo, s in (("up", 1, 1), ("south", 2, 1), ("east", 0, 1)):
        viz = np.roll(c, -s, axis=eixo)[1:-1, 1:-1, 1:-1]
        for q in np.argwhere(massa.cheio & ~viz):
            o = q.astype(float)
            o[eixo] += s > 0
            i, j = [t for t in range(3) if t != eixo]
            pts = []
            for u, v in ((0, 0), (1, 0), (1, 1), (0, 1)):
                p = o.copy()
                p[i] += u
                p[j] += v
                pts.append(tela(p))
            fs.append((sum(p[2] for p in pts), [p[:2] for p in pts], tuple(int(t * luz[lado_]) for t in cor[tuple(q)])))
    for _, pts, k in sorted(fs, key=lambda f: f[0]):
        d.polygon(pts, fill=k)
    return im


def folha(massas, saida, colunas=8):
    L = 220
    f = Image.new("RGB", (colunas * L, -(-len(massas) // colunas) * (L + 14)), (40, 44, 40))
    d = ImageDraw.Draw(f)
    for i, m in enumerate(massas):
        x, y = i % colunas * L, i // colunas * (L + 14)
        f.paste(retrato(m.centra(), L), (x, y))
        d.text((x + 4, y + L), m.nome, fill=(255, 255, 255))
    f.save(saida)


def escolhas(todos):
    """Itens de muitas caras: a bússola gira com o rumo, a Pluma Viva tem as cores da espécie."""
    m = lambda q: dict(type="minecraft:model", model="galetocraft:item/" + q)
    def grava_item(nome, f):
        (ASSETS / "items" / (nome + ".json")).write_text(json.dumps(dict(model=dict(type="minecraft:select", property="minecraft:display_context",
            cases=[dict(when=["gui", "fixed"], model=f(""))], fallback=f("em_3d/"))), indent="\t") + "\n", encoding="utf-8")
    rumos = [n for n in todos if n.startswith("bussola/")]
    grava_item("bussola", lambda q: dict(type="minecraft:range_dispatch", property="galetocraft:rumo", scale=16, fallback=m(q + rumos[0]),
        entries=[dict(threshold=i - 0.5, model=m(q + rumos[i % 16])) for i in range(17)]))
    plumas = [n.split("/")[1] for n in todos if n.startswith("pluma_viva/")]
    grava_item("pluma_viva", lambda q: dict(type="minecraft:select", property="minecraft:custom_model_data", index=0, fallback=m(q + "pluma_viva/" + plumas[0]),
        cases=[dict(when=e, model=m(q + "pluma_viva/" + e)) for e in plumas]))


def main():
    import itens3d_receitas as r
    args = sys.argv[1:]
    if "--ver" in args:
        i = args.index("--ver")
        nomes = args[i + 2:]
        folha([f() for n, (f, *_) in r.TODOS.items() if not nomes or n in nomes], args[i + 1])
        return
    soma = 0
    so = args # python itens3d.py [nomes]: só estes
    for n, (f, jeito, desenha) in r.TODOS.items():
        if so and n not in so:
            continue
        if desenha:
            grava_icone(f())
        q = grava(f(), jeito)
        soma += q
        if "/" not in n:
            (ASSETS / "items" / (n + ".json")).write_text(json.dumps(dict(model=item(n, n)), indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        print("%-24s %4d retângulos" % (n, q))
    escolhas(r.TODOS)
    # o ovo é um item só com a cara de cada espécie: a escolha de sempre na mochila, a mesma escolha em 3D no resto
    p = ASSETS / "items/ovo_de_galeto.json"
    m = json.loads(p.read_text(encoding="utf-8"))["model"]
    chato = m["cases"][0]["model"] if m["property"].endswith("display_context") else m
    em_3d = json.loads(json.dumps(chato).replace("galetocraft:item/ovo/", "galetocraft:item/em_3d/ovo/"))
    p.write_text(json.dumps(dict(model=dict(type="minecraft:select", property="minecraft:display_context", cases=[dict(when=["gui", "fixed"], model=chato)], fallback=em_3d)),
                            indent="\t", ensure_ascii=False) + "\n", encoding="utf-8")
    print(len(r.TODOS), "itens,", soma, "retângulos")


if __name__ == "__main__":
    main()
