"""Salambrasa #012 v20 — ANIMAÇÕES do jogo (quadrúpede; gerador novo sobre o do Espinhocó; Comum, sem golpe próprio).

Gera ../saida/salambrasa.animation.json com os 4 nomes que o mod toca (GaloEntity):
  animation.salambrasa.idle  (4 s, laço)   respira, olha em volta, pisca 2×, a cauda ondula em corrente, a crista e a
                                           barbela balançam, chia 1× (o bico abre de leve)
  animation.salambrasa.walk  (1 s, laço)   trote em diagonal (frente-esquerda com trás-direita), o corpo ondula de lado
                                           como salamandra e a cauda faz o contrapeso
  animation.salambrasa.briga (2 s, laço)   EM RINHA: pescoço esticado, cabeça erguida, bico aberto no grito, a cauda
                                           erguida com a chama no alto e tremendo; um bote curto por laço
  animation.salambrasa.dor   (1,25 s)      por cima da briga: tranco para trás, olhos fechados, a cauda cai

As POSES são as do esboço (anim_esboco.py). Giros no sistema do modelo com os sinais medidos (SG).

Uso: python -I -X utf8 animacoes.py
"""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from anim_esboco import CABECA, CAUDA, PESCOCO, SG

SAIDA = Path(__file__).resolve().parent.parent / "saida" / "salambrasa.animation.json"
T = "q.anim_time"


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
PATAS = [("ef", 1, 0), ("dt", -1, 0), ("df", -1, 180), ("et", 1, 180)]   # (osso, lado, fase): o trote em diagonal


def palpebras(janelas):
    soma = " + ".join(janelas)
    return {"palpebra_e": {"position": [f"0.15 * ({soma})", 0, f"-0.2 * ({soma})"]},
            "palpebra_d": {"position": [f"-0.15 * ({soma})", 0, f"-0.2 * ({soma})"]}}


def cauda(f, amp_b, amp_a, base=(0, 0, 0)):
    """a corrente da cauda: cada elo atrasa 50° sobre o anterior e balança mais"""
    return {
        "cauda_raiz": {"rotation": R(base[0], ob=[(amp_b, sen(f))], oa=[(amp_a, sen(2 * f))])},
        "cauda_meio": {"rotation": R(base[1], ob=[(amp_b * 1.3, sen(f, -50))], oa=[(amp_a * 1.3, sen(2 * f, -50))])},
        "cauda_ponta": {"rotation": R(base[2], ob=[(amp_b * 1.6, sen(f, -100))], oa=[(amp_a * 1.6, sen(2 * f, -100))])},
    }


def idle():
    b = {
        "corpo": {"position": P(oy=[(0.15, sen(180))])},
        "peito": {"rotation": R(oa=[(0.8, sen(180))])},
        "pescoco": {"rotation": R(2, oa=[(1.2, sen(180, -30))], ob=[(5, sen(90))])},
        "cabeca": {"rotation": R(-2, oa=[(-1, sen(180, -60))], ob=[(8, sen(90, -40))])},
        "crista": {"rotation": R(oa=[(3, sen(180, -70))], oc=[(2, sen(90))])},
        "barbela": {"rotation": R(oa=[(4, sen(180, -90))], oc=[(3, sen(90, -40))])},
        "maxila": {"rotation": R(oa=[(-10, janela(3.2, 0.12))])},
    }
    b.update(cauda(90, 6, 2))
    b.update(palpebras([janela(1.1, 0.085), janela(3.6, 0.085)]))
    return {"loop": True, "animation_length": 4.0, "bones": b}


def walk():
    f = 360
    b = {
        "corpo": {"rotation": R(ob=[(6, sen(f))]), "position": P(oy=[(0.2, sen(2 * f))])},
        "pescoco": {"rotation": R(2, ob=[(-5, sen(f))], oa=[(-1.5, sen(2 * f))])},
        "cabeca": {"rotation": R(-2, ob=[(-2, sen(f))])},
        "crista": {"rotation": R(oa=[(4, sen(2 * f, -90))])},
        "barbela": {"rotation": R(oa=[(6, sen(2 * f, -90))], oc=[(4, sen(f, -60))])},
    }
    b.update(cauda(f, -9, 2))
    for osso, s, fase in PATAS:
        # o cotovelo vai para a frente e volta (Y); o pé sobe só na ida (Z, com o lado)
        b[f"coxa_{osso}"] = {"rotation": R(0, ob=[(s * 20, sen(f, fase))], oc=[(s * 12, f"math.max(0, {cos(f, fase)})")])}
        b[f"pe_{osso}"] = {"rotation": R(0, 0, oc=[(-s * 12, f"math.max(0, {cos(f, fase)})")])}
    return {"loop": True, "animation_length": 1.0, "bones": b}


def briga():
    f = 360
    bote = janela(1.0, 0.18)          # o bote: o corpo vai 2 u para a frente e volta
    b = {
        "salambrasa": {"position": P(oz=[(-2, bote)])},
        "corpo": {"rotation": R(-4, oa=[(-3, bote), (0.8, sen(2 * f))])},
        "pescoco": {"rotation": R(PESCOCO, oa=[(-6, bote), (1.5, sen(2 * f, 60))])},
        "cabeca": {"rotation": R(CABECA, oa=[(2, sen(f, 60))], ob=[(4, sen(180))])},
        "maxila": {"rotation": R(-25, oa=[(-8, sen(4 * f))])},
        "crista": {"rotation": R(oa=[(5, sen(2 * f, -60))])},
        "barbela": {"rotation": R(oa=[(8, sen(2 * f, -90))])},
    }
    b.update(cauda(2 * f, 4, 1.5, base=(CAUDA, -10, -10)))
    b["cauda_ponta"]["rotation"][2] = eixo(0, [(2.5, sen(1440))], SG[2])        # a chama treme
    for osso, s, _ in PATAS:
        b[f"coxa_{osso}"] = {"rotation": R(0, 0, oc=[(s * 2, sen(2 * f))])}
    return {"loop": True, "animation_length": 2.0, "bones": b}


def dor():
    def k(*pares):
        return {str(t): v for t, v in pares}
    pe, pd = [0.15, 0, -0.2], [-0.15, 0, -0.2]
    return {"animation_length": 1.25, "bones": {
        "pescoco": {"rotation": k((0, R(PESCOCO)), (0.1, R(PESCOCO + 14)), (0.5, R(PESCOCO)), (1.25, R(PESCOCO)))},
        "cabeca": {"rotation": k((0, R(CABECA)), (0.12, R(CABECA + 12)), (0.55, R(CABECA)), (1.25, R(CABECA)))},
        "cauda_raiz": {"rotation": k((0, R(CAUDA)), (0.1, R(CAUDA + 14)), (0.6, R(CAUDA)), (1.25, R(CAUDA)))},
        "palpebra_e": {"position": k((0, ZERO), (0.05, pe), (0.45, pe), (0.5, ZERO), (1.25, ZERO))},
        "palpebra_d": {"position": k((0, ZERO), (0.05, pd), (0.45, pd), (0.5, ZERO), (1.25, ZERO))},
    }}


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        "animation.salambrasa.idle": idle(),
        "animation.salambrasa.walk": walk(),
        "animation.salambrasa.briga": briga(),
        "animation.salambrasa.dor": dor(),
    }}
    SAIDA.parent.mkdir(parents=True, exist_ok=True)
    SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding="utf-8")
    print(SAIDA)
