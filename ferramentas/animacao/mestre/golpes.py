"""Que gesto cada um dos golpes usa, escolhido um a um pelo nome e pelo efeito dele.

golpe_* pega no tick 22 (o efeito que voa sai no 16) e apoio_* acende no 16. Os de perto levam o galeto até o adversário e trazem de
volta; os de longe e os de ajuda ficam no lugar. Uma armadilha, uma semente ou uma fenda são feitas com o corpo de quem mexe no chão,
mesmo sendo de ajuda; por isso o gesto não depende da categoria do golpe."""
import json, sys

PERTO = "bico espora asa garra corpo cauda pisao marreta estocada giro queda pinca".split()
LONGE = "sopro arremesso rajada raio invoca chao voz".split()
AJUDA = "guarda forca cura canto praga danca foco".split()

GESTOS = {
    # ---- de perto
    "golpe_bico": "G015 G071 G059 G001 G085 G142 gc019a002 gc020a002 gc048o003 gc048o005 gc051o003",
    "golpe_espora": "G002 G072 G030 N009 espora_de_granizo gc019a004 gc019a009 gc026o003 gc028o003",
    "golpe_asa": "N001 N020 G018 G029 G057 G060 rele_luminoso rasante_ressonante gc016o003 gc019a001 gc019a003 gc019a005 gc020a005 gc020o003 gc031o004 gc032o003 luz_apagada",
    "golpe_garra": "garra_afiada G004 G043 G086 bote_no_breu gc019a007 gc020a007",
    "golpe_corpo": "impacto_blindado G003 G017 G045 G073 G087 G089 G090 N005 N012 gc019o004 gc020a004 gc020a006 gc020a009 gc042o005 gc044o005 gc045o005",
    "golpe_cauda": "G016 gc019a006 gc019a008 gc050o003 gc052o005",
    "golpe_pisao": "G046 N013 gc020a003",
    "golpe_marreta": "punho_da_fortaleza palma_celeste G005 G019 G044 G091 N015 gc020a001 gc020o005 gc045o003 gc046o003",
    "golpe_estocada": "punho_das_dunas choque_estatico G047 gc019a010 gc020a010 gc020o004 gc025o003 gc027o003 gc028o005 gc032o005 gc041o003 gc046o005",
    "golpe_giro": "danca_dos_vendavais G031 G088 gc024o003 gc042o003",
    "golpe_queda": "G061 gc024o004 gc024o005 gc041o005 gc051o004",
    "golpe_pinca": "G032 O01403 O01405 gc020a008 gc052o003",
    # ---- de longe
    "golpe_sopro": "cococombustao esporos_venenosos sopro_polar vela_soprada G007 G035 G062 G065 G125 G126 G130 N002 gc018o003 gc043o004",
    "golpe_arremesso": "crina_poderosa espinho_venenoso carta_na_manga fogo_fatuo lasca_de_gelo troco_no_escuro G006 G009 G013 G020 G034 G036 G048 G058 G064 G079 G121 G131 G132 G136 N016 N017 N019 gc017o003 gc020a024 gc029o003",
    "golpe_rajada": "penas_de_brasa laminas_de_vento rajada_de_espinhos estalo_voltaico G021 G133 O01303 O01304 gc044o004",
    "golpe_raio": "inverno_nos_ossos G049 G076 G080 N004 N008 N010 gc015o003 gc018o004 gc020a023",
    "golpe_invoca": "ave_fenix julgamento_dos_ceus julgamento_dos_raios prisao_abissal diluvio_branquial estalactite avalanche vulto_na_janela cai_a_noite primeira_neve G008 G010 G022 G023 G024 G037 G038 G066 G074 G078 G139 G141 O01305 "
                    "gc015o004 gc015o005 gc016o005 gc018o005 gc021o005 gc023o003 gc023o004 gc023o005 gc026o005 gc027o005 gc029o005 gc030o003 gc030o005 gc031o003 gc031o005 gc043o005 gc047o003 gc047o005 gc049o003 gc049o005 gc050o005 gc051o005",
    "golpe_chao": "prisao_das_areias sepultamento_do_deserto jardim_da_discordia armadilha_de_cipos G033 G040 G050 G051 G052 G055 G070 G083 G124 G128 G134 G137 G138 G144 N006 gc017o005 gc020a015 gc020a021 gc021o003 gc021o004",
    "golpe_voz": "estalo_das_branquias colapso_sonoro ruido_branco G063 G077 G092 G093 G123 ORIG_ARPEJO ORIG_CONTRAPONTO gc025o005",
    # ---- de ajuda
    "apoio_guarda": "revide_das_mares guarda_do_tatu espelho_de_gelo G012 G026 G042 G054 G056 G084 G102 G104 G109 G117 G143 N003 N011 N014 O01404 gc016o004 gc019a012 gc019a013 gc019a016 gc019a022 gc019a024 gc020a011 gc020a012 gc020a013 gc020a014 "
                    "gc020a017 gc020a019 gc020a025 gc027o004 gc029o004 gc030o004 gc042o004 gc044o003 gc046o004",
    "apoio_forca": "G082 G099 G101 G105 G106 G108 G110 G111 G114 G115 G116 G119 gc019a021",
    "apoio_cura": "polen_revigorante elo_regenerativo G014 G027 G028 G041 G097 G100 N007 gc017o004 gc019o003 gc019o005 gc019a011 gc019a014 gc019a015 gc019a017 gc019a018 gc019a019 gc019a023 gc020a018",
    "apoio_canto": "coro_das_dunas G011 G025 G039 G053 G067 G081 G098 G129 ORIG_ARIA gc019a020 gc020a022 gc025o004 gc028o004 gc041o004 gc045o004 gc049o004 gc050o004 gc052o004",
    "apoio_praga": "G122 G127 G135 gc026o004",
    "apoio_danca": "cortina_cintilante fumaca_e_espelhos truque_trocado G068 G069 G094 G095 G113 G118 N018 gc043o003 gc047o004",
    "apoio_foco": "concentracao G103 G107 gc019a025 gc020a016 gc020a020 gc032o004 gc048o004",
}
DE_TODOS = ("golpe_corpo", "golpe_voz", "apoio_forca", "apoio_foco")        # para o golpe que não estiver na lista de quem o usa

