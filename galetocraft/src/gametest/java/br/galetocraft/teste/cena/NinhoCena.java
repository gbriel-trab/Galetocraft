package br.galetocraft.teste.cena;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Assinatura;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.client.ninho.NinhoRenderer;
import br.galetocraft.client.tela.TelaBase;
import br.galetocraft.client.tela.TelaLinhagem;
import br.galetocraft.client.tela.TelaNinho;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galo.Individuo.Sexo;
import br.galetocraft.jogador.Recados;
import br.galetocraft.lacos.Compadres;
import br.galetocraft.mato.Milho;
import br.galetocraft.ninho.Choca;
import br.galetocraft.ninho.Ninhada;
import br.galetocraft.ninho.NinhoDeChocoBlock;
import br.galetocraft.ninho.NinhoMemoria;
import br.galetocraft.ninho.NinhoRegras;
import br.galetocraft.ninho.Ovo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * O ninho de choco, do primeiro clique ao neto: escolher o casal com o mouse, esquentar o ovo, perder o ninho e não o ovo, puxar a
 * quem, o padrinho, o nascimento e a Linhagem. GALETO_PARTE=choca,nasce roda só algumas partes; GALETO_FOTO=1 roda na janela grande.
 */
public final class NinhoCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.stream(System.getenv().getOrDefault("GALETO_PARTE", "").split(",")).filter(s -> !s.isEmpty()).toList();
	private static final BlockPos NINHO = new BlockPos(0, -60, 3);
	private Palco palco;
	private UUID mae, pai, padrinho;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		if (System.getenv("GALETO_FOTO") != null)
			Ponteiro.telaGrande(palco, this::partes);
		else
			partes();
		palco.limpar();
		palco.fazerNoServidor(NinhoCena::semOvos);
	}

	private void partes() {
		parte("choca", this::choca);
		parte("nasce", this::nasce);
		parte("guardado", this::guardado);
		parte("recusas", this::recusas);
		parte("noite", this::noite);
		parte("cores", this::cores);
	}

	private void parte(String nome, Runnable cenas) {
		if (!SO.isEmpty() && !SO.contains(nome))
			return;
		palco.limpar();
		Olhar.deDentro(palco);
		palco.comando("fill -12 -60 -4 12 -54 14 air");
		palco.fazerNoServidor(p -> {
			semOvos(p);
			p.getInventory().clearContent();
		});
		palco.conferir(palco.esperarAte(320, () -> palco.noServidor(p -> !Choca.testeFesta())), "a festa anterior acabou");
		familia();
		cenas.run();
	}

	private static void semOvos(ServerPlayer p) {
		Ninhada.testeEsvaziar(p);
	}

	static Guardado galeto(ServerPlayer p, String especieENivel, Sexo sexo) {
		final RandomSource rnd = p.getRandom();
		while (true) {
			final Guardado g = Palco.galeto(especieENivel, rnd);
			if (g.individuo().sexo() == sexo)
				return g;
		}
	}

	/** A Axococó e o Taturicó se dão (Zoomorfos); o Frankocó, não; o Wukocó é Lenda; o Mariposocó é o padrinho. */
	private void familia() {
		palco.fazerNoServidor(p -> {
			final Guardado m = galeto(p, "axococo:24", Sexo.FEMEA), t = galeto(p, "taturico:31", Sexo.MACHO), z = galeto(p, "mariposoco:40", Sexo.MACHO);
			mae = m.id();
			pai = t.id();
			padrinho = z.id();
			EquipeTreinador eq = new EquipeTreinador(List.of(), List.of(), true, true);
			for (Guardado g : List.of(m, t, z, galeto(p, "frankoco:35", Sexo.MACHO), galeto(p, "wukoco:80", Sexo.MACHO), galeto(p, "faiscoco:15", Sexo.FEMEA), galeto(p, "sirenoco:22", Sexo.FEMEA),
					galeto(p, "morcegalo:18", Sexo.MACHO), galeto(p, "espinhoco:12", Sexo.FEMEA), galeto(p, "carangoco:28", Sexo.MACHO), galeto(p, "cocorrego:33", Sexo.FEMEA)))
				eq = eq.comCapturado(g);
			EquipeTreinador.gravar(p, eq);
		});
	}

	// ---------------------------------------------------------------- ajudantes

	private void foto(String nome) {
		palco.fazerNoCliente(mc -> {
			mc.getToastManager().clear();
			mc.gui.getChat().clearMessages(false);
		});
		palco.foto(nome);
	}

	/** O jogador clica no chão com o ninho na mão, como quem joga. */
	private boolean porNinho(BlockPos onde) {
		return palco.noServidor(p -> {
			final ItemStack antes = p.getMainHandItem();
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(NinhoDeChocoBlock.BLOCO));
			p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atBottomCenterOf(onde), Direction.UP, onde.below(), false));
			p.setItemInHand(InteractionHand.MAIN_HAND, antes);
			return p.level().getBlockState(onde).is(NinhoDeChocoBlock.BLOCO);
		});
	}

	private void olharNinho() {
		palco.comando("tp @p 0.5 -60 0.5 0 32");
		palco.esperar(4);
	}

	/** Mira no ninho e aperta o botão de usar. */
	private void usar() {
		olharNinho();
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.esperarAte(40, () -> !palco.tela().equals("nenhuma"));
	}

	private boolean tocar(String botao) {
		final double[] onde = palco.noCliente(mc -> mc.screen instanceof TelaBase t ? t.testeToque(botao) : null);
		if (onde == null)
			return false;
		Ponteiro.clicar(palco, onde);
		palco.esperar(3);
		return true;
	}

	private void passar(String botao) {
		Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaBase) mc.screen).testeToque(botao)));
		palco.esperar(2);
	}

	private List<Ovo> ovos() {
		return palco.noServidor(Ninhada::de);
	}

	private NinhoMemoria.Visto visto(BlockPos onde) {
		return palco.noServidor(p -> p.level().getBlockEntity(onde) instanceof NinhoMemoria n ? n.ovo() : null);
	}

	private void aprontar() {
		palco.fazerNoServidor(p -> Ninhada.de(p).forEach(o -> Ninhada.testeMudar(p, o.id(), x -> x.prontoEm(Ninhada.agora(p.level()) - 1))));
		palco.esperar(3);
	}

	private boolean botar(BlockPos onde, UUID m, UUID t) {
		return palco.noServidor(p -> Ninhada.botar(p, new Ninhada.Botar(onde, m, t)));
	}

	private <T> T daMae(UUID ovo, Function<GaloEntity, T> f) {
		return palco.noServidor(p -> Choca.testeMae(ovo) == null ? null : f.apply(Choca.testeMae(ovo)));
	}

	private boolean meta(String id) {
		return palco.noServidor(p -> p.getAdvancements().getOrStartProgress(p.level().getServer().getAdvancements().get(GaletocraftMod.id("trilha/" + id))).isDone());
	}

	// ---------------------------------------------------------------- escolher o casal e chocar

	private void choca() {
		palco.conferir(porNinho(NINHO), "o ninho entra no chão");
		olharNinho();
		foto("1_ninho_vazio");
		usar();
		palco.conferirIgual("TelaNinho", palco.tela(), "tocar no ninho abre a tela dele");
		foto("2_escolher");
		passar("pai." + palco.noServidor(p -> EquipeTreinador.de(p).todos().stream().filter(g -> g.especie().equals("wukoco")).findFirst().orElseThrow().id()));
		foto("3_lenda_nao");
		palco.conferir(tocar("mae." + mae), "a mãe se escolhe com o mouse");
		palco.conferir(tocar("pai." + pai), "e o pai também");
		foto("4_casal");
		palco.conferir(palco.noCliente(mc -> ((TelaBase) mc.screen).testeToque("botar")) == null, "sem milho, o botão não se toca");
		palco.fazerNoServidor(p -> p.getInventory().add(new ItemStack(Milho.ESPIGA, 8)));
		palco.esperar(5);
		passar("nasce");
		foto("5_nasce");
		palco.conferir(tocar("botar"), "com milho, sim");
		palco.conferir(palco.esperarAte(40, () -> !ovos().isEmpty()), "o casal pôs o ovo");
		palco.conferirIgual(3, palco.noServidor(p -> Ninhada.milho(p)), "e comeu 5 espigas das 8");
		final Ovo ovo = ovos().getFirst();
		palco.conferirIgual("axococo", ovo.especie(), "o ovo é da espécie da mãe");
		palco.conferirIgual("axococo", visto(NINHO).especie(), "e o ninho mostra o ovo dela");
		palco.conferirIgual(5, palco.noServidor(p -> EquipeTreinador.de(p).equipe().size()), "os dois continuam no Bando");
		palco.esperar(5);
		palco.conferirIgual("TelaNinho", palco.tela(), "a tela continua aberta, já com o ovo");
		foto("6_chocando");
		palco.conferir(palco.noCliente(mc -> ((TelaBase) mc.screen).testeToque("abrir")) == null, "antes da hora, o ovo não abre");

		// o que se decide com o ovo no ninho
		palco.conferir(tocar("mae." + Atributo.VELOCIDADE.name()), "puxou à mãe na Agilidade");
		palco.conferir(palco.esperarAte(20, () -> ovos().getFirst().vemCerto(Atributo.VELOCIDADE, true)), "o servidor anotou");
		palco.conferir(tocar("professor." + padrinho), "o Mariposocó mostra o que ensina");
		final String golpe = palco.noServidor(p -> Compadres.ensina(EquipeTreinador.de(p).achar(padrinho), NinhoRegras.aluno(ovo)).stream().map(i -> i.id()).toList()).stream()
				.filter(i -> palco.noCliente(mc -> ((TelaBase) mc.screen).testeToque("golpe." + i)) != null).findFirst().orElse("");
		palco.conferir(tocar("golpe." + golpe), "e ensina um golpe: " + golpe);
		palco.conferir(palco.esperarAte(20, () -> ovos().getFirst().golpe().equals(golpe) && ovos().getFirst().padrinho()), "ele é o padrinho");
		passar("professor." + padrinho);
		foto("7_padrinho");
		palco.fazerNoCliente(mc -> mc.setScreen(null));

		// a mãe ao lado do ninho, e o fogo
		palco.conferir(palco.esperarAte(80, () -> daMae(ovo.id(), c -> c.isAlive()) != null), "a mãe vem deitar ao lado do ninho");
		palco.conferir(palco.esperarAte(40, () -> daMae(ovo.id(), GaloEntity::isDeitado)), "deitada");
		palco.conferir(daMae(ovo.id(), c -> c.isInvulnerable() && c.distanceToSqr(Vec3.atBottomCenterOf(NINHO)) < 6), "ninguém a machuca, e ela fica pertinho");
		olharNinho();
		palco.esperar(30);
		foto("8_mae_chocando");
		palco.conferir(!ovos().getFirst().quente(), "sem fogo por perto, o ninho está frio");
		final long frio = palco.noServidor(p -> Ninhada.de(p).getFirst().restam(Ninhada.agora(p.level())));
		palco.comando("setblock 1 -60 4 campfire[lit=false]");
		palco.esperar(110);
		palco.conferir(!ovos().getFirst().quente(), "fogueira apagada não esquenta");
		palco.comando("setblock 1 -60 4 campfire[lit=true]");
		palco.conferir(palco.esperarAte(120, () -> ovos().getFirst().quente()), "a fogueira acesa esquenta o ovo");
		final long quente = palco.noServidor(p -> Ninhada.de(p).getFirst().restam(Ninhada.agora(p.level())));
		palco.conferir(quente < frio / 2 + 40 && quente > frio / 2 - 260, "falta metade do tempo: " + frio + " → " + quente);
		foto("9_quente");
		palco.comando("setblock 1 -60 4 air");
		palco.conferir(palco.esperarAte(120, () -> !ovos().getFirst().quente()), "apagou, volta ao passo de antes");
		// quem está com a dona não está no ninho
		palco.fazerNoServidor(p -> br.galetocraft.casa.ColoEMontaria.pedir(p, mae));
		palco.conferir(palco.esperarAte(60, () -> daMae(ovo.id(), c -> true) == null), "no braço da pessoa, a mãe sai do ninho");
		palco.fazerNoServidor(br.galetocraft.casa.ColoEMontaria::recolher);
		palco.conferir(palco.esperarAte(80, () -> daMae(ovo.id(), c -> true) != null), "guardada, volta a chocar");
		palco.conferir(palco.noServidor(p -> br.galetocraft.mapa.Lugares.de(p).stream().anyMatch(l -> l.tipo().equals("ninho") && l.onde().equals(NINHO))), "o ninho com ovo está no mapa");
	}

	// ---------------------------------------------------------------- o nascimento

	private void nasce() {
		porNinho(NINHO);
		palco.fazerNoServidor(p -> p.getInventory().add(new ItemStack(Milho.ESPIGA, 5)));
		palco.conferir(botar(NINHO, mae, pai), "o casal põe um ovo");
		final Ovo antes = ovos().getFirst();
		palco.fazerNoServidor(p -> {
			Ninhada.puxar(p, new Ninhada.Puxar(antes.id(), Atributo.HP.ordinal(), false));
			final Guardado z = EquipeTreinador.de(p).achar(padrinho);
			Ninhada.ensinar(p, new Ninhada.Ensinar(antes.id(), padrinho, Compadres.ensina(z, NinhoRegras.aluno(antes)).getFirst().id()));
		});
		palco.conferir(palco.noServidor(p -> !Ninhada.nascer(p, new Ninhada.Nascer(antes.id()))), "o servidor não abre ovo antes da hora");
		final int recados = palco.noServidor(p -> Recados.de(p).size());
		aprontar();
		palco.conferir(palco.esperarAte(30, () -> ovos().getFirst().avisado()), "o ovo ficou pronto e avisou");
		palco.conferirIgual(recados + 1, palco.noServidor(p -> Recados.de(p).size()), "o recado ficou guardado, uma vez só");
		usar();
		palco.conferirIgual("TelaNinho", palco.tela(), "a tela do ovo pronto");
		foto("10_pronto");
		palco.conferir(tocar("abrir"), "o botão de abrir");
		palco.conferirIgual("nenhuma", palco.tela(), "a tela fecha: o resto acontece no ninho");
		palco.conferir(palco.esperarAte(20, () -> ovos().isEmpty()), "o ovo já não está na lista");
		palco.comando("tp @p 0.5 -60 0.2 0 24");
		palco.esperar(Choca.ABRE - 16);
		foto("11_rachando");
		palco.conferir(palco.noServidor(p -> Choca.testeNascidos().isEmpty()), "ainda não saiu ninguém");
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> Choca.testeNascidos().size()) == 2), "o filhote e o padrinho aparecem");
		palco.esperar(16);
		foto("12_nasceu");
		palco.conferir(visto(NINHO).vazio(), "o ninho ficou vazio");
		final Guardado filho = palco.noServidor(p -> EquipeTreinador.de(p).achar(antes.id()));
		palco.conferir(filho != null, "o filhote é da pessoa");
		palco.conferirIgual(1, filho.individuo().nivel(), "no nível 1");
		palco.conferirIgual("axococo", filho.especie(), "da espécie da mãe");
		palco.conferirIgual(antes.pai().orElseThrow().individuo().sangue(Atributo.HP), filho.individuo().sangue(Atributo.HP), "com o Vigor do pai, como se escolheu");
		palco.conferirIgual(Assinatura.de(antes.mae().orElseThrow()), filho.linhagem().mae(), "a Linhagem diz quem é a mãe");
		palco.conferir(!filho.linhagem().padrinho().isEmpty() && !filho.individuo().golpeDeCompadre().isEmpty(), "e quem é o padrinho, com o golpe dele");
		palco.conferir(meta("nasceu"), "a meta da Trilha");
		palco.conferir(!meta("linhagem"), "a dos avós ainda não");
		// tocar no recém-nascido abre a ficha; dela, a Linhagem
		palco.fazerNoServidor(p -> Choca.clicar(p, Choca.testeNascidos().getFirst()));
		palco.conferir(palco.esperarAte(20, () -> palco.tela().equals("TelaGaleto")), "tocar nele abre a ficha");
		palco.esperar(3);
		foto("13_ficha");
		palco.conferir(tocar("linhagem"), "a fita Linhagem está lá");
		palco.conferirIgual("TelaLinhagem", palco.tela(), "e abre a árvore");
		foto("14_linhagem");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferir(palco.esperarAte(Choca.ABRE + 300, () -> palco.noServidor(p -> Choca.testeNascidos().isEmpty())), "depois da festa, eles vão embora");
		netos(antes.id());
	}

	/** A terceira geração: o filhote agora é pai (ou mãe), e o neto conhece os avós. */
	private void netos(UUID filho) {
		final UUID neto = palco.noServidor(p -> {
			final EquipeTreinador eq = EquipeTreinador.de(p);
			final Guardado f = eq.achar(filho);
			final Guardado par = galeto(p, "taturico:9", f.individuo().sexo() == Sexo.FEMEA ? Sexo.MACHO : Sexo.FEMEA);
			EquipeTreinador.gravar(p, eq.comCapturado(par));
			p.getInventory().add(new ItemStack(Milho.ESPIGA, 5));
			final boolean mulher = f.individuo().sexo() == Sexo.FEMEA;
			return Ninhada.botar(p, new Ninhada.Botar(NINHO, mulher ? filho : par.id(), mulher ? par.id() : filho)) ? Ninhada.de(p).getFirst().id() : null;
		});
		palco.conferir(neto != null, "o filhote já pode fazer ninho");
		palco.fazerNoServidor(p -> {
			Ninhada.puxar(p, new Ninhada.Puxar(neto, 1, true));
			final Ovo o = Ninhada.de(p).getFirst();
			// um dos dois tem o que ensinar: o de nível 9 (o de nível 1, da mesma espécie, só sabe o que o neto já sabe)
			for (Guardado g : List.of(o.mae().orElseThrow(), o.pai().orElseThrow()))
				Compadres.ensina(g, NinhoRegras.aluno(o)).stream().findFirst().ifPresent(i -> Ninhada.ensinar(p, new Ninhada.Ensinar(neto, g.id(), i.id())));
		});
		aprontar();
		palco.conferir(palco.noServidor(p -> Ninhada.nascer(p, new Ninhada.Nascer(neto))), "nasceu o neto");
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).achar(neto).linhagem().temAvos()), "ele conhece os avós");
		palco.conferir(meta("linhagem"), "e a meta Boa família se cumpre");
		palco.esperar(5);
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaLinhagem(null, mc.player.getAttachedOrElse(EquipeTreinador.TIPO, EquipeTreinador.VAZIA).achar(neto))));
		palco.esperar(3);
		foto("15_avos");
		passar("avo0");
		foto("16_avo_dica");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	// ---------------------------------------------------------------- o ovo não se perde

	private void guardado() {
		porNinho(NINHO);
		palco.fazerNoServidor(p -> p.getInventory().add(new ItemStack(Milho.ESPIGA, 5)));
		botar(NINHO, mae, pai);
		palco.esperar(40);
		final Ovo antes = ovos().getFirst();
		palco.conferir(palco.esperarAte(60, () -> daMae(antes.id(), c -> true) != null), "a mãe está lá");
		palco.fazerNoServidor(p -> p.gameMode.destroyBlock(NINHO));
		palco.conferir(palco.esperarAte(10, () -> ovos().getFirst().onde().isEmpty()), "quebraram o ninho: o ovo fica guardado");
		palco.conferir(palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(12)).stream()
				.anyMatch(e -> e.getItem().is(NinhoDeChocoBlock.BLOCO.asItem()))) || palco.noServidor(p -> p.getInventory().countItem(NinhoDeChocoBlock.BLOCO.asItem())) > 0, "e o ninho cai para pôr de novo");
		palco.conferir(palco.esperarAte(40, () -> daMae(antes.id(), c -> true) == null), "a mãe volta para o Bando");
		final long falta = ovos().getFirst().restam(0);
		palco.conferir(falta < NinhoRegras.demora(DadosGaletocraft.get().especie("axococo")) && falta > NinhoRegras.demora(DadosGaletocraft.get().especie("axococo")) - 400, "com o que já tinha chocado: " + falta);
		palco.esperar(60);
		palco.conferirIgual(falta, ovos().getFirst().restam(0), "guardado, o tempo para");
		final BlockPos outro = new BlockPos(2, -60, 4);
		porNinho(outro);
		palco.conferir(ovos().getFirst().onde().filter(o -> o.pos().equals(outro)).isPresent(), "no próximo ninho, ele volta a chocar");
		palco.conferirIgual("axococo", visto(outro).especie(), "e se vê nele");
		palco.conferir(palco.esperarAte(60, () -> Boolean.TRUE.equals(daMae(antes.id(), c -> c.distanceToSqr(Vec3.atBottomCenterOf(outro)) < 6))), "e a mãe vai para lá");
		// explosão
		palco.comando("tp @p 0.5 -60 -9.5 0 20");
		palco.comando("summon tnt 2 -60 5 {fuse:1}");
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> p.level().getBlockState(outro).isAir())), "a dinamite leva o ninho");
		palco.conferir(palco.esperarAte(40, () -> ovos().size() == 1 && ovos().getFirst().onde().isEmpty()), "mas não o ovo");
		// tiraram o ninho por comando, sem avisar ninguém
		palco.comando("fill -12 -63 -4 12 -62 14 dirt");
		palco.comando("fill -12 -61 -4 12 -61 14 grass_block");
		olharNinho();
		palco.conferir(palco.noServidor(p -> p.isAlive() && p.getHealth() > 0), "quem joga está inteiro");
		porNinho(NINHO);
		palco.conferir(palco.esperarAte(60, () -> Boolean.TRUE.equals(daMae(antes.id(), c -> c.distanceToSqr(Vec3.atBottomCenterOf(NINHO)) < 6))), "trocou de ninho depressa: a mãe também");
		palco.comando("setblock 0 -60 3 stone replace");
		palco.conferir(palco.esperarAte(60, () -> ovos().getFirst().onde().isEmpty()), "nem quando o ninho some por comando");
		palco.comando("setblock 0 -60 3 air");
		final java.util.function.Supplier<String> sobrou = () -> palco.noServidor(p -> p.level().getEntitiesOfClass(GaloEntity.class, p.getBoundingBox().inflate(30)).stream()
				.map(e -> e.especie() + " " + e.papel() + " " + e.blockPosition()).toList().toString());
		palco.conferir(palco.esperarAte(60, () -> sobrou.get().equals("[]")), "e nenhuma cópia fica para trás " + sobrou.get());
	}

	// ---------------------------------------------------------------- o que o servidor não aceita

	private void recusas() {
		porNinho(NINHO);
		palco.conferir(!botar(NINHO, mae, pai), "sem milho não há ovo");
		palco.fazerNoServidor(p -> p.getInventory().add(new ItemStack(Milho.ESPIGA, 64)));
		palco.conferir(!botar(NINHO, pai, mae), "trocados, não");
		final Function<String, UUID> quem = e -> palco.noServidor(p -> EquipeTreinador.de(p).todos().stream().filter(g -> g.especie().equals(e)).findFirst().orElseThrow().id());
		palco.conferir(!botar(NINHO, mae, quem.apply("frankoco")), "sem ala em comum, não");
		palco.conferir(!botar(NINHO, mae, quem.apply("wukoco")), "Lenda, não");
		palco.conferir(!botar(NINHO, mae, UUID.randomUUID()), "galeto que não é dela, não");
		palco.conferir(!botar(NINHO.offset(1, 0, 0), mae, pai), "onde não há ninho, não");
		palco.comando("tp @p 20.5 -60 0.5");
		palco.esperar(3);
		palco.conferir(!botar(NINHO, mae, pai), "de longe, não");
		palco.comando("tp @p 0.5 -60 0.5 0 32");
		palco.esperar(3);
		palco.conferirIgual(64, palco.noServidor(p -> Ninhada.milho(p)), "nenhuma recusa comeu milho");
		palco.conferir(botar(NINHO, mae, pai), "agora sim");
		palco.conferir(!botar(NINHO, quem.apply("espinhoco"), pai), "um ovo por ninho");
		final BlockPos b = NINHO.offset(3, 0, 0), c = NINHO.offset(-3, 0, 0), d = NINHO.offset(0, 0, 3);
		porNinho(b);
		porNinho(c);
		porNinho(d);
		palco.conferir(!botar(b, mae, quem.apply("morcegalo")), "a mãe só choca um ovo por vez");
		palco.conferir(botar(b, quem.apply("espinhoco"), pai), "o pai pode ter outro");
		palco.conferir(botar(c, quem.apply("sirenoco"), quem.apply("morcegalo")), "e outro casal também");
		palco.conferirIgual(3, ovos().size(), "três ovos");
		palco.conferir(!botar(d, quem.apply("cocorrego"), pai) && ovos().size() == 3, "o quarto, não");
		palco.conferir(!palco.noServidor(p -> Ninhada.puxar(p, new Ninhada.Puxar(UUID.randomUUID(), 0, true)) || Ninhada.puxar(p, new Ninhada.Puxar(Ninhada.de(p).getFirst().id(), 6, true))
				|| Ninhada.puxar(p, new Ninhada.Puxar(Ninhada.de(p).getFirst().id(), -1, true))), "atributo que não existe, não");
		final UUID doPlantel = quem.apply("cocorrego");
		palco.conferir(!palco.noServidor(p -> Ninhada.ensinar(p, new Ninhada.Ensinar(Ninhada.de(p).getFirst().id(), padrinho, "nao_existe"))
				|| Ninhada.ensinar(p, new Ninhada.Ensinar(Ninhada.de(p).getFirst().id(), doPlantel, ""))), "nem golpe que ele não ensina, nem professor do Plantel");
		aprontar();
		palco.conferir(!palco.noServidor(p -> Ninhada.nascer(p, new Ninhada.Nascer(Ninhada.de(p).getFirst().id()))), "pronto, mas sem escolher a quem puxa, não abre");
		olharNinho();
		palco.esperar(60);
		foto("17_tres_ninhos");
		usar();
		palco.esperar(3);
		foto("18_falta_escolher");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		// o ninho de outra pessoa
		palco.comando("setblock 0 -60 6 air");
		palco.comando("setblock 0 -60 6 galetocraft:ninho_de_choco{dono:[I;1,2,3,4],nome_do_dono:\"Zeca\",ovo:\"renacoco\",pronto:1L}");
		palco.conferir(!botar(d, quem.apply("cocorrego"), pai), "no ninho de outro, não");
		palco.comando("tp @p 0.5 -60 4.0 0 40");
		palco.esperar(4);
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.esperar(8);
		palco.conferirIgual("nenhuma", palco.tela(), "o ninho de outro não abre tela");
		palco.foto("19_de_outro");
	}

	private void noite() {
		palco.fazerNoServidor(p -> {
			p.getInventory().add(new ItemStack(Milho.ESPIGA, 64));
			final Guardado grande = galeto(p, "cocorrego:50", Sexo.FEMEA);
			mae = grande.id();
			pai = galeto(p, "cocorak:50", Sexo.MACHO).id();
			final Guardado k = galeto(p, "cocorak:50", Sexo.MACHO);
			pai = k.id();
			EquipeTreinador.gravar(p, new EquipeTreinador(List.of(), List.of(), true, true).comCapturado(grande).comCapturado(k));
		});
		// num canto apertado, com parede em volta: só cabe de um lado
		palco.comando("fill -2 -60 4 3 -58 4 oak_planks");
		palco.comando("fill -2 -60 2 -2 -58 4 oak_planks");
		palco.comando("setblock 2 -60 2 torch");
		porNinho(NINHO);
		palco.conferir(botar(NINHO, mae, pai), "um casal dos grandes");
		palco.comando("time set midnight");
		final UUID ovo = ovos().getFirst().id();
		palco.conferir(palco.esperarAte(100, () -> java.util.Objects.requireNonNullElse(daMae(ovo, GaloEntity::isDormindo), false)), "de noite ela dorme ao lado do ovo");
		palco.conferir(daMae(ovo, c -> c.level().noCollision(c, c.getBoundingBox().deflate(0.05))), "sem entrar na parede");
		palco.comando("tp @p 1.5 -60 -1.5 15 22");
		palco.esperar(30);
		foto("20_noite");
		// sem lugar nenhum, ela não aparece, e o ovo choca do mesmo jeito
		palco.comando("fill -2 -60 1 2 -58 5 glass replace air");
		palco.semNinguem();
		palco.esperar(50);
		palco.conferir(daMae(ovo, c -> true) == null, "sem espaço ela não aparece dentro de bloco");
		palco.conferir(palco.noServidor(p -> Ninhada.de(p).getFirst().onde().isPresent()), "e o ovo segue chocando");
	}

	/** Todos os ovos, com as cores de cada um. */
	private void cores() {
		int i = 0;
		for (Especie e : DadosGaletocraft.get().especies()) {
			palco.conferir(NinhoRenderer.testeCores(e.id()), "cor do ovo de " + e.id());
			palco.comando("setblock " + (i % 8 - 4) + " " + (-60 + i / 8) + " " + (3 + i / 8) + " galetocraft:ninho_de_choco{dono:[I;1,2,3,4],nome_do_dono:\"Zeca\",ovo:\"" + e.id() + "\",pronto:999999999L}");
			i++;
			if (i % 8 == 0)
				palco.comando("fill -4 " + (-60 + i / 8 - 1) + " " + (3 + i / 8) + " 3 " + (-60 + i / 8 - 1) + " " + (3 + i / 8) + " smooth_stone");
		}
		palco.comando("tp @p 0.0 -57.6 -0.6 0 30");
		palco.comando("gamemode spectator @p");
		palco.esperar(12);
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		foto("21_cores");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.comando("gamemode survival @p");
		palco.comando("fill -12 -60 -4 12 -54 14 air");
	}
}
