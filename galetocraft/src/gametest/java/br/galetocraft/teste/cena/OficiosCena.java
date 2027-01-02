package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.client.casa.BaseNoMundo;
import br.galetocraft.client.tela.TelaGaleto;
import br.galetocraft.client.tela.TelaTurma;
import br.galetocraft.client.trabalho.PecaNascendo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.efeito.EfeitoNoLugar;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.galo.Individuo;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.trabalho.Baus;
import br.galetocraft.trabalho.Jeito;
import br.galetocraft.trabalho.Labuta;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.Talentos;
import br.galetocraft.trabalho.base.AcessoBase;
import br.galetocraft.trabalho.base.Expediente;
import br.galetocraft.trabalho.base.PostoMemoria;
import br.galetocraft.trabalho.base.PostosDaBase;
import br.galetocraft.trabalho.obraprima.ObraPrima;
import br.galetocraft.trabalho.obraprima.ObraPrimaBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * O ofício dos galetos: o chapéu de cada trabalho, a pilha na cabeça, a toada com a Pancada de Mestre, a obra-prima, o baú com moldura e o fim do
 * expediente. GALETO_OFICIO=chapeus,pilha,pancada,obra,pecas,base,telas roda só algumas partes.
 */
public final class OficiosCena implements CenaNoJogo {
	private static final String SO = System.getenv().getOrDefault("GALETO_OFICIO", "");
	private static final Vec3 LA = new Vec3(0.5, -60, 60.5);
	private static final BlockPos CASA = new BlockPos(0, -60, 0), PEDREIRA = new BlockPos(5, -60, 1), TOCO = new BlockPos(5, -60, 5), BAU = new BlockPos(-4, -60, -3), DE_PEDRA = new BlockPos(-6, -60, -3),
			DE_LENHA = new BlockPos(-8, -60, -3), NINGUEM = new BlockPos(-2, -60, -3);
	private Palco palco;

