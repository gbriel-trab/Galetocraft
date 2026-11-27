# Cocórion #005 v80 — ANIMAÇÕES (27/11). Gera saida/cocorion.animation.json. A geometria fica ABERTA (braços em T,
# pernas retas); a POSE da ficha vem daqui, e TODAS as animações partem dela (inclusive a dor, que não repete: senão o
# braço volta ao T no meio da Rinha).
# Nomes que o mod toca: animation.cocorion.idle (4 s), walk (1 s), briga (2 s, laço da Rinha), dor (1,25 s).
# Sinais MEDIDOS no mundo (Blockbench, 27/11):
# - corpo/peito/cabeça: x + inclina para a FRENTE; cauda: x + SOBE;
# - ombro: z (lado: direito −, esquerdo +) baixa o braço a partir do T; y = s·θ leva o braço para a FRENTE (s = −1 dir.);
# - canela: z para FORA = −s·θ (direito +); coxa e canela: x + leva o PÉ PARA TRÁS (medido: o contrário do que diz o
#   manual; o tronco, acima do pivô, inclina para a frente com x +);
# - pálpebras: posição z −0,5 fecha o olho (a placa sai de dentro da testa); maxila: x + abre.
# Uso: python -I -X utf8 animacoes.py
import json
from pathlib import Path

SAIDA = Path(__file__).resolve().parents[1] / 'saida' / 'cocorion.animation.json'

# POSE da ficha: o braço desce 54° da vertical até o cotovelo (ombro gira 36° para baixo a partir do T) e o antebraço
# fica na vertical (cotovelo mais 54°); a mão curva as garras para dentro. A canela abre 10° para fora (pé em |x| ~7) e
# o pé volta 10° (sola no chão) e vira 12° para fora.
# (conferência 27/11: com a mão curvada 8° as garras entravam na coxa no idle e no andar → 3°)
# (dono, 27/11: "o braço precisa ser animado, a posição parado dele está estranho") — 4 poses testadas lado a lado
# (revisao/_poses.png): a antiga (ombro 36, antebraço em pé, sem frente) abria os braços duros como um GORILA; a B
# fecha o cotovelo (ombro 48), dobra o antebraço 14° à frente e o punho fica ao lado do quadril com as lâminas abrindo
# em foice, como a ficha de frente. C e D punham a mão na frente da coxa.
POSE = {'ombro': 48, 'cotovelo': 34, 'mao': 8, 'canela': 10, 'pe_z': 10, 'pe_y': 12, 'frente': 10, 'cot_frente': 14}
import os as _os, json as _json
if _os.environ.get('POSE_TESTE'):
    POSE.update(_json.loads(_os.environ['POSE_TESTE']))
LADOS = ((-1, 'd'), (1, 'e'))


def num(v):
    return round(v, 3) if isinstance(v, float) else v


def expr(base, onda=None):
    """base (número) + onda (texto molang) → número ou texto"""
    if not onda:
        return num(base)
    return f'{num(base)} + {onda}' if base else onda


def braco(s, ombro_baixa, ombro_frente=None, cotovelo=None, mao=None, onda_ombro=None, onda_cot=None, onda_frente=None,
          cot_frente=None, onda_mao=None, onda_cot_frente=None):
    """rotação dos 3 ossos do braço de um lado; ângulos 'para baixo' positivos (o lado decide o sinal)"""
    cot = POSE['cotovelo'] if cotovelo is None else cotovelo
    m = POSE['mao'] if mao is None else mao
    ombro_frente = POSE['frente'] if ombro_frente is None else ombro_frente
    cot_frente = POSE['cot_frente'] if cot_frente is None else cot_frente
    sz = 1 if s > 0 else -1
    l = 'd' if s < 0 else 'e'

    def z(base, onda):
        e = expr(base, onda)
        if isinstance(e, str):
            return e if sz > 0 else f'-({e})'
        return sz * e

    y = expr(s * ombro_frente, onda_frente)
    return {
        f'ombro_{l}': {'rotation': [0, y, z(ombro_baixa, onda_ombro)]},
        f'cotovelo_{l}': {'rotation': [0, expr(s * cot_frente, onda_cot_frente), z(cot, onda_cot)]},
        f'mao_{l}': {'rotation': [0, 0, z(m, onda_mao)]},
    }


