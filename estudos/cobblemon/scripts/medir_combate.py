# Estudo 3: animação de combate do Cobblemon.
#  (1) linhas do tempo dos golpes (data/cobblemon/action_effects): ordem, tempos, impacto, liberação da barra de vida;
#  (2) animações de batalha (physical, special, status, recoil, faint, cry, battle_cry): fases, pico, avanço;
#  (3) posers: poses de batalha, curvas de mistura, rótulos que continuam (look), quirks.
# Uso: python -I medir_combate.py <pasta_de_trabalho>   (AE/, A/animations, P/posers — ver LEIA_ME.md)
import glob, json, os, re, statistics as st, sys
from collections import Counter, defaultdict
import numpy as np

RAIZ = sys.argv[1]
AE = RAIZ + '/AE/action_effects'   # a pasta action_effects do repositório, copiada para cá (caminho curto no Windows)
A, P = RAIZ + '/A/animations', RAIZ + '/P/posers'


def num(x, padrao=0.0):
    try:
        return float(x)
    except Exception:
        return padrao


# ---------------- (1) linhas do tempo ----------------
def simular(kfs, t0, ev):
    """Executa a linha do tempo como o ActionEffectTimeline: um quadro depois do outro; 'pause' e 'delay' seguram."""
    t = t0
    for k in kfs:
        if isinstance(k, str):          # atalho de quadro sem parâmetros (ex.: "save_position")
            k = {'type': k}
        tipo = k.get('type')
        cond = str(k.get('entityCondition', ''))
        alvo = 'is_user == false' in cond.replace(' ', ' ')
        if tipo == 'pause':
            t += num(k.get('pause'))
            continue
        if tipo == 'sequence':
            t = simular(k.get('keyframes', []), t, ev)
            continue
        if tipo == 'parallel':
            fins = [simular([x], t, ev) for x in k.get('keyframes', [])]
            t = max(fins) if fins else t
            continue
        if tipo == 'animation':
            nomes = k.get('animation', [])
            ev.append(('anim_alvo' if alvo else 'anim', t, nomes))
        elif tipo == 'entity_particles':
            locs = k.get('locators', k.get('locator', 'target'))
            locs = tuple(locs) if isinstance(locs, list) else (locs,)
            ev.append(('particula_alvo' if alvo else 'particula', t, k.get('effect'), locs))
        elif tipo in ('entity_molang', 'molang'):
            for e in k.get('expressions', []):
                if 'q.sound' in e:
                    ev.append(('som_alvo' if alvo else 'som', t, e))
                if 'play_animation' in e:
                    ev.append(('anim_extra', t, e))
        elif tipo == 'add_holds':
            ev.append(('segura', t, k.get('holds')))
        elif tipo == 'remove_holds':
            ev.append(('solta', t, k.get('holds')))
        elif tipo in ('move_to_target', 'return_to_position'):
            ev.append((tipo, t, None))
            t += 1.0          # navegação: tempo variável; conta ~1 s
        t += num(k.get('delay', 0))
    return t


linhas = {}
tipos_kf = Counter()
for f in sorted(glob.glob(AE + '/**/*.json', recursive=True)):
    try:
        d = json.load(open(f, encoding='utf-8-sig'))
    except Exception:
        continue
    nome = os.path.relpath(f, AE).replace('\\', '/')[:-5]
    def contar(kfs):
        for k in kfs:
            if isinstance(k, str):
                k = {'type': k}
            tipos_kf[k.get('type')] += 1
            if k.get('type') in ('sequence', 'parallel'):
                contar(k.get('keyframes', []))
    contar(d.get('timeline', []))
    ev = []
    fim = simular(d.get('timeline', []), 0.0, ev)
    linhas[nome] = (fim, ev)

golpes = {k: v for k, v in linhas.items() if k.startswith('moves/')}
cadeias = Counter()
categoria_final = Counter()
tam_cadeia = []
t_anim, t_impacto, t_solta, t_total, t_resto = [], [], [], [], []
recoil_n, multi = [], 0
locais = Counter()
usa_nav = 0
for nome, (fim, ev) in golpes.items():
    t_total.append(fim)
    anims = [e for e in ev if e[0] == 'anim']
    if anims:
        cad = anims[0][2]
        tam_cadeia.append(len(cad))
        categoria_final[cad[-1]] += 1
        cadeias[' > '.join(['<golpe>' if i == 0 and c == nome.split('/')[-1] else c for i, c in enumerate(cad)])] += 1
        t_anim.append(anims[0][1])
    imp = [e[1] for e in ev if e[0] in ('particula_alvo', 'anim_alvo', 'som_alvo')]
    if imp:
        t_impacto.append(min(imp))
    sol = [e[1] for e in ev if e[0] == 'solta']
    if sol:
        t_solta.append(sol[0])
        t_resto.append(fim - sol[0])
    rc = [e for e in ev if e[0] == 'anim_alvo' and 'recoil' in e[2]]
    recoil_n.append(len(rc))
    if len(rc) > 1:
        multi += 1
    for e in ev:
        if e[0].startswith('particula'):
            for l in e[3]:
                locais[l] += 1
    if any(e[0] == 'move_to_target' for e in ev):
        usa_nav += 1


