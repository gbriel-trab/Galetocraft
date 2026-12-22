"""Morcegalo #010 v20 — ANIMAÇÕES do jogo (gerador do molde Cocórvolt, adaptado: sem golpe próprio, é Comum).

Gera ../saida/carangoco.animation.json com os 4 nomes que o mod toca (GaloEntity):
  animation.carangoco.idle  (4 s, laço)   de capa: respira, olha em volta, as ORELHAS MÓVEIS tremem (uma de cada vez),
                                          pisca 2×, a capa abre um pouco e volta
  animation.carangoco.walk  (1 s, laço)   passo de ave com gingado, a capa balança, as orelhas sacodem
  animation.carangoco.briga (2 s, laço)   EM RINHA: pairando 3 u acima do chão, asas de morcego abertas batendo em
                                          corrente, orelhas para trás, o grito do sonar (bico abre) 1× por laço
  animation.carangoco.dor   (1,25 s)      por cima da briga: tranco, olhos fechados, orelhas murcham

As POSES são as do esboço (anim_esboco.py); aqui entram o tempo e as ondas. Giros no sistema do modelo, convertidos
com os sinais medidos (SG): tronco/cabeça a − inclina para a frente; maxila a − abre; orelha a + deita para trás;
asa aberta c + ergue a esquerda; capa c + abre a esquerda.

Uso: python -I -X utf8 animacoes.py
"""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))   # com -I a pasta do script não entra no caminho
from anim_esboco import ASA_D, ASA_E, CAPA, INCLINA, PAIRA, SG

SAIDA = Path(__file__).resolve().parent.parent / "saida" / "carangoco.animation.json"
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
# a asa aberta escondida fica JÁ na pose da briga (na troca de animação só a escala muda; lição do Cocórvolt)
FECHADA = {"asa_aberta_e": {"scale": ZERO, "rotation": R(*ASA_E[0])}, "asa_aberta_e_meio": {"rotation": R(*ASA_E[1])},
           "asa_aberta_e_ponta": {"rotation": R(*ASA_E[2])},
           "asa_aberta_d": {"scale": ZERO, "rotation": R(*ASA_D[0])}, "asa_aberta_d_meio": {"rotation": R(*ASA_D[1])},
           "asa_aberta_d_ponta": {"rotation": R(*ASA_D[2])},
           "asa_fechada_e": {"scale": UM}, "asa_fechada_d": {"scale": UM}}
ABERTA = {"asa_fechada_e": {"scale": UM}, "asa_fechada_d": {"scale": UM},   # Carangocó: a carapaça fica
         "pinca_e_dedo": {"rotation": [-25, 0, 0]}, "pinca_d_dedo": {"rotation": [-25, 0, 0]},   # as pinças abrem na briga

          "asa_aberta_e": {"scale": ZERO}, "asa_aberta_d": {"scale": ZERO}}


def palpebras(janelas):
    """piscada: a caixa sai de dentro da quina do olho (parte_cabeca.js) e o cobre"""
    soma = " + ".join(janelas)
    return {"palpebra_e": {"position": [f"0.15 * ({soma})", 0, f"-0.2 * ({soma})"]},
            "palpebra_d": {"position": [f"-0.15 * ({soma})", 0, f"-0.2 * ({soma})"]}}


def orelhas(f, amp, base=0.0, tremor=()):
    """balanço das orelhas (a + deita para trás) e o tremor rápido de cada uma, em instantes diferentes"""
    te, td = (tremor + (None, None))[:2] if tremor else (None, None)
    oe = [(amp, sen(f))] + ([(9, f"{janela(te, 0.12)} * {sen(2400)}")] if te else [])
    od = [(amp, sen(f, -40))] + ([(9, f"{janela(td, 0.12)} * {sen(2400)}")] if td else [])
    return {"orelha_e": {"rotation": R(base, oa=oe)}, "orelha_d": {"rotation": R(base, oa=od)}}


