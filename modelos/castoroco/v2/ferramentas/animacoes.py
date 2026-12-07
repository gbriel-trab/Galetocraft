"""Cocórvolt #006 v20 — ANIMAÇÕES (Etapa 11, depois do "Aprovado" do dono em 05/12/2026).

Gera ../saida/castoroco.animation.json com os 4 nomes que o mod toca (GaloEntity):
  animation.castoroco.idle  (4 s, laço)   parado da ficha: respira, olha em volta, pisca 2×, a asa fechada abre um pouco
  animation.castoroco.walk  (1 s, laço)   passo de ave com gingado, pé de apoio nivelado e no chão
  animation.castoroco.briga (2 s, laço)   a pose EM RINHA da ficha: asa direita erguida batendo, esquerda esticada
  animation.castoroco.dor   (1,25 s)      só a Rinha dispara (Rinha.java), por cima da briga: tranco, olhos fechados
  animation.castoroco.ataque           (1,25 s)  o GOLPE (pedido do dono, 05/12: "Quero o efeito de eletricidade saindo
                                                 do golpe dele"): carga, arco entre as asas e descarga no adversário
  animation.castoroco.ataque_investida (1,7 s)   o mesmo golpe na investida da Rinha, com a descarga na chegada (1,0 s)

As POSES são as aprovadas (anim_esboco.py, provas de dobra e rodadas do crítico); aqui entram só o tempo e as ondas.
A geometria aberta (T) não aparece em instante nenhum. A pintura não depende da animação (os pintores usam a geometria
em repouso), e a pose aprovada fica guardada em saida/castoroco_pose_aprovada.animation.json.

Giros escritos no sistema do modelo (a + = x do mundo, b, c) e convertidos com os sinais medidos (SG, os mesmos de
anim_esboco.py e de V.SG em parte_tinta.js). No sistema do modelo:
  - tronco/cabeça: a − inclina para a FRENTE; maxila: a − ABRE (ponta desce);
  - coxa e canela: a + leva o PÉ para a FRENTE;
  - asa fechada: c + ABRE a esquerda (x +), c − abre a direita.
Posições vão cruas (y + sobe).

Uso: python -I -X utf8 animacoes.py
"""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))   # com -I a pasta do script não entra no caminho
from anim_esboco import ASA_D, ASA_E, CAUDA_P, CAUDA_R, SG

SAIDA = Path(__file__).resolve().parent.parent / "saida" / "castoroco.animation.json"
T = "q.anim_time"
DESCE = 3.4          # briga: o corpo agachado (anim_esboco.py, rodada do 9)
PERNA = 14.0         # do pivô da coxa (y 14) ao chão: o quanto o corpo desce quando a perna de apoio gira


def sen(f, fase=0):
    return f"math.sin({T} * {f}{fase:+g})" if fase else f"math.sin({T} * {f})"


def cos(f, fase=0):
    return f"math.cos({T} * {f}{fase:+g})" if fase else f"math.cos({T} * {f})"


def janela(meio, meia):
    """1 entre meio − meia e meio + meia, 0 fora (sem ? : nem && — no jogo eles falham sem aviso)"""
    return f"math.clamp(({meia:g} - math.abs({T} - {meio:g})) * 100, 0, 1)"


def eixo(base, ondas, sg=1):
    """base + Σ k·função, com o sinal sg aplicado a tudo → número ou texto Molang"""
    base = round(sg * base, 3)
    if not ondas:
        return base
    s = f"{base:g}" if base else ""
    for k, fn in ondas:
        k = round(sg * k, 3)
        if not s:
            s = f"{k:g} * {fn}"
        else:
            s += f" + {k:g} * {fn}" if k >= 0 else f" - {-k:g} * {fn}"
    return s


def R(a=0.0, b=0.0, c=0.0, oa=(), ob=(), oc=()):
    """giro no sistema do modelo: bases a, b, c e ondas oa, ob, oc (listas de (coef, função))"""
    return [eixo(a, oa, SG[0]), eixo(b, ob, SG[1]), eixo(c, oc, SG[2])]


