# Pirococó #001 v110 — ANIMAÇÕES (28/11). Gera saida/pirococo.animation.json. Geometria ABERTA (asas em T, pernas
# retas); a POSE da ficha vem daqui e todas as animações partem dela.
# Nomes que o mod toca: animation.pirococo.idle (4 s), walk (1 s), briga (2 s, laço da Rinha), dor (1,25 s) e ataque.
# Sinais (medidos no Cocórion, mesma lib): ombro z baixa o braço (direito −, esquerdo +); y = s·θ leva à FRENTE;
# corpo/peito/cabeça x + inclina para a frente; cauda x + SOBE; canela z para fora = −s·θ; pálpebras z −0,5 fecha.
# Uso: python -I -X utf8 anim.py
import json, os
from pathlib import Path

SAIDA = Path(__file__).resolve().parents[1] / 'saida' / 'pirococo.animation.json'
POSE = {'ombro': 80, 'frente': -14, 'cotovelo': -3,   # (28/11 noite, crítico: a asa caía reta = cortina/tábua; a ficha desce em DIAGONAL — para fora de frente e para trás de perfil)
         'mao': 0, 'canela': 8, 'pe_z': 8, 'pe_y': 12}
if os.environ.get('POSE_TESTE'):
    POSE.update(json.loads(os.environ['POSE_TESTE']))
LADOS = ((-1, 'd'), (1, 'e'))


def num(v):
    return round(v, 3) if isinstance(v, float) else v


def soma(base, onda=None):
    if not onda:
        return num(base)
    return f'{num(base)} + {onda}' if base else onda


def lado_z(s, e):
    """z do lado: o esquerdo (s +) positivo baixa"""
    if isinstance(e, str):
        return e if s > 0 else f'-({e})'
    return s * e


def asa(s, l, ombro=None, frente=None, cot=None, mao=None, o_ombro=None, o_frente=None, o_cot=None, o_mao=None):
    ombro = POSE['ombro'] if ombro is None else ombro
    frente = POSE['frente'] if frente is None else frente
    cot = POSE['cotovelo'] if cot is None else cot
    mao = POSE['mao'] if mao is None else mao
    return {
        f'asa_{l}': {'rotation': [0, soma(s * frente, o_frente), lado_z(s, soma(ombro, o_ombro))]},
        f'antebraco_{l}': {'rotation': [0, 0, lado_z(s, soma(cot, o_cot))]},
        f'mao_{l}': {'rotation': [0, 0, lado_z(s, soma(mao, o_mao))]},
    }


def pernas():
    o = {}
    for s, l in LADOS:
        o[f'canela_{l}'] = {'rotation': [0, 0, -s * POSE['canela']]}
        o[f'pe_{l}'] = {'rotation': [0, s * POSE['pe_y'], s * POSE['pe_z']]}
    return o


def idle():
    t = 'q.anim_time'
    b = {
        'corpo': {'rotation': [f'math.sin({t} * 180) * 0.8', 0, f'math.sin({t} * 90) * 1.0'],
                  'position': [0, f'math.sin({t} * 180 - 30) * 0.2', 0]},
        'peito': {'rotation': [f'math.sin({t} * 180 - 20) * 0.6', 0, 0]},
        'cabeca': {'rotation': [f'math.sin({t} * 180 - 60) * 1.5', f'math.sin({t} * 90) * 8', f'-math.sin({t} * 90 - 30) * 1.0']},
        'crista': {'rotation': [f'math.sin({t} * 180 - 90) * 2', 0, f'math.sin({t} * 90 - 40) * 1.5']},
        'barbelas': {'rotation': [f'math.sin({t} * 180 - 120) * 4', 0, f'math.sin({t} * 90 - 80) * 3']},
        'palpebras': {'position': {'0.0': [0, 0, 0], '1.75': [0, 0, 0], '1.8333': [0, 0, -0.5], '1.9167': [0, 0, -0.5],
                                   '2.0': [0, 0, 0], '4.0': [0, 0, 0]}},
        # (28/11 noite: o olho dobra a quina da cara) a placa do lado sai de dentro da nuca e cobre o olho de lado
        'palpebras_lado': {'position': {'0.0': [0, 0, 0], '1.75': [0, 0, 0], '1.8333': [0, 0, -2.8], '1.9167': [0, 0, -2.8],
                                        '2.0': [0, 0, 0], '4.0': [0, 0, 0]}},
    }
    for s, l in LADOS:
        b.update(asa(s, l, o_ombro=f'math.sin({t} * 180 - 45) * 1.5', o_frente=f'{s} * math.sin({t} * 90 - 20) * 2',
                     o_cot=f'math.sin({t} * 180 - 80) * 2', o_mao=f'math.sin({t} * 180 - 110) * 4'))
        # mão escondida no repouso (a ficha não a mostra de frente): aparece na briga e no ataque
        b[f'mao_{l}']['scale'] = 0
        for k in range(3):
            b[f'pena_{l}_{k + 1}'] = {'rotation': [f'math.sin({t} * 180 - {60 + 25 * k}) * 2', 0, 0]}
    b.update(ondas_cauda('q.anim_time', 90, 2.5))
    b.update(pernas())
    return {'loop': True, 'animation_length': 4, 'bones': b}