def pernas(extra=None, abre_coxa=0):
    ossos = {}
    for s, l in LADOS:
        ossos[f'canela_{l}'] = {'rotation': [0, 0, -s * POSE['canela']]}
        ossos[f'pe_{l}'] = {'rotation': [0, s * POSE['pe_y'], s * POSE['pe_z']]}
        if abre_coxa:
            ossos[f'coxa_{l}'] = {'rotation': [0, 0, -s * abre_coxa]}
            ossos[f'pe_{l}']['rotation'][2] = s * (POSE['pe_z'] + abre_coxa)
    for k, v in (extra or {}).items():
        ossos.setdefault(k, {}).update(v)
    return ossos


def idle():
    t = 'q.anim_time'
    b = {
        'corpo': {'rotation': [f'math.sin({t} * 180) * 0.8', 0, 0],
                  'position': [0, f'math.sin({t} * 180 - 30) * 0.2', 0]},
        'peito': {'rotation': [f'math.sin({t} * 180 - 20) * 0.6', 0, 0]},
        'cabeca': {'rotation': [f'math.sin({t} * 180 - 60) * 1.5', f'math.sin({t} * 90) * 5', 0]},
        'crista': {'rotation': [f'math.sin({t} * 180 - 90) * 2', 0, f'math.sin({t} * 90 - 40) * 1.5']},
        'palpebras': {'position': {'0.0': [0, 0, 0], '1.75': [0, 0, 0], '1.8333': [0, 0, -0.5], '1.9167': [0, 0, -0.5],
                                   '2.0': [0, 0, 0], '4.0': [0, 0, 0]}},
        # barbelas (27/11): balançam com atraso depois da cabeça
        'barbelas': {'rotation': [f'math.sin({t} * 180 - 120) * 4', 0, f'math.sin({t} * 90 - 80) * 3']},
        'cauda': {'rotation': [f'math.sin({t} * 90) * 2', f'math.sin({t} * 90) * 3', 0]},
        'cauda2': {'rotation': [f'math.sin({t} * 90 - 30) * 3', f'math.sin({t} * 90 - 30) * 4', 0]},
        'faixa_ponta_d': {'rotation': [f'math.sin({t} * 90 - 20) * 3', 0, 0]},
        'faixa_ponta_e': {'rotation': [f'math.sin({t} * 90 - 50) * 3', 0, 0]},
    }
    # BRAÇO VIVO (dono: "muito estático"): respira junto com o peito (o ombro sobe e desce 2,5° com atraso), balança à
    # frente e atrás devagar (1 ciclo em 4 s), o cotovelo segue com atraso (corrente), as garras abrem e fecham de leve e
    # UMA VEZ por ciclo o punho aperta (o espadachim testando as garras); as lâminas vêm atrás com mais atraso
    # (conferência: o aperto de 16° levava as garras para dentro da coxa → 8°, e no aperto o braço ABRE 4° — o flexionar
    # de quem testa a garra)
    for s, l in LADOS:
        aperto = f'math.pow(math.max(0, math.sin({t} * 90 - {200 if s < 0 else 150})), 6)'
        b.update(braco(s, POSE['ombro'],
                       onda_ombro=f'math.sin({t} * 180 - 45) * 2.5 - {aperto} * 7',
                       onda_frente=f'{s} * math.sin({t} * 90 - 20) * 3',
                       onda_cot=f'math.sin({t} * 180 - 80) * 3',
                       onda_cot_frente=f'{s} * math.sin({t} * 90 - 60) * 4',
                       onda_mao=f'math.sin({t} * 180 - 110) * 3 + {aperto} * 6'))
        b[f'laminas_{l}'] = {'rotation': [f'math.sin({t} * 180 - 130) * 4', f'math.sin({t} * 90 - 90) * 3', 0]}
    # peso de um pé para o outro: o tronco rola 1,2° e a cabeça compensa
    b['corpo']['rotation'][2] = f'math.sin({t} * 90) * 1.2'
    b['cabeca']['rotation'][2] = f'-math.sin({t} * 90 - 30) * 1.2'
    b['cabeca']['rotation'][1] = f'math.sin({t} * 90) * 8'
    b.update(pernas())
    return {'loop': True, 'animation_length': 4, 'bones': b}


