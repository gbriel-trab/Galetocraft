"""Faíscocó #015 v1 — animações: idle (4 s), walk (1 s), briga (EM RINHA: corrida de investida, 1 s), dor (1,25 s).
Uso: python -I -X utf8 animacoes.py
"""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))   # com -I a pasta do script não entra no caminho
from anim_esboco import INCLINA, SG

SAIDA = Path(__file__).resolve().parent.parent / "saida" / "faiscoco.animation.json"
T = "q.anim_time"
PERNA = 7.0          # do pivô da coxa (y 7) ao chão: o quanto o corpo desce quando a perna de apoio gira


def sen(f, fase=0):
    return f"math.sin({T} * {f}{fase:+g})" if fase else f"math.sin({T} * {f})"


def cos(f, fase=0):
    return f"math.cos({T} * {f}{fase:+g})" if fase else f"math.cos({T} * {f})"


def janela(meio, meia):
    """1 entre meio − meia e meio + meia, 0 fora (sem ? : nem && — no jogo eles falham sem aviso)"""
    return f"math.clamp(({meia:g} - math.abs({T} - {meio:g})) * 100, 0, 1)"


def eixo(base, ondas, sg=1):
    base = round(sg * base, 3)
    if not ondas:
        return base
    s = f"{base:g}" if base else ""
    for k, fn in ondas:
        k = round(sg * k, 3)
        if not s:
            s = f"{k:g} * {fn}"
        else:
            s += f" + {k:g} * {fn}" if k >= 0 else f" - {-k:g} * {fn}"
    return s


def R(a=0.0, b=0.0, c=0.0, oa=(), ob=(), oc=()):
    return [eixo(a, oa, SG[0]), eixo(b, ob, SG[1]), eixo(c, oc, SG[2])]


def P(x=0.0, y=0.0, z=0.0, ox=(), oy=(), oz=()):
    return [eixo(x, ox), eixo(y, oy), eixo(z, oz)]


UM, ZERO = [1, 1, 1], [0, 0, 0]
PERNA = 7.0


def palpebras(janelas):
    soma = " + ".join(janelas)
    return {"palpebra_e": {"position": [f"0.15 * ({soma})", 0, f"-0.2 * ({soma})"]},
            "palpebra_d": {"position": [f"-0.15 * ({soma})", 0, f"-0.2 * ({soma})"]}}


def idle():
    b = {
        "corpo": {"rotation": R(-2)},
        "peito": {"rotation": R(INCLINA, oa=[(1.0, sen(180))]), "position": P(oy=[(0.2, sen(180))])},
        "cabeca": {"rotation": R(4 - INCLINA, oa=[(-0.6, sen(180))], ob=[(8, sen(90))])},
        "crista": {"rotation": R(oa=[(2, sen(180, -40))])},
        # a capa respira e balança de leve; a lanterna pendula
        "capa_e": {"rotation": R(0, 0, 0, oc=[(1.5, sen(180))])}, "capa_d": {"rotation": R(0, 0, 0, oc=[(-1.5, sen(180))])},
        "lanterna": {"rotation": R(oa=[(4, sen(90, 30))], oc=[(3, sen(90))])},
        "cauda": {"rotation": R(-4, oa=[(3, sen(90))], ob=[(3, sen(90, -40))])},
        "maxila": {"rotation": R(oa=[(-10, janela(3.0, 0.12))])},
        "coxa_e": {"rotation": R(3, 0, 2)}, "coxa_d": {"rotation": R(3, 0, -2)},
        "pe_e": {"rotation": R(0, 0, -2)}, "pe_d": {"rotation": R(0, 0, 2)},
    }
    b.update(palpebras([janela(1.2, 0.085), janela(3.45, 0.085)]))
    return {"loop": True, "animation_length": 4.0, "bones": b}


