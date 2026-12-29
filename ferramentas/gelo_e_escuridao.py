"""O que Gelo e Escuridão ganharam na 0.16.0 para ficar no mesmo pé dos outros seis: o clima da Nevasca, o Santuário das Sombras, o golpe que
chama cada um e os dois Mestres de fora do estandarte, Granizo e Penumbra.

O golpe que chama o campo não entra na ficha de ninguém por nível: só se aprende com Mestre. As fichas são de quem faz o jogo.

Uso: python3 ferramentas/gelo_e_escuridao.py && python3 ferramentas/revisao_combate.py     (pode repetir: o resultado é o mesmo)
"""
import json
from pathlib import Path

DADOS = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/galetocraft_dados"

CAMPOS = {
    "nevasca": {"nome": "Nevasca", "tipo": "clima"},
    "santuario_sombras": {"nome": "Santuário das Sombras", "tipo": "santuario"},
}
# golpe -> (nome, elemento, quem treina com Mestre: todo galeto que tem o elemento)
GOLPES = {"primeira_neve": ("Primeira Neve", "Gelo"), "cai_a_noite": ("Cai a Noite", "Escuridão")}
MESTRES = [
    {"id": "ME-08", "slug": "granizo", "nome": "Mestre Granizo", "titulo": "Escultor do Inverno Longo", "elemento": "Gelo",
     "fala": "O gelo não tem pressa. Quem sabe esperar encontra a rachadura.",
     "visual": "Casaco azul de pele com barra bordada, capuz peludo, óculos de osso com fenda, barba com pingentes e um bloco de gelo às costas, com uma pena presa dentro.",
     "estrutura": "Oficina de Gelo", "habitats": ["Campos de neve", "Espinhos de gelo", "Taiga nevada"],
     "biomas": ["minecraft:snowy_plains", "minecraft:ice_spikes", "minecraft:snowy_taiga", "minecraft:snowy_slopes", "minecraft:grove",
                "minecraft:frozen_river", "minecraft:snowy_beach"], "parceiros": [30, 39]},
    {"id": "ME-09", "slug": "penumbra", "nome": "Mestra Penumbra", "titulo": "Titereira das Sombras", "elemento": "Escuridão",
     "fala": "A sombra não esconde ninguém. Ela só espera você olhar direito.",
     "visual": "Chapéu com uma lua minguante acesa, vestido de céu estrelado, lanterna de papel às costas e um galinho de sombra em cada vareta.",
     "estrutura": "Teatro de Sombras", "habitats": ["Florestas escuras", "Taigas", "Jardins pálidos"],
     "biomas": ["minecraft:dark_forest", "minecraft:pale_garden", "minecraft:taiga", "minecraft:old_growth_spruce_taiga",
                "minecraft:old_growth_pine_taiga"], "parceiros": [31, 10]},
]


def ler(nome):
    return json.loads((DADOS / nome).read_text(encoding="utf-8"))


def gravar(nome, dados):
    antes = (DADOS / nome).read_text(encoding="utf-8")
    (DADOS / nome).write_text(json.dumps(dados, ensure_ascii=False, indent=1) + ("\n" if antes.endswith("\n") else ""), encoding="utf-8")


def main():
    campos, grade, golpes, especies = ler("campos.json"), ler("aprendizado.json"), ler("golpes.json"), ler("especies.json")
    vazio = {k: {} for k in ("dano_por_elemento_do_golpe", "defesa_por_elemento_da_especie", "energia_inicio_rodada_por_elemento", "cura_fim_rodada_por_elemento")}
    for cid, c in CAMPOS.items():
        campos["campos"].setdefault(cid, {**c, "rodadas": 5, **vazio})
    gravar("campos.json", campos)

    grade["mestres"] = [m for m in grade["mestres"] if m["slug"] not in {n["slug"] for n in MESTRES}] + MESTRES
    lista = especies["especies"] if isinstance(especies, dict) else especies
    for gid, (nome, elemento) in GOLPES.items():
        base = {"id": gid, "nome": nome, "elemento": elemento, "categoria": "suporte", "poder": None, "energia": 20, "descricao": "", "efeito": "",
                "estado": None, "chance_estado": None, "efeito_nucleo": {}, "banco": None}
        for e in lista:
            if elemento not in e["elementos"]:
                continue
            n = e["numero"]
            treino = grade["especies"][str(n)]
            if all(i["id"] != gid for i in treino):
                treino.append({**base, "exclusivo": False, "metodo": "mestre", "balanceado": "revisao_22_12"})
            dela = [g for g in golpes["golpes"] if g["especie"] == n]
            if all(g["id"] != gid for g in dela):
                onde = golpes["golpes"].index(dela[-1]) + 1
                golpes["golpes"].insert(onde, {"especie": n, "grupo": "aprendivel", "posicao": max(g["posicao"] for g in dela if g["grupo"] == "aprendivel") + 1,
                                               **base, "status": "PROVISORIO", "balanceado": "revisao_22_12"})
    gravar("aprendizado.json", grade)
    gravar("golpes.json", golpes)


if __name__ == "__main__":
    main()