Q = {'a0': -0.412, 'a1': 0.455, 'b1': 0.141, 'a2': -0.073, 'b2': -0.13, 'a3': 0.064, 'b3': 0.011}
QUEDA_ANDAR = (f"{Q['a0']} + {Q['a1']} * math.cos(q.anim_time * 720) + {Q['b1']} * math.sin(q.anim_time * 720)"
               f" + {Q['a2']} * math.cos(q.anim_time * 1440) + {Q['b2']} * math.sin(q.anim_time * 1440)"
               f" + {Q['a3']} * math.cos(q.anim_time * 2160) + {Q['b3']} * math.sin(q.anim_time * 2160)")


def walk():
    t = 'q.anim_time'
    b = {
        # (conferência: nos extremos do passo os 2 pés subiam 0,7 — o arco da perna; agora o corpo todo DESCE nos
        # extremos (apoio duplo) e sobe na passagem, como um andar de verdade)
        # o corpo DESCE o quanto o pé de apoio subiria (arco da perna + abertura da canela + pé virado): curva MEDIDA no
        # Blockbench sem a descida (48 amostras) e ajustada por Fourier, 3 harmônicos do meio passo (erro máx. 0,08 u).
        # (1,36·sen² — a conta da perna reta — deixava o pé afundar 0,5 u: a canela aberta tira o giro do plano)
        'cocorion': {'position': [0, QUEDA_ANDAR, 0]},
        'corpo': {'rotation': [2, f'math.sin({t} * 360) * 3', 0]},
        'cabeca': {'rotation': [f'-2 + math.sin({t} * 720 - 40) * 2', f'-math.sin({t} * 360) * 2', 0]},
        'crista': {'rotation': [f'math.sin({t} * 720 - 90) * 3', 0, 0]},
        'barbelas': {'rotation': [f'math.sin({t} * 720 - 100) * 9', 0, f'math.sin({t} * 360 - 60) * 5']},
        'cauda': {'rotation': [f'math.sin({t} * 720) * 2', f'math.sin({t} * 360) * 4', 0]},
        'cauda2': {'rotation': [f'math.sin({t} * 720 - 40) * 3', f'math.sin({t} * 360 - 40) * 5', 0]},
        'faixa_ponta_d': {'rotation': [f'math.sin({t} * 720 - 30) * 8', 0, 0]},
        'faixa_ponta_e': {'rotation': [f'math.sin({t} * 720 - 60) * 8', 0, 0]},
    }
    for s, l in LADOS:
        # braço balança ao contrário da perna do mesmo lado: perna direita à frente quando sen < 0 (coxa x −) → braço
        # direito para trás (y +); (conferência: com y = sen·12 o braço ia junto com a perna do mesmo lado)
        # (braço vivo, 27/11) o cotovelo dobra mais quando o braço vai à frente e as lâminas chicoteiam atrás
        # (conferência: ±14 sobre a pose de 10° à frente enfiava a ombreira no peito → ±9)
        b.update(braco(s, POSE['ombro'], ombro_frente=4, onda_frente=f'-math.sin({t} * 360) * 9',
                       onda_cot_frente=f'{s} * math.max(0, {-s} * math.sin({t} * 360 - 30)) * 14',
                       onda_ombro=f'math.sin({t} * 720 - 40) * 2', onda_mao=f'math.sin({t} * 360 - 80) * 4'))
        b[f'laminas_{l}'] = {'rotation': [f'math.sin({t} * 720 - 90) * 4', f'-math.sin({t} * 360 - 70) * 6', 0]}
    # passo: a coxa vai e volta 22°; na volta para a FRENTE (balanço) a canela dobra para trás — o pé sobe por trás — e o
    # pé fica quase nivelado. (conferência: as fases estavam trocadas: dobrava no apoio e a unha afundava 0,4–1 u)
    b.update(pernas({
        'coxa_d': {'rotation': [f'math.sin({t} * 360) * 22', 0, 0]},
        'coxa_e': {'rotation': [f'-math.sin({t} * 360) * 22', 0, 0]},
        'canela_d': {'rotation': [f'math.max(0, -math.cos({t} * 360)) * 26', 0, POSE['canela']]},
        'canela_e': {'rotation': [f'math.max(0, math.cos({t} * 360)) * 26', 0, -POSE['canela']]},
        # (conferência: com −sen·10 a unha afundava 0,36 no chão no apoio → o pé só acompanha a canela na subida)
        # o pé fica NIVELADO: desfaz o giro da coxa e da canela (no apoio a sola fica no chão, no balanço o pé sobe reto)
        'pe_d': {'rotation': [f'-(math.sin({t} * 360) * 22 + math.max(0, -math.cos({t} * 360)) * 26)', -POSE['pe_y'], -POSE['pe_z']]},
        'pe_e': {'rotation': [f'math.sin({t} * 360) * 22 - math.max(0, math.cos({t} * 360)) * 26', POSE['pe_y'], POSE['pe_z']]},
    }))
    return {'loop': True, 'animation_length': 1, 'bones': b}


