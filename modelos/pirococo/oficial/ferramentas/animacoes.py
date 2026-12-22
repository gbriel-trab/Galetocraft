# Pirococó #001 v120 — ANIMAÇÕES (29/11 noite; o dono aprovou o modelo: "Está bom dessa forma, pode animar").
# Gera saida/pirococo.animation.json. A geometria fica ABERTA (asas em T, pernas retas); a POSE aprovada (asas fechadas
# em "C") entra em TODAS as animações, inclusive na dor (lição do Cocórion: senão a asa volta ao T no meio da Rinha).
# Nomes que o mod toca (GaloEntity): animation.pirococo.idle (4 s, laço), walk (1 s, laço), briga (2 s, laço da Rinha)
# e dor (1,25 s, disparada pelo servidor ao apanhar).
# Valores = DELTAS sobre o repouso, na convenção do arquivo (a mesma do G() dos scripts): asa z ±85 fecha (e +, d −),
# asa y −s·6 varre para trás, antebraço z s·10 fecha para dentro; cauda x + leva a gota para trás e para cima; coxa x +
# leva o pé para trás; corpo/peito/cabeça x + inclina para a frente.
# Uso: python -I -X utf8 ferramentas/animacoes.py
import json
from pathlib import Path

SAIDA = Path(__file__).resolve().parents[1] / 'saida' / 'pirococo.animation.json'
LADOS = ((-1, 'd'), (1, 'e'))
OMBRO, VARRE, ANTE = 85, 6, 10          # a pose aprovada (w15): ombro 85°, varrida 6°, antebraço 10° para dentro
CORDOES = (('m', 0), ('d', 60), ('e', 120))   # fase de cada cordão da cauda (não balançam juntos)


def sen(per, fase=0, amp=1.0):
    """onda: per em graus por segundo, fase em graus; vale ZERO em t = 0 (a pintura é feita no idle em t = 0 e o rosto
    é pintado pelo y do mundo: qualquer giro em t = 0 entortaria olho e viseira na textura)"""
    import math
    k = round(math.sin(math.radians(fase)), 4)
    return f'(math.sin(q.anim_time * {per} - {fase}) + {k}) * {round(amp, 3)}'


def abre(per, fase=0, amp=1.0):
    """onda que SÓ ABRE a asa (≤ 0, somada a z·s), zero em t = 0 — a asa fechada em "C" passa a 0 u da coxa: qualquer
    onda que fechasse atravessava (CHECAR_P, 29/11)"""
    import math
    k = round(amp * (1 - math.cos(math.radians(fase))) / 2, 4)
    return f'-({round(amp, 3)} * (1 - math.cos(q.anim_time * {per} - {fase})) / 2 - {k})'


def asas(onda_ombro='', onda_ante='', ombro=OMBRO, ante=ANTE, varre=VARRE):
    b = {}
    for s, l in LADOS:
        b[f'asa_{l}'] = {'rotation': [0, -s * varre, f'{s * ombro} + ({onda_ombro}) * {s}' if onda_ombro else s * ombro]}
        b[f'antebraco_{l}'] = {'rotation': [0, 0, f'{s * ante} + ({onda_ante}) * {s}' if onda_ante else s * ante]}
    return b


def penas(per, amp_v, amp_a, atraso=30, fase0=60, abre=0):
    """as 2 pontas da asa (pena 2 e 3) balançam atrasadas do antebraço, a de trás por último; abre: abertura fixa"""
    b = {}
    for s, l in LADOS:
        for k, n in enumerate((2, 3)):
            f = fase0 + atraso * k
            b[f'pena_{l}_{n}'] = {'rotation': [0, f'({sen(per, f, amp_v)}) * {-s}',
                                               f'({abre * (k + 1)} + {sen(per, f + 30, amp_a)}) * {-s}']}
    return b


def cauda(per, amp, ergue=0, lado=0.6):
    """3 cordões × 3 elos; cada elo 30° atrasado; ergue: inclinação fixa no elo de cima; lado: balanço lateral"""
    b = {'cauda': {'rotation': [ergue, 0, 0]}} if ergue else {}
    for n, f in CORDOES:
        for k in range(3):
            fase = f + 30 * k
            rx = sen(per, fase, amp * (0.5 if k == 0 else 1))
            rz = sen(per / 2, fase, amp * lado * (1 + 0.3 * k)) if k else 0
            b[f'cauda_{n}_{k}'] = {'rotation': [rx, 0, rz]}
    return b


