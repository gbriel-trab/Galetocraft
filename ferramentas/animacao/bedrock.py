"""Leitura de modelos (.geo.json) e animações (.animation.json) no formato Bedrock, do jeito que o GeckoLib 5 faz.

Serve para a prévia das animações (previa_anim.py) e para conferir números: amostra qualquer animação em qualquer
instante, com keyframes lineares, catmullrom, degraus (pre/post) e expressões Molang (math.sin em GRAUS, como no
Bedrock, no Cobblemon e no GeckoLib).

Convenções (conferidas no código do GeckoLib 5.4.5, BakedModelFactory / BakedAnimationsAdapter / RenderUtil):
- O arquivo .geo.json tem o X espelhado em relação ao Blockbench. Aqui tudo é convertido para o espaço do
  Blockbench (= espaço em que o GeckoLib desenha): pivô (-x, y, z); rotação (-rx, -ry, rz).
- Animação: rotação do arquivo (ax, ay, az) -> (-ax, -ay, az); posição (tx, ty, tz) -> (-tx, ty, tz).
  O valor do keyframe é SOMADO à rotação de repouso do osso (offset), como no Blockbench.
- Ordem por osso: translação da animação, vai ao pivô, gira Z, depois Y, depois X, escala, volta do pivô.
- Frente da criatura = -z. Lado com x > 0 NO ARQUIVO é o lado ESQUERDO real no jogo (convenção Bedrock/Cobblemon).
"""
import json, math, re
from pathlib import Path

# ---------------------------------------------------------------- Molang (subconjunto usado nas animações)
_FUNC = {
    "math.sin": lambda a: math.sin(math.radians(a)), "math.cos": lambda a: math.cos(math.radians(a)),
    "math.abs": abs, "math.min": min, "math.max": max, "math.sqrt": math.sqrt, "math.pow": pow,
    "math.floor": math.floor, "math.ceil": math.ceil, "math.round": round, "math.mod": math.fmod,
    "math.clamp": lambda v, a, b: max(a, min(b, v)), "math.lerp": lambda a, b, t: a + (b - a) * t,
    "math.exp": math.exp, "math.ln": math.log, "math.trunc": math.trunc,
    "math.asin": lambda v: math.degrees(math.asin(v)), "math.acos": lambda v: math.degrees(math.acos(v)),
    "math.atan": lambda v: math.degrees(math.atan(v)), "math.atan2": lambda y, x: math.degrees(math.atan2(y, x)),
    "math.hermite_blend": lambda t: 3 * t * t - 2 * t * t * t,
}
_cache = {}
ESTRITO = True          # False = expressão inválida vale 0 (para ler arquivos de terceiros, que às vezes têm erros)
ERROS = set()

def _traduzir(expr):
    s = expr.strip().rstrip(";").lower()            # Molang não diferencia maiúsculas (Math.cos == math.cos)
    s = re.sub(r"\bquery\.", "q.", s); s = re.sub(r"\bvariable\.", "v.", s)
    s = s.replace("&&", " and ").replace("||", " or ")
    s = re.sub(r"!(?!=)", " not ", s)
    s = re.sub(r"\bmath\.pi\b", "3.141592653589793", s)
    s = re.sub(r"\bmath\.([a-z_0-9]+)", r"M_\1", s)
    s = re.sub(r"\bq\.([a-z_0-9]+)", r"Q_\1", s)
    s = re.sub(r"\bv\.([a-z_0-9]+)", r"V_\1", s)
    if "?" in s:                                    # a ? b : c (um nível basta para as nossas expressões)
        m = re.match(r"^(.*?)\?(.*):(.*)$", s)
        if m: s = f"(({m.group(2)}) if ({m.group(1)}) else ({m.group(3)}))"
    return compile(s, "<molang>", "eval")

def molang(expr, ctx):
    """Avalia um número ou uma expressão Molang. ctx: {'anim_time': t, 'life_time': ..., outras queries}."""
    if isinstance(expr, (int, float)): return float(expr)
    cod = _cache.get(expr)
    if cod is None:
        try:
            cod = _cache[expr] = _traduzir(expr)
        except SyntaxError:
            if ESTRITO: raise ValueError(f"Molang inválido: {expr!r}")
            ERROS.add(expr); cod = _cache[expr] = compile("0", "<molang>", "eval")
    amb = {"__builtins__": {}}
    for k, f in _FUNC.items(): amb["M_" + k[5:]] = f
    for k, v in ctx.items(): amb["Q_" + k] = v
    for nome in cod.co_names:                       # query/variável desconhecida vale 0, como no Molang
        if nome not in amb and (nome[:2] in ("Q_", "V_") or not ESTRITO): amb[nome] = 0.0
    try:
        return float(eval(cod, amb))
    except Exception:
        if ESTRITO: raise
        ERROS.add(expr); return 0.0

# ---------------------------------------------------------------- keyframes
def _vetor(v):
    if isinstance(v, dict):
        v = v.get("post", v.get("pre", v.get("vector")))
    if isinstance(v, (int, float, str)): return [v, v, v]
    return list(v)

def _catmull(p0, p1, p2, p3, t):
    t2, t3 = t * t, t * t * t
    return 0.5 * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (-p0 + 3 * p1 - 3 * p2 + p3) * t3)

