"""Dados do modo sobrevivência: receitas (penas especiais, ração, milho), as conquistas que as ensinam e a Trilha do mato.

Escreve em galetocraft/src/main/resources/data/galetocraft:
  recipe/<id>.json e advancement/recipes/<id>.json    as receitas de RECEITAS
  tags/item/grao_de_fuba.json                         trigo ou milho: o que vira broa, angu e quirera
  advancement/trilha/<id>.json, loot_table/trilha/    as metas de METAS, na tela Progressos do Minecraft, e os prêmios
Os textos ficam em ferramentas/idiomas/sobrevivencia.json. Quem marca as metas que o Minecraft não conhece é mato/Trilha.java.

Uso: python3 ferramentas/gerar_sobrevivencia.py
"""
import json
from pathlib import Path

RECURSOS = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources"
DADOS = RECURSOS / "data/galetocraft"
G = "galetocraft:"
M = "minecraft:"

# id da receita: (o que faz, quantos, ingredientes, quem ensina: ter este item)
# Uma pena especial custa penas (de quem se vence no mato) e minério: cada uma puxa para um lugar.
# Teimosa, Figurinha, Primeira e Mestra não se fazem: são de baú, de troca e de prêmio.
RECEITAS = {
    "pena_toca": (G + "pena_toca", 2, [M + "feather"] * 2 + [M + "iron_ingot"] + [M + "redstone"] * 2, M + "redstone"),
    "pena_sereno": (G + "pena_sereno", 2, [M + "feather"] * 2 + [M + "lapis_lazuli"] * 2 + [M + "amethyst_shard"], M + "lapis_lazuli"),
    "pena_molhada": (G + "pena_molhada", 2, [M + "feather"] * 2 + [M + "copper_ingot"] * 2 + [M + "prismarine_shard"], M + "prismarine_shard"),
    "pena_chumbo": (G + "pena_chumbo", 2, [M + "feather"] * 2 + [M + "iron_ingot"] * 2 + [M + "coal"], M + "iron_ingot"),
    "pena_vento": (G + "pena_vento", 2, [M + "feather"] * 2 + [M + "copper_ingot"] * 2 + [M + "string"], M + "copper_ingot"),
    "pena_pintada": (G + "pena_pintada", 2, [M + "feather"] * 2 + [M + "red_dye", M + "yellow_dye", M + "blue_dye"], M + "feather"),
    "pena_cafune": (G + "pena_cafune", 1, [M + "feather"] * 2 + [M + "gold_ingot", M + "honeycomb"], M + "gold_ingot"),
    "racao_de_treino": (G + "racao_de_treino", 1, [G + "quirera", M + "iron_ingot", M + "copper_ingot", M + "redstone", M + "lapis_lazuli"], G + "quirera"),
    "quirera_de_milho": (G + "quirera", 4, [G + "milho"] * 2, G + "milho"),
    "cuscuz": (G + "cuscuz", 1, [G + "milho"] * 3, G + "milho"),
    "banho_de_folhas": (G + "banho_de_folhas", 1, [M + "bowl"] + ["#" + M + "leaves"] * 3 + ["#" + M + "small_flowers"] * 2, M + "bowl"),
    "quebra_queixo": (G + "quebra_queixo", 1, [M + "sugar"] * 4 + [M + "sweet_berries"], M + "sugar"),
    # no Minecraft não há limão nem sal: a baga amarela das cavernas e a alga seca do mar fazem as vezes
    "limao_em_conserva": (G + "limao_em_conserva", 1, [M + "glass_bottle"] + [M + "glow_berries"] * 2 + [M + "dried_kelp"], M + "glow_berries"),
    "caneleira": (G + "caneleira", 1, [M + "iron_ingot"] * 4 + [M + "leather", M + "string"], M + "iron_ingot"),
    "paraquedas": (G + "paraquedas", 1, [M + "feather"] * 5 + [M + "string"] * 3 + ["#" + M + "wool"], M + "feather"),
    "ima": (G + "ima", 1, [M + "iron_ingot"] * 5 + [M + "redstone"] * 2, M + "redstone"),
    "ninho_de_choco": (G + "ninho_de_choco", 1, [M + "wheat"] * 3 + [M + "feather"] * 2 + [M + "stick"] * 4, M + "feather"),
}
# quatro lingotes em roda: id do metal
ANILHAS = {"anilha_de_cobre": M + "copper_ingot", "anilha_de_ferro": M + "iron_ingot", "anilha_de_ouro": M + "gold_ingot"}
# as que já existiam e passam a aceitar milho no lugar do trigo
COM_MILHO = ("quirera", "broa_de_fuba", "angu_reforcado")
FOGO = {"smelting": ("milho_assado", 200), "smoking": ("milho_assado_no_defumador", 100), "campfire_cooking": ("milho_assado_na_fogueira", 600)}