def envelope(t0, meia):
    """1 em t0, cai a 0 em t0 ± meia (sacudida curta)"""
    return f'math.max(0, 1 - math.abs(q.anim_time - {t0}) / {meia})'


def cabeca_e_cabelo(b, per, nod, olha=0, fase=60):
    b['cabeca'] = {'rotation': [sen(per, fase, nod), sen(per / 2, 0, olha) if olha else 0, 0]}
    b['cabelo'] = {'rotation': [sen(per, fase + 60, nod * 0.8), 0, 0]}
    for s, l in LADOS:
        b[f'mecha_{l}'] = {'rotation': [0, 0, f'({sen(per, fase + 90, nod * 1.5)}) * {s}']}
    b['crista'] = {'rotation': [sen(per, fase + 45, nod * 1.6), 0, 0]}
    b['barbela'] = {'rotation': [abre(per, fase + 90, nod * 3), 0, 0]}   # (só balança para a FRENTE: para trás entrava no pescoço)


# BICO E PISCADA (DONO, 29/11 noite: "Quero bico abrindo e ele piscando") — peças novas no parte_cabeca: a maxila (osso
# "maxila", x + ABRE, medido: a frente desce) e as pálpebras escondidas dentro do rosto (osso "palpebra_e/d"; posição
# [s·0,5; 0; −0,5] traz a frente para diante do olho e o lado para fora — medido no mundo)
# (crítico an1: andando 0,5 a pálpebra sobrava 0,45 u para fora da cara = TÁBUA → 0,15: a face fica 0,1 u diante do rosto)
LID = 0.15


def piscadas(tempos, L, dur=0.17):
    b = {}
    for s, l in LADOS:
        kf = {'0': [0, 0, 0]}
        for t0 in tempos:
            kf[str(round(t0, 3))] = [0, 0, 0]
            kf[str(round(t0 + dur * 0.35, 3))] = [s * LID, 0, -LID]
            kf[str(round(t0 + dur * 0.65, 3))] = [s * LID, 0, -LID]
            kf[str(round(t0 + dur, 3))] = [0, 0, 0]
        kf[str(L)] = [0, 0, 0]
        b[f'palpebra_{l}'] = {'position': kf}
    return b


def pulso(t0, sobe, segura, desce, amp):
    """trapézio: 0 → amp em 'sobe' s a partir de t0, segura, volta a 0 em 'desce' s (o bico abre RÁPIDO e fecha; crítico
    an1: o bico entreaberto por 2 s com o fio vermelho lia 'boquinha aberta')"""
    t1 = round(t0 + sobe + segura + desce, 3)
    return (f'math.clamp(math.min((q.anim_time - {t0}) / {sobe}, ({t1} - q.anim_time) / {desce}), 0, 1) * {amp}')


def idle():
    sac = envelope(2.3, 0.35)   # sacudida das penas no meio do laço
    b = asas(f'{abre(180, 0, 2.4)} - {sac} * 3', f'{abre(180, 30, 3)} - math.abs(math.sin(q.anim_time * 1440)) * {sac} * 1.5')
    b.update(penas(180, 2, 1.5))
    b['peito'] = {'rotation': [sen(180, 0, 0.8), 0, 0]}
    b['pescoco'] = {'rotation': [f'-{sen(180, 30, 0.5)}', 0, 0]}
    cabeca_e_cabelo(b, 180, 1, olha=5)
    for s, l in LADOS:
        b[f'mao_{l}'] = {'rotation': [sen(180, 60, 1.5), 0, 0]}
    b.update(cauda(180, 3))
    b.update(piscadas([1.4, 3.5], 4))
    b['maxila'] = {'rotation': [pulso(2.3, 0.1, 0.1, 0.15, 8), 0, 0]}   # 1 estalo do bico junto da sacudida (crítico an1)
    b['leque_e'] = {'scale': [0, 0, 0]}   # o leque da briga fica recolhido
    return {'loop': True, 'animation_length': 4, 'bones': b}


