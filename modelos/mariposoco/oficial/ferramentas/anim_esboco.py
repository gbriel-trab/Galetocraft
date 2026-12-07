"""Cocórvolt #006 v20 — poses do ESBOÇO (etapa 3, prova de dobra): idle (parado da ficha), briga (EM RINHA) e aberto
(a geometria, com a asa fechada escondida). Poses paradas; o tempo e as ondas entram na etapa 11.

Giros escritos na mão direita do sistema do modelo (x + = lado esquerdo do bicho, y para cima, z + = para trás) e
convertidos com os sinais medidos no Blockbench em 03/12 (os mesmos de V.SG em parte_tinta.js).

Uso: python -X utf8 anim_esboco.py   →   ../saida/mariposoco_pose_aprovada.animation.json (a pose em que a pintura
é projetada; as animações do jogo saem de animacoes.py)
"""
import json
from pathlib import Path

SG = (-1, 1, -1)
SAIDA = Path(__file__).resolve().parent.parent / "saida" / "mariposoco_pose_aprovada.animation.json"


def R(a=0.0, b=0.0, c=0.0):
    return [round(SG[0] * a, 2), round(SG[1] * b, 2), round(SG[2] * c, 2)]


ZERO = [0, 0, 0]
# pose da briga (6ª rodada do crítico, 03/12): medidas pelo chão (texel opaco mais baixo ≥ 0,5) e pelas fotos
# (rodada e7: −80° e 1,6 u acima, com a asa erguida de agora — a −70° a asa tapava 1/3 dos raios: 2 145 px)
# rodada c1 (04/12, cauda em LEQUE de 4 planos abertos ±15° e ±32°): a −80° um dos planos de baixo ficava de quina
# para o 3/4 de costas e pendurava fios até o chão; a −95° o leque abre limpo de costas e de frente mostra os ⚡
# (testados −65, −80 e −95: scratchpad c1/z5)
CAUDA_R, CAUDA_P = (15, -95, 0), [0, 1.6, 4]
# asa erguida (rodada e7, ~120 poses medidas, revisao/t_*): o BRAÇO quase em pé (77,5°: aberto 12,5° para fora),
# varrido 35° para trás; o meio sai a 75° por cima do ombro e a ponta sobe 80°, girada 30° no próprio eixo. Com o braço
# a 45° (a K, que curvava as pontas para o chapéu) as rêmiges, 21 u penduradas do braço, caíam em cima da cauda: na
# rinha 3/4 só 969 px dos raios à vista. Erguidas, elas apontam para FORA e para cima, como a ficha EM RINHA (a asa em
# cima, a cauda aberta embaixo com os 2 ⚡): 2 711 px de 3 026 possíveis. Em pé a 90° o braço sobe do ombro em |x| ~8,5,
# dentro da largura da juba (|x| 9,5, que encosta nos talismãs para não abrir fundo de costas): passava pela juba
# (varrido ≥ 35°) ou pela pena de fora da bochecha direita (≤ 40°) — medido com os pixels opacos dos planos (OPACO);
# aberto 12,5° ele passa por fora dos dois. Com o meio subindo e o braço a prumo, o meio atravessava a aba do chapéu
# (que na briga desce a y 34,8 atrás). Alto da asa y 48,9 (ápice 50,6). O giro da ponta mostra no perfil pontas de pena
# atrás da aba, não um fio de quina. As pontas não curvam para a cabeça: com primárias de 20 u, curvar passa do ápice
# ou atravessa a aba
# n9 (crítico n9d: a erguida RETA lia leque em pé; na ficha EM RINHA ela curva por cima do ombro para o chapéu): o meio
# 15° para dentro (75 → 60) e a mão 55° no mesmo sentido (−80 → −135; o sentido medido no mundo: mais negativo leva a
# ponta para a cabeça). A primária mais longa sai de |x| 27 e acaba em x 11,5, y 54 — 6 u acima do ápice (47,9), por
# cima da aba e inclinada para ela; CHECAR: nada cruza. Testados 60/−105, −115, −125, 50/−115, 55/−135 (revisao/w*_*)
ASA_D = [(0, 35, -77.5), (0, 0, 60), (30, 0, -135)]
ASA_E = [(0, -15, 10), (0, 0, 0), (0, 0, -10)]


