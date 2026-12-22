# teste de pose da briga (asa erguida) — grava saida/teste_pose.animation.json com variantes estáticas (APAGAR depois)
import json, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
import animacoes as A

def pose(v):
    b = {}
    b.update(A.asa_erguida('e', 1, v['ombro'], str(v['ante']), k_omb=v.get('k', 0), varre=v.get('varre', A.VARRE),
                           mao_x=v.get('mx', 0), mao_z=v.get('mz', 0), mao_pos=v.get('mp'), omb_pos=v.get('op'),
                           torce=v.get('t', 0), omb_segue=v.get('segue', False), ante_x=v.get('ax', 0), omb_extra=v.get('oe', 0), ante_y=v.get('ay', 0)))
    for k2, val in v.get('extra', {}).items():
        b[k2] = val
    b['asa_d'] = {'rotation': [0, A.VARRE, -A.OMBRO]}
    b['antebraco_d'] = {'rotation': [0, 0, -A.ANTE]}
    b['corpo'] = {'rotation': [v.get('corpo', 6), 0, 0]}
    return {'loop': True, 'animation_length': 1, 'bones': b}

if __name__ == "__main__":
  VAR = json.loads(sys.argv[1])
  an = {'format_version': '1.8.0', 'animations': {f'animation.pirococo.t{i}': pose(v) for i, v in enumerate(VAR)}}
  out = Path(__file__).resolve().parents[1] / 'saida' / 'teste_pose.animation.json'
  out.write_text(json.dumps(an, indent=1), encoding='utf-8'); print(out, len(VAR))
