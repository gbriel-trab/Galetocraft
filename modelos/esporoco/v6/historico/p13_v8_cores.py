"""Esporocó v8 — as partes foram REESCRITAS (parte_tronco, cabeca, crina, asas, pernas, cauda e estampas) depois da
1ª nota do revisor (v7: reconhecimento 6,5, sensualidade 4, encaixe 6,5 — "gnominha de capa"): proporções em S
(pescoço à mostra, peito em cunha, pernas de 8 px, cabeça 12 com cabelo), olho de gata 4 × 4, topete em uma grande
mecha, juba em cascata, asas estreitas com folhas longas recortadas, cipó em arco de 4 trechos e flor menor com
pétalas em plano. A cópia da v7 está em blockbench/v7_final/.
Este passo só acerta as cores da lib: íris nos verdes pedidos pelo revisor e a sombra malva da pálpebra."""
import os
os.chdir(r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/esporoco/v6/blockbench')


def troca(p, pares):
    s = open(p, encoding='utf8').read()
    for a, b in pares:
        assert a in s, (p, a[:70]); s = s.replace(a, b)
    open(p, 'w', encoding='utf8').write(s)


troca('lib.js', [
('''    iris: ["#c8e070", "#9cc840", "#74a530", "#4b7a26", "#2c4d1c"],       // olho verde''',
 '''    iris: ["#a9d35a", "#8fbf3f", "#74a530", "#3f6a1f", "#2c4d1c"],       // olho verde (0 = metade de baixo, 1 = íris, 3 = pupila)
    malva: ["#d9a0ae", "#b9788a", "#93586c", "#6e3f52", "#4c2a3a"],      // sombra da pálpebra'''),
])
print('ok')
