# Estudo 7: como o Cobblemon faz PENAS (geometria, pintura, leque, corrente, animação) nas aves e criaturas de pena.
# Uso: python -I medir_penas.py <pasta_de_trabalho> <saida.json>
#   <pasta_de_trabalho>/M/<id>/<nome>.geo.json · T/<id>/<nome>.png · A/<id>/<nome>.animation.json
# Mede, por espécie e por região do corpo (crista, rosto, gola/peito, asa/braço, cauda, coxa/perna):
#   - peças de pena: PLANOS (espessura 0), cubos FINOS (menor lado ≤ 1,5 e comprido) e cubos de VOLUME;
#   - tamanho (lado longo × lado curto), proporção, inclinação em relação ao osso;
#   - LEQUE: vários planos irmãos no mesmo osso pai, abertura angular entre eles;
#   - CORRENTE: planos em ossos encadeados (pai → filho), nº de elos e quanto afinam;
#   - PINTURA do plano (face principal): cobertura (recorte), nº de PONTAS na beira, contorno escuro, degradê da
#     raiz para a ponta, nº de cores, nervura (risco central);
#   - ANIMAÇÃO: quantos ossos de pena se mexem no idle.
import json, math, os, re, sys
import numpy as np
from PIL import Image

RAIZ, SAIDA = sys.argv[1], sys.argv[2]

# nomes do Cobblemon (inglês) e do Galetocraft (português)
REG = [("crista", r"hair|crest|plume|tuft|feather_head|head_feather|mohawk|fringe|bang|quiff|horn_feather|crista|penacho|topete|mecha|crina|juba"),
       ("rosto", r"brow|face|cheek|beak|jaw|eye|ear|sobrancelha|bochecha|bico|olho|palpebra|barbela|rosto|cabeca"),
       ("asa", r"wing|^asa"),
       ("cauda", r"tail|cauda"),
       ("braco", r"arm|hand|wrist|finger|elbow|sleeve|braco|antebraco|^mao|manga|lamina"),
       ("perna", r"leg|thigh|foot|toe|claw|knee|shin|nail|perna|coxa|canela|^pe_|^pe$|dedo|garra"),
       ("gola_peito", r"fluff|chest|jacket|ruff|collar|neck|scarf|mane|torso|body|waist|abdomen|belly|cape|skirt|gola|peito|pescoco|corpo|tronco|faixa|capa|manto|lapela|aba")]
PENA = re.compile(r"hair|crest|plume|tuft|feather|fluff|wing|tail|jacket|ruff|collar|mane|fringe|quill|skirt|cape|crista|penacho|pena|asa|cauda|gola|mecha|franja|lamina|capa|manto")


def regiao(cadeia):
    """Região pela 1ª palavra-chave achada subindo do osso até a raiz."""
    for nome in cadeia:
        n = nome.lower()
        if n.startswith("locator"):
            continue
        for r, pat in REG:
            if re.search(pat, n):
                return r
    return "outro"


def lum(px):
    return (0.2126 * px[..., 0] + 0.7152 * px[..., 1] + 0.0722 * px[..., 2]) / 255


def uv_caixa(u, v, tam, espelho):
    w, h, d = (math.floor(abs(x) + 1e-4) for x in tam)
    f = {"east": [u, v + d, u + d, v + d + h], "west": [u + d + w, v + d, u + 2 * d + w, v + d + h],
         "up": [u + d + w, v + d, u + d, v], "down": [u + d + 2 * w, v, u + d + w, v + d],
         "south": [u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h], "north": [u + d, v + d, u + d + w, v + d + h]}
    if espelho:
        f["east"], f["west"] = f["west"], f["east"]
    return f


