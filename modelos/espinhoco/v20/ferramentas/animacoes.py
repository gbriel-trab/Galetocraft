"""Espinhocó #011 v20 — ANIMAÇÕES do jogo (gerador do molde, adaptado: sem golpe próprio, é Comum).

Gera ../saida/espinhoco.animation.json com os 4 nomes que o mod toca (GaloEntity):
  animation.espinhoco.idle  (4 s, laço)   respira, olha em volta, pisca 2×, o leque de espinhos ondula e se arrepia 1×,
                                          as folhas da crista e o broto balançam, a barbela balança
  animation.espinhoco.walk  (1 s, laço)   passo de ave pesado (a bola gingando), as folhas das asas balançam
  animation.espinhoco.briga (2 s, laço)   EM RINHA: agachado, o leque erguido para a frente e tremendo, a cabeça baixa,
                                          as folhas abertas; uma investida curta por laço
  animation.espinhoco.dor   (1,25 s)      por cima da briga: tranco, olhos fechados, espinhos arrepiam

As POSES são as do esboço (anim_esboco.py). Giros no sistema do modelo com os sinais medidos (SG).

Uso: python -I -X utf8 animacoes.py
"""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from anim_esboco import AGACHA, ASA, SG

SAIDA = Path(__file__).resolve().parent.parent / "saida" / "espinhoco.animation.json"
T = "q.anim_time"
PERNA = 6.0          # do pivô da coxa (y 6) ao chão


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


ZERO = [0, 0, 0]


def palpebras(janelas):
    soma = " + ".join(janelas)
    return {"palpebra_e": {"position": [f"0.15 * ({soma})", 0, f"-0.2 * ({soma})"]},
            "palpebra_d": {"position": [f"-0.15 * ({soma})", 0, f"-0.2 * ({soma})"]}}


def idle():
    b = {
        "corpo": {"rotation": R(-2)},
        "peito": {"rotation": R(oa=[(1.0, sen(180))]), "position": P(oy=[(0.2, sen(180))])},
        "cabeca": {"rotation": R(2, oa=[(-0.6, sen(180))], ob=[(7, sen(90))])},
        # o leque respira junto e se ARREPIA 1× por laço (abre 6° e treme)
        "espinhos": {"rotation": R(3, oa=[(1.5, sen(180, -40)), (-6, janela(2.4, 0.3)), (2, f"{janela(2.4, 0.3)} * {sen(2000)}")])},
        "crista": {"rotation": R(oa=[(3, sen(180, -70))], oc=[(2, sen(90))])},
        "broto": {"rotation": R(oc=[(6, sen(180, -30))], oa=[(3, sen(90))])},
        "barbela": {"rotation": R(oa=[(4, sen(180, -90))], oc=[(3, sen(90, -40))])},
        "asa_e": {"rotation": R(0, 0, oc=[(1.5, sen(180))])}, "asa_d": {"rotation": R(0, 0, oc=[(-1.5, sen(180))])},
        "maxila": {"rotation": R(oa=[(-8, janela(3.2, 0.1))])},
        "coxa_e": {"rotation": R(2, 0, 2)}, "coxa_d": {"rotation": R(2, 0, -2)},
        "pe_e": {"rotation": R(-2, 0, -2)}, "pe_d": {"rotation": R(-2, 0, 2)},
    }
    b.update(palpebras([janela(1.1, 0.085), janela(3.6, 0.085)]))
    return {"loop": True, "animation_length": 4.0, "bones": b}


