"""Animações do Pirococó #001 v10 (Bedrock 1.8.0, graus, convenção do arquivo Bedrock; keyframes = DELTAS sobre o
repouso). Molde: animações da Esporocó v12. Molang só com math.* (o "&&" e o "? :" quebram no jogo, régua §5).

Atitude de lendário de fogo: postura altiva, peito respirando, a CRISTA tremulando como chama (mais rápida que o
resto), olhar lento por cima do ombro uma vez por ciclo, as penas de baixo das asas e os 3 cordões da cauda seguindo
com atraso (ação secundária).

idle (4 s) e walk (1 s: passada de ave com o pé plantado, perna ±20° e o pé compensando; as asas balançam contra as
pernas; a cauda em pêndulo). Todas as frequências são múltiplas da volta do laço (90°/s no idle, 360°/s no walk).
Uso: python -X utf8 animacoes.py  ->  ../pirococo.animation.json
"""
import json
from pathlib import Path

ID = "pirococo"
T = "query.anim_time"
SAIDA = Path(__file__).resolve().parent.parent / f"{ID}.animation.json"   # oficial/: ao lado do .geo.json
PERNA = 20        # passada (graus)
QUADRIL = 11      # altura do quadril acima do tornozelo (pivô da perna em y 12, do pé em y 1)


def sin(f, amp, fase=0, base=0):
    s = f"math.sin({T}*{f}{'+' if fase >= 0 else '-'}{abs(fase)})*{amp}"
    return f"{base}+{s}" if base else s


def olhar(amp):
    """vira a cabeça devagar uma vez por ciclo (sobe e volta em ~1,6 s) e fica parada no resto"""
    return f"math.pow(math.max(0, math.sin({T}*90-100)), 2)*{amp}"


def gerar():
    import math
    desce = round(QUADRIL * (1 - math.cos(math.radians(PERNA))), 2)   # o quanto o pé subiria no extremo da passada
    idle = {
        "corpo": {"position": [0, sin(90, 0.25), 0], "rotation": [sin(90, 0.6, 40), 0, 0]},
        "cabeca": {"rotation": [sin(90, 1.5, 70), olhar(14), sin(90, 1.2, 20)]},
        "crista": {"rotation": [sin(180, 3.0, 120), 0, sin(270, 2.0, 30)]},
        "juba": {"rotation": [sin(90, 1.5, 140), 0, sin(90, 1.0, 110)]},
        "asa_d": {"rotation": [0, 0, sin(90, 1.0, 30)]},
        "asa_e": {"rotation": [0, 0, sin(90, -1.0, 30)]},
        "asa_d_penas": {"rotation": [sin(90, 1.5, 70), 0, 0]},
        "asa_e_penas": {"rotation": [sin(90, 1.5, 70), 0, 0]},
        "cauda_0": {"rotation": [sin(90, 2.0, 60), 0, sin(90, 2.0, 100)]},
        "cauda_1": {"rotation": [sin(90, 2.0, 80), 0, sin(90, 2.5, 130)]},
        "cauda_2": {"rotation": [sin(90, 2.0, 100), 0, sin(90, 2.0, 160)]},
    }
    walk = {
        # a perna gira em torno do quadril: a raiz desce o mesmo tanto que o pé subiria e o pé fica plantado
        ID: {"position": [0, f"math.abs(math.sin({T}*360))*-{desce}", 0]},
        "perna_d": {"rotation": [sin(360, PERNA), 0, 0]},
        "perna_e": {"rotation": [sin(360, PERNA, 180), 0, 0]},
        "pe_d": {"rotation": [sin(360, -PERNA), 0, 0]},
        "pe_e": {"rotation": [sin(360, -PERNA, 180), 0, 0]},
        "corpo": {"position": [0, f"math.abs(math.sin({T}*360))*-0.3", 0],
                  "rotation": [2, sin(360, 3.0, 90), sin(360, 2.5)]},
        "cabeca": {"rotation": [sin(720, 2.0, 40), sin(360, -3.0, 90), sin(360, -2.0)]},
        "crista": {"rotation": [sin(720, 4.0, 120), 0, sin(360, 3.0, 60)]},
        "juba": {"rotation": [sin(720, 3.0, 120), 0, sin(360, -2.0, 40)]},
        "asa_d": {"rotation": [sin(360, -3.0), 0, sin(720, 1.5, 30)]},
        "asa_e": {"rotation": [sin(360, -3.0, 180), 0, sin(720, -1.5, 30)]},
        "asa_d_penas": {"rotation": [sin(720, 3.0, 90), 0, 0]},
        "asa_e_penas": {"rotation": [sin(720, 3.0, 90), 0, 0]},
        "cauda_0": {"rotation": [sin(720, 3.0, 60), 0, sin(360, 4.0, 60)]},
        "cauda_1": {"rotation": [sin(720, 3.0, 90), 0, sin(360, 4.0, 80)]},
        "cauda_2": {"rotation": [sin(720, 3.0, 120), 0, sin(360, 4.0, 100)]},
    }
    return {
        "format_version": "1.8.0",
        "animations": {
            f"animation.{ID}.idle": {"loop": True, "animation_length": 4.0, "bones": idle},
            f"animation.{ID}.walk": {"loop": True, "animation_length": 1.0, "bones": walk},
        },
    }


if __name__ == "__main__":
    SAIDA.parent.mkdir(parents=True, exist_ok=True)
    SAIDA.write_text(json.dumps(gerar(), indent="\t", ensure_ascii=False), encoding="utf-8")
    print("ok", SAIDA)
