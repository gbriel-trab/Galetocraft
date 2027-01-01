package br.galetocraft.teste.cena;

import static br.galetocraft.teste.cena.AjudaNoPalco.blocos;
import static br.galetocraft.teste.cena.AjudaNoPalco.corpo;
import static br.galetocraft.teste.cena.AjudaNoPalco.em;
import static br.galetocraft.teste.cena.AjudaNoPalco.faz;
import static br.galetocraft.teste.cena.AjudaNoPalco.fora;
import static br.galetocraft.teste.cena.AjudaNoPalco.limpo;
import static br.galetocraft.teste.cena.AjudaNoPalco.pedir;
import static br.galetocraft.teste.cena.AjudaNoPalco.segurar;
import static br.galetocraft.teste.cena.AjudaNoPalco.tem;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.client.trabalho.QuedaDaArvore;
import br.galetocraft.entidade.Papel;
import br.galetocraft.trabalho.area.Area;
import br.galetocraft.trabalho.area.Faina;
import br.galetocraft.trabalho.base.Estaca;
import br.galetocraft.trabalho.base.Parado;
import br.galetocraft.trabalho.companheiro.Companheiro;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Nada some: o que o galeto leva no bico chega a algum lugar, seja como for que o serviço acabe. Recolhido no meio, com a árvore no ar,
 * com a pessoa morta, com a estaca quebrada e com o mundo fechado (GALETO_REABRE=NadaSome).
 */