def walk(desce=14.7):
    # (CHECAR_P: a coxa a ±18° entrava na asa fechada em "C" → andando, a asa fica um pouco aberta: ombro 83°, antebraço
    # 3°, ondas que só abrem; a raiz desce 14,7·(1 − cos θ): com 10 o pé de apoio subia 0,23 no meio do passo)
    b = asas(abre(720, 0, 3), abre(720, 30, 4), ombro=83, ante=3)
    b.update(penas(720, 3.5, 2, atraso=30, fase0=60))
    # pernas na raiz: coxas ±18° opostas, o pé compensa (sola nivelada) e a raiz desce o que o pé subiria
    for s, l in LADOS:
        sg = 1 if l == 'd' else -1
        b[f'coxa_{l}'] = {'rotation': [f'math.sin(q.anim_time * 360) * {18 * sg}', 0, 0]}
        b[f'pe_{l}'] = {'rotation': [f'-math.sin(q.anim_time * 360) * {18 * sg}', 0, 0]}
    b['pirococo'] = {'position': [0, f'-{desce} * (1 - math.cos(math.sin(q.anim_time * 360) * 18))', 0]}
    b['corpo'] = {'rotation': [2, 0, sen(360, 0, 2)], 'position': [0, f'math.abs(math.sin(q.anim_time * 360)) * 0.5', 0]}
    cabeca_e_cabelo(b, 720, 1.5)
    for s, l in LADOS:
        b[f'mao_{l}'] = {'rotation': [sen(720, 60, 3), 0, 0]}
    b.update(cauda(360, 3))
    # (crítico an1: piscar a cada laço de 1 s = TIQUE → andando não pisca)
    b['leque_e'] = {'scale': [0, 0, 0]}
    return {'loop': True, 'animation_length': 1, 'bones': b}


# ASA ERGUIDA (crítico an1: a ficha EM RINHA tem UMA asa erguida em leque e a outra fechada com a garra no peito; a 60°
# a quina da asa furava a ombreira) — no arquivo (x do lado e > 0), z + abaixa a asa: R(φ)(x, y) = (x cos φ + y sen φ,
# −x sen φ + y cos φ). Na pose "C" (85°) o pulso da asa cai EXATAMENTE no pivô da garra (mão no peito, osso do peito);
# erguendo a asa, a GARRA vai junto para o pulso (posição medida no Blockbench) e a OMBREIRA levanta k·Δ como uma placa
# articulada. A asa-capa tem o braço no bordo da frente: girando só em z ela ficava de FACA (palito de frente); com a
# torção x + o vermelho de cima vira para a frente e ela abre em LEQUE (com torção − ficava de faca no 3/4 — testes
# revisao/an2/pose_teste3..5)


P_ASA, P_OMB = (5.2, 38.5, -6), (7, 41, 5.6)   # pivôs do ombro e da ombreira (lado e, x do arquivo)


def segue_ombro(p, delta):
    """deslocamento (x do arquivo, lado e) de um osso de pivô p girado delta° em z em volta do pivô do ombro — a ombreira
    acompanha a asa como placa de armadura presa no braço"""
    import math
    dx, dy = p[0] - P_ASA[0], p[1] - P_ASA[1]
    c, n = math.cos(math.radians(delta)), math.sin(math.radians(delta))
    return [round(dx * c + dy * n - dx, 3), round(-dx * n + dy * c - dy, 3), 0]


def asa_erguida(l, s, ombro, ante, k_omb=0, varre=VARRE, mao_x=0, mao_z=0, mao_pos=None, omb_pos=None, torce=0,
                omb_segue=False, ante_x=0, omb_extra=0, ante_y=0):
    """ombro: número (a asa erguida fica PARADA no ombro — a batida vai no antebraço e nas penas, que não mexem no pulso);
    ante: expressão; devolve os ossos da asa, da garra e da ombreira. A garra vai para o PULSO (mao_pos, medido no
    Blockbench: o pulso da asa erguida − o da pose "C", no x do arquivo).
    omb_segue: a ombreira gira JUNTO com o ombro em volta do pivô do ombro (só vale com torce 0 e varre = VARRE: aí o giro
    relativo é z puro); ante_x: torção do antebraço (x), para o leque virar a face para a frente"""
    d = ombro - OMBRO
    if omb_segue:   # omb_extra: a ombreira sobe ainda mais que o braço (o antebraço erguido batia na aba)
        rot_o, pos_o = d - omb_extra, segue_ombro(P_OMB, d - omb_extra)
    else:
        rot_o, pos_o = round(d * k_omb, 2), list(omb_pos or [0, 0, 0])
    return {
        f'asa_{l}': {'rotation': [torce, -s * varre, ombro * s]},   # torce: x + deita o bordo da frente, o vermelho de cima vira para a frente
        f'antebraco_{l}': {'rotation': [ante_x, -s * ante_y, f'({ante}) * {s}']},   # ante_y +: o antebraço vai para TRÁS
        f'mao_{l}': {'rotation': [mao_x, 0, mao_z * s], 'position': [(mao_pos or [0, 0, 0])[0] * s, *(mao_pos or [0, 0, 0])[1:]]},
        f'arm_ombreira_{l}': {'rotation': [0, 0, rot_o * s], 'position': [pos_o[0] * s, *pos_o[1:]]},
    }


