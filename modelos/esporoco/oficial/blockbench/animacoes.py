"""Animações da Esporocó #003 (Bedrock 1.8.0, graus, convenção do arquivo Bedrock; keyframes = DELTAS sobre o repouso).

A atitude dela (pedido do dono: "ar de sensualidade", como na ficha) está aqui:
- CONTRAPOSTO no idle: a perna esquerda fica 1,5 px à frente, o quadril cai 2° para um lado e a cabeça inclina 5°
  para o outro (o lado da mecha), com o queixo 3° baixo (olhar por baixo dos cílios); a asa direita fecha 5°;
- uma vez por ciclo ela olha DEVAGAR por cima do ombro e pisca (as pálpebras são 2 planos guardados dentro da
  cabeça; a animação traz para a frente);
- a mecha do olho, o topete e a juba seguem com atraso; a flor pende em pêndulo lento soltando esporos.

idle (4 s) e walk (1 s: passada leve de ave, perna ±22° com o pé compensando, o quadril marcando o passo como num
desfile, cauda e flor em pêndulo mais largo). Todas as frequências são múltiplas da volta completa do laço
(90°/s no idle, 360°/s no walk).
Uso: python -X utf8 animacoes.py  ->  ../saida/esporoco.animation.json
"""
import json
from pathlib import Path

ID = "esporoco"
T = "query.anim_time"
SAIDA = Path(__file__).resolve().parent.parent / "saida" / f"{ID}.animation.json"
INCLINA = -5      # cabeça caída para a direita dela (o lado da mecha)
QUEIXO = 3        # queixo baixo
PASSO = -9        # perna esquerda à frente no idle


def sin(f, amp, fase=0, base=0):
    s = f"math.sin({T}*{f}{'+' if fase >= 0 else '-'}{abs(fase)})*{amp}"
    return f"{base}+{s}" if base else s


def pisca(t0, t1):
    """pálpebras para a frente (z −0,6) entre t0 e t1.
    Só com funções de math: no jogo (GeckoLib) a versão com "&&" e "? :" deixava a pálpebra SEMPRE fechada
    (teste no jogo de 20/11/2026); no Blockbench ela funcionava."""
    meio, meia = (t0 + t1) / 2, (t1 - t0) / 2
    return f"math.clamp(({meia:g} - math.abs({T} - {meio:g})) * 100, 0, 1) * -0.6"


def olhar(amp):
    """vira a cabeça devagar uma vez por ciclo (sobe e volta em ~1,6 s) e fica parada no resto"""
    return f"math.pow(math.max(0, math.sin({T}*90-100)), 2)*{amp}"


def onda(f, amp, atraso=0, base=0):
    """seno com ATRASO de fase em graus (positivo = chega depois). Atenção: em sin(t*f + fase), fase positiva
    ADIANTA o movimento; as versões até 21/11 usavam +fase achando que era atraso, e a ponta das penas se mexia
    antes do corpo. Regra do Cobblemon (estudo 2, §3.4): cada elo de uma cadeia vem ~30° depois do anterior."""
    return sin(f, amp, -atraso, base)


def planta(quadril, perna):
    """a raiz desce exatamente o que o pé de apoio subiria ao girar a perna (quadril*(1-cos)), e o pé fica no chão
    em todo o passo (a versão com abs(sin) afundava ou deixava o pé no ar 0,13–0,24)."""
    return f"(math.cos(math.sin({T}*360)*{perna})-1)*{quadril}"


def levanta(lado, altura):
    """o pé sobe na fase em que a perna volta para a frente (o ângulo da perna diminui) e fica no chão no apoio.
    perna_d: sin(t*360)*PERNA vai de +PERNA (atrás) a -PERNA (frente) entre 0,25 e 0,75 s -> sobe com -cos."""
    s = "-" if lado == "d" else ""
    return f"math.max(0, {s}math.cos({T}*360))*{altura}"


def quadros(pares):
    """quadros-chave {tempo: [x, y, z]} para as animações de evento (dor); interpolação linear."""
    return {f"{t:g}": v for t, v in pares}


def dor_basica(cabeca_base=(0, 0, 0), corpo_base=(0, 0, 0), pendentes=()):
    """Tranco de dor ao apanhar (1,25 s), medido no Cobblemon (estudo 3, §4: recoil): o corpo vai para trás 1 u e
    inclina 8° para trás em 0,1 s, a cabeça vai 12° para trás, os olhos fecham (pálpebras à frente) e tudo volta até
    0,5 s. As partes que pendem chegam depois (0,2 s). As bases repetem a pose fixa da espécie, para a cabeça não
    "pular" se o GeckoLib trocar (e não somar) o que o controlador de movimento faz no mesmo osso."""
    cx, cy, cz = cabeca_base
    bx, by, bz = corpo_base
    d = {
        "corpo": {"rotation": quadros([(0, [bx, by, bz]), (0.1, [bx - 8, by, bz]), (0.5, [bx, by, bz]), (1.25, [bx, by, bz])]),
                  "position": quadros([(0, [0, 0, 0]), (0.1, [0, 0, 1.0]), (0.5, [0, 0, 0]), (1.25, [0, 0, 0])])},
        "cabeca": {"rotation": quadros([(0, [cx, cy, cz]), (0.12, [cx - 12, cy, cz]), (0.55, [cx, cy, cz]), (1.25, [cx, cy, cz])])},
        "palpebras": {"position": quadros([(0, [0, 0, 0]), (0.05, [0, 0, -0.6]), (0.45, [0, 0, -0.6]), (0.5, [0, 0, 0]), (1.25, [0, 0, 0])])},
    }
    for osso, eixo, graus in pendentes:
        v = [0, 0, 0]
        v[eixo] = graus
        d[osso] = {"rotation": quadros([(0, [0, 0, 0]), (0.2, v), (0.6, [0, 0, 0]), (1.25, [0, 0, 0])])}
    return d


