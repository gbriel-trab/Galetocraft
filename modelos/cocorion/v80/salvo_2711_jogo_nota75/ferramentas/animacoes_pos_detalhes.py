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
POSE = {'ombro': 36, 'cotovelo': 54, 'mao': 3, 'canela': 10, 'pe_z': 10, 'pe_y': 12}
LADOS = ((-1, 'd'), (1, 'e'))


def num(v):
    return round(v, 3) if isinstance(v, float) else v


def expr(base, onda=None):
    """base (número) + onda (texto molang) → número ou texto"""
    if not onda:
        return num(base)
    return f'{num(base)} + {onda}' if base else onda


def braco(s, ombro_baixa, ombro_frente=0.0, cotovelo=None, mao=None, onda_ombro=None, onda_cot=None, onda_frente=None,
          cot_frente=0.0):
    """rotação dos 3 ossos do braço de um lado; ângulos 'para baixo' positivos (o lado decide o sinal)"""
    cot = POSE['cotovelo'] if cotovelo is None else cotovelo
    m = POSE['mao'] if mao is None else mao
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
        f'cotovelo_{l}': {'rotation': [0, num(s * cot_frente), z(cot, onda_cot)]},
        f'mao_{l}': {'rotation': [0, 0, z(m, None)]},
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
        'cauda': {'rotation': [f'math.sin({t} * 90) * 2', f'math.sin({t} * 90) * 3', 0]},
        'cauda2': {'rotation': [f'math.sin({t} * 90 - 30) * 3', f'math.sin({t} * 90 - 30) * 4', 0]},
        'faixa_ponta_d': {'rotation': [f'math.sin({t} * 90 - 20) * 3', 0, 0]},
        'faixa_ponta_e': {'rotation': [f'math.sin({t} * 90 - 50) * 3', 0, 0]},
    }
    for s, l in LADOS:
        # (conferência: com ±1,5 / ±0,9 a garra encostava na coxa no pico do balanço)
        b.update(braco(s, POSE['ombro'], onda_ombro=f'math.sin({t} * 180 - 45) * 0.8',
                       onda_cot=f'math.sin({t} * 180 - 75) * 0.5'))
        b[f'laminas_{l}'] = {'rotation': [f'math.sin({t} * 180 - 100) * 1.5', 0, 0]}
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
        'cauda': {'rotation': [f'math.sin({t} * 720) * 2', f'math.sin({t} * 360) * 4', 0]},
        'cauda2': {'rotation': [f'math.sin({t} * 720 - 40) * 3', f'math.sin({t} * 360 - 40) * 5', 0]},
        'faixa_ponta_d': {'rotation': [f'math.sin({t} * 720 - 30) * 8', 0, 0]},
        'faixa_ponta_e': {'rotation': [f'math.sin({t} * 720 - 60) * 8', 0, 0]},
    }
    for s, l in LADOS:
        # braço balança ao contrário da perna do mesmo lado: perna direita à frente quando sen < 0 (coxa x −) → braço
        # direito para trás (y +); (conferência: com y = sen·12 o braço ia junto com a perna do mesmo lado)
        b.update(braco(s, POSE['ombro'], onda_frente=f'-math.sin({t} * 360) * 12'))
        b[f'laminas_{l}'] = {'rotation': [f'math.sin({t} * 360 - 60) * 4', 0, 0]}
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
        'cauda': {'rotation': k((0, [0, 0, 0]), (0.15, [12, 0, 0]), (0.6, [0, 0, 0]), (1.25, [0, 0, 0]))},
    }
    for s, l in LADOS:
        o, c, m = POSE['ombro'], POSE['cotovelo'], POSE['mao']
        b[f'ombro_{l}'] = {'rotation': k((0, [0, 0, s * o]), (0.15, [0, 0, s * (o - 12)]), (0.6, [0, 0, s * o]), (1.25, [0, 0, s * o]))}
        b[f'cotovelo_{l}'] = {'rotation': k((0, [0, 0, s * c]), (0.15, [0, 0, s * (c - 14)]), (0.6, [0, 0, s * c]), (1.25, [0, 0, s * c]))}
        b[f'mao_{l}'] = {'rotation': [0, 0, s * m]}
    b.update(pernas())
    return {'animation_length': 1.25, 'bones': b}


dados = {'format_version': '1.8.0', 'animations': {
    'animation.cocorion.idle': idle(),
    'animation.cocorion.walk': walk(),
    'animation.cocorion.briga': briga(),
    'animation.cocorion.dor': dor(),
}}
SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding='utf-8')
print('ok', SAIDA)
