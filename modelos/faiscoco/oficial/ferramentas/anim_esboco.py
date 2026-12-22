"""Faíscocó #015 v2 — poses do ESBOÇO: idle (parado da ficha) e briga (EM RINHA: corrida baixa, capa voando para
trás, lanterna balançando). Giros no sistema do modelo (x + = lado esquerdo, y para cima, z + = para trás),
convertidos com os sinais medidos (SG): a − inclina para a frente; capa_costas a − joga a barra para trás.
Uso: python -I -X utf8 anim_esboco.py → ../saida/faiscoco_pose_aprovada.animation.json"""
import json
from pathlib import Path

SG = (-1, 1, -1)
SAIDA = Path(__file__).resolve().parent.parent / "saida" / "faiscoco_pose_aprovada.animation.json"


def R(a=0.0, b=0.0, c=0.0):
    return [round(SG[0] * a, 2), round(SG[1] * b, 2), round(SG[2] * c, 2)]


INCLINA = -25.0   # briga: o corpo baixo para a frente (corrida da ficha EM RINHA)
DESCE = 2.0


def idle():
    return {"loop": True, "animation_length": 2.0, "bones": {
        "cabeca": {"rotation": R(-2.5)},
        "coxa_e": {"rotation": R(0, 0, 2.5)}, "coxa_d": {"rotation": R(0, 0, -2.5)},
        "pe_e": {"rotation": R(0, 0, -2.5)}, "pe_d": {"rotation": R(0, 0, 2.5)},
        "cauda": {"rotation": R(-2.5)},
    }}


def briga():
    return {"loop": True, "animation_length": 2.0, "bones": {
        "faiscoco": {"position": [0, -DESCE, 0]},
        "corpo": {"rotation": R(INCLINA)},
        "cabeca": {"rotation": R(-INCLINA - 5)},
        "maxila": {"rotation": R(-20)},
        "capa_costas": {"rotation": R(-30)}, "capa_e": {"rotation": R(-10, 0, 10)}, "capa_d": {"rotation": R(-10, 0, -10)},
        "lanterna": {"rotation": R(-INCLINA + 15)},
        "asa_e": {"rotation": R(0, 0, 25)}, "asa_d": {"rotation": R(0, 0, -25)},
        "cauda": {"rotation": R(-INCLINA - 10)},
        "coxa_e": {"rotation": R(-INCLINA + 30)}, "coxa_d": {"rotation": R(-INCLINA - 30)},
        "canela_e": {"rotation": R(-20)}, "canela_d": {"rotation": R(10)},
        "pe_e": {"rotation": R(-10)}, "pe_d": {"rotation": R(20)},
    }}


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        "animation.faiscoco.idle": idle(), "animation.faiscoco.briga": briga(),
    }}
    SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding="utf-8")
    print(SAIDA)
