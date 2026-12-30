# Os golpes, as passivas, os hábitos, os estados e os campos da revisão de 22/12/2026 (e os dos galetos que chegaram depois).
# Lido por revisao_combate.py (que explica a régua dos números, a regra de ouro do poder e cada pedaço usado aqui).
# A(id, fôlego, pedaços...) = ataque, com o poder calculado; S(id, fôlego, pedaços...) = suporte.

NOMES = {"gc015o003": "Fio de Ionização", "gc015o004": "Manto de Cinza Viva"}

# ================================================================ ATAQUES
# Cada elemento tem a sua mania: Fogo queima e se arrisca; Água mexe no fôlego e usa a defesa; Planta suga e envenena;
# Terra derruba, prende e quebra; Ar corre, esquiva e repete; Elétrico carrega e emenda; Neutro joga para a torcida;
# Escuridão some de vista, espera a hora e dá o bote; Gelo atrasa, congela e bate em quem ficou lento.
# E cada elemento tem um básico sem fôlego que castiga o próprio estado (G001, G015, G029, G043, G071).

# ---------------------------------------------------------------- Neutro
A("garra_afiada", 0)
A("crina_poderosa", 0)
A("G085", 0, primeiro())
A("G088", 40, bruto("Varre as armadilhas do seu lado.", {"tipo": "limpar_armadilhas", "silencioso": True}, preco=10))
A("G086", 20, mais(50, "mais_lento"))
A("G087", 30, mais(50, "estreia"))
A("gc019a005", 20, protege(25))
A("G091", 30, expoe(25, 2))
A("gc019a007", 30, mais(50, "metade"))
A("gc020a010", 30, escudo(10))
A("gc020a005", 30, custa_vigor(10))
A("G089", 40, se_expoe(25))
A("G090", 50, recuo(25))
A("G092", 0, torcida(10))
A("G093", 40, mais(50, "torcida"))
A("palma_celeste", 50, defesa_fraca(), extra=10)

# ---------------------------------------------------------------- Fogo
A("G001", 0, mais(50, "chamusca"))
A("gc019a002", 20, dreno(25))
A("gc019a010", 30, suporte_barato(20))
A("G002", 30, chance("chamusca", 25))
A("fogo_fatuo", 30, chance("chamusca", 25), garantido("chamusca", "ilusao", preco=10))
A("gc019a001", 50, cura(10, "aliado"))
A("G142", 40, prende(2))
A("N001", 40, devolve(50), extra=0)
A("G003", 40, vigor_perdido(100))
A("gc020a007", 40, queima(10, 2))
A("G144", 40, mais(100, "chamusca", preco=20, gasta="estado"))
A("gc019a006", 40, acertos(3))
A("G004", 50, expoe(25, 2, "fisico"))
A("gc019o004", 40, marca_especial("Deixa a Brasa Regeneradora por 2 rodadas: o próximo golpe físico diferente que acertar recupera 10% do Vigor.", 10), extra=10)
A("gc019a008", 50, atrasa(25, 2))
A("G005", 60, quebra(50))
A("G006", 0, chance("chamusca", 25))
A("G008", 30, acertos(2))
A("G007", 20, ou("chamusca", tira_folego(10), tira_folego(30), "30 se estiver com Chamusca"))
A("gc018o004", 30, primeiro())
A("cococombustao", 30, chance("chamusca", 50), extra=10)
A("N002", 40, enfraquece(25, 2))
A("gc015o004", 40, protege(50))
A("N004", 40, so_na("sol", folego(20)))
A("gc015o005", 50, invoca("sol"))
A("G009", 50, mais(50, "menos_vigor"))
A("penas_de_brasa", 60, acertos(3), chance_por_acerto("chamusca", 25), extra=20)
A("gc018o005", 50, mais(50, "veneno"))
A("G010", 50, gasta_tudo())
A("ave_fenix", 80, mais(50, "renasceu"), extra=30)
A("gc028o005", 70, por_aliado(25, 100, "caidos"), extra=10)

# ---------------------------------------------------------------- Ar
A("G057", 0, acertos(2))
A("G058", 30, certeiro())
A("gc016o003", 30, primeiro_no("ventania"))
A("gc019a003", 40, enfraquece(25, 2))
A("gc024o004", 40, primeiro(), esquiva(25, 2))
A("laminas_de_vento", 40, acerto_extra(50))
A("G059", 30, repete(25, 100))
A("gc019a009", 40, chance("tontura", 25))
A("G060", 50, esquiva(50, 1, preco=20))
A("danca_dos_vendavais", 60, ataques(25, 2), agilidade(25, 2), extra=20)
A("G061", 60, mais(50, "ferido"))
A("julgamento_dos_ceus", 80, mais(25, "bem_mais_agil"), extra=30)
A("gc027o003", 40, primeiro_se("sem_sol"))
A("G062", 0, mais(50, "ventania"))
A("colapso_sonoro", 40, chance("tontura", 50))
A("G063", 20, tira_folego(10))
A("N017", 30, mais(50, "folego_baixo"))
A("G064", 30, mais(50, "menos_folego"))
A("N019", 40, eco(50))
A("ORIG_CONTRAPONTO", 40, marca_especial("O próximo ataque do adversário causa 25% menos dano (50% se usar o Eco Submerso).", 10))
A("G065", 50, mais(50, "algum_clima", gasta="clima"))
A("gc023o003", 60, ignora_defesa(25, "ventania"))
A("G066", 70, limpa())

