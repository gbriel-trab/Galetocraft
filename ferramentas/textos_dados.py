"""Põe nos textos do jogo (ferramentas/idiomas) o que vem dos dados: golpes, passivas, hábitos, estados, climas e Mestres.

O português sai dos dados do jogo, já com os nomes que o jogador vê (dados/Nomes.java); o inglês é escrito à mão no segundo
campo e fica guardado. Quando um texto muda nos dados, o inglês antigo é apagado e o texto entra na lista do que falta.

Escreve ferramentas/idiomas/{golpes,especies,regras}.json. Depois rode ferramentas/idiomas.py.

Uso: python3 ferramentas/textos_dados.py             (atualiza e lista o que falta traduzir)
     python3 ferramentas/textos_dados.py --conferir  (sai com erro se algo mudou ou falta)
"""
import json
import re
import sys
import unicodedata
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[1]
DADOS = RAIZ / "galetocraft/src/main/resources/galetocraft_dados"
NOMES = RAIZ / "galetocraft/src/main/java/br/galetocraft/dados/Nomes.java"
SAIDA = RAIZ / "ferramentas/idiomas"

RARIDADES = {"comum": "Caipira", "raro": "Raçudo", "epico": "Campeão", "mitico": "Encantado", "lendario": "Lenda"}
ESTADOS = {"Queimadura": "Chamusca", "Paralisia": "Choque"}


def ler(nome):
    return json.loads((DADOS / f"{nome}.json").read_text(encoding="utf-8"))


def trocas():
    """As trocas de Nomes.texto (energia → fôlego, HP → Vigor...), lidas do próprio Java para não haver duas listas."""
    corpo = NOMES.read_text(encoding="utf-8").split("TROCAS = List.of(", 1)[1].split(");", 1)[0]
    return [(re.compile(a.replace("\\\\", "\\")), b) for a, b in re.findall(r't\("((?:[^"\\]|\\.)*)", "([^"]*)"\)', corpo)]


TROCAS = trocas()


def visto(texto):
    for padrao, novo in TROCAS:
        texto = padrao.sub(novo, texto)
    return texto


def lacuna(texto):
    """O sinal de porcentagem é escrito dobrado nos arquivos de texto (idiomas.py explica)."""
    return texto.replace("%", "%%")


def chave(nome):
    return re.sub(r"[^a-z0-9]+", "_", unicodedata.normalize("NFD", nome.lower()).encode("ascii", "ignore").decode()).strip("_")


def juntar():
    golpes, especies, regras = {}, {}, {}

    def golpe(ident, nome, texto):
        for k, t in ((f"golpe.{ident}", nome), (f"golpe.{ident}.efeito", visto(texto or ""))):
            if t and golpes.setdefault(k, t) != t:
                raise SystemExit(f"{k}: dois textos: {golpes[k]!r} e {t!r}")

    # só os golpes que algum galeto aprende (golpes.json ainda guarda uns que ninguém usa)
    aprendizado = ler("aprendizado")
    lista = aprendizado["especies"]
    for golpes_da_especie in lista if isinstance(lista, list) else lista.values():
        for i in golpes_da_especie:
            golpe(i["id"], i["nome"], i.get("descricao"))
    for e in ler("especies")["especies"]:
        passiva = e.get("passiva_id", e["id"])                          # a dividida é um texto só, para todos que a têm
        especies[f"passiva.{passiva}"] = e["passiva"]
        especies[f"passiva.{passiva}.texto"] = visto(e["passiva_descricao"])
        if e.get("habito"):
            especies[f"habito.{e['id']}"] = e["habito"]["texto"]
    for nome, texto in ler("golpes")["estados"].items():
        regras[f"estado.{chave(nome)}"] = ESTADOS.get(nome, nome)
        regras[f"estado.{chave(nome)}.texto"] = visto(texto)
    for ident, c in ler("campos")["campos"].items():
        regras[f"campo.{ident}"] = c["nome"]
    for nome in ler("elementos")["ordem"] + ["Neutro"]:
        regras[f"elemento.{chave(nome)}"] = nome
    for ident, nome in RARIDADES.items():
        regras[f"raridade.{ident}"] = nome
    for m in aprendizado["mestres"]:
        for campo in ("nome", "titulo", "fala"):
            regras[f"mestre.{m['slug']}.{campo}"] = m[campo]
    return {"golpes": golpes, "especies": especies, "regras": regras}


def main():
    faltam, mudou = [], []
    for arquivo, textos in juntar().items():
        caminho = SAIDA / f"{arquivo}.json"
        velho = json.loads(caminho.read_text(encoding="utf-8")) if caminho.exists() else {}
        novo = {}
        for k, pt in textos.items():
            pt = lacuna(pt)
            antes = velho.get(k)
            novo[k] = [pt, antes[1] if antes and antes[0] == pt else ""]
            if not novo[k][1]:
                faltam.append(k)
        linhas = ",\n".join(f"  {json.dumps(k)}: {json.dumps(v, ensure_ascii=False)}" for k, v in novo.items())
        texto = "{\n" + linhas + "\n}\n"
        if not caminho.exists() or caminho.read_text(encoding="utf-8") != texto:
            mudou.append(arquivo)
            if "--conferir" not in sys.argv:
                caminho.write_text(texto, encoding="utf-8")
    print(f"faltam {len(faltam)} textos em inglês" + (": " + ", ".join(faltam[:12]) + ("..." if len(faltam) > 12 else "") if faltam else ""))
    if "--conferir" in sys.argv and (faltam or mudou):
        raise SystemExit("rode ferramentas/textos_dados.py e traduza o que falta" + (f" (mudaram: {', '.join(mudou)})" if mudou else ""))


if __name__ == "__main__":
    main()
