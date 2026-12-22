"""Estudo 14 — mede, com o MESMO código, os nossos oficiais e os modelos do Cobblemon.

Por modelo: escala (unidades, blocos no jogo, texels por pixel do Minecraft), geometria (peças, planos, finas,
fracionadas, giradas, sobreposição de volumes), "retalho" (quantas peças diferentes aparecem por área nas vistas),
silhueta (enchimento da caixa, parte que vem dos planos, recorte) e pintura (cores, faces chapadas, trocas de cor
entre vizinhos, salto de luz entre vizinhos, tamanho da mancha).

Uso: python medir_divergencia.py <saida.json> nome1,nome2,...   (nomes dos nossos ou do Cobblemon)
"""
import colorsys
import glob
import json
import math
import os
import sys

import numpy as np
from PIL import Image

from comum import COB, NOSSOS, RG, carregar, cob, nosso

ESCALA_NOSSA = {"cocorak": 56 / 64, "cocorion": 32 / 66.5, "pirococo": 32 / 63.9, "cocorrego": 44 / 64, "esporoco": 28 / 46}


def cubos(geo, anim):
    """Lista de peças com a transformação no mundo (pose do 1º quadro do idle)."""
    g = geo["minecraft:geometry"][0]
    ossos = {b["name"]: b for b in g["bones"]}
    filhos = {}
    for b in g["bones"]:
        filhos.setdefault(b.get("parent"), []).append(b["name"])
    out = []

    def andar(nome, M, prof):
        b = ossos[nome]
        a = anim.get(nome, {})
        p = b.get("pivot", [0, 0, 0]); r = b.get("rotation", [0, 0, 0]); ar = a.get("rotation", [0, 0, 0])
        sc = a.get("scale", [1, 1, 1]); pos = a.get("position", [0, 0, 0])
        if min(abs(x) for x in sc) < 1e-3:
            return
        A = RG.rot(-(r[0] + ar[0]), -(r[1] + ar[1]), r[2] + ar[2]) @ np.diag(sc)
        Mn = RG.compor(M, RG.em_volta(A, (-p[0], p[1], p[2]), (-pos[0], pos[1], pos[2])))
        for c in b.get("cubes", []):
            o, s, i = c["origin"], c["size"], c.get("inflate", 0)
            de = np.array([-(o[0] + s[0]) - i, o[1] - i, o[2] - i], float)
            ate = np.array([-o[0] + i, o[1] + s[1] + i, o[2] + s[2] + i], float)
            Mc = Mn
            cr = c.get("rotation")
            girado = bool(cr and any(abs(x) > 1e-6 for x in cr))
            if girado:
                cp = c.get("pivot", [0, 0, 0])
                Mc = RG.compor(Mn, RG.em_volta(RG.rot(-cr[0], -cr[1], cr[2]), (-cp[0], cp[1], cp[2])))
            uv = c.get("uv", [0, 0])
            if isinstance(uv, dict):
                rets = {k: [f["uv"][0], f["uv"][1], f["uv"][0] + f["uv_size"][0], f["uv"][1] + f["uv_size"][1]]
                        for k, f in uv.items()}
                caixa = False
            else:
                rets = RG.uv_caixa(uv[0], uv[1], s, c.get("mirror", b.get("mirror", False)))
                caixa = True
            out.append(dict(osso=nome, tam=[abs(x) for x in s], inflate=i, de=de, ate=ate, M=Mc, girado=girado,
                            rot_cubo=cr or [0, 0, 0], rets=rets, caixa=caixa, prof=prof))
        for f in filhos.get(nome, []):
            andar(f, Mn, prof + 1)

    for raiz in filhos.get(None, []):
        andar(raiz, (np.eye(3), np.zeros(3)), 0)
    return out, ossos


def cantos(c):
    d, a = c["de"], c["ate"]
    pts = np.array([[x, y, z] for x in (d[0], a[0]) for y in (d[1], a[1]) for z in (d[2], a[2])])
    return pts @ c["M"][0].T + c["M"][1]


def eixo_alinhado(c):
    """A peça está alinhada à grade do mundo (cada eixo dela cai num eixo do mundo)?"""
    A = c["M"][0]
    return bool(np.all(np.max(np.abs(A), axis=0) > 0.9995))


