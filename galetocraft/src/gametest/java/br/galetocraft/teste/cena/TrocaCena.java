package br.galetocraft.teste.cena;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.mojang.authlib.GameProfile;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.lacos.TrocaNoAr;
import br.galetocraft.client.mapa.Mapinha;
import br.galetocraft.client.tela.TelaTroca;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.lacos.Troca;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Troca no fio do bigode com um segundo jogador de mentira, o Zeca, de corpo presente. Depois de cada tropeço, os dois Bandos
 * juntos têm os mesmos galetos de antes, cada um uma vez só.
 */
@SuppressWarnings("UnstableApiUsage")
public final class TrocaCena implements CenaNoJogo {
	private static final GameProfile ZECA = new GameProfile(UUID.nameUUIDFromBytes("zeca da troca".getBytes()), "Zeca");
	private Palco palco;
	private List<UUID> meus, dele;
	private Set<UUID> todos;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		palco.fazerNoServidor(p -> {
			final ServerPlayer z = zeca(p);
			z.snapTo(0.5, -60, 3.2, 180, 0);
			z.setYHeadRot(180);
			p.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(z)));
			((ServerLevel) p.level()).addNewPlayer(z);
		});
		palco.esperar(10);
		convite();
		escolher();
		fechar();
		telaGrandeEIngles();
		tropecos();
		naoEntram();
		palco.fazerNoServidor(p -> ((ServerLevel) p.level()).removePlayerImmediately(zeca(p), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED));
		palco.limpar();
	}

	private static ServerPlayer zeca(ServerPlayer p) {
		return FakePlayer.get(p.level().getServer().overworld(), ZECA);
	}

	private void bandos() {
		meus = palco.bando("taturico:24", "axococo:19", "vagalo:30");
		dele = palco.noServidor(p -> {
			EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, true);
			for (String g : new String[] { "pirococo:26", "cocorrego:17", "morcegalo:12" })
				eq = eq.comCapturado(Palco.galeto(g, p.getRandom()));
			eq = eq.mudar(eq.equipe().get(0).id(), g -> g.comMemoria(g.memoria().comApelido("#teimoso")));
			EquipeTreinador.gravar(zeca(p), eq);
			return eq.equipe().stream().map(Guardado::id).toList();
		});
		todos = Stream.concat(meus.stream(), dele.stream()).collect(Collectors.toSet());
		palco.esperar(3);
	}

	private void inteiros(String quando) {
		final List<UUID> agora = palco.noServidor(p -> Stream.of(p, zeca(p)).map(EquipeTreinador::de)
				.flatMap(e -> Stream.concat(e.equipe().stream(), e.reservas().stream())).map(Guardado::id).toList());
		palco.conferir(agora.size() == todos.size() && new HashSet<>(agora).equals(todos), quando + ": ninguém sumiu nem dobrou");
	}

	private boolean donoDos(List<UUID> ids) {
		return palco.noServidor(p -> ids.stream().allMatch(i -> EquipeTreinador.de(p).achar(i) != null));
	}

	private boolean trocando() {
		return palco.noServidor(p -> Troca.trocando(p) || Troca.trocando(zeca(p)));
	}

	private void olhar() {
		palco.fazerNoServidor(p -> {
			final ServerPlayer z = zeca(p);
			z.setShiftKeyDown(false);
			z.snapTo(0.5, -60, 3.2, 180, 0);
			z.setYHeadRot(180);
			z.setHealth(20);
		});
		palco.comando("execute in minecraft:overworld run tp @p 0.5 -60 0.5 0 0");
		palco.esperar(3);
	}

	/** Agachado, de mão vazia, o jogador clica no Zeca com as teclas de verdade. */
	private void convite() {
		bandos();
		olhar();
		final var tecla = palco.contexto.getInput();
		palco.comando("item replace entity @p hotbar.4 with air"); // os presentes do guia enchem as vagas
		tecla.pressKey(o -> o.keyHotbarSlots[4]); // a mão precisa estar vazia
		tecla.pressKey(o -> o.keyUse);
		palco.esperar(3);
		// se o clique de pé tivesse chamado, a resposta do Zeca abriria a troca
		palco.fazerNoServidor(p -> Troca.clicar(zeca(p), p));
		palco.esperar(3);
		palco.conferir(!trocando(), "de pé, clicar não chama para trocar");
		palco.fazerNoServidor(p -> ServerPlayerEvents.LEAVE.invoker().onLeave(zeca(p))); // e o convite do Zeca não fica no ar
		tecla.holdKey(o -> o.keyShift);
		palco.esperar(5);
		tecla.pressKey(o -> o.keyUse);
		palco.esperar(4);
		palco.foto("chamou");
		palco.conferir(!trocando(), "chamou, mas o outro ainda não respondeu");
		palco.fazerNoServidor(p -> Troca.clicar(zeca(p), p));
		tecla.releaseKey(o -> o.keyShift);
		palco.esperar(4);
		palco.conferir(trocando(), "o outro respondeu do mesmo jeito: a troca começa");
		palco.conferirIgual("TelaTroca", palco.tela(), "e a tela de escolher abre");
		palco.foto("escolha");
	}

	private void lugar(String nome) {
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaTroca) mc.screen).testeLugar(nome)));
	}

	private void escolher() {
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).mudar(meus.get(0), g -> g.comAgrado(ItemDeRinha.PIMENTA_MALAGUETA))));
		palco.esperar(3);
		lugar("meu0");
		palco.esperar(3);
		palco.conferir(palco.noCliente(mc -> TrocaNoAr.estado().minha().isPresent()), "clicar num galeto oferece");
		palco.fazerNoServidor(p -> Troca.oferecer(zeca(p), dele.get(0)));
		palco.esperar(4);
		palco.conferir(palco.noCliente(mc -> TrocaNoAr.estado().dele().map(g -> g.id().equals(dele.get(0))).orElse(false)), "o cartão do outro aparece");
		palco.foto("dois_cartoes");
		lugar("meu1");
		palco.esperar(3);
		palco.conferir(palco.noCliente(mc -> TrocaNoAr.estado().minha().map(g -> g.id().equals(meus.get(1))).orElse(false)), "dá para mudar a oferta");
		palco.fazerNoServidor(p -> Troca.oferecer(zeca(p), dele.get(1)));
		palco.esperar(1);
		palco.fazerNoServidor(p -> Troca.oferecer(zeca(p), dele.get(0)));
		palco.esperar(3);
		inteiros("escolhendo");
	}

	private void fechar() {
		final var tecla = palco.contexto.getInput();
		lugar("fechar");
		palco.conferirIgual("nenhuma", palco.tela(), "fechar negócio sai da tela");
		// mexer no que cada um leva não derruba a oferta; e, na hora do aperto de mão, isso não vai junto
		palco.fazerNoServidor(p -> {
			EquipeTreinador.gravar(p, EquipeTreinador.de(p).mudar(meus.get(1), g -> g.comAgrado(ItemDeRinha.GUIZO)));
			EquipeTreinador.gravar(zeca(p), EquipeTreinador.de(zeca(p)).mudar(dele.get(0), g -> g.comAgrado(ItemDeRinha.MATRACA)));
			p.getInventory().clearContent();
		});
		palco.esperar(45);
		palco.foto("no_ar");
		palco.conferir(palco.noCliente(mc -> !Mapinha.aparece()), "o mapinha sai da frente dos cartões");
		// um só não basta
		palco.fazerNoServidor(p -> zeca(p).setShiftKeyDown(true));
		palco.esperar(30);
		palco.conferir(donoDos(meus) && trocando(), "um só agachado não fecha");
		tecla.holdKey(o -> o.keyShift);
		palco.esperar(8);
		palco.conferir(donoDos(meus) && trocando(), "agachar mais de um segundo depois também não");
		tecla.releaseKey(o -> o.keyShift);
		palco.fazerNoServidor(p -> zeca(p).setShiftKeyDown(false));
		palco.esperar(3);
		// de costas não vale
		palco.fazerNoServidor(p -> zeca(p).snapTo(0.5, -60, 3.2, 0, 0));
		juntos();
		palco.conferir(donoDos(meus) && trocando(), "de costas não fecha");
		olhar();
		palco.fazerNoServidor(p -> p.setAttached(Descobertas.TIPO, Descobertas.VAZIA)); // outra cena pode já ter dado o Pirococó
		juntos();
		palco.conferir(!trocando() && palco.noServidor(p -> EquipeTreinador.de(p).achar(dele.get(0)) != null && EquipeTreinador.de(p).achar(meus.get(1)) == null
				&& EquipeTreinador.de(zeca(p)).achar(meus.get(1)) != null && EquipeTreinador.de(zeca(p)).achar(dele.get(0)) == null), "os dois juntos: trocou");
		inteiros("trocou");
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).achar(dele.get(0)).leva() == null && EquipeTreinador.de(zeca(p)).achar(meus.get(1)).leva() == null
				&& p.getInventory().countItem(ModItens.GUIZO) == 1 && p.getInventory().countItem(ModItens.MATRACA) == 0 && zeca(p).getInventory().countItem(ModItens.MATRACA) == 1),
				"o Guizo e a Matraca que eles levavam ficaram cada um com o seu dono");
		palco.conferir(palco.noServidor(p -> {
			// cada um volta do seu arquivo (o dono do mundo, do level.dat): se o computador cair agora, ele já tem o galeto novo, e só ele
			final String salvo = doArquivoDoMundo(p);
			return salvo.contains(gravado(dele.get(0))) && !salvo.contains(gravado(meus.get(1)));
		}), "a troca já está gravada no arquivo do mundo");
		palco.foto("cruzando");
		palco.esperar(26);
		palco.foto("trocados");
		palco.conferirIgual("Zeca", palco.noServidor(p -> EquipeTreinador.de(p).achar(dele.get(0)).memoria().primeiroDono()), "guarda o primeiro dono");
		palco.conferir(palco.noServidor(p -> Descobertas.de(p).conhecimento("pirococo") == Descobertas.Conhecimento.CAPTURADA), "vale como capturado no Galetário");
		palco.esperar(80);
		palco.conferir(palco.noCliente(mc -> Mapinha.aparece()), "e volta quando eles somem");
		palco.fazerNoCliente(mc -> mc.setScreen(new br.galetocraft.client.tela.TelaGaleto(null, mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).achar(dele.get(0)))));
		palco.esperar(4);
		palco.foto("ficha");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private static String doArquivoDoMundo(ServerPlayer p) {
		final var s = p.level().getServer();
		try {
			// num servidor dedicado ninguém é o dono do mundo: cada um volta do seu arquivo de jogador
			final var dados = s.isDedicatedServer()
					? NbtIo.readCompressed(s.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(p.getStringUUID() + ".dat"), NbtAccounter.unlimitedHeap())
					: NbtIo.readCompressed(s.getWorldPath(LevelResource.LEVEL_DATA_FILE), NbtAccounter.unlimitedHeap())
							.getCompoundOrEmpty("Data").getCompoundOrEmpty("Player");
			return dados.getCompoundOrEmpty("fabric:attachments").getCompoundOrEmpty("galetocraft:equipe_treinador").toString();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** A identidade de um galeto como ela aparece no arquivo. */
	private static String gravado(UUID id) {
		return UUIDUtil.CODEC.encodeStart(NbtOps.INSTANCE, id).getOrThrow().toString();
	}

	/** Os dois se agacham ao mesmo tempo por uns ticks e se levantam. */
	private void juntos() {
		palco.contexto.getInput().holdKey(o -> o.keyShift);
		palco.fazerNoServidor(p -> zeca(p).setShiftKeyDown(true));
		palco.esperar(8);
		palco.contexto.getInput().releaseKey(o -> o.keyShift);
		palco.fazerNoServidor(p -> zeca(p).setShiftKeyDown(false));
		palco.esperar(2);
	}

	/** Uma troca com os dois cartões na mesa. */
	private void mesa() {
		bandos();
		olhar();
		palco.fazerNoServidor(p -> {
			final ServerPlayer z = zeca(p);
			Troca.clicar(z, p);
			Troca.clicar(p, z);
			Troca.oferecer(p, meus.get(0));
			Troca.oferecer(z, dele.get(0));
		});
		palco.esperar(3);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		if (!trocando())
			palco.conferir(false, "a mesa não abriu");
	}

	private void acabou(String quando) {
		palco.esperar(4);
		palco.conferir(!trocando(), quando + ": a conversa acaba");
		palco.conferir(palco.noCliente(mc -> TrocaNoAr.estado() == null), quando + ": os cartões somem");
		inteiros(quando);
		palco.conferir(donoDos(meus), quando + ": cada um fica com os seus");
	}

	private void tropecos() {
		mesa();
		palco.esperar(35);
		palco.fazerNoServidor(p -> {
			Troca.oferecer(p, meus.get(1));
			zeca(p).setShiftKeyDown(true);
			p.setShiftKeyDown(true);
		});
		palco.contexto.getInput().holdKey(o -> o.keyShift);
		palco.esperar(12);
		palco.conferir(donoDos(meus) && trocando(), "trocar o cartão no último instante não fecha a troca");
		palco.contexto.getInput().releaseKey(o -> o.keyShift);
		palco.fazerNoServidor(p -> zeca(p).setShiftKeyDown(false));
		palco.fazerNoServidor(p -> Troca.desistir(p));
		acabou("desistir");

		mesa();
		palco.fazerNoServidor(p -> zeca(p).snapTo(0.5, -60, 14, 180, 0));
		acabou("um se afastou");

		mesa();
		palco.comando("execute in minecraft:the_nether run tp @p 0.5 100 0.5");
		palco.esperar(20);
		acabou("um mudou de mundo");
		olhar();
		palco.esperar(30);

		mesa();
		palco.fazerNoServidor(p -> zeca(p).setHealth(0));
		acabou("um morreu");

		mesa();
		palco.fazerNoServidor(p -> ServerPlayerEvents.LEAVE.invoker().onLeave(zeca(p)));
		acabou("a conexão caiu");

		mesa();
		palco.fazerNoServidor(p -> {
			final EquipeTreinador eq = EquipeTreinador.de(p);
			EquipeTreinador.gravar(p, eq.favoritar(meus.get(0)));
		});
		palco.esperar(3);
		palco.conferir(palco.noCliente(mc -> TrocaNoAr.estado() != null && TrocaNoAr.estado().minha().isEmpty()), "o oferecido ganhou estrela: a oferta cai");
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).favoritar(meus.get(0))));
		palco.fazerNoServidor(p -> p.level().getServer().saveEverything(true, true, true));
		inteiros("o mundo salvou no meio");
		Relogio.acelerar(palco, 2500);
		acabou("dois minutos parados");

		mesa();
		palco.conferir(palco.noServidor(p -> GerenciadorRinhas.iniciar(p, new Desafio(Desafio.Tipo.GALISTA, "Tonho da Feira", "Tonho",
				List.of(Palco.galeto("frankoco:10", p.getRandom()))).em(p.position().add(0, 0, 8)), null)), "a Rinha começou");
		palco.esperar(3);
		palco.conferir(!trocando(), "começou uma Rinha: a conversa acaba");
		inteiros("Rinha no meio");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.esperarAte(200, () -> palco.noServidor(p -> !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p)));
		palco.limpar();
	}

	private void naoEntram() {
		bandos();
		olhar();
		palco.fazerNoCliente(mc -> ClientPlayNetworking.send(new Troca.Oferecer(Optional.of(meus.get(0)))));
		palco.esperar(3);
		palco.conferir(!trocando(), "oferecer sem conversa não faz nada");
		palco.fazerNoServidor(p -> {
			EquipeTreinador eq = EquipeTreinador.de(p);
			eq = eq.mudar(meus.get(0), g -> g.comMemoria(g.memoria().comInicial())).favoritar(meus.get(1));
			EquipeTreinador.gravar(p, eq);
			Troca.clicar(zeca(p), p);
			Troca.clicar(p, zeca(p));
		});
		// um por vez: a recusa do último apagaria a oferta de quem tivesse entrado antes
		final String[] nomes = { "o inicial não entra", "o favorito não entra", "o galeto dos outros não entra" };
		final List<UUID> casos = List.of(meus.get(0), meus.get(1), dele.get(0));
		for (int i = 0; i < casos.size(); i++) {
			final UUID id = casos.get(i);
			palco.fazerNoServidor(p -> Troca.oferecer(p, id));
			palco.esperar(3);
			palco.conferir(palco.noCliente(mc -> TrocaNoAr.estado() != null && TrocaNoAr.estado().minha().isEmpty()), nomes[i]);
		}
		palco.fazerNoServidor(p -> Troca.oferecer(p, meus.get(2)));
		palco.esperar(3);
		palco.conferir(palco.noCliente(mc -> !TrocaNoAr.estado().minha().isEmpty()), "e o que pode entrar entra");
		palco.fazerNoServidor(p -> Troca.oferecer(p, null));
		palco.esperar(3);
		palco.fazerNoCliente(mc -> palco.log("tela " + mc.screen));
		final int[] t = Ponteiro.tela(palco);
		Ponteiro.mover(palco, (t[0] - 404) / 2.0 + 10 + 13, (t[1] - 226) / 2.0 + 5 + 25 + 13);
		palco.foto("nao_entra");
		palco.fazerNoServidor(p -> Troca.desistir(zeca(p)));
		palco.esperar(3);
		palco.conferirIgual("nenhuma", palco.tela(), "o outro desistiu: a tela fecha");
		inteiros("ofertas proibidas");
	}

	private void telaGrandeEIngles() {
		Ponteiro.telaGrande(palco, () -> {
			mesa();
			palco.fazerNoServidor(p -> {
				final Guardado forte = Palco.galeto("quetzalcoco:70", p.getRandom());
				EquipeTreinador.gravar(zeca(p), EquipeTreinador.de(zeca(p)).comCapturado(new Guardado(forte.id(), forte.especie(), forte.individuo(),
						forte.memoria().comApelido("Relâmpago do Sertão").trocadoPor("Mariazinha"))));
				Troca.oferecer(zeca(p), forte.id());
				Troca.clicar(p, zeca(p));
			});
			palco.esperar(6);
			palco.foto("grande");
			palco.fazerNoCliente(mc -> mc.setScreen(null));
			palco.esperar(40);
			palco.foto("grande_no_ar");
			palco.fazerNoServidor(p -> zeca(p).snapTo(0.5, -60, 2.0, 180, 0));
			palco.esperar(5);
			palco.foto("grande_perto");
		});
		Ponteiro.emIngles(palco, p0 -> {
			palco.fazerNoServidor(p -> Troca.clicar(p, zeca(p)));
			palco.esperar(5);
			palco.foto("ingles");
			palco.fazerNoCliente(mc -> mc.setScreen(null));
			palco.fazerNoServidor(p -> Troca.desistir(p));
			palco.esperar(5);
		});
	}
}
