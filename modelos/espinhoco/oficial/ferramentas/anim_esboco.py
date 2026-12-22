"""Espinhocó #011 v20 — poses do ESBOÇO (prova de dobra): idle (parado da ficha) e briga (EM RINHA da ficha: agachado,
o corpo inclinado para a frente, a cabeça baixa e esticada, o leque de espinhos ERGUIDO para a frente, as asas-folha
abertas). Poses paradas; o tempo e as ondas entram em animacoes.py.

Giros no sistema do modelo (x + = lado esquerdo do bicho, y para cima, z + = para trás), convertidos com os sinais
medidos (SG, os mesmos de V.SG em parte_tinta.js): tronco/cabeça a − inclina para a FRENTE; espinhos a − levam o leque
para a frente; asa c + abre a esquerda.

Uso: python -I -X utf8 anim_esboco.py   →   ../saida/espinhoco_pose_aprovada.animation.json
"""
import json
from pathlib import Path

SG = (-1, 1, -1)
SAIDA = Path(__file__).resolve().parent.parent / "saida" / "espinhoco_pose_aprovada.animation.json"


def R(a=0.0, b=0.0, c=0.0):
    return [round(SG[0] * a, 2), round(SG[1] * b, 2), round(SG[2] * c, 2)]


AGACHA = -1.5        # briga: o corpo desce 1,5 u (pernas dobradas)
ASA = 25.0           # briga: as folhas abrem 25° para fora


def idle():
    return {"loop": True, "animation_length": 2.0, "bones": {
        "corpo": {"rotation": R(-2)},
        "cabeca": {"rotation": R(2)},
        "espinhos": {"rotation": R(3)},
        "coxa_e": {"rotation": R(2, 0, 2)}, "coxa_d": {"rotation": R(2, 0, -2)},
        "pe_e": {"rotation": R(-2, 0, -2)}, "pe_d": {"rotation": R(-2, 0, 2)},
    }}


def briga():
    return {"loop": True, "animation_length": 2.0, "bones": {
        "espinhoco": {"position": [0, AGACHA, 0]},
        "corpo": {"rotation": R(-18)},
        "cabeca": {"rotation": R(8)},
        "espinhos": {"rotation": R(-22)},
        "asa_e": {"rotation": R(0, 0, ASA)}, "asa_d": {"rotation": R(0, 0, -ASA)},
        "coxa_e": {"rotation": R(40, 0, 3)}, "coxa_d": {"rotation": R(40, 0, -3)},
        "canela_e": {"rotation": R(-40)}, "canela_d": {"rotation": R(-40)},
        "pe_e": {"rotation": R(18)}, "pe_d": {"rotation": R(18)},
    }}


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        "animation.espinhoco.idle": idle(),
        "animation.espinhoco.briga": briga(),
    }}
    SAIDA.parent.mkdir(parents=True, exist_ok=True)
    SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding="utf-8")
    print(SAIDA)