# ---------------------------------------------------------------- Elétrico
A("choque_estatico", 30, chance("choque", 100))
A("G071", 0, mais(50, "choque"))
A("rele_luminoso", 40, bate_e_volta())
A("gc020a002", 20, ataques(25))
A("G072", 30, chance("choque", 25))
A("gc020a008", 30, tira_folego(10))
A("G073", 40, folego(20))
A("gc020o004", 40, marca_especial("O próximo ataque do adversário gasta 10 de fôlego a mais (20 se o usuário estiver abaixo da metade do Vigor).", 10))
A("G074", 50, acertos(2))
A("gc020a004", 50, mais(50, "encarecido"))
A("gc020o005", 70, mais(25, "apanhou"), marca_especial("Nesse caso, também ganha um escudo de 10% do Vigor.", 0), extra=10)
A("G075", 70, mais(50, "chuva"))
A("G076", 0, folego(10))
A("estalo_voltaico", 40, acertos(2), extra=-10)
A("gc015o003", 30, expoe(25, 2, "magico"))
A("G077", 30, bote())
A("G078", 40, mais(50, "combo_eletrico"))
A("O01304", 40, chance("tontura", 25))
A("G079", 50, mais(50, "lerdo"))
A("G080", 70, mais(50, "raios"))
A("julgamento_dos_raios", 80, mais(50, "choque", gasta="estado"), extra=20)

# ---------------------------------------------------------------- Água
A("G015", 0, mais(50, "afogado"))
A("G016", 20, atrasa(25, 2))
A("O01403", 30, enfraquece(25))
A("N005", 40, rouba_folego(10))
A("G018", 40, ou("afogado", tira_folego(20), tira_folego(40), "40 se estiver Afogado"))
A("G017", 30, usa_defesa())
A("G019", 60, usa_defesa(), mais(50, "mais_folego"))
A("punho_da_fortaleza", 70, usa_defesa(), protege(25), extra=10)
A("G020", 0, primeiro())
A("G022", 30, chance("afogamento", 50))
A("prisao_abissal", 60, chance("afogamento", 100), invoca("chuva"))
A("G021", 20, so_na("chuva", bruto("Recupera 10% do Vigor.", {"tipo": "cura", "alvo": "usuario", "fracao": 0.1}, preco=10)))
A("N008", 30, mais(50, "sem_folego"))
A("ORIG_ARPEJO", 30, marca_especial("Deixa o Eco Submerso no adversário por 2 rodadas: o próximo golpe mágico de Ar do usuário causa +25% de dano.", 10))
A("estalo_das_branquias", 30, mais(50, "curado"))
A("diluvio_branquial", 50, E("Na Chuva, acerta 2 vezes (a 2ª com metade do dano).", 10,
                            {"acertos_se": {"se": {"clima": "chuva"}, "acertos": 2, "fracao_segundo": 0.5}}))
A("gc016o005", 50, mais(50, "algum_clima"))
A("G023", 50, prende(2))
A("G024", 70, mais(25, "chuva", preco=0))
A("gc029o005", 70, gasta_emendas(25, 100), extra=10)

# ---------------------------------------------------------------- Terra
A("O01303", 30, acertos(2))
A("G043", 0, mais(50, "tonto"))
A("O01405", 50, acertos_ate(5, 50))
A("G044", 30, atrasa(50, 2, preco=20))
A("gc017o003", 30, dreno(50))
A("gc020o003", 30, mais(50, "apanhou"))
A("gc025o003", 30, devolve(50, "fisico", 25))
A("prisao_das_areias", 40, prende(2), extra=10)
A("N015", 40, ignora_defesa(50))
A("gc019a004", 40, protege(25, 2, "fisico"))
A("gc020a003", 40, protege(50))
A("G045", 30, mais(50, "mais_vigor"))
A("impacto_blindado", 30, usa_defesa())
A("gc020a006", 40, enfraquece(25))
A("N013", 30, por_ultimo())
A("gc024o003", 40, marca_especial("O bastão cresce 2 tamanhos de uma vez.", 10))
A("G046", 50, age_depois(), extra=0)
A("gc020a001", 40, expoe(25, 1, "fisico"))
A("punho_das_dunas", 60, chance("tontura", 50))
A("gc020a009", 60, E("Abaixo da metade do Vigor, gasta só 30 de fôlego.", 10, {"barato_ferido": 30}), extra=10)
A("G047", 60, atravessa())
A("gc024o005", 70, certeiro_se("bastao_maximo"), extra=10)
A("sepultamento_do_deserto", 80, mais(50, "preso"), invoca("areia"), extra=30)
A("G048", 0, mais(50, "areia"))
A("G049", 30, expoe(25, 2, "magico"))
A("N016", 40, mais(100, "usou_suporte", preco=20))
A("G050", 40, mais(50, "mais_lento"))
A("O01305", 50, invoca("areia"))
A("G051", 50, chance("tontura", 25))
A("G052", 70, nao_repete())
A("gc025o005", 70, por_aliado(10, 50, "de_pe"), extra=10)
A("gc026o005", 70, bruto("Dispara na hora todas as armadilhas que estão no terreiro do adversário.", {"tipo": "dispara_armadilhas"}, preco=20))
A("gc029o003", 30, usa_defesa_magica())
A("gc032o003", 40, mais(50, "adaptado"))
A("gc032o005", 80, melhor_elemento(), extra=10)

# ---------------------------------------------------------------- Escuridão
A("bote_no_breu", 30, mais(50, "com_estado"))
A("rasante_ressonante", 30, ataques(50))
A("luz_apagada", 50, esquiva(50, 1, preco=20))
A("vulto_na_janela", 30, enfraquece(25))
A("vela_soprada", 40, mais(50, "ferido"))
A("troco_no_escuro", 40, mais(50, "apanhou"))
A("gc021o005", 70, mais(50, "selo", gasta="marca"), extra=10)
A("gc027o005", 80, atravessa("eclipse"), extra=10)
A("carta_na_manga", 0, mais(50, "nao_acertou"))
A("gc031o004", 40, primeiro())
A("gc031o005", 80, acerta_2_se("ilusao"), extra=10)
A("gc041o005", 80, quedas(20, 40, 70))