def idle():
    b = dict(FECHADA)
    b.update({
        "corpo": {"rotation": R(-3)},
        # respira 2× por laço; a cabeça olha ±6° uma vez por laço
        "peito": {"rotation": R(INCLINA, oa=[(1.0, sen(180))]), "position": P(oy=[(0.2, sen(180))])},
        "cabeca": {"rotation": R(3 - INCLINA, oa=[(-0.6, sen(180))], ob=[(6, sen(90))])},
        # a capa abre um pouco embaixo (o forro aparece) e volta, com a respiração
        "asa_fechada_e": {"rotation": R(0, 0, CAPA, oc=[(1.5, sen(180))])},
        "asa_fechada_d": {"rotation": R(0, 0, -CAPA, oc=[(-1.5, sen(180))])},
        "cauda": {"rotation": R(-4, oa=[(3, sen(90))], ob=[(3, sen(90, -40))])},
        "maxila": {"rotation": R(oa=[(-8, janela(3.0, 0.1))])},
        "coxa_e": {"rotation": R(3, 0, 3)}, "coxa_d": {"rotation": R(3, 0, -3)},
        "pe_e": {"rotation": R(0, 0, -3)}, "pe_d": {"rotation": R(0, 0, 3)},
    })
    b.update(orelhas(90, 2.5, tremor=(1.7, 2.9)))
    b.update(palpebras([janela(1.2, 0.085), janela(3.45, 0.085)]))
    return {"loop": True, "animation_length": 4.0, "bones": b}


def walk():
    f = 360
    joelho_e, joelho_d = f"math.max(0, {cos(f)})", f"math.max(0, -{cos(f)})"
    b = dict(FECHADA)
    b.update({
        # o pé de apoio fica no chão: o corpo todo desce o que a perna girada subiria
        "carangoco": {"position": P(oy=[(-PERNA, "1"), (PERNA, f"math.cos(18 * {sen(f)})")])},
        "corpo": {"rotation": R(-4)},
        "coxa_e": {"rotation": R(3, 0, 3, oa=[(18, sen(f))]), "position": P(oy=[(0.5, joelho_e)])},
        "coxa_d": {"rotation": R(3, 0, -3, oa=[(-18, sen(f))]), "position": P(oy=[(0.5, joelho_d)])},
        "canela_e": {"rotation": R(oa=[(-20, joelho_e)])},
        "canela_d": {"rotation": R(oa=[(-20, joelho_d)])},
        "pe_e": {"rotation": R(0, 0, -3, oa=[(-18, sen(f)), (20, joelho_e)])},
        "pe_d": {"rotation": R(0, 0, 3, oa=[(18, sen(f)), (20, joelho_d)])},
        # gingado: o peito gira ±5° e tomba ±3° para a perna de apoio
        "peito": {"rotation": R(INCLINA, oa=[(-1.5, sen(2 * f))], ob=[(5, sen(f))], oc=[(3, sen(f))])},
        "cabeca": {"rotation": R(4 - INCLINA, oa=[(-3, sen(2 * f))], ob=[(-4, sen(f))])},
        "asa_fechada_e": {"rotation": R(0, 0, CAPA * 0.5, oc=[(1.5, sen(f, -60))])},
        "asa_fechada_d": {"rotation": R(0, 0, -CAPA * 0.5, oc=[(1.5, sen(f, -60))])},
        "cauda": {"rotation": R(-4, oa=[(4, sen(2 * f, -60))], ob=[(-5, sen(f, -30))])},
    })
    b.update(orelhas(2 * f, 4, base=4))
    return {"loop": True, "animation_length": 1.0, "bones": b}