def walk():
    f = 360
    joelho_e, joelho_d = f"math.max(0, {cos(f)})", f"math.max(0, -{cos(f)})"
    return {"loop": True, "animation_length": 1.0, "bones": {
        "espinhoco": {"position": P(oy=[(-PERNA, "1"), (PERNA, f"math.cos(16 * {sen(f)})")])},
        "corpo": {"rotation": R(-4, oc=[(4, sen(f))])},
        "coxa_e": {"rotation": R(2, 0, 2, oa=[(16, sen(f))], oc=[(-4, sen(f))]), "position": P(oy=[(0.5, joelho_e)])},
        "coxa_d": {"rotation": R(2, 0, -2, oa=[(-16, sen(f))], oc=[(-4, sen(f))]), "position": P(oy=[(0.5, joelho_d)])},
        "canela_e": {"rotation": R(oa=[(-20, joelho_e)])},
        "canela_d": {"rotation": R(oa=[(-20, joelho_d)])},
        "pe_e": {"rotation": R(-2, 0, -2, oa=[(-16, sen(f)), (20, joelho_e)])},
        "pe_d": {"rotation": R(-2, 0, 2, oa=[(16, sen(f)), (20, joelho_d)])},
        "peito": {"rotation": R(oa=[(-1.5, sen(2 * f))], ob=[(4, sen(f))])},
        "cabeca": {"rotation": R(3, oa=[(-4, sen(2 * f))], ob=[(-3, sen(f))])},
        "espinhos": {"rotation": R(3, oa=[(3, sen(2 * f, -60))], oc=[(-3, sen(f, -40))])},
        "crista": {"rotation": R(oa=[(4, sen(2 * f, -90))])},
        "barbela": {"rotation": R(oa=[(6, sen(2 * f, -90))], oc=[(4, sen(f, -60))])},
        "asa_e": {"rotation": R(0, 0, 2, oc=[(2, sen(2 * f, -60))])},
        "asa_d": {"rotation": R(0, 0, -2, oc=[(-2, sen(2 * f, -60))])},
    }}


def briga():
    f = 360
    inv = janela(1.0, 0.18)          # a investida: o corpo vai 2 u para a frente e volta
    b = {
        "espinhoco": {"position": P(0, AGACHA, oz=[(-2, inv)], oy=[(0.3, sen(2 * f))])},
        "corpo": {"rotation": R(-18, oa=[(-4, inv), (1, sen(2 * f))])},
        "peito": {"rotation": R(oa=[(1.2, sen(2 * f))])},
        "cabeca": {"rotation": R(8, oa=[(2, sen(f, 60))], ob=[(4, sen(180))])},
        "maxila": {"rotation": R(-10, oa=[(-15, inv)])},
        # o leque erguido para a frente treme o tempo todo (o "arrepio" da ficha EM RINHA)
        "espinhos": {"rotation": R(-22, oa=[(2, sen(1440))], oc=[(1.5, sen(1440, 90))])},
        "crista": {"rotation": R(oa=[(5, sen(2 * f, -60))])},
        "barbela": {"rotation": R(oa=[(8, sen(2 * f, -90))])},
        "asa_e": {"rotation": R(0, 0, ASA, oc=[(6, sen(2 * f))])},
        "asa_d": {"rotation": R(0, 0, -ASA, oc=[(-6, sen(2 * f))])},
        "coxa_e": {"rotation": R(40, 0, 3)}, "coxa_d": {"rotation": R(40, 0, -3)},
        "canela_e": {"rotation": R(-40)}, "canela_d": {"rotation": R(-40)},
        "pe_e": {"rotation": R(18)}, "pe_d": {"rotation": R(18)},
    }
    return {"loop": True, "animation_length": 2.0, "bones": b}


def dor():
    def k(*pares):
        return {str(t): v for t, v in pares}
    pe, pd = [0.15, 0, -0.2], [-0.15, 0, -0.2]
    return {"animation_length": 1.25, "bones": {
        "peito": {"rotation": k((0, R()), (0.1, R(8)), (0.45, R()), (1.25, R()))},
        "cabeca": {"rotation": k((0, R(8)), (0.12, R(20)), (0.55, R(8)), (1.25, R(8)))},
        "espinhos": {"rotation": k((0, R(-22)), (0.1, R(-34)), (0.6, R(-22)), (1.25, R(-22)))},
        "palpebra_e": {"position": k((0, ZERO), (0.05, pe), (0.45, pe), (0.5, ZERO), (1.25, ZERO))},
        "palpebra_d": {"position": k((0, ZERO), (0.05, pd), (0.45, pd), (0.5, ZERO), (1.25, ZERO))},
    }}


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        "animation.espinhoco.idle": idle(),
        "animation.espinhoco.walk": walk(),
        "animation.espinhoco.briga": briga(),
        "animation.espinhoco.dor": dor(),
    }}
    SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding="utf-8")
    print(SAIDA)
