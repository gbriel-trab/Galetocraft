package br.galetocraft.teste.cena;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.chefe.BauDoChefe;
import br.galetocraft.client.tela.TelaBau;
import br.galetocraft.client.tela.TelaGaletario;
import br.galetocraft.comercio.Papo;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.itens.Numeros;
import br.galetocraft.itens.Premios;
import br.galetocraft.registro.ModItens;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Options;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** As recompensas: o baú dos três graus, a coleção do Galetário e os Grãos de toda Rinha. GALETO_PARTE: baus, colecao, rinha. */
public final class PremiosCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		final String partes = System.getenv().getOrDefault("GALETO_PARTE", "baus,colecao,rinha");
		Relogio.comandos(palco, "time set 5000", "gamemode survival @p", "clear @p");
		palco.limpar();
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		for (String parte : partes.split(","))
			switch (parte) {
				case "baus" -> {
					cabem("pt_br");
					cabem("en_us");
					bau(0, 1);
					bau(1, 2);
					bau(2, 0);
				}
				case "colecao" -> colecao();
				case "rinha" -> rinha();
				default -> throw new IllegalArgumentException(parte);
			}
	}

	/** Tudo o que pode sair dos três baús cabe no cartão, com a frase inteira. */
	private void cabem(String lingua) {
		final String antes = palco.lingua(lingua);
		final List<ItemStack> tudo = palco.noServidor(p -> {
			final java.util.Map<Item, ItemStack> m = new java.util.LinkedHashMap<>();
			for (int grau = 0; grau < 3; grau++)
				for (int i = 0; i < 400; i++)
					BauDoChefe.dentro(BauDoChefe.com(grau, "cocorrego", RandomSource.create(i * 7_919_113L))).forEach(x -> m.putIfAbsent(x.getItem(), x));
			for (ItemDeRinha i : ItemDeRinha.values())
				m.putIfAbsent(i.item(), new ItemStack(i.item()));
			return List.copyOf(m.values());
		});
		palco.conferirIgual(List.of(), palco.noCliente(mc -> tudo.stream().filter(x -> !TelaBau.testeCabe(mc.font, x)).map(x -> x.getHoverName().getString()).toList()),
				"a frase inteira de cada prêmio cabe no cartão (" + tudo.size() + ", " + lingua + ")");
		palco.lingua(antes);
	}

	private void bau(int grau, int qual) {
		palco.comando("clear @p");
		palco.fazerNoServidor(p -> p.setItemInHand(InteractionHand.MAIN_HAND, BauDoChefe.com(grau, "cocorrego", RandomSource.create(7 + grau))));
		palco.esperar(4);
		final List<ItemStack> dentro = palco.noServidor(p -> BauDoChefe.dentro(p.getMainHandItem()));
		palco.log("baú " + grau + ": " + dentro);
		palco.conferirIgual(3, dentro.size(), "o baú tem 3 prêmios");
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(5);
		palco.conferirIgual("TelaBau", palco.tela(), "um clique abre o baú");
		palco.foto("bau_" + grau + "_abrindo");
		palco.conferir(palco.esperarAte(60, () -> palco.noCliente(mc -> mc.screen instanceof TelaBau t && t.testePronta())), "os três sobem de dentro dele");
		palco.esperar(4);
		palco.foto("bau_" + grau);
		final double[] onde = palco.noCliente(mc -> ((TelaBau) mc.screen).testeToque("premio" + qual));
		Ponteiro.mover(palco, onde);
		palco.esperar(3);
		palco.foto("bau_" + grau + "_aponta");
		Ponteiro.clicar(palco, onde);
		palco.esperar(9);
		palco.foto("bau_" + grau + "_escolheu");
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("nenhuma")), "escolheu: a tela se fecha sozinha");
		palco.esperar(10);
		final ItemStack quer = dentro.get(qual);
		palco.conferirIgual(quer.getCount(), palco.noServidor(p -> achou(p, quer.getItem())), "a pessoa fica com " + quer);
		palco.conferirIgual(0, palco.noServidor(p -> achou(p, ModItens.BAU_DE_BRONZE) + achou(p, ModItens.BAU_DE_PRATA) + achou(p, ModItens.BAU_DE_OURO)), "e o baú se foi");
		palco.comando("kill @e[type=item]");
	}

	/** Na mochila ou no chão. */
	private static int achou(net.minecraft.server.level.ServerPlayer p, Item item) {
		return p.getInventory().countItem(item) + p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(12), e -> e.getItem().is(item)).stream().mapToInt(e -> e.getItem().getCount()).sum();
	}

	private void colecao() {
		palco.comando("clear @p");
		palco.fazerNoServidor(p -> {
			p.setAttached(Descobertas.TIPO, Descobertas.VAZIA);
			Premios.testeEsquecer(p);
			int n = 0;
			for (Especie e : DadosGaletocraft.get().especies())
				if (n++ < 4)
					capturou(p, e);
		});
		palco.esperar(5);
		palco.conferirIgual(0, palco.noServidor(p -> achou(p, ModItens.BUSSOLA)), "com 4 espécies ainda não vem nada");
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(1)));
		palco.esperar(6);
		Ponteiro.mover(palco, palco.noCliente(mc -> ((TelaGaletario) mc.screen).testeToque("premio")));
		palco.esperar(4);
		palco.foto("galetario_proximo");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoServidor(p -> {
			for (Especie e : DadosGaletocraft.get().especies())
				if (!Descobertas.de(p).especies().containsKey(e.id())) {
					capturou(p, e);
					break;
				}
		});
		palco.esperar(8);
		palco.foto("colecao_5");
		palco.conferirIgual(1, palco.noServidor(p -> achou(p, ModItens.BUSSOLA)), "a quinta espécie traz a Bússola de Pluma");
		palco.fazerNoServidor(p -> DadosGaletocraft.get().especies().forEach(e -> capturou(p, e)));
		palco.esperar(5);
		palco.conferir(palco.noServidor(p -> achou(p, ModItens.REDE_DE_DESCANSO) == 1 && achou(p, ModItens.CORNETA) >= 1 && achou(p, ModItens.MILHO_DOURADO) >= 3), "e as outras trazem a Rede, a Corneta e Milho Dourado");
		palco.comando("clear @p");
	}

	private static void capturou(net.minecraft.server.level.ServerPlayer p, Especie e) {
		Descobertas.capturar(p, e, br.galetocraft.galo.Individuo.novo(e, RandomSource.create(1), 5));
	}

	private void rinha() {
		final int sem = graosDaVitoria(false), com = graosDaVitoria(true);
		palco.conferirIgual(Premios.graos(20), sem, "vencer um do nível 20 dá Grãos");
		palco.conferirIgual(Premios.graos(20) * Numeros.COFRINHO_GRAOS, com, "com o Cofrinho, o dobro");
	}

	private int graosDaVitoria(boolean cofrinho) {
		palco.limpar();
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.bando("cocorion:40");
		if (cofrinho)
			palco.fazerNoServidor(p -> {
				final UUID id = EquipeTreinador.de(p).equipe().getFirst().id();
				palco.log("leva o Cofrinho: " + br.galetocraft.itens.Itens.dar(p, id, new ItemStack(ItemDeRinha.COFRINHO.item()), 0));
			});
		final int antes = palco.noServidor(Papo::de);
		palco.conferir(LutaDeTeste.contraIndomado(palco, "taturico:20"), "a Rinha abre");
		LutaDeTeste.suaVez(palco);
		palco.fazerNoServidor(p -> br.galetocraft.rinha.AcessoRinha.vigorDele(p, 1));
		RinhaNoPalco.ateOFim(palco, 8);
		palco.conferir(palco.esperarAte(200, () -> palco.noServidor(p -> !br.galetocraft.rinha.GerenciadorRinhas.emRinha(p))), "a Rinha acaba");
		palco.esperar(6);
		if (cofrinho)
			palco.foto("rinha_graos");
		palco.esperarAte(200, () -> !palco.tela().equals("TelaRinha"));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		return palco.noServidor(Papo::de) - antes;
	}
}