def briga():
    f = 360   # 2 batidas por laço de 2 s; a altura sobe e desce junto
    b = dict(ABERTA)
    b.update({
        "carangoco": {"position": P(0, PAIRA, oy=[(0.8, sen(f, 60))])},
        "corpo": {"rotation": R(-15, oa=[(3, sen(f, 60))])},
        "peito": {"rotation": R(oa=[(1.5, sen(f))])},
        "cabeca": {"rotation": R(10, oa=[(-2, sen(f, 60))], ob=[(5, sen(180))])},
        # o grito do sonar: o bico abre de 25° para 40° 1× por laço
        "maxila": {"rotation": R(-25, oa=[(-15, janela(1.0, 0.25))])},
        # asas de morcego: batem em corrente (cada elo 30° atrás do anterior)
        "asa_aberta_e": {"rotation": R(*ASA_E[0], oc=[(22, sen(f))])},
        "asa_aberta_e_meio": {"rotation": R(*ASA_E[1], oc=[(14, sen(f, -30))])},
        "asa_aberta_e_ponta": {"rotation": R(*ASA_E[2], oc=[(12, sen(f, -60))])},
        "asa_aberta_d": {"rotation": R(*ASA_D[0], oc=[(-22, sen(f))])},
        "asa_aberta_d_meio": {"rotation": R(*ASA_D[1], oc=[(-14, sen(f, -30))])},
        "asa_aberta_d_ponta": {"rotation": R(*ASA_D[2], oc=[(-12, sen(f, -60))])},
        # pernas penduradas, as garras para a frente
        "coxa_e": {"rotation": R(25, 0, 4, oa=[(4, sen(f, 120))])}, "coxa_d": {"rotation": R(25, 0, -4, oa=[(4, sen(f, 120))])},
        "canela_e": {"rotation": R(-20)}, "canela_d": {"rotation": R(-20)},
        "pe_e": {"rotation": R(20)}, "pe_d": {"rotation": R(20)},
        "cauda": {"rotation": R(20, oa=[(5, sen(f, 90))])},
    })
    b.update(orelhas(f, 3, base=15))
    return {"loop": True, "animation_length": 2.0, "bones": b}


def dor():
    """Por cima da briga (controlador de ação): só os ossos daqui mudam, e os valores incluem a pose da briga."""
    def k(*pares):
        return {str(t): v for t, v in pares}
    pe, pd = [0.15, 0, -0.2], [-0.15, 0, -0.2]
    return {"animation_length": 1.25, "bones": {
        "peito": {"rotation": k((0, R()), (0.1, R(8)), (0.45, R()), (1.25, R()))},
        "cabeca": {"rotation": k((0, R(10)), (0.12, R(22)), (0.55, R(10)), (1.25, R(10)))},
        "maxila": {"rotation": k((0, R(-25)), (0.08, R(-35)), (0.4, R(-25)), (1.25, R(-25)))},
        "orelha_e": {"rotation": k((0, R(15)), (0.12, R(40)), (0.7, R(15)), (1.25, R(15)))},
        "orelha_d": {"rotation": k((0, R(15)), (0.12, R(40)), (0.7, R(15)), (1.25, R(15)))},
        "palpebra_e": {"position": k((0, ZERO), (0.05, pe), (0.45, pe), (0.5, ZERO), (1.25, ZERO))},
        "palpebra_d": {"position": k((0, ZERO), (0.05, pd), (0.45, pd), (0.5, ZERO), (1.25, ZERO))},
    }}


def completa(anim, base):
    """põe na animação os canais da base que ela não tem (o b.update troca o osso inteiro)"""
    for osso, canais in base.items():
        destino = anim["bones"].setdefault(osso, {})
        for canal, valor in canais.items():
            destino.setdefault(canal, valor)
    return anim


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        "animation.carangoco.idle": completa(idle(), FECHADA),
        "animation.carangoco.walk": completa(walk(), FECHADA),
        "animation.carangoco.briga": briga(),
        "animation.carangoco.dor": dor(),
    }}
    SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding="utf-8")
    print(SAIDA)
