package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.google.gson.JsonObject;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.golpe.EfeitosDosGolpes;
import br.galetocraft.client.golpe.ItemNoAr;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.itens.ItemDeRinha;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.RedeRinha;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Os itens da Rinha agindo. GALETO_PARTE=ar: cada um no ar, com os cubinhos dele, entre dois galetos; luta: a Luneta, o Cata-vento, os Sais,
 * a Sopa e os outros que se usam na vez, numa Rinha de verdade, clicando como quem joga.
 */
public final class ItensDeCombateCena implements CenaNoJogo {
	private static final int I = 73, G = 71, DIREITA = 262, ENTER = 257, ESC = 256;
	private static final int POR_FOTO = 8, LARGO = 4, ANDAR = 6;
	private static final double CASA = 5.2, ALTO = 3.6;

	private Palco palco;
	private List<UUID> ids;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		for (String parte : System.getenv().getOrDefault("GALETO_PARTE", "ar,luta").split(","))
			switch (parte) {
				case "ar" -> noAr();
				case "luta" -> luta();
				case "banco" -> banco();
				default -> throw new IllegalArgumentException(parte);
			}
		palco.fazerNoServidor(p -> p.getInventory().clearContent());
		palco.limpar();
	}

	// ---------------------------------------------------------------- no ar

	private void noAr() {
		palco.limpar();
		palco.contexto.getInput().resizeWindow(1920, 1080);
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		final double largura = LARGO * CASA / 2;
		final int borda = (int) largura + 2, andares = POR_FOTO / LARGO;
		Vitrines.montar(palco, new Vitrines.Cenario("6000", p -> {
			for (int a = 0; a < andares; a++) {
				p.caixa(-borda, a * ANDAR - 1, -2, borda, a * ANDAR - 1, 3, "grass_block");
				p.caixa(-borda, a * ANDAR, 4, borda, a * ANDAR + 3, 4, "spruce_planks", "stripped_spruce_wood", "spruce_planks");
			}
		}));
		palco.comando("gamemode spectator @p");
		final double alto = andares * ANDAR, longe = largura / Math.tan(Math.toRadians(35)) / 16 * 9 + 1.4;
		Vitrines.olhar(palco, new Vec3(0, Vitrines.CHAO + alto / 2 - 0.5, 0), longe, 0, 0.4);
		final List<ItemDeRinha> todos = List.of(ItemDeRinha.values());
		final int antes = palco.noCliente(mc -> ItemNoAr.testeMostrou());
		for (int i = 0; i < todos.size(); i += POR_FOTO) {
			final List<ItemDeRinha> leva = todos.subList(i, Math.min(todos.size(), i + POR_FOTO));
			final List<GaloEntity[]> pares = palco.noServidor(j -> {
				final List<GaloEntity[]> l = new ArrayList<>();
				for (int k = 0; k < leva.size(); k++) {
					final double x = largura - CASA / 2 - k % LARGO * CASA, y = Vitrines.CHAO + (andares - 1 - k / LARGO) * ANDAR;
					l.add(new GaloEntity[] { Vitrines.galeto((ServerLevel) j.level(), "cocorrego", new Vec3(x + 1.3, y, 0), 90, 1),
							Vitrines.galeto((ServerLevel) j.level(), "taturico", new Vec3(x - 1.3, y, 0), -90, 1) });
				}
				l.forEach(p -> {
					j.level().addFreshEntity(p[0]);
					j.level().addFreshEntity(p[1]);
				});
				return l;
			});
			palco.esperar(8);
			palco.fazerNoCliente(mc -> {
				for (int k = 0; k < leva.size(); k++)
					EfeitosDosGolpes.receber(mc, new RedeRinha.Efeito("sinal:item_" + leva.get(k).id, pares.get(k)[0].getId(), pares.get(k)[1].getId(), RedeRinha.Momento.BATEU, 0, 1));
			});
			int t = 0;
			for (int quando : new int[] { 6, 13, 20 }) {
				palco.esperar(quando - t);
				t = quando;
				palco.foto(String.format("ar_%d_%02d", i / POR_FOTO, quando));
			}
			palco.log("LEVA " + i / POR_FOTO + " " + String.join(",", leva.stream().map(x -> x.id).toList()));
			palco.fazerNoServidor(j -> pares.forEach(p -> {
				p[0].discard();
				p[1].discard();
			}));
			palco.esperar(16);
		}
		palco.conferirIgual(todos.size(), palco.noCliente(mc -> ItemNoAr.testeMostrou()) - antes, "todo item salta quando age");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.comando("gamemode survival @p");
		palco.limpar();
	}

	// ---------------------------------------------------------------- numa Rinha de verdade

	private void luta() {
		comecar("taturico:20", "faiscoco:20", "axococo:20");
		leva(0, ItemDeRinha.LUNETA);
		leva(1, ItemDeRinha.CATAVENTO);
		leva(2, ItemDeRinha.TAIKO);
		mochila(ItemDeRinha.TINTA_DE_LULA, ItemDeRinha.QUEBRA_QUEIXO, ItemDeRinha.GENGIBRE);
		galista("cocorrego:20");
		LutaDeTeste.suaVez(palco);
		palco.fazerNoServidor(AcessoRinha::adversarioAguenta);
		palco.esperar(45);
		palco.fazerNoCliente(mc -> rinha().enviar("troca", 2)); // sai e volta, para a Luneta aparecer com a luta andando
		LutaDeTeste.suaVez(palco);
		palco.fazerNoServidor(AcessoRinha::descansarTodos);
		palco.fazerNoCliente(mc -> rinha().enviar("troca", 0));
		LutaDeTeste.suaVez(palco);
		palco.esperar(6);
		final JsonObject vai = palco.noCliente(mc -> adv().has("vaiUsar") ? adv().getAsJsonObject("vaiUsar") : null);
		palco.conferir(vai != null && palco.noCliente(mc -> rinha().testeLugar("vai_usar")) != null, "a Luneta mostra na tela o golpe que ele vai usar: " + vai);
		palco.foto("luneta");
		for (int i = 0; i < 3 && vai != null; i++) {
			palco.fazerNoServidor(AcessoRinha::descansarTodos);
			final JsonObject antes = palco.noCliente(mc -> adv().getAsJsonObject("vaiUsar"));
			if (antes == null)
				break;
			LutaDeTeste.jogar(palco, false); // só a Concentração: um golpe meu podia deixá-lo sem agir
			LutaDeTeste.suaVez(palco);
			palco.conferirIgual(antes.get("id").getAsString(), palco.noServidor(AcessoRinha::ultimoDele), "e ele usa mesmo " + antes.get("nome").getAsString());
		}

		// o Cata-vento: trocar para ele não gasta a vez
		palco.fazerNoServidor(AcessoRinha::descansarTodos);
		palco.esperar(3);
		tecla(G);
		palco.foto("catavento_menu");
		tecla(ESC);
		final int turno = turno();
		palco.fazerNoCliente(mc -> rinha().enviar("troca", 1));
		palco.esperar(14);
		palco.foto("catavento");
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual(turno, turno(), "com o Cata-vento, trocar não gasta a vez");

		// três da mochila: a Tinta e o Quebra-queixo não gastam a vez, e o terceiro não cabe
		abrirItens();
		palco.foto("itens_menu");
		escolher("tinta_de_lula");
		palco.foto("itens_tinta");
		tecla(ENTER);
		palco.esperar(10);
		palco.foto("tinta_voando");
		LutaDeTeste.suaVez(palco);
		palco.conferirIgual(turno, turno(), "a Tinta não gasta a vez");
		abrirItens();
		escolher("quebra_queixo");
		tecla(ENTER);
		palco.esperar(12);
		palco.foto("quebra_queixo");
		LutaDeTeste.suaVez(palco);
		palco.conferir(turno == turno() && tem(ItemDeRinha.QUEBRA_QUEIXO) == 0 && tem(ItemDeRinha.TINTA_DE_LULA) == 0, "o Quebra-queixo também não, e os dois saíram da mochila");
		palco.esperar(8);
		palco.foto("grudado");
		palco.conferir(!item("gengibre").get("pode").getAsBoolean() && tem(ItemDeRinha.GENGIBRE) == 1, "o terceiro não cabe: " + item("gengibre").get("porque").getAsString());
		acabar();
	}

	/** Os Sais e a Sopa: o clique no item pergunta quem do banco recebe. */
	private void banco() {
		comecar("taturico:20", "faiscoco:20", "axococo:20");
		mochila(ItemDeRinha.SAIS_DE_CHEIRO, ItemDeRinha.SOPA_DE_PEDRA, ItemDeRinha.LIMAO_EM_CONSERVA, ItemDeRinha.DISCO_RISCADO);
		galista("cocorrego:20");
		LutaDeTeste.suaVez(palco);
		palco.fazerNoServidor(p -> {
			AcessoRinha.adversarioAguenta(p);
			AcessoRinha.vigorDe(p, 1, 0);
		});
		palco.esperar(45);
		palco.fazerNoServidor(p -> AcessoRinha.vigorDe(p, 2, 0)); // um de cada vez: a tela só recebe a conta do primeiro de cada tique
		palco.esperar(20);
		abrirItens();
		palco.conferir(item("sais_de_cheiro").get("pode").getAsBoolean() && !item("sopa_de_pedra").get("pode").getAsBoolean(), "há quem acordar, e a Sopa não serve para quem caiu");
		escolher("sais_de_cheiro");
		tecla(ENTER);
		palco.foto("sais_quem");
		palco.conferirIgual("galetos", palco.noCliente(mc -> rinha().testeMenu()), "os Sais perguntam quem do banco recebe");
		tecla(49);
		palco.esperar(4);
		palco.conferirIgual(1, tem(ItemDeRinha.SAIS_DE_CHEIRO), "quem está de pé não recebe os Sais");
		if (!"galetos".equals(palco.noCliente(mc -> rinha().testeMenu()))) {
			abrirItens();
			escolher("sais_de_cheiro");
			tecla(ENTER);
		}
		tecla(49 + 1);
		palco.esperar(12);
		palco.foto("sais");
		LutaDeTeste.suaVez(palco);
		palco.conferir(tem(ItemDeRinha.SAIS_DE_CHEIRO) == 0 && palco.noServidor(p -> AcessoRinha.vigorDoMeu(p, ids.get(1))) > 1, "o que tinha caído acordou");
		palco.fazerNoServidor(p -> {
			AcessoRinha.adversarioAguenta(p);
			AcessoRinha.vigorDe(p, 2, 9);
		});
		palco.esperar(4);
		abrirItens();
		palco.conferir(item("sopa_de_pedra").get("pode").getAsBoolean(), "agora há quem tomar a Sopa: " + item("sopa_de_pedra"));
		escolher("sopa_de_pedra");
		tecla(ENTER);
		palco.foto("sopa_quem");
		tecla(49 + 2);
		palco.esperar(12);
		palco.foto("sopa");
		LutaDeTeste.suaVez(palco);
		palco.conferir(tem(ItemDeRinha.SOPA_DE_PEDRA) == 0 && palco.noServidor(p -> AcessoRinha.vigorDoMeu(p, ids.get(2))) > 9, "a Sopa curou o do banco");
		acabar();
	}

	// ---------------------------------------------------------------- ajudas

	private void comecar(String... bando) {
		palco.limpar();
		ids = palco.bando(bando);
		palco.fazerNoServidor(p -> p.getInventory().clearContent());
		palco.esperar(3);
	}

	private void leva(int qual, ItemDeRinha item) {
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.de(p).mudar(ids.get(qual), g -> g.comAgrado(item))));
		palco.esperar(2);
	}

	private void mochila(ItemDeRinha... itens) {
		palco.fazerNoServidor(p -> {
			for (ItemDeRinha i : itens)
				p.getInventory().add(new ItemStack(i.item()));
		});
		palco.esperar(3);
	}

	private int tem(ItemDeRinha i) {
		return palco.noServidor(p -> p.getInventory().countItem(i.item()));
	}

	private void galista(String especieENivel) {
		palco.fazerNoServidor(p -> GerenciadorRinhas.iniciar(p, new Desafio(Desafio.Tipo.GALISTA, "Tonho da Feira", "Tonho",
				List.of(Palco.galeto(especieENivel, p.getRandom()))).em(p.position().add(0, 0, 8)), null));
		palco.esperarAte(100, () -> "TelaRinha".equals(palco.tela()));
		palco.fazerNoCliente(mc -> rinha().fecharBoasVindas());
	}

	private void acabar() {
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.DERROTA));
		palco.esperarComFolga(() -> !palco.noServidor(GerenciadorRinhas::emRinha));
		palco.esperarComFolga(() -> !"TelaRinha".equals(palco.tela()));
	}

	private static TelaRinha rinha() {
		return (TelaRinha) Minecraft.getInstance().screen;
	}

	private static JsonObject adv() {
		return rinha().estado().getAsJsonObject("adv");
	}

	private int turno() {
		return palco.noCliente(mc -> rinha().estado().get("turno").getAsInt());
	}

	private JsonObject item(String id) {
		return palco.noCliente(mc -> {
			for (var j : rinha().estado().getAsJsonArray("itens"))
				if (id.equals(j.getAsJsonObject().get("id").getAsString()))
					return j.getAsJsonObject();
			return null;
		});
	}

	private void abrirItens() {
		if (!"itens".equals(palco.noCliente(mc -> rinha().testeMenu())))
			tecla(I);
	}

	/** Anda com a seta até este item. */
	private void escolher(String id) {
		final int onde = palco.noCliente(mc -> {
			final var l = rinha().estado().getAsJsonArray("itens");
			for (int i = 0; i < l.size(); i++)
				if (id.equals(l.get(i).getAsJsonObject().get("id").getAsString()))
					return i;
			return -1;
		});
		palco.conferir(onde >= 0, id + " está no menu");
		for (int i = 0; i < 20 && palco.noCliente(mc -> rinha().testeItem()) != onde; i++)
			tecla(DIREITA);
	}

	private void tecla(int k) {
		palco.contexto.getInput().pressKey(k);
		palco.esperar(3);
	}
}