K_BRIGA = {'ombro': 40, 'ombro_frente': 22, 'cotovelo': 20, 'cot_frente': 50, 'mao': 28}   # (frente 30: a ombreira entrava na lapela)


def briga():
    # GUARDA de espadachim (ficha "EM RINHA": base aberta, tronco à frente, garras e lâminas prontas): o tronco inclina
    # 10° e respira, a cabeça compensa e encara, a boca rosna; os braços sobem e vêm à frente com os antebraços em pé
    # (garras na altura do peito) e as lâminas abrem para fora; a cauda sobe; as pernas abrem 6°
    t = 'q.anim_time'
    b = {
        'corpo': {'rotation': [f'10 + math.sin({t} * 180) * 1.5', 0, 0],
                  'position': [0, f'math.sin({t} * 180 - 30) * 0.4', 0]},
        'peito': {'rotation': [f'3 + math.sin({t} * 180 - 20) * 1', 0, 0]},
        'cabeca': {'rotation': [f'-10 + math.sin({t} * 180 - 60) * 2', f'math.sin({t} * 90) * 6', 0]},
        'maxila': {'rotation': [f'math.max(0, math.sin({t} * 180)) * 10', 0, 0]},
        'crista': {'rotation': [f'-4 + math.sin({t} * 180 - 90) * 3', 0, 0]},
        'barbelas': {'rotation': [f'8 + math.sin({t} * 180 - 110) * 6', 0, f'math.sin({t} * 90 - 70) * 4']},
        'cauda': {'rotation': [f'10 + math.sin({t} * 180) * 3', f'math.sin({t} * 90) * 4', 0]},
        'cauda2': {'rotation': [f'6 + math.sin({t} * 180 - 30) * 4', f'math.sin({t} * 90 - 30) * 5', 0]},
        'faixa_ponta_d': {'rotation': [f'math.sin({t} * 180 - 20) * 6', 0, 0]},
        'faixa_ponta_e': {'rotation': [f'math.sin({t} * 180 - 50) * 6', 0, 0]},
    }
    for s, l in LADOS:
        # (1ª: braços erguidos de lado com os antebraços para fora e as lâminas para cima — lia ESPANTALHO / asas abertas)
        # guarda BAIXA: braço desce 40° e vem 30° à frente, cotovelo para fora e antebraço 45° à frente e para baixo
        # (garras abertas na altura do quadril, à frente), lâminas como espadas sacadas apontando à frente e para baixo
        b.update(braco(s, K_BRIGA['ombro'], ombro_frente=K_BRIGA['ombro_frente'], cotovelo=K_BRIGA['cotovelo'],
                       cot_frente=K_BRIGA['cot_frente'], mao=K_BRIGA['mao'],
                       onda_ombro=f'math.sin({t} * 180 - 45) * 2', onda_cot=f'math.sin({t} * 180 - 75) * 3'))
        b[f'laminas_{l}'] = {'rotation': [f'math.sin({t} * 180 - 100) * 3', 0, 0]}
    b.update(pernas(abre_coxa=6))
    b['cocorion'] = {'position': [0, -0.3, 0]}   # (a abertura de 6° das coxas tirava o pé 0,5 u do chão; detalhes 27/11: dedos 0,2 mais baixos → 0,3)
    return {'loop': True, 'animation_length': 2, 'bones': b}


