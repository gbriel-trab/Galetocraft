package br.galetocraft.teste.cena;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.client.itens.BussolaDePluma;
import br.galetocraft.client.itens.ParaquedasAberto;
import br.galetocraft.client.itens.RedeArmada;
import br.galetocraft.client.tela.TelaAgrado;
import br.galetocraft.cura.Saude;
import br.galetocraft.dados.Atributo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.evento.encantado.AcessoEncantados;
import br.galetocraft.evento.encantado.Encantados;
import br.galetocraft.galo.Individuo;
import br.galetocraft.itens.Itens;
import br.galetocraft.itens.Numeros;
import br.galetocraft.itens.PlumaViva;
import br.galetocraft.itens.RedeDeDescanso;
import br.galetocraft.ninho.Ninhada;
import br.galetocraft.ninho.NinhoDeChocoBlock;
import br.galetocraft.registro.ModEntidades;
import br.galetocraft.registro.ModItens;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Os itens úteis, usados como quem joga usa. GALETO_PARTE: comer, cair, bussola, descanso, chamar (vários com vírgula; vazio = todos). */
public final class UteisCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		final String partes = System.getenv().getOrDefault("GALETO_PARTE", "comer,cair,bussola,descanso,chamar");
		Relogio.comandos(palco, "time set 5000", "gamemode survival @p", "clear @p", "effect clear @p");
		for (String parte : partes.split(",")) {
			palco.limpar();
			palco.comando("tp @p 0.5 -60 0.5 0 0");
			palco.esperar(3);
			switch (parte) {
				case "comer" -> comer();
				case "cair" -> {
					cair();
					puxar();
					correr();
				}
				case "bussola" -> bussola();
				case "descanso" -> {
					descanso();
					quentinho();
				}
				case "chamar" -> chamar();
				default -> throw new IllegalArgumentException(parte);
			}
		}
		palco.limpar();
	}

	// ---------------------------------------------------------------- o que ele come, usa ou veste

	private void comer() {
		palco.bando("faiscoco:12", "taturico:18", "pirococo:30");
		final UUID ele = palco.noServidor(p -> EquipeTreinador.de(p).equipe().getFirst().id());
		naMao(ModItens.ESPIGA_MEDIA, 3);
		final long xp = palco.noServidor(p -> total(p, ele));
		final int nivel = nivel(ele);
		usar();
		palco.conferirIgual("TelaAgrado", palco.tela(), "com a Espiga na mão, um clique pergunta quem come");
		palco.esperar(6);
		Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaAgrado) mc.screen).testeToque("galeto0")));
		palco.esperar(3);
		palco.foto("espiga_quem");
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaAgrado) mc.screen).testeToque("galeto0")));
		palco.esperar(6);
		palco.foto("espiga_comeu");
		palco.conferirIgual(xp + Numeros.ESPIGA_MEDIA, palco.noServidor(p -> total(p, ele)), "a Espiga Média dá " + Numeros.ESPIGA_MEDIA + " de XP na hora");
		palco.conferir(nivel(ele) > nivel, "e ele sobe do nível " + nivel + " para o " + nivel(ele));
		palco.conferirIgual(2, tem(ModItens.ESPIGA_MEDIA), "gasta uma");
		fechar();

		final int antes = nivel(ele);
		palco.conferir(dar(ele, ModItens.MILHO_DOURADO, 0), "ele come o Milho Dourado");
		palco.conferirIgual(antes + 1, nivel(ele), "e sobe 1 nível certinho");

		// treina 20 e o banho devolve 20
		palco.conferir(dar(ele, ModItens.RACAO_DE_TREINO, 2) && dar(ele, ModItens.RACAO_DE_TREINO, 2), "duas Rações no mesmo atributo");
		final Atributo a = palco.noServidor(p -> java.util.Arrays.stream(Atributo.values()).filter(x -> guardado(p, ele).individuo().tempera(x) > 0).findFirst().orElseThrow());
		palco.conferirIgual(20, palco.noServidor(p -> guardado(p, ele).individuo().tempera(a)), "são 20 de Têmpera");
		palco.comando("clear @p");
		palco.conferir(!dar(ele, ModItens.BANHO_DE_FOLHAS, 0), "banho em atributo sem Têmpera não gasta nada");
		palco.comando("clear @p");
		naMao(ModItens.BANHO_DE_FOLHAS, 1);
		usar();
		palco.esperar(4);
		palco.foto("banho_quem");
		fechar();
		palco.conferir(dar(ele, ModItens.BANHO_DE_FOLHAS, 2), "o Banho de Folhas zera aquele atributo");
		palco.esperar(3);
		palco.conferirIgual(0, palco.noServidor(p -> guardado(p, ele).individuo().tempera(a)), "a Têmpera dele volta a zero");
		palco.conferirIgual(2, tem(ModItens.RACAO_DE_TREINO), "e as duas Rações voltam para a mochila");

		// a Purpurina se vê em quem anda ao lado
		palco.fazerNoServidor(p -> ColoEMontaria.porAoLado(p, guardado(p, ele)));
		palco.esperarAte(40, () -> palco.noServidor(p -> ColoEMontaria.corpo(p) != null));
		palco.conferir(dar(ele, ModItens.PURPURINA, 0), "ele aceita a Purpurina");
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> ColoEMontaria.corpo(p) != null && ColoEMontaria.corpo(p).comPurpurina())), "e o que anda ao lado já brilha");
		palco.comando("tp @p 0.5 -60 0.5 0 12");
		palco.fazerNoServidor(p -> {
			final GaloEntity g = ColoEMontaria.corpo(p);
			g.snapTo(-2.5, -60, 5, -90, 0);
			g.getNavigation().moveTo(4.5, -60, 5, 1);
		});
		for (int i = 0; i < 3; i++) {
			palco.comando("tp @p " + (i % 2 == 0 ? "7 -60 -4 0 14" : "-7 -60 -4 0 14"));
			palco.esperar(16);
			palco.comando("tp @p 0.5 -60 -5.5 0 12");
			palco.esperar(3);
			palco.foto("purpurina_" + i);
		}
		palco.conferir(dar(ele, ModItens.PURPURINA, 0) && palco.noServidor(p -> !guardado(p, ele).individuo().purpurina()), "outra Purpurina tira o brilho");
		palco.fazerNoServidor(ColoEMontaria::recolher);

		// no nível máximo não há o que comer
		palco.bando("faiscoco:100");
		final UUID velho = palco.noServidor(p -> EquipeTreinador.de(p).equipe().getFirst().id());
		palco.conferir(!dar(velho, ModItens.MILHO_DOURADO, 0) && tem(ModItens.MILHO_DOURADO) == 1, "no nível máximo ele recusa, e o Milho fica");
	}

	private static long total(net.minecraft.server.level.ServerPlayer p, UUID quem) {
		return guardado(p, quem).individuo().xp();
	}

	private static Guardado guardado(net.minecraft.server.level.ServerPlayer p, UUID quem) {
		return EquipeTreinador.de(p).achar(quem);
	}

	private int nivel(UUID quem) {
		return palco.noServidor(p -> guardado(p, quem).individuo().nivel());
	}

	private boolean dar(UUID quem, Item oque, int atributo) {
		naMao(oque, 1);
		final boolean deu = palco.noServidor(p -> Itens.dar(p, new Itens.Dar(quem, false, atributo)));
		palco.esperar(3);
		return deu;
	}

	// ---------------------------------------------------------------- o paraquedas, o ímã e a sela

	private void cair() {
		naMao(ModItens.PARAQUEDAS, 1);
		palco.comando("tp @p 0.5 -30 0.5 0 20");
		palco.conferir(palco.esperarAte(40, () -> palco.noCliente(mc -> ParaquedasAberto.testeAberto(mc.player.getId()))), "caindo com ele na mão, abre sozinho");
		Olhar.deFora(palco, 160, 4, 5.5);
		palco.esperar(10);
		palco.foto("paraquedas_costas");
		Olhar.deFora(palco, 20, -12, 5.5);
		palco.foto("paraquedas_frente");
		final double y0 = palco.noServidor(p -> p.getY());
		palco.esperar(20);
		final double desceu = y0 - palco.noServidor(p -> p.getY());
		palco.conferir(desceu > 2.5 && desceu < 5.5, String.format(java.util.Locale.ROOT, "desce devagar: %.1f blocos por segundo", desceu));
		Olhar.deDentro(palco);
		palco.foto("paraquedas_olhos");
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> mc.player.onGround())), "chega ao chão");
		palco.esperar(3);
		palco.conferirIgual(20f, palco.noServidor(p -> p.getHealth()), "sem se machucar");
		palco.conferir(palco.esperarAte(10, () -> palco.noCliente(mc -> !ParaquedasAberto.testeAberto(mc.player.getId()))), "e ele fecha (" + palco.noCliente(mc -> "chão " + mc.player.onGround() + ", altura " + mc.player.getY()
				+ " antes " + mc.player.yOld + ", velocidade " + mc.player.getDeltaMovement() + ", pessoas " + mc.level.players().size()) + ")");
		// um pulinho não abre
		palco.contexto.getInput().pressKey((Options o) -> o.keyJump);
		boolean abriu = false;
		for (int i = 0; i < 14; i++) {
			palco.esperar(1);
			abriu |= palco.noCliente(mc -> ParaquedasAberto.testeAberto(mc.player.getId()));
		}
		palco.conferir(!abriu, "um pulo no chão não abre o paraquedas");
	}

	private void puxar() {
		palco.comando("clear @p");
		palco.comando("tp @p 0.5 -60 0.5 0 20");
		palco.fazerNoServidor(p -> p.getInventory().add(new ItemStack(ModItens.IMA)));
		final Vec3 longe = new Vec3(0.5, -59.8, 0.5 + Numeros.IMA_BLOCOS - 1);
		palco.fazerNoServidor(p -> cairAli(p, longe));
		palco.conferir(palco.esperarAte(60, () -> tem(Items.DIAMOND) == 1), "com o Ímã na mochila, o que caiu a " + (Numeros.IMA_BLOCOS - 1) + " blocos vem até a pessoa");
		palco.comando("clear @p");
		palco.fazerNoServidor(p -> cairAli(p, longe));
		palco.esperar(30);
		palco.conferirIgual(0, tem(Items.DIAMOND), "sem o Ímã, fica onde caiu");
		palco.comando("kill @e[type=item]");
	}

	private static void cairAli(net.minecraft.server.level.ServerPlayer p, Vec3 onde) {
		final ItemEntity e = new ItemEntity(p.level(), onde.x, onde.y, onde.z, new ItemStack(Items.DIAMOND), 0, 0, 0);
		e.setPickUpDelay(10);
		p.level().addFreshEntity(e);
	}

	private void correr() {
		palco.bando("pirococo:20");
		final double sem = velocidade(false), com = velocidade(true);
		palco.conferir(Math.abs(com / sem - 1 - Numeros.SELA_CORRIDA / 100.0) < 0.06, String.format(java.util.Locale.ROOT, "com a Sela ele corre %.0f%% mais: %.2f contra %.2f blocos por segundo", (com / sem - 1) * 100, com, sem));
	}

	private double velocidade(boolean sela) {
		palco.comando("clear @p");
		palco.comando("tp @p 0.5 -60 0.5 0 5");
		if (sela)
			palco.fazerNoServidor(p -> p.getInventory().add(new ItemStack(ModItens.SELA)));
		palco.esperar(3);
		palco.fazerNoServidor(p -> ColoEMontaria.pedir(p, null));
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(p -> p.isPassenger())), sela ? "montou com a Sela na mochila" : "montou sem Sela");
		palco.esperar(6);
		Olhar.deFora(palco, 90, 6, 4.5);
		palco.foto(sela ? "sela_com" : "sela_sem");
		palco.contexto.getInput().holdKey((Options o) -> o.keyUp);
		palco.esperar(30);
		final double z = palco.noServidor(p -> p.getVehicle().getZ());
		palco.esperar(40);
		final double v = (palco.noServidor(p -> p.getVehicle().getZ()) - z) / 2;
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
		palco.fazerNoServidor(ColoEMontaria::recolher);
		Olhar.deDentro(palco);
		palco.esperar(5);
		return Math.abs(v);
	}

	// ---------------------------------------------------------------- a bússola

	private void bussola() {
		palco.fazerNoServidor(p -> {
			p.setAttached(Descobertas.TIPO, Descobertas.VAZIA);
			capturou(p, "faiscoco");
		});
		naMao(ModItens.BUSSOLA, 1);
		palco.esperar(12);
		palco.conferir(palco.noCliente(mc -> BussolaDePluma.alvo() == null), "sem nenhum por perto, ela não aponta para ninguém");
		palco.foto("bussola_ninguem");
		porNoMato("faiscoco", 0.5, 8.5);
		palco.esperar(14);
		palco.conferir(palco.noCliente(mc -> BussolaDePluma.alvo() == null), "o que a pessoa já tem não conta");
		porNoMato("cocorrego", 20.5, 0.5);
		porNoMato("taturico", 0.5, 12.5);
		palco.conferir(palco.esperarAte(30, () -> palco.noCliente(mc -> BussolaDePluma.alvo() != null && BussolaDePluma.alvo().especie().equals("taturico"))), "aponta para o mais perto que ela ainda não tem");
		for (int giro : new int[] { 0, 90, 180, -90 }) {
			palco.comando("tp @p 0.5 -60 0.5 " + giro + " 25");
			palco.esperar(26);
			final double certo = (360 - giro) % 360 / 360.0, veio = palco.noCliente(mc -> (double) new BussolaDePluma().get(ItemStack.EMPTY, mc.level, null, 0));
			final double erro = Math.abs(net.minecraft.util.Mth.wrapDegrees((float) ((veio - certo) * 360)));
			palco.conferir(erro < 24, String.format(java.util.Locale.ROOT, "olhando para %d, a pluma está em %.0f graus", giro, veio * 360));
			palco.foto("bussola_" + giro);
		}
		palco.fazerNoServidor(p -> capturou(p, "taturico"));
		palco.conferir(palco.esperarAte(40, () -> palco.noCliente(mc -> BussolaDePluma.alvo() != null && BussolaDePluma.alvo().especie().equals("cocorrego"))), "capturou aquele: ela passa para o próximo");
	}

	private void porNoMato(String especie, double x, double z) {
		palco.fazerNoServidor(p -> {
			final GaloEntity g = ModEntidades.GALOS.stream().filter(t -> ModEntidades.id(t).equals(especie)).findFirst().orElseThrow().create(p.level(), EntitySpawnReason.COMMAND);
			g.setPersistenceRequired();
			g.setNoAi(true);
			g.snapTo(x, -60, z, 0, 0);
			p.level().addFreshEntity(g);
		});
	}

	// ---------------------------------------------------------------- a rede e a bolsa

	private void descanso() {
		palco.bando("faiscoco:20", "taturico:18", "pirococo:30");
		palco.fazerNoServidor(p -> {
			RedeDeDescanso.testeOutroDia(p);
			EquipeTreinador.de(p).equipe().forEach(g -> Saude.testeFerir(p, g.id(), 10));
		});
		naMao(ModItens.REDE_DE_DESCANSO, 1);
		palco.comando("tp @p 0.5 -60 0.5 0 18");
		palco.esperar(3);
		usar();
		palco.conferir(palco.esperarAte(10, () -> palco.noCliente(mc -> RedeArmada.testeArmadas() == 1)), "a rede se arma na frente da pessoa");
		for (int i = 0; i < 3; i++) {
			palco.esperar(i == 0 ? 5 : 14);
			palco.foto("rede_" + i);
		}
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().allMatch(g -> Saude.agora(p, g.id()) == 100)), "o Bando inteiro fica novo");
		palco.conferirIgual(1, tem(ModItens.REDE_DE_DESCANSO), "e a rede continua com a pessoa");
		palco.conferir(palco.esperarAte(120, () -> palco.noCliente(mc -> RedeArmada.testeArmadas() == 0)), "depois ela some do chão");
		palco.fazerNoServidor(p -> Saude.testeFerir(p, EquipeTreinador.de(p).equipe().getFirst().id(), 10));
		usar();
		palco.esperar(4);
		palco.conferir(palco.noServidor(p -> Saude.agora(p, EquipeTreinador.de(p).equipe().getFirst().id()) < 30), "no mesmo dia, não cura de novo");
		palco.foto("rede_amanha");
	}

	private void quentinho() {
		palco.bando("taturico:18", "taturico:19");
		final BlockPos ninho = new BlockPos(0, -60, 3);
		palco.fazerNoServidor(p -> {
			Ninhada.testeEsvaziar(p);
			p.level().setBlockAndUpdate(ninho, NinhoDeChocoBlock.BLOCO.defaultBlockState());
			final List<Guardado> b = EquipeTreinador.de(p).equipe();
			Ninhada.testePor(p, ninho, b.get(0), b.get(1));
		});
		naMao(ModItens.BOLSA_QUENTE, 2);
		palco.comando("tp @p 0.5 -60 0.5 0 27");
		palco.esperar(6);
		final long falta = palco.noServidor(p -> Ninhada.de(p).getFirst().pronto() - Ninhada.agora(p.level()));
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(4);
		final long agora = palco.noServidor(p -> Ninhada.de(p).getFirst().pronto() - Ninhada.agora(p.level()));
		palco.conferir(Math.abs(agora - falta / 2) < 30, "a Bolsa de Água Quente corta a espera pela metade: de " + falta + " para " + agora + " ticks");
		palco.conferirIgual(1, tem(ModItens.BOLSA_QUENTE), "gasta uma");
		palco.foto("bolsa");
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(4);
		palco.conferirIgual(1, tem(ModItens.BOLSA_QUENTE), "o mesmo ovo não esquenta duas vezes");
		fechar();
		palco.fazerNoServidor(p -> {
			Ninhada.testeEsvaziar(p);
			p.level().removeBlock(ninho, false);
		});
	}

	// ---------------------------------------------------------------- a Corneta e as Plumas

	private void chamar() {
		palco.fazerNoServidor(p -> Encantados.testeFechar(p.level().getServer()));
		palco.carregar(-80, -80, 80, 80);
		palco.esperar(20);
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		naMao(ModItens.CORNETA, 1);
		palco.contexto.getInput().holdKey((Options o) -> o.keyUse);
		palco.esperar(20);
		palco.foto("corneta");
		palco.conferirIgual(1, tem(ModItens.CORNETA), "enquanto sopra, nada se gasta");
		palco.esperar(28);
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUse);
		palco.conferir(palco.esperarAte(40, () -> !aberto().isEmpty()), "soprou até o fim: um evento começa");
		palco.conferirIgual(0, tem(ModItens.CORNETA), "e a Corneta se gasta");
		palco.log("veio o de " + aberto());
		palco.esperar(10);
		palco.foto("corneta_depois");
		naMao(ModItens.CORNETA, 1);
		palco.contexto.getInput().holdKey((Options o) -> o.keyUse);
		palco.esperar(50);
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUse);
		palco.conferirIgual(1, tem(ModItens.CORNETA), "com um evento ali, outra Corneta não se gasta à toa");
		palco.fazerNoServidor(p -> Encantados.testeFechar(p.level().getServer()));
		palco.esperar(5);

		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, PlumaViva.com("esporoco", 4)));
		palco.esperar(4);
		palco.foto("pluma_na_mao");
		usar();
		palco.conferir(aberto().isEmpty() && palco.noServidor(p -> p.getMainHandItem().getCount() == 4), "com 4 Plumas ainda não chama");
		palco.esperar(20);
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, PlumaViva.com("esporoco", Numeros.PLUMAS_CHAMAM + 1)));
		palco.esperar(3);
		usar();
		palco.conferir(palco.esperarAte(20, () -> aberto().startsWith("esporoco")), "com 5, chama o evento daquele Encantado mesmo");
		palco.conferirIgual(1, palco.noServidor(p -> p.getMainHandItem().getCount()), "e gasta 5");
		palco.fazerNoServidor(p -> Encantados.testeFechar(p.level().getServer()));
	}

	private String aberto() {
		return palco.noServidor(p -> AcessoEncantados.aberto(p.level().getServer()));
	}

	private static void capturou(net.minecraft.server.level.ServerPlayer p, String especie) {
		final br.galetocraft.dados.Especie e = DadosGaletocraft.get().especie(especie);
		Descobertas.capturar(p, e, Individuo.novo(e, RandomSource.create(1), 5));
	}

	// ---------------------------------------------------------------- as mãos da pessoa

	private void naMao(Item oque, int quantos) {
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(oque, quantos)));
		palco.esperar(3);
	}

	private void usar() {
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(4);
	}

	private int tem(Item item) {
		return palco.noServidor(p -> p.getInventory().countItem(item));
	}

	private void fechar() {
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(3);
	}
}
