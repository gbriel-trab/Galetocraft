"""Taturico #007 v20 — animações (05/12/2026, linha de produção; helpers do gerador do molde Cocórvolt).

Gera ../saida/carangoco.animation.json com os 4 nomes que o mod toca (GaloEntity):
  animation.carangoco.idle  (4 s, laço)   parado da ficha: o casco respira, a cabeça olha em volta debaixo do capuz,
                                          pisca 2×, um estalo do bico, a cauda balança devagar
  animation.carangoco.walk  (1 s, laço)   passo curto e pesado de tatu: pernas ±16°, o casco gingando e tombando para a
                                          perna de apoio, a cabeça bicando, a cauda atrasada
  animation.carangoco.briga (2 s, laço)   EM RINHA (ficha): enrolado em bola — cabeça para dentro do capuz, pernas
                                          recolhidas, cauda deitada sobre o casco — balançando para a frente e para trás
                                          como uma bola pronta para rolar
  animation.carangoco.dor   (1,25 s)      só a Rinha dispara, por cima da briga: tranco para trás, olhos fechados

Giros no sistema do modelo (x + = lado esquerdo do bicho, y para cima, z + = para trás), com os sinais medidos no
Blockbench (SG de anim_esboco.py). A pose aprovada (onde a pintura é projetada) fica em
saida/carangoco_pose_aprovada.animation.json (anim_esboco.py).
"""
import json
from pathlib import Path

from anim_esboco import SG

SAIDA = Path(__file__).resolve().parent.parent / "saida" / "carangoco.animation.json"
T = "q.anim_time"
PERNA = 7.0          # do pivô da coxa (y 7) ao chão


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
PALP_Z = -1.2        # a pálpebra sai de trás da face e cobre o olho (parte_cabeca.js)


def palpebras(janelas):
    soma = " + ".join(janelas)
    return {"palpebra_e": {"position": [0, 0, f"{PALP_Z} * ({soma})"]},
            "palpebra_d": {"position": [0, 0, f"{PALP_Z} * ({soma})"]}}


PERNAS_PARADO = {"coxa_e": {"rotation": R(0, 0, -7.5)}, "coxa_d": {"rotation": R(0, 0, 7.5)},
                 "pe_e": {"rotation": R(0, 0, 7.5)}, "pe_d": {"rotation": R(0, 0, -7.5)}}


def idle():
    b = dict(PERNAS_PARADO)
    b.update({
        "corpo": {"rotation": R(oa=[(0.8, sen(180))]), "position": P(oy=[(0.3, sen(180))])},
        "cabeca": {"rotation": R(2.5, oa=[(-0.8, sen(180))], ob=[(7.5, sen(90))])},
        "maxila": {"rotation": R(oa=[(-12, janela(2.6, 0.12))])},
        "cauda": {"rotation": R(ob=[(4, sen(90))], oa=[(2, sen(180))])},
        "cauda_2": {"rotation": R(ob=[(5, sen(90, -40))])},
        "cauda_3": {"rotation": R(ob=[(6, sen(90, -80))], oa=[(3, sen(180, -60))])},
    })
    b.update(palpebras([janela(1.0, 0.085), janela(3.3, 0.085)]))
    return {"loop": True, "animation_length": 4.0, "bones": b}


def walk():
    f = 360
    a = 16
    joelho_e, joelho_d = f"math.max(0, {cos(f)})", f"math.max(0, -{cos(f)})"
    b = {
        # o pé de apoio fica no chão: o corpo desce o que a perna girada subiria (2× por passo)
        "carangoco": {"position": P(oy=[(-PERNA, "1"), (PERNA, f"math.cos({a} * {sen(f)})")])},
        "coxa_e": {"rotation": R(0, 0, -5, oa=[(a, sen(f))]), "position": P(oy=[(0.5, joelho_e)])},
        "coxa_d": {"rotation": R(0, 0, 5, oa=[(-a, sen(f))]), "position": P(oy=[(0.5, joelho_d)])},
        "canela_e": {"rotation": R(oa=[(-18, joelho_e)])},
        "canela_d": {"rotation": R(oa=[(-18, joelho_d)])},
        "pe_e": {"rotation": R(0, 0, 5, oa=[(-a, sen(f)), (18, joelho_e)])},
        "pe_d": {"rotation": R(0, 0, -5, oa=[(a, sen(f)), (18, joelho_d)])},
        # o casco pesado ginga ±4° e tomba ±3,5° para a perna de apoio
        "corpo": {"rotation": R(oa=[(-1.5, sen(2 * f))], ob=[(4, sen(f))], oc=[(3.5, sen(f))])},
        "cabeca": {"rotation": R(2.5, oa=[(-3, sen(2 * f))], ob=[(-3, sen(f))])},
        "cauda": {"rotation": R(oa=[(3, sen(2 * f, -60))], ob=[(-5, sen(f, -40))])},
        "cauda_2": {"rotation": R(ob=[(-5, sen(f, -80))])},
        "cauda_3": {"rotation": R(ob=[(-6, sen(f, -120))])},
    }
    return {"loop": True, "animation_length": 1.0, "bones": b}