# ---------------------------------------------------------------- Gelo
# o Gelo também castiga quem ficou lento com um básico sem fôlego (o Congelamento passa rápido demais para servir de alvo)
A("gc041o003", 40, atrasa(25, 2))
A("lasca_de_gelo", 0, mais(50, "lerdo"))
A("sopro_polar", 20, atrasa(25, 2))
A("estalactite", 30, chance("congelamento", 25, preco=20))
A("avalanche", 50, mais(50, "depois"))
A("espora_de_granizo", 40, acertos(3))
A("gc030o003", 20, primeiro())
A("gc030o005", 80, so_garantido("congelamento", "geada"))

# ---------------------------------------------------------------- Planta
A("espinho_venenoso", 30, chance("veneno", 100))
A("G029", 0, mais(50, "veneno"))
A("G030", 20, chance("veneno", 25))
A("N012", 30, usa_defesa())
A("G031", 40, protege(25, 2))
A("G032", 50, E("Acerta 2 vezes quem está Envenenado (a 2ª com metade do dano).", 10,
                {"acertos_se": {"se": {"alvo_estado": "Envenenamento"}, "acertos": 2, "fracao_segundo": 0.5}}))
A("G033", 60, ignora_defesa(50))
A("G034", 0, dreno(25))
A("rajada_de_espinhos", 50, acertos(2))
A("G035", 20, chance("tontura", 25))
A("gc018o003", 30, chance("chamusca", 50))
A("gc021o003", 30, chance("veneno", 50), E("Se já estiver Envenenado, o veneno piora na hora.", 0,
                                          efeitos=[{"tipo": "veneno_avanca", "estagios": 1, "se": {"alvo_estado": "Envenenamento"}}]))
A("esporos_venenosos", 40, chance("veneno", 100), extra=10)
A("G036", 40, expoe(25, 2))
A("gc017o005", 50, mais(50, "lerdo"))
A("gc026o003", 30, chance("veneno", 50), garantido("veneno", "mais_agil"))
A("gc028o003", 30, solta())
A("G037", 50, mais(50, "raizes"))
A("gc023o004", 60, invoca("raizes"), extra=10)
A("G038", 70, acertos(3))

# ---------------------------------------------------------------- a subida do Quetzalcocó (Ar)
A("gc023o005", 60, E("+50% de Ataque Mágico e de Agilidade até sair de campo (até 2 vezes).", 50, {}, efeitos=[{"tipo": "ascensao"}]))

# ================================================================ SUPORTES
# ---------------------------------------------------------------- climas e santuários: um por campo, todos iguais no preço
S("G011", 20, clima("sol"))
S("G025", 20, clima("chuva"))
S("G067", 20, clima("ventania"))
S("G053", 20, clima("areia"))
S("G039", 20, clima("raizes"))
S("G081", 20, clima("raios"))
# posturas do campo: só com ele ativo
S("G114", 40, ataques(50, 3), exige="ventania")
S("G111", 40, ataques(50, 3, "fisico"), protege(25, 2), exige="areia",
  curto="Só funciona na Tempestade de Areia. +50% de dano nos próximos 3 ataques físicos e 25% menos nos próximos 2 golpes recebidos.")
S("G113", 40, ataques(50, 2), renova(10, 3), exige="raizes",
  curto="Só no Santuário das Raízes. Os 2 próximos ataques causam +50% de dano. Recupera 10% do Vigor no fim das 3 próximas rodadas.")
S("G115", 40, ataques(50, 3, "magico"), agilidade(25, 3), exige="raios")
S("G117", 40, protege(50, 2), imune(3, "chamusca"), exige="sol")
S("G118", 40, agilidade(50, 3), esquiva(25, 3), exige="ventania")
S("G139", 30, atrasa(50, 3), folego(10), exige="raios")
S("G135", 50, expoe(50, 2, "magico"), exige="ventania")

# ---------------------------------------------------------------- sem elemento
S("concentracao", 0, bruto("Recupera 40 de fôlego. 50% de chance de tirar o estado negativo."))
S("G097", 40, bruto("Tira o estado negativo do bando inteiro.", {"tipo": "cura_estado_bando"}))
S("G098", 30, provoca(3), torcida(25))
S("G099", 30, bruto("Tira todos os redutores do usuário e o solta, se estiver Preso.", {"tipo": "limpa_redutores"}), agilidade(25, 3))
S("G100", 20, bruto("Limpa o terreiro: tira clima, santuário e as armadilhas do seu lado. Se tirou algo, recupera 20 de fôlego.",
                    {"tipo": "dissipa_campo", "limpa_armadilhas": True, "energia": 20}))
S("coro_das_dunas", 40, clima("areia"), ataques(25, 2))
S("elo_regenerativo", 40, renova(10, 4))
S("guarda_do_tatu", 30, devolve(25, menos=50), prioridade=True)
S("jardim_da_discordia", 80, estado("veneno"), enfraquece(25), clima("raizes"),
  curto="Deixa o adversário Envenenado. O próximo ataque dele causa 25% menos dano. Invoca o Santuário das Raízes por 5 rodadas.")
S("polen_revigorante", 50, cura(25, "bando"))
S("revide_das_mares", 50, bruto("O próximo golpe físico recebido causa 50% menos dano e não derruba. Esse dano volta para quem bateu.",
                                {"tipo": "protecao", "gatilho": "fisico", "fisico": 50, "devolve": 1.0,
                                 "sem_esquiva": True, "hp_minimo": 1}))

