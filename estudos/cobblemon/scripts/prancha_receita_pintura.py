# Estudo 8: DEMONSTRAÇÃO da receita de pintura medida, nas faces do peito do Cocórion v30 (frente e lado).
# Uso: python -I prancha_receita_pintura.py <M_cob> <T_cob> <M_nossos> <T_nossos> <saida.png>
# Linhas: referência do Cobblemon | Cocórion como está | as MESMAS faces repintadas pela receita (mesmos materiais).
import json, math, os, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from prancha_pintura_util import uv_caixa, materiais  # noqa: E402

MC, TC, MN, TN, SAIDA = sys.argv[1:6]
fb = ImageFont.truetype("arialbd.ttf", 15); fn = ImageFont.truetype("arial.ttf", 12)
hx = lambda h: tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))
RAMPA = {"branco": [hx(c) for c in ["#fdf8fc", "#f5e9f3", "#ebdcee", "#dccbe3", "#cdb7d6"]],    # passos ~5 %, sombra vai ao lilás-azul
         "verde": [hx(c) for c in ["#3f9457", "#37864e", "#2f7a49", "#276b45", "#1f5c42"]]}    # passos ~5 %, sombra gira para o ciano


def arquivos(md, td, tid):
    pasta = os.path.join(md, tid); gs = sorted(f for f in os.listdir(pasta) if f.endswith(".geo.json"))
    g = next((x for x in gs if "_male" in x), gs[0]); base = g[:-9]
    tp = os.path.join(td, tid, base + ".png")
    if not os.path.exists(tp):
        tp = os.path.join(td, tid, [f for f in sorted(os.listdir(os.path.join(td, tid))) if f.endswith(".png") and "shiny" not in f and "alpha" not in f][0])
    return json.load(open(os.path.join(pasta, g), encoding="utf-8-sig"))["minecraft:geometry"][0], np.array(Image.open(tp).convert("RGBA"))


def face(geo, tex, osso_nome, lado):
    d = geo["description"]; ex, ey = tex.shape[1] / d.get("texture_width", tex.shape[1]), tex.shape[0] / d.get("texture_height", tex.shape[0])
    for b in geo["bones"]:
        if b["name"] != osso_nome: continue
        for c in sorted([c for c in b.get("cubes", []) if min(abs(v) for v in c["size"]) > 0], key=lambda c: -abs(c["size"][0] * c["size"][1])):
            uv = c.get("uv", [0, 0])
            r = ({k: [f["uv"][0], f["uv"][1], f["uv"][0] + f["uv_size"][0], f["uv"][1] + f["uv_size"][1]] for k, f in uv.items()}[lado]
                 if isinstance(uv, dict) else uv_caixa(uv[0], uv[1], [abs(x) for x in c["size"]], False)[lado])
            x1, x2 = sorted((r[0] * ex, r[2] * ex)); y1, y2 = sorted((r[1] * ey, r[3] * ey))
            return tex[round(y1):round(y2), round(x1):round(x2)]
    return None


def mapa_tons(px):
    H, W = px.shape[:2]; cores = [tuple(int(v) for v in p[:3]) for p in px.reshape(-1, 4)]
    mat = materiais(list(set(cores)))
    return np.array([mat[c][1] for c in cores]).reshape(H, W), np.array([mat[c][0] for c in cores]).reshape(H, W)