def dor():
    # tranco para trás (0,1 s), olhos fechados e boca aberta, braços abrem num susto; volta à pose em 0,6 s
    def k(*pares):
        return {str(t): v for t, v in pares}
    b = {
        'corpo': {'rotation': k((0, [0, 0, 0]), (0.1, [-8, 0, 0]), (0.5, [0, 0, 0]), (1.25, [0, 0, 0])),
                  'position': k((0, [0, 0, 0]), (0.1, [0, 0, 1.0]), (0.5, [0, 0, 0]), (1.25, [0, 0, 0]))},
        'cabeca': {'rotation': k((0, [0, 0, 0]), (0.12, [-12, 0, 0]), (0.55, [0, 0, 0]), (1.25, [0, 0, 0]))},
        'palpebras': {'position': k((0, [0, 0, 0]), (0.05, [0, 0, -0.5]), (0.45, [0, 0, -0.5]), (0.5, [0, 0, 0]), (1.25, [0, 0, 0]))},
        'crista': {'rotation': k((0, [0, 0, 0]), (0.2, [8, 0, 0]), (0.6, [0, 0, 0]), (1.25, [0, 0, 0]))},
        'maxila': {'rotation': k((0, [0, 0, 0]), (0.08, [10, 0, 0]), (0.4, [0, 0, 0]), (1.25, [0, 0, 0]))},
        'barbelas': {'rotation': k((0, [0, 0, 0]), (0.15, [-14, 0, 0]), (0.35, [10, 0, 0]), (0.6, [-4, 0, 0]), (0.85, [0, 0, 0]), (1.25, [0, 0, 0]))},
        'cauda': {'rotation': k((0, [0, 0, 0]), (0.15, [12, 0, 0]), (0.6, [0, 0, 0]), (1.25, [0, 0, 0]))},
    }
    for s, l in LADOS:
        o, c, m, fr, cf = POSE['ombro'], POSE['cotovelo'], POSE['mao'], s * POSE['frente'], s * POSE['cot_frente']
        b[f'ombro_{l}'] = {'rotation': k((0, [0, fr, s * o]), (0.15, [0, fr, s * (o - 12)]), (0.6, [0, fr, s * o]), (1.25, [0, fr, s * o]))}
        b[f'cotovelo_{l}'] = {'rotation': k((0, [0, cf, s * c]), (0.15, [0, cf, s * (c - 14)]), (0.6, [0, cf, s * c]), (1.25, [0, cf, s * c]))}
        b[f'mao_{l}'] = {'rotation': [0, 0, s * m]}
    b.update(pernas())
    return {'animation_length': 1.25, 'bones': b}


# ATAQUE (dono, 27/11: "um ataque avançando com um corte em X usando as duas lâminas dos braços"), 1,25 s, toca por
# cima do movimento (controlador de ação): PREPARO (0–0,4 s: os 2 braços sobem e vão para trás, cotovelos dobrados, as
# lâminas armadas; o tronco recua) → CORTE em 0,5–0,6 s (os braços descem cruzando na frente do peito, cada lâmina
# atravessa para o lado de lá: as duas formam um X; o tronco avança 18° e a cauda sobe) → ACOMPANHA (0,8 s) → volta à
# pose (1,25 s). O mod dispara: no mundo, ao atacar; na Rinha, sincronizado para o corte cair na chegada ao alvo.
ATQ = {
    # (1ª: braços abertos para trás e o corte cruzando para a frente — no fim os antebraços apontavam para a FRENTE e as
    # lâminas viravam lanças: lia ESTOCADA, não corte. 4 variantes testadas: o X lê quando os antebraços CRUZAM na frente
    # do peito com as lâminas subindo em diagonal) → o golpe do X: ARMA cruzando os braços no alto (as 2 lâminas em X na
    # frente do corpo) e CORTA descruzando com força para os lados e para baixo enquanto avança — o rastro das 2 lâminas
    # desenha o X
    #        t      ombro_baixa  ombro_frente  cotovelo  cot_frente  mao  laminas  corpo  peito  cabeca  cauda
    'pose': (0.0,   None,        None,         None,     None,       None, 0,      0,     0,     0,      0),
    'arma': (0.35,  38,          55,           0,        110,        0,   20,      -6,    -3,    4,      -6),
    'segura': (0.45, 34,         58,           0,        114,        0,   22,      -8,    -3,    5,      -6),
    'corte': (0.6,  72,          -12,          12,       -8,         6,   -22,     18,    6,     -16,    14),
    'acomp': (0.8,  80,          -26,          6,        -14,        8,   -30,     20,    6,     -18,    16),
    'volta': (1.25, None,        None,         None,     None,       None, 0,      0,     0,     0,      0),
}