def de(golpe):
    for g, ids in GESTOS.items():
        if golpe in ids.split(): return g

def mapa(): return {i: g for g, ids in GESTOS.items() for i in ids.split()}

def por_especie(dados):
    """{número da espécie: gestos que os golpes dela pedem}."""
    m, r = mapa(), {}
    for g in json.load(open(dados + "/golpes.json", encoding="utf-8"))["golpes"]: r.setdefault(g["especie"], set(DE_TODOS)).add(m[g["id"]])
    return r

def grava(dados):
    m = mapa(); json.dump({"_aviso": "Gerado por ferramentas/animacao/mestre/golpes.py: o gesto do corpo em cada golpe.", "perto": ["golpe_" + p for p in PERTO], "golpes": dict(sorted(m.items()))},
                          open(dados + "/gestos.json", "w", encoding="utf-8"), ensure_ascii=False, indent="\t"); return m

if __name__ == "__main__":
    d = sys.argv[1]; ids = {g["id"] for g in json.load(open(d + "/golpes.json", encoding="utf-8"))["golpes"]}
    todos = [i for v in GESTOS.values() for i in v.split()]; rep = {i for i in todos if todos.count(i) > 1}
    assert not rep, rep
    assert ids == set(todos), (ids - set(todos), set(todos) - ids)
    grava(d); pe = por_especie(d); print({k: len(v.split()) for k, v in GESTOS.items()}); print("por espécie:", sorted(len(v) for v in pe.values()), sum(len(v) for v in pe.values()))
