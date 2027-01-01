package br.galetocraft.teste.cena;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import br.galetocraft.client.tela.AvisoDaVila;
import br.galetocraft.client.tela.TelaLoja;
import br.galetocraft.comercio.Loja;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.registro.BlocoDoTerreiro;
import br.galetocraft.vila.AcessoVilas;
import br.galetocraft.vila.BancaBlock;
import br.galetocraft.vila.DadosDaVila;
import br.galetocraft.vila.Marca;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PlacaMemoria;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.PlaceCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;

/**
 * As vilas de pé num mundo plano: um sítio, uma vila e uma cidade inteiros, com a gente vivendo o dia. GALETO_VILA=sitio,cidade
 * escolhe quais (custo mede a geração; lotada, só a cidade com o mundo cheio de gente; muitas, vinte vilas com alguém em cada uma;
 * voltas, quinze idas e vindas à cidade; ouvido, o que se ouve parado no largo da cidade);
 * GALETO_ESTILO troca o estilo (fazenda). As fotos são do alto, da rua e de dentro, de dia, à tardinha e de noite.
 */
public final class VilaCena implements CenaNoJogo {
	private static final String ESTILO = System.getenv().getOrDefault("GALETO_ESTILO", "fazenda");
	/** O peso é contado no tempo do processador: o de parede cresce com o que mais a máquina estiver fazendo. */
	private static final ThreadMXBean TRABALHO = ManagementFactory.getThreadMXBean();
	/** Quantos moradores se veem, no mínimo, de qualquer beira do largo durante o dia. */
	private static final Map<String, Integer> A_VISTA = Map.of("sitio", 1, "vila", 3, "cidade", 6);
	/** RAIO: em pedaços do mundo, o que a maior das vilas alcança. */
	private static final int CHAO = -60, RAIO = 7;

	/** Uma vila de pé: o meio da praça e para onde o desenho dela foi virado. */
	record Lugar(String tamanho, BlockPos praca, BoundingBox caixa, net.minecraft.world.level.block.Rotation giro) {
		/** Um ponto contado do meio da praça, como no desenho (o sul do desenho é a entrada). */
		Vec3 ponto(double x, double y, double z) {
			final double gx = switch (giro) {
				case NONE -> x;
				case CLOCKWISE_90 -> -z;
				case CLOCKWISE_180 -> -x;
				case COUNTERCLOCKWISE_90 -> z;
			}, gz = switch (giro) {
				case NONE -> z;
				case CLOCKWISE_90 -> x;
				case CLOCKWISE_180 -> -z;
				case COUNTERCLOCKWISE_90 -> -x;
			};
			return Vec3.atBottomCenterOf(praca).add(gx, y, gz);
		}
	}

	@Override
	public void rodar(Palco palco) {
		final List<String> quais = List.of(System.getenv().getOrDefault("GALETO_VILA", "sitio,vila,cidade").split(","));
		palco.limpar();
		palco.bando("taturico:20");
		Relogio.comandos(palco, "gamemode creative @p", "gamerule advance_time false", "time set 2000", "weather clear");
		if (quais.contains("sitio"))
			sitio(palco);
		if (quais.contains("vila"))
			vila(palco);
		if (quais.contains("cidade"))
			cidade(palco);
		if (quais.contains("lotada")) {
			final Lugar l = erguer(palco, "cidade", 5000, 0);
			naPraca(palco, l);
			lotada(palco, l);
		}
		if (quais.contains("voltas")) {
			final Lugar l = erguer(palco, "cidade", 5000, 0);
			naPraca(palco, l);
			voltas(palco, l, 15);
		}
		if (quais.contains("peso"))
			peso(palco, erguer(palco, "cidade", 5000, 0));
		if (quais.contains("ouvido"))
			ouvido(palco, erguer(palco, "cidade", 5000, 0));
		if (quais.contains("custo"))
			custoDeGerar(palco);
		if (quais.contains("muitas"))
			muitas(palco);
		if (quais.contains("manhas"))
			manhas(palco);
		palco.comando("forceload remove all");
		palco.limpar();
	}

	/** Até quantos pedaços de mundo o jogador vê. O servidor só manda os de longe depois de saber. */
	static void desenharLonge(Palco palco, int pedacos) {
		palco.fazerNoCliente(mc -> {
			mc.options.renderDistance().set(pedacos);
			mc.options.broadcastOptions();
		});
		palco.esperar(5);
	}

	// ---------------------------------------------------------------- pôr de pé

