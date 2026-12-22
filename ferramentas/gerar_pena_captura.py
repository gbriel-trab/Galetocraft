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
            vao = len(comp) > 600 and sum((m - f) ** 2 for m, f in zip(media, FUNDO)) < 8 * 8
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


VIZ4 = ((1, 0), (-1, 0), (0, 1), (0, -1))
VIZ8 = VIZ4 + ((1, 1), (1, -1), (-1, 1), (-1, -1))


def opaco(p, w, h, x, y):
    return 0 <= x < w and 0 <= y < h and p[x, y][3] > 0


def cor_vizinha(p, w, h, x, y, classes):
    """Cor de pena mais comum em volta (para tapar restos de haste, anel e contorno de dentro)."""
    cont = Counter(p[x + dx, y + dy] for dx, dy in VIZ8
                   if opaco(p, w, h, x + dx, y + dy) and classes.get((x + dx, y + dy)) == "pena"
                   and max(p[x + dx, y + dy][:3]) > 48)
    return cont.most_common(1)[0][0] if cont else None


def limpar(img, classes):
    """Tira os detalhes que a redução deixou tortos, para redesenhar limpos depois:
    restos de haste e de anel, traços pretos soltos por dentro da pena, pixels soltos e furinhos."""
    w, h = img.size
    p = img.load()
    for _ in range(2):
        for y in range(h):
            for x in range(w):
                if not p[x, y][3]:
                    continue
                k = classes.get((x, y), "pena")
                preto_dentro = max(p[x, y][:3]) <= 48 and all(opaco(p, w, h, x + dx, y + dy) for dx, dy in VIZ4)
                if k in ("haste", "rubi") or preto_dentro:
                    c = cor_vizinha(p, w, h, x, y, classes)
                    if c:
                        p[x, y] = c
                        classes[(x, y)] = "pena"
                    elif k != "pena":
                        p[x, y] = (0, 0, 0, 0)
                        classes.pop((x, y), None)
    # pixel solto (no máximo 1 vizinho) sai; furinho (3+ vizinhos) é tapado
    for y in range(h):
        for x in range(w):
            viz = sum(opaco(p, w, h, x + dx, y + dy) for dx, dy in VIZ4)
            if p[x, y][3] and viz <= 1:
                p[x, y] = (0, 0, 0, 0)
                classes.pop((x, y), None)
            elif not p[x, y][3] and viz >= 3:
                c = cor_vizinha(p, w, h, x, y, classes)
                if c:
                    p[x, y] = c
                    classes[(x, y)] = "pena"


def tem_vao(img):
    """True se a pena tem o laço (vão transparente fechado por dentro), como nos níveis 4 e 5."""
    w, h = img.size
    p = img.load()
    fora, fila = set(), deque([(0, 0)])
    while fila:
        x, y = fila.popleft()
        if (x, y) in fora or not (0 <= x < w and 0 <= y < h) or p[x, y][3]:
            continue
        fora.add((x, y))
        fila.extend((x + dx, y + dy) for dx, dy in VIZ4)
    return any(not p[x, y][3] and (x, y) not in fora for y in range(h) for x in range(w))


def reta(a, b):
    (x0, y0), (x1, y1) = a, b
    n = max(abs(x1 - x0), abs(y1 - y0), 1)
    pts = []
    for i in range(n + 1):
        xy = (round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n))
        if xy not in pts:
            pts.append(xy)
    return pts


def desenhar_haste(img, classes, centro, haste, laco):
    """Haste contínua de 1 pixel: da base até o rubi (níveis 1–3) ou até a borda do laço (4–5).
    Na base, como na ficha: anel vermelho de 2 pixels e ponta de metal cinza."""
    w, h = img.size
    p = img.load()
    # base = pixel opaco mais baixo da pena (o canto de baixo, onde a ficha põe o anel)
    base = max(((x, y) for y in range(h) for x in range(w) if p[x, y][3]), key=lambda c: (c[1], -c[0]))
    if laco and haste:
        (x0, y0), (x1, y1) = haste
        topo = (round(x0), round(y0)) if y0 < y1 else (round(x1), round(y1))
    else:
        topo = centro
    pts = reta(base, topo)
    for k, xy in enumerate(pts):
        if classes.get(xy) == "gema":
            break
        if k > 2 and not p[xy][3]:
            break  # chegou no vão do laço
        # sobre pena clara (creme, amarela) a haste vai num cinza mais escuro para aparecer
        claro = sum(p[xy][:3]) / 3 > 130 if p[xy][3] else False
        classes[xy] = "haste"
        p[xy] = RUBI[1] if k < 2 else HASTE[1] if claro else HASTE[2]
    # ponta de metal: um passo além da base, na mesma direção da haste
    dx = pts[0][0] - pts[min(3, len(pts) - 1)][0]
    dy = pts[0][1] - pts[min(3, len(pts) - 1)][1]
    passo = (pts[0][0] + (dx > 0) - (dx < 0), pts[0][1] + (dy > 0) - (dy < 0))
    if 0 <= passo[0] < w and 0 <= passo[1] < h:
        p[passo] = HASTE[1]
        classes[passo] = "haste"


def desenhar_cordao(img, classes, centro):
    """Fio vermelho do rubi atravessando o vão do laço, de borda a borda (níveis 4 e 5)."""
    w, h = img.size
    p = img.load()
    cx, cy = centro
    for lado in (-1, 1):
        x = cx + 3 * lado
        trecho = []
        while 0 <= x < w and not p[x, cy][3]:
            trecho.append((x, cy))
            x += lado
        if 0 <= x < w:  # só desenha se o fio encontra a pena do outro lado do vão
            for xy in trecho:
                p[xy] = RUBI[1]
                classes[xy] = "rubi"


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
        img = descascar(paleta_final(img, classes, 6))
        laco = tem_vao(img)
        limpar(img, classes)
        carimbar_rubi(img, classes, centro)
        desenhar_haste(img, classes, centro, haste, laco)
        if laco:
            desenhar_cordao(img, classes, centro)
        img = contornar(img)
        destino = SAIDA / f"pena_captura_{n}.png"
        img.save(destino)
        print(destino.relative_to(RAIZ), spr.size, "->", img.size)


if __name__ == "__main__":
    main()