# ---------------------------------------------------------------- Neutro
S("G094", 20, troca(), torcida(25))
S("G095", 30, cura(10), torcida(25))
S("G101", 40, ataques(50, 3), se_expoe(25, 3))
S("G136", 40, silencia(3))
S("G141", 30, bruto("Rouba todos os bônus do adversário.", {"tipo": "rouba_bonus"}), exige="bonus")
S("gc019a012", 40, cura_ao_apanhar(10, 3))
S("gc019a025", 30, bruto("Trégua: os 2 próximos ataques de cada lado causam 50% menos dano.",
                         mod("alvo", dano=-50, ataques=2), mod("usuario", dano=-50, ataques=2)))
S("gc020a016", 0, bruto("Recupera todo o fôlego.", {"tipo": "energia", "alvo": "usuario", "quanto": 100}), se_expoe(50))

# ---------------------------------------------------------------- Fogo
S("G012", 30, castiga("fisico", 25, "chamusca"))
S("G013", 30, estado("chamusca"))
S("G014", 40, cura_no(25, "sol", 50))
S("G106", 40, ataques(25, 3, "fisico"), protege(25, 1, "fisico"))
S("G119", 40, ataques(50, 2), paga_vigor(10, 2))
S("G131", 30, bruto("Rouba 25 de Torcida do adversário.", {"tipo": "torcida", "quanto": -25, "de": "alvo"}, {"tipo": "torcida", "quanto": 25}),
  enfraquece(25))
S("G143", 50, espinhos(10, 4))
S("N003", 40, protege(25, 3, "magico"), imune(3, "chamusca"))
S("gc019a011", 40, bruto("Ninho por 4 rodadas: quem estiver em campo do seu lado recupera 5% do Vigor em cada uma, mesmo depois de trocar.",
                         {"tipo": "armadilha", "lado": "proprio", "cura_rodada": 0.05, "rodadas": 4}))
S("gc019a013", 40, nao_cai())
S("gc019a014", 50, cura(25), protege(25))
S("gc019a015", 40, cura(50), estado("chamusca", "usuario"))
S("gc019a016", 40, bruto("O aliado da reserva com menos Vigor ganha um escudo de 25% do Vigor até ele quebrar.",
                         {"tipo": "em", "quem": "reserva", "efeitos": [{"tipo": "escudo", "fracao": 0.25, "rodadas": 0}]}))
S("gc019a018", 40, bruto("Passa o estado negativo do usuário para o adversário. Sem estado, recupera 25% do Vigor.",
                         {"tipo": "passa_estado", "senao_cura": 0.25}))
S("gc019a019", 40, bruto("Dá 25% do próprio Vigor, e o aliado da reserva com menos Vigor recupera 50%.",
                         {"tipo": "sacrificio", "fracao": 0.25},
                         {"tipo": "em", "quem": "reserva", "efeitos": [{"tipo": "cura", "fracao": 0.5}]}))
S("gc019a020", 60, cura(10, "bando"), torcida(25))
S("gc019a021", 30, proximo_aliado("recupera 25% do Vigor quando acertar o primeiro ataque",
                                  mod={"cura_ao_acertar": 0.25}))
S("gc019a023", 40, proximo_aliado("recebe 50% menos dano nos 2 próximos golpes", mod={"recebido": -50, "recebidos": 2}))
S("gc019a024", 30, espelho())
S("gc019o003", 50, bruto("Tira o estado negativo do bando inteiro.", {"tipo": "cura_estado_bando"}), cura(25, "aliado"))
S("gc019o005", 70, bruto("Uma vez por Rinha: um aliado caído volta para a reserva com 50% do Vigor. Custa 50% do Vigor do Renacocó.",
                         {"tipo": "ressuscita", "fracao": 0.5, "custo": 0.5}))
S("gc028o004", 40, torcida(25), proximo_aliado("causam +50% de dano no primeiro ataque", cargas=2, mod={"dano": 50, "ataques": 1}))

# ---------------------------------------------------------------- Ar
S("G068", 30, esquiva(25, 3), ao_esquivar(20))
S("G069", 30, troca("que entra com +25% de Agilidade por 2 rodadas", mod_entrante={"atributos": {"VELOCIDADE": 25}, "rodadas": 2}), prioridade=True)
S("G070", 40, armadilha("perde 20 de fôlego", energia=-20))
S("G105", 40, agilidade(50, 0))
S("G108", 40, bote(50))
S("G123", 40, enfraquece(25, 3))
S("G129", 50, estado("tontura"))
S("N018", 30, bruto("Varre as armadilhas do seu lado.", {"tipo": "limpar_armadilhas", "silencioso": True}), troca())
S("gc019a017", 40, bruto("Tira o estado negativo do usuário ou de um aliado da reserva. Quem se curou ganha +25% de Agilidade por 2 rodadas.",
                         {"tipo": "em", "quem": "proprio_ou_reserva", "estado": "*", "senao": "proprio",
                          "efeitos": [{"tipo": "limpa_estado", "estado": "*"}, mod("usuario", atributos={"VELOCIDADE": 25}, rodadas=2)]}))
S("gc019a022", 40, proximo_aliado("ganha +25% de esquiva e de Agilidade por 3 rodadas",
                                  mod={"esquiva": 25, "atributos": {"VELOCIDADE": 25}, "rodadas": 3}))
S("gc027o004", 40, protege(50), bruto("O Eclipse Total vale por 2 ataques.", {"tipo": "eclipse_duplo"}), prioridade=True)

# ---------------------------------------------------------------- Elétrico
S("G082", 0, folego(20), ataques(25))
S("G083", 40, armadilha("fica em Choque", estado="Paralisia"))
S("G084", 30, castiga("magico", 25, "choque"))
S("G103", 30, ataques(50, 1, "magico"))
S("G110", 50, dois_acertos(2))
S("G125", 40, expoe(25, 3, "fisico"))
S("G132", 40, tira_folego(50), exige="estado")
S("cortina_cintilante", 40, troca("que recebe 50% menos dano no próximo golpe", mod_entrante={"recebido": -50, "recebidos": 1}))
S("gc020a014", 30, bruto("O próximo golpe recebido causa 25% menos dano e devolve 20 de fôlego.",
                         {"tipo": "protecao", "gatilho": "qualquer", "fisico": 25, "magico": 25, "energia": 20}))