if _os.environ.get('ATQ_TESTE'):
    for _k, _v in _json.loads(_os.environ['ATQ_TESTE']).items():
        ATQ[_k] = tuple(_v)


def ataque():
    def k(*pares):
        return {str(t): v for t, v in pares}
    fases = list(ATQ.values())
    b = {}
    for s, l in LADOS:
        om, cv, mo, lm = [], [], [], []
        for (t, ob, of, co, cf, ma, la, *_r) in fases:
            ob = POSE['ombro'] if ob is None else ob
            of = POSE['frente'] if of is None else of
            co = POSE['cotovelo'] if co is None else co
            cf = POSE['cot_frente'] if cf is None else cf
            ma = POSE['mao'] if ma is None else ma
            om.append((t, [0, s * of, s * ob]))
            cv.append((t, [0, s * cf, s * co]))
            mo.append((t, [0, 0, s * ma]))
            lm.append((t, [la, 0, 0]))
        b[f'ombro_{l}'] = {'rotation': k(*om)}
        b[f'cotovelo_{l}'] = {'rotation': k(*cv)}
        b[f'mao_{l}'] = {'rotation': k(*mo)}
        b[f'laminas_{l}'] = {'rotation': k(*lm)}
    b['corpo'] = {'rotation': k(*[(f[0], [f[7], 0, 0]) for f in fases])}
    b['peito'] = {'rotation': k(*[(f[0], [f[8], 0, 0]) for f in fases])}
    b['cabeca'] = {'rotation': k(*[(f[0], [f[9], 0, 0]) for f in fases])}
    b['cauda'] = {'rotation': k(*[(f[0], [f[10], 0, 0]) for f in fases])}
    b['maxila'] = {'rotation': k((0, [0, 0, 0]), (0.5, [0, 0, 0]), (0.6, [12, 0, 0]), (0.9, [0, 0, 0]), (1.25, [0, 0, 0]))}
    b['barbelas'] = {'rotation': k((0, [0, 0, 0]), (0.4, [-10, 0, 0]), (0.62, [16, 0, 0]), (0.85, [-6, 0, 0]), (1.1, [0, 0, 0]), (1.25, [0, 0, 0]))}
    b['rastro'] = {'scale': k((0, [0, 0, 0]), (0.52, [0, 0, 0]), (0.56, [1, 1, 1]), (0.68, [1, 1, 1]), (0.74, [0, 0, 0]), (1.25, [0, 0, 0]))}
    b.update(pernas())
    return {'animation_length': 1.25, 'bones': b}


# CORRIDA NINJA (dono, 27/11: "animação de correr com os braços para trás como um ninja, o avanço dele será assim"):
# o passo do walk acelerado (laço de 0,6 s, mesma curva de pé no chão), o tronco deitado 26° à frente, a cabeça
# compensando para olhar à frente, os DOIS braços esticados para trás e para cima (ombro 75° para trás, cotovelo reto),
# as lâminas e as pontas da faixa ao vento, a cauda alta. O mod toca quando ele corre atrás de um alvo.
CORRIDA_T = 0.6
# (4 variantes testadas, revisao/_ninja.png: com o braço 66°/−78° ele atravessava mais a capa; 50°/−70° lê igual e a
# ombreira só encosta por dentro da gola, escondida, como na briga)
NINJA = {'ombro': 50, 'frente': -70, 'cotovelo': 4, 'cot_frente': 0, 'mao': 0}
if _os.environ.get('NINJA_TESTE'):
    NINJA.update(_json.loads(_os.environ['NINJA_TESTE']))


