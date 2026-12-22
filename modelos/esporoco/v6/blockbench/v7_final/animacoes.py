"""Animações da Esporocó #003 (Bedrock 1.8.0, graus, convenção do arquivo Bedrock; keyframes = DELTAS sobre o repouso).

A atitude dela (pedido do dono: "ar de sensualidade", como na ficha) está aqui:
- a cabeça fica sempre um pouco inclinada para o lado da mecha e com o queixo baixo (olhar por baixo dos cílios);
- ela pisca DEVAGAR uma vez por ciclo (as pálpebras são 2 planos guardados dentro da cabeça; a animação traz para
  a frente);
- o quadril balança de lado, o leque da cauda responde ao contrário e a flor pende em pêndulo.

idle (4 s): respiração, cabeça e topete com atraso, juba e mechas dos ombros balançando de leve, cipó oscilando;
os esporos caem da flor em laço.
walk (1 s): passada leve de ave (perna ±22°, pé compensando) com o quadril marcando o passo (desfile), cauda e flor
em pêndulo mais largo.
Todas as frequências são múltiplas da volta completa do laço (90°/s no idle, 360°/s no walk).
Uso: python -X utf8 animacoes.py  ->  ../saida/esporoco.animation.json
"""
import json
from pathlib import Path

ID = "esporoco"
T = "query.anim_time"
SAIDA = Path(__file__).resolve().parent.parent / "saida" / f"{ID}.animation.json"
INCLINA = -5      # cabeça caída para a direita dela (o lado da mecha)
QUEIXO = 3        # queixo baixo


def sin(f, amp, fase=0, base=0):
    s = f"math.sin({T}*{f}{'+' if fase >= 0 else '-'}{abs(fase)})*{amp}"
    return f"{base}+{s}" if base else s


def pisca(t0, t1):
    """pálpebras para a frente (z −0,6) entre t0 e t1"""
    return f"({T} > {t0} && {T} < {t1}) ? -0.6 : 0"


def gerar():
    idle = {
        "corpo": {"position": [0, sin(90, 0.2), 0], "rotation": [sin(90, 0.5, 40), 0, sin(90, 1.2, 90)]},
        "cabeca": {"rotation": [sin(90, 1.5, 70, QUEIXO), sin(90, 2.5, 200), sin(90, 1.5, 20, INCLINA)]},
        "palpebras": {"position": [0, 0, pisca(3.45, 3.75)]},
        "topete": {"rotation": [sin(90, 2.5, 110), 0, sin(90, 1.5, 150)]},
        "juba": {"rotation": [sin(90, 1.2, 140), 0, sin(90, -1.0, 110)]},
        "mecha_e": {"rotation": [sin(90, 1.5, 160), 0, sin(90, 1.0, 130)]},
        "mecha_d": {"rotation": [sin(90, 1.5, 180), 0, sin(90, 1.0, 150)]},
        "asa_d": {"rotation": [0, 0, sin(90, 1.0, 30)]},
        "asa_e": {"rotation": [0, 0, sin(90, -1.0, 30)]},
        "cauda": {"rotation": [sin(90, 1.5, 60), sin(90, -4.0, 120), 0]},
        "barbela": {"rotation": [sin(90, 4.0, 120), 0, 0]},
        "cipo1": {"rotation": [sin(90, 2.0, 50), 0, sin(90, 1.5, 120)]},
        "cipo2": {"rotation": [sin(90, 3.0, 100), 0, 0]},
        "flor": {"rotation": [sin(90, 5.0, 170), 0, sin(180, 2.5, 20)]},
        "esporos_brilho": {"position": [0, f"-math.mod({T}*3, 6)", 0]},
    }
    walk = {
        # a perna gira 22° em torno do quadril (8 px acima do tornozelo): o pé subiria 0,58 no extremo da passada;
        # a raiz desce o mesmo tanto e o pé fica plantado
        "esporoco": {"position": [0, f"math.abs(math.sin({T}*360))*-0.58", 0]},
        "perna_d": {"rotation": [sin(360, 22), 0, 0]},
        "perna_e": {"rotation": [sin(360, 22, 180), 0, 0]},
        "pe_d": {"rotation": [sin(360, -22), 0, 0]},
        "pe_e": {"rotation": [sin(360, -22, 180), 0, 0]},
        "corpo": {"position": [0, f"math.abs(math.sin({T}*360))*-0.3", 0],
                  "rotation": [1.5, sin(360, 3.0, 90), sin(360, 3.5)]},
        "cabeca": {"rotation": [sin(720, 2.0, 40, QUEIXO), sin(360, -3.0, 90), sin(360, -3.0, 0, INCLINA)]},
        "palpebras": {"position": [0, 0, 0]},
        "topete": {"rotation": [sin(720, 4.0, 90), 0, 0]},
        "juba": {"rotation": [sin(720, 2.5, 120), 0, sin(360, -2.0, 40)]},
        "mecha_e": {"rotation": [sin(720, 3.0, 150), 0, sin(360, -1.5, 60)]},
        "mecha_d": {"rotation": [sin(720, 3.0, 170), 0, sin(360, -1.5, 80)]},
        "asa_d": {"rotation": [0, 0, sin(720, 2.0, 30)]},
        "asa_e": {"rotation": [0, 0, sin(720, -2.0, 30)]},
        "cauda": {"rotation": [sin(720, 3.0, 60), sin(360, -10.0, 60), 0]},
        "barbela": {"rotation": [sin(720, 8.0, 120), 0, 0]},
        "cipo1": {"rotation": [sin(720, 3.0, 80), 0, sin(360, 3.0, 40)]},
        "cipo2": {"rotation": [sin(720, 4.0, 130), 0, 0]},
        "flor": {"rotation": [sin(720, 9.0, 190), 0, sin(360, 6.0, 60)]},
        "esporos_brilho": {"position": [0, f"-math.mod({T}*6, 6)", 0]},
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
