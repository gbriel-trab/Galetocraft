# Cocórion #005 v80 — ANIMAÇÕES (27/11). Gera saida/cocorion.animation.json. A geometria fica ABERTA (braços em T,
# pernas retas); a POSE da ficha vem daqui, e todas as animações partem dela (POSE abaixo).
# Uso: python -I -X utf8 animacoes.py
import json
from pathlib import Path

SAIDA = Path(__file__).resolve().parents[1] / 'saida' / 'cocorion.animation.json'

# POSE da ficha (ângulos em graus, sinal medido no mundo): o braço desce 54° da vertical até o cotovelo (ombro gira 36°
# para baixo a partir do T) e o antebraço fica na vertical (cotovelo mais 54°); a mão curva de leve as garras para dentro
POSE = {
    'ombro': 36, 'cotovelo': 54, 'mao': 8,
    # pernas: a canela abre 10° para fora (pé em |x| ~7, como a ficha) e o pé volta 10° (sola no chão) e vira 12° para fora
    'canela': -10, 'pe_z': 10, 'pe_y': 12,   # (sinal medido no mundo: positivo levava o pé para dentro)
}


def pernas(extra=None):
    ossos = {}
    for s, l in ((-1, 'd'), (1, 'e')):
        ossos[f'canela_{l}'] = {'rotation': [0, 0, s * POSE['canela']]}
        ossos[f'pe_{l}'] = {'rotation': [0, s * POSE['pe_y'], s * POSE['pe_z']]}
    if extra:
        for k, v in extra.items():
            ossos.setdefault(k, {}).update(v)
    return ossos


def lado(nome, s, valor):
    """rotação em z dos ossos do braço: lado direito (_d, x −) gira negativo para baixo, o esquerdo positivo"""
    return valor if s > 0 else f'-({valor})' if isinstance(valor, str) else -valor


def braco(t_expr=None, amp=0.0, fase=0):
    ossos = {}
    for s, l in ((-1, 'd'), (1, 'e')):
        for parte, extra in (('ombro', amp), ('cotovelo', amp * 0.6), ('mao', 0)):
            base = POSE[parte]
            if t_expr and extra:
                v = f'{base} + math.sin({t_expr} - {fase}) * {extra}'
                ossos[f'{parte}_{l}'] = {'rotation': [0, 0, v if s > 0 else f'-({v})']}
            else:
                ossos[f'{parte}_{l}'] = {'rotation': [0, 0, base if s > 0 else -base]}
    return ossos


def idle():
    b = {
        'corpo': {'rotation': ['math.sin(q.anim_time * 180) * 0.8', 0, 0],
                  'position': [0, 'math.sin(q.anim_time * 180 - 30) * 0.2', 0]},
    }
    b.update(braco('q.anim_time * 180', 1.5, 45))
    b.update(pernas())
    # cauda: balança devagar, a ponta com atraso de fase
    b['cauda'] = {'rotation': ['math.sin(q.anim_time * 90) * 2', 'math.sin(q.anim_time * 90) * 3', 0]}
    b['cauda2'] = {'rotation': ['math.sin(q.anim_time * 90 - 30) * 3', 'math.sin(q.anim_time * 90 - 30) * 4', 0]}
    return {'loop': True, 'animation_length': 4, 'bones': b}


def walk():
    b = {'corpo': {'position': [0, 'math.abs(math.sin(q.anim_time * 360)) * 0.8', 0]}}
    b.update(braco('q.anim_time * 360', 4, 0))
    b.update(pernas({
        'coxa_d': {'rotation': ['math.sin(q.anim_time * 360) * 22', 0, 0]},
        'coxa_e': {'rotation': ['-math.sin(q.anim_time * 360) * 22', 0, 0]},
    }))
    b['cauda'] = {'rotation': ['math.sin(q.anim_time * 720) * 2', 'math.sin(q.anim_time * 360) * 4', 0]}
    b['cauda2'] = {'rotation': ['math.sin(q.anim_time * 720 - 40) * 3', 'math.sin(q.anim_time * 360 - 40) * 5', 0]}
    return {'loop': True, 'animation_length': 1, 'bones': b}


dados = {'format_version': '1.8.0', 'animations': {
    'animation.cocorion.idle': idle(),
    'animation.cocorion.walk': walk(),
}}
SAIDA.write_text(json.dumps(dados, indent=2, ensure_ascii=False), encoding='utf-8')
print('ok', SAIDA)
