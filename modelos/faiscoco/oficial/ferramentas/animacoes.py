"""Faíscocó #015 v2 — ANIMAÇÕES (depois do "aprovados" do dono, 07/12/2026).

Gera ../saida/faiscoco.animation.json com os 4 nomes que o mod toca (GaloEntity):
  animation.faiscoco.idle  (4 s, laço)   a pose parada aprovada (e30) respirando: peito, cabeça olha ±5°, cauda,
                                         lanterna e capa balançam, um estalo do bico
  animation.faiscoco.walk  (1 s, laço)   passo de ave: perna ±18°, joelho dobra na volta, pé nivelado e no chão
  animation.faiscoco.briga (2 s, laço)   a pose EM RINHA aprovada, com as asas batendo e a lanterna balançando
  animation.faiscoco.dor   (1,25 s)      por cima da briga: tranco do peito e da cabeça para trás, bico abre

Valores já no sistema do Bedrock (os sinais medidos no Cocórvolt: canela + dobra o joelho; peito/cabeça − tombam
para trás; maxila + abre). Sem golpe: o Faíscocó não está em ESPECIES_COM_ATAQUE.

Uso: python -I -X utf8 animacoes.py
"""
import json
from pathlib import Path

ID = "faiscoco"
SAIDA = Path(__file__).resolve().parent.parent / "saida" / f"{ID}.animation.json"
T = "q.anim_time"
PERNA = 9.0          # do pivô da coxa (y 9) ao chão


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


def idle():
    f = 180
    return {"loop": True, "animation_length": 4.0, "bones": {
        "peito": {"rotation": [e(0, (1, sen(f))), 0, 0], "position": [0, e(0, (0.2, sen(f))), 0]},
        "cabeca": {"rotation": [e(2.5, (-0.5, sen(f))), e(0, (5, sen(90))), 0]},
        "maxila": {"rotation": [e(0, (6, janela(3.0, 0.12))), 0, 0]},
        "lanterna": {"rotation": [e(0, (2, sen(f, -60))), 0, e(0, (1.5, sen(90, -30)))]},
        "capa_costas": {"rotation": [e(0, (1.5, sen(f, -40))), 0, 0]},
        "cauda": {"rotation": [e(2.5, (2, sen(90))), e(0, (2, sen(90, -30))), 0]},
        "coxa_e": {"rotation": [0, 0, -2.5]}, "coxa_d": {"rotation": [0, 0, 2.5]},
        "pe_e": {"rotation": [0, 0, 2.5]}, "pe_d": {"rotation": [0, 0, -2.5]},
    }}


def walk():
    f = 360
    je, jd = f"math.max(0, {cos(f)})", f"math.max(0, -{cos(f)})"
    return {"loop": True, "animation_length": 1.0, "bones": {
        ID: {"position": [0, e(-PERNA, (PERNA, f"math.cos(18 * {sen(f)})")), 0]},
        "coxa_e": {"rotation": [e(0, (-18, sen(f))), 0, -2.5], "position": [0, e(0, (0.5, je)), 0]},
        "coxa_d": {"rotation": [e(0, (18, sen(f))), 0, 2.5], "position": [0, e(0, (0.5, jd)), 0]},
        "canela_e": {"rotation": [e(0, (20, je)), 0, 0]},
        "canela_d": {"rotation": [e(0, (20, jd)), 0, 0]},
        "pe_e": {"rotation": [e(0, (18, sen(f)), (-20, je)), 0, 2.5]},
        "pe_d": {"rotation": [e(0, (-18, sen(f)), (-20, jd)), 0, -2.5]},
        "peito": {"rotation": [e(0, (1.5, sen(2 * f))), e(0, (5, sen(f))), e(0, (-3, sen(f)))]},
        "cabeca": {"rotation": [e(2.5, (3, sen(2 * f))), e(0, (-4, sen(f))), 0]},
        "lanterna": {"rotation": [e(0, (6, sen(2 * f, -90))), 0, e(0, (3, sen(f, -60)))]},
        "capa_costas": {"rotation": [e(0, (3, sen(2 * f, -60))), 0, 0]},
        "asa_e": {"rotation": [0, 0, e(0, (-2, sen(2 * f, -40)))]},
        "asa_d": {"rotation": [0, 0, e(0, (2, sen(2 * f, -40)))]},
        "cauda": {"rotation": [e(2.5, (-3, sen(2 * f, -60))), e(0, (-4, sen(f, -30))), 0]},
    }}


def briga():
    """a pose aprovada (e30) com ondas por cima; os pés não saem do chão (a raiz não sobe nem desce)"""
    f = 180
    return {"loop": True, "animation_length": 2.0, "bones": {
        ID: {"position": [0, -2.0, 0]},
        "corpo": {"rotation": [25.0, 0, 0]},
        "peito": {"rotation": [e(0, (1.5, sen(2 * f))), 0, 0]},
        "cabeca": {"rotation": [e(-20.0, (1.5, sen(2 * f, -60))), e(0, (4, sen(f))), 0]},
        "maxila": {"rotation": [e(20, (-6, janela(1.0, 0.15))), 0, 0]},
        "capa_costas": {"rotation": [e(30, (3, sen(2 * f, -40))), 0, 0]},
        "capa_e": {"rotation": [10, 0, -10]}, "capa_d": {"rotation": [10, 0, 10]},
        "lanterna": {"rotation": [e(-40.0, (4, sen(2 * f, -60))), 0, 0]},
        "asa_e": {"rotation": [0, 0, e(-25, (-5, sen(2 * f)))]},
        "asa_d": {"rotation": [0, 0, e(25, (5, sen(2 * f)))]},
        "cauda": {"rotation": [e(-15.0, (2, sen(f, -30))), 0, 0]},
        "coxa_e": {"rotation": [-55.0, 0, 0]}, "coxa_d": {"rotation": [5.0, 0, 0]},
        "canela_e": {"rotation": [20, 0, 0]}, "canela_d": {"rotation": [-10, 0, 0]},
        "pe_e": {"rotation": [10, 0, 0]}, "pe_d": {"rotation": [-20, 0, 0]},
    }}


def dor():
    """Por cima da briga (controlador de ação): os valores incluem a pose da briga."""
    def k(*pares):
        return {str(t): v for t, v in pares}
    return {"animation_length": 1.25, "bones": {
        "peito": {"rotation": k((0, [0, 0, 0]), (0.1, [-8, 0, 0]), (0.45, [0, 0, 0]), (1.25, [0, 0, 0]))},
        "cabeca": {"rotation": k((0, [-20, 0, 0]), (0.12, [-31, 0, 0]), (0.55, [-20, 0, 0]), (1.25, [-20, 0, 0]))},
        "maxila": {"rotation": k((0, [20, 0, 0]), (0.08, [30, 0, 0]), (0.4, [20, 0, 0]), (1.25, [20, 0, 0]))},
        "lanterna": {"rotation": k((0, [-40, 0, 0]), (0.15, [-58, 0, 0]), (0.5, [-32, 0, 0]), (0.8, [-40, 0, 0]),
                                   (1.25, [-40, 0, 0]))},
    }}


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        f"animation.{ID}.idle": idle(), f"animation.{ID}.walk": walk(),
        f"animation.{ID}.briga": briga(), f"animation.{ID}.dor": dor(),
    }}
    SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding="utf-8")
    print(SAIDA)