def pintura_plano(tex, esc, c, espelho):
    """Analisa a face larga de um plano: devolve dict ou None."""
    s = c["size"]
    zero = [i for i in range(3) if abs(s[i]) < 1e-6]
    if len(zero) != 1:
        return None
    face = {2: "north", 1: "up", 0: "east"}[zero[0]]
    uv = c.get("uv", [0, 0])
    if isinstance(uv, dict):
        if face not in uv:
            face = next(iter(uv))
        f = uv[face]; r = [f["uv"][0], f["uv"][1], f["uv"][0] + f["uv_size"][0], f["uv"][1] + f["uv_size"][1]]
    else:
        r = uv_caixa(uv[0], uv[1], s, espelho)[face]
    x1, x2 = sorted((r[0] * esc[0], r[2] * esc[0])); y1, y2 = sorted((r[1] * esc[1], r[3] * esc[1]))
    x1, y1, x2, y2 = int(round(x1)), int(round(y1)), int(round(x2)), int(round(y2))
    if x2 - x1 < 2 or y2 - y1 < 2:
        return None
    px = tex[y1:y2, x1:x2].astype(float)
    a = px[..., 3] > 30
    if a.sum() < 3:
        return None
    # eixo longo da TEXTURA da face
    longo = 0 if px.shape[1] >= px.shape[0] else 1          # 0: ao longo das colunas (x), 1: das linhas (y)
    A = a if longo == 0 else a.T                             # linhas = através da pena, colunas = ao longo
    L = lum(px) if longo == 0 else lum(px).transpose(1, 0)
    n_al = A.shape[1]
    # a ponta é o lado MAIS RECORTADO (mais transparente no último terço)
    t = max(1, n_al // 3)
    cob_ini, cob_fim = A[:, :t].mean(), A[:, -t:].mean()
    if cob_fim > cob_ini:                                    # vira para a ponta ficar no fim
        A, L = A[:, ::-1], L[:, ::-1]
    # alcance por linha (até onde a pena vai a partir da raiz) → pontas = máximos locais do alcance
    alc = np.array([np.max(np.nonzero(row)[0]) + 1 if row.any() else 0 for row in A])
    pontas = 0
    if len(alc) >= 3:
        pad = np.concatenate(([-1], alc, [-1]))
        i = 1
        while i < len(pad) - 1:
            j = i
            while j + 1 < len(pad) - 1 and pad[j + 1] == pad[i]:
                j += 1
            if pad[i] > pad[i - 1] and pad[i] > pad[j + 1] and pad[i] > 0:
                pontas += 1
            i = j + 1
    elif alc.any():
        pontas = 1
    # contorno: pixels opacos na borda (vizinho transparente) mais escuros que o miolo
    viz = np.zeros_like(A)
    viz[1:, :] |= ~A[:-1, :]; viz[:-1, :] |= ~A[1:, :]; viz[:, 1:] |= ~A[:, :-1]; viz[:, :-1] |= ~A[:, 1:]
    borda = A & viz; miolo = A & ~viz
    contorno = None
    if borda.sum() >= 3 and miolo.sum() >= 3:
        med = np.median(L[miolo])
        contorno = float((L[borda] < med - 0.12).mean())
    # degradê raiz → ponta (lum do terço da ponta − terço da raiz, só pixels opacos)
    def media(sl):
        m = A[:, sl]; v = L[:, sl]
        return float(v[m].mean()) if m.any() else None
    lr, lp = media(slice(0, t)), media(slice(n_al - t, n_al))
    # nervura: linha central (através) mais escura que as vizinhas
    nerv = None
    if A.shape[0] >= 5:
        k = A.shape[0] // 2
        cen = L[k][A[k]]; viz2 = np.concatenate([L[k - 2][A[k - 2]], L[k + 2][A[k + 2]]])
        if len(cen) > 3 and len(viz2) > 3:
            nerv = float(viz2.mean() - cen.mean())
    cores = len({tuple(p[:3].astype(int)) for p in px[a]})
    return {"cobertura": float(a.mean()), "pontas": int(pontas), "contorno": contorno,
            "degrade": None if lr is None or lp is None else round(lp - lr, 3), "nervura": nerv, "cores": cores,
            "px": [int(x2 - x1), int(y2 - y1)]}


def animados(caminho):
    if not caminho or not os.path.exists(caminho):
        return {}
    an = json.load(open(caminho, encoding="utf-8-sig")).get("animations", {})
    idle = next((v for k, v in an.items() if k.endswith("ground_idle")), None) or \
           next((v for k, v in an.items() if "idle" in k), {})
    return {b: d for b, d in idle.get("bones", {}).items() if "rotation" in d}


def medir(pasta):
    nome_geo = next(f for f in os.listdir(pasta) if f.endswith(".geo.json"))
    base = nome_geo[:-9]
    geo = json.load(open(os.path.join(pasta, nome_geo), encoding="utf-8-sig"))["minecraft:geometry"][0]
    d = geo["description"]
    tid = os.path.basename(pasta)
    tpng = os.path.join(RAIZ, "T", tid, base + ".png")
    if not os.path.exists(tpng):
        cand = [f for f in os.listdir(os.path.join(RAIZ, "T", tid)) if f.endswith(".png") and "shiny" not in f and "alpha" not in f]
        tpng = os.path.join(RAIZ, "T", tid, cand[0])
    tex = np.array(Image.open(tpng).convert("RGBA"))
    esc = (tex.shape[1] / d.get("texture_width", tex.shape[1]), tex.shape[0] / d.get("texture_height", tex.shape[0]))
    aqui = os.path.join(RAIZ, "A", tid)
    anim = animados(next((os.path.join(aqui, f) for f in os.listdir(aqui) if f.endswith(".json")), None) if os.path.isdir(aqui) else None)
    ossos = {b["name"]: b for b in geo["bones"]}

    def cadeia(n):
        out = []
        while n:
            out.append(n); n = ossos[n].get("parent")
        return out

    pecas = []
    altura = 0
    for b in geo["bones"]:
        cad = cadeia(b["name"])
        reg = regiao(cad)
        for c in b.get("cubes", []):
            s = [abs(x) for x in c["size"]]
            altura = max(altura, c["origin"][1] + s[1])
            plano = sum(1 for x in s if x < 1e-6) == 1
            nz = sorted(x for x in s if x > 1e-6)
            fino = (not plano) and nz and nz[0] <= 1.5 and nz[-1] >= 3 * nz[0]
            pena_nome = bool(PENA.search(" ".join(cad[:3]).lower()))
            tipo = "plano" if plano else ("fino" if fino else "volume")
            rotc = c.get("rotation", [0, 0, 0]); rotb = b.get("rotation", [0, 0, 0])
            p = {"osso": b["name"], "pai": b.get("parent"), "reg": reg, "tipo": tipo, "tam": s, "pena_nome": pena_nome,
                 "longo": nz[-1] if nz else 0, "curto": nz[0] if nz else 0,
                 "rot_cubo": [round(x, 1) for x in rotc], "rot_osso": [round(x, 1) for x in rotb],
                 "inflate": c.get("inflate", 0), "anim": b["name"] in anim}
            if plano:
                p["pintura"] = pintura_plano(tex, esc, c, c.get("mirror", b.get("mirror", False)))
            pecas.append(p)
    # LEQUES: ≥ 2 planos no mesmo pai (no mesmo osso ou em ossos irmãos)
    grupos = {}
    for p in pecas:
        if p["tipo"] == "plano":
            chave = p["pai"] if p["rot_osso"] != [0, 0, 0] or True else p["osso"]
            grupos.setdefault((p["reg"], chave), []).append(p)
    leques = []
    for (reg, pai), ps in grupos.items():
        if len(ps) < 2:
            continue
        angs = [np.array(q["rot_osso"]) + np.array(q["rot_cubo"]) for q in ps]
        ab = float(max(np.ptp([a[i] for a in angs]) for i in range(3)))
        if ab > 1:
            leques.append({"reg": reg, "pai": pai, "n": len(ps), "abertura": round(ab, 1),
                           "larguras": [round(min(x for x in q["tam"] if x > 0), 1) for q in ps]})
    # CORRENTES: planos em ossos encadeados (o pai do osso também tem plano)
    com_plano = {p["osso"] for p in pecas if p["tipo"] == "plano"}
    correntes = []
    for o in com_plano:
        if any(ossos[f]["parent"] == o and f in com_plano for f in ossos if ossos[f].get("parent") == o):
            continue                                             # não é a ponta
        elos = [o]; n = ossos[o].get("parent")
        while n in com_plano:
            elos.append(n); n = ossos[n].get("parent")
        if len(elos) >= 2:
            larg = [round(min(min(x for x in q["tam"] if x > 0) for q in pecas if q["osso"] == e and q["tipo"] == "plano"), 1) for e in reversed(elos)]
            correntes.append({"reg": regiao(cadeia(o)), "elos": len(elos), "larguras": larg,
                              "animada": any(e in anim for e in elos)})
    return {"id": tid, "altura": altura, "tex": [tex.shape[1], tex.shape[0]], "pecas": pecas, "leques": leques,
            "correntes": correntes, "ossos_anim": len(anim)}


res = []
for tid in sorted(os.listdir(os.path.join(RAIZ, "M"))):
    try:
        res.append(medir(os.path.join(RAIZ, "M", tid)))
    except Exception as e:
        print("falhou", tid, e)
json.dump(res, open(SAIDA, "w", encoding="utf-8"), ensure_ascii=False, indent=1)

# ---------- resumo ----------
def q(v, p):
    v = [x for x in v if x is not None]
    return float(np.percentile(v, p)) if len(v) else float("nan")
print(f"{'espécie':22s} alt  planos finos volume | por região (planos/finos)            leques correntes anim")
for r in res:
    ps = r["pecas"]; pen = [p for p in ps if p["tipo"] in ("plano", "fino") or p["pena_nome"]]
    por = {}
    for p in ps:
        if p["tipo"] in ("plano", "fino"):
            por.setdefault(p["reg"], [0, 0])[0 if p["tipo"] == "plano" else 1] += 1
    txt = " ".join(f"{k}:{a}/{b}" for k, (a, b) in sorted(por.items()))
    print(f"{r['id']:22s} {r['altura']:4.0f} {sum(p['tipo']=='plano' for p in ps):5d} {sum(p['tipo']=='fino' for p in ps):5d} "
          f"{sum(p['tipo']=='volume' for p in ps):6d} | {txt:38s} {len(r['leques']):3d} {len(r['correntes']):5d} {r['ossos_anim']:4d}")
planos = [p for r in res for p in r["pecas"] if p["tipo"] == "plano" and p["reg"] in ("crista", "asa", "cauda", "gola_peito", "braco", "perna")]
pin = [p["pintura"] for p in planos if p.get("pintura")]
print("\nPLANOS de pena:", len(planos), "| com pintura medida:", len(pin))
for reg in ("crista", "asa", "cauda", "gola_peito", "braco", "perna"):
    v = [p for p in planos if p["reg"] == reg]
    if not v: continue
    L = [p["longo"] for p in v]; C = [p["curto"] for p in v]
    pp = [p["pintura"] for p in v if p.get("pintura")]
    print(f"  {reg:10s} n={len(v):3d} longo med {q(L,50):4.1f} ({q(L,10):.0f}–{q(L,90):.0f}) curto med {q(C,50):4.1f} "
          f"| pontas med {q([x['pontas'] for x in pp],50):.0f} ({q([x['pontas'] for x in pp],10):.0f}–{q([x['pontas'] for x in pp],90):.0f}) "
          f"contorno {np.nanmean([x['contorno'] for x in pp if x['contorno'] is not None]):.2f} "
          f"degradê(ponta−raiz) {np.nanmean([x['degrade'] for x in pp if x['degrade'] is not None]):+.3f} "
          f"cobertura {q([x['cobertura'] for x in pp],50):.2f} cores {q([x['cores'] for x in pp],50):.0f} "
          f"animados {sum(p['anim'] for p in v)}")
lq = [l for r in res for l in r["leques"]]
print("\nLEQUES:", len(lq), "| nº de planos med", q([l['n'] for l in lq], 50), "| abertura med", q([l['abertura'] for l in lq], 50),
      "(", q([l['abertura'] for l in lq], 10), "–", q([l['abertura'] for l in lq], 90), ")")
for reg in ("crista", "asa", "cauda", "gola_peito", "braco", "perna"):
    v = [l for l in lq if l["reg"] == reg]
    if v: print(f"  {reg:10s} {len(v):3d} leques, planos med {q([l['n'] for l in v],50):.0f}, abertura med {q([l['abertura'] for l in v],50):.0f}°")
cr = [c for r in res for c in r["correntes"]]
print("\nCORRENTES:", len(cr), "| elos med", q([c['elos'] for c in cr], 50), "máx", max([c['elos'] for c in cr] or [0]),
      "| animadas", sum(c['animada'] for c in cr))
for c in cr[:40]:
    print("  ", c)