def corrida():
    w = walk()
    tt = f'(q.anim_time / {CORRIDA_T})'
    txt = json.dumps(w['bones']).replace('q.anim_time', tt)
    b = json.loads(txt)
    t = tt
    b['corpo'] = {'rotation': [f'26 + math.sin({t} * 720 - 30) * 2', f'math.sin({t} * 360) * 3', 0]}
    b['peito'] = {'rotation': [4, 0, 0]}
    b['cabeca'] = {'rotation': [f'-28 + math.sin({t} * 720 - 60) * 2', 0, 0]}
    b['crista'] = {'rotation': [f'-6 + math.sin({t} * 720 - 90) * 4', 0, 0]}
    b['cauda'] = {'rotation': [f'14 + math.sin({t} * 720) * 3', f'math.sin({t} * 360) * 5', 0]}
    b['faixa_ponta_d'] = {'rotation': [f'-30 + math.sin({t} * 1440 - 30) * 8', 0, 0]}
    b['faixa_ponta_e'] = {'rotation': [f'-30 + math.sin({t} * 1440 - 70) * 8', 0, 0]}
    b['barbelas'] = {'rotation': [f'-14 + math.sin({t} * 720 - 100) * 6', 0, 0]}
    for s_, l in LADOS:
        b.update(braco(s_, NINJA['ombro'], ombro_frente=NINJA['frente'], cotovelo=NINJA['cotovelo'],
                       cot_frente=NINJA['cot_frente'], mao=NINJA['mao'],
                       onda_ombro=f'math.sin({t} * 720 - 40) * 3', onda_frente=f'{s_} * math.sin({t} * 360) * 4'))
        b[f'laminas_{l}'] = {'rotation': [f'-28 + math.sin({t} * 1440 - 90) * 6', 0, 0]}
    return {'loop': True, 'animation_length': CORRIDA_T, 'bones': b}


