# Estudo 7 (complemento): quanto da SILHUETA vem das penas em plano e quanto elas se MEXEM no idle.
# Uso: python -I medir_penas_extra.py <pasta_de_trabalho> <penas.json> <ferramentas/> <saida.json>
import json, os, sys
import numpy as np
from PIL import Image

RAIZ, PJ, FERR, SAIDA = sys.argv[1:5]
sys.path.insert(0, FERR); sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import render_geo as rg  # noqa: E402
from molang_amostra import amostrar  # noqa: E402

dados = {r["id"]: r for r in json.load(open(PJ, encoding="utf-8"))}
FUNDO = (236, 238, 242)


def area(faces, tex, yaw, pitch):
    im = np.asarray(rg.desenhar(faces, tex, yaw, pitch, 4, fundo=FUNDO, margem=2, ss=1)).astype(int)
    return int((np.abs(im - np.array(FUNDO)).sum(-1) > 6).sum())


out = []
for tid, r in sorted(dados.items()):
    pasta = os.path.join(RAIZ, "M", tid)
    g = next(f for f in os.listdir(pasta) if f.endswith(".geo.json")); base = g[:-9]
    geo = json.load(open(os.path.join(pasta, g), encoding="utf-8-sig"))
    tp = os.path.join(RAIZ, "T", tid, base + ".png")
    if not os.path.exists(tp):
        tp = os.path.join(RAIZ, "T", tid, [f for f in os.listdir(os.path.join(RAIZ, "T", tid)) if "shiny" not in f and "alpha" not in f][0])
    tex = np.asarray(Image.open(tp).convert("RGBA")).astype(np.float32)
    ap = os.path.join(RAIZ, "A", tid)
    apath = next((os.path.join(ap, f) for f in os.listdir(ap) if f.endswith(".json")), None) if os.path.isdir(ap) else None
    an = json.load(open(apath, encoding="utf-8-sig")).get("animations", {}) if apath else {}
    nome = next((k for k in an if k.endswith("ground_idle")), next((k for k in an if "idle" in k), None))
    pose = rg.carregar_animacao(apath, nome) if nome else {}
    cheio, sem = rg.faces_do_modelo(geo, pose), rg.faces_do_modelo(geo, pose, sem_planos=True)
    sil = {}
    for v, (yaw, pitch) in {"3/4": (35, -20), "lado": (90, 0), "frente": (0, 0)}.items():
        a, b = area(cheio, tex, yaw, pitch), area(sem, tex, yaw, pitch)
        sil[v] = round(1 - b / a, 3) if a else None
    # movimento no idle: amplitude (pico a pico, graus) dos ossos com plano de pena × ossos do tronco/cabeça
    mov = {"pena": [], "corpo": []}
    if nome:
        A = an[nome]; comp = float(A.get("animation_length", 2) or 2); ts = np.linspace(0, comp, 49)
        com_plano = {p["osso"] for p in r["pecas"] if p["tipo"] == "plano" and p["reg"] in ("crista", "asa", "cauda", "gola_peito", "braco")}
        for b, d in A.get("bones", {}).items():
            if "rotation" not in d:
                continue
            try:
                res = amostrar(d["rotation"], comp, ts)
            except Exception:
                res = None
            if not res:
                continue
            amp = float(max(np.ptp(np.asarray(x, float)) for x in res[0]))
            if b in com_plano or __import__("re").search(r"tail|wing|hair|crest|plume|tuft|feather|fluff", b):
                mov["pena"].append(amp)
            elif any(k in b for k in ("torso", "body", "chest", "head", "neck")):
                mov["corpo"].append(amp)
    out.append({"id": tid, "silhueta_dos_planos": sil,
                "amp_pena_med": round(float(np.median(mov["pena"])), 1) if mov["pena"] else None, "n_pena_anim": len(mov["pena"]),
                "amp_corpo_med": round(float(np.median(mov["corpo"])), 1) if mov["corpo"] else None,
                "amp_pena_max": round(float(max(mov["pena"])), 1) if mov["pena"] else None,
                "frac_pena_mexe": round(float(np.mean([x > 0.5 for x in mov["pena"]])), 2) if mov["pena"] else None})
    o = out[-1]
    print(f"{tid:20s} silhueta dos planos 3/4 {sil['3/4']:.0%} lado {sil['lado']:.0%} frente {sil['frente']:.0%} | "
          f"idle: penas {o['amp_pena_med']}° ({o['n_pena_anim']} ossos) × corpo {o['amp_corpo_med']}°")
json.dump(out, open(SAIDA, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
s = [o["silhueta_dos_planos"]["3/4"] for o in out]
print("mediana silhueta dos planos (3/4):", np.median(s), "| 10–90%:", np.percentile(s, 10), np.percentile(s, 90))
pa = [o["amp_pena_med"] for o in out if o["amp_pena_med"] is not None]; ca = [o["amp_corpo_med"] for o in out if o["amp_corpo_med"] is not None]
print("idle: amplitude mediana penas", np.median(pa), "° × corpo", np.median(ca), "°")
mx = [o["amp_pena_max"] for o in out if o["amp_pena_max"] is not None]; fr = [o["frac_pena_mexe"] for o in out if o["frac_pena_mexe"] is not None]
print("idle: maior amplitude de pena por espécie (mediana)", np.median(mx), "° (10–90%:", np.percentile(mx, 10), np.percentile(mx, 90), ") | fração de ossos de pena que mexem (mediana)", np.median(fr))
for o in out: print("  ", o["id"], "máx", o["amp_pena_max"], "° | mexem", o["frac_pena_mexe"])