def P(x=0.0, y=0.0, z=0.0, ox=(), oy=(), oz=()):
    return [eixo(x, ox), eixo(y, oy), eixo(z, oz)]


UM, ZERO = [1, 1, 1], [0, 0, 0]
# o raio do golpe (parte_golpe.js) só aparece no ataque
# A asa aberta escondida fica JÁ na pose da briga: na troca entre parado e briga (e no fim do golpe, que volta ao
# parado) o GeckoLib passa de uma animação à outra em alguns tiques; com a aberta em 0° no parado, ela girava pela
# metade enquanto encolhia e fazia um V por cima do chapéu (05/12, teste no jogo). Agora só a escala muda.
FECHADA = {"asa_aberta_e": {"scale": ZERO, "rotation": R(*ASA_E[0])}, "asa_aberta_e_meio": {"rotation": R(*ASA_E[1])},
           "asa_aberta_e_ponta": {"rotation": R(*ASA_E[2])},
           "asa_aberta_d": {"scale": ZERO, "rotation": R(*ASA_D[0])}, "asa_aberta_d_meio": {"rotation": R(*ASA_D[1])},
           "asa_aberta_d_ponta": {"rotation": R(*ASA_D[2])},
           "asa_fechada_e": {"scale": UM}, "asa_fechada_d": {"scale": UM}, "golpe": {"scale": ZERO}}
ABERTA = {"asa_fechada_e": {"scale": ZERO}, "asa_fechada_d": {"scale": ZERO},
          "asa_aberta_e": {"scale": UM}, "asa_aberta_d": {"scale": UM}, "golpe": {"scale": ZERO}}


def palpebras(janelas):
    """piscada: a placa sai de dentro da quina 0,55 u para a frente e para fora (parte_cabeca.js) e cobre o olho"""
    soma = " + ".join(janelas)
    return {
        "palpebra_e": {"position": [f"{PALP_X} * ({soma})", 0, f"{PALP_Z} * ({soma})"]},
        "palpebra_d": {"position": [f"{-PALP_X} * ({soma})", 0, f"{PALP_Z} * ({soma})"]},
    }


# sinais da posição da pálpebra medidos no Blockbench (05/12): ver CHECAR_PALPEBRA na sessão
PALP_X, PALP_Z = 0.55, -0.55


def idle():
    b = dict(FECHADA)
    b.update({
        # respira 2× por laço; a cabeça desconta metade do giro do peito e olha ±5° uma vez por laço
        "peito": {"rotation": R(oa=[(1.0, sen(180))]), "position": P(oy=[(0.2, sen(180))])},
        "cabeca": {"rotation": R(-2.5, oa=[(-0.5, sen(180))], ob=[(5, sen(90))])},
        "chapeu": {"rotation": R(0, 0, 2.5)},
        # talismãs a prumo (−15, −2,5 da pose) e balançando atrás da cabeça
        "talisma_e": {"rotation": R(-15, 0, -2.5, oa=[(2, sen(180))], oc=[(-1.5, sen(90))])},
        "talisma_d": {"rotation": R(-15, 0, -2.5, oa=[(2, sen(180))], oc=[(-1.5, sen(90))])},
        # a asa fechada só ABRE (rente à coxa): 0 → 3° → 0, 2× por laço
        "asa_fechada_e": {"rotation": R(oc=[(1.5, "1"), (-1.5, cos(180))])},
        "asa_fechada_d": {"rotation": R(oc=[(-1.5, "1"), (1.5, cos(180))])},
        "cauda": {"rotation": R(-4, oa=[(3, sen(90))], ob=[(2, sen(90))])},
        # um estalo do bico (sobe 0,08 s, segura, fecha)
        "maxila": {"rotation": R(oa=[(-6, janela(3.0, 0.12))])},
        "coxa_e": {"rotation": R(0, 0, 3)}, "coxa_d": {"rotation": R(0, 0, -3)},
        "pe_e": {"rotation": R(0, 0, -3)}, "pe_d": {"rotation": R(0, 0, 3)},
    })
    b.update(palpebras([janela(1.2, 0.085), janela(3.45, 0.085)]))
    return {"loop": True, "animation_length": 4.0, "bones": b}