def ondas_cauda(t, vel, amp, fase=0):
    """a cauda balança e as 3 plumas (a de cima e os pares dos lados) seguem com atraso"""
    o = {'cauda': {'rotation': [f'math.sin({t} * {vel}) * {amp * 0.6}', f'math.sin({t} * {vel / 2}) * {amp}', 0]},
         'cauda_m': {'rotation': [f'math.sin({t} * {vel} - {fase + 40}) * {amp}', f'math.sin({t} * {vel / 2} - {fase + 30}) * {amp}', 0]}}
    for n, d in (('d', 70), ('e', 110)):   # (28/11 noite: 3 plumas — sem d2/e2)
        o[f'cauda_{n}'] = {'rotation': [f'math.sin({t} * {vel} - {fase + d}) * {amp * 1.2}', f'math.sin({t} * {vel / 2} - {fase + d}) * {amp}', 0]}
    return o


def walk():
    t = 'q.anim_time'
    b = {
        'pirococo': {'position': [0, 0.35, 0]},   # (CHECAR: a unha afundava 0,4 no passo)
        'corpo': {'rotation': [3, f'math.sin({t} * 360) * 3', f'math.sin({t} * 360) * 1.5']},
        'cabeca': {'rotation': [f'-3 + math.sin({t} * 720 - 40) * 3', f'-math.sin({t} * 360) * 2', 0]},
        'pescoco': {'rotation': [f'math.sin({t} * 720 - 20) * 3', 0, 0]},
        'crista': {'rotation': [f'math.sin({t} * 720 - 90) * 4', 0, f'math.sin({t} * 360 - 60) * 3']},
        'barbelas': {'rotation': [f'math.sin({t} * 720 - 100) * 9', 0, f'math.sin({t} * 360 - 60) * 5']},
    }
    b.update(ondas_cauda(t, 720, 3))
    for s, l in LADOS:
        sw = f'math.sin({t} * 360{" + 180" if s > 0 else ""})'
        b[f'coxa_{l}'] = {'rotation': [f'{sw} * 22', 0, 0]}
        b[f'canela_{l}'] = {'rotation': [f'math.max(0, -{sw}) * -18', 0, -s * POSE['canela']]}
        b[f'pe_{l}'] = {'rotation': [f'{sw} * -14', s * POSE['pe_y'], s * POSE['pe_z']]}
        b.update(asa(s, l, o_ombro=f'math.sin({t} * 720 - 40) * 2', o_frente=f'{s} * -({sw}) * 4',
                     o_cot=f'math.sin({t} * 720 - 80) * 2'))
        b[f'mao_{l}']['scale'] = 0
        for k in range(3):
            b[f'pena_{l}_{k + 1}'] = {'rotation': [f'math.sin({t} * 720 - {70 + 25 * k}) * 3', 0, 0]}
    return {'loop': True, 'animation_length': 1, 'bones': b}


