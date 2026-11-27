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


def pisca(t0, t1):
    """pálpebras para a frente (z −0,6) entre t0 e t1 (molde da Esporocó). Só com funções de math: no jogo
    (GeckoLib) a versão com "&&" e "? :" deixava a pálpebra SEMPRE fechada (teste no jogo de 20/11/2026)."""
    meio, meia = (t0 + t1) / 2, (t1 - t0) / 2
    return f"math.clamp(({meia:g} - math.abs({T} - {meio:g})) * 100, 0, 1) * -0.6"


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
    # v2 (21/11, estudo 2 do Cobblemon): respira em 2 s dentro do laço de 4 s; crista, juba, penas das asas e os 3
    # cordões da cauda vêm DEPOIS do corpo (atraso de 30° entre um e outro); no andar o pé sobe enquanto a perna
    # volta para a frente. O olhar por cima do ombro e o tremular da crista ficam.
    idle = {
        "corpo": {"position": [0, onda(180, 0.25), 0], "rotation": [onda(180, 0.6, 30), 0, 0]},
        "cabeca": {"rotation": [onda(180, 1.5, 60), olhar(14), onda(90, 1.2, 30)]},
        "crista": {"rotation": [onda(180, 3.0, 90), 0, onda(270, 2.0, 60)]},
        "juba": {"rotation": [onda(90, 1.5, 30), 0, onda(90, 1.0, 60)]},
        "asa_d": {"rotation": [0, 0, onda(180, 1.0, 45)]},
        "asa_e": {"rotation": [0, 0, onda(180, -1.0, 45)]},
        "asa_d_penas": {"rotation": [onda(180, 1.5, 75), 0, 0]},
        "asa_e_penas": {"rotation": [onda(180, 1.5, 75), 0, 0]},
        "cauda_0": {"rotation": [onda(90, 2.0, 30), 0, onda(90, 3.0, 60)]},
        "cauda_1": {"rotation": [onda(90, 2.0, 60), 0, onda(90, 3.0, 90)]},
        "cauda_2": {"rotation": [onda(90, 2.0, 90), 0, onda(90, 3.0, 120)]},
        # piscada de 0,2 s depois do olhar por cima do ombro (placas atrás da cara: ferramentas/adicionar_palpebras.py)
        "palpebras": {"position": [0, 0, pisca(3.5, 3.7)]},
    }
    walk = {
        # a perna gira em torno do quadril: a raiz desce o mesmo tanto que o pé subiria e o pé de apoio fica
        # plantado; o outro pé sobe enquanto volta para a frente
        ID: {"position": [0, planta(QUADRIL, PERNA), 0]},
        "perna_d": {"rotation": [sin(360, PERNA), 0, 0], "position": [0, levanta("d", 1.0), 0]},
        "perna_e": {"rotation": [sin(360, PERNA, 180), 0, 0], "position": [0, levanta("e", 1.0), 0]},
        "pe_d": {"rotation": [sin(360, -PERNA), 0, 0]},
        "pe_e": {"rotation": [sin(360, -PERNA, 180), 0, 0]},
        "corpo": {"position": [0, f"math.abs(math.sin({T}*360))*-0.3", 0],
                  "rotation": [2, sin(360, 3.0, 90), sin(360, 2.5)]},
        "cabeca": {"rotation": [onda(720, 2.0, 60), sin(360, -3.0, 90), sin(360, -2.0)]},
        "crista": {"rotation": [onda(720, 4.0, 120), 0, onda(360, 3.0, 60)]},
        "juba": {"rotation": [onda(720, 3.0, 90), 0, onda(360, -2.0, 30)]},
        "asa_d": {"rotation": [sin(360, -3.0), 0, onda(720, 1.5, 45)]},
        "asa_e": {"rotation": [sin(360, -3.0, 180), 0, onda(720, -1.5, 45)]},
        "asa_d_penas": {"rotation": [onda(720, 3.0, 90), 0, 0]},
        "asa_e_penas": {"rotation": [onda(720, 3.0, 90), 0, 0]},
        "cauda_0": {"rotation": [onda(720, 3.0, 60), 0, onda(360, 4.0, 60)]},
        "cauda_1": {"rotation": [onda(720, 3.0, 90), 0, onda(360, 4.0, 90)]},
        "cauda_2": {"rotation": [onda(720, 3.0, 120), 0, onda(360, 4.0, 120)]},
    }
    # BRIGA (laço de 2 s, só na Rinha; estudo 3): ciclo de 2 s, mais amplitude, corpo +5° para o adversário, crista
    # tremulando mais forte, asas um pouco abertas e as 3 caudas em onda.
    briga = {
        "corpo": {"position": [0, onda(180, 0.3), 0], "rotation": [onda(180, 1.2, 30, 5), 0, 0]},
        "cabeca": {"rotation": [onda(180, 2.0, 60, -4), onda(180, 2.5, 90), onda(180, 1.2, 30)]},
        "crista": {"rotation": [onda(180, 4.0, 90), 0, onda(540, 3.0, 60)]},
        "juba": {"rotation": [onda(180, 2.0, 30), 0, onda(180, 1.5, 60)]},
        "asa_d": {"rotation": [0, 0, onda(180, 2.0, 45, 4)]},
        "asa_e": {"rotation": [0, 0, onda(180, -2.0, 45, -4)]},
        "asa_d_penas": {"rotation": [onda(180, 2.5, 75), 0, 0]},
        "asa_e_penas": {"rotation": [onda(180, 2.5, 75), 0, 0]},
        "cauda_0": {"rotation": [onda(180, 3.0, 30), 0, onda(180, 4.0, 60)]},
        "cauda_1": {"rotation": [onda(180, 3.0, 60), 0, onda(180, 4.0, 90)]},
        "cauda_2": {"rotation": [onda(180, 3.0, 90), 0, onda(180, 4.0, 120)]},
        "palpebras": {"position": [0, 0, pisca(1.6, 1.8)]},
    }
    dor = dor_basica(pendentes=(("crista", 0, 10), ("juba", 0, 6), ("cauda_0", 0, 6), ("cauda_1", 0, 6), ("cauda_2", 0, 6)))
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