def q(v, p=50):
    return round(float(np.percentile(v, p)), 3) if len(v) else None


out = {'linhas_do_tempo': len(linhas), 'golpes': len(golpes), 'tipos_de_quadro': dict(tipos_kf.most_common()),
       'cadeia_de_animacao_tamanho': dict(Counter(tam_cadeia)), 'ultima_da_cadeia': dict(categoria_final.most_common()),
       'cadeias_mais_comuns': cadeias.most_common(12),
       't_inicio_animacao': dict(med=q(t_anim), p90=q(t_anim, 90)),
       't_impacto_no_alvo': dict(p10=q(t_impacto, 10), med=q(t_impacto), p90=q(t_impacto, 90)),
       't_libera_barra_de_vida': dict(p10=q(t_solta, 10), med=q(t_solta), p90=q(t_solta, 90)),
       't_depois_de_liberar': dict(med=q(t_resto), p90=q(t_resto, 90)),
       't_total_do_golpe': dict(p10=q(t_total, 10), med=q(t_total), p90=q(t_total, 90)),
       'recoil_por_golpe': dict(Counter(recoil_n)), 'golpes_multi_impacto': multi,
       'golpes_que_andam_ate_o_alvo': usa_nav, 'locais_das_particulas': dict(locais.most_common(12))}
exemplos = {}
for n in ('moves/ember', 'moves/tackle', 'moves/closecombat', 'moves/flamethrower', 'moves/earthquake', 'moves/bulldoze',
          'moves/quickattack', 'moves/swordsdance', 'misc/generic_damage', 'moves/generic_move'):
    if n in linhas:
        fim, ev = linhas[n]
        exemplos[n] = dict(total=round(fim, 2), eventos=[(e[0], round(e[1], 2), e[2] if not isinstance(e[2], str) or len(e[2]) < 40 else e[2][:40]) for e in ev])
out['exemplos'] = exemplos
out['outras_linhas'] = sorted(k for k in linhas if not k.startswith('moves/'))

# ---------------- (2) animações de batalha ----------------
sys.path.insert(0, os.path.dirname(__file__))
from molang_amostra import amostrar, categoria  # noqa: E402  (mesma avaliação de Molang/quadros do estudo 2)

TIPOS = ('physical', 'special', 'status', 'recoil', 'faint', 'cry', 'battle_cry', 'battle_idle', 'ground_idle')
fases = defaultdict(list)
for f in glob.glob(A + '/*/*.animation.json'):
    try:
        d = json.load(open(f, encoding='utf-8-sig'))
    except Exception:
        continue
    for nome, an in d.get('animations', {}).items():
        tipo = nome.split('.')[-1]
        if tipo not in TIPOS:
            continue
        L = float(an.get('animation_length') or 0) or (4.0 if 'idle' in tipo else 0)
        if not L:
            continue
        ts = np.linspace(0, L, 241)
        bones = an.get('bones', {})
        reg = dict(L=L, loop=bool(an.get('loop')), n_ossos=len(bones))
        # o "corpo": osso de tronco com mais deslocamento
        melhor = None
        for bn, ch in bones.items():
            if categoria(bn) != 'tronco' and bn.lower() not in ('root', 'body', 'torso'):
                continue
            for cn in ('position', 'rotation'):
                if cn in ch:
                    r = amostrar(ch[cn], cn, ts)
                    if r is None:
                        continue
                    s = r[0]
                    amp = max(np.ptp(x) for x in s)
                    if cn == 'position' and (melhor is None or amp > melhor[0]):
                        melhor = (amp, bn, s)
                    if cn == 'rotation':
                        k = int(np.argmax([np.ptp(x) for x in s]))
                        reg.setdefault('rot_tronco', []).append((float(np.ptp(s[k])), k, float(ts[int(np.argmax(np.abs(s[k] - s[k][0])))] / L)))
        if melhor:
            amp, bn, s = melhor
            z = s[2] - s[2][0]
            y = s[1] - s[1][0]
            reg['avanco_z_max'] = float(z.max()); reg['recuo_z_min'] = float(z.min())
            reg['sobe_y_max'] = float(y.max()); reg['desce_y_min'] = float(y.min())
            ip = int(np.argmax(np.abs(z))) if np.ptp(z) >= np.ptp(y) else int(np.argmax(np.abs(y)))
            reg['t_pico'] = float(ts[ip] / L)
            # antecipação: movimento contrário ao do pico antes dele (>= 25% da amplitude do pico)
            eixo = z if np.ptp(z) >= np.ptp(y) else y
            pico = eixo[ip]
            antes = eixo[:ip + 1]
            reg['antecipa'] = bool(len(antes) and (np.sign(pico) * antes).min() < -0.25 * abs(pico))
            if reg['antecipa']:
                ia = int(np.argmin(np.sign(pico) * antes))
                reg['t_antecipa'] = float(ts[ia] / L)
            # volta: quando chega a menos de 10% do pico depois dele
            depois = np.abs(eixo[ip:]) < 0.1 * abs(pico)
            reg['t_volta'] = float(ts[ip + int(np.argmax(depois))] / L) if depois.any() else 1.0
        # quadros-chave: quantos e quantos com catmullrom
        nk = cm = 0
        for ch in bones.values():
            for cn, c in ch.items():
                if isinstance(c, dict) and not ({'pre', 'post', 'vector'} & set(c)):
                    for v in c.values():
                        nk += 1
                        cm += isinstance(v, dict) and v.get('lerp_mode') == 'catmullrom'
        reg['quadros'] = nk; reg['catmull'] = cm
        reg['ossos_cat'] = Counter(categoria(b) for b in bones)
        fases[tipo].append(reg)