def gerar():
    # v2 (21/11, estudo 2 do Cobblemon): respira em 2 s dentro do laço de 4 s; mecha, topete, juba, cipó e flor
    # vêm DEPOIS do corpo (atraso de 30° por elo); no andar o pé sobe enquanto a perna volta para a frente.
    # A pose (contraposto, queixo, inclinação, asa fechada), o olhar por cima do ombro e a piscada ficam iguais.
    idle = {
        "corpo": {"position": [0, onda(180, 0.2), 0], "rotation": [onda(180, 0.5, 30), 0, sin(90, 1.0, 90, 2)]},
        "perna_e": {"rotation": [PASSO, 0, 0]},
        "pe_e": {"rotation": [-PASSO, 0, 0]},
        "cabeca": {"rotation": [onda(180, 1.5, 60, QUEIXO), olhar(16), onda(90, 1.5, 30, INCLINA)]},
        "palpebras": {"position": [0, 0, pisca(3.45, 3.75)]},
        "mecha_olho": {"rotation": [0, 0, onda(180, 1.5, 90)]},
        "mecha_olho2": {"rotation": [0, 0, onda(180, 2.5, 120)]},
        "cortina_d": {"rotation": [0, 0, onda(180, 1.5, 90)]},
        "cortina_e": {"rotation": [0, 0, onda(180, -1.5, 90)]},
        "topete": {"rotation": [onda(180, 2.0, 90), 0, onda(180, 1.5, 90)]},
        "topete_m": {"rotation": [onda(180, 2.0, 120), 0, 0]},
        "topete2": {"rotation": [0, 0, onda(180, 2.0, 120)]},
        "topete3": {"rotation": [0, 0, onda(180, 3.0, 150)]},
        "topete_e": {"rotation": [0, 0, onda(180, 2.5, 120)]},
        "juba": {"rotation": [onda(90, 1.2, 30), 0, onda(90, -1.0, 30)]},
        "juba2": {"rotation": [onda(90, 2.0, 60), 0, 0]},
        "mecha_e": {"rotation": [onda(180, 1.5, 90), 0, onda(90, 1.0, 45)]},
        "asa_d": {"rotation": [0, 0, onda(180, 1.0, 45, -5)]},
        "asa_e": {"rotation": [0, 0, onda(180, -1.0, 45)]},
        "cauda": {"rotation": [onda(90, 1.5, 30), onda(90, -4.0, 45), 0]},
        "barbela": {"rotation": [onda(180, 4.0, 120), 0, 0]},
        "cipo1": {"rotation": [onda(90, 1.5, 30), 0, onda(90, 1.5, 30)]},
        "cipo2": {"rotation": [onda(90, 2.0, 60), 0, 0]},
        "cipo3": {"rotation": [onda(90, 2.0, 90), 0, 0]},
        "flor": {"rotation": [onda(90, 5.0, 120), 0, onda(180, 2.5, 60)]},
        "esporos_brilho": {"position": [0, f"-math.mod({T}*3, 6)", 0]},
    }
    walk = {
        # a perna gira 22° em torno do quadril (9 px acima do tornozelo): o pé subiria 0,66 no extremo da passada;
        # a raiz desce o mesmo tanto e o pé de apoio fica plantado; o outro pé sobe enquanto volta para a frente
        "esporoco": {"position": [0, planta(9, 22), 0]},
        "perna_d": {"rotation": [sin(360, 22), 0, 0], "position": [0, levanta("d", 1.0), 0]},
        "perna_e": {"rotation": [sin(360, 22, 180), 0, 0], "position": [0, levanta("e", 1.0), 0]},
        "pe_d": {"rotation": [sin(360, -22), 0, 0]},
        "pe_e": {"rotation": [sin(360, -22, 180), 0, 0]},
        "corpo": {"position": [0, f"math.abs(math.sin({T}*360))*-0.3", 0],
                  "rotation": [1.5, sin(360, 3.0, 90), sin(360, 3.5)]},
        "cabeca": {"rotation": [onda(720, 2.0, 60, QUEIXO), sin(360, -3.0, 90), sin(360, -3.0, 0, INCLINA)]},
        "palpebras": {"position": [0, 0, 0]},
        "mecha_olho": {"rotation": [0, 0, onda(360, 2.0, 60)]},
        "mecha_olho2": {"rotation": [0, 0, onda(360, 3.5, 90)]},
        "cortina_d": {"rotation": [0, 0, onda(360, 2.5, 60)]},
        "cortina_e": {"rotation": [0, 0, onda(360, 2.5, 60)]},
        "topete": {"rotation": [onda(720, 3.0, 90), 0, 0]},
        "topete2": {"rotation": [0, 0, onda(360, 3.0, 90)]},
        "topete3": {"rotation": [0, 0, onda(360, 4.0, 120)]},
        "topete_e": {"rotation": [0, 0, onda(360, 4.0, 90)]},
        "juba": {"rotation": [onda(720, 2.5, 60), 0, onda(360, -2.0, 30)]},
        "juba2": {"rotation": [onda(720, 3.0, 90), 0, 0]},
        "mecha_e": {"rotation": [onda(720, 3.0, 90), 0, onda(360, -1.5, 60)]},
        "asa_d": {"rotation": [0, 0, onda(720, 2.0, 45)]},
        "asa_e": {"rotation": [0, 0, onda(720, -2.0, 45)]},
        "cauda": {"rotation": [onda(720, 2.0, 60), onda(360, -10.0, 60), 0]},
        "barbela": {"rotation": [onda(720, 8.0, 120), 0, 0]},
        "cipo1": {"rotation": [onda(720, 2.0, 60), 0, onda(360, 3.0, 30)]},
        "cipo2": {"rotation": [onda(720, 2.5, 90), 0, 0]},
        "cipo3": {"rotation": [onda(720, 2.5, 120), 0, 0]},
        "flor": {"rotation": [onda(720, 8.0, 150), 0, onda(360, 6.0, 90)]},
        "esporos_brilho": {"position": [0, f"-math.mod({T}*6, 6)", 0]},
    }
    # BRIGA (laço de 2 s, só na Rinha; estudo 3): ciclo de 2 s, mais amplitude, corpo +5° para o adversário; a pose
    # dela (contraposto, queixo, inclinação, asa fechada) continua.
    briga = {
        "corpo": {"position": [0, onda(180, 0.25), 0], "rotation": [onda(180, 1.0, 30, 5), 0, onda(180, 1.0, 60, 2)]},
        "perna_e": {"rotation": [PASSO, 0, 0]},
        "pe_e": {"rotation": [-PASSO, 0, 0]},
        "cabeca": {"rotation": [onda(180, 2.0, 60, QUEIXO - 4), 0, onda(180, 1.5, 30, INCLINA)]},
        "palpebras": {"position": [0, 0, pisca(1.6, 1.8)]},
        "mecha_olho": {"rotation": [0, 0, onda(180, 2.5, 90)]},
        "mecha_olho2": {"rotation": [0, 0, onda(180, 3.5, 120)]},
        "topete": {"rotation": [onda(180, 3.0, 90), 0, onda(180, 2.0, 90)]},
        "topete2": {"rotation": [0, 0, onda(180, 3.0, 120)]},
        "topete3": {"rotation": [0, 0, onda(180, 4.0, 150)]},
        "juba": {"rotation": [onda(180, 2.0, 30), 0, onda(180, -1.5, 30)]},
        "juba2": {"rotation": [onda(180, 3.0, 60), 0, 0]},
        "asa_d": {"rotation": [0, 0, onda(180, 1.5, 45, -5)]},
        "asa_e": {"rotation": [0, 0, onda(180, -1.5, 45)]},
        "cauda": {"rotation": [onda(180, 2.0, 30), onda(180, -6.0, 45), 0]},
        "barbela": {"rotation": [onda(180, 5.0, 120), 0, 0]},
        "cipo1": {"rotation": [onda(180, 2.0, 30), 0, onda(180, 2.0, 30)]},
        "cipo2": {"rotation": [onda(180, 3.0, 60), 0, 0]},
        "cipo3": {"rotation": [onda(180, 3.0, 90), 0, 0]},
        "flor": {"rotation": [onda(180, 6.0, 120), 0, onda(180, 3.0, 60)]},
        "esporos_brilho": {"position": [0, f"-math.mod({T}*3, 6)", 0]},
    }
    dor = dor_basica(cabeca_base=(QUEIXO, 0, INCLINA), corpo_base=(0, 0, 2),
                     pendentes=(("topete", 0, 8), ("juba", 0, 6), ("flor", 0, 12), ("barbela", 0, 10)))
    return {
        "format_version": "1.8.0",
        "animations": {
            f"animation.{ID}.idle": {"loop": True, "animation_length": 4.0, "bones": idle},
            f"animation.{ID}.walk": {"loop": True, "animation_length": 1.0, "bones": walk},
            f"animation.{ID}.briga": {"loop": True, "animation_length": 2.0, "bones": briga},
            f"animation.{ID}.dor": {"animation_length": 1.25, "bones": dor},
        },
    }


if __name__ == "__main__":
    SAIDA.parent.mkdir(parents=True, exist_ok=True)
    SAIDA.write_text(json.dumps(gerar(), indent="\t", ensure_ascii=False), encoding="utf-8")
    print("ok", SAIDA)
