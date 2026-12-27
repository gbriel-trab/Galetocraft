"""Mini-linguagem para escrever animações no estilo Cobblemon (formato Bedrock, lido pelo GeckoLib).

Tudo na CONVENÇÃO DO ARQUIVO (a mesma dos .animation.json do Cobblemon), para que os números do estudo
(docs/animacao/ESTUDO_ANIMACAO_COBBLEMON.md) possam ser copiados direto:
- rotação X +  = inclina para a frente/para baixo (cabeça acena; perna leva o pé para TRÁS; bico inferior ABRE);
- rotação Y +  = gira para a direita real da criatura;
- rotação Z +  = rola o topo para a esquerda real (asa do lado esquerdo desce, asa do lado direito sobe);
- posição: X + = esquerda real, Y + = cima, Z - = frente.
- Movimento simétrico dos dois lados: X igual, Y e Z com sinal trocado (ver espelhar()).

Os dois blocos básicos:
- onda(): uma senoide Molang 'base + amp*sin(q.anim_time*vel - fase)'. vel em graus por segundo, escolhida para
  fechar o laço: 'ciclos' voltas completas na duração da animação. É o que o Cobblemon usa em quase todo idle,
  andar, correr, dormir e voar (651 de 962 idles e 607 de 618 andares).
- chaves(): keyframes com interpolação 'catmullrom' (curva suave, o padrão dos golpes, gritos e quedas).
"""
import json, math

T = "q.anim_time"

def _n(v):
    """Número curto e estável para o JSON."""
    v = round(float(v), 3)
    return 0 if v == 0 else (int(v) if v == int(v) else v)

def _fmt(v):
    v = _n(v)
    return str(v)

class Expr(str):
    """Uma expressão Molang (texto). Combine com soma() e neg()."""

def neg(a):
    """-a para número ou expressão."""
    if isinstance(a, (int, float)): return _n(-a)
    a = str(a)
    return Expr(a[2:-1]) if a.startswith("-(") and a.endswith(")") else Expr(f"-({a})")

def mul(a, k):
    """a*k para número ou expressão (k número)."""
    if isinstance(a, (int, float)): return _n(a * k)
    return Expr(f"({a})*{_fmt(k)}") if k != 1 else a

def soma(*termos):
    """Soma números e expressões, simplificando: soma(2, onda(...), onda(...))."""
    num = sum(t for t in termos if isinstance(t, (int, float)))
    exprs = [str(t) for t in termos if not isinstance(t, (int, float)) and t not in (None, "")]
    if not exprs: return _n(num)
    s = "+".join(exprs).replace("+-", "-")
    if abs(num) > 1e-9: s = f"{_fmt(num)}+{s}".replace("+-", "-")
    return Expr(s)

def onda(amp, duracao, ciclos=1, fase=0.0, base=0.0, cos=False):
    """base + amp*sin(360*ciclos/duracao * t - fase). fase em graus: fase positiva = ATRASA (a parte segue a outra).
    Se amp == 0 devolve só a base."""
    if abs(amp) < 1e-6: return _n(base)
    vel = 360.0 * ciclos / duracao
    f = "math.cos" if cos else "math.sin"
    arg = f"{T}*{_fmt(vel)}"
    if abs(fase) > 1e-6: arg += f"-{_fmt(fase)}" if fase > 0 else f"+{_fmt(-fase)}"
    e = f"{f}({arg})*{_fmt(amp)}"
    return soma(base, Expr(e))

def vetor(x=0, y=0, z=0):
    return [x if isinstance(x, str) else _n(x), y if isinstance(y, str) else _n(y), z if isinstance(z, str) else _n(z)]

def chaves(pontos, modo="catmullrom"):
    """pontos: {tempo: (x, y, z)} ou {tempo: ('degrau', antes, depois)} -> keyframes Bedrock."""
    out = {}
    for t in sorted(pontos):
        v = pontos[t]
        k = f"{_n(t)}" if isinstance(_n(t), int) else f"{t:.4f}".rstrip("0").rstrip(".")
        if isinstance(v, tuple) and len(v) == 3 and v[0] == "degrau":
            out[k] = {"pre": vetor(*v[1]), "post": vetor(*v[2])}
        else:
            out[k] = {"post": vetor(*v), "lerp_mode": modo} if modo != "linear" else vetor(*v)
    return out

def espelhar(v, lado):
    """Valor pensado para o lado ESQUERDO real (lado=+1) -> mesmo movimento no lado dado (Y e Z trocam de sinal)."""
    x, y, z = v
    return (x, y, z) if lado >= 0 else (x, neg(y), neg(z))

class Animacao:
    def __init__(self, nome, duracao=None, laco=True):
        self.nome, self.duracao, self.laco = nome, duracao, laco
        self.ossos = {}; self.sons = {}

    def _canal(self, osso, canal, valor):
        self.ossos.setdefault(osso, {})[canal] = valor
        return self

    def rot(self, osso, x=0, y=0, z=0): return self._canal(osso, "rotation", vetor(x, y, z))
    def pos(self, osso, x=0, y=0, z=0): return self._canal(osso, "position", vetor(x, y, z))
    def esc(self, osso, x=1, y=1, z=1): return self._canal(osso, "scale", vetor(x, y, z))
    def rot_chaves(self, osso, pontos, modo="catmullrom"): return self._canal(osso, "rotation", chaves(pontos, modo))
    def pos_chaves(self, osso, pontos, modo="catmullrom"): return self._canal(osso, "position", chaves(pontos, modo))
    def esc_chaves(self, osso, pontos, modo="catmullrom"): return self._canal(osso, "scale", chaves(pontos, modo))

    def json(self, id_):
        a = {}
        if self.laco: a["loop"] = True
        if self.duracao: a["animation_length"] = _n(self.duracao)
        a["bones"] = self.ossos
        if self.sons: a["sound_effects"] = self.sons
        return f"animation.{id_}.{self.nome}", a

def arquivo(id_, animacoes):
    return {"format_version": "1.8.0", "animations": dict(a.json(id_) for a in animacoes)}

def salvar(caminho, id_, animacoes):
    with open(caminho, "w", encoding="utf-8") as f:
        json.dump(arquivo(id_, animacoes), f, indent=1, ensure_ascii=False)