# id: (de onde vem, ícone, moldura, XP, como se marca)
IMPOSSIVEL = {"feito": {"trigger": M + "impossible"}}
tem = lambda *itens: {"feito": {"trigger": M + "inventory_changed", "conditions": {"items": [{"items": list(itens)}]}}}
fez = lambda *receitas: {r: {"trigger": M + "recipe_crafted", "conditions": {"recipe_id": G + r}} for r in receitas}
PENAS = [r for r in RECEITAS if r.startswith("pena_")]


def pedacos(arquivo, campo):
    return {k: {"trigger": M + "impossible"} for k in json.loads((RECURSOS / f"galetocraft_dados/{arquivo}").read_text(encoding="utf-8"))[campo]}


METAS = {
    "raiz": (None, G + "ninho_do_mato", "task", 0, {"feito": {"trigger": M + "tick"}}),
    "carne": ("raiz", M + "cooked_chicken", "task", 10, tem(M + "chicken", M + "cooked_chicken")),
    "raro": ("carne", M + "blaze_rod", "task", 20, IMPOSSIVEL),
    "dez_despojos": ("raro", M + "bundle", "goal", 50, IMPOSSIVEL),
    "despojos": ("dez_despojos", M + "totem_of_undying", "challenge", 100, pedacos("despojos.json", "especies")),
    "milho": ("raiz", G + "milho", "task", 10, tem(G + "milho")),
    "racao": ("milho", G + "racao_de_treino", "task", 20, fez("racao_de_treino")),
    "oficina": ("racao", G + "pena_toca", "goal", 30, fez(*PENAS)),
    "nasceu": ("milho", G + "ninho_de_choco", "task", 20, IMPOSSIVEL),
    "linhagem": ("nasceu", M + "oak_sapling", "goal", 50, IMPOSSIVEL),
    "ninho": ("raiz", M + "egg", "task", 10, IMPOSSIVEL),
    "cinco_ninhos": ("ninho", M + "compass", "goal", 50, IMPOSSIVEL),
    "ninhos": ("cinco_ninhos", M + "spyglass", "challenge", 100, pedacos("achados.json", "lugares")),
    "bravo": ("raiz", M + "iron_sword", "task", 20, IMPOSSIVEL),
    "fundo": ("bravo", M + "deepslate_diamond_ore", "task", 30, IMPOSSIVEL),
    "nether": ("fundo", M + "netherrack", "goal", 50, IMPOSSIVEL),
    "fim": ("nether", M + "end_stone", "challenge", 100, IMPOSSIVEL),
}
# as duas metas que pedem a volta ao mundo dão também uma Pena Mestra
PREMIO = {"despojos": G + "pena_mestra", "ninhos": G + "pena_mestra"}
UM_DESTES = {"oficina"}  # basta um dos pedaços