def idle():
    b = {
        "asa_aberta_e": {"scale": ZERO}, "asa_aberta_d": {"scale": ZERO},
        # (sem giro no peito: com 4° a cabeça ia 1,2 u para trás e o bico ficava recuado demais — crítico 03/12)
        # olha 2,5° por baixo da aba: com o chapéu a 17,5°, a aba fica 15° na foto, como o perfil da ficha (com −6° a aba
        # ficava 4° e cobria o olho de perfil — crítico 03/12)
        "cabeca": {"rotation": R(-2.5)},
        "chapeu": {"rotation": R(0, 0, 2.5)},      # rolado para o lado direito do bicho (no máximo 2,5°: o olho manda)
        "talisma_e": {"rotation": R(-15, 0, -2.5)}, "talisma_d": {"rotation": R(-15, 0, -2.5)},   # a prumo
        "coxa_e": {"rotation": R(0, 0, 3)}, "coxa_d": {"rotation": R(0, 0, -3)},
        "pe_e": {"rotation": R(0, 0, -3)}, "pe_d": {"rotation": R(0, 0, 3)},
        "cauda": {"rotation": R(-4)},
    }
    return {"loop": True, "animation_length": 2.0, "bones": b}


def briga(desce):
    b = {
        "asa_fechada_e": {"scale": ZERO}, "asa_fechada_d": {"scale": ZERO},
        "mariposoco": {"position": [0, -desce, 0]},
        "corpo": {"rotation": R(-8)},              # inclina para a frente
        "cabeca": {"rotation": R(8)},              # a cara volta a olhar o adversário
        # talismãs: a prumo seria −25,5° (desfaz chapéu 17,5° + cabeça 8°). Com o braço da asa erguida em pé (rodada e7)
        # a placa direita jogada para trás (−55°, antes) ficava no caminho dele; a −10° as cobertas e as rêmiges da asa
        # (planos) ainda passavam por ela. A 0° ela pende para a frente, na frente do braço, sem tocar nada, e na foto da
        # rinha fica a prumo (rolada, lia placa torta). A esquerda fica jogada para trás pelo bote: pendendo para a frente,
        # ela fechava com a cabeça e a asa esticada um buraco de 1 522 px de fundo na rinha 3/4
        "talisma_e": {"rotation": R(-55)}, "talisma_d": {"rotation": R(0)},
        # cauda virada para o lado da asa erguida (o direito), de frente para a câmera da ficha EM RINHA, e baixada só
        # 15° no próprio plano (o giro em x não tira o plano do lugar): com 40° e 5 u para baixo ela descia 7,1 u
        # abaixo do chão (crítico 03/12, 5ª passada); o texel mais baixo fica em y 0,6
        "cauda": {"rotation": R(*CAUDA_R), "position": CAUDA_P},
        # asa direita erguida e varrida para trás (de perfil um plano de quina lia ANTENA acima do chapéu): ver ASA_D
        "asa_aberta_d": {"rotation": R(*ASA_D[0])}, "asa_aberta_d_meio": {"rotation": R(*ASA_D[1])},
        "asa_aberta_d_ponta": {"rotation": R(*ASA_D[2])},
        # asa esquerda esticada: a ponta segue a linha da asa (a ponta caída lia PÁ)
        "asa_aberta_e": {"rotation": R(*ASA_E[0])}, "asa_aberta_e_meio": {"rotation": R(*ASA_E[1])},
        "asa_aberta_e_ponta": {"rotation": R(*ASA_E[2])},
        # agachado, pernas bem abertas e dobradas, pés no chão (as pernas são filhas do corpo: rx 8 desfaz a inclinação)
        "coxa_e": {"rotation": R(8, 0, 60)}, "coxa_d": {"rotation": R(8, 0, -60)},
        "canela_e": {"rotation": R(0, 0, -20)}, "canela_d": {"rotation": R(0, 0, 20)},
        "pe_e": {"rotation": R(0, 0, -40)}, "pe_d": {"rotation": R(0, 0, 40)},
    }
    return {"loop": True, "animation_length": 2.0, "bones": b}


def aberto():
    return {"loop": True, "animation_length": 2.0,
            "bones": {"asa_fechada_e": {"scale": ZERO}, "asa_fechada_d": {"scale": ZERO}}}


if __name__ == "__main__":
    import sys
    # rodada do 9: 2,6 → 3,4. Depois da rodada das pernas (canela e pé maiores) o pé da briga ficava 0,8–0,9 u acima do
    # chão (CHECAR: pe_min 0,91); com as garras em plano o ponto mais baixo é a garra do meio, que agora toca o chão
    desce = float(sys.argv[1]) if len(sys.argv) > 1 else 3.4
    dados = {"format_version": "1.8.0", "animations": {
        "animation.mariposoco.idle": idle(),
        "animation.mariposoco.briga": briga(desce),
        "animation.mariposoco.aberto": aberto(),
    }}
    SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding="utf-8")
    print(SAIDA)
