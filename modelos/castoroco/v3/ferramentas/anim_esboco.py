"""Castorocó #017 v2 — poses do ESBOÇO: idle (parado da ficha) e briga (EM RINHA: corpo baixo para a frente, as asas
para a frente empurrando os troncos, a cauda em pá levantada para bater no chão). Giros no sistema do modelo
(x + = lado esquerdo, y para cima, z + = para trás), convertidos com os sinais medidos (SG).
Uso: python -I -X utf8 anim_esboco.py → ../saida/castoroco_pose_aprovada.animation.json (+ cópia em castoroco.animation.json)"""
import json
from pathlib import Path

SG = (-1, 1, -1)
SAI = Path(__file__).resolve().parent.parent / "saida"


def R(a=0.0, b=0.0, c=0.0):
    return [round(SG[0] * a, 2), round(SG[1] * b, 2), round(SG[2] * c, 2)]


def idle():
    return {"loop": True, "animation_length": 2.0, "bones": {
        "corpo": {"rotation": R(-2.5)},
        "cabeca": {"rotation": R(0)},
        "cauda": {"rotation": R(2.5)},
        "asa_e": {"rotation": R(0, 0, -2.5)}, "asa_d": {"rotation": R(0, 0, 2.5)},
        "coxa_e": {"rotation": R(0, 0, 2.5)}, "coxa_d": {"rotation": R(0, 0, -2.5)},
        "pe_e": {"rotation": R(0, 0, -2.5)}, "pe_d": {"rotation": R(0, 0, 2.5)},
    }}


def briga():
    return {"loop": True, "animation_length": 2.0, "bones": {
        "castoroco": {"position": [0, -1.5, 0]},
        "corpo": {"rotation": R(-20)},
        "cabeca": {"rotation": R(15)},
        "maxila": {"rotation": R(-15)},
        "asa_e": {"rotation": R(50, 0, -15)}, "asa_d": {"rotation": R(50, 0, 15)},
        "cauda": {"rotation": R(55)},
        "coxa_e": {"rotation": R(35)}, "coxa_d": {"rotation": R(5)},
        "canela_e": {"rotation": R(-10)}, "canela_d": {"rotation": R(10)},
        "pe_e": {"rotation": R(-5)}, "pe_d": {"rotation": R(5)},
    }}


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        "animation.castoroco.idle": idle(), "animation.castoroco.briga": briga(),
    }}
    txt = json.dumps(dados, indent=2, ensure_ascii=False)
    for n in ("castoroco_pose_aprovada.animation.json", "castoroco.animation.json"):
        (SAI / n).write_text(txt, encoding="utf-8")
    print(SAI)
