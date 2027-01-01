package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.chefe.ChefeNoMundo;
import br.galetocraft.chefe.ChefesNoMundo;
import br.galetocraft.chefe.Presenca;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.NivelNaMira;
import br.galetocraft.client.mapa.Figuras;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.tela.TelaEstandarte;
import br.galetocraft.client.tela.TelaMapa;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.Chefe;
import br.galetocraft.rinha.Chefes;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.Estandarte;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Mote;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.texto.Textos;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * As peças que todo chefe usa, no jogo de verdade: o corpo no mundo (maior, com nome, no mapa, que ninguém captura nem empurra e que não é
 * salvo), a barra com riscos, a luta que muda em cada risco, o ajudante, a porta da casa, o Vigor dividido com outras Rinhas, o Bando de
 * cinco e os troféus no estandarte. GALETO_CHEFES=corpo,dono,... roda só algumas partes.
 */
public final class ChefesCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_CHEFES", "").split(","));
	private static final AtomicInteger TOCOU = new AtomicInteger(), LANCOU = new AtomicInteger(), PEGOU = new AtomicInteger();
	private static boolean registrado;

	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		final String lingua = palco.lingua(System.getenv().getOrDefault("GALETO_LINGUA", "pt_br"));
		palco.fazerNoCliente(mc -> MapaCena.normal());
		parte("corpo", this::corpo);
		parte("dono", this::dono);
		parte("lenda", this::lenda);
		parte("rei", this::rei);
		parte("casa", this::casa);
		parte("poco", this::poco);
		parte("cinco", this::cinco);
		parte("trofeus", this::trofeus);
		palco.limpar();
		palco.fazerNoServidor(p -> {
			Trofeus.testePor(p, List.of());
			Estandarte.testePor(p, Estandarte.PADRAO);
		});
		palco.lingua(lingua);
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		palco.limpar();
		palco.bando("cocorak:60", "cocorrego:60", "esporoco:60", "pirococo:60", "cocorion:60");
		palco.fazerNoServidor(p -> Trofeus.testePor(p, List.of()));
		acao.run();
	}

	// ------------------------------------------------------------------ o corpo no mundo

	/** Um chefe só desta cena: anota quem tocou nele e quem lançou contra ele. */
	private static void registrar() {
		if (registrado)
			return;
		registrado = true;
		ChefesNoMundo.registrar("prova", new ChefeNoMundo() {
			@Override
			public Component nome(String quem) {
				return Component.literal("Hotaru");
			}

			@Override
			public void lancar(ServerPlayer jogador, GaloEntity corpo, String quem) {
				LANCOU.incrementAndGet();
			}

			@Override
			public void tocar(ServerPlayer jogador, GaloEntity corpo, String quem) {
				TOCOU.incrementAndGet();
			}

			@Override
			public boolean visivel(String quem) {
				return !quem.endsWith("escondido");
			}
		});
	}

	private GaloEntity nascer(ServerPlayer p, String quem, String especie, float tamanho, double x, double z) {
		return ChefesNoMundo.nascer((ServerLevel) p.level(), quem, especie, Palco.galeto(especie + ":60", p.getRandom()).individuo(), new Vec3(x, -60, z), 180, tamanho, 0);
	}

	private static GaloEntity doCliente(net.minecraft.client.Minecraft mc, int id) {
		return (GaloEntity) mc.level.getEntity(id);
	}

	private void corpo() {
		registrar();
		TOCOU.set(0);
		LANCOU.set(0);
		palco.comando("time set midnight");
		palco.esperar(5);
		final int id = palco.noServidor(p -> nascer(p, "prova:vagalo", "vagalo", 1.5f, 0.5, 4.5).getId());
		final int escondido = palco.noServidor(p -> nascer(p, "prova:escondido", "cabacoco", 1, 9.5, 6.5).getId());
		palco.comando("summon galetocraft:vagalo 2.7 -60 4.5 {Rotation:[180f,0f],NoAI:1b}");
		palco.comando("tp @p 0.5 -60 0.5 0 12");
		palco.esperar(30);
		palco.conferirIgual(null, palco.noServidor(p -> ChefesNoMundo.nascer((ServerLevel) p.level(), "ninguem:x", "vagalo", Palco.galeto("vagalo:5", p.getRandom()).individuo(), p.position(), 0, 1, 0)),
				"chefe de um tipo que não existe não nasce");
		final double[] alturas = palco.noCliente(mc -> new double[] { doCliente(mc, id).getBbHeight(),
				mc.level.getEntitiesOfClass(GaloEntity.class, mc.player.getBoundingBox().inflate(20), g -> g.papel() == Papel.MATO).getFirst().getBbHeight() });
		palco.conferir(Math.abs(alturas[0] / alturas[1] - 1.5) < 0.01, "o corpo é uma vez e meia o dos outros da espécie: " + alturas[0] + " e " + alturas[1]);
		palco.conferirIgual(Textos.s("mira.nivel", "Hotaru", 60), palco.noCliente(mc -> NivelNaMira.rotulo(doCliente(mc, id)).getString()), "a mira diz o nome dele e o nível");
		palco.conferir(palco.noCliente(mc -> NivelNaMira.alvo() == doCliente(mc, id)), "e ele está na mira");
		palco.foto("corpo_e_um_comum");

		// não dorme (a prova não quis), não sai do lugar e não foge
		final Vec3 antes = palco.noServidor(p -> p.level().getEntity(id).position());
		palco.fazerNoServidor(p -> p.level().getEntity(id).push(1, 0.2, 1));
		palco.esperar(100);
		palco.conferir(palco.noServidor(p -> p.level().getEntity(id).position().distanceTo(antes)) < 0.2, "ele não sai do lugar");
		palco.conferir(!palco.noServidor(p -> ((GaloEntity) p.level().getEntity(id)).isDormindo()), "e não dorme");
		palco.conferir(palco.noServidor(p -> !p.level().getEntity(id).shouldBeSaved()), "o corpo não é salvo no mundo");

		// a mão, a tecla R, o tapa e a Pena
		palco.comando("tp @p 0.5 -60 2.3 0 12");
		palco.esperar(6);
		palco.contexto.getInput().pressMouse(1);
		palco.esperar(6);
		palco.conferirIgual(1, TOCOU.get(), "tocar nele com a mão chama o chefe uma vez");
		palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
		palco.esperar(10);
		palco.conferirIgual(1, LANCOU.get(), "a tecla R também");
		palco.conferirIgual("nenhuma", palco.tela(), "sem abrir a Rinha do mato");
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(10);
		palco.conferir(palco.noServidor(p -> {
			final GaloEntity g = (GaloEntity) p.level().getEntity(id);
			return g.getHealth() == g.getMaxHealth() && g.position().distanceTo(antes) < 0.2;
		}), "o tapa não fere nem espanta");
		palco.fazerNoServidor(p -> {
			PEGOU.set(CapturaPena.tentar(p, new ItemStack(ModItens.PENA_CAPTURA), (GaloEntity) p.level().getEntity(id)) ? 1 : 0);
		});
		palco.esperar(4);
		palco.conferirIgual(0, PEGOU.get(), "a Pena não o pega");
		palco.foto("corpo_pena_nao_pega");

		// o mapa
		palco.esperar(30);
		palco.conferirIgual(List.of(Figuras.Marca.CHEFE), palco.noCliente(mc -> Mapa.radar().vistos().stream().filter(v -> v.quem.getId() == id).map(v -> v.marca).toList()), "o mapa o mostra com o anel de chefe");
		palco.conferirIgual(0L, palco.noCliente(mc -> Mapa.radar().vistos().stream().filter(v -> v.quem.getId() == escondido).count()), "e não mostra o escondido");
		palco.conferirIgual(null, palco.noCliente(mc -> {
			mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, doCliente(mc, escondido).getEyePosition());
			return null;
		}), "olhando para o escondido");
		palco.esperar(6);
		palco.conferirIgual(null, palco.noCliente(mc -> NivelNaMira.alvo() == null ? null : NivelNaMira.alvo().chefe()), "a mira não diz nada");
		palco.foto("mapinha");
		palco.comando("tp @p 0.5 -60 -40.5 0 0");
		palco.esperar(40);
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaMapa()));
		palco.esperar(12);
		palco.foto("mapa_grande");
		palco.fazerNoCliente(mc -> mc.setScreen(null));

		// a presença: nasce perto, some longe
		palco.semNinguem();
		final Presenca presenca = new Presenca();
		final AtomicInteger vezes = new AtomicInteger();
		final java.util.function.Consumer<ServerPlayer> olhar = p -> presenca.olhar((ServerLevel) p.level(), new Vec3(0.5, -60, 20.5), () -> {
			vezes.incrementAndGet();
			return nascer(p, "prova:vagalo", "vagalo", 1.5f, 0.5, 20.5);
		});
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.chegar();
		palco.fazerNoServidor(olhar);
		palco.esperar(3);
		palco.fazerNoServidor(olhar);
		palco.conferirIgual(1, vezes.get(), "de perto, o corpo nasce uma vez só");
		palco.comando("tp @p 0.5 -60 -139.5 0 0");
		palco.chegar();
		palco.fazerNoServidor(olhar);
		palco.conferir(palco.noServidor(p -> presenca.corpo() == null), "a 160 blocos, ele não está mais lá");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.chegar();
		palco.esperar(20);
		palco.conferir(palco.noServidor(p -> Palco.galetos(p).stream().noneMatch(g -> g.papel() == Papel.CHEFE)), "nem ficou um corpo velho para trás");
		palco.fazerNoServidor(olhar);
		palco.conferirIgual(2, vezes.get(), "de volta perto, ele nasce de novo");
		palco.fazerNoServidor(p -> presenca.tirar());
	}

	// ------------------------------------------------------------------ as lutas

	private static Guardado comNome(String especieENivel, ServerPlayer p) {
		return Palco.galeto(especieENivel, p.getRandom());
	}

	private boolean marcar(Desafio.Tipo tipo, String nome, Chefe chefe, Mote mote, int cabem, String... deles) {
		return palco.noServidor(p -> {
			p.teleportTo(0.5, -60, 0.5);
			final Desafio d = new Desafio(tipo, nome, nome, Arrays.stream(deles).map(g -> comNome(g, p)).toList()).em(new Vec3(0.5, -60, 9.5)).comAte(cabem);
			if (chefe != null)
				d.comChefe(chefe);
			if (mote != null)
				d.comMote(mote, null);
			return GerenciadorRinhas.iniciar(p, d, null);
		});
	}

	private boolean abriu(String oQue, boolean comecou) {
		final boolean tela = comecou && palco.esperarAte(60, () -> palco.tela().equals("TelaRinha"));
		palco.conferir(tela, oQue + ": a Rinha abriu");
		if (tela)
			palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		return tela;
	}

	private JsonObject estado() {
		return palco.noCliente(mc -> mc.screen instanceof TelaRinha t ? t.estado() : new JsonObject());
	}

	private JsonObject chefeNaTela() {
		final JsonObject e = estado();
		return e.has("adv") && e.getAsJsonObject("adv").has("chefe") ? e.getAsJsonObject("adv").getAsJsonObject("chefe") : new JsonObject();
	}

	private int riscos() {
		final JsonObject c = chefeNaTela();
		return c.has("riscos") ? c.getAsJsonArray("riscos").size() : -1;
	}

	private String aviso() {
		final JsonObject c = chefeNaTela();
		return c.has("aviso") ? c.get("aviso").getAsString() : "";
	}

	/** Bate até a parte seguinte da luta: o Vigor dele fica um pouco acima do risco, e o próximo golpe o encosta. */
	private void ateOProximoRisco(int limite) {
		final int antes = riscos();
		for (int i = 0; i < limite && LutaDeTeste.suaVez(palco) && riscos() == antes; i++) {
			palco.fazerNoServidor(p -> {
				AcessoRinha.descansarSeus(p);
				AcessoRinha.pertoDoRisco(p);
			});
			LutaDeTeste.jogar(palco, true);
			palco.esperar(4);
		}
		LutaDeTeste.suaVez(palco);
	}

	private void vencer() {
		LutaDeTeste.ateOFim(palco, true);
		palco.esperarAte(400, () -> palco.tela().equals("nenhuma") && !palco.noServidor(GerenciadorRinhas::emCena));
	}

	private void dono() {
		if (!abriu("o Dono", marcar(Desafio.Tipo.DONO, "Hotaru", Chefes.dono("Hotaru", 4), Mote.TORCIDA, 3, "vagalo:50", "faiscoco:50")))
			return;
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual(1, riscos(), "a barra dele tem um risco, na metade");
		palco.conferir(!aviso().isEmpty(), "e o cartão diz o que vale: " + aviso());
		palco.foto("dono_comeco");
		final double altura = palco.noServidor(p -> AcessoRinha.emCampo(p)[1].getScale());
		palco.conferirIgual(1.5, Math.round(altura * 100) / 100.0, "na arena ele é uma vez e meia");
		ateOProximoRisco(12);
		palco.conferirIgual(0, riscos(), "na metade, o risco some");
		palco.conferirIgual("faiscoco", palco.noServidor(p -> AcessoRinha.emCampo(p)[1].especie()), "e o ajudante entra no lugar dele");
		palco.conferirIgual(1.0, Math.round(palco.noServidor(p -> AcessoRinha.emCampo(p)[1].getScale()) * 100) / 100.0, "do tamanho de sempre");
		palco.foto("dono_ajudante");
		vencer();
		palco.conferirIgual("nenhuma", palco.tela(), "vencido o ajudante e o Dono, a Rinha acaba");
		palco.conferirIgual(List.of(), palco.noServidor(p -> Palco.galetos(p).stream().filter(GaloEntity::emRinha).map(GaloEntity::especie).toList()), "e ninguém fica na arena");
	}

	private void lenda() {
		palco.bando("cocorak:80", "cocorrego:80", "esporoco:80");
		palco.comando("weather thunder");
		palco.fazerNoServidor(p -> p.getInventory().setItem(0, new ItemStack(ModItens.PENA_CAPTURA))); // sem Pena, o primeiro lançamento só avisa
		if (!abriu("a Lenda", LutaDeTeste.contraIndomado(palco, "quetzalcoco:80")))
			return;
		palco.esperar(12);
		palco.foto("lenda_canto_1");
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual(2, riscos(), "a barra dela tem dois riscos");
		final String um = aviso();
		palco.foto("lenda_comeco");
		ateOProximoRisco(14);
		palco.conferirIgual(1, riscos(), "a luta mudou no primeiro");
		palco.conferir(!um.equals(aviso()), "e o cartão diz que ela canta: " + aviso());
		palco.foto("lenda_canta");
		ateOProximoRisco(14);
		palco.conferirIgual(0, riscos(), "e no segundo");
		palco.foto("lenda_canto_3");
		vencer();
		palco.conferirIgual(List.of("lenda"), palco.noServidor(Trofeus::de), "vencer a Lenda dá o desenho dela para o estandarte");
		palco.foto("lenda_trofeu");
		palco.comando("weather clear");
	}

	/** O Wukocó em três partes: a nuvem (esquiva), a montanha (areia) e o rei (bastão no máximo). Entre elas ele perde uma rodada se gabando. */
	private void rei() {
		palco.bando("cocorak:80", "cocorrego:80", "esporoco:80");
		palco.fazerNoServidor(p -> p.getInventory().setItem(0, new ItemStack(ModItens.PENA_CAPTURA)));
		if (!abriu("o Wukocó", LutaDeTeste.contraIndomado(palco, "wukoco:80")))
			return;
		palco.esperar(12);
		palco.foto("rei_nuvem");
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual(2, riscos(), "a barra dele tem dois riscos");
		palco.conferirIgual(Textos.s("chefe.rei.aviso.1"), aviso(), "na nuvem, o cartão diz que ele esquiva mais");
		palco.foto("rei_comeco");
		ateOProximoRisco(20); // com a esquiva, alguns golpes passam em branco
		palco.conferirIgual(1, riscos(), "ele desceu da nuvem no primeiro risco");
		palco.conferir(palco.noServidor(p -> AcessoRinha.campo(p, "tempestade_areia")), "e a areia subiu");
		palco.conferirIgual(0, palco.noServidor(p -> AcessoRinha.lado(p, false)).bastao(), "o bastão encolheu");
		palco.conferirIgual(Textos.s("chefe.rei.aviso.gaba"), aviso(), "e o cartão avisa a rodada livre");
		palco.foto("rei_montanha");
		final int meu = palco.noServidor(p -> {
			AcessoRinha.descansarSeus(p);
			AcessoRinha.adversarioAguenta(p);
			return AcessoRinha.lado(p, true).vigor();
		});
		LutaDeTeste.jogar(palco, false);
		palco.esperar(4);
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual(meu, palco.noServidor(p -> AcessoRinha.lado(p, true)).vigor(), "nessa rodada ele só se gaba");
		palco.conferirIgual(Textos.s("chefe.rei.aviso.2"), aviso(), "depois, o cartão diz que a Terra bate mais");
		ateOProximoRisco(20);
		palco.conferirIgual(0, riscos(), "o último risco");
		palco.conferirIgual(2, palco.noServidor(p -> AcessoRinha.lado(p, false)).bastao(), "o Rei já começa com o bastão no tamanho máximo");
		palco.foto("rei_rei");
		vencer();
		palco.conferirIgual(List.of("lenda"), palco.noServidor(Trofeus::de), "vencer o Wukocó também dá o desenho da Lenda");
	}

	private void casa() {
		if (!abriu("a casa", marcar(Desafio.Tipo.DONO, "Casa", Chefes.casa(), null, 3, "cabacoco:50")))
			return;
		LutaDeTeste.suaVez(palco);
		final String aberta = aviso();
		palco.foto("casa_aberta");
		palco.fazerNoServidor(AcessoRinha::adversarioAguenta);
		LutaDeTeste.jogar(palco, true);
		palco.esperar(4);
		LutaDeTeste.suaVez(palco);
		palco.conferir(!aberta.equals(aviso()), "a porta fecha na rodada seguinte: " + aviso());
		palco.foto("casa_fechada");
		final int vigor = palco.noServidor(AcessoRinha::vigorDele);
		LutaDeTeste.jogar(palco, true);
		palco.esperar(4);
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual(vigor, palco.noServidor(AcessoRinha::vigorDele), "fechada, nenhum golpe entra");
		vencer();
	}

	private void poco() {
		final double[] resta = { 10 };
		final AtomicInteger embalos = new AtomicInteger();
		final Chefe.Poco poco = new Chefe.Poco() {
			@Override
			public double resta() {
				return resta[0];
			}

			@Override
			public double inteiro() {
				return 10;
			}

			@Override
			public void tirar(double galetos) {
				resta[0] = Math.max(0, resta[0] - galetos);
			}
		};
		if (!abriu("o de todos", marcar(Desafio.Tipo.MUTIRAO, "Mutirão de prova", Chefes.deTodos("Mutirão de prova", 1.5f, 0, poco, p -> embalos.incrementAndGet(), () -> 1), null, 3, "castoroco:50")))
			return;
		LutaDeTeste.suaVez(palco);
		palco.foto("poco_cheio");
		LutaDeTeste.jogar(palco, true);
		palco.esperar(4);
		LutaDeTeste.suaVez(palco);
		palco.conferir(palco.noServidor(p -> resta[0]) < 10, "o que eu tiro sai do Vigor de todos: restam " + String.format(Locale.ROOT, "%.2f", resta[0]) + " galetos");
		palco.fazerNoServidor(p -> resta[0] = 4); // os amigos bateram
		LutaDeTeste.jogar(palco, false);
		palco.esperar(4);
		LutaDeTeste.suaVez(palco);
		final double parte = palco.noServidor(p -> AcessoRinha.vigorDele(p) / (double) AcessoRinha.vigorInteiroDele(p));
		palco.conferir(parte < 0.41, "o que os amigos tiram some da minha barra também: " + Math.round(parte * 100) + "%");
		palco.foto("poco_dos_amigos");
		palco.fazerNoServidor(p -> resta[0] = 0); // alguém derrubou
		LutaDeTeste.jogar(palco, true);
		palco.conferir(palco.esperarAte(900, () -> palco.tela().equals("nenhuma")), "quem derruba, derruba para todos: a minha Rinha acaba também");
	}

	private void cinco() {
		palco.bando("cocorak:60", "cocorrego:60", "esporoco:60", "pirococo:60", "cocorion:60");
		if (!abriu("cinco contra cinco", marcar(Desafio.Tipo.FIM, "Velho do Fim", null, null, 5, "wukoco:60", "frankoco:60", "cabacoco:60", "sirenoco:60", "renacoco:60")))
			return;
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual(5, estado().getAsJsonArray("equipe").size(), "o meu Bando inteiro entrou");
		palco.foto("cinco");
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).abrirMenu("galetos"));
		palco.esperar(6);
		palco.foto("cinco_trocar");
		vencer();
		palco.conferirIgual("nenhuma", palco.tela(), "e a Rinha de cinco vai até o fim");
	}

	// ------------------------------------------------------------------ os troféus

	/** Clica de verdade na área com este nome. Devolve se ela existe. */
	private boolean clicar(String area) {
		final int[] p = palco.noCliente(mc -> ((TelaEstandarte) mc.screen).testeArea(area));
		if (p == null)
			return false;
		final double e = palco.noCliente(mc -> (double) mc.getWindow().getGuiScale());
		palco.contexto.getInput().setCursorPos(p[0] * e, p[1] * e);
		palco.esperar(2);
		palco.contexto.getInput().pressMouse(0);
		palco.esperar(4);
		return true;
	}

	private void trofeus() {
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaEstandarte()));
		palco.esperar(8);
		palco.foto("trofeus_folha_0");
		palco.conferir(clicar("folha.depois"), "há uma folha de troféus");
		palco.foto("trofeus_falta");
		final Estandarte antes = palco.noServidor(Estandarte::de);
		palco.fazerNoCliente(mc -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new Estandarte.Escolher(antes.comDesenho("lenda", ""))));
		palco.esperar(6);
		palco.conferirIgual(antes, palco.noServidor(Estandarte::de), "o servidor não aceita um troféu que ele não ganhou");
		palco.conferirIgual(true, palco.noServidor(p -> Trofeus.ganhar(p, "lenda")), "ganhar");
		palco.conferirIgual(false, palco.noServidor(p -> Trofeus.ganhar(p, "lenda")), "ganhar duas vezes não conta");
		palco.esperar(6);
		palco.foto("trofeus_ganho");
		palco.conferir(clicar("desenho.lenda"), "e ele acende na página");
		palco.esperar(8);
		palco.conferirIgual("lenda", palco.noServidor(Estandarte::de).desenho(), "e agora ele vale no estandarte");
		palco.foto("trofeus_no_pano");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaEstandarte()));
		palco.esperar(8);
		palco.foto("trofeus_reabre_na_folha");
		palco.conferirIgual(true, palco.noServidor(p -> Trofeus.ganhar(p, "abismo")), "o do Nidhárok é outro");
		palco.esperar(6);
		for (int i = 0; i < 4 && !clicar("desenho.abismo"); i++)
			clicar("folha.depois");
		palco.esperar(8);
		palco.conferirIgual("abismo", palco.noServidor(Estandarte::de).desenho(), "e também vai para o pano");
		palco.foto("trofeus_abismo");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("kill @p");
		palco.esperar(25);
		palco.fazerNoCliente(mc -> mc.player.respawn());
		palco.esperar(20);
		palco.conferirIgual(List.of("lenda", "abismo"), palco.noServidor(Trofeus::de), "cair não perde troféu");
	}
}
