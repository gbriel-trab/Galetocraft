"""Animações do Cocórrego #002 (Bedrock 1.8.0, graus, convenção do arquivo Bedrock; keyframes = DELTAS sobre o repouso).

idle (4 s): respiração do corpo, cabeça e crista com atraso, mangas balançando de leve, borlas da faixa.
walk (1 s): passada curta e pesada (perna ±18°, pé compensando), corpo balançando de lado, mangas para a frente e
para trás opostas às pernas.
Uso: python -X utf8 animacoes.py  ->  ../saida/cocorrego.animation.json
"""
import json
from pathlib import Path

ID = "cocorrego"
T = "query.anim_time"
SAIDA = Path(__file__).resolve().parent.parent / "saida" / f"{ID}.animation.json"


def sin(f, amp, fase=0):
    return f"math.sin({T}*{f}{'+' if fase >= 0 else '-'}{abs(fase)})*{amp}"


def gerar():
    idle = {
        "corpo": {"position": [0, sin(90, 0.25), 0], "rotation": [sin(90, 0.6, 40), 0, 0]},
        "cabeca": {"rotation": [sin(90, 2.0, 70), sin(45, 3.0), 0]},
        "crista": {"rotation": [sin(90, 3.0, 110), 0, 0]},
        "manga_d": {"rotation": [sin(90, 2.0, 30), 0, sin(90, 2.0, 30)]},
        "manga_e": {"rotation": [sin(90, 2.0, 30), 0, sin(90, -2.0, 30)]},
        "borla_d": {"rotation": [sin(90, 3.0, 60), 0, 0]},
        "borla_e": {"rotation": [sin(90, 3.0, 90), 0, 0]},
        "barbela": {"rotation": [sin(90, 4.0, 120), 0, 0]},
        # v25: ação secundária — o capuz e as mãos de pena seguem a respiração com atraso
        "capuz": {"rotation": [sin(90, 1.5, 140), 0, 0]},
        "mao_d": {"rotation": [sin(90, 2.5, 80), 0, 0]},
        "mao_e": {"rotation": [sin(90, 2.5, 100), 0, 0]},
    }
    walk = {
        "perna_d": {"rotation": [sin(360, 18), 0, 0]},
        "perna_e": {"rotation": [sin(360, 18, 180), 0, 0]},
        "pe_d": {"rotation": [sin(360, -18), 0, 0]},
        "pe_e": {"rotation": [sin(360, -18, 180), 0, 0]},
        "corpo": {"position": [0, f"math.abs(math.sin({T}*360))*-0.4", 0],
                  "rotation": [2, 0, sin(360, 2.5)]},
        "cabeca": {"rotation": [sin(720, 2.0, 40), 0, sin(360, -2.5)]},
        "crista": {"rotation": [sin(720, 5.0, 90), 0, 0]},
        "manga_d": {"rotation": [sin(360, -10, 0), 0, 0]},
        "manga_e": {"rotation": [sin(360, -10, 180), 0, 0]},
        "borla_d": {"rotation": [sin(720, 8, 60), 0, 0]},
        "borla_e": {"rotation": [sin(720, 8, 100), 0, 0]},
        "barbela": {"rotation": [sin(720, 8, 120), 0, 0]},
        # v25: o capuz bate nas costas a cada passo e as mãos de pena balançam atrasadas em relação às mangas
        "capuz": {"rotation": [sin(720, 4.0, 150), 0, 0]},
        "mao_d": {"rotation": [sin(360, -8, 50), 0, 0]},
        "mao_e": {"rotation": [sin(360, -8, 230), 0, 0]},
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
