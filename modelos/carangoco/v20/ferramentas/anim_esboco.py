"""Taturico #007 v20 — poses do ESBOÇO: idle (parado da ficha) e briga (EM RINHA: enrolado em bola, a cauda por cima).
Poses paradas; o tempo e as ondas entram em animacoes.py.

Giros na mão direita do sistema do modelo (x + = lado esquerdo do bicho, y para cima, z + = para trás) e convertidos
com os sinais medidos no Blockbench (os mesmos de V.SG em parte_tinta.js).

Uso: python -X utf8 anim_esboco.py → ../saida/carangoco_pose_aprovada.animation.json (a pose em que a pintura é
projetada) e, enquanto não houver animacoes.py, a mesma coisa em ../saida/carangoco.animation.json
"""
import json
from pathlib import Path

SG = (-1, 1, -1)
SAI = Path(__file__).resolve().parent.parent / "saida"


def R(a=0.0, b=0.0, c=0.0):
    return [round(SG[0] * a, 2), round(SG[1] * b, 2), round(SG[2] * c, 2)]


ZERO = [0, 0, 0]


def idle():
    # parado da ficha: cabeça baixa e brava debaixo do capuz, pernas abertas para fora (ficha FRENTE)
    b = {
        "cabeca": {"rotation": R(2.5)},
        "coxa_e": {"rotation": R(0, 0, -7.5)}, "coxa_d": {"rotation": R(0, 0, 7.5)},
        "pe_e": {"rotation": R(0, 0, 7.5)}, "pe_d": {"rotation": R(0, 0, -7.5)},
    }
    return {"loop": True, "animation_length": 2.0, "bones": b}


def briga():
    # EM RINHA: bola rolando. A cabeça entra no capuz, as pernas sobem para dentro do casco e a cauda deita por cima
    b = {
        "cabeca": {"rotation": R(25), "position": [0, -2, 3]},
        "coxa_e": {"rotation": R(-60)}, "coxa_d": {"rotation": R(-60)},
        "canela_e": {"rotation": R(80)}, "canela_d": {"rotation": R(80)},
        "cauda": {"rotation": R(-70)}, "cauda_2": {"rotation": R(40)}, "cauda_3": {"rotation": R(40)},
        "carangoco": {"rotation": R(-30), "position": [0, -2, 0]},
    }
    return {"loop": True, "animation_length": 2.0, "bones": b}


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        "animation.carangoco.idle": idle(),
        "animation.carangoco.briga": briga(),
    }}
    txt = json.dumps(dados, indent=2, ensure_ascii=False)
    (SAI / "carangoco_pose_aprovada.animation.json").write_text(txt, encoding="utf-8")
    if not (SAI / "carangoco.animation.json").exists() or "--anim" in __import__("sys").argv:
        (SAI / "carangoco.animation.json").write_text(txt, encoding="utf-8")
    print("ok")