def walk():
    f = 360
    joelho_e, joelho_d = f"math.max(0, {cos(f)})", f"math.max(0, -{cos(f)})"
    b = dict(FECHADA)
    b.update({
        # o pé de apoio fica no chão: o corpo todo desce o que a perna girada subiria (2× por passo)
        "castoroco": {"position": P(oy=[(-PERNA, "1"), (PERNA, f"math.cos(18 * {sen(f)})")])},
        # perna ±18°; a que vai à frente sobe 0,5 e dobra o joelho; o pé fica nivelado
        "coxa_e": {"rotation": R(0, 0, 3, oa=[(18, sen(f))]), "position": P(oy=[(0.5, joelho_e)])},
        "coxa_d": {"rotation": R(0, 0, -3, oa=[(-18, sen(f))]), "position": P(oy=[(0.5, joelho_d)])},
        "canela_e": {"rotation": R(oa=[(-20, joelho_e)])},
        "canela_d": {"rotation": R(oa=[(-20, joelho_d)])},
        "pe_e": {"rotation": R(0, 0, -3, oa=[(-18, sen(f)), (20, joelho_e)])},
        "pe_d": {"rotation": R(0, 0, 3, oa=[(18, sen(f)), (20, joelho_d)])},
        # gingado de ave: o peito gira ±5° e tomba ±3° para a perna de apoio, e mergulha 2× por passo
        "peito": {"rotation": R(oa=[(-1.5, sen(2 * f))], ob=[(5, sen(f))], oc=[(3, sen(f))])},
        # a cabeça "bica" 2× por passo e desconta o giro do peito (continua olhando para a frente)
        "cabeca": {"rotation": R(-2.5, oa=[(-3, sen(2 * f))], ob=[(-4, sen(f))])},
        "chapeu": {"rotation": R(0, 0, 2.5)},
        "talisma_e": {"rotation": R(-15, 0, -2.5, oa=[(5, sen(2 * f, -60))], oc=[(-3, sen(f, -60))])},
        "talisma_d": {"rotation": R(-15, 0, -2.5, oa=[(5, sen(2 * f, -60))], oc=[(-3, sen(f, -60))])},
        "asa_fechada_e": {"rotation": R(oc=[(1, "1"), (-1, cos(2 * f))])},
        "asa_fechada_d": {"rotation": R(oc=[(-1, "1"), (1, cos(2 * f))])},
        "cauda": {"rotation": R(-4, oa=[(3, sen(2 * f, -60))], ob=[(-4, sen(f, -30))])},
    })
    return {"loop": True, "animation_length": 1.0, "bones": b}


def briga():
    f = 180   # 1 batida por laço de 2 s nas asas; o peito respira 2×
    b = dict(ABERTA)
    b.update({
        "castoroco": {"position": [0, -DESCE, 0]},
        "corpo": {"rotation": R(-8)},
        "peito": {"rotation": R(oa=[(1.5, sen(2 * f))])},
        "cabeca": {"rotation": R(8, oa=[(-1.5, sen(2 * f, -60))], ob=[(4, sen(f))])},
        "maxila": {"rotation": R(oa=[(-10, janela(1.0, 0.15))])},
        "talisma_e": {"rotation": R(-55, oa=[(4, sen(2 * f, -60))])},
        "talisma_d": {"rotation": R(0, oa=[(4, sen(2 * f, -60))])},
        "cauda": {"rotation": R(*CAUDA_R, oa=[(2, sen(f, -30))]), "position": CAUDA_P},
        # asa erguida: bate em corrente, cada elo 30° atrás do anterior
        "asa_aberta_d": {"rotation": R(*ASA_D[0], oc=[(4, sen(f))])},
        "asa_aberta_d_meio": {"rotation": R(*ASA_D[1], oc=[(5, sen(f, -30))])},
        "asa_aberta_d_ponta": {"rotation": R(*ASA_D[2], oc=[(6, sen(f, -60))])},
        # asa esticada: bate em corrente
        "asa_aberta_e": {"rotation": R(*ASA_E[0], oc=[(5, sen(f))])},
        "asa_aberta_e_meio": {"rotation": R(*ASA_E[1], oc=[(6, sen(f, -30))])},
        "asa_aberta_e_ponta": {"rotation": R(*ASA_E[2], oc=[(8, sen(f, -60))])},
        "coxa_e": {"rotation": R(8, 0, 60)}, "coxa_d": {"rotation": R(8, 0, -60)},
        "canela_e": {"rotation": R(0, 0, -20)}, "canela_d": {"rotation": R(0, 0, 20)},
        "pe_e": {"rotation": R(0, 0, -40)}, "pe_d": {"rotation": R(0, 0, 40)},
    })
    return {"loop": True, "animation_length": 2.0, "bones": b}


