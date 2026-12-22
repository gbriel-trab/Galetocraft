"""Axococó #008 v20 — animações (05/12/2026, linha de produção; helpers do gerador do Taturico).

Gera ../saida/axococo.animation.json com os 4 nomes que o mod toca (GaloEntity):
  animation.axococo.idle  (4 s, laço)   parado da ficha: respira, olha em volta sorrindo, pisca 2×, as brânquias
                                         tremulam (cada ramo na sua fase), o penacho balança atrasado, a cauda ondula
  animation.axococo.walk  (1 s, laço)   passo curto de pato-axolote: pernas ±18°, o corpo gingando, a cauda atrasada
  animation.axococo.briga (2 s, laço)   EM RINHA (ficha): deitado de costas na água, patas pedalando, asas abertas
                                         batendo (espirrando), cauda erguida ondulando, bico aberto
  animation.axococo.dor   (1,25 s)      só a Rinha dispara, por cima da briga: tranco, olhos fechados

Giros no sistema do modelo (x + = lado esquerdo do bicho, y para cima, z + = para trás) com os sinais medidos (SG).
Posições cruas (x do modelo, y + sobe, z + para trás).
"""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from anim_esboco import SG

SAIDA = Path(__file__).resolve().parent.parent / "saida" / "axococo.animation.json"
T = "q.anim_time"
PERNA = 5.0          # do pivô da coxa (y 5) ao chão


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
ASA_E, ASA_D = (-90, -85, 90), (-90, 85, -90)    # asa fechada rente ao flanco (anim_esboco.py, conferida no Blockbench)
SORRISO = -15                                    # a maxila aberta do parado


def palpebras(janelas):
    """a pálpebra (caixa 2 × 3 × 3 escondida na quina) sai 0,15 para fora e 0,2 para a frente e cobre o olho"""
    soma = " + ".join(janelas)
    return {"palpebra_e": {"position": [f"0.15 * ({soma})", 0, f"-0.2 * ({soma})"]},
            "palpebra_d": {"position": [f"-0.15 * ({soma})", 0, f"-0.2 * ({soma})"]}}


def branquias(f, amp):
    b = {}
    for s, l in ((1, "e"), (-1, "d")):
        for k, (nm, ang) in enumerate((("cima", 30), ("meio", 0), ("baixo", -30))):
            b[f"branquia_{l}_{nm}"] = {"rotation": R(0, 0, 0, ob=[(-s * amp * 0.6, sen(f, -50 * k))], oc=[(s * amp, sen(f, -70 * k))])}
    return b


def idle():
    b = {
        "corpo": {"rotation": R(oa=[(0.8, sen(180))]), "position": P(oy=[(0.25, sen(180))])},
        "cabeca": {"rotation": R(-2.5, oa=[(-1, sen(180))], ob=[(6, sen(90))], oc=[(2.5, sen(90, -40))])},
        "maxila": {"rotation": R(SORRISO, oa=[(-4, janela(2.2, 0.15))])},
        "crista": {"rotation": R(oa=[(2.5, sen(180, -60))], ob=[(-3, sen(90, -50))])},
        "asa_e": {"rotation": R(*ASA_E)}, "asa_d": {"rotation": R(*ASA_D)},
        "cauda": {"rotation": R(ob=[(4, sen(90))])},
        "cauda_ponta": {"rotation": R(-5, oa=[(3, sen(180, -60))], ob=[(6, sen(90, -60))])},
    }
    b.update(branquias(240, 5))
    b.update(palpebras([janela(1.0, 0.085), janela(3.3, 0.085)]))
    return {"loop": True, "animation_length": 4.0, "bones": b}


