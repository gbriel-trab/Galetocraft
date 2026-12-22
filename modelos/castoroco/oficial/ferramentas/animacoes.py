"""Castorocó #017 v3 — ANIMAÇÕES (depois do "Está aprovado faça o commit" do dono, 07/12/2026; rodada v3s).

Gera ../saida/castoroco.animation.json com os 4 nomes que o mod toca (GaloEntity):
  animation.castoroco.idle  (4 s, laço)   a pose parada aprovada respirando: cabeça olha ±5°, bico estala, asas,
                                          folhas e pá balançam
  animation.castoroco.walk  (1 s, laço)   passo curto de ave gorda: perna ±20°, joelho dobra na volta, gingado
  animation.castoroco.briga (2 s, laço)   a pose EM RINHA aprovada (corpo 20° à frente, asas abertas, pá erguida) com
                                          as asas batendo
  animation.castoroco.dor   (1,25 s)      por cima da briga: tranco da cabeça para trás, bico abre

Os valores da pose parada e da briga são os da saída aprovada (CHECAR idle/briga ok). Sem golpe próprio.

Uso: python -I -X utf8 animacoes.py
"""
import json
from pathlib import Path

ID = "castoroco"
SAIDA = Path(__file__).resolve().parent.parent / "saida" / f"{ID}.animation.json"
T = "q.anim_time"
PERNA = 5.0          # do pivô da coxa (y 5) ao chão


def sen(f, fase=0):
    return f"math.sin({T} * {f}{fase:+g})" if fase else f"math.sin({T} * {f})"


def cos(f):
    return f"math.cos({T} * {f})"


def janela(meio, meia):
    return f"math.clamp(({meia:g} - math.abs({T} - {meio:g})) * 100, 0, 1)"


def e(base, *ondas):
    """base + Σ k·função → número ou texto Molang"""
    if not ondas:
        return base
    s = f"{base:g}" if base else ""
    for k, fn in ondas:
        if not s:
            s = f"{k:g} * {fn}"
        else:
            s += f" + {k:g} * {fn}" if k >= 0 else f" - {-k:g} * {fn}"
    return s


def folhas(f, k):
    return {f"folha_{l}_{t}": {"rotation": [e(0, (k, sen(f, fase))), 0, 0]}
            for l in "de" for t, fase in (("grande", -40), ("pequena", -80))}


def idle():
    f = 180
    return {"loop": True, "animation_length": 4.0, "bones": {
        "corpo": {"rotation": [e(2.5, (0.8, sen(f))), 0, 0]},
        "cabeca": {"rotation": [e(0, (-1, sen(f))), e(0, (5, sen(90))), 0]},
        "maxila": {"rotation": [e(0, (8, janela(3.0, 0.12))), 0, 0]},
        "asa_e": {"rotation": [0, 0, e(2.5, (1.5, sen(f, -40)))]},
        "asa_d": {"rotation": [0, 0, e(-2.5, (-1.5, sen(f, -40)))]},
        "cauda": {"rotation": [e(-2.5, (3, sen(90))), e(0, (3, sen(90, -30))), 0]},
        "coxa_e": {"rotation": [0, 0, -2.5]}, "coxa_d": {"rotation": [0, 0, 2.5]},
        "pe_e": {"rotation": [0, 0, 2.5]}, "pe_d": {"rotation": [0, 0, -2.5]},
        **folhas(f, 3),
    }}


def walk():
    f = 360
    je, jd = f"math.max(0, {cos(f)})", f"math.max(0, -{cos(f)})"
    return {"loop": True, "animation_length": 1.0, "bones": {
        ID: {"position": [0, e(-PERNA, (PERNA, f"math.cos(20 * {sen(f)})")), 0]},
        "coxa_e": {"rotation": [e(0, (-20, sen(f))), 0, -2.5], "position": [0, e(0, (0.5, je)), 0]},
        "coxa_d": {"rotation": [e(0, (20, sen(f))), 0, 2.5], "position": [0, e(0, (0.5, jd)), 0]},
        "canela_e": {"rotation": [e(0, (15, je)), 0, 0]},
        "canela_d": {"rotation": [e(0, (15, jd)), 0, 0]},
        "pe_e": {"rotation": [e(0, (20, sen(f)), (-15, je)), 0, 2.5]},
        "pe_d": {"rotation": [e(0, (-20, sen(f)), (-15, jd)), 0, -2.5]},
        "corpo": {"rotation": [e(2.5, (1, sen(2 * f))), e(0, (4, sen(f))), e(0, (-4, sen(f)))]},
        "cabeca": {"rotation": [e(0, (3, sen(2 * f))), e(0, (-3, sen(f))), 0]},
        "asa_e": {"rotation": [0, 0, e(2.5, (-2, sen(2 * f, -40)))]},
        "asa_d": {"rotation": [0, 0, e(-2.5, (2, sen(2 * f, -40)))]},
        "cauda": {"rotation": [e(-2.5, (-4, sen(2 * f, -60))), e(0, (-6, sen(f, -30))), 0]},
        **folhas(2 * f, 4),
    }}


def briga():
    """a pose aprovada com ondas por cima; os pés não saem do chão (a raiz não sobe nem desce)"""
    f = 180
    return {"loop": True, "animation_length": 2.0, "bones": {
        ID: {"position": [0, -1.5, 0]},
        "corpo": {"rotation": [20, 0, 0]},
        "cabeca": {"rotation": [e(-15, (2, sen(2 * f, -60))), e(0, (4, sen(f))), 0]},
        "maxila": {"rotation": [e(15, (-6, janela(1.0, 0.15))), 0, 0]},
        "asa_e": {"rotation": [-50, 0, e(15, (6, sen(2 * f)))]},
        "asa_d": {"rotation": [-50, 0, e(-15, (-6, sen(2 * f)))]},
        "cauda": {"rotation": [e(-55, (4, sen(f, -30))), 0, 0]},
        "coxa_e": {"rotation": [-35, 0, 0]}, "coxa_d": {"rotation": [-5, 0, 0]},
        "canela_e": {"rotation": [10, 0, 0]}, "canela_d": {"rotation": [-10, 0, 0]},
        "pe_e": {"rotation": [5, 0, 0]}, "pe_d": {"rotation": [-5, 0, 0]},
        **folhas(2 * f, 4),
    }}


def dor():
    """Por cima da briga (controlador de ação): os valores incluem a pose da briga."""
    def k(*pares):
        return {str(t): v for t, v in pares}
    return {"animation_length": 1.25, "bones": {
        "cabeca": {"rotation": k((0, [-15, 0, 0]), (0.12, [-27, 0, 0]), (0.55, [-15, 0, 0]), (1.25, [-15, 0, 0]))},
        "maxila": {"rotation": k((0, [15, 0, 0]), (0.08, [27, 0, 0]), (0.4, [15, 0, 0]), (1.25, [15, 0, 0]))},
        "cauda": {"rotation": k((0, [-55, 0, 0]), (0.15, [-70, 0, 0]), (0.5, [-50, 0, 0]), (1.25, [-55, 0, 0]))},
    }}


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        f"animation.{ID}.idle": idle(), f"animation.{ID}.walk": walk(),
        f"animation.{ID}.briga": briga(), f"animation.{ID}.dor": dor(),
    }}
    SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding="utf-8")
    print(SAIDA)