# INVESTIDA DA RINHA (o avanço "como um ninja"): toca do começo da investida (o mod dispara no tick 0): agacha (0,15 s),
# corrida ninja durante o recuo e o bote (pernas em passada larga, braços para trás), cruza as lâminas no alto (0,85 s)
# e o CORTE em X cai em 1,0 s = tick 20, a chegada ao alvo; acompanha e volta à pose
def ataque_investida():
    def k(*pares):
        return {str(t): v for t, v in pares}
    P = POSE
    # t, ombro_baixa, ombro_frente, cotovelo, cot_frente, mao, laminas, corpo, peito, cabeca, cauda
    F = [
        (0.0, P['ombro'], P['frente'], P['cotovelo'], P['cot_frente'], P['mao'], 0, 0, 0, 0, 0),
        (0.15, 56, -30, 20, 0, 4, -10, 12, 2, -10, 6),
        (0.35, NINJA['ombro'], NINJA['frente'], 4, 0, 0, -28, 26, 4, -26, 14),
        (0.7, NINJA['ombro'] + 4, NINJA['frente'] - 4, 4, 0, 0, -32, 28, 4, -28, 16),
        (0.85, 36, 58, 0, 114, 0, 22, 4, -2, -4, 0),
        (1.0, 72, -12, 12, -8, 6, -22, 18, 6, -16, 14),
        (1.2, 80, -26, 6, -14, 8, -30, 20, 6, -18, 16),
        (1.7, P['ombro'], P['frente'], P['cotovelo'], P['cot_frente'], P['mao'], 0, 0, 0, 0, 0),
    ]
    b = {}
    for s_, l in LADOS:
        b[f'ombro_{l}'] = {'rotation': k(*[(f[0], [0, s_ * f[2], s_ * f[1]]) for f in F])}
        b[f'cotovelo_{l}'] = {'rotation': k(*[(f[0], [0, s_ * f[4], s_ * f[3]]) for f in F])}
        b[f'mao_{l}'] = {'rotation': k(*[(f[0], [0, 0, s_ * f[5]]) for f in F])}
        b[f'laminas_{l}'] = {'rotation': k(*[(f[0], [f[6], 0, 0]) for f in F])}
    b['corpo'] = {'rotation': k(*[(f[0], [f[7], 0, 0]) for f in F])}
    b['peito'] = {'rotation': k(*[(f[0], [f[8], 0, 0]) for f in F])}
    b['cabeca'] = {'rotation': k(*[(f[0], [f[9], 0, 0]) for f in F])}
    b['cauda'] = {'rotation': k(*[(f[0], [f[10], 0, 0]) for f in F])}
    b['maxila'] = {'rotation': k((0, [0, 0, 0]), (0.95, [0, 0, 0]), (1.02, [12, 0, 0]), (1.3, [0, 0, 0]), (1.7, [0, 0, 0]))}
    b['barbelas'] = {'rotation': k((0, [0, 0, 0]), (0.35, [-14, 0, 0]), (0.8, [-12, 0, 0]), (1.02, [16, 0, 0]), (1.25, [-6, 0, 0]), (1.5, [0, 0, 0]), (1.7, [0, 0, 0]))}
    b['faixa_ponta_d'] = {'rotation': k((0, [0, 0, 0]), (0.35, [-30, 0, 0]), (0.8, [-34, 0, 0]), (1.1, [-6, 0, 0]), (1.7, [0, 0, 0]))}
    b['faixa_ponta_e'] = {'rotation': k((0, [0, 0, 0]), (0.35, [-34, 0, 0]), (0.8, [-30, 0, 0]), (1.1, [-6, 0, 0]), (1.7, [0, 0, 0]))}
    b['rastro'] = {'scale': k((0, [0, 0, 0]), (0.97, [0, 0, 0]), (1.01, [1, 1, 1]), (1.13, [1, 1, 1]), (1.19, [0, 0, 0]), (1.7, [0, 0, 0]))}
    # pernas: passada larga durante a corrida (direita atrás, esquerda à frente), o pé desfaz o giro (sola no chão) e a raiz
    # desce o que a passada levanta; volta à base no corte
    L = ((0, 0), (0.15, 0.4), (0.35, 1), (0.7, 1), (0.85, 0.58), (0.95, 0.3), (1.2, 0), (1.7, 0))
    A = INVESTIDA_PASSO
    pe = pernas()
    for s_, l in LADOS:
        sg = 1 if s_ < 0 else -1          # direita (s −1) para trás (x +), esquerda para a frente (x −)
        pe[f'coxa_{l}'] = {'rotation': k(*[(t, [sg * A * f, 0, 0]) for t, f in L])}
        base = pe[f'pe_{l}']['rotation']
        pe[f'pe_{l}'] = {'rotation': k(*[(t, [-sg * A * f, base[1], base[2]]) for t, f in L])}
    b.update(pe)
    # a raiz desce EXATAMENTE o que o pé de apoio sobe em cada quadro-chave (medido no Blockbench com a raiz parada)
    b['cocorion'] = {'position': k(*[(t, [0, -INVESTIDA_QUEDA.get(t, INVESTIDA_DESCE * f), 0]) for t, f in L])}
    return {'animation_length': 1.7, 'bones': b}


INVESTIDA_PASSO, INVESTIDA_DESCE = 20, 0.55   # (0,9: as garras afundavam 0,3 no chão)
# medido no Blockbench (27/11) com a raiz parada: quanto o pé de apoio sobe em cada quadro-chave
INVESTIDA_QUEDA = {0: 0, 0.15: 0.06, 0.35: 0.82, 0.7: 0.82, 0.85: 0.2, 0.95: 0.01, 1.2: 0, 1.7: 0}
if _os.environ.get('QUEDA_TESTE') is not None:
    INVESTIDA_QUEDA = {float(a): float(b) for a, b in _json.loads(_os.environ['QUEDA_TESTE']).items()}


# o RASTRO do corte (plano na frente do peito) só aparece no golpe: escondido em todas as outras animações
ESCONDE = {'rastro': {'scale': [0, 0, 0]}}


def esconde(a):
    a['bones'].update(ESCONDE)
    return a


dados = {'format_version': '1.8.0', 'animations': {
    'animation.cocorion.idle': esconde(idle()),
    'animation.cocorion.walk': esconde(walk()),
    'animation.cocorion.briga': esconde(briga()),
    'animation.cocorion.dor': esconde(dor()),
    'animation.cocorion.ataque': ataque(),
    'animation.cocorion.corrida': esconde(corrida()),
    'animation.cocorion.ataque_investida': ataque_investida(),
}}
SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding='utf-8')
print('ok', SAIDA)