def gravar(caminho, o):
    arq = DADOS / (caminho + ".json")
    arq.parent.mkdir(parents=True, exist_ok=True)
    arq.write_text(json.dumps(o, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def ensina(receita, item):
    gravar(f"advancement/recipes/{receita}", {"parent": M + "recipes/root", "criteria": {
        "tem_a_receita": {"trigger": M + "recipe_unlocked", "conditions": {"recipe": G + receita}},
        "tem_o_que_precisa": {"trigger": M + "inventory_changed", "conditions": {"items": [{"items": item}]}}},
        "requirements": [["tem_a_receita", "tem_o_que_precisa"]], "rewards": {"recipes": [G + receita]}})


def grupo(nome):
    """No livro de receitas, as parecidas ficam num quadrinho só."""
    for comeco, qual in (("pena_", "penas"), ("anilha_", "anilhas"), ("quirera", "quirera")):
        if nome.startswith(comeco):
            return {"group": G + qual}
    return {}


def receitas():
    gravar("tags/item/grao_de_fuba", {"values": [M + "wheat", G + "milho"]})
    for nome, (faz, quantos, pede, ensino) in RECEITAS.items():
        gravar(f"recipe/{nome}", {"type": M + "crafting_shapeless", "category": "misc", **grupo(nome), "ingredients": pede, "result": {"id": faz, "count": quantos}})
        ensina(nome, ensino)
    for nome, metal in ANILHAS.items():
        gravar(f"recipe/{nome}", {"type": M + "crafting_shaped", "category": "misc", **grupo(nome), "pattern": [" # ", "# #", " # "], "key": {"#": metal}, "result": {"id": G + nome, "count": 1}})
        ensina(nome, metal)
    for jeito, (nome, ticks) in FOGO.items():
        gravar(f"recipe/{nome}", {"type": M + jeito, "category": "food", "ingredient": G + "milho", "result": {"id": G + "milho_assado"}, "experience": 0.35, "cookingtime": ticks})
        ensina(nome, G + "milho")
    # a história da sopa de pedra: tudo começa com uma pedra no fogo
    gravar("recipe/sopa_de_pedra", {"type": M + "campfire_cooking", "category": "food", "ingredient": M + "stone", "result": {"id": G + "sopa_de_pedra"}, "experience": 0.35, "cookingtime": 600})
    ensina("sopa_de_pedra", M + "stone")
    for nome in COM_MILHO:
        arq = DADOS / f"recipe/{nome}.json"
        r = json.loads(arq.read_text(encoding="utf-8"))
        r["ingredients"] = [f"#{G}grao_de_fuba" if i == M + "wheat" else i for i in r["ingredients"]]
        gravar(f"recipe/{nome}", r)
        c = json.loads((DADOS / f"advancement/recipes/{nome}.json").read_text(encoding="utf-8"))
        c["criteria"]["tem_milho"] = {"trigger": M + "inventory_changed", "conditions": {"items": [{"items": G + "milho"}]}}
        if "tem_milho" not in c["requirements"][0]:
            c["requirements"][0].append("tem_milho")
        gravar(f"advancement/recipes/{nome}", c)


def trilha():
    for nome, (pai, icone, moldura, xp, criterios) in METAS.items():
        texto = lambda parte: {"translate": f"galetocraft.trilha.{nome}.{parte}"}
        meta = {**({"parent": f"{G}trilha/{pai}"} if pai else {}), "display": {"icon": {"id": icone}, "title": texto("titulo"), "description": texto("como"), "frame": moldura,
                "announce_to_chat": moldura == "challenge", **({} if pai else {"background": M + "block/moss_block", "show_toast": False})}, "criteria": criterios}
        if nome in UM_DESTES:
            meta["requirements"] = [list(criterios)]
        premio = {**({"experience": xp} if xp else {}), **({"loot": [f"{G}trilha/{nome}"]} if nome in PREMIO else {})}
        if premio:
            meta["rewards"] = premio
        gravar(f"advancement/trilha/{nome}", meta)
    for nome, item in PREMIO.items():
        gravar(f"loot_table/trilha/{nome}", {"type": M + "advancement_reward", "pools": [{"rolls": 1, "entries": [{"type": M + "item", "name": item}]}]})


if __name__ == "__main__":
    receitas()
    trilha()
    print(len(RECEITAS) + len(FOGO) + 1, "receitas e", len(METAS), "metas")