def dor():
    """Por cima da briga (controlador de ação): só os ossos daqui mudam, e os valores incluem a pose da briga."""
    def k(*pares):
        return {str(t): v for t, v in pares}
    fechado = [PALP_X, 0, PALP_Z]
    b = {
        "peito": {"rotation": k((0, R()), (0.1, R(8)), (0.45, R()), (1.25, R()))},
        "cabeca": {"rotation": k((0, R(8)), (0.12, R(19)), (0.55, R(8)), (1.25, R(8)))},
        "maxila": {"rotation": k((0, R()), (0.08, R(-10)), (0.4, R()), (1.25, R()))},
        "palpebra_e": {"position": k((0, ZERO), (0.05, fechado), (0.45, fechado), (0.5, ZERO), (1.25, ZERO))},
        "palpebra_d": {"position": k((0, ZERO), (0.05, [-PALP_X, 0, PALP_Z]), (0.45, [-PALP_X, 0, PALP_Z]),
                                     (0.5, ZERO), (1.25, ZERO))},
        "talisma_e": {"rotation": k((0, R(-55)), (0.15, R(-70)), (0.5, R(-50)), (0.8, R(-55)), (1.25, R(-55)))},
        "talisma_d": {"rotation": k((0, R()), (0.15, R(-15)), (0.5, R(5)), (0.8, R()), (1.25, R()))},
    }
    return {"animation_length": 1.25, "bones": b}


# ---- GOLPE ----
# O raio é feito de planos fixos medidos na pose da BRIGA (parte_golpe.js): o arco liga a ponta da asa erguida à da
# esticada, e a descarga sai da ponta da esticada. Por isso, enquanto o raio aparece, as asas, o peito, o corpo e a raiz
# ficam EXATAMENTE na pose da briga (sem onda); a carga (asas sobem e vão para trás) vem antes, o tranco depois.
# Pisca-pisca: o desenho A nas meias voltas positivas de cos(t·3600) e o B nas negativas (troca a cada 0,05 s).
# (05/12, jogo: com sen, o zero caía bem no tique (t = 0,05·n): quadro desenhado no começo do tique não mostrava raio
# nenhum — no teste da galeria a descarga sumia. Com cos, no tique vale ±1 e o zero fica no meio do tique)
PISCA_A = f"math.clamp(math.cos({T} * 3600) * 100, 0, 1)"
PISCA_B = f"math.clamp(-math.cos({T} * 3600) * 100, 0, 1)"


def aparece(ini, fim, cresce=0.06):
    """0 antes de ini, cresce até 1 em `cresce` s (a partir do pivô: o raio SAI da asa), some em fim"""
    return f"math.clamp(({T} - {ini:g}) * {1 / cresce:g}, 0, 1) * math.clamp(({fim:g} - {T}) * 100, 0, 1)"