def id_buffer(cs, yaw, pitch=0.0, esc=3):
    """Mapa de qual peça aparece em cada pixel (z-buffer, sem textura)."""
    V = RG.rot(pitch, 0, 0) @ RG.rot(0, yaw, 0)
    quads = []
    for k, c in enumerate(cs):
        d, a = c["de"], c["ate"]
        for face in RG.NORMAL:
            if face in ("north", "south") and abs(a[2] - d[2]) < 1e-6 and face == "south":
                continue
            pts = [V @ (c["M"][0] @ np.array(RG.canto(face, d, a, u, v), float) + c["M"][1]) for u, v in ((0, 0), (1, 0), (0, 1))]
            quads.append((pts, k))
    xs = [-q[0] for P, _ in quads for q in P + [P[1] + P[2] - P[0]]]
    ys = [-q[1] for P, _ in quads for q in P + [P[1] + P[2] - P[0]]]
    x0, y0 = min(xs), min(ys)
    W = int((max(xs) - x0) * esc) + 4; H = int((max(ys) - y0) * esc) + 4
    idb = np.full((H, W), -1, np.int32); zb = np.full((H, W), np.inf, np.float32)
    for P, k in quads:
        sp = [np.array([(-q[0] - x0) * esc + 2, (-q[1] - y0) * esc + 2, q[2]]) for q in P]
        o, e1, e2 = sp[0], sp[1] - sp[0], sp[2] - sp[0]
        det = e1[0] * e2[1] - e1[1] * e2[0]
        if abs(det) < 1e-9:
            continue
        q4 = sp[1] + sp[2] - sp[0]
        bx = [q[0] for q in sp] + [q4[0]]; by = [q[1] for q in sp] + [q4[1]]
        ix0, ix1 = max(int(min(bx)), 0), min(int(math.ceil(max(bx))), W - 1)
        iy0, iy1 = max(int(min(by)), 0), min(int(math.ceil(max(by))), H - 1)
        if ix1 < ix0 or iy1 < iy0:
            continue
        gx, gy = np.meshgrid(np.arange(ix0, ix1 + 1) + .5, np.arange(iy0, iy1 + 1) + .5)
        dx, dy = gx - o[0], gy - o[1]
        u = (dx * e2[1] - dy * e2[0]) / det; v = (e1[0] * dy - e1[1] * dx) / det
        dentro = (u >= 0) & (u <= 1) & (v >= 0) & (v <= 1)
        z = o[2] + u * e1[2] + v * e2[2]
        bl = zb[iy0:iy1 + 1, ix0:ix1 + 1]
        ok = dentro & (z < bl - 1e-4)
        bl[ok] = z[ok]
        idb[iy0:iy1 + 1, ix0:ix1 + 1][ok] = k
    return idb


def bloco_tex(tex, ret):
    u1, v1, u2, v2 = ret
    a, b = sorted((int(round(u1)), int(round(u2)))); c, d = sorted((int(round(v1)), int(round(v2))))
    a, b = max(a, 0), min(b, tex.shape[1]); c, d = max(c, 0), min(d, tex.shape[0])
    return tex[c:d, a:b]


def lum(rgb):
    return 0.299 * rgb[..., 0] + 0.587 * rgb[..., 1] + 0.114 * rgb[..., 2]