class Canal:
    """Um canal (rotation/position/scale) de um osso: vetor fixo, ou keyframes {tempo: vetor | {pre, post, lerp_mode}}."""
    def __init__(self, dado):
        self.fixo = None; self.chaves = []
        if not isinstance(dado, dict) or any(k in dado for k in ("pre", "post", "vector")):
            self.fixo = _vetor(dado); return
        for t, v in sorted(dado.items(), key=lambda kv: float(kv[0])):
            t = float(t)
            if isinstance(v, dict) and "pre" in v:       # degrau: valor de chegada diferente do de saída
                self.chaves.append((t - 1e-3 if t > 0 else t, _vetor(v["pre"]), v.get("lerp_mode", "linear")))
                if "post" in v: self.chaves.append((t, _vetor(v["post"]), v.get("lerp_mode", "linear")))
            else:
                modo = v.get("lerp_mode", "linear") if isinstance(v, dict) else "linear"
                self.chaves.append((t, _vetor(v), modo))

    def valor(self, t, ctx):
        if self.fixo is not None: return [molang(e, ctx) for e in self.fixo]
        ks = self.chaves
        if t <= ks[0][0]: return [molang(e, ctx) for e in ks[0][1]]
        if t >= ks[-1][0]: return [molang(e, ctx) for e in ks[-1][1]]
        i = max(j for j in range(len(ks)) if ks[j][0] <= t)
        (t1, v1, _), (t2, v2, modo) = ks[i], ks[i + 1]
        f = 0.0 if t2 == t1 else (t - t1) / (t2 - t1)
        a = [molang(e, ctx) for e in v1]; b = [molang(e, ctx) for e in v2]
        if modo == "catmullrom":                      # o GeckoLib usa a curva do keyframe de chegada
            p0 = [molang(e, ctx) for e in ks[i - 1][1]] if i > 0 else a
            p3 = [molang(e, ctx) for e in ks[i + 2][1]] if i + 2 < len(ks) else b
            return [_catmull(p0[k], a[k], b[k], p3[k], f) for k in range(3)]
        if modo == "step": return a
        return [a[k] + (b[k] - a[k]) * f for k in range(3)]

class Animacao:
    def __init__(self, nome, dado):
        self.nome = nome
        self.loop = dado.get("loop", False)
        self.duracao = float(dado.get("animation_length", 0) or 0)
        self.ossos = {o: {c: Canal(v) for c, v in canais.items() if c in ("rotation", "position", "scale")}
                      for o, canais in dado.get("bones", {}).items()}
        if not self.duracao:                           # sem animation_length: o último keyframe (ou 1 s se só Molang)
            fim = [k[0] for o in self.ossos.values() for c in o.values() for k in c.chaves]
            self.duracao = max(fim) if fim else 1.0

    def amostrar(self, t, extra=None):
        """Offsets por osso no instante t (s), já no espaço do Blockbench: {osso: (rot, pos, esc)}."""
        if self.loop and self.duracao > 0: t = t % self.duracao
        ctx = {"anim_time": t, "life_time": t}
        if extra: ctx.update(extra)
        saida = {}
        for osso, canais in self.ossos.items():
            r = canais["rotation"].valor(t, ctx) if "rotation" in canais else [0, 0, 0]
            p = canais["position"].valor(t, ctx) if "position" in canais else [0, 0, 0]
            s = canais["scale"].valor(t, ctx) if "scale" in canais else [1, 1, 1]
            saida[osso] = ((-r[0], -r[1], r[2]), (-p[0], p[1], p[2]), tuple(s))
        return saida

def carregar_animacoes(caminho):
    d = json.loads(Path(caminho).read_text(encoding="utf-8"))
    return {n.split(".")[-1]: Animacao(n, a) for n, a in d["animations"].items()}

# ---------------------------------------------------------------- geometria
def carregar_geo(caminho):
    """Ossos em espaço Blockbench: {nome: {pai, pivo, rot, cubos: [{de, ate, uv{face: (u1,v1,u2,v2)}, pivo, rot}]}}."""
    d = json.loads(Path(caminho).read_text(encoding="utf-8"))
    g = d["minecraft:geometry"][0]; desc = g["description"]
    ossos = {}
    for b in g["bones"]:
        px, py, pz = b.get("pivot", [0, 0, 0]); rx, ry, rz = b.get("rotation", [0, 0, 0])
        cubos = []
        for c in b.get("cubes", []):
            (ox, oy, oz), (sx, sy, sz) = c["origin"], c["size"]
            uv = {}
            for face, f in c.get("uv", {}).items():
                (u, v), (w, h) = f["uv"], f["uv_size"]
                uv[face] = (u + w, v + h, u, v) if face in ("up", "down") else (u, v, u + w, v + h)
            cp = c.get("pivot", [0, 0, 0]); cr = c.get("rotation", [0, 0, 0])
            cubos.append({"de": [-(ox + sx), oy, oz], "ate": [-ox, oy + sy, oz + sz], "uv": uv,
                          "pivo": [-cp[0], cp[1], cp[2]], "rot": [-cr[0], -cr[1], cr[2]]})
        ossos[b["name"]] = {"pai": b.get("parent"), "pivo": [-px, py, pz], "rot": [-rx, -ry, rz], "cubos": cubos}
    return ossos, (desc["texture_width"], desc["texture_height"])

def lado(ossos, nome):
    """+1 = lado esquerdo real (x > 0 no arquivo), -1 = direito real, 0 = no meio. (Espaço Blockbench: x < 0 = esquerdo.)"""
    x = ossos[nome]["pivo"][0]
    return 0 if abs(x) < 1e-6 else (1 if x < 0 else -1)
