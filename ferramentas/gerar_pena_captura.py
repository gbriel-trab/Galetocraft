"""Gera as texturas da Pena de Captura (níveis 1 a 5) a partir da ficha oficial do dono.

Ficha: modelos/referencias_jogo/pena_captura_niveis.png (linha de baixo: um sprite por nível).
Saída: galetocraft/src/main/resources/assets/galetocraft/textures/item/pena_captura_<n>.png

Uso: python ferramentas/gerar_pena_captura.py [tamanho]   (padrão 32)
"""
import sys
from collections import Counter, deque
from pathlib import Path

from PIL import Image

RAIZ = Path(__file__).resolve().parent.parent
FICHA = RAIZ / "modelos/referencias_jogo/pena_captura_niveis.png"
SAIDA = RAIZ / "galetocraft/src/main/resources/assets/galetocraft/textures/item"

# faixas horizontais de cada sprite na linha de baixo da ficha (x0, x1); y entre 600 e 935
FAIXAS = [(60, 235), (290, 550), (550, 830), (850, 1130), (1150, 1500)]
Y0, Y1 = 600, 935
FUNDO = (254, 233, 208)


def perto_fundo(c, lim=30):
    return sum((a - b) ** 2 for a, b in zip(c, FUNDO)) < lim * lim


def recortar(ficha, x0, x1):
    """Tira o fundo creme: todo componente de cor de fundo grande vira transparente (inclui o vão do laço)."""
    sub = ficha.crop((x0, Y0, x1, Y1))
    w, h = sub.size
    px = sub.load()
    fundo = [[perto_fundo(px[x, y]) for x in range(w)] for y in range(h)]
    visto = [[False] * w for _ in range(h)]
    alfa = [[255] * w for _ in range(h)]
    for y in range(h):
        for x in range(w):
            if not fundo[y][x] or visto[y][x]:
                continue
            comp, fila = [], deque([(x, y)])
            visto[y][x] = True
            while fila:
                cx, cy = fila.popleft()
                comp.append((cx, cy))
                for nx, ny in ((cx + 1, cy), (cx - 1, cy), (cx, cy + 1), (cx, cy - 1)):
                    if 0 <= nx < w and 0 <= ny < h and fundo[ny][nx] and not visto[ny][nx]:
                        visto[ny][nx] = True
                        fila.append((nx, ny))
            borda = any(cx in (0, w - 1) or cy in (0, h - 1) for cx, cy in comp)
            # vão interno (laço dos níveis 4 e 5): grande e com a cor média igual à do fundo;
            # as listras creme da pena 1 são parecidas, mas a média delas fica mais longe
            media = [sum(sub.getpixel(c)[i] for c in comp) / len(comp) for i in range(3)]
            vao = len(comp) > 60 and sum((m - f) ** 2 for m, f in zip(media, FUNDO)) < 8 * 8
            if borda or vao:
                for cx, cy in comp:
                    alfa[cy][cx] = 0
    rgba = sub.convert("RGBA")
    p2 = rgba.load()
    for y in range(h):
        for x in range(w):
            if alfa[y][x] == 0:
                p2[x, y] = (0, 0, 0, 0)
    caixa = rgba.getbbox()
    return rgba.crop(caixa)


def classe(r, g, b):
    """'rubi' (vermelho do rubi e do fio), 'haste' (cinza azulado do cálamo) ou 'pena'."""
    if r > 140 and g < 90 and b < 110 and r > g * 2:
        return "rubi"
    mx, mn = max(r, g, b), min(r, g, b)
    if 70 < mx < 235 and mx - mn < 28 and b >= r:
        return "haste"
    return "pena"