def ampliar(px, z, numeros=True):
    H, W = px.shape[:2]
    im = Image.fromarray(px[..., :3].astype(np.uint8)).resize((W * z, H * z), Image.NEAREST); d = ImageDraw.Draw(im)
    T, M = mapa_tons(px)
    mp = Image.new("RGB", im.size, (255, 255, 255)); dm = ImageDraw.Draw(mp)
    for y in range(H):
        for x in range(W):
            n = T[M == M[y, x]].max(); v = int(250 - 190 * T[y, x] / max(1, n))
            dm.rectangle([x * z, y * z, x * z + z - 1, y * z + z - 1], fill=(v, v, v))
            if numeros: dm.text((x * z + z // 2 - 3, y * z + z // 2 - 7), str(T[y, x]), font=fn, fill=(200, 0, 0))
    for g in (d, dm):
        for x in range(0, W * z + 1, z): g.line([x, 0, x, H * z], fill=(110, 110, 110))
        for y in range(0, H * z + 1, z): g.line([0, y, W * z, y], fill=(110, 110, 110))
    return im, mp


def repintar(px, lado):
    """Mesmos materiais da face; tons pela receita: degradê vertical em passos, lado com frente clara e fundo escuro,
    transições desencontradas (manchas horizontais de 2–3 px), grão onde a luz muda, fronteira serrilhada, sem contorno."""
    H, W = px.shape[:2]
    cores = [tuple(int(v) for v in p[:3]) for p in px.reshape(-1, 4)]
    mat = materiais(list(set(cores)))
    M = np.array([mat[c][0] for c in cores]).reshape(H, W)
    # material de cada pixel → rampa (branco / verde / outro mantém a cor)
    lum = {m: np.mean([np.mean(c) for c in set(cores) if mat[c][0] == m]) for m in set(M.ravel())}
    verdes = {m for m in lum if any(mat[c][0] == m and c[1] > c[0] + 20 and c[1] > c[2] for c in set(cores))}
    brancos = {m for m in lum if lum[m] > 200}
    # fronteira serrilhada: a cada 2 linhas, o pixel do verde vizinho do branco vira branco (dente de 1 px)
    M2 = M.copy()
    for y in range(H):
        for x in range(1, W - 1):
            if (y // 2) % 2 == 0 and M[y, x] in verdes and (M[y, x - 1] in brancos or M[y, x + 1] in brancos):
                M2[y, x] = M[y, x - 1] if M[y, x - 1] in brancos else M[y, x + 1]
    out = px.copy()
    for y in range(H):
        for x in range(W):
            m = M2[y, x]
            if m in brancos: R = RAMPA["branco"]
            elif m in verdes: R = RAMPA["verde"]
            else: continue
            v = 0.3 + 2.4 * y / max(1, H - 1)                                    # topo claro → base escura (passos)
            if lado in ("east", "west"):                                          # lado: frente clara, fundo escuro
                tras = (W - 1 - x) / max(1, W - 1) if lado == "east" else x / max(1, W - 1)
                v += 0.9 * tras - 0.3
            limiar = ((x + (y % 3)) % 3) / 3 - 0.33                                # desencontro horizontal (manchas 2–3 px)
            t = int(math.floor(v + 0.5 + 0.55 * limiar))
            h = math.sin(x * 12.9898 + y * 78.233) * 43758.5453; h -= math.floor(h)
            if h < 0.06 and abs(v - round(v)) > 0.25: t += 1 if v > t else -1   # grão só onde a luz muda
            out[y, x, :3] = R[max(0, min(len(R) - 1, t))]
    return out


z = 22
geo_c, tex_c = arquivos(MC, TC, "0006_charizard")
ref_n, ref_l = face(geo_c, tex_c, "torso", "north"), face(geo_c, tex_c, "torso", "east")
geo_n, tex_n = arquivos(MN, TN, "cocorion_v30")
nos_n, nos_l = face(geo_n, tex_n, "corpo", "north"), face(geo_n, tex_n, "corpo", "east")
linhas = [("COBBLEMON (Charizard, tronco): frente | lado", [ref_n[:, :16], ref_l[:, :16]]),
          ("COCÓRION v30 como está: peito frente | lado", [nos_n, nos_l]),
          ("MESMAS FACES pela receita do Cobblemon (mesmos materiais, só a pintura muda)", [repintar(nos_n, "north"), repintar(nos_l, "east")])]
blocos = []
for t, fs in linhas:
    ims = []
    for f in fs:
        a, b = ampliar(f, z); ims += [a, b]
    W = sum(i.width for i in ims) + 24 * (len(ims) - 1); H = max(i.height for i in ims) + 30
    bl = Image.new("RGB", (W, H), (255, 255, 255)); d = ImageDraw.Draw(bl); d.text((2, 4), t + "   (pixels | mapa de tons)", font=fb, fill=(0, 0, 0)); x = 0
    for i in ims: bl.paste(i, (x, 30)); x += i.width + 24
    blocos.append(bl)
Wt = max(b.width for b in blocos); o = Image.new("RGB", (Wt, sum(b.height + 20 for b in blocos) + 10), (255, 255, 255)); y = 6
for b in blocos: o.paste(b, (0, y)); y += b.height + 20
o.save(SAIDA); print(o.size)
