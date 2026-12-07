"""Mariposocó #018 v1 — ANIMAÇÕES (depois do "aprovados" do dono, 07/12/2026).

Gera ../saida/mariposoco.animation.json com os 4 nomes que o mod toca (GaloEntity):
  animation.mariposoco.idle  (4 s, laço)   a pose parada aprovada (e13): asas FECHADAS, respira, cabeça olha em volta,
                                           antenas balançam (as ondas da rodada aprovada, sem mudança)
  animation.mariposoco.walk  (1 s, laço)   passo de ave: perna ±18°, joelho dobra na volta, pé nivelado e no chão;
                                           antenas e asas fechadas balançam no passo
  animation.mariposoco.briga (2 s, laço)   a pose EM RINHA aprovada: asas ABERTAS batendo (sem mudança)
  animation.mariposoco.dor   (1,25 s)      por cima da briga: tranco do peito e da cabeça para trás, antenas chicoteiam

Troca de asas só pela escala (a fechada e a aberta são conjuntos separados, lei 5). Valores no sistema do Bedrock
(sinais medidos no Cocórvolt: canela + dobra o joelho; peito/cabeça − tombam para trás). Sem golpe.

Uso: python -I -X utf8 animacoes.py
"""
import json
from pathlib import Path

ID = "mariposoco"
SAIDA = Path(__file__).resolve().parent.parent / "saida" / f"{ID}.animation.json"
T = "q.anim_time"
PERNA = 9.0          # do pivô da coxa (y 9) ao chão
UM, ZERO = [1, 1, 1], [0, 0, 0]
FECHADA = {"asa_aberta_e": {"scale": ZERO}, "asa_aberta_d": {"scale": ZERO},
           "asa_fechada_e": {"scale": UM}, "asa_fechada_d": {"scale": UM}}


def sen(f, fase=0):
    return f"math.sin({T} * {f}{fase:+g})" if fase else f"math.sin({T} * {f})"


def cos(f):
    return f"math.cos({T} * {f})"


def e(base, *ondas):
    if not ondas:
        return base
    s = f"{base:g}" if base else ""
    for k, fn in ondas:
        if not s:
            s = f"{k:g} * {fn}"
        else:
            s += f" + {k:g} * {fn}" if k >= 0 else f" - {-k:g} * {fn}"
    return s


def junta(*dicts):
    out = {}
    for d in dicts:
        for osso, canais in d.items():
            out.setdefault(osso, {}).update(canais)
    return out


def idle():
    """as ondas aprovadas na e13, iguais"""
    return {"loop": True, "animation_length": 4.0, "bones": junta(FECHADA, {
        "cabeca": {"rotation": [e(0, (-1.5, sen(180))), e(0, (4, sen(90))), 0]},
        "peito": {"rotation": [e(0, (1, sen(180))), 0, 0]},
        "antena_e": {"rotation": [e(0, (3, sen(180, -40))), 0, e(0, (2, sen(90, -30)))]},
        "antena_d": {"rotation": [e(0, (3, sen(180, -40))), 0, e(0, (-2, sen(90, -30)))]},
    })}


def walk():
    f = 360
    je, jd = f"math.max(0, {cos(f)})", f"math.max(0, -{cos(f)})"
    return {"loop": True, "animation_length": 1.0, "bones": junta(FECHADA, {
        ID: {"position": [0, e(-PERNA, (PERNA, f"math.cos(18 * {sen(f)})")), 0]},
        "coxa_e": {"rotation": [e(0, (-18, sen(f))), 0, 0], "position": [0, e(0, (0.5, je)), 0]},
        "coxa_d": {"rotation": [e(0, (18, sen(f))), 0, 0], "position": [0, e(0, (0.5, jd)), 0]},
        "canela_e": {"rotation": [e(0, (20, je)), 0, 0]},
        "canela_d": {"rotation": [e(0, (20, jd)), 0, 0]},
        "pe_e": {"rotation": [e(0, (18, sen(f)), (-20, je)), 0, 0]},
        "pe_d": {"rotation": [e(0, (-18, sen(f)), (-20, jd)), 0, 0]},
        "peito": {"rotation": [e(0, (1.5, sen(2 * f))), e(0, (5, sen(f))), e(0, (-3, sen(f)))]},
        "cabeca": {"rotation": [e(0, (3, sen(2 * f))), e(0, (-4, sen(f))), 0]},
        "antena_e": {"rotation": [e(0, (5, sen(2 * f, -60))), 0, e(0, (3, sen(f, -30)))]},
        "antena_d": {"rotation": [e(0, (5, sen(2 * f, -60))), 0, e(0, (-3, sen(f, -30)))]},
        "asa_fechada_e": {"rotation": [0, 0, e(0, (-1.5, sen(2 * f, -40)))]},
        "asa_fechada_d": {"rotation": [0, 0, e(0, (1.5, sen(2 * f, -40)))]},
        "cauda": {"rotation": [e(0, (-3, sen(2 * f, -60))), e(0, (-4, sen(f, -30))), 0]},
    })}


def briga():
    """a pose aprovada na e13, igual"""
    return {"loop": True, "animation_length": 2.0, "bones": {
        "asa_fechada_e": {"scale": ZERO}, "asa_fechada_d": {"scale": ZERO},
        "asa_aberta_e": {"scale": UM, "rotation": [0, e(-10, (6, sen(360))), e(0, (4, sen(360)))]},
        "asa_aberta_d": {"scale": UM, "rotation": [0, e(10, (-6, sen(360))), e(0, (-4, sen(360)))]},
        "corpo": {"rotation": [-6, 0, 0]},
        "cabeca": {"rotation": [6, 0, 0]},
    }}


def dor():
    """Por cima da briga (controlador de ação): os valores incluem a pose da briga."""
    def k(*pares):
        return {str(t): v for t, v in pares}
    return {"animation_length": 1.25, "bones": {
        "peito": {"rotation": k((0, ZERO), (0.1, [-8, 0, 0]), (0.45, ZERO), (1.25, ZERO))},
        "cabeca": {"rotation": k((0, [6, 0, 0]), (0.12, [-5, 0, 0]), (0.55, [6, 0, 0]), (1.25, [6, 0, 0]))},
        "antena_e": {"rotation": k((0, ZERO), (0.15, [-15, 0, 0]), (0.5, [6, 0, 0]), (0.8, ZERO), (1.25, ZERO))},
        "antena_d": {"rotation": k((0, ZERO), (0.15, [-15, 0, 0]), (0.5, [6, 0, 0]), (0.8, ZERO), (1.25, ZERO))},
    }}


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        f"animation.{ID}.idle": idle(), f"animation.{ID}.walk": walk(),
        f"animation.{ID}.briga": briga(), f"animation.{ID}.dor": dor(),
    }}
    SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding="utf-8")
    print(SAIDA)
