"""Axococó #008 v20 — poses do ESBOÇO: idle (parado da ficha: asas caídas e um pouco abertas, bico sorrindo) e briga
(EM RINHA: deitado de costas espirrando água, a cauda para cima).
Poses paradas; o tempo e as ondas entram em animacoes.py.

Giros na mão direita do sistema do modelo (x + = lado esquerdo do bicho, y para cima, z + = para trás) e convertidos
com os sinais medidos no Blockbench (os mesmos de V.SG em parte_tinta.js).

Uso: python -X utf8 anim_esboco.py → ../saida/axococo_pose_aprovada.animation.json (a pose em que a pintura é
projetada) e, enquanto não houver animacoes.py, a mesma coisa em ../saida/axococo.animation.json
"""
import json
from pathlib import Path

SG = (-1, 1, -1)
SAI = Path(__file__).resolve().parent.parent / "saida"


def R(a=0.0, b=0.0, c=0.0):
    return [round(SG[0] * a, 2), round(SG[1] * b, 2), round(SG[2] * c, 2)]


ZERO = [0, 0, 0]


def idle():
    # asas abertas em T no modelo; paradas da ficha: caídas ~60° e varridas 35° para trás (de frente, abertas dos lados)
    b = {
        # e6: a asa fechada deita no FLANCO (ficha PERFIL: asa rosa grande no lado do corpo), não de frente
        # c1 (crítico: "cortina pendurada, pontas para baixo"): a asa deita RENTE ao flanco, o braço para trás e as
        # penas para baixo: a ponta (pena de fora) aponta para a cauda ~40° abaixo da horizontal; a face pintada para
        # fora (matriz calculada e conferida no Blockbench)
        "asa_e": {"rotation": R(-90, -85, 90)}, "asa_d": {"rotation": R(-90, 85, -90)},
        "maxila": {"rotation": R(-15)},
        "cabeca": {"rotation": R(-2.5)},
        "cauda_ponta": {"rotation": R(-5)},
    }
    return {"loop": True, "animation_length": 2.0, "bones": b}


def briga():
    # EM RINHA: deitado de costas na água, patas para cima, cauda erguida, asas abertas espirrando
    b = {
        "axococo": {"rotation": R(70), "position": [0, 4, 6]},
        "cabeca": {"rotation": R(-40)},
        "asa_e": {"rotation": R(0, 0, -20)}, "asa_d": {"rotation": R(0, 0, 20)},
        "coxa_e": {"rotation": R(40)}, "coxa_d": {"rotation": R(55)},
        "cauda": {"rotation": R(-30)}, "cauda_ponta": {"rotation": R(-20)},
        "maxila": {"rotation": R(-20)},
    }
    return {"loop": True, "animation_length": 2.0, "bones": b}


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        "animation.axococo.idle": idle(),
        "animation.axococo.briga": briga(),
    }}
    txt = json.dumps(dados, indent=2, ensure_ascii=False)
    (SAI / "axococo_pose_aprovada.animation.json").write_text(txt, encoding="utf-8")
    if not (SAI / "axococo.animation.json").exists() or "--anim" in __import__("sys").argv:
        (SAI / "axococo.animation.json").write_text(txt, encoding="utf-8")
    print("ok")
