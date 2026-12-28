package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.galetocraft.client.tela.TelaCadeira;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.mestre.AssentoEntity;
import br.galetocraft.mestre.CadeiraBlock;
import br.galetocraft.mestre.CadeiraMemoria;
import br.galetocraft.mestre.Cadeiras;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.Motes;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.ninho.OvoItem;
import br.galetocraft.ninho.Surpresas;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Mote;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

/** Cadeira na calçada (ideia 22): o prêmio, sentar, a visita ao pôr do sol, os motes, a revanche e a despedida. */
public final class CadeiraCena implements CenaNoJogo {
	static final BlockPos CADEIRA = new BlockPos(0, -60, -6);

	@Override
	public void rodar(Palco palco) {
		PlumasCena.ouvir();
		EventosRinha.TERMINOU.register(r -> dePe = r.venceu() && r.sobra().vigor().values().stream().allMatch(v -> v > 0));
		palco.fazerNoServidor(Surpresas::testeEsquecer);
		try {
			premio(palco);
			sentar(palco);
			visita(palco);
			conversa(palco);
			revanche(palco);
			segundaVez(palco);
			mentiras(palco);
			ocupado(palco);
			voltaDoLongo(palco);
			manha(palco);
			varias(palco);
			recusas(palco);
		} finally {
			palco.comando("tick rate 20");
			palco.fazerNoCliente(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			palco.comando("fill -8 -60 -14 14 -50 -4 minecraft:air");
			palco.comando("fill -5 -61 -7 5 -61 -4 minecraft:grass_block");
			palco.fazerNoServidor(p -> {
				p.removeAttached(Plumas.TIPO);
				p.getInventory().clearContent();
				Cadeiras.testeOutraNoite(p);
			});
			palco.limpar();
		}
	}

	// ---------------------------------------------------------------- ajudas

	/** O Mestre que veio pela cadeira neste lugar, visto pelo servidor. */
	static MestreEntity mestre(ServerPlayer p, BlockPos onde) {
		return p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(200)).stream().filter(m -> onde.equals(m.cadeira())).findFirst().orElse(null);
	}

	private static <T> T dele(Palco palco, Function<MestreEntity, T> f, T semEle) {
		return palco.noServidor(p -> {
			final MestreEntity m = mestre(p, CADEIRA);
			return m == null ? semEle : f.apply(m);
		});
	}

	private static boolean ate(Palco palco, int limite, Predicate<MestreEntity> c) {
		return palco.esperarAte(limite, () -> dele(palco, c::test, false));
	}

