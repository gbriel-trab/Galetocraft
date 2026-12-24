package br.galetocraft.desafio;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.mundo.Dia;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** O que um espantalho guarda: o dono, a cópia dos três galetos, quem já lutou e os papéis no chapéu. */
public final class EspantalhoMemoria extends BlockEntity {
	static final int QUANTOS = 3;
	/** Mais gente do que isto, os que sumiram há mais tempo são esquecidos. */
	private static final int FREGUESES = 100;

	private UUID dono;
	private String nome = "";
	private List<Guardado> trio = List.of();
	private List<Bilhete> bilhetes = List.of();
	private List<Fregues> fregueses = List.of();
	/** O maior nível do trio, para a placa (0 = ainda sem galetos). */
	private int nivel;

	public EspantalhoMemoria(BlockPos onde, BlockState estado) {
		super(Espantalhos.MEMORIA, onde, estado);
	}

	// ---------------------------------------------------------------- de quem é e quem luta por ele

	void doDono(ServerPlayer quem) {
		final String agora = quem.getGameProfile().name();
		if (quem.getUUID().equals(dono) && agora.equals(nome))
			return;
		dono = quem.getUUID();
		nome = agora;
		mudou();
	}

	boolean semDono() {
		return dono == null;
	}

	public boolean de(UUID quem) {
		return quem.equals(dono);
	}

	UUID dono() {
		return dono;
	}

	/** O nome do dono, para a placa ("" se ele ainda não tem dono). */
	public String nome() {
		return nome;
	}

	/** O maior nível do trio (0 = sem galetos). */
	public int nivel() {
		return nivel;
	}

	/** O trio que ainda existe no jogo. */
	List<Guardado> trio() {
		return Ficha.queExistem(trio);
	}

	void trio(List<Guardado> novo) {
		trio = List.copyOf(novo);
		contarNivel();
		mudou();
	}

	private void contarNivel() {
		nivel = trio().stream().mapToInt(g -> g.individuo().nivel()).max().orElse(0);
	}

	// ---------------------------------------------------------------- quem passou por aqui

	Fregues fregues(UUID quem) {
		return fregueses.stream().filter(f -> f.quem().equals(quem)).findFirst().orElse(Fregues.novo(quem));
	}

	List<Bilhete> bilhetes() {
		return bilhetes;
	}

	/** Alguém lutou com ele hoje: o papel vai para o chapéu. */
	void anotar(UUID quem, String comoSeChama, long dia, boolean venceu) {
		final Fregues antes = fregues(quem), agora = antes.depois(dia, venceu);
		final List<Fregues> l = new ArrayList<>(fregueses);
		l.remove(antes);
		if (l.size() >= FREGUESES)
			l.remove(l.stream().min(Comparator.comparingLong(Fregues::ultimo)).orElseThrow());
		l.add(agora);
		fregueses = List.copyOf(l);
		bilhetes = Bilhete.anotar(bilhetes, quem, comoSeChama, dia, venceu, venceu && !antes.jaVenceu() ? agora.dias() : 0);
		EspantalhoBlock.bilhete(level, worldPosition, true);
		mudou();
	}

	/** Só para o teste automático: a próxima vitória deste jogador dá XP e Têmpera? */
	public boolean vale(ServerPlayer quem) {
		return Espantalhos.vale(quem, this, Dia.hoje(quem.level()));
	}

	void testeDono(UUID outro, String comoSeChama) {
		dono = outro;
		nome = comoSeChama;
		mudou();
	}

	// ---------------------------------------------------------------- guardar e mostrar

	private void mudou() {
		setChanged();
		if (level instanceof ServerLevel)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
	}

	@Override
	protected void saveAdditional(ValueOutput saida) {
		super.saveAdditional(saida);
		saida.storeNullable("dono", UUIDUtil.CODEC, dono);
		saida.putString("nome", nome);
		saida.store("trio", Guardado.CODEC.listOf(), trio);
		saida.store("bilhetes", Bilhete.CODEC.listOf(), bilhetes);
		saida.store("fregueses", Fregues.CODEC.listOf(), fregueses);
	}

	/** Cada galeto e cada papel é lido sozinho: um estragado some sem levar os outros nem derrubar o mundo. */
	@Override
	protected void loadAdditional(ValueInput entrada) {
		super.loadAdditional(entrada);
		dono = entrada.read("dono", UUIDUtil.CODEC).orElse(null);
		final String lido = entrada.getStringOr("nome", "");
		nome = lido.length() > 40 ? lido.substring(0, 40) : lido;
		trio = entrada.listOrEmpty("trio", Guardado.CODEC).stream().limit(QUANTOS).toList();
		bilhetes = entrada.listOrEmpty("bilhetes", Bilhete.CODEC).stream().limit(Bilhete.CABEM).toList();
		fregueses = entrada.listOrEmpty("fregueses", Fregues.CODEC).stream().limit(FREGUESES).toList();
		contarNivel();
		nivel = entrada.getIntOr("nivel", nivel);
	}

	/** Para quem passa vão só o nome e o nível: o trio e os papéis chegam quando a tela abre. */
	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registros) {
		final CompoundTag t = new CompoundTag();
		t.putString("nome", nome);
		t.putInt("nivel", nivel);
		return t;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
