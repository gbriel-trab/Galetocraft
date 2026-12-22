# grade de poses (teste, APAGAR depois): ombro ERGUIDO com a OMBREIRA seguindo + antebraço; passo 2 com mp medido
import json, sys, itertools
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
import teste_pose as T
BASE = [(45, -75, 15)]
grade = [dict(ombro=o, ante=a, oe=oe, ax=70, ay=-15, segue=True, varre=6, t=0, mx=mx, mz=mz, mp=[6.17, 2.88, 0]) for (o, a, oe) in BASE for mx in (0, 30, -30) for mz in (-60, -80, -100)]
mpf = Path(__file__).parent / 'grade_mp.json'
if len(sys.argv) > 1 and sys.argv[1] == '2':
    mp = json.loads(mpf.read_text())
    for i, g in enumerate(grade): g['mp'] = mp[f't{i}']  # (o pulso não depende da torção do antebraço)
an = {'format_version': '1.8.0', 'animations': {f'animation.pirococo.t{i}': T.pose(g) for i, g in enumerate(grade)}}
out = Path(__file__).resolve().parents[1] / 'saida' / 'teste_pose.animation.json'
out.write_text(json.dumps(an, indent=1), encoding='utf-8')
(Path(__file__).parent / 'grade_lista.json').write_text(json.dumps(grade))
print(len(grade))
