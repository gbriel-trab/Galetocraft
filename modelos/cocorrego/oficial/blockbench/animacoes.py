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


def sin(f, amp, fase=0, base=0):
    s = f"math.sin({T}*{f}{'+' if fase >= 0 else '-'}{abs(fase)})*{amp}"
    return f"{base}+{s}" if base else s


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
    # v2 (21/11, estudo 2 do Cobblemon): respira em 2 s dentro do laço de 4 s, tudo que pende vem DEPOIS do corpo
    # (atraso de 30° por elo), e no andar o pé sobe enquanto a perna volta para a frente.
    idle = {
        "corpo": {"position": [0, onda(180, 0.2), 0], "rotation": [onda(180, 0.8, 30), 0, 0]},
        "cabeca": {"rotation": [onda(180, 1.5, 60), onda(90, 3.0), 0]},
        "crista": {"rotation": [onda(180, 3.0, 90), 0, 0]},
        "barbela": {"rotation": [onda(180, 4.0, 120), 0, 0]},
        "manga_d": {"rotation": [onda(180, 2.0, 45), 0, onda(180, 2.0, 45)]},
        "manga_e": {"rotation": [onda(180, 2.0, 45), 0, onda(180, -2.0, 45)]},
        "mao_d": {"rotation": [onda(180, 2.5, 75), 0, 0]},
        "mao_e": {"rotation": [onda(180, 2.5, 90), 0, 0]},
        "borla_d": {"rotation": [onda(180, 3.0, 75), 0, 0]},
        "borla_e": {"rotation": [onda(180, 3.0, 105), 0, 0]},
        "capuz": {"rotation": [onda(90, 1.5, 60), 0, 0]},
        # piscada de 0,2 s uma vez por ciclo (placas guardadas atrás da cara: ferramentas/adicionar_palpebras.py)
        "palpebras": {"position": [0, 0, pisca(3.5, 3.7)]},
    }
    walk = {
        # a perna gira em torno do quadril (5 px acima do apoio do pé): a raiz compensa e o pé de apoio fica plantado
        "cocorrego": {"position": [0, planta(5, 18), 0]},
        "perna_d": {"rotation": [sin(360, 18), 0, 0], "position": [0, levanta("d", 1.0), 0]},
        "perna_e": {"rotation": [sin(360, 18, 180), 0, 0], "position": [0, levanta("e", 1.0), 0]},
        "pe_d": {"rotation": [sin(360, -18), 0, 0]},
        "pe_e": {"rotation": [sin(360, -18, 180), 0, 0]},
        "corpo": {"position": [0, f"math.abs(math.sin({T}*360))*-0.4", 0],
                  "rotation": [2, sin(360, 3.0, 90), sin(360, 2.5)]},
        "cabeca": {"rotation": [onda(720, 2.0, 60), sin(360, -3.0, 90), onda(360, -2.5, 30)]},
        "crista": {"rotation": [onda(720, 5.0, 120), 0, 0]},
        "barbela": {"rotation": [onda(720, 8, 150), 0, 0]},
        "manga_d": {"rotation": [sin(360, -10, 0), 0, 0]},
        "manga_e": {"rotation": [sin(360, -10, 180), 0, 0]},
        "mao_d": {"rotation": [onda(360, -8, 50), 0, 0]},
        "mao_e": {"rotation": [onda(360, -8, 50 - 180), 0, 0]},
        "borla_d": {"rotation": [onda(720, 8, 90), 0, 0]},
        "borla_e": {"rotation": [onda(720, 8, 120), 0, 0]},
        "capuz": {"rotation": [onda(720, 4.0, 150), 0, 0]},
    }
    # BRIGA (laço de 2 s, só na Rinha; estudo 3): a parada de briga do Cobblemon tem ciclo de 2 s, mais amplitude e o
    # corpo inclinado para o adversário (+5° = para a frente); a cabeça compensa (−4°) para continuar olhando o alvo.
    briga = {
        "corpo": {"position": [0, onda(180, 0.3), 0], "rotation": [onda(180, 1.2, 30, 5), 0, 0]},
        "cabeca": {"rotation": [onda(180, 2.0, 60, -4), onda(180, 2.5, 90), 0]},
        "crista": {"rotation": [onda(180, 4.0, 90), 0, 0]},
        "barbela": {"rotation": [onda(180, 5.0, 120), 0, 0]},
        "manga_d": {"rotation": [onda(180, 3.0, 45), 0, onda(180, 3.0, 45)]},
        "manga_e": {"rotation": [onda(180, 3.0, 45), 0, onda(180, -3.0, 45)]},
        "mao_d": {"rotation": [onda(180, 3.5, 75), 0, 0]},
        "mao_e": {"rotation": [onda(180, 3.5, 90), 0, 0]},
        "borla_d": {"rotation": [onda(180, 4.0, 75), 0, 0]},
        "borla_e": {"rotation": [onda(180, 4.0, 105), 0, 0]},
        "capuz": {"rotation": [onda(180, 2.0, 60), 0, 0]},
        "palpebras": {"position": [0, 0, pisca(1.6, 1.8)]},
    }
    dor = dor_basica(pendentes=(("crista", 0, 8), ("barbela", 0, 10), ("capuz", 0, 6)))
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