S("gc020a015", 30, proximo_aliado("gasta 30 de fôlego a menos em cada um dos 2 primeiros ataques", mod={"custo": -30, "ataques": 2}))
S("gc020a017", 30, bruto("Quem der o próximo golpe físico no usuário perde 50% de Agilidade por 3 rodadas.",
                         {"tipo": "protecao", "gatilho": "fisico", "mod_atacante": {"atributos": {"VELOCIDADE": -50}, "rodadas": 3}}))
S("gc020a018", 20, folego_rodada(20, 3))
S("gc020a020", 20, bruto("Troca o estado negativo do usuário por 40 de fôlego.", {"tipo": "limpa_estado", "estado": "*", "energia": 40}))
S("gc020a022", 40, proximo_aliado("causa +25% de dano nos 3 primeiros ataques", mod={"dano": 25, "ataques": 3}))
S("gc020a023", 40, sem_ar(3))
S("gc020a025", 40, devolve(50, "magico", 25))

# ---------------------------------------------------------------- Água
S("G026", 30, protege(50, 1, "magico"))
S("G027", 40, troca("que recupera 25% do Vigor", cura_entrante=0.25))
S("G028", 50, cura(50, "aliado"))
S("G104", 40, protege(25, 0, "magico"))
S("G107", 50, ataques(25, 3, "magico"), protege(25, 3, "magico"))
S("G112", 60, clima("chuva"), renova(10, 5, "chuva"))
S("G122", 30, estado("afogamento"))
S("G130", 30, custo_dele(10, 3))
S("G137", 40, prende(3), atrasa(25, 3))
S("N006", 40, armadilha("fica Afogado", estado="Afogamento"))
S("N007", 50, cura(25), limpa())
S("ORIG_ARIA", 40, bruto("Ganha um escudo de 25% do Vigor por 2 rodadas (50% se fechar uma melodia).", {"tipo": "escudo", "fracao": 0.25, "rodadas": 2}))
S("gc016o004", 30, imune(4))

# ---------------------------------------------------------------- Terra
S("G054", 30, protege(50, 1, "fisico"))
S("G055", 40, armadilha("perde 10% do Vigor", dano=0.1, cargas=3))
S("G056", 30, troca("que recebe todos os bônus do usuário", passa_bonus=True))
S("G102", 40, protege(25, 0, "fisico"))
S("G116", 40, bruto("O próximo ataque físico causa +100% de dano. Até lá, os golpes recebidos causam +25%.",
                    mod("usuario", dano=100, dano_categoria="fisico", recebido=25, ataques=1)))
S("G124", 30, tira_folego(30))
S("G126", 40, atrasa(25, 3), expoe(25, 2, "fisico"))
S("G128", 40, expoe(50, 2), exige="estado")
S("N014", 40, protege(50, 3), bruto("Fica Preso por 3 rodadas: não troca nem esquiva.", {"tipo": "prender", "rodadas": 3, "alvo": "usuario"}))
S("O01404", 40, protege(50, 2), perde_agilidade(25, 3))
S("gc020a011", 30, protege(25, 4, "magico"))
S("gc020a012", 40, escudo(25))
S("gc020a013", 30, bruto("O próximo golpe físico recebido causa 25% menos dano. Depois dele, o próximo ataque do usuário causa +50%.",
                         {"tipo": "protecao", "gatilho": "fisico", "fisico": 25, "mod_proprio": {"dano": 50, "ataques": 1}}))
S("gc020a019", 30, limite(25, 2))
S("gc020a021", 40, armadilha("fica Tonto", estado="Tontura"))
S("gc020a024", 30, sem_cura(3), expoe(25))
S("gc025o004", 40, provoca(2), enfraquece(50, 2))
S("gc032o004", 40, adaptar())
S("gc029o004", 40, protege(50), bruto("Ele vale por 2 Emendas de Ouro.", {"tipo": "emenda_dupla"}), prioridade=True)

# ---------------------------------------------------------------- Escuridão
S("ruido_branco", 30, enfraquece(50))
S("gc031o003", 40, ilusao(), nao_repete())
S("fumaca_e_espelhos", 40, faz_errar(25, 3))
S("cai_a_noite", 20, clima("sombras"))
S("gc041o004", 40, acorda_asa(), clima("sombras"))
S("truque_trocado", 40, troca("que entra com uma ilusão", ilusao_entrante=True), prioridade=True)
S("gc021o004", 40, prende(3), bruto("Enquanto isso, perde 5% do Vigor por rodada.", mod("alvo", dreno_rodada=0.05, sem_dono=True, rodadas=3)))

# ---------------------------------------------------------------- Planta
S("G040", 40, armadilha("fica Envenenado", estado="Envenenamento"))
S("G041", 40, cura_no(25, "raizes", 50))
S("G042", 40, protege(25, 3))
S("G109", 50, protege(25, 0), sem_redutor())
S("G121", 30, atrasa(50, 3))
S("G127", 40, bruto("Arranca as proteções, o escudo e os bônus de defesa do adversário.", {"tipo": "arranca_defesas"}), expoe(25, 2),
  curto="Arranca as proteções, o escudo e os bônus de defesa do adversário. Os 2 próximos golpes nele causam +25% de dano.")
S("G133", 40, expoe(25, 3, "magico"))
S("G138", 40, suga(10, 3))
S("armadilha_de_cipos", 40, armadilha("fica Preso por 2 rodadas e perde 25% de Agilidade", prende=2, mod={"atributos": {"VELOCIDADE": -25}, "rodadas": 2}))
S("gc017o004", 40, proximo_aliado("recuperam 25% do Vigor", cargas=2, cura=0.25))
S("gc026o004", 40, armadilha("perde 50% de Agilidade por 2 rodadas", mod={"atributos": {"VELOCIDADE": -50}, "rodadas": 2}))

