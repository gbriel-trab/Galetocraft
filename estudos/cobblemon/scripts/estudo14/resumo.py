"""Tabela-resumo do Estudo 14: mínimo, quartis, mediana e máximo do Cobblemon ao lado dos nossos 5.
Lê os JSON de estudos/cobblemon/estudo_14_divergencia/dados (saída de medir_divergencia.py e medir2.py)."""
import json
import os

import numpy as np

D = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "estudo_14_divergencia", "dados")
a = {x["id"]: x for x in json.load(open(os.path.join(D, "cobblemon.json"), encoding="utf-8"))}
b = {x["id"]: x for x in json.load(open(os.path.join(D, "pintura_uv.json"), encoding="utf-8"))}
n = {x["id"]: x for x in json.load(open(os.path.join(D, "nossos.json"), encoding="utf-8"))}
cob = [k for k in a if k in b]
aves = [k for k in cob if k in ("blaziken", "combusken", "braviary", "staraptor", "talonflame", "pidgeot", "decidueye", "quaquaval",
                               "empoleon", "honchkrow", "sirfetchd", "dodrio", "corviknight", "swellow", "noctowl", "unfezant")]
print(len(cob), "cobblemon;", len(aves), "aves")
campos1 = ["altura_u", "blocos", "texel_por_pixel", "pecas", "pct_planos", "finas", "pct_frac", "pct_tortas", "sobreposicao", "pct_enterrados",
           "u2_por_peca_med", "emenda_med", "cores", "top16", "cores_por_face", "trocas_pct", "salto_luz", "salto_p90", "tira_px", "dp_luz",
           "pct_area_chapada", "sat_media", "val_medio", "pct_quase_preto", "uv_caixa", "maiores_3_pct_vol", "vol_mediano_solido"]
campos2 = ["pct_inflate", "pct_giro_peca", "pct_ang_2_5", "esp_1", "esp_2", "esp_3mais", "esp_menor_que_1", "pct_uv_esticado", "pior_estic",
           "vai_e_volta", "px_isolado", "borda_menos_miolo", "degrade_vertical", "amplitude_face", "niveis_luz_face", "materiais",
           "tons_por_material", "cores_acima_0_2pct", "cores_raras_pct", "ossos"]
ord_n = ["cocorak", "cocorion", "pirococo", "cocorrego", "esporoco"]
print("%-20s %7s %7s %7s %7s %7s | %7s | %s" % ("medida", "min", "p25", "MED", "p75", "max", "aves", "  ".join("%9s" % x[:9] for x in ord_n)))
for src, campos in ((a, campos1), (b, campos2)):
    for c in campos:
        v = np.array([src[k][c] for k in cob if c in src[k]], float)
        va = np.array([src[k][c] for k in aves if c in src[k]], float)
        ns = []
        for k in ord_n:
            x = n[k].get(c) if src is a else b[k].get(c)
            ns.append("%9s" % ("-" if x is None else ("%.2f" % x if isinstance(x, float) else str(x))))
        print("%-20s %7.2f %7.2f %7.2f %7.2f %7.2f | %7.2f | %s" % (c, v.min(), np.percentile(v, 25), np.median(v), np.percentile(v, 75), v.max(),
                                                                 np.median(va), "  ".join(ns)))
# silhueta por vista (planos)
for c in ("pct_sil_planos", "enchimento", "recorte"):
    for vista in ("frente", "perfil"):
        v = np.array([a[k]["vistas"][vista][c] for k in aves], float)
        print("%-14s %-7s aves med %6.2f (p25 %5.2f p75 %5.2f) | nossos %s" % (c, vista, np.median(v), np.percentile(v, 25), np.percentile(v, 75),
              "  ".join("%s %.2f" % (k[:6], n[k]["vistas"][vista][c]) for k in ord_n)))
print("tex nossos:", {k: n[k]["tex"] for k in ord_n})
print("tex cob:", {k: a[k]["tex"] for k in cob})
