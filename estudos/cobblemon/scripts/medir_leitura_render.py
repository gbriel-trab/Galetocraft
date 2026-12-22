"""Estudo 5: medidas tiradas do render de frente (mesma altura para todos).
- simetria: diferença entre a imagem e o espelho (0 = estátua simétrica)
- fragmentacao: bordas entre manchas de cor diferentes por pixel, vista 'de longe' (40 px de altura)
- area_maior_cor: quanto da figura é da cor dominante (bloco de cor grande = leitura)
- cores_que_somam_80: quantas manchas de cor são precisas para cobrir 80% da figura"""
import sys
sys.path.insert(0, r"C:/Users/rafae/Desktop/GALETOCRAFT/estudos/cobblemon/scripts")
import numpy as np
from PIL import Image
import prancha_leitura as pl  # reaproveita a lista M e o render

res = {}
for nome, base, eid in pl.M:
    im = pl.render(base, eid, 0, 0)
    a = np.asarray(im).astype(float)
    fig = np.abs(a - pl.FUNDO).sum(2) > 6
    esp = fig[:, ::-1]
    sim = (fig & esp).sum() / (fig | esp).sum()
    k = 40 / im.height
    p = im.resize((max(1, round(im.width * k)), 40), Image.BOX)
    q = p.quantize(colors=8, method=Image.Quantize.MEDIANCUT)
    b = np.asarray(q); f = np.abs(np.asarray(p).astype(float) - pl.FUNDO).sum(2) > 20
    bordas = ((b[:, 1:] != b[:, :-1]) & f[:, 1:] & f[:, :-1]).sum() + ((b[1:] != b[:-1]) & f[1:] & f[:-1]).sum()
    cont = np.bincount(b[f], minlength=8); cont = np.sort(cont)[::-1] / f.sum()
    res[nome] = dict(simetria_silhueta=round(float(sim), 2), fragmentacao=round(bordas / f.sum(), 2),
                     area_maior_cor=round(float(cont[0]), 2), cores_80=int(np.searchsorted(np.cumsum(cont), .8) + 1),
                     preenche_retangulo=round(f.sum() / f.size, 2))
for n, r in res.items():
    print(n.ljust(16), r)
import json; json.dump(res, open(sys.argv[1], "w", encoding="utf-8"), ensure_ascii=False, indent=1)