res = {}
for tipo, regs in fases.items():
    def col(k):
        return [r[k] for r in regs if k in r]
    cats = Counter()
    for r in regs:
        cats.update(r['ossos_cat'].keys())
    res[tipo] = dict(n=len(regs), duracao=dict(med=q(col('L')), p10=q(col('L'), 10), p90=q(col('L'), 90)),
                     ossos=q(col('n_ossos')), quadros=q(col('quadros')),
                     catmull_frac=round(sum(col('catmull')) / max(1, sum(col('quadros'))), 3),
                     avanco_z=dict(med=q(col('avanco_z_max')), p90=q(col('avanco_z_max'), 90)),
                     recuo_z=dict(med=q(col('recuo_z_min')), p10=q(col('recuo_z_min'), 10)),
                     sobe_y=dict(med=q(col('sobe_y_max')), p90=q(col('sobe_y_max'), 90)),
                     desce_y=dict(med=q(col('desce_y_min')), p10=q(col('desce_y_min'), 10)),
                     t_pico=dict(p25=q(col('t_pico'), 25), med=q(col('t_pico')), p75=q(col('t_pico'), 75)),
                     antecipa_frac=round(np.mean(col('antecipa')), 3) if col('antecipa') else None,
                     t_antecipa=dict(med=q(col('t_antecipa'))), t_volta=dict(med=q(col('t_volta'))),
                     rot_tronco=dict(med=q([x[0] for r in regs for x in r.get('rot_tronco', [])]),
                                     p90=q([x[0] for r in regs for x in r.get('rot_tronco', [])], 90)),
                     partes_animadas={k: round(v / len(regs), 2) for k, v in cats.most_common(10)})
out['animacoes_de_batalha'] = res

# ---------------- (3) posers ----------------
curvas, excl, nomeadas, poses_bat, quirks_bat = Counter(), Counter(), Counter(), Counter(), Counter()
trans = Counter()
n_pos = 0
for f in glob.glob(P + '/*/*.json'):
    try:
        d = json.load(open(f, encoding='utf-8-sig'))
    except Exception:
        continue
    n_pos += 1
    for k, v in d.get('animations', {}).items():
        m = re.search(r"q\.curve\('([a-z_]+)'\)", v)
        curvas[(k, m.group(1) if m else ('stateful' if 'stateful' in v else 'nenhuma'))] += 1
        if "'look'" in v:
            excl[k] += 1
    for pn, p in d.get('poses', {}).items():
        if p.get('isBattle'):
            poses_bat[pn] += 1
            for qk in p.get('quirks', []):
                quirks_bat[re.sub(r".*'([a-z_0-9]+)'\)?$", r'\1', qk.strip())] += 1
            for k in p.get('namedAnimations', {}):
                nomeadas[k] += 1
        if 'transformTicks' in p:
            trans[p['transformTicks']] += 1
out['posers'] = dict(n=n_pos, curvas=[(f'{a}:{b}', c) for (a, b), c in curvas.most_common(20)],
                     olhar_continua_no_golpe=dict(excl), poses_de_batalha=dict(poses_bat.most_common(8)),
                     quirks_na_batalha=quirks_bat.most_common(8), nomeadas_na_batalha=dict(nomeadas),
                     transformTicks=dict(trans))
json.dump(out, open(RAIZ + '/combate.json', 'w', encoding='utf-8'), indent=1, ensure_ascii=False, default=str)
print(json.dumps({k: v for k, v in out.items() if k != 'exemplos'}, indent=1, ensure_ascii=False, default=str)[:9000])