public final class NadaSomeCena implements CenaNoJogo, Reabre {
	private static final BlockPos ESTACA = new BlockPos(-3, -60, 3), BAU = ESTACA.west(), POLEIRO = new BlockPos(4, -60, -1);
	/** Cinco por cinco, três de fundo: só terra, e cada bloco dá um. */
	private static final Area BURACO = new Area(Faina.CAVAR, -2, 4, 2, 8, -60, 3);
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		final Map<String, Runnable> partes = new LinkedHashMap<>();
		partes.put("recolher", this::recolher);
		partes.put("muro", this::muro);
		partes.put("arvore", this::arvore);
		partes.put("morte", this::morte);
		partes.put("estaca quebrada", this::quebrada);
		partes.put("em nada", this::emNada);
		partes.forEach((nome, parte) -> {
			palco.log("---- " + nome);
			limpo(palco);
			palco.bando("taturico:20", "cocorion:20", "castoroco:20");
			parte.run();
		});
		limpo(palco);
	}

	// ---------------------------------------------------------------- atalhos

	private void fincar(boolean comBau, Area area) {
		if (comBau)
			palco.comando("setblock " + BAU.getX() + " " + BAU.getY() + " " + BAU.getZ() + " chest[facing=north]");
		em(palco, -2.5, 0.5, Vec3.atCenterOf(ESTACA));
		palco.conferir(palco.noServidor(p -> PostosCena.por(p, br.galetocraft.trabalho.base.PostosDaBase.ESTACA, ESTACA, 0)), "a estaca está de pé");
		palco.esperar(6);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		if (area.faina() == Faina.CONSTRUIR)
			palco.fazerNoServidor(p -> ((Container) p.level().getBlockEntity(BAU)).setItem(0, new ItemStack(Items.COBBLESTONE, 64)));
		palco.fazerNoServidor(p -> ((Estaca) p.level().getBlockEntity(ESTACA)).marcar(p.level(), area));
		palco.esperar(4);
	}

	private void chamar() {
		em(palco, -2.5, 0.5, Vec3.atCenterOf(ESTACA));
		if (faz(palco).isEmpty())
			pedir(palco);
		palco.conferir(palco.esperarAte(40, () -> !faz(palco).isEmpty() && corpo(palco)), "o companheiro trabalha nela (" + fora(palco) + ")");
	}

	private static int cavados(ServerPlayer p) {
		int n = 0;
		for (BlockPos b : BlockPos.betweenClosed(-2, -63, 4, 7, -61, 13))
			if (p.level().getBlockState(b).isAir())
				n++;
		return n;
	}

	private static int guardados(ServerPlayer p, Predicate<ItemStack> qual) {
		int n = 0;
		for (Container c : java.util.stream.Stream.of(p.level().getBlockEntity(BAU) instanceof Container b ? b : null, p.level().getBlockEntity(ESTACA) instanceof Estaca e ? e.caixa() : null)
				.filter(java.util.Objects::nonNull).toList())
			for (int i = 0; i < c.getContainerSize(); i++)
				if (qual.test(c.getItem(i)))
					n += c.getItem(i).getCount();
		return n;
	}

	private static int noChao(ServerPlayer p, Predicate<ItemStack> qual) {
		return p.level().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(ESTACA).inflate(40), i -> qual.test(i.getItem())).stream().mapToInt(i -> i.getItem().getCount()).sum();
	}

	private static boolean terra(ItemStack s) {
		return s.is(Items.DIRT);
	}

	/** A terra que saiu do buraco e ainda não está em lugar nenhum: é a do bico. */
	private static int noBico(ServerPlayer p) {
		return cavados(p) - guardados(p, NadaSomeCena::terra) - noChao(p, NadaSomeCena::terra);
	}

	private void encherOBico(int quantos) {
		palco.conferir(palco.esperarAte(1200, () -> palco.noServidor(NadaSomeCena::noBico) >= quantos), "ele já leva terra no bico (" + palco.noServidor(NadaSomeCena::noBico) + ")");
	}

	// ---------------------------------------------------------------- as partes

	private void recolher() {
		fincar(true, BURACO);
		chamar();
		palco.conferir(palco.noServidor(p -> ((Estaca) p.level().getBlockEntity(ESTACA)).parado(p.level()) != Parado.SEM_GENTE), "com ele aqui, a estaca não diz que falta gente");
		encherOBico(4);
		segurar(palco);
		palco.conferir(palco.esperarAte(20, () -> fora(palco).isEmpty()), "segurei a tecla, e ele foi embora no meio do serviço");
		palco.esperar(10);
		palco.conferirIgual(palco.noServidor(NadaSomeCena::cavados), palco.noServidor(p -> guardados(p, NadaSomeCena::terra)) + palco.noServidor(p -> noChao(p, NadaSomeCena::terra)), "cada bloco cavado está no baú");
	}

	private void muro() {
		fincar(true, new Area(Faina.CONSTRUIR, -2, 4, 4, 9, -60, 3));
		chamar();
		palco.conferir(palco.esperarAte(1200, () -> blocos(palco, -2, -60, 4, 4, -58, 9, s -> s.is(Blocks.COBBLESTONE)) >= 3), "o muro começou");
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> ColoEMontaria.corpo(p) != null && ColoEMontaria.corpo(p).levando().is(Items.COBBLESTONE))), "ele leva pedra");
		segurar(palco);
		palco.conferir(palco.esperarAte(20, () -> fora(palco).isEmpty()), "ele foi embora com pedra na mão");
		palco.esperar(10);
		palco.conferirIgual(64, blocos(palco, -2, -60, 4, 4, -58, 9, s -> s.is(Blocks.COBBLESTONE)) + palco.noServidor(p -> guardados(p, s -> s.is(Items.COBBLESTONE))), "as 64 pedras: as do muro e as do baú");
	}

	private void arvore() {
		palco.comando("place feature minecraft:fancy_oak 0 -60 7");
		palco.esperar(4);
		final int havia = blocos(palco, -10, -60, -4, 10, -34, 18, s -> s.is(BlockTags.LOGS));
		em(palco, 0.5, 0.5, new Vec3(0.5, -58.6, 7.5));
		pedir(palco);
		palco.conferir(palco.esperarAte(600, () -> palco.noCliente(mc -> QuedaDaArvore.quantas()) == 1), "a árvore começa a tombar");
		segurar(palco);
		palco.conferir(palco.esperarAte(20, () -> fora(palco).isEmpty()), "e ele foi embora com ela no ar");
		palco.esperar(10);
		palco.conferirIgual(havia, tem(palco, Items.OAK_LOG) + palco.noServidor(p -> noChao(p, s -> s.is(ItemTags.LOGS))), "as " + havia + " toras são minhas");
	}

	private void morte() {
		palco.comando("fill -4 -60 4 4 -56 20 stone");
		em(palco, 0.5, 1.5, new Vec3(0.5, -58.5, 4));
		pedir(palco);
		palco.conferir(palco.esperarAte(40, () -> faz(palco).equals("mina")), "ele abre um corredor (" + fora(palco) + ")");
		em(palco, 0.5, -11.5, new Vec3(0.5, -58.5, 4)); // longe, ele guarda no bico em vez de jogar para mim
		palco.conferir(palco.esperarAte(900, () -> blocos(palco, -4, -60, 4, 4, -56, 20, s -> s.isAir()) >= 6), "cava sozinho");
		palco.conferir(palco.noServidor(Companheiro::leva), "e leva as pedras");
		palco.comando("kill @p");
		palco.esperar(12);
		palco.conferirIgual(blocos(palco, -4, -60, 4, 4, -56, 20, s -> s.isAir()), palco.noServidor(p -> noChao(p, s -> s.is(Items.COBBLESTONE))), "morri, e cada pedra está no chão, com o que era meu");
		palco.fazerNoCliente(mc -> mc.player.respawn());
		palco.esperarAte(100, () -> palco.noServidor(p -> p.isAlive()));
		palco.esperar(10);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private void quebrada() {
		fincar(false, BURACO);
		chamar();
		encherOBico(4);
		palco.comando("setblock " + ESTACA.getX() + " " + ESTACA.getY() + " " + ESTACA.getZ() + " air destroy");
		palco.conferir(palco.esperarAte(40, () -> faz(palco).isEmpty()), "sem a estaca, ele para");
		palco.esperar(10);
		palco.conferirIgual(palco.noServidor(NadaSomeCena::cavados), palco.noServidor(p -> noChao(p, NadaSomeCena::terra)) + tem(palco, Items.DIRT), "e a terra que ele levava está no chão");
	}

	private void emNada() {
		fincar(true, BURACO);
		chamar();
		palco.conferir(palco.esperarAte(600, () -> palco.noServidor(NadaSomeCena::cavados) >= 3), "ele cava");
		em(palco, -2.5, 0.5, new Vec3(-2.5, -40, -20));
		pedir(palco);
		palco.conferir(palco.esperarAte(20, () -> faz(palco).isEmpty()), "a tecla sem mirar em nada o faz parar");
		final int antes = palco.noServidor(NadaSomeCena::cavados);
		palco.conferir(!palco.esperarAte(160, () -> !faz(palco).isEmpty()) && palco.noServidor(NadaSomeCena::cavados) == antes, "e ele não volta sozinho ao serviço");
		chamar();
	}

	// ---------------------------------------------------------------- o mundo fecha

	@Override
	public void antesDeFechar(Palco palco) {
		this.palco = palco;
		limpo(palco);
		palco.bando("taturico:20", "cocorion:20", "castoroco:20");
		palco.conferir(palco.noServidor(p -> PostosCena.por(p, PoleiroBlock.POLEIRO, POLEIRO, 0)), "um poleiro por perto");
		palco.fazerNoServidor(p -> {
			p.setPos(2.5, -60, 1.5);
			for (EquipeTreinador.Guardado g : EquipeTreinador.de(p).todos())
				Moradores.atender(p, new Moradores.Morar(POLEIRO, g.id(), true));
		});
		fincar(true, new Area(Faina.CAVAR, -2, 4, 7, 13, -60, 3));
		palco.conferir(palco.esperarAte(2400, () -> palco.noServidor(NadaSomeCena::noBico) >= 6), "os da base cavam e levam terra (" + palco.noServidor(NadaSomeCena::noBico) + ")");
		palco.conferir(palco.noServidor(p -> Palco.galetos(p).stream().anyMatch(g -> g.papel() == Papel.MORADOR && !g.levando().isEmpty())), "à vista");
	}

	@Override
	public void depoisDeAbrir(Palco palco) {
		final List<Integer> conta = palco.noServidor(p -> List.of(cavados(p), guardados(p, NadaSomeCena::terra) + noChao(p, NadaSomeCena::terra)));
		palco.conferir(conta.getFirst() >= 6, "o buraco continua lá (" + conta.getFirst() + ")");
		palco.conferirIgual(conta.getFirst(), conta.getLast(), "o mundo fechou no meio do serviço, e cada bloco cavado está no baú");
		palco.fazerNoServidor(p -> p.setAttached(Moradores.TIPO, Map.of()));
	}
}
