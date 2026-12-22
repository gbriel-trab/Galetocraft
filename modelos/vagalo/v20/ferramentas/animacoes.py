"""Vagaló #009 v20 — animações (05/12/2026, linha de produção; helpers do gerador do Taturico).

Gera ../saida/vagalo.animation.json com os 4 nomes que o mod toca (GaloEntity):
  animation.vagalo.idle  (4 s, laço)   m3: PAIRANDO (o Vagaló é voador): 5 u acima do chão, élitros abertos, asas
                                        batendo, pernas pendendo; olha em volta, pisca 2×, antenas balançam
  animation.vagalo.walk  (1 s, laço)   m3: VOANDO PARA A FRENTE: corpo mais deitado, pernas para trás, asas no máximo
  animation.vagalo.briga (2 s, laço)   EM RINHA (ficha): voando — élitros abertos para cima e para fora, asas
                                        membranosas batendo rápido, frente do corpo erguida, pernas penduradas chutando
  animation.vagalo.dor   (1,25 s)      só a Rinha dispara, por cima da briga: tranco para trás, olhos fechados

Giros no sistema do modelo (x + = lado esquerdo do bicho, y para cima, z + = para trás); sinais SG medidos.
Posições cruas (x do modelo, y + sobe, z + para trás).
Uso: python -I -X utf8 animacoes.py
"""
import json
from pathlib import Path

SG = (-1, 1, -1)
SAIDA = Path(__file__).resolve().parent.parent / "saida" / "vagalo.animation.json"
T = "q.anim_time"
PERNA = 5.5          # do pivô da coxa (y 5,5) ao chão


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
ASA_E, ASA_D = (0, -85, 0), (0, 85, 0)          # dobradas para trás, debaixo dos élitros (e2: e guardadas, escala 0:
#                                                  a ponta saía atrás como um fio; a faixa oliva da beira do élitro é a asa)


def palpebras(janelas):
    soma = " + ".join(janelas)
    return {"palpebra_e": {"position": [f"0.15 * ({soma})", 0, f"-0.2 * ({soma})"]},
            "palpebra_d": {"position": [f"-0.15 * ({soma})", 0, f"-0.2 * ({soma})"]}}


def antenas(f, amp, base=0.0):
    return {"antena_e": {"rotation": R(base, oa=[(amp * 0.6, sen(f, -40))], oc=[(-amp, sen(f))])},
            "antena_d": {"rotation": R(base, oa=[(amp * 0.6, sen(f, -100))], oc=[(amp, sen(f, -60))])}}


# m3 (dono 05/12: "O vagaló é um mob voador"): o parado e o andar são NO AR. O corpo fica PAIRA_Y acima do chão, com
# os élitros abertos (mais calmos que na briga) e as asas batendo 4 vezes por segundo; as pernas pendem. Sem asa em
# escala 0: as asas aparecem o tempo todo.
# m3b (crítico: "parece de pé no ar": pernas retas e dedos chatos, asa quase parada): tronco 15° para a frente
# (rx < 0 abaixa a frente), cabeça compensando, canela 40° para trás, dedos pendendo, asa ±35°, balanço ±1 u
PAIRA_Y, PAIRA_RX = 5, -15         # 5 u acima do chão (os pés ficam no ar), tronco 15° para a frente
BAT = 1440                         # batida da asa: 4 por segundo (inteiro em 1 s e em 4 s: o laço fecha)


def asas(abre, amp, bat=BAT):
    """élitros abertos (abre: 0 = como na briga) e asas membranosas batendo"""
    return {
        "elitro_e": {"rotation": R(-50 + abre, 0, 33 - abre * 0.6, oc=[(4, sen(bat / 4))])},
        "elitro_d": {"rotation": R(-50 + abre, 0, -33 + abre * 0.6, oc=[(-4, sen(bat / 4))])},
        "asa_e": {"rotation": R(-45, -30, 0, oc=[(amp, sen(bat))])},
        "asa_d": {"rotation": R(-45, 30, 0, oc=[(-amp, sen(bat))])},
    }


def idle():
    f = 180            # balanço do pairar: 1 vez a cada 2 s
    b = {
        "vagalo": {"position": P(0, PAIRA_Y, 0, oy=[(1, sen(f))])},
        "corpo": {"rotation": R(PAIRA_RX, oa=[(2, sen(f, -50))], oc=[(2, sen(f / 2))])},
        "cabeca": {"rotation": R(12, oa=[(-1.5, sen(f))], ob=[(9, sen(90))], oc=[(-2.5, sen(90, -40))])},
        "maxila": {"rotation": R(oa=[(-15, janela(2.6, 0.12))])},
        "abdomen": {"rotation": R(-8, oa=[(-3, sen(f, -70))])},
        # pernas pendem, cada uma balançando na sua fase
        "coxa_e": {"rotation": R(12, oa=[(5, sen(f, -30))])}, "coxa_d": {"rotation": R(6, oa=[(-5, sen(f, -30))])},
        "canela_e": {"rotation": R(-40, oa=[(4, sen(f, -80))])}, "canela_d": {"rotation": R(-34, oa=[(-4, sen(f, -80))])},
        "pe_e": {"rotation": R(-35, oa=[(5, sen(f, -110))])}, "pe_d": {"rotation": R(-30, oa=[(-5, sen(f, -110))])},
    }
    b.update(asas(8, 35))
    b.update(antenas(f, 6))
    b.update(palpebras([janela(1.0, 0.085), janela(3.3, 0.085)]))
    return {"loop": True, "animation_length": 4.0, "bones": b}