def briga():
    """guarda do mago: abaixado, asas meio abertas, as GARRAS à mostra e abertas, crista e cauda eriçadas"""
    t = 'q.anim_time'
    b = {
        'pirococo': {'position': [0, -0.2, 0]},   # (CHECAR: flutuava 0,2 na guarda)
        'corpo': {'rotation': [f'10 + math.sin({t} * 360) * 1.5', 0, 0]},
        'peito': {'rotation': [f'4 + math.sin({t} * 360 - 30) * 1', 0, 0]},
        'pescoco': {'rotation': [-6, 0, 0]},
        'cabeca': {'rotation': [f'-8 + math.sin({t} * 360 - 60) * 2', f'math.sin({t} * 180) * 6', 0]},
        'crista': {'rotation': [f'-6 + math.sin({t} * 720 - 90) * 3', 0, 0]},
        'barbelas': {'rotation': [f'math.sin({t} * 360 - 120) * 6', 0, 0]},
    }
    b.update(ondas_cauda(t, 360, 4))
    b['cauda']['rotation'][0] = f'12 + math.sin({t} * 360) * 2'
    for s, l in LADOS:
        b.update(asa(s, l, ombro=40, frente=28, cot=-12, mao=-20,
                     o_ombro=f'math.sin({t} * 360 - {40 if s < 0 else 120}) * 4', o_mao=f'math.sin({t} * 720) * 6'))
        for k in range(3):
            b[f'pena_{l}_{k + 1}'] = {'rotation': [f'math.sin({t} * 360 - {60 + 30 * k}) * 4', 0, f'{-s} * {3 * k}']}
        b[f'canela_{l}'] = {'rotation': [-10, 0, -s * (POSE['canela'] + 4)]}
        b[f'coxa_{l}'] = {'rotation': [14, 0, -s * 4]}
        b[f'pe_{l}'] = {'rotation': [-4, s * POSE['pe_y'], s * (POSE['pe_z'] + 4)]}
    return {'loop': True, 'animation_length': 2, 'bones': b}


def dor():
    t = 'q.anim_time'
    env = f'math.max(0, math.sin(math.min({t}, 1.25) * 144))'
    b = {
        'corpo': {'rotation': [f'-10 * {env}', 0, f'4 * {env}']},
        'cabeca': {'rotation': [f'-16 * {env}', f'10 * {env}', 0]},
        'crista': {'rotation': [f'-10 * {env}', 0, 0]},
        'palpebras': {'position': [0, 0, f'-0.5 * {env}']},
        'palpebras_lado': {'position': [0, 0, f'-2.8 * {env}']},
        'cauda': {'rotation': [f'10 * {env}', 0, 0]},
    }
    for s, l in LADOS:
        b.update(asa(s, l, o_ombro=f'-18 * {env}', o_frente=f'{s} * 10 * {env}'))
        b[f'mao_{l}']['scale'] = 0
    b.update(pernas())
    return {'loop': False, 'animation_length': 1.25, 'bones': b}


def ataque():
    """GARRAS CONJURADORAS: ergue a asa direita com a garra aberta (a bola de fogo da ficha), recua e lança à frente"""
    t = 'q.anim_time'
    b = {
        'corpo': {'rotation': {'0.0': [0, 0, 0], '0.35': [-6, -12, 0], '0.6': [12, 10, 0], '1.0': [4, 4, 0], '1.25': [0, 0, 0]}},
        'cabeca': {'rotation': {'0.0': [0, 0, 0], '0.35': [-8, 10, 0], '0.6': [6, -6, 0], '1.25': [0, 0, 0]}},
        'crista': {'rotation': {'0.0': [0, 0, 0], '0.35': [-8, 0, 0], '0.6': [8, 0, 0], '1.25': [0, 0, 0]}},
    }
    b.update(ondas_cauda(t, 720, 4))
    for s, l in LADOS:
        if s < 0:
            b[f'asa_{l}'] = {'rotation': {'0.0': [0, s * 4, s * 72], '0.35': [0, s * 10, s * -35], '0.6': [0, s * 70, 0],
                                          '1.0': [0, s * 30, s * 40], '1.25': [0, s * 4, s * 72]}}
            b[f'antebraco_{l}'] = {'rotation': {'0.0': [0, 0, s * 4], '0.35': [0, 0, s * -20], '0.6': [0, 0, 0], '1.25': [0, 0, s * 4]}}
            b[f'mao_{l}'] = {'rotation': {'0.0': [0, 0, 0], '0.35': [0, 0, s * -30], '0.6': [0, 0, s * -10], '1.25': [0, 0, 0]},
                             'scale': {'0.0': [0, 0, 0], '0.1': [1, 1, 1], '1.1': [1, 1, 1], '1.25': [0, 0, 0]}}
        else:
            b.update(asa(s, l, ombro=60, frente=14))
            b[f'mao_{l}']['scale'] = 0
    b.update(pernas())
    return {'loop': False, 'animation_length': 1.25, 'bones': b}


def gerar():
    anims = {'animation.pirococo.' + n: f() for n, f in (('idle', idle), ('walk', walk), ('briga', briga), ('dor', dor), ('ataque', ataque))}
    SAIDA.write_text(json.dumps({'format_version': '1.8.0', 'animations': anims}, indent=1), encoding='utf-8')
    print('ok', list(anims))


if __name__ == '__main__':
    gerar()