def medir(m):
    geo, tex, an = carregar(m, pose=True)
    cs, ossos = cubos(geo, an)
    r = dict(id=m["id"], nosso=m["nosso"])
    # ---------- escala ----------
    todos = np.vstack([cantos(c) for c in cs])
    alt = float(todos[:, 1].max() - min(0.0, todos[:, 1].min()))
    larg = float(todos[:, 0].max() - todos[:, 0].min()); fundo = float(todos[:, 2].max() - todos[:, 2].min())
    if m["nosso"]:
        bs = ESCALA_NOSSA[m["id"]]
    else:
        sp = glob.glob(os.path.join(COB, "S", "**", m["id"] + ".json"), recursive=True)
        bs = json.load(open(sp[0], encoding="utf-8")).get("baseScale", 1.0) if sp else 1.0
    r.update(altura_u=round(alt, 1), largura_u=round(larg, 1), fundo_u=round(fundo, 1), escala=round(bs, 3),
             blocos=round(alt * bs / 16, 2), texel_por_pixel=round(1 / bs, 2), texels_por_bloco=round(16 / bs, 1))
    # ---------- geometria ----------
    n = len(cs)
    planos = [c for c in cs if min(c["tam"]) == 0]
    solidos = [c for c in cs if min(c["tam"]) > 0]
    finas = [c for c in solidos if min(c["tam"]) < 1.5]
    frac = [c for c in cs if any(abs(x - round(x)) > 1e-3 for x in c["tam"])]
    tortas = [c for c in cs if not eixo_alinhado(c)]
    r.update(pecas=n, planos=len(planos), pct_planos=round(100 * len(planos) / n), solidos=len(solidos),
             finas=len(finas), pct_frac=round(100 * len(frac) / n), pct_tortas=round(100 * len(tortas) / n),
             ossos=len(ossos), uv_caixa=round(100 * sum(c["caixa"] for c in cs) / n))
    vols = sorted((c["tam"][0] * c["tam"][1] * c["tam"][2] for c in solidos), reverse=True)
    r["vol_mediano_solido"] = round(float(np.median(vols)), 1) if vols else 0
    r["maiores_3_pct_vol"] = round(100 * sum(vols[:3]) / max(sum(vols), 1e-9))
    # sobreposição de sólidos (amostra de 1 u)
    mn, mx = todos.min(0), todos.max(0)
    gx = np.arange(mn[0] + .5, mx[0], 1.0); gy = np.arange(mn[1] + .5, mx[1], 1.0); gz = np.arange(mn[2] + .5, mx[2], 1.0)
    P = np.stack(np.meshgrid(gx, gy, gz, indexing="ij"), -1).reshape(-1, 3)
    cont = np.zeros(len(P), np.int16)
    dentro_por = []
    for c in solidos:
        A, b = c["M"]
        try:
            L = (P - b) @ np.linalg.inv(A).T
        except np.linalg.LinAlgError:
            dentro_por.append(None); continue
        d = np.all((L >= c["de"] - 1e-6) & (L <= c["ate"] + 1e-6), axis=1)
        cont += d
        dentro_por.append(d)
    uniao = int((cont > 0).sum())
    soma = int(cont.sum())
    enterradas = 0
    for d in dentro_por:
        if d is None or d.sum() == 0:
            continue
        if (cont[d] > 1).mean() > 0.6:
            enterradas += 1
    r.update(vol_uniao=uniao, sobreposicao=round(soma / max(uniao, 1), 2), solidos_enterrados=enterradas,
             pct_enterrados=round(100 * enterradas / max(len(solidos), 1)))
    # ---------- retalho e silhueta ----------
    ret = {}
    for nome, yaw, pit in (("frente", 0, 0), ("perfil", 90, 0), ("costas", 180, 0), ("34", 35, -20)):
        idb = id_buffer(cs, yaw, pit, 3)
        mask = idb >= 0
        area_u2 = mask.sum() / 9.0
        vis = np.unique(idb[mask])
        # fronteiras entre peças diferentes dentro da silhueta
        fh = (idb[:, 1:] != idb[:, :-1]) & mask[:, 1:] & mask[:, :-1]
        fv = (idb[1:, :] != idb[:-1, :]) & mask[1:, :] & mask[:-1, :]
        emenda_u = (fh.sum() + fv.sum()) / 3.0
        ys, xs = np.where(mask)
        bbox = (xs.max() - xs.min() + 1) * (ys.max() - ys.min() + 1)
        # contorno
        pad = np.pad(mask, 1)
        per = ((pad[1:-1, 1:-1] & ~pad[:-2, 1:-1]).sum() + (pad[1:-1, 1:-1] & ~pad[2:, 1:-1]).sum() +
               (pad[1:-1, 1:-1] & ~pad[1:-1, :-2]).sum() + (pad[1:-1, 1:-1] & ~pad[1:-1, 2:]).sum()) / 3.0
        # silhueta sem os planos
        idb2 = id_buffer([c for c in cs if min(c["tam"]) > 0], yaw, pit, 3) if solidos else idb
        area2 = (idb2 >= 0).sum() / 9.0
        ret[nome] = dict(pecas_visiveis=int(len(vis)), area_u2=round(area_u2), u2_por_peca=round(area_u2 / max(len(vis), 1), 1),
                         emenda_por_100u2=round(100 * emenda_u / max(area_u2, 1), 1), enchimento=round(mask.sum() / bbox, 2),
                         recorte=round(per / math.sqrt(max(area_u2, 1)), 2), pct_sil_planos=round(100 * (1 - area2 / max(area_u2, 1))))
    r["vistas"] = ret
    r["u2_por_peca_med"] = round(float(np.mean([v["u2_por_peca"] for v in ret.values()])), 1)
    r["emenda_med"] = round(float(np.mean([v["emenda_por_100u2"] for v in ret.values()])), 1)
    # ---------- pintura ----------
    op = tex[..., 3] > 0
    px = tex[op][:, :3].astype(np.uint8)
    cores, cnt = np.unique(px.reshape(-1, 3), axis=0, return_counts=True)
    ordem = np.argsort(-cnt)
    hsv = np.array([colorsys.rgb_to_hsv(*(c / 255.0)) for c in cores])
    w = cnt / cnt.sum()
    r.update(tex=list(tex.shape[1::-1]), cores=int(len(cores)), top16=round(100 * cnt[ordem[:16]].sum() / cnt.sum()),
             sat_media=round(float((hsv[:, 1] * w).sum()), 2), val_medio=round(float((hsv[:, 2] * w).sum()), 2),
             pct_quase_preto=round(100 * float(w[hsv[:, 2] < 0.12].sum()), 1))
    faces = []
    for c in solidos:
        for face, rt in c["rets"].items():
            b = bloco_tex(tex, rt)
            if b.shape[0] < 6 or b.shape[1] < 6:
                continue
            if (b[..., 3] > 0).mean() < 0.98:
                continue
            rgb = b[..., :3]
            L = lum(rgb)
            chave = (rgb[..., 0].astype(np.int64) << 16) | (rgb[..., 1].astype(np.int64) << 8) | rgb[..., 2].astype(np.int64)
            ncor = len(np.unique(chave))
            dh = chave[:, 1:] != chave[:, :-1]; dv = chave[1:, :] != chave[:-1, :]
            trocas = (dh.sum() + dv.sum()) / (dh.size + dv.size)
            saltos = np.concatenate([np.abs(L[:, 1:] - L[:, :-1])[dh], np.abs(L[1:, :] - L[:-1, :])[dv]])
            # comprimento médio da tira de mesma cor na horizontal
            tiras = []
            for ln in chave:
                cortes = np.flatnonzero(ln[1:] != ln[:-1])
                lim = np.concatenate(([0], cortes + 1, [len(ln)]))
                tiras.extend(np.diff(lim))
            # degradê vertical: luz do terço de cima menos a do terço de baixo
            h3 = max(b.shape[0] // 3, 1)
            grad = float(L[:h3].mean() - L[-h3:].mean())
            faces.append(dict(face=face, area=int(b.shape[0] * b.shape[1]), ncor=ncor, trocas=float(trocas),
                              salto=float(np.median(saltos)) if len(saltos) else 0.0,
                              salto_p90=float(np.percentile(saltos, 90)) if len(saltos) else 0.0,
                              tira=float(np.mean(tiras)), dp=float(L.std()), grad=grad))
    if faces:
        A = np.array([f["area"] for f in faces], float); A /= A.sum()
        pm = lambda k: float(sum(f[k] * a for f, a in zip(faces, A)))
        r.update(faces_medidas=len(faces), cores_por_face=round(pm("ncor"), 1), trocas_pct=round(100 * pm("trocas"), 1),
                 salto_luz=round(pm("salto"), 1), salto_p90=round(pm("salto_p90"), 1), tira_px=round(pm("tira"), 1),
                 dp_luz=round(pm("dp"), 1), pct_area_chapada=round(100 * float(sum(a for f, a in zip(faces, A) if f["ncor"] <= 2)), 0),
                 grad_vertical=round(float(np.mean([f["grad"] for f in faces if f["face"] in ("north", "south", "east", "west")] or [0])), 1))
    return r


if __name__ == "__main__":
    saida = sys.argv[1]
    res = []
    for nme in sys.argv[2].split(","):
        try:
            m = nosso(nme) if nme in NOSSOS else cob(nme)
            x = medir(m)
            res.append(x)
            print("%-12s alt %5.1fu %4.2f bl  tx/px %4.2f | pç %3d pl %2d%% fin %2d frac %2d%% tort %2d%% sobrep %4.2f ent %2d%% | "
                  "u2/pç %5.1f emenda %4.1f | cores %3d top16 %3d%% c/face %4.1f trocas %4.1f%% salto %4.1f tira %4.1f chap %3.0f%% S %.2f"
                  % (x["id"], x["altura_u"], x["blocos"], x["texel_por_pixel"], x["pecas"], x["pct_planos"], x["finas"], x["pct_frac"],
                     x["pct_tortas"], x["sobreposicao"], x["pct_enterrados"], x["u2_por_peca_med"], x["emenda_med"], x["cores"], x["top16"],
                     x.get("cores_por_face", 0), x.get("trocas_pct", 0), x.get("salto_luz", 0), x.get("tira_px", 0),
                     x.get("pct_area_chapada", 0), x["sat_media"]), flush=True)
        except SystemExit as e:
            print("FALTA", nme, e)
        except Exception as e:
            import traceback
            print("ERRO", nme, repr(e)); traceback.print_exc()
    json.dump(res, open(saida, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