def walk():
    """andar = voar para a frente: corpo mais deitado para a frente, pernas para trás, asas no máximo"""
    f = 360
    b = {
        "vagalo": {"position": P(0, PAIRA_Y, 0, oy=[(0.7, sen(2 * f))])},
        "corpo": {"rotation": R(PAIRA_RX - 5, oa=[(2, sen(2 * f, -40))], oc=[(4, sen(f))])},
        "cabeca": {"rotation": R(16, oa=[(-2, sen(2 * f))], ob=[(-3, sen(f))])},
        "abdomen": {"rotation": R(-14, oa=[(-3, sen(2 * f, -60))], ob=[(-3, sen(f, -40))])},
        "coxa_e": {"rotation": R(-20, oa=[(6, sen(2 * f))])}, "coxa_d": {"rotation": R(-16, oa=[(-6, sen(2 * f))])},
        "canela_e": {"rotation": R(-35)}, "canela_d": {"rotation": R(-30)},
        "pe_e": {"rotation": R(-30)}, "pe_d": {"rotation": R(-25)},
    }
    b.update(asas(0, 35))
    b.update(antenas(2 * f, 8, base=-15))
    return {"loop": True, "animation_length": 1.0, "bones": b}


# briga: voando (frente erguida VOO_RX, o corpo VOO_Y acima do chão), élitros abertos, asas batendo
VOO_RX, VOO_Y = 25, 3      # c1 (crítico): voo mais inclinado, como EM RINHA


def briga():
    f, bat = 180, 1440       # balanço do voo 1 vez a cada 2 s; a asa bate 4 vezes por segundo
    b = {
        "vagalo": {"position": P(0, VOO_Y, 0, oy=[(0.8, sen(f))])},
        "corpo": {"rotation": R(VOO_RX, oa=[(3, sen(f, -40))], oc=[(4, sen(f / 2))])},
        "cabeca": {"rotation": R(-12, oa=[(-3, sen(2 * f))], ob=[(5, sen(f / 2))])},
        "maxila": {"rotation": R(-18, oa=[(-6, sen(4 * f))])},
        "elitro_e": {"rotation": R(-50, 0, 33, oc=[(5, sen(bat / 4))])},   # c1: o osso já tem X 10°, Z −8°
        "elitro_d": {"rotation": R(-50, 0, -33, oc=[(-5, sen(bat / 4))])},
        # e3 (quadros da briga: as lâminas deitadas viravam fio de frente): giradas 45° no próprio eixo, a membrana
        # vira para a frente e para cima (ficha EM RINHA: as asas abertas aparecem largas)
        "asa_e": {"rotation": R(-45, -30, 0, oc=[(30, sen(bat))])},       # c1: 30° para trás
        "asa_d": {"rotation": R(-45, 30, 0, oc=[(-30, sen(bat))])},
        "abdomen": {"rotation": R(-10, oa=[(-4, sen(f, -60))])},
        "coxa_e": {"rotation": R(20, oa=[(12, sen(2 * f))])},
        "coxa_d": {"rotation": R(10, oa=[(-12, sen(2 * f))])},
        "canela_e": {"rotation": R(-40)}, "canela_d": {"rotation": R(-30)},
        "pe_e": {"rotation": R(25)}, "pe_d": {"rotation": R(20)},
    }
    b.update(antenas(2 * f, 10, base=-10))
    b.update(palpebras(["0"]))
    return {"loop": True, "animation_length": 2.0, "bones": b}


def dor():
    """Por cima da briga (controlador de ação): só os ossos daqui mudam, e os valores incluem a pose da briga."""
    def k(*pares):
        return {str(t): v for t, v in pares}
    fe, fd = [0.15, 0, -0.2], [-0.15, 0, -0.2]
    b = {
        "corpo": {"rotation": k((0, R(VOO_RX)), (0.1, R(VOO_RX + 18)), (0.5, R(VOO_RX - 4)), (0.85, R(VOO_RX)), (1.25, R(VOO_RX)))},
        "cabeca": {"rotation": k((0, R(-12)), (0.12, R(5)), (0.55, R(-12)), (1.25, R(-12)))},
        "maxila": {"rotation": k((0, R(-18)), (0.08, R(-28)), (0.4, R(-18)), (1.25, R(-18)))},
        "palpebra_e": {"position": k((0, ZERO), (0.05, fe), (0.45, fe), (0.5, ZERO), (1.25, ZERO))},
        "palpebra_d": {"position": k((0, ZERO), (0.05, fd), (0.45, fd), (0.5, ZERO), (1.25, ZERO))},
    }
    return {"animation_length": 1.25, "bones": b}


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        "animation.vagalo.idle": idle(),
        "animation.vagalo.walk": walk(),
        "animation.vagalo.briga": briga(),
        "animation.vagalo.dor": dor(),
    }}
    SAIDA.parent.mkdir(exist_ok=True)
    txt = json.dumps(dados, indent=2, ensure_ascii=False)
    SAIDA.write_text(txt, encoding="utf-8")
    (SAIDA.parent / "vagalo_pose_aprovada.animation.json").write_text(txt, encoding="utf-8")   # o CICLO lê os dois
    print(SAIDA)
