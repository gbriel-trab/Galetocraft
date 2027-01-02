package br.galetocraft.teste.cena;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.guia.Guia;
import br.galetocraft.guia.Passo;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.AcessoPoleiro;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.client.tela.TelaPoleiro;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galo.Individuo;
import br.galetocraft.mestre.Plumas;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** O balaio da manhã: o dia vira e cada morador deixa um presente; um toque leva tudo; e os casos ruins. */
public final class BalaioCena implements CenaNoJogo {
	private static final BlockPos AQUI = new BlockPos(0, -60, 8), OUTRO = new BlockPos(4, -60, 12);
	/** Nome, nível e soma do Sangue: um de cada degrau, com quem mais pode. */
	private static final String[] GALETOS = { "taturico:14:100", "pirococo:33:120", "cocorrego:20:155", "faiscoco:22:181", "quetzalcoco:40:130", "mariposoco:9:149",
			"cabacoco:12:152", "sirenoco:30:90", "libeloco:7:183", "morcegalo:5:60" };
	private Palco palco;
	private long dia = 100;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("fill -20 -60 -20 24 -50 28 air");
		palco.comando("time set " + (dia * 24000 + 6000));
		palco.fazerNoServidor(p -> {
			p.setAttached(Plumas.TIPO, Plumas.MESTRES);
			p.setAttached(Moradores.TIPO, Map.of());
			p.getInventory().clearContent();
			Guia.testePassos(p, List.of(Passo.values())); // os prêmios do guia cairiam na mochila no meio da conta
			EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, true);
			for (String g : GALETOS)
				eq = eq.comCapturado(comSangue(g, p));
			EquipeTreinador.gravar(p, eq);
		});
		palco.conferir(palco.noServidor(p -> PoleiroCena.por(p, AQUI) && PoleiroCena.por(p, OUTRO)), "dois poleiros no terreiro");
		PlumasCena.ouvir();
		primeiroDia();
		deTodosOsLados();
		retratos();
		mochilaCheia();
		umPorDia();
		visita();
		dormir();
		tela();
		quebrar();
		palco.comando("fill -20 -60 -20 24 -50 28 air");
		palco.semNinguem();
		palco.comando("time set noon");
	}

	// ---------------------------------------------------------------- atalhos

	private static Guardado comSangue(String texto, ServerPlayer p) {
		final String[] t = texto.split(":");
		final int soma = Integer.parseInt(t[2]);
		final JsonObject o = Individuo.CODEC.encodeStart(JsonOps.INSTANCE, Individuo.novo(DadosGaletocraft.get().especie(t[0]), p.getRandom(), Integer.parseInt(t[1])))
				.getOrThrow().getAsJsonObject();
		final JsonArray sangue = new JsonArray();
		IntStream.range(0, 6).forEach(i -> sangue.add(soma / 6 + (i < soma % 6 ? 1 : 0)));
		o.add("sangue", sangue);
		return new Guardado(UUID.randomUUID(), t[0], Individuo.CODEC.parse(JsonOps.INSTANCE, o).getOrThrow());
	}

	private static PoleiroMemoria memoria(ServerPlayer p, BlockPos onde) {
		return (PoleiroMemoria) p.level().getBlockEntity(onde);
	}

	/** Os ovos do balaio olhado por último: um de cada fêmea que deixou presente. */
	private int ovos;

	private List<String> presentes(BlockPos onde) {
		ovos = palco.noServidor(p -> AcessoPoleiro.ovos(memoria(p, onde)));
		return palco.noServidor(p -> AcessoPoleiro.presentes(memoria(p, onde)));
	}

	private boolean cheio(BlockPos onde) {
		return palco.noCliente(mc -> mc.level.getBlockState(onde).getValue(PoleiroBlock.CHEIO));
	}

	private void morar(BlockPos onde, boolean mora, int... quais) {
		palco.fazerNoServidor(p -> {
			for (int i : quais)
				Moradores.atender(p, new Moradores.Morar(onde, EquipeTreinador.de(p).todos().get(i).id(), mora));
		});
	}

	/** Outro dia, de manhã; espera a volta do poleiro. */
	private void amanhecer() {
		palco.comando("time set " + (++dia * 24000 + 1500));
		palco.esperar(25);
	}

	private void olhar(Vec3 olho, Vec3 alvo) {
		final Vec3 d = alvo.subtract(olho);
		palco.comando(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", olho.x, olho.y - 1.62, olho.z, Math.toDegrees(Math.atan2(-d.x, d.z)),
				-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))));
		palco.esperar(6);
	}

	/** Para longe da mira de quem clica (só passeiam em volta; voltam sozinhos). */
	private void semGenteNaFrente() {
		palco.fazerNoServidor(p -> Palco.galetos(p).forEach(g -> g.snapTo(-8, -60, 14, 0, 0)));
		palco.esperar(3);
	}

	/** Um toque de verdade: olha para este ponto e aperta o botão. */
	private void tocar(Vec3 olho, Vec3 alvo) {
		for (int vez = 0; vez < 4; vez++) {
			umToque(olho, alvo);
			if (List.of("nenhuma", "TelaPoleiro").contains(palco.tela()))
				return;
			palco.log("entrou alguém na frente: " + palco.tela()); // um morador passou bem na hora, e o toque abriu a ficha dele
			palco.fazerNoCliente(mc -> mc.setScreen(null));
			palco.esperar(5);
		}
	}

	private void umToque(Vec3 olho, Vec3 alvo) {
		semGenteNaFrente();
		olhar(olho, alvo);
		// no servidor dedicado o jogador ainda vê por uns instantes, na frente do balaio, quem já foi tirado dali: clicaria nele
		for (int i = 0; i < 5 && !palco.esperarAte(20, () -> palco.noCliente(mc -> !(mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult))); i++)
			semGenteNaFrente();
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.esperar(8);
	}

	private Vec3 balaio() {
		return palco.noServidor(p -> AcessoPoleiro.balaio(memoria(p, AQUI)));
	}

	/** Em pé na frente do balaio, a esta distância, com o poleiro virado para {@code frente}. */
	private Vec3 olhoNaFrente(Direction frente, double longe) {
		return balaio().add(frente.getStepX() * longe, 1.25, frente.getStepZ() * longe);
	}

	private void virar(Direction frente) {
		palco.fazerNoServidor(p -> {
			for (BlockPos b : List.of(AQUI, AQUI.above())) {
				final BlockState e = p.level().getBlockState(b);
				p.level().setBlock(b, e.setValue(PoleiroBlock.FACING, frente), Block.UPDATE_CLIENTS);
			}
		});
		palco.esperar(4);
	}

	/** O que está na mochila, sem o pedaço de mapa: às vezes há um no fundo do balaio, por sorteio, e ele não é presente de ninguém. */
	private static Map<String, Integer> mochila(ServerPlayer p) {
		final Map<String, Integer> m = new HashMap<>();
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			final ItemStack s = p.getInventory().getItem(i);
			if (!s.isEmpty() && !s.is(br.galetocraft.registro.ModItens.PEDACO_DE_MAPA))
				m.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath(), s.getCount(), Integer::sum);
		}
		return m;
	}

	/** Os presentes juntos, com os {@link #ovos}. */
	private Map<String, Integer> somar(List<String> presentes) {
		final Map<String, Integer> m = new HashMap<>();
		presentes.stream().map(s -> s.substring(s.lastIndexOf(": ") + 2).split(" ")).forEach(x -> m.merge(x[1], Integer.parseInt(x[0]), Integer::sum));
		if (ovos > 0)
			m.merge("egg", ovos, Integer::sum);
		return m;
	}

	private static Map<String, Integer> noChao(ServerPlayer p) {
		final Map<String, Integer> m = new HashMap<>();
		p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(12), e -> !e.getItem().is(br.galetocraft.registro.ModItens.PEDACO_DE_MAPA))
				.forEach(e -> m.merge(BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).getPath(), e.getItem().getCount(), Integer::sum));
		return m;
	}

	private void limparMochila() {
		palco.fazerNoServidor(p -> p.getInventory().clearContent());
	}

	// ---------------------------------------------------------------- as partes

	private void primeiroDia() {
		palco.comando("tp @p 0.5 -60 4.5 0 10");
		palco.esperar(3);
		morar(AQUI, true, 0, 1, 2);
		palco.esperar(45);
		palco.conferirIgual(List.of(), presentes(AQUI), "quem se mudou hoje ainda não deixa nada");
		palco.conferir(!cheio(AQUI), "e o balaio está vazio");
		semGenteNaFrente();
		olhar(olhoNaFrente(Direction.NORTH, 2.4), balaio());
		palco.foto("vazio");
		tocar(olhoNaFrente(Direction.NORTH, 1.6), balaio());
		palco.conferirIgual("TelaPoleiro", palco.tela(), "balaio vazio: o toque abre a tela do poleiro");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		amanhecer();
		final List<String> l = presentes(AQUI);
		palco.log("de manhã: " + l);
		palco.conferirIgual(3, l.size(), "de manhã, um presente de cada morador");
		palco.conferir(l.contains("Taturico: 1 leather"), "Caipira de Terra: couro");
		palco.conferir(l.stream().anyMatch(s -> s.equals("Pirococó: 1 blaze_powder") || s.equals("Pirococó: 1 magma_cream")), "Encantado de Fogo: degrau 4");
		palco.conferir(l.stream().anyMatch(s -> s.equals("Cocórrego: 1 sponge") || s.equals("Cocórrego: 1 heart_of_the_sea")), "Encantado de Água com Sangue 155: degrau 5");
		palco.conferir(cheio(AQUI) && !cheio(OUTRO), "o balaio aparece cheio, e o do outro poleiro vazio");
		palco.conferir(palco.noServidor(p -> {
			final PoleiroMemoria b = AcessoPoleiro.salvarELer(memoria(p, AQUI));
			b.setLevel(p.level());
			AcessoPoleiro.conferirBalaio(b);
			return AcessoPoleiro.presentes(b).equals(l);
		}), "salvar e abrir de novo não sorteia outra vez");
		tocar(olhoNaFrente(Direction.NORTH, 1.6), new Vec3(0.5, -59.4, 8.38));
		palco.conferirIgual("TelaPoleiro", palco.tela(), "com o balaio cheio, tocar no mourão ainda abre a tela");
		palco.conferirIgual(3, presentes(AQUI).size(), "e não leva nada");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		limparMochila(); // os prêmios do guia de quem começa chegam nessa hora
		PlumasCena.LEU.clear();
		tocar(olhoNaFrente(Direction.NORTH, 1.6), balaio());
		palco.foto("pegou");
		palco.conferirIgual("nenhuma", palco.tela(), "um toque no balaio não abre tela");
		palco.conferirIgual(somar(l), palco.noServidor(BalaioCena::mochila), "e tudo vai para a mochila");
		PlumasCena.LEU.remove(br.galetocraft.texto.Textos.t("rasgado.do_balaio").getString());
		palco.conferir(PlumasCena.LEU.stream().filter(s -> s.contains("Taturico") && s.contains("Cocórrego")).count() == 1, "a frase conta quem trouxe o quê: " + PlumasCena.LEU);
		palco.conferir(!cheio(AQUI), "e o balaio fica vazio");
		palco.esperar(45);
		palco.conferirIgual(List.of(), presentes(AQUI), "pegou hoje: outro só amanhã");
	}

	/** Fotos limpas da arte, sem nada na frente, com o balaio vazio e cheio. */
	private void retratos() {
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.contexto.getInput().resizeWindow(1920, 1080);
		for (boolean cheio : new boolean[] { false, true }) {
			if (cheio)
				amanhecer();
			else
				palco.esperar(120); // as peninhas de quem acabou de pegar caem
			final String q = cheio ? "cheio" : "vazio";
			semGenteNaFrente();
			olhar(balaio().add(0.55, 0.75, -1.15), balaio().add(-0.05, 0.12, 0.1));
			palco.foto("arte_" + q);
			olhar(new Vec3(2.1, -58.38, 5.4), new Vec3(0.45, -59.2, 8.4));
			palco.foto("arte_poleiro_" + q);
			palco.fazerNoServidor(p -> {
				final List<GaloEntity> g = Moradores.testeCorpos(memoria(p, AQUI));
				g.get(0).snapTo(1.9, -60, 7.9, 150, 0);
				g.get(1).snapTo(-0.9, -60, 9.6, 200, 0);
			});
			olhar(new Vec3(1.8, -58.38, 4.4), new Vec3(0.5, -59.2, 8.5));
			palco.foto("arte_terreiro_" + q);
		}
		tocar(olhoNaFrente(Direction.NORTH, 1.6), balaio());
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
	}

	/** Os quatro lados do bloco: visto de perto e de longe, e o toque cai no balaio em todos. */
	private void deTodosOsLados() {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			virar(d);
			amanhecer();
			limparMochila();
			semGenteNaFrente();
			olhar(olhoNaFrente(d, 2.6).add(d.getClockWise().getStepX(), 0, d.getClockWise().getStepZ()), balaio().add(0, 0.2, 0));
			palco.foto("perto_" + d.getName());
			final List<String> l = presentes(AQUI);
			tocar(olhoNaFrente(d, 1.6), balaio());
			palco.conferir(l.size() == 3 && somar(l).equals(palco.noServidor(BalaioCena::mochila)) && palco.tela().equals("nenhuma"), "virado para " + d.getName() + ", o toque no balaio leva tudo (" + l + ", na mochila " + palco.noServidor(BalaioCena::mochila) + ", tela " + palco.tela() + ")");
			amanhecer();
			// na ponta da pena, que passa da boca do balaio, e pelo lado de trás
			limparMochila();
			tocar(olhoNaFrente(d.getOpposite(), 2.2).add(d.getCounterClockWise().getStepX() * 0.6, 0, d.getCounterClockWise().getStepZ() * 0.6), balaio().add(0, 0.12, 0));
			palco.log("por trás, virado para " + d.getName() + ": " + palco.tela() + " " + palco.noServidor(BalaioCena::mochila));
			palco.fazerNoCliente(mc -> mc.setScreen(null));
		}
		virar(Direction.NORTH);
		amanhecer();
		semGenteNaFrente();
		final Vec3 meio = new Vec3(0.5, -59.3, 8.5);
		for (Direction d : Direction.Plane.HORIZONTAL) {
			palco.fazerNoCliente(mc -> mc.gui.getChat().clearMessages(true));
			olhar(meio.add(d.getStepX() * 10, 1.0, d.getStepZ() * 10), meio);
			palco.foto("longe_" + d.getName());
		}
		tocar(olhoNaFrente(Direction.NORTH, 1.6), balaio());
		semGenteNaFrente();
		olhar(meio.add(0, 1.0, -10), meio);
		palco.foto("longe_vazio");
	}

	private void mochilaCheia() {
		amanhecer();
		final List<String> l = presentes(AQUI);
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < 36; i++)
				p.getInventory().setItem(i, new ItemStack(Items.STICK, 64));
			p.getInventory().setItem(7, new ItemStack(Items.LEATHER, 63));
		});
		tocar(olhoNaFrente(Direction.NORTH, 1.6), balaio());
		palco.conferirIgual(64, palco.noServidor(p -> mochila(p).get("leather")), "mochila cheia: o que ainda cabe entra");
		final Map<String, Integer> esperado = somar(l);
		esperado.remove("leather");
		palco.conferirIgual(esperado, palco.noServidor(BalaioCena::noChao), "e o resto cai aos pés");
		palco.conferir(palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(12)).stream().allMatch(e -> e.distanceTo(p) < 1.5)), "bem perto de quem pegou");
		palco.fazerNoServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(12)).forEach(ItemEntity::discard));
		limparMochila();
	}

	private void umPorDia() {
		amanhecer();
		final List<String> l = presentes(AQUI);
		for (int i = 0; i < 4; i++)
			amanhecer();
		palco.conferirIgual(l, presentes(AQUI), "cinco dias sem pegar: o mesmo presente espera, sem acumular");
		// tirar, pôr de volta e trocar de poleiro no mesmo dia
		tocar(olhoNaFrente(Direction.NORTH, 1.6), balaio());
		morar(AQUI, false, 0);
		palco.esperar(25);
		morar(AQUI, true, 0);
		morar(OUTRO, true, 1);
		palco.esperar(45);
		palco.conferir(presentes(AQUI).isEmpty() && presentes(OUTRO).isEmpty(), "sair e voltar, ou trocar de poleiro, não rende outro no mesmo dia");
		amanhecer();
		palco.conferirIgual(2, presentes(AQUI).size(), "no outro dia: dois num poleiro");
		palco.conferirIgual(1, presentes(OUTRO).size(), "e um no outro");
		// quem sai deixa o que já tinha posto
		morar(AQUI, false, 0);
		palco.esperar(25);
		palco.conferirIgual(2, presentes(AQUI).size(), "quem se muda não leva o presente embora");
		morar(AQUI, true, 0, 1);
		limparMochila();
		// longe dali o terreno descarrega; na volta, um só de cada
		tocar(olhoNaFrente(Direction.NORTH, 1.6), balaio());
		palco.comando("tp @p 900.5 -60 900.5 0 0");
		palco.chegar();
		palco.conferir(palco.esperarAte(600, () -> palco.noServidor(p -> !p.level().isLoaded(AQUI))), "longe, o poleiro descarrega");
		dia += 3;
		amanhecer();
		palco.comando("tp @p 0.5 -60 3.5 0 0");
		palco.chegar();
		palco.esperar(30);
		palco.conferirIgual(3, presentes(AQUI).size(), "três dias longe: na volta, um presente de cada");
	}

	private void visita() {
		final Map<UUID, net.minecraft.core.GlobalPos> casas = palco.noServidor(Moradores::de);
		limparMochila();
		palco.fazerNoServidor(p -> {
			final ServerPlayer amiga = FakePlayer.get(p.level(), new GameProfile(UUID.randomUUID(), "Severina"));
			EquipeTreinador.gravar(amiga, EquipeTreinador.de(p));
			amiga.setAttached(Moradores.TIPO, casas);
			AcessoPoleiro.dono(memoria(p, AQUI), amiga);
		});
		final List<String> l = presentes(AQUI);
		PlumasCena.LEU.clear();
		tocar(olhoNaFrente(Direction.NORTH, 1.6), balaio());
		palco.foto("visita");
		palco.conferirIgual(l, presentes(AQUI), "visita toca no balaio e não leva nada");
		palco.conferir(palco.noServidor(p -> mochila(p).isEmpty()) && palco.tela().equals("nenhuma"), "nem na mochila, nem tela");
		palco.conferir(PlumasCena.LEU.size() == 1 && PlumasCena.LEU.get(0).contains("Severina"), "só lê de quem é: " + PlumasCena.LEU);
		// a dona fora do jogo: os moradores continuam deixando, um de cada
		// enquanto o poleiro era dela, as vagas do jogador voltaram para ele
		palco.fazerNoServidor(p -> {
			p.setAttached(Moradores.TIPO, casas);
			AcessoPoleiro.dono(memoria(p, AQUI), p);
		});
		tocar(olhoNaFrente(Direction.NORTH, 1.6), balaio());
		palco.conferirIgual(somar(l), palco.noServidor(BalaioCena::mochila), "a dona leva o que estava à espera");
		palco.fazerNoServidor(p -> {
			final ServerPlayer amiga = FakePlayer.get(p.level(), new GameProfile(UUID.randomUUID(), "Severina"));
			EquipeTreinador.gravar(amiga, EquipeTreinador.de(p));
			amiga.setAttached(Moradores.TIPO, casas);
			AcessoPoleiro.dono(memoria(p, AQUI), amiga);
		});
		amanhecer();
		palco.conferirIgual(3, presentes(AQUI).size(), "dona fora do jogo: os presentes esperam por ela");
		palco.fazerNoServidor(p -> {
			p.setAttached(Moradores.TIPO, casas);
			AcessoPoleiro.dono(memoria(p, AQUI), p);
		});
		limparMochila();
	}

	/** O caminho de verdade: deitar na cama e acordar com o balaio cheio. */
	private void dormir() {
		tocar(olhoNaFrente(Direction.NORTH, 1.6), balaio());
		palco.conferir(!cheio(AQUI), "à noite o balaio está vazio");
		for (String c : new String[] { "gamerule advance_time true", "time set " + (dia * 24000 + 14000), "setblock -4 -60 1 minecraft:red_bed[part=foot,facing=south]",
				"setblock -4 -60 2 minecraft:red_bed[part=head,facing=south]", "tp @p -2.5 -60 1.5" })
			palco.comando(c);
		palco.esperar(5);
		palco.conferirIgual("sim", palco.noServidor(p -> p.startSleepInBed(new BlockPos(-4, -60, 2)).left().map(String::valueOf).orElse("sim")), "o jogador deita na cama");
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> !p.isSleeping() && p.level().getDayTime() % 24000 < 1000)), "acorda de manhã");
		palco.conferir(palco.esperarAte(40, () -> cheio(AQUI)), "e o balaio já está cheio");
		palco.conferirIgual(3, presentes(AQUI).size(), "com um presente de cada");
		palco.comando("gamerule advance_time false");
		palco.comando("fill -4 -60 1 -4 -60 2 air");
		dia++;
	}

	private void tela() {
		palco.comando("tp @p 0.5 -60 4.5 0 10");
		palco.esperar(3);
		morar(AQUI, true, 3, 4, 5, 6, 7, 8, 9);
		amanhecer();
		// o mesmo quadro nas duas línguas: um presente só, vários, de dois elementos, o Sangue que sobe e o que falta
		final String antes = palco.noCliente(mc -> mc.options.languageCode);
		for (String lingua : antes.startsWith("pt") ? List.of("en_us", antes) : List.of("pt_br", antes)) {
			palco.lingua(lingua);
			palco.esperar(5);
			tocar(new Vec3(0.5, -58.38, 5.6), new Vec3(0.5, -59.4, 8.38));
			palco.conferirIgual("TelaPoleiro", palco.tela(), "a tela do poleiro (" + lingua + ")");
			for (int i : new int[] { 0, 2, 3, 5, 9 }) {
				mouse("vaga", i);
				palco.foto("dica_" + lingua + "_" + GALETOS[i].split(":")[0]);
			}
			mouse("ninho", 9);
			palco.foto("dica_" + lingua + "_ninho");
			palco.contexto.getInput().resizeWindow(1920, 1080);
			palco.esperar(4);
			mouse("vaga", 3);
			palco.foto("dica_" + lingua + "_grande");
			palco.contexto.getInput().resizeWindow(854, 480);
			palco.esperar(4);
			palco.fazerNoCliente(mc -> mc.setScreen(null));
		}
		presentes(AQUI); // conta também os ovos de hoje
		PlumasCena.LEU.clear();
		tocar(olhoNaFrente(Direction.NORTH, 1.6), balaio());
		palco.foto("frase_de_dez");
		palco.log("dez moradores: " + PlumasCena.LEU);
		palco.conferirIgual(ovos > 0 ? 5 : 4, PlumasCena.LEU.isEmpty() ? 0 : PlumasCena.LEU.get(0).split("·").length, "dez presentes: a frase conta três, quantos mais e os ovos");
	}

	private void mouse(String parte, int i) {
		final double[] onde = palco.noCliente(mc -> {
			final int[] o = ((TelaPoleiro) mc.screen).onde(parte, i);
			final double e = mc.getWindow().getGuiScale();
			return new double[] { o[0] * e, o[1] * e };
		});
		palco.contexto.getInput().setCursorPos(onde[0], onde[1]);
		palco.esperar(2);
	}

	private void quebrar() {
		amanhecer();
		limparMochila();
		final List<String> l = presentes(AQUI);
		palco.conferirIgual(10, l.size(), "dez moradores, dez presentes");
		palco.comando("tp @p 0.5 -60 1.5 0 10");
		palco.fazerNoServidor(p -> {
			p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(20)).forEach(ItemEntity::discard); // a cama que se desfez
			p.setGameMode(GameType.SURVIVAL);
			p.gameMode.destroyBlock(AQUI.above());
		});
		palco.esperar(10);
		final Map<String, Integer> esperado = somar(l);
		esperado.merge("poleiro", 1, Integer::sum);
		palco.conferirIgual(esperado, palco.noServidor(BalaioCena::noChao), "quebrou o poleiro: os presentes caem no chão, uma vez só");
		palco.fazerNoServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(20)).forEach(ItemEntity::discard));
	}
}