def walk():
    f, a = 360, 18
    joelho_e, joelho_d = f"math.max(0, {cos(f)})", f"math.max(0, -{cos(f)})"
    b = {
        "axococo": {"position": P(oy=[(-PERNA, "1"), (PERNA, f"math.cos({a} * {sen(f)})")])},
        "coxa_e": {"rotation": R(oa=[(a, sen(f))]), "position": P(oy=[(0.5, joelho_e)])},
        "coxa_d": {"rotation": R(oa=[(-a, sen(f))]), "position": P(oy=[(0.5, joelho_d)])},
        "canela_e": {"rotation": R(oa=[(-15, joelho_e)])},
        "canela_d": {"rotation": R(oa=[(-15, joelho_d)])},
        "pe_e": {"rotation": R(oa=[(-a, sen(f)), (15, joelho_e)])},
        "pe_d": {"rotation": R(oa=[(a, sen(f)), (15, joelho_d)])},
        # ginga de pato: tomba ±5° para a perna de apoio e torce ±4°
        "corpo": {"rotation": R(oa=[(-1.5, sen(2 * f))], ob=[(4, sen(f))], oc=[(5, sen(f))])},
        "cabeca": {"rotation": R(-2.5, oa=[(-3, sen(2 * f))], ob=[(-4, sen(f))], oc=[(-4, sen(f))])},
        "maxila": {"rotation": R(SORRISO)},
        "crista": {"rotation": R(oa=[(4, sen(2 * f, -80))], oc=[(-5, sen(f, -60))])},
        "asa_e": {"rotation": R(*ASA_E)}, "asa_d": {"rotation": R(*ASA_D)},
        "cauda": {"rotation": R(ob=[(-6, sen(f, -40))])},
        "cauda_ponta": {"rotation": R(-5, oa=[(3, sen(2 * f, -60))], ob=[(-8, sen(f, -90))])},
    }
    b.update(branquias(2 * f, 6))
    return {"loop": True, "animation_length": 1.0, "bones": b}


# briga: deitado de costas (o corpo todo 70° para trás, apoiado na água)
COSTAS_RX, COSTAS_POS = 70, [0, 4, 6]


def briga():
    f = 360
    b = {
        "axococo": {"rotation": R(COSTAS_RX, oc=[(3, sen(f / 2))]), "position": P(0, 4, 6, oy=[(0.4, sen(2 * f))])},
        "cabeca": {"rotation": R(-40, oa=[(-3, sen(f / 2))], ob=[(6, sen(f / 2, -30))])},
        "maxila": {"rotation": R(-20, oa=[(-8, sen(2 * f))])},
        "crista": {"rotation": R(oa=[(5, sen(f, -60))])},
        # asas abertas batendo na água (espirrando)
        "asa_e": {"rotation": R(0, 0, -20, oc=[(25, sen(f))])},
        "asa_d": {"rotation": R(0, 0, 20, oc=[(-25, sen(f))])},
        # patas pedalando para cima
        "coxa_e": {"rotation": R(40, oa=[(20, sen(f))])},
        "coxa_d": {"rotation": R(55, oa=[(-20, sen(f))])},
        "canela_e": {"rotation": R(oa=[(-15, f"math.max(0, {sen(f)})")])},
        "canela_d": {"rotation": R(oa=[(-15, f"math.max(0, -{sen(f)})")])},
        "cauda": {"rotation": R(-30, oa=[(-6, sen(f, -40))])},
        "cauda_ponta": {"rotation": R(-20, oa=[(-8, sen(f, -90))], ob=[(6, sen(f / 2))])},
    }
    b.update(branquias(2 * f, 8))
    b.update(palpebras(["0"]))
    return {"loop": True, "animation_length": 2.0, "bones": b}


def dor():
    """Por cima da briga (controlador de ação): só os ossos daqui mudam, e os valores incluem a pose da briga."""
    def k(*pares):
        return {str(t): v for t, v in pares}
    abre = [0.15, 0, -0.2]
    b = {
        "axococo": {"rotation": k((0, R(COSTAS_RX)), (0.1, R(COSTAS_RX - 15)), (0.5, R(COSTAS_RX + 5)), (0.85, R(COSTAS_RX)),
                                  (1.25, R(COSTAS_RX)))},
        "cabeca": {"rotation": k((0, R(-40)), (0.12, R(-20)), (0.55, R(-40)), (1.25, R(-40)))},
        "maxila": {"rotation": k((0, R(-20)), (0.08, R(-30)), (0.4, R(-20)), (1.25, R(-20)))},
        "palpebra_e": {"position": k((0, ZERO), (0.05, abre), (0.45, abre), (0.5, ZERO), (1.25, ZERO))},
        "palpebra_d": {"position": k((0, ZERO), (0.05, [-0.15, 0, -0.2]), (0.45, [-0.15, 0, -0.2]), (0.5, ZERO), (1.25, ZERO))},
        "cauda_ponta": {"rotation": k((0, R(-20)), (0.15, R(5)), (0.5, R(-30)), (0.85, R(-20)), (1.25, R(-20)))},
    }
    return {"animation_length": 1.25, "bones": b}


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        "animation.axococo.idle": idle(),
        "animation.axococo.walk": walk(),
        "animation.axococo.briga": briga(),
        "animation.axococo.dor": dor(),
    }}
    SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding="utf-8")
    print(SAIDA)