	/** Põe esta construção no mundo do jeito que ele mesmo põe: primeiro o começo dela, depois as peças. Devolve em quantos milissegundos. */
	static double por(Palco palco, String qual, int x, int z) {
		palco.comando("tp @p " + x + " " + (CHAO + 90) + " " + z);
		voar(palco);
		palco.comando("forceload add " + (x - RAIO * 16) + " " + (z - RAIO * 16) + " " + (x + RAIO * 16) + " " + (z + RAIO * 16));
		palco.carregar(x - RAIO * 16, z - RAIO * 16, x + RAIO * 16, z + RAIO * 16);
		final double[] ms = new double[1];
		palco.conferirIgual("", palco.noServidor(p -> {
			final ServerLevel m = (ServerLevel) p.level();
			final Holder.Reference<Structure> e = m.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Identifier.parse(qual)));
			EstruturasCena.registrar(m, e, new ChunkPos(new BlockPos(x, 0, z)));
			final long antes = System.nanoTime();
			try {
				PlaceCommand.placeStructure(m.getServer().createCommandSourceStack().withLevel(m).withSuppressedOutput(), e, new BlockPos(x, 0, z));
				ms[0] = (System.nanoTime() - antes) / 1e6;
				return "";
			} catch (CommandSyntaxException falha) {
				return falha.getMessage();
			}
		}), qual + ": o mundo aceita");
		return ms[0];
	}

	/** Uma vila de pé, com quem chama longe dela, no ar. */
	static Lugar erguer(Palco palco, String tamanho, int x, int z) {
		return erguer(palco, tamanho, ESTILO, x, z);
	}

	static Lugar erguer(Palco palco, String tamanho, String estilo, int x, int z) {
		palco.comando("gamemode creative @p");
		palco.log(tamanho + " de pé em " + (int) por(palco, "galetocraft:" + tamanho + "_" + estilo, x, z) + " ms");
		final Lugar l = lugar(palco, tamanho, x, z);
		palco.log(tamanho + ": praça em " + l.praca.toShortString() + ", giro " + l.giro + ", " + l.caixa);
		palco.conferirIgual(CHAO, l.praca.getY(), tamanho + ": o chão da praça é o chão do mundo");
		palco.conferirIgual(0, palco.noServidor(p -> EstruturasCena.marcas((ServerLevel) p.level(), new ChunkPos(new BlockPos(x, 0, z)), RAIO)), tamanho + ": blocos de montagem esquecidos");
		palco.comando("forceload remove all"); // daqui em diante ela carrega, dorme e volta do disco como no jogo de todo dia
		return l;
	}

	private static Lugar lugar(Palco palco, String tamanho, int x, int z) {
		return palco.noServidor(p -> {
			final StructureStart s = ((ServerLevel) p.level()).structureManager().startsForStructure(new ChunkPos(new BlockPos(x, 0, z)), t -> true).getFirst();
			final BoundingBox b = s.getPieces().getFirst().getBoundingBox();
			return new Lugar(tamanho, new BlockPos((b.minX() + b.maxX()) / 2, b.minY() + 1, (b.minZ() + b.maxZ()) / 2), s.getBoundingBox(),
					((PoolElementStructurePiece) s.getPieces().getFirst()).getRotation());
		});
	}

	private static void voar(Palco palco) {
		palco.fazerNoServidor(p -> {
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
		});
	}

	// ---------------------------------------------------------------- fotos

	/** A câmera neste ponto da vila, olhando para outro. Os pontos são os do desenho, contados do meio da praça. */
	static void olhar(Palco palco, Vec3 olho, Vec3 alvo) {
		final Vec3 d = alvo.subtract(olho);
		voar(palco);
		palco.comando(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", olho.x, olho.y - 1.62, olho.z, Math.toDegrees(Math.atan2(-d.x, d.z)),
				-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))));
		palco.chegar();
	}

	static void foto(Palco palco, Vec3 olho, Vec3 alvo, String nome) {
		olhar(palco, olho, alvo);
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.esperar(30);
		final AABB perto = AABB.ofSize(olho, 2.6, 2, 2.6); // ninguém passando bem na frente da câmera, nem falando tão perto que o balão tape a vista
		palco.esperarAte(300, () -> palco.noServidor(p -> p.level().getEntitiesOfClass(PovoEntity.class, perto.inflate(2),
				e -> e.getBoundingBox().intersects(perto) || !e.fala().getString().isEmpty() && e.getEyePosition().closerThan(olho, 2.9)).isEmpty()));
		final int[] pronto = {0};
		palco.esperarAte(300, () -> (pronto[0] = palco.noCliente(mc -> mc.levelRenderer.hasRenderedAllSections()) ? pronto[0] + 1 : 0) >= 8); // um pedaço que acaba de chegar abre a vista para o seguinte
		palco.foto(nome);
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
	}

	// ---------------------------------------------------------------- o que toda vila cumpre

	static List<AcessoVilas.Casa> casas(Palco palco, Lugar l) {
		return palco.noServidor(p -> AcessoVilas.casas((ServerLevel) p.level()).stream().filter(c -> l.caixa.isInside(c.onde())).toList());
	}

	static List<String> gente(Palco palco) {
		return palco.noServidor(p -> AcessoVilas.acordados((ServerLevel) p.level()).stream()
				.map(e -> e.getName().getString() + " " + e.oficio() + "/" + (e.cara().isEmpty() ? e.corpo() : e.cara())).sorted().toList());
	}

	/** Toda a gente do povo que está no mundo, com ou sem dono: tem de ser a mesma que as casas dizem ter chamado. */
	private static int galetosNoMundo(Palco palco) {
		return palco.noServidor(p -> {
			int n = 0;
			for (var e : ((ServerLevel) p.level()).getAllEntities())
				if (e instanceof GaloEntity)
					n++;
			return n;
		});
	}

	static int noMundo(Palco palco) {
		return palco.noServidor(p -> {
			int n = 0;
			for (var e : ((ServerLevel) p.level()).getAllEntities())
				if (e instanceof PovoEntity)
					n++;
			return n;
		});
	}

	/** Quem está parado dentro de outra pessoa: cada ponto e cada assento é de um só. */
	static List<String> umNoOutro(Palco palco) {
		return palco.noServidor(p -> {
			final List<PovoEntity> parados = AcessoVilas.acordados((ServerLevel) p.level()).stream().filter(AcessoVilas::parada).toList();
			final List<String> ruins = new ArrayList<>();
			for (int i = 0; i < parados.size(); i++)
				for (int j = i + 1; j < parados.size(); j++)
					if (parados.get(i).position().closerThan(parados.get(j).position(), 0.55))
						ruins.add(parados.get(i).getName().getString() + " e " + parados.get(j).getName().getString() + ": " + AcessoVilas.faz(parados.get(i)) + "; " + AcessoVilas.faz(parados.get(j)));
			return ruins;
		});
	}

	/** Vai embora e volta estas vezes: a vila esvazia e enche com a mesma gente. */
	private static void voltas(Palco palco, Lugar l, int vezes) {
		todosNaRua(palco);
		final List<String> quem = gente(palco);
		for (int vez = 1; vez <= vezes; vez++) {
			longe(palco, l);
			palco.conferirIgual(0, noMundo(palco), l.tamanho + ": sem ninguém por perto não fica ninguém (" + vez + ")");
			naPraca(palco, l);
			final List<String> falta = palco.noServidor(p -> AcessoVilas.faltam((ServerLevel) p.level()));
			if (!falta.isEmpty())
				palco.log("faltam: " + falta);
			todosNaRua(palco);
			palco.conferirIgual(quem, gente(palco), l.tamanho + ": volta a mesma gente (" + vez + ")");
			palco.conferirIgual(List.of(), umNoOutro(palco), l.tamanho + ": e ninguém no lugar de outro (" + vez + ")");
		}
	}

	/** Quem ia surgir na frente de quem chega sai pela porta de casa, um pouco depois: espera todos os das casas acordadas. */
	static void todosNaRua(Palco palco) {
		final Supplier<List<String>> faltam = () -> palco.noServidor(p -> AcessoVilas.faltam((ServerLevel) p.level())).stream().filter(f -> f.contains("acordada true")).toList();
		if (!palco.esperarAte(300, () -> faltam.get().isEmpty()))
			palco.log("ainda em casa: " + faltam.get());
	}

	/** Quem tenta andar e não sai do lugar. */
	static List<String> emperrados(Palco palco) {
		return palco.noServidor(p -> AcessoVilas.acordados((ServerLevel) p.level()).stream().filter(AcessoVilas::emperrada).map(e -> e.getName().getString() + " (" + e.oficio() + ") em " + e.position() + ": " + AcessoVilas.faz(e)).toList());
	}

	/** O tempo passa de um em um segundo, e ninguém pode sumir de um lugar e aparecer em outro, nem pular um balcão: devolve quem fez isso. */
	private static List<String> semSaltos(Palco palco, int ticks) {
		final Map<UUID, Vec3> antes = new HashMap<>();
		final List<String> saltos = new ArrayList<>();
		for (int i = 0; i < ticks; i += 20) {
			Relogio.acelerar(palco, 20);
			palco.fazerNoServidor(p -> {
				for (PovoEntity e : AcessoVilas.acordados((ServerLevel) p.level())) {
					final Vec3 a = antes.put(e.getUUID(), e.position());
					if (AcessoVilas.desistiu(e) || AcessoVilas.atrasada(e, 700) && e.tickCount / 20 % 10 == 0)
						palco.log("atrasada: " + AcessoVilas.porQueNaoAnda(e));
					if (a != null && !a.closerThan(e.position(), 5))
						saltos.add(e.getName().getString() + " (" + e.oficio() + ") de " + a + " para " + e.position() + ": " + AcessoVilas.faz(e));
				}
				saltos.addAll(emCimaDeBanca((ServerLevel) p.level()));
			});
		}
		return saltos;
	}

	/** Uma pessoa como estava na última olhada. */
	private record Visto(Vec3 olho, boolean naPorta, String quem) {}

	/** Cruza a vila de ponta a ponta, voando baixo por cima da praça: devolve quem surgiu do nada, ou sumiu, perto de quem joga e na vista dele. */
	private static List<String> cruzar(Palco palco, Lugar l) {
		palco.comando("forceload add " + l.caixa.minX() + " " + l.caixa.minZ() + " " + l.caixa.maxX() + " " + l.caixa.maxZ());
		final Map<Integer, Visto> antes = new HashMap<>();
		final List<String> doNada = new ArrayList<>();
		final int[] passaram = new int[1];
		for (int x = l.caixa.minX() - 84; x <= l.caixa.maxX() + 84; x += 2) {
			final double aqui = x;
			palco.fazerNoServidor(p -> p.teleportTo((ServerLevel) p.level(), aqui, CHAO + 6, l.praca.getZ() + 0.5, Set.of(), -90, 10, true));
			Relogio.acelerar(palco, 8);
			palco.fazerNoServidor(p -> {
				final Map<Integer, Visto> agora = new HashMap<>();
				for (PovoEntity e : AcessoVilas.acordados((ServerLevel) p.level()))
					agora.put(e.getId(), new Visto(e.getEyePosition(), AcessoVilas.naPorta(e), e.getName().getString() + ", " + AcessoVilas.faz(e) + ", em " + e.position()));
				agora.forEach((id, v) -> {
					if (!antes.containsKey(id)) {
						passaram[0]++;
						if (deCaraPara(p, v))
							doNada.add("surgiu " + v.quem);
					}
				});
				antes.forEach((id, v) -> {
					if (!agora.containsKey(id) && deCaraPara(p, v))
						doNada.add("sumiu " + v.quem);
				});
				antes.clear();
				antes.putAll(agora);
			});
		}
		palco.comando("forceload remove all");
		palco.log(l.tamanho + ": cruzada de ponta a ponta, " + passaram[0] + " pessoas foram chamadas no caminho; do nada: " + doNada);
		palco.conferir(passaram[0] > 0, l.tamanho + ": quem a cruza acorda a gente dela");
		return doNada;
	}

	private static boolean deCaraPara(ServerPlayer p, Visto v) {
		return !v.naPorta && v.olho.closerThan(p.getEyePosition(), 46)
				&& p.level().clip(new ClipContext(p.getEyePosition(), v.olho, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
	}

	private static List<String> emCimaDeBanca(ServerLevel m) {
		return AcessoVilas.casas(m).stream().filter(c -> c.oficio() != null && c.oficio() != Oficio.BENZEDEIRA)
				.flatMap(c -> m.getEntitiesOfClass(PovoEntity.class, new AABB(c.posto()).inflate(2, 1, 2), e -> e.getY() > c.posto().getY() + 0.4).stream()
						.map(e -> e.getName().getString() + " (" + e.oficio() + ") em cima da banca " + c.oficio() + ", em " + e.position() + ": " + AcessoVilas.faz(e))).toList();
	}

	/** Da frente de cada banca não há caminho para cima dela, nem para cima do que fica do lado (o cortador de pedra do garimpo já serviu de escada). */
	private static void balcoesSemEscada(Palco palco, Lugar l) {
		final int[] andam = { 0 };
		final List<String> sobem = palco.noServidor(p -> {
			final ServerLevel m = (ServerLevel) p.level();
			final List<String> r = new ArrayList<>();
			for (AcessoVilas.Casa c : AcessoVilas.casas(m)) {
				if (c.oficio() == null)
					continue;
				final PovoEntity e = Vitrines.gente(m, Oficio.MORADOR, 0, Vec3.atBottomCenterOf(c.onde().relative(c.frente())), 0);
				e.setOnGround(true);
				final Path naRua = e.getNavigation().createPath(c.onde().relative(c.frente(), 3), 0);
				if (naRua != null && naRua.canReach())
					andam[0]++;
				for (BlockPos balcao : List.of(c.onde(), c.onde().relative(c.frente().getClockWise()), c.onde().relative(c.frente().getCounterClockWise()))) {
					final BlockState b = m.getBlockState(balcao);
					if (b.getCollisionShape(m, balcao).isEmpty() || b.is(BlockTags.SLABS) || b.is(BlockTags.STAIRS))
						continue;
					final Path caminho = e.getNavigation().createPath(balcao.above(), 0);
					if (caminho != null && caminho.canReach())
						r.add(c.oficio() + " em " + c.onde().toShortString() + ", por cima de " + b.getBlock().getDescriptionId());
				}
				e.discard();
			}
			return r;
		});
		palco.conferir(andam[0] > 0, l.tamanho + ": da frente das bancas se anda na rua (" + andam[0] + ")");
		palco.conferirIgual(List.of(), sobem, l.tamanho + ": da rua ninguém sobe em balcão");
	}

	/** Quem está enfiado num bloco, na água, no ar, fora da vila ou sentado onde não há banco, e continua assim meio segundo depois: quem sobe um degrau sai do chão por um instante. */
	static List<String> malPostos(Palco palco, Lugar l) {
		final Set<UUID> antes = palco.noServidor(p -> malPostas(p, l).map(PovoEntity::getUUID).collect(Collectors.toSet()));
		if (antes.isEmpty())
			return List.of();
		palco.esperar(10);
		return palco.noServidor(p -> malPostas(p, l).filter(e -> antes.contains(e.getUUID()))
				.map(e -> e.getName().getString() + " (" + e.oficio() + ") em " + e.position() + (AcessoVilas.sentada(e) ? " sentada" : "") + ": " + AcessoVilas.faz(e)).toList());
	}

	private static Stream<PovoEntity> malPostas(ServerPlayer p, Lugar l) {
		return AcessoVilas.acordados((ServerLevel) p.level()).stream().filter(e -> !AcessoVilas.naPorta(e)).filter(e -> {
			if (AcessoVilas.sentada(e)) { // num banco, ou na rede da varanda
				final BlockState assento = e.level().getBlockState(e.blockPosition());
				return !(assento.getBlock() instanceof StairBlock || assento.getBlock() instanceof SlabBlock && assento.getValue(SlabBlock.TYPE) == SlabType.BOTTOM);
			}
			final AABB corpo = e.getBoundingBox().deflate(0.08, 0.05, 0.08);
			return !e.level().noBlockCollision(e, corpo) || e.isInWater() || !l.caixa.isInside(e.blockPosition())
					|| e.level().noBlockCollision(e, e.getBoundingBox().move(0, -0.6, 0));
		});
	}

	static void bancasDeAcordo(Palco palco, Lugar l, int hora) {
		final List<String> erradas = palco.noServidor(p -> {
			final List<String> ruins = new ArrayList<>();
			for (AcessoVilas.Casa c : AcessoVilas.casas((ServerLevel) p.level())) {
				if (c.oficio() == null || !l.caixa.isInside(c.onde()))
					continue;
				final boolean devia = DadosDaVila.horario(c.oficio()).aberto(hora), esta = p.level().getBlockState(c.onde()).getValue(BancaBlock.ABERTA);
				final List<PovoEntity> ali = p.level().getEntitiesOfClass(PovoEntity.class, new AABB(c.posto()), e -> e.oficio() == c.oficio());
				if (devia != esta || devia != (ali.size() == 1))
					ruins.add(c.oficio() + " em " + c.onde().toShortString() + ": devia " + devia + ", está " + esta + ", no posto " + ali.size());
			}
			return ruins;
		});
		palco.conferirIgual(List.of(), erradas, l.tamanho + ": às " + hora + " cada banca está como a hora dela manda, com a pessoa no posto");
	}

	/** Do meio da praça se chega a pé a toda porta e a todo posto: por saltos, de um lugar já alcançado para o seguinte. */
	static void tudoSeAlcanca(Palco palco, Lugar l) {
		final List<String> longe = palco.noServidor(p -> {
			final ServerLevel m = (ServerLevel) p.level();
			final PovoEntity e = AcessoVilas.deProva(m);
			final List<BlockPos> chegou = new ArrayList<>(List.of(l.praca)), faltam = new ArrayList<>(), postos = new ArrayList<>();
			for (AcessoVilas.Casa c : AcessoVilas.casas(m))
				if (l.caixa.isInside(c.onde()) && (c.oficio() != null || c.porta())) {
					faltam.add(c.posto());
					if (c.oficio() != null)
						postos.add(c.posto());
				}
			for (boolean andou = true; andou && !faltam.isEmpty();) {
				andou = false;
				for (BlockPos f : List.copyOf(faltam))
					for (BlockPos de : chegou.stream().filter(b -> b.closerThan(f, 50)).sorted(Comparator.comparingDouble(b -> b.distSqr(f))).limit(4).toList()) {
						e.snapTo(Vec3.atBottomCenterOf(de));
						e.setOnGround(true);
						final var caminho = e.getNavigation().createPath(f, 0);
						if (caminho != null && (caminho.canReach() || postos.contains(f) && caminho.getDistToTarget() <= 1)) { // ao posto basta chegar ao lado
							faltam.remove(f);
							chegou.add(f);
							andou = true;
							break;
						}
					}
			}
			e.discard();
			return faltam.stream().map(BlockPos::toShortString).toList();
		});
		palco.conferirIgual(List.of(), longe, l.tamanho + ": do meio da praça se chega a pé a toda porta e a todo posto");
	}

	/** O largo: nove por nove livres em volta do meio, com chão firme e céu aberto. */
	static void largoLivre(Palco palco, Lugar l) {
		palco.conferirIgual(List.of(), palco.noServidor(p -> {
			final List<String> ruins = new ArrayList<>();
			for (BlockPos b : BlockPos.betweenClosed(l.praca.offset(-4, 0, -4), l.praca.offset(4, 0, 4)))
				if (!AcessoVilas.temLugar((ServerLevel) p.level(), b) || !p.level().canSeeSky(b))
					ruins.add(b.toShortString());
			return ruins;
		}), l.tamanho + ": o meio do largo é livre");
	}

	static void longe(Palco palco, Lugar l) {
		palco.comando("tp @p " + (l.praca.getX() + 300) + " " + (l.praca.getY() + 90) + " " + l.praca.getZ());
		voar(palco);
		palco.chegar();
		Relogio.acelerar(palco, 60); // cada casa olha em volta uma vez por segundo
	}

	/** No meio da vila, com o terreno dela inteiro de pé e acordado: ela dorme no disco quando ninguém está perto. De olho no céu, que se desenha depressa. */
	static void naPraca(Palco palco, Lugar l) {
		olhar(palco, l.ponto(0, 14, 6), l.ponto(0, 99, 5));
		inteira(palco, l);
		Relogio.acelerar(palco, 160); // quem não achou lugar na rua sai pela porta, um de cada vez
	}

	/**
	 * Espera acordar a vila em volta de quem chegou, até onde o servidor do teste mexe com gente (5 pedaços). Ele traz o terreno aos
	 * poucos, entre um tick e outro, e o que o forceload segurava ainda some e volta do disco.
	 */
	private static void inteira(Palco palco, Lugar l) {
		int seguidas = 0;
		List<ChunkPos> dormem = List.of();
		for (int i = 0; i < 1200 && seguidas < 4; i++) {
			palco.esperar(5);
			dormem = palco.noServidor(p -> {
				final List<ChunkPos> d = new ArrayList<>();
				final ChunkPos aqui = p.chunkPosition();
				for (int x = Math.max(l.caixa.minX() >> 4, aqui.x - 4); x <= Math.min(l.caixa.maxX() >> 4, aqui.x + 4); x++)
					for (int z = Math.max(l.caixa.minZ() >> 4, aqui.z - 4); z <= Math.min(l.caixa.maxZ() >> 4, aqui.z + 4); z++)
						if (!((ServerLevel) p.level()).isPositionEntityTicking(new BlockPos(x << 4, 0, z << 4)))
							d.add(new ChunkPos(x, z));
				return d;
			});
			seguidas = dormem.isEmpty() ? seguidas + 1 : 0;
		}
		if (seguidas < 4)
			throw new AssertionError(l.tamanho + ": o terreno da vila não acordou inteiro; faltam " + dormem);
	}

	// ---------------------------------------------------------------- cada tamanho

	private static void sitio(Palco palco) {
		final Lugar l = erguer(palco, "sitio", 3000, 0);
		palco.conferir(!palco.noServidor(Vilas::achouAlguma), "sítio: ainda não achou nenhuma vila");
		// com pedra 30 blocos acima da cabeça, é como passar numa caverna embaixo dela
		final String pedra = "setblock " + BlockPos.containing(l.ponto(0, 33, 36)).toShortString().replace(",", "") + " ";
		palco.comando(pedra + "stone");
		olhar(palco, l.ponto(0, 3, 36), l.ponto(0, 2, 0));
		palco.esperar(60);
		palco.conferir(palco.noServidor(p -> Vilas.daqui((ServerLevel) p.level(), p.blockPosition()) != null && !Vilas.achouAlguma(p)), "sítio: passar numa caverna lá embaixo não é achar");
		palco.comando(pedra + "air");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		final boolean avisou = palco.esperarAte(200, () -> palco.noCliente(mc -> AvisoDaVila.mostrando() != null));
		palco.conferir(avisou, "sítio: a tábua com o nome aparece");
		palco.esperar(25);
		palco.foto("sitio_achou");
		final Vila v = palco.noServidor(p -> Vilas.daqui((ServerLevel) p.level(), p.blockPosition()));
		palco.conferir(v != null && v.tamanho().equals("sitio") && v.estilo().equals(ESTILO) && v.praca().equals(l.praca), "sítio: o jogo sabe onde está (" + v + ")");
		palco.conferirIgual(v.nome().getString(), palco.noCliente(mc -> AvisoDaVila.mostrando()), "sítio: o nome da tábua é o da vila");
		palco.conferirIgual(null, palco.noServidor(p -> Vilas.daqui((ServerLevel) p.level(), l.praca.offset(130, 0, 0))), "sítio: longe dele não é vila");
		naPraca(palco, l);
		final List<Lugares.Lugar> noMapa = palco.noServidor(Lugares::de);
		palco.log("no mapa: " + noMapa.stream().map(x -> x.tipo() + " " + x.nome().getString()).toList());
		palco.conferirIgual(1L, noMapa.stream().filter(x -> x.tipo().equals("vila")).count(), "sítio: o mapa ganha a vila");
		palco.conferirIgual(casas(palco, l).stream().filter(c -> c.oficio() != null).count(), noMapa.stream().filter(x -> x.tipo().equals("comerciante")).count(), "sítio: e as bancas dela");
		final List<String> placas = palco.noServidor(p -> placas(p.level(), l).stream().map(b -> ((PlacaMemoria) b).nome() == null ? "" : ((PlacaMemoria) b).nome().getString()).toList());
		palco.conferir(!placas.isEmpty() && placas.stream().allMatch(n -> n.startsWith(v.nome().getString())), "sítio: a placa da entrada diz o nome (" + placas + ")");
		geral(palco, l);
		palco.conferir(palco.noCliente(mc -> AvisoDaVila.mostrando() == null), "sítio: voltar não avisa de novo");
		fotos(palco, l);
		galetosDaTerra(palco, l);
	}

	private static void vila(Palco palco) {
		final Lugar l = erguer(palco, "vila", 4000, 0);
		geral(palco, l);
		fotos(palco, l);
		umDia(palco, l);
		rinha(palco, l);
		lojas(palco, l);
		quebrar(palco, l);
	}

	private static void cidade(Palco palco) {
		final Lugar l = erguer(palco, "cidade", 5000, 0);
		geral(palco, l);
		palco.conferirIgual(List.of(), cruzar(palco, l), "cidade: quem a cruza de ponta a ponta não vê ninguém surgir nem sumir do nada");
		fotos(palco, l);
		peso(palco, l);
		quadro(palco, l);
		lotada(palco, l);
	}

	static void geral(Palco palco, Lugar l) {
		palco.comando("time set 2000");
		naPraca(palco, l);
		largoLivre(palco, l);
		final List<AcessoVilas.Casa> casas = casas(palco, l);
		palco.log(l.tamanho + ": " + casas.stream().filter(AcessoVilas.Casa::porta).count() + " portas, bancas "
				+ casas.stream().filter(c -> c.oficio() != null).map(AcessoVilas.Casa::oficio).sorted().toList() + ", chamam " + casas.stream().mapToInt(AcessoVilas.Casa::gente).sum());
		palco.log("gente: " + gente(palco));
		bancasDeAcordo(palco, l, 2000);
		palco.conferirIgual(noMundo(palco), gente(palco).size(), l.tamanho + ": toda a gente no mundo tem casa");
		palco.conferirIgual(List.of(), malPostos(palco, l), l.tamanho + ": ninguém mal posto ao chegar");
		palco.conferirIgual(List.of(), umNoOutro(palco), l.tamanho + ": ninguém no lugar de outro ao chegar");
		final List<String> moradores = gente(palco).stream().filter(g -> g.contains(" MORADOR/")).toList(), nomes = moradores.stream().map(g -> g.replaceAll(" MORADOR/.*|^(Dona|Seu) ", "")).toList();
		palco.conferirIgual(nomes.size(), Set.copyOf(nomes).size(), l.tamanho + ": não há dois moradores com o mesmo nome");
		final Map<String, Long> corpos = moradores.stream().collect(Collectors.groupingBy(g -> g.replaceAll(".*/", ""), Collectors.counting()));
		// a conta é de todos os que moram ali, também de quem agora não está na rua
		final int moram = casas.stream().filter(c -> c.oficio() == null).mapToInt(AcessoVilas.Casa::gente).sum();
		palco.conferir(corpos.values().stream().mapToLong(x -> x).max().orElse(0) <= (moram + Oficio.MORADOR.corpos - 1) / Oficio.MORADOR.corpos + (moram > Oficio.MORADOR.corpos ? 1 : 0),
				l.tamanho + ": ninguém é igual a ninguém enquanto há corpos (" + corpos + ")");
		int prosas = vida(palco, l, "ao chegar");
		tudoSeAlcanca(palco, l);
		balcoesSemEscada(palco, l);
		// ir embora e voltar três vezes: some tudo, volta tudo igual
		voltas(palco, l, 3);
		// dois minutos de vida
		final List<Vec3> antes = palco.noServidor(p -> AcessoVilas.acordados((ServerLevel) p.level()).stream().map(PovoEntity::position).toList());
		for (int i = 0; i < 6; i++) {
			Relogio.acelerar(palco, 400);
			palco.conferirIgual(List.of(), malPostos(palco, l), l.tamanho + ": ninguém mal posto depois de " + (i + 1) * 20 + " segundos");
			palco.conferirIgual(List.of(), umNoOutro(palco), l.tamanho + ": ninguém no lugar de outro depois de " + (i + 1) * 20 + " segundos");
			palco.conferirIgual(List.of(), emperrados(palco), l.tamanho + ": ninguém emperrado depois de " + (i + 1) * 20 + " segundos");
			palco.conferirIgual(List.of(), palco.noServidor(p -> emCimaDeBanca((ServerLevel) p.level())), l.tamanho + ": ninguém em cima de banca depois de " + (i + 1) * 20 + " segundos");
			prosas += vida(palco, l, "depois de " + (i + 1) * 20 + " segundos");
		}
		palco.conferir(prosas >= 4, l.tamanho + ": durante o dia há gente de prosa na rua (" + prosas + " conversas em 7 olhadas)");
		final List<Vec3> depois = palco.noServidor(p -> AcessoVilas.acordados((ServerLevel) p.level()).stream().map(PovoEntity::position).toList());
		palco.log("o que fazem: " + palco.noServidor(p -> AcessoVilas.acordados((ServerLevel) p.level()).stream().map(e -> e.oficio() + ": " + AcessoVilas.faz(e)).toList()));
		int andaram = 0;
		for (Vec3 d : depois)
			if (antes.stream().noneMatch(a -> a.closerThan(d, 1.5)))
				andaram++;
		palco.log(andaram + " de " + depois.size() + " em outro lugar depois de dois minutos");
		palco.conferir(andaram >= casas.stream().filter(c -> c.oficio() == null).mapToInt(AcessoVilas.Casa::gente).sum() / 3, l.tamanho + ": quem mora aqui passeia");
		final BlockPos roca = palco.noServidor(p -> AcessoVilas.doisNaRoca((ServerLevel) p.level()));
		if (roca != null) {
			palco.esperar(60);
			final List<String> nela = palco.noServidor(p -> AcessoVilas.em((ServerLevel) p.level(), roca));
			palco.conferir(nela.size() == 1, l.tamanho + ": na roça de uma casa só cabe uma pessoa de cada vez (" + nela + " em " + roca.toShortString() + ")");
		}
		soleira(palco, l);
	}

	/** Quem não tem aonde ir não fica na soleira, trancando a porta para os outros da casa. */
	private static void soleira(Palco palco, Lugar l) {
		final BlockPos porta = palco.noServidor(p -> AcessoVilas.naSoleira((ServerLevel) p.level()));
		if (porta == null) {
			palco.conferir(false, l.tamanho + ": alguém que mora aqui está na rua, para a prova da soleira");
			return;
		}
		final Supplier<List<String>> nela = () -> palco.noServidor(p -> AcessoVilas.acordados((ServerLevel) p.level()).stream()
				.filter(q -> q.position().closerThan(Vec3.atBottomCenterOf(porta), 0.9)).map(q -> q.getName().getString()).toList());
		palco.esperarAte(200, () -> nela.get().isEmpty());
		palco.conferirIgual(List.of(), nela.get(), l.tamanho + ": sem lugar aonde ir, a pessoa sai da soleira (" + porta.toShortString() + ")");
	}

	/** O largo está vivo: de qualquer beira dele se vê gente, e os galetos da terra andam por ali. Devolve quantas conversas há na rua. */
	private static int vida(Palco palco, Lugar l, String quando) {
		final List<Integer> aVista = palco.noServidor(p -> IntStream.range(0, 8).map(i -> {
			final double giro = i * Math.PI / 4;
			final Vec3 olho = l.ponto(Math.cos(giro) * 10.5, 1.62, Math.sin(giro) * 10.5), rumo = l.ponto(0, 1.62, 0).subtract(olho).normalize();
			return (int) AcessoVilas.acordados((ServerLevel) p.level()).stream().filter(e -> e.oficio() == Oficio.MORADOR).map(e -> e.getEyePosition()).filter(e -> {
				final Vec3 ate = e.subtract(olho);
				return ate.length() < 48 && ate.multiply(1, 0, 1).normalize().dot(rumo) > Math.cos(Math.toRadians(50)) // o que cabe na tela
						&& p.level().clip(new ClipContext(olho, e, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
			}).count();
		}).boxed().toList());
		final List<String> galetos = palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> g.position().closerThan(Vec3.atBottomCenterOf(l.praca), 26))
				.map(g -> String.format(Locale.ROOT, "%s a %.0f", g.especie(), g.position().distanceTo(Vec3.atBottomCenterOf(l.praca)))).toList());
		final List<String> pares = palco.noServidor(p -> AcessoVilas.acordados((ServerLevel) p.level()).stream().filter(e -> AcessoVilas.companhia(e) != null && e.getId() < AcessoVilas.companhia(e).getId())
				.map(e -> e.oficio().id() + " e " + AcessoVilas.companhia(e).oficio().id()).sorted().toList());
		palco.log(l.tamanho + " " + quando + ": moradores à vista de cada beira " + aVista + ", galetos " + galetos + ", de prosa " + pares);
		palco.conferir(Collections.min(aVista) >= A_VISTA.get(l.tamanho), l.tamanho + ": de toda beira do largo se vê gente " + quando + " (" + aVista + ")");
		palco.conferir(galetos.size() >= 2, l.tamanho + ": os galetos da terra estão no largo " + quando + " (" + galetos + ")");
		return pares.size();
	}

	/** Nada na frente do rosto nem dos ombros dela. */
	static boolean vistoInteiro(ServerPlayer p, Vec3 de, PovoEntity quem) {
		final Vec3 lado = quem.getEyePosition().subtract(de).multiply(1, 0, 1).normalize().yRot((float) Math.PI / 2).scale(0.35);
		return Stream.of(new Vec3(0, 0.1, 0), new Vec3(0, -0.6, 0).add(lado), new Vec3(0, -0.6, 0).subtract(lado))
				.allMatch(d -> p.level().clip(new ClipContext(de, quem.getEyePosition().add(d), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS);
	}

	/** Duas pessoas de prosa (ou alguém comprando), vistas por quem passa perto: a foto sai quando uma delas fala. */
	private static void prosa(Palco palco, Lugar l, boolean naBanca, String nome) {
		for (int vez = 0; vez < 30; vez++) {
			final Vec3[] vista = palco.noServidor(p -> {
				for (double folga : new double[] { 2.8, 1.2 }) // melhor sem poste de barraca encostado na câmera
					for (PovoEntity e : AcessoVilas.acordados((ServerLevel) p.level())) {
						final PovoEntity o = AcessoVilas.companhia(e);
						if (o == null || e.oficio() != Oficio.MORADOR || naBanca == (o.oficio() == Oficio.MORADOR))
							continue;
						final Vec3 meio = e.getEyePosition().add(o.getEyePosition()).scale(0.5), lado = o.position().subtract(e.position()).multiply(1, 0, 1).normalize().yRot((float) Math.PI / 2);
						for (double longe : new double[] { 4.2, 3.6, 3 })
							for (int giro : new int[] { 0, 180, 25, -25, 155, -155, 50, -50, 130, -130 }) {
								final Vec3 de = meio.add(lado.yRot((float) Math.toRadians(giro)).scale(longe)).add(0, 0.25, 0);
								if (p.level().noBlockCollision(null, AABB.ofSize(de, folga, 1, folga)) && Stream.of(e, o).allMatch(quem -> vistoInteiro(p, de, quem))
										&& p.level().getEntitiesOfClass(PovoEntity.class, new AABB(de, meio).inflate(0.6), x -> x != e && x != o).isEmpty())
									return new Vec3[] { de, meio.add(0, 0.2, 0), e.position() };
							}
					}
				return null;
			});
			if (vista == null) {
				Relogio.acelerar(palco, 200);
				continue;
			}
			olhar(palco, vista[0], vista[1]);
			for (int i = 0; i < 60; i++) {
				Relogio.acelerar(palco, 10);
				final int fala = palco.noServidor(p -> {
					final List<PovoEntity> ali = p.level().getEntitiesOfClass(PovoEntity.class, AABB.ofSize(vista[2], 1, 2, 1), e -> AcessoVilas.companhia(e) != null);
					if (ali.isEmpty())
						return -1; // acabou a conversa
					return Stream.of(ali.getFirst(), AcessoVilas.companhia(ali.getFirst())).anyMatch(e -> e.fala().getContents() instanceof TranslatableContents t && t.getKey().contains(".prosa.")) ? 1 : 0;
				});
				if (fala < 0)
					break;
				if (fala == 1 || naBanca && i >= 6) {
					foto(palco, vista[0], vista[1], nome);
					return;
				}
			}
		}
		palco.conferir(false, l.tamanho + ": " + (naBanca ? "ninguém comprou nada em toda a tarde" : "ninguém disse nada de prosa em toda a tarde"));
	}

	static void fotos(Palco palco, Lugar l) {
		final String n = l.tamanho;
		desenharLonge(palco, n.equals("cidade") ? 9 : 7);
		for (String hora : new String[] { "dia", "tarde", "noite" }) {
			palco.comando("time set " + (hora.equals("dia") ? 3000 : hora.equals("tarde") ? 12300 : 14500));
			naPraca(palco, l);
			Relogio.acelerar(palco, 400); // quem mudou de hora tem de chegar aonde vai
			doAlto(palco, l, n + "_alto_" + hora);
			entrada(palco, l, n + "_chegada_" + hora);
			daPraca(palco, l, n + "_praca_a_" + hora);
			aberta(palco, l.ponto(-12, 2.2, -3), n + "_praca_b_" + hora, l.ponto(9, 2.4, 2), l.ponto(8, 2.4, 4), l.ponto(7, 2.4, 0));
			aberta(palco, l.ponto(0, 2.2, 14), n + "_praca_c_" + hora, l.ponto(0, 2.4, -6), l.ponto(2, 2.4, -7), l.ponto(-2, 2.4, -7));
		}
		desenharLonge(palco, 4);
		int fechada = 0;
		for (AcessoVilas.Casa c : casas(palco, l).stream().filter(c -> c.oficio() != null).limit(3).toList())
			banca(palco, c, n + "_noite_banca_" + fechada++);
		for (AcessoVilas.Casa c : casas(palco, l).stream().filter(AcessoVilas.Casa::porta).limit(2).toList())
			deFrente(palco, c, n + "_noite_casa_" + fechada++);
		palco.comando("time set 3000");
		naPraca(palco, l);
		Relogio.acelerar(palco, 500);
		prosa(palco, l, false, n + "_prosa");
		if (!n.equals("sitio"))
			prosa(palco, l, true, n + "_freguesia");
		int i = 0;
		for (AcessoVilas.Casa c : casas(palco, l).stream().filter(AcessoVilas.Casa::porta).limit(8).toList())
			casa(palco, c, n + "_casa_" + i++);
		i = 0;
		for (AcessoVilas.Casa c : casas(palco, l).stream().filter(c -> c.oficio() != null).limit(12).toList())
			banca(palco, c, n + "_banca_" + i++ + "_" + c.oficio().id());
	}

	/** De um canto do céu, com a vila inteira no quadro. */
	static void doAlto(Palco palco, Lugar l, String nome) {
		final Vec3 meio = Vec3.atCenterOf(l.caixa.getCenter()).with(net.minecraft.core.Direction.Axis.Y, l.praca.getY()), fora = l.ponto(0.55, 0, 0.83).subtract(l.ponto(0, 0, 0));
		final double tamanho = Math.max(l.caixa.getXSpan(), l.caixa.getZSpan()) - 24; // a caixa de uma construção sobra 12 de cada lado
		final Vec3 olho = meio.add(fora.scale(tamanho * 0.42)).add(0, tamanho * 0.42, 0);
		olhar(palco, olho, meio);
		palco.conferir(palco.esperarAte(600, () -> palco.noCliente(mc -> { // de tão alto se vê a vila toda, e um pedaço só é desenhado quando os vizinhos dele já chegaram
			for (int x = (l.caixa.minX() + 12 >> 4) - 1; x <= (l.caixa.maxX() - 12 >> 4) + 1; x++)
				for (int z = (l.caixa.minZ() + 12 >> 4) - 1; z <= (l.caixa.maxZ() - 12 >> 4) + 1; z++)
					if (!mc.level.getChunkSource().hasChunk(x, z))
						return false;
			return true;
		})), l.tamanho + ": de cima se vê a vila inteira");
		foto(palco, olho, meio, nome);
	}

	/** De quem acabou de entrar no largo. */
	static void daPraca(Palco palco, Lugar l, String nome) {
		aberta(palco, l.ponto(8, 2.2, -8), nome, l.ponto(-9, 2.4, 9), l.ponto(-7, 2.4, 9), l.ponto(-9, 2.4, 7), l.ponto(-6, 2.4, 6));
	}

	private static void banca(Palco palco, AcessoVilas.Casa c, String nome) {
		foto(palco, freguesDe(c), Vec3.atBottomCenterOf(c.onde()).add(0, 1.4, 0), nome);
	}

	/** Os olhos de quem chega para comprar nesta banca. */
	private static Vec3 freguesDe(AcessoVilas.Casa c) {
		final Vec3 frente = Vec3.atLowerCornerOf(c.frente().getUnitVec3i()), lado = Vec3.atLowerCornerOf(c.frente().getClockWise().getUnitVec3i());
		return Vec3.atBottomCenterOf(c.onde()).add(frente.scale(3.6)).add(lado.scale(1.4)).add(0, 2.1, 0);
	}

	/** Uma foto do primeiro destes lugares que não tenha um poste, uma parede ou alguém na cara: conta o quanto se vê para os lados do alvo. */
	private static void aberta(Palco palco, Vec3 alvo, String nome, Vec3... daqui) {
		final Vec3 olho = palco.noServidor(p -> {
			Vec3 melhor = daqui[0];
			double mais = -1;
			for (Vec3 de : daqui) {
				if (!p.level().noBlockCollision(null, AABB.ofSize(de, 0.7, 0.7, 0.7)) || !p.level().getEntitiesOfClass(PovoEntity.class, AABB.ofSize(de, 4, 4, 4)).isEmpty())
					continue;
				final Vec3 d = alvo.subtract(de);
				final float giro = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), queda = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
				double visto = 0;
				for (int i = -4; i <= 4; i++)
					for (int j = -1; j <= 1; j++)
						visto += Math.sqrt(p.level().clip(new ClipContext(de, de.add(Vec3.directionFromRotation(queda + j * 14, giro + i * 14).scale(16)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getLocation().distanceTo(de));
				if (visto > mais + 4) {
					melhor = de;
					mais = visto;
				}
			}
			return melhor;
		});
		foto(palco, olho, alvo, nome);
	}

	/** De fora da entrada, olhando para dentro: a placa diz onde ela é e para que lado se chega. */
	static void entrada(Palco palco, Lugar l, String nome) {
		final Vec3[] vista = palco.noServidor(p -> {
			final BlockEntity placa = placas(p.level(), l).stream().min(Comparator.comparingDouble(b -> b.getBlockPos().distSqr(l.praca))).orElse(null);
			if (placa == null)
				return new Vec3[] { l.ponto(0, 3.2, 20), l.ponto(0, 2.6, 0) };
			final Vec3 meio = Vec3.atCenterOf(placa.getBlockPos()), fora = Vec3.atLowerCornerOf(placa.getBlockState().getValue(BlocoDoTerreiro.FACING).getUnitVec3i());
			final Vec3 olho = meio.add(fora.scale(8)).add(fora.yRot((float) Math.PI / 2).scale(1.6));
			final int chao = p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(olho.x), Mth.floor(olho.z));
			return new Vec3[] { new Vec3(olho.x, Math.max(chao + 1.7, meio.y - 2.6), olho.z), meio.subtract(fora.scale(6)).add(0, -1.4, 0) };
		});
		foto(palco, vista[0], vista[1], nome);
	}

	static List<BlockEntity> placas(Level mundo, Lugar l) {
		final List<BlockEntity> r = new ArrayList<>();
		for (int cx = l.caixa.minX() >> 4; cx <= l.caixa.maxX() >> 4; cx++)
			for (int cz = l.caixa.minZ() >> 4; cz <= l.caixa.maxZ() >> 4; cz++)
				mundo.getChunk(cx, cz).getBlockEntities().values().stream().filter(b -> b instanceof PlacaMemoria).forEach(r::add);
		return r;
	}

	/** De frente para a casa e, de quem acabou de passar pela porta, os dois lados da sala. */
	static void casa(Palco palco, AcessoVilas.Casa c, String nome) {
		deFrente(palco, c, nome);
		final Vec3 porta = Vec3.atBottomCenterOf(c.onde()).add(0, 1.7, 0), frente = Vec3.atLowerCornerOf(c.frente().getUnitVec3i()), lado = Vec3.atLowerCornerOf(c.frente().getClockWise().getUnitVec3i());
		final Vec3[] daqui = { porta.subtract(frente.scale(2.1)), porta.subtract(frente.scale(2.1)).add(lado), porta.subtract(frente.scale(2.1)).subtract(lado), porta.subtract(frente.scale(3)) };
		aberta(palco, porta.subtract(frente.scale(6)).add(lado.scale(-1.8)).add(0, -0.7, 0), nome + "_dentro", daqui);
		aberta(palco, porta.subtract(frente.scale(5)).add(lado.scale(4)).add(0, -0.7, 0), nome + "_dentro_b", daqui);
	}

	static void deFrente(Palco palco, AcessoVilas.Casa c, String nome) {
		final Vec3 porta = Vec3.atBottomCenterOf(c.onde()), frente = Vec3.atLowerCornerOf(c.frente().getUnitVec3i()), lado = Vec3.atLowerCornerOf(c.frente().getClockWise().getUnitVec3i());
		final Vec3 alvo = porta.add(0, 1.9, 0);
		final Vec3 olho = palco.noServidor(p -> {
			Vec3 melhor = null;
			double livre = -1;
			for (double longe : new double[] { 11, 9.5, 12.5, 8 })
				for (double k : new double[] { 4.5, -4.5, 2, -2, 0 }) {
					final Vec3 de = porta.add(frente.scale(longe)).add(lado.scale(k)).add(0, 3, 0);
					final double folga = -de.distanceTo(p.level().clip(new ClipContext(de, alvo, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getLocation()) + de.distanceTo(alvo);
					if (p.level().noBlockCollision(null, AABB.ofSize(de, 1.6, 1.2, 1.6)) && (melhor == null || folga < livre - 0.5)) {
						melhor = de;
						livre = folga;
					}
				}
			return melhor == null ? porta.add(frente.scale(9)).add(0, 6, 0) : melhor;
		});
		foto(palco, olho, alvo, nome);
	}

	/** Só as manhãs de uma vila, três seguidas: quem sai de casa chega andando aonde vai. */
	private static void manhas(Palco palco) {
		final Lugar l = erguer(palco, "vila", 4000, 0);
		palco.comando("gamerule advance_time true");
		for (int dia = 1; dia <= 3; dia++) {
			palco.comando("time set 21000");
			naPraca(palco, l);
			palco.conferirIgual(List.of(), semSaltos(palco, 5600), "manhã " + dia + ": todo mundo sai de casa e chega andando");
			palco.conferirIgual(List.of(), emperrados(palco), "manhã " + dia + ": ninguém emperrado");
		}
		palco.comando("gamerule advance_time false");
	}

	/** Quantos galetos moram nos poleiros de cada tamanho de vila, no largo e nos fundos. */
	private static final Map<String, Integer> MORAM = Map.of("sitio", 5, "vila", 8, "cidade", 14);

	/** Os galetos dos poleiros da vila; os que andam com alguém vão e vêm com quem mora com eles. */
	private static List<String> moradores(Palco palco, Lugar l) {
		return palco.noServidor(p -> AcessoVilas.galetos((ServerLevel) p.level(), l.caixa).stream().map(g -> g.corpo().especie()).sorted().toList());
	}

	private static void galetosDaTerra(Palco palco, Lugar l) {
		Relogio.acelerar(palco, 60);
		final List<String> g = moradores(palco, l);
		palco.log("galetos da terra: " + g);
		palco.conferirIgual(MORAM.get(l.tamanho), g.size(), l.tamanho + ": moram aqui os galetos que cabem numa vila deste tamanho");
	}

	/** Do começo da tarde à manhã seguinte: as bancas fecham na hora, todos entram em casa, as janelas acendem e apagam. */
	private static void umDia(Palco palco, Lugar l) {
		palco.comando("time set 34800"); // o segundo dia: na primeira noite a lua é cheia, e a vila fica acordada até tarde
		naPraca(palco, l);
		palco.comando("gamerule advance_time true");
		Relogio.acelerar(palco, 1700); // 12500
		palco.log("18h30: " + gente(palco));
		final int sentados = palco.noServidor(p -> (int) AcessoVilas.acordados((ServerLevel) p.level()).stream().filter(AcessoVilas::sentada).count());
		palco.log("sentados à tardinha: " + sentados);
		palco.conferir(sentados >= 1, "vila: à tardinha tem gente sentada");
		int[] luzes = palco.noServidor(p -> AcessoVilas.luzes((ServerLevel) p.level(), l.caixa));
		palco.conferir(luzes[0] == luzes[1] && luzes[1] > 0, "vila: às 18h30 as janelas estão acesas (" + Arrays.toString(luzes) + ")");
		daPraca(palco, l, "vila_18h30");
		Relogio.acelerar(palco, 5000); // 17500
		luzes = palco.noServidor(p -> AcessoVilas.luzes((ServerLevel) p.level(), l.caixa));
		palco.log("23h30: " + gente(palco) + ", luzes " + Arrays.toString(luzes) + " " + palco.noServidor(p -> AcessoVilas.acordados((ServerLevel) p.level()).stream().map(AcessoVilas::faz).toList()));
		palco.conferirIgual(0L, gente(palco).stream().filter(g -> g.contains("MORADOR") || g.contains("morador")).count(), "vila: às 23h30 todos os moradores entraram");
		bancasDeAcordo(palco, l, palco.noServidor(p -> (int) (p.level().getDayTime() % 24000)));
		Relogio.acelerar(palco, 3500); // 21000
		luzes = palco.noServidor(p -> AcessoVilas.luzes((ServerLevel) p.level(), l.caixa));
		palco.conferirIgual(0, luzes[0], "vila: às 3h todas as janelas estão apagadas");
		palco.conferirIgual(0, noMundo(palco), "vila: às 3h não há ninguém na rua");
		palco.conferirIgual(List.of(), semSaltos(palco, 5600), "vila: de manhã todo mundo sai de casa e chega andando"); // 2600
		palco.conferirIgual(List.of(), emperrados(palco), "vila: ninguém emperrado na porta de manhã");
		palco.log("8h30: " + gente(palco));
		bancasDeAcordo(palco, l, palco.noServidor(p -> (int) (p.level().getDayTime() % 24000)));
		palco.conferirIgual(List.of(), malPostos(palco, l), "vila: ninguém mal posto de manhã");
		palco.comando("gamerule advance_time false");
		// chuva: quem passeia corre para casa, quem vende fica
		final long moradores = gente(palco).stream().filter(g -> g.toLowerCase(Locale.ROOT).contains("morador")).count();
		palco.comando("weather rain");
		palco.esperar(120);
		daPraca(palco, l, "vila_chuva");
		Relogio.acelerar(palco, 1300);
		final long naChuva = gente(palco).stream().filter(g -> g.toLowerCase(Locale.ROOT).contains("morador")).count();
		palco.log("moradores: " + moradores + " no sol, " + naChuva + " na chuva; " + palco.noServidor(p -> AcessoVilas.acordados((ServerLevel) p.level()).stream().map(e -> e.oficio() + " " + AcessoVilas.faz(e)).toList()));
		palco.conferir(moradores > 0 && naChuva == 0, "vila: com chuva quem passeia volta para casa");
		bancasDeAcordo(palco, l, 2600);
		palco.comando("weather clear");
		palco.comando("time set 2000");
	}

	/** Uma Rinha no meio do largo: quem passeia vai para a beira ver, e ninguém fica no lugar da arena. */
	private static void rinha(Palco palco, Lugar l) {
		palco.comando("gamemode survival @p");
		palco.comando("tp @p " + (l.praca.getX() + 0.5) + " " + CHAO + " " + (l.praca.getZ() - 2.5));
		Relogio.acelerar(palco, 400);
		final UUID alvo = RinhaNoPalco.indomado(palco, "taturico:19", l.praca.getX() + 0.5, l.praca.getZ() + 2.5);
		palco.conferir(RinhaNoPalco.lancar(palco, alvo), "vila: a Rinha abre no largo");
		// o indomado anda até o lançamento: a arena fica entre os dois, e não no centro do largo
		final Vec3 largo = Vec3.atBottomCenterOf(l.praca);
		final Function<ServerLevel, Vec3> daLuta = m -> Objects.requireNonNullElse(AcessoVilas.luta(m, l.praca.below()), largo);
		final Map<String, String> noMeio = new TreeMap<>(); // quem, e o que fazia quando entrou na roda
		final Set<String> saindo = new HashSet<>();
		final int[] tick = {0};
		// quem estava no meio tem dez segundos para sair, e quem já está saindo, mais cinco; depois disso ninguém corta caminho pela luta
		Relogio.acelerar(palco, 700, s -> {
			tick[0]++;
			final Vec3 meio = daLuta.apply(s.overworld());
			for (PovoEntity e : AcessoVilas.acordados(s.overworld())) {
				final String nome = e.getName().getString();
				if (!e.position().closerThan(meio, 8))
					saindo.remove(nome);
				else if (e.position().closerThan(meio, 7.5)) {
					if (tick[0] <= 200)
						saindo.add(nome);
					else if (tick[0] > 300 || !saindo.contains(nome))
						noMeio.putIfAbsent(nome, tick[0] + " " + AcessoVilas.faz(e) + " em " + e.blockPosition().toShortString());
				}
			}
		});
		palco.conferir(palco.noServidor(p -> AcessoVilas.luta(p.level(), l.praca.below())) != null, "vila: o largo sabe onde é a luta");
		final Vec3 meio = palco.noServidor(p -> daLuta.apply(p.level()));
		final List<String> perto = palco.noServidor(p -> AcessoVilas.acordados((ServerLevel) p.level()).stream().filter(e -> e.oficio() == Oficio.MORADOR)
				.map(e -> String.format(Locale.ROOT, "%.1f %s", e.position().distanceTo(meio), AcessoVilas.faz(e))).toList());
		palco.log("em volta da Rinha: " + perto);
		palco.conferir(perto.stream().filter(t -> Double.parseDouble(t.split(" ")[0]) < 24).count() >= 3, "vila: quem passeia vem ver a Rinha");
		palco.conferir(perto.stream().noneMatch(t -> Double.parseDouble(t.split(" ")[0]) < 8), "vila: ninguém no lugar da arena");
		palco.conferirIgual(Map.of(), noMeio, "vila: ninguém atravessa a luta");
		palco.conferirIgual(List.of(), umNoOutro(palco), "vila: a plateia não senta um no colo do outro");
		palco.conferirIgual(List.of(), emperrados(palco), "vila: ninguém fica emperrado no caminho da Rinha");
		palco.foto("vila_rinha");
		RinhaNoPalco.ateOFim(palco, 40);
		palco.esperarAte(200, () -> palco.tela().equals("nenhuma"));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("gamemode creative @p");
	}

	/** Com o comércio de verdade: todo balcão abre a loja do ofício dele, com quem atende; clicar na pessoa dá na mesma; de noite é pela janela. */
	private static void lojas(Palco palco, Lugar l) {
		palco.comando("gamemode survival @p");
		for (int hora : new int[] { 3000, 15000 }) {
			palco.comando("time set " + hora);
			naPraca(palco, l);
			Relogio.acelerar(palco, 600);
			for (AcessoVilas.Casa c : casas(palco, l).stream().filter(c -> c.oficio() != null).toList()) {
				final BlockPos aqui = c.onde().relative(c.frente());
				palco.comando("tp @p " + (aqui.getX() + 0.5) + " " + aqui.getY() + " " + (aqui.getZ() + 0.5));
				palco.chegar();
				final String nome = c.oficio().id() + (hora == 3000 ? " de dia" : " de noite");
				final Loja balcao = abrir(palco, () -> clicar(palco, c.onde()));
				palco.conferir(balcao != null, "vila: o balcão abre a loja: " + nome);
				if (balcao == null)
					continue;
				final boolean aberta = palco.noServidor(p -> p.level().getBlockState(c.onde()).getValue(BancaBlock.ABERTA));
				palco.conferirIgual(List.of(c.oficio(), aberta), List.of(balcao.quem().oficio(), balcao.aberta()), "vila: a loja certa, aberta ou fechada como o balcão: " + nome);
				palco.conferir(!balcao.prateleira().isEmpty() || !balcao.servicos().isEmpty(), "vila: tem o que fazer nela: " + nome);
				if (hora == 3000 && c.oficio() == Oficio.BODEGA)
					palco.foto("vila_loja_" + c.oficio().id());
				palco.fazerNoCliente(mc -> mc.setScreen(null));
				palco.esperar(3);
				final UUID dono = palco.noServidor(p -> AcessoVilas.acordados((ServerLevel) p.level()).stream().filter(g -> g.oficio() == c.oficio() && AcessoVilas.casa(g).equals(c.onde())).map(PovoEntity::getUUID).findFirst().orElse(null));
				palco.conferir(!aberta || dono != null, "vila: loja aberta tem gente no balcão: " + nome);
				if (dono == null || !aberta)
					continue;
				final Loja pessoa = abrir(palco, () -> palco.fazerNoServidor(p -> PovoEntity.aoClicar.accept(p, (PovoEntity) ((ServerLevel) p.level()).getEntity(dono))));
				palco.conferir(pessoa != null && pessoa.quem().nome().getString().equals(balcao.quem().nome().getString()) && pessoa.quem().corpo() == balcao.quem().corpo() && pessoa.dias() == balcao.dias(),
						"vila: clicar na pessoa abre a mesma loja: " + nome);
				palco.fazerNoCliente(mc -> mc.setScreen(null));
				palco.esperar(3);
			}
		}
		palco.comando("gamemode creative @p");
	}

	private static Loja abrir(Palco palco, Runnable clique) {
		clique.run();
		return palco.esperarAte(60, () -> palco.tela().equals("TelaLoja")) ? palco.noCliente(mc -> ((TelaLoja) mc.screen).testeLoja()) : null;
	}

	/** Clicar numa banca, quebrar uma e pôr outra fora do lugar: a pessoa é sempre a do balcão, e ninguém fica para trás. */
	private static void quebrar(Palco palco, Lugar l) {
		palco.comando("time set 3000");
		naPraca(palco, l);
		final AcessoVilas.Casa banca = casas(palco, l).stream().filter(c -> c.oficio() == Oficio.BODEGA).findFirst().orElseThrow();
		// a cena anterior acabou de noite: quem vende ainda termina de ir para casa, e de lá volta ao balcão
		for (int i = 0; i < 30 && !palco.noServidor(p -> p.level().getBlockState(banca.onde()).getValue(BancaBlock.ABERTA)); i++)
			Relogio.acelerar(palco, 100);
		final BlockState estado = palco.noServidor(p -> p.level().getBlockState(banca.onde()));
		final List<String> pedidos = new ArrayList<>();
		final BancaBlock.Atendimento deAntes = BancaBlock.atendimento;
		BancaBlock.atendimento = (jogador, quem, onde, estilo, vila, pessoa) -> pedidos.add(quem.oficio().id() + " " + quem.nome().getString() + " " + onde.equals(banca.onde()) + " " + estilo + " "
				+ l.praca.equals(vila) + " " + (pessoa == null ? "ninguém" : pessoa.getName().getString()));
		clicar(palco, banca.onde());
		palco.comando("time set 15000");
		Relogio.acelerar(palco, 1300);
		clicar(palco, banca.onde());
		BancaBlock.atendimento = deAntes;
		palco.log("cliques na bodega: " + pedidos);
		final String nome = pedidos.isEmpty() ? "" : pedidos.getFirst().replaceAll("^bodega (.*?) true .*$", "$1");
		palco.conferirIgual(List.of("bodega " + nome + " true " + ESTILO + " true " + nome, "bodega " + nome + " true " + ESTILO + " true ninguém"), pedidos, "vila: a banca diz ao comércio quem atende, de dia e de noite");
		olhar(palco, freguesDe(banca), Vec3.atBottomCenterOf(banca.onde()).add(0, 1.4, 0));
		palco.esperar(20);
		clicar(palco, banca.onde());
		palco.esperar(5);
		palco.foto("vila_banca_fechada");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("time set 3000");
		Relogio.acelerar(palco, 1300);
		// quebrada
		final int antes = noMundo(palco);
		palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(banca.onde(), Blocks.AIR.defaultBlockState()));
		Relogio.acelerar(palco, 40);
		palco.conferirIgual(antes - 1, noMundo(palco), "vila: quebrar uma banca manda embora só quem ela chamou");
		palco.conferirIgual(noMundo(palco), gente(palco).size(), "vila: ninguém fica sem casa");
		// posta à mão no meio da praça, e tirada de novo
		palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(l.praca.south(2), estado));
		Relogio.acelerar(palco, 60);
		palco.conferirIgual(antes, noMundo(palco), "vila: uma banca posta à mão chama uma pessoa");
		palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(l.praca.south(2), Blocks.AIR.defaultBlockState()));
		Relogio.acelerar(palco, 40);
		palco.conferirIgual(antes - 1, noMundo(palco), "vila: e tirada ela, a pessoa vai junto");
		palco.log("no chão da vila: " + palco.noServidor(p -> p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(l.praca).inflate(60)).stream()
				.map(i -> i.getItem() + " em " + i.blockPosition().toShortString() + " há " + i.getAge()).toList()) + "; a banca era em " + banca.onde().toShortString() + ", a outra em " + l.praca.south(2).toShortString());
		palco.conferirIgual(List.of(), palco.noServidor(p -> Stream.of(banca.onde(), l.praca.south(2)).flatMap(b -> p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(b).inflate(3)).stream())
				.filter(i -> i.getAge() < 200).map(i -> i.getItem().toString()).toList()), "vila: a banca não vira item"); // o que caiu da Rinha de antes, no largo, não conta
	}

	private static void clicar(Palco palco, BlockPos onde) {
		palco.fazerNoServidor(p -> p.level().getBlockState(onde).useWithoutItem(p.level(), p, new BlockHitResult(Vec3.atCenterOf(onde), Direction.UP, onde, false)));
	}

	// ---------------------------------------------------------------- sair do mundo e entrar de novo (VilaReabreTesteCliente)

	private static Lugar guardado;
	private static List<String> aGente, osGaletos;

	public static void antesDeFechar(Palco palco) {
		palco.bando("taturico:20");
		Relogio.comandos(palco, "gamemode creative @p", "gamerule advance_time false", "time set 3000", "weather clear");
		guardado = erguer(palco, "vila", 2000, 0);
		naPraca(palco, guardado);
		Relogio.acelerar(palco, 200);
		aGente = gente(palco);
		osGaletos = moradores(palco, guardado);
		palco.log(aGente.size() + " pessoas e galetos " + osGaletos);
		palco.conferir(aGente.size() > 12, "a vila tem gente antes de fechar o mundo");
		bancasDeAcordo(palco, guardado, 3000);
	}

	public static void depoisDeAbrir(Palco palco) {
		naPraca(palco, guardado);
		Relogio.acelerar(palco, 200);
		// quem saiu da roça entra pelos fundos e só depois sai pela frente: a vila inteira é quem passa pela rua neste meio minuto
		final Set<String> vistos = new TreeSet<>(gente(palco));
		for (int i = 0; i < 12 && vistos.size() < aGente.size(); i++) {
			palco.log("em casa agora: " + palco.noServidor(p -> AcessoVilas.faltam((ServerLevel) p.level())));
			Relogio.acelerar(palco, 50);
			vistos.addAll(gente(palco));
		}
		palco.conferirIgual(aGente, List.copyOf(vistos), "abrindo o mundo de novo é a mesma gente");
		palco.conferirIgual(gente(palco).size(), noMundo(palco), "e ninguém repetido");
		palco.conferirIgual(osGaletos, moradores(palco, guardado), "e os mesmos galetos da terra");
		palco.conferirIgual(List.of(), malPostos(palco, guardado), "e ninguém mal posto");
		palco.conferir(palco.noServidor(Vilas::achouAlguma), "o jogador continua sabendo que já achou a vila");
		bancasDeAcordo(palco, guardado, 3000);
	}

	/** Quanto cada vivo da cidade, gente ou galeto, pode custar por tick, em milissegundos: a cidade inteira fica em 1/15 do tick. */
	private static final double POR_VIVO = 0.05;

	/** Quanto a cidade custa por tick, com todo mundo na rua: a gente, os galetos que moram nela e os que andam com alguém. */
	private static void peso(Palco palco, Lugar l) {
		palco.comando("time set 3000");
		naPraca(palco, l);
		Relogio.acelerar(palco, 200);
		final double cheia = tickDoMeio(palco);
		final int gente = noMundo(palco), galetos = galetosNoMundo(palco);
		longe(palco, l);
		Relogio.acelerar(palco, 100);
		final double vazia = tickDoMeio(palco), pode = POR_VIVO * (gente + galetos);
		palco.log(String.format(Locale.ROOT, "tick da cidade: %.2f ms com %d pessoas e %d galetos, %.2f ms longe dela", cheia, gente, galetos, vazia));
		if (System.getenv("GALETO_AMOSTRA") != null) {
			naPraca(palco, l);
			Relogio.acelerar(palco, 200);
			amostra(palco);
		}
		palco.conferir(cheia - vazia < pode, String.format(Locale.ROOT, "cidade: gente e galetos juntos pesam menos de %.2f ms por tick (%.2f ms)", pode, cheia - vazia));
	}

	/** Um campo com centenas de capachos: o mundo nunca acorda mais gente do que o combinado, e esse pior caso também cabe no tick. */
	private static void lotada(Palco palco, Lugar l) {
		final int x = l.caixa.maxX() + 6, z = l.praca.getZ() - 10;
		final String campo = "fill " + x + " " + CHAO + " " + z + " " + (x + 19) + " " + CHAO + " " + (z + 19) + " ";
		olhar(palco, new Vec3(x - 8, CHAO + 14, z + 10), new Vec3(x + 10, CHAO, z + 10));
		palco.carregar(x - 40, z - 40, x + 40, z + 40);
		palco.acordar(48); // a gente só sai de casa em terreno acordado, e o relógio apressado anda mais depressa do que ele
		Relogio.acelerar(palco, 60);
		final int antes = noMundo(palco);
		palco.comando(campo + "galetocraft:capacho");
		Relogio.acelerar(palco, 300);
		final int cheio = noMundo(palco);
		palco.conferirIgual(AcessoVilas.noMaximo(), cheio, "com 400 casas a mais, o mundo acorda só o combinado");
		final double ms = tickDoMeio(palco);
		palco.log(String.format(Locale.ROOT, "tick com %d pessoas acordadas: %.2f ms (antes eram %d)", cheio, ms, antes));
		palco.conferir(ms < 5, String.format(Locale.ROOT, "o mundo com o máximo de gente cabe no tick (%.2f ms)", ms));
		foto(palco, new Vec3(x - 8, CHAO + 14, z + 10), new Vec3(x + 10, CHAO, z + 10), "cidade_lotada");
		final BlockPos banca = new BlockPos(x + 24, CHAO, z + 10);
		palco.comando("setblock " + (x + 24) + " " + CHAO + " " + (z + 10) + " galetocraft:banca");
		Relogio.acelerar(palco, 60);
		palco.conferir(palco.noServidor(p -> AcessoVilas.casas((ServerLevel) p.level()).stream().anyMatch(c -> c.onde().equals(banca) && !c.fora().contains(""))), "e mesmo cheio, a banca que chega por último tem quem venda: alguém que passeava dá o lugar");
		palco.conferirIgual(AcessoVilas.noMaximo(), noMundo(palco), "sem passar do combinado");
		palco.comando("setblock " + (x + 24) + " " + CHAO + " " + (z + 10) + " air");
		palco.comando(campo + "air");
		palco.esperar(10);
		palco.conferirIgual(0L, palco.noServidor(p -> AcessoVilas.acordados((ServerLevel) p.level()).stream().filter(g -> AcessoVilas.casa(g).getX() >= x).count()), "tirados os capachos, ninguém deles fica para trás");
	}

	/** O que se ouve numa cidade, parado no largo e indo de um em um: os bons-dias não podem abafar as conversas. */
	private static void ouvido(Palco palco, Lugar l) {
		naPraca(palco, l);
		palco.comando("time set 3000");
		Relogio.acelerar(palco, 400);
		olhar(palco, l.ponto(0, 1.62, 6), l.ponto(0, 1.6, 0));
		escutar(palco, "parado no largo", 0);
		palco.comando("time set 3000");
		escutar(palco, "de um em um", 10);
	}

	/** Dez minutos de ouvido aberto. De tantos em tantos segundos (0: nunca) ele vai até outra pessoa. */
	private static void escutar(Palco palco, String como, int troca) {
		final Map<String, Integer> ouvidas = new TreeMap<>();
		final Map<UUID, Component> disse = new HashMap<>();
		final List<Integer> pares = new ArrayList<>();
		for (int i = 0; i < 600; i++) {
			if (i == 300)
				palco.comando("time set 3000");
			if (troca > 0 && i % troca == 0) {
				final int vez = i / troca;
				final Vec3[] vista = palco.noServidor(p -> aoLado(p, vez));
				if (vista != null)
					olhar(palco, vista[0], vista[1]);
			}
			Relogio.acelerar(palco, 20);
			palco.fazerNoServidor(p -> {
				int perto = 0;
				for (PovoEntity e : p.level().getEntitiesOfClass(PovoEntity.class, p.getBoundingBox().inflate(9))) {
					final Component fala = e.fala();
					if (!fala.equals(disse.put(e.getUUID(), fala)) && fala.getContents() instanceof TranslatableContents t)
						ouvidas.merge(t.getKey().split("\\.")[2], 1, Integer::sum);
					if (AcessoVilas.companhia(e) != null && e.closerThan(p, 6))
						perto++;
				}
				pares.add(perto / 2);
			});
		}
		palco.log("ouvido em dez minutos, " + como + ": " + ouvidas + "; pares de prosa a até 6 blocos: " + pares.stream().mapToInt(n -> n).summaryStatistics());
		palco.conferir(ouvidas.getOrDefault("prosa", 0) >= 8, como + " dá para ouvir conversa");
		palco.conferir(ouvidas.getOrDefault("oi", 0) >= 8, como + " há quem dê bom-dia");
	}

	/** Três blocos à frente de alguém que está na rua, e para onde olhar. */
	private static Vec3[] aoLado(ServerPlayer p, int vez) {
		final List<PovoEntity> gente = AcessoVilas.acordados((ServerLevel) p.level()).stream().filter(e -> e.oficio() == Oficio.MORADOR).sorted(Comparator.comparing(PovoEntity::getUUID)).toList();
		for (int i = 0; i < gente.size(); i++) {
			final PovoEntity e = gente.get((vez * 7 + i) % gente.size());
			for (int giro = 0; giro < 360; giro += 30) {
				final Vec3 de = e.getEyePosition().add(new Vec3(3, 0, 0).yRot((float) Math.toRadians(giro)));
				if (p.level().noBlockCollision(null, AABB.ofSize(de, 0.8, 1, 0.8)) && vistoInteiro(p, de, e))
					return new Vec3[] { de, e.getEyePosition() };
			}
		}
		return null;
	}


	/** Vinte jogadores de mentira, um em cada vila, todos acordados: o dia mais cheio de um servidor. */
	private static void muitas(Palco palco) {
		final int quantas = 20, passo = 320, x0 = 20000;
		palco.comando("time set 3000");
		final List<BlockPos> campo = IntStream.range(0, quantas).mapToObj(i -> new BlockPos(x0 + i % 5 * passo, CHAO, 5000 + i / 5 * passo)).toList(), pracas = new ArrayList<>();
		final double vazio = comVinte(palco, campo, () -> palco.log("vinte jogadores no campo: " + noMundo(palco) + " pessoas"));
		for (int i = 0; i < quantas; i++) {
			por(palco, "galetocraft:vila_" + ESTILO, x0 + i % 5 * passo, i / 5 * passo);
			pracas.add(lugar(palco, "vila", x0 + i % 5 * passo, i / 5 * passo).praca);
			palco.comando("forceload remove all");
		}
		final double cheio = comVinte(palco, pracas, () -> {
			final int gente = noMundo(palco);
			palco.log("vinte jogadores em vinte vilas: " + gente + " pessoas e " + galetosNoMundo(palco) + " galetos acordados");
			palco.conferir(gente > 60 && gente <= AcessoVilas.noMaximo(), "vinte vilas acordam muita gente, e nunca mais que o combinado: " + gente);
		});
		palco.log(String.format(Locale.ROOT, "tick com vinte jogadores: %.2f ms no campo, %.2f ms nas vilas", vazio, cheio));
		palco.conferir(cheio - vazio <= 5, String.format(Locale.ROOT, "vinte vilas com alguém em cada uma cabem no tick (%.2f ms a mais)", cheio - vazio));
		for (int i = 0; i < 12 && noMundo(palco) > 0; i++) {
			Relogio.acelerar(palco, 100);
			palco.log("todos foram embora há " + (i + 1) * 100 + " ticks: " + palco.noServidor(p -> {
				final ServerLevel m = (ServerLevel) p.level();
				final List<PovoEntity> l = AcessoVilas.acordados(m);
				return l.size() + " pessoas; em pedaço que ainda anda: " + l.stream().filter(e -> m.isPositionEntityTicking(e.blockPosition())).count() + "; em pedaço guardado: "
						+ l.stream().filter(e -> !m.isLoaded(e.blockPosition())).count();
			}) + "; galetos " + galetosNoMundo(palco));
		}
		palco.conferirIgual(0, noMundo(palco), "todos foram embora, ninguém das vilas fica");
	}

	/** O tick do meio com um jogador de mentira em cada lugar destes; o de verdade fica longe de todos. */
	private static double comVinte(Palco palco, List<BlockPos> onde, Runnable antesDeMedir) {
		palco.comando("tp @p 20000 " + (CHAO + 90) + " 2500");
		voar(palco);
		final List<FakePlayer> eles = palco.noServidor(p -> IntStream.range(0, onde.size())
				.mapToObj(i -> PesoCena.gente((ServerLevel) p.level(), 100 + i, onde.get(i).getX() + 0.5, onde.get(i).getY(), onde.get(i).getZ() + 0.5)).toList());
		onde.forEach(o -> palco.carregar(o.getX() - 64, o.getZ() - 64, o.getX() + 64, o.getZ() + 64));
		palco.esperar(100);
		Relogio.acelerar(palco, 400);
		antesDeMedir.run();
		final double[] medidas = { tickDoMeio(palco), tickDoMeio(palco), tickDoMeio(palco) };
		palco.log("três medidas: " + Arrays.toString(medidas));
		Arrays.sort(medidas);
		final double ms = medidas[1];
		if (System.getenv("GALETO_AMOSTRA") != null)
			amostra(palco);
		palco.fazerNoServidor(p -> eles.forEach(f -> ((ServerLevel) p.level()).removePlayerImmediately(f, Entity.RemovalReason.DISCARDED)));
		return ms;
	}

	/** Gerar a maior das nossas custa ao mundo no máximo o dobro da vila que ele gerava antes: vinte de cada, uma depois da outra. */
	private static void custoDeGerar(Palco palco) {
		final String[] quais = { "minecraft:village_plains", "galetocraft:cidade_" + ESTILO };
		final CustoDeGerar[] custos = { new CustoDeGerar(), new CustoDeGerar() };
		for (int vez = 0; vez < 20; vez++)
			for (int i = 0; i < 2; i++) {
				final ChunkPos onde = new ChunkPos(600 + vez * 3, 600);
				final CustoDeGerar custo = custos[i];
				final ResourceKey<Structure> qual = ResourceKey.create(Registries.STRUCTURE, Identifier.parse(quais[i]));
				palco.fazerNoServidor(p -> custo.gerar((ServerLevel) p.level(), p.level().registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(qual), onde));
			}
		for (int i = 0; i < 2; i++)
			palco.log("gerar " + quais[i] + ": " + custos[i]);
		palco.conferir(custos[1].total() <= 2 * custos[0].total(), String.format(Locale.ROOT, "gerar a cidade custa no máximo o dobro de uma vila do Minecraft (%.0f ms e %.0f ms)", custos[1].total(), custos[0].total()));
	}

	/**
	 * Quanto a gente da cidade pesa em cada quadro de quem joga: o mesmo olhar para o largo de dia, com todo mundo na rua, e de noite,
	 * com quase todos em casa. Conta só o trabalho de montar o quadro: a placa de vídeo daqui é imitada pelo processador.
	 */
	private static void quadro(Palco palco, Lugar l) {
		final double[] ms = new double[2];
		final int[] horas = { 3000, 18000 }, vistos = new int[2];
		for (int i = 0; i < 2; i++) {
			palco.comando("time set " + horas[i]);
			naPraca(palco, l);
			Relogio.acelerar(palco, 600); // de noite, cada um tem a sua hora de entrar
			olhar(palco, l.ponto(0, 2.2, 14), l.ponto(0, 2.4, -6));
			palco.esperar(40);
			vistos[i] = noMundo(palco);
			ms[i] = palco.noCliente(mc -> {
				final long[] t = new long[80];
				for (int q = 0; q < t.length; q++) {
					GL11.glFinish();
					final long antes = TRABALHO.getCurrentThreadCpuTime();
					mc.gameRenderer.render(mc.getDeltaTracker(), true);
					t[q] = TRABALHO.getCurrentThreadCpuTime() - antes;
				}
				Arrays.sort(t);
				return t[t.length / 2] / 1e6;
			});
		}
		palco.comando("time set 3000");
		palco.log(String.format(Locale.ROOT, "montar um quadro no largo: %.2f ms de dia com %d pessoas, %.2f ms de noite com %d", ms[0], vistos[0], ms[1], vistos[1]));
		palco.conferir(ms[0] - ms[1] < ms[0] / 3, String.format(Locale.ROOT, "%s: a gente toda pesa menos de um terço do quadro (%.2f ms de %.2f)", l.tamanho, ms[0] - ms[1], ms[0]));
	}

	private static void amostra(Palco palco) {
		try (Amostra a = new Amostra(palco.noServidor(p -> p.level().getServer().getRunningThread()))) {
			for (int i = 0; i < 5; i++)
				tickDoMeio(palco);
			a.close();
			palco.log("de que é feito o tick: " + a);
		}
	}

	static double tickDoMeio(Palco palco) {
		final long[] t = new long[200];
		for (int feito = 0; feito < t.length; feito += 40) {
			final int de = feito;
			palco.fazerNoServidor(p -> {
				for (int i = de; i < de + 40; i++) {
					final long antes = TRABALHO.getCurrentThreadCpuTime();
					p.level().getServer().tickServer(() -> true);
					t[i] = TRABALHO.getCurrentThreadCpuTime() - antes;
				}
			});
			palco.esperar(1);
		}
		Arrays.sort(t);
		return t[t.length / 2] / 1e6;
	}
}