# ---------------------------------------------------------------- Gelo
S("espelho_de_gelo", 40, devolve(50, "magico", 50))
S("inverno_nos_ossos", 50, estado("congelamento"))
S("primeira_neve", 20, clima("nevasca"))
S("gc030o004", 40, bruto("Por 3 rodadas, quem estiver em campo do seu lado recebe 25% menos dano, mesmo depois de trocar.",
                         {"tipo": "armadilha", "lado": "proprio", "recebido": -25, "rodadas": 3}))

# ================================================================ PASSIVAS (nome novo ou None, texto)
PASSIVAS = {
    1: (None, "Uma vez por Rinha, ao cair, o Pirococó renasce com 10% do Vigor e causa +25% de dano nos 3 próximos ataques."),
    2: (None, "Recebe 10% menos dano. A cada golpe que aguenta, recupera 10 de fôlego. Na Chuva, recupera 5% do Vigor por rodada."),
    3: (None, "Sempre que um inimigo sofre dano de veneno, a Esporocó recupera 10% do Vigor."),
    4: (None, "Cada ataque físico gasta 10% do Vigor do Cocórak e causa +25% de dano. Na Tempestade de Areia, não gasta Vigor."),
    5: (None, "+25% de esquiva. Depois de se esquivar, o próximo ataque causa +50% de dano."),
    6: (None, "Quando um ataque Elétrico acerta 2 vezes, o adversário fica em Choque. Causa +25% de dano em quem está em Choque."),
    7: (None, "A carapaça segura 25% do dano de todo golpe físico."),
    8: (None, "No começo da próxima ação, recupera 25% do dano que levou (50% na Chuva)."),
    9: (None, "Entra em campo com 1 luz e acende mais 1 a cada golpe (até 3). Cada luz dá +25% de dano. Na troca, quem entra leva as luzes por 2 "
              "ataques."),
    10: (None, "Ao entrar em campo, marca o adversário como Presa Localizada por 3 rodadas: ele não esquiva e recebe +25% de dano do bando "
               "inteiro."),
    11: (None, "Cada golpe físico recebido tira 10% do Vigor de quem bateu e deixa um espinho: quem entrar por troca perde 5% por espinho (até 25%)."),
    12: (None, "Cada golpe recebido tem 25% de chance de deixar Chamusca em quem bateu."),
    13: (None, "Golpes mágicos de Terra e de Elétrico causam +25% de dano."),
    14: (None, "Cada golpe físico que acerta abre a armadura do adversário: ele recebe +10% de dano físico (até +50%), até sair de campo."),
    15: ("Indução Incandescente", "Entra na Rinha com 1 carga: o próximo golpe mágico de Fogo ou Elétrico causa +50% de dano e devolve 10 "
                                  "de fôlego. Recarrega ao levar um golpe ou ao usar um desses golpes sem carga."),
    16: (None, "Golpes de suporte gastam metade do fôlego."),
    17: (None, "Aprende com a pancada: golpes do mesmo tipo (físico ou mágico) do último que levou causam 25% menos dano."),
    18: (None, "Golpes mágicos causam +50% de dano em quem está com Chamusca ou Envenenado."),
    19: (None, "Tem 3 chamas por Rinha: sem o Vigor cheio, queima uma no fim da rodada e recupera 5%. As curas dele rendem +25%."),
    20: (None, "Abaixo da metade do Vigor, causa +25% de dano. Uma vez por Rinha, quando um ataque o deixa com 25% do Vigor ou menos, ganha um escudo de 10%."),
    21: (None, "O Sussurro do Assoalho deixa o Selo da Cabana por 2 rodadas: o adversário recupera metade do Vigor nas curas e perde 5% por "
               "rodada."),
    22: (None, "Cada golpe é uma nota (+5 de fôlego): Água mágica é Dó, Ar mágico é Ré, suporte é Mi. Dó-Ré-Mi: próximo golpe mágico +25%. "
               "Ré-Dó-Mi: o adversário perde 20 de fôlego. Mi-Dó-Ré: os 2 próximos golpes recebidos causam 25% menos dano. Duas melodias "
               "diferentes preparam o Grande Finale (+50%)."),
    23: (None, "Ao entrar em campo pela primeira vez, chama uma Ventania sem fim. Na Ventania, golpes mágicos causam +10% de dano, os de "
               "Planta não enfraquecem e golpes super eficazes causam 50% menos dano nele."),
    24: ("Bastão Indomável", "Nenhum estado negativo pega nele. Cada golpe físico que acerta e cada estado negativo que tentam pôr nele fazem o "
                             "bastão crescer: +25% de dano físico, depois +50%, até sair de campo."),
    25: (None, "Causa +25% de dano em espécies mais pesadas que a dele, e +50% nas que pesam o dobro ou mais."),
    26: ("Laca Venenosa", "Cada golpe físico recebido tem 25% de chance de deixar Envenenado quem bateu. Quem está Envenenado perde 25% de "
                          "Agilidade enquanto ele estiver em campo."),
    27: ("Eclipse Total", "Entra em campo com a Lua no céu. Ataque físico que acerta acende o Sol; mágico, a Lua. Com os dois, recupera 40 de "
                          "fôlego, e o próximo ataque causa +100% de dano e ninguém esquiva. Se derrubar, o Eclipse continua."),
    28: (None, "Entra preso a 3 elos. Cada golpe que dá ou leva parte 1. Sem elos, está livre: causa +25% de dano e nada o deixa Preso, até "
               "sair de campo."),
    29: (None, "Cada golpe que aguenta vira uma Emenda de Ouro: recebe 10% menos dano por emenda (até 50%), até sair de campo."),
    30: ("Zero Absoluto", "Cada golpe mágico que acerta deixa o adversário com Geada por 2 rodadas: ele recebe +25% de dano do bando inteiro e causa "
                          "25% menos. Trocar de galeto tira a Geada."),
    31: ("Ilusão de Penas", "Entra na Rinha com uma ilusão no lugar dele: o próximo golpe que levaria acerta nela e não causa dano. Quando ela se "
                            "desfaz, o próximo ataque dele causa +50% de dano."),
    32: ("Adaptação", "Depois do primeiro golpe de um elemento, recebe 25% menos dano dele; depois do segundo, 50%. Golpe Neutro fura. Um estado "
                      "negativo dura só 1 rodada, e depois não pega mais. Perde tudo ao sair de campo."),
    41: ("Asa Caída", "Abaixo da metade do Vigor, a asa acorda: todo ataque físico que acerta ganha um golpe dela, com metade do dano, e nenhuma cura "
                      "funciona nele. Uma vez por Rinha, o golpe que o derrubaria com a asa dormindo o deixa de joelhos, com 1 de Vigor. Sair de "
                      "campo põe a asa para dormir."),
}

