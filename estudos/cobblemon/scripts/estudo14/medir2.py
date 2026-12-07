"""Estudo 14, 2ª medição: natureza da pintura (degradê × ruído × chapado), borda das faces, esticamento do UV,
inflate, giro por peça, espessuras e tons por material. Mesmo código para os nossos e os do Cobblemon."""
import colorsys
import json
import sys

import numpy as np

from comum import NOSSOS, carregar, cob, nosso
from medir_divergencia import bloco_tex, cubos, lum


def medir(m):
    geo, tex, an = carregar(m, pose=True)
    cs, ossos = cubos(geo, an)
    g = geo["minecraft:geometry"][0]
    r = dict(id=m["id"], nosso=m["nosso"])
    n = len(cs)
    sol = [c for c in cs if min(c["tam"]) > 0]
    # ---- geometria fina ----
    r["pct_inflate"] = round(100 * sum(1 for c in cs if abs(c["inflate"]) > 1e-6) / n)
    r["pct_giro_peca"] = round(100 * sum(1 for c in cs if c["girado"]) / n)
    r["ossos_girados_repouso"] = sum(1 for b in g["bones"] if any(abs(x) > 1e-6 for x in b.get("rotation", [0, 0, 0])))
    r["ossos"] = len(g["bones"])
    md = [min(c["tam"]) for c in sol]
    r["esp_1"] = round(100 * sum(1 for x in md if x <= 1.01) / max(len(md), 1))
    r["esp_2"] = round(100 * sum(1 for x in md if 1.01 < x <= 2.01) / max(len(md), 1))
    r["esp_3mais"] = round(100 * sum(1 for x in md if x > 2.01) / max(len(md), 1))
    r["esp_menor_que_1"] = sum(1 for x in md if x < 0.99)
    # ângulos "redondos" (múltiplos de 2,5°)
    ang = []
    for b in g["bones"]:
        ang += [x for x in b.get("rotation", [0, 0, 0]) if abs(x) > 1e-6]
        for c in b.get("cubes", []):
            ang += [x for x in c.get("rotation", [0, 0, 0]) if abs(x) > 1e-6]
    r["angulos"] = len(ang)
    r["pct_ang_2_5"] = round(100 * sum(1 for x in ang if abs(x / 2.5 - round(x / 2.5)) < 1e-3) / max(len(ang), 1))
    # ---- UV esticado ----
    estic = 0; tot = 0; pior = 1.0
    for c in cs:
        s = c["tam"]
        dims = dict(north=(s[0], s[1]), south=(s[0], s[1]), east=(s[2], s[1]), west=(s[2], s[1]), up=(s[0], s[2]), down=(s[0], s[2]))
        ruim = False
        for f, rt in c["rets"].items():
            w, h = dims[f]
            tw, th = abs(rt[2] - rt[0]), abs(rt[3] - rt[1])
            for a, b in ((w, tw), (h, th)):
                if a < 0.5 or b < 0.5:
                    continue
                q = a / b
                if abs(q - 1) > 0.04:
                    ruim = True
                    pior = max(pior, q, 1 / q)
        tot += 1; estic += ruim
    r["pct_uv_esticado"] = round(100 * estic / max(tot, 1)); r["pior_estic"] = round(pior, 2)
    # ---- pintura: natureza ----
    acc = dict(area=0.0, zig=0.0, isol=0.0, borda=0.0, mono=0.0, grad_v=0.0, grad_abs=0.0, tons=0.0, cont=0.0)
    nf = 0
    for c in sol:
        for face, rt in c["rets"].items():
            b = bloco_tex(tex, rt)
            if b.shape[0] < 6 or b.shape[1] < 6 or (b[..., 3] > 0).mean() < 0.98:
                continue
            L = lum(b[..., :3]); A = L.size
            # vai-e-volta: trocas de sinal entre diferenças vizinhas (linhas e colunas)
            zz = 0; tt = 0
            for M in (L, L.T):
                d = np.diff(M, axis=1)
                for ln in d:
                    nz = ln[np.abs(ln) > 0.5]
                    if len(nz) > 1:
                        zz += int((np.sign(nz[1:]) != np.sign(nz[:-1])).sum()); tt += len(nz) - 1
            zig = zz / tt if tt else 0.0
            # pixel isolado: difere dos 4 vizinhos
            k = (b[..., 0].astype(np.int64) << 16) | (b[..., 1].astype(np.int64) << 8) | b[..., 2].astype(np.int64)
            ce = k[1:-1, 1:-1]
            iso = ((ce != k[:-2, 1:-1]) & (ce != k[2:, 1:-1]) & (ce != k[1:-1, :-2]) & (ce != k[1:-1, 2:])).mean()
            # borda × miolo
            anel = np.ones_like(L, bool); anel[1:-1, 1:-1] = False
            borda = float(L[anel].mean() - L[~anel].mean())
            # degradê vertical: correlação da luz média de cada linha com a altura
            lin = L.mean(axis=1)
            if lin.std() > 0.5:
                mono = float(np.corrcoef(np.arange(len(lin)), lin)[0, 1])
            else:
                mono = 0.0
            h3 = max(L.shape[0] // 3, 1)
            gv = float(L[:h3].mean() - L[-h3:].mean())
            tons = len(np.unique(np.round(L / 6)))
            acc["area"] += A; acc["zig"] += zig * A; acc["isol"] += iso * A; acc["borda"] += borda * A
            acc["mono"] += abs(mono) * A; acc["grad_v"] += gv * A; acc["grad_abs"] += abs(gv) * A; acc["tons"] += tons * A
            acc["cont"] += float(np.percentile(L, 95) - np.percentile(L, 5)) * A
            nf += 1
    A = max(acc["area"], 1)
    r.update(faces=nf, vai_e_volta=round(100 * acc["zig"] / A), px_isolado=round(100 * acc["isol"] / A, 1),
             borda_menos_miolo=round(acc["borda"] / A, 1), degrade_vertical=round(acc["mono"] / A, 2),
             topo_menos_base=round(acc["grad_v"] / A, 1), amplitude_face=round(acc["cont"] / A, 1), niveis_luz_face=round(acc["tons"] / A, 1))
    # ---- paleta: tons por material ----
    op = tex[..., 3] > 0
    px = tex[op][:, :3].astype(np.uint8)
    cores, cnt = np.unique(px.reshape(-1, 3), axis=0, return_counts=True)
    w = cnt / cnt.sum()
    grupos = {}
    for c, p in zip(cores, w):
        h, s, v = colorsys.rgb_to_hsv(*(c / 255.0))
        chave = "cinza" if s < 0.15 else int(h * 12)
        grupos.setdefault(chave, []).append((p, v))
    mat = [(sum(p for p, _ in g), len([1 for p, _ in g if p > 0.002])) for g in grupos.values()]
    mat = [x for x in mat if x[0] > 0.02]
    r["materiais"] = len(mat)
    r["tons_por_material"] = round(float(np.mean([t for _, t in mat])), 1) if mat else 0
    r["cores_acima_0_2pct"] = int((w > 0.002).sum())
    r["cores_raras_pct"] = round(100 * float(w[w <= 0.002].sum()), 1)
    return r


if __name__ == "__main__":
    res = []
    for nme in sys.argv[2].split(","):
        try:
            m = nosso(nme) if nme in NOSSOS else cob(nme)
            x = medir(m); res.append(x)
            print("%-11s infl %3d%% giroPç %3d%% ang2,5 %3d%% | esp1 %3d%% esp2 %3d%% esp3+ %3d%% <1:%2d | uvEst %3d%% (%.2f) | "
                  "vaivolta %3d%% isol %4.1f%% borda %+5.1f degr %.2f topo-base %+5.1f ampl %5.1f niv %4.1f | mat %d tons/mat %4.1f cores>0,2%% %3d raras %4.1f%%"
                  % (x["id"], x["pct_inflate"], x["pct_giro_peca"], x["pct_ang_2_5"], x["esp_1"], x["esp_2"], x["esp_3mais"], x["esp_menor_que_1"],
                     x["pct_uv_esticado"], x["pior_estic"], x["vai_e_volta"], x["px_isolado"], x["borda_menos_miolo"], x["degrade_vertical"],
                     x["topo_menos_base"], x["amplitude_face"], x["niveis_luz_face"], x["materiais"], x["tons_por_material"],
                     x["cores_acima_0_2pct"], x["cores_raras_pct"]), flush=True)
        except SystemExit as e:
            print("FALTA", nme, e)
        except Exception as e:
            import traceback
            print("ERRO", nme, repr(e)); traceback.print_exc()
    json.dump(res, open(sys.argv[1], "w", encoding="utf-8"), ensure_ascii=False, indent=1)
