"""O que as animações novas aproveitam das aprovadas, enxuto: a pose de descanso de cada peça, o olho fechado e o movimento dos efeitos
(fogo, corvos, coroa, folhas...). Lê os clipes da 0.16 e grava ferramentas/animacao/base/<id>.json.

    python3 base.py <pasta com os clipes antigos> <pasta de saída> [ids]"""
import json, sys
from pathlib import Path
sys.path[:0] = [str(Path(__file__).resolve().parent), str(Path(__file__).resolve().parents[1])]
import bedrock, esqueleto, truques

LACOS = ("walk", "corrida", "briga", "dormir", "deitado", "dancar", "dancar_par", "voo", "esvoacar")
def ler(pasta, id_):
    r = {}
    for n in (f"{id_}_vida", id_):
        f = Path(pasta) / f"{n}.animation.json"
        if f.exists(): r.update(json.loads(f.read_text(encoding="utf-8"))["animations"])
    return {k.split(".")[-1]: {**v, "bones": {esqueleto.apelido(id_, o): c for o, c in v.get("bones", {}).items()}} for k, v in r.items()}      # já com os nomes de dentro

def enxuta(pasta, recursos, id_):
    cru = ler(pasta, id_); b = bedrock.Animacao; clipes = {n: b(n, d) for n, d in cru.items()}; e = esqueleto.Esqueleto(id_, recursos, clipes); efeitos = set(e.efeitos) | {"galeto"}; olho = set(e.olho); saida = {}
    def quadro0(a, n):                                                # o valor do primeiro instante, sem os quadros
        q = a.amostrar(0).get(n); return None if q is None else q
    for n, d in cru.items():
        if n in ("idle", "solo"): fica, zero = efeitos, True
        elif n in LACOS or n in truques.TRUQUES.get(id_, {}) or n == "apresentacao": fica, zero = efeitos, False
        elif n == "piscar": fica, zero = olho, False
        else: continue
        if n == "dormir": fica = fica | olho
        o = {}
        for osso, canais in d.get("bones", {}).items():
            if osso in fica: o[osso] = canais; continue
            if not zero: continue
            c = {}
            for canal, v in canais.items():
                c[canal] = [round(float(x), 4) for x in clipes[n].ossos[osso][canal].valor(0.0, {"anim_time": 0.0})]
            o[osso] = c
        saida[n] = {**{k: v for k, v in d.items() if k != "bones"}, "bones": o}
    return {"_aviso": "Pose de descanso, olho fechado e efeitos dos clipes aprovados (ver mestre/base.py).", "animations": saida}

def carregar(pasta, id_):
    return {n: bedrock.Animacao(n, d) for n, d in json.loads((Path(pasta) / f"{id_}.json").read_text(encoding="utf-8"))["animations"].items()}

if __name__ == "__main__":
    de, para = Path(sys.argv[1]), Path(sys.argv[2]); para.mkdir(parents=True, exist_ok=True); rec = Path(__file__).resolve().parents[3] / "galetocraft/src/main/resources/assets/galetocraft"
    for id_ in sys.argv[3:] or sorted({f.name.split(".")[0].removesuffix("_vida") for f in de.glob("*.animation.json")}):
        (para / f"{id_}.json").write_text(json.dumps(enxuta(de, rec, id_), ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