def reduzir(spr, tam):
    """Reduz por blocos. Rubi e haste têm prioridade (são finos e somem na média);
    o resto usa a cor mais comum do bloco, para não borrar as listras."""
    w, h = spr.size
    util = tam - 2  # 1 pixel de folga para o contorno
    esc = max(w, h) / util
    tw, th = max(1, round(w / esc)), max(1, round(h / esc))
    px = spr.load()
    out = Image.new("RGBA", (tam, tam), (0, 0, 0, 0))
    classes = {}
    po = out.load()
    ox, oy = (tam - tw) // 2, (tam - th) // 2
    for ty in range(th):
        for tx in range(tw):
            xa, xb = int(tx * w / tw), max(int(tx * w / tw) + 1, int((tx + 1) * w / tw))
            ya, yb = int(ty * h / th), max(int(ty * h / th) + 1, int((ty + 1) * h / th))
            grupos, total, opacos = {}, 0, 0
            for y in range(ya, yb):
                for x in range(xa, xb):
                    total += 1
                    r, g, b, a = px[x, y]
                    if not a:
                        continue
                    opacos += 1
                    k = classe(r, g, b)
                    if k == "pena":
                        k = ("pena", r // 16, g // 16, b // 16)
                    grupos.setdefault(k, []).append((r, g, b))
            if not total or not opacos:
                continue
            n_rubi = len(grupos.get("rubi", ()))
            n_haste = len(grupos.get("haste", ()))
            if n_rubi / total > 0.18:
                k = "rubi"
            elif n_haste / total > 0.12:
                k = "haste"
            elif opacos / total > 0.45:
                k = max((g for g in grupos if g not in ("rubi", "haste")), key=lambda g: len(grupos[g]), default=None)
                if k is None:
                    k = "rubi" if n_rubi >= n_haste else "haste"
            else:
                continue
            cs = grupos[k]
            po[ox + tx, oy + ty] = tuple(sum(c[i] for c in cs) // len(cs) for i in range(3)) + (255,)
            classes[(ox + tx, oy + ty)] = k if isinstance(k, str) else "pena"
    # centro do rubi: o ponto vermelho com mais vermelho em volta (o fio é fino, a gema é cheia)
    vermelhos = [(x, y) for y in range(h) for x in range(w) if px[x, y][3] and classe(*px[x, y][:3]) == "rubi"]
    grade = {}
    for x, y in vermelhos:
        grade[(x // 4, y // 4)] = grade.get((x // 4, y // 4), 0) + 1
    gx, gy = max(grade, key=lambda c: sum(grade.get((c[0] + i, c[1] + j), 0) for i in range(-3, 4) for j in range(-3, 4)))
    centro = (ox + int((gx * 4 + 2) * tw / w), oy + int((gy * 4 + 2) * th / h))
    # eixo da haste: reta principal dos pixels cinza-azulados no quarto de baixo à esquerda
    # (em todos os níveis a haste sai do canto de baixo; reflexos claros da pena não contam)
    cinzas = [(ox + (x + .5) * tw / w, oy + (y + .5) * th / h) for y in range(h // 2, h) for x in range(int(w * .6))
              if px[x, y][3] and classe(*px[x, y][:3]) == "haste"]
    haste = None
    if len(cinzas) > 30:
        mx = sum(c[0] for c in cinzas) / len(cinzas)
        my = sum(c[1] for c in cinzas) / len(cinzas)
        sxx = sum((c[0] - mx) ** 2 for c in cinzas)
        syy = sum((c[1] - my) ** 2 for c in cinzas)
        sxy = sum((c[0] - mx) * (c[1] - my) for c in cinzas)
        import math
        ang = 0.5 * math.atan2(2 * sxy, sxx - syy)
        ux, uy = math.cos(ang), math.sin(ang)
        proj = sorted((c[0] - mx) * ux + (c[1] - my) * uy for c in cinzas)
        t0, t1 = proj[int(len(proj) * .03)], proj[int(len(proj) * .97)]
        haste = ((mx + t0 * ux, my + t0 * uy), (mx + t1 * ux, my + t1 * uy))
    return out, classes, centro, haste


def desenhar_haste(img, classes, haste):
    """Cálamo de 1 pixel claro, com a ponta de metal escura na extremidade de baixo."""
    if not haste:
        return
    (x0, y0), (x1, y1) = haste
    if y0 > y1:
        (x0, y0), (x1, y1) = (x1, y1), (x0, y0)
    n = int(max(abs(x1 - x0), abs(y1 - y0))) + 1
    p = img.load()
    pts = []
    for i in range(n + 1):
        x = int(x0 + (x1 - x0) * i / n)
        y = int(y0 + (y1 - y0) * i / n)
        if (x, y) not in pts:
            pts.append((x, y))
    for k, xy in enumerate(pts):
        if classes.get(xy) in ("gema", "rubi"):
            continue
        p[xy] = HASTE[0] if k == len(pts) - 1 else HASTE[2] if k % 3 else HASTE[3]
        classes[xy] = "haste"


# gema lapidada 5x5 (1 escuro, 2 vermelho, 3 claro, 4 brilho), como o rubi da ficha
GEMA = ["..1..",
        ".142.",
        "12221",
        ".121.",
        "..1.."]


def carimbar_rubi(img, classes, centro):
    p = img.load()
    cx, cy = centro
    for j, linha in enumerate(GEMA):
        for i, ch in enumerate(linha):
            if ch == ".":
                continue
            xy = (cx - 2 + i, cy - 2 + j)
            p[xy] = RUBI[int(ch) - 1] if ch != "4" else RUBI[3]
            classes[xy] = "gema"


RUBI = [(110, 8, 24), (215, 28, 48), (250, 90, 100), (255, 200, 200)]
HASTE = [(72, 78, 96), (130, 138, 156), (190, 196, 210), (230, 234, 240)]


def mais_perto(c, paleta):
    return min(paleta, key=lambda p: sum((a - b) ** 2 for a, b in zip(c, p)))


def paleta_final(img, classes, n_pena):
    """Pena em poucos tons chapados; rubi e haste em rampas fixas (iguais nos 5 níveis)."""
    p = img.load()
    penas = [p[xy][:3] for xy, k in classes.items() if k == "pena"]
    amostra = Image.new("RGB", (len(penas), 1))
    amostra.putdata(penas)
    pal = amostra.quantize(colors=n_pena, method=Image.Quantize.MEDIANCUT).getpalette()[: n_pena * 3]
    tons = [tuple(pal[i:i + 3]) for i in range(0, len(pal), 3)]
    for xy, k in classes.items():
        if k == "gema":
            continue
        c = p[xy][:3]
        paleta = RUBI if k == "rubi" else HASTE if k == "haste" else tons
        p[xy] = mais_perto(c, paleta) + (255,)
    return img


def descascar(img, camadas=1):
    """Tira o contorno preto que veio da ficha (fica grosso depois da redução), camada por camada,
    para o contorno final ter só 1 pixel."""
    w, h = img.size
    p = img.load()
    for _ in range(camadas):
        tirar = []
        for y in range(h):
            for x in range(w):
                r, g, b, a = p[x, y]
                if not a or max(r, g, b) > 48:  # só o preto do contorno; tons escuros da pena ficam
                    continue
                if any(not (0 <= x + dx < w and 0 <= y + dy < h) or not p[x + dx, y + dy][3]
                       for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    tirar.append((x, y))
        for xy in tirar:
            p[xy] = (0, 0, 0, 0)
    return img


def contornar(img):
    """Contorno escuro de 1 pixel só por FORA da silhueta (o vão do laço fica aberto)."""
    w, h = img.size
    p = img.load()
    fora = [[False] * w for _ in range(h)]
    fila = deque()
    for x in range(w):
        for y in (0, h - 1):
            fila.append((x, y))
    for y in range(h):
        for x in (0, w - 1):
            fila.append((x, y))
    while fila:
        x, y = fila.popleft()
        if fora[y][x] or p[x, y][3]:
            continue
        fora[y][x] = True
        for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if 0 <= nx < w and 0 <= ny < h:
                fila.append((nx, ny))
    novo = img.copy()
    pn = novo.load()
    for y in range(h):
        for x in range(w):
            if fora[y][x] and any(0 <= x + dx < w and 0 <= y + dy < h and p[x + dx, y + dy][3]
                                  for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                pn[x, y] = (30, 20, 34, 255)
    return novo


def main():
    tam = int(sys.argv[1]) if len(sys.argv) > 1 else 32
    ficha = Image.open(FICHA).convert("RGB")
    SAIDA.mkdir(parents=True, exist_ok=True)
    for n, (x0, x1) in enumerate(FAIXAS, start=1):
        spr = recortar(ficha, x0, x1)
        img, classes, centro, haste = reduzir(spr, tam)
        img = paleta_final(img, classes, 6)
        carimbar_rubi(img, classes, centro)
        desenhar_haste(img, classes, haste)
        img = contornar(descascar(img))
        destino = SAIDA / f"pena_captura_{n}.png"
        img.save(destino)
        print(destino.relative_to(RAIZ), spr.size, "->", img.size)


if __name__ == "__main__":
    main()