	private static boolean parte(String nome) {
		return SO.isEmpty() || List.of(SO.split(",")).contains(nome);
	}

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		palco.comando("gamemode creative @p");
		palco.comando("gamerule advance_time false");
		if (parte("chapeus"))
			chapeus();
		if (parte("todas"))
			todas();
		if (parte("pilha"))
			pilha();
		if (parte("pancada"))
			pancada();
		if (parte("obra"))
			obra();
		if (parte("pecas"))
			pecas();
		if (parte("base"))
			base();
		if (parte("telas"))
			telas();
		palco.fazerNoServidor(p -> {
			ColoEMontaria.recolher(p);
			p.setAttached(Moradores.TIPO, Map.of());
			p.removeAttached(Plumas.TIPO);
		});
		palco.comando("fill -12 -60 -12 12 -55 12 air");
		palco.comando("clear @p");
		palco.limpar();
	}

	// ---------------------------------------------------------------- atalhos

	private void olhando(Vec3 daqui, Vec3 para) {
		final Vec3 d = para.subtract(daqui.add(0, 1.62, 0));
		final float giro = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90, cabeca = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
		palco.fazerNoServidor(p -> {
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
			p.connection.teleport(daqui.x, daqui.y, daqui.z, giro, cabeca);
			p.setDeltaMovement(Vec3.ZERO);
		});
		palco.esperar(3);
	}

	private static GaloEntity boneco(ServerPlayer p, String especie, Vec3 onde, float giro) {
		final GaloEntity g = GaloEntity.criarCopia(p.level(), especie, Individuo.novo(DadosGaletocraft.get().especie(especie), RandomSource.create(5), 20), Papel.PLATEIA);
		g.setNoAi(true);
		g.snapTo(onde.x, onde.y, onde.z, giro, 0);
		g.setYHeadRot(giro);
		g.setYBodyRot(giro);
		p.level().addFreshEntity(g);
		return g;
	}

	/** Um por trabalho, lado a lado, olhando para quem tira a foto. */
	private List<GaloEntity> fila(List<String> especies, double passo, float giro) {
		return palco.noServidor(p -> {
			final List<GaloEntity> l = new ArrayList<>();
			for (int i = 0; i < especies.size(); i++)
				l.add(boneco(p, especies.get(i), LA.add((especies.size() - 1) / 2.0 * passo - i * passo, 0, 0), giro));
			return l;
		});
	}

	private static Guardado mestre(Guardado g, Talento t) {
		return g.comMemoria(g.memoria().comServicos(t, Talentos.PARA_APRENDER));
	}

	// ---------------------------------------------------------------- os chapéus

	private void chapeus() {
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		final Talento[] todos = Talento.values();
		for (String[] quem : new String[][] { { "castoroco", "taturico", "esporoco", "vagalo", "axococo" }, { "pirococo", "renacoco", "libeloco", "cisnevao", "morcegalo" }, { "vesperon", "corveu", "cocorvolt", "quetzalcoco", "nidharok" } })
			for (int f = 0; f < 2; f++) {
				final int de = f * 5;
				final List<GaloEntity> l = fila(List.of(quem), quem[0].equals("vesperon") ? 3.6 : 2.3, f == 0 ? 180 : 180 + 40);
				palco.fazerNoServidor(p -> {
					for (int i = 0; i < l.size(); i++) {
						l.get(i).oficio(todos[de + i], i % 2 == 0);
						l.get(i).estrela(i == 2);
					}
				});
				final double longe = quem[0].equals("vesperon") ? 9 : 5.6;
				olhando(LA.add(0, 0.4, -longe), LA.add(0, 1.1, 0));
				palco.esperar(14);
				palco.foto("chapeus_" + quem[0] + "_" + f);
				palco.conferir(palco.noCliente(mc -> {
					int n = 0;
					for (var e : mc.level.entitiesForRendering())
						if (e instanceof GaloEntity g && g.oficio() != null)
							n++;
					return n;
				}) == 5, "os cinco de chapéu, nos dois lados do fio");
				palco.fazerNoServidor(p -> l.forEach(g -> g.labuta().tick()));
				palco.esperar(12);
				palco.conferir(palco.noServidor(p -> l.stream().allMatch(g -> g.oficio() == null)), "parado há muito tempo, guarda o chapéu");
				palco.fazerNoServidor(p -> l.forEach(GaloEntity::discard));
				palco.esperar(1);
			}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
	}

	/** As espécies todas, cada fila com um chapéu: nenhum flutua, afunda nem fica do tamanho errado. */
	private void todas() {
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		final List<String> ids = new ArrayList<>();
		for (Especie e : DadosGaletocraft.get().especies())
			ids.add(e.id());
		for (int i = 0; i < ids.size(); i += 6) {
			final List<String> quem = ids.subList(i, Math.min(ids.size(), i + 6));
			final double passo = quem.contains("nidharok") || quem.contains("glacibala") ? 3.4 : 1.9;
			final Talento t = Talento.values()[i / 6 % 10];
			final List<GaloEntity> l = fila(quem, passo, 180 + 25);
			palco.fazerNoServidor(p -> l.forEach(g -> g.oficio(t, true)));
			olhando(LA.add(0, 0.6, -passo * 2.3), LA.add(0, 1, 0));
			palco.esperar(12);
			palco.foto("todas_" + i / 6);
			palco.fazerNoServidor(p -> l.forEach(GaloEntity::discard));
			palco.esperar(1);
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
	}

	// ---------------------------------------------------------------- a pilha

	private void pilha() {
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		final List<GaloEntity> l = fila(List.of("castoroco", "taturico", "renacoco", "libeloco", "axococo"), 2.3, 180 + 25);
		final Item[] oque = { Items.OAK_LOG, Items.COBBLESTONE, Items.IRON_INGOT, Items.WHEAT, Items.BRICKS };
		olhando(LA.add(0, 0.8, -6.5), LA.add(0, 1.9, 0));
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < l.size(); i++) {
				if (i < 2)
					l.get(i).oficio(i == 0 ? Talento.LENHA : Talento.MINA, false);
				l.get(i).levar(new ItemStack(oque[i]), i == 2 ? 1 : 4);
			}
		});
		palco.esperar(20);
		palco.foto("pilha");
		palco.fazerNoServidor(p -> l.get(2).levar(new ItemStack(Items.IRON_INGOT), 4));
		palco.esperar(3);
		palco.foto("pilha_cresce");
		palco.conferirIgual(4, palco.noCliente(mc -> {
			for (var e : mc.level.entitiesForRendering())
				if (e instanceof GaloEntity g && g.especie().equals("renacoco"))
					return g.levando().getCount();
			return 0;
		}), "a pilha cresce na tela de quem joga");
		palco.fazerNoServidor(p -> l.forEach(GaloEntity::discard));
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
	}

	// ---------------------------------------------------------------- a toada e a Pancada de Mestre

	private void pancada() {
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		for (String especie : List.of("pirococo", "axococo", "castoroco", "cisnevao", "vagalo", "libeloco", "corveu", "renacoco", "taturico")) {
			final GaloEntity g = palco.noServidor(p -> {
				final GaloEntity c = boneco(p, especie, LA, 180 + 90);
				c.labuta().conhecer(mestre(Palco.galeto(especie + ":30", p.getRandom()), Talentos.de(especie).keySet().iterator().next()), false);
				((ServerLevel) p.level()).setBlockAndUpdate(BlockPos.containing(LA).east(2), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
				return c;
			});
			olhando(LA.add(0.8, 0.2, -3.8), LA.add(0.8, 1, 0));
			final Talento t = Talentos.de(especie).keySet().iterator().next();
			// bate até a toada encher: a última é a Pancada
			final int batidas = palco.noServidor(p -> {
				int n = 1;
				while (!g.labuta().golpear(t) && n < 200)
					n++;
				return n;
			});
			palco.conferir(batidas > 5 && batidas < 60, especie + ": a toada enche em " + batidas + " batidas");
			palco.esperar(8);
			palco.foto("pancada_" + especie + "_1");
			palco.esperar(Labuta.PANCADA - 8);
			palco.fazerNoServidor(p -> g.labuta().pancada((ServerLevel) p.level(), Vec3.atBottomCenterOf(BlockPos.containing(LA).east(2)).add(-0.5, 0.5, 0)));
			palco.esperar(3);
			palco.foto("pancada_" + especie + "_2");
			palco.esperar(5);
			palco.foto("pancada_" + especie + "_3");
			palco.esperar(20);
			palco.fazerNoServidor(p -> g.discard());
			palco.comando("setblock 2 -60 60 air");
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
	}

	// ---------------------------------------------------------------- a obra-prima

	/** O companheiro que virou mestre para ao lado da pessoa, faz a peça e entrega. */
	private void obra() {
		for (String[] c : new String[][] { { "castoroco", "obra" }, { "pirococo", "fogo" } }) {
			final Talento t = Talento.de(c[1]);
			olhando(LA.add(0, 0, 20), LA.add(0, 1, 30));
			palco.fazerNoServidor(p -> {
				p.getInventory().clearContent();
				p.getAbilities().flying = false;
				p.onUpdateAbilities();
				EquipeTreinador.gravar(p, new EquipeTreinador(List.of(Palco.galeto(c[0] + ":30", p.getRandom())), List.of(), true, true));
				ColoEMontaria.porAoLado(p, EquipeTreinador.de(p).equipe().getFirst());
			});
			palco.esperar(60);
			palco.conferir(palco.noServidor(p -> ColoEMontaria.corpo(p) != null && !"obra_prima".equals(ColoEMontaria.corpo(p).gesto())), "quem ainda não é mestre não faz obra-prima");
			palco.fazerNoServidor(p -> {
				final EquipeTreinador eq = EquipeTreinador.de(p);
				EquipeTreinador.gravar(p, eq.mudar(eq.equipe().getFirst().id(), g -> mestre(g, t)));
			});
			palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> "obra_prima".equals(ColoEMontaria.corpo(p).gesto()))), c[0] + " virou mestre: começa a obra-prima ali mesmo");
			palco.fazerNoCliente(mc -> mc.options.hideGui = true);
			final Vec3 dele = palco.noServidor(p -> ColoEMontaria.corpo(p).position()), para = palco.noServidor(p -> Vec3.directionFromRotation(0, ColoEMontaria.corpo(p).getYRot() + 30));
			olhando(dele.add(para.scale(2.9)).add(0, -0.4, 0), dele.add(0, 0.7, 0));
			for (int i = 0; i < 8; i++) {
				palco.esperar(i == 0 ? 6 : 11);
				palco.foto("obra_" + c[0] + "_" + i);
				if (i == 3)
					palco.conferirIgual(1, palco.noCliente(mc -> PecaNascendo.testeNascendo()), "a peça está nascendo no chão");
			}
			palco.conferirIgual(0, palco.noCliente(mc -> PecaNascendo.testeNascendo()), "e, pronta, sai do chão");
			palco.fazerNoCliente(mc -> mc.options.hideGui = false);
			palco.conferir(palco.esperarAte(160, () -> palco.noServidor(p -> p.getInventory().hasAnyMatching(s -> s.is(ObraPrima.todas().get(t).asItem())))), "a peça vem para a pessoa");
			palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).equipe().getFirst().memoria().comObraPrima(t)), "e fica anotado: é uma só");
			palco.foto("obra_" + c[0] + "_recado");
			palco.esperar(80);
			palco.conferirIgual(1, palco.noServidor(p -> p.getInventory().countItem(ObraPrima.todas().get(t).asItem())), "não faz outra");
			palco.conferir(palco.noServidor(p -> p.getInventory().getNonEquipmentItems().stream().filter(s -> s.is(ObraPrima.todas().get(t).asItem())).allMatch(s -> s.get(ObraPrima.ASSINATURA).especie().equals(c[0]))), "e a peça leva o nome de quem fez");
			palco.fazerNoServidor(ColoEMontaria::recolher);
			palco.esperar(10);
		}
	}

	/** As dez no mundo: pôr, ler a plaquinha, quebrar e a peça voltar com o nome. */
	private void pecas() {
		final BlockPos la = BlockPos.containing(LA);
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			int i = 0;
			for (Map.Entry<Talento, Block> e : ObraPrima.todas().entrySet()) {
				final BlockPos onde = la.offset(4 - i % 5 * 2, 0, i / 5 * 2);
				final ItemStack s = ObraPrima.peca(Palco.galeto("castoroco:20", p.getRandom()), e.getKey(), (ServerLevel) p.level());
				p.setYRot(0);
				p.setItemInHand(InteractionHand.MAIN_HAND, s);
				p.gameMode.useItemOn(p, p.level(), s, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(onde.below()).add(0, 0.5, 0), Direction.UP, onde.below(), false));
				i++;
			}
			p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		});
		olhando(LA.add(0, 1.4, -4.2), LA.add(0, 0.2, 1));
		palco.esperar(10);
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.foto("pecas");
		palco.comando("time set midnight");
		palco.esperar(10);
		palco.foto("pecas_noite");
		palco.comando("time set noon");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.conferirIgual(10L, palco.noServidor(p -> ObraPrima.todas().values().stream().filter(b -> BlockPos.betweenClosedStream(la.offset(-5, 0, -1), la.offset(5, 0, 3)).anyMatch(q -> p.level().getBlockState(q).is(b))).count()), "as dez no chão");
		final BlockPos primeira = la.offset(4, 0, 0);
		palco.conferir(palco.noServidor(p -> p.level().getBlockEntity(primeira) instanceof ObraPrimaBlock.Memoria m && m.assinatura() != null && m.assinatura().especie().equals("castoroco")), "a peça no chão sabe quem a fez");
		palco.fazerNoServidor(p -> p.gameMode.useItemOn(p, p.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(primeira), Direction.NORTH, primeira, false)));
		palco.esperar(5);
		palco.foto("pecas_plaquinha");
		palco.fazerNoServidor(p -> p.level().destroyBlock(primeira, true));
		palco.esperar(5);
		palco.conferir(palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(primeira).inflate(3)).stream()
				.anyMatch(e -> e.getItem().get(ObraPrima.ASSINATURA) != null && e.getItem().get(ObraPrima.ASSINATURA).especie().equals("castoroco"))), "quebrou: volta com o nome");
		palco.comando("fill -6 -60 59 8 -58 64 air");
		palco.semNinguem();
	}

	// ---------------------------------------------------------------- a base: molduras, balão, galeto do dia

	private static PoleiroMemoria casa(ServerPlayer p) {
		return (PoleiroMemoria) p.level().getBlockEntity(CASA);
	}

	private static Container bau(ServerPlayer p, BlockPos onde) {
		return (Container) p.level().getBlockEntity(onde);
	}

	private static int quantos(Container c, Item oque) {
		int n = 0;
		for (int i = 0; i < c.getContainerSize(); i++)
			if (c.getItem(i).is(oque))
				n += c.getItem(i).getCount();
		return n;
	}

	private static int quer(Item moldura, Item oque) {
		return Baus.quer(new ItemStack(moldura), new ItemStack(oque));
	}

	private static void moldura(ServerPlayer p, BlockPos bau, Item oque) {
		final ItemFrame m = new ItemFrame(p.level(), bau.south(), Direction.SOUTH);
		m.setItem(new ItemStack(oque), false);
		p.level().addFreshEntity(m);
	}

	private void base() {
		palco.comando("fill -12 -60 -12 12 -55 12 air");
		palco.comando("time set 1000");
		palco.comando("tp @p 0.5 -60 8.5 180 0");
		for (BlockPos b : List.of(BAU, DE_PEDRA, DE_LENHA, NINGUEM))
			palco.comando(String.format(Locale.ROOT, "setblock %d %d %d chest[facing=south]", b.getX(), b.getY(), b.getZ()));
		final List<UUID> ids = palco.noServidor(p -> {
			p.setAttached(Plumas.TIPO, Plumas.MESTRES);
			p.setAttached(Moradores.TIPO, Map.of());
			final List<Guardado> l = List.of(Palco.galeto("taturico:30", p.getRandom(), Jeito.CANTADOR), Palco.galeto("castoroco:35", p.getRandom(), Jeito.AMIGAO),
					Palco.galeto("frankoco:30", p.getRandom(), Jeito.CAPRICHOSO), Palco.galeto("carangoco:30", p.getRandom(), Jeito.CURIOSO), Palco.galeto("pirococo:30", p.getRandom(), Jeito.LIGEIRO));
			EquipeTreinador.gravar(p, new EquipeTreinador(l, List.of(), true, true));
			return l.stream().map(Guardado::id).toList();
		});
		palco.conferir(palco.noServidor(p -> PostosCena.por(p, PoleiroBlock.POLEIRO, CASA, 0) && PostosCena.por(p, PostosDaBase.PEDREIRA, PEDREIRA, 90) && PostosCena.por(p, PostosDaBase.TOCO, TOCO, 90)), "o poleiro e dois postos");
		palco.fazerNoServidor(p -> {
			p.setPos(0.5, -60, 7.5);
			moldura(p, DE_PEDRA, Items.COBBLESTONE);
			moldura(p, DE_LENHA, Items.OAK_LOG);
			moldura(p, NINGUEM, Items.AIR);
			bau(p, BAU).setItem(0, new ItemStack(Items.DIORITE, 20));
			bau(p, BAU).setItem(1, new ItemStack(Items.BIRCH_PLANKS, 20));
			bau(p, BAU).setItem(2, new ItemStack(Items.DIAMOND, 5));
			bau(p, NINGUEM).setItem(0, new ItemStack(Items.GRANITE, 7));
			AcessoBase.amostra((PostoMemoria) p.level().getBlockEntity(PEDREIRA), Items.ANDESITE);
			AcessoBase.amostra((PostoMemoria) p.level().getBlockEntity(TOCO), Items.SPRUCE_SAPLING);
			ids.forEach(id -> Moradores.atender(p, new Moradores.Morar(CASA, id, true)));
		});
		olhando(new Vec3(-4, -57.5, 4.5), new Vec3(-4, -59.5, -2));
		palco.esperar(200);
		palco.foto("base_trabalhando");
		olhando(new Vec3(1.5, -58.8, 7), new Vec3(5, -59.6, 3));
		palco.esperar(60);
		palco.foto("base_postos");
		Relogio.acelerar(palco, 2400);
		palco.log("baú: " + palco.noServidor(p -> quantos(bau(p, BAU), Items.DIORITE) + " diorito, " + quantos(bau(p, BAU), Items.BIRCH_PLANKS) + " tábuas, " + quantos(bau(p, BAU), Items.DIAMOND) + " diamantes"));
		palco.conferirIgual(20, palco.noServidor(p -> quantos(bau(p, DE_PEDRA), Items.DIORITE)), "o diorito foi para o baú com pedra na moldura");
		palco.conferirIgual(20, palco.noServidor(p -> quantos(bau(p, DE_LENHA), Items.BIRCH_PLANKS)), "as tábuas, para o da madeira");
		palco.conferirIgual(5, palco.noServidor(p -> quantos(bau(p, BAU), Items.DIAMOND)), "o que não tem moldura certa fica onde está");
		palco.conferir(palco.noServidor(p -> quantos(bau(p, DE_PEDRA), Items.ANDESITE) > 0 && quantos(bau(p, BAU), Items.ANDESITE) == 0), "a pedreira manda direto para o baú das pedras");
		palco.conferirIgual(7, palco.noServidor(p -> quantos(bau(p, NINGUEM), Items.GRANITE)), "na moldura vazia ninguém mexe");
		palco.conferir(palco.noServidor(p -> quantos(bau(p, NINGUEM), Items.ANDESITE) + quantos(bau(p, NINGUEM), Items.SPRUCE_LOG)) == 0, "nem para guardar");
		palco.conferirIgual(7, palco.noServidor(p -> {
			int n = 0;
			for (BlockPos b : List.of(BAU, DE_PEDRA, DE_LENHA, NINGUEM))
				n += quantos(bau(p, b), Items.GRANITE);
			return n;
		}), "e nada aparece nem some");

		// a moldura diz a família, e a mais miúda manda
		palco.conferirIgual(List.of(0, 2, 1, 1, 0, 0, 0, 2, 2), palco.noServidor(p -> List.of(quer(Items.COD, Items.SALMON), quer(Items.COD, Items.BREAD), quer(Items.BREAD, Items.COD), quer(Items.BREAD, Items.CARROT),
				quer(Items.WHEAT, Items.CARROT), quer(Items.RAW_IRON, Items.DIAMOND), quer(Items.OAK_LOG, Items.BIRCH_PLANKS), quer(Items.COBBLESTONE, Items.DIRT), quer(Items.NAME_TAG, Items.SADDLE))), "cada coisa na família dela");

		// anoitece
		palco.comando("tp @p 0.5 -60 7.5 180 0");
		palco.fazerNoServidor(Expediente::testeReabrir);
		palco.comando("time set 13500");
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> ids.stream().anyMatch(id -> Expediente.doDia(p, id)))), "anoiteceu: alguém é o galeto do dia");
		palco.conferir(palco.esperarAte(40, () -> palco.noCliente(mc -> ids.stream().anyMatch(id -> Expediente.doDia(mc.player, id)))), "e quem joga fica sabendo");
		olhando(new Vec3(0.5, -58.2, 6.5), new Vec3(0.5, -59.3, 0));
		palco.esperar(50);
		palco.foto("expediente");
		palco.comando("time set 1000");
		palco.esperar(200);
		final UUID doDia = palco.noServidor(p -> ids.stream().filter(id -> Expediente.doDia(p, id)).findFirst().orElse(null));
		palco.conferir(palco.noServidor(p -> casa(p).turma().doDia(doDia)), "a base sabe quem é");
		palco.conferir(palco.noServidor(p -> Moradores.testeCorpos(casa(p)).stream().filter(GaloEntity::doDia).count()) <= 1, "só um usa a estrela");

		// quem deve uma obra-prima espera o dono com um balão
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).mudar(ids.get(0), g -> mestre(g, Talento.MINA))));
		olhando(new Vec3(-9.5, -58, 9.5), new Vec3(4, -59, 1));
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> Moradores.testeCorpos(casa(p)).stream().anyMatch(g -> g.pede() == GaloEntity.PEDE_MOSTRAR))), "virou mestre com o dono longe: pede para ele chegar perto");
		palco.esperar(12);
		palco.conferir(palco.noCliente(mc -> BaseNoMundo.testePedem().stream().anyMatch(g -> g.pede() == GaloEntity.PEDE_MOSTRAR)), "com o balão da estrela em cima");
		olhando(new Vec3(-7.5, -58.4, 3.5), new Vec3(4, -59, 1));
		palco.foto("quer_mostrar");
		palco.comando("tp @p 2.5 -60 6.5 200 10");
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> p.getInventory().hasAnyMatching(s -> s.is(ObraPrima.todas().get(Talento.MINA).asItem())))), "chegou perto: ele faz e entrega");
		palco.fazerNoServidor(p -> {
			final ItemStack s = p.getInventory().getNonEquipmentItems().stream().filter(i -> i.is(ObraPrima.todas().get(Talento.MINA).asItem())).findFirst().orElse(ItemStack.EMPTY);
			if (!s.isEmpty())
				PostosCena.por(p, ObraPrima.todas().get(Talento.MINA), new BlockPos(3, -60, -3), 0);
		});
		Relogio.acelerar(palco, 300);
		palco.conferir(palco.noServidor(p -> casa(p).turma().postos().stream().filter(x -> x.talento() == Talento.MINA).allMatch(x -> casa(p).turma().animo((ServerLevel) p.level(), x).getOrDefault("obra_prima", 0) == 5)), "com a peça na base, a mina fica mais animada");
	}

	// ---------------------------------------------------------------- as telas

	private void telas() {
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaleto(null, EquipeTreinador.de(mc.player).todos().getFirst())));
		palco.esperar(8);
		palco.foto("ficha");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.comando("tp @p 0.5 -60 3.5 180 0");
		palco.esperar(5);
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaTurma(new Moradores.Abrir(CASA, true, "", List.of()))));
		palco.esperar(15);
		if (palco.tela().equals("TelaTurma")) {
			final int[] tela = Ponteiro.tela(palco);
			Ponteiro.mover(palco, tela[0] / 2.0, tela[1] / 2.0 + Math.min(tela[1] - 24, 232) / 2.0 - 20);
			palco.esperar(5);
			palco.foto("turma");
		}
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}
}