# a asa aberta da Rinha (revisao/an2/pose_teste7, t54): erguer o OMBRO não cabe na armadura — a peça do ombro (11 × 8
# × 12) atravessava a ombreira, a gola e a cara em TODAS as 36 combinações (ombro 5–25°, varrida 25–55°, torção 15–30°,
# ombreira girando 0,45–0,8; revisao/an2/pose_teste3..5); com o ombro quase fechado (82°, destorcido −8°) e o ANTEBRAÇO
# aberto até 20° abaixo da horizontal, nada atravessa (grade de 81, GRADE_CHECA) e a asa abre de lado em leque, as
# primárias na horizontal; a garra fica na dobra (MEDE_PULSO) e a batida só FECHA (−62 → −50: a −72 a ponta da asa
# entrava no cordão da cauda)
# an3 (crítico an2: de frente a asa era FACA na altura da barriga e no ângulo da ficha (d34) sumia atrás do corpo) → a
# OMBREIRA passa a GIRAR JUNTO com o ombro (placa presa no braço, em volta do pivô do ombro) e sobe 15° a mais: aí o ombro
# ergue a 45° sem atravessar; o antebraço sobe 30° acima da horizontal, TORCIDO 70° (o vermelho vira para a frente)
# an4 (crítico an3: "placa vermelha erguida", penas em LINHA = dedos para cima, garra pendurada embaixo, cara tapada no e34):
# - o antebraço sem avanço (ante_y 0: com −15 a placa ia para a frente da bochecha no e34);
# - LEQUE: as penas giram em y (no PLANO da placa; o 'abre' em z dobrava para fora do plano) em volta da própria RAIZ
#   (o pivô é o pulso e as penas ficam 7–12 u atrás dele: girando só no pivô elas se soltavam da placa) → posição de
#   compensação medida no Blockbench (COMPENSA, raiz parada a 0,01 u); medido no mundo: a ponta desce 1° por grau →
#   pena 2 a 30° (ponta na horizontal), pena 3 a 64° (30° abaixo);
# - GARRA no ALTO do Λ: com o vermelho de frente, o bordo do braço fica EMBAIXO da placa e a beira de trás sobe (a mão
#   da geometria, medido) → a garra vai para o canto de cima-fora da placa (o topo da dobra, na altura da cabeça), foice
#   para cima e para fora; ela é do osso do peito, então ACOMPANHA a batida do antebraço (posição medida em −75 e −67,
#   linear no meio);
# - balanço: antebraço 8° (só fechando) + penas ±4° no plano, com atraso (compensação linear medida em ±4°);
# - ombreira sem os 15° a mais (com o antebraço novo FURA 0 e o contato com o cabelo cai de 296 para 80 pontos)
# - an4b (o 3/4 do lado da asa, e34: com o antebraço a 30° a corda da placa subia INCLINADA PARA DENTRO — a placa ia para a
#   frente do pescoço e a garra encostava na bochecha) → antebraço só 10° acima da horizontal: a placa fica EM PÉ ao lado
#   da cabeça (beira de dentro em |x| 9 contra a cabeça ±3,5 e o cabelo ±7), a garra no canto de cima-fora (x −19, y 48)
#   e as penas a 20° / 50° (ponta da pena 2 a −10°, da pena 3 a −40°) — revisao/an2/pose_teste20.png
# - an6 (crítico an4/an5: com a torção +70 o BRAÇO ficava embaixo da placa e a garra na ponta = luva/mão apontando; a
#   ficha tem o braço EM CIMA e a face de DENTRO para a frente) → torção −90 no antebraço (medido: a beira de trás desce,
#   a normal vai para a frente = o Λ da ficha), antebraço 25° acima da horizontal e 30° para a FRENTE (para trás a asa
#   ficava atrás do corpo no ângulo da ficha, d34); a garra no PULSO, em cima do bordo; as 2 pontas aprovadas giram no
#   plano (−50° / −65°, em volta da raiz; a −75/−95 penduravam como 2 palitos) e continuam a diagonal do LEQUE novo (osso leque_e, parte_asas: 3 primárias
#   além da garra + cobertas douradas, escala 0 fora da briga — a opção C do crítico, o leque do Cocórak)
# - an7 (crítico an6: o leque ficava virado para TRÁS e para cima — de costas mostrava 3× a área do d34 — e lia
#   pincel/bandeira; as 2 pontas aprovadas giradas penduravam como TACO) → o antebraço torce −130 (o leque e a placa juntos
#   em volta da linha do braço: medido, a beira de trás desce 69° e a face de dentro olha para a frente, 19° para o lado do
#   d34) e vai só 20° para a frente (a 30° a face ficava de quina no e34); as 2 pontas aprovadas ficam com escala 0 SÓ na
#   briga (o leque tem as secundárias pintadas); garra no pulso
# - an8 (crítico an7: a beira de cima ficava RETA na altura do ombro = bandeira; garra a 0,66 H contra 0,84 da ficha) → o
#   OMBRO da asa SOBE 7 u e sai 2 u (posição no osso asa_e, a ombreira junto — com o ombro girando a 20–30° ele entrava
#   no cabelo; subindo pela posição nada atravessa, nem a gola) e o antebraço fica 45° acima da horizontal (pulso em y
#   44,4); torção −150 e sem avanço (a face de dentro olha para a frente: vê 0,95 de frente, 0,87 no d34 e 0,44 no e34 —
#   nada de quina); o arco da ficha vem do DESENHO do leque (parte_asas); a garra deitada 75° sobre o bordo no pulso (a 0°
#   ela ficava SOLTA acima da asa nas costas 3/4)
# - an9 (crítico an8: subindo 7 u a ombreira ia à altura do chifre e tapava o rosto no perfil; o leque solto lia ESPANADOR)
#   → o ombro sobe só 2 u; a asa aberta inteira passa a ser o PLANO do leque pintado pela projeção da ficha (leque_ficha.js)
# an12 (crítico an11: garra = plugue/pino; a curva da foice tem de olhar para o d34) → giro da mão (-90, -45, 60): a normal
# do arco da unha grande a 16° da câmera d34 (busca de 15 em 15°, unhas na frente do ouro; revisao/an2/garra_candidatas*.png)
ASA_RINHA = {'ombro': 65, 'ante': -90, 'varre': 6, 'torce': 0, 'k': 0, 'mx': -75, 'my': 0, 'mz': 30, 'mao_escala': 1.6, 'mp': [29.3, 17.22, -0.95],   # an12: o ouro da garra no CENTRO da mão dourada da ficha (projeção pelo olho), 1,2 u na frente (GARRA_CALC)
             'segue': False, 'omb_extra': 0, 'ante_x': -150, 'ante_y': 0, 'pos': [2, 2, 0],
             # an12 (crítico an11: a ombreira girando com o ombro ia ENCOSTAR NO BICO no d34 — 'mordendo uma caixa'; ela seguia o
             # ombro porque a peça do ombro furava a aba, e na briga essa peça agora recolhe) → a ombreira fica no PARADO
             'omb_parado': True, 'omb_desce': 1.5, 'pescoco': -6, 'cabeca': -8}