# briga: a bola. O corpo desce BOLA_Y e inclina BOLA_RX para a frente; balança ±BALANCO (1 vez a cada 2 s)
BOLA_Y, BOLA_RX, BALANCO = -2.5, 15, 9


def briga():
    f = 180
    b = {
        "carangoco": {"position": [0, BOLA_Y, 0]},
        "corpo": {"rotation": R(BOLA_RX, oa=[(BALANCO, sen(f))]), "position": P(oy=[(0.4, cos(2 * f))])},
        # a cabeça entra no capuz (chega para trás e abaixa)
        "cabeca": {"rotation": R(22.5, oa=[(-2, sen(f))]), "position": [0, -1.5, 4]},  # m3: a cabeça saiu 2 u
        "maxila": {"rotation": R(oa=[(-12, janela(1.0, 0.15))])},
        # a cauda deita sobre o casco, curvada
        "cauda": {"rotation": R(-5, oa=[(-3, sen(f, -40))])},   # m5: a cauda sai de baixo e abraça as costas
        "cauda_2": {"rotation": R(-10, oa=[(-3, sen(f, -80))])},
        "cauda_3": {"rotation": R(-15, oa=[(-4, sen(f, -120))])},
        # pernas recolhidas debaixo do casco, os pés firmes acompanhando o balanço
        "coxa_e": {"rotation": R(-35, 0, -10, oa=[(-BALANCO, sen(f))])},
        "coxa_d": {"rotation": R(-35, 0, 10, oa=[(-BALANCO, sen(f))])},
        "canela_e": {"rotation": R(55)}, "canela_d": {"rotation": R(55)},
        "pe_e": {"rotation": R(-35, 0, 10)}, "pe_d": {"rotation": R(-35, 0, -10)},
    }
    b.update(palpebras(["0"]))
    return {"loop": True, "animation_length": 2.0, "bones": b}


def dor():
    """Por cima da briga (controlador de ação): só os ossos daqui mudam, e os valores incluem a pose da briga."""
    def k(*pares):
        return {str(t): v for t, v in pares}
    fechado = [0, 0, PALP_Z]
    b = {
        "corpo": {"rotation": k((0, R(BOLA_RX)), (0.1, R(BOLA_RX - 14)), (0.5, R(BOLA_RX + 4)), (0.85, R(BOLA_RX)),
                                (1.25, R(BOLA_RX)))},
        "cabeca": {"rotation": k((0, R(22.5)), (0.12, R(10)), (0.55, R(22.5)), (1.25, R(22.5)))},
        "maxila": {"rotation": k((0, R()), (0.08, R(-14)), (0.4, R()), (1.25, R()))},
        "palpebra_e": {"position": k((0, ZERO), (0.05, fechado), (0.45, fechado), (0.5, ZERO), (1.25, ZERO))},
        "palpebra_d": {"position": k((0, ZERO), (0.05, fechado), (0.45, fechado), (0.5, ZERO), (1.25, ZERO))},
        "cauda_3": {"rotation": k((0, R(-15)), (0.15, R(5)), (0.5, R(-25)), (0.85, R(-15)), (1.25, R(-15)))},
    }
    return {"animation_length": 1.25, "bones": b}


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        "animation.carangoco.idle": idle(),
        "animation.carangoco.walk": walk(),
        "animation.carangoco.briga": briga(),
        "animation.carangoco.dor": dor(),
    }}
    SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding="utf-8")
    print(SAIDA)
