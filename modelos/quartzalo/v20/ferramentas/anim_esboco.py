"""Morcegalo #010 v20 — poses do ESBOÇO (prova de dobra): idle (parado da ficha, de capa), briga (EM RINHA: pairando
de asas abertas, o grito do sonar) e aberto (a geometria, com a capa escondida). Poses paradas; o tempo e as ondas
entram em animacoes.py.

Giros escritos na mão direita do sistema do modelo (x + = lado esquerdo do bicho, y para cima, z + = para trás) e
convertidos com os sinais medidos no Blockbench em 03/12 (os mesmos de V.SG em parte_tinta.js):
  - tronco/cabeça: a − inclina para a FRENTE; maxila: a − ABRE; orelha: a + deita para trás;
  - asa aberta: c + ergue a esquerda (x +), c − ergue a direita; b + leva a ponta esquerda para a frente;
  - capa (asa fechada): c + abre a esquerda (a barra vai para fora), c − abre a direita.

Uso: python -I -X utf8 anim_esboco.py   →   ../saida/quartzalo_pose_aprovada.animation.json
"""
import json
from pathlib import Path

SG = (-1, 1, -1)
SAIDA = Path(__file__).resolve().parent.parent / "saida" / "quartzalo_pose_aprovada.animation.json"


def R(a=0.0, b=0.0, c=0.0):
    return [round(SG[0] * a, 2), round(SG[1] * b, 2), round(SG[2] * c, 2)]


ZERO = [0, 0, 0]
PAIRA = 3.0          # briga: o corpo 3 u acima do chão (pairando)
# asas abertas da briga: erguidas 30° em V, varridas 15° para a frente (a "capa aberta" da ameaça); o antebraço sobe mais
# 15° e a mão abre 10° (os dedos em leque)
ASA_E = [(0, 15, 30), (0, 0, 15), (0, 0, -10)]
ASA_D = [(0, -15, -30), (0, 0, -15), (0, 0, 10)]
INCLINA = -10.0      # idle: o peito inclinado para a frente (o ovo da ficha de perfil)
CAPA = 4.0           # idle: a capa abre um pouco embaixo (a ficha 3/4 mostra o forro magenta da asa)


def idle():
    b = {
        "asa_aberta_e": {"scale": ZERO}, "asa_aberta_d": {"scale": ZERO},
        "corpo": {"rotation": R(-3)},
        # c1 (crítico: "de perfil é vertical; a ficha inclina ~12°"): o peito (capa, gola, cabeça) inclina 10° para a
        # frente; a cabeça volta 10° para olhar reto
        "peito": {"rotation": R(INCLINA)},
        "cabeca": {"rotation": R(3 - INCLINA)},
        "asa_fechada_e": {"rotation": R(0, 0, CAPA)}, "asa_fechada_d": {"rotation": R(0, 0, -CAPA)},
        "coxa_e": {"rotation": R(3, 0, 3)}, "coxa_d": {"rotation": R(3, 0, -3)},
        "pe_e": {"rotation": R(0, 0, -3)}, "pe_d": {"rotation": R(0, 0, 3)},
        "cauda": {"rotation": R(-4)},
    }
    return {"loop": True, "animation_length": 2.0, "bones": b}


def briga():
    b = {
        "asa_fechada_e": {"scale": ZERO}, "asa_fechada_d": {"scale": ZERO},
        "quartzalo": {"position": [0, PAIRA, 0]},
        "corpo": {"rotation": R(-15)},
        "cabeca": {"rotation": R(10)},
        "maxila": {"rotation": R(-25)},
        "orelha_e": {"rotation": R(15)}, "orelha_d": {"rotation": R(15)},
        "asa_aberta_e": {"rotation": R(*ASA_E[0])}, "asa_aberta_e_meio": {"rotation": R(*ASA_E[1])},
        "asa_aberta_e_ponta": {"rotation": R(*ASA_E[2])},
        "asa_aberta_d": {"rotation": R(*ASA_D[0])}, "asa_aberta_d_meio": {"rotation": R(*ASA_D[1])},
        "asa_aberta_d_ponta": {"rotation": R(*ASA_D[2])},
        # pernas penduradas, as garras para a frente (prontas para agarrar)
        "coxa_e": {"rotation": R(25, 0, 4)}, "coxa_d": {"rotation": R(25, 0, -4)},
        "canela_e": {"rotation": R(-20)}, "canela_d": {"rotation": R(-20)},
        "pe_e": {"rotation": R(20)}, "pe_d": {"rotation": R(20)},
        "cauda": {"rotation": R(20)},
    }
    return {"loop": True, "animation_length": 2.0, "bones": b}


def aberto():
    return {"loop": True, "animation_length": 2.0,
            "bones": {"asa_fechada_e": {"scale": ZERO}, "asa_fechada_d": {"scale": ZERO}}}


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        "animation.quartzalo.idle": idle(),
        "animation.quartzalo.briga": briga(),
        "animation.quartzalo.aberto": aberto(),
    }}
    SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding="utf-8")
    print(SAIDA)