GARRA_BATE = [1.12, -2.72, 1.54]   # o mesmo ponto do leque na batida (medido em t 0,5, GARRA_CALC)


def briga(bate=8):
    # PARADA DE BRIGA = o quadro EM RINHA da ficha (crítico an1): UMA asa ERGUIDA em leque (a esquerda, o lado que a ficha
    # mostra) com a garra no alto da dobra, a outra FECHADA em "C" com a garra no peito; corpo para a frente, cauda
    # pendurada, 1 grito por laço
    b = asas(abre(360, 0, 2), abre(360, 30, 2))
    for k in ('asa_e', 'antebraco_e'):
        b.pop(k)
    w = '(1 - math.cos(q.anim_time * 360)) / 2'     # 0 → 1 → 0: a batida do antebraço (só fecha)
    b.update(asa_erguida('e', 1, ASA_RINHA['ombro'], f"{ASA_RINHA['ante']} + {bate} * {w}",
                         k_omb=ASA_RINHA['k'], varre=ASA_RINHA['varre'], torce=ASA_RINHA['torce'],
                         omb_segue=ASA_RINHA['segue'], ante_x=ASA_RINHA['ante_x'], omb_extra=ASA_RINHA['omb_extra'],
                         ante_y=ASA_RINHA['ante_y']))
    pos = ASA_RINHA.get('pos', [0, 0, 0])            # o ombro sobe (posição): a asa e a ombreira juntas
    b['asa_e']['position'] = pos
    if ASA_RINHA.get('omb_parado'):
        # an12: a ombreira fica no parado, só 1 u mais baixa (o ombro de baixo dela recolhe na briga) — com o queixo erguido
        # (pescoço −6, cabeça −8) a ponta do bico fica ~0,06 H acima do topo dela no d34, como na ficha
        b['arm_ombreira_e'] = {'position': [0, -ASA_RINHA.get('omb_desce', 0), 0]}
    else:
        po = b['arm_ombreira_e']['position']
        b['arm_ombreira_e']['position'] = [round(po[0] + pos[0], 3), round(po[1] + pos[1], 3), round(po[2] + pos[2], 3)]
    mp, gb = ASA_RINHA['mp'], GARRA_BATE
    b['mao_e'] = {'rotation': [ASA_RINHA['mx'], ASA_RINHA.get('my', 0), f"{ASA_RINHA['mz']} + {bate} * {w}"],
                  'position': [f'{mp[k]} + {gb[k]} * {w}' for k in range(3)]}
    # an13 (crítico an12: unhas com metade do tamanho da ficha; no e34 lia tomada) → 1,6× só na briga, curva a ≤ 50° do d34 e do e34
    e = ASA_RINHA.get('mao_escala', 1)
    if e != 1:
        b['mao_e']['scale'] = [e, e, e]
    b.update(penas(360, 5, 4, atraso=20, fase0=50, abre=4))
    for nome in ('pena_e_2', 'pena_e_3'):
        b[nome] = {'scale': [0, 0, 0]}   # as pontas aprovadas recolhem: o leque traz as secundárias pintadas
    # an11 (crítico an10: a peça do ombro aparecia como TRIÂNGULO ROSA debaixo da ombreira) → no osso próprio, recolhe só na briga
    b['asa_e_ombro_b'] = {'scale': [0, 0, 0]}
    # an12 (crítico an11: a placa do antebraço lia TÁBUA clara na raiz, no perfil e nas costas 3/4) → recolhe só na briga
    b['asa_e_meio_b'] = {'scale': [0, 0, 0]}
    # o leque abre e fecha 2,5° no plano, atrasado da batida (as penas vivas; o pulso fica)
    b['leque_e'] = {'rotation': [0, f'math.sin(q.anim_time * 360 - 60) * 2.5', 0], 'scale': [1, 1, 1]}
    for n in ('pena_d_2', 'pena_d_3'):   # a asa fechada não abre as penas (a garra fica no peito)
        b[n]['rotation'][2] = f"({b[n]['rotation'][2]}) * 0.3"
    b['corpo'] = {'rotation': [f'6 + {sen(360, 0, 1)}', 0, 0]}
    b['pescoco'] = {'rotation': [ASA_RINHA.get('pescoco', -2), 0, 0]}   # an12: queixo erguido (o bico longe da ombreira)
    cabeca_e_cabelo(b, 360, 2, fase=30)
    b['cabeca']['rotation'][0] = f"{ASA_RINHA.get('cabeca', -4)} + {sen(360, 30, 2)}"
    b['mao_d'] = {'rotation': [sen(360, 40, 3), 0, 0]}   # (CHECAR_P: com −10° a garra entrava no peito e na gola)
    b.update(cauda(360, 4, ergue=5))
    # o grito de briga: 1 por laço, rápido, segura e fecha (crítico an1); sem piscar no olhar fixo da Rinha
    b['maxila'] = {'rotation': [pulso(0.5, 0.08, 0.35, 0.15, 24), 0, 0]}
    return {'loop': True, 'animation_length': 2, 'bones': b}