# ================================================================ HÁBITOS: como cada espécie briga quando é indomada (ou de um Mestre)
# (texto que o jogador lê, regras em ordem). Vale a primeira regra cuja condição acontece e que dá para cumprir; sem nenhuma,
# o galeto ataca ao acaso. Condições: as mesmas dos golpes (MotorSuporte.condicao). "golpes": ids em ordem de preferência.
# "usa": mais_forte, mais_caro (junta fôlego até poder), mais_barato, outro_elemento, repete, fisico ou magico (o mais forte desse tipo).
FERIDO = {"usuario_vigor_menor": 0.5}
HABITOS = {
    1: ("Abre chamando o Ensolarado. No sol, usa sempre o golpe mais forte.",
        [{"golpes": ["G011"]}, {"se": {"clima": "ensolarado"}, "usa": "mais_forte"}]),
    2: ("Se protege do tipo de golpe que acabou de levar. Alterne físico e mágico.",
        [{"se": {"usuario_tipo_recebido": "fisico"}, "golpes": ["revide_das_mares", "G054"]},
         {"se": {"usuario_tipo_recebido": "magico"}, "golpes": ["G026"]}]),
    3: ("Se você está sem estado negativo, tenta te envenenar.",
        [{"se": {"alvo_com_estado": False}, "golpes": ["esporos_venenosos", "jardim_da_discordia", "G035"]}]),
    4: ("Só quer o golpe mais caro: junta fôlego parado até poder usar.", [{"usa": "mais_caro"}]),
    5: ("Quando você cai abaixo da metade do Vigor, mergulha com o golpe mais forte.",
        [{"se": {"alvo_vigor_menor": 0.5}, "usa": "mais_forte"}]),
    6: ("Se você está em Choque, solta o golpe mais forte.", [{"se": {"alvo_estado": "Paralisia"}, "usa": "mais_forte"}]),
    7: ("Abaixo da metade do Vigor, se enrola na casca entre um ataque e outro.",
        [{"se": FERIDO, "golpes": ["guarda_do_tatu", "G054", "G042"]}]),
    8: ("Sem Chuva, chama a Chuva antes de qualquer coisa.", [{"golpes": ["G025"]}]),
    9: ("Se você está sem estado negativo, tenta te deixar em Choque.",
        [{"se": {"alvo_com_estado": False}, "golpes": ["choque_estatico", "G072"]}]),
    10: ("Enquanto você é a Presa Localizada, usa o golpe mais forte. Aguente ou troque.",
         [{"se": {"alvo_presa": True}, "usa": "mais_forte"}]),
    11: ("Abre com uma armadilha e só depois ataca.",
         [{"se": {"usuario_estreia": True}, "golpes": ["armadilha_de_cipos", "G055", "G040"]}]),
    12: ("Se você está com Chamusca, morde e te prende em campo.",
         [{"se": {"alvo_estado": "Queimadura", "nao": {"alvo_preso": True}}, "golpes": ["G142"]}]),
    13: ("Alterna os elementos: depois de Terra vem Elétrico, depois de Elétrico vem Terra.", [{"usa": "outro_elemento"}]),
    14: ("Teimoso: repete o mesmo golpe até você trocar de galeto.", [{"usa": "repete"}]),
    15: ("Com a Carga Termoelétrica, usa o golpe mais forte. Sem ela, recarrega com um golpe grátis.",
         [{"se": {"usuario_carga": True}, "usa": "mais_forte"}, {"se": {"usuario_carga": False}, "golpes": ["G076", "G006"]}]),
    16: ("Depois de apanhar, tenta sair do alcance antes de atacar de novo.",
         [{"se": {"usuario_atingido": True}, "golpes": ["G068", "G026"]}]),
    17: ("Construtor: refaz a proteção sempre que ela acaba. Quebre com vários golpes seguidos.",
         [{"golpes": ["G042", "G054"]}]),
    18: ("Primeiro te deixa com um estado negativo, depois usa o golpe mais forte.",
         [{"se": {"alvo_com_estado": False}, "golpes": ["gc018o003", "G013", "G035"]},
          {"se": {"alvo_com_estado": True}, "usa": "mais_forte"}]),
    19: ("Abaixo da metade do Vigor, para de atacar e se cura.", [{"se": FERIDO, "golpes": ["gc019a018", "gc019o003"]}]),
    20: ("Abaixo da metade do Vigor, fica furioso: só usa o golpe mais forte.", [{"se": FERIDO, "usa": "mais_forte"}]),
    21: ("Põe o Selo da Cabana em você e depois solta o golpe mais forte. Troque para se livrar do Selo.",
         [{"se": {"alvo_marca": "Selo da Cabana"}, "golpes": ["gc021o005"]},
          {"se": {"alvo_marca": "Selo da Cabana"}, "usa": "mais_forte"},
          {"se": {"nao": {"alvo_marca": "Selo da Cabana"}}, "golpes": ["gc021o003"]}]),
    22: ("Canta sempre Dó-Ré-Mi: um golpe de Água, um de Ar e um suporte.",
         [{"se": {"usuario_partitura": ""}, "golpes": ["ORIG_ARPEJO", "G022", "G021", "G020"]},
          {"se": {"usuario_partitura": "D"}, "golpes": ["ORIG_CONTRAPONTO", "G064", "G063", "G062"]},
          {"se": {"usuario_partitura": "DR"}, "golpes": ["G067", "G025", "concentracao"]}]),
    23: ("Na Ventania, prepara o Cataclismo Celeste. Troque o clima para enfraquecê-lo.",
         [{"se": {"clima": "ventania"}, "golpes": ["gc023o003"]}]),
    24: ("Exibido: com o bastão pequeno, usa golpes baratos. No tamanho máximo, perde uma rodada se gabando e depois só solta o golpe mais forte.",
         [{"se": {"usuario_bastao": 2}, "usa": "mais_forte"}, {"golpes": ["gc024o004"]}, {"usa": "mais_barato"}]),
    25: ("Abre com o Canto Imperial e depois só quer saber do golpe mais forte.",
         [{"se": {"usuario_estreia": True}, "golpes": ["gc025o004"]}, {"usa": "mais_forte"}]),
    26: ("Só ataca com o palco armado: arma uma armadilha e, com ela no chão, usa o golpe mais forte. Varra o terreiro para atrasá-lo.",
         [{"se": {"alvo_armadilha": False}, "golpes": ["gc026o004", "armadilha_de_cipos", "G040"]},
          {"se": {"alvo_armadilha": True}, "usa": "mais_forte"}]),
    27: ("Alterna físico e mágico. No Eclipse Total, solta o golpe mais forte. Derrube-o antes ou troque por quem aguenta magia.",
         [{"se": {"usuario_eclipse": True}, "usa": "mais_forte"},
          {"se": {"usuario_sol": False}, "golpes": ["gc027o003", "G057"]}, {"se": {"usuario_sol": False}, "usa": "fisico"},
          {"se": {"usuario_sol": True}, "golpes": ["G066", "G064", "G063", "G062"]}, {"se": {"usuario_sol": True}, "usa": "magico"}]),
    28: ("Só revida de verdade: depois de apanhar, usa o golpe mais forte.", [{"se": {"usuario_atingido": True}, "usa": "mais_forte"}]),
    29: ("Junta 3 Emendas de Ouro e devolve tudo na Maré de Ouro. Termine antes ou se proteja do golpe mágico.",
         [{"se": {"usuario_emendas": 3}, "golpes": ["gc029o005"]}]),
    30: ("Cobre você de Geada e guarda fôlego até poder soltar a Aurora de Diamante. Troque de galeto para tirar a Geada antes.",
         [{"se": {"alvo_marca": "Geada"}, "golpes": ["gc030o005"]}, {"golpes": ["lasca_de_gelo", "crina_poderosa"]}]),
    31: ("Refaz a ilusão sempre que ela some e ataca de trás dela. Fure com golpes que acertam mais de uma vez.",
         [{"se": {"usuario_ilusao": False}, "golpes": ["gc031o003"]}, {"se": {"usuario_ilusao": True}, "usa": "mais_forte"}]),
    32: ("Estudioso: primeiro se adapta ao seu elemento, depois junta fôlego e solta o golpe mais forte. Bata com golpe Neutro ou troque por um galeto de outro elemento.",
         [{"se": {"usuario_adaptado": False}, "golpes": ["gc032o004"]}, {"usa": "mais_caro"}]),
    41: ("Duelista: primeiro uiva e acorda a asa, depois vem com o golpe mais forte. Bata nele enquanto uiva.",
         [{"se": {"usuario_asa": False}, "golpes": ["gc041o004"]}, {"usa": "mais_forte"}]),
}