def passo(f, amp, inclina, joelho=20):
    je, jd = f"math.max(0, {cos(f)})", f"math.max(0, -{cos(f)})"
    return {
        "faiscoco": {"position": P(oy=[(-PERNA * amp / 18, "1"), (PERNA * amp / 18, f"math.cos({amp} * {sen(f)})")])},
        "corpo": {"rotation": R(inclina)},
        "coxa_e": {"rotation": R(3, 0, 2, oa=[(amp, sen(f))]), "position": P(oy=[(0.5, je)])},
        "coxa_d": {"rotation": R(3, 0, -2, oa=[(-amp, sen(f))]), "position": P(oy=[(0.5, jd)])},
        "canela_e": {"rotation": R(oa=[(-joelho, je)])}, "canela_d": {"rotation": R(oa=[(-joelho, jd)])},
        "pe_e": {"rotation": R(0, 0, -2, oa=[(-amp, sen(f)), (joelho, je)])},
        "pe_d": {"rotation": R(0, 0, 2, oa=[(amp, sen(f)), (joelho, jd)])},
    }


def walk():
    f = 360
    b = passo(f, 18, -3)
    b.update({
        "peito": {"rotation": R(INCLINA, oa=[(-1.5, sen(2 * f))], ob=[(5, sen(f))], oc=[(3, sen(f))])},
        "cabeca": {"rotation": R(4 - INCLINA, oa=[(-3, sen(2 * f))], ob=[(-4, sen(f))])},
        "capa_e": {"rotation": R(0, 0, 0, oc=[(3, sen(f, -60))])}, "capa_d": {"rotation": R(0, 0, 0, oc=[(3, sen(f, -60))])},
        "lanterna": {"rotation": R(oa=[(10, sen(2 * f, -90))], oc=[(5, sen(f))])},
        "crista": {"rotation": R(oa=[(4, sen(2 * f, -60))])},
        "cauda": {"rotation": R(-4, oa=[(4, sen(2 * f, -60))], ob=[(-5, sen(f, -30))])},
    })
    return {"loop": True, "animation_length": 1.0, "bones": b}


def briga():
    """EM RINHA (ficha): corrida de investida, corpo deitado para a frente, cabeça esticada gritando, a capa voando
    para trás, a lanterna balançando, asas um pouco abertas por baixo da capa."""
    f = 720
    b = passo(f, 30, -22, joelho=35)
    b.update({
        "peito": {"rotation": R(-8, oa=[(-2, sen(2 * f))])},
        "cabeca": {"rotation": R(18, oa=[(-3, sen(2 * f))])},
        "maxila": {"rotation": R(-25, oa=[(-8, sen(f))])},
        "crista": {"rotation": R(-10, oa=[(5, sen(2 * f, -60))])},
        "capa": {"rotation": R(-15, oa=[(-4, sen(2 * f))])},
        "capa_e": {"rotation": R(0, 0, 10, oc=[(6, sen(2 * f, -60))])}, "capa_d": {"rotation": R(0, 0, -10, oc=[(-6, sen(2 * f, -60))])},
        "asa_e": {"rotation": R(0, 0, 25, oc=[(8, sen(2 * f))])}, "asa_d": {"rotation": R(0, 0, -25, oc=[(-8, sen(2 * f))])},
        "lanterna": {"rotation": R(30, oa=[(15, sen(2 * f, -90))], oc=[(8, sen(f))])},
        "cauda": {"rotation": R(10, oa=[(6, sen(2 * f, -60))])},
    })
    return {"loop": True, "animation_length": 1.0, "bones": b}


def dor():
    def k(*pares):
        return {str(t): v for t, v in pares}
    pe, pd = [0.15, 0, -0.2], [-0.15, 0, -0.2]
    return {"animation_length": 1.25, "bones": {
        "peito": {"rotation": k((0, R(-8)), (0.1, R(4)), (0.45, R(-8)), (1.25, R(-8)))},
        "cabeca": {"rotation": k((0, R(18)), (0.12, R(32)), (0.55, R(18)), (1.25, R(18)))},
        "maxila": {"rotation": k((0, R(-25)), (0.08, R(-35)), (0.4, R(-25)), (1.25, R(-25)))},
        "palpebra_e": {"position": k((0, ZERO), (0.05, pe), (0.45, pe), (0.5, ZERO), (1.25, ZERO))},
        "palpebra_d": {"position": k((0, ZERO), (0.05, pd), (0.45, pd), (0.5, ZERO), (1.25, ZERO))},
    }}


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        "animation.faiscoco.idle": idle(),
        "animation.faiscoco.walk": walk(),
        "animation.faiscoco.briga": briga(),
        "animation.faiscoco.dor": dor(),
    }}
    SAIDA.parent.mkdir(exist_ok=True)
    SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding="utf-8")
    print(SAIDA)