def golpe(dur, t0):
    """t0 = começo da carga. Carga t0 → t0 + 0,25; arco t0 + 0,30 → t0 + 0,62; descarga t0 + 0,55 → t0 + 0,85"""
    def k(*pares):
        return {f"{t:g}": v for t, v in pares if t <= dur + 1e-9}
    ca, ar, de, fi = t0 + 0.25, t0 + 0.30, t0 + 0.55, t0 + 0.85
    b = dict(ABERTA)
    b.update({
        "castoroco": {"position": [0, -DESCE, 0]},
        "corpo": {"rotation": R(-8)},
        # na carga o peito vai para trás (o resto do corpo fica); volta à pose ANTES do arco
        "peito": {"rotation": k((0, R()), (t0, R()), (ca, R(4)), (ar, R()), (dur, R()))},
        # a cabeça sobe na carga e dá o bote para o adversário na descarga
        "cabeca": {"rotation": k((0, R(8)), (t0, R(8)), (ca, R(14)), (de, R(1)), (fi, R(3)), (dur, R(8)))},
        "maxila": {"rotation": k((0, R()), (de - 0.05, R()), (de, R(-12)), (fi - 0.05, R(-12)), (fi + 0.1, R()), (dur, R()))},
        "talisma_e": {"rotation": k((0, R(-55)), (t0, R(-55)), (de, R(-72)), (fi + 0.15, R(-48)), (dur, R(-55)))},
        "talisma_d": {"rotation": k((0, R()), (t0, R()), (de, R(-18)), (fi + 0.15, R(6)), (dur, R()))},
        "cauda": {"rotation": R(*CAUDA_R), "position": CAUDA_P},
        # asa erguida: sobe mais na carga; a esticada vai para trás e para cima; as duas voltam à pose no arco
        "asa_aberta_d": {"rotation": k((0, R(*ASA_D[0])), (t0, R(*ASA_D[0])), (ca, R(ASA_D[0][0], ASA_D[0][1], ASA_D[0][2] - 10)),
                                       (ar, R(*ASA_D[0])), (dur, R(*ASA_D[0])))},
        "asa_aberta_d_meio": {"rotation": R(*ASA_D[1])}, "asa_aberta_d_ponta": {"rotation": R(*ASA_D[2])},
        "asa_aberta_e": {"rotation": k((0, R(*ASA_E[0])), (t0, R(*ASA_E[0])), (ca, R(ASA_E[0][0], ASA_E[0][1] - 12.5, ASA_E[0][2] + 5)),
                                       (ar, R(*ASA_E[0])), (fi, R(*ASA_E[0])), (fi + 0.12, R(ASA_E[0][0], ASA_E[0][1] + 10, ASA_E[0][2] - 5)),
                                       (dur, R(*ASA_E[0])))},
        "asa_aberta_e_meio": {"rotation": R(*ASA_E[1])}, "asa_aberta_e_ponta": {"rotation": R(*ASA_E[2])},
        "coxa_e": {"rotation": R(8, 0, 60)}, "coxa_d": {"rotation": R(8, 0, -60)},
        "canela_e": {"rotation": R(0, 0, -20)}, "canela_d": {"rotation": R(0, 0, 20)},
        "pe_e": {"rotation": R(0, 0, -40)}, "pe_d": {"rotation": R(0, 0, 40)},
        "palpebra_e": {"position": ZERO}, "palpebra_d": {"position": ZERO},
        # o raio
        "golpe": {"scale": UM},
    })
    for v, pisca in (("a", PISCA_A), ("b", PISCA_B)):
        arco, desc = f"{aparece(ar, ar + 0.32)} * {pisca}", f"{aparece(de, fi)} * {pisca}"
        b[f"golpe_arco_{v}"] = {"scale": [arco, arco, arco]}
        b[f"golpe_desc_{v}"] = {"scale": [desc, desc, desc]}
    return {"animation_length": dur, "bones": b}


def completa(anim, base):
    """põe na animação os canais da base que ela não tem (o b.update de cada animação troca o osso inteiro: o parado
    perdia a escala 1 da asa fechada e a pose da aberta escondida)"""
    for osso, canais in base.items():
        destino = anim["bones"].setdefault(osso, {})
        for canal, valor in canais.items():
            destino.setdefault(canal, valor)
    return anim


if __name__ == "__main__":
    dados = {"format_version": "1.8.0", "animations": {
        "animation.castoroco.idle": completa(idle(), FECHADA),
        "animation.castoroco.walk": completa(walk(), FECHADA),
        "animation.castoroco.briga": briga(),
        "animation.castoroco.dor": dor(),
        "animation.castoroco.ataque": golpe(1.25, 0.0),
        "animation.castoroco.ataque_investida": golpe(1.7, 0.45),
    }}
    SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding="utf-8")
    print(SAIDA)