# ================================================================ ESTADOS E CAMPOS
ESTADOS = {
    "Queimadura": "Perde 10% do Vigor por rodada e causa 25% menos dano.",
    "Envenenamento": "Perde 10% do Vigor por rodada. A cada 2 rodadas piora: 20%, depois 30%.",
    "Afogamento": "Em vez de recuperar 20 de fôlego por rodada, perde 20.",
    "Tontura": "25% de chance de o golpe falhar. Se for um ataque, ele perde Vigor.",
    "Paralisia": "25% de chance de perder a vez e 25% menos Agilidade.",
    "Congelamento": "Perde a próxima vez e descongela. Golpe de Fogo derrete na hora. Depois, 3 rodadas sem congelar de novo.",
}

CAMPOS = {
    "chuva": {}, "ensolarado": {}, "ventania": {}, "tempestade_areia": {},
    "santuario_raizes": {"dano_por_elemento_do_golpe": {"Planta": 0.25}, "cura_fim_rodada_por_elemento": {"Planta": 0.05}},
    "santuario_raios": {"dano_por_elemento_do_golpe": {"Elétrico": 0.25}},
    # Gelo e Escuridão, desde a 0.16.0: a neve endurece o chão (Terra perde força) e protege quem é de Gelo; na sombra, quem é dela anda mais depressa
    "nevasca": {"dano_por_elemento_do_golpe": {"Gelo": 0.25, "Terra": -0.25}, "defesa_por_elemento_da_especie": {"Gelo": {"DEFESA_FISICA": 0.1}}},
    "santuario_sombras": {"dano_por_elemento_do_golpe": {"Escuridão": 0.25}, "defesa_por_elemento_da_especie": {"Escuridão": {"VELOCIDADE": 0.1}}},
}