	private static int mestres(Palco palco) {
		return palco.noServidor(p -> p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(200)).size());
	}

	private static String quais(Palco palco) {
		return palco.noServidor(p -> p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(200)).stream()
				.map(m -> m.slug() + " " + m.cadeira() + " " + m.blockPosition().toShortString() + (m.convidado() ? "" : " acampado") + (m.isAlive() ? "" : " morto")).toList().toString());
	}

	private static long cadeirasNaBolsa(Palco palco, String slug) {
		return palco.noServidor(p -> (long) p.getInventory().countItem(CadeiraBlock.cadeiras().get(slug).asItem()));
	}

	/** Uma casinha atrás da cadeira, como a de verdade: parede, porta e telhado. */
	static void casa(Palco palco) {
		palco.comando("fill -4 -60 -12 4 -56 -8 minecraft:birch_planks hollow");
		palco.comando("fill -5 -56 -13 5 -56 -7 minecraft:brick_slab");
		palco.comando("fill -5 -61 -7 5 -61 -4 minecraft:smooth_stone");
		palco.comando("setblock -2 -58 -8 minecraft:glass");
		palco.comando("setblock 2 -58 -8 minecraft:glass");
		palco.comando("setblock 0 -60 -8 minecraft:oak_door[facing=south,half=lower]");
		palco.comando("setblock 0 -59 -8 minecraft:oak_door[facing=south,half=upper]");
		palco.comando("setblock 3 -58 -7 minecraft:wall_torch[facing=south]");
	}

	static void por(Palco palco, String slug, BlockPos onde, Direction frente) {
		palco.fazerNoServidor(p -> {
			final CadeiraBlock b = CadeiraBlock.cadeiras().get(slug);
			p.level().setBlockAndUpdate(onde, b.defaultBlockState().setValue(CadeiraBlock.FACING, frente));
			b.setPlacedBy(p.level(), onde, p.level().getBlockState(onde), p, ItemStack.EMPTY);
		});
	}

	/** Clica no Mestre sentado, pelo servidor. */
	static boolean conversar(Palco palco) {
		// logo depois de uma viagem o Mestre demora um pouco a aparecer na tela, e sem ninguém à vista a conversa se fecha
		final int ele = palco.noServidor(p -> mestre(p, CADEIRA).getId());
		palco.esperarAte(200, () -> palco.noCliente(mc -> mc.level.getEntity(ele) != null));
		palco.fazerNoServidor(p -> mestre(p, CADEIRA).interact(p, InteractionHand.MAIN_HAND));
		return palco.esperarAte(40, () -> "TelaCadeira".equals(palco.tela()));
	}

	static void mouse(Palco palco, int alvo, boolean clica) {
		final double e = palco.noCliente(mc -> (double) mc.getWindow().getGuiScale());
		final double[] p = palco.noCliente(mc -> ((TelaCadeira) mc.screen).testeOnde(alvo));
		palco.contexto.getInput().setCursorPos(p[0] * e, p[1] * e);
		palco.esperar(2);
		if (clica)
			palco.contexto.getInput().pressMouse(0);
		palco.esperar(3);
	}

	/** Vai para uma noite (hora 14000) em que este Mestre oferece este mote. Devolve em que folha ele está. */
	private static int noiteDe(Palco palco, String slug, Mote mote) {
		final int[] r = palco.noServidor(p -> {
			for (int n = 1; n < 60; n++) {
				final int i = Motes.daNoite(p.level().getSeed(), slug, n).indexOf(mote);
				if (i >= 0)
					return new int[] { n, i };
			}
			return new int[] { 1, -1 };
		});
		palco.comando("time set " + (r[0] * 24000L + 14000));
		palco.esperar(5);
		return r[1];
	}

	private static JsonObject rinha(Palco palco) {
		return palco.noCliente(mc -> mc.screen instanceof TelaRinha t ? t.estado() : null);
	}

	private static List<String> time(JsonObject estado, String lado) {
		return estado.getAsJsonArray(lado).asList().stream().map(JsonElement::getAsJsonObject).map(o -> o.get("especie").getAsString()).toList();
	}

	// ---------------------------------------------------------------- o prêmio

	private static void premio(Palco palco) {
		palco.limpar();
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.removeAttached(Plumas.TIPO);
			Cadeiras.testeOutraNoite(p);
		});
		PlumasCena.LEU.clear();
		palco.fazerNoServidor(p -> Plumas.vencer(p, "braseiro"));
		palco.esperar(8);
		palco.conferirIgual(1L, cadeirasNaBolsa(palco, "braseiro"), "vencer o Mestre dá a cadeira dele");
		palco.conferirIgual(1L, PlumasCena.leu(palco, "cadeira.ganhou.como"), "e diz o que fazer com ela");
		palco.fazerNoServidor(p -> Plumas.vencer(p, "braseiro"));
		palco.conferirIgual(1L, cadeirasNaBolsa(palco, "braseiro"), "vencer de novo com ela na bolsa não dá outra");
		palco.fazerNoServidor(p -> p.getInventory().clearContent());
		palco.fazerNoServidor(p -> Plumas.vencer(p, "braseiro"));
		palco.conferirIgual(1L, cadeirasNaBolsa(palco, "braseiro"), "sem ela na bolsa, vencer de novo dá outra");
	}

	// ---------------------------------------------------------------- pôr e sentar

	private static void sentar(Palco palco) {
		casa(palco);
		palco.fazerNoCliente(mc -> mc.player.getInventory().setSelectedSlot(0));
		palco.comando("tp @p 0.5 -60 -3.3 180 38");
		palco.esperar(10);
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.esperar(6);
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(CADEIRA).is(CadeiraBlock.cadeiras().get("braseiro"))
				&& p.level().getBlockState(CADEIRA).getValue(CadeiraBlock.FACING) == Direction.SOUTH), "posta na frente de casa, olha para a rua");
		palco.conferir(palco.noServidor(p -> p.level().getBlockEntity(CADEIRA) instanceof CadeiraMemoria c && p.getUUID().equals(c.dono())), "e lembra quem a pôs");
		palco.conferirIgual(1L, PlumasCena.leu(palco, "cadeira.no_lugar", br.galetocraft.mestre.Mestres.nome("braseiro")), "lugar bom: " + PlumasCena.LEU);
		palco.conferirIgual(0, mestres(palco), "de dia não vem ninguém");

		palco.comando("tp @p 0.5 -60 -4.2 180 45");
		palco.esperar(6);
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.esperar(8);
		palco.conferir(palco.noServidor(p -> p.getVehicle() instanceof AssentoEntity), "de dia o jogador senta com um clique");
		palco.fazerNoCliente(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		palco.fazerNoCliente(mc -> {
			mc.gui.getChat().clearMessages(false);
			mc.options.hideGui = true;
			mc.player.setXRot(12);
		});
		palco.esperar(8);
		palco.foto("jogador_sentado");
		palco.fazerNoCliente(mc -> {
			mc.options.hideGui = false;
			mc.options.setCameraType(CameraType.FIRST_PERSON);
		});
		palco.comando("time set 12500");
		palco.esperar(45);
		palco.conferirIgual(0, mestres(palco), "com o jogador na cadeira, o Mestre espera");
		palco.conferirIgual(1L, PlumasCena.leu(palco, "cadeira.levante", br.galetocraft.mestre.Mestres.nome("braseiro")), "e avisa uma vez só");
		palco.comando("time set noon");
		palco.contexto.getInput().holdKeyFor(o -> o.keyShift, 3);
		palco.esperar(8);
		final Vec3 onde = palco.noServidor(ServerPlayer::position);
		palco.conferir(palco.noServidor(p -> !p.isPassenger()) && Math.abs(onde.y + 60) < 0.1 && onde.z > -5.2, "agachar levanta, para a frente da cadeira: " + onde);
		palco.conferirIgual(0, palco.noServidor(p -> p.level().getEntitiesOfClass(AssentoEntity.class, p.getBoundingBox().inflate(20)).size()), "e não fica nada para trás");
	}

	// ---------------------------------------------------------------- a visita

	private static void visita(Palco palco) {
		palco.bando("taturico:12", "pirococo:12", "axococo:12", "faiscoco:12");
		// um bem mais forte guardado no Plantel: o Mestre não olha para ele
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, new EquipeTreinador(EquipeTreinador.de(p).equipe(), List.of(Palco.galeto("cocorrego:60", p.getRandom())), true, true)));
		palco.comando("tp @p 3.5 -60 -1.5 150 8");
		palco.comando("time set 11900");
		palco.esperar(45);
		palco.conferirIgual(0, mestres(palco), "antes do pôr do sol, ninguém");
		PlumasCena.LEU.clear();
		palco.comando("time set 12050");
		palco.conferir(palco.esperarAte(40, () -> mestres(palco) == 1), "ao pôr do sol chega o Mestre");
		palco.conferir(dele(palco, m -> m.tocando() && !m.sentado() && m.convidado(), false), "tocando o berrante, uns passos à frente: " + dele(palco, MestreEntity::position, null));
		palco.esperar(3);
		palco.conferirIgual(1L, PlumasCena.leu(palco, "cadeira.chegou", br.galetocraft.mestre.Mestres.nome("braseiro")), "o dono fica sabendo");
		palco.comando("tp @p 1.5 -60 -4.5 0 4");
		palco.esperar(8);
		palco.foto("chegada");
		palco.comando("tp @p 3.5 -60 -1.5 150 8");
		palco.esperar(50);
		palco.foto("a_caminho");
		palco.conferir(ate(palco, 220, MestreEntity::sentado), "vem andando e senta");
		final Vec3 onde = dele(palco, MestreEntity::position, Vec3.ZERO);
		palco.conferir(onde.distanceTo(new Vec3(0.5, -60, -5.5)) < 0.1, "bem no meio da cadeira: " + onde);
		palco.conferir(MapaCena.noMapa(palco, "cadeira"), "o mapa do dono mostra que há Mestre na cadeira");
		palco.comando("tp @p 2.2 -60 -2.6 140 12");
		palco.esperar(12);
		palco.conferir(palco.noCliente(mc -> mc.level.getEntitiesOfClass(MestreEntity.class, mc.player.getBoundingBox().inflate(20)).stream().anyMatch(m -> m.fala() != null)), "e dá boa noite");
		palco.foto("sentado");
		palco.comando("tp @p 3.3 -60 -5.5 90 10");
		palco.esperar(12);
		palco.foto("sentado_de_lado");
		palco.esperar(60);
		palco.conferir(dele(palco, m -> m.position().distanceTo(onde) < 0.05 && m.sentado(), false), "fica quieto na cadeira");
		palco.conferirIgual(1, mestres(palco), "um só");
	}

	// ---------------------------------------------------------------- a conversa

	private static void conversa(Palco palco) {
		final int folha = noiteDe(palco, "braseiro", Mote.CAIPIRA);
		palco.conferir(folha >= 0, "há noite de Caipira");
		palco.comando("tp @p 0.5 -60 -3.6 180 20");
		palco.esperar(6);
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.conferir(palco.esperarAte(40, () -> "TelaCadeira".equals(palco.tela())), "clicar nele abre a revanche");
		palco.esperar(5);
		final List<UUID> bando = palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().map(EquipeTreinador.Guardado::id).toList());
		mouse(palco, folha, true);
		palco.conferirIgual(Mote.CAIPIRA, palco.noCliente(mc -> ((TelaCadeira) mc.screen).testeMote()), "o clique escolhe o mote");
		palco.conferirIgual(List.of(bando.get(0), bando.get(2)), palco.noCliente(mc -> ((TelaCadeira) mc.screen).testeVao()), "só os Caipiras vão");
		palco.foto("tela_caipira");
		mouse(palco, 11, true);
		palco.conferirIgual(2, palco.noCliente(mc -> ((TelaCadeira) mc.screen).testeVao().size()), "o Encantado não entra nem clicando");
		palco.foto("tela_barrado");
		mouse(palco, 2, true);
		palco.conferirIgual(3, palco.noCliente(mc -> ((TelaCadeira) mc.screen).testeVao().size()), "sem mote, vão três");
		palco.foto("tela_sem_mote");
		mouse(palco, 1 - folha, true);
		palco.foto("tela_outro_mote");
		palco.contexto.getInput().resizeWindow(1920, 1080);
		palco.esperar(5);
		mouse(palco, folha, false);
		palco.foto("tela_1080");
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.esperar(5);
		for (int n = 1; n < 6; n++) { // todos os motes, um par por noite: o texto mais comprido cabe na folha?
			final int noite = n;
			for (boolean ingles : new boolean[] { false, true }) {
				palco.fazerNoCliente(mc -> {
					mc.getLanguageManager().setSelected(ingles ? "en_us" : "pt_br");
					mc.getLanguageManager().onResourceManagerReload(mc.getResourceManager());
				});
				final Cadeiras.Abrir a = palco.noServidor(p -> new Cadeiras.Abrir(mestre(p, CADEIRA).getId(), "braseiro", noite,
						Motes.daNoite(p.level().getSeed(), "braseiro", noite).stream().map(Mote::id).toList(), "ELETRICO", false, true));
				palco.fazerNoCliente(mc -> mc.setScreen(new TelaCadeira(a)));
				palco.esperar(3);
				mouse(palco, 0, true);
				mouse(palco, 11, false);
				palco.foto("motes_" + n + (ingles ? "_en" : "_pt"));
			}
		}
		palco.fazerNoCliente(mc -> {
			mc.getLanguageManager().setSelected(mc.options.languageCode);
			mc.getLanguageManager().onResourceManagerReload(mc.getResourceManager());
			mc.setScreen(null);
		});
		palco.comando("tp @p 0.5 -60 -3.6 180 20");
		palco.conferir(conversar(palco), "abre de novo");
		mouse(palco, folha, true);
		mouse(palco, 10, true);
		mouse(palco, 10, true);
		palco.conferirIgual(List.of(bando.get(2), bando.get(0)), palco.noCliente(mc -> ((TelaCadeira) mc.screen).testeVao()), "tirar e pôr muda a ordem");
	}

	// ---------------------------------------------------------------- a revanche

	/** Na última Rinha, todos os da pessoa acabaram de pé? */
	private static boolean dePe;

	private static void revanche(Palco palco) {
		final long xp = palco.noServidor(p -> EquipeTreinador.de(p).equipe().get(2).individuo().xp());
		mouse(palco, 20, true);
		palco.conferir(palco.esperarAte(80, () -> palco.tela().equals("TelaRinha")), "o botão começa a Rinha");
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		palco.esperar(30);
		palco.foto("rinha_mote");
		final JsonObject e = rinha(palco);
		palco.conferirIgual("REVANCHE", e.getAsJsonObject("desafio").get("tipo").getAsString(), "é uma revanche");
		palco.conferirIgual("caipira", e.getAsJsonObject("desafio").getAsJsonObject("mote").get("id").getAsString(), "com o mote escolhido");
		palco.conferirIgual(List.of("axococo", "taturico"), time(e, "equipe"), "entram os escolhidos, na ordem");
		palco.conferir(time(e, "equipeAdv").size() == 2 && time(e, "equipeAdv").stream().allMatch(s -> !Mote.CAIPIRA.barra(DadosGaletocraft.get().especie(s), Elemento.FOGO)),
				"o Mestre também só leva Caipira: " + time(e, "equipeAdv"));
		palco.conferir(e.getAsJsonObject("adv").get("nivel").getAsInt() == 12,
				"no nível do mais forte do Bando (12), e não no do 60 que está guardado");
		palco.conferir(palco.noServidor(p -> Palco.galetos(p).stream().allMatch(g -> g.getY() < -57.5 && g.getZ() > -6)), "a Rinha é na rua, e não em cima da casa: "
				+ palco.noServidor(p -> Palco.galetos(p).stream().map(g -> g.blockPosition().toShortString()).toList()));
		LutaDeTeste.suaVez(palco);
		palco.foto("rinha_vez");
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, true);
		palco.esperar(10);
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).equipe().get(2).individuo().xp()) > xp, "a vitória dá XP");
		palco.conferir(palco.noServidor(p -> Cadeiras.testeJaValeu(p, "braseiro")), "a desta noite já valeu");
		palco.conferir(palco.noServidor(p -> PlumasCena.meta(p, "cadeira")), "a caderneta marca a cadeira");
		palco.log("todos acabaram de pé: " + dePe);
		palco.conferirIgual(dePe ? 1 : 0, ovos(palco), "com mote, o ovo do Mestre vem se todos acabaram de pé");
		palco.conferirIgual(0L, cadeirasNaBolsa(palco, "braseiro"), "a cadeira dele já está ali: não ganha outra");
		palco.conferir(ate(palco, 600, m -> m.sentado() && m.position().distanceTo(new Vec3(0.5, -60, -5.5)) < 0.1), "depois da cena, ele volta para a cadeira");
		palco.comando("tp @p 2.2 -60 -2.6 140 12");
		palco.esperar(10);
		palco.foto("depois");
	}

	/** Quantos ovos estão na mochila ou no chão, perto. */
	private static int ovos(Palco palco) {
		return palco.noServidor(p -> p.getInventory().countItem(OvoItem.ITEM) + p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(30), i -> i.getItem().is(OvoItem.ITEM)).size());
	}

	private static void segundaVez(Palco palco) {
		final int tinha = ovos(palco);
		final long xp = palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().mapToLong(g -> g.individuo().xp()).sum());
		palco.comando("tp @p 0.5 -60 -3.6 180 20");
		palco.conferir(conversar(palco), "na mesma noite dá para pedir de novo");
		mouse(palco, 1, false);
		palco.foto("tela_ja_valeu");
		mouse(palco, 2, true);
		mouse(palco, 20, true);
		palco.conferir(palco.esperarAte(80, () -> palco.tela().equals("TelaRinha")), "e lutar sem mote");
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).fecharBoasVindas());
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual(3, time(rinha(palco), "equipeAdv").size(), "sem mote, o Mestre traz três");
		palco.conferir(!rinha(palco).getAsJsonObject("desafio").has("mote"), "e não há regra na tela");
		LutaDeTeste.ateOFim(palco, true);
		palco.esperar(10);
		// a tela de dar nome ao galeto, depois da vitória
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferirIgual(xp, palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().mapToLong(g -> g.individuo().xp()).sum()), "a XP é uma vez por noite");
		palco.conferirIgual(tinha, ovos(palco), "sem mote, nenhum ovo");
		ate(palco, 600, MestreEntity::sentado);
	}

	// ---------------------------------------------------------------- o que não pode

	private static void mentiras(Palco palco) {
		final int folha = noiteDe(palco, "braseiro", Mote.CAIPIRA);
		palco.comando("tp @p 0.5 -60 -3.6 180 20");
		final List<UUID> bando = palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().map(EquipeTreinador.Guardado::id).toList());
		final int ele = dele(palco, MestreEntity::getId, -1), eu = palco.noServidor(ServerPlayer::getId);
		final long noite = palco.noServidor(p -> p.level().getDayTime() / 24000);
		final String fora = palco.noServidor(p -> List.of(Mote.values()).stream().filter(m -> !Cadeiras.testeMotes(p, "braseiro").contains(m)).findFirst().orElseThrow().id());
		palco.conferir(folha >= 0 && ele >= 0, "ele está ali");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoCliente(mc -> {
			ClientPlayNetworking.send(new Cadeiras.Lutar(ele, noite, "caipira", List.of(bando.get(1)))); // Encantado
			ClientPlayNetworking.send(new Cadeiras.Lutar(ele, noite, fora, List.of(bando.get(0)))); // mote de outra noite
			ClientPlayNetworking.send(new Cadeiras.Lutar(ele, noite, "não existe", List.of(bando.get(0))));
			ClientPlayNetworking.send(new Cadeiras.Lutar(ele, noite, "", List.of()));
			ClientPlayNetworking.send(new Cadeiras.Lutar(ele, noite, "", bando)); // quatro
			ClientPlayNetworking.send(new Cadeiras.Lutar(ele, noite, "", List.of(bando.get(0), bando.get(0))));
			ClientPlayNetworking.send(new Cadeiras.Lutar(ele, noite, "", List.of(UUID.randomUUID())));
			ClientPlayNetworking.send(new Cadeiras.Lutar(ele, noite + 1, "", List.of(bando.get(0))));
			ClientPlayNetworking.send(new Cadeiras.Lutar(eu, noite, "", List.of(bando.get(0))));
			ClientPlayNetworking.send(new Cadeiras.Lutar(-5, noite, "", List.of(bando.get(0))));
		});
		palco.esperar(15);
		palco.conferir(palco.tela().equals("nenhuma") && !palco.noServidor(GerenciadorRinhas::emRinha), "pacote mentiroso não começa Rinha: " + palco.tela() + " " + palco.noServidor(GerenciadorRinhas::emRinha));
	}

	/** Os dois estavam com a conversa aberta e o outro clicou antes: quem ficou de fora é avisado, em vez de a tela fechar e nada acontecer. */
	private static void ocupado(Palco palco) {
		final String ze = "Ze";
		palco.conferir(palco.noServidor(p -> {
			final var z = Compadre.entrar(p, ze, 14.5, 14.5, "taturico:10");
			final boolean abriu = GerenciadorRinhas.iniciar(z, new br.galetocraft.rinha.Desafio(br.galetocraft.rinha.Desafio.Tipo.REVANCHE, "Braseiro", "Braseiro",
					List.of(Palco.galeto("axococo:10", p.getRandom()))).em(new Vec3(14.5, -60, 14.5)), null);
			br.galetocraft.mestre.AcessoMestre.ocupar(mestre(p, CADEIRA), z);
			return abriu;
		}), "Zé começou antes");
		final int ele = dele(palco, MestreEntity::getId, -1);
		final UUID meu = palco.noServidor(p -> EquipeTreinador.de(p).equipe().get(0).id());
		final long noite = palco.noServidor(p -> p.level().getDayTime() / 24000);
		PlumasCena.LEU.clear();
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Cadeiras.Lutar(ele, noite, "", List.of(meu))));
		palco.esperar(10);
		palco.conferirIgual(1L, PlumasCena.leu(palco, "mestres.ocupado", br.galetocraft.mestre.Mestres.nome("braseiro")), "o jogo avisa que ele está ocupado");
		palco.conferir(!palco.noServidor(GerenciadorRinhas::emRinha), "e a minha Rinha não começa");
		palco.fazerNoServidor(p -> {
			GerenciadorRinhas.testeAcabar(Compadre.achar(p, ze), br.galetocraft.rinha.EventosRinha.Fim.INTERROMPIDA);
			Compadre.sair(p, ze);
		});
		palco.conferir(ate(palco, 600, MestreEntity::sentado), "e ele volta para a cadeira");
	}

	private static void voltaDoLongo(Palco palco) {
		palco.comando("tp @p 1200.5 -60 1200.5 0 0");
		palco.conferir(palco.esperarAte(3000, () -> palco.noServidor(p -> !p.level().isLoaded(CADEIRA))), "o lugar descarregou");
		PlumasCena.LEU.clear();
		palco.comando("tp @p 2.2 -60 -2.6 140 12");
		palco.conferir(ate(palco, 120, m -> m.sentado() && m.position().distanceTo(new Vec3(0.5, -60, -5.5)) < 0.1), "ao voltar, ele está na cadeira");
		palco.esperar(10);
		palco.conferirIgual(1, mestres(palco), "um só");
		palco.conferirIgual(0L, PlumasCena.leu(palco, "cadeira.chegou", br.galetocraft.mestre.Mestres.nome("braseiro")), "sem chegar outra vez");
	}

	private static void manha(Palco palco) {
		palco.conferir(conversar(palco), "de madrugada ainda conversa");
		palco.comando("time set 23300");
		palco.esperar(40);
		palco.conferir(dele(palco, m -> !m.indoEmbora(), false), "com a conversa aberta, ele espera: " + palco.tela());
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferir(ate(palco, 60, MestreEntity::indoEmbora), "amanheceu: levanta e se despede");
		palco.esperar(8);
		palco.foto("adeus");
		palco.comando("tick rate 60");
		palco.conferir(palco.esperarAte(300, () -> mestres(palco) == 0), "vai embora andando e some");
		palco.esperar(60);
		palco.conferirIgual(0, mestres(palco), "e de dia não volta");
		palco.comando("tick rate 20");
	}

	// ---------------------------------------------------------------- várias cadeiras

	private static void varias(Palco palco) {
		palco.fazerNoServidor(p -> {
			Cadeiras.testeOutraNoite(p);
			p.setAttached(Plumas.TIPO, Plumas.MESTRES);
			p.level().removeBlock(CADEIRA, false);
		});
		palco.comando("time set noon");
		int i = 0;
		for (String slug : List.of("mare", "braseiro", "ventania", "terreiro"))
			por(palco, slug, new BlockPos(-3 + 2 * i++, -60, -6), Direction.SOUTH);
		palco.comando("tp @p 0.5 -60 -0.5 180 12");
		palco.comando("time set 13000");
		palco.comando("tick rate 60");
		palco.conferir(palco.esperarAte(900, () -> palco.noServidor(p -> p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(60)).stream().filter(MestreEntity::sentado).count() == 4)),
				"quatro cadeiras, quatro Mestres sentados");
		// outra cadeira do mesmo Mestre, do lado: ele só vem uma vez por noite
		por(palco, "mare", new BlockPos(7, -60, -6), Direction.SOUTH);
		palco.esperar(100);
		palco.conferirIgual(4, mestres(palco), "a quinta cadeira, repetida, fica vaga");
		palco.conferir(palco.esperarAte(1800, () -> palco.noCliente(mc -> mc.level.getEntitiesOfClass(MestreEntity.class, mc.player.getBoundingBox().inflate(20)).stream()
				.anyMatch(m -> m.fala() != null && m.fala().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().contains("cadeira.fala.resposta")))),
				"conversam entre si: um fala e o outro responde");
		palco.comando("tick rate 20");
		palco.esperar(6);
		palco.foto("varias");
		// quebrou a cadeira: ele levanta e vai
		palco.fazerNoServidor(p -> p.level().destroyBlock(new BlockPos(-1, -60, -6), true));
		palco.comando("tick rate 60");
		palco.conferir(palco.esperarAte(400, () -> mestres(palco) == 3), "sem a cadeira, ele se despede");
		palco.comando("tick rate 20");
	}

	private static void recusas(Palco palco) {
		palco.comando("time set noon");
		palco.fazerNoServidor(p -> {
			for (int x = -4; x < 9; x++)
				p.level().removeBlock(new BlockPos(x, -60, -6), false);
			Cadeiras.testeOutraNoite(p);
			p.setAttached(Plumas.TIPO, List.of("braseiro", "mare"));
		});
		palco.comando("tick rate 60");
		palco.comando("kill @e[type=!player]");
		palco.esperar(60);
		palco.conferirIgual(0, mestres(palco), "começa sem ninguém");
		// sem pluma, coberta, longe do dono, de outra pessoa
		por(palco, "faisca", new BlockPos(6, -60, -5), Direction.SOUTH);
		palco.comando("setblock 8 -57 -5 minecraft:stone");
		palco.conferir(palco.noServidor(p -> !p.level().getBlockState(new BlockPos(8, -57, -5)).isAir()), "há um teto");
		por(palco, "mare", new BlockPos(8, -60, -5), Direction.SOUTH);
		por(palco, "braseiro", new BlockPos(0, -60, 60), Direction.SOUTH);
		palco.comando("time set 13000");
		palco.esperar(150);
		palco.conferirIgual(0, mestres(palco), "sem pluma, debaixo de teto ou longe do dono, ninguém vem: " + quais(palco));
		palco.comando("setblock 8 -57 -5 minecraft:air");
		palco.comando("setblock 8 -57 -5 minecraft:oak_leaves[persistent=true]");
		palco.conferir(palco.esperarAte(100, () -> mestres(palco) == 1), "tirou o teto, ela vem, mesmo na sombra de uma folha");
		palco.comando("tick rate 20");
		palco.fazerNoServidor(p -> p.level().removeBlock(new BlockPos(0, -60, 60), false));
	}
}
