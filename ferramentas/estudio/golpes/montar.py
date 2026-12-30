"""Monta a página dos golpes e das passivas.
  python3 montar.py FILMES SAIDA MARCAS.json RETRATOS.webp
FILMES tem golpes/<id>.mp4, passivas/passiva_<especie>.mp4, pares/<id>.mp4 e estados/<estado>.webp (feitos com a cena Golpes).
Nenhuma foto do jogo entra no repositório: só o texto e o código da página."""
import json, re, shutil, subprocess, sys
from pathlib import Path

AQUI = Path(__file__).resolve().parent
RAIZ = AQUI.parents[2]
DADOS = RAIZ / 'galetocraft/src/main/resources/galetocraft_dados'
filmes, saida, marcas, retratos = Path(sys.argv[1]), Path(sys.argv[2]), json.load(open(sys.argv[3])), Path(sys.argv[4])
L = json.load(open(RAIZ / 'galetocraft/src/main/resources/assets/galetocraft/lang/pt_br.json'))
ESTADOS = [('queimadura', 'Queimadura', 'Chamas que não apagam, nas costas e dos lados.'), ('envenenamento', 'Envenenamento', 'Bolhas roxas subindo do corpo.'),
	('afogamento', 'Afogamento', 'Uma bolha de água em volta da cabeça.'), ('tontura', 'Tontura', 'Estrelas rodando na crista.'),
	('paralisia', 'Paralisia', 'Faíscas que não largam dele e um choque de tempos em tempos.'), ('congelamento', 'Congelamento', 'Cristais de gelo prendendo os pés.'),
	('escudo', 'Escudo', 'Placas girando em volta.'), ('preso', 'Preso', 'Uma corrente na cintura: não dá para trocar.'),
	('marca_de_brasa', 'Marca de brasa', 'Brasas rodando, prontas para estourar.'), ('eco', 'Eco', 'Um aro de som com notas.'),
	('ilusao', 'Ilusão', 'Penas de sombra em pé, escondendo onde ele está.'), ('brasas', 'Chão de brasas', 'Brasas soltas perto dos pés.')]


def texto(chave):
	return L[chave].replace('%%', '%')


def leva(origem, destino):
	"""Copia o filme e tira a capa dele."""
	alvo = saida / destino
	alvo.parent.mkdir(parents=True, exist_ok=True)
	shutil.copy(origem, alvo.with_suffix('.mp4'))
	dura = float(subprocess.run(['ffprobe', '-v', 'error', '-show_entries', 'format=duration', '-of', 'csv=p=0', str(origem)], check=True, capture_output=True, text=True).stdout)
	# todo filme acaba 1,3 a 1,6 segundo depois da batida: a capa é logo depois dela
	subprocess.run(['ffmpeg', '-v', 'error', '-y', '-ss', f'{max(0, dura - 1.2):.2f}', '-i', str(origem), '-frames:v', '1', '-quality', '82', str(alvo.with_suffix('.webp'))], check=True)
	return destino


saida.mkdir(parents=True, exist_ok=True)
galetos = []
for e in json.load(open(DADOS / 'especies.json'))['especies']:
	i = e['id']
	if i not in marcas:
		continue
	g = marcas[i]
	galetos.append(dict(id=i, nome=e['nome'], lugar=e['numero'] - 1,
		golpe=dict(nome=texto(f'galetocraft.golpe.{g}'), texto=texto(f'galetocraft.golpe.{g}.efeito'), filme=leva(filmes / f'golpes/{g}.mp4', f'golpes/{g}')),
		passiva=dict(nome=texto(f'galetocraft.passiva.{i}'), texto=texto(f'galetocraft.passiva.{i}.texto'), filme=leva(filmes / f'passivas/passiva_{i}.mp4', f'passivas/{i}'))))
pares = [dict(nome=texto(f'galetocraft.golpe.{p.stem}'), filme=leva(p, f'pares/{p.stem}')) for p in sorted((filmes / 'pares').glob('*.mp4'))]
estados = []
for i, nome, t in ESTADOS:
	(saida / 'estados').mkdir(exist_ok=True)
	shutil.copy(filmes / f'estados/{i}.webp', saida / f'estados/{i}.webp')
	estados.append(dict(nome=nome, texto=t, foto=f'estados/{i}.webp'))
estudo = (RAIZ / 'estudos/efeitos_golpes/ESTUDO.md').read_text()
regras = [re.sub(r'\*\*', '', r) for r in re.findall(r'^\d+\. (\*\*.+)$', estudo, re.M)]
fontes = [(t.replace('*', ''), u) for t, u in re.findall(r'^- (.+?): (https?://\S+)', estudo.split('## 5. Fontes')[1], re.M)]
(saida / 'dados.js').write_text('const DADOS = ' + json.dumps(dict(galetos=galetos, pares=pares, estados=estados, regras=regras, fontes=fontes), ensure_ascii=False) + ';\n')
for a in ('index.html', 'pagina.js'):
	shutil.copy(AQUI / a, saida / a)
shutil.copy(retratos, saida / 'retratos.webp')
print(len(galetos), 'galetos', len(pares), 'pares', len(regras), 'regras', len(fontes), 'fontes', round(sum(f.stat().st_size for f in saida.rglob('*') if f.is_file()) / 1e6, 1), 'MB')