def dor():
    L = 1.25

    def kf(v0, v1):
        return {'0': v0, '0.15': v1, '0.6': v0, str(L): v0}
    b = {}
    for s, l in LADOS:
        b[f'asa_{l}'] = {'rotation': kf([0, -s * VARRE, s * OMBRO], [0, -s * VARRE, s * (OMBRO - 8)])}
        b[f'antebraco_{l}'] = {'rotation': kf([0, 0, s * ANTE], [0, 0, s * (ANTE + 6)])}
        for k, n in enumerate((2, 3)):
            b[f'pena_{l}_{n}'] = {'rotation': kf([0, 0, 0], [0, -s * 4 * (k + 1), -s * (4 + 2 * k)])}
    b['corpo'] = {'rotation': kf([0, 0, 0], [-8, 0, 0]), 'position': kf([0, 0, 0], [0, 0, 1])}
    b['cabeca'] = {'rotation': kf([0, 0, 0], [-12, 0, 0])}
    b['crista'] = {'rotation': kf([0, 0, 0], [8, 0, 0])}
    # balanço = o ângulo no MUNDO (a gravidade desconta corpo + cabeça + maxila): 6° para a FRENTE do prumo e 0,5 u à frente
    # (o corpo vai 8° para trás e a barbela no prumo entrava no pescoço, CHECAR_P2 30)
    b['barbela'] = {'rotation': kf([0, 0, 0], [-6, 0, 0]), 'position': kf([0, 0, 0], [0, 0, -0.5])}
    for n, _ in CORDOES:
        b[f'cauda_{n}_0'] = {'rotation': kf([0, 0, 0], [-10, 0, 0])}
    b['maxila'] = {'rotation': kf([0, 0, 0], [10, 0, 0])}   # (crítico an2: a 16° as quinas da boca viravam 2 pontos pretos de frente; os aprovados abrem 10°)
    for s, l in LADOS:
        b[f'palpebra_{l}'] = {'position': {'0': [0, 0, 0], '0.06': [s * LID, 0, -LID], '0.6': [s * LID, 0, -LID],
                                           '0.68': [0, 0, 0], str(L): [0, 0, 0]}}
    b['leque_e'] = {'scale': [0, 0, 0]}
    return {'loop': False, 'animation_length': L, 'bones': b}


