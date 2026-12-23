#!/usr/bin/env python3
"""Vira som o que a bandinha da Torcida toca (cartão 17), com as notas de verdade do bloco musical, sem abrir o jogo.

Uso, na raiz do projeto (precisa de numpy e ffmpeg):
    (cd galetocraft && ./gradlew test --tests '*BandinhaTest')   # escreve build/banda/<toque>_<fecho>.csv
    python3 ferramentas/previa_banda.py [PASTA_DE_SAÍDA]         # escreve um .wav para cada um

As notas vêm do Minecraft baixado pelo Gradle neste computador; nada dele é copiado para o projeto. O volume é o normal da
tela de sons (médio).
"""
import csv, glob, json, os, subprocess, sys, wave
import numpy as np

TAXA, VOLUME = 44100, 0.65
ARQUIVOS = {'banda.zabumba': 'bd', 'banda.caixa': 'snare', 'banda.triangulo': 'bell', 'banda.triangulo.abafado': 'hat', 'banda.pifano': 'flute'}
RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SAIDA = sys.argv[1] if len(sys.argv) > 1 else 'previa_banda'


def notas():
    pasta = os.path.expanduser('~/.gradle/caches/fabric-loom/assets')
    indice = json.load(open(sorted(glob.glob(pasta + '/indexes/*.json'))[-1]))['objects']
    for som, arquivo in ARQUIVOS.items():
        h = indice[f'minecraft/sounds/note/{arquivo}.ogg']['hash']
        cru = subprocess.run(['ffmpeg', '-v', 'error', '-i', f'{pasta}/objects/{h[:2]}/{h}', '-ac', '1', '-ar', str(TAXA), '-f', 'f32le', '-'],
                             capture_output=True, check=True).stdout
        yield som, np.frombuffer(cru, np.float32)


def main():
    amostras = dict(notas())
    os.makedirs(SAIDA, exist_ok=True)
    for arquivo in sorted(glob.glob(RAIZ + '/galetocraft/build/banda/*.csv')):
        linhas = list(csv.DictReader(open(arquivo), delimiter=';'))
        mesa = np.zeros((int((int(linhas[-1]['tique']) / 20 + 2) * TAXA), 2))
        for l in linhas:
            a, tom, lado = amostras[l['som']], float(l['tom']), float(l['lado'])
            nota = np.interp(np.arange(0, len(a), tom), np.arange(len(a)), a) * float(l['volume']) * VOLUME
            onde = int(int(l['tique']) / 20 * TAXA)
            angulo = (lado + 1) * np.pi / 4
            mesa[onde:onde + len(nota)] += nota[:, None] * [np.cos(angulo), np.sin(angulo)]
        saida = os.path.join(SAIDA, os.path.basename(arquivo)[:-4] + '.wav')
        with wave.open(saida, 'wb') as w:
            w.setnchannels(2), w.setsampwidth(2), w.setframerate(TAXA)
            w.writeframes((np.clip(mesa, -1, 1) * 32767).astype(np.int16).tobytes())
        print(f'{saida}: {len(mesa) / TAXA:.0f} s, pico {np.abs(mesa).max():.2f}')


if __name__ == '__main__':
    main()
