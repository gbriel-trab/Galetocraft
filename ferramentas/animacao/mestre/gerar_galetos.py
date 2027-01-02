"""Gera TODAS as animações dos galetos do jogo a partir do esqueleto-mestre.

    python3 ferramentas/animacao/mestre/gerar_galetos.py [ids] [--so clipe,clipe] [--saida pasta]

Para cada espécie escreve um só arquivo (<id>.animation.json) com: laços do dia a dia, gestos do terreiro, trabalhos, dança, a luta (só os
gestos que os golpes dela pedem), os golpes exclusivos, a mania e a entrada em cena. E atualiza animacoes.json (durações, velocidade em que o
pé não patina, anel de estrelas de quem caiu, espaço da dança). A geometria e a textura aprovadas não são tocadas."""
import json, math, sys, time
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
AQUI = Path(__file__).resolve().parent; RAIZ = AQUI.parents[2]
sys.path[:0] = [str(AQUI), str(AQUI.parent), str(RAIZ / "ferramentas")]
import numpy as np
import base, brasa, capitao, esqueleto, golpes, gestos, jeitos, luta, mar, oficio, palco, presenca, profundezas, servico, truques, viver
from curvas import K
ASSETS = RAIZ / "galetocraft/src/main/resources/assets/galetocraft"; DADOS = RAIZ / "galetocraft/src/main/resources/galetocraft_dados"; BASE = AQUI.parent / "base"

SEM_CISCAR = {"libeloco", "wukoco"}                       # quem paira não cisca
VOA = {"quetzalcoco", "sirenoco", "wukoco"}               # passeia pelo ar por conta própria: tem o laço "voo" no lugar do esvoaçar
LACOS = {"idle", "solo", "walk", "virar", "trote", "corrida", "briga", "dormir", "deitado", "voo", "esvoacar", "nado", "dancar", "dancar_par"}
SOMADOS = {"cantar", "olhar", "bocejar", "nota", "desafina", "dor_somado", "ataque_somado"}

def lista(id_, dos_golpes):
    """{clipe: função(e, jeito) -> Cena}, na ordem em que vão para o arquivo."""
    r = {"idle": viver.parado}
    if id_ == "wukoco": r["solo"] = lambda e, j: viver.parado(e, j, "solo")
    r |= {"walk": viver.andar, "virar": viver.virar, "trote": viver.trotar, "corrida": viver.correr, "briga": luta.briga, "dormir": viver.dormir, "deitado": viver.deitado}
    if id_ in VOA: r["voo"] = viver.voo
    else: r["esvoacar"] = viver.esvoacar
    if id_ in esqueleto.MAR: r["nado"] = mar.nado
    if id_ == "abissario": import capitao; r["nado"] = capitao.nado
    r |= {"dancar": servico.dancar, "dancar_par": servico.dancar_par}
    r |= {n: getattr(gestos, n) for n in ("cantar", "olhar", "bocejar", "nota", "desafina", "sacudir", "exibir", "desmaio", "levantar")}
    if id_ not in SEM_CISCAR: r["ciscar"] = gestos.ciscar
    r |= {f"trabalho_{t}": getattr(servico, f"trabalho_{t}") for t in servico.TRABALHOS}
    r |= {n: getattr(oficio, n) for n in oficio.GESTOS}
    r |= {n: getattr(luta, n) for n in ("dor", "dor_forte", "dor_somado", "esquiva", "ataque", "ataque_somado", "vitoria")}
    r |= {n: getattr(luta, n) for n in sorted(dos_golpes)}
    r["apresentacao"] = palco.apresentacao
    r |= {n: (lambda e, j, n=n: truques.faz(e, j, n)) for n in truques.TRUQUES.get(id_, {})}
    return r | {n: presenca.com(id_, n, r[n]) for n in presenca.A_MAIS.get(id_, {})}

