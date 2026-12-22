"""Salambrasa #012 v20 — poses do ESBOÇO (prova de dobra): idle (parada da ficha) e briga (EM RINHA da ficha: o pescoço
esticado para a frente, a cabeça erguida com o bico aberto no grito, a cauda erguida com a chama no alto).

Giros no sistema do modelo (x + = lado esquerdo do bicho, y para cima, z + = para trás), convertidos com os sinais
medidos (SG, os mesmos de V.SG em parte_tinta.js): tronco/pescoço/cabeça a − inclina para a FRENTE; na cauda, a − ergue
a ponta (a cauda vai para trás); coxa b com o lado (s·b +) leva o cotovelo para a frente; coxa c com o lado ergue o pé.

Uso: python -I -X utf8 anim_esboco.py   →   ../saida/salambrasa_pose_aprovada.animation.json
"""
import json
from pathlib import Path

SG = (-1, 1, -1)
SAIDA = Path(__file__).resolve().parent.parent / "saida" / "salambrasa_pose_aprovada.animation.json"


def R(a=0.0, b=0.0, c=0.0):
    return [round(SG[0] * a, 2), round(SG[1] * b, 2), round(SG[2] * c, 2)]


PESCOCO = -10.0      # briga: o pescoço estica para a frente
CABECA = 12.0        # briga: a cabeça se ergue (o grito)
CAUDA = -15.0        # briga: a cauda sobe


def idle():
    return {"loop": True, "animation_length": 2.0, "bones": {
        "pescoco": {"rotation": R(2)},
        "cabeca": {"rotation": R(-2)},
    }}


def briga():
    return {"loop": True, "animation_length": 2.0, "bones": {
        "corpo": {"rotation": R(-4)},
        "pescoco": {"rotation": R(PESCOCO)},
        "cabeca": {"rotation": R(CABECA)},
        "maxila": {"rotation": R(-25)},
        "cauda_raiz": {"rotation": R(CAUDA)},
        "cauda_meio": {"rotation": R(-10)},
        "cauda_ponta": {"rotation": R(-10)},
    }}


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        "animation.salambrasa.idle": idle(),
        "animation.salambrasa.briga": briga(),
    }}
    SAIDA.parent.mkdir(parents=True, exist_ok=True)
    SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding="utf-8")
    print(SAIDA)
