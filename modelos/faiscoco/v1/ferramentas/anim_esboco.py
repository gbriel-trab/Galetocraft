"""Faíscocó #015 v1 — pose parada aprovada (a pintura é projetada nela). Giros no sistema do modelo convertidos com os
sinais medidos (SG): tronco/cabeça a − inclina para a FRENTE; maxila a − ABRE; capa c + abre a esquerda.
Uso: python -I -X utf8 anim_esboco.py  →  ../saida/faiscoco_pose_aprovada.animation.json"""
import json
from pathlib import Path

SG = (-1, 1, -1)
SAIDA = Path(__file__).resolve().parent.parent / "saida" / "faiscoco_pose_aprovada.animation.json"
INCLINA = -6.0      # o peito inclinado para a frente (perfil da ficha)


def R(a=0.0, b=0.0, c=0.0):
    return [round(SG[0] * a, 2), round(SG[1] * b, 2), round(SG[2] * c, 2)]


def idle():
    return {"loop": True, "animation_length": 2.0, "bones": {
        "corpo": {"rotation": R(-2)},
        "peito": {"rotation": R(INCLINA)},
        "cabeca": {"rotation": R(4 - INCLINA)},
        "coxa_e": {"rotation": R(3, 0, 2)}, "coxa_d": {"rotation": R(3, 0, -2)},
        "pe_e": {"rotation": R(0, 0, -2)}, "pe_d": {"rotation": R(0, 0, 2)},
        "cauda": {"rotation": R(-4)},
    }}


if __name__ == "__main__":
    SAIDA.parent.mkdir(exist_ok=True)
    SAIDA.write_text(json.dumps({"format_version": "1.8.0", "animations": {"animation.faiscoco.idle": idle()}},
                                indent=2, ensure_ascii=False), encoding="utf-8")
    print(SAIDA)