def estrelas(c):
    """O anel de estrelas em volta da cabeça de quem está caído, em blocos a partir dos pés: [esquerda dele, cima, frente, raio]."""
    e = c.e; esc = np.array([-1, 1, -1]) * e.bloco; cubos = e.ossos["cabeca"]["cubos"] or e.ossos[e.peito]["cubos"]; lo = np.min([q["de"] for q in cubos], 0); hi = np.max([q["ate"] for q in cubos], 0)
    larga = max(cubos, key=lambda q: math.prod(q["ate"][k] - q["de"][k] for k in range(3))); R, b = c.WR["cabeca"][-1], c.Wb["cabeca"][-1]
    x, y, z = (R @ ((lo + hi) / 2) + b) * esc; cab = (larga["ate"][0] - larga["de"][0]) / 2 * e.bloco; raio = cab + .2
    g = np.array([[a, d, f] for a in np.linspace(0, 1, 5) for d in np.linspace(0, 1, 5) for f in np.linspace(0, 1, 5)]); pts = []
    for n in e.ordem:
        if n in e.escondidos or "_lod" in n: continue
        for q in e.ossos[n]["cubos"]:
            de, ate = np.array(q["de"], float), np.array(q["ate"], float); v = de + (ate - de) * g
            if any(abs(k) > 1e-9 for k in q["rot"]): p = np.array(q["pivo"], float); v = (v - p) @ esqueleto.euler(q["rot"]).T + p
            pts.append((v @ c.WR[n][-1].T + c.Wb[n][-1]) * esc)
    pts = np.concatenate(pts); alto = []
    for k in range(24):
        a = k / 24 * 2 * math.pi; perto = pts[np.hypot(pts[:, 0] - x - raio * math.cos(a), pts[:, 2] - z - raio * math.sin(a)) < .09]; alto.append(perto[:, 1].max() if len(perto) else 0.0)
    y = max(y + .7 * cab + .14, float(np.percentile(alto, 40)) + .05); return [round(float(v), 3) for v in (x, y, z, raio)]

def alcance(c, par):
    """Quanto o corpo ocupa dançando, em blocos: [para a frente, para a frente durante a volta, para os lados]."""
    e = c.e; volta = 5.0 if par else 4.0; r = [0.0, 0.0, 0.0]
    for n in e.ordem:
        if n in e.escondidos or "_brilho" in n or "_lod" in n or not len(e.cantos(n)): continue
        w = np.einsum("tij,pj->tpi", c.WR[n], (e.cantos(n) - e.Nb[n]) @ e.NR[n]) + c.Wb[n][:, None]; f = -w[..., 2].min(1); m = (c.t >= volta) & (c.t <= volta + 1)
        r = [max(r[0], f[~m].max()), max(r[1], f[m].max()), max(r[2], np.abs(w[..., 0]).max())]
    return [round(float(v * e.bloco), 2) for v in r]

def na_terra(c):
    """Quanto alguma parte (menos as pernas e os efeitos) entra no chão, em alturas do bicho, e qual."""
    e = c.e; pior = (0.0, "", 0.0); cravadas = {n for k in c.crava for n in e.desc(e.asa[k])}
    for n in e.ordem:
        if n in e.efeitos or n in e.escondidos or n in cravadas or n == e.id or "_lod" in n or n.startswith(("pe_", "pata", "perna", "canela", "coxa")) or not len(q := e.cantos(n)): continue
        w = (np.einsum("tij,pj->tpi", c.WR[n], (q - e.Nb[n]) @ e.NR[n]) + c.Wb[n][:, None])[..., 1].min(1) - e.chao; m = w.argmin(); f = -(w[m] - min(0, q[:, 1].min() - e.chao)) / e.H
        if f > pior[0]: pior = (float(f), n, float(c.t[m]))
    return pior