def barbela_na_gravidade(anim):
    """a barbela pende da MAXILA: quando o bico abre ela giraria para trás, para dentro do pescoço (CHECAR_P2) → o osso
    dela desconta o giro da maxila e fica pendurada (gravidade); com keyframes, o desconto vai por keyframe"""
    # (crítico an1: só a maxila descontada não basta — na dor corpo −8, cabeça −12 e a barbela ia a −32° do prumo e saía
    # pela boca aberta = LÍNGUA DE FORA) → a barbela desconta a CADEIA INTEIRA (corpo + peito + pescoço + cabeça + maxila,
    # todos x + = frente desce) e fica no prumo do mundo; o que sobra é só o balanço próprio (≤ 6°)
    b = anim['bones']
    cadeia = [n for n in ('corpo', 'peito', 'pescoco', 'cabeca', 'maxila') if n in b and 'rotation' in b[n]]
    bb = b.setdefault('barbela', {'rotation': [0, 0, 0]})
    br = bb['rotation']
    rots = [b[n]['rotation'] for n in cadeia]
    if any(isinstance(r, dict) for r in rots + [br]):   # keyframes (dor): todos com as mesmas chaves
        chaves = next(r for r in rots + [br] if isinstance(r, dict)).keys()
        val = lambda r, k: (r[k] if isinstance(r, dict) else r)[0]
        bb['rotation'] = {k: [round(val(br, k) - sum(val(r, k) for r in rots), 3), 0, 0] for k in chaves}
    else:
        soma = ' + '.join(f'({r[0]})' for r in rots) or '0'
        bb['rotation'] = [f'({br[0]}) - ({soma})', br[1], br[2]]
    return anim


if __name__ == '__main__':
    import os
    cfg = json.loads(os.environ.get('ANIM_CFG', '{}'))
    an = {'format_version': '1.8.0', 'animations': {
        'animation.pirococo.idle': barbela_na_gravidade(idle()),
        'animation.pirococo.walk': barbela_na_gravidade(walk(cfg.get('desce', 14.7))),
        'animation.pirococo.briga': barbela_na_gravidade(briga(cfg.get('bate', 8))),
        'animation.pirococo.dor': barbela_na_gravidade(dor()),
    }}
    SAIDA.write_text(json.dumps(an, indent=2, ensure_ascii=False), encoding='utf-8')
    print('gravado', SAIDA)