def especie(a):
    id_, dos_golpes, altura, so, saida = a; t0 = time.time(); j = jeitos.jeito(id_); ant = base.carregar(BASE, id_); jt = lista(id_, dos_golpes); medidas = {}
    e0 = esqueleto.Esqueleto(id_, ASSETS, ant); bloco = altura / float(rig_altura(id_)); clipes = {}; mexe = set(); arq = Path(saida) / f"{id_}.animation.json"
    antigos = json.loads(arq.read_text(encoding="utf-8"))["animations"] if so and arq.exists() else {}
    def neutro(n): return "solo" if id_ == "wukoco" and n not in ("idle", "voo") else "idle"
    es = {}
    def esq(n):
        k = neutro(n)
        if k not in es: es[k] = esqueleto.Esqueleto(id_, ASSETS, ant, k, bloco)
        return es[k]
    if so: mexe = {esqueleto.apelido(id_, o) for n, d in antigos.items() if n.split(".")[-1] in LACOS for o in d["bones"]}
    for n in sorted(jt, key=lambda n: n not in LACOS):              # os laços primeiro: os gestos precisam mandar em tudo que eles mexem
        if so and n not in so: continue
        e = esq(n); c = jt[n](e, j); c.nome = n
        if n not in LACOS and n not in SOMADOS: c.so_corpo = True; c.obrigados = mexe - (set(e.efeitos) - {"nuvem", "bastao"})
        if n == "levantar":                                        # começa na pose exata em que ele caiu
            if not hasattr(e, "caido"): q = jt["desmaio"](e, j); q.nome = "desmaio"; q.so_corpo = True; q.obrigados = c.obrigados; q.assar(); e.caido = q.ultima
            c.parte_de = e.caido
        d = c.assar(); clipes[n] = d; medidas[n] = c.dur
        if n not in SOMADOS and (f := na_terra(c))[0] > .07: medidas.setdefault("terra", []).append((n, *f))
        if n in LACOS: mexe |= set(d["bones"])
        if n in ("walk", "trote", "corrida"): medidas[n + "_v"] = getattr(c, "velocidade", 0) * e.L * e.bloco if (e.perna or getattr(c, "pisa", False)) and j.anda != "paira" else 0
        if n == "desmaio": e.caido = c.ultima
        if n == "desmaio": medidas["estrelas"] = estrelas(c)
        if n in ("dancar", "dancar_par"): medidas[n + "_a"] = alcance(c, n == "dancar_par")
    if not so or "piscar" in so:
        p = ant["piscar"]; clipes["piscar"] = {"animation_length": .1667, "bones": {}}; medidas["piscar"] = .1667
        clipes["piscar"]["bones"] = json.loads((BASE / f"{id_}.json").read_text(encoding="utf-8"))["animations"]["piscar"]["bones"]
    for d in clipes.values(): d["bones"] = {esqueleto.de_volta(id_, o): c for o, c in d["bones"].items()}                      # no arquivo, os nomes do modelo
    todos = {k.split(".")[-1]: v for k, v in antigos.items()} | clipes; ordem = [n for n in [*jt, "piscar"] if n in todos]
    arq.parent.mkdir(parents=True, exist_ok=True); arq.write_text(json.dumps({"format_version": "1.8.0", "animations": {f"animation.{id_}.{n}": todos[n] for n in ordem}}, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")
    quadros = sum(len(v) if isinstance(v, dict) else 1 for d in todos.values() for o in d["bones"].values() for v in o.values())
    return id_, medidas, quadros, arq.stat().st_size, time.time() - t0

def rig_altura(id_):
    import rig; return rig.Rig(ASSETS / f"geckolib/models/entity/{id_}.geo.json").altura

def main():
    op = [a for a in sys.argv[1:] if a.startswith("--")]; ids = [a for i, a in enumerate(sys.argv[1:], 1) if not a.startswith("--") and sys.argv[i - 1] not in ("--so", "--saida")]
    so = set(sys.argv[sys.argv.index("--so") + 1].split(",")) if "--so" in op else None; saida = sys.argv[sys.argv.index("--saida") + 1] if "--saida" in op else str(ASSETS / "geckolib/animations/entity")
    import integrar_aprovados as I
    alt = I.alturas(); fichas = json.loads((DADOS / "especies.json").read_text(encoding="utf-8")); fichas = fichas["especies"] if isinstance(fichas, dict) else fichas; pede = golpes.por_especie(str(DADOS)); golpes.grava(str(DADOS))
    ids = ids or [f["id"] for f in fichas]; num = {f["id"]: f["numero"] for f in fichas}
    arq = DADOS / "animacoes.json"; dados = json.loads(arq.read_text(encoding="utf-8")); t0 = time.time(); Q = B = 0
    with ProcessPoolExecutor(4) as p:
        for id_, m, q, b, s in p.map(especie, [(i, pede.get(num[i], pede.get(str(num[i]), set(golpes.DE_TODOS))), alt[i], so, saida) for i in ids]):
            terra = m.pop("terra", []); f = dados["especies"].setdefault(id_, {}); dur = {n: round(v * 20) for n, v in m.items() if not n.endswith(("_v", "_a")) and n != "estrelas"}; f["clipes"] = (f["clipes"] | dur) if so else dur
            if m.keys() & {"walk_v", "trote_v", "corrida_v"}:
                for k, n in (("andar", "walk_v"), ("trotar", "trote_v"), ("correr", "corrida_v")):
                    if m.get(n): f[k] = round(float(m[n]), 3)
                    elif n in m: f.pop(k, None)
            if "estrelas" in m: f["estrelas"] = m["estrelas"]
            if "dancar_a" in m: f["danca"] = [max(x) for x in zip(m["dancar_a"], m["dancar_par_a"])]
            for t in terra: print(f"    {id_} {t[0]}: {t[2]} entra {t[1]:.2f} no chão aos {t[3]:.2f} s")
            Q += q; B += b; print(f"{id_:12} {len(f['clipes']):3} clipes {q:7} quadros {b / 1024:7.0f} KB  andar {f.get('andar')} trotar {f.get('trotar')} correr {f.get('correr')}  ({s:.1f} s)", flush=True)
    if saida == str(ASSETS / "geckolib/animations/entity"): arq.write_text(json.dumps(dados, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    print(f"{len(ids)} galetos, {Q} quadros, {B / 1048576:.1f} MB em {time.time() - t0:.0f} s")

if __name__ == "__main__": main()
